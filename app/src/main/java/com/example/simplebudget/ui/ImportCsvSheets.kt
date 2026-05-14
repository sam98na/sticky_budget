package com.example.simplebudget.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.simplebudget.data.model.BudgetCategory
import com.example.simplebudget.data.model.BudgetSubcategory
import com.example.simplebudget.data.model.CategoryEntity
import com.example.simplebudget.data.model.LogEntity
import com.example.simplebudget.data.model.MonthlyExpenseEntity
import com.example.simplebudget.data.model.SubcategoryEntity
import com.example.simplebudget.util.parseCsvLine
import java.time.LocalDate

private fun resolveSubForImport(
    catName: String,
    subName: String,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>
): BudgetSubcategory? {
    val cat = categories.firstOrNull { it.name == catName } ?: return null
    return subcategories.firstOrNull { it.parentId == cat.id && it.name == subName }
}

private fun parseLogsFromCsv(
    lines: Sequence<String>,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>
): Pair<List<LogEntity>, Int> {
    val out = mutableListOf<LogEntity>()
    var unmatched = 0
    lines.drop(1).forEach { line ->
        if (line.isBlank()) return@forEach
        val cols = parseCsvLine(line)
        if (cols.size < 4) return@forEach
        val date = runCatching { LocalDate.parse(cols[0].trim()) }.getOrNull() ?: return@forEach
        val catName = cols[1].trim()
        val subName = cols[2].trim()
        val amount = cols[3].trim().toDoubleOrNull() ?: return@forEach
        val note = cols.getOrNull(4)?.trim()?.removeSurrounding("\"") ?: ""
        val sub = resolveSubForImport(catName, subName, categories, subcategories)
        if (sub == null) unmatched++
        val ts = System.currentTimeMillis()
        out.add(
            LogEntity(
                dateEpochDay = date.toEpochDay(),
                subcategoryId = sub?.id ?: 0L,
                subcategoryName = subName,
                colorValue = sub?.color?.value?.toLong() ?: 0L,
                amount = amount,
                note = note,
                createdAt = ts
            )
        )
    }
    return out to unmatched
}

internal data class ParsedMetadataImport(
    val categories: List<CategoryEntity>,
    val subcategories: List<SubcategoryEntity>,
    val monthlyExpenses: List<MonthlyExpenseEntity>,
    val dailyIncome: Double
)

/** Compose-packed [androidx.compose.ui.graphics.Color.value] as CSV hex; legacy ≤8 nibbles = plain ARGB. */
private fun composeColorPackedULongFromMetadataHex(raw: String): ULong? {
    val trimmed = raw.trim().removePrefix("#")
    if (trimmed.isEmpty()) return null
    val u = trimmed.toULongOrNull(16) ?: return null
    return if (trimmed.length <= 8) (u and 0xFFFF_FFFFUL) shl 32 else u
}

internal fun parseMetadataCsvLines(lines: Sequence<String>): ParsedMetadataImport {
    val cats = mutableListOf<CategoryEntity>()
    val subs = mutableListOf<SubcategoryEntity>()
    val monthlyExpsList = mutableListOf<MonthlyExpenseEntity>()
    var income = 0.0
    var nextCategoryOrder = 0
    val nextSubOrderByParent = mutableMapOf<Long, Int>()
    lines.drop(1).forEach { line ->
        if (line.isBlank()) return@forEach
        val cols = parseCsvLine(line)
        if (cols.isEmpty()) return@forEach
        when (cols[0].trim().removePrefix("\uFEFF")) {
            "category" -> {
                val id = cols.getOrNull(1)?.trim()?.toLongOrNull() ?: return@forEach
                val name = cols.getOrNull(3)?.trim() ?: return@forEach
                val hex = cols.getOrNull(4)?.trim() ?: return@forEach
                val packed = composeColorPackedULongFromMetadataHex(hex) ?: return@forEach
                cats.add(CategoryEntity(id, name, packed.toLong(), sortOrder = nextCategoryOrder++))
            }
            "subcategory" -> {
                val id = cols.getOrNull(1)?.trim()?.toLongOrNull() ?: return@forEach
                val parentId = cols.getOrNull(2)?.trim()?.toLongOrNull() ?: return@forEach
                val name = cols.getOrNull(3)?.trim() ?: return@forEach
                val hex = cols.getOrNull(4)?.trim() ?: return@forEach
                val packed = composeColorPackedULongFromMetadataHex(hex) ?: return@forEach
                val o = nextSubOrderByParent.getOrDefault(parentId, 0)
                nextSubOrderByParent[parentId] = o + 1
                subs.add(SubcategoryEntity(id, parentId, name, packed.toLong(), sortOrder = o))
            }
            "setting" -> {
                val key = cols.getOrNull(3)?.trim() ?: return@forEach
                val value = cols.getOrNull(5)?.trim() ?: ""
                when (key) {
                    "daily_income" -> income = value.toDoubleOrNull() ?: 0.0
                }
            }
            "monthly_expense" -> {
                val id = cols.getOrNull(1)?.trim()?.toLongOrNull() ?: return@forEach
                val expLabel = cols.getOrNull(4)?.trim() ?: return@forEach
                val expAmount = cols.getOrNull(5)?.trim()?.toDoubleOrNull() ?: return@forEach
                monthlyExpsList.add(
                    MonthlyExpenseEntity(
                        id = id,
                        label = expLabel,
                        amount = expAmount,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }
    return ParsedMetadataImport(cats, subs, monthlyExpsList, income)
}

private enum class ImportLogsPhase { PickFile, Preview }

@Composable
internal fun ImportLogsCsvSheet(
    vm: BudgetViewModel,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    onDismiss: () -> Unit,
    onImportComplete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var phase by remember { mutableStateOf(ImportLogsPhase.PickFile) }
    var stagedLogs by remember { mutableStateOf<List<LogEntity>>(emptyList()) }
    var unmatchedCount by remember { mutableIntStateOf(0) }
    var parseError by remember { mutableStateOf<String?>(null) }
    var importMessage by remember { mutableStateOf("") }
    val scroll = rememberScrollState()

    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        parseError = null
        importMessage = ""
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.useLines { lines ->
                val (parsed, unmatched) = parseLogsFromCsv(lines, categories, subcategories)
                stagedLogs = parsed
                unmatchedCount = unmatched
                phase = ImportLogsPhase.Preview
            }
        } catch (e: Exception) {
            parseError = e.message ?: "Parse failed"
        }
    }

    val summaryLines = remember(stagedLogs, categories, subcategories) {
        stagedLogs
            .groupBy { log ->
                val sub = subcategories.firstOrNull { it.id == log.subcategoryId }
                val cat = sub?.let { s -> categories.firstOrNull { it.id == s.parentId } }
                cat?.name ?: if (log.subcategoryId == 0L) "Unmatched subcategory" else "Unknown"
            }
            .entries
            .sortedBy { it.key.lowercase(java.util.Locale.getDefault()) }
            .map { (name, list) ->
                "$name: ${list.size} · ${formatMoney(list.sumOf { it.amount })}"
            }
    }

    ModalForm(title = "Import logs from CSV") {
        Column(modifier = Modifier.verticalScroll(scroll)) {
            when (phase) {
                ImportLogsPhase.PickFile -> {
                    Text(
                        text = "Choose a logs CSV exported from SimpleBudget. Existing logs will be replaced when you confirm.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
                    )
                    Button(
                        onClick = {
                            pickLauncher.launch(arrayOf("text/csv", "text/plain", "*/*"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LocalBudgetPalette.current.ink)
                    ) {
                        Text("Pick logs CSV", color = LocalBudgetPalette.current.paper)
                    }
                }
                ImportLogsPhase.Preview -> {
                    Text(
                        text = "${stagedLogs.size} purchase rows loaded.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalBudgetPalette.current.ink
                    )
                    if (unmatchedCount > 0) {
                        Text(
                            text = "$unmatchedCount row(s) did not match a category/subcategory in your budget — they will import as unmatched.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalBudgetPalette.current.balanceRed
                        )
                    }
                    Text(
                        text = "By category:",
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                    summaryLines.forEach { line ->
                        Text(text = line, style = MaterialTheme.typography.bodySmall, color = LocalBudgetPalette.current.ink)
                    }
                }
            }
            parseError?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = LocalBudgetPalette.current.balanceRed)
            }
            if (importMessage.isNotEmpty()) {
                Text(
                    text = importMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (importMessage.startsWith("Import failed")) LocalBudgetPalette.current.balanceRed else LocalBudgetPalette.current.balanceGreen
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = {
                        when {
                            importMessage == "Logs imported." -> onDismiss()
                            phase == ImportLogsPhase.Preview -> {
                                phase = ImportLogsPhase.PickFile
                                stagedLogs = emptyList()
                                parseError = null
                                importMessage = ""
                            }
                            else -> onDismiss()
                        }
                    },
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        when {
                            importMessage == "Logs imported." -> "Done"
                            phase == ImportLogsPhase.Preview -> "Back"
                            else -> "Cancel"
                        },
                        color = LocalBudgetPalette.current.ink
                    )
                }
                if (phase == ImportLogsPhase.Preview && importMessage != "Logs imported.") {
                    Button(
                        onClick = {
                            vm.importReplaceLogs(stagedLogs) {
                                importMessage = "Logs imported."
                            }
                        },
                        enabled = stagedLogs.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = LocalBudgetPalette.current.ink)
                    ) {
                        Text("Import logs", color = LocalBudgetPalette.current.paper)
                    }
                }
            }
        }
    }
}

private enum class ImportMetadataPhase { PickFile, Preview }

@Composable
internal fun ImportMetadataFromCsvSheet(
    vm: BudgetViewModel,
    onDismiss: () -> Unit,
    onImportComplete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var phase by remember { mutableStateOf(ImportMetadataPhase.PickFile) }
    var staged by remember { mutableStateOf<ParsedMetadataImport?>(null) }
    var parseError by remember { mutableStateOf<String?>(null) }
    var importMessage by remember { mutableStateOf("") }
    val scroll = rememberScrollState()

    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        parseError = null
        importMessage = ""
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.useLines { lines ->
                staged = parseMetadataCsvLines(lines)
                phase = ImportMetadataPhase.Preview
            }
        } catch (e: Exception) {
            parseError = e.message ?: "Parse failed"
        }
    }

    ModalForm(title = "Import metadata from CSV") {
        Column(modifier = Modifier.verticalScroll(scroll)) {
            when (phase) {
                ImportMetadataPhase.PickFile -> {
                    Text(
                        text = "Choose a metadata CSV. Categories, subcategories, monthly expenses, and daily income will be replaced. Purchase logs are not changed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
                    )
                    Button(
                        onClick = { pickLauncher.launch(arrayOf("text/csv", "text/plain", "*/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = LocalBudgetPalette.current.ink)
                    ) {
                        Text("Pick metadata CSV", color = LocalBudgetPalette.current.paper)
                    }
                }
                ImportMetadataPhase.Preview -> {
                    val s = staged
                    if (s != null) {
                        Text(
                            text = "${s.categories.size} categories · ${s.subcategories.size} subcategories · ${s.monthlyExpenses.size} monthly expenses",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalBudgetPalette.current.ink
                        )
                        Text(
                            text = "Daily income: ${formatMoney(s.dailyIncome)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalBudgetPalette.current.ink
                        )
                        HorizontalDivider(color = LocalBudgetPalette.current.ink.copy(alpha = 0.12f), thickness = 1.dp)
                        s.categories.sortedBy { it.name.lowercase(java.util.Locale.getDefault()) }.forEach { cat ->
                            val catColor = Color(cat.colorValue.toULong())
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .background(catColor, CircleShape)
                                        .border(1.dp, LocalBudgetPalette.current.ink, CircleShape)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(cat.name, fontWeight = FontWeight.Bold, color = LocalBudgetPalette.current.ink)
                            }
                            val subsForCat = s.subcategories.filter { it.parentId == cat.id }
                                .sortedBy { it.name.lowercase(java.util.Locale.getDefault()) }
                            subsForCat.forEach { sub ->
                                val subColor = Color(sub.colorValue.toULong())
                                Row(
                                    modifier = Modifier.padding(start = 22.dp, top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .background(subColor, CircleShape)
                                            .border(1.dp, LocalBudgetPalette.current.ink, CircleShape)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(sub.name, style = MaterialTheme.typography.bodyMedium, color = LocalBudgetPalette.current.ink)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
            parseError?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = LocalBudgetPalette.current.balanceRed)
            }
            if (importMessage.isNotEmpty()) {
                Text(
                    text = importMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (importMessage.startsWith("Import failed")) LocalBudgetPalette.current.balanceRed else LocalBudgetPalette.current.balanceGreen
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = {
                        when {
                            importMessage == "Metadata imported." ->
                                if (onImportComplete != null) onImportComplete() else onDismiss()
                            phase == ImportMetadataPhase.Preview -> {
                                phase = ImportMetadataPhase.PickFile
                                staged = null
                                parseError = null
                                importMessage = ""
                            }
                            else -> onDismiss()
                        }
                    },
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        when {
                            importMessage == "Metadata imported." -> "Done"
                            phase == ImportMetadataPhase.Preview -> "Back"
                            else -> "Cancel"
                        },
                        color = LocalBudgetPalette.current.ink
                    )
                }
                if (phase == ImportMetadataPhase.Preview && staged != null && importMessage != "Metadata imported.") {
                    Button(
                        onClick = {
                            val st = staged!!
                            vm.importReplaceMetadata(
                                categories = st.categories,
                                subcategories = st.subcategories,
                                monthlyExpenses = st.monthlyExpenses,
                                dailyIncome = st.dailyIncome
                            ) {
                                importMessage = "Metadata imported."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LocalBudgetPalette.current.ink)
                    ) {
                        Text("Import metadata", color = LocalBudgetPalette.current.paper)
                    }
                }
            }
        }
    }
}
