package my.abchanzi.studio.ui.tracing

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import my.abchanzi.studio.data.model.ScriptCategory
import my.abchanzi.studio.data.model.TracingItem
import my.abchanzi.studio.tracing.Point2D
import my.abchanzi.studio.tracing.StrokeResampler
import my.abchanzi.studio.tracing.SvgCommand
import my.abchanzi.studio.tracing.SvgPathData
import my.abchanzi.studio.tracing.TracingEvent
import my.abchanzi.studio.tracing.TracingState
import my.abchanzi.studio.ui.theme.ActiveGuideLineColor
import my.abchanzi.studio.ui.theme.CompletedStrokePalette
import my.abchanzi.studio.ui.theme.GuideStrokeColor
import my.abchanzi.studio.ui.theme.SkyBlue
import my.abchanzi.studio.ui.theme.SkyBlueDark
import my.abchanzi.studio.ui.theme.SoftPaperTint
import my.abchanzi.studio.ui.theme.SunshineGold
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun TracingCanvas(
    item: TracingItem,
    state: TracingState,
    demoTrigger: Int,
    demoSingleStrokeIndex: Int?,
    burstTrigger: Int,
    onTouchDown: (Point2D) -> Unit,
    onTouchMove: (Point2D) -> Unit,
    onTouchUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnDown by rememberUpdatedState(onTouchDown)
    val currentOnMove by rememberUpdatedState(onTouchMove)
    val currentOnUp by rememberUpdatedState(onTouchUp)

    val parsedHanziPaths = remember(item.id, item.svgStrokeOutlines) {
        if (item.svgStrokeOutlines.isEmpty()) emptyList()
        else item.svgStrokeOutlines.map { SvgPathData.parse(it) }
    }

    val resampledStrokes = remember(item.id) {
        item.strokes.map { StrokeResampler.resample(it) }
    }

    // Glowing comet demo animation
    val demoProgress = remember(item.id) { Animatable(0f) }
    var isDemoRunning by remember(item.id) { mutableStateOf(false) }
    var demoStrokeCursor by remember(item.id) { mutableStateOf(0) }

    LaunchedEffect(item.id, demoTrigger) {
        if (demoTrigger <= 0) return@LaunchedEffect
        isDemoRunning = true
        val strokeRange = if (demoSingleStrokeIndex != null && demoSingleStrokeIndex in resampledStrokes.indices) {
            demoSingleStrokeIndex..demoSingleStrokeIndex
        } else {
            resampledStrokes.indices
        }
        for (idx in strokeRange) {
            demoStrokeCursor = idx
            demoProgress.snapTo(0f)
            val len = resampledStrokes[idx].totalLength.coerceAtLeast(180f)
            val durationMs = (len * 1.15f).toInt().coerceIn(420, 1100)
            demoProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
        }
        isDemoRunning = false
    }

    // Pulsing badge animation on the active stroke start point
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    // Lightweight particle sparks for completed strokes
    val particlePool = remember { ParticlePool(capacity = 90) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }
    var particleTick by remember { mutableLongStateOf(0L) }
    var lastCanvasSize by remember { mutableStateOf(600f) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger <= 0) return@LaunchedEffect
        val burstIndex = (state.activeStrokeIndex - 1).coerceIn(0, resampledStrokes.lastIndex)
        val anchor = resampledStrokes[burstIndex].checkpoints.last()
        val s = lastCanvasSize / StrokeResampler.GRID_SIZE
        particlePool.emitBurst(anchor.x * s, anchor.y * s, count = 20, speed = 260f, starsOnly = true)
        lastFrameNanos = 0L
        while (particlePool.hasActive()) {
            withFrameNanos { nanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((nanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    particlePool.update(dt)
                }
                lastFrameNanos = nanos
                particleTick = nanos
            }
        }
    }

    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(SoftPaperTint)
            .border(4.dp, SkyBlue.copy(alpha = 0.35f), shape)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(item.id) {
                    awaitEachGesture {
                        // Rule 7: only process the FIRST finger; ignore all secondary pointers.
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val activePointerId: PointerId = firstDown.id
                        val scale = StrokeResampler.GRID_SIZE / size.width.toFloat().coerceAtLeast(1f)
                        firstDown.consume()
                        currentOnDown(Point2D(firstDown.position.x * scale, firstDown.position.y * scale))

                        while (true) {
                            val event = awaitPointerEvent()
                            val tracked = event.changes.firstOrNull { it.id == activePointerId }
                                ?: break
                            if (!tracked.pressed) {
                                tracked.consume()
                                currentOnUp()
                                break
                            }
                            tracked.consume()
                            currentOnMove(Point2D(tracked.position.x * scale, tracked.position.y * scale))
                        }
                    }
                }
        ) {
            // Read tick to animate particle frames smoothly at 60fps
            @Suppress("UNUSED_EXPRESSION")
            particleTick
            val canvasSide = size.minDimension
            lastCanvasSize = canvasSide
            val s = canvasSide / StrokeResampler.GRID_SIZE

            // 1. Subtle preschool guide lines (Hanzi Mi-zi-ge vs Latin ruled paper)
            drawGuideGrid(item.category, canvasSide)

            // 2. Background full letter silhouette (all strokes)
            if (parsedHanziPaths.isNotEmpty()) {
                parsedHanziPaths.forEachIndexed { idx, cmds ->
                    val path = buildComposePath(cmds, s)
                    val isDone = idx in state.completedStrokeIndices
                    if (isDone) {
                        val color = CompletedStrokePalette[idx % CompletedStrokePalette.size]
                        drawPath(path = path, color = color)
                    } else {
                        drawPath(path = path, color = GuideStrokeColor)
                    }
                }
            } else {
                val baseWidth = 74f * s
                item.strokes.forEachIndexed { idx, pts ->
                    val isDone = idx in state.completedStrokeIndices
                    val color = if (isDone) {
                        CompletedStrokePalette[idx % CompletedStrokePalette.size]
                    } else {
                        GuideStrokeColor
                    }
                    drawStrokePolyline(pts, s, color, baseWidth)
                }
            }

            // 3. Active stroke dashed centerline + directional arrowheads + pulsing number badge
            val activeIdx = state.activeStrokeIndex
            if (!state.isItemCompleted && activeIdx in resampledStrokes.indices) {
                val activeStroke = resampledStrokes[activeIdx]
                val activeColor = CompletedStrokePalette[activeIdx % CompletedStrokePalette.size]

                // Highlight active stroke guide slightly
                if (activeIdx in parsedHanziPaths.indices) {
                    val path = buildComposePath(parsedHanziPaths[activeIdx], s)
                    drawPath(path = path, color = activeColor.copy(alpha = 0.22f))
                } else {
                    drawStrokePolyline(item.strokes[activeIdx], s, activeColor.copy(alpha = 0.22f), 78f * s)
                }

                if (activeStroke.isShortStroke) {
                    val anchor = activeStroke.checkpoints.first()
                    val cx = anchor.x * s
                    val cy = anchor.y * s
                    drawCircle(
                        color = activeColor.copy(alpha = 0.28f),
                        radius = 48f * s * pulseScale,
                        center = Offset(cx, cy)
                    )
                    drawNumberBadge(cx, cy, (activeIdx + 1).toString(), activeColor, 34f * s * pulseScale)
                } else {
                    // Dashed guide line
                    val guidePath = polylineToPath(activeStroke.originalPoints, s)
                    drawPath(
                        path = guidePath,
                        color = ActiveGuideLineColor,
                        style = Stroke(
                            width = 8f * s,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f * s, 18f * s), 0f)
                        )
                    )
                    // Directional arrowhead near 75% of stroke
                    drawDirectionalArrow(activeStroke.checkpoints, s, activeColor)

                    // Active user trail
                    if (state.activeTrail.size >= 2) {
                        drawStrokePolyline(
                            state.activeTrail,
                            s,
                            activeColor,
                            width = 58f * s
                        )
                    }

                    // Pulsing numbered start circle
                    val startPt = activeStroke.checkpoints.first()
                    val badgeRadius = 36f * s * if (state.isDrawing) 0.92f else pulseScale
                    drawCircle(
                        color = SunshineGold.copy(alpha = 0.35f),
                        radius = badgeRadius * 1.38f,
                        center = Offset(startPt.x * s, startPt.y * s)
                    )
                    drawNumberBadge(
                        startPt.x * s,
                        startPt.y * s,
                        (activeIdx + 1).toString(),
                        SkyBlueDark,
                        badgeRadius
                    )
                }
            }

            // 4. Glowing comet stroke demo overlay
            if (isDemoRunning && demoStrokeCursor in resampledStrokes.indices) {
                val stroke = resampledStrokes[demoStrokeCursor]
                drawDemoComet(stroke.checkpoints, demoProgress.value, s)
            }

            // 5. Star sparkle particles
            for (p in particlePool.particles) {
                if (!p.active) continue
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                rotate(p.rotation, Offset(p.x, p.y)) {
                    if (p.isStar) {
                        drawMiniStar(Offset(p.x, p.y), p.size, p.color.copy(alpha = alpha))
                    } else {
                        drawCircle(p.color.copy(alpha = alpha), radius = p.size * 0.45f, center = Offset(p.x, p.y))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawGuideGrid(category: ScriptCategory, side: Float) {
    val lineColor = Color(0xFFD8E4EE).copy(alpha = 0.7f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
    if (category == ScriptCategory.HANZI) {
        // Traditional Mi-zi-ge calligraphy grid
        drawLine(lineColor, Offset(side / 2f, 0f), Offset(side / 2f, side), strokeWidth = 3f, pathEffect = dash)
        drawLine(lineColor, Offset(0f, side / 2f), Offset(side, side / 2f), strokeWidth = 3f, pathEffect = dash)
        drawLine(lineColor.copy(alpha = 0.45f), Offset(0f, 0f), Offset(side, side), strokeWidth = 2f, pathEffect = dash)
        drawLine(lineColor.copy(alpha = 0.45f), Offset(side, 0f), Offset(0f, side), strokeWidth = 2f, pathEffect = dash)
    } else {
        // Preschool handwriting lines (top, midline, baseline)
        val s = side / StrokeResampler.GRID_SIZE
        drawLine(lineColor, Offset(0f, 180f * s), Offset(side, 180f * s), strokeWidth = 2.5f)
        drawLine(lineColor, Offset(0f, 390f * s), Offset(side, 390f * s), strokeWidth = 2.5f, pathEffect = dash)
        drawLine(Color(0xFF90CAF9).copy(alpha = 0.85f), Offset(0f, 795f * s), Offset(side, 795f * s), strokeWidth = 3.5f)
    }
}

private fun buildComposePath(commands: List<SvgCommand>, s: Float): Path {
    val path = Path()
    for (cmd in commands) {
        when (cmd) {
            is SvgCommand.MoveTo -> path.moveTo(cmd.point.x * s, cmd.point.y * s)
            is SvgCommand.LineTo -> path.lineTo(cmd.point.x * s, cmd.point.y * s)
            is SvgCommand.QuadTo -> path.quadraticTo(
                cmd.control.x * s, cmd.control.y * s,
                cmd.end.x * s, cmd.end.y * s
            )
            is SvgCommand.CubicTo -> path.cubicTo(
                cmd.control1.x * s, cmd.control1.y * s,
                cmd.control2.x * s, cmd.control2.y * s,
                cmd.end.x * s, cmd.end.y * s
            )
            SvgCommand.Close -> path.close()
        }
    }
    return path
}

private fun polylineToPath(points: List<Point2D>, s: Float): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x * s, points[0].y * s)
    for (i in 1 until points.size) {
        path.lineTo(points[i].x * s, points[i].y * s)
    }
    return path
}

private fun DrawScope.drawStrokePolyline(points: List<Point2D>, s: Float, color: Color, width: Float) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(color = color, radius = width * 0.55f, center = Offset(points[0].x * s, points[0].y * s))
        return
    }
    if (StrokeResampler.polylineLength(points) < StrokeResampler.SHORT_STROKE_THRESHOLD) {
        val cx = points.map { it.x }.average().toFloat() * s
        val cy = points.map { it.y }.average().toFloat() * s
        drawCircle(color = color, radius = width * 0.52f, center = Offset(cx, cy))
        return
    }
    drawPath(
        path = polylineToPath(points, s),
        color = color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawDirectionalArrow(checkpoints: List<Point2D>, s: Float, color: Color) {
    if (checkpoints.size < 3) return
    val idx = (checkpoints.size * 0.65f).toInt().coerceIn(1, checkpoints.lastIndex)
    val prev = checkpoints[idx - 1]
    val curr = checkpoints[idx]
    val angle = atan2((curr.y - prev.y).toDouble(), (curr.x - prev.x).toDouble()).toFloat()
    val cx = curr.x * s
    val cy = curr.y * s
    val arrowLen = 28f * s

    val p1 = Offset(cx - arrowLen * cos(angle - 0.55f), cy - arrowLen * sin(angle - 0.55f))
    val p2 = Offset(cx, cy)
    val p3 = Offset(cx - arrowLen * cos(angle + 0.55f), cy - arrowLen * sin(angle + 0.55f))
    val arrowPath = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
    }
    drawPath(
        path = arrowPath,
        color = color,
        style = Stroke(width = 10f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawDemoComet(checkpoints: List<Point2D>, progress: Float, s: Float) {
    if (checkpoints.isEmpty()) return
    val p = progress.coerceIn(0f, 1f)
    if (checkpoints.size == 1) {
        val cx = checkpoints[0].x * s
        val cy = checkpoints[0].y * s
        drawCircle(
            brush = Brush.radialGradient(listOf(SunshineGold, Color.Transparent), center = Offset(cx, cy), radius = 64f * s),
            radius = 64f * s,
            center = Offset(cx, cy)
        )
        drawCircle(color = SunshineGold, radius = 26f * s, center = Offset(cx, cy))
        return
    }
    val scaledPos = p * checkpoints.lastIndex
    val whole = scaledPos.toInt().coerceIn(0, checkpoints.lastIndex - 1)
    val frac = scaledPos - whole
    val tip = checkpoints[whole].lerp(checkpoints[whole + 1], frac)

    // Draw luminous comet tail up to current point
    val tailPath = Path().apply {
        moveTo(checkpoints[0].x * s, checkpoints[0].y * s)
        for (i in 1..whole) {
            lineTo(checkpoints[i].x * s, checkpoints[i].y * s)
        }
        lineTo(tip.x * s, tip.y * s)
    }
    drawPath(
        path = tailPath,
        color = SunshineGold.copy(alpha = 0.72f),
        style = Stroke(width = 32f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    val tx = tip.x * s
    val ty = tip.y * s
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, SunshineGold, Color.Transparent),
            center = Offset(tx, ty),
            radius = 52f * s
        ),
        radius = 52f * s,
        center = Offset(tx, ty)
    )
    drawCircle(color = Color.White, radius = 16f * s, center = Offset(tx, ty))
}

private fun DrawScope.drawNumberBadge(cx: Float, cy: Float, label: String, color: Color, radius: Float) {
    drawCircle(color = color, radius = radius, center = Offset(cx, cy))
    drawCircle(color = Color.White, radius = radius, center = Offset(cx, cy), style = Stroke(width = radius * 0.14f))
    val paint = android.graphics.Paint().apply {
        this.color = android.graphics.Color.WHITE
        textSize = radius * 1.15f
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }
    val textY = cy - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(label, cx, textY, paint)
}

private fun DrawScope.drawMiniStar(center: Offset, outerRadius: Float, color: Color) {
    val path = Path()
    val inner = outerRadius * 0.45f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else inner
        val angle = (-PI / 2.0) + (i * PI / 5.0)
        val x = center.x + r * cos(angle).toFloat()
        val y = center.y + r * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}
