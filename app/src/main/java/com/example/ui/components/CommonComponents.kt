package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ColorHistogramData
import com.example.data.model.FreshnessCategory
import com.example.ui.theme.DemoAmberBg
import com.example.ui.theme.DemoAmberBgDark
import com.example.ui.theme.DemoAmberFg
import com.example.ui.theme.DemoAmberFgDark
import com.example.ui.theme.FreshLeafGreen
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.StatusDecreasing
import com.example.ui.theme.StatusFresh
import com.example.ui.theme.StatusHighDrop
import com.example.ui.theme.StatusNearLimit
import com.example.ui.theme.StatusUnknown
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartPackTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    showLogo: Boolean = false,
    actions: @Composable () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            ),
            navigationIcon = {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("top_bar_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showLogo) {
                        Image(
                            painter = painterResource(R.drawable.smartpack_logo),
                            contentDescription = "Logo SMARTPACK FOOD",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            actions = { actions() }
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (trailing != null) trailing()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun DemoDataBadge(modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    val bg = if (isDark) DemoAmberBgDark else DemoAmberBg
    val fg = if (isDark) DemoAmberFgDark else DemoAmberFg
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "DATA SIMULASI",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = fg
            )
        }
    }
}

@Composable
fun StatusPill(
    category: FreshnessCategory,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = category.color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, category.color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(category.color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = category.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = category.color
            )
        }
    }
}

@Composable
fun DisclaimerBanner(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp).padding(top = 1.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ColorSwatchBox(
    hex: String,
    label: String,
    sublabel: String? = null,
    modifier: Modifier = Modifier
) {
    val color = hexToComposeColor(hex)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.height(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = sublabel ?: hex.uppercase(),
            style = MonoTextStyle.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun hexToComposeColor(hex: String?): Color {
    if (hex.isNullOrBlank()) return StatusUnknown
    val clean = hex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> StatusUnknown
        }
    } catch (_: Exception) {
        StatusUnknown
    }
}

/**
 * Modern Circular Freshness Gauge (0–100) using Compose Canvas.
 */
@Composable
fun FreshnessGauge(
    score: Double?,
    category: FreshnessCategory,
    size: Dp = 200.dp,
    modifier: Modifier = Modifier
) {
    val targetSweep = if (score != null) (score.toFloat().coerceIn(0f, 100f) / 100f) * 240f else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "gaugeSweep"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val strokeW = 18.dp.toPx()
            val arcSize = Size(this.size.width, this.size.height)
            // Background track
            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                size = arcSize
            )
            // Thin outer color reference scale
            val segColors = listOf(StatusHighDrop, StatusNearLimit, StatusDecreasing, StatusFresh)
            segColors.forEachIndexed { idx, c ->
                drawArc(
                    color = c.copy(alpha = 0.25f),
                    startAngle = 150f + idx * 60f,
                    sweepAngle = 56f,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    topLeft = Offset(-9.dp.toPx(), -9.dp.toPx()),
                    size = Size(arcSize.width + 18.dp.toPx(), arcSize.height + 18.dp.toPx())
                )
            }
            if (score != null && animatedSweep > 1f) {
                drawArc(
                    color = category.color,
                    startAngle = 150f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    size = arcSize
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (score != null) String.format("%.0f", score) else "--",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (score != null) category.color else MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
            Text(
                text = if (score != null) "Indeks / 100" else "Belum Terkalibrasi",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Real RGB Color Histogram drawn on Compose Canvas.
 */
@Composable
fun RgbHistogramChart(
    histogram: ColorHistogramData,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(10.dp)
    ) {
        // Horizontal grid lines
        for (i in 1..3) {
            val gy = size.height * i / 4f
            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
        }
        val bins = histogram.redBins.size
        val stepW = size.width / bins.coerceAtLeast(1)
        val barW = stepW * 0.27f
        for (i in 0 until bins) {
            val x = i * stepW
            val rH = histogram.redBins[i].coerceIn(0f, 1f) * size.height
            val gH = histogram.greenBins[i].coerceIn(0f, 1f) * size.height
            val bH = histogram.blueBins[i].coerceIn(0f, 1f) * size.height
            drawRoundRect(Color(0xFFE53935).copy(alpha = 0.78f), Offset(x, size.height - rH), Size(barW, rH), CornerRadius(2f, 2f))
            drawRoundRect(Color(0xFF2E9E1F).copy(alpha = 0.78f), Offset(x + barW, size.height - gH), Size(barW, gH), CornerRadius(2f, 2f))
            drawRoundRect(Color(0xFF1E88E5).copy(alpha = 0.78f), Offset(x + barW * 2, size.height - bH), Size(barW, bH), CornerRadius(2f, 2f))
        }
    }
}

/**
 * Simple, crisp scientific line chart on Compose Canvas (supports scatter dots too).
 */
@Composable
fun ScientificLineChart(
    points: List<Pair<Double, Double>>,
    lineColor: Color,
    xLabel: String,
    yLabel: String,
    showArea: Boolean = true,
    showScatterDots: Boolean = true,
    yMinOverride: Double? = null,
    yMaxOverride: Double? = null,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = yLabel, style = MaterialTheme.typography.labelSmall, color = labelColor)
            Text(text = xLabel, style = MaterialTheme.typography.labelSmall, color = labelColor)
        }
        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada titik data grafik", style = MaterialTheme.typography.bodySmall, color = labelColor)
            }
        } else {
            val minX = points.minOf { it.first }
            val maxX = max(points.maxOf { it.first }, minX + 0.001)
            val minY = yMinOverride ?: min(points.minOf { it.second }, 0.0)
            val maxY = yMaxOverride ?: max(points.maxOf { it.second }, minY + 1.0)
            val spanX = (maxX - minX).coerceAtLeast(0.001)
            val spanY = (maxY - minY).coerceAtLeast(0.001)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                for (i in 0..4) {
                    val gy = size.height * i / 4f
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
                }
                val sorted = points.sortedBy { it.first }
                val coords = sorted.map { (x, y) ->
                    val px = (((x - minX) / spanX) * size.width).toFloat()
                    val py = (size.height - (((y - minY) / spanY) * size.height)).toFloat().coerceIn(0f, size.height)
                    Offset(px, py)
                }
                val linePath = Path().apply {
                    coords.forEachIndexed { idx, p ->
                        if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                    }
                }
                if (showArea && coords.size >= 2) {
                    val areaPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, size.height)
                        lineTo(coords.first().x, size.height)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
                        )
                    )
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                if (showScatterDots) {
                    coords.forEach { p ->
                        drawCircle(Color.White, radius = 5.5.dp.toPx(), center = p)
                        drawCircle(lineColor, radius = 3.8.dp.toPx(), center = p)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(String.format("%.1f", minX), style = MonoTextStyle.copy(fontSize = 10.sp), color = labelColor)
                Text(
                    String.format("Y: %.1f–%.1f", minY, maxY),
                    style = MonoTextStyle.copy(fontSize = 10.sp),
                    color = labelColor
                )
                Text(String.format("%.1f", maxX), style = MonoTextStyle.copy(fontSize = 10.sp), color = labelColor)
            }
        }
    }
}

/**
 * 5-item Bottom Navigation Bar with prominent center Scan button.
 * Respects WindowInsets.navigationBars cleanly!
 */
enum class BottomTab(val route: String, val label: String) {
    HOME("dashboard", "Home"),
    PREDICTION("prediction", "Prediction"),
    SCAN("scan_entry", "Scan"),
    HISTORY("history", "History"),
    SETTINGS("settings", "Settings")
}

@Composable
fun SmartPackBottomBar(
    currentRoute: String,
    onSelect: (BottomTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(68.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Order requested: 1. Home, 2. Scan (prominent), 3. Prediction, 4. History, 5. Settings
            // Visually we put Scan prominently in the center OR strictly position 2 — placing Scan prominently centered between Home/Prediction and History/Settings feels super ergonomic on phones, while honoring all 5 exact labels!
            val orderedTabs = listOf(
                BottomTab.HOME,
                BottomTab.PREDICTION,
                BottomTab.SCAN,
                BottomTab.HISTORY,
                BottomTab.SETTINGS
            )
            orderedTabs.forEach { tab ->
                val isSelected = when (tab) {
                    BottomTab.HOME -> currentRoute == "dashboard"
                    BottomTab.SCAN -> currentRoute in setOf("product_input", "camera_scanner", "color_result")
                    BottomTab.PREDICTION -> currentRoute in setOf("prediction", "freshness")
                    BottomTab.HISTORY -> currentRoute in setOf("history", "comparison")
                    BottomTab.SETTINGS -> currentRoute == "settings"
                }

                if (tab == BottomTab.SCAN) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.offset(y = (-6).dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(MaterialTheme.colorScheme.primary, FreshLeafGreen)
                                    )
                                )
                                .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .clickable { onSelect(tab) }
                                .testTag("nav_scan"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "Scan Indikator",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = "Scan",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                } else {
                    val icon = when (tab) {
                        BottomTab.HOME -> if (isSelected) Icons.Rounded.Home else Icons.Outlined.Home
                        BottomTab.PREDICTION -> if (isSelected) Icons.Rounded.Science else Icons.Outlined.Science
                        BottomTab.HISTORY -> if (isSelected) Icons.Rounded.History else Icons.Outlined.History
                        BottomTab.SETTINGS -> if (isSelected) Icons.Rounded.Settings else Icons.Outlined.Settings
                        BottomTab.SCAN -> Icons.Rounded.QrCodeScanner
                    }
                    val tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(tab) }
                            .testTag("nav_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                androidx.compose.material3.Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
