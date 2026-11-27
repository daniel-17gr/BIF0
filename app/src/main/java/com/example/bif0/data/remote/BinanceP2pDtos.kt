package com.example.bif0.data.remote

import kotlinx.serialization.Serializable

/**
 * Request payload for the Binance P2P advertisement search endpoint.
 */
@Serializable
data class BinanceP2pSearchRequest(
    val asset: String = "USDT",
    val fiat: String = "BIF",
    val tradeType: String,
    val page: Int = 1,
    val rows: Int = 10,
    val payTypes: List<String> = emptyList(),
    val publisherType: String? = null,
    val transAmount: String = "",
)

/**
 * Top-level response returned by the Binance P2P advertisement search endpoint.
 */
@Serializable
data class BinanceP2pSearchResponse(
    val code: String? = null,
    val message: String? = null,
    val messageDetail: String? = null,
    val data: List<BinanceP2pAdWrapper> = emptyList(),
    val total: Int = 0,
    val success: Boolean = false,
)

/**
 * Wrapper entry in the Binance P2P `data` array containing the advertisement details.
 */
@Serializable
data class BinanceP2pAdWrapper(
    val adv: BinanceP2pAdv? = null,
)

/**
 * Advertisement metadata returned by Binance P2P, including the quoted unit price string.
 */
@Serializable
data class BinanceP2pAdv(
    val advNo: String? = null,
    val price: String? = null,
    val asset: String? = null,
    val fiatUnit: String? = null,
    val tradeType: String? = null,
)
