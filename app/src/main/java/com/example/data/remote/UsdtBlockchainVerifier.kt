package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL

data class VerifiedUsdtTransfer(
    val normalizedTxHash: String,
    val amountUsdt: Double,
    val recipientAddress: String,
    val chain: String
)

data class DepositOutcome(
    val amountUsdt: Double,
    val autoCredited: Boolean,
    val detailMessage: String
)

sealed interface UsdtVerificationResult {
    data class Verified(val transfer: VerifiedUsdtTransfer) : UsdtVerificationResult
    data class NotVerified(val reason: String, val isHashFormat: Boolean) : UsdtVerificationResult
}

/**
 * Real public-blockchain USDT transfer verifier supporting:
 * - TRC20 (Tron USDT: TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t) via TronGrid / TronScan public APIs
 * - BEP20 (BNB Smart Chain USDT: 0x55d398326f99059fF775485246999027B3197955) via BSC JSON-RPC
 * - Polygon (USDT: 0xc2132D05D31c914a87C6611C10748AEb04B58e8F) via Polygon JSON-RPC
 * - ERC20 (Ethereum USDT: 0xdAC17F958D2ee523a2206206994597C13D831ec7) via Ethereum JSON-RPC
 */
object UsdtBlockchainVerifier {

    private const val TRANSFER_EVENT_TOPIC =
        "0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef"

    private const val TRC20_USDT_BASE58 = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"
    private const val BEP20_USDT_CONTRACT = "0x55d398326f99059ff775485246999027b3197955"
    private const val POLYGON_USDT_CONTRACT = "0xc2132d05d31c914a87c6611c10748aeb04b58e8f"
    private const val ERC20_USDT_CONTRACT = "0xdac17f958d2ee523a2206206994597c13d831ec7"

    private val TX_HASH_REGEX = Regex("^(0x)?[0-9a-fA-F]{64}$")

    fun looksLikeTxHash(rawInput: String): Boolean =
        TX_HASH_REGEX.matches(rawInput.trim())

    fun normalizeTxHash(rawInput: String): String =
        rawInput.trim().removePrefix("0x").removePrefix("0X").lowercase()

    suspend fun verifyUsdtTransfer(
        txHashInput: String,
        expectedRecipientAddress: String,
        selectedChain: String
    ): UsdtVerificationResult = withContext(Dispatchers.IO) {
        val trimmedHash = txHashInput.trim()
        val expectedAddr = expectedRecipientAddress.trim()
        if (!looksLikeTxHash(trimmedHash)) {
            return@withContext UsdtVerificationResult.NotVerified(
                reason = "Sender address entered instead of a 64-character blockchain TxID.",
                isHashFormat = false
            )
        }
        if (expectedAddr.length < 16) {
            return@withContext UsdtVerificationResult.NotVerified(
                reason = "Platform USDT deposit wallet is not configured.",
                isHashFormat = true
            )
        }
        val normalizedHash = normalizeTxHash(trimmedHash)
        val chainUpper = selectedChain.uppercase()

        runCatching {
            when {
                chainUpper.contains("TRC") || chainUpper.contains("TRON") || expectedAddr.startsWith("T") -> {
                    verifyTrc20Transfer(normalizedHash, expectedAddr, selectedChain)
                }
                chainUpper.contains("BEP") || chainUpper.contains("BNB") || chainUpper.contains("BSC") -> {
                    verifyEvmUsdtTransfer(
                        rpcUrl = "https://bsc-dataseed.binance.org/",
                        txHashHex = "0x$normalizedHash",
                        normalizedHash = normalizedHash,
                        usdtContract = BEP20_USDT_CONTRACT,
                        decimals = 18,
                        expectedRecipient = expectedAddr,
                        chainLabel = selectedChain
                    )
                }
                chainUpper.contains("POLYGON") || chainUpper.contains("MATIC") -> {
                    verifyEvmUsdtTransfer(
                        rpcUrl = "https://polygon-rpc.com/",
                        txHashHex = "0x$normalizedHash",
                        normalizedHash = normalizedHash,
                        usdtContract = POLYGON_USDT_CONTRACT,
                        decimals = 6,
                        expectedRecipient = expectedAddr,
                        chainLabel = selectedChain
                    )
                }
                else -> {
                    verifyEvmUsdtTransfer(
                        rpcUrl = "https://ethereum-rpc.publicnode.com",
                        txHashHex = "0x$normalizedHash",
                        normalizedHash = normalizedHash,
                        usdtContract = ERC20_USDT_CONTRACT,
                        decimals = 6,
                        expectedRecipient = expectedAddr,
                        chainLabel = selectedChain
                    )
                }
            }
        }.getOrElse { err ->
            UsdtVerificationResult.NotVerified(
                reason = "Blockchain lookup unavailable (${err.message ?: "network error"}). Submitted for verification.",
                isHashFormat = true
            )
        }
    }

    private fun verifyTrc20Transfer(
        normalizedHash: String,
        expectedRecipientBase58: String,
        chainLabel: String
    ): UsdtVerificationResult {
        val expectedHex = tronBase58ToHex41(expectedRecipientBase58)?.lowercase()
        // 1. Primary lookup via TronScan public API (returns decoded trc20TransferInfo with base58 addresses)
        val tronScanResult = runCatching {
            val body = httpGet("https://apilist.tronscanapi.com/api/transaction-info?hash=$normalizedHash")
            val json = JSONObject(body)
            val confirmed = json.optBoolean("confirmed", false) ||
                json.optString("contractRet", "").equals("SUCCESS", ignoreCase = true)
            val transfers = json.optJSONArray("trc20TransferInfo")
            if (confirmed && transfers != null) {
                var matchedAmount = 0.0
                for (i in 0 until transfers.length()) {
                    val item = transfers.optJSONObject(i) ?: continue
                    val contract = item.optString("contract_address", "")
                    val toAddr = item.optString("to_address", "")
                    val rawAmt = item.optString("amount_str", "").ifBlank { item.optString("quant", "") }
                    val decimals = item.optInt("decimals", 6).coerceIn(0, 18)
                    val isUsdt = contract.equals(TRC20_USDT_BASE58, ignoreCase = true)
                    val isRecipientMatch = toAddr.equals(expectedRecipientBase58, ignoreCase = true)
                    if (isUsdt && isRecipientMatch && rawAmt.isNotBlank()) {
                        val value = BigDecimal(rawAmt)
                            .divide(BigDecimal.TEN.pow(decimals), 6, RoundingMode.DOWN)
                            .toDouble()
                        if (value > 0.0) matchedAmount += value
                    }
                }
                if (matchedAmount > 0.0) {
                    return@runCatching UsdtVerificationResult.Verified(
                        VerifiedUsdtTransfer(
                            normalizedTxHash = normalizedHash,
                            amountUsdt = matchedAmount,
                            recipientAddress = expectedRecipientBase58,
                            chain = chainLabel
                        )
                    )
                }
            }
            null
        }.getOrNull()
        if (tronScanResult != null) return tronScanResult

        // 2. Fallback lookup via official TronGrid v1 events API
        val tronGridResult = runCatching {
            val body = httpGet("https://api.trongrid.io/v1/transactions/$normalizedHash/events")
            val json = JSONObject(body)
            val data = json.optJSONArray("data") ?: return@runCatching null
            var matchedAmount = 0.0
            for (i in 0 until data.length()) {
                val ev = data.optJSONObject(i) ?: continue
                if (!ev.optString("event_name").equals("Transfer", ignoreCase = true)) continue
                val contract = ev.optString("contract_address", "")
                if (!contract.equals(TRC20_USDT_BASE58, ignoreCase = true)) continue
                val res = ev.optJSONObject("result") ?: continue
                val toRaw = res.optString("to", "").removePrefix("0x").lowercase()
                val valRaw = res.optString("value", "")
                val toMatches = toRaw.equals(expectedRecipientBase58, ignoreCase = true) ||
                    (expectedHex != null && (toRaw == expectedHex || "41$toRaw" == expectedHex))
                if (toMatches && valRaw.isNotBlank()) {
                    val value = BigDecimal(valRaw)
                        .divide(BigDecimal.TEN.pow(6), 6, RoundingMode.DOWN)
                        .toDouble()
                    if (value > 0.0) matchedAmount += value
                }
            }
            if (matchedAmount > 0.0) {
                UsdtVerificationResult.Verified(
                    VerifiedUsdtTransfer(
                        normalizedTxHash = normalizedHash,
                        amountUsdt = matchedAmount,
                        recipientAddress = expectedRecipientBase58,
                        chain = chainLabel
                    )
                )
            } else null
        }.getOrNull()
        if (tronGridResult != null) return tronGridResult

        return UsdtVerificationResult.NotVerified(
            reason = "TRC20 USDT transfer to platform wallet not confirmed on-chain yet.",
            isHashFormat = true
        )
    }

    private fun verifyEvmUsdtTransfer(
        rpcUrl: String,
        txHashHex: String,
        normalizedHash: String,
        usdtContract: String,
        decimals: Int,
        expectedRecipient: String,
        chainLabel: String
    ): UsdtVerificationResult {
        val cleanRecipientHex = expectedRecipient.trim().removePrefix("0x").removePrefix("0X").lowercase()
        if (cleanRecipientHex.length != 40) {
            return UsdtVerificationResult.NotVerified(
                reason = "Platform wallet address is not an EVM address for $chainLabel.",
                isHashFormat = true
            )
        }
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "eth_getTransactionReceipt")
            put("params", JSONArray().put(txHashHex))
        }.toString()

        val response = httpPostJson(rpcUrl, payload)
        val root = JSONObject(response)
        val receipt = root.optJSONObject("result")
            ?: return UsdtVerificationResult.NotVerified(
                reason = "Transaction not found or still confirming on $chainLabel.",
                isHashFormat = true
            )
        if (!receipt.optString("status", "").equals("0x1", ignoreCase = true)) {
            return UsdtVerificationResult.NotVerified(
                reason = "Blockchain transaction failed or reverted on $chainLabel.",
                isHashFormat = true
            )
        }
        val logs = receipt.optJSONArray("logs")
            ?: return UsdtVerificationResult.NotVerified(
                reason = "No USDT transfer log found in transaction.",
                isHashFormat = true
            )

        var matchedAmount = 0.0
        for (i in 0 until logs.length()) {
            val log = logs.optJSONObject(i) ?: continue
            val contractAddr = log.optString("address", "").lowercase()
            if (contractAddr != usdtContract) continue
            val topics = log.optJSONArray("topics") ?: continue
            if (topics.length() < 3) continue
            val topic0 = topics.optString(0, "").lowercase()
            if (topic0 != TRANSFER_EVENT_TOPIC) continue
            val toTopic = topics.optString(2, "").removePrefix("0x").lowercase()
            if (toTopic.length < 40) continue
            val toAddr = toTopic.takeLast(40)
            if (toAddr != cleanRecipientHex) continue
            val dataHex = log.optString("data", "").removePrefix("0x")
            if (dataHex.isBlank()) continue
            val rawInt = BigInteger(dataHex, 16)
            val amount = BigDecimal(rawInt)
                .divide(BigDecimal.TEN.pow(decimals), 6, RoundingMode.DOWN)
                .toDouble()
            if (amount > 0.0) matchedAmount += amount
        }

        return if (matchedAmount > 0.0) {
            UsdtVerificationResult.Verified(
                VerifiedUsdtTransfer(
                    normalizedTxHash = normalizedHash,
                    amountUsdt = matchedAmount,
                    recipientAddress = expectedRecipient,
                    chain = chainLabel
                )
            )
        } else {
            UsdtVerificationResult.NotVerified(
                reason = "No confirmed USDT transfer to the platform wallet found in this $chainLabel TxID.",
                isHashFormat = true
            )
        }
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "LunaNFT/2.4")
        }
        return try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            BufferedReader(InputStreamReader(stream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostJson(urlStr: String, jsonBody: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            OutputStreamWriter(conn.outputStream).use { it.write(jsonBody) }
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            BufferedReader(InputStreamReader(stream)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun tronBase58ToHex41(address: String): String? {
        val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
        var num = BigInteger.ZERO
        for (ch in address.trim()) {
            val idx = alphabet.indexOf(ch)
            if (idx < 0) return null
            num = num.multiply(BigInteger.valueOf(58)).add(BigInteger.valueOf(idx.toLong()))
        }
        val bytes = num.toByteArray().dropWhile { it == 0.toByte() }.toByteArray()
        if (bytes.size < 25) return null
        val payload = bytes.copyOfRange(0, 21)
        return payload.joinToString("") { "%02x".format(it) }
    }
}
