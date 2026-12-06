package com.aether.launcher.ui.os

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.system.CrashLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The error's first line: what went wrong, without the whole stack. */
internal fun crashHeadline(report: String): String {
    val lines = report.lines()
    val start = lines.indexOfFirst { it.isBlank() }.let { if (it < 0) 0 else it + 1 }
    return lines.drop(start).firstOrNull { it.isNotBlank() }?.trim()?.take(220) ?: "Unknown error"
}

/**
 * After a crash: a card on home that says what broke, with buttons to copy or share the
 * details so it can be fixed. After two crashes in a row right at start, it also offers to
 * reset the look, in case one of the looks is the cause.
 *
 * Drawn in the phone's own font, so it still works if a font is what crashed.
 */
@Composable
fun CrashNotice(accent: Color, onResetLook: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var report by remember { mutableStateOf<String?>(null) }
    var streak by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        val (r, s) = withContext(Dispatchers.IO) { CrashLog.last(context) to CrashLog.earlyStreak(context) }
        report = r
        streak = s
        // Staying up past the first seconds breaks a crash loop.
        delay(25_000)
        withContext(Dispatchers.IO) { CrashLog.survived(context) }
    }
    val text = report
    AnimatedVisibility(
        visible = text != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        val body = text ?: return@AnimatedVisibility
        fun dismiss() {
            report = null
            CrashLog.dismiss(context)
        }
        Column(
            Modifier
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .fillMaxWidth()
                .background(Color(0xF0141419), RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFFFF6B6B).copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .padding(16.dp),
        ) {
            BasicText("Aether stopped last time", style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold))
            Spacer(Modifier.height(6.dp))
            BasicText(
                if (streak >= 2) {
                    "It crashed right after starting more than once. Copy the details and send them over so it can be fixed, or reset the look in case a setting is the cause."
                } else {
                    "Sorry about that. Copy the details and send them over so it can be fixed. They stay on this phone otherwise."
                },
                style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, lineHeight = 18.sp),
            )
            Spacer(Modifier.height(6.dp))
            BasicText(
                crashHeadline(body),
                style = TextStyle(color = Color(0xFFFFB4B4), fontSize = 11.5.sp, lineHeight = 15.sp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NoticeButton("Copy details", accent, filled = true) {
                    runCatching {
                        context.getSystemService(ClipboardManager::class.java)
                            ?.setPrimaryClip(ClipData.newPlainText("Aether crash", body))
                    }
                    Toast.makeText(context, "Copied. Paste it wherever you're reporting this.", Toast.LENGTH_SHORT).show()
                }
                NoticeButton("Share", accent) {
                    runCatching {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body)
                        context.startActivity(Intent.createChooser(send, "Share crash details").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                if (streak >= 2) {
                    NoticeButton("Reset the look", accent) {
                        onResetLook()
                        dismiss()
                    }
                }
                NoticeButton("Dismiss", accent) { dismiss() }
            }
        }
    }
}

@Composable
private fun NoticeButton(label: String, accent: Color, filled: Boolean = false, onClick: () -> Unit) {
    BasicText(
        label,
        style = TextStyle(color = if (filled) Color(0xFF101014) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
        modifier = Modifier
            .background(if (filled) Color.White else Color.White.copy(alpha = 0.1f), RoundedCornerShape(50))
            .border(1.dp, if (filled) Color.White else accent.copy(alpha = 0.5f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}
