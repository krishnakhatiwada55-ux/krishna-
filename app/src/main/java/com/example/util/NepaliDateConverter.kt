package com.example.util

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

data class BsDate(
    val year: Int,
    val month: Int, // 1..12 (1 = Baisakh, 12 = Chaitra)
    val day: Int,   // 1..32
) : Comparable<BsDate> {
    override fun compareTo(other: BsDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toIsoKey(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
}

data class AdDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
) : Comparable<AdDate> {
    override fun compareTo(other: AdDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toIsoKey(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toEpochMillis(): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
        return cal.timeInMillis
    }

    companion object {
        fun fromEpochMillis(millis: Long): AdDate {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            return AdDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

object NepaliDateConverter {
    const val MIN_BS_YEAR = 2070
    const val MAX_BS_YEAR = 2090

    // Anchor: BS 2070-01-01 == AD 2013-04-14 (Sunday)
    private val ANCHOR_AD = AdDate(2013, 4, 14)
    private val ANCHOR_JDN = toJdn(ANCHOR_AD.year, ANCHOR_AD.month, ANCHOR_AD.day)

    // Standard Bikram Sambat month lengths (Baisakh..Chaitra) verified against Gregorian leap anchors
    private val BS_MONTH_DAYS: Map<Int, IntArray> = mapOf(
        2070 to intArrayOf(31, 31, 31, 32, 31, 31, 29, 30, 30, 29, 30, 30), // 365 -> 2014-04-14
        2071 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 365 -> 2015-04-14
        2072 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30), // 365 -> 2016-04-13
        2073 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31), // 366 -> 2017-04-14
        2074 to intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30), // 365 -> 2018-04-14
        2075 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 365 -> 2019-04-14
        2076 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30), // 365 -> 2020-04-13
        2077 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31), // 366 -> 2021-04-14
        2078 to intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30), // 365 -> 2022-04-14
        2079 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 365 -> 2023-04-14
        2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30), // 365 -> 2024-04-13
        2081 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31), // 366 -> 2025-04-14
        2082 to intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 30, 30), // 365 -> 2026-04-14
        2083 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30), // 365 -> 2027-04-14
        2084 to intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 30, 31), // 366 -> 2028-04-14
        2085 to intArrayOf(31, 32, 31, 32, 30, 31, 30, 30, 29, 30, 29, 30), // 365 -> 2029-04-14
        2086 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30), // 365 -> 2030-04-14
        2087 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 30, 29, 30, 29, 30), // 365 -> 2031-04-14
        2088 to intArrayOf(30, 31, 32, 32, 30, 31, 30, 30, 29, 30, 30, 30), // 365 -> 2032-04-13
        2089 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 30), // 365 -> 2033-04-13
        2090 to intArrayOf(30, 32, 31, 32, 31, 30, 30, 30, 29, 30, 30, 31), // 366 -> 2034-04-14
    )

    val MONTHS_EN = listOf(
        "Baisakh", "Jestha", "Ashadh", "Shrawan", "Bhadra", "Ashwin",
        "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra"
    )

    val MONTHS_NE = listOf(
        "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
        "कार्तिक", "मंसिर", "पुस", "माघ", "फागुन", "चैत"
    )

    val WEEKDAYS_SHORT_EN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val WEEKDAYS_SHORT_NE = listOf("आइत", "सोम", "मंगल", "बुध", "बिहि", "शुक्र", "शनि")
    val WEEKDAYS_FULL_NE = listOf("आइतबार", "सोमबार", "मंगलबार", "बुधबार", "बिहिबार", "शुक्रबार", "शनिबार")
    val WEEKDAYS_FULL_EN = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    private val AD_MONTHS_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val DEVANAGARI_DIGITS = charArrayOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')

    fun daysInMonth(bsYear: Int, bsMonth: Int): Int {
        val arr = BS_MONTH_DAYS[bsYear] ?: return 30
        return arr.getOrElse(bsMonth - 1) { 30 }
    }

    fun isSupportedBsYear(year: Int): Boolean = year in MIN_BS_YEAR..MAX_BS_YEAR

    fun adToBs(ad: AdDate): BsDate {
        val targetJdn = toJdn(ad.year, ad.month, ad.day)
        var diff = targetJdn - ANCHOR_JDN
        if (diff < 0) return BsDate(MIN_BS_YEAR, 1, 1)

        var bsYear = MIN_BS_YEAR
        while (bsYear <= MAX_BS_YEAR) {
            val yearDays = BS_MONTH_DAYS[bsYear] ?: break
            val totalYearDays = yearDays.sum()
            if (diff < totalYearDays) {
                for (m in 0 until 12) {
                    if (diff < yearDays[m]) {
                        return BsDate(bsYear, m + 1, diff + 1)
                    }
                    diff -= yearDays[m]
                }
            }
            diff -= totalYearDays
            bsYear++
        }
        return BsDate(MAX_BS_YEAR, 12, daysInMonth(MAX_BS_YEAR, 12))
    }

    fun bsToAd(bs: BsDate): AdDate {
        val clampedYear = bs.year.coerceIn(MIN_BS_YEAR, MAX_BS_YEAR)
        val clampedMonth = bs.month.coerceIn(1, 12)
        val maxDay = daysInMonth(clampedYear, clampedMonth)
        val clampedDay = bs.day.coerceIn(1, maxDay)

        var totalDays = 0
        for (y in MIN_BS_YEAR until clampedYear) {
            totalDays += BS_MONTH_DAYS[y]?.sum() ?: 365
        }
        val currentYearArr = BS_MONTH_DAYS[clampedYear]!!
        for (m in 0 until (clampedMonth - 1)) {
            totalDays += currentYearArr[m]
        }
        totalDays += (clampedDay - 1)
        return fromJdn(ANCHOR_JDN + totalDays)
    }

    /** Returns 0 = Sunday .. 6 = Saturday */
    fun dayOfWeek(ad: AdDate): Int {
        val jdn = toJdn(ad.year, ad.month, ad.day)
        // JDN % 7: 0=Mon, 1=Tue, ..., 5=Sat, 6=Sun
        return ((jdn + 1) % 7 + 7) % 7
    }

    fun dayOfWeek(bs: BsDate): Int = dayOfWeek(bsToAd(bs))

    fun todayAd(): AdDate = AdDate.fromEpochMillis(System.currentTimeMillis())

    fun todayBs(): BsDate = adToBs(todayAd())

    fun addDaysToBs(bs: BsDate, days: Int): BsDate {
        val ad = bsToAd(bs)
        val nextAd = fromJdn(toJdn(ad.year, ad.month, ad.day) + days)
        return adToBs(nextAd)
    }

    fun addDaysToAd(ad: AdDate, days: Int): AdDate {
        return fromJdn(toJdn(ad.year, ad.month, ad.day) + days)
    }

    fun parseIsoBs(iso: String): BsDate? {
        val parts = iso.trim().replace('/', '-').split('-')
        if (parts.size != 3) return null
        val y = toEnglishDigits(parts[0]).toIntOrNull() ?: return null
        val m = toEnglishDigits(parts[1]).toIntOrNull() ?: return null
        val d = toEnglishDigits(parts[2]).toIntOrNull() ?: return null
        if (!isSupportedBsYear(y) || m !in 1..12 || d !in 1..daysInMonth(y, m)) return null
        return BsDate(y, m, d)
    }

    fun parseIsoAd(iso: String): AdDate? {
        val parts = iso.trim().replace('/', '-').split('-')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 2013..2035 || m !in 1..12 || d !in 1..31) return null
        return AdDate(y, m, d)
    }

    fun formatBsNumeric(bs: BsDate, nepaliDigits: Boolean = false): String {
        val raw = String.format(Locale.US, "%04d/%02d/%02d", bs.year, bs.month, bs.day)
        return if (nepaliDigits) toDevanagariDigits(raw) else raw
    }

    fun formatBsPrettyNe(bs: BsDate): String {
        val monthName = MONTHS_NE.getOrElse(bs.month - 1) { "" }
        return "${toDevanagariDigits(bs.year.toString())} $monthName ${toDevanagariDigits(bs.day.toString())}"
    }

    fun formatBsPrettyEn(bs: BsDate): String {
        val monthName = MONTHS_EN.getOrElse(bs.month - 1) { "" }
        return "$monthName ${bs.day}, ${bs.year}"
    }

    fun formatAdPretty(ad: AdDate): String {
        val monthName = AD_MONTHS_SHORT.getOrElse(ad.month - 1) { "" }
        return "$monthName ${ad.day}, ${ad.year}"
    }

    fun formatAdNumeric(ad: AdDate): String =
        String.format(Locale.US, "%04d-%02d-%02d", ad.year, ad.month, ad.day)

    fun toDevanagariDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(DEVANAGARI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = DEVANAGARI_DIGITS.indexOf(ch)
            if (idx >= 0) sb.append(('0' + idx)) else sb.append(ch)
        }
        return sb.toString()
    }

    /** Formats amount using South Asian / Nepali grouping (e.g. 1,25,000.00) */
    fun formatAmount(amount: Double, nepaliDigits: Boolean = false, showDecimals: Boolean = true): String {
        val isNeg = amount < 0
        val absVal = abs(amount)
        val rounded = String.format(Locale.US, "%.2f", absVal)
        val parts = rounded.split('.')
        val intPart = parts[0]
        val decPart = parts.getOrElse(1) { "00" }

        val grouped = if (intPart.length <= 3) {
            intPart
        } else {
            val last3 = intPart.takeLast(3)
            var rest = intPart.dropLast(3)
            val chunks = mutableListOf<String>()
            while (rest.length > 2) {
                chunks.add(0, rest.takeLast(2))
                rest = rest.dropLast(2)
            }
            if (rest.isNotEmpty()) chunks.add(0, rest)
            chunks.joinToString(",") + "," + last3
        }

        val withDecimals = if (showDecimals) "$grouped.$decPart" else grouped
        val signed = if (isNeg) "-$withDecimals" else withDecimals
        return if (nepaliDigits) toDevanagariDigits(signed) else signed
    }

    fun formatNpr(
        amount: Double,
        currencySymbol: String = "Rs.",
        nepaliDigits: Boolean = false,
        showDecimals: Boolean = true
    ): String {
        val symbol = if (nepaliDigits && (currencySymbol == "Rs." || currencySymbol == "NPR")) "रु." else currencySymbol
        return "$symbol ${formatAmount(amount, nepaliDigits, showDecimals)}"
    }

    fun formatQty(qty: Double, nepaliDigits: Boolean = false): String {
        val str = if (qty % 1.0 == 0.0) {
            qty.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
        }
        return if (nepaliDigits) toDevanagariDigits(str) else str
    }

    // Proleptic Gregorian <-> Julian Day Number (pure integer math, timezone-free, API 24 safe)
    fun toJdn(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun fromJdn(jdn: Int): AdDate {
        val a = jdn + 32044
        val b = (4 * a + 3) / 146097
        val c = a - (146097 * b) / 4
        val d = (4 * c + 3) / 1461
        val e = c - (1461 * d) / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + d - 4800 + m / 10
        return AdDate(year, month, day)
    }

    // --- Amount in words (English & Nepali South Asian numbering) ---

    private val EN_ONES = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )
    private val EN_TENS = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    private fun twoDigitEn(n: Int): String = when {
        n < 20 -> EN_ONES[n]
        else -> {
            val t = EN_TENS[n / 10]
            val o = EN_ONES[n % 10]
            if (o.isEmpty()) t else "$t $o"
        }
    }

    fun amountInWordsEnglish(amount: Double): String {
        val rounded = Math.round(abs(amount) * 100.0)
        val rupees = rounded / 100
        val paisa = (rounded % 100).toInt()
        if (rupees == 0L && paisa == 0) return "Zero Rupees Only"

        val words = convertNumberEn(rupees)
        val base = if (words.isNotEmpty()) "$words Rupees" else ""
        return when {
            base.isNotEmpty() && paisa > 0 -> "$base and ${twoDigitEn(paisa)} Paisa Only"
            base.isNotEmpty() -> "$base Only"
            else -> "${twoDigitEn(paisa)} Paisa Only"
        }
    }

    private fun convertNumberEn(num: Long): String {
        if (num == 0L) return ""
        val sb = mutableListOf<String>()
        var n = num
        val arab = n / 1_000_000_000L
        if (arab > 0) {
            sb.add("${convertNumberEn(arab)} Arab")
            n %= 1_000_000_000L
        }
        val crore = n / 10_000_000L
        if (crore > 0) {
            sb.add("${twoDigitEn(crore.toInt())} Crore")
            n %= 10_000_000L
        }
        val lakh = n / 100_000L
        if (lakh > 0) {
            sb.add("${twoDigitEn(lakh.toInt())} Lakh")
            n %= 100_000L
        }
        val thousand = n / 1_000L
        if (thousand > 0) {
            sb.add("${twoDigitEn(thousand.toInt())} Thousand")
            n %= 1_000L
        }
        val hundred = n / 100L
        if (hundred > 0) {
            sb.add("${EN_ONES[hundred.toInt()]} Hundred")
            n %= 100L
        }
        if (n > 0) {
            sb.add(twoDigitEn(n.toInt()))
        }
        return sb.joinToString(" ")
    }

    private val NE_NUMBERS = arrayOf(
        "", "एक", "दुई", "तीन", "चार", "पाँच", "छ", "सात", "आठ", "नौ", "दस",
        "एघार", "बाह्र", "तेह्र", "चौध", "पन्ध्र", "सोह्र", "सत्र", "अठार", "उन्नाइस", "बीस",
        "एक्काइस", "बाइस", "तेइस", "चौबीस", "पच्चीस", "छब्बीस", "सत्ताइस", "अठ्ठाइस", "उनन्तीस", "तीस",
        "एकतीस", "बत्तीस", "तेत्तीस", "चौंतीस", "पैंतीस", "छत्तीस", "सैंतीस", "अठतीस", "उनन्चालीस", "चालीस",
        "एकचालीस", "बयालीस", "त्रिचालीस", "चवालीस", "पैंतालीस", "छयालीस", "सतचालीस", "अठचालीस", "उनन्चास", "पचास",
        "एकाउन्न", "बाउन्न", "त्रिपन्न", "चौवन्न", "पचपन्न", "छपन्न", "सन्ताउन्न", "अन्ठाउन्न", "उनन्साठी", "साठी",
        "एकसट्ठी", "बयसट्ठी", "त्रिसट्ठी", "चौंसट्ठी", "पैंसट्ठी", "छयसट्ठी", "सतसट्ठी", "अठसट्ठी", "उनन्सत्तरी", "सत्तरी",
        "एकहत्तर", "बहत्तर", "त्रिहत्तर", "चौहत्तर", "पचहत्तर", "छयहत्तर", "सतहत्तर", "अठहत्तर", "उनासी", "असी",
        "एकासी", "बयासी", "त्रियासी", "चौरासी", "पचासी", "छयासी", "सतासी", "अठासी", "उनान्नब्बे", "नब्बे",
        "एकानब्बे", "बयानब्बे", "त्रियानब्बे", "चौरानब्बे", "पन्चानब्बे", "छयानब्बे", "सन्तानब्बे", "अन्ठानब्बे", "उनान्सय"
    )

    fun amountInWordsNepali(amount: Double): String {
        val rounded = Math.round(abs(amount) * 100.0)
        val rupees = rounded / 100
        val paisa = (rounded % 100).toInt()
        if (rupees == 0L && paisa == 0) return "शून्य रुपैयाँ मात्र"

        val words = convertNumberNe(rupees)
        val base = if (words.isNotEmpty()) "$words रुपैयाँ" else ""
        return when {
            base.isNotEmpty() && paisa > 0 -> "$base र ${NE_NUMBERS.getOrElse(paisa) { paisa.toString() }} पैसा मात्र"
            base.isNotEmpty() -> "$base मात्र"
            else -> "${NE_NUMBERS.getOrElse(paisa) { paisa.toString() }} पैसा मात्र"
        }
    }

    private fun convertNumberNe(num: Long): String {
        if (num == 0L) return ""
        val sb = mutableListOf<String>()
        var n = num
        val arab = n / 1_000_000_000L
        if (arab > 0) {
            sb.add("${convertNumberNe(arab)} अर्ब")
            n %= 1_000_000_000L
        }
        val crore = n / 10_000_000L
        if (crore > 0) {
            sb.add("${NE_NUMBERS.getOrElse(crore.toInt()) { floor(crore.toDouble()).toInt().toString() }} करोड")
            n %= 10_000_000L
        }
        val lakh = n / 100_000L
        if (lakh > 0) {
            sb.add("${NE_NUMBERS.getOrElse(lakh.toInt()) { lakh.toString() }} लाख")
            n %= 100_000L
        }
        val thousand = n / 1_000L
        if (thousand > 0) {
            sb.add("${NE_NUMBERS.getOrElse(thousand.toInt()) { thousand.toString() }} हजार")
            n %= 1_000L
        }
        val hundred = n / 100L
        if (hundred > 0) {
            sb.add("${NE_NUMBERS.getOrElse(hundred.toInt()) { hundred.toString() }} सय")
            n %= 100L
        }
        if (n > 0) {
            sb.add(NE_NUMBERS.getOrElse(n.toInt()) { n.toString() })
        }
        return sb.joinToString(" ")
    }
}
