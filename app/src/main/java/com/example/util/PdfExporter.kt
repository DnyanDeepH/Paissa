package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import com.example.ui.viewmodel.PersonWithDebts
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object PdfExporter {

    enum class ExportAction {
        SAVE_TO_DEVICE,
        SHARE
    }

    data class FileExportResult(
        val uri: Uri,
        val fileName: String,
        val isSavedToDownloads: Boolean,
        val localFile: File
    )

    private const val PAGE_WIDTH = 595 // Standard A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // Standard A4 height in points (72 dpi)
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN // 523 pt
    private const val RIGHT_EDGE = PAGE_WIDTH - MARGIN // 559 pt
    private const val FOOTER_LIMIT_Y = PAGE_HEIGHT - 54f

    // Institutional Midnight Slate & Accounting Ledger Palette
    private val COLOR_NAVY = Color.parseColor("#0F172A")       // Midnight Slate 900
    private val COLOR_NAVY_LIGHT = Color.parseColor("#1E293B") // Slate 800
    private val COLOR_ACCENT_SKY = Color.parseColor("#0284C7") // Accent Sky Blue
    private val COLOR_ACCENT_CYAN = Color.parseColor("#38BDF8")
    private val COLOR_SURFACE_SUBTLE = Color.parseColor("#F8FAFC") // Slate 50
    private val COLOR_SURFACE_BAND = Color.parseColor("#F1F5F9")   // Slate 100
    private val COLOR_BORDER = Color.parseColor("#CBD5E1")         // Slate 300
    private val COLOR_BORDER_LIGHT = Color.parseColor("#E2E8F0")   // Slate 200
    private val COLOR_TEXT_DARK = Color.parseColor("#0F172A")      // Primary ink
    private val COLOR_TEXT_BODY = Color.parseColor("#334155")      // Secondary body ink
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")     // Muted caption
    private val COLOR_TEXT_FAINT = Color.parseColor("#94A3B8")     // Light footer/header muted

    private val COLOR_CREDIT = Color.parseColor("#15803D")         // Emerald 700
    private val COLOR_CREDIT_BG = Color.parseColor("#DCFCE7")      // Emerald 100
    private val COLOR_DEBIT = Color.parseColor("#B91C1C")          // Red 700
    private val COLOR_DEBIT_BG = Color.parseColor("#FEE2E2")       // Red 100
    private val COLOR_AMBER = Color.parseColor("#C2410C")          // Orange 700
    private val COLOR_AMBER_BG = Color.parseColor("#FFEDD5")       // Orange 100
    private val COLOR_SKY_BG = Color.parseColor("#E0F2FE")         // Sky 100
    private val COLOR_TABLE_DEBIT_TINT = Color.parseColor("#FEE2E2")        // Crisp soft red Debit(-) highlight
    private val COLOR_TABLE_DEBIT_TOTAL_TINT = Color.parseColor("#FECACA")  // Stronger red highlight for Grand Total
    private val COLOR_TABLE_CREDIT_TINT = Color.parseColor("#DCFCE7")       // Crisp soft green Credit(+) highlight
    private val COLOR_TABLE_CREDIT_TOTAL_TINT = Color.parseColor("#BBF7D0") // Stronger green highlight for Grand Total
    private val COLOR_TABLE_BAL_DR = Color.parseColor("#DC2626")            // Crisp crimson Dr balance
    private val COLOR_TABLE_RULE = Color.parseColor("#0F172A")              // Bold dark section divider
    private val COLOR_TABLE_GRID = Color.parseColor("#475569")              // Crisp vertical/row ledger border

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var truncated = text
        while (truncated.isNotEmpty() && paint.measureText("$truncated…") > maxWidth) {
            truncated = truncated.dropLast(1)
        }
        return if (truncated.isEmpty()) "" else "$truncated…"
    }

    private fun drawRoundedBox(
        canvas: Canvas,
        paint: Paint,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radius: Float,
        fillColor: Int,
        strokeColor: Int? = null,
        strokeWidth: Float = 0.8f
    ) {
        val rect = RectF(left, top, right, bottom)
        paint.style = Paint.Style.FILL
        paint.color = fillColor
        canvas.drawRoundRect(rect, radius, radius, paint)
        if (strokeColor != null) {
            paint.style = Paint.Style.STROKE
            paint.color = strokeColor
            paint.strokeWidth = strokeWidth
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawBrandLetterhead(
        canvas: Canvas,
        paint: Paint,
        subtitle: String,
        rightTopLabel: String,
        rightTopValue: String,
        periodText: String,
        generatedText: String,
        docId: String,
        accentColor: Int,
        currencySymbol: String = "₹"
    ): Float {
        val bannerH = 82f

        // Deep Midnight Slate Letterhead Banner
        paint.style = Paint.Style.FILL
        paint.color = COLOR_NAVY
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), bannerH, paint)

        // Crisp 2.5pt Accent Stripe at bottom of letterhead
        paint.color = accentColor
        canvas.drawRect(0f, bannerH, PAGE_WIDTH.toFloat(), bannerH + 2.5f, paint)

        // Left Brand Monogram Badge inside metallic rounded square
        val badgeLeft = MARGIN
        val badgeTop = 20f
        val badgeSize = 40f
        drawRoundedBox(
            canvas = canvas,
            paint = paint,
            left = badgeLeft,
            top = badgeTop,
            right = badgeLeft + badgeSize,
            bottom = badgeTop + badgeSize,
            radius = 9f,
            fillColor = COLOR_NAVY_LIGHT,
            strokeColor = COLOR_ACCENT_CYAN,
            strokeWidth = 1.1f
        )

        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = if (currencySymbol.length > 1) 13f else 21f
        canvas.drawText(currencySymbol, badgeLeft + badgeSize / 2f, badgeTop + (if (currencySymbol.length > 1) 25f else 27.5f), paint)
        paint.textAlign = Paint.Align.LEFT

        // Brand Wordmark & Statement Title
        val textX = badgeLeft + badgeSize + 12f
        paint.color = Color.WHITE
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("PAISA", textX, 39f, paint)

        paint.color = COLOR_TEXT_FAINT
        paint.textSize = 7.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(subtitle, textX, 53f, paint)

        // Right-aligned Document Metadata (Generated & Ref)
        paint.textAlign = Paint.Align.RIGHT
        val rightX = RIGHT_EDGE

        paint.color = Color.parseColor("#CBD5E1")
        paint.textSize = 7.6f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Generated: $generatedText", rightX, 37f, paint)

        paint.color = COLOR_TEXT_FAINT
        paint.textSize = 7.2f
        canvas.drawText("Ref: $docId", rightX, 50f, paint)

        paint.textAlign = Paint.Align.LEFT

        // Centered Statement / Account Holder Name (14pt) & Period directly below header strip
        val centerX = PAGE_WIDTH / 2f
        val titleY = bannerH + 22f

        paint.textAlign = Paint.Align.CENTER
        paint.color = COLOR_TEXT_DARK
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(truncateText(rightTopValue, paint, CONTENT_WIDTH), centerX, titleY, paint)

        paint.color = COLOR_TEXT_BODY
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(truncateText("($periodText)", paint, CONTENT_WIDTH), centerX, titleY + 15f, paint)
        paint.textAlign = Paint.Align.LEFT

        return titleY + 29f
    }

    private data class LedgerRowEntry(
        val timestamp: Long,
        val subtitle: String?,
        val amount: Double,
        val isCredit: Boolean
    )

    /**
     * Draws a monthly-grouped accounting statement table matching the classic ledger layout:
     * Date | Debit(-) [soft rose] | Credit(+) [soft mint] | Balance [amount + Dr/Cr]
     * with Opening Balance row, monthly headers, and "<Month> Total" subtotals.
     */
    private fun drawMonthlyLedgerTable(
        entries: List<LedgerRowEntry>,
        openingBalance: Double,
        currencyFormatter: NumberFormat,
        emptyMessage: String,
        paint: Paint,
        getCanvas: () -> Canvas,
        getCurrentY: () -> Float,
        setCurrentY: (Float) -> Unit,
        ensureSpace: (Float, (() -> Unit)?) -> Unit,
        dateFormatPattern: String = "dd MMM yyyy",
        debitColor: Int = COLOR_DEBIT,
        creditColor: Int = COLOR_CREDIT
    ): Triple<Double, Double, Double> {
        val cDate = MARGIN              // 223 pt (36..259)
        val cDebit = MARGIN + 223f      // 100 pt (259..359)
        val cCredit = MARGIN + 323f     // 100 pt (359..459)
        val cBal = MARGIN + 423f        // 100 pt (459..559)

        val fullDateFormat = try {
            SimpleDateFormat(dateFormatPattern.ifBlank { "dd MMM yyyy" }, Locale.getDefault())
        } catch (_: Exception) {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        }
        val shortDateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())
        val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val monthOnlyFormat = SimpleDateFormat("MMMM", Locale.getDefault())

        fun drawTwoToneBalance(canvas: Canvas, balanceVal: Double, baselineY: Float) {
            val isSettled = abs(balanceVal) < 0.01
            val suffix = when {
                isSettled -> ""
                balanceVal > 0 -> " Dr"
                else -> " Cr"
            }
            val amountStr = currencyFormatter.format(abs(balanceVal))

            paint.textAlign = Paint.Align.RIGHT
            var amountRightX = RIGHT_EDGE - 8f

            if (suffix.isNotEmpty()) {
                paint.textSize = 7.6f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = COLOR_TEXT_MUTED
                canvas.drawText(suffix, RIGHT_EDGE - 8f, baselineY, paint)
                amountRightX -= paint.measureText(suffix)
            }

            paint.textSize = 8.4f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = when {
                isSettled -> creditColor
                balanceVal > 0 -> debitColor
                else -> creditColor
            }
            canvas.drawText(amountStr, amountRightX, baselineY, paint)
            paint.textAlign = Paint.Align.LEFT
        }

        fun drawTableHeaderBar() {
            val canvas = getCanvas()
            val y = getCurrentY()
            val hdrH = 26f

            // Subtle light header fill with rounded top corners
            drawRoundedBox(
                canvas = canvas,
                paint = paint,
                left = MARGIN,
                top = y,
                right = RIGHT_EDGE,
                bottom = y + hdrH,
                radius = 4f,
                fillColor = COLOR_SURFACE_SUBTLE,
                strokeColor = null
            )

            // Red & Green Column Header Highlights + Crisp Top Accent Bars
            paint.style = Paint.Style.FILL
            paint.color = COLOR_TABLE_DEBIT_TINT
            canvas.drawRect(cDebit, y + 0.7f, cCredit, y + hdrH, paint)
            paint.color = debitColor
            canvas.drawRect(cDebit + 0.5f, y + 0.7f, cCredit - 0.5f, y + 2.9f, paint)

            paint.color = COLOR_TABLE_CREDIT_TINT
            canvas.drawRect(cCredit, y + 0.7f, cBal, y + hdrH, paint)
            paint.color = creditColor
            canvas.drawRect(cCredit + 0.5f, y + 0.7f, cBal - 0.5f, y + 2.9f, paint)

            // Outer header border & vertical column dividers
            paint.style = Paint.Style.STROKE
            paint.color = COLOR_BORDER
            paint.strokeWidth = 0.7f
            canvas.drawRoundRect(RectF(MARGIN, y, RIGHT_EDGE, y + hdrH), 4f, 4f, paint)

            paint.strokeWidth = 0.6f
            listOf(cDebit, cCredit, cBal).forEach { vx ->
                canvas.drawLine(vx, y, vx, y + hdrH, paint)
            }

            // Crisp bold bottom header rule
            paint.color = COLOR_TABLE_RULE
            paint.strokeWidth = 1.1f
            canvas.drawLine(MARGIN, y + hdrH, RIGHT_EDGE, y + hdrH, paint)
            paint.style = Paint.Style.FILL

            // Column headers with matching red Debit(-) and green Credit(+) colors
            paint.textSize = 8.6f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = COLOR_TEXT_DARK
            canvas.drawText("Date", cDate + 8f, y + 17f, paint)

            paint.textAlign = Paint.Align.RIGHT
            paint.color = debitColor
            canvas.drawText("Debit(-)", cCredit - 8f, y + 17f, paint)
            paint.color = creditColor
            canvas.drawText("Credit(+)", cBal - 8f, y + 17f, paint)
            paint.color = COLOR_TEXT_DARK
            canvas.drawText("Balance", RIGHT_EDGE - 8f, y + 17f, paint)
            paint.textAlign = Paint.Align.LEFT

            setCurrentY(y + hdrH)
        }

        // Top-left entry count label matching reference ("No. of Entries: N")
        ensureSpace(72f, null)
        run {
            val canvas = getCanvas()
            val y = getCurrentY()
            paint.color = COLOR_TEXT_DARK
            paint.textSize = 8.4f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("No. of Entries: ${entries.size}", MARGIN, y, paint)
            setCurrentY(y + 8f)
        }

        drawTableHeaderBar()

        var runningBalance = openingBalance
        var grandTotalDebit = 0.0
        var grandTotalCredit = 0.0

        if (entries.isEmpty()) {
            val canvas = getCanvas()
            val y = getCurrentY()
            val emptyH = 42f

            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            canvas.drawRect(MARGIN, y, RIGHT_EDGE, y + emptyH, paint)

            paint.style = Paint.Style.STROKE
            paint.color = COLOR_BORDER
            paint.strokeWidth = 0.7f
            canvas.drawRect(MARGIN, y, RIGHT_EDGE, y + emptyH, paint)
            paint.style = Paint.Style.FILL

            paint.textAlign = Paint.Align.CENTER
            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 8.4f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(emptyMessage, MARGIN + CONTENT_WIDTH / 2f, y + 24f, paint)
            paint.textAlign = Paint.Align.LEFT

            setCurrentY(y + emptyH)
            return Triple(0.0, 0.0, openingBalance)
        }

        // Chronological order & monthly grouping
        val sorted = entries.sortedBy { it.timestamp }
        val monthGroups = LinkedHashMap<String, MutableList<LedgerRowEntry>>()
        sorted.forEach { entry ->
            val key = monthKeyFormat.format(Date(entry.timestamp))
            monthGroups.getOrPut(key) { mutableListOf() }.add(entry)
        }

        // Opening Balance Banner Row right below the table header (matching reference image)
        run {
            val canvas = getCanvas()
            val y = getCurrentY()
            val openH = 26f
            val firstDateLabel = fullDateFormat.format(Date(sorted.first().timestamp))

            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            canvas.drawRect(MARGIN, y, RIGHT_EDGE, y + openH, paint)

            paint.style = Paint.Style.STROKE
            paint.color = COLOR_BORDER
            paint.strokeWidth = 0.6f
            canvas.drawLine(MARGIN, y, MARGIN, y + openH, paint)
            canvas.drawLine(RIGHT_EDGE, y, RIGHT_EDGE, y + openH, paint)

            paint.color = COLOR_TABLE_RULE
            paint.strokeWidth = 1.0f
            canvas.drawLine(cCredit, y, cCredit, y + openH, paint)
            canvas.drawLine(MARGIN, y + openH, RIGHT_EDGE, y + openH, paint)
            paint.style = Paint.Style.FILL

            paint.color = COLOR_TEXT_DARK
            paint.textSize = 9.2f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(firstDateLabel, cDate + 8f, y + 16.5f, paint)

            val openSuffix = when {
                abs(openingBalance) < 0.01 -> ""
                openingBalance > 0 -> " Dr"
                else -> " Cr"
            }
            paint.textAlign = Paint.Align.RIGHT
            paint.color = COLOR_TEXT_BODY
            paint.textSize = 8.2f
            canvas.drawText(
                "(Opening Balance: ${currencyFormatter.format(abs(openingBalance))}$openSuffix)",
                RIGHT_EDGE - 8f,
                y + 16.5f,
                paint
            )
            paint.textAlign = Paint.Align.LEFT

            setCurrentY(y + openH)
        }

        // Render each month block with tinted Debit(-)/Credit(+) cells and "<Month> Total" row
        val groupList = monthGroups.entries.toList()
        groupList.forEachIndexed { groupIdx, (_, monthEntries) ->
            val firstDateObj = Date(monthEntries.first().timestamp)
            val monthYearLabel = monthYearFormat.format(firstDateObj)
            val monthOnlyLabel = monthOnlyFormat.format(firstDateObj)

            // Subsequent months get a clean standalone "Month Year" heading + bold top rule
            if (groupIdx > 0) {
                ensureSpace(64f) { drawTableHeaderBar() }
                val canvas = getCanvas()
                val startY = getCurrentY() + 14f

                paint.color = COLOR_TEXT_DARK
                paint.textSize = 9.4f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                canvas.drawText(monthYearLabel, MARGIN, startY, paint)

                val ruleY = startY + 7f
                paint.style = Paint.Style.STROKE
                paint.color = COLOR_TABLE_RULE
                paint.strokeWidth = 1.0f
                canvas.drawLine(MARGIN, ruleY, RIGHT_EDGE, ruleY, paint)
                paint.style = Paint.Style.FILL

                setCurrentY(ruleY)
            }

            var monthDebit = 0.0
            var monthCredit = 0.0

            monthEntries.forEach { entry ->
                val hasSub = !entry.subtitle.isNullOrBlank()
                val rowH = if (hasSub) 28f else 24f

                ensureSpace(rowH + 6f) { drawTableHeaderBar() }
                val canvas = getCanvas()
                val y = getCurrentY()

                // Column backgrounds: White | Soft Rose Debit(-) | Soft Mint Credit(+) | White
                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                canvas.drawRect(cDate, y, cDebit, y + rowH, paint)
                canvas.drawRect(cBal, y, RIGHT_EDGE, y + rowH, paint)

                paint.color = COLOR_TABLE_DEBIT_TINT
                canvas.drawRect(cDebit, y, cCredit, y + rowH, paint)

                paint.color = COLOR_TABLE_CREDIT_TINT
                canvas.drawRect(cCredit, y, cBal, y + rowH, paint)

                // Crisp ledger cell grid borders
                paint.style = Paint.Style.STROKE
                paint.color = COLOR_BORDER
                paint.strokeWidth = 0.6f
                canvas.drawLine(MARGIN, y, MARGIN, y + rowH, paint)
                canvas.drawLine(RIGHT_EDGE, y, RIGHT_EDGE, y + rowH, paint)

                paint.color = COLOR_TABLE_GRID
                paint.strokeWidth = 0.7f
                canvas.drawLine(MARGIN, y + rowH, RIGHT_EDGE, y + rowH, paint)
                listOf(cDebit, cCredit, cBal).forEach { vx ->
                    canvas.drawLine(vx, y, vx, y + rowH, paint)
                }
                paint.style = Paint.Style.FILL

                // Update running balance & monthly sums
                if (entry.isCredit) {
                    runningBalance -= entry.amount
                    monthCredit += entry.amount
                    grandTotalCredit += entry.amount
                } else {
                    runningBalance += entry.amount
                    monthDebit += entry.amount
                    grandTotalDebit += entry.amount
                }

                val dateShort = shortDateFormat.format(Date(entry.timestamp))
                val midBaseline = y + (rowH / 2f) + 3f

                // Column 1: Date (+ subtle subtitle line when present)
                if (hasSub) {
                    paint.color = COLOR_TEXT_DARK
                    paint.textSize = 8.4f
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    canvas.drawText(dateShort, cDate + 8f, y + 12f, paint)

                    paint.color = COLOR_TEXT_MUTED
                    paint.textSize = 6.8f
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    canvas.drawText(truncateText(entry.subtitle!!, paint, 207f), cDate + 8f, y + 22f, paint)
                } else {
                    paint.color = COLOR_TEXT_DARK
                    paint.textSize = 8.4f
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    canvas.drawText(dateShort, cDate + 8f, midBaseline, paint)
                }

                // Columns 2 & 3: Debit(-) in Red & Credit(+) in Green
                paint.textAlign = Paint.Align.RIGHT
                paint.textSize = 8.4f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                if (entry.isCredit) {
                    paint.color = creditColor
                    canvas.drawText(currencyFormatter.format(entry.amount), cBal - 8f, midBaseline, paint)
                } else {
                    paint.color = debitColor
                    canvas.drawText(currencyFormatter.format(entry.amount), cCredit - 8f, midBaseline, paint)
                }
                paint.textAlign = Paint.Align.LEFT

                // Column 4: Two-tone Running Balance (e.g., "500.00 Dr")
                drawTwoToneBalance(canvas, runningBalance, midBaseline)

                setCurrentY(y + rowH)
            }

            // Monthly Subtotal Row ("<Month> Total" | Month Debit [red] | Month Credit [green] | blank)
            ensureSpace(28f) { drawTableHeaderBar() }
            run {
                val canvas = getCanvas()
                val y = getCurrentY()
                val subH = 24f

                paint.style = Paint.Style.FILL
                paint.color = Color.WHITE
                canvas.drawRect(cDate, y, cDebit, y + subH, paint)
                canvas.drawRect(cBal, y, RIGHT_EDGE, y + subH, paint)

                paint.color = COLOR_TABLE_DEBIT_TINT
                canvas.drawRect(cDebit, y, cCredit, y + subH, paint)

                paint.color = COLOR_TABLE_CREDIT_TINT
                canvas.drawRect(cCredit, y, cBal, y + subH, paint)

                paint.style = Paint.Style.STROKE
                paint.color = COLOR_BORDER
                paint.strokeWidth = 0.6f
                canvas.drawLine(MARGIN, y, MARGIN, y + subH, paint)
                canvas.drawLine(RIGHT_EDGE, y, RIGHT_EDGE, y + subH, paint)

                paint.color = COLOR_TABLE_GRID
                paint.strokeWidth = 0.7f
                listOf(cDebit, cCredit, cBal).forEach { vx ->
                    canvas.drawLine(vx, y, vx, y + subH, paint)
                }

                // Bold dark bottom closing rule for the month block
                paint.color = COLOR_TABLE_RULE
                paint.strokeWidth = 1.1f
                canvas.drawLine(MARGIN, y + subH, RIGHT_EDGE, y + subH, paint)
                paint.style = Paint.Style.FILL

                val baseline = y + 15.5f
                paint.color = COLOR_TEXT_DARK
                paint.textSize = 8.4f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("$monthOnlyLabel Total", cDate + 8f, baseline, paint)

                paint.textAlign = Paint.Align.RIGHT
                paint.color = debitColor
                canvas.drawText(currencyFormatter.format(monthDebit), cCredit - 8f, baseline, paint)
                paint.color = creditColor
                canvas.drawText(currencyFormatter.format(monthCredit), cBal - 8f, baseline, paint)
                paint.textAlign = Paint.Align.LEFT

                setCurrentY(y + subH)
            }
        }

        // Grand Closing Totals Row with Red & Green Highlight Cells
        ensureSpace(34f) { drawTableHeaderBar() }
        run {
            val canvas = getCanvas()
            val y = getCurrentY() + 6f
            val totH = 24f

            paint.style = Paint.Style.FILL
            paint.color = COLOR_SURFACE_BAND
            canvas.drawRect(cDate, y, cDebit, y + totH, paint)
            canvas.drawRect(cBal, y, RIGHT_EDGE, y + totH, paint)

            paint.color = COLOR_TABLE_DEBIT_TOTAL_TINT
            canvas.drawRect(cDebit, y, cCredit, y + totH, paint)

            paint.color = COLOR_TABLE_CREDIT_TOTAL_TINT
            canvas.drawRect(cCredit, y, cBal, y + totH, paint)

            paint.style = Paint.Style.STROKE
            paint.color = COLOR_TABLE_RULE
            paint.strokeWidth = 0.9f
            canvas.drawLine(MARGIN, y, RIGHT_EDGE, y, paint)
            canvas.drawLine(MARGIN, y + totH, RIGHT_EDGE, y + totH, paint)
            canvas.drawLine(MARGIN, y + totH + 2f, RIGHT_EDGE, y + totH + 2f, paint)

            paint.color = COLOR_TABLE_GRID
            paint.strokeWidth = 0.7f
            listOf(MARGIN, cDebit, cCredit, cBal, RIGHT_EDGE).forEach { vx ->
                canvas.drawLine(vx, y, vx, y + totH, paint)
            }
            paint.style = Paint.Style.FILL

            val baseline = y + 15.5f
            paint.color = COLOR_TEXT_DARK
            paint.textSize = 8.4f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("Grand Total", cDate + 8f, baseline, paint)

            paint.textAlign = Paint.Align.RIGHT
            paint.color = debitColor
            canvas.drawText(currencyFormatter.format(grandTotalDebit), cCredit - 8f, baseline, paint)
            paint.color = creditColor
            canvas.drawText(currencyFormatter.format(grandTotalCredit), cBal - 8f, baseline, paint)
            paint.textAlign = Paint.Align.LEFT

            drawTwoToneBalance(canvas, runningBalance, baseline)

            setCurrentY(y + totH + 10f)
        }

        return Triple(grandTotalDebit, grandTotalCredit, runningBalance)
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        paint: Paint,
        title: String,
        periodText: String,
        docId: String,
        accentColor: Int
    ): Float {
        paint.style = Paint.Style.FILL
        paint.color = COLOR_NAVY
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 32f, paint)
        paint.color = accentColor
        canvas.drawRect(0f, 32f, PAGE_WIDTH.toFloat(), 34f, paint)

        paint.color = Color.WHITE
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, MARGIN, 20f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.color = COLOR_TEXT_FAINT
        paint.textSize = 7.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("$periodText  •  Ref: $docId", RIGHT_EDGE, 20f, paint)
        paint.textAlign = Paint.Align.LEFT

        return 48f
    }

    private fun drawStandardFooter(
        canvas: Canvas,
        paint: Paint,
        leftText: String,
        docId: String,
        pageNum: Int
    ) {
        val lineY = PAGE_HEIGHT - 38f
        paint.style = Paint.Style.STROKE
        paint.color = COLOR_BORDER_LIGHT
        paint.strokeWidth = 0.8f
        canvas.drawLine(MARGIN, lineY, RIGHT_EDGE, lineY, paint)
        paint.style = Paint.Style.FILL

        paint.textSize = 7.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = COLOR_TEXT_MUTED
        canvas.drawText(leftText, MARGIN, lineY + 13f, paint)

        paint.color = COLOR_TEXT_FAINT
        paint.textSize = 6.8f
        canvas.drawText("Computer-generated offline ledger statement  •  No signature required", MARGIN, lineY + 23f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.color = COLOR_TEXT_BODY
        paint.textSize = 7.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Page $pageNum", RIGHT_EDGE, lineY + 13f, paint)

        paint.color = COLOR_TEXT_FAINT
        paint.textSize = 6.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(docId, RIGHT_EDGE, lineY + 23f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawKpiCard(
        canvas: Canvas,
        paint: Paint,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        accentColor: Int,
        label: String,
        value: String,
        valueColor: Int,
        subLabel: String? = null
    ) {
        val right = left + width
        val bottom = top + height

        drawRoundedBox(
            canvas = canvas,
            paint = paint,
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            radius = 6f,
            fillColor = COLOR_SURFACE_SUBTLE,
            strokeColor = COLOR_BORDER,
            strokeWidth = 0.7f
        )

        // Crisp colored top accent bar inset neatly within rounded corners
        paint.style = Paint.Style.FILL
        paint.color = accentColor
        canvas.drawRoundRect(
            RectF(left + 4f, top + 0.8f, right - 4f, top + 3.3f),
            1.5f,
            1.5f,
            paint
        )

        // Metric label
        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(label, left + 9f, top + 16f, paint)

        // Metric value
        paint.color = valueColor
        paint.textSize = 11.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(truncateText(value, paint, width - 16f), left + 9f, top + 33f, paint)

        if (!subLabel.isNullOrBlank()) {
            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 6.8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(truncateText(subLabel, paint, width - 16f), left + 9f, top + 45f, paint)
        }
    }

    private fun drawSectionHeader(
        canvas: Canvas,
        paint: Paint,
        title: String,
        badgeText: String?,
        y: Float
    ): Float {
        // Left accent pip
        paint.style = Paint.Style.FILL
        paint.color = COLOR_NAVY
        canvas.drawRect(MARGIN, y - 9f, MARGIN + 3f, y + 1.5f, paint)

        paint.color = COLOR_NAVY
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, MARGIN + 8f, y, paint)

        if (!badgeText.isNullOrBlank()) {
            paint.textSize = 7.2f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val tw = paint.measureText(badgeText)
            val pillRight = RIGHT_EDGE
            val pillLeft = pillRight - tw - 12f
            drawRoundedBox(
                canvas = canvas,
                paint = paint,
                left = pillLeft,
                top = y - 9.5f,
                right = pillRight,
                bottom = y + 2.5f,
                radius = 4f,
                fillColor = COLOR_SURFACE_BAND,
                strokeColor = COLOR_BORDER_LIGHT,
                strokeWidth = 0.6f
            )
            paint.color = COLOR_TEXT_BODY
            canvas.drawText(badgeText, pillLeft + 6f, y - 1f, paint)
        }

        return y + 9f
    }

    /**
     * Export complete financial ledger statement and/or people receivables schedule
     */
    fun exportReport(
        context: Context,
        reportPeriodTitle: String,
        dateRangeSubtitle: String,
        transactions: List<TransactionEntity>,
        peopleList: List<PersonWithDebts>,
        accounts: List<AccountEntity>,
        totalNetWorth: Double,
        currencySymbol: String = "₹",
        includeDebts: Boolean = true,
        includeTransactions: Boolean = true,
        action: ExportAction = ExportAction.SAVE_TO_DEVICE,
        accountHolderName: String = "",
        dateFormatPattern: String = "dd MMM yyyy"
    ): FileExportResult? {
        try {
            val pdfDocument = PdfDocument()
            var pageNumber = 1
            var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            val paint = Paint().apply { isAntiAlias = true }
            val currencyFormatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                maximumFractionDigits = 2
                minimumFractionDigits = 2
            }

            val safeDatePattern = dateFormatPattern.ifBlank { "dd MMM yyyy" }
            val timestampFormat = try {
                SimpleDateFormat("$safeDatePattern, hh:mm a", Locale.getDefault())
            } catch (_: Exception) {
                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            }
            val exportTimeStr = timestampFormat.format(Date())
            val docId = "STMT-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())
            val centeredHeaderTitle = if (accountHolderName.isNotBlank()) {
                "${accountHolderName.trim()} Statement"
            } else {
                reportPeriodTitle
            }

            var currentY = drawBrandLetterhead(
                canvas = canvas,
                paint = paint,
                subtitle = "PERSONAL FINANCIAL LEDGER STATEMENT",
                rightTopLabel = if (accountHolderName.isNotBlank()) "ACCOUNT HOLDER" else "STATEMENT TITLE",
                rightTopValue = centeredHeaderTitle,
                periodText = dateRangeSubtitle,
                generatedText = exportTimeStr,
                docId = docId,
                accentColor = COLOR_ACCENT_SKY,
                currencySymbol = currencySymbol
            )

            fun startNewPage() {
                drawStandardFooter(canvas, paint, "Paisa Financial Ledger Statement", docId, pageNumber)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                currentY = drawContinuationHeader(
                    canvas = canvas,
                    paint = paint,
                    title = "PAISA  •  FINANCIAL LEDGER STATEMENT (CONT.)",
                    periodText = dateRangeSubtitle,
                    docId = docId,
                    accentColor = COLOR_ACCENT_SKY
                )
            }

            fun ensureSpace(requiredHeight: Float, onNewPage: (() -> Unit)? = null) {
                if (currentY + requiredHeight > FOOTER_LIMIT_Y) {
                    startNewPage()
                    onNewPage?.invoke()
                }
            }

            // Compute statement financial aggregates
            val totalIncome = transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
            val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
            val totalPendingDebts = peopleList.sumOf { it.totalPending }
            val netCashFlow = totalIncome - totalExpense

            // 1. EXECUTIVE 4-CARD KPI SUMMARY STRIP
            val gap = 8f
            val cardW = (CONTENT_WIDTH - gap * 3) / 4f
            val cardH = 54f

            drawKpiCard(
                canvas = canvas,
                paint = paint,
                left = MARGIN,
                top = currentY,
                width = cardW,
                height = cardH,
                accentColor = COLOR_NAVY,
                label = "NET ASSETS",
                value = "$currencySymbol ${currencyFormatter.format(totalNetWorth)}",
                valueColor = COLOR_TEXT_DARK,
                subLabel = "${accounts.size} active ${if (accounts.size == 1) "account" else "accounts"}"
            )

            drawKpiCard(
                canvas = canvas,
                paint = paint,
                left = MARGIN + (cardW + gap),
                top = currentY,
                width = cardW,
                height = cardH,
                accentColor = COLOR_CREDIT,
                label = "TOTAL INCOME (CR)",
                value = "+$currencySymbol ${currencyFormatter.format(totalIncome)}",
                valueColor = COLOR_CREDIT,
                subLabel = "${transactions.count { it.type == TransactionType.INCOME.name }} credit entries"
            )

            drawKpiCard(
                canvas = canvas,
                paint = paint,
                left = MARGIN + (cardW + gap) * 2,
                top = currentY,
                width = cardW,
                height = cardH,
                accentColor = COLOR_DEBIT,
                label = "TOTAL EXPENSE (DR)",
                value = "-$currencySymbol ${currencyFormatter.format(totalExpense)}",
                valueColor = COLOR_DEBIT,
                subLabel = "${transactions.count { it.type == TransactionType.EXPENSE.name }} debit entries"
            )

            drawKpiCard(
                canvas = canvas,
                paint = paint,
                left = MARGIN + (cardW + gap) * 3,
                top = currentY,
                width = cardW,
                height = cardH,
                accentColor = COLOR_AMBER,
                label = "RECEIVABLES DUE",
                value = "$currencySymbol ${currencyFormatter.format(totalPendingDebts)}",
                valueColor = COLOR_AMBER,
                subLabel = "${peopleList.count { !it.isFullySettled }} open ${if (peopleList.count { !it.isFullySettled } == 1) "party" else "parties"}"
            )

            currentY += cardH + 10f

            // Compact Period Metadata Strip (Net Cash Flow • Currency • Scope)
            val stripH = 22f
            drawRoundedBox(
                canvas = canvas,
                paint = paint,
                left = MARGIN,
                top = currentY,
                right = RIGHT_EDGE,
                bottom = currentY + stripH,
                radius = 5f,
                fillColor = COLOR_SURFACE_BAND,
                strokeColor = COLOR_BORDER_LIGHT,
                strokeWidth = 0.6f
            )

            val netSign = if (netCashFlow > 0) "+" else if (netCashFlow < 0) "-" else ""
            paint.textSize = 7.6f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = COLOR_TEXT_BODY
            canvas.drawText("PERIOD NET CASH FLOW:", MARGIN + 10f, currentY + 14f, paint)

            paint.color = when {
                netCashFlow > 0 -> COLOR_CREDIT
                netCashFlow < 0 -> COLOR_DEBIT
                else -> COLOR_TEXT_DARK
            }
            canvas.drawText(
                "$netSign$currencySymbol ${currencyFormatter.format(abs(netCashFlow))}",
                MARGIN + 118f,
                currentY + 14f,
                paint
            )

            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.color = COLOR_TEXT_MUTED
            canvas.drawText(
                "Currency: INR ($currencySymbol)   |   Accounts: ${accounts.size}   |   Entries: ${transactions.size}",
                RIGHT_EDGE - 10f,
                currentY + 14f,
                paint
            )
            paint.textAlign = Paint.Align.LEFT

            currentY += stripH + 16f

            // 2. ACCOUNTS COVERED DIRECTORY (compact structured bar)
            if (accounts.isNotEmpty()) {
                ensureSpace(44f)
                currentY = drawSectionHeader(
                    canvas = canvas,
                    paint = paint,
                    title = "ACCOUNTS COVERED",
                    badgeText = "${accounts.size} ACTIVE",
                    y = currentY
                )

                val accSummaryText = accounts.joinToString("   •   ") { acc ->
                    "${acc.name} (${AccountType.fromString(acc.type).displayName})"
                }
                val boxH = 24f
                drawRoundedBox(
                    canvas = canvas,
                    paint = paint,
                    left = MARGIN,
                    top = currentY,
                    right = RIGHT_EDGE,
                    bottom = currentY + boxH,
                    radius = 5f,
                    fillColor = Color.WHITE,
                    strokeColor = COLOR_BORDER,
                    strokeWidth = 0.6f
                )
                paint.textSize = 7.8f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.color = COLOR_TEXT_BODY
                canvas.drawText(truncateText(accSummaryText, paint, CONTENT_WIDTH - 20f), MARGIN + 10f, currentY + 15f, paint)

                currentY += boxH + 16f
            }

            // 3. PEOPLE LEDGER / RECEIVABLES & PAYABLES SCHEDULE
            if (includeDebts && peopleList.isNotEmpty()) {
                val pCol1 = MARGIN             // Party Name (160)
                val pCol2 = MARGIN + 160f      // You Gave (100)
                val pCol3 = MARGIN + 260f      // You Got (100)
                val pCol4 = MARGIN + 360f      // Balance (95)
                val pCol5 = MARGIN + 455f      // Status (68)

                fun drawPeopleTableHeader() {
                    val hdrH = 22f
                    paint.style = Paint.Style.FILL
                    paint.color = COLOR_NAVY
                    canvas.drawRect(MARGIN, currentY, RIGHT_EDGE, currentY + hdrH, paint)

                    paint.color = Color.WHITE
                    paint.textSize = 7.4f
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    canvas.drawText("PARTY NAME", pCol1 + 8f, currentY + 14f, paint)

                    paint.textAlign = Paint.Align.RIGHT
                    canvas.drawText("YOU GAVE ($currencySymbol)", pCol3 - 8f, currentY + 14f, paint)
                    canvas.drawText("YOU GOT ($currencySymbol)", pCol4 - 8f, currentY + 14f, paint)
                    canvas.drawText("PENDING ($currencySymbol)", pCol5 - 8f, currentY + 14f, paint)

                    paint.textAlign = Paint.Align.CENTER
                    canvas.drawText("STATUS", pCol5 + 34f, currentY + 14f, paint)
                    paint.textAlign = Paint.Align.LEFT

                    currentY += hdrH
                }

                ensureSpace(64f)
                currentY = drawSectionHeader(
                    canvas = canvas,
                    paint = paint,
                    title = "PEOPLE LEDGER SCHEDULE",
                    badgeText = "${peopleList.size} ${if (peopleList.size == 1) "PARTY" else "PARTIES"}",
                    y = currentY
                )
                drawPeopleTableHeader()

                val rowH = 22f
                peopleList.forEachIndexed { idx, person ->
                    ensureSpace(rowH + 6f) { drawPeopleTableHeader() }

                    paint.style = Paint.Style.FILL
                    paint.color = if (idx % 2 == 0) Color.WHITE else COLOR_SURFACE_SUBTLE
                    canvas.drawRect(MARGIN, currentY, RIGHT_EDGE, currentY + rowH, paint)

                    // Outer & vertical subtle borders
                    paint.style = Paint.Style.STROKE
                    paint.color = COLOR_BORDER_LIGHT
                    paint.strokeWidth = 0.5f
                    canvas.drawLine(MARGIN, currentY + rowH, RIGHT_EDGE, currentY + rowH, paint)
                    canvas.drawLine(MARGIN, currentY, MARGIN, currentY + rowH, paint)
                    canvas.drawLine(RIGHT_EDGE, currentY, RIGHT_EDGE, currentY + rowH, paint)
                    listOf(pCol2, pCol3, pCol4, pCol5).forEach { vx ->
                        canvas.drawLine(vx, currentY, vx, currentY + rowH, paint)
                    }
                    paint.style = Paint.Style.FILL

                    // Name
                    paint.textSize = 8.2f
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    paint.color = COLOR_TEXT_DARK
                    canvas.drawText(truncateText(person.personName, paint, 146f), pCol1 + 8f, currentY + 14f, paint)

                    // Gave / Got / Pending
                    paint.textAlign = Paint.Align.RIGHT
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    paint.color = COLOR_TEXT_BODY
                    canvas.drawText(currencyFormatter.format(person.totalLent), pCol3 - 8f, currentY + 14f, paint)
                    canvas.drawText(currencyFormatter.format(person.totalGot), pCol4 - 8f, currentY + 14f, paint)

                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    paint.color = when {
                        person.isFullySettled -> COLOR_CREDIT
                        person.netBalance >= 0 -> COLOR_AMBER
                        else -> COLOR_ACCENT_SKY
                    }
                    canvas.drawText(currencyFormatter.format(person.totalPending), pCol5 - 8f, currentY + 14f, paint)

                    // Status Pill Badge
                    val pillBg = when {
                        person.isFullySettled -> COLOR_CREDIT_BG
                        person.netBalance >= 0 -> COLOR_AMBER_BG
                        else -> COLOR_SKY_BG
                    }
                    val pillFg = when {
                        person.isFullySettled -> COLOR_CREDIT
                        person.netBalance >= 0 -> COLOR_AMBER
                        else -> COLOR_ACCENT_SKY
                    }
                    val pillLabel = when {
                        person.isFullySettled -> "SETTLED"
                        person.netBalance >= 0 -> "GET"
                        else -> "GIVE"
                    }
                    drawRoundedBox(
                        canvas = canvas,
                        paint = paint,
                        left = pCol5 + 8f,
                        top = currentY + 4.5f,
                        right = RIGHT_EDGE - 8f,
                        bottom = currentY + rowH - 4.5f,
                        radius = 3.5f,
                        fillColor = pillBg
                    )
                    paint.textAlign = Paint.Align.CENTER
                    paint.color = pillFg
                    paint.textSize = 6.6f
                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    canvas.drawText(pillLabel, pCol5 + 34f, currentY + 13.5f, paint)
                    paint.textAlign = Paint.Align.LEFT

                    currentY += rowH
                }

                // People Totals Row with Accounting Double Underline
                ensureSpace(26f)
                val totH = 22f
                paint.style = Paint.Style.FILL
                paint.color = COLOR_SURFACE_BAND
                canvas.drawRect(MARGIN, currentY, RIGHT_EDGE, currentY + totH, paint)

                paint.style = Paint.Style.STROKE
                paint.color = COLOR_BORDER
                paint.strokeWidth = 0.8f
                canvas.drawLine(MARGIN, currentY, RIGHT_EDGE, currentY, paint)
                canvas.drawLine(MARGIN, currentY + totH, RIGHT_EDGE, currentY + totH, paint)
                canvas.drawLine(MARGIN, currentY + totH + 2f, RIGHT_EDGE, currentY + totH + 2f, paint)
                canvas.drawLine(MARGIN, currentY, MARGIN, currentY + totH, paint)
                canvas.drawLine(RIGHT_EDGE, currentY, RIGHT_EDGE, currentY + totH, paint)
                listOf(pCol2, pCol3, pCol4, pCol5).forEach { vx ->
                    canvas.drawLine(vx, currentY, vx, currentY + totH, paint)
                }
                paint.style = Paint.Style.FILL

                paint.textSize = 8f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = COLOR_NAVY
                canvas.drawText("SCHEDULE TOTALS", pCol1 + 8f, currentY + 14f, paint)

                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText(currencyFormatter.format(peopleList.sumOf { it.totalLent }), pCol3 - 8f, currentY + 14f, paint)
                canvas.drawText(currencyFormatter.format(peopleList.sumOf { it.totalGot }), pCol4 - 8f, currentY + 14f, paint)
                paint.color = COLOR_AMBER
                canvas.drawText(currencyFormatter.format(totalPendingDebts), pCol5 - 8f, currentY + 14f, paint)
                paint.textAlign = Paint.Align.LEFT

                currentY += totH + 18f
            }

            // 4. MONTHLY-GROUPED ACCOUNTING TRANSACTION LEDGER
            if (includeTransactions) {
                val ledgerEntries = transactions.map { tx ->
                    val txType = TransactionType.fromString(tx.type)
                    val isGotFromPerson = txType == TransactionType.LENT &&
                        tx.category.equals("Got from Person", ignoreCase = true)
                    val isCredit = txType == TransactionType.INCOME || isGotFromPerson
                    val accountName = accounts.firstOrNull { it.id == tx.accountId }?.name ?: "Account"
                    val mainTitle = when (txType) {
                        TransactionType.LENT -> tx.personName?.takeIf { it.isNotBlank() } ?: "Person"
                        TransactionType.TRANSFER -> "Transfer"
                        else -> tx.category
                    }
                    val detailParts = buildList {
                        add(mainTitle)
                        add(accountName)
                        if (tx.note.isNotBlank()) add(tx.note)
                    }.joinToString(" • ")

                    LedgerRowEntry(
                        timestamp = tx.timestamp,
                        subtitle = detailParts,
                        amount = tx.amount,
                        isCredit = isCredit
                    )
                }

                drawMonthlyLedgerTable(
                    entries = ledgerEntries,
                    openingBalance = 0.0,
                    currencyFormatter = currencyFormatter,
                    emptyMessage = "No ledger transactions recorded during this period.",
                    paint = paint,
                    getCanvas = { canvas },
                    getCurrentY = { currentY },
                    setCurrentY = { currentY = it },
                    ensureSpace = { req, onNew -> ensureSpace(req, onNew) },
                    dateFormatPattern = safeDatePattern,
                    debitColor = COLOR_DEBIT,
                    creditColor = COLOR_CREDIT
                )
            }

            drawStandardFooter(canvas, paint, "Paisa Financial Ledger Statement", docId, pageNumber)
            pdfDocument.finishPage(page)

            return processPdfDocument(
                context = context,
                pdfDocument = pdfDocument,
                prefix = "Paisa_${reportPeriodTitle.replace("\\s+".toRegex(), "_")}",
                subject = "Paisa Financial Statement ($reportPeriodTitle)",
                bodyText = "Financial ledger statement from Paisa ($dateRangeSubtitle).",
                action = action
            )
        } catch (e: Exception) {
            e.printStackTrace()
            showToastOnMain(context, "Error generating PDF: ${e.message}", Toast.LENGTH_LONG)
            return null
        }
    }

    fun exportAndShareReport(
        context: Context,
        reportPeriodTitle: String,
        dateRangeSubtitle: String,
        transactions: List<TransactionEntity>,
        peopleList: List<PersonWithDebts>,
        accounts: List<AccountEntity>,
        totalNetWorth: Double,
        currencySymbol: String = "₹",
        includeDebts: Boolean = true,
        includeTransactions: Boolean = true
    ): FileExportResult? {
        return exportReport(
            context = context,
            reportPeriodTitle = reportPeriodTitle,
            dateRangeSubtitle = dateRangeSubtitle,
            transactions = transactions,
            peopleList = peopleList,
            accounts = accounts,
            totalNetWorth = totalNetWorth,
            currencySymbol = currencySymbol,
            includeDebts = includeDebts,
            includeTransactions = includeTransactions,
            action = ExportAction.SHARE
        )
    }

    /**
     * Export individual party Statement of Account with Dr/Cr & Running Balance
     */
    fun exportPersonReport(
        context: Context,
        person: PersonWithDebts,
        accounts: List<AccountEntity>,
        dateRangeSubtitle: String,
        currencySymbol: String = "₹",
        filteredTransactions: List<TransactionEntity> = person.transactions,
        action: ExportAction = ExportAction.SAVE_TO_DEVICE,
        dateFormatPattern: String = "dd MMM yyyy"
    ): FileExportResult? {
        try {
            val pdfDocument = PdfDocument()
            var pageNumber = 1
            var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas

            val paint = Paint().apply { isAntiAlias = true }
            val currencyFormatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                maximumFractionDigits = 2
                minimumFractionDigits = 2
            }

            val safeDatePattern = dateFormatPattern.ifBlank { "dd MMM yyyy" }
            val timestampFormat = try {
                SimpleDateFormat("$safeDatePattern, hh:mm a", Locale.getDefault())
            } catch (_: Exception) {
                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            }
            val exportTimeStr = timestampFormat.format(Date())
            val docId = "PARTY-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.getDefault()).format(Date())

            var currentY = drawBrandLetterhead(
                canvas = canvas,
                paint = paint,
                subtitle = "PARTY LEDGER  •  STATEMENT OF ACCOUNT",
                rightTopLabel = "ACCOUNT HOLDER",
                rightTopValue = "${person.personName} Statement",
                periodText = dateRangeSubtitle,
                generatedText = exportTimeStr,
                docId = docId,
                accentColor = COLOR_ACCENT_SKY,
                currencySymbol = currencySymbol
            )

            fun startNewPage() {
                drawStandardFooter(canvas, paint, "Paisa Party Statement  •  ${person.personName}", docId, pageNumber)
                pdfDocument.finishPage(page)
                pageNumber++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                currentY = drawContinuationHeader(
                    canvas = canvas,
                    paint = paint,
                    title = "PARTY STATEMENT  •  ${person.personName.uppercase(Locale.getDefault())} (CONT.)",
                    periodText = dateRangeSubtitle,
                    docId = docId,
                    accentColor = COLOR_ACCENT_SKY
                )
            }

            fun ensureSpace(requiredHeight: Float, onNewPage: (() -> Unit)? = null) {
                if (currentY + requiredHeight > FOOTER_LIMIT_Y) {
                    startNewPage()
                    onNewPage?.invoke()
                }
            }

            // Sort chronologically so running balance progresses accurately top-to-bottom
            val chronologicalEntries = filteredTransactions.sortedBy { it.timestamp }
            val periodGave = chronologicalEntries
                .filter { !it.category.equals("Got from Person", ignoreCase = true) }
                .sumOf { it.amount }
            val periodGot = chronologicalEntries
                .filter { it.category.equals("Got from Person", ignoreCase = true) }
                .sumOf { it.amount }

            // 1. 4-CARD PARTY ACCOUNT SUMMARY
            val gap = 8f
            val cardW = (CONTENT_WIDTH - gap * 3) / 4f
            val cardH = 54f

            drawKpiCard(
                canvas = canvas,
                paint = paint,
                left = MARGIN,
                top = currentY,
                width = cardW,
                height = cardH,
                accentColor = COLOR_AMBER,
                label = "TOTAL YOU GAVE (DR)",
                value = "$currencySymbol ${currencyFormatter.format(person.totalLent)}",
                valueColor = COLOR_AMBER,
                subLabel = "Debit disbursements"
            )

            drawKpiCard(
                canvas = canvas,
                paint = paint,
                left = MARGIN + (cardW + gap),
                top = currentY,
                width = cardW,
                height = cardH,
                accentColor = COLOR_CREDIT,
                label = "TOTAL YOU GOT (CR)",
                value = "$currencySymbol ${currencyFormatter.format(person.totalGot)}",
                valueColor = COLOR_CREDIT,
                subLabel = "Credit receipts"
            )

            val netLabel = when {
                person.isFullySettled -> "All Settled"
                person.netBalance >= 0 -> "You'll Get (Dr)"
                else -> "You'll Give (Cr)"
            }
            val netColor = when {
                person.isFullySettled -> COLOR_CREDIT
                person.netBalance >= 0 -> COLOR_AMBER
                else -> COLOR_ACCENT_SKY
            }
            drawKpiCard(
                canvas = canvas,
                paint = paint,
                left = MARGIN + (cardW + gap) * 2,
                top = currentY,
                width = cardW,
                height = cardH,
                accentColor = netColor,
                label = "NET BALANCE",
                value = "$currencySymbol ${currencyFormatter.format(person.totalPending)}",
                valueColor = netColor,
                subLabel = netLabel
            )

            drawKpiCard(
                canvas = canvas,
                paint = paint,
                left = MARGIN + (cardW + gap) * 3,
                top = currentY,
                width = cardW,
                height = cardH,
                accentColor = COLOR_NAVY,
                label = "ACCOUNT STATUS",
                value = if (person.isFullySettled) "Settled" else "Pending",
                valueColor = if (person.isFullySettled) COLOR_CREDIT else COLOR_AMBER,
                subLabel = "${chronologicalEntries.size} ${if (chronologicalEntries.size == 1) "entry" else "entries"} in period"
            )

            currentY += cardH + 16f

            // 2. MONTHLY-GROUPED PARTY STATEMENT TABLE WITH OPENING & RUNNING BALANCE
            val firstFilteredTs = chronologicalEntries.firstOrNull()?.timestamp
            val partyOpeningBalance = if (firstFilteredTs != null) {
                person.transactions
                    .filter { it.timestamp < firstFilteredTs }
                    .sumOf { tx ->
                        if (tx.category.equals("Got from Person", ignoreCase = true)) -tx.amount else tx.amount
                    }
            } else {
                0.0
            }

            val partyLedgerEntries = chronologicalEntries.map { tx ->
                val isGot = tx.category.equals("Got from Person", ignoreCase = true)
                val accountName = accounts.firstOrNull { it.id == tx.accountId }?.name
                val subtitle = buildList {
                    if (tx.note.isNotBlank()) add(tx.note)
                    if (!accountName.isNullOrBlank()) add(accountName)
                }.joinToString(" • ").ifBlank { null }

                LedgerRowEntry(
                    timestamp = tx.timestamp,
                    subtitle = subtitle,
                    amount = tx.amount,
                    isCredit = isGot
                )
            }

            drawMonthlyLedgerTable(
                entries = partyLedgerEntries,
                openingBalance = partyOpeningBalance,
                currencyFormatter = currencyFormatter,
                emptyMessage = "No ledger entries recorded for ${person.personName} in this period.",
                paint = paint,
                getCanvas = { canvas },
                getCurrentY = { currentY },
                setCurrentY = { currentY = it },
                ensureSpace = { req, onNew -> ensureSpace(req, onNew) },
                dateFormatPattern = safeDatePattern,
                debitColor = COLOR_AMBER,
                creditColor = COLOR_CREDIT
            )

            drawStandardFooter(canvas, paint, "Paisa Party Statement  •  ${person.personName}", docId, pageNumber)
            pdfDocument.finishPage(page)

            val safePerson = person.personName.replace("\\s+".toRegex(), "_").replace("[^a-zA-Z0-9_]".toRegex(), "")
            return processPdfDocument(
                context = context,
                pdfDocument = pdfDocument,
                prefix = "Paisa_Statement_${safePerson}",
                subject = "Paisa Statement - ${person.personName}",
                bodyText = "Party ledger statement of account for ${person.personName} ($dateRangeSubtitle).",
                action = action
            )
        } catch (e: Exception) {
            e.printStackTrace()
            showToastOnMain(context, "Error generating person PDF: ${e.message}", Toast.LENGTH_LONG)
            return null
        }
    }

    fun exportAndSharePersonReport(
        context: Context,
        person: PersonWithDebts,
        accounts: List<AccountEntity>,
        dateRangeSubtitle: String,
        currencySymbol: String = "₹",
        filteredTransactions: List<TransactionEntity> = person.transactions
    ): FileExportResult? {
        return exportPersonReport(
            context = context,
            person = person,
            accounts = accounts,
            dateRangeSubtitle = dateRangeSubtitle,
            currencySymbol = currencySymbol,
            filteredTransactions = filteredTransactions,
            action = ExportAction.SHARE
        )
    }

    private fun processPdfDocument(
        context: Context,
        pdfDocument: PdfDocument,
        prefix: String,
        subject: String,
        bodyText: String,
        action: ExportAction
    ): FileExportResult? {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        reportsDir.listFiles()?.forEach { oldFile ->
            if (System.currentTimeMillis() - oldFile.lastModified() > 24 * 60 * 60 * 1000) {
                oldFile.delete()
            }
        }

        val fileTimestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val cleanPrefix = prefix.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val fileName = "${cleanPrefix}_$fileTimestamp.pdf"
        val localFile = File(reportsDir, fileName)

        val outputStream = FileOutputStream(localFile)
        pdfDocument.writeTo(outputStream)
        outputStream.flush()
        outputStream.close()
        pdfDocument.close()

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            localFile
        )

        var savedToDownloads = false

        // Always persistently save to Device Downloads/Paisa
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Paisa")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val collectionUri = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val itemUri = resolver.insert(collectionUri, contentValues)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        FileInputStream(localFile).use { input ->
                            input.copyTo(out)
                        }
                        out.flush()
                    }
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(itemUri, contentValues, null, null)
                    savedToDownloads = true
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        if (!savedToDownloads) {
            try {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val paisaDir = File(downloadsDir, "Paisa").apply { mkdirs() }
                val publicFile = File(paisaDir, fileName)
                FileOutputStream(publicFile).use { out ->
                    FileInputStream(localFile).use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(publicFile.absolutePath),
                    arrayOf("application/pdf"),
                    null
                )
                savedToDownloads = true
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val result = FileExportResult(
            uri = contentUri,
            fileName = fileName,
            isSavedToDownloads = savedToDownloads,
            localFile = localFile
        )

        when (action) {
            ExportAction.SAVE_TO_DEVICE -> {
                val locationMsg = if (savedToDownloads) "Saved to Downloads/Paisa: $fileName" else "Saved: $fileName"
                showToastOnMain(context, locationMsg, Toast.LENGTH_LONG)
            }
            ExportAction.SHARE -> {
                sharePdf(context, result, subject, bodyText)
            }
        }

        return result
    }

    /**
     * Launch PDF Viewer on the device to inspect the newly saved document
     */
    fun viewPdf(context: Context, result: FileExportResult) {
        runOnMain {
            try {
                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(result.uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(viewIntent, "Open PDF Statement").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } catch (e: Exception) {
                Toast.makeText(context.applicationContext, "No PDF viewer app found on device", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Share PDF statement with other applications (WhatsApp, Drive, Email, etc.)
     */
    fun sharePdf(
        context: Context,
        result: FileExportResult,
        subject: String = "Paisa Financial Statement",
        bodyText: String = "Financial statement from Paisa."
    ) {
        runOnMain {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, result.uri)
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, bodyText)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Share Statement (PDF)").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } catch (e: Exception) {
                Toast.makeText(context.applicationContext, "Error sharing PDF: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            Handler(Looper.getMainLooper()).post(block)
        }
    }

    private fun showToastOnMain(context: Context, message: String, duration: Int) {
        val appContext = context.applicationContext
        runOnMain {
            Toast.makeText(appContext, message, duration).show()
        }
    }
}
