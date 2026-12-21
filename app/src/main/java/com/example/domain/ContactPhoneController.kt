package com.example.domain

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.util.Locale

data class ContactEntry(
    val name: String,
    val phoneNumber: String
)

sealed class CallDispatchResult {
    data class Success(val message: String, val contactName: String?, val number: String) : CallDispatchResult()
    data class NeedsPermission(val message: String, val fallbackDialed: Boolean) : CallDispatchResult()
    data class NotFound(val message: String) : CallDispatchResult()
}

class ContactPhoneController(private val context: Context) {

    fun hasCallPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun normalizeDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                '০' -> sb.append('0')
                '১' -> sb.append('1')
                '২' -> sb.append('2')
                '৩' -> sb.append('3')
                '৪' -> sb.append('4')
                '৫' -> sb.append('5')
                '৬' -> sb.append('6')
                '৭' -> sb.append('7')
                '৮' -> sb.append('8')
                '৯' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun getAllContacts(limit: Int = 150): List<ContactEntry> {
        if (!hasContactsPermission()) return emptyList()
        val contacts = mutableListOf<ContactEntry>()
        val seenNumbers = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && contacts.size < limit) {
                    val name = cursor.getString(nameIdx)?.trim() ?: continue
                    val number = cursor.getString(numIdx)?.trim() ?: continue
                    val normalizedKey = number.replace(Regex("[\\s\\-()]"), "")
                    if (normalizedKey.isNotEmpty() && seenNumbers.add(normalizedKey)) {
                        contacts.add(ContactEntry(name = name, phoneNumber = number))
                    }
                }
            }
        } catch (_: Exception) {
        }
        return contacts
    }

    fun findContactByQuery(query: String): ContactEntry? {
        val cleanedQuery = query.trim().lowercase(Locale.getDefault())
        if (cleanedQuery.isBlank()) return null
        val contacts = getAllContacts(500)
        if (contacts.isEmpty()) return null

        // 1. Exact match
        contacts.firstOrNull { it.name.lowercase(Locale.getDefault()) == cleanedQuery }?.let { return it }
        // 2. Starts with
        contacts.firstOrNull { it.name.lowercase(Locale.getDefault()).startsWith(cleanedQuery) }?.let { return it }
        // 3. Contains
        contacts.firstOrNull { it.name.lowercase(Locale.getDefault()).contains(cleanedQuery) }?.let { return it }
        // 4. Reverse token contains (e.g., query is "ammu jaan", contact is "ammu")
        val tokens = cleanedQuery.split(Regex("\\s+")).filter { it.length >= 2 }
        for (token in tokens) {
            contacts.firstOrNull { it.name.lowercase(Locale.getDefault()).contains(token) }?.let { return it }
        }
        return null
    }

    fun placeCall(targetRaw: String, isBangla: Boolean): CallDispatchResult {
        val normalized = normalizeDigits(targetRaw).trim()
        val digitsOnly = normalized.replace(Regex("[^0-9+]"), "")
        val looksLikeNumber = digitsOnly.count { it.isDigit() } >= 3 &&
            normalized.all { it.isDigit() || it in setOf('+', '-', ' ', '(', ')') }

        val targetNumber: String
        val resolvedName: String?

        if (looksLikeNumber) {
            targetNumber = digitsOnly
            resolvedName = null
        } else {
            if (!hasContactsPermission()) {
                return CallDispatchResult.NeedsPermission(
                    message = if (isBangla) {
                        "কন্টাক্ট খুঁজে কল করার জন্য কন্টাক্ট পারমিশন দরকার, বস! আমি পারমিশন সেটিংস খুলছি।"
                    } else {
                        "I need Contacts permission to look up '$targetRaw', Boss! Please grant Contacts access."
                    },
                    fallbackDialed = false
                )
            }
            val matched = findContactByQuery(targetRaw)
            if (matched == null) {
                return CallDispatchResult.NotFound(
                    message = if (isBangla) {
                        "দুঃখিত বস, আপনার কন্টাক্ট লিস্টে '$targetRaw' নামে কাউকে খুঁজে পাইনি।"
                    } else {
                        "I searched your contacts for '$targetRaw' but couldn't find a matching number, Boss."
                    }
                )
            }
            targetNumber = matched.phoneNumber
            resolvedName = matched.name
        }

        val uri = Uri.parse("tel:${Uri.encode(targetNumber)}")
        return if (hasCallPermission()) {
            try {
                val callIntent = Intent(Intent.ACTION_CALL, uri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(callIntent)
                val label = resolvedName ?: targetNumber
                CallDispatchResult.Success(
                    message = if (isBangla) {
                        "এখনই $label-কে কল করছি, বস! 📞✨"
                    } else {
                        "Calling $label right now, Boss! 📞✨"
                    },
                    contactName = resolvedName,
                    number = targetNumber
                )
            } catch (e: Exception) {
                launchDialerFallback(uri, resolvedName, targetNumber, isBangla)
            }
        } else {
            launchDialerFallback(uri, resolvedName, targetNumber, isBangla)
        }
    }

    private fun launchDialerFallback(
        uri: Uri,
        resolvedName: String?,
        targetNumber: String,
        isBangla: Boolean
    ): CallDispatchResult {
        return try {
            val dialIntent = Intent(Intent.ACTION_DIAL, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(dialIntent)
            val label = resolvedName ?: targetNumber
            CallDispatchResult.NeedsPermission(
                message = if (isBangla) {
                    "$label-এর নম্বর ডায়ালারে তুলে দিয়েছি! সরাসরি কল করতে ফোন পারমিশন অন করে দিন, বস।"
                } else {
                    "Opened the dialer for $label! Grant Phone Call permission so I can dial directly next time, Boss."
                },
                fallbackDialed = true
            )
        } catch (e: Exception) {
            CallDispatchResult.NotFound(
                if (isBangla) "কল ডায়াল করা সম্ভব হয়নি।" else "Unable to initiate phone call."
            )
        }
    }

    fun openContactBook(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}
