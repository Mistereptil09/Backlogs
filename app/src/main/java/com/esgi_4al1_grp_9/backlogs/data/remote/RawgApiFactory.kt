package com.esgi_4al1_grp_9.backlogs.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Builds the [RawgApi] client. */
object RawgApiFactory {

    /**
     * @param apiKey usually BuildConfig.RAWG_API_KEY
     * @param baseUrl
     */
    fun create(apiKey: String, baseUrl: String = RawgApi.BASE_URL): RawgApi {
        val client = OkHttpClient.Builder()
            // Adds ?key=... to every request, so RawgApi functions don't need a key parameter
            .addInterceptor { chain ->
                val request = chain.request()
                val url = request.url.newBuilder().addQueryParameter("key", apiKey).build()
                chain.proceed(request.newBuilder().url(url).build())
            }
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            // Caps the whole call, DNS lookup included (connect/read timeouts don't cover DNS),
            // so a dead network fails as an IOException instead of hanging
            .callTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(RawgJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(RawgApi::class.java)
    }
}
