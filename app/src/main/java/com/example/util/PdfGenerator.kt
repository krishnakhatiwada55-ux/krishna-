package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.CompanyProfileEntity
import com.example.data.QuotationWithItems
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfGenerator {
    private const val PAGE_WIDTH = 595   // A4 width in pt (72 dpi)
    private const val PAGE_HEIGHT = 842  // A4 height in pt (72 dpi)
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private val COLOR_NAVY = Color.rgb(22, 42, 74)
    private val COLOR_CRIMSON = Color.rgb(184, 37, 58)
    private val COLOR_INK = Color.rgb(24, 30, 42)
    private val COLOR_MUTED = Color.rgb(94, 102, 118)
    private val COLOR_BORDER = Color.rgb(220, 214, 204)
    private val COLOR_SURFACE = Color.rgb(248, 246, 242)
    private val COLOR_TOTAL_BG = Color.rgb(237, 241, 248)

    fun createPdfDocument(
        context: Context,
        qwi: QuotationWithItems,
        profile: CompanyProfileEntity,
    ): PdfDocument {
        val doc = PdfDocument()
        val devanagariTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.noto_sans_devanagari)
        }.getOrNull() ?: Typeface.SANS_SERIF
        val boldTypeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
        val regularTypeface = Typeface.create(devanagariTypeface, Typeface.NORMAL)

        val q = qwi.quotation
        val items = qwi.items.sortedBy { it.sortOrder }
        val lang = runCatching { DocLanguage.valueOf(q.docLanguage) }.getOrDefault(DocLanguage.DUAL)
        val npDigits = q.useNepaliDigits
        val currency = profile.currencySymbol.ifBlank { "Rs." }

        val label = { en: String, ne: String ->
            when (lang) {
                DocLanguage.ENGLISH -> en
                DocLanguage.NEPALI -> ne
                DocLanguage.DUAL -> "$ne / $en"
            }
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            color = COLOR_BORDER
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas

        fun drawTopAccentBar(c: Canvas) {
            fillPaint.color = COLOR_NAVY
            c.drawRect(0f, 0f, PAGE_WIDTH * 0.78f, 8f, fillPaint)
            fillPaint.color = COLOR_CRIMSON
            c.drawRect(PAGE_WIDTH * 0.78f, 0f, PAGE_WIDTH.toFloat(), 8f, fillPaint)
        }

        fun drawFooter(c: Canvas, pNum: Int) {
            strokePaint.color = COLOR_BORDER
            c.drawLine(MARGIN, PAGE_HEIGHT - 30f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 30f, strokePaint)
            val footerPaint = textPaint(regularTypeface, 7.5f, COLOR_MUTED)
            c.drawText(
                profile.companyName.ifBlank { "Mero Quotation" } + " • " + q.quoteNumber,
                MARGIN,
                PAGE_HEIGHT - 17f,
                footerPaint
            )
            val pageStr = if (npDigits) "पृष्ठ ${NepaliDateConverter.toDevanagariDigits(pNum.toString())}" else "Page $pNum"
            val w = footerPaint.measureText(pageStr)
            c.drawText(pageStr, PAGE_WIDTH - MARGIN - w, PAGE_HEIGHT - 17f, footerPaint)
        }

        fun startNewPage(): Float {
            drawFooter(canvas, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            drawTopAccentBar(canvas)
            return 28f
        }

        drawTopAccentBar(canvas)
        var y = 26f

        // --- Header: Logo + Company Details + Quotation Title ---
        val logoSize = 54f
        var textStartX = MARGIN
        if (profile.logoPath.isNotBlank()) {
            val logoFile = File(profile.logoPath)
            if (logoFile.exists()) {
                val bmp = BitmapFactory.decodeFile(logoFile.absolutePath)
                if (bmp != null) {
                    val dst = RectF(MARGIN, y, MARGIN + logoSize, y + logoSize)
                    canvas.drawBitmap(bmp, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                    textStartX = MARGIN + logoSize + 12f
                    bmp.recycle()
                }
            }
        }

        val leftMaxW = (PAGE_WIDTH - MARGIN - 165f - textStartX).coerceAtLeast(180f)
        val companyTitle = when (lang) {
            DocLanguage.NEPALI -> profile.companyNameNe.ifBlank { profile.companyName.ifBlank { "तपाईंको कम्पनीको नाम" } }
            DocLanguage.ENGLISH -> profile.companyName.ifBlank { profile.companyNameNe.ifBlank { "Your Company Name" } }
            DocLanguage.DUAL -> profile.companyName.ifBlank { "Your Company Name" }
        }
        var hy = y
        hy = drawWrapped(canvas, companyTitle, textStartX, hy, leftMaxW, textPaint(boldTypeface, 14f, COLOR_NAVY), 1.15f)
        if (lang == DocLanguage.DUAL && profile.companyNameNe.isNotBlank() && profile.companyNameNe != companyTitle) {
            hy = drawWrapped(canvas, profile.companyNameNe, textStartX, hy + 1f, leftMaxW, textPaint(regularTypeface, 10.5f, COLOR_CRIMSON), 1.15f)
        }
        if (profile.tagline.isNotBlank()) {
            hy = drawWrapped(canvas, profile.tagline, textStartX, hy + 1f, leftMaxW, textPaint(regularTypeface, 8f, COLOR_MUTED), 1.15f)
        }
        val contactLines = buildList {
            if (profile.address.isNotBlank()) add(profile.address)
            val comm = listOfNotNull(
                profile.phone.takeIf { it.isNotBlank() }?.let { "Tel: $it" },
                profile.email.takeIf { it.isNotBlank() }
            ).joinToString("  |  ")
            if (comm.isNotBlank()) add(comm)
            if (profile.website.isNotBlank()) add(profile.website)
            if (profile.panVatNumber.isNotBlank()) add("PAN/VAT: ${if (npDigits) NepaliDateConverter.toDevanagariDigits(profile.panVatNumber) else profile.panVatNumber}")
        }
        if (contactLines.isNotEmpty()) {
            hy = drawWrapped(
                canvas,
                contactLines.joinToString("\n"),
                textStartX,
                hy + 3f,
                leftMaxW,
                textPaint(regularTypeface, 7.8f, COLOR_MUTED),
                1.25f
            )
        }

        // Right-side title box
        val badgeW = 152f
        val badgeX = PAGE_WIDTH - MARGIN - badgeW
        fillPaint.color = COLOR_NAVY
        canvas.drawRoundRect(RectF(badgeX, y, PAGE_WIDTH - MARGIN, y + 34f), 4f, 4f, fillPaint)
        val qTitle = when (lang) {
            DocLanguage.NEPALI -> "कोटेशन"
            DocLanguage.ENGLISH -> "QUOTATION"
            DocLanguage.DUAL -> "QUOTATION / कोटेशन"
        }
        val titlePaint = textPaint(boldTypeface, 12.5f, Color.WHITE)
        val tw = titlePaint.measureText(qTitle)
        canvas.drawText(qTitle, badgeX + (badgeW - tw) / 2f, y + 21.5f, titlePaint)

        // Quote meta under title
        var my = y + 43f
        val metaLabelPaint = textPaint(regularTypeface, 7.3f, COLOR_MUTED)
        val metaValPaint = textPaint(boldTypeface, 8.2f, COLOR_INK)
        val issueBsObj = NepaliDateConverter.parseIsoBs(q.issueDateBs)
        val issueAdObj = NepaliDateConverter.parseIsoAd(q.issueDateAd)
        val validBsObj = NepaliDateConverter.parseIsoBs(q.validUntilBs)
        val validAdObj = NepaliDateConverter.parseIsoAd(q.validUntilAd)

        val issueBsText = issueBsObj?.let {
            if (lang == DocLanguage.ENGLISH) NepaliDateConverter.formatBsNumeric(it, npDigits)
            else "${NepaliDateConverter.formatBsNumeric(it, npDigits)} BS"
        } ?: q.issueDateBs
        val issueAdText = issueAdObj?.let { "${NepaliDateConverter.formatAdPretty(it)} AD" } ?: q.issueDateAd
        val validBsText = validBsObj?.let { "${NepaliDateConverter.formatBsNumeric(it, npDigits)} BS" } ?: q.validUntilBs
        val validAdText = validAdObj?.let { "${NepaliDateConverter.formatAdPretty(it)} AD" } ?: q.validUntilAd

        fun drawMetaRow(k: String, v: String) {
            canvas.drawText(k, badgeX, my, metaLabelPaint)
            val vw = metaValPaint.measureText(v)
            canvas.drawText(v, PAGE_WIDTH - MARGIN - vw, my, metaValPaint)
            my += 12.5f
        }
        drawMetaRow(if (lang == DocLanguage.NEPALI) "कोटेशन नं.:" else "Quote #:", q.quoteNumber)
        drawMetaRow(if (lang == DocLanguage.NEPALI) "मिति (वि.सं.):" else "BS Date:", issueBsText)
        drawMetaRow(if (lang == DocLanguage.NEPALI) "मिति (ई.सं.):" else "AD Date:", issueAdText)
        drawMetaRow(if (lang == DocLanguage.NEPALI) "मान्य अवधि:" else "Valid Until:", validBsText)
        if (lang != DocLanguage.NEPALI) {
            val adNotePaint = textPaint(regularTypeface, 6.8f, COLOR_MUTED)
            val aw = adNotePaint.measureText("($validAdText)")
            canvas.drawText("($validAdText)", PAGE_WIDTH - MARGIN - aw, my - 3f, adNotePaint)
            my += 7f
        }

        y = maxOf(hy, my, y + if (profile.logoPath.isNotBlank()) logoSize else 0f) + 12f

        // Hairline divider
        strokePaint.color = COLOR_BORDER
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, strokePaint)
        y += 12f

        // --- Bill To / Customer Box ---
        val billBoxTop = y
        val billPad = 10f
        val custTitle = label("QUOTATION TO", "ग्राहकको विवरण")
        val custLines = buildList {
            if (q.customerCompany.isNotBlank()) add(q.customerCompany)
            if (q.customerName.isNotBlank() && q.customerName != q.customerCompany) add("Attn: ${q.customerName}")
            if (q.customerAddress.isNotBlank()) add(q.customerAddress)
            val cContact = listOfNotNull(
                q.customerPhone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                q.customerEmail.takeIf { it.isNotBlank() }
            ).joinToString("  |  ")
            if (cContact.isNotBlank()) add(cContact)
            if (q.customerPanVat.isNotBlank()) add("PAN/VAT: ${if (npDigits) NepaliDateConverter.toDevanagariDigits(q.customerPanVat) else q.customerPanVat}")
        }
        val billTextW = CONTENT_WIDTH * 0.62f - billPad * 2
        val subjTextW = CONTENT_WIDTH * 0.36f - billPad * 2
        val custBody = if (custLines.isEmpty()) "—" else custLines.joinToString("\n")

        val custLayout = buildLayout(custBody, billTextW.toInt(), textPaint(regularTypeface, 8.5f, COLOR_INK), 1.25f)
        val subjLayout = if (q.subject.isNotBlank()) {
            buildLayout(q.subject, subjTextW.toInt(), textPaint(boldTypeface, 8.5f, COLOR_NAVY), 1.25f)
        } else null
        val billBoxH = maxOf(
            custLayout.height + 28f,
            (subjLayout?.height ?: 0) + 28f,
            52f
        )

        fillPaint.color = COLOR_SURFACE
        canvas.drawRoundRect(RectF(MARGIN, billBoxTop, PAGE_WIDTH - MARGIN, billBoxTop + billBoxH), 4f, 4f, fillPaint)
        strokePaint.color = COLOR_BORDER
        canvas.drawRoundRect(RectF(MARGIN, billBoxTop, PAGE_WIDTH - MARGIN, billBoxTop + billBoxH), 4f, 4f, strokePaint)

        canvas.drawText(custTitle, MARGIN + billPad, billBoxTop + 14f, textPaint(boldTypeface, 7.2f, COLOR_CRIMSON))
        drawLayout(canvas, custLayout, MARGIN + billPad, billBoxTop + 19f)

        if (subjLayout != null) {
            val sx = MARGIN + CONTENT_WIDTH * 0.64f
            canvas.drawLine(sx - 6f, billBoxTop + 8f, sx - 6f, billBoxTop + billBoxH - 8f, strokePaint)
            canvas.drawText(label("SUBJECT", "विषय"), sx + 4f, billBoxTop + 14f, textPaint(boldTypeface, 7.2f, COLOR_CRIMSON))
            drawLayout(canvas, subjLayout, sx + 4f, billBoxTop + 19f)
        }

        y = billBoxTop + billBoxH + 14f

        // --- Table Column Positions ---
        val colSnW = 28f
        val colQtyW = 46f
        val colUnitW = 48f
        val colRateW = 74f
        val colAmtW = 84f
        val colDescW = CONTENT_WIDTH - colSnW - colQtyW - colUnitW - colRateW - colAmtW

        val xSn = MARGIN
        val xDesc = xSn + colSnW
        val xQty = xDesc + colDescW
        val xUnit = xQty + colQtyW
        val xRate = xUnit + colUnitW
        val xAmt = xRate + colRateW

        fun drawTableHeader(topY: Float): Float {
            val hh = 24f
            fillPaint.color = COLOR_NAVY
            canvas.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + hh, fillPaint)
            val hp = textPaint(boldTypeface, 7.5f, Color.WHITE)
            val ty = topY + 15.5f
            canvas.drawText(if (lang == DocLanguage.NEPALI) "क्र." else "SN", xSn + 6f, ty, hp)
            canvas.drawText(label("DESCRIPTION", "विवरण"), xDesc + 6f, ty, hp)
            val qtyT = if (lang == DocLanguage.NEPALI) "परिमाण" else "QTY"
            canvas.drawText(qtyT, xQty + colQtyW - hp.measureText(qtyT) - 6f, ty, hp)
            val unitT = if (lang == DocLanguage.NEPALI) "एकाइ" else "UNIT"
            canvas.drawText(unitT, xUnit + 6f, ty, hp)
            val rateT = if (lang == DocLanguage.NEPALI) "दर" else "RATE"
            canvas.drawText(rateT, xRate + colRateW - hp.measureText(rateT) - 6f, ty, hp)
            val amtT = if (lang == DocLanguage.NEPALI) "जम्मा" else "AMOUNT"
            canvas.drawText(amtT, xAmt + colAmtW - hp.measureText(amtT) - 6f, ty, hp)
            return topY + hh
        }

        y = drawTableHeader(y)

        val descPaint = textPaint(boldTypeface, 8.2f, COLOR_INK)
        val notePaint = textPaint(regularTypeface, 7.2f, COLOR_MUTED)
        val cellPaint = textPaint(regularTypeface, 8f, COLOR_INK)
        val amtPaint = textPaint(boldTypeface, 8f, COLOR_INK)

        items.forEachIndexed { idx, item ->
            val descLayout = buildLayout(item.description.ifBlank { "—" }, (colDescW - 12f).toInt(), descPaint, 1.15f)
            val noteLayout = if (item.note.isNotBlank()) {
                buildLayout(item.note, (colDescW - 12f).toInt(), notePaint, 1.15f)
            } else null
            val rowH = maxOf(22f, descLayout.height + (noteLayout?.height ?: 0) + 12f)

            if (y + rowH > PAGE_HEIGHT - 60f) {
                y = startNewPage()
                y = drawTableHeader(y)
            }

            if (idx % 2 == 1) {
                fillPaint.color = COLOR_SURFACE
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, fillPaint)
            }
            strokePaint.color = COLOR_BORDER
            canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, strokePaint)

            val snStr = if (npDigits) NepaliDateConverter.toDevanagariDigits((idx + 1).toString()) else (idx + 1).toString()
            canvas.drawText(snStr, xSn + 8f, y + 14.5f, cellPaint)
            drawLayout(canvas, descLayout, xDesc + 6f, y + 5.5f)
            if (noteLayout != null) {
                drawLayout(canvas, noteLayout, xDesc + 6f, y + 7f + descLayout.height)
            }

            val qtyStr = NepaliDateConverter.formatQty(item.quantity, npDigits)
            canvas.drawText(qtyStr, xQty + colQtyW - cellPaint.measureText(qtyStr) - 6f, y + 14.5f, cellPaint)
            canvas.drawText(item.unit, xUnit + 6f, y + 14.5f, cellPaint)

            val rateStr = NepaliDateConverter.formatAmount(item.rate, npDigits)
            canvas.drawText(rateStr, xRate + colRateW - cellPaint.measureText(rateStr) - 6f, y + 14.5f, cellPaint)

            val amtStr = NepaliDateConverter.formatAmount(item.amount, npDigits)
            canvas.drawText(amtStr, xAmt + colAmtW - amtPaint.measureText(amtStr) - 6f, y + 14.5f, amtPaint)

            y += rowH
        }

        // Table bottom border
        strokePaint.color = COLOR_NAVY
        strokePaint.strokeWidth = 1f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, strokePaint)
        strokePaint.strokeWidth = 0.7f
        y += 12f

        // --- Ensure space for totals + amount in words + terms + signature ---
        val vatMode = runCatching { VatMode.valueOf(q.vatMode) }.getOrDefault(VatMode.EXCLUSIVE)
        val extraSummaryRows = (if (q.discountAmount > 0.0) 1 else 0) +
            (if (vatMode != VatMode.NONE) 2 else 0) +
            (if (q.extraCharge > 0.0) 1 else 0)
        val estSummaryHeight = 60f + extraSummaryRows * 16f

        if (y + estSummaryHeight + 80f > PAGE_HEIGHT - 45f) {
            y = startNewPage()
        }

        // Left side: Amount in words + Notes + Bank Details
        val leftSummaryW = CONTENT_WIDTH * 0.56f
        val totalsW = CONTENT_WIDTH * 0.40f
        val totalsX = PAGE_WIDTH - MARGIN - totalsW

        var ly = y
        val wordsEn = NepaliDateConverter.amountInWordsEnglish(q.grandTotal)
        val wordsNe = NepaliDateConverter.amountInWordsNepali(q.grandTotal)
        canvas.drawText(label("AMOUNT IN WORDS", "अक्षरेपी रकम"), MARGIN, ly + 10f, textPaint(boldTypeface, 7.2f, COLOR_CRIMSON))
        ly += 14f
        if (lang != DocLanguage.NEPALI) {
            ly = drawWrapped(canvas, wordsEn, MARGIN, ly, leftSummaryW, textPaint(boldTypeface, 8.2f, COLOR_INK), 1.2f)
        }
        if (lang != DocLanguage.ENGLISH) {
            ly = drawWrapped(canvas, wordsNe, MARGIN, ly + 2f, leftSummaryW, textPaint(regularTypeface, 8.2f, COLOR_INK), 1.25f)
        }

        if (q.notes.isNotBlank()) {
            ly += 8f
            canvas.drawText(label("NOTES", "टिप्पणी"), MARGIN, ly + 9f, textPaint(boldTypeface, 7.2f, COLOR_MUTED))
            ly += 12f
            ly = drawWrapped(canvas, q.notes, MARGIN, ly, leftSummaryW, textPaint(regularTypeface, 7.8f, COLOR_MUTED), 1.25f)
        }

        // Right side: Totals Box
        var ty = y
        val sumLabelPaint = textPaint(regularTypeface, 8.2f, COLOR_MUTED)
        val sumValPaint = textPaint(boldTypeface, 8.2f, COLOR_INK)

        fun drawTotalLine(lbl: String, valStr: String, highlight: Boolean = false) {
            if (highlight) {
                fillPaint.color = COLOR_TOTAL_BG
                canvas.drawRoundRect(RectF(totalsX - 6f, ty - 2f, PAGE_WIDTH - MARGIN, ty + 20f), 3f, 3f, fillPaint)
                strokePaint.color = COLOR_NAVY
                canvas.drawLine(totalsX - 6f, ty - 2f, PAGE_WIDTH - MARGIN, ty - 2f, strokePaint)
                val bl = textPaint(boldTypeface, 9.5f, COLOR_NAVY)
                val bv = textPaint(boldTypeface, 10f, COLOR_NAVY)
                canvas.drawText(lbl, totalsX, ty + 12.5f, bl)
                canvas.drawText(valStr, PAGE_WIDTH - MARGIN - bv.measureText(valStr) - 4f, ty + 12.5f, bv)
                ty += 25f
            } else {
                canvas.drawText(lbl, totalsX, ty + 10f, sumLabelPaint)
                canvas.drawText(valStr, PAGE_WIDTH - MARGIN - sumValPaint.measureText(valStr) - 4f, ty + 10f, sumValPaint)
                ty += 16f
            }
        }

        drawTotalLine(
            if (lang == DocLanguage.NEPALI) "उप-जम्मा" else "Subtotal",
            NepaliDateConverter.formatNpr(q.subtotal, currency, npDigits)
        )
        if (q.discountAmount > 0.0) {
            val dLbl = if (q.discountType == DiscountType.PERCENT.name) {
                val pct = NepaliDateConverter.formatQty(q.discountValue, npDigits)
                if (lang == DocLanguage.NEPALI) "छुट ($pct%)" else "Discount ($pct%)"
            } else {
                if (lang == DocLanguage.NEPALI) "छुट" else "Discount"
            }
            drawTotalLine(dLbl, "- " + NepaliDateConverter.formatNpr(q.discountAmount, currency, npDigits))
        }
        if (vatMode != VatMode.NONE) {
            drawTotalLine(
                if (lang == DocLanguage.NEPALI) "करयोग्य रकम" else "Taxable Amount",
                NepaliDateConverter.formatNpr(q.taxableAmount, currency, npDigits)
            )
            val vp = NepaliDateConverter.formatQty(q.vatPercent, npDigits)
            val vatLbl = when (vatMode) {
                VatMode.INCLUSIVE -> if (lang == DocLanguage.NEPALI) "भ्याट ($vp% समावेश)" else "VAT ($vp% Incl.)"
                else -> if (lang == DocLanguage.NEPALI) "भ्याट ($vp%)" else "VAT ($vp%)"
            }
            drawTotalLine(vatLbl, NepaliDateConverter.formatNpr(q.vatAmount, currency, npDigits))
        }
        if (q.extraCharge > 0.0) {
            drawTotalLine(
                q.extraChargeLabel.ifBlank { if (lang == DocLanguage.NEPALI) "अन्य शुल्क" else "Delivery / Charge" },
                NepaliDateConverter.formatNpr(q.extraCharge, currency, npDigits)
            )
        }
        ty += 3f
        drawTotalLine(
            if (lang == DocLanguage.NEPALI) "कुल जम्मा" else "Grand Total",
            NepaliDateConverter.formatNpr(q.grandTotal, currency, npDigits),
            highlight = true
        )

        y = maxOf(ly, ty) + 18f

        // --- Terms & Bank Details + Authorized Signatory ---
        val termsH = if (q.terms.isNotBlank()) buildLayout(q.terms, (CONTENT_WIDTH * 0.58f).toInt(), textPaint(regularTypeface, 7.3f, COLOR_MUTED), 1.25f).height else 0
        val bankH = if (profile.bankDetails.isNotBlank()) buildLayout(profile.bankDetails, (CONTENT_WIDTH * 0.58f).toInt(), textPaint(regularTypeface, 7.3f, COLOR_MUTED), 1.25f).height else 0
        val bottomBlockH = maxOf(termsH + bankH + 40f, 70f)
        if (y + bottomBlockH > PAGE_HEIGHT - 42f) {
            y = startNewPage()
        }

        val leftBottomW = CONTENT_WIDTH * 0.58f
        var by = y
        if (q.terms.isNotBlank()) {
            canvas.drawText(label("TERMS & CONDITIONS", "नियम तथा शर्तहरू"), MARGIN, by + 9f, textPaint(boldTypeface, 7.3f, COLOR_NAVY))
            by = drawWrapped(canvas, q.terms, MARGIN, by + 13f, leftBottomW, textPaint(regularTypeface, 7.3f, COLOR_MUTED), 1.28f) + 8f
        }
        if (profile.bankDetails.isNotBlank()) {
            canvas.drawText(label("BANK / PAYMENT DETAILS", "बैंक विवरण"), MARGIN, by + 9f, textPaint(boldTypeface, 7.3f, COLOR_NAVY))
            by = drawWrapped(canvas, profile.bankDetails, MARGIN, by + 13f, leftBottomW, textPaint(regularTypeface, 7.3f, COLOR_MUTED), 1.28f)
        }

        // Signature block on right
        val sigX = PAGE_WIDTH - MARGIN - 165f
        val sigLineY = maxOf(y + 44f, by - 16f)
        canvas.drawText(
            if (lang == DocLanguage.NEPALI) "को तर्फबाट" else "For, ${profile.companyName.ifBlank { "—" }}",
            sigX,
            y + 10f,
            textPaint(boldTypeface, 8f, COLOR_NAVY)
        )
        strokePaint.color = COLOR_MUTED
        canvas.drawLine(sigX, sigLineY, PAGE_WIDTH - MARGIN, sigLineY, strokePaint)
        var sy = sigLineY + 11f
        if (profile.signatoryName.isNotBlank()) {
            canvas.drawText(profile.signatoryName, sigX, sy, textPaint(boldTypeface, 8.2f, COLOR_INK))
            sy += 11f
        }
        canvas.drawText(
            profile.signatoryTitle.ifBlank { "Authorized Signatory" },
            sigX,
            sy,
            textPaint(regularTypeface, 7.4f, COLOR_MUTED)
        )

        drawFooter(canvas, pageNum)
        doc.finishPage(page)
        return doc
    }

    fun writePdfToStream(
        context: Context,
        outputStream: OutputStream,
        qwi: QuotationWithItems,
        profile: CompanyProfileEntity,
    ) {
        val doc = createPdfDocument(context, qwi, profile)
        try {
            doc.writeTo(outputStream)
        } finally {
            doc.close()
        }
    }

    fun writePdfToUri(
        context: Context,
        uri: Uri,
        qwi: QuotationWithItems,
        profile: CompanyProfileEntity,
    ): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writePdfToStream(context, out, qwi, profile)
        } ?: error("Could not open destination file")
    }

    fun sharePdf(
        context: Context,
        qwi: QuotationWithItems,
        profile: CompanyProfileEntity,
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "quotations").apply { mkdirs() }
        val safeName = qwi.quotation.quoteNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(dir, "$safeName.pdf")
        FileOutputStream(file).use { out ->
            writePdfToStream(context, out, qwi, profile)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Quotation ${qwi.quotation.quoteNumber}")
            putExtra(Intent.EXTRA_TEXT, buildTextSummary(qwi, profile))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Quotation PDF"))
    }

    fun shareTextSummary(
        context: Context,
        qwi: QuotationWithItems,
        profile: CompanyProfileEntity,
    ) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Quotation ${qwi.quotation.quoteNumber}")
            putExtra(Intent.EXTRA_TEXT, buildTextSummary(qwi, profile))
        }
        context.startActivity(Intent.createChooser(intent, "Share Quotation"))
    }

    fun printQuotation(
        activity: Activity,
        qwi: QuotationWithItems,
        profile: CompanyProfileEntity,
    ) {
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Quotation_${qwi.quotation.quoteNumber}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        writePdfToStream(activity, out, qwi, profile)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun buildTextSummary(qwi: QuotationWithItems, profile: CompanyProfileEntity): String {
        val q = qwi.quotation
        val np = q.useNepaliDigits
        val cur = profile.currencySymbol.ifBlank { "Rs." }
        val bs = NepaliDateConverter.parseIsoBs(q.issueDateBs)?.let { NepaliDateConverter.formatBsNumeric(it, np) } ?: q.issueDateBs
        val ad = NepaliDateConverter.parseIsoAd(q.issueDateAd)?.let { NepaliDateConverter.formatAdPretty(it) } ?: q.issueDateAd
        return buildString {
            if (profile.companyName.isNotBlank()) appendLine(profile.companyName)
            if (profile.panVatNumber.isNotBlank()) appendLine("PAN/VAT: ${profile.panVatNumber}")
            appendLine("QUOTATION: ${q.quoteNumber}")
            appendLine("Date: $bs BS ($ad AD)")
            if (q.customerCompany.isNotBlank() || q.customerName.isNotBlank()) {
                appendLine("To: ${q.customerCompany.ifBlank { q.customerName }}")
            }
            if (q.subject.isNotBlank()) appendLine("Subject: ${q.subject}")
            appendLine("---")
            qwi.items.sortedBy { it.sortOrder }.forEachIndexed { i, item ->
                appendLine("${i + 1}. ${item.description} (${NepaliDateConverter.formatQty(item.quantity, np)} ${item.unit} × ${NepaliDateConverter.formatAmount(item.rate, np)}) = ${NepaliDateConverter.formatNpr(item.amount, cur, np)}")
            }
            appendLine("---")
            appendLine("Grand Total: ${NepaliDateConverter.formatNpr(q.grandTotal, cur, np)}")
            appendLine("(${NepaliDateConverter.amountInWordsEnglish(q.grandTotal)})")
            if (profile.phone.isNotBlank()) appendLine("Contact: ${profile.phone}")
        }.trim()
    }

    private fun textPaint(typeface: Typeface, sizePt: Float, color: Int): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = sizePt
            this.color = color
        }

    private fun buildLayout(
        text: String,
        widthPx: Int,
        paint: TextPaint,
        lineMult: Float,
    ): StaticLayout {
        val safeWidth = widthPx.coerceAtLeast(24)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, lineMult)
            .setIncludePad(false)
            .build()
    }

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: TextPaint,
        lineMult: Float,
    ): Float {
        if (text.isBlank()) return y
        val layout = buildLayout(text, maxWidth.toInt(), paint, lineMult)
        drawLayout(canvas, layout, x, y)
        return y + layout.height
    }
}
