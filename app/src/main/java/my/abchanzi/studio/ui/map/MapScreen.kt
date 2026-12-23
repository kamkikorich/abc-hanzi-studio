package my.abchanzi.studio.ui.map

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@Composable
fun MapScreen(
    category: ScriptCategory,
    items: List<TracingItem>,
    starsByItemId: Map<String, Int>,
    onBack: () -> Unit,
    onSelectItem: (TracingItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val (titleRes, accentColor, softColor) = when (category) {
        ScriptCategory.LOWER -> Triple(R.string.cat_lower_desc, MintGreen, MintGreenSoft)
        ScriptCategory.UPPER -> Triple(R.string.cat_upper_desc, SkyBlueDark, SkyBlueSoft)
        ScriptCategory.HANZI -> Triple(R.string.cat_hanzi_desc, CoralWarm, CoralSoft)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onBack,
                modifier = Modifier.size(TouchTargetMin),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = softColor,
                    contentColor = accentColor
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineMedium,
                color = InkDark,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Adaptive grid: ~3-4 columns on 5" phones, ~6+ columns on 10" tablets (A11).
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 86.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items, key = { it.id }) { item ->
                val stars = starsByItemId[item.id] ?: 0
                MapItemTile(
                    item = item,
                    stars = stars,
                    accentColor = accentColor,
                    tileColor = if (stars > 0) softColor else Color.White,
                    onClick = { onSelectItem(item) }
                )
            }
        }
    }
}

@Composable
private fun MapItemTile(
    item: TracingItem,
    stars: Int,
    accentColor: Color,
    tileColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = tileColor,
        tonalElevation = if (stars > 0) 2.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = item.glyph,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (stars > 0) accentColor else InkDark
            )
            if (item.category == ScriptCategory.HANZI && item.pinyin.isNotBlank()) {
                Text(
                    text = item.pinyin,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (i in 1..3) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (i <= stars) SunshineGold else StarInactive,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
