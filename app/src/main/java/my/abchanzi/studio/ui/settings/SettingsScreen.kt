package my.abchanzi.studio.ui.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import my.abchanzi.studio.BuildConfig
import my.abchanzi.studio.R
import my.abchanzi.studio.audio.TtsAvailability
import my.abchanzi.studio.data.model.UserSettings
import my.abchanzi.studio.tracing.Difficulty
import my.abchanzi.studio.ui.theme.BerryPurple
import my.abchanzi.studio.ui.theme.BerrySoft
import my.abchanzi.studio.ui.theme.CoralSoft
import my.abchanzi.studio.ui.theme.CoralWarm
import my.abchanzi.studio.ui.theme.CreamBackground
import my.abchanzi.studio.ui.theme.InkDark
import my.abchanzi.studio.ui.theme.InkMuted
import my.abchanzi.studio.ui.theme.MintGreen
import my.abchanzi.studio.ui.theme.MintGreenSoft
import my.abchanzi.studio.ui.theme.SkyBlueDark
import my.abchanzi.studio.ui.theme.SkyBlueSoft
import my.abchanzi.studio.ui.theme.TouchTargetMin
import my.abchanzi.studio.util.LocaleHelper

@Composable
fun SettingsScreen(
    settings: UserSettings,
    ttsAvailability: TtsAvailability,
    onBack: () -> Unit,
    onChangeLanguage: (String) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onChangeDifficulty: (Difficulty) -> Unit,
    onResetProgress: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenDebugPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var resetDoneNotice by remember { mutableStateOf(false) }

    val anyTtsMissing = ttsAvailability.initialized &&
        (!ttsAvailability.msAvailable || !ttsAvailability.enAvailable || !ttsAvailability.zhAvailable)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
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
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineMedium,
                color = InkDark,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Language selector
        SettingsCard(title = stringResource(R.string.settings_language)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val langs = listOf(
                    LocaleHelper.LANG_MS to R.string.lang_ms,
                    LocaleHelper.LANG_EN to R.string.lang_en,
                    LocaleHelper.LANG_ZH_CN to R.string.lang_zh
                )
                langs.forEach { (code, labelRes) ->
                    val selected = LocaleHelper.normalize(settings.languageCode) == code
                    Surface(
                        onClick = { onChangeLanguage(code) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MintGreenSoft else Color(0xFFF3F6FA),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(TouchTargetMin)
                    ) {
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) MintGreen else InkDark,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Sound & TTS notice
        SettingsCard(title = stringResource(R.string.settings_sound)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TouchTargetMin),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        if (settings.soundEnabled) R.string.settings_sound_on else R.string.settings_sound_off
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDark
                )
                Switch(
                    checked = settings.soundEnabled,
                    onCheckedChange = onToggleSound
                )
            }
            if (anyTtsMissing) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = CoralWarm,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.settings_tts_missing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                }
            }
        }

        // Difficulty selector
        SettingsCard(title = stringResource(R.string.settings_difficulty)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val diffs = listOf(
                    Difficulty.EASY to R.string.diff_easy,
                    Difficulty.NORMAL to R.string.diff_normal,
                    Difficulty.HARD to R.string.diff_hard
                )
                diffs.forEach { (diff, labelRes) ->
                    val selected = settings.difficulty == diff
                    Surface(
                        onClick = { onChangeDifficulty(diff) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) SkyBlueDark else SkyBlueSoft,
                        modifier = Modifier
                            .weight(1f)
                            .height(TouchTargetMin)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else SkyBlueDark
                            )
                        }
                    }
                }
            }
        }

        // Reset progress
        Surface(
            onClick = { showResetDialog = true },
            shape = RoundedCornerShape(22.dp),
            color = CoralSoft,
            modifier = Modifier
                .fillMaxWidth()
                .height(TouchTargetMin)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = CoralWarm, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.settings_reset),
                    style = MaterialTheme.typography.titleMedium,
                    color = CoralWarm,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (resetDoneNotice) {
            Text(
                text = stringResource(R.string.settings_reset_done),
                style = MaterialTheme.typography.bodyMedium,
                color = MintGreen,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        // Licenses
        Surface(
            onClick = onOpenLicenses,
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            tonalElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(TouchTargetMin)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = SkyBlueDark, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.settings_licenses),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDark,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Debug-only stroke preview screen (PRD Section 6)
        if (BuildConfig.DEBUG) {
            Surface(
                onClick = onOpenDebugPreview,
                shape = RoundedCornerShape(22.dp),
                color = BerrySoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TouchTargetMin)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null, tint = BerryPurple, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_debug_preview),
                        style = MaterialTheme.typography.titleMedium,
                        color = BerryPurple,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onResetProgress()
                    showResetDialog = false
                    resetDoneNotice = true
                }) {
                    Text(stringResource(R.string.confirm), color = CoralWarm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkMuted,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
