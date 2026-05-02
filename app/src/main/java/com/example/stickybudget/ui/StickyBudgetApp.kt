package com.example.stickybudget.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.stickybudget.ui.theme.StickyBudgetTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

private enum class HomeModal { MainMenu, MonthlyExpense, AddCategories, IncomePerDay, LogPurchase }

private enum class BurstPhase { Idle, Categories, SubCategories }

private enum class TopScreen { Scroll, Graphs }

private enum class CategoryFormMode { Category, Subcategory }

private data class BudgetCategory(
    val id: Long,
    val name: String,
    val color: Color
)

private data class BudgetSubcategory(
    val id: Long,
    val parentId: Long,
    val name: String,
    val color: Color
)

private data class BudgetLog(
    val id: Long,
    val date: LocalDate,
    val subcategoryId: Long,
    val subcategoryName: String,
    val color: Color,
    val amount: Double,
    val note: String,
    val createdAt: Long
)

private val stickyRed = Color(0xFFE91D2D)
private val jellyAlpha = 0.78f
private val candyPink = Color(0xFFE9579E)
private val candyBlue = Color(0xFF3FB6E2)
private val candyYellow = Color(0xFFF1C341)
private val candyGreen = Color(0xFF4DD37D)
private val candyOrange = Color(0xFFFF8848)
private val candyMagenta = Color(0xFFD24EE2)
private val candySwatches = listOf(
    candyPink, candyBlue, candyYellow, candyGreen, candyOrange, candyMagenta, stickyRed
)
private val paperCream = Color(0xFFFFFCF4)
private val inkBlack = Color(0xFF141612)
private val balanceGreen = Color(0xFF2F8C4D)
private val balanceRed = Color(0xFFC9202D)

private data class RingConfig(
    val outerRadius: Float,
    val innerRadius: Float,
    val fullBubble: Float,
    val smallBubble: Float,
    val spacing: Float
)

private val categoryRing = RingConfig(
    outerRadius = 144f,
    innerRadius = 78f,
    fullBubble = 78f,
    smallBubble = 60f,
    spacing = 14f
)

private val subcategoryRing = RingConfig(
    outerRadius = 100f,
    innerRadius = 54f,
    fullBubble = 60f,
    smallBubble = 46f,
    spacing = 10f
)

private data class CategoryLayout(
    val bubbleSize: Dp,
    val positions: List<Pair<Dp, Dp>>
)

private fun arrangeOnRings(count: Int, config: RingConfig): CategoryLayout {
    if (count <= 0) return CategoryLayout(config.fullBubble.dp, emptyList())

    val maxOuterFull = ringCapacity(config.outerRadius, config.fullBubble, config.spacing)
    val maxOuterSmall = ringCapacity(config.outerRadius, config.smallBubble, config.spacing)
    val maxInnerSmall = ringCapacity(config.innerRadius, config.smallBubble, config.spacing)

    return when {
        count <= maxOuterFull -> CategoryLayout(
            bubbleSize = config.fullBubble.dp,
            positions = ringPositions(config.outerRadius, count, startAngle = -Math.PI / 2)
        )
        count <= maxOuterSmall -> CategoryLayout(
            bubbleSize = config.smallBubble.dp,
            positions = ringPositions(config.outerRadius, count, startAngle = -Math.PI / 2)
        )
        else -> {
            val outerCount = maxOuterSmall
            val innerCount = (count - outerCount).coerceAtMost(maxInnerSmall)
            CategoryLayout(
                bubbleSize = config.smallBubble.dp,
                positions = ringPositions(config.outerRadius, outerCount, startAngle = -Math.PI / 2) +
                    ringPositions(config.innerRadius, innerCount, startAngle = Math.PI / 2)
            )
        }
    }
}

private fun ringCapacity(radius: Float, bubble: Float, spacing: Float): Int {
    val arcStep = (bubble + spacing).toDouble().coerceAtLeast(0.001)
    val raw = floor(2.0 * Math.PI * radius / arcStep).toInt()
    return raw.coerceAtLeast(1)
}

private fun ringPositions(radius: Float, count: Int, startAngle: Double): List<Pair<Dp, Dp>> {
    if (count <= 0) return emptyList()
    return List(count) { i ->
        val angle = startAngle + 2.0 * Math.PI * i / count
        (radius * Math.cos(angle)).toFloat().dp to (radius * Math.sin(angle)).toFloat().dp
    }
}

@Composable
fun StickyBudgetApp(modifier: Modifier = Modifier) {
    var topScreen by remember { mutableStateOf(TopScreen.Scroll) }
    var dailyIncome by remember { mutableStateOf(212.72) }
    var monthlyExpenseTotal by remember { mutableStateOf(0.0) }
    var categories by remember { mutableStateOf<List<BudgetCategory>>(emptyList()) }
    var subcategories by remember { mutableStateOf<List<BudgetSubcategory>>(emptyList()) }
    var logs by remember { mutableStateOf<List<BudgetLog>>(emptyList()) }
    var nextCategoryId by remember { mutableStateOf(1L) }
    var nextSubcategoryId by remember { mutableStateOf(1L) }
    var nextLogId by remember { mutableStateOf(1L) }
    val today = remember { LocalDate.now() }
    var currentDate by remember { mutableStateOf(today) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = paperCream
    ) {
        when (topScreen) {
            TopScreen.Scroll -> ScrollRoot(
                dailyIncome = dailyIncome,
                monthlyExpenseTotal = monthlyExpenseTotal,
                categories = categories,
                subcategories = subcategories,
                logs = logs,
                today = today,
                currentDate = currentDate,
                onSetDailyIncome = { dailyIncome = it },
                onAddMonthlyExpense = { amount -> monthlyExpenseTotal += amount },
                onAddCategory = { name, color ->
                    categories = categories + BudgetCategory(
                        id = nextCategoryId,
                        name = name,
                        color = color
                    )
                    nextCategoryId += 1
                },
                onAddSubcategory = { parentId, name, color ->
                    subcategories = subcategories + BudgetSubcategory(
                        id = nextSubcategoryId,
                        parentId = parentId,
                        name = name,
                        color = color
                    )
                    nextSubcategoryId += 1
                },
                onAddLog = { sub, date, amount, note ->
                    logs = logs + BudgetLog(
                        id = nextLogId,
                        date = date,
                        subcategoryId = sub.id,
                        subcategoryName = sub.name,
                        color = sub.color,
                        amount = amount,
                        note = note,
                        createdAt = System.currentTimeMillis()
                    )
                    nextLogId += 1
                },
                onSetCurrentDate = { currentDate = it },
                onOpenGraphs = { topScreen = TopScreen.Graphs }
            )

            TopScreen.Graphs -> GraphsScreen(
                dailyIncome = dailyIncome,
                monthlyExpenseTotal = monthlyExpenseTotal,
                logs = logs,
                today = today,
                onOpenLogs = { topScreen = TopScreen.Scroll }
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
    today: LocalDate,
    currentDate: LocalDate,
    onSetDailyIncome: (Double) -> Unit,
    onAddMonthlyExpense: (Double) -> Unit,
    onAddCategory: (String, Color) -> Unit,
    onAddSubcategory: (Long, String, Color) -> Unit,
    onAddLog: (BudgetSubcategory, LocalDate, Double, String) -> Unit,
    onSetCurrentDate: (LocalDate) -> Unit,
    onOpenGraphs: () -> Unit
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeightDp = configuration.screenHeightDp.dp
    val screenWidthDp = configuration.screenWidthDp.dp

    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    var modal by remember { mutableStateOf<HomeModal?>(null) }
    var logPurchaseSub by remember { mutableStateOf<BudgetSubcategory?>(null) }
    var showCalendar by remember { mutableStateOf(false) }

    var pressActive by remember { mutableStateOf(false) }
    var pressedPointer by remember { mutableStateOf(Offset.Zero) }
    var burstPhase by remember { mutableStateOf(BurstPhase.Idle) }
    var selectedCategory by remember { mutableStateOf<BudgetCategory?>(null) }
    var hoveredSubcategory by remember { mutableStateOf<BudgetSubcategory?>(null) }

    val mainButtonSize = 96.dp
    val mainButtonSizePx = with(density) { mainButtonSize.toPx() }
    val hoverDistancePx = with(density) { 80.dp.toPx() }

    val categoryLayout = remember(categories.size) {
        arrangeOnRings(categories.size, categoryRing)
    }

    val daysInMonth = currentDate.lengthOfMonth()
    val monthlyPerDay = if (daysInMonth > 0) monthlyExpenseTotal / daysInMonth else 0.0
    val purchasesForCurrentDate = remember(logs, currentDate) {
        logs.filter { it.date == currentDate }.sumOf { it.amount }
    }
    val logsForCurrentDate = remember(logs, currentDate) {
        logs.filter { it.date == currentDate }.sortedByDescending { it.createdAt }
    }

    LaunchedEffect(pressActive) {
        if (!pressActive) {
            val sub = hoveredSubcategory
            if (sub != null && burstPhase == BurstPhase.SubCategories) {
                logPurchaseSub = sub
                modal = HomeModal.LogPurchase
            }
            burstPhase = BurstPhase.Idle
            selectedCategory = null
            hoveredSubcategory = null
            return@LaunchedEffect
        }
        delay(220)
        if (!pressActive) return@LaunchedEffect
        burstPhase = BurstPhase.Categories

        var hoveredCat: BudgetCategory? = null
        var hoverStartedAt = 0L
        while (pressActive) {
            val pointer = pressedPointer
            when (burstPhase) {
                BurstPhase.Categories -> {
                    if (categoryLayout.positions.isNotEmpty()) {
                        val nearestIdx = categoryLayout.positions.indices.minByOrNull { i ->
                            val (catX, catY) = categoryLayout.positions[i]
                            val cx = mainButtonSizePx / 2f + with(density) { catX.toPx() }
                            val cy = mainButtonSizePx / 2f + with(density) { catY.toPx() }
                            hypot((cx - pointer.x).toDouble(), (cy - pointer.y).toDouble())
                        }
                        val withinRange = nearestIdx?.let { idx ->
                            val (catX, catY) = categoryLayout.positions[idx]
                            val cx = mainButtonSizePx / 2f + with(density) { catX.toPx() }
                            val cy = mainButtonSizePx / 2f + with(density) { catY.toPx() }
                            hypot((cx - pointer.x).toDouble(), (cy - pointer.y).toDouble()) <= hoverDistancePx
                        } == true
                        val hoverCat = if (withinRange && nearestIdx != null) categories.getOrNull(nearestIdx) else null
                        val now = System.currentTimeMillis()
                        if (hoverCat?.id != hoveredCat?.id) {
                            hoveredCat = hoverCat
                            hoverStartedAt = now
                        } else if (hoverCat != null && now - hoverStartedAt > 320) {
                            val hasSubs = subcategories.any { it.parentId == hoverCat.id }
                            if (hasSubs) {
                                selectedCategory = hoverCat
                                burstPhase = BurstPhase.SubCategories
                                hoveredCat = null
                            }
                        }
                    }
                }

                BurstPhase.SubCategories -> {
                    val sel = selectedCategory
                    if (sel != null) {
                        val subs = subcategories.filter { it.parentId == sel.id }
                        val subLayout = arrangeOnRings(subs.size, subcategoryRing)
                        val anchorIdx = categories.indexOfFirst { it.id == sel.id }
                        if (anchorIdx in categoryLayout.positions.indices && subs.isNotEmpty()) {
                            val (anchorX, anchorY) = categoryLayout.positions[anchorIdx]
                            val anchorXpx = with(density) { anchorX.toPx() }
                            val anchorYpx = with(density) { anchorY.toPx() }
                            val nearestIdx = subLayout.positions.indices.minByOrNull { i ->
                                val (sx, sy) = subLayout.positions[i]
                                val cx = mainButtonSizePx / 2f + anchorXpx + with(density) { sx.toPx() }
                                val cy = mainButtonSizePx / 2f + anchorYpx + with(density) { sy.toPx() }
                                hypot((cx - pointer.x).toDouble(), (cy - pointer.y).toDouble())
                            }
                            val activeSub = if (nearestIdx != null) {
                                val (sx, sy) = subLayout.positions[nearestIdx]
                                val cx = mainButtonSizePx / 2f + anchorXpx + with(density) { sx.toPx() }
                                val cy = mainButtonSizePx / 2f + anchorYpx + with(density) { sy.toPx() }
                                val dist = hypot((cx - pointer.x).toDouble(), (cy - pointer.y).toDouble())
                                if (dist <= hoverDistancePx) subs.getOrNull(nearestIdx) else null
                            } else null
                            hoveredSubcategory = activeSub
                        } else {
                            hoveredSubcategory = null
                        }
                    }
                }

                BurstPhase.Idle -> {}
            }
            delay(40)
        }
    }

    val transitionFraction by remember {
        derivedStateOf {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
        }
    }
    val centerY = (screenHeightDp - mainButtonSize) / 2
    val topY = 24.dp
    val mainButtonY = lerp(centerY, topY, transitionFraction)
    val mainButtonScale = 1f + (0.62f - 1f) * transitionFraction
    val isScrolledRef = rememberUpdatedState(transitionFraction > 0.05f)

    val expandFraction by animateFloatAsState(
        targetValue = if (burstPhase != BurstPhase.Idle) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "burstExpand"
    )
    val subExpandFraction by animateFloatAsState(
        targetValue = if (burstPhase == BurstPhase.SubCategories) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "subBurstExpand"
    )

    val homeContentAlpha = ((1f - transitionFraction * 1.4f).coerceIn(0f, 1f)) *
        (1f - expandFraction).coerceIn(0f, 1f)
    val dayContentAlpha = (transitionFraction).coerceIn(0f, 1f) *
        (1f - expandFraction).coerceIn(0f, 1f)

    val mainButtonOpacity by animateFloatAsState(
        targetValue = if (hoveredSubcategory != null) 0f else 1f,
        animationSpec = tween(180),
        label = "mainBtnAlpha"
    )

    val mainButtonCenterY = mainButtonY + mainButtonSize / 2

    Box(modifier = Modifier.fillMaxSize()) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = burstPhase == BurstPhase.Idle && !pressActive
        ) { page ->
            when (page) {
                0 -> HomePane(
                    contentAlpha = homeContentAlpha,
                    dailyIncome = dailyIncome,
                    monthlyPerDay = monthlyPerDay,
                    purchasesPerDay = purchasesForCurrentDate,
                    onMenu = { modal = HomeModal.MainMenu }
                )

                1 -> DayDetailsPane(
                    contentAlpha = dayContentAlpha,
                    today = today,
                    currentDate = currentDate,
                    logs = logsForCurrentDate,
                    onPrevDay = { onSetCurrentDate(currentDate.minusDays(1)) },
                    onNextDay = { onSetCurrentDate(currentDate.plusDays(1)) },
                    onTapDate = { showCalendar = true },
                    onRevertToToday = { onSetCurrentDate(today) },
                    onOpenGraphs = onOpenGraphs
                )
            }
        }

        BurstLayer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - transitionFraction },
            categories = categories,
            subcategories = subcategories,
            categoryLayout = categoryLayout,
            selectedCategory = selectedCategory,
            hoveredSubcategory = hoveredSubcategory,
            expandFraction = expandFraction,
            subExpandFraction = subExpandFraction,
            mainCenterX = screenWidthDp / 2,
            mainCenterY = mainButtonCenterY,
            mainButtonRadiusDp = mainButtonSize / 2
        )

        SlimeMainButton(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = mainButtonY)
                .graphicsLayer {
                    scaleX = mainButtonScale
                    scaleY = mainButtonScale
                    alpha = mainButtonOpacity
                },
            size = mainButtonSize,
            pressActive = pressActive,
            onPressStart = { startOffset ->
                pressActive = true
                pressedPointer = startOffset
            },
            onPressMove = { offset -> pressedPointer = offset },
            onPressEnd = { pressActive = false },
            onScrollUpRequest = {
                coroutineScope.launch { pagerState.animateScrollToPage(0) }
            },
            isScrolled = { isScrolledRef.value }
        )

        if (modal != null) {
            ModalBottomSheet(
                onDismissRequest = {
                    modal = null
                    logPurchaseSub = null
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = paperCream
            ) {
                when (modal) {
                    HomeModal.MainMenu -> MainMenuSheet(
                        onDismiss = { modal = null },
                        onSelect = { selected -> modal = selected }
                    )

                    HomeModal.MonthlyExpense -> MonthlyExpenseForm(
                        onCancel = { modal = null },
                        onSave = { amount ->
                            onAddMonthlyExpense(amount)
                            modal = null
                        }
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

        if (showCalendar) {
            CalendarDialog(
                initial = currentDate,
                onConfirm = { newDate ->
                    onSetCurrentDate(newDate)
                    showCalendar = false
                },
                onDismiss = { showCalendar = false }
            )
        }
    }
}

@Composable
private fun HomePane(
    contentAlpha: Float,
    dailyIncome: Double,
    monthlyPerDay: Double,
    purchasesPerDay: Double,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = contentAlpha }
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = formatMoney(dailyIncome),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = inkBlack
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "− ${formatMoney(monthlyPerDay)} monthly per day",
                style = MaterialTheme.typography.labelMedium,
                color = balanceRed
            )
            Text(
                text = "− ${formatMoney(purchasesPerDay)} purchases per day",
                style = MaterialTheme.typography.labelMedium,
                color = balanceRed
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HamburgerButton(onClick = onMenu)
            Text(
                text = "Swipe down for logs/charts",
                style = MaterialTheme.typography.labelSmall,
                color = inkBlack.copy(alpha = 0.62f)
            )
            SwipeHint()
        }
    }
}

@Composable
private fun DayDetailsPane(
    contentAlpha: Float,
    today: LocalDate,
    currentDate: LocalDate,
    logs: List<BudgetLog>,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onTapDate: () -> Unit,
    onRevertToToday: () -> Unit,
    onOpenGraphs: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeightDp = configuration.screenHeightDp.dp
    val mainSectionHeight = screenHeightDp * 0.20f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = contentAlpha }
    ) {
        Spacer(modifier = Modifier.height(mainSectionHeight))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 110.dp,
                    bottom = 96.dp,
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
                            color = inkBlack.copy(alpha = 0.55f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(items = logs, key = { it.id }) { log ->
                        LogRow(log = log)
                    }
                }
            }

            DatePickerStrip(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(paperCream),
                today = today,
                currentDate = currentDate,
                onPrevDay = onPrevDay,
                onNextDay = onNextDay,
                onTapDate = onTapDate,
                onRevertToToday = onRevertToToday
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(paperCream.copy(alpha = 0.92f))
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                StickyOutlineButton(text = "Graphs", onClick = onOpenGraphs)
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
    onRevertToToday: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("M/d") }
    val notToday = currentDate != today

    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BackToCurrentDateChip(
                visible = notToday,
                onRevert = onRevertToToday
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            ArrowControl(symbol = "<", onClick = onPrevDay)
            Spacer(Modifier.width(20.dp))
            Text(
                text = currentDate.format(formatter),
                modifier = Modifier
                    .pointerInput(Unit) { detectTapGestures(onTap = { onTapDate() }) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = inkBlack
            )
            Spacer(Modifier.width(20.dp))
            ArrowControl(symbol = ">", onClick = onNextDay)
        }
    }
}

@Composable
private fun LogRow(log: BudgetLog) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, inkBlack, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(log.color, CircleShape)
                .border(1.dp, inkBlack, CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.subcategoryName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = inkBlack
            )
            if (log.note.isNotBlank()) {
                Text(
                    text = log.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = inkBlack.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = formatMoney(log.amount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = inkBlack
        )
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
            .border(2.dp, inkBlack, RoundedCornerShape(20.dp))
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
            color = inkBlack
        )
    }
}

@Composable
private fun GraphsScreen(
    dailyIncome: Double,
    monthlyExpenseTotal: Double,
    logs: List<BudgetLog>,
    today: LocalDate,
    onOpenLogs: () -> Unit
) {
    var dayWindow by remember { mutableStateOf(7) }
    val daysInMonth = today.lengthOfMonth()
    val dailyExpense = if (daysInMonth > 0) monthlyExpenseTotal / daysInMonth else 0.0

    val series = remember(dayWindow, dailyIncome, monthlyExpenseTotal, today, logs) {
        var balance = 0.0
        List(dayWindow) { i ->
            val date = today.minusDays((dayWindow - 1 - i).toLong())
            val purchases = logs.filter { it.date == date }.sumOf { it.amount }
            balance += dailyIncome - dailyExpense - purchases
            date to balance
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(48.dp))

        Text(
            text = "Spending shape",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = inkBlack,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            listOf(7, 14, 30).forEach { window ->
                ToggleChip(
                    label = "${window}d",
                    selected = dayWindow == window,
                    onClick = { dayWindow = window },
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .border(3.dp, inkBlack, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            BalanceGraph(series = series, modifier = Modifier.fillMaxSize())
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = series.firstOrNull()?.first?.format(DateTimeFormatter.ofPattern("M/d")) ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = inkBlack.copy(alpha = 0.7f)
            )
            Text(
                text = series.lastOrNull()?.first?.format(DateTimeFormatter.ofPattern("M/d")) ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = inkBlack.copy(alpha = 0.7f)
            )
        }

        Spacer(Modifier.weight(1f))

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            StickyOutlineButton(text = "Logs", onClick = onOpenLogs)
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun BalanceGraph(
    series: List<Pair<LocalDate, Double>>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (series.isEmpty()) return@Canvas
        val padX = 12f
        val padY = 14f
        val w = size.width - 2 * padX
        val h = size.height - 2 * padY
        val values = series.map { it.second }
        val minVal = values.min()
        val maxVal = values.max()
        val rangeVal = (maxVal - minVal).coerceAtLeast(1.0)

        val zeroFraction = ((maxVal - 0.0) / rangeVal).toFloat().coerceIn(0f, 1f)
        val zeroY = padY + h * zeroFraction
        drawLine(
            color = inkBlack.copy(alpha = 0.18f),
            start = Offset(padX, zeroY),
            end = Offset(padX + w, zeroY),
            strokeWidth = 1.dp.toPx()
        )

        val points = series.mapIndexed { i, pair ->
            val fraction = if (series.size <= 1) 0f else i.toFloat() / (series.size - 1)
            val x = padX + w * fraction
            val yFrac = ((maxVal - pair.second) / rangeVal).toFloat().coerceIn(0f, 1f)
            val y = padY + h * yFrac
            Triple(Offset(x, y), pair.second, pair.second >= 0.0)
        }

        points.zipWithNext().forEach { (a, b) ->
            val color = when {
                a.third && b.third -> balanceGreen
                !a.third && !b.third -> balanceRed
                else -> inkBlack.copy(alpha = 0.5f)
            }
            drawLine(
                color = color,
                start = a.first,
                end = b.first,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        points.forEach { (point, _, positive) ->
            drawCircle(
                color = if (positive) balanceGreen else balanceRed,
                radius = 5.dp.toPx(),
                center = point
            )
        }
    }
}

@Composable
private fun ToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) inkBlack else paperCream
    val fg = if (selected) paperCream else inkBlack
    Box(
        modifier = modifier
            .border(2.dp, inkBlack, RoundedCornerShape(14.dp))
            .background(bg, RoundedCornerShape(14.dp))
            .pointerInput(onClick) { detectTapGestures(onTap = { onClick() }) }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg
        )
    }
}

@Composable
private fun SlimeMainButton(
    modifier: Modifier = Modifier,
    size: Dp,
    pressActive: Boolean,
    onPressStart: (Offset) -> Unit,
    onPressMove: (Offset) -> Unit,
    onPressEnd: () -> Unit,
    onScrollUpRequest: () -> Unit,
    isScrolled: () -> Boolean
) {
    val pressScale by animateFloatAsState(
        targetValue = if (pressActive) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pressScale"
    )
    val pressDepth by animateFloatAsState(
        targetValue = if (pressActive) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "pressDepth"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .drawBehind { drawJellyOrb(color = stickyRed, pressDepth = pressDepth) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (isScrolled()) {
                        onScrollUpRequest()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) break
                        }
                        return@awaitEachGesture
                    }

                    val downAt = System.currentTimeMillis()
                    var qualified = false

                    while (!qualified) {
                        val timeoutMs = 220L - (System.currentTimeMillis() - downAt)
                        if (timeoutMs <= 0L) {
                            qualified = true
                            break
                        }
                        val event = withTimeoutOrNull(timeoutMs) { awaitPointerEvent() }
                        if (event == null) {
                            qualified = true
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                        if (!change.pressed) return@awaitEachGesture
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        if (hypot(dx.toDouble(), dy.toDouble()) > viewConfiguration.touchSlop) {
                            return@awaitEachGesture
                        }
                    }

                    onPressStart(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            onPressMove(change.position)
                            change.consume()
                            if (!change.pressed) break
                        }
                    } finally {
                        onPressEnd()
                    }
                }
            }
    )
}

private fun DrawScope.drawJellyOrb(
    color: Color,
    overallAlpha: Float = jellyAlpha,
    pressDepth: Float = 0f
) {
    val r = size.minDimension / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.55f * overallAlpha),
                color.copy(alpha = overallAlpha),
                color.copy(alpha = (overallAlpha * 0.55f).coerceIn(0f, 1f))
            ),
            center = Offset(size.width * 0.36f, size.height * 0.30f),
            radius = r * 1.25f
        ),
        radius = r,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.55f * overallAlpha * (1f - pressDepth * 0.8f)),
                Color.Transparent
            ),
            center = Offset(size.width * 0.34f, size.height * 0.26f),
            radius = r * 0.55f
        ),
        radius = r * 0.55f,
        center = Offset(size.width * 0.34f, size.height * 0.26f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.16f * overallAlpha)),
            center = center,
            radius = r
        ),
        radius = r,
        center = center
    )

    if (pressDepth > 0.02f) {
        val depRadius = r * (0.18f + 0.65f * pressDepth)
        val centerAlpha = 0.50f * pressDepth * overallAlpha
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = centerAlpha),
                    Color.Black.copy(alpha = centerAlpha * 0.45f),
                    Color.Transparent
                ),
                center = center,
                radius = depRadius
            ),
            radius = depRadius,
            center = center
        )
    }
}

@Composable
private fun BurstLayer(
    modifier: Modifier = Modifier,
    categories: List<BudgetCategory>,
    subcategories: List<BudgetSubcategory>,
    categoryLayout: CategoryLayout,
    selectedCategory: BudgetCategory?,
    hoveredSubcategory: BudgetSubcategory?,
    expandFraction: Float,
    subExpandFraction: Float,
    mainCenterX: Dp,
    mainCenterY: Dp,
    mainButtonRadiusDp: Dp
) {
    val density = LocalDensity.current
    val bubbleSize = categoryLayout.bubbleSize

    val subCats = remember(subcategories, selectedCategory?.id) {
        if (selectedCategory == null) emptyList()
        else subcategories.filter { it.parentId == selectedCategory.id }
    }
    val subLayout = remember(subCats.size) { arrangeOnRings(subCats.size, subcategoryRing) }
    val subBubbleSize = subLayout.bubbleSize

    val selectedIdx = selectedCategory?.let { sel -> categories.indexOfFirst { it.id == sel.id } } ?: -1
    val selectedAnchor: Pair<Dp, Dp> =
        if (selectedIdx in categoryLayout.positions.indices) categoryLayout.positions[selectedIdx]
        else 0.dp to 0.dp

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (expandFraction <= 0.02f) return@Canvas
            val originX = with(density) { mainCenterX.toPx() }
            val originY = with(density) { mainCenterY.toPx() }
            val mainR = with(density) { mainButtonRadiusDp.toPx() }
            val bubbleR = with(density) { (bubbleSize / 2).toPx() }
            val subR = with(density) { (subBubbleSize / 2).toPx() }

            categories.forEachIndexed { i, cat ->
                if (i !in categoryLayout.positions.indices) return@forEachIndexed
                val (catX, catY) = categoryLayout.positions[i]
                val tx = with(density) { catX.toPx() } * expandFraction
                val ty = with(density) { catY.toPx() } * expandFraction
                val visibility = if (selectedCategory != null && cat.id != selectedCategory.id) {
                    1f - subExpandFraction
                } else 1f
                if (visibility <= 0.02f) return@forEachIndexed
                drawTendril(
                    sourceCenter = Offset(originX, originY),
                    sourceRadius = mainR,
                    targetCenter = Offset(originX + tx, originY + ty),
                    targetRadius = bubbleR,
                    sourceColor = stickyRed.copy(alpha = jellyAlpha),
                    targetColor = cat.color.copy(alpha = jellyAlpha),
                    overallAlpha = expandFraction * visibility
                )
            }

            if (selectedCategory != null && subExpandFraction > 0.02f) {
                val anchorTx = with(density) { selectedAnchor.first.toPx() }
                val anchorTy = with(density) { selectedAnchor.second.toPx() }
                val anchorCenter = Offset(originX + anchorTx, originY + anchorTy)

                subCats.forEachIndexed { i, sub ->
                    if (i !in subLayout.positions.indices) return@forEachIndexed
                    val (sx, sy) = subLayout.positions[i]
                    val stx = anchorTx + with(density) { sx.toPx() } * subExpandFraction
                    val sty = anchorTy + with(density) { sy.toPx() } * subExpandFraction
                    drawTendril(
                        sourceCenter = anchorCenter,
                        sourceRadius = bubbleR,
                        targetCenter = Offset(originX + stx, originY + sty),
                        targetRadius = subR,
                        sourceColor = selectedCategory.color.copy(alpha = jellyAlpha),
                        targetColor = sub.color.copy(alpha = jellyAlpha),
                        overallAlpha = subExpandFraction
                    )
                }
            }
        }

        categories.forEachIndexed { i, cat ->
            if (i !in categoryLayout.positions.indices) return@forEachIndexed
            val (catX, catY) = categoryLayout.positions[i]
            val visibility = if (selectedCategory != null && cat.id != selectedCategory.id) {
                1f - subExpandFraction
            } else 1f
            JellyBubble(
                color = cat.color,
                label = cat.name,
                size = bubbleSize,
                pressed = false,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = mainCenterX - bubbleSize / 2 + catX * expandFraction,
                        y = mainCenterY - bubbleSize / 2 + catY * expandFraction
                    )
                    .graphicsLayer { alpha = expandFraction * visibility }
            )
        }

        if (selectedCategory != null) {
            subCats.forEachIndexed { i, sub ->
                if (i !in subLayout.positions.indices) return@forEachIndexed
                val (sx, sy) = subLayout.positions[i]
                val isHovered = hoveredSubcategory?.id == sub.id
                JellyBubble(
                    color = sub.color,
                    label = sub.name,
                    size = subBubbleSize,
                    pressed = isHovered,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(
                            x = mainCenterX - subBubbleSize / 2 + selectedAnchor.first + sx * subExpandFraction,
                            y = mainCenterY - subBubbleSize / 2 + selectedAnchor.second + sy * subExpandFraction
                        )
                        .graphicsLayer { alpha = subExpandFraction }
                )
            }
        }
    }
}

private fun DrawScope.drawTendril(
    sourceCenter: Offset,
    sourceRadius: Float,
    targetCenter: Offset,
    targetRadius: Float,
    sourceColor: Color,
    targetColor: Color,
    overallAlpha: Float = 1f
) {
    if (overallAlpha <= 0.01f) return
    val dx = targetCenter.x - sourceCenter.x
    val dy = targetCenter.y - sourceCenter.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (dist < sourceRadius + targetRadius + 1f) return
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
    val w0 = sourceRadius * 0.50f
    val w1 = targetRadius * 0.62f
    val waistFactor = 0.42f
    val steps = 28
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = start.x + (end.x - start.x) * t
        val y = start.y + (end.y - start.y) * t
        val baseWidth = w0 + (w1 - w0) * t
        val pinch = sin(t * Math.PI).toFloat()
        val width = baseWidth * (1f - (1f - waistFactor) * pinch)
        val raw = lerp(sourceColor, targetColor, t)
        val color = raw.copy(alpha = (raw.alpha * overallAlpha).coerceIn(0f, 1f))
        drawCircle(
            color = color,
            radius = (width / 2f).coerceAtLeast(0.5f),
            center = Offset(x, y)
        )
    }
}

@Composable
private fun JellyBubble(
    color: Color,
    label: String,
    size: Dp,
    pressed: Boolean,
    modifier: Modifier = Modifier
) {
    val pressDepth by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "bubblePressDepth"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bubblePressScale"
    )

    val style = when {
        size >= 70.dp -> MaterialTheme.typography.titleSmall
        size >= 52.dp -> MaterialTheme.typography.labelMedium
        else -> MaterialTheme.typography.labelSmall
    }
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind { drawJellyOrb(color = color, pressDepth = pressDepth) }
        )
        Text(
            text = label,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 6.dp),
            style = style,
            fontWeight = FontWeight.Bold,
            color = inkBlack,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HamburgerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hamPressScale"
    )
    val pressDepth by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "hamPressDepth"
    )

    Surface(
        modifier = modifier
            .size(width = 96.dp, height = 56.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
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
            },
        shape = RoundedCornerShape(18.dp),
        color = paperCream,
        border = androidx.compose.foundation.BorderStroke(2.dp, inkBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineWidth = size.width * 0.42f
            val cx = size.width / 2f
            val ys = listOf(0.32f, 0.5f, 0.68f).map { it * size.height }
            ys.forEach { y ->
                drawLine(
                    color = inkBlack,
                    start = Offset(cx - lineWidth / 2f, y),
                    end = Offset(cx + lineWidth / 2f, y),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            if (pressDepth > 0.02f) {
                val depRadius = (size.minDimension / 2f) * (0.25f + 0.7f * pressDepth)
                val depAlpha = 0.30f * pressDepth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = depAlpha),
                            Color.Black.copy(alpha = depAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(cx, size.height / 2f),
                        radius = depRadius
                    ),
                    radius = depRadius,
                    center = Offset(cx, size.height / 2f)
                )
            }
        }
    }
}

@Composable
private fun ArrowControl(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .pointerInput(onClick) {
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.headlineMedium,
            color = inkBlack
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
            .border(3.dp, inkBlack, RoundedCornerShape(8.dp))
            .background(paperCream, RoundedCornerShape(8.dp))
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
            color = inkBlack
        )
    }
}

@Composable
private fun SwipeHint(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .size(width = 96.dp, height = 36.dp)
    ) {
        val path = Path().apply {
            moveTo(0f, size.height * 0.32f)
            cubicTo(
                size.width * 0.24f,
                size.height * 0.4f,
                size.width * 0.36f,
                size.height * 0.88f,
                size.width * 0.5f,
                size.height * 0.88f
            )
            cubicTo(
                size.width * 0.64f,
                size.height * 0.88f,
                size.width * 0.76f,
                size.height * 0.4f,
                size.width,
                size.height * 0.32f
            )
        }
        drawPath(
            path = path,
            color = inkBlack.copy(alpha = 0.22f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun MainMenuSheet(
    onDismiss: () -> Unit,
    onSelect: (HomeModal) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Add to your budget",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = inkBlack
        )
        Spacer(Modifier.height(2.dp))
        MenuRow(label = "Add monthly expense", onClick = { onSelect(HomeModal.MonthlyExpense) })
        MenuRow(label = "Add categories", onClick = { onSelect(HomeModal.AddCategories) })
        MenuRow(label = "Income per day", onClick = { onSelect(HomeModal.IncomePerDay) })
        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, inkBlack, RoundedCornerShape(14.dp))
        ) {
            Text("Close", color = inkBlack)
        }
        Spacer(Modifier.height(8.dp))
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
            .border(2.dp, inkBlack, RoundedCornerShape(16.dp))
            .background(paperCream, RoundedCornerShape(16.dp))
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
            color = inkBlack
        )
    }
}

@Composable
private fun MonthlyExpenseForm(
    onCancel: () -> Unit,
    onSave: (Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }

    ModalForm(title = "Add monthly expense") {
        Text(
            text = "Recurring outlays. Counted per day across the current month.",
            style = MaterialTheme.typography.bodyMedium,
            color = inkBlack.copy(alpha = 0.7f)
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
            onSave = { onSave(amount.toDoubleOrNull() ?: 0.0) },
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
    var selectedColor by remember { mutableStateOf(candySwatches.first()) }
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
                    color = balanceRed
                )
            } else {
                Text(
                    text = "Goes under category",
                    style = MaterialTheme.typography.labelMedium,
                    color = inkBlack.copy(alpha = 0.72f)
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
            color = inkBlack.copy(alpha = 0.72f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            candySwatches.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(color, CircleShape)
                        .border(
                            width = if (color == selectedColor) 3.dp else 1.dp,
                            color = if (color == selectedColor) inkBlack else inkBlack.copy(alpha = 0.3f),
                            shape = CircleShape
                        )
                        .pointerInput(color) {
                            detectTapGestures(onTap = { selectedColor = color })
                        }
                )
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
}

@Composable
private fun ParentCategoryRow(
    categories: List<BudgetCategory>,
    selectedId: Long?,
    onSelect: (Long) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        categories.take(6).forEach { category ->
            val selected = category.id == selectedId
            Box(
                modifier = Modifier
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) inkBlack else inkBlack.copy(alpha = 0.3f),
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
                    color = inkBlack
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
    val bg = if (selected) inkBlack else paperCream
    val fg = if (selected) paperCream else inkBlack
    Box(
        modifier = modifier
            .border(2.dp, inkBlack, RoundedCornerShape(14.dp))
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

    ModalForm(title = "Income per workday") {
        Text(
            text = "What you make on a typical working day. Drives the main number.",
            style = MaterialTheme.typography.bodyMedium,
            color = inkBlack.copy(alpha = 0.7f)
        )
        ModalTextField(
            value = amount,
            onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = "Daily income",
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
                    .border(1.dp, inkBlack, CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = subcategory.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = inkBlack
            )
        }
        ModalTextField(
            value = amount,
            onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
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
            saveEnabled = amount.toDoubleOrNull()?.let { it > 0.0 } == true
        )
    }
}

@Composable
private fun ModalForm(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = inkBlack
        )
        content()
        Spacer(Modifier.height(8.dp))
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
        prefix = prefix?.let { { Text(it, color = inkBlack) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalization
        ),
        textStyle = LocalTextStyle.current.copy(color = inkBlack),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = inkBlack,
            unfocusedTextColor = inkBlack,
            disabledTextColor = inkBlack,
            cursorColor = inkBlack,
            focusedBorderColor = inkBlack,
            unfocusedBorderColor = inkBlack.copy(alpha = 0.4f),
            focusedLabelColor = inkBlack,
            unfocusedLabelColor = inkBlack.copy(alpha = 0.7f)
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
                .border(2.dp, inkBlack, RoundedCornerShape(14.dp))
        ) {
            Text("Cancel", color = inkBlack)
        }
        Button(
            onClick = onSave,
            enabled = saveEnabled,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = stickyRed,
                contentColor = Color.White,
                disabledContainerColor = stickyRed.copy(alpha = 0.4f),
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
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialMillis = initial.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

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

private fun formatMoney(value: Double): String {
    val rounded = Math.round(value * 100.0) / 100.0
    return if (rounded == rounded.toLong().toDouble()) {
        "$" + "%,d".format(rounded.toLong())
    } else {
        "$" + "%,.2f".format(rounded)
    }
}

@Preview(showBackground = true)
@Composable
private fun StickyBudgetAppPreview() {
    StickyBudgetTheme(dynamicColor = false) {
        StickyBudgetApp()
    }
}
