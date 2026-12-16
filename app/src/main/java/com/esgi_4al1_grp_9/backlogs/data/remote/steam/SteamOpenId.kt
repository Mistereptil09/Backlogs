package com.esgi_4al1_grp_9.backlogs.data.remote.steam

import android.net.Uri

/**
 * Steam login. The login page opens in a WebView. Once the user is logged in, Steam sends them
 * to RETURN_TO with the SteamID in the address.
 */
object SteamOpenId {

    // Steam only accepts an https address here. ".invalid" is a domain that can never exist,
    // so the WebView never really loads it: it stops as soon as it sees this address.
    const val RETURN_TO = "https://backlogs.invalid/steam/callback"

    private const val CLAIMED_ID_PREFIX = "https://steamcommunity.com/openid/id/"

    fun loginUrl(): String {
        return Uri.parse("https://steamcommunity.com/openid/login").buildUpon()
            .appendQueryParameter("openid.ns", "http://specs.openid.net/auth/2.0")
            .appendQueryParameter("openid.mode", "checkid_setup")
            .appendQueryParameter("openid.claimed_id", "http://specs.openid.net/auth/2.0/identifier_select")
            .appendQueryParameter("openid.identity", "http://specs.openid.net/auth/2.0/identifier_select")
            .appendQueryParameter("openid.return_to", RETURN_TO)
            .appendQueryParameter("openid.realm", "https://backlogs.invalid")
            .build()
            .toString()
    }

    fun isCallback(url: String): Boolean {
        return url.startsWith(RETURN_TO)
    }

    /** Reads the SteamID from Steam's answer. Null if the user cancelled or the answer is wrong. */
    fun getSteamId(params: Map<String, String>): String? {
        if (params["openid.mode"] != "id_res") return null

        // Looks like https://steamcommunity.com/openid/id/76561198012345678
        val claimedId = params["openid.claimed_id"] ?: return null
        if (!claimedId.startsWith(CLAIMED_ID_PREFIX)) return null

        val steamId = claimedId.removePrefix(CLAIMED_ID_PREFIX)
        if (steamId.length != 17 || !steamId.all { it.isDigit() }) return null
        return steamId
    }
}
