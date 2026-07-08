package com.example.spendcheck.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.spendcheck.data.AppDatabase
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionRepository
import com.example.spendcheck.data.TransactionSource
import com.example.spendcheck.parser.SmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * SmsReceiver is a BroadcastReceiver, registered in AndroidManifest.xml for the
 * SMS_RECEIVED action. Android creates a new instance of this class and calls
 * [onReceive] each time a text message arrives - there is nothing running in the
 * background between messages, which is exactly the "no polling, no persistent
 * service" behavior this app is built around.
 *
 * IMPORTANT: onReceive() must return quickly (the OS gives broadcast receivers only a
 * few seconds before considering them unresponsive), and it runs on the main thread.
 * Since parsing + a database write could take a moment, we do that work on a background
 * coroutine. Because the receiver instance itself is destroyed as soon as onReceive()
 * returns, we use goAsync() to tell Android "wait for me, I'm not done yet" until our
 * coroutine finishes.
 */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        // Telephony.Sms.Intents.getMessagesFromIntent handles the low-level details of
        // reassembling a possibly-multipart SMS into full Message objects for us.
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        // A single logical SMS can arrive as multiple PDU parts; concatenate their bodies
        // and use the timestamp of the first part.
        val fullBody = messages.joinToString(separator = "") { it.messageBody ?: "" }
        val timestamp = messages.first().timestampMillis

        // goAsync() keeps the receiver alive past onReceive() returning, so our coroutine
        // below is allowed to finish its database write before the OS reclaims this receiver.
        val pendingResult = goAsync()

        // A short-lived scope just for this one broadcast; SupervisorJob so a failure here
        // can't affect anything else, Dispatchers.IO because we're about to touch the database.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val parsed = SmsParser.parse(fullBody, timestamp)
                if (parsed != null) {
                    val repository = TransactionRepository(
                        AppDatabase.getInstance(context).transactionDao()
                    )
                    repository.insertParsedIfNew(
                        Transaction(
                            amount = parsed.amount,
                            type = parsed.type,
                            counterparty = parsed.counterparty,
                            timestampMillis = parsed.timestampMillis,
                            source = TransactionSource.SMS_AUTO,
                            rawSmsBody = parsed.rawSmsBody
                        )
                    )
                }
            } finally {
                // Always signal completion, even if parsing/insert throws, so the OS can
                // clean up this receiver instance.
                pendingResult.finish()
            }
        }
    }
}
