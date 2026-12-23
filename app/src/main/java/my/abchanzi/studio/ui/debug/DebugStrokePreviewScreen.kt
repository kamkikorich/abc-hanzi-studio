package my.abchanzi.studio.ui.debug

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import my.abchanzi.studio.R
import my.abchanzi.studio.data.model.TracingItem
import my.abchanzi.studio.tracing.StrokeResampler
import my.abchanzi.studio.ui.theme.BerryPurple
import my.abchanzi.studio.ui.theme.BerrySoft
import my.abchanzi.studio.ui.theme.CompletedStrokePalette
import my.abchanzi.studio.ui.theme.CreamBackground
import my.abchanzi.studio.ui.theme.InkDark
import my.abchanzi.studio.ui.theme.InkMuted
import my.abchanzi.studio.ui.theme.TouchTargetMin

/**
 * Debug-only stroke preview screen (PRD Section 6) showing every letter/Hanzi
 * together with color-coded strokes and start order numbers for human QA.
 */
@Composable
fun DebugStrokePreviewScreen(
    items: List<TracingItem>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onBack,
                modifier = Modifier.size(TouchTargetMin),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = BerrySoft,
                    contentColor = BerryPurple
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.debug_preview_title),
                style = MaterialTheme.typography.headlineMedium,
                color = InkDark,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        ) {
                            val s = size.minDimension / StrokeResampler.GRID_SIZE
                            drawLine(Color(0xFFE0E6EE), Offset(0f, 795f * s), Offset(size.width, 795f * s), 2f)
                            item.strokes.forEachIndexed { idx, pts ->
                                val col = CompletedStrokePalette[idx % CompletedStrokePalette.size]
                                if (pts.size == 1 || StrokeResampler.polylineLength(pts) < StrokeResampler.SHORT_STROKE_THRESHOLD) {
                                    val anchor = pts.first()
                                    drawCircle(col, radius = 28f * s, center = Offset(anchor.x * s, anchor.y * s))
                                } else {
                                    val p = Path().apply {
                                        moveTo(pts[0].x * s, pts[0].y * s)
                                        for (k in 1 until pts.size) lineTo(pts[k].x * s, pts[k].y * s)
                                    }
                                    drawPath(p, col, style = Stroke(width = 24f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                                val start = pts.first()
                                drawCircle(Color.Black.copy(alpha = 0.78f), radius = 32f * s, center = Offset(start.x * s, start.y * s))
                                val paint = android.graphics.Paint().apply {
                                    color = android.graphics.Color.WHITE
                                    textSize = 40f * s
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    isFakeBoldText = true
                                    isAntiAlias = true
                                }
                                val ty = start.y * s - (paint.descent() + paint.ascent()) / 2f
                                drawContext.canvas.nativeCanvas.drawText((idx + 1).toString(), start.x * s, ty, paint)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${item.glyph} · ${stringResource(R.string.debug_strokes_count, item.strokes.size)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
