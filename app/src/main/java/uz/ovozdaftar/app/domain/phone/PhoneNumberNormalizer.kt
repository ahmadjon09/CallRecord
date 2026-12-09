package uz.ovozdaftar.app.domain.phone

import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Normalizes display input while retaining digit-only variants for resilient local search. */
@Singleton
class PhoneNumberNormalizer @Inject constructor() {
    private val phoneUtil: PhoneNumberUtil = PhoneNumberUtil.getInstance()

    fun normalize(rawValue: String?, region: String = DEFAULT_REGION): NormalizedPhone {
        val raw = rawValue.orEmpty().trim()
        if (raw.isEmpty()) return NormalizedPhone(raw = raw, e164 = "", searchDigits = "")

        val safeRegion = region.takeIf { it.length == 2 }?.uppercase(Locale.ROOT) ?: DEFAULT_REGION
        val parsed = runCatching { phoneUtil.parse(raw, safeRegion) }.getOrNull()
        val e164 = parsed
            ?.takeIf(phoneUtil::isValidNumber)
            ?.let { phoneUtil.format(it, PhoneNumberUtil.PhoneNumberFormat.E164) }
            .orEmpty()
        val nationalDigits = parsed
            ?.takeIf(phoneUtil::isValidNumber)
            ?.let { phoneUtil.format(it, PhoneNumberUtil.PhoneNumberFormat.NATIONAL) }
            ?.let(::digitsOnly)
            .orEmpty()

        val canonicalNumbers = linkedSetOf(digitsOnly(raw), digitsOnly(e164), nationalDigits)
            .filter(String::isNotBlank)
        val searchVariants = linkedSetOf<String>()
        canonicalNumbers.forEach { number ->
            for (start in number.indices) {
                for (end in (start + MINIMUM_SEARCH_DIGITS)..number.length) {
                    searchVariants += number.substring(start, end)
                }
            }
        }
        return NormalizedPhone(
            raw = raw,
            e164 = e164,
            searchDigits = searchVariants.joinToString(" "),
        )
    }

    fun digitsOnly(value: String): String = buildString(value.length) {
        value.forEach { char ->
            val digit = Character.digit(char, 10)
            if (digit >= 0) append(digit)
        }
    }

    companion object {
        const val DEFAULT_REGION = "UZ"
        private const val MINIMUM_SEARCH_DIGITS = 3
    }
}

data class NormalizedPhone(
    val raw: String,
    val e164: String,
    /** Space-separated phone-number substrings of at least three digits for local FTS search. */
    val searchDigits: String,
)
