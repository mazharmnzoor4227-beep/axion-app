package com.mazharansari.axion.ui.bots

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mazharansari.axion.ui.ChatViewModel
import com.mazharansari.axion.ui.components.CircleButton
import com.mazharansari.axion.ui.components.Gk
import com.mazharansari.axion.ui.components.GkIcon
import com.mazharansari.axion.ui.theme.P
import com.mazharansari.axion.ui.theme.Type
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** v0.9.8: Bots live in their own section. Main chat never shows or uses a bot. */
data class Bot(val id: String, val name: String, val prompt: String, val avatar: String)
data class BotMsg(val fromUser: Boolean, val text: String)

val BOT_AVATARS = listOf("mech", "droid", "alien", "ghost", "hexagon", "circle", "flower", "clover", "cat", "cloud", "star", "blob")

object BotStore {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("axion_bots", Context.MODE_PRIVATE)
    fun load(ctx: Context): List<Bot> = runCatching {
        val arr = JSONArray(prefs(ctx).getString("bots", "[]"))
        List(arr.length()) { i -> val o = arr.getJSONObject(i); Bot(o.getString("id"), o.getString("name"), o.optString("prompt"), o.optString("avatar", "mech")) }
    }.getOrDefault(emptyList())
    fun save(ctx: Context, bots: List<Bot>) {
        val arr = JSONArray(); bots.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name).put("prompt", it.prompt).put("avatar", it.avatar)) }
        prefs(ctx).edit().putString("bots", arr.toString()).apply()
    }
    fun loadChat(ctx: Context, botId: String): List<BotMsg> = runCatching {
        val arr = JSONArray(prefs(ctx).getString("chat_$botId", "[]"))
        List(arr.length()) { i -> val o = arr.getJSONObject(i); BotMsg(o.getBoolean("u"), o.getString("t")) }
    }.getOrDefault(emptyList())
    fun saveChat(ctx: Context, botId: String, msgs: List<BotMsg>) {
        val arr = JSONArray(); msgs.takeLast(200).forEach { arr.put(JSONObject().put("u", it.fromUser).put("t", it.text)) }
        prefs(ctx).edit().putString("chat_$botId", arr.toString()).apply()
    }
}

/** The new bot avatars: 12 plush-bot shapes drawn in the old theme's silver/grey tones. */
@Composable
fun BotAvatar(shape: String, size: Dp = 48.dp) {
    val body = Color(0xFFC9CCD4); val dark = Color(0xFF2A2A2C); val mid = Color(0xFF8E929C)
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val c = Offset(w / 2, h / 2)
        when (shape) {
            "hexagon" -> { val p = Path(); for (i in 0..5) { val a = Math.PI / 3 * i - Math.PI / 2; val x = c.x + (w * 0.42f * Math.cos(a)).toFloat(); val y = c.y + (h * 0.42f * Math.sin(a)).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close(); drawPath(p, body) }
            "ghost" -> { drawRoundRect(body, Offset(w * 0.18f, h * 0.12f), Size(w * 0.64f, h * 0.72f), CornerRadius(w * 0.32f, h * 0.32f)); for (i in 0..2) drawCircle(body, w * 0.11f, Offset(w * (0.3f + i * 0.2f), h * 0.86f)) }
            "flower", "clover" -> { for (i in 0..4) { val a = Math.PI * 2 / 5 * i - Math.PI / 2; drawCircle(body, w * 0.2f, Offset(c.x + (w * 0.24f * Math.cos(a)).toFloat(), c.y + (h * 0.24f * Math.sin(a)).toFloat())) }; drawCircle(mid, w * 0.2f, c) }
            "cat" -> { drawCircle(body, w * 0.38f, Offset(c.x, h * 0.56f)); val p = Path(); p.moveTo(w * 0.22f, h * 0.34f); p.lineTo(w * 0.3f, h * 0.1f); p.lineTo(w * 0.44f, h * 0.28f); p.close(); drawPath(p, body); val q = Path(); q.moveTo(w * 0.78f, h * 0.34f); q.lineTo(w * 0.7f, h * 0.1f); q.lineTo(w * 0.56f, h * 0.28f); q.close(); drawPath(q, body) }
            "cloud" -> { drawCircle(body, w * 0.26f, Offset(w * 0.36f, h * 0.58f)); drawCircle(body, w * 0.3f, Offset(w * 0.58f, h * 0.48f)); drawRoundRect(body, Offset(w * 0.16f, h * 0.52f), Size(w * 0.68f, h * 0.3f), CornerRadius(w * 0.15f, h * 0.15f)) }
            "star" -> { val p = Path(); for (i in 0..9) { val a = Math.PI / 5 * i - Math.PI / 2; val r = if (i % 2 == 0) w * 0.44f else w * 0.2f; val x = c.x + (r * Math.cos(a)).toFloat(); val y = c.y + (r * Math.sin(a)).toFloat(); if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }; p.close(); drawPath(p, body) }
            "alien" -> { drawOval(body, Offset(w * 0.16f, h * 0.1f), Size(w * 0.68f, h * 0.8f)); drawLine(mid, Offset(c.x, h * 0.12f), Offset(c.x, h * 0.02f), w * 0.05f); drawCircle(mid, w * 0.06f, Offset(c.x, h * 0.04f)) }
            "droid" -> { drawRoundRect(body, Offset(w * 0.16f, h * 0.22f), Size(w * 0.68f, h * 0.6f), CornerRadius(w * 0.18f, h * 0.18f)); drawLine(mid, Offset(c.x, h * 0.22f), Offset(c.x, h * 0.08f), w * 0.05f); drawCircle(mid, w * 0.06f, Offset(c.x, h * 0.07f)) }
            "blob" -> { drawOval(body, Offset(w * 0.14f, h * 0.2f), Size(w * 0.72f, h * 0.64f)) }
            "circle" -> drawCircle(body, w * 0.42f, c)
            else -> { // mech
                drawRoundRect(body, Offset(w * 0.14f, h * 0.2f), Size(w * 0.72f, h * 0.62f), CornerRadius(w * 0.16f, h * 0.16f))
                drawRoundRect(mid, Offset(w * 0.06f, h * 0.42f), Size(w * 0.09f, h * 0.24f), CornerRadius(w * 0.04f, h * 0.04f))
                drawRoundRect(mid, Offset(w * 0.85f, h * 0.42f), Size(w * 0.09f, h * 0.24f), CornerRadius(w * 0.04f, h * 0.04f))
                drawLine(mid, Offset(c.x, h * 0.2f), Offset(c.x, h * 0.08f), w * 0.05f); drawCircle(mid, w * 0.06f, Offset(c.x, h * 0.07f))
            }
        }
        // face
        drawCircle(dark, w * 0.055f, Offset(w * 0.38f, h * 0.48f)); drawCircle(dark, w * 0.055f, Offset(w * 0.62f, h * 0.48f))
        drawArc(dark, 20f, 140f, false, Offset(w * 0.4f, h * 0.52f), Size(w * 0.2f, h * 0.14f), style = Stroke(w * 0.035f))
    }
}

@Composable
fun BotsScreen(vm: ChatViewModel, back: () -> Unit) {
    val p = P; val ctx = LocalContext.current
    var bots by remember { mutableStateOf(BotStore.load(ctx)) }
    var openBot by remember { mutableStateOf<Bot?>(null) }
    var creating by remember { mutableStateOf(false) }
    openBot?.let { BotChatScreen(vm, it) { openBot = null }; return }
    Column(Modifier.fillMaxSize().background(p.bg).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Gk.close, "Back", bg = p.card, onClick = back)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Bots", style = Type.title.copy(fontSize = 24.sp), color = p.text)
                Text("Har bot ka apna chat, main chat alag", style = Type.small, color = p.text2)
            }
            CircleButton(Gk.plus, "New bot", bg = p.accent, tint = p.onAccent) { creating = true }
        }
        if (creating) {
            var name by remember { mutableStateOf("") }; var prompt by remember { mutableStateOf("") }; var avatar by remember { mutableStateOf("mech") }
            Column(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(p.card).padding(18.dp)) {
                Text("Naya bot banao", style = Type.label, color = p.text)
                Spacer(Modifier.height(14.dp))
                // avatar picker: all 12 new shapes
                BOT_AVATARS.chunked(6).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { s ->
                            Box(Modifier.size(48.dp).clip(CircleShape).background(if (avatar == s) p.surface2 else Color.Transparent)
                                .border(if (avatar == s) 2.dp else 0.dp, p.text, CircleShape).clickable { avatar = s }, contentAlignment = Alignment.Center) { BotAvatar(s, 40.dp) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(6.dp))
                BotField("Bot ka naam", name) { name = it }
                Spacer(Modifier.height(10.dp))
                BotField("Bot kaisa ho? (instructions)", prompt) { prompt = it }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(50)).background(p.surface2).clickable { creating = false }, contentAlignment = Alignment.Center) {
                        Text("Cancel", style = Type.body.copy(fontWeight = FontWeight.Medium), color = p.text)
                    }
                    Box(Modifier.weight(1f).height(50.dp).clip(RoundedCornerShape(50)).background(p.accent).clickable {
                        if (name.isNotBlank()) { bots = bots + Bot(UUID.randomUUID().toString(), name.trim(), prompt.trim(), avatar); BotStore.save(ctx, bots); creating = false }
                    }, contentAlignment = Alignment.Center) { Text("Create bot", style = Type.body.copy(fontWeight = FontWeight.SemiBold), color = p.onAccent) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (bots.isEmpty() && !creating) {
            Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                BotAvatar("mech", 84.dp); Spacer(Modifier.height(18.dp))
                Text("Abhi koi bot nahi", style = Type.title, color = p.text)
                Spacer(Modifier.height(8.dp))
                Text("Upar + dabao, avatar chuno, apna bot banao. Har bot ka chat yahin alag chalega.", style = Type.body, color = p.text2)
            }
        } else LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(bots, key = { it.id }) { bot ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.card).clickable { openBot = bot }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    BotAvatar(bot.avatar, 52.dp); Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(bot.name, style = Type.label, color = p.text, maxLines = 1)
                        Text(bot.prompt.ifBlank { "Tap karke chat karo" }, style = Type.small, color = p.text2, maxLines = 1)
                    }
                    GkIcon(Gk.close, "Delete", 18.dp, p.text3)
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.size(36.dp).clip(CircleShape).clickable { bots = bots.filterNot { it.id == bot.id }; BotStore.save(ctx, bots) })
                }
            }
        }
    }
}

@Composable
private fun BotField(hint: String, value: String, onChange: (String) -> Unit) {
    val p = P
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surface).padding(horizontal = 16.dp, vertical = 14.dp)) {
        if (value.isEmpty()) Text(hint, style = Type.body, color = p.text3)
        BasicTextField(value, onChange, textStyle = Type.body.copy(color = p.text), cursorBrush = SolidColor(p.text), modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun BotChatScreen(vm: ChatViewModel, bot: Bot, back: () -> Unit) {
    val p = P; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var msgs by remember(bot.id) { mutableStateOf(BotStore.loadChat(ctx, bot.id)) }
    var draft by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(p.bg).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Gk.close, "Back", bg = p.card, onClick = back)
            Spacer(Modifier.width(12.dp)); BotAvatar(bot.avatar, 42.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(bot.name, style = Type.label.copy(fontSize = 18.sp), color = p.text, maxLines = 1)
                Text(if (busy) "Soch raha hai…" else "Bot chat", style = Type.small, color = p.text2)
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (msgs.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BotAvatar(bot.avatar, 76.dp); Spacer(Modifier.height(14.dp))
                    Text("Salam! Main ${bot.name} hoon.", style = Type.title.copy(fontSize = 20.sp), color = p.text)
                    Text("Neeche message likho, ye chat sirf is bot ki hai.", style = Type.small, color = p.text2)
                }
            }
            items(msgs) { m ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start) {
                    Box(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(22.dp)).background(if (m.fromUser) p.card else Color.Transparent).padding(horizontal = 16.dp, vertical = 11.dp)) {
                        Text(m.text, style = Type.body, color = p.text)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(14.dp).clip(RoundedCornerShape(28.dp)).background(p.surface).border(1.dp, p.border, RoundedCornerShape(28.dp)).padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (draft.isEmpty()) Text("${bot.name} ko message likho", style = Type.body, color = p.text3)
                BasicTextField(draft, { draft = it }, textStyle = Type.body.copy(color = p.text), cursorBrush = SolidColor(p.text), modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(40.dp).clip(CircleShape).background(p.accent).clickable(enabled = !busy && draft.isNotBlank()) {
                val text = draft.trim(); draft = ""; busy = true
                val history = msgs.chunked(2).mapNotNull { if (it.size == 2) it[0].text to it[1].text else null }
                msgs = msgs + BotMsg(true, text); BotStore.saveChat(ctx, bot.id, msgs)
                scope.launch {
                    val instruction = "Tum ${bot.name} naam ke bot ho. ${bot.prompt} User ki zaban mein jawab do."
                    val reply = runCatching { vm.callReply(listOf(instruction to "Theek hai, main ${bot.name} hoon.") + history, text) }
                        .getOrElse { "Jawab nahi aa saka. Provider/key check karo." }
                    msgs = msgs + BotMsg(false, reply.ifBlank { "…" }); BotStore.saveChat(ctx, bot.id, msgs); busy = false
                }
            }, contentAlignment = Alignment.Center) { GkIcon(Gk.send, "Send", 20.dp, p.onAccent) }
        }
    }
}
