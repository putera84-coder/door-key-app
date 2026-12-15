package com.everly.doorkey

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Shows the guest's room key and lets the phone present it over NFC.
 *
 * The key is loaded either by scanning the dashboard's key QR (a deep link
 * doorkey://k?t=DK1|<room>|<checkout>|<sig>) or by typing the room number here.
 * KeyHostApduService then hands "<room>|Guest||Room Key" to the door.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        handleIntent(intent)
        render()

        findViewById<Button>(R.id.loadBtn).setOnClickListener {
            val raw = findViewById<EditText>(R.id.tokenInput).text.toString().trim()
            if (loadToken(raw)) {
                render()
                Toast.makeText(this, "Key loaded", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Enter a room number (or paste a key)", Toast.LENGTH_SHORT).show()
            }
        }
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

    // Accepts a full "DK1|room|checkout|sig" token, or just a room number.
    private fun loadToken(raw: String): Boolean {
        var room = ""
        var checkout = ""
        val token = raw
        if (raw.startsWith("DK1|")) {
            val p = raw.split("|")
            if (p.size >= 3) { room = p[1]; checkout = p[2] }
        } else if (raw.isNotEmpty() && raw.all { it.isDigit() }) {
            room = raw
        } else {
            return false
        }
        if (room.isEmpty()) return false
        getSharedPreferences(KeyHostApduService.PREFS, MODE_PRIVATE).edit()
            .putString(KeyHostApduService.KEY_ROOM, room)
            .putString(KeyHostApduService.KEY_CHECKOUT, checkout)
            .putString(KeyHostApduService.KEY_TOKEN, token)
            .apply()
        return true
    }

    private fun render() {
        val prefs = getSharedPreferences(KeyHostApduService.PREFS, MODE_PRIVATE)
        val room = prefs.getString(KeyHostApduService.KEY_ROOM, "") ?: ""
        val checkout = prefs.getString(KeyHostApduService.KEY_CHECKOUT, "") ?: ""
        findViewById<TextView>(R.id.roomBig).text = if (room.isEmpty()) "No key" else "Room $room"
        findViewById<TextView>(R.id.sub).text = when {
            room.isEmpty() -> "Scan your key QR, or type your room number below."
            checkout.isNotEmpty() -> "Valid until $checkout\n\nUnlock the phone and tap it on the door."
            else -> "Unlock the phone and tap it on the door."
        }
    }
}
