package my.abchanzi.studio.ui.parent

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import my.abchanzi.studio.R
import my.abchanzi.studio.ui.theme.BerryPurple
import my.abchanzi.studio.ui.theme.BerrySoft
import my.abchanzi.studio.ui.theme.CoralWarm
import my.abchanzi.studio.ui.theme.InkDark
import my.abchanzi.studio.ui.theme.InkMuted
import my.abchanzi.studio.ui.theme.MintGreen
import my.abchanzi.studio.ui.theme.MintGreenSoft
import my.abchanzi.studio.ui.theme.SkyBlueDark
import my.abchanzi.studio.ui.theme.SkyBlueSoft
import my.abchanzi.studio.ui.theme.StarInactive
import my.abchanzi.studio.ui.theme.TouchTargetMin
import my.abchanzi.studio.util.ParentGateLogic
import kotlin.random.Random

/**
 * Two-step Parent Gate per PRD Section 5 & A9:
 * 1) Continuous 3-second press-and-hold (single tap resets to 0 and never opens Settings).
 * 2) Simple addition question with multiple-choice digit buttons.
 */
@Composable
fun ParentGateDialog(
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    var holdCompleted by remember { mutableStateOf(false) }
    var isHolding by remember { mutableStateOf(false) }
    var holdElapsedMs by remember { mutableLongStateOf(0L) }
    var challenge by remember { mutableStateOf(randomChallenge()) }
    var wrongFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(isHolding, holdCompleted) {
        if (!isHolding || holdCompleted) {
            if (!holdCompleted) holdElapsedMs = 0L
            return@LaunchedEffect
        }
        val start = System.currentTimeMillis()
        while (isHolding && !holdCompleted) {
            val elapsed = System.currentTimeMillis() - start
            holdElapsedMs = elapsed
            if (ParentGateLogic.isHoldComplete(elapsed)) {
                holdCompleted = true
                break
            }
            delay(32L)
        }
    }

    val choices = remember(challenge) {
        buildSet {
            add(challenge.answer)
            while (size < 4) {
                val offset = Random.nextInt(-3, 5)
                val candidate = (challenge.answer + offset).coerceAtLeast(2)
                if (candidate != challenge.answer) add(candidate)
            }
        }.shuffled()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = BerryPurple,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.parent_gate_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkDark,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (!holdCompleted) {
                    Text(
                        text = stringResource(R.string.parent_gate_hold_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    val rawProgress = ParentGateLogic.holdProgress(holdElapsedMs)
                    val animatedProgress by animateFloatAsState(rawProgress, label = "holdProg")

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(124.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        isHolding = true
                                        try {
                                            awaitRelease()
                                        } finally {
                                            isHolding = false
                                        }
                                    }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = StarInactive,
                                style = Stroke(width = 14f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = BerryPurple,
                                startAngle = -90f,
                                sweepAngle = animatedProgress * 360f,
                                useCenter = false,
                                style = Stroke(width = 14f, cap = StrokeCap.Round)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(60.dp),
                            color = if (isHolding) BerryPurple else BerrySoft,
                            modifier = Modifier.size(92.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.parent_gate_hold_button),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isHolding) Color.White else BerryPurple,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.parent_gate_math_hint, challenge.a, challenge.b),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDark,
                        textAlign = TextAlign.Center
                    )
                    if (wrongFeedback) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.parent_gate_try_again),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoralWarm
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (row in choices.chunked(2)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { num ->
                                    Surface(
                                        onClick = {
                                            if (challenge.isCorrect(num)) {
                                                onUnlocked()
                                            } else {
                                                wrongFeedback = true
                                                challenge = randomChallenge()
                                            }
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        color = SkyBlueSoft,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(TouchTargetMin)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = num.toString(),
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = SkyBlueDark,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(TouchTargetMin)
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = MaterialTheme.typography.titleMedium,
                        color = MintGreen
                    )
                }
            }
        }
    }
}

private fun randomChallenge(): ParentGateLogic.AdditionChallenge =
    ParentGateLogic.AdditionChallenge(
        a = Random.nextInt(3, 10),
        b = Random.nextInt(2, 9)
    )
