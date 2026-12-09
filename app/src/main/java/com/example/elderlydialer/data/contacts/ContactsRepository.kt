// app/src/main/java/com/example/elderlydialer/data/contacts/ContactsRepository.kt
package com.example.elderlydialer.data.contacts

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Photo
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.util.PhoneNumberNormalizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Everything the app knows about the phone's contacts at one moment.
 *
 * [contacts] has one entry per person (their main number).
 * [byNumber] maps *every* number of every person to that person, so a call from someone's
 * second number is still recognised.
 */
data class ContactsSnapshot(
    val contacts: List<Contact>,
    val byNumber: Map<String, Contact>
) {
    fun findByNumber(number: String?): Contact? {
        val canonical = PhoneNumberNormalizer.canonical(number)
        if (canonical.isEmpty()) return null
        return byNumber[canonical]
    }

    companion object {
        val EMPTY = ContactsSnapshot(emptyList(), emptyMap())
    }
}

class ContactNotFoundException : Exception("This contact no longer exists on the phone.")

@Singleton
class ContactsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val contentResolver: ContentResolver = context.contentResolver
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val manualRefresh = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    @Volatile private var loadedOnce = false

    /**
     * Live contacts. Re-queried whenever the system contacts change (our own edits, other apps,
     * Google sync…), so every screen always sees the same, current data.
     *
     * Before this, each screen took a one-time copy, so after saving a number the
     * Recent/Frequent/Missed rows and the dialer kept treating it as unknown, and the next
     * long-press created a duplicate instead of editing.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val snapshot: SharedFlow<ContactsSnapshot> = merge(contactChanges(), manualRefresh)
        .transformLatest {
            // First load is immediate. Later changes often come in bursts (e.g. Google sync fires
            // dozens in a row); transformLatest + this short wait collapses a burst into one re-read,
            // instead of re-reading and redrawing the whole grid for every single event.
            if (loadedOnce) delay(400)
            loadedOnce = true
            if (!hasReadPermission()) {
                emit(ContactsSnapshot.EMPTY)
            } else {
                // On a transient failure keep showing the previous data instead of an empty grid.
                querySnapshotOrNull()?.let { emit(it) }
            }
        }
        .shareIn(scope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    fun getContacts(): Flow<List<Contact>> = snapshot.map { it.contacts }.distinctUntilChanged()

    fun refresh() {
        manualRefresh.tryEmit(Unit)
    }

    /** A fresh, direct read (does not depend on anyone collecting [snapshot]). */
    suspend fun currentSnapshot(): ContactsSnapshot = withContext(Dispatchers.IO) {
        if (!hasReadPermission()) ContactsSnapshot.EMPTY else querySnapshotOrNull() ?: ContactsSnapshot.EMPTY
    }

    suspend fun getContactsSync(): List<Contact> = currentSnapshot().contacts

    suspend fun findContactByNumber(phoneNumber: String): Contact? = withContext(Dispatchers.IO) {
        val canonical = PhoneNumberNormalizer.canonical(phoneNumber)
        if (canonical.isEmpty()) return@withContext null

        val snapshot = currentSnapshot()
        snapshot.findByNumber(phoneNumber)?.let { return@withContext it }

        queryPhoneLookup(phoneNumber)?.let { return@withContext it }
        if (canonical != phoneNumber) {
            queryPhoneLookup(canonical)?.let { return@withContext it }
        }

        snapshot.byNumber.values.firstOrNull { contact ->
            contact.searchKeys.any { key ->
                key.length >= 6 && (
                        key.contains(canonical.removePrefix("+")) ||
                                canonical.contains(key)
                        )
            }
        }
    }

    // ---------------------------------------------------------------------------------------
    // Writes
    // ---------------------------------------------------------------------------------------

    /**
     * Creates a phone-local contact. Name, number and photo go in one atomic batch, so we never
     * end up with half a contact, and the photo is attached to *this* new raw contact (not to
     * some older contact the system may merge it with).
     */
    suspend fun createContact(
        name: String,
        phoneNumber: String,
        photo: ByteArray? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            requireWritePermission()
            val trimmedName = name.trim()
            val trimmedNumber = phoneNumber.trim()
            require(trimmedName.isNotEmpty() && trimmedNumber.isNotEmpty()) {
                "Name and phone number are required"
            }

            val ops = arrayListOf(
                ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                    .withValue(RawContacts.ACCOUNT_TYPE, null)
                    .withValue(RawContacts.ACCOUNT_NAME, null)
                    .build(),
                ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, 0)
                    .withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(StructuredName.DISPLAY_NAME, trimmedName)
                    .build(),
                ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, 0)
                    .withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                    .withValue(Phone.NUMBER, trimmedNumber)
                    .withValue(Phone.TYPE, Phone.TYPE_MOBILE)
                    .withValue(Data.IS_PRIMARY, 1)
                    .withValue(Data.IS_SUPER_PRIMARY, 1)
                    .build()
            )

            if (photo != null) {
                ops += ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, 0)
                    .withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE)
                    .withValue(Photo.PHOTO, photo)
                    .withValue(Data.IS_PRIMARY, 1)
                    .withValue(Data.IS_SUPER_PRIMARY, 1)
                    .build()
            }

            val results = contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            val rawContactId = results.firstOrNull()?.uri?.let { ContentUris.parseId(it) }
                ?: error("The phone did not create the contact")

            refresh()
            getContactIdFromRawContactId(rawContactId) ?: -1L
        }.onFailure { Log.e(TAG, "createContact failed", it) }
    }

    /**
     * Updates [original] in place. Only the fields that actually changed are written.
     * The phone number written is exactly the one that was shown (by data-row id), not
     * "whichever number happens to be first".
     */
    suspend fun updateContact(
        original: Contact,
        name: String,
        phoneNumber: String,
        photo: ByteArray? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireWritePermission()
            val trimmedName = name.trim()
            val trimmedNumber = phoneNumber.trim()
            require(trimmedName.isNotEmpty() && trimmedNumber.isNotEmpty()) {
                "Name and phone number are required"
            }

            // Contact ids can change when Android merges/splits contacts; raw ids are stable.
            val contactId = original.rawContactId
                ?.let { getContactIdFromRawContactId(it) }
                ?: original.id.takeIf { contactExists(it) }
                ?: throw ContactNotFoundException()

            val rawContactId = original.rawContactId
                ?.takeIf { getContactIdFromRawContactId(it) != null }
                ?: getFirstRawContactId(contactId)
                ?: throw ContactNotFoundException()

            val ops = ArrayList<ContentProviderOperation>()

            if (trimmedName != original.name) {
                addNameOps(ops, contactId, rawContactId, trimmedName)
            }

            if (trimmedNumber != original.phoneNumber) {
                addPhoneOps(ops, contactId, rawContactId, original.phoneDataId, trimmedNumber)
            }

            if (photo != null) {
                addPhotoOps(ops, rawContactId, photo)
            }

            if (ops.isNotEmpty()) {
                contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                refresh()
            }
            Unit
        }.onFailure { Log.e(TAG, "updateContact failed", it) }
    }

    suspend fun deleteContact(contact: Contact): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requireWritePermission()
            val contactId = contact.rawContactId
                ?.let { getContactIdFromRawContactId(it) }
                ?: contact.id

            val deleted = contentResolver.delete(
                RawContacts.CONTENT_URI,
                "${RawContacts.CONTACT_ID} = ?",
                arrayOf(contactId.toString())
            )
            if (deleted == 0) throw ContactNotFoundException()
            refresh()
            Unit
        }.onFailure { Log.e(TAG, "deleteContact failed", it) }
    }

    private fun addNameOps(
        ops: MutableList<ContentProviderOperation>,
        contactId: Long,
        rawContactId: Long,
        name: String
    ) {
        val nameRowIds = queryDataIds(
            "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ?",
            arrayOf(contactId.toString(), StructuredName.CONTENT_ITEM_TYPE)
        )

        if (nameRowIds.isEmpty()) {
            ops += ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValue(Data.RAW_CONTACT_ID, rawContactId)
                .withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                .withValue(StructuredName.DISPLAY_NAME, name)
                .build()
            return
        }

        // A merged contact can have several name rows (e.g. phone + Google copy). Update them all,
        // otherwise Android may keep showing the old name from the other copy.
        // Writing only DISPLAY_NAME makes the provider re-split it into given/family name.
        nameRowIds.forEach { rowId ->
            ops += ContentProviderOperation.newUpdate(Data.CONTENT_URI)
                .withSelection("${Data._ID} = ?", arrayOf(rowId.toString()))
                .withValue(StructuredName.DISPLAY_NAME, name)
                .build()
        }
    }

    private fun addPhoneOps(
        ops: MutableList<ContentProviderOperation>,
        contactId: Long,
        rawContactId: Long,
        phoneDataId: Long?,
        number: String
    ) {
        val targetRowId = phoneDataId?.takeIf { dataRowExists(it, Phone.CONTENT_ITEM_TYPE) }
            ?: queryDataIds(
                "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ?",
                arrayOf(contactId.toString(), Phone.CONTENT_ITEM_TYPE)
            ).firstOrNull()

        ops += if (targetRowId != null) {
            ContentProviderOperation.newUpdate(Data.CONTENT_URI)
                .withSelection("${Data._ID} = ?", arrayOf(targetRowId.toString()))
                .withValue(Phone.NUMBER, number) // provider re-computes NORMALIZED_NUMBER itself
                .build()
        } else {
            ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValue(Data.RAW_CONTACT_ID, rawContactId)
                .withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                .withValue(Phone.NUMBER, number)
                .withValue(Phone.TYPE, Phone.TYPE_MOBILE)
                .build()
        }
    }

    /**
     * Puts the photo on the given raw contact. The provider builds both the thumbnail and the
     * large display photo from these bytes. Marked "super primary" so this photo wins over a
     * photo coming from another merged copy of the contact.
     */
    private fun addPhotoOps(
        ops: MutableList<ContentProviderOperation>,
        rawContactId: Long,
        photo: ByteArray
    ) {
        val existingPhotoRow = queryDataIds(
            "${Data.RAW_CONTACT_ID} = ? AND ${Data.MIMETYPE} = ?",
            arrayOf(rawContactId.toString(), Photo.CONTENT_ITEM_TYPE)
        ).firstOrNull()

        ops += if (existingPhotoRow != null) {
            ContentProviderOperation.newUpdate(Data.CONTENT_URI)
                .withSelection("${Data._ID} = ?", arrayOf(existingPhotoRow.toString()))
                .withValue(Photo.PHOTO, photo)
                .withValue(Data.IS_PRIMARY, 1)
                .withValue(Data.IS_SUPER_PRIMARY, 1)
                .build()
        } else {
            ContentProviderOperation.newInsert(Data.CONTENT_URI)
                .withValue(Data.RAW_CONTACT_ID, rawContactId)
                .withValue(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE)
                .withValue(Photo.PHOTO, photo)
                .withValue(Data.IS_PRIMARY, 1)
                .withValue(Data.IS_SUPER_PRIMARY, 1)
                .build()
        }
    }

    // ---------------------------------------------------------------------------------------
    // Reads
    // ---------------------------------------------------------------------------------------

    private fun contactChanges(): Flow<Unit> = callbackFlow {
        trySend(Unit) // initial load
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val registered = try {
            contentResolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, observer)
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot observe contacts yet", e)
            false
        }
        awaitClose {
            if (registered) contentResolver.unregisterContentObserver(observer)
        }
    }

    private fun querySnapshotOrNull(): ContactsSnapshot? = try {
        querySnapshot()
    } catch (e: Exception) {
        Log.e(TAG, "Reading contacts failed", e)
        null
    }

    private fun querySnapshot(): ContactsSnapshot {
        val projection = arrayOf(
            Phone._ID,
            Phone.CONTACT_ID,
            Phone.RAW_CONTACT_ID,
            Phone.DISPLAY_NAME_PRIMARY,
            Phone.NUMBER,
            Phone.PHOTO_URI
        )

        val rows = ArrayList<Contact>()

        contentResolver.query(
            Phone.CONTENT_URI,
            projection,
            null,
            null,
            // Per contact: the number marked as default first, then the oldest one.
            "${Phone.CONTACT_ID} ASC, ${Phone.IS_SUPER_PRIMARY} DESC, ${Phone.IS_PRIMARY} DESC, ${Phone._ID} ASC"
        )?.use { c ->
            val dataIdIdx = c.getColumnIndexOrThrow(Phone._ID)
            val idIdx = c.getColumnIndexOrThrow(Phone.CONTACT_ID)
            val rawIdIdx = c.getColumnIndexOrThrow(Phone.RAW_CONTACT_ID)
            val nameIdx = c.getColumnIndexOrThrow(Phone.DISPLAY_NAME_PRIMARY)
            val numberIdx = c.getColumnIndexOrThrow(Phone.NUMBER)
            val photoIdx = c.getColumnIndexOrThrow(Phone.PHOTO_URI)

            while (c.moveToNext()) {
                val number = c.getString(numberIdx)
                if (number.isNullOrBlank()) continue

                rows += Contact(
                    id = c.getLong(idIdx),
                    name = c.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: number,
                    phoneNumber = number,
                    photoUri = c.getString(photoIdx),
                    isRealContact = true,
                    rawContactId = c.getLong(rawIdIdx),
                    phoneDataId = c.getLong(dataIdIdx)
                )
            }
        }

        val contacts = rows
            .distinctBy { it.id }
            .sortedBy { it.name.lowercase() }

        val byNumber = HashMap<String, Contact>(rows.size)
        rows.forEach { row ->
            if (row.normalizedNumber.isNotEmpty()) byNumber.putIfAbsent(row.normalizedNumber, row)
        }

        return ContactsSnapshot(contacts, byNumber)
    }

    private fun queryPhoneLookup(number: String): Contact? {
        if (number.isBlank() || !hasReadPermission()) return null

        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(number.trim())
            )
            val projection = arrayOf(
                ContactsContract.PhoneLookup._ID,
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.NUMBER,
                ContactsContract.PhoneLookup.PHOTO_URI
            )
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    Contact(
                        id = cursor.getLong(0),
                        name = cursor.getString(1) ?: number,
                        phoneNumber = cursor.getString(2) ?: number,
                        photoUri = cursor.getString(3),
                        isRealContact = true
                    )
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun queryDataIds(selection: String, args: Array<String>): List<Long> {
        val ids = ArrayList<Long>()
        contentResolver.query(
            Data.CONTENT_URI,
            arrayOf(Data._ID),
            selection,
            args,
            "${Data._ID} ASC"
        )?.use { c ->
            while (c.moveToNext()) ids += c.getLong(0)
        }
        return ids
    }

    private fun dataRowExists(dataId: Long, mimeType: String): Boolean =
        queryDataIds(
            "${Data._ID} = ? AND ${Data.MIMETYPE} = ?",
            arrayOf(dataId.toString(), mimeType)
        ).isNotEmpty()

    private fun contactExists(contactId: Long): Boolean = getFirstRawContactId(contactId) != null

    private fun getFirstRawContactId(contactId: Long): Long? =
        contentResolver.query(
            RawContacts.CONTENT_URI,
            arrayOf(RawContacts._ID),
            "${RawContacts.CONTACT_ID} = ? AND ${RawContacts.DELETED} = 0",
            arrayOf(contactId.toString()),
            "${RawContacts._ID} ASC"
        )?.use { if (it.moveToFirst()) it.getLong(0) else null }

    private fun getContactIdFromRawContactId(rawContactId: Long): Long? =
        contentResolver.query(
            RawContacts.CONTENT_URI,
            arrayOf(RawContacts.CONTACT_ID),
            "${RawContacts._ID} = ? AND ${RawContacts.DELETED} = 0",
            arrayOf(rawContactId.toString()),
            null
        )?.use { if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null }

    private fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED

    private fun requireWritePermission() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("Write contacts permission is missing")
        }
    }

    private companion object {
        const val TAG = "ContactsRepository"
    }
}
