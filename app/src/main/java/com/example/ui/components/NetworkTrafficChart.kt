package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.engine.NetworkRequestLog
import com.example.engine.NetworkTrafficAggregator
import com.example.engine.TrafficDataPoint
import com.example.engine.TrafficTimeWindow
import com.example.ui.theme.ConsoleWarn
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.Status2xx
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Native Jetpack Compose real-time dual-series line chart visualizing incoming (RX) and
 * outgoing (TX) network traffic volume inside the DevTools overlay.
 */
@Composable
internal fun NetworkTrafficChartCard(
    logs: List<NetworkRequestLog>,
    isRecording: Boolean,
    modifier: Modifier = Modifier,
    fixedNowMs: Long? = null
) {
    var selectedWindow by remember { mutableStateOf(TrafficTimeWindow.LIVE_30S) }
    var isExpanded by remember { mutableStateOf(true) }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var liveClockMs by remember { mutableLongStateOf(fixedNowMs ?: System.currentTimeMillis()) }

    LaunchedEffect(isRecording, fixedNowMs) {
        if (fixedNowMs != null) {
            liveClockMs = fixedNowMs
            return@LaunchedEffect
        }
        while (isRecording) {
            liveClockMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    LaunchedEffect(logs.size, fixedNowMs) {
        if (fixedNowMs == null) {
            val maxLogTs = logs.maxOfOrNull { it.timestamp } ?: 0L
            liveClockMs = maxOf(System.currentTimeMillis(), maxLogTs)
        }
    }

    val effectiveNowMs = fixedNowMs ?: liveClockMs
    val snapshot = remember(logs, effectiveNowMs, selectedWindow) {
        NetworkTrafficAggregator.aggregate(
            logs = logs,
            nowMs = effectiveNowMs,
            window = selectedWindow
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "traffic_live_pulse")
    val liveDotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "traffic_live_dot_alpha"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .border(
                    width = 0.8.dp,
                    color = DevCyan.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(14.dp)
                )
                .testTag("network_traffic_chart_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Header: LIVE indicator + title + window selector + collapse button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = "Network traffic chart",
                            tint = DevCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Traffic Volume",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = (if (isRecording) Status2xx else ConsoleWarn).copy(alpha = 0.14f),
                            modifier = Modifier.testTag("traffic_chart_live_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .alpha(if (isRecording) liveDotAlpha else 1f)
                                        .clip(CircleShape)
                                        .background(if (isRecording) Status2xx else ConsoleWarn)
                                )
                                Text(
                                    text = if (isRecording) "LIVE" else "PAUSED",
                                    style = MonoSmallStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isRecording) Status2xx else ConsoleWarn
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TrafficTimeWindow.entries.forEach { windowOption ->
                            val isSelected = selectedWindow == windowOption
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) {
                                    DevCyan.copy(alpha = 0.2f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedWindow = windowOption
                                        selectedIndex = null
                                    }
                                    .testTag("traffic_window_${windowOption.tagSuffix}")
                            ) {
                                Text(
                                    text = windowOption.label,
                                    style = MonoSmallStyle,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) DevCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { isExpanded = !isExpanded },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("traffic_chart_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse traffic chart" else "Expand traffic chart",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Dual-series legend & totals (Incoming RX vs Outgoing TX)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TrafficLegendPill(
                            label = "IN",
                            valueText = NetworkTrafficAggregator.formatCompactBytes(snapshot.totalIncomingBytes),
                            color = DevCyan,
                            isIncoming = true,
                            tag = "traffic_total_in"
                        )
                        TrafficLegendPill(
                            label = "OUT",
                            valueText = NetworkTrafficAggregator.formatCompactBytes(snapshot.totalOutgoingBytes),
                            color = EmberOrange,
                            isIncoming = false,
                            tag = "traffic_total_out"
                        )
                    }
                    Text(
                        text = "Peak ${NetworkTrafficAggregator.formatCompactBytes(snapshot.peakBytes)}",
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("traffic_peak_label")
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val activePoint = selectedIndex?.let { idx -> snapshot.points.getOrNull(idx) }
                        if (activePoint != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("traffic_chart_tooltip")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${activePoint.label} (${activePoint.requestCount} req)",
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "↓ ${NetworkTrafficAggregator.formatCompactBytes(activePoint.incomingBytes)}",
                                            style = MonoSmallStyle,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DevCyan
                                        )
                                        Text(
                                            text = "↑ ${NetworkTrafficAggregator.formatCompactBytes(activePoint.outgoingBytes)}",
                                            style = MonoSmallStyle,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmberOrange
                                        )
                                    }
                                }
                            }
                        }

                        // Native Compose Canvas Dual-Series Line Chart
                        val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        val crosshairColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        val yMaxScale = maxOf(snapshot.peakBytes, 1024L)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.42f))
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(snapshot.points.size) {
                                        detectTapGestures { offset ->
                                            if (snapshot.points.size > 1 && size.width > 0) {
                                                val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                selectedIndex = (fraction * (snapshot.points.size - 1)).roundToInt()
                                            }
                                        }
                                    }
                                    .pointerInput(snapshot.points.size) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = { },
                                            onHorizontalDrag = { change, _ ->
                                                if (snapshot.points.size > 1 && size.width > 0) {
                                                    val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                    selectedIndex = (fraction * (snapshot.points.size - 1)).roundToInt()
                                                }
                                            }
                                        )
                                    }
                                    .testTag("network_traffic_canvas")
                            ) {
                                drawTrafficLineChart(
                                    points = snapshot.points,
                                    yMaxScale = yMaxScale,
                                    selectedIndex = selectedIndex,
                                    incomingColor = DevCyan,
                                    outgoingColor = EmberOrange,
                                    gridColor = gridColor,
                                    crosshairColor = crosshairColor
                                )
                            }

                            // Y-Axis Scale overlay labels (top / bottom)
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxSize()
                                    .padding(horizontal = 2.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = NetworkTrafficAggregator.formatCompactBytes(yMaxScale),
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = "0 B",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                )
                            }
                        }

                        // X-axis time ticks (Start / Mid / Now)
                        if (snapshot.points.size >= 3) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = snapshot.points.first().label,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = snapshot.points[snapshot.points.size / 2].label,
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "Now",
                                    style = MonoSmallStyle,
                                    fontWeight = FontWeight.Medium,
                                    color = DevCyan.copy(alpha = 0.9f)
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
private fun TrafficLegendPill(
    label: String,
    valueText: String,
    color: Color,
    isIncoming: Boolean,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.testTag(tag)
    ) {
        Icon(
            imageVector = if (isIncoming) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
            contentDescription = if (isIncoming) "Incoming network traffic" else "Outgoing network traffic",
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "$label $valueText",
            style = MonoSmallStyle,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

private fun DrawScope.drawTrafficLineChart(
    points: List<TrafficDataPoint>,
    yMaxScale: Long,
    selectedIndex: Int?,
    incomingColor: Color,
    outgoingColor: Color,
    gridColor: Color,
    crosshairColor: Color
) {
    if (points.size < 2 || size.width <= 0f || size.height <= 0f) return

    val topPad = 8.dp.toPx()
    val bottomPad = 6.dp.toPx()
    val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
    val baseY = topPad + chartHeight
    val stepX = size.width / (points.size - 1).toFloat()

    // Horizontal dashed gridlines at 0%, 50%, 100%
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
    for (level in 0..2) {
        val y = topPad + (chartHeight * (level / 2f))
        drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = if (level == 2) null else dashEffect
        )
    }

    val maxScaleFloat = yMaxScale.coerceAtLeast(1L).toFloat()
    val incomingCoords = points.mapIndexed { idx, pt ->
        val x = idx * stepX
        val normalized = (pt.incomingBytes.toFloat() / maxScaleFloat).coerceIn(0f, 1f)
        Offset(x, baseY - normalized * chartHeight)
    }
    val outgoingCoords = points.mapIndexed { idx, pt ->
        val x = idx * stepX
        val normalized = (pt.outgoingBytes.toFloat() / maxScaleFloat).coerceIn(0f, 1f)
        Offset(x, baseY - normalized * chartHeight)
    }

    // Draw Incoming (RX) smooth area & curve
    drawSmoothSeries(
        coords = incomingCoords,
        baseY = baseY,
        color = incomingColor,
        strokeWidth = 2.2.dp.toPx()
    )

    // Draw Outgoing (TX) smooth area & curve
    drawSmoothSeries(
        coords = outgoingCoords,
        baseY = baseY,
        color = outgoingColor,
        strokeWidth = 2.0.dp.toPx()
    )

    // Highlight latest points softly
    val lastIn = incomingCoords.last()
    val lastOut = outgoingCoords.last()
    drawCircle(color = incomingColor, radius = 3.2.dp.toPx(), center = lastIn)
    drawCircle(color = outgoingColor, radius = 3.0.dp.toPx(), center = lastOut)

    // Interactive touch crosshair & highlighted dots
    if (selectedIndex != null && selectedIndex in points.indices) {
        val cx = selectedIndex * stepX
        drawLine(
            color = crosshairColor,
            start = Offset(cx, topPad),
            end = Offset(cx, baseY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashEffect
        )
        drawCircle(
            color = incomingColor.copy(alpha = 0.3f),
            radius = 7.dp.toPx(),
            center = incomingCoords[selectedIndex]
        )
        drawCircle(
            color = incomingColor,
            radius = 3.8.dp.toPx(),
            center = incomingCoords[selectedIndex]
        )
        drawCircle(
            color = outgoingColor.copy(alpha = 0.3f),
            radius = 7.dp.toPx(),
            center = outgoingCoords[selectedIndex]
        )
        drawCircle(
            color = outgoingColor,
            radius = 3.8.dp.toPx(),
            center = outgoingCoords[selectedIndex]
        )
    }
}

private fun DrawScope.drawSmoothSeries(
    coords: List<Offset>,
    baseY: Float,
    color: Color,
    strokeWidth: Float
) {
    if (coords.size < 2) return
    val linePath = Path().apply {
        moveTo(coords.first().x, coords.first().y)
        for (i in 0 until coords.lastIndex) {
            val p0 = coords[i]
            val p1 = coords[i + 1]
            val controlX = (p0.x + p1.x) / 2f
            cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
        }
    }

    val fillPath = Path().apply {
        addPath(linePath)
        lineTo(coords.last().x, baseY)
        lineTo(coords.first().x, baseY)
        close()
    }

    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = 0.26f), color.copy(alpha = 0.01f)),
            startY = 0f,
            endY = baseY
        )
    )
    drawPath(
        path = linePath,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}
