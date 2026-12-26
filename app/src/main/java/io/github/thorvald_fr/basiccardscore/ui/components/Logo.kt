package io.github.thorvald_fr.basiccardscore.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.thorvald_fr.basiccardscore.R
import io.github.thorvald_fr.basiccardscore.ui.theme.CardOrange
import io.github.thorvald_fr.basiccardscore.ui.theme.CardRed
import io.github.thorvald_fr.basiccardscore.ui.theme.CardTeal
import io.github.thorvald_fr.basiccardscore.ui.theme.CardYellow
import io.github.thorvald_fr.basiccardscore.ui.theme.Chalk
import io.github.thorvald_fr.basiccardscore.ui.theme.Ink

/**
 * Three tilted, overlapping "cards" next to the wordmark, the front one showing all four suit
 * pips — a generic card-game motif (the suits are universal playing-card symbols, not tied to
 * any specific game), matching the app icon (see `res/drawable/ic_launcher_background.xml` and
 * the `ic_launcher_foreground` PNGs under `res/mipmap-xxx`).
 */
@Composable
fun AppLogo(modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(80.dp)
                .height(64.dp),
        ) {
            LogoCard(color = CardTeal, rotation = -20f, offsetX = (-11).dp, offsetY = 3.dp)
            LogoCard(color = CardYellow, rotation = -5f, offsetX = (-2).dp, offsetY = 0.dp)
            LogoCard(color = Chalk, rotation = 10f, offsetX = 9.dp, offsetY = (-2).dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row {
                        Text(text = "\u2660", color = Ink, fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(text = "\u2665", color = CardRed, fontSize = 13.sp)
                    }
                    Row {
                        Text(text = "\u2666", color = CardOrange, fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(text = "\u2663", color = CardTeal, fontSize = 13.sp)
                    }
                }
            }
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                text = stringResource(R.string.logo_title),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (compact) R.string.logo_subtitle_compact else R.string.logo_subtitle,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BoxScope.LogoCard(
    color: Color,
    rotation: Float,
    offsetX: Dp,
    offsetY: Dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = Modifier
            .size(width = 38.dp, height = 50.dp)
            .align(Alignment.Center)
            .offset(x = offsetX, y = offsetY)
            .graphicsLayer(rotationZ = rotation)
            .clip(RoundedCornerShape(7.dp))
            .background(color),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
