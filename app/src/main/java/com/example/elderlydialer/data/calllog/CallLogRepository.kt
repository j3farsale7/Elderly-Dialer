// app/src/main/java/com/example/elderlydialer/data/calllog/CallLogRepository.kt
package com.example.elderlydialer.data.calllog

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import androidx.core.content.ContextCompat
import com.example.elderlydialer.config.AppDefaults
import com.example.elderlydialer.data.contacts.ContactsRepository
import com.example.elderlydialer.data.datastore.SettingsDataStore
import com.example.elderlydialer.data.stats.CallStatsRepository
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.domain.models.MissedCall
import com.example.elderlydialer.util.PhoneNumberNormalizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class TopContacts(
    val recent: List<Contact>,
    val frequent: List<Contact>
)

@Singleton
class CallLogRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val contactsRepository: ContactsRepository,
    private val callStatsRepository: CallStatsRepository
) {
    private data class RawMissedCall(
        val id: Long,
        val number: String,
        val name: String?,
        val photoUri: String?,
        val date: Long
    )

    fun getMissedCalls(): Flow<List<MissedCall>> = callbackFlow {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val fetchAndEmit = {
            launch {
                val missedCalls = withContext(Dispatchers.IO) { fetchMissedCalls() }
                trySend(missedCalls)
            }
        }

        fetchAndEmit()

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                fetchAndEmit()
            }
        }

        context.contentResolver.registerContentObserver(
            CallLog.Calls.CONTENT_URI,
            true,
            observer
        )

        awaitClose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }
        .combine(settingsDataStore.missedCallsClearedBefore) { rawCalls, clearedBefore ->
            rawCalls.filter { it.timestamp > clearedBefore }
        }
        .combine(settingsDataStore.dismissedMissedCalls) { missedCalls, dismissedNumbers ->
            missedCalls.filter { missed ->
                !dismissedNumbers.contains(missed.normalizedNumber)
            }
        }
        .flowOn(Dispatchers.IO)

    fun getTopContacts(): Flow<TopContacts> = callbackFlow {
        launch {
            val allContacts = withContext(Dispatchers.IO) { contactsRepository.getContactsSync() }
            val contactMap = allContacts.associateBy { it.normalizedNumber }

            callStatsRepository.getRecentStats(AppDefaults.RECENT_ROW_COUNT).combine(
                callStatsRepository.getFrequentStats(AppDefaults.TOP_CONTACTS_LIMIT)
            ) { recentStats, frequentStats ->
                var recentContacts = recentStats.map { stat ->
                    val canonical = PhoneNumberNormalizer.canonical(stat.phoneNumber)
                    contactMap[canonical] ?: pseudoContact(stat.phoneNumber)
                }.distinctBy { it.normalizedNumber } // FIX: Prevent duplicate keys

                var frequentContacts = frequentStats.map { stat ->
                    val canonical = PhoneNumberNormalizer.canonical(stat.phoneNumber)
                    contactMap[canonical] ?: pseudoContact(stat.phoneNumber)
                }.distinctBy { it.normalizedNumber } // FIX: Prevent duplicate keys

                if (recentContacts.isEmpty() && frequentContacts.isEmpty()) {
                    val systemTop = withContext(Dispatchers.IO) { fetchTopContactsFromSystem(contactMap) }
                    recentContacts = systemTop.recent
                    frequentContacts = systemTop.frequent
                }

                TopContacts(recentContacts, frequentContacts)
            }.collect {
                trySend(it)
            }
        }

        awaitClose { }
    }.flowOn(Dispatchers.IO)

    private suspend fun fetchTopContactsFromSystem(contactMap: Map<String, Contact>): TopContacts {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return TopContacts(emptyList(), emptyList())

        val recentNumbers = fetchCallLogNumbers(
            types = listOf(CallLog.Calls.INCOMING_TYPE, CallLog.Calls.OUTGOING_TYPE),
            limit = 50
        )
            .distinct()
            .take(AppDefaults.RECENT_ROW_COUNT)

        val recentContacts = recentNumbers.map { number ->
            val canonical = PhoneNumberNormalizer.canonical(number)
            contactMap[canonical] ?: pseudoContact(number)
        }.distinctBy { it.normalizedNumber } // FIX: Prevent duplicate keys

        val frequentNumbers = fetchFrequentNumbers(limit = AppDefaults.TOP_CONTACTS_LIMIT)

        val frequentContacts = frequentNumbers.map { canonical ->
            contactMap[canonical] ?: pseudoContact(canonical)
        }.distinctBy { it.normalizedNumber } // FIX: Prevent duplicate keys

        return TopContacts(
            recent = recentContacts,
            frequent = frequentContacts
        )
    }

    private suspend fun fetchMissedCalls(): List<MissedCall> {
        val maxAgeMillis = System.currentTimeMillis() -
                (AppDefaults.MISSED_CALL_MAX_AGE_HOURS * 3600 * 1000L)

        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.CACHED_PHOTO_URI,
            CallLog.Calls.DATE,
            CallLog.Calls.TYPE
        )

        val selection = "${CallLog.Calls.TYPE} = ? AND ${CallLog.Calls.DATE} > ?"
        val selectionArgs = arrayOf(
            CallLog.Calls.MISSED_TYPE.toString(),
            maxAgeMillis.toString()
        )

        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${CallLog.Calls.DATE} DESC"
        )

        val rawCalls = mutableListOf<RawMissedCall>()

        cursor?.use {
            val idIndex = it.getColumnIndex(CallLog.Calls._ID)
            val numberIndex = it.getColumnIndex(CallLog.Calls.NUMBER)
            val nameIndex = it.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val photoIndex = it.getColumnIndex(CallLog.Calls.CACHED_PHOTO_URI)
            val dateIndex = it.getColumnIndex(CallLog.Calls.DATE)

            while (it.moveToNext()) {
                val id = it.getLong(idIndex)
                val number = it.getString(numberIndex) ?: continue
                val name = it.getString(nameIndex)
                val photoUri = it.getString(photoIndex)
                val date = it.getLong(dateIndex)

                rawCalls.add(
                    RawMissedCall(
                        id = id,
                        number = number,
                        name = name,
                        photoUri = photoUri,
                        date = date
                    )
                )
            }
        }

        val allContacts = contactsRepository.getContactsSync()
        val contactMap = allContacts.associateBy { it.normalizedNumber }

        val groupedByCanonical = rawCalls.groupBy { raw ->
            PhoneNumberNormalizer.canonical(raw.number)
        }

        return groupedByCanonical.entries
            .take(AppDefaults.MISSED_CALL_MAX_CONTACTS)
            .map { entry ->
                val canonical = entry.key
                val calls = entry.value
                val latest = calls.maxByOrNull { it.date } ?: calls.first()
                val contact = contactMap[canonical]

                MissedCall(
                    id = latest.id,
                    name = contact?.name ?: latest.name,
                    phoneNumber = latest.number,
                    photoUri = contact?.photoUri ?: latest.photoUri,
                    count = calls.size,
                    timestamp = latest.date,
                    contactId = contact?.id,
                    normalizedNumber = canonical,
                    isRealContact = contact != null
                )
            }
    }

    private fun fetchCallLogNumbers(types: List<Int>, limit: Int): List<String> {
        val typeFilter = types.joinToString(",") { "$it" }

        val projection = arrayOf(CallLog.Calls.NUMBER)
        val selection = "${CallLog.Calls.TYPE} IN ($typeFilter)"

        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            selection,
            null,
            "${CallLog.Calls.DATE} DESC"
        )

        val numbers = mutableListOf<String>()

        cursor?.use {
            val numberIndex = it.getColumnIndex(CallLog.Calls.NUMBER)

            while (it.moveToNext()) {
                it.getString(numberIndex)?.let { num -> numbers.add(num) }
                if (numbers.size >= limit) break
            }
        }

        return numbers
    }

    private fun fetchFrequentNumbers(limit: Int): List<String> {
        val projection = arrayOf(CallLog.Calls.NUMBER)

        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )

        val numberCounts = mutableMapOf<String, Int>()
        var count = 0

        cursor?.use {
            val numberIndex = it.getColumnIndex(CallLog.Calls.NUMBER)

            while (it.moveToNext() && count < 500) {
                it.getString(numberIndex)?.let { num ->
                    val normalized = PhoneNumberNormalizer.canonical(num)
                    if (normalized.isNotEmpty()) {
                        numberCounts[normalized] = (numberCounts[normalized] ?: 0) + 1
                    }
                }
                count++
            }
        }

        return numberCounts.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }

    private fun pseudoContact(number: String): Contact {
        val canonical = PhoneNumberNormalizer.canonical(number)

        return Contact(
            id = if (canonical.isEmpty()) {
                number.hashCode().toLong()
            } else {
                canonical.hashCode().toLong()
            },
            name = number,
            phoneNumber = number,
            photoUri = null,
            isRealContact = false,
            normalizedNumber = canonical
        )
    }
}