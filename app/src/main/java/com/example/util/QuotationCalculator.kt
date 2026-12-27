package com.example.util

import kotlin.math.max

enum class DiscountType {
    NONE, PERCENT, FLAT
}

enum class VatMode {
    EXCLUSIVE, INCLUSIVE, NONE
}

enum class QuotationStatus(val labelEn: String, val labelNe: String) {
    DRAFT("Draft", "मस्यौदा"),
    SENT("Sent", "पठाइएको"),
    APPROVED("Approved", "स्वीकृत"),
    REJECTED("Rejected", "अस्वीकृत")
}

enum class DocLanguage(val label: String) {
    DUAL("नेपाली + EN"),
    NEPALI("नेपाली"),
    ENGLISH("English")
}

data class CalculatedTotals(
    val subtotal: Double,
    val discountAmount: Double,
    val taxableAmount: Double,
    val vatAmount: Double,
    val extraCharge: Double,
    val grandTotal: Double,
)

object QuotationCalculator {
    fun calculate(
        lineAmounts: List<Double>,
        discountType: DiscountType,
        discountValue: Double,
        vatMode: VatMode,
        vatPercent: Double,
        extraCharge: Double,
    ): CalculatedTotals {
        val subtotal = lineAmounts.sumOf { max(0.0, it) }
        val discountAmount = when (discountType) {
            DiscountType.NONE -> 0.0
            DiscountType.PERCENT -> (subtotal * discountValue.coerceIn(0.0, 100.0)) / 100.0
            DiscountType.FLAT -> discountValue.coerceIn(0.0, subtotal)
        }
        val afterDiscount = max(0.0, subtotal - discountAmount)
        val safeVat = vatPercent.coerceIn(0.0, 100.0)
        val safeExtra = max(0.0, extraCharge)

        val taxableAmount: Double
        val vatAmount: Double
        val grandTotal: Double

        when (vatMode) {
            VatMode.NONE -> {
                taxableAmount = afterDiscount
                vatAmount = 0.0
                grandTotal = afterDiscount + safeExtra
            }
            VatMode.EXCLUSIVE -> {
                taxableAmount = afterDiscount
                vatAmount = (afterDiscount * safeVat) / 100.0
                grandTotal = afterDiscount + vatAmount + safeExtra
            }
            VatMode.INCLUSIVE -> {
                val base = if (safeVat > 0.0) afterDiscount / (1.0 + safeVat / 100.0) else afterDiscount
                taxableAmount = base
                vatAmount = afterDiscount - base
                grandTotal = afterDiscount + safeExtra
            }
        }

        return CalculatedTotals(
            subtotal = round2(subtotal),
            discountAmount = round2(discountAmount),
            taxableAmount = round2(taxableAmount),
            vatAmount = round2(vatAmount),
            extraCharge = round2(safeExtra),
            grandTotal = round2(grandTotal),
        )
    }

    private fun round2(v: Double): Double = Math.round(v * 100.0) / 100.0
}

val COMMON_UNITS = listOf(
    "Pcs", "Set", "Nos", "Box", "Kg", "Gram", "Meter", "Sq.Ft", "Rft",
    "Liter", "Bundle", "Pack", "Day", "Hour", "Month", "Job", "Trip"
)
