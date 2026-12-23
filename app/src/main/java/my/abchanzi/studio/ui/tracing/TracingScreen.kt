package my.abchanzi.studio.ui.tracing

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import my.abchanzi.studio.R
import my.abchanzi.studio.data.model.ScriptCategory
import my.abchanzi.studio.data.model.TracingItem
import my.abchanzi.studio.tracing.Difficulty
import my.abchanzi.studio.tracing.TracingEngine
import my.abchanzi.studio.tracing.TracingEvent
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

@Composable
fun TracingScreen(
    item: TracingItem,
    difficulty: Difficulty,
    languageCode: String,
    isListenAvailable: Boolean,
    onBack: () -> Unit,
    onListen: () -> Unit,
    onStrokeCompletedSound: (Int) -> Unit,
    onItemCompleted: (stars: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val engine = remember(item.id, difficulty) {
        TracingEngine(item.strokes, difficulty)
    }
    var state by remember(item.id, difficulty) { mutableStateOf(engine.state) }
    var demoTrigger by remember(item.id) { mutableIntStateOf(0) }
    var demoSingleStroke by remember(item.id) { mutableStateOf<Int?>(null) }
    var burstTrigger by remember(item.id) { mutableIntStateOf(0) }

    // PRD Section 5: play demo automatically once when entering screen
    LaunchedEffect(item.id) {
        demoSingleStroke = null
        demoTrigger = 1
    }

    val liveStars = TracingEngine.computeStars(state.totalMistakes)
    val wordHint = item.word.forLanguage(languageCode)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top action bar — all buttons >= 64dp touch target
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilledTonalIconButton(
                onClick = onBack,
                modifier = Modifier.size(TouchTargetMin),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = SkyBlueSoft,
                    contentColor = SkyBlueDark
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.size(30.dp)
                )
            }

            // Live star preview + glyph header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..3) {
                        val active = i <= liveStars
                        val s by animateFloatAsState(if (active) 1f else 0.78f, label = "star$i")
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (active) SunshineGold else StarInactive,
                            modifier = Modifier
                                .size(28.dp)
                                .scale(s)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val labelText = buildString {
                    append(item.glyph)
                    if (item.category == ScriptCategory.HANZI && item.pinyin.isNotBlank()) {
                        append(" · ")
                        append(item.pinyin)
                    }
                }
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDark,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            FilledTonalIconButton(
                onClick = {
                    engine.reset()
                    state = engine.state
                    demoSingleStroke = null
                    demoTrigger++
                },
                modifier = Modifier.size(TouchTargetMin),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = CoralSoft,
                    contentColor = CoralWarm
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.retry),
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Stroke progress dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in item.strokes.indices) {
                val done = i in state.completedStrokeIndices
                val current = i == state.activeStrokeIndex && !state.isItemCompleted
                Box(
                    modifier = Modifier
                        .size(if (current) 18.dp else 12.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> MintGreen
                                current -> SkyBlueDark
                                else -> StarInactive
                            }
                        )
                )
            }
        }

        // Responsive square tracing canvas fitting 5" phone and 10" tablet portrait
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val side = minOf(maxWidth, maxHeight).coerceAtLeast(220.dp)
            TracingCanvas(
                item = item,
                state = state,
                demoTrigger = demoTrigger,
                demoSingleStrokeIndex = demoSingleStroke,
                burstTrigger = burstTrigger,
                onTouchDown = { pt ->
                    val ev = engine.onTouchDown(pt)
                    state = engine.state
                    when (ev) {
                        is TracingEvent.StrokeStarted -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        is TracingEvent.StrokeCompleted -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            burstTrigger++
                            onStrokeCompletedSound(ev.strokeIndex)
                        }
                        is TracingEvent.ItemCompleted -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            burstTrigger++
                            onItemCompleted(ev.stars)
                        }
                        else -> Unit
                    }
                },
                onTouchMove = { pt ->
                    val ev = engine.onTouchMove(pt)
                    state = engine.state
                    when (ev) {
                        is TracingEvent.StrokeCompleted -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            burstTrigger++
                            onStrokeCompletedSound(ev.strokeIndex)
                        }
                        is TracingEvent.StrokeFailed -> {
                            // Rule 10: gentle auto-demo after 2 mistakes on same stroke; no harsh buzzer.
                            if (ev.shouldReplayDemo) {
                                demoSingleStroke = ev.strokeIndex
                                demoTrigger++
                            }
                        }
                        is TracingEvent.ItemCompleted -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            burstTrigger++
                            onItemCompleted(ev.stars)
                        }
                        else -> Unit
                    }
                },
                onTouchUp = {
                    val ev = engine.onTouchUp()
                    state = engine.state
                    if (ev is TracingEvent.StrokeFailed && ev.shouldReplayDemo) {
                        demoSingleStroke = ev.strokeIndex
                        demoTrigger++
                    }
                },
                modifier = Modifier.size(side)
            )
        }

        // Friendly word badge
        if (wordHint.isNotBlank() || item.emoji.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                tonalElevation = 1.dp,
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.emoji.isNotBlank()) {
                        Text(text = item.emoji, style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (wordHint.isNotBlank()) {
                        Text(
                            text = wordHint,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkMuted
                        )
                    }
                }
            }
        }

        // Bottom control buttons (Listen & Demo) — >= 64dp height
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            Surface(
                onClick = onListen,
                enabled = isListenAvailable,
                shape = RoundedCornerShape(24.dp),
                color = if (isListenAvailable) MintGreenSoft else StarInactive.copy(alpha = 0.6f),
                modifier = Modifier
                    .weight(1f)
                    .height(TouchTargetMin)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.listen),
                        tint = if (isListenAvailable) MintGreen else InkMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.listen),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isListenAvailable) MintGreen else InkMuted
                    )
                }
            }

            Surface(
                onClick = {
                    demoSingleStroke = if (!state.isItemCompleted) state.activeStrokeIndex else null
                    demoTrigger++
                },
                shape = RoundedCornerShape(24.dp),
                color = SkyBlueSoft,
                modifier = Modifier
                    .weight(1f)
                    .height(TouchTargetMin)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.demo),
                        tint = SkyBlueDark,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.demo),
                        style = MaterialTheme.typography.labelLarge,
                        color = SkyBlueDark
                    )
                }
            }
        }
    }
}
