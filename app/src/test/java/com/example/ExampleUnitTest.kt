package com.example

import com.example.util.AdDate
import com.example.util.BsDate
import com.example.util.DiscountType
import com.example.util.NepaliDateConverter
import com.example.util.QuotationCalculator
import com.example.util.VatMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun bsToAd_knownAnchors_matchExactDates() {
        assertEquals(AdDate(2023, 4, 14), NepaliDateConverter.bsToAd(BsDate(2080, 1, 1)))
        assertEquals(AdDate(2024, 4, 13), NepaliDateConverter.bsToAd(BsDate(2081, 1, 1)))
        assertEquals(AdDate(2025, 4, 14), NepaliDateConverter.bsToAd(BsDate(2082, 1, 1)))
        assertEquals(AdDate(2026, 4, 14), NepaliDateConverter.bsToAd(BsDate(2083, 1, 1)))
        assertEquals(AdDate(2026, 12, 16), NepaliDateConverter.bsToAd(BsDate(2083, 9, 1)))
        assertEquals(AdDate(2026, 12, 27), NepaliDateConverter.bsToAd(BsDate(2083, 9, 12)))
        assertEquals(AdDate(2027, 4, 14), NepaliDateConverter.bsToAd(BsDate(2084, 1, 1)))
        assertEquals(AdDate(2028, 4, 14), NepaliDateConverter.bsToAd(BsDate(2085, 1, 1)))
        assertEquals(AdDate(2029, 4, 14), NepaliDateConverter.bsToAd(BsDate(2086, 1, 1)))
    }

    @Test
    fun adToBs_roundTrip_matches() {
        val samples = listOf(
            AdDate(2013, 4, 14),
            AdDate(2020, 2, 29),
            AdDate(2024, 4, 13),
            AdDate(2026, 12, 27),
            AdDate(2027, 1, 14),
            AdDate(2030, 8, 15),
        )
        samples.forEach { ad ->
            val bs = NepaliDateConverter.adToBs(ad)
            assertEquals("Round-trip failed for $ad -> $bs", ad, NepaliDateConverter.bsToAd(bs))
        }
        assertEquals(BsDate(2083, 9, 12), NepaliDateConverter.adToBs(AdDate(2026, 12, 27)))
        assertEquals(0, NepaliDateConverter.dayOfWeek(AdDate(2026, 12, 27))) // Sunday
    }

    @Test
    fun formatting_southAsianAndDevanagari() {
        assertEquals("1,25,000.00", NepaliDateConverter.formatAmount(125000.0))
        assertEquals("१,२५,०००.००", NepaliDateConverter.formatAmount(125000.0, nepaliDigits = true))
        assertEquals("२०८३/०९/१२", NepaliDateConverter.formatBsNumeric(BsDate(2083, 9, 12), nepaliDigits = true))
        assertEquals("One Lakh Twenty Five Thousand Rupees Only", NepaliDateConverter.amountInWordsEnglish(125000.0))
        assertEquals("एक लाख पच्चीस हजार रुपैयाँ मात्र", NepaliDateConverter.amountInWordsNepali(125000.0))
    }

    @Test
    fun calculator_exclusiveAndInclusiveVat() {
        val exc = QuotationCalculator.calculate(
            lineAmounts = listOf(10000.0, 5000.0),
            discountType = DiscountType.PERCENT,
            discountValue = 10.0,
            vatMode = VatMode.EXCLUSIVE,
            vatPercent = 13.0,
            extraCharge = 500.0,
        )
        assertEquals(15000.0, exc.subtotal, 0.01)
        assertEquals(1500.0, exc.discountAmount, 0.01)
        assertEquals(13500.0, exc.taxableAmount, 0.01)
        assertEquals(1755.0, exc.vatAmount, 0.01)
        assertEquals(15755.0, exc.grandTotal, 0.01)

        val inc = QuotationCalculator.calculate(
            lineAmounts = listOf(1130.0),
            discountType = DiscountType.NONE,
            discountValue = 0.0,
            vatMode = VatMode.INCLUSIVE,
            vatPercent = 13.0,
            extraCharge = 0.0,
        )
        assertEquals(1000.0, inc.taxableAmount, 0.01)
        assertEquals(130.0, inc.vatAmount, 0.01)
        assertEquals(1130.0, inc.grandTotal, 0.01)
    }
}
