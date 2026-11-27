package com.example.bif0.data.remote

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

/**
 * Retrofit service for querying live USDT/BIF advertisements from Binance P2P.
 */
interface BinanceP2pApi {

    @POST("bapi/c2c/v2/friendly/c2c/adv/search")
    suspend fun searchAds(
        @Body request: BinanceP2pSearchRequest,
    ): BinanceP2pSearchResponse

    companion object {
        private const val BASE_URL = "https://p2p.binance.com/"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
        private const val TIMEOUT_SECONDS = 15L

        /**
         * Creates a configured [BinanceP2pApi] instance with browser-like headers,
         * 15-second timeouts, and lenient kotlinx.serialization parsing.
         */
        @OptIn(ExperimentalSerializationApi::class)
        fun create(): BinanceP2pApi {
            val json = Json {
                ignoreUnknownKeys = true
                explicitNulls = true
                encodeDefaults = true
            }

            val okHttpClient = OkHttpClient.Builder()
                .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("Accept", "application/json")
                        .header("Content-Type", "application/json")
                        .header("User-Agent", USER_AGENT)
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(BinanceP2pApi::class.java)
        }
    }
}
