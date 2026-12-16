package com.esgi_4al1_grp_9.backlogs.data.remote.steam

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object SteamApiFactory {

    fun create(key: String): SteamApi {
        // Adds ?key=... to every request
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val url = chain.request().url.newBuilder()
                    .addQueryParameter("key", key)
                    .build()
                chain.proceed(chain.request().newBuilder().url(url).build())
            }
            .build()

        // Steam sends many fields we don't use: ignore them
        val json = Json { ignoreUnknownKeys = true }

        return Retrofit.Builder()
            .baseUrl("https://api.steampowered.com/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(SteamApi::class.java)
    }
}
