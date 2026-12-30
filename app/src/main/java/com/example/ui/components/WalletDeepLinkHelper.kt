package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Builds standard EIP-681 / Universal Link payment URIs for launching external Web3 wallets
 * (MetaMask, Trust Wallet, Binance) directly with the official USDT token contract, network,
 * receiving address, and user-entered amount pre-filled.
 */
object WalletDeepLinkHelper {

    private const val USDT_BEP20_CONTRACT = "0x55d398326f99059fF775485246999027B3197955"
    private const val USDT_ERC20_CONTRACT = "0xdAC17F958D2ee523a2206206994597C13D831ec7"
    private const val USDT_TRC20_CONTRACT = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"

    private const val BSC_CHAIN_ID = 56
    private const val ETH_CHAIN_ID = 1

    private const val TRUST_COIN_BSC = 20000714
    private const val TRUST_COIN_ETH = 60
    private const val TRUST_COIN_TRON = 195

    private enum class UsdtNet { BEP20, ERC20, TRC20 }

    private fun resolveNetwork(networkLabel: String): UsdtNet {
        val upper = networkLabel.uppercase()
        return when {
            upper.contains("BEP20") || upper.contains("BNB") || upper.contains("BSC") -> UsdtNet.BEP20
            upper.contains("ERC20") || upper.contains("ETH") -> UsdtNet.ERC20
            else -> UsdtNet.TRC20
        }
    }

    private fun toBaseUnitsString(amount: Double, decimals: Int): String {
        val safeAmount = if (amount > 0.0) amount else 10.0
        val scaled = BigDecimal.valueOf(safeAmount)
            .movePointRight(decimals)
            .setScale(0, RoundingMode.DOWN)
        return scaled.toPlainString()
    }

    private fun formatDecimalAmount(amount: Double): String {
        val safeAmount = if (amount > 0.0) amount else 10.0
        return BigDecimal.valueOf(safeAmount)
            .stripTrailingZeros()
            .toPlainString()
    }

    private fun copyAddressToClipboard(context: Context, address: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("AetherNFT USDT Address", address))
    }

    /**
     * Launches MetaMask with an EIP-681 USDT token transfer link for BEP20 (BNB Smart Chain) or ERC20.
     */
    fun payWithMetaMask(
        context: Context,
        recipientAddress: String,
        networkLabel: String,
        amountUsdt: Double,
        onStatus: (String) -> Unit
    ) {
        val cleanAddress = recipientAddress.trim()
        if (cleanAddress.length < 10) {
            onStatus("Invalid platform USDT address")
            return
        }
        copyAddressToClipboard(context, cleanAddress)
        val net = resolveNetwork(networkLabel)
        if (net == UsdtNet.TRC20) {
            onStatus("MetaMask supports BEP20/ERC20. Address copied — use Trust Wallet or Binance for TRC20.")
            return
        }
        val contract = if (net == UsdtNet.BEP20) USDT_BEP20_CONTRACT else USDT_ERC20_CONTRACT
        val chainId = if (net == UsdtNet.BEP20) BSC_CHAIN_ID else ETH_CHAIN_ID
        val decimals = if (net == UsdtNet.BEP20) 18 else 6
        val baseUnits = toBaseUnitsString(amountUsdt, decimals)

        val universalUrl = "https://link.metamask.io/send/$contract@$chainId/transfer?address=$cleanAddress&uint256=$baseUnits"
        val fallbackUri = "ethereum:$contract@$chainId/transfer?address=$cleanAddress&uint256=$baseUnits"

        val opened = launchUri(context, universalUrl) || launchUri(context, fallbackUri)
        if (opened) {
            onStatus("Opening MetaMask (${formatDecimalAmount(amountUsdt)} USDT • ${net.name}) — paste TxID after paying")
        } else {
            onStatus("MetaMask not found. Address copied — paste it in your wallet app.")
        }
    }

    /**
     * Launches Trust Wallet directly on the Send USDT screen for BEP20, ERC20, or TRC20.
     */
    fun payWithTrustWallet(
        context: Context,
        recipientAddress: String,
        networkLabel: String,
        amountUsdt: Double,
        onStatus: (String) -> Unit
    ) {
        val cleanAddress = recipientAddress.trim()
        if (cleanAddress.length < 10) {
            onStatus("Invalid platform USDT address")
            return
        }
        copyAddressToClipboard(context, cleanAddress)
        val net = resolveNetwork(networkLabel)
        val (coinId, tokenId) = when (net) {
            UsdtNet.BEP20 -> TRUST_COIN_BSC to USDT_BEP20_CONTRACT
            UsdtNet.ERC20 -> TRUST_COIN_ETH to USDT_ERC20_CONTRACT
            UsdtNet.TRC20 -> TRUST_COIN_TRON to USDT_TRC20_CONTRACT
        }
        val amtStr = formatDecimalAmount(amountUsdt)
        val trustUrl = "https://link.trustwallet.com/send?coin=$coinId&address=$cleanAddress&amount=$amtStr&token_id=$tokenId"

        val opened = launchUri(context, trustUrl)
        if (opened) {
            onStatus("Opening Trust Wallet ($amtStr USDT • ${net.name}) — paste TxID after paying")
        } else {
            onStatus("Trust Wallet not found. Address copied — paste it in your wallet app.")
        }
    }

    /**
     * Copies the official USDT receiving address and opens the Binance app (or web fallback)
     * so users can complete a direct BEP20 / TRC20 / ERC20 transfer smoothly.
     */
    fun payWithBinance(
        context: Context,
        recipientAddress: String,
        networkLabel: String,
        onStatus: (String) -> Unit
    ) {
        val cleanAddress = recipientAddress.trim()
        if (cleanAddress.length < 10) {
            onStatus("Invalid platform USDT address")
            return
        }
        copyAddressToClipboard(context, cleanAddress)
        val net = resolveNetwork(networkLabel)

        val binanceLaunch = runCatching {
            context.packageManager.getLaunchIntentForPackage("com.binance.dev")
                ?: context.packageManager.getLaunchIntentForPackage("com.binance.us")
        }.getOrNull()

        val opened = if (binanceLaunch != null) {
            runCatching {
                binanceLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(binanceLaunch)
                true
            }.getOrDefault(false)
        } else {
            launchUri(context, "https://www.binance.com/en/my/wallet/account/main/withdrawal/crypto/USDT")
        }

        if (opened) {
            onStatus("Address copied! In Binance select USDT (${net.name}), paste address & submit TxID here.")
        } else {
            onStatus("Address copied! Open Binance and send USDT (${net.name}) to the copied address.")
        }
    }

    private fun launchUri(context: Context, url: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
