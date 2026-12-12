package com.mazharansari.axion.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mazharansari.axion.data.OAuth
import com.mazharansari.axion.ui.ChatViewModel
import com.mazharansari.axion.ui.Route
import com.mazharansari.axion.ui.components.*
import com.mazharansari.axion.ui.theme.P
import com.mazharansari.axion.ui.theme.Type
import kotlinx.coroutines.launch

/** v0.9.8 Connectors: sirf apps. Providers (API keys/models/server) alag Providers section mein hain. */
data class AppConnector(val id: String, val name: String, val desc: String, val authorizeUrl: String?, val mcpUrl: String?, val needs: String)

val APP_CONNECTORS = listOf(
    AppConnector("github", "GitHub", "Repos, issues, code search", null, "https://api.githubcopilot.com/mcp/", "OAuth app register karo (redirect axion://oauth) ya MCP token"),
    AppConnector("google", "Google", "Drive, Gmail, Calendar", null, null, "Google Cloud OAuth client register karo (redirect axion://oauth)"),
    AppConnector("notion", "Notion", "Pages aur databases", "https://www.notion.so/profile/integrations", "https://mcp.notion.com/mcp", "Authorize page par login karke allow karo"),
    AppConnector("canva", "Canva", "Designs banao aur edit karo", "https://www.canva.com/settings/your-apps", "https://mcp.canva.com/mcp", "Canva account se authorize karo"),
    AppConnector("figma", "Figma", "Design files dekho", "https://www.figma.com/settings", "https://mcp.figma.com/mcp", "Figma account se authorize karo"),
    AppConnector("supabase", "Supabase", "Database aur projects", "https://supabase.com/dashboard/account/tokens", "https://mcp.supabase.com/mcp", "Authorize ya access token chahiye hoga"),
    AppConnector("vercel", "Vercel", "Deployments aur projects", "https://vercel.com/account/tokens", "https://mcp.vercel.com", "Authorize ya token chahiye hoga"),
    AppConnector("cloudflare", "Cloudflare", "Workers, DNS, Pages", "https://dash.cloudflare.com/profile/api-tokens", "https://mcp.cloudflare.com/mcp", "Authorize ya API token chahiye hoga"),
    AppConnector("slack", "Slack", "Channels aur messages", "https://api.slack.com/apps", null, "Apna Slack app register karna hoga"),
    AppConnector("discord", "Discord", "Servers aur channels", "https://discord.com/developers/applications", null, "Apna Discord app register karna hoga"),
    AppConnector("spotify", "Spotify", "Playlists aur playback", "https://developer.spotify.com/dashboard", null, "Spotify developer app register karna hoga"),
    AppConnector("picsart", "Picsart", "Photo editing", "https://picsart.com/api", null, "Picsart API access lena hoga, direct authorize nahi hai"),
)

@Composable
fun AppsScreen(vm: ChatViewModel, nav: (Route) -> Unit, back: () -> Unit) {
    val p = P; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val mcp by vm.g.mcp.servers.collectAsState()
    var q by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    fun isConnected(a: AppConnector): Boolean =
        OAuth.connected(ctx, a.id) || (a.mcpUrl != null && mcp.any { it.url == a.mcpUrl })
    Column(Modifier.fillMaxSize().background(p.page2)) {
        ScreenHeader("Connectors", back)
        Text("Apps connect karo — Connect dabane par usi app ka authorize page khulega. AI providers aur API keys Providers section mein hain.",
            style = Type.small.copy(fontSize = 14.sp, lineHeight = 20.sp), color = p.text2, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        Row(Modifier.padding(16.dp).fillMaxWidth().height(48.dp).clip(RoundedCornerShape(50)).background(p.card).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            GkIcon(Gk.search, null, 18.dp, p.text2); Spacer(Modifier.width(8.dp))
            Box { if (q.isEmpty()) Text("Search connectors", style = Type.body, color = p.text3)
                BasicTextField(q, { q = it }, singleLine = true, textStyle = Type.body.copy(color = p.text), cursorBrush = SolidColor(p.text), modifier = Modifier.fillMaxWidth()) }
        }
        note?.let { Text(it, style = Type.small, color = p.text2, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
        LazyColumn(Modifier.weight(1f).navigationBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item { SettingsGroup {
                APP_CONNECTORS.filter { q.isBlank() || it.name.contains(q, true) }.forEach { a ->
                    val connected = remember(refresh, mcp) { isConnected(a) }
                    SettingsRow(Gk.connectors, a.name, if (connected) "Connected · ${a.desc}" else a.desc, chevron = false, trailing = {
                        Pill(if (connected) "Connected" else "Connect", filled = !connected) {
                            when {
                                connected -> { OAuth.disconnect(ctx, a.id); mcp.filter { it.url == a.mcpUrl }.forEach { vm.g.mcp.remove(it.id) }; refresh++; note = "${a.name} disconnect ho gaya" }
                                a.id == "github" && OAuth.GITHUB_CLIENT_ID.isBlank() -> { note = "GitHub: pehle apna OAuth app register karo, redirect axion://oauth. Page khol raha hoon."; OAuth.open(ctx, "https://github.com/settings/developers") }
                                a.id == "google" && OAuth.GOOGLE_CLIENT_ID.isBlank() -> { note = "Google: pehle Google Cloud OAuth client register karo, redirect axion://oauth. Page khol raha hoon."; OAuth.open(ctx, "https://console.cloud.google.com/apis/credentials") }
                                a.id == "github" -> OAuth.open(ctx, OAuth.githubUrl())
                                a.id == "google" -> OAuth.open(ctx, OAuth.googleUrl())
                                a.mcpUrl != null -> { note = "${a.name}: authorize page khul raha hai. ${a.needs}"; a.authorizeUrl?.let { OAuth.open(ctx, it) }
                                    scope.launch { vm.g.mcp.add(a.name, a.mcpUrl, ""); refresh++ } }
                                else -> { note = "${a.name}: ${a.needs}. Page khol raha hoon."; a.authorizeUrl?.let { OAuth.open(ctx, it) } }
                            }
                        }
                    })
                    Divider()
                }
            } }
            item {
                SectionLabel("Custom MCP server")
                SettingsGroup {
                    mcp.filter { s -> APP_CONNECTORS.none { it.mcpUrl == s.url } }.forEach { s ->
                        SettingsRow(Gk.connectors, s.name, s.url, chevron = false, trailing = { IconTap(Gk.trash, "Remove") { vm.g.mcp.remove(s.id) } }); Divider()
                    }
                    SettingsRow(Gk.plus, "Add custom connector", "Koi bhi remote MCP server URL") { nav(Route.CustomConnector) }
                }
            }
        }
    }
}
