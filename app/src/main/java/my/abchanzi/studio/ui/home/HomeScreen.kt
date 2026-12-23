package my.abchanzi.studio.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.unit.sp
import my.abchanzi.studio.R
import my.abchanzi.studio.data.model.ScriptCategory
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
import my.abchanzi.studio.ui.theme.SunshineGold
import my.abchanzi.studio.ui.theme.TouchTargetMin

@Composable
fun HomeScreen(
    totalStars: Int,
    onSelectCategory: (ScriptCategory) -> Unit,
    onOpenParentGate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top header bar with total stars & parent gate icon (>= 64dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = SunshineGold,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.total_stars, totalStars),
                        style = MaterialTheme.typography.titleMedium,
                        color = InkDark,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            FilledTonalIconButton(
                onClick = onOpenParentGate,
                modifier = Modifier.size(TouchTargetMin),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = BerrySoft,
                    contentColor = BerryPurple
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.settings),
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = InkDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.home_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = InkMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Three huge category buttons: abc, ABC, Hanzi (PRD Section 5)
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            CategoryCard(
                glyph = stringResource(R.string.cat_lower),
                subtitle = stringResource(R.string.cat_lower_desc),
                emoji = "🌱",
                containerColor = MintGreenSoft,
                accentColor = MintGreen,
                onClick = { onSelectCategory(ScriptCategory.LOWER) }
            )
            CategoryCard(
                glyph = stringResource(R.string.cat_upper),
                subtitle = stringResource(R.string.cat_upper_desc),
                emoji = "🚀",
                containerColor = SkyBlueSoft,
                accentColor = SkyBlueDark,
                onClick = { onSelectCategory(ScriptCategory.UPPER) }
            )
            CategoryCard(
                glyph = stringResource(R.string.cat_hanzi),
                subtitle = stringResource(R.string.cat_hanzi_desc),
                emoji = "🐉",
                containerColor = CoralSoft,
                accentColor = CoralWarm,
                onClick = { onSelectCategory(ScriptCategory.HANZI) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun CategoryCard(
    glyph: String,
    subtitle: String,
    emoji: String,
    containerColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(30.dp),
        color = containerColor,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = glyph,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDark.copy(alpha = 0.78f)
                )
            }
            Text(text = emoji, fontSize = 48.sp)
        }
    }
}
