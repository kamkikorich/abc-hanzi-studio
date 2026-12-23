package my.abchanzi.studio.ui.reward

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import my.abchanzi.studio.R
import my.abchanzi.studio.data.model.ScriptCategory
import my.abchanzi.studio.data.model.TracingItem
import my.abchanzi.studio.ui.theme.CoralSoft
import my.abchanzi.studio.ui.theme.CoralWarm
import my.abchanzi.studio.ui.theme.CreamBackground
import my.abchanzi.studio.ui.theme.InkDark
import my.abchanzi.studio.ui.theme.InkMuted
import my.abchanzi.studio.ui.theme.MintGreen
import my.abchanzi.studio.ui.theme.MintGreenSoft
import my.abchanzi.studio.ui.theme.SkyBlueDark
import my.abchanzi.studio.ui.theme.SkyBlueSoft
import my.abchanzi.studio.ui.theme.StarInactive
import my.abchanzi.studio.ui.theme.SunshineGold
import my.abchanzi.studio.ui.theme.TouchTargetMin
import my.abchanzi.studio.ui.tracing.ParticlePool
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RewardScreen(
    item: TracingItem,
    starsEarned: Int,
    languageCode: String,
    hasNextItem: Boolean,
    canPlayWord: Boolean,
    onPlayWord: () -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val starScales = remember { List(3) { Animatable(0f) } }
    val pool = remember { ParticlePool(capacity = 90) }
    var confettiTick by remember { mutableLongStateOf(0L) }
    var canvasWidth by remember { mutableStateOf(900f) }

    LaunchedEffect(item.id, starsEarned) {
        starScales.forEach { it.snapTo(0f) }
        for (i in 0 until 3) {
            delay(140L)
            starScales[i].animateTo(
                targetValue = if (i < starsEarned) 1.0f else 0.78f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    LaunchedEffect(item.id, canvasWidth) {
        pool.clear()
        pool.emitConfettiShower(width = canvasWidth, count = 70)
        var lastNanos = 0L
        while (pool.hasActive()) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    pool.update(dt, gravity = 320f)
                }
                lastNanos = nanos
                confettiTick = nanos
            }
        }
    }

    val wordText = item.word.forLanguage(languageCode)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        // Confetti background shower
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            confettiTick
            canvasWidth = size.width.coerceAtLeast(300f)
            for (p in pool.particles) {
                if (!p.active) continue
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                rotate(p.rotation, Offset(p.x, p.y)) {
                    if (p.isStar) {
                        val path = Path()
                        val inner = p.size * 0.45f
                        for (i in 0 until 10) {
                            val r = if (i % 2 == 0) p.size else inner
                            val angle = (-PI / 2.0) + (i * PI / 5.0)
                            val x = p.x + r * cos(angle).toFloat()
                            val y = p.y + r * sin(angle).toFloat()
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        path.close()
                        drawPath(path, p.color.copy(alpha = alpha))
                    } else {
                        drawRoundRect(
                            color = p.color.copy(alpha = alpha),
                            topLeft = Offset(p.x - p.size / 2f, p.y - p.size / 3f),
                            size = androidx.compose.ui.geometry.Size(p.size, p.size * 0.6f)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.great),
                style = MaterialTheme.typography.displayLarge,
                color = CoralWarm,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 1–3 spring-animated stars
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (i in 0 until 3) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (i < starsEarned) SunshineGold else StarInactive,
                        modifier = Modifier
                            .size(72.dp)
                            .scale(starScales[i].value)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.stars_earned, starsEarned),
                style = MaterialTheme.typography.titleLarge,
                color = InkDark
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Showcase card with giant glyph + emoji + example word
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color.White,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.glyph,
                        fontSize = 96.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SkyBlueDark
                    )
                    if (item.category == ScriptCategory.HANZI && item.pinyin.isNotBlank()) {
                        Text(
                            text = item.pinyin,
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkMuted
                        )
                    }
                    if (item.emoji.isNotBlank() || wordText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (item.emoji.isNotBlank()) {
                                Text(text = item.emoji, fontSize = 36.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            if (wordText.isNotBlank()) {
                                Text(
                                    text = wordText,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = InkDark
                                )
                            }
                        }
                    }
                    if (canPlayWord) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            onClick = onPlayWord,
                            shape = RoundedCornerShape(22.dp),
                            color = SkyBlueSoft,
                            modifier = Modifier
                                .widthIn(min = 180.dp)
                                .height(TouchTargetMin)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = SkyBlueDark,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.listen),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SkyBlueDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Action buttons (all >= 64dp)
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasNextItem) {
                    RewardActionButton(
                        label = stringResource(R.string.next),
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        bgColor = MintGreen,
                        contentColor = Color.White,
                        onClick = onNext
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RewardActionButton(
                        label = stringResource(R.string.retry),
                        icon = Icons.Rounded.Refresh,
                        bgColor = CoralSoft,
                        contentColor = CoralWarm,
                        onClick = onRetry,
                        modifier = Modifier.weight(1f)
                    )
                    RewardActionButton(
                        label = stringResource(R.string.map),
                        icon = Icons.Rounded.GridView,
                        bgColor = SkyBlueSoft,
                        contentColor = SkyBlueDark,
                        onClick = onMap,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bgColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = bgColor,
        modifier = modifier
            .fillMaxWidth()
            .height(TouchTargetMin)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
