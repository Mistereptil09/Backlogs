package com.esgi_4al1_grp_9.backlogs.data.remote.steam

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Anyone could fake Steam's answer with someone else's SteamID. So we send the answer back to
 * Steam and ask "did you really send this?". Steam replies with a text containing "is_valid:true".
 */
class SteamOpenIdVerifier {

    private val client = OkHttpClient()

    /** Throws an IOException when there is no network. */
    suspend fun isValid(params: Map<String, String>): Boolean {
        // Same parameters, only the mode changes
        val form = FormBody.Builder()
        for ((key, value) in params) {
            if (key == "openid.mode") {
                form.add(key, "check_authentication")
            } else {
                form.add(key, value)
            }
        }

        val request = Request.Builder()
            .url("https://steamcommunity.com/openid/login")
            .post(form.build())
            .build()

        // execute() blocks until Steam answers: run it on a background thread
        return withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string() ?: ""
                text.contains("is_valid:true")
            }
        }
    }
}
