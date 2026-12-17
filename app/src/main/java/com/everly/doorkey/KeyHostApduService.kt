package com.everly.doorkey

import android.content.Context
import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import java.util.UUID

/**
 * Answers the door's NFC "SELECT" with the guest's key.
 *
 * Door sends:  00 A4 04 00 07  F0 00 11 22 33 44 55  00   (SELECT by AID)
 * Phone sends: room|Guest||Room Key|checkOutDate|checkOutTime|keyId|deviceId   90 00
 *
 * The door checks the room and check-out, then asks the server (phone_check.php) whether this phone
 * (deviceId) holds this QR key (keyId): the first phone to tap claims it, any other phone is refused.
 * Not signed yet, so TEST DOORS ONLY.
 */
class KeyHostApduService : HostApduService() {

    companion object {
        private val AID = byteArrayOf(0xF0.toByte(), 0x00, 0x11, 0x22, 0x33, 0x44, 0x55)
        private val SELECT_HEADER = byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00)
        private val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
        private val SW_NOT_FOUND = byteArrayOf(0x6A, 0x82.toByte())

        const val PREFS = "doorkey"
        const val KEY_ROOM = "room"
        const val KEY_CHECKOUT = "checkout"
        const val KEY_TOKEN = "token"
        const val KEY_KEYID = "keyid"
        const val KEY_DEVICE = "device"

        // This phone's ID: made once, kept until the app is uninstalled.
        fun deviceId(ctx: Context): String {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            var id = prefs.getString(KEY_DEVICE, "") ?: ""
            if (id.isEmpty()) {
                id = UUID.randomUUID().toString()
                prefs.edit().putString(KEY_DEVICE, id).apply()
            }
            return id
        }
    }

    override fun processCommandApdu(apdu: ByteArray?, extras: Bundle?): ByteArray {
        if (apdu == null || !isSelectForOurAid(apdu)) return SW_NOT_FOUND

        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val room = prefs.getString(KEY_ROOM, "") ?: ""
        if (room.isEmpty()) return SW_NOT_FOUND   // no key loaded -> door falls back to card

        // Check-out so the door can refuse an expired key. Stored as "DD-MM-YYYY HH:MM".
        val checkout = prefs.getString(KEY_CHECKOUT, "") ?: ""
        val coDate = checkout.substringBefore(" ", "")
        val coTime = checkout.substringAfter(" ", "")
        val keyId = prefs.getString(KEY_KEYID, "") ?: ""

        // room | first | last | keyType | checkOutDate | checkOutTime | keyId | deviceId
        val payload = "$room|Guest||Room Key|$coDate|$coTime|$keyId|${deviceId(this)}"
        return payload.toByteArray(Charsets.US_ASCII) + SW_OK
    }

    private fun isSelectForOurAid(apdu: ByteArray): Boolean {
        if (apdu.size < 5 + AID.size) return false
        for (i in SELECT_HEADER.indices) if (apdu[i] != SELECT_HEADER[i]) return false
        if (apdu[4].toInt() != AID.size) return false
        for (i in AID.indices) if (apdu[5 + i] != AID[i]) return false
        return true
    }

    override fun onDeactivated(reason: Int) { }
}
