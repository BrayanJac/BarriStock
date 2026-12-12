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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.DailyStats
import com.example.model.Product
import com.example.ui.components.CenteredPageContainer
import com.example.ui.components.formatMoney
import com.example.ui.components.productIcon
import com.example.ui.theme.LocalBarriStockExtraColors
import java.util.Locale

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
    dailyStats: DailyStats,
    onOpenProductReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    CenteredPageContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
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
                        isDailySelected = true,
                        onSelectDaily = {},
                        onSelectByProduct = onOpenProductReport
                    )
                }
            }

            item {
                DailyMetricCard(
                    title = "Ventas",
                    value = formatMoney(dailyStats.salesTotal, forceDecimals = false),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    icon = Icons.Outlined.Payments
                )
            }

            item {
                DailyMetricCard(
                    title = "Ganancias",
                    value = formatMoney(dailyStats.profitTotal, forceDecimals = false),
                    valueColor = MaterialTheme.colorScheme.primary,
                    icon = Icons.Outlined.TrendingUp
                )
            }

            item {
                val ordersLabel = if (dailyStats.purchaseOrdersCount == 1L) "1 pedido" else "${dailyStats.purchaseOrdersCount} pedidos"
                DailyMetricCard(
                    title = "Compras registradas",
                    value = "$ordersLabel (${formatMoney(dailyStats.purchasesTotal, forceDecimals = false)})",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    icon = Icons.Outlined.ShoppingCart
                )
            }

            item {
                DailySalesBarChartCard(dailyStats = dailyStats)
            }

            item {
                ProfitTrendAreaChartCard()
            }
        }
    }
}

@Composable
private fun DailyMetricCard(
    title: String,
    value: String,
    valueColor: Color,
    icon: ImageVector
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
            }
        }
    }
}

@Composable
private fun DailySalesBarChartCard(dailyStats: DailyStats) {
    val extraColors = LocalBarriStockExtraColors.current
    val gridColor = MaterialTheme.colorScheme.surfaceContainer
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val subTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val primaryTextColor = MaterialTheme.colorScheme.primary.toArgb()

    val slots = listOf(
        "9:00" to dailyStats.slot9,
        "12:00" to dailyStats.slot12,
        "15:00" to dailyStats.slot15,
        "18:00" to dailyStats.slot18
    )
    val barColors = listOf(
        extraColors.chartBar1,
        extraColors.chartBar2,
        extraColors.chartBar3,
        extraColors.chartBar4
    )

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
                    text = "Ventas del Día",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "+${formatMoney(dailyStats.salesTotal, forceDecimals = false)} total",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val baseLineY = size.height * 0.80f
                val topPadding = size.height * 0.16f
                val usableHeight = (baseLineY - topPadding).coerceAtLeast(24f)
                val maxVal = slots.maxOf { it.second }.coerceAtLeast(10.0)

                drawLine(axisColor, Offset(12f, baseLineY), Offset(size.width - 12f, baseLineY), strokeWidth = 2f)
                drawLine(gridColor, Offset(12f, topPadding + usableHeight * 0.6f), Offset(size.width - 12f, topPadding + usableHeight * 0.6f), strokeWidth = 2f)
                drawLine(gridColor, Offset(12f, topPadding + usableHeight * 0.25f), Offset(size.width - 12f, topPadding + usableHeight * 0.25f), strokeWidth = 2f)

                val slotWidth = size.width / slots.size
                val barWidth = (slotWidth * 0.46f).coerceIn(28f, 92f)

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

                slots.forEachIndexed { index, (hourLabel, value) ->
                    val centerX = slotWidth * (index + 0.5f)
                    val barHeight = ((value / maxVal).toFloat() * usableHeight).coerceAtLeast(10f)
                    val barTop = baseLineY - barHeight

                    drawRoundRect(
                        color = barColors[index],
                        topLeft = Offset(centerX - barWidth / 2f, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )

                    valuePaint.color = if (index == slots.lastIndex) primaryTextColor else textColor
                    valuePaint.isFakeBoldText = index == slots.lastIndex
                    drawContext.canvas.nativeCanvas.drawText(
                        formatMoney(value, forceDecimals = false),
                        centerX,
                        barTop - 10f,
                        valuePaint
                    )

                    drawContext.canvas.nativeCanvas.drawText(
                        hourLabel,
                        centerX,
                        size.height - 6f,
                        labelPaint
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfitTrendAreaChartCard() {
    val lineColor = MaterialTheme.colorScheme.primaryContainer
    val dotColor = MaterialTheme.colorScheme.primary
    val fillTop = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    val fillBottom = MaterialTheme.colorScheme.surface.copy(alpha = 0.05f)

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
                    text = "Tendencia de ganancias",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "+18% vs ayer",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
            ) {
                val pointsNormalized = listOf(
                    0.06f to 0.79f,
                    0.25f to 0.55f,
                    0.43f to 0.62f,
                    0.61f to 0.36f,
                    0.79f to 0.45f,
                    0.94f to 0.16f
                )
                val bottomY = size.height * 0.86f
                val coords = pointsNormalized.map { (nx, ny) ->
                    Offset(nx * size.width, ny * size.height)
                }

                val areaPath = Path().apply {
                    moveTo(coords.first().x, bottomY)
                    coords.forEach { pt -> lineTo(pt.x, pt.y) }
                    lineTo(coords.last().x, bottomY)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(colors = listOf(fillTop, fillBottom))
                )

                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { pt -> lineTo(pt.x, pt.y) }
                }
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                drawCircle(
                    color = dotColor,
                    radius = 11f,
                    center = coords.last()
                )
            }
        }
    }
}

@Composable
fun ProductReportScreen(
    products: List<Product>,
    onBackToSummary: () -> Unit,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    CenteredPageContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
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
                        isDailySelected = false,
                        onSelectDaily = onBackToSummary,
                        onSelectByProduct = {}
                    )
                }
            }

            items(products, key = { it.id }) { product ->
                val isLow = product.isLowStock
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onProductClick(product.id) }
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
                                    color = MaterialTheme.colorScheme.onSurface
                                )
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProductStatColumn(
                                label = "Vendidos",
                                value = "${product.soldUnits} uds",
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            ProductStatColumn(
                                label = "Ingresos",
                                value = formatMoney(product.revenueTotal),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            ProductStatColumn(
                                label = "Ganancia",
                                value = formatMoney(product.profitTotal),
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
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
                        text = "Reporte diario",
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
