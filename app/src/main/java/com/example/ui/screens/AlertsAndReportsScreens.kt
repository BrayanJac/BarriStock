package com.example.ui.screens

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.model.UiState
import com.example.report.CategorySlice
import com.example.report.ChartBucket
import com.example.report.ProductReportRow
import com.example.report.ReportData
import com.example.report.ReportPeriod
import com.example.ui.components.CenteredPageContainer
import com.example.ui.components.SearchBar
import com.example.ui.components.formatMoney
import com.example.ui.components.productIcon
import com.example.ui.theme.LocalBarriStockExtraColors
import com.example.util.matchesSearch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AlertsScreen(
    products: List<Product>,
    onRestockProduct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalBarriStockExtraColors.current
    val lowStockProducts = products.filter { it.isLowStock }.sortedBy { it.stock }

    CenteredPageContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (lowStockProducts.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Inventario saludable",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Sin alertas pendientes",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Todos tus productos superan el stock mínimo recomendado.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                val primaryAlert = lowStockProducts.first()
                val secondaryAlerts = lowStockProducts.drop(1)

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .clip(CircleShape)
                                .background(extraColors.warningContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Alerta de stock bajo",
                                tint = extraColors.warning,
                                modifier = Modifier.size(64.dp)
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Stock bajo: ${primaryAlert.fullName.lowercase(Locale.getDefault())}, ${primaryAlert.stock} unidades",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Por debajo del mínimo recomendado (${primaryAlert.minStock} unidades).",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Button(
                                    onClick = { onRestockProduct(primaryAlert.id) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("alert_restock_primary")
                                ) {
                                    Text(
                                        text = "Reabastecer ahora",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                if (secondaryAlerts.isNotEmpty()) {
                    item {
                        Text(
                            text = "Otros avisos",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    items(secondaryAlerts, key = { it.id }) { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Quedan ${item.stock} unidades",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onRestockProduct(item.id) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("alert_restock_${item.id}")
                                ) {
                                    Text(
                                        text = "Reabastecer",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyReportScreen(
    state: UiState<ReportData>,
    onPeriodChange: (ReportPeriod) -> Unit,
    onOpenProductReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val data = (state as? UiState.Success)?.data
    CenteredPageContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ReportHeader(
                    isDailySelected = true,
                    periods = DAILY_PERIODS,
                    selectedPeriod = data?.summary?.period ?: ReportPeriod.WEEK,
                    onSelectDaily = {},
                    onSelectByProduct = onOpenProductReport,
                    onPeriodChange = onPeriodChange
                )
            }

            when {
                data != null -> {
                    val summary = data.summary
                    val comparedTo = if (summary.period == ReportPeriod.TODAY) "ayer" else "periodo anterior"

                    item {
                        val v = variationLabel(summary.salesVariationPercent, comparedTo)
                        DailyMetricCard(
                            title = "Ventas",
                            value = formatMoney(summary.sales, forceDecimals = false),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            icon = Icons.Outlined.Payments,
                            subtitle = v?.first,
                            subtitleColor = v?.second ?: MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        val v = variationLabel(summary.profitVariationPercent, comparedTo)
                        DailyMetricCard(
                            title = "Ganancias",
                            value = formatMoney(summary.profit, forceDecimals = false),
                            valueColor = MaterialTheme.colorScheme.primary,
                            icon = Icons.Outlined.TrendingUp,
                            subtitle = v?.first,
                            subtitleColor = v?.second ?: MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        val units = if (summary.purchasesUnits == 1L) "1 unidad ingresada"
                        else "${summary.purchasesUnits} unidades ingresadas"
                        DailyMetricCard(
                            title = "Compras registradas",
                            value = formatMoney(summary.purchasesCost, forceDecimals = false),
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            icon = Icons.Outlined.ShoppingCart,
                            subtitle = units,
                            subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        SalesBarChartCard(
                            title = if (summary.period == ReportPeriod.TODAY) "Ventas por franja horaria" else "Ventas por día",
                            buckets = summary.buckets,
                            total = summary.sales
                        )
                    }
                    item {
                        CategoryDonutCard(
                            categories = summary.categories,
                            total = summary.sales
                        )
                    }
                }

                state is UiState.Error -> item {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                else -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

private val DAILY_PERIODS = listOf(ReportPeriod.TODAY, ReportPeriod.WEEK, ReportPeriod.MONTH)
private val PRODUCT_PERIODS = ReportPeriod.entries.toList()

private val CategoryColors = listOf(
    Color(0xFF15803D),
    Color(0xFF2A9D8F),
    Color(0xFFE9A23B),
    Color(0xFFB64C62),
    Color(0xFF4F7CAC),
    Color(0xFF8E6BBF),
    Color(0xFF5E8F6B)
)
private val OthersColor = Color(0xFF9AA39A)

@Composable
private fun variationLabel(percent: Int?, comparedTo: String): Pair<String, Color>? {
    if (percent == null) return null
    val (arrow, color) = when {
        percent > 0 -> "▲" to MaterialTheme.colorScheme.primary
        percent < 0 -> "▼" to MaterialTheme.colorScheme.error
        else -> "■" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    return "$arrow ${kotlin.math.abs(percent)}% vs $comparedTo" to color
}

@Composable
private fun ReportHeader(
    isDailySelected: Boolean,
    periods: List<ReportPeriod>,
    selectedPeriod: ReportPeriod,
    onSelectDaily: () -> Unit,
    onSelectByProduct: () -> Unit,
    onPeriodChange: (ReportPeriod) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = "Reportes",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        ReportModeSwitcher(
            isDailySelected = isDailySelected,
            onSelectDaily = onSelectDaily,
            onSelectByProduct = onSelectByProduct
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            periods.forEach { period ->
                FilterChip(
                    selected = period == selectedPeriod,
                    onClick = { onPeriodChange(period) },
                    label = { Text(period.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("report_period_${period.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun DailyMetricCard(
    title: String,
    value: String,
    valueColor: Color,
    icon: ImageVector,
    subtitle: String? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.displayLarge,
                    color = valueColor
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = subtitleColor
                    )
                }
            }
        }
    }
}

@Composable
private fun SalesBarChartCard(
    title: String,
    buckets: List<ChartBucket>,
    total: Double
) {
    val barColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
    val lastBarColor = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    val gridColor = MaterialTheme.colorScheme.surfaceContainer
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primaryTextColor = MaterialTheme.colorScheme.primary.toArgb()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${formatMoney(total, forceDecimals = false)} total",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (total <= 0.0) {
                EmptyChartMessage("Sin ventas registradas en este periodo")
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val count = buckets.size
                    val baseLineY = size.height * 0.80f
                    val topPadding = size.height * 0.16f
                    val usableHeight = (baseLineY - topPadding).coerceAtLeast(24f)
                    val maxVal = buckets.maxOf { it.value }.coerceAtLeast(0.01)
                    val showValues = count <= 8

                    drawLine(axisColor, Offset(12f, baseLineY), Offset(size.width - 12f, baseLineY), strokeWidth = 2f)
                    drawLine(gridColor, Offset(12f, topPadding + usableHeight * 0.5f), Offset(size.width - 12f, topPadding + usableHeight * 0.5f), strokeWidth = 2f)

                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.6f).coerceIn(4f, 92f)

                    val valuePaint = Paint().apply {
                        isAntiAlias = true
                        textAlign = Paint.Align.CENTER
                        textSize = 11.dp.toPx()
                    }
                    val labelPaint = Paint().apply {
                        isAntiAlias = true
                        color = subTextColor
                        textAlign = Paint.Align.CENTER
                        textSize = 11.dp.toPx()
                    }

                    buckets.forEachIndexed { index, bucket ->
                        val isLast = index == count - 1
                        val centerX = slotWidth * (index + 0.5f)
                        val barHeight = if (bucket.value <= 0.0) 4f
                        else ((bucket.value / maxVal).toFloat() * usableHeight).coerceAtLeast(8f)
                        val barTop = baseLineY - barHeight
                        val radius = (barWidth / 3f).coerceAtMost(12f)

                        drawRoundRect(
                            color = when {
                                bucket.value <= 0.0 -> axisColor
                                isLast -> lastBarColor
                                else -> barColor
                            },
                            topLeft = Offset(centerX - barWidth / 2f, barTop),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(radius, radius)
                        )

                        if (showValues && bucket.value > 0.0) {
                            valuePaint.color = if (isLast) primaryTextColor else textColor
                            valuePaint.isFakeBoldText = isLast
                            drawContext.canvas.nativeCanvas.drawText(
                                formatMoney(bucket.value, forceDecimals = false),
                                centerX,
                                barTop - 10f,
                                valuePaint
                            )
                        }

                        val showLabel = count <= 8 || (count - 1 - index) % 5 == 0
                        if (showLabel) {
                            drawContext.canvas.nativeCanvas.drawText(
                                bucket.label,
                                centerX,
                                size.height - 6f,
                                labelPaint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChartMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp)
    )
}

@Composable
private fun CategoryDonutCard(
    categories: List<CategorySlice>,
    total: Double
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_category_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val categoryCount = categories.sumOf { if (it.isOthers) it.groupedCount else 1 }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ventas por categoría",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (categoryCount > 0) {
                    Text(
                        text = if (categoryCount == 1) "1 categoría" else "$categoryCount categorías",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (categories.isEmpty()) {
                EmptyChartMessage("Sin ventas registradas en este periodo")
            } else {
                val colors = categories.mapIndexed { i, c ->
                    if (c.isOthers) OthersColor else CategoryColors[i % CategoryColors.size]
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 22.dp.toPx()
                            val diameter = size.minDimension - strokeWidth
                            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                            var startAngle = -90f
                            categories.forEachIndexed { i, slice ->
                                val sweep = slice.fraction * 360f
                                drawArc(
                                    color = colors[i],
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter),
                                    style = Stroke(width = strokeWidth)
                                )
                                startAngle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Ventas",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(total, forceDecimals = false),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEachIndexed { i, slice ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(colors[i])
                                )
                                Text(
                                    text = if (slice.isOthers) "${slice.name} (${slice.groupedCount})" else slice.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${(slice.fraction * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductReportScreen(
    state: UiState<ReportData>,
    onPeriodChange: (ReportPeriod) -> Unit,
    onBackToSummary: () -> Unit,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val data = (state as? UiState.Success)?.data
    val rows = data?.productRows.orEmpty().filter { it.product.matchesSearch(query) }

    CenteredPageContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ReportHeader(
                    isDailySelected = false,
                    periods = PRODUCT_PERIODS,
                    selectedPeriod = data?.period ?: ReportPeriod.WEEK,
                    onSelectDaily = onBackToSummary,
                    onSelectByProduct = {},
                    onPeriodChange = onPeriodChange
                )
            }

            item {
                SearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Buscar producto",
                    tag = "report_product_search"
                )
            }

            when {
                data == null && state is UiState.Error -> item {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                data == null -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                rows.isEmpty() -> item {
                    EmptyChartMessage(
                        if (query.isNotBlank()) "Sin resultados para \"${query.trim()}\""
                        else "Aún no hay productos registrados"
                    )
                }

                else -> items(rows, key = { it.product.id }) { row ->
                    ProductReportCard(row = row, onClick = { onProductClick(row.product.id) })
                }
            }
        }
    }
}

@Composable
private fun ProductReportCard(
    row: ProductReportRow,
    onClick: () -> Unit
) {
    val product = row.product
    val isLow = product.isLowStock
    // The best seller gets a thick border; it stays red when its stock is low.
    val borderColor = when {
        isLow -> MaterialTheme.colorScheme.error
        row.isBestSeller -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val borderWidth = if (row.isBestSeller) 3.dp else 1.dp

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("report_product_${product.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = productIcon(product.iconKey),
                        contentDescription = null,
                        tint = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = product.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (row.isBestSeller) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = CircleShape,
                            modifier = Modifier.testTag("best_seller_badge")
                        ) {
                            Text(
                                text = "Más vendido",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = if (isLow) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isLow) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Stock: ${product.stock}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProductStatColumn(
                    label = "Vendidos",
                    value = "${row.unitsSold} uds",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                ProductStatColumn(
                    label = "Ingresos",
                    value = formatMoney(row.revenue),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                ProductStatColumn(
                    label = "Ganancia",
                    value = formatMoney(row.profit),
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ProductStatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor
        )
    }
}

@Composable
private fun ReportModeSwitcher(
    isDailySelected: Boolean,
    onSelectDaily: () -> Unit,
    onSelectByProduct: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = if (isDailySelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                contentColor = if (isDailySelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable(onClick = onSelectDaily)
                    .testTag("report_summary_button")
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Reportes",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Surface(
                color = if (!isDailySelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                contentColor = if (!isDailySelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable(onClick = onSelectByProduct)
                    .testTag("report_by_product_button")
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Por producto",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
