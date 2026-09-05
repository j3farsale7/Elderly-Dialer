// app/src/main/java/com/example/elderlydialer/data/contacts/ContactsRepository.kt
package com.example.elderlydialer.data.contacts

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.elderlydialer.domain.models.Contact
import com.example.elderlydialer.util.PhoneNumberNormalizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val contentResolver: ContentResolver = context.contentResolver

    fun getContacts(): Flow<List<Contact>> = flow {
        val contactMap = LinkedHashMap<Long, Contact>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )

        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY + " ASC"
        )

        cursor?.use {
            val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)

            while (it.moveToNext()) {
                val id = it.getLong(idIndex)

                if (!contactMap.containsKey(id)) {
                    val name = it.getString(nameIndex) ?: "Unknown"
                    val number = it.getString(numberIndex) ?: ""
                    val photoUri = it.getString(photoIndex)

                    contactMap[id] = Contact(
                        id = id,
                        name = name,
                        phoneNumber = number,
                        photoUri = photoUri,
                        isRealContact = true
                    )
                }
            }
        }

        emit(contactMap.values.toList())
    }.flowOn(Dispatchers.IO)

    suspend fun getContactsSync(): List<Contact> = withContext(Dispatchers.IO) {
        val contactMap = LinkedHashMap<Long, Contact>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )

        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY + " ASC"
        )

        cursor?.use {
            val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)

            while (it.moveToNext()) {
                val id = it.getLong(idIndex)

                if (!contactMap.containsKey(id)) {
                    val name = it.getString(nameIndex) ?: "Unknown"
                    val number = it.getString(numberIndex) ?: ""
                    val photoUri = it.getString(photoIndex)

                    contactMap[id] = Contact(
                        id = id,
                        name = name,
                        phoneNumber = number,
                        photoUri = photoUri,
                        isRealContact = true
                    )
                }
            }
        }

        contactMap.values.toList()
    }

    suspend fun findContactByNumber(phoneNumber: String): Contact? = withContext(Dispatchers.IO) {
        val canonical = PhoneNumberNormalizer.canonical(phoneNumber)
        if (canonical.isEmpty()) return@withContext null

        queryPhoneLookup(phoneNumber)?.let { return@withContext it }

        if (canonical != phoneNumber) {
            queryPhoneLookup(canonical)?.let { return@withContext it }
        }

        val localContacts = getContactsSync()

        localContacts.firstOrNull { contact ->
            contact.normalizedNumber == canonical
        } ?: localContacts.firstOrNull { contact ->
            contact.searchKeys.any { key ->
                key.isNotEmpty() && (
                        key.contains(canonical.removePrefix("+")) ||
                                canonical.contains(key)
                        )
            }
        }
    }

    suspend fun createContact(name: String, phoneNumber: String): Result<Long> =
        withContext(Dispatchers.IO) {
            try {
                if (!hasWritePermission()) {
                    return@withContext Result.failure(SecurityException("Write contacts permission is missing"))
                }

                val trimmedName = name.trim()
                val trimmedNumber = phoneNumber.trim()

                if (trimmedName.isEmpty() || trimmedNumber.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Name and phone number are required")
                    )
                }

                val operations = ArrayList<ContentProviderOperation>()

                val rawContact = ContentProviderOperation.newInsert(
                    ContactsContract.RawContacts.CONTENT_URI
                )
                    .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                    .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                    .build()

                val nameRow = ContentProviderOperation.newInsert(
                    ContactsContract.Data.CONTENT_URI
                )
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                        trimmedName
                    )
                    .build()

                val phoneRow = ContentProviderOperation.newInsert(
                    ContactsContract.Data.CONTENT_URI
                )
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        trimmedNumber
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    )
                    .build()

                operations.add(rawContact)
                operations.add(nameRow)
                operations.add(phoneRow)

                val results = contentResolver.applyBatch(ContactsContract.AUTHORITY, operations)
                val rawContactUri = results.getOrNull(0)?.uri
                val rawContactId = rawContactUri?.let { ContentUris.parseId(it) }

                val contactId = if (rawContactId != null) {
                    getContactIdFromRawContactId(rawContactId) ?: -1L
                } else {
                    -1L
                }

                Result.success(contactId)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updateContact(
        contactId: Long,
        name: String,
        phoneNumber: String
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (!hasWritePermission()) {
                    return@withContext Result.failure(SecurityException("Write contacts permission is missing"))
                }

                val trimmedName = name.trim()
                val trimmedNumber = phoneNumber.trim()

                if (trimmedName.isEmpty() || trimmedNumber.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Name and phone number are required")
                    )
                }

                updateName(contactId, trimmedName)
                updatePhoneNumber(contactId, trimmedNumber)

                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun deleteContact(contactId: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (!hasWritePermission()) {
                    return@withContext Result.failure(SecurityException("Write contacts permission is missing"))
                }

                contentResolver.delete(
                    ContactsContract.RawContacts.CONTENT_URI,
                    "${ContactsContract.RawContacts.CONTACT_ID} = ?",
                    arrayOf(contactId.toString())
                )

                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun updateContactPhoto(contactId: Long, photoUriString: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (!hasWritePermission()) {
                    return@withContext Result.failure(SecurityException("Missing permission"))
                }

                val uri = Uri.parse(photoUriString)
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: return@withContext Result.failure(Exception("Cannot open image"))

                val photoBytes = inputStream.use { it.readBytes() }

                val rawContactId = getFirstRawContactId(contactId)
                    ?: return@withContext Result.failure(Exception("Raw contact not found"))

                val photoDataId = getPhotoDataId(contactId)

                val values = ContentValues().apply {
                    put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                    put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE)
                    put(ContactsContract.CommonDataKinds.Photo.PHOTO, photoBytes)
                }

                if (photoDataId != null) {
                    contentResolver.update(
                        ContactsContract.Data.CONTENT_URI,
                        values,
                        "${ContactsContract.Data._ID} = ?",
                        arrayOf(photoDataId.toString())
                    )
                } else {
                    contentResolver.insert(ContactsContract.Data.CONTENT_URI, values)
                }

                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun queryPhoneLookup(number: String): Contact? {
        if (number.isBlank()) return null

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) return null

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

            contentResolver.query(
                uri,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    val name = cursor.getString(1) ?: "Unknown"
                    val phoneNumber = cursor.getString(2) ?: number
                    val photoUri = cursor.getString(3)

                    Contact(
                        id = id,
                        name = name,
                        phoneNumber = phoneNumber,
                        photoUri = photoUri,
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

    private fun updateName(contactId: Long, name: String) {
        val values = ContentValues().apply {
            put(
                ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                name
            )
        }

        val updated = contentResolver.update(
            ContactsContract.Data.CONTENT_URI,
            values,
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(
                contactId.toString(),
                ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
            )
        )

        if (updated == 0) {
            val rawContactId = getFirstRawContactId(contactId) ?: return

            val insertValues = ContentValues().apply {
                put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                put(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                )
                put(
                    ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                    name
                )
            }

            contentResolver.insert(
                ContactsContract.Data.CONTENT_URI,
                insertValues
            )
        }
    }

    private fun updatePhoneNumber(contactId: Long, phoneNumber: String) {
        val phoneDataId = getFirstPhoneDataId(contactId)

        if (phoneDataId != null) {
            val values = ContentValues().apply {
                put(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    phoneNumber
                )
                put(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                )
            }

            contentResolver.update(
                ContactsContract.Data.CONTENT_URI,
                values,
                "${ContactsContract.Data._ID} = ?",
                arrayOf(phoneDataId.toString())
            )
        } else {
            val rawContactId = getFirstRawContactId(contactId) ?: return

            val insertValues = ContentValues().apply {
                put(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                put(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                )
                put(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    phoneNumber
                )
                put(
                    ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                )
            }

            contentResolver.insert(
                ContactsContract.Data.CONTENT_URI,
                insertValues
            )
        }
    }

    private fun getFirstRawContactId(contactId: Long): Long? {
        val cursor = contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(ContactsContract.RawContacts._ID),
            "${ContactsContract.RawContacts.CONTACT_ID} = ?",
            arrayOf(contactId.toString()),
            "${ContactsContract.RawContacts._ID} ASC"
        )

        return cursor?.use {
            if (it.moveToFirst()) {
                it.getLong(0)
            } else {
                null
            }
        }
    }

    private fun getFirstPhoneDataId(contactId: Long): Long? {
        val cursor = contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data._ID),
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(
                contactId.toString(),
                ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
            ),
            "${ContactsContract.Data._ID} ASC"
        )

        return cursor?.use {
            if (it.moveToFirst()) {
                it.getLong(0)
            } else {
                null
            }
        }
    }

    private fun getContactIdFromRawContactId(rawContactId: Long): Long? {
        val cursor = contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(ContactsContract.RawContacts.CONTACT_ID),
            "${ContactsContract.RawContacts._ID} = ?",
            arrayOf(rawContactId.toString()),
            null
        )

        return cursor?.use {
            if (it.moveToFirst()) it.getLong(0) else null
        }
    }

    private fun getPhotoDataId(contactId: Long): Long? {
        val cursor = contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data._ID),
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(
                contactId.toString(),
                ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE
            ),
            null
        )

        return cursor?.use {
            if (it.moveToFirst()) it.getLong(0) else null
        }
    }

    private fun hasWritePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }
}