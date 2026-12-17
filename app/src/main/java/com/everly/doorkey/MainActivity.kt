package com.everly.doorkey

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Shows the guest's room key and lets the phone present it over NFC.
 *
 * The key is loaded by scanning the dashboard's key QR (a deep link
 * doorkey://k?t=DK1|<room>|<checkout>|<sig>). KeyHostApduService then hands
 * "<room>|Guest||Room Key" to the door.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        handleIntent(intent)
        render()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (handleIntent(intent)) render()
    }

    // doorkey://k?t=<token>  (the dashboard QR). Also accepts ?room=200.
    private fun handleIntent(intent: Intent?): Boolean {
        val data = intent?.data ?: return false
        val value = data.getQueryParameter("t") ?: data.getQueryParameter("room") ?: return false
        return loadToken(value)
    }

    // Accepts "DK1|room|checkout|keyId|sig" (one QR key per record). Older QRs have no keyId.
    private fun loadToken(raw: String): Boolean {
        if (!raw.startsWith("DK1|")) return false
        val p = raw.split("|")
        if (p.size < 3) return false
        val room = p[1]
        val checkout = p[2]
        val keyId = if (p.size >= 5) p[3] else ""
        if (room.isEmpty()) return false
        getSharedPreferences(KeyHostApduService.PREFS, MODE_PRIVATE).edit()
            .putString(KeyHostApduService.KEY_ROOM, room)
            .putString(KeyHostApduService.KEY_CHECKOUT, checkout)
            .putString(KeyHostApduService.KEY_KEYID, keyId)
            .putString(KeyHostApduService.KEY_TOKEN, raw)
            .apply()
        return true
    }

    private fun render() {
        val prefs = getSharedPreferences(KeyHostApduService.PREFS, MODE_PRIVATE)
        val room = prefs.getString(KeyHostApduService.KEY_ROOM, "") ?: ""
        val checkout = prefs.getString(KeyHostApduService.KEY_CHECKOUT, "") ?: ""
        findViewById<TextView>(R.id.roomBig).text = if (room.isEmpty()) "No key" else "Room $room"
        // Short phone ID, the same one the front desk sees on the dashboard (Activity > QR key).
        val phoneId = KeyHostApduService.deviceId(this).takeLast(6).uppercase()
        findViewById<TextView>(R.id.sub).text = when {
            room.isEmpty() -> "Scan your key QR to load your room.\n\nPhone ID $phoneId"
            checkout.isNotEmpty() -> "Valid until $checkout\n\nUnlock the phone and tap it on the door.\n\nPhone ID $phoneId"
            else -> "Unlock the phone and tap it on the door.\n\nPhone ID $phoneId"
        }
    }
}
