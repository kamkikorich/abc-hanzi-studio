package my.abchanzi.studio.ui.firstlaunch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import my.abchanzi.studio.R
import my.abchanzi.studio.ui.theme.CoralSoft
import my.abchanzi.studio.ui.theme.CoralWarm
import my.abchanzi.studio.ui.theme.CreamBackground
import my.abchanzi.studio.ui.theme.InkDark
import my.abchanzi.studio.ui.theme.MintGreen
import my.abchanzi.studio.ui.theme.MintGreenSoft
import my.abchanzi.studio.ui.theme.SkyBlueDark
import my.abchanzi.studio.ui.theme.SkyBlueSoft
import my.abchanzi.studio.util.LocaleHelper

@Composable
fun FirstLaunchLanguageScreen(
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "✏️⭐", style = MaterialTheme.typography.displayLarge)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = InkDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.choose_language_title),
            style = MaterialTheme.typography.titleMedium,
            color = InkDark.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))

        val options = listOf(
            Triple(LocaleHelper.LANG_MS, R.string.lang_ms, MintGreenSoft to MintGreen),
            Triple(LocaleHelper.LANG_EN, R.string.lang_en, SkyBlueSoft to SkyBlueDark),
            Triple(LocaleHelper.LANG_ZH_CN, R.string.lang_zh, CoralSoft to CoralWarm)
        )
        Column(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            options.forEach { (code, labelRes, colors) ->
                LanguageChoiceButton(
                    label = stringResource(labelRes),
                    bgColor = colors.first,
                    accentColor = colors.second,
                    onClick = { onSelectLanguage(code) }
                )
            }
        }
    }
}

@Composable
private fun LanguageChoiceButton(
    label: String,
    bgColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = bgColor,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
