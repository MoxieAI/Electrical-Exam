package com.aether.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.system.NowPlaying
import com.aether.launcher.system.openPlayer
import com.aether.launcher.ui.components.Pressable
import com.aether.launcher.ui.motion.LocalAnimTime
import com.aether.launcher.ui.theme.LocalTextFamily
import kotlin.math.abs
import kotlin.math.sin

/**
 * "Now playing" under the clock: a little equalizer dancing in the song's color, then the
 * title and artist. Tap to open the player.
 */
@Composable
fun NowPlayingChip(song: NowPlaying?, accent: () -> Color, modifier: Modifier = Modifier) {
    // Keep the last song while the chip slides away.
    var shown by remember { mutableStateOf<NowPlaying?>(null) }
    if (song?.playing == true) shown = song
    val time = LocalAnimTime.current
    val family = LocalTextFamily.current
    AnimatedVisibility(
        visible = song?.playing == true,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        val s = shown ?: return@AnimatedVisibility
        val color = s.color ?: accent()
        Pressable(onClick = { s.openPlayer() }, burstColor = color, pressedScale = 0.96f) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(width = 16.dp, height = 14.dp)) {
                    val t = time.value
                    val w = size.width / 4f
                    for (i in 0 until 3) {
                        val h = size.height * (0.3f + 0.7f * abs(sin(t * (5.1f + i * 1.7f) + i * 1.3f)))
                        drawRoundRect(
                            color,
                            topLeft = Offset(i * w * 1.4f, size.height - h),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(w / 2f),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                BasicText(
                    if (s.artist.isNullOrBlank()) s.title else "${s.title} \u00B7 ${s.artist}",
                    style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = family),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 240.dp),
                )
            }
        }
    }
}
