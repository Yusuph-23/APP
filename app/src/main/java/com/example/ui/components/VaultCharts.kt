package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.MoneyFormatters
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.MonetaryMediumStyle
import com.example.ui.theme.MonetarySmallStyle
import com.example.ui.viewmodel.BreakdownSlice
import com.example.ui.viewmodel.DailySpendPoint
import com.example.ui.viewmodel.MonthlyTrendPoint
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun IncomeExpenseTrendChart(
    points: List<MonthlyTrendPoint>,
    currencyCode: String,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    val ledgerColors = LocalLedgerColors.current
    val gridColor = ledgerColors.chartGrid.copy(alpha = 0.45f)
    val progress = remember { Animatable(0f) }

    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    var selectedIndex by remember(points) { mutableIntStateOf((points.size - 1).coerceAtLeast(0)) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (points.isEmpty() || points.all { it.incomeCents == 0L && it.expenseCents == 0L }) {
            Text(
                text = "Record earnings or expenses across months to reveal multi-month cashflow trends.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp)
            )
            return
        }

        val activePoint = points.getOrNull(selectedIndex)
        if (activePoint != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activePoint.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "In: ${MoneyFormatters.formatCents(activePoint.incomeCents, currencyCode, hideBalances)}",
                            style = MonetarySmallStyle,
                            color = ledgerColors.income
                        )
                        Text(
                            text = "Out: ${MoneyFormatters.formatCents(activePoint.expenseCents, currencyCode, hideBalances)}",
                            style = MonetarySmallStyle,
                            color = ledgerColors.expense
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        val maxValue = max(
            points.maxOfOrNull { max(it.incomeCents, it.expenseCents) } ?: 1L,
            100L
        )
        val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isNotEmpty()) {
                                val slotWidth = size.width.toFloat() / points.size
                                val tapped = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                                selectedIndex = tapped
                            }
                        }
                    }
            ) {
                val topPad = 14f
                val bottomPad = 16f
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val slotWidth = size.width / points.size.coerceAtLeast(1)

                // Horizontal grid lines
                for (i in 0..3) {
                    val y = topPad + (chartHeight / 3f) * i
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f,
                        pathEffect = if (i == 3) null else PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                }

                // Highlight selected slot
                if (selectedIndex in points.indices) {
                    drawRoundRect(
                        color = highlightColor,
                        topLeft = Offset(selectedIndex * slotWidth + 4f, 0f),
                        size = Size((slotWidth - 8f).coerceAtLeast(4f), size.height),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }

                val barWidth = (slotWidth * 0.24f).coerceIn(8f, 26f)
                val gapBetweenBars = (slotWidth * 0.08f).coerceIn(3f, 10f)
                val netPoints = mutableListOf<Offset>()

                points.forEachIndexed { index, pt ->
                    val centerX = index * slotWidth + slotWidth / 2f
                    val incomeRatio = (pt.incomeCents.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
                    val expenseRatio = (pt.expenseCents.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)

                    val incomeH = incomeRatio * chartHeight * progress.value
                    val expenseH = expenseRatio * chartHeight * progress.value

                    // Income bar
                    if (incomeH > 1f) {
                        drawRoundRect(
                            color = ledgerColors.income,
                            topLeft = Offset(centerX - barWidth - gapBetweenBars / 2f, topPad + chartHeight - incomeH),
                            size = Size(barWidth, incomeH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }

                    // Expense bar
                    if (expenseH > 1f) {
                        drawRoundRect(
                            color = ledgerColors.expense,
                            topLeft = Offset(centerX + gapBetweenBars / 2f, topPad + chartHeight - expenseH),
                            size = Size(barWidth, expenseH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }

                    val netClamped = pt.netCents.coerceAtLeast(0L)
                    val netRatio = (netClamped.toFloat() / maxValue.toFloat()).coerceIn(0f, 1f)
                    val netY = topPad + chartHeight - (netRatio * chartHeight * progress.value)
                    netPoints.add(Offset(centerX, netY))
                }

                // Draw Net Savings trend line
                if (netPoints.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(netPoints.first().x, netPoints.first().y)
                        for (i in 1 until netPoints.size) {
                            val prev = netPoints[i - 1]
                            val curr = netPoints[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = ledgerColors.brass,
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                    netPoints.forEachIndexed { idx, pt ->
                        drawCircle(
                            color = if (idx == selectedIndex) ledgerColors.brass else Color.White,
                            radius = if (idx == selectedIndex) 7f else 5f,
                            center = pt
                        )
                        drawCircle(
                            color = ledgerColors.brass,
                            radius = if (idx == selectedIndex) 7f else 5f,
                            center = pt,
                            style = Stroke(width = 2.5f)
                        )
                    }
                }
            }
        }

        // X-axis labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEachIndexed { index, pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    color = if (index == selectedIndex) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ChartLegendItem(color = ledgerColors.income, label = "Earnings")
            ChartLegendItem(color = ledgerColors.expense, label = "Expenses")
            ChartLegendItem(color = ledgerColors.brass, label = "Net Positive")
        }
    }
}

@Composable
fun SpendingPaceChart(
    dailyPoints: List<DailySpendPoint>,
    overallBudgetCents: Long?,
    currencyCode: String,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    val ledgerColors = LocalLedgerColors.current
    val gridColor = ledgerColors.chartGrid.copy(alpha = 0.45f)
    val progress = remember { Animatable(0f) }

    LaunchedEffect(dailyPoints, overallBudgetCents) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }

    val totalSpend = dailyPoints.lastOrNull()?.cumulativeExpenseCents ?: 0L
    if (dailyPoints.isEmpty() || totalSpend == 0L) {
        Text(
            text = "No expenses recorded for this month yet. Add expenses to track your cumulative daily pace against your budget.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 20.dp)
        )
        return
    }

    val ceiling = max(
        max(totalSpend, overallBudgetCents ?: 0L),
        100L
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Cumulative Spend",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = MoneyFormatters.formatCents(totalSpend, currencyCode, hideBalances),
                    style = MonetaryMediumStyle,
                    color = ledgerColors.expense
                )
            }
            if (overallBudgetCents != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Monthly Limit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = MoneyFormatters.formatCents(overallBudgetCents, currencyCode, hideBalances),
                        style = MonetaryMediumStyle,
                        color = ledgerColors.slate
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 14f
                val bottomPad = 12f
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                for (i in 0..2) {
                    val y = topPad + (chartHeight / 2f) * i
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                }

                // Draw budget ceiling dashed line if set
                if (overallBudgetCents != null && overallBudgetCents > 0L) {
                    val budgetRatio = (overallBudgetCents.toFloat() / ceiling.toFloat()).coerceIn(0f, 1f)
                    val budgetY = topPad + chartHeight - (budgetRatio * chartHeight)
                    drawLine(
                        color = ledgerColors.slate,
                        start = Offset(0f, budgetY),
                        end = Offset(size.width, budgetY),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                }

                val stepX = if (dailyPoints.size > 1) size.width / (dailyPoints.size - 1) else size.width
                val coords = dailyPoints.mapIndexed { idx, pt ->
                    val ratio = (pt.cumulativeExpenseCents.toFloat() / ceiling.toFloat()).coerceIn(0f, 1f)
                    val x = idx * stepX
                    val y = topPad + chartHeight - (ratio * chartHeight * progress.value)
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val strokePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            val prev = coords[i - 1]
                            val curr = coords[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(strokePath)
                        lineTo(coords.last().x, topPad + chartHeight)
                        lineTo(coords.first().x, topPad + chartHeight)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                ledgerColors.expense.copy(alpha = 0.28f),
                                ledgerColors.expense.copy(alpha = 0.02f)
                            )
                        )
                    )

                    drawPath(
                        path = strokePath,
                        color = ledgerColors.expense,
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )

                    val endPt = coords.last()
                    drawCircle(
                        color = ledgerColors.expense,
                        radius = 7f,
                        center = endPt
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Day 1",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Day ${(dailyPoints.size / 2).coerceAtLeast(1)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Day ${dailyPoints.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CategoryDonutChart(
    slices: List<BreakdownSlice>,
    currencyCode: String,
    hideBalances: Boolean,
    emptyMessage: String,
    modifier: Modifier = Modifier
) {
    val palette = listOf(
        Color(0xFF0F4C3A),
        Color(0xFF9A6B2F),
        Color(0xFFC23B2B),
        Color(0xFF2E5A88),
        Color(0xFF2F855A),
        Color(0xFFD97706),
        Color(0xFF6B4C9A),
        Color(0xFF0E7490)
    )

    if (slices.isEmpty()) {
        Text(
            text = emptyMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 20.dp)
        )
        return
    }

    val totalCents = slices.sumOf { it.amountCents }
    var selectedSliceIndex by remember(slices) { mutableIntStateOf(0) }
    val anim = remember { Animatable(0f) }

    LaunchedEffect(slices) {
        anim.snapTo(0f)
        anim.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(190.dp)
                    .pointerInput(slices) {
                        detectTapGestures { tap ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = tap.x - cx
                            val dy = tap.y - cy
                            val dist = hypot(dx, dy)
                            if (dist >= size.width * 0.22f) {
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                if (angle < 0f) angle += 360f
                                var acc = 0f
                                slices.forEachIndexed { idx, slice ->
                                    val sweep = (slice.percentage / 100f) * 360f
                                    if (angle in acc..(acc + sweep)) {
                                        selectedSliceIndex = idx
                                        return@detectTapGestures
                                    }
                                    acc += sweep
                                }
                            }
                        }
                    }
            ) {
                val strokeBase = size.width * 0.16f
                var startAngle = -90f
                slices.forEachIndexed { index, slice ->
                    val sweep = (slice.percentage / 100f) * 360f * anim.value
                    val isSelected = index == selectedSliceIndex
                    val color = palette[index % palette.size]
                    val strokeWidth = if (isSelected) strokeBase * 1.18f else strokeBase
                    val inset = strokeWidth / 2f + 6f
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += (slice.percentage / 100f) * 360f * anim.value
                }
            }

            val focused = slices.getOrNull(selectedSliceIndex)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = focused?.label ?: "Total",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = MoneyFormatters.formatCents(
                        focused?.amountCents ?: totalCents,
                        currencyCode,
                        hideBalances
                    ),
                    style = MonetaryMediumStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (focused != null) {
                    Text(
                        text = "${focused.percentage.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slices.forEachIndexed { index, slice ->
                val color = palette[index % palette.size]
                val isSelected = index == selectedSliceIndex
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { selectedSliceIndex = index },
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else {
                        Color.Transparent
                    },
                    border = if (isSelected) {
                        BorderStroke(1.dp, color.copy(alpha = 0.5f))
                    } else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${slice.percentage.toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = MoneyFormatters.formatCents(slice.amountCents, currencyCode, hideBalances),
                            style = MonetarySmallStyle,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
