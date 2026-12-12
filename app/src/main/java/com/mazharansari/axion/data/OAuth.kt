package com.mazharansari.axion.data

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * v0.9.8 OAuth connectors: Connect -> provider authorize page in the browser -> deep link back -> Connected.
 * Client IDs are intentionally blank: the owner registers ONE OAuth app per provider (GitHub Settings ->
 * Developer settings -> OAuth Apps; Google Cloud Console -> Credentials) with redirect URI axion://oauth
 * and pastes the client ID here (or in the app's connector settings). No account is created by the app.
 */
object OAuth {
    const val REDIRECT = "axion://oauth"
    const val GITHUB_CLIENT_ID = ""   // owner: register OAuth app, redirect axion://oauth
    const val GOOGLE_CLIENT_ID = ""   // owner: Google Cloud OAuth client (Android/web), redirect axion://oauth

    fun githubUrl() = "https://github.com/login/oauth/authorize?client_id=$GITHUB_CLIENT_ID" +
        "&redirect_uri=${Uri.encode(REDIRECT)}&scope=repo%20read:user&state=github"
    fun googleUrl() = "https://accounts.google.com/o/oauth2/v2/auth?client_id=$GOOGLE_CLIENT_ID" +
        "&redirect_uri=${Uri.encode(REDIRECT)}&response_type=code&scope=" +
        Uri.encode("openid email profile https://www.googleapis.com/auth/drive.file") + "&state=google&access_type=offline&prompt=consent"

    fun open(ctx: Context, url: String) =
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("axion_oauth", Context.MODE_PRIVATE)
    fun connected(ctx: Context, provider: String) = prefs(ctx).getBoolean("conn_$provider", false)
    /** Called from MainActivity when axion://oauth?code=...&state=github|google comes back. */
    fun handleRedirect(ctx: Context, uri: Uri?): Boolean {
        if (uri == null || uri.scheme != "axion" || uri.host != "oauth") return false
        val provider = uri.getQueryParameter("state") ?: return false
        val code = uri.getQueryParameter("code") ?: return false
        // Token exchange needs the client secret / a token endpoint; the code is kept on-device only.
        prefs(ctx).edit().putBoolean("conn_$provider", true).putString("code_$provider", code).apply()
        return true
    }
    fun disconnect(ctx: Context, provider: String) =
        prefs(ctx).edit().remove("conn_$provider").remove("code_$provider").apply()
}
