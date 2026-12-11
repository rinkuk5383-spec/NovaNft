package com.example.ui.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.AdminActivity
import com.example.R
import com.example.data.model.AppInstallRecord
import com.example.data.model.WalletTransaction

/**
 * Fires real Android heads-up status bar notifications + sound alerts in the Admin App
 * whenever a customer submits a new USDT deposit request.
 */
object AdminDepositNotifier {

    private const val CHANNEL_ID = "lunanft_admin_usdt_deposits"
    private const val CHANNEL_NAME = "Customer USDT Deposits"
    private const val CHANNEL_DESC = "Instant alerts when a customer submits a new USDT deposit request"
    private const val PREFS_NAME = "lunanft_admin_deposit_alerts"
    private const val KEY_SEEN_IDS = "seen_pending_deposit_ids"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 280L, 140L, 280L)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Checks incoming pending USDT deposits against previously alerted IDs.
     * Triggers an Android system notification + notification sound for each brand-new deposit,
     * and returns the newly detected deposits for optional in-app banner highlighting.
     */
    fun notifyNewPendingDeposits(
        context: Context,
        pendingDeposits: List<WalletTransaction>
    ): List<WalletTransaction> {
        if (pendingDeposits.isEmpty()) return emptyList()
        ensureChannel(context)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenIds = prefs.getStringSet(KEY_SEEN_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()

        val newlyArrived = pendingDeposits.filter { tx ->
            tx.id.isNotBlank() && !seenIds.contains(tx.id)
        }
        if (newlyArrived.isEmpty()) return emptyList()

        newlyArrived.forEach { tx ->
            seenIds.add(tx.id)
            postSystemNotification(context, tx)
        }

        // Keep seen set bounded to last 400 deposit IDs
        val bounded = if (seenIds.size > 400) seenIds.toList().takeLast(400).toSet() else seenIds
        prefs.edit().putStringSet(KEY_SEEN_IDS, bounded).apply()

        playAlertChime(context)
        return newlyArrived
    }

    private fun postSystemNotification(context: Context, tx: WalletTransaction) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(context, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_tab", 6)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            tx.id.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val amountLabel = "${"%,.2f".format(tx.amount)} ${tx.currency.ifBlank { "USDT" }}"
        val senderHint = tx.counterpartyAddress.ifBlank { tx.txHash }.take(20)
        val detailLine = buildString {
            append(tx.title.ifBlank { "Customer USDT Deposit" })
            if (tx.chain.isNotBlank()) append(" (${tx.chain})")
            if (senderHint.isNotBlank()) append(" • $senderHint")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_admin_launcher)
            .setContentTitle("New USDT Deposit: +$amountLabel")
            .setContentText(detailLine)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Customer submitted a deposit of $amountLabel.\n$detailLine\nTap to verify TxID and credit balance."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(tx.id.hashCode(), notification)
        }
    }

    fun notifyNewPendingWithdrawals(
        context: Context,
        pendingWithdrawals: List<WalletTransaction>
    ): List<WalletTransaction> {
        if (pendingWithdrawals.isEmpty()) return emptyList()
        ensureChannel(context)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenIds = prefs.getStringSet("seen_pending_withdrawal_ids", emptySet())?.toMutableSet() ?: mutableSetOf()

        val newlyArrived = pendingWithdrawals.filter { tx ->
            tx.id.isNotBlank() && !seenIds.contains(tx.id)
        }
        if (newlyArrived.isEmpty()) return emptyList()

        newlyArrived.forEach { tx ->
            seenIds.add(tx.id)
            postWithdrawalNotification(context, tx)
        }

        val bounded = if (seenIds.size > 400) seenIds.toList().takeLast(400).toSet() else seenIds
        prefs.edit().putStringSet("seen_pending_withdrawal_ids", bounded).apply()

        playAlertChime(context)
        return newlyArrived
    }

    private fun postWithdrawalNotification(context: Context, tx: WalletTransaction) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(context, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_tab", 6)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("wd_${tx.id}").hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val amountLabel = "${"%,.2f".format(tx.amount)} ${tx.currency.ifBlank { "USDT" }}"
        val destHint = tx.counterpartyAddress.ifBlank { tx.txHash }.take(22)
        val detailLine = buildString {
            append("To: $destHint")
            if (tx.chain.isNotBlank()) append(" (${tx.chain})")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_admin_launcher)
            .setContentTitle("USDT Withdrawal Request: $amountLabel")
            .setContentText(detailLine)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Customer requested a withdrawal of $amountLabel.\n$detailLine\nTap to Approve, keep Pending, or Reject & Refund."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("wd_${tx.id}").hashCode(), notification)
        }
    }

    fun notifyNewPendingTransfers(
        context: Context,
        pendingTransfers: List<WalletTransaction>
    ): List<WalletTransaction> {
        if (pendingTransfers.isEmpty()) return emptyList()
        ensureChannel(context)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenIds = prefs.getStringSet("seen_pending_transfer_ids", emptySet())?.toMutableSet() ?: mutableSetOf()

        val newlyArrived = pendingTransfers.filter { tx ->
            tx.id.isNotBlank() && !seenIds.contains(tx.id)
        }
        if (newlyArrived.isEmpty()) return emptyList()

        newlyArrived.forEach { tx ->
            seenIds.add(tx.id)
            postTransferNotification(context, tx)
        }

        val bounded = if (seenIds.size > 400) seenIds.toList().takeLast(400).toSet() else seenIds
        prefs.edit().putStringSet("seen_pending_transfer_ids", bounded).apply()

        playAlertChime(context)
        return newlyArrived
    }

    private fun postTransferNotification(context: Context, tx: WalletTransaction) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(context, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_tab", 6)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("p2p_${tx.id}").hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val amountLabel = "${"%,.2f".format(tx.amount)} ${tx.currency.ifBlank { "USDT" }}"
        val recipientHint = tx.counterpartyAddress.ifBlank { tx.txHash }.take(24)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_admin_launcher)
            .setContentTitle("P2P USDT Transfer Request: $amountLabel")
            .setContentText("To: $recipientHint • Waiting for Admin approval")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Customer requested a wallet-to-wallet transfer of $amountLabel to $recipientHint.\nTap to Approve & Credit recipient or Reject & Refund sender."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("p2p_${tx.id}").hashCode(), notification)
        }
    }

    /**
     * Alerts Admin via system notification when multiple distinct user profiles log in on the same phone.
     * Tracks deviceId + profileCount so Admin is re-notified only if a brand-new device or additional profile appears.
     */
    fun notifyMultiAccountDevices(
        context: Context,
        multiAccountDevices: List<Pair<String, List<AppInstallRecord>>>
    ): List<Pair<String, List<AppInstallRecord>>> {
        if (multiAccountDevices.isEmpty()) return emptyList()
        ensureChannel(context)

        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenKeys = prefs.getStringSet("seen_multi_account_devices", emptySet())?.toMutableSet() ?: mutableSetOf()
        val newlyDetected = mutableListOf<Pair<String, List<AppInstallRecord>>>()

        multiAccountDevices.forEach { (deviceId, records) ->
            val distinctCount = records.mapNotNull { it.userId?.takeIf { uid -> uid.isNotBlank() } }.distinct().size
            if (distinctCount >= 2) {
                val alertKey = "${deviceId}_$distinctCount"
                if (!seenKeys.contains(alertKey)) {
                    seenKeys.add(alertKey)
                    newlyDetected += deviceId to records
                    postMultiAccountNotification(context, deviceId, records, distinctCount)
                }
            }
        }

        if (newlyDetected.isNotEmpty()) {
            val bounded = if (seenKeys.size > 300) seenKeys.toList().takeLast(300).toSet() else seenKeys
            prefs.edit().putStringSet("seen_multi_account_devices", bounded).apply()
            playAlertChime(context)
        }
        return newlyDetected
    }

    private fun postMultiAccountNotification(
        context: Context,
        deviceId: String,
        records: List<AppInstallRecord>,
        profileCount: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(context, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_tab", 4)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("multi_$deviceId").hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deviceModel = records.firstOrNull { it.deviceModel.isNotBlank() }?.deviceModel ?: "Android Phone"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_admin_launcher)
            .setContentTitle("Multi-Account Alert: $profileCount Profiles on 1 Phone")
            .setContentText("$deviceModel ($deviceId) • Tap to inspect or block device")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "$profileCount different customer profiles logged in from the same phone ($deviceModel • $deviceId). Open Customers tab to inspect or block this device."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(("multi_$deviceId").hashCode(), notification)
        }
    }

    private fun playAlertChime(context: Context) {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(context.applicationContext, uri)?.play()
        }
    }
}
