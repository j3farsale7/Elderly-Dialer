// app/src/main/java/com/example/elderlydialer/util/PhoneNumberNormalizer.kt
package com.example.elderlydialer.util

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.Phonenumber
import kotlin.math.abs

object PhoneNumberNormalizer {
    const val DEFAULT_REGION = "SY"

    private val phoneUtil: PhoneNumberUtil by lazy {
        PhoneNumberUtil.getInstance()
    }

    fun canonical(
        rawNumber: String?,
        defaultRegion: String = DEFAULT_REGION
    ): String {
        val cleaned = clean(rawNumber)
        if (cleaned.isEmpty()) return ""

        val adjusted = adjustForParsing(cleaned)
        val parsed = parse(adjusted, defaultRegion)

        if (parsed != null && phoneUtil.isValidNumber(parsed)) {
            return phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
        }

        return fallbackCanonical(adjusted)
    }

    fun display(
        rawNumber: String?,
        defaultRegion: String = DEFAULT_REGION
    ): String {
        if (rawNumber.isNullOrBlank()) return ""

        val cleaned = clean(rawNumber)
        if (cleaned.isEmpty()) return rawNumber.trim()

        val adjusted = adjustForParsing(cleaned)
        val parsed = parse(adjusted, defaultRegion)

        return if (parsed != null && phoneUtil.isValidNumber(parsed)) {
            phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
        } else {
            rawNumber.trim()
        }
    }

    fun searchKeys(
        rawNumber: String?,
        defaultRegion: String = DEFAULT_REGION
    ): Set<String> {
        val cleaned = clean(rawNumber)
        if (cleaned.isEmpty()) return emptySet()

        val keys = mutableSetOf<String>()

        val digitOnly = cleaned.filter { it.isDigit() || it == '*' || it == '#' }
        if (digitOnly.isNotEmpty()) {
            keys.add(digitOnly)
        }

        val canonicalValue = canonical(rawNumber, defaultRegion)
        if (canonicalValue.isNotEmpty()) {
            keys.add(canonicalValue)
            keys.add(canonicalValue.removePrefix("+"))
        }

        val adjusted = adjustForParsing(cleaned)
        val parsed = parse(adjusted, defaultRegion)

        if (parsed != null && phoneUtil.isValidNumber(parsed)) {
            val e164 = phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
            val national = phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)

            keys.add(e164.removePrefix("+"))
            keys.add(national.filter { it.isDigit() })

            val nationalSignificant = phoneUtil.getNationalSignificantNumber(parsed)
            if (!nationalSignificant.isNullOrEmpty()) {
                keys.add(nationalSignificant)

                val regionCode = phoneUtil.getRegionCodeForNumber(parsed)
                if (regionCode == "SY") {
                    keys.add("0$nationalSignificant")
                }
            }
        }

        return keys.filter { it.isNotEmpty() }.toSet()
    }

    fun areEquivalent(first: String?, second: String?): Boolean {
        val firstCanonical = canonical(first)
        val secondCanonical = canonical(second)
        return firstCanonical.isNotEmpty() && firstCanonical == secondCanonical
    }

    fun stableId(
        rawNumber: String?,
        defaultRegion: String = DEFAULT_REGION
    ): Int {
        val canonicalValue = canonical(rawNumber, defaultRegion)
        if (canonicalValue.isEmpty()) return 0

        val hash = canonicalValue.hashCode()
        val result = if (hash == Int.MIN_VALUE) Int.MAX_VALUE else abs(hash)
        return if (result == 0) 1 else result
    }

    private fun clean(rawNumber: String?): String {
        if (rawNumber.isNullOrBlank()) return ""

        val trimmed = rawNumber.trim()
        val hasPlus = trimmed.startsWith("+")

        val digits = buildString {
            for (ch in trimmed) {
                if (ch.isDigit() || ch == '*' || ch == '#') {
                    append(ch)
                }
            }
        }

        return if (hasPlus && digits.isNotEmpty()) "+$digits" else digits
    }

    private fun adjustForParsing(cleaned: String): String {
        if (cleaned.isEmpty()) return cleaned

        // Syria-specific: +963 0X should be treated as +963 X.
        if (cleaned.startsWith("+9630")) {
            return "+963" + cleaned.removePrefix("+9630")
        }

        if (cleaned.startsWith("009630")) {
            return "+963" + cleaned.removePrefix("009630")
        }

        if (!cleaned.startsWith("+") && cleaned.startsWith("9630")) {
            return "+963" + cleaned.removePrefix("9630")
        }

        // If the user entered 963 without +, treat it as country code when plausible.
        if (!cleaned.startsWith("+") && cleaned.startsWith("963") && cleaned.length >= 11) {
            return "+$cleaned"
        }

        // Generic international prefix.
        if (cleaned.startsWith("00") && cleaned.length > 3) {
            return "+" + cleaned.removePrefix("00")
        }

        return cleaned
    }

    private fun parse(
        number: String,
        defaultRegion: String
    ): Phonenumber.PhoneNumber? {
        return try {
            phoneUtil.parse(number, defaultRegion)
        } catch (_: NumberParseException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun fallbackCanonical(cleaned: String): String {
        val digits = cleaned.filter { it.isDigit() || it == '*' || it == '#' }
        return if (cleaned.startsWith("+") && digits.isNotEmpty()) "+$digits" else digits
    }
}