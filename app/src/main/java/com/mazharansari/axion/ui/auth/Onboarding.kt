package com.mazharansari.axion.ui.auth

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mazharansari.axion.ui.components.AxionMark
import com.mazharansari.axion.ui.components.Gk
import com.mazharansari.axion.ui.components.GkIcon
import com.mazharansari.axion.ui.theme.P
import com.mazharansari.axion.ui.theme.Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** v0.5.3 first run. Off under Robolectric unless a test turns it on (older screen tests open straight on Home). */
object Onboarding {
    @Volatile var forceInTests = false
    val enabled: Boolean get() = Build.FINGERPRINT != "robolectric" || forceInTests
    /** Tests/screenshots: hold the intro at this progress (0..1) instead of animating. */
    @Volatile var freezeIntroAt: Float? = null
}

/**
 * The intro: the Axion mark grows in out of a soft glow, the name and tagline rise in, then it moves on by itself
 * (~1.8 s). Tap anywhere or Skip to go on at once. Shown on the first launch only.
 */
@Composable
fun IntroScreen(onDone: () -> Unit) {
    // v0.9.8: professional 3-page intro in the original Grok theme colours (#111 bg, silver accents).
    val p = P
    var page by remember { mutableIntStateOf(0) }
    val pages = listOf(
        Triple("Axion", "Tumhara AI agent, seedha tumhare phone par.", "mech"),
        Triple("Apne bots banao", "Har bot ka apna avatar aur apna chat — main chat bilkul alag.", "cat"),
        Triple("Connect karo, kaam shuru", "GitHub, Google aur AI providers ek tap mein connect karo.", "ghost"),
    )
    Box(Modifier.fillMaxSize().background(p.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp)) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pages.indices.forEach { i -> Box(Modifier.height(6.dp).width(if (i == page) 22.dp else 6.dp).clip(RoundedCornerShape(50)).background(if (i == page) p.text else p.text3)) }
                }
                Spacer(Modifier.weight(1f))
                Text("Skip", style = Type.body.copy(fontWeight = FontWeight.Medium), color = p.text2,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onDone() }.padding(horizontal = 14.dp, vertical = 8.dp))
            }
            AnimatedContent(targetState = page, label = "intro", modifier = Modifier.weight(1f),
                transitionSpec = { (slideInHorizontally(tween(280)) { it / 3 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(280)) { -it / 3 } + fadeOut(tween(160))) }) { pg ->
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    com.mazharansari.axion.ui.bots.BotAvatar(pages[pg].third, 120.dp)
                    Spacer(Modifier.height(34.dp))
                    Text(pages[pg].first, style = Type.title.copy(fontSize = 34.sp, lineHeight = 40.sp), color = p.text, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(pages[pg].second, style = Type.body.copy(fontSize = 16.sp, lineHeight = 24.sp), color = p.text2, textAlign = TextAlign.Center)
                }
            }
            Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(50)).background(p.accent).clickable {
                if (page >= pages.lastIndex) onDone() else page++
            }, contentAlignment = Alignment.Center) {
                Text(if (page >= pages.lastIndex) "Shuru karo" else "Aage", style = Type.body.copy(fontWeight = FontWeight.SemiBold), color = p.onAccent)
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}

/** One permission page. */
data class PermPage(val id: String, @DrawableRes val icon: Int, val title: String, val body: String, val permission: String?)

object PermPages {
    fun all(): List<PermPage> = listOf(
        PermPage("notifications", Gk.bell, "Stay in the loop", "Axion tells you when a download, a tool install, a build or an app update is done, even while you're in another app. No ads, ever.", null),
        PermPage("mic", Gk.mic, "Talk to Axion", "The microphone is used only when you tap the mic to dictate, or start a voice call. Nothing is recorded in the background.", Manifest.permission.RECORD_AUDIO),
        PermPage("camera", Gk.camera, "Show Axion a photo", "The camera opens only when you choose to take a photo to send in a chat.", Manifest.permission.CAMERA),
    )
    fun granted(ctx: Context, page: PermPage): Boolean =
        if (page.permission == null) NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        else ContextCompat.checkSelfPermission(ctx, page.permission) == PackageManager.PERMISSION_GRANTED
    /** Pages still worth asking (already-granted ones are skipped). */
    fun toAsk(ctx: Context, showAll: Boolean = false): List<PermPage> = all().filter { showAll || !granted(ctx, it) }
}

/** v0.5.3 permissions onboarding: each permission explained on its own page, with Allow / Not now. */
@Composable
fun PermissionsOnboarding(onDone: () -> Unit, showAll: Boolean = Onboarding.forceInTests, startIndex: Int = 0) {
    val p = P
    val ctx = LocalContext.current
    val pages = remember { PermPages.toAsk(ctx, showAll) }
    var index by remember { mutableIntStateOf(startIndex) }
    LaunchedEffect(pages) { if (pages.isEmpty()) onDone() }
    if (pages.isEmpty()) return
    fun next() { if (index >= pages.lastIndex) onDone() else index++ }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { next() }
    val page = pages[index.coerceIn(0, pages.lastIndex)]
    Box(Modifier.fillMaxSize().background(p.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp)) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pages.indices.forEach { i -> Box(Modifier.height(6.dp).width(if (i == index) 22.dp else 6.dp).clip(RoundedCornerShape(50)).background(if (i == index) p.text else p.text3)) }
                }
                Spacer(Modifier.weight(1f))
                Text("Skip all", style = Type.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium), color = p.text2,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onDone() }.padding(horizontal = 12.dp, vertical = 8.dp))
            }
            AnimatedContent(targetState = page, label = "perm", modifier = Modifier.weight(1f),
                transitionSpec = { (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(260)) { -it / 3 } + fadeOut(tween(160))) }) { pg ->
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) { drawCircle(Brush.radialGradient(listOf(Color(0xFF3B6BFF).copy(alpha = 0.30f), Color.Transparent))) }
                        Box(Modifier.size(84.dp).clip(CircleShape).background(p.card), contentAlignment = Alignment.Center) { GkIcon(pg.icon, null, 38.dp, p.text) }
                    }
                    Spacer(Modifier.height(30.dp))
                    Text(pg.title, style = Type.title.copy(fontSize = 28.sp, lineHeight = 34.sp), color = p.text, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(pg.body, style = Type.body.copy(fontSize = 16.sp, lineHeight = 24.sp), color = p.text2, textAlign = TextAlign.Center)
                }
            }
            Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(50)).background(p.accent).clickable {
                when {
                    PermPages.granted(ctx, page) -> next()
                    page.permission != null -> launcher.launch(page.permission)
                    else -> { requestNotifications(ctx); next() }
                }
            }, contentAlignment = Alignment.Center) { Text("Allow", style = Type.body.copy(fontWeight = FontWeight.SemiBold), color = p.onAccent) }
            Text("Not now", style = Type.body.copy(fontWeight = FontWeight.Medium), color = p.text, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 18.dp).clip(RoundedCornerShape(50)).clickable { next() }.padding(vertical = 12.dp))
        }
    }
}

/** Axion targets API 28, so Android 13+ asks about notifications when the app creates its first channel; if they're still off,
 *  the app's notification settings open so it's one switch. */
private fun requestNotifications(ctx: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= 26) ctx.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(com.mazharansari.axion.update.AppUpdater.CH, "App updates", NotificationManager.IMPORTANCE_DEFAULT))
    }
    if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) runCatching {
        ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
