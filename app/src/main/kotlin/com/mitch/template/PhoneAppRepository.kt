package com.mitch.template.data.repository

import android.content.ContentProviderOperation
import android.content.ContentValues
import android.content.Context
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mitch.template.data.model.CallAnalyticsSummary
import com.mitch.template.data.model.CallLogEntry
import com.mitch.template.data.model.Contact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
private val FAVORITE_CONTACT_IDS = stringPreferencesKey("favorite_contact_ids")
private val SPEED_DIAL_LAYOUT = stringPreferencesKey("speed_dial_layout")
private val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
private val BLOCKED_NUMBERS = stringPreferencesKey("blocked_numbers")
private val SPAM_NUMBERS = stringPreferencesKey("spam_numbers")
private val AUTO_BLOCK_SPAM = booleanPreferencesKey("auto_block_spam")
private val AUTO_RECORD_CALLS = booleanPreferencesKey("auto_record_calls")
private val RECORDING_FORMAT = stringPreferencesKey("recording_format")
private val RECORDING_NOTIFICATION_SOUND = stringPreferencesKey("recording_notification_sound")

class PhoneAppRepository(private val context: Context) {

    val blockedNumbers: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        val raw = preferences[BLOCKED_NUMBERS] ?: ""
        if (raw.isBlank()) emptySet() else raw.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }

    val spamNumbers: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        val raw = preferences[SPAM_NUMBERS] ?: ""
        if (raw.isBlank()) emptySet() else raw.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }

    val autoBlockSpam: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[AUTO_BLOCK_SPAM] ?: true
    }

    val autoRecordCalls: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[AUTO_RECORD_CALLS] ?: false
    }

    val recordingFormat: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[RECORDING_FORMAT] ?: "aac"
    }

    val recordingNotificationSound: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[RECORDING_NOTIFICATION_SOUND] ?: "beep"
    }

    val speedDialLayout: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SPEED_DIAL_LAYOUT] ?: "grid"
    }

    suspend fun setSpeedDialLayout(layout: String) {
        context.dataStore.edit { settings ->
            settings[SPEED_DIAL_LAYOUT] = layout
        }
    }

    val themePreference: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[THEME_PREFERENCE] ?: "system"
    }

    suspend fun setThemePreference(theme: String) {
        context.dataStore.edit { settings ->
            settings[THEME_PREFERENCE] = theme
        }
    }

    suspend fun setAutoBlockSpam(enabled: Boolean) {
        context.dataStore.edit { settings ->
            settings[AUTO_BLOCK_SPAM] = enabled
        }
    }

    suspend fun setAutoRecordCalls(enabled: Boolean) {
        context.dataStore.edit { settings ->
            settings[AUTO_RECORD_CALLS] = enabled
        }
    }

    suspend fun setRecordingFormat(format: String) {
        context.dataStore.edit { settings ->
            settings[RECORDING_FORMAT] = format
        }
    }

    suspend fun setRecordingNotificationSound(sound: String) {
        context.dataStore.edit { settings ->
            settings[RECORDING_NOTIFICATION_SOUND] = sound
        }
    }

    val favoriteContactIds: Flow<List<Long>> = context.dataStore.data.map { preferences ->
        val idsString = preferences[FAVORITE_CONTACT_IDS] ?: ""
        if (idsString.isNotBlank()) {
            idsString.split(',').map { it.toLong() }
        } else {
            emptyList()
        }
    }

    suspend fun saveFavoriteContacts(contacts: List<Contact>) {
        val idsString = contacts.joinToString(",") { it.id.toString() }
        context.dataStore.edit { settings ->
            settings[FAVORITE_CONTACT_IDS] = idsString
        }
    }

    suspend fun getContacts(): List<Contact> = withContext(Dispatchers.IO) {
        val contactList = mutableListOf<Contact>()
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )

        cursor?.use {
            val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            if (idIndex != -1 && nameIndex != -1 && numberIndex != -1) {
                while (it.moveToNext()) {
                    val id = it.getLong(idIndex)
                    val name = it.getString(nameIndex)
                    val number = it.getString(numberIndex)
                    contactList.add(Contact(id, name, number))
                }
            }
        }
        contactList
    }

    suspend fun getCallLog(): List<CallLogEntry> = withContext(Dispatchers.IO) {
        val logList = mutableListOf<CallLogEntry>()
        val blocked = blockedNumbersAsNormalizedSet()
        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE),
            null, null,
            CallLog.Calls.DATE + " DESC"
        )

        cursor?.use {
            val numberIndex = it.getColumnIndex(CallLog.Calls.NUMBER)
            val typeIndex = it.getColumnIndex(CallLog.Calls.TYPE)
            val dateIndex = it.getColumnIndex(CallLog.Calls.DATE)
            val sdf = SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault())

            if (numberIndex != -1 && typeIndex != -1 && dateIndex != -1) {
                while (it.moveToNext()) {
                    val number = it.getString(numberIndex)
                    if (blocked.contains(normalizeNumber(number))) {
                        continue
                    }
                    val type = it.getInt(typeIndex)
                    val date = it.getLong(dateIndex)
                    logList.add(CallLogEntry(number, type, date, sdf.format(Date(date))))
                }
            }
        }
        logList
    }

    suspend fun blockNumber(number: String) {
        val normalized = normalizeNumber(number)
        if (normalized.isBlank()) return
        context.dataStore.edit { settings ->
            val current = parseBlockedNumbers(settings[BLOCKED_NUMBERS])
            settings[BLOCKED_NUMBERS] = (current + normalized).joinToString(",")
        }
    }

    suspend fun unblockNumber(number: String) {
        val normalized = normalizeNumber(number)
        if (normalized.isBlank()) return
        context.dataStore.edit { settings ->
            val current = parseBlockedNumbers(settings[BLOCKED_NUMBERS])
            settings[BLOCKED_NUMBERS] = (current - normalized).joinToString(",")
        }
    }

    suspend fun isBlockedNumber(number: String): Boolean {
        return blockedNumbersAsNormalizedSet().contains(normalizeNumber(number))
    }

    suspend fun reportSpamNumber(number: String) {
        val normalized = normalizeNumber(number)
        if (normalized.isBlank()) return
        context.dataStore.edit { settings ->
            val current = parseBlockedNumbers(settings[SPAM_NUMBERS])
            settings[SPAM_NUMBERS] = (current + normalized).joinToString(",")
        }
    }

    suspend fun removeSpamReport(number: String) {
        val normalized = normalizeNumber(number)
        if (normalized.isBlank()) return
        context.dataStore.edit { settings ->
            val current = parseBlockedNumbers(settings[SPAM_NUMBERS])
            settings[SPAM_NUMBERS] = (current - normalized).joinToString(",")
        }
    }

    suspend fun isSpamNumber(number: String): Boolean {
        val normalized = normalizeNumber(number)
        return spamNumbers.map { set -> set.contains(normalized) }.firstOrNull() ?: false
    }

    suspend fun getContactById(contactId: Long): Contact? = withContext(Dispatchers.IO) {
        var contact: Contact? = null
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            null
        )
        cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val name = it.getString(nameIndex)
                val number = it.getString(numberIndex)
                contact = Contact(contactId, name, number)
            }
        }
        contact
    }

    suspend fun updateContact(contactId: Long, newName: String, newNumber: String): Boolean = withContext(Dispatchers.IO) {
        val ops = ArrayList<ContentProviderOperation>()

        ops.add(
            ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                .withSelection(
                    "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf(contactId.toString(), ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                )
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, newName)
                .build()
        )

        ops.add(
            ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                .withSelection(
                    "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                    arrayOf(contactId.toString(), ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                )
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, newNumber)
                .build()
        )

        try {
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun deleteContact(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        val rows = context.contentResolver.delete(
            ContactsContract.RawContacts.CONTENT_URI,
            "${ContactsContract.RawContacts.CONTACT_ID} = ?",
            arrayOf(contactId.toString())
        )
        rows > 0
    }

    suspend fun exportContactsToCsv(): File = withContext(Dispatchers.IO) {
        val contacts = getContacts()
        val exportDir = context.getExternalFilesDir("exports") ?: context.filesDir
        if (!exportDir.exists()) exportDir.mkdirs()
        val file = File(exportDir, "contacts_export.csv")
        val content = buildString {
            appendLine("name,number")
            contacts.forEach { contact ->
                val safeName = contact.name.replace(",", " ")
                val safeNumber = contact.phoneNumber.replace(",", " ")
                appendLine("$safeName,$safeNumber")
            }
        }
        file.writeText(content)
        file
    }

    suspend fun importContactsFromCsv(file: File): Int = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0
        var count = 0
        file.readLines()
            .drop(1)
            .forEach { line ->
                val parts = line.split(',')
                if (parts.size >= 2) {
                    val name = parts[0].trim()
                    val number = parts[1].trim()
                    if (name.isNotBlank() && number.isNotBlank()) {
                        if (insertContact(name, number)) count++
                    }
                }
            }
        count
    }

    suspend fun getCallAnalytics(days: Int = 7): CallAnalyticsSummary = withContext(Dispatchers.IO) {
        val since = System.currentTimeMillis() - (days * 24L * 60L * 60L * 1000L)
        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION),
            "${CallLog.Calls.DATE} >= ?",
            arrayOf(since.toString()),
            null
        )

        var total = 0
        var incoming = 0
        var outgoing = 0
        var missed = 0
        var totalDurationSeconds = 0L
        val byNumber = mutableMapOf<String, Int>()

        cursor?.use {
            val numberIndex = it.getColumnIndex(CallLog.Calls.NUMBER)
            val typeIndex = it.getColumnIndex(CallLog.Calls.TYPE)
            val durationIndex = it.getColumnIndex(CallLog.Calls.DURATION)

            while (it.moveToNext()) {
                total++
                val number = it.getString(numberIndex).orEmpty()
                val type = it.getInt(typeIndex)
                val duration = it.getLong(durationIndex)
                totalDurationSeconds += duration

                byNumber[number] = (byNumber[number] ?: 0) + 1

                when (type) {
                    CallLog.Calls.INCOMING_TYPE -> incoming++
                    CallLog.Calls.OUTGOING_TYPE -> outgoing++
                    CallLog.Calls.MISSED_TYPE -> missed++
                }
            }
        }

        CallAnalyticsSummary(
            totalCalls = total,
            incomingCalls = incoming,
            outgoingCalls = outgoing,
            missedCalls = missed,
            totalDurationSeconds = totalDurationSeconds,
            averageDurationSeconds = if (total > 0) totalDurationSeconds / total else 0,
            mostContactedNumber = byNumber.maxByOrNull { it.value }?.key
        )
    }

    private fun parseBlockedNumbers(value: String?): Set<String> {
        if (value.isNullOrBlank()) return emptySet()
        return value.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }

    private suspend fun blockedNumbersAsNormalizedSet(): Set<String> {
        return blockedNumbers.map { set -> set.map { normalizeNumber(it) }.filter { it.isNotBlank() }.toSet() }
            .firstOrNull()
            ?: emptySet()
    }

    private fun insertContact(name: String, number: String): Boolean {
        val rawContactUri = context.contentResolver.insert(ContactsContract.RawContacts.CONTENT_URI, ContentValues())
            ?: return false
        val rawContactId = rawContactUri.lastPathSegment?.toLongOrNull() ?: return false

        val nameValues = ContentValues().apply {
            put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
            put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
            put(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
        }
        context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, nameValues)

        val numberValues = ContentValues().apply {
            put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
            put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
            put(ContactsContract.CommonDataKinds.Phone.NUMBER, number)
            put(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
        }
        context.contentResolver.insert(ContactsContract.Data.CONTENT_URI, numberValues)

        return true
    }

    private fun normalizeNumber(number: String): String {
        return buildString {
            number.forEachIndexed { index, c ->
                if (c.isDigit()) {
                    append(c)
                } else if (c == '+' && index == 0) {
                    append(c)
                }
            }
        }
    }
}