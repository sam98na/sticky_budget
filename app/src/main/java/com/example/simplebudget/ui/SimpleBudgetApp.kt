package com.example.simplebudget.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.simplebudget.data.model.BudgetCategory
import com.example.simplebudget.data.model.BudgetLog
import com.example.simplebudget.data.model.BudgetSubcategory
import com.example.simplebudget.data.model.MonthlyExpenseEntity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.simplebudget.ui.theme.AppearanceMode
import com.example.simplebudget.ui.theme.SimpleBudgetTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.hypot

private val pstZone: ZoneId = ZoneId.of("America/Los_Angeles")

private fun todayPst(): LocalDate = LocalDate.now(pstZone)

private enum class HomeModal {
    MainMenu,
    // Categories group
    AddCategories, RemoveCategoryOrSub, ReorderBurstItems,
    // Monthly expense group
    MonthlyExpense, ViewMonthlyExpenses,
    ExportCsvsHub,
    ImportCsvsHub,
    // Standalone
    IncomePerDay, LogPurchase, HistoricalData
}

private enum class BurstPhase { Idle, Categories, SubCategories }

private enum class CategoryFormMode { Category, Subcategory }

/** Allows optional leading `-` for refunds / reimbursement lines. */
private fun isValidPurchaseLogAmount(parsed: Double?): Boolean =
    parsed != null && parsed.isFinite() && parsed != 0.0

private fun filterPurchaseAmountInput(raw: String): String {
    val trimmedLeading = raw.trimStart()
    val negative = trimmedLeading.startsWith('-')
    val body = if (negative) trimmedLeading.drop(1) else trimmedLeading
    var dot = false
    val digits = buildString(body.length) {
        for (ch in body) {
            when {
                ch.isDigit() -> append(ch)
                ch == '.' && !dot -> {
                    dot = true
                    append('.')
                }
            }
        }
    }
    return if (negative) "-$digits" else digits
}

// Saturated, basic-color-picker palette (no pastels). The app's "main" button is red;
// every other button picks from this palette. These are the kinds of colors a user
// would see in any standard color picker.
private val pickerRed = Color(0xFFFF1744)
private val pickerOrange = Color(0xFFFF6D00)
private val pickerYellow = Color(0xFFFFD600)
private val pickerGreen = Color(0xFF00C853)
private val pickerCyan = Color(0xFF00B0FF)
private val pickerBlue = Color(0xFF2962FF)
private val pickerPurple = Color(0xFFAA00FF)
private val pickerPink = Color(0xFFF50057)

/** ~15 curated swatches spanning major hues; "+" opens custom HSV picker. */
private val materialPaletteSwatches = listOf(
    pickerRed,
    pickerOrange,
    Color(0xFFFFB300), // amber / gold
    pickerYellow,
    Color(0xFFCDDC39), // lime
    pickerGreen,
    Color(0xFF00897B), // teal
    pickerCyan,
    pickerBlue,
    Color(0xFF3949AB), // indigo
    pickerPurple,
    pickerPink,
    Color(0xFF6D4C41), // brown
    Color(0xFF78909C), // blue-grey
    Color(0xFF37474F) // slate
).distinct()

private val mainButtonColor = pickerRed

private data class CategoryLayout(
    val bubbleSize: Dp,
    val positions: List<Pair<Dp, Dp>>
)

/**
 * Positions [count] buttons in a vertical column centred on the pivot Y.
 * All x-offsets are 0 â€” buttons land exactly at whatever pivot X is passed
 * to the burst layer or hover math.  Y-offsets are evenly spaced and sized
 * to fit within [screenHeightDp] minus [marginDp] on each side.
 */
private fun arrangeVerticalColumn(
    count: Int,
    screenHeightDp: Float,
    centerYDp: Float,
    marginDp: Float = 14f
): CategoryLayout {
    if (count <= 0) return CategoryLayout(78f.dp, emptyList())
    val available = screenHeightDp - 2f * marginDp
    // Pick bubble size that keeps the column on-screen.
    val bubbleDp = when {
        count <= 8 -> 78f
        count <= 12 -> 60f
        else -> 48f
    }
    val minSpacing = 8f
    val rawSpacing = if (count > 1)
        ((available - bubbleDp * count) / (count - 1)).coerceIn(minSpacing, 24f)
    else
        0f
    val step = bubbleDp + rawSpacing
    val totalHeight = bubbleDp + step * (count - 1)
    // startY is the y-offset of the first button centre from the pivot.
    val startY = -(totalHeight / 2f) + bubbleDp / 2f
    return CategoryLayout(
        bubbleSize = bubbleDp.dp,
        positions = List(count) { i -> 0f.dp to (startY + step * i).dp }
    )
}

/**
 * Positions [count] buttons in a vertical column above the pivot, stacking upward.
 * All x-offsets are 0; y-offsets are negative (above the bottom bar edge).
 */
private fun arrangeUpwardColumn(
    count: Int,
    bubbleSizeDp: Float = 78f,
    spacingDp: Float = 14f
): CategoryLayout {
    if (count <= 0) return CategoryLayout(bubbleSizeDp.dp, emptyList())
    val step = bubbleSizeDp + spacingDp
    return CategoryLayout(
        bubbleSize = bubbleSizeDp.dp,
        positions = List(count) { i -> 0f.dp to (-(step * (i + 1))).dp }
    )
}

/**
 * Returns a per-button fraction [0,1] from the shared [overall] fraction,
 * staggered so button [index] starts its travel after the previous one has
 * already moved [staggerOffset] of the total distance.
 */
private fun staggerFrac(index: Int, overall: Float, staggerOffset: Float = 0.18f): Float {
    val start = index * staggerOffset
    return ((overall - start) / (1f - start + 0.001f)).coerceIn(0f, 1f)
}

@Composable
fun SimpleBudgetApp(modifier: Modifier = Modifier) {
    val vm: BudgetViewModel = viewModel()
    val appearanceMode by vm.appearanceMode.collectAsState()

    SimpleBudgetTheme(appearanceMode = appearanceMode, dynamicColor = false) {
    val categories by vm.categories.collectAsState()
    val subcategories by vm.subcategories.collectAsState()
    val logs by vm.logs.collectAsState()
    val dailyIncome by vm.dailyIncome.collectAsState()
    val monthlyExpenseTotal by vm.monthlyExpenseTotal.collectAsState()
    val monthlyExpenses by vm.monthlyExpenses.collectAsState()
    val leftHandedBurst by vm.leftHandedBurst.collectAsState()

    val todayState = remember { mutableStateOf(todayPst()) }
    val currentDateState = remember { mutableStateOf(todayState.value) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val newT = todayPst()
                val oldT = todayState.value
                if (newT != oldT) {
                    todayState.value = newT
                    if (currentDateState.value == oldT) {
                        currentDateState.value = newT
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val now = ZonedDateTime.now(pstZone)
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(pstZone)
            val ms = Duration.between(now.toInstant(), nextMidnight.toInstant()).toMillis()
            delay(ms.coerceAtLeast(1000L))
            val newT = todayPst()
            val oldT = todayState.value
            if (newT != oldT) {
                todayState.value = newT
                if (currentDateState.value == oldT) {
                    currentDateState.value = newT
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = LocalBudgetPalette.current.paper
    ) {
        ScrollRoot(
            dailyIncome = dailyIncome,
            monthlyExpenseTotal = monthlyExpenseTotal,
            categories = categories,
            subcategories = subcategories,
            logs = logs,
            today = todayState.value,
            currentDate = currentDateState.value,
            leftHandedBurst = leftHandedBurst,
            onSetLeftHandedBurst = { vm.setLeftHandedBurst(it) },
            appearanceMode = appearanceMode,
            onSetAppearance = { vm.setAppearanceMode(it) },
            onSetDailyIncome = { vm.setDailyIncome(it) },
            onAddMonthlyExpense = { label, amount -> vm.addMonthlyExpense(label, amount) },
            onAddCategory = { name, color -> vm.addCategory(name, color) },
            onAddSubcategory = { parentId, name, color -> vm.addSubcategory(parentId, name, color) },
            onRemoveCategory = { vm.removeCategory(it) },
            onRemoveSubcategory = { vm.removeSubcategory(it) },
            onAddLog = { sub, date, amount, note -> vm.addLog(sub, date, amount, note) },
            onSetCurrentDate = { currentDateState.value = it },
            monthlyExpenses = monthlyExpenses,
            vm = vm
        )
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScrollRoot(
    dailyIncome: Double,
    monthlyExpenseTotal: Double,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    logs: List<BudgetLog>,
    monthlyExpenses: List<MonthlyExpenseEntity>,
    today: LocalDate,
    currentDate: LocalDate,
    leftHandedBurst: Boolean,
    onSetLeftHandedBurst: (Boolean) -> Unit,
    appearanceMode: AppearanceMode,
    onSetAppearance: (AppearanceMode) -> Unit,
    onSetDailyIncome: (Double) -> Unit,
    onAddMonthlyExpense: (String, Double) -> Unit,
    onAddCategory: (String, Color) -> Unit,
    onAddSubcategory: (Long, String, Color) -> Unit,
    onRemoveCategory: (Long) -> Unit,
    onRemoveSubcategory: (Long) -> Unit,
    onAddLog: (BudgetSubcategory, LocalDate, Double, String) -> Unit,
    onSetCurrentDate: (LocalDate) -> Unit,
    vm: BudgetViewModel
) {
    val configuration = LocalConfiguration.current
    val screenHeightDp = configuration.screenHeightDp.dp
    val screenWidthDp = configuration.screenWidthDp.dp

    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    var modal by remember { mutableStateOf<HomeModal?>(null) }
    var logPurchaseSub by remember { mutableStateOf<BudgetSubcategory?>(null) }
    var showCalendar by remember { mutableStateOf(false) }
    var showNoCategoriesModal by remember { mutableStateOf(false) }
    var categoryPendingRemoval by remember { mutableStateOf<BudgetCategory?>(null) }
    var selectedLogId by remember { mutableStateOf<Long?>(null) }
    var editingLog by remember { mutableStateOf<BudgetLog?>(null) }

    var burstPhase by remember { mutableStateOf(BurstPhase.Idle) }
    var selectedCategory by remember { mutableStateOf<BudgetCategory?>(null) }

    val mainButtonSize = 96.dp
    val bottomBarHeight = 112.dp
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues()
        .calculateBottomPadding().coerceAtLeast(48.dp)
    val bottomBarTotalHeight = bottomBarHeight + navBarPadding

    val expandBurstTowardNegativeX = !leftHandedBurst

    val transitionFraction by remember {
        derivedStateOf {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
        }
    }

    val edgeInset = 14.dp
    val catColumnXDp =
        if (expandBurstTowardNegativeX)
            screenWidthDp - edgeInset - mainButtonSize / 2
        else
            edgeInset + mainButtonSize / 2

    val catColumnYDp = screenHeightDp - bottomBarTotalHeight

    val categoryLayout = remember(categories.size) {
        arrangeUpwardColumn(count = categories.size)
    }

    val subColumnXDp = screenWidthDp / 2
    val subColumnYDp = catColumnYDp

    // Home page always reflects today regardless of date navigated in logs.
    val daysInTodayMonth = today.lengthOfMonth()
    val monthlyPerDayHome = if (daysInTodayMonth > 0) monthlyExpenseTotal / daysInTodayMonth else 0.0
    val purchasesForToday = remember(logs, today) {
        logs.filter { it.date == today }.sumOf { it.amount }
    }
    val netForHome = baseIncomeForLocalDate(dailyIncome, today) -
        monthlyPerDayHome -
        purchasesForToday

    val currentMonth = YearMonth.from(today)
    val allPurchasesThisMonth = remember(logs, currentMonth) {
        logs.filter { YearMonth.from(it.date) == currentMonth }.sumOf { it.amount }
    }
    val incomeMonthToDate = remember(today, dailyIncome) {
        baseIncomeFromMonthStartThrough(dailyIncome, today)
    }
    val recurringThroughToday = monthlyPerDayHome * today.dayOfMonth
    val netThisMonth = incomeMonthToDate -
        recurringThroughToday -
        allPurchasesThisMonth
    val monthName = today.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())

    // Logs page reflects the currently selected date.
    val daysInMonth = currentDate.lengthOfMonth()
    val monthlyPerDay = if (daysInMonth > 0) monthlyExpenseTotal / daysInMonth else 0.0
    val purchasesForCurrentDate = remember(logs, currentDate) {
        logs.filter { it.date == currentDate }.sumOf { it.amount }
    }
    val logsForCurrentDate = remember(logs, currentDate) {
        logs.filter { it.date == currentDate }.sortedByDescending { it.createdAt }
    }
    val netToday = baseIncomeForLocalDate(dailyIncome, currentDate) -
        monthlyPerDay -
        purchasesForCurrentDate

    val isDateShifted = currentDate != today

    // Reset to today whenever the pager settles.
    LaunchedEffect(pagerState.settledPage) {
        onSetCurrentDate(today)
    }

    val burstExpandTween = tween<Float>(durationMillis = 260, easing = FastOutSlowInEasing)

    val expandFraction by animateFloatAsState(
        targetValue = if (burstPhase != BurstPhase.Idle) 1f else 0f,
        animationSpec = burstExpandTween,
        label = "burstExpand"
    )
    val subExpandFraction by animateFloatAsState(
        targetValue = if (burstPhase == BurstPhase.SubCategories) 1f else 0f,
        animationSpec = burstExpandTween,
        label = "subBurstExpand"
    )

    LaunchedEffect(burstPhase, selectedCategory?.id, subExpandFraction) {
        if (
            burstPhase == BurstPhase.Categories &&
            selectedCategory != null &&
            subExpandFraction <= 0.03f
        ) {
            selectedCategory = null
        }
    }

    val homeContentAlpha = ((1f - transitionFraction * 1.4f).coerceIn(0f, 1f)) *
        (1f - expandFraction).coerceIn(0f, 1f)
    val dayContentAlpha = transitionFraction.coerceIn(0f, 1f) *
        (1f - expandFraction).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = bottomBarTotalHeight),
            userScrollEnabled = burstPhase == BurstPhase.Idle
        ) { page ->
            when (page) {
                0 -> HomePane(
                    contentAlpha = homeContentAlpha,
                    today = today,
                    netToday = netForHome,
                    netThisMonth = netThisMonth,
                    monthName = monthName,
                    incomeToday = baseIncomeForLocalDate(dailyIncome, today),
                    monthlyPerDayHome = monthlyPerDayHome,
                    purchasesForToday = purchasesForToday
                )

                1 -> DayDetailsPane(
                    contentAlpha = dayContentAlpha,
                    today = today,
                    currentDate = currentDate,
                    categories = categories,
                    subcategories = subcategories,
                    logs = logsForCurrentDate,
                    incomeForDate = baseIncomeForLocalDate(dailyIncome, currentDate),
                    monthlyPerDay = monthlyPerDay,
                    purchasesForCurrentDate = purchasesForCurrentDate,
                    netToday = netToday,
                    selectedLogId = selectedLogId,
                    onPrevDay = { onSetCurrentDate(currentDate.minusDays(1)) },
                    onNextDay = { onSetCurrentDate(currentDate.plusDays(1)) },
                    onTapDate = { showCalendar = true },
                    onRevertToToday = { onSetCurrentDate(today) },
                    onSwipeUp = {
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                    },
                    onSelectLog = { id ->
                        selectedLogId = if (selectedLogId == id) null else id
                    },
                    onOpenEditLog = { log ->
                        selectedLogId = null
                        editingLog = log
                    }
                )
            }
        }

        BurstLayer(
            modifier = Modifier.fillMaxSize(),
            categories = categories,
            subcategories = subcategories,
            categoryLayout = categoryLayout,
            subColumnX = subColumnXDp,
            subColumnY = subColumnYDp,
            burstPhase = burstPhase,
            selectedCategory = selectedCategory,
            leftHandedBurst = leftHandedBurst,
            expandFraction = expandFraction,
            subExpandFraction = subExpandFraction,
            trailOriginX = catColumnXDp,
            trailOriginY = catColumnYDp,
            catColumnX = catColumnXDp,
            catColumnY = catColumnYDp,
            screenHeightDp = screenHeightDp - bottomBarTotalHeight,
            mainButtonRadiusDp = mainButtonSize / 2,
            onCategoryTap = { cat ->
                if (burstPhase == BurstPhase.SubCategories && cat.id == selectedCategory?.id) {
                    burstPhase = BurstPhase.Categories
                } else {
                    selectedCategory = cat
                    burstPhase = BurstPhase.SubCategories
                }
            },
            onSubTap = { sub ->
                logPurchaseSub = sub
                modal = HomeModal.LogPurchase
                burstPhase = BurstPhase.Idle
                selectedCategory = null
            },
            onBackgroundTap = {
                burstPhase = BurstPhase.Idle
                selectedCategory = null
            }
        )

        BottomBar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            leftHandedBurst = leftHandedBurst,
            transitionFraction = transitionFraction,
            burstPhase = burstPhase,
            isDateShifted = isDateShifted,
            onSettingsTap = { modal = HomeModal.MainMenu },
            onMainButtonTap = {
                when (burstPhase) {
                    BurstPhase.Idle -> {
                        if (categories.isEmpty()) {
                            showNoCategoriesModal = true
                        } else {
                            burstPhase = BurstPhase.Categories
                        }
                    }
                    else -> {
                        burstPhase = BurstPhase.Idle
                        selectedCategory = null
                    }
                }
            },
            onNavigateHome = {
                coroutineScope.launch { pagerState.animateScrollToPage(0) }
            },
            onNavigateToLogs = {
                coroutineScope.launch { pagerState.animateScrollToPage(1) }
            },
            bottomBarHeight = bottomBarHeight,
            navBarPadding = navBarPadding
        )

        if (modal != null) {
            ModalBottomSheet(
                onDismissRequest = {
                    modal = null
                    logPurchaseSub = null
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = LocalBudgetPalette.current.paper
            ) {
                when (modal) {
                    HomeModal.MainMenu -> SettingsSheet(
                        leftHandedBurst = leftHandedBurst,
                        onSetLeftHandedBurst = onSetLeftHandedBurst,
                        appearanceMode = appearanceMode,
                        onSetAppearance = onSetAppearance,
                        onDismiss = { modal = null },
                        onSelect = { selected -> modal = selected }
                    )

                    HomeModal.MonthlyExpense -> MonthlyExpenseForm(
                        onCancel = { modal = null },
                        onSave = { label, amount ->
                            onAddMonthlyExpense(label, amount)
                            modal = null
                        }
                    )

                    HomeModal.ViewMonthlyExpenses -> ViewMonthlyExpensesSheet(
                        expenses = monthlyExpenses,
                        onDismiss = { modal = null },
                        onUpdate = { id, label, amount -> vm.updateMonthlyExpense(id, label, amount) },
                        onDelete = { id -> vm.removeMonthlyExpense(id) }
                    )

                    HomeModal.AddCategories -> AddCategoryOrSubForm(
                        categories = categories,
                        onCancel = { modal = null },
                        onSaveCategory = { name, color ->
                            onAddCategory(name, color)
                            modal = null
                        },
                        onSaveSubcategory = { parentId, name, color ->
                            onAddSubcategory(parentId, name, color)
                            modal = null
                        }
                    )

                    HomeModal.IncomePerDay -> IncomePerDayForm(
                        initial = dailyIncome,
                        onCancel = { modal = null },
                        onSave = {
                            onSetDailyIncome(it)
                            modal = null
                        }
                    )

                    HomeModal.RemoveCategoryOrSub -> RemoveCategoryOrSubSheet(
                        categories = categories,
                        subcategories = subcategories,
                        onCancel = { modal = null },
                        onPickRemoveCategory = { cat ->
                            categoryPendingRemoval = cat
                            modal = null
                        },
                        onRemoveSubcategory = { subId ->
                            onRemoveSubcategory(subId)
                            modal = null
                        }
                    )

                    HomeModal.ExportCsvsHub -> ExportCsvsHubSheet(
                        logs = logs,
                        categories = categories,
                        subcategories = subcategories,
                        dailyIncome = dailyIncome,
                        monthlyExpenses = monthlyExpenses,
                        onCancel = { modal = null }
                    )

                    HomeModal.ImportCsvsHub -> ImportCsvsHubSheet(
                        vm = vm,
                        categories = categories,
                        subcategories = subcategories,
                        onClose = { modal = null }
                    )

                    HomeModal.ReorderBurstItems -> ReorderBurstHubSheet(
                        vm = vm,
                        categories = categories,
                        subcategories = subcategories,
                        onDismiss = { modal = null }
                    )

                    HomeModal.HistoricalData -> HistoricalMonthlyDataSheet(
                        logs = logs,
                        dailyIncome = dailyIncome,
                        monthlyExpenseTotal = monthlyExpenseTotal,
                        today = today,
                        onDismiss = { modal = null }
                    )

                    HomeModal.LogPurchase -> {
                        val sub = logPurchaseSub
                        if (sub != null) {
                            LogPurchaseForm(
                                subcategory = sub,
                                onCancel = {
                                    modal = null
                                    logPurchaseSub = null
                                },
                                onSave = { amount, note ->
                                    onAddLog(sub, currentDate, amount, note)
                                    modal = null
                                    logPurchaseSub = null
                                }
                            )
                        }
                    }

                    null -> {}
                }
            }
        }

        editingLog?.let { log ->
            EditLogModal(
                log = log,
                onDismiss = { editingLog = null },
                onSave = { id, amount, note ->
                    vm.updateLog(id, amount, note)
                    editingLog = null
                },
                onDelete = { id ->
                    vm.deleteLog(id)
                    editingLog = null
                }
            )
        }

        categoryPendingRemoval?.let { cat ->
            AlertDialog(
                onDismissRequest = { categoryPendingRemoval = null },
                title = {
                    Text(
                        text = "Remove ${cat.name}?",
                        fontWeight = FontWeight.Bold,
                        color = LocalBudgetPalette.current.ink
                    )
                },
                text = {
                    val subCount = subcategories.count { it.parentId == cat.id }
                    Text(
                        text = if (subCount > 0)
                            "This will also remove $subCount subcategor${if (subCount == 1) "y" else "ies"} under it. This can't be undone."
                        else
                            "This can't be undone.",
                        color = LocalBudgetPalette.current.ink
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        onRemoveCategory(cat.id)
                        categoryPendingRemoval = null
                    }) {
                        Text("Remove", color = LocalBudgetPalette.current.balanceRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { categoryPendingRemoval = null }) {
                        Text("Cancel", color = LocalBudgetPalette.current.ink)
                    }
                },
                containerColor = LocalBudgetPalette.current.paper
            )
        }

        if (showCalendar) {
            CalendarDialog(
                initial = currentDate,
                today = today,
                onConfirm = { newDate ->
                    onSetCurrentDate(newDate)
                    showCalendar = false
                },
                onDismiss = { showCalendar = false }
            )
        }

        if (showNoCategoriesModal) {
            ModalBottomSheet(
                onDismissRequest = { showNoCategoriesModal = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = LocalBudgetPalette.current.paper
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "No categories yet",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalBudgetPalette.current.ink
                    )
                    Text(
                        "Add categories and subcategories in Settings before logging a purchase.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
                    )
                    TextButton(
                        onClick = { showNoCategoriesModal = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                    ) {
                        Text("Got it", color = LocalBudgetPalette.current.ink)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun HomePane(
    contentAlpha: Float,
    today: LocalDate,
    netToday: Double,
    netThisMonth: Double,
    monthName: String,
    incomeToday: Double,
    monthlyPerDayHome: Double,
    purchasesForToday: Double
) {
    val weekendIncome = isWeekend(today)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = contentAlpha }
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Your net total for today is",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.45f)
                )
                Text(
                    text = formatMoney(netToday),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (netToday >= 0) LocalBudgetPalette.current.balanceGreen else LocalBudgetPalette.current.balanceRed
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "For the month of $monthName, your net total is",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.45f)
                )
                Text(
                    text = formatMoney(netThisMonth),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (netThisMonth >= 0) LocalBudgetPalette.current.balanceGreen else LocalBudgetPalette.current.balanceRed
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Today's breakdown:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = LocalBudgetPalette.current.ink
                )
                val incomeAmountColor = when {
                    weekendIncome -> LocalBudgetPalette.current.balanceRed
                    incomeToday > 0 -> LocalBudgetPalette.current.balanceGreen
                    else -> LocalBudgetPalette.current.ink
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Income",
                        style = MaterialTheme.typography.titleSmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                    Text(
                        text = formatMoney(incomeToday),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = incomeAmountColor
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monthly expenses for today",
                        style = MaterialTheme.typography.titleSmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                    Text(
                        text = formatMoney(monthlyPerDayHome),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalBudgetPalette.current.balanceRed
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Purchases",
                        style = MaterialTheme.typography.titleSmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                    Text(
                        text = formatMoney(purchasesForToday),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalBudgetPalette.current.balanceRed
                    )
                }
            }
        }
    }
}

private fun logsGroupedByCategory(
    logs: List<BudgetLog>,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>
): List<Pair<BudgetCategory?, List<BudgetLog>>> {
    val map = logs.groupBy { log ->
        val sub = subcategories.firstOrNull { it.id == log.subcategoryId }
        sub?.let { s -> categories.firstOrNull { it.id == s.parentId } }
    }
    val known = map.entries
        .filter { it.key != null }
        .map { it.key!! to it.value }
        .sortedBy { it.first.name.lowercase(java.util.Locale.getDefault()) }
    val loose = map[null].orEmpty()
    return buildList {
        addAll(known)
        if (loose.isNotEmpty()) add(null to loose)
    }
}

@Composable
private fun DayDetailsPane(
    contentAlpha: Float,
    today: LocalDate,
    currentDate: LocalDate,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    logs: List<BudgetLog>,
    incomeForDate: Double,
    monthlyPerDay: Double,
    purchasesForCurrentDate: Double,
    netToday: Double,
    selectedLogId: Long?,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onTapDate: () -> Unit,
    onRevertToToday: () -> Unit,
    onSwipeUp: () -> Unit,
    onSelectLog: (Long) -> Unit,
    onOpenEditLog: (BudgetLog) -> Unit
) {
    val netFooterHeight = 132.dp
    val density = LocalDensity.current
    var horizDrag by remember { mutableFloatStateOf(0f) }
    val groupedLogs = remember(logs, categories, subcategories) {
        logsGroupedByCategory(logs, categories, subcategories)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = contentAlpha }
            .pointerInput(onPrevDay, onNextDay, today, currentDate) {
                val thresholdPx = with(density) { 60.dp.toPx() }
                detectHorizontalDragGestures(
                    onDragEnd = { horizDrag = 0f },
                    onDragCancel = { horizDrag = 0f }
                ) { _, dragAmount ->
                    horizDrag += dragAmount
                    if (horizDrag > thresholdPx) {
                        onPrevDay()
                        horizDrag = 0f
                    } else if (horizDrag < -thresholdPx && currentDate < today) {
                        onNextDay()
                        horizDrag = 0f
                    }
                }
            }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 196.dp,
                bottom = netFooterHeight + 16.dp,
                start = 24.dp,
                end = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (logs.isEmpty()) {
                item {
                    Text(
                        text = "No purchases logged for this day yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.55f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                }
            } else {
                groupedLogs.forEach { (category, bucket) ->
                    item(key = "cat_${category?.id ?: -1L}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = category?.name ?: "Uncategorized",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = LocalBudgetPalette.current.ink
                            )
                            Text(
                                text = "Subtotal: " + formatMoney(bucket.sumOf { it.amount }),
                                modifier = Modifier.padding(end = 14.dp),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
                            )
                        }
                    }
                    items(items = bucket, key = { it.id }) { log ->
                        LogRow(
                            log = log,
                            selected = log.id == selectedLogId,
                            onTap = {
                                if (selectedLogId == log.id) {
                                    onOpenEditLog(log)
                                } else {
                                    onSelectLog(log.id)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Visible home pill â€” full-width tap target to return to home page.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(44.dp)
                .background(LocalBudgetPalette.current.paper)
                .pointerInput(onSwipeUp) {
                    detectTapGestures(onTap = { onSwipeUp() })
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "â–²",
                style = MaterialTheme.typography.labelMedium,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.55f)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Home",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.55f)
            )
        }

        DatePickerStrip(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(LocalBudgetPalette.current.paper)
                .padding(top = 44.dp),
            today = today,
            currentDate = currentDate,
            onPrevDay = onPrevDay,
            onNextDay = onNextDay,
            onTapDate = onTapDate,
            onRevertToToday = onRevertToToday,
            canGoForward = currentDate < today
        )

        // Daily net + breakdown footer (income, recurring + purchases, divider, net).
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(LocalBudgetPalette.current.paper)
        ) {
            HorizontalDivider(color = LocalBudgetPalette.current.ink.copy(alpha = 0.12f), thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val weekend = isWeekend(currentDate)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Income",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                    Text(
                        text = formatMoney(incomeForDate),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            weekend -> LocalBudgetPalette.current.balanceRed
                            incomeForDate > 0 -> LocalBudgetPalette.current.balanceGreen
                            else -> LocalBudgetPalette.current.ink
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Monthly expenses (today)",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                    Text(
                        text = formatMoney(monthlyPerDay),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalBudgetPalette.current.balanceRed
                    )
                }
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.1f),
                    thickness = 1.dp
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily purchases",
                        style = MaterialTheme.typography.titleSmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                    Text(
                        text = formatMoney(purchasesForCurrentDate),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LocalBudgetPalette.current.balanceRed
                    )
                }
                HorizontalDivider(
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.16f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (currentDate == today) "Net today" else "Net on this date",
                        style = MaterialTheme.typography.titleSmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                    Text(
                        text = formatMoney(netToday),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (netToday >= 0) LocalBudgetPalette.current.balanceGreen else LocalBudgetPalette.current.balanceRed
                    )
                }
            }
        }
    }
}

@Composable
private fun DatePickerStrip(
    modifier: Modifier = Modifier,
    today: LocalDate,
    currentDate: LocalDate,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onTapDate: () -> Unit,
    onRevertToToday: () -> Unit,
    canGoForward: Boolean = currentDate < today
) {
    val formatter = remember { DateTimeFormatter.ofPattern("MM/dd/yyyy") }
    val notToday = currentDate != today
    val chevronColor = Color(0xFF888888)

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 56.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = currentDate.dayOfWeek.getDisplayName(
                    java.time.format.TextStyle.FULL,
                    java.util.Locale.getDefault()
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(4.dp))
            // Date row with calendar icon.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = currentDate.format(formatter),
                    modifier = Modifier
                        .pointerInput(Unit) { detectTapGestures(onTap = { onTapDate() }) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = LocalBudgetPalette.current.ink
                )
                IconButton(
                    onClick = onTapDate,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = "Pick date",
                        tint = LocalBudgetPalette.current.ink.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Buffer spacer.
            Spacer(Modifier.height(16.dp))

            // Back-to-today chip.
            Box(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                BackToCurrentDateChip(visible = notToday, onRevert = onRevertToToday)
            }
        }

        // Left chevron â€” always active (go to previous day).
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(48.dp)
                .pointerInput(onPrevDay) { detectTapGestures(onTap = { onPrevDay() }) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous day",
                tint = chevronColor.copy(alpha = 0.35f),
                modifier = Modifier.size(36.dp)
            )
        }

        // Right chevron â€” dimmed and inactive when already on today.
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(48.dp)
                .then(
                    if (canGoForward) Modifier.pointerInput(onNextDay) {
                        detectTapGestures(onTap = { onNextDay() })
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next day",
                tint = chevronColor.copy(alpha = if (canGoForward) 0.35f else 0.12f),
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
private fun LogRow(
    log: BudgetLog,
    selected: Boolean = false,
    onTap: () -> Unit = {}
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) LocalBudgetPalette.current.ink.copy(alpha = 0.07f) else Color.Transparent,
        animationSpec = tween(200),
        label = "logRowBg"
    )
    val borderColor = if (selected) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.ink.copy(alpha = 0.6f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(14.dp))
            .border(2.dp, borderColor, RoundedCornerShape(14.dp))
            .pointerInput(onTap) { detectTapGestures(onTap = { onTap() }) }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(log.color, CircleShape)
                    .border(1.dp, LocalBudgetPalette.current.ink, CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.subcategoryName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = LocalBudgetPalette.current.ink
                )
                if (log.note.isNotBlank()) {
                    Text(
                        text = log.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = formatMoney(log.amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = LocalBudgetPalette.current.ink
            )
        }
        if (selected) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tap again to edit",
                style = MaterialTheme.typography.labelSmall,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.45f),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
private fun BackToCurrentDateChip(
    visible: Boolean,
    onRevert: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fading by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible && !fading) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "backDateAlpha"
    )

    LaunchedEffect(fading) {
        if (fading) {
            delay(500)
            onRevert()
            fading = false
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(20.dp))
            .pointerInput(visible) {
                detectTapGestures(onTap = {
                    if (visible) fading = true
                })
            }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = "Back to current date",
            style = MaterialTheme.typography.labelMedium,
            color = LocalBudgetPalette.current.ink
        )
    }
}


// ============================================================================
// Minimalist ring buttons. Solid colored thick borders around white centers.
// Labels live on the border â€” white, bold, curved with the button, starting at
// 10 o'clock and reading clockwise.
// ============================================================================

private fun Color.lighten(amount: Float): Color =
    lerp(this, Color.White, amount.coerceIn(0f, 1f))

private fun Color.darken(amount: Float): Color =
    lerp(this, Color.Black, amount.coerceIn(0f, 1f))

/**
 * Default proportion of a ring button's diameter used for its colored border.
 * Tuned so the white core is still clearly the dominant shape.
 */
private const val RING_BORDER_FRACTION = 0.18f

private fun ringBorderWidth(buttonSize: Dp): Dp =
    (buttonSize * RING_BORDER_FRACTION).coerceAtLeast(8.dp)

/**
 * Draws [text] curved along an arc of radius [radius] centered at
 * (centerX, centerY). The path begins at [startAngleDegrees] (Android arc
 * convention: 0Â° = 3 o'clock, increasing clockwise) and sweeps clockwise.
 */
private fun DrawScope.drawCurvedLabel(
    text: String,
    centerX: Float,
    centerY: Float,
    radius: Float,
    startAngleDegrees: Float,
    color: Color,
    fontSizePx: Float
) {
    if (text.isEmpty() || fontSizePx <= 1f || radius <= 0f) return
    val androidPath = android.graphics.Path().apply {
        addArc(
            centerX - radius, centerY - radius,
            centerX + radius, centerY + radius,
            startAngleDegrees, 350f
        )
    }
    val paint = android.graphics.Paint().apply {
        this.color = color.toArgb()
        textSize = fontSizePx
        isAntiAlias = true
        typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.SANS_SERIF,
            android.graphics.Typeface.BOLD
        )
    }
    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.drawTextOnPath(text, androidPath, 0f, 0f, paint)
    }
}


/**
 * Single continuous stroke connector (no marching dashes â€” avoids shimmering
 * stripe effects that read like a gradient next to blurred buttons).
 */
private fun DrawScope.drawSolidTrail(
    sourceCenter: Offset,
    sourceRadius: Float,
    targetCenter: Offset,
    targetRadius: Float,
    strokeColor: Color,
    overallAlpha: Float,
    strokeWidthPx: Float
) {
    if (overallAlpha <= 0.01f) return
    val dx = targetCenter.x - sourceCenter.x
    val dy = targetCenter.y - sourceCenter.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (dist <= sourceRadius + targetRadius) return
    val ux = dx / dist
    val uy = dy / dist
    val start = Offset(
        x = sourceCenter.x + ux * sourceRadius,
        y = sourceCenter.y + uy * sourceRadius
    )
    val end = Offset(
        x = targetCenter.x - ux * targetRadius,
        y = targetCenter.y - uy * targetRadius
    )
    drawLine(
        color = strokeColor.copy(alpha = (strokeColor.alpha * overallAlpha).coerceIn(0f, 1f)),
        start = start,
        end = end,
        strokeWidth = strokeWidthPx,
        cap = StrokeCap.Round
    )
}

/**
 * Generic ring button used for the main button and category/sub buttons. White
 * core, solid colored border (no gradient), curved white label following the
 * border starting at 10 o'clock. Pure visual â€” no input handling.
 */
@Composable
private fun RingButton(
    label: String,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    pressed: Boolean = false,
    borderWidth: Dp = ringBorderWidth(size)
) {
    val drawColor = if (pressed) color.lighten(0.28f) else color
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val borderPx = borderWidth.toPx()
        val innerR = (r - borderPx).coerceAtLeast(0f)

        drawCircle(color = Color.Transparent, radius = innerR, center = center)
        drawCircle(
            color = drawColor,
            radius = r - borderPx / 2f,
            center = center,
            style = Stroke(width = borderPx)
        )

        if (label.isNotBlank()) {
            // Font size that reads cleanly on the border. The path radius is
            // chosen so the text band is vertically centered on the border â€”
            // text extends outward from the path's baseline.
            val fontSize = (borderPx * 0.78f).coerceAtLeast(10f)
            val textPathRadius = r - borderPx * 0.78f
            drawCurvedLabel(
                text = label,
                centerX = center.x,
                centerY = center.y,
                radius = textPathRadius,
                startAngleDegrees = 210f,
                color = Color.White,
                fontSizePx = fontSize
            )
        }
    }
}

/** Tap-only main button â€” lives in the BottomBar. */
@Composable
private fun MainCircleButton(
    modifier: Modifier = Modifier,
    size: Dp,
    burstPhase: BurstPhase,
    isDateShifted: Boolean,
    onTap: () -> Unit
) {
    var visualPressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (visualPressed) 0.94f else 1f,
        animationSpec = tween(120, easing = FastOutSlowInEasing),
        label = "mainPressScale"
    )
    val buttonColor by animateColorAsState(
        targetValue = if (isDateShifted) Color(0xFF5B9BD5) else mainButtonColor,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "mainBtnColor"
    )
    val buttonLabel = if (isDateShifted) "Log Purchase for this Date" else "Log Purchase"
    val ringPressed = visualPressed || burstPhase != BurstPhase.Idle

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .pointerInput(onTap) {
                detectTapGestures(
                    onPress = {
                        visualPressed = true
                        tryAwaitRelease()
                        visualPressed = false
                    },
                    onTap = { onTap() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        RingButton(
            label = buttonLabel,
            color = buttonColor,
            size = size,
            pressed = ringPressed,
            modifier = Modifier.fillMaxSize()
        )
        if (burstPhase != BurstPhase.Idle) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = buttonColor.lighten(if (ringPressed) 0.28f else 0f),
                modifier = Modifier.size(size * 0.26f)
            )
        }
    }
}

/** Persistent full-width bottom bar: [Settings icon] [nav hint] [MainCircleButton] */
@Composable
private fun BottomBar(
    modifier: Modifier = Modifier,
    leftHandedBurst: Boolean,
    transitionFraction: Float,
    burstPhase: BurstPhase,
    isDateShifted: Boolean,
    onSettingsTap: () -> Unit,
    onMainButtonTap: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateToLogs: () -> Unit,
    bottomBarHeight: Dp,
    navBarPadding: Dp
) {
    val mainButtonSize = 96.dp
    val isOnLogs = transitionFraction >= 0.5f

    Column(modifier = modifier) {
        HorizontalDivider(color = LocalBudgetPalette.current.ink.copy(alpha = 0.12f), thickness = 1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bottomBarHeight)
                .background(LocalBudgetPalette.current.paper)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            // Tappable navigation hint â€” center of bar.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .pointerInput(isOnLogs) {
                        detectTapGestures(onTap = {
                            if (isOnLogs) onNavigateHome() else onNavigateToLogs()
                        })
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                if (isOnLogs) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = null,
                        tint = LocalBudgetPalette.current.ink.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isOnLogs) Icons.Default.Home else Icons.Default.DateRange,
                        contentDescription = if (isOnLogs) "Go to home" else "Go to logs",
                        tint = LocalBudgetPalette.current.ink.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isOnLogs) "home" else "logs",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
                    )
                }
                if (!isOnLogs) {
                    Spacer(Modifier.height(2.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = LocalBudgetPalette.current.ink.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (leftHandedBurst) {
                MainCircleButton(
                    modifier = Modifier.align(Alignment.CenterStart),
                    size = mainButtonSize,
                    burstPhase = burstPhase,
                    isDateShifted = isDateShifted,
                    onTap = onMainButtonTap
                )
                IconButton(
                    onClick = onSettingsTap,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = LocalBudgetPalette.current.ink
                    )
                }
            } else {
                IconButton(
                    onClick = onSettingsTap,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = LocalBudgetPalette.current.ink
                    )
                }
                MainCircleButton(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    size = mainButtonSize,
                    burstPhase = burstPhase,
                    isDateShifted = isDateShifted,
                    onTap = onMainButtonTap
                )
            }
        }
        Spacer(modifier = Modifier.height(navBarPadding).background(LocalBudgetPalette.current.paper).fillMaxWidth())
    }
}

/**
 * Categories fan upward from the bottom bar (same side as main button).
 * Subcategories appear in a centred vertical column. Tap callbacks replace
 * the old hold-and-hover confirm logic.
 */
@Composable
private fun BurstLayer(
    modifier: Modifier = Modifier,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    categoryLayout: CategoryLayout,
    subColumnX: Dp,
    subColumnY: Dp,
    burstPhase: BurstPhase,
    selectedCategory: BudgetCategory?,
    leftHandedBurst: Boolean,
    expandFraction: Float,
    subExpandFraction: Float,
    trailOriginX: Dp,
    trailOriginY: Dp,
    catColumnX: Dp,
    catColumnY: Dp,
    screenHeightDp: Dp,
    mainButtonRadiusDp: Dp,
    onCategoryTap: (BudgetCategory) -> Unit,
    onSubTap: (BudgetSubcategory) -> Unit,
    onBackgroundTap: () -> Unit
) {
    val bubbleSize = categoryLayout.bubbleSize

    val subCats = remember(subcategories, selectedCategory?.id) {
        if (selectedCategory == null) emptyList()
        else subcategories.filter { it.parentId == selectedCategory.id }
    }
    val subLayout = remember(subCats.size) {
        arrangeUpwardColumn(count = subCats.size)
    }
    val subBubbleSize = subLayout.bubbleSize

    Box(modifier = modifier) {
        // Background tap collapses burst.
        if (burstPhase != BurstPhase.Idle) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(onBackgroundTap) {
                        detectTapGestures(onTap = { onBackgroundTap() })
                    }
            )
        }

        // Trail lines removed â€” buttons appear without connecting strokes.

        // Category RingButtons â€” staggered upward card-slide from catColumnY on catColumnX.
        categories.forEachIndexed { i, cat ->
            if (i !in categoryLayout.positions.indices) return@forEachIndexed
            val (_, catYRaw) = categoryLayout.positions[i]
            val frac = staggerFrac(i, expandFraction)
            val slideDelta =
                if (selectedCategory?.id == cat.id &&
                    (
                        burstPhase == BurstPhase.SubCategories ||
                            (burstPhase == BurstPhase.Categories && subExpandFraction > 0f)
                        )
                ) {
                    categoryLayout.positions[0].second - catYRaw
                } else {
                    0.dp
                }
            val catYRendered = catYRaw * frac + slideDelta * subExpandFraction
            val visibility = if (selectedCategory != null && cat.id != selectedCategory.id) {
                1f - subExpandFraction
            } else 1f
            val showCategoryChevron =
                burstPhase == BurstPhase.SubCategories && selectedCategory?.id == cat.id
            val chevronLeft = !leftHandedBurst
            BurstRingButton(
                label = cat.name,
                color = cat.color,
                size = bubbleSize,
                onTap = { onCategoryTap(cat) },
                centerIcon = if (showCategoryChevron) {
                    {
                        Icon(
                            imageVector = if (chevronLeft) {
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft
                            } else {
                                Icons.AutoMirrored.Filled.KeyboardArrowRight
                            },
                            contentDescription = null,
                            tint = cat.color.lighten(0.28f),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = catColumnX - bubbleSize / 2,
                        y = catColumnY - bubbleSize / 2 + catYRendered
                    )
                    .graphicsLayer { alpha = frac * visibility }
            )
        }

        // Sub RingButtons â€” staggered upward card-slide from subColumnY.
        if (burstPhase == BurstPhase.SubCategories && selectedCategory != null) {
            subCats.forEachIndexed { i, sub ->
                if (i !in subLayout.positions.indices) return@forEachIndexed
                val (_, sy) = subLayout.positions[i]
                val subFrac = staggerFrac(i, subExpandFraction)
                BurstRingButton(
                    label = sub.name,
                    color = sub.color,
                    size = subBubbleSize,
                    onTap = { onSubTap(sub) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(
                            x = subColumnX - subBubbleSize / 2,
                            y = subColumnY - subBubbleSize / 2 + sy * subFrac
                        )
                        .graphicsLayer { alpha = subFrac }
                )
            }
        }
    }
}


/** Ring button with built-in press-feedback, used for burst category/sub buttons. */
@Composable
private fun BurstRingButton(
    label: String,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    centerIcon: (@Composable () -> Unit)? = null
) {
    var visualPressed by remember { mutableStateOf(false) }
    val pressedVisual = visualPressed
    Box(
        modifier = modifier
            .size(size)
            .pointerInput(onTap) {
                detectTapGestures(
                    onPress = {
                        visualPressed = true
                        tryAwaitRelease()
                        visualPressed = false
                    },
                    onTap = { onTap() }
                )
            }
    ) {
        RingButton(
            label = label,
            color = color,
            size = size,
            pressed = pressedVisual || centerIcon != null,
            modifier = Modifier.fillMaxSize()
        )
        if (centerIcon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(size * 0.32f),
                contentAlignment = Alignment.Center
            ) {
                centerIcon()
            }
        }
    }
}

@Composable
private fun ArrowControl(symbol: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .then(
                if (enabled) Modifier.pointerInput(onClick) {
                    detectTapGestures(onTap = { onClick() })
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.headlineMedium,
            color = if (enabled) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.ink.copy(alpha = 0.25f)
        )
    }
}

@Composable
private fun StickyOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "outlinePressScale"
    )
    val pressDepth by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "outlinePressDepth"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = 0.95f
            }
            .border(3.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(8.dp))
            .background(LocalBudgetPalette.current.paper, RoundedCornerShape(8.dp))
            .drawBehind {
                if (pressDepth > 0.02f) {
                    val depRadius = (size.minDimension / 2f) * (0.25f + 0.7f * pressDepth)
                    val depAlpha = 0.28f * pressDepth
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = depAlpha),
                                Color.Black.copy(alpha = depAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = depRadius
                        ),
                        radius = depRadius,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                }
            }
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() }
                )
            }
            .padding(horizontal = 22.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = LocalBudgetPalette.current.ink
        )
    }
}


@Composable
private fun ExpandableSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(16.dp))
                .background(LocalBudgetPalette.current.paper, RoundedCornerShape(16.dp))
                .pointerInput(onToggle) { detectTapGestures(onTap = { onToggle() }) }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (expanded) {
                    Icons.Default.KeyboardArrowDown
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                },
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = LocalBudgetPalette.current.ink,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = LocalBudgetPalette.current.ink,
                modifier = Modifier.weight(1f)
            )
        }
        if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SubMenuRow(label: String, onClick: () -> Unit) {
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

@Composable
private fun SettingsSheet(
    leftHandedBurst: Boolean,
    onSetLeftHandedBurst: (Boolean) -> Unit,
    appearanceMode: AppearanceMode,
    onSetAppearance: (AppearanceMode) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (HomeModal) -> Unit
) {
    var expandedSection by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = LocalBudgetPalette.current.ink)
        Spacer(Modifier.height(2.dp))

        ExpandableSection(
            title = "Categories & Subcategories",
            expanded = expandedSection == "categories",
            onToggle = { expandedSection = if (expandedSection == "categories") null else "categories" }
        ) {
            SubMenuRow("Add categories / subcategories") { onSelect(HomeModal.AddCategories) }
            SubMenuRow("Remove category / subcategory") { onSelect(HomeModal.RemoveCategoryOrSub) }
            SubMenuRow("Reorder categories / subcategories") { onSelect(HomeModal.ReorderBurstItems) }
        }

        ExpandableSection(
            title = "Monthly Expenses",
            expanded = expandedSection == "monthly",
            onToggle = { expandedSection = if (expandedSection == "monthly") null else "monthly" }
        ) {
            SubMenuRow("Add monthly expense") { onSelect(HomeModal.MonthlyExpense) }
            SubMenuRow("View / edit monthly expenses") { onSelect(HomeModal.ViewMonthlyExpenses) }
        }

        ExpandableSection(
            title = "Import/Export CSVs",
            expanded = expandedSection == "csv",
            onToggle = { expandedSection = if (expandedSection == "csv") null else "csv" }
        ) {
            SubMenuRow("Export CSVs") { onSelect(HomeModal.ExportCsvsHub) }
            SubMenuRow("Import CSVs") { onSelect(HomeModal.ImportCsvsHub) }
        }

        MenuRow(label = "Historical Monthly Data") { onSelect(HomeModal.HistoricalData) }
        MenuRow(label = "Change income per day") { onSelect(HomeModal.IncomePerDay) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(16.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Button corner", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = LocalBudgetPalette.current.ink)
                Text("Which side of the bottom bar the main button sits on.", style = MaterialTheme.typography.bodySmall, color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f))
            }
            Spacer(Modifier.width(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(true to "Left", false to "Right").forEach { (isLeft, label) ->
                    val selected = leftHandedBurst == isLeft
                    Surface(
                        modifier = Modifier
                            .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(10.dp))
                            .pointerInput(isLeft, onSetLeftHandedBurst) {
                                detectTapGestures(onTap = { onSetLeftHandedBurst(isLeft) })
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.paper
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) LocalBudgetPalette.current.paper else LocalBudgetPalette.current.ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(16.dp))
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = LocalBudgetPalette.current.ink
                )
                Text(
                    text = "Light, slightly dim, or full dark surfaces.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
                )
            }
            Spacer(Modifier.width(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AppearanceMode.Light to "\u2600\uFE0F",
                    AppearanceMode.Dim to "\uD83C\uDF24\uFE0F",
                    AppearanceMode.Dark to "\uD83C\uDF19"
                ).forEach { (mode, symbol) ->
                    val selected = appearanceMode == mode
                    Surface(
                        modifier = Modifier
                            .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(10.dp))
                            .pointerInput(mode) { detectTapGestures(onTap = { onSetAppearance(mode) }) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.paper
                    ) {
                        Text(
                            text = symbol,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = if (selected) LocalBudgetPalette.current.paper else LocalBudgetPalette.current.ink
                        )
                    }
                }
            }
        }


        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
        ) {
            Text("Close", color = LocalBudgetPalette.current.ink)
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Unified sheet to remove a category or a subcategory, with a two-chip tab switcher. */
@Composable
private fun RemoveCategoryOrSubSheet(
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    onCancel: () -> Unit,
    onPickRemoveCategory: (BudgetCategory) -> Unit,
    onRemoveSubcategory: (Long) -> Unit
) {
    var mode by remember { mutableStateOf(CategoryFormMode.Category) }

    ModalForm(title = "Remove") {
        // Tab chips.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryFormMode.entries.forEach { m ->
                val selected = mode == m
                Surface(
                    modifier = Modifier
                        .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(10.dp))
                        .pointerInput(m) { detectTapGestures(onTap = { mode = m }) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.paper
                ) {
                    Text(
                        text = if (m == CategoryFormMode.Category) "Category" else "Subcategory",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) LocalBudgetPalette.current.paper else LocalBudgetPalette.current.ink,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (mode == CategoryFormMode.Category) {
            if (categories.isEmpty()) {
                Text(
                    text = "No categories to remove yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
                )
            } else {
                Text(
                    text = "Removing a category also removes all its subcategories.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
                )
                categories.forEach { cat ->
                    RemovableRow(
                        color = cat.color,
                        primary = cat.name,
                        onRemove = { onPickRemoveCategory(cat) }
                    )
                }
            }
        } else {
            if (subcategories.isEmpty()) {
                Text(
                    text = "No subcategories to remove yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
                )
            } else {
                categories.forEach { cat ->
                    val subs = subcategories.filter { it.parentId == cat.id }
                    if (subs.isNotEmpty()) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = LocalBudgetPalette.current.ink
                        )
                        subs.forEach { sub ->
                            RemovableRow(
                                color = sub.color,
                                primary = sub.name,
                                onRemove = { onRemoveSubcategory(sub.id) }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
            ) {
                Text("Close", color = LocalBudgetPalette.current.ink)
            }
        }
    }
}

@Composable
private fun RemovableRow(
    color: Color,
    primary: String,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(color, CircleShape)
                .border(1.dp, LocalBudgetPalette.current.ink, CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = primary,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = LocalBudgetPalette.current.ink
        )
        TextButton(
            onClick = onRemove,
            modifier = Modifier.border(2.dp, LocalBudgetPalette.current.balanceRed, RoundedCornerShape(12.dp))
        ) {
            Text("Remove", color = LocalBudgetPalette.current.balanceRed, fontWeight = FontWeight.Bold)
        }
    }
}

/** Export purchase logs and/or budget metadata from one place. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportCsvsHubSheet(
    logs: List<BudgetLog>,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    dailyIncome: Double,
    monthlyExpenses: List<MonthlyExpenseEntity>,
    onCancel: () -> Unit
) {
    val monthlyExpenseTotal = monthlyExpenses.sumOf { it.amount }
    val context = LocalContext.current
    var logsExportStatus by remember { mutableStateOf("") }
    var metadataExportStatus by remember { mutableStateOf("") }
    val scroll = rememberScrollState()

    val logsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                val writer = stream.bufferedWriter()
                writer.write("date,category,subcategory,amount,notes,daily_net,monthly_net\n")

                val logsByDate = logs.groupBy { it.date }.entries.sortedBy { it.key }
                var runningMonthlyNet = 0.0
                var lastMonth: java.time.YearMonth? = null

                logsByDate.forEach { (date, dayLogs) ->
                    val currentMonth = java.time.YearMonth.from(date)
                    if (currentMonth != lastMonth) {
                        runningMonthlyNet = 0.0
                        lastMonth = currentMonth
                    }
                    val daysInMonth = date.lengthOfMonth()
                    val monthlyPerDay = if (daysInMonth > 0) monthlyExpenseTotal / daysInMonth else 0.0
                    val dayTotal = dayLogs.sumOf { it.amount }
                    val dailyNet = baseIncomeForLocalDate(dailyIncome, date) -
                        monthlyPerDay -
                        dayTotal
                    runningMonthlyNet += dailyNet

                    dayLogs.sortedBy { it.createdAt }.forEach { log ->
                        val sub = subcategories.firstOrNull { it.id == log.subcategoryId }
                        val cat = sub?.let { s -> categories.firstOrNull { it.id == s.parentId } }
                        val catName = cat?.name ?: ""
                        val subName = log.subcategoryName
                        val notesEsc = log.note.replace("\"", "\"\"")
                        writer.write("${log.date},$catName,$subName,${log.amount},\"$notesEsc\",$dailyNet,$runningMonthlyNet\n")
                    }
                }
                writer.flush()
            }
            logsExportStatus = "Logs exported successfully."
        } catch (e: Exception) {
            logsExportStatus = "Logs export failed: ${e.message}"
        }
    }

    val metadataLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                val writer = stream.bufferedWriter()
                writer.write("type,id,parent_id,name,color_hex,value\n")
                categories.forEach { cat ->
                    val hex = cat.color.value.toString(16).padStart(8, '0').uppercase()
                    writer.write("category,${cat.id},,${cat.name},$hex,\n")
                }
                subcategories.forEach { sub ->
                    val hex = sub.color.value.toString(16).padStart(8, '0').uppercase()
                    writer.write("subcategory,${sub.id},${sub.parentId},${sub.name},$hex,\n")
                }
                writer.write("setting,,,daily_income,,${dailyIncome}\n")
                monthlyExpenses.forEach { expense ->
                    writer.write("monthly_expense,${expense.id},,,${expense.label.replace(",", "")},${expense.amount}\n")
                }
                writer.flush()
            }
            metadataExportStatus = "Metadata exported successfully."
        } catch (e: Exception) {
            metadataExportStatus = "Metadata export failed: ${e.message}"
        }
    }

    ModalForm(title = "Export CSVs") {
        Column(modifier = Modifier.verticalScroll(scroll)) {
            Text(
                text = "Export purchase logs and budget metadata as separate CSV files.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
            )
            Spacer(Modifier.height(14.dp))

            Text(
                text = "Purchase logs",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = LocalBudgetPalette.current.ink
            )
            Text(
                text = "Columns: date, category, subcategory, amount, notes, daily net, monthly net.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
            )
            if (logsExportStatus.isNotEmpty()) {
                Text(
                    text = logsExportStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (logsExportStatus.startsWith("Logs export failed")) {
                        LocalBudgetPalette.current.balanceRed
                    } else {
                        LocalBudgetPalette.current.balanceGreen
                    }
                )
            }
            Button(
                onClick = {
                    logsLauncher.launch("simplebudget_logs_${todayPst()}.csv")
                },
                colors = ButtonDefaults.buttonColors(containerColor = LocalBudgetPalette.current.ink)
            ) {
                Text("Export logs CSV", color = LocalBudgetPalette.current.paper)
            }

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = LocalBudgetPalette.current.ink.copy(alpha = 0.12f), thickness = 1.dp)
            Spacer(Modifier.height(14.dp))

            Text(
                text = "Budget metadata",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = LocalBudgetPalette.current.ink
            )
            Text(
                text = "Categories, subcategories, weekday income, and monthly expenses.",
                style = MaterialTheme.typography.bodySmall,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.65f)
            )
            if (metadataExportStatus.isNotEmpty()) {
                Text(
                    text = metadataExportStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (metadataExportStatus.startsWith("Metadata export failed")) {
                        LocalBudgetPalette.current.balanceRed
                    } else {
                        LocalBudgetPalette.current.balanceGreen
                    }
                )
            }
            Button(
                onClick = {
                    metadataLauncher.launch("simplebudget_metadata_${todayPst()}.csv")
                },
                colors = ButtonDefaults.buttonColors(containerColor = LocalBudgetPalette.current.ink)
            ) {
                Text("Export metadata CSV", color = LocalBudgetPalette.current.paper)
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                ) {
                    Text("Close", color = LocalBudgetPalette.current.ink)
                }
            }
        }
    }
}

private enum class ImportCsvHubScreen { Menu, Logs, Metadata }

@Composable
private fun ImportCsvsHubSheet(
    vm: BudgetViewModel,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    onClose: () -> Unit
) {
    var screen by remember { mutableStateOf(ImportCsvHubScreen.Menu) }
    when (screen) {
        ImportCsvHubScreen.Menu -> ModalForm(title = "Import CSVs") {
            Text(
                text = "Import purchase logs or budget metadata from CSV files exported by SimpleBudget.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.75f)
            )
            Spacer(Modifier.height(12.dp))
            SubMenuRow("Import purchase logs") { screen = ImportCsvHubScreen.Logs }
            SubMenuRow("Import budget metadata") { screen = ImportCsvHubScreen.Metadata }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                ) {
                    Text("Close", color = LocalBudgetPalette.current.ink)
                }
            }
        }
        ImportCsvHubScreen.Logs -> ImportLogsCsvSheet(
            vm = vm,
            categories = categories,
            subcategories = subcategories,
            onDismiss = { screen = ImportCsvHubScreen.Menu },
            onImportComplete = onClose
        )
        ImportCsvHubScreen.Metadata -> ImportMetadataFromCsvSheet(
            vm = vm,
            onDismiss = { screen = ImportCsvHubScreen.Menu },
            onImportComplete = onClose
        )
    }
}

@Composable
private fun MenuRow(
    label: String,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "menuRowScale"
    )
    val pressDepth by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "menuRowDepth"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(16.dp))
            .background(LocalBudgetPalette.current.paper, RoundedCornerShape(16.dp))
            .drawBehind {
                if (pressDepth > 0.02f) {
                    val depRadius = (size.height / 2f) * (1.5f + 1.6f * pressDepth)
                    val depAlpha = 0.22f * pressDepth
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = depAlpha),
                                Color.Black.copy(alpha = depAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = depRadius
                        ),
                        radius = depRadius,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                }
            }
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() }
                )
            }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = LocalBudgetPalette.current.ink
        )
    }
}

@Composable
private fun MonthlyExpenseForm(
    onCancel: () -> Unit,
    onSave: (String, Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }

    ModalForm(title = "Add monthly expense") {
        Text(
            text = "Monthly expenses. Largely fixed, will be amortized over the number of days of the month.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
        )
        ModalTextField(
            value = label,
            onValueChange = { label = it },
            label = "What is it?"
        )
        ModalTextField(
            value = amount,
            onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = "Monthly amount",
            prefix = "$",
            keyboardType = KeyboardType.Decimal
        )
        SaveCancelRow(
            onCancel = onCancel,
            onSave = { onSave(label, amount.toDoubleOrNull() ?: 0.0) },
            saveEnabled = amount.toDoubleOrNull()?.let { it > 0.0 } == true && label.isNotBlank()
        )
    }
}

@Composable
private fun AddCategoryOrSubForm(
    categories: List<BudgetCategory>,
    onCancel: () -> Unit,
    onSaveCategory: (String, Color) -> Unit,
    onSaveSubcategory: (Long, String, Color) -> Unit
) {
    var mode by remember { mutableStateOf(CategoryFormMode.Category) }
    var name by remember { mutableStateOf("") }
    var selectedColor by remember {
        mutableStateOf(materialPaletteSwatches.firstOrNull() ?: mainButtonColor)
    }
    var showHsvPicker by remember { mutableStateOf(false) }
    var parentId by remember { mutableStateOf(categories.firstOrNull()?.id) }

    ModalForm(title = "Add to your budget") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModeChip(
                label = "Category",
                selected = mode == CategoryFormMode.Category,
                onClick = { mode = CategoryFormMode.Category },
                modifier = Modifier.weight(1f)
            )
            ModeChip(
                label = "Subcategory",
                selected = mode == CategoryFormMode.Subcategory,
                onClick = { mode = CategoryFormMode.Subcategory },
                modifier = Modifier.weight(1f)
            )
        }

        if (mode == CategoryFormMode.Subcategory) {
            if (categories.isEmpty()) {
                Text(
                    text = "Add a category first to nest subcategories under it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalBudgetPalette.current.balanceRed
                )
            } else {
                Text(
                    text = "Goes under category",
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.72f)
                )
                ParentCategoryRow(
                    categories = categories,
                    selectedId = parentId,
                    onSelect = { parentId = it }
                )
            }
        }

        ModalTextField(
            value = name,
            onValueChange = { name = it },
            label = if (mode == CategoryFormMode.Category) "Category name" else "Subcategory name"
        )

        Text(
            text = "Color",
            style = MaterialTheme.typography.labelMedium,
            color = LocalBudgetPalette.current.ink.copy(alpha = 0.72f)
        )
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 3.dp)
        ) {
            itemsIndexed(
                items = materialPaletteSwatches,
                key = { idx, _ -> idx }
            ) { _, color ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(color, CircleShape)
                        .border(
                            width = if (color == selectedColor) 3.dp else 1.dp,
                            color = if (color == selectedColor) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.ink.copy(alpha = 0.3f),
                            shape = CircleShape
                        )
                        .pointerInput(color) {
                            detectTapGestures(onTap = { selectedColor = color })
                        }
                )
            }
            item(key = "custom_picker") {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(LocalBudgetPalette.current.paper, CircleShape)
                        .border(2.dp, LocalBudgetPalette.current.ink, CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { showHsvPicker = true })
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "+",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = LocalBudgetPalette.current.ink
                    )
                }
            }
        }

        SaveCancelRow(
            onCancel = onCancel,
            onSave = {
                if (mode == CategoryFormMode.Category) {
                    onSaveCategory(name.trim(), selectedColor)
                } else {
                    val id = parentId ?: return@SaveCancelRow
                    onSaveSubcategory(id, name.trim(), selectedColor)
                }
            },
            saveEnabled = name.isNotBlank() &&
                (mode == CategoryFormMode.Category ||
                    (parentId != null && categories.any { it.id == parentId }))
        )
    }

    if (showHsvPicker) {
        BudgetHsvColorPickerSheet(
            initial = selectedColor,
            onDismiss = { showHsvPicker = false },
            onConfirm = { picked ->
                selectedColor = picked
                showHsvPicker = false
            }
        )
    }
}

@Composable
private fun ParentCategoryRow(
    categories: List<BudgetCategory>,
    selectedId: Long?,
    onSelect: (Long) -> Unit
) {
    LazyHorizontalGrid(
        rows = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(end = 4.dp)
    ) {
        items(items = categories, key = { it.id }) { category ->
            val selected = category.id == selectedId
            Box(
                modifier = Modifier
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.ink.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .background(category.color.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                    .pointerInput(category.id) {
                        detectTapGestures(onTap = { onSelect(category.id) })
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalBudgetPalette.current.ink
                )
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.paper
    val fg = if (selected) LocalBudgetPalette.current.paper else LocalBudgetPalette.current.ink
    Box(
        modifier = modifier
            .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
            .background(bg, RoundedCornerShape(14.dp))
            .pointerInput(onClick) { detectTapGestures(onTap = { onClick() }) }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg
        )
    }
}

@Composable
private fun IncomePerDayForm(
    initial: Double,
    onCancel: () -> Unit,
    onSave: (Double) -> Unit
) {
    var amount by remember {
        mutableStateOf(if (initial > 0.0) "%.2f".format(initial) else "")
    }

    ModalForm(title = "Income per weekday") {
        Text(
            text = "What you earn on a typical Mondayâ€“Friday. Saturday and Sunday count as $0 base income for that calendar day.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
        )
        ModalTextField(
            value = amount,
            onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = "Weekday income",
            prefix = "$",
            keyboardType = KeyboardType.Decimal
        )
        SaveCancelRow(
            onCancel = onCancel,
            onSave = { onSave(amount.toDoubleOrNull() ?: 0.0) },
            saveEnabled = amount.toDoubleOrNull()?.let { it >= 0.0 } == true
        )
    }
}

@Composable
private fun LogPurchaseForm(
    subcategory: BudgetSubcategory,
    onCancel: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    ModalForm(title = "Log purchase") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(subcategory.color, CircleShape)
                    .border(1.dp, LocalBudgetPalette.current.ink, CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = subcategory.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = LocalBudgetPalette.current.ink
            )
        }
        ModalTextField(
            value = amount,
            onValueChange = { amount = filterPurchaseAmountInput(it) },
            label = "Amount",
            prefix = "$",
            keyboardType = KeyboardType.Decimal
        )
        ModalTextField(
            value = note,
            onValueChange = { note = it },
            label = "Note (optional)"
        )
        SaveCancelRow(
            onCancel = onCancel,
            onSave = { onSave(amount.toDoubleOrNull() ?: 0.0, note.trim()) },
            saveEnabled = isValidPurchaseLogAmount(amount.toDoubleOrNull())
        )
    }
}

@Composable
private fun ModalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    prefix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        prefix = prefix?.let { { Text(it, color = LocalBudgetPalette.current.ink) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalization
        ),
        textStyle = LocalTextStyle.current.copy(color = LocalBudgetPalette.current.ink),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = LocalBudgetPalette.current.ink,
            unfocusedTextColor = LocalBudgetPalette.current.ink,
            disabledTextColor = LocalBudgetPalette.current.ink,
            cursorColor = LocalBudgetPalette.current.ink,
            focusedBorderColor = LocalBudgetPalette.current.ink,
            unfocusedBorderColor = LocalBudgetPalette.current.ink.copy(alpha = 0.4f),
            focusedLabelColor = LocalBudgetPalette.current.ink,
            unfocusedLabelColor = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
        )
    )
}

@Composable
private fun SaveCancelRow(
    onCancel: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(
            onClick = onCancel,
            modifier = Modifier
                .weight(1f)
                .border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
        ) {
            Text("Cancel", color = LocalBudgetPalette.current.ink)
        }
        Button(
            onClick = onSave,
            enabled = saveEnabled,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = mainButtonColor,
                contentColor = Color.White,
                disabledContainerColor = mainButtonColor.copy(alpha = 0.4f),
                disabledContentColor = Color.White.copy(alpha = 0.7f)
            )
        ) {
            Text("Submit")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDialog(
    initial: LocalDate,
    today: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = initial.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val todayMillis = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = pickerState.selectedDateMillis ?: initialMillis
                val date = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                onConfirm(date)
            }) { Text("Pick") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditLogModal(
    log: BudgetLog,
    onDismiss: () -> Unit,
    onSave: (Long, Double, String) -> Unit,
    onDelete: (Long) -> Unit
) {
    var amount by remember { mutableStateOf(log.amount.toString()) }
    var note by remember { mutableStateOf(log.note) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LocalBudgetPalette.current.paper
    ) {
        ModalForm(title = "Edit: ${log.subcategoryName}") {
            ModalTextField(
                value = amount,
                onValueChange = { amount = filterPurchaseAmountInput(it) },
                label = "Amount",
                prefix = "$",
                keyboardType = KeyboardType.Decimal
            )
            ModalTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (optional)"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.balanceRed, RoundedCornerShape(14.dp))
                ) {
                    Text("Delete", color = LocalBudgetPalette.current.balanceRed)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                ) {
                    Text("Cancel", color = LocalBudgetPalette.current.ink)
                }
                Button(
                    onClick = { onSave(log.id, amount.toDoubleOrNull() ?: log.amount, note) },
                    enabled = isValidPurchaseLogAmount(amount.toDoubleOrNull()),
                    colors = ButtonDefaults.buttonColors(containerColor = LocalBudgetPalette.current.ink)
                ) {
                    Text("Save", color = LocalBudgetPalette.current.paper)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this entry?", fontWeight = FontWeight.Bold, color = LocalBudgetPalette.current.ink) },
            text = { Text("This cannot be undone.", color = LocalBudgetPalette.current.ink) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(log.id) }) {
                    Text("Delete", color = LocalBudgetPalette.current.balanceRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = LocalBudgetPalette.current.ink)
                }
            },
            containerColor = LocalBudgetPalette.current.paper
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ViewMonthlyExpensesSheet(
    expenses: List<MonthlyExpenseEntity>,
    onDismiss: () -> Unit,
    onUpdate: (Long, String, Double) -> Unit,
    onDelete: (Long) -> Unit
) {
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var editingExpense by remember { mutableStateOf<MonthlyExpenseEntity?>(null) }
    var sortModeOrdinal by remember { mutableIntStateOf(0) }
    val sortLabel = when (sortModeOrdinal % 3) {
        0 -> "Sort: Aâ€“Z"
        1 -> "Sort: Amount â†‘"
        else -> "Sort: Amount â†“"
    }
    val sortLocale = remember { java.util.Locale.getDefault() }
    val sortedExpenses = remember(expenses, sortModeOrdinal, sortLocale) {
        when (sortModeOrdinal % 3) {
            0 -> expenses.sortedWith(compareBy { it.label.lowercase(sortLocale) })
            1 -> expenses.sortedBy { it.amount }
            else -> expenses.sortedByDescending { it.amount }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Monthly Expenses",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = LocalBudgetPalette.current.ink
                )
                TextButton(
                    onClick = { sortModeOrdinal = (sortModeOrdinal + 1) % 3 },
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                ) {
                    Text(sortLabel, color = LocalBudgetPalette.current.ink)
                }
            }
        }
        if (expenses.isEmpty()) {
            item(contentType = "empty") {
                Text(
                    "No monthly expenses added yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
                )
            }
        } else {
            items(items = sortedExpenses, key = { it.id }, contentType = { _ -> "row" }) { expense ->
                val isSelected = selectedId == expense.id
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) LocalBudgetPalette.current.ink.copy(alpha = 0.08f) else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            if (isSelected) 2.dp else 1.5.dp,
                            if (isSelected) LocalBudgetPalette.current.ink else LocalBudgetPalette.current.ink.copy(alpha = 0.4f),
                            RoundedCornerShape(12.dp)
                        )
                        .pointerInput(expense.id, selectedId) {
                            detectTapGestures(onTap = {
                                if (isSelected) editingExpense = expense
                                else selectedId = expense.id
                            })
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                expense.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = LocalBudgetPalette.current.ink
                            )
                        }
                        Text(
                            formatMoney(expense.amount) + " / mo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalBudgetPalette.current.ink
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Edit",
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalBudgetPalette.current.ink,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        item(contentType = "footer") {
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
            Spacer(Modifier.height(8.dp))
        }
    }

    editingExpense?.let { expense ->
        EditMonthlyExpenseModal(
            expense = expense,
            onDismiss = { editingExpense = null; selectedId = null },
            onSave = { label, amount ->
                onUpdate(expense.id, label, amount)
                editingExpense = null
                selectedId = null
            },
            onDelete = {
                onDelete(expense.id)
                editingExpense = null
                selectedId = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditMonthlyExpenseModal(
    expense: MonthlyExpenseEntity,
    onDismiss: () -> Unit,
    onSave: (String, Double) -> Unit,
    onDelete: () -> Unit
) {
    var label by remember { mutableStateOf(expense.label) }
    var amount by remember { mutableStateOf(expense.amount.toString()) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LocalBudgetPalette.current.paper
    ) {
        ModalForm(title = "Edit Expense") {
            ModalTextField(value = label, onValueChange = { label = it }, label = "Label")
            ModalTextField(
                value = amount,
                onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = "Monthly amount",
                prefix = "$",
                keyboardType = KeyboardType.Decimal
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.balanceRed, RoundedCornerShape(14.dp))
                ) {
                    Text("Delete", color = LocalBudgetPalette.current.balanceRed)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
                ) {
                    Text("Cancel", color = LocalBudgetPalette.current.ink)
                }
                Button(
                    onClick = { onSave(label, amount.toDoubleOrNull() ?: expense.amount) },
                    enabled = label.isNotBlank() && amount.toDoubleOrNull()?.let { it > 0.0 } == true,
                    colors = ButtonDefaults.buttonColors(containerColor = LocalBudgetPalette.current.ink)
                ) {
                    Text("Save", color = LocalBudgetPalette.current.paper)
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this expense?", fontWeight = FontWeight.Bold, color = LocalBudgetPalette.current.ink) },
            text = { Text("This cannot be undone.", color = LocalBudgetPalette.current.ink) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = LocalBudgetPalette.current.balanceRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = LocalBudgetPalette.current.ink)
                }
            },
            containerColor = LocalBudgetPalette.current.paper
        )
    }
}

@Composable
private fun HistoricalMonthlyDataSheet(
    logs: List<BudgetLog>,
    dailyIncome: Double,
    monthlyExpenseTotal: Double,
    today: LocalDate,
    onDismiss: () -> Unit
) {
    val monthlyNets = remember(logs, dailyIncome, monthlyExpenseTotal, today) {
        logs.groupBy { YearMonth.from(it.date) }
            .entries
            .sortedByDescending { it.key }
            .map { (ym, monthLogs) ->
                val totalPurchases = monthLogs.sumOf { it.amount }
                val currentYm = YearMonth.from(today)
                val net = if (ym == currentYm) {
                    val incomeMtd = baseIncomeFromMonthStartThrough(dailyIncome, today)
                    val daysIn = ym.lengthOfMonth()
                    val perDay = if (daysIn > 0) monthlyExpenseTotal / daysIn else 0.0
                    val recurringMtd = perDay * today.dayOfMonth
                    incomeMtd - recurringMtd - totalPurchases
                } else {
                    val totalIncome = baseIncomeForFullCalendarMonth(dailyIncome, ym)
                    totalIncome - monthlyExpenseTotal - totalPurchases
                }
                ym to net
            }
    }

    ModalForm(title = "Historical Monthly Data") {
        if (monthlyNets.isEmpty()) {
            Text(
                "No logs recorded yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalBudgetPalette.current.ink.copy(alpha = 0.7f)
            )
        } else {
            monthlyNets.forEachIndexed { index, (ym, net) ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(
                        text = ym.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()) + " " + ym.year,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = LocalBudgetPalette.current.ink
                    )
                    val isOpenMonth = ym == YearMonth.from(today)
                    Text(
                        text = if (isOpenMonth) {
                            "Net so far:  ${if (net >= 0) "+" else ""}${formatMoney(net)}"
                        } else {
                            "Net for month:  ${if (net >= 0) "+" else ""}${formatMoney(net)}"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (net >= 0) LocalBudgetPalette.current.balanceGreen else LocalBudgetPalette.current.balanceRed
                    )
                }
                if (index < monthlyNets.lastIndex) {
                    HorizontalDivider(color = LocalBudgetPalette.current.ink.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.border(2.dp, LocalBudgetPalette.current.ink, RoundedCornerShape(14.dp))
            ) {
                Text("Close", color = LocalBudgetPalette.current.ink)
            }
        }
    }
}

private fun isWeekend(date: LocalDate): Boolean =
    when (date.dayOfWeek) {
        DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> true
        else -> false
    }

/** Base income credited for a calendar day: configured rate Monâ€“Fri, $0 on weekends. */
private fun baseIncomeForLocalDate(dailyIncome: Double, date: LocalDate): Double =
    if (isWeekend(date)) 0.0 else dailyIncome

private fun baseIncomeFromMonthStartThrough(dailyIncome: Double, through: LocalDate): Double {
    val ym = YearMonth.from(through)
    var total = 0.0
    var d = ym.atDay(1)
    while (!d.isAfter(through)) {
        total += baseIncomeForLocalDate(dailyIncome, d)
        d = d.plusDays(1)
    }
    return total
}

private fun baseIncomeForFullCalendarMonth(dailyIncome: Double, ym: YearMonth): Double {
    var total = 0.0
    for (day in 1..ym.lengthOfMonth()) {
        total += baseIncomeForLocalDate(dailyIncome, ym.atDay(day))
    }
    return total
}

internal fun formatMoney(value: Double): String {
    val rounded = Math.round(value * 100.0) / 100.0
    return if (rounded == rounded.toLong().toDouble()) {
        "$" + "%,d".format(rounded.toLong())
    } else {
        "$" + "%,.2f".format(rounded)
    }
}

@Preview(showBackground = true)
@Composable
private fun SimpleBudgetAppPreview() {
    SimpleBudgetApp()
}
