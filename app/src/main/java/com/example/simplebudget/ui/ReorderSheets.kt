package com.example.simplebudget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.simplebudget.data.model.BudgetCategory
import com.example.simplebudget.data.model.BudgetSubcategory
import kotlin.math.roundToInt

private enum class ReorderBurstHubScreen { Menu, Categories, Subcategories }

/** Y offset in px for one list slot (row + gap below). */
private fun reorderSlotHeightPx(density: Density, rowHeightDp: Dp, gapDp: Dp): Float =
    with(density) { rowHeightDp.toPx() + gapDp.toPx() }

private fun reorderRowYOffsetPx(
    index: Int,
    itemId: Long,
    draggingId: Long?,
    dragFromIndex: Int,
    dragOffsetY: Float,
    slotPx: Float,
    lastIndex: Int
): Int {
    if (draggingId == null || dragFromIndex < 0 || lastIndex < 0) return 0
    val targetIndex = (dragFromIndex + (dragOffsetY / slotPx).roundToInt()).coerceIn(0, lastIndex)
    return when {
        itemId == draggingId -> dragOffsetY.roundToInt()
        dragFromIndex < targetIndex && index in (dragFromIndex + 1)..targetIndex -> -slotPx.roundToInt()
        dragFromIndex > targetIndex && index in targetIndex until dragFromIndex -> slotPx.roundToInt()
        else -> 0
    }
}

private fun <T> SnapshotStateList<T>.moveElement(fromIndex: Int, toIndex: Int) {
    if (fromIndex == toIndex) return
    val elem = removeAt(fromIndex)
    val insertAt = if (toIndex > fromIndex) toIndex - 1 else toIndex
    add(insertAt, elem)
}

@Composable
internal fun ReorderBurstHubSheet(
    vm: BudgetViewModel,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    onDismiss: () -> Unit
) {
    var screen by remember { mutableStateOf(ReorderBurstHubScreen.Menu) }
    when (screen) {
        ReorderBurstHubScreen.Menu -> ModalForm(title = "Reorder") {
            Text(
                text = "Change the vertical order along the burst: list reads top-down (top = farthest from the main button). Long-press a row and drag.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
            )
            ReorderHubSubRow("Reorder categories") { screen = ReorderBurstHubScreen.Categories }
            ReorderHubSubRow("Reorder subcategories") { screen = ReorderBurstHubScreen.Subcategories }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                ) {
                    Text("Close", color = LocalBudgetPalette.current.ink)
                }
            }
        }
        ReorderBurstHubScreen.Categories ->
            ReorderCategoriesPane(
                categories = categories,
                onBack = { screen = ReorderBurstHubScreen.Menu },
                onSaveBurstOrder = { burstOrder ->
                    vm.setCategoryOrder(burstOrder)
                    screen = ReorderBurstHubScreen.Menu
                }
            )
        ReorderBurstHubScreen.Subcategories ->
            ReorderSubcategoriesPane(
                categories = categories,
                subcategories = subcategories,
                onBack = { screen = ReorderBurstHubScreen.Menu },
                onSaveBurstOrder = { parentId, burstOrder ->
                    vm.setSubcategoryOrder(parentId, burstOrder)
                    screen = ReorderBurstHubScreen.Menu
                }
            )
    }
}

@Composable
private fun ReorderHubSubRow(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, LocalBudgetPalette.current.ink.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .background(LocalBudgetPalette.current.paper, RoundedCornerShape(12.dp))
            .pointerInput(onClick) { detectTapGestures(onTap = { onClick() }) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalBudgetPalette.current.ink
        )
    }
}

private fun reorderRowHandleLabel(): String = "\u283F"

@Composable
private fun ReorderCategoriesPane(
    categories: List<BudgetCategory>,
    onBack: () -> Unit,
    onSaveBurstOrder: (List<Long>) -> Unit
) {
    val scroll = rememberScrollState()
    val orderKey = remember(categories) { categories.joinToString(",") { "${it.id}" } }
    val items: SnapshotStateList<BudgetCategory> = remember(orderKey) {
        categories.asReversed().toMutableStateList()
    }
    var draggingItemId by remember { mutableStateOf<Long?>(null) }
    var dragFromIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeight = 56.dp
    val rowGap = 8.dp
    val density = LocalDensity.current
    val slotPx = remember(density) { reorderSlotHeightPx(density, rowHeight, rowGap) }

    ModalForm(title = "Reorder categories") {
        if (categories.isEmpty()) {
            Text(
                "Add categories before reordering.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
            )
        } else {
            val lastIndex = items.lastIndex
            Column(Modifier.verticalScroll(scroll)) {
                items.forEachIndexed { index, cat ->
                    val yPx = reorderRowYOffsetPx(
                        index = index,
                        itemId = cat.id,
                        draggingId = draggingItemId,
                        dragFromIndex = dragFromIndex,
                        dragOffsetY = dragOffsetY,
                        slotPx = slotPx,
                        lastIndex = lastIndex
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .zIndex(if (cat.id == draggingItemId) 1f else 0f)
                            .offset { IntOffset(0, yPx) }
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                LocalBudgetPalette.current.ink.copy(
                                    alpha = if (cat.id == draggingItemId) 0.5f else 0.2f
                                ),
                                RoundedCornerShape(12.dp)
                            )
                            .background(LocalBudgetPalette.current.paper, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .pointerInput(cat.id, slotPx) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragFromIndex = items.indexOfFirst { it.id == cat.id }
                                        draggingItemId = cat.id
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (draggingItemId == cat.id) {
                                            dragOffsetY += dragAmount.y
                                        }
                                    },
                                    onDragEnd = {
                                        val li = items.lastIndex
                                        if (draggingItemId != null && dragFromIndex >= 0 && li >= 0) {
                                            val to = (dragFromIndex + (dragOffsetY / slotPx).roundToInt())
                                                .coerceIn(0, li)
                                            if (to != dragFromIndex) {
                                                items.moveElement(dragFromIndex, to)
                                            }
                                        }
                                        draggingItemId = null
                                        dragFromIndex = -1
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingItemId = null
                                        dragFromIndex = -1
                                        dragOffsetY = 0f
                                    }
                                )
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(cat.color, CircleShape)
                                .border(1.dp, LocalBudgetPalette.current.ink, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = cat.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalBudgetPalette.current.ink
                        )
                        Text(
                            text = reorderRowHandleLabel(),
                            style = MaterialTheme.typography.titleMedium,
                            color = LocalBudgetPalette.current.ink.copy(alpha = 0.45f),
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(rowGap))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
            ) {
                Text("Back", color = LocalBudgetPalette.current.ink)
            }
            TextButton(
                onClick = {
                    if (categories.isNotEmpty()) {
                        onSaveBurstOrder(items.asReversed().map { it.id })
                    } else {
                        onBack()
                    }
                },
                enabled = categories.isNotEmpty(),
                modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
            ) {
                Text("Done", color = LocalBudgetPalette.current.ink)
            }
        }
    }
}

@Composable
private fun ReorderSubcategoriesPane(
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    onBack: () -> Unit,
    onSaveBurstOrder: (Long, List<Long>) -> Unit
) {
    var selectedCatId by remember { mutableLongStateOf(categories.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(categories.joinToString(",") { "${it.id}" }) {
        if (categories.isNotEmpty()) {
            if (categories.none { it.id == selectedCatId }) {
                selectedCatId = categories.first().id
            }
        }
    }
    var menuOpen by remember { mutableStateOf(false) }

    val filtered = remember(selectedCatId, subcategories) {
        subcategories.filter { it.parentId == selectedCatId }
    }
    val orderKey = remember(selectedCatId, filtered) {
        "$selectedCatId|" + filtered.joinToString(",") { "${it.id}" }
    }
    val items: SnapshotStateList<BudgetSubcategory> = remember(orderKey) {
        filtered.asReversed().toMutableStateList()
    }

    val scroll = rememberScrollState()
    var draggingItemId by remember { mutableStateOf<Long?>(null) }
    var dragFromIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeight = 56.dp
    val rowGap = 8.dp
    val density = LocalDensity.current
    val slotPx = remember(density) { reorderSlotHeightPx(density, rowHeight, rowGap) }

    ModalForm(title = "Reorder subcategories") {
        if (categories.isEmpty()) {
            Text(
                "Add categories before reordering subcategories.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
            )
        } else {
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelMedium,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
            )
            Box {
                TextButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(12.dp)),
                    enabled = categories.isNotEmpty()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = categories.firstOrNull { it.id == selectedCatId }?.name ?: "Select",
                            color = LocalBudgetPalette.current.ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = LocalBudgetPalette.current.ink,
                            modifier = Modifier
                                .graphicsLayer { rotationZ = if (menuOpen) 180f else 0f }
                                .padding(start = 4.dp, end = 4.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name) },
                            onClick = {
                                selectedCatId = cat.id
                                menuOpen = false
                            }
                        )
                    }
                }
            }
        }

        if (categories.isNotEmpty() && filtered.isEmpty()) {
            Text(
                "No subcategories for this category yet.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
            )
        }

        if (filtered.isNotEmpty()) {
            val lastIndex = items.lastIndex
            Column(Modifier.verticalScroll(scroll)) {
                items.forEachIndexed { index, sub ->
                    val yPx = reorderRowYOffsetPx(
                        index = index,
                        itemId = sub.id,
                        draggingId = draggingItemId,
                        dragFromIndex = dragFromIndex,
                        dragOffsetY = dragOffsetY,
                        slotPx = slotPx,
                        lastIndex = lastIndex
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .zIndex(if (sub.id == draggingItemId) 1f else 0f)
                            .offset { IntOffset(0, yPx) }
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                LocalBudgetPalette.current.ink.copy(
                                    alpha = if (sub.id == draggingItemId) 0.5f else 0.2f
                                ),
                                RoundedCornerShape(12.dp)
                            )
                            .background(LocalBudgetPalette.current.paper, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .pointerInput(sub.id, slotPx) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragFromIndex = items.indexOfFirst { it.id == sub.id }
                                        draggingItemId = sub.id
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (draggingItemId == sub.id) {
                                            dragOffsetY += dragAmount.y
                                        }
                                    },
                                    onDragEnd = {
                                        val li = items.lastIndex
                                        if (draggingItemId != null && dragFromIndex >= 0 && li >= 0) {
                                            val to = (dragFromIndex + (dragOffsetY / slotPx).roundToInt())
                                                .coerceIn(0, li)
                                            if (to != dragFromIndex) {
                                                items.moveElement(dragFromIndex, to)
                                            }
                                        }
                                        draggingItemId = null
                                        dragFromIndex = -1
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingItemId = null
                                        dragFromIndex = -1
                                        dragOffsetY = 0f
                                    }
                                )
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(sub.color, CircleShape)
                                .border(1.dp, LocalBudgetPalette.current.ink, CircleShape)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = sub.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = LocalBudgetPalette.current.ink
                        )
                        Text(
                            text = reorderRowHandleLabel(),
                            style = MaterialTheme.typography.titleMedium,
                            color = LocalBudgetPalette.current.ink.copy(alpha = 0.45f),
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(rowGap))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
            ) {
                Text("Back", color = LocalBudgetPalette.current.ink)
            }
            TextButton(
                onClick = {
                    when {
                        filtered.isNotEmpty() ->
                            onSaveBurstOrder(selectedCatId, items.asReversed().map { it.id })
                        else -> onBack()
                    }
                },
                modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
            ) {
                Text("Done", color = LocalBudgetPalette.current.ink)
            }
        }
    }
}
