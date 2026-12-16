package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReceiptImageData(
    val typeLabel: String,
    val formattedAmount: String,
    val isMoneyIn: Boolean,
    val statusLabel: String,
    val statusAccentColor: Int,
    val description: String,
    val counterparty: String,
    val railLabel: String,
    val dateLabel: String,
    val reference: String
)

data class SavedReceiptImage(
    val displayName: String,
    val uri: Uri?,
    val savedLocationLabel: String = "Pictures/IsabiCare"
)

object ReceiptImageExporter {

    private const val WIDTH = 1080
    private const val HEIGHT = 1560

    // Crisp flat palette (no gradients)
    private const val PAGE_BG = 0xFFF1F5F9.toInt()
    private const val CARD_BG = 0xFFFFFFFF.toInt()
    private const val CARD_BORDER = 0xFFE2E8F0.toInt()
    private const val DIVIDER_COLOR = 0xFFF1F5F9.toInt()
    private const val PERFORATION_COLOR = 0xFFCBD5E1.toInt()
    private const val REF_BOX_BG = 0xFFF8FAFC.toInt()
    private const val RAIL_PILL_BG = 0xFFF1F5F9.toInt()
    private const val BRAND_NAVY = 0xFF0F172A.toInt()
    private const val TEXT_PRIMARY = 0xFF0F172A.toInt()
    private const val TEXT_SECONDARY = 0xFF64748B.toInt()
    private const val TEXT_MUTED = 0xFF94A3B8.toInt()
    private const val SUCCESS_GREEN = 0xFF16A34A.toInt()

    suspend fun saveReceiptPng(
        context: Context,
        data: ReceiptImageData
    ): Result<SavedReceiptImage> = withContext(Dispatchers.IO) {
        val bitmap = renderReceiptBitmap(data)
        try {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeRef = data.reference.filter { it.isLetterOrDigit() }.takeLast(8).ifBlank { "TX" }
            val fileName = "IsabiCare_Receipt_${safeRef}_$timestamp.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/IsabiCare")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext Result.failure(IllegalStateException("Could not create receipt image in gallery."))

                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            throw IllegalStateException("Failed to encode receipt PNG.")
                        }
                    } ?: throw IllegalStateException("Could not open gallery stream for writing.")

                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    Result.success(
                        SavedReceiptImage(
                            displayName = fileName,
                            uri = uri,
                            savedLocationLabel = "Pictures/IsabiCare"
                        )
                    )
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    Result.failure(e)
                }
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: throw IllegalStateException("External storage is currently unavailable.")
                val dir = File(baseDir, "IsabiCare").apply { mkdirs() }
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        throw IllegalStateException("Failed to encode receipt PNG.")
                    }
                }
                val contentUri = runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                }.getOrNull()
                Result.success(
                    SavedReceiptImage(
                        displayName = fileName,
                        uri = contentUri,
                        savedLocationLabel = "App Receipts folder"
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            bitmap.recycle()
        }
    }

    private fun renderReceiptBitmap(data: ReceiptImageData): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(PAGE_BG)

        val outerMarginX = 56f
        val cardTop = 64f
        val cardBottom = HEIGHT - 72f
        val cardRadius = 44f
        val cardRect = RectF(outerMarginX, cardTop, WIDTH - outerMarginX, cardBottom)
        val innerPadX = 56f
        val leftX = cardRect.left + innerPadX
        val rightX = cardRect.right - innerPadX
        val centerX = WIDTH / 2f

        // Crisp white ticket card with subtle hairline border (flat, no gradient)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CARD_BG
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CARD_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardFillPaint)
        canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardBorderPaint)

        // 1. Minimal Brand Masthead (Left: Emblem + Brand, Right: Rail Pill)
        val mastheadCenterY = cardTop + 86f
        drawBrandShieldBadge(canvas, leftX, mastheadCenterY - 34f, 68f)

        val brandNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_PRIMARY
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val brandTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_SECONDARY
            textSize = 21f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("IsabiCare", leftX + 86f, mastheadCenterY - 4f, brandNamePaint)
        canvas.drawText("TRANSACTION RECEIPT", leftX + 86f, mastheadCenterY + 26f, brandTagPaint)

        // Right-aligned Network / Rail Pill
        val railBadgeText = if (data.railLabel.contains("Solana", ignoreCase = true)) "Solana Mainnet" else "NGN Wallet"
        val railPillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_PRIMARY
            textSize = 23f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val railPillW = railPillTextPaint.measureText(railBadgeText) + 48f
        val railPillH = 50f
        val railPillRect = RectF(
            rightX - railPillW,
            mastheadCenterY - railPillH / 2f,
            rightX,
            mastheadCenterY + railPillH / 2f
        )
        val railPillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = RAIL_PILL_BG
            style = Paint.Style.FILL
        }
        val railPillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CARD_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(railPillRect, 999f, 999f, railPillBgPaint)
        canvas.drawRoundRect(railPillRect, 999f, 999f, railPillBorderPaint)
        canvas.drawText(railBadgeText, railPillRect.centerX(), railPillRect.centerY() + 8f, railPillTextPaint)

        // Masthead Hairline Divider
        val mastheadBottomY = cardTop + 160f
        val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DIVIDER_COLOR
            strokeWidth = 2.5f
        }
        canvas.drawLine(leftX, mastheadBottomY, rightX, mastheadBottomY, hairlinePaint)

        // 2. Hero Status Emblem + Amount Section (Clean Solid White, No Gradient)
        val statusColor = data.statusAccentColor
        val normalizedStatus = data.statusLabel.trim().lowercase(Locale.US)
        val emblemCenterY = mastheadBottomY + 102f

        // Layered flat circular halo
        val outerHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(28, Color.red(statusColor), Color.green(statusColor), Color.blue(statusColor))
            style = Paint.Style.FILL
        }
        val innerCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(centerX, emblemCenterY, 56f, outerHaloPaint)
        canvas.drawCircle(centerX, emblemCenterY, 40f, innerCirclePaint)
        drawStatusGlyph(canvas, centerX, emblemCenterY, normalizedStatus)

        // Transaction Type Label
        val typePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_SECONDARY
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        var cursorY = emblemCenterY + 102f
        canvas.drawText(data.typeLabel, centerX, cursorY, typePaint)

        // Bold Auto-Scaled Amount
        cursorY += 86f
        val maxAmountWidth = (rightX - leftX) - 24f
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (data.isMoneyIn) SUCCESS_GREEN else TEXT_PRIMARY
            textSize = 74f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        while (amountPaint.textSize > 42f && amountPaint.measureText(data.formattedAmount) > maxAmountWidth) {
            amountPaint.textSize -= 2f
        }
        canvas.drawText(data.formattedAmount, centerX, cursorY, amountPaint)

        // Status Capsule Pill with Dot & Border
        cursorY += 54f
        val statusTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val statusTextWidth = statusTextPaint.measureText(data.statusLabel)
        val dotRadius = 7f
        val dotGap = 16f
        val pillInnerW = (dotRadius * 2f) + dotGap + statusTextWidth
        val pillW = pillInnerW + 58f
        val pillH = 54f
        val pillRect = RectF(
            centerX - pillW / 2f,
            cursorY - 36f,
            centerX + pillW / 2f,
            cursorY - 36f + pillH
        )
        val pillFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, Color.red(statusColor), Color.green(statusColor), Color.blue(statusColor))
            style = Paint.Style.FILL
        }
        val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(85, Color.red(statusColor), Color.green(statusColor), Color.blue(statusColor))
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(pillRect, 999f, 999f, pillFillPaint)
        canvas.drawRoundRect(pillRect, 999f, 999f, pillStrokePaint)

        val contentStartX = centerX - pillInnerW / 2f
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(contentStartX + dotRadius, pillRect.centerY(), dotRadius, dotPaint)
        canvas.drawText(
            data.statusLabel,
            contentStartX + (dotRadius * 2f) + dotGap,
            pillRect.centerY() + 9f,
            statusTextPaint
        )

        // 3. Carved Ticket Tear Perforation Divider
        val perforationY = pillRect.bottom + 56f
        val notchRadius = 24f
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PERFORATION_COLOR
            strokeWidth = 3f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(16f, 14f), 0f)
        }
        canvas.drawLine(
            cardRect.left + notchRadius + 20f,
            perforationY,
            cardRect.right - notchRadius - 20f,
            perforationY,
            dashPaint
        )

        val notchFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PAGE_BG
            style = Paint.Style.FILL
        }
        // Left carved cutout + matching border arc
        canvas.drawCircle(cardRect.left, perforationY, notchRadius, notchFillPaint)
        canvas.drawArc(
            RectF(
                cardRect.left - notchRadius,
                perforationY - notchRadius,
                cardRect.left + notchRadius,
                perforationY + notchRadius
            ),
            -90f,
            180f,
            false,
            cardBorderPaint
        )
        // Right carved cutout + matching border arc
        canvas.drawCircle(cardRect.right, perforationY, notchRadius, notchFillPaint)
        canvas.drawArc(
            RectF(
                cardRect.right - notchRadius,
                perforationY - notchRadius,
                cardRect.right + notchRadius,
                perforationY + notchRadius
            ),
            90f,
            180f,
            false,
            cardBorderPaint
        )

        // 4. Structured Metadata Ledger
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_SECONDARY
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_PRIMARY
            textSize = 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        val cleanCounterparty = data.counterparty.trim().let { cp ->
            if (cp.length > 26 && !cp.contains(' ')) {
                "${cp.take(10)}…${cp.takeLast(8)}"
            } else {
                cp.ifBlank { "IsabiCare Wallet" }
            }
        }

        val rows = listOf(
            "Description" to data.description.ifBlank { data.typeLabel },
            "Counterparty" to cleanCounterparty,
            "Network / Rail" to data.railLabel,
            "Date & Time" to data.dateLabel
        )

        cursorY = perforationY + 72f
        val maxValWidth = (rightX - leftX) * 0.60f

        rows.forEachIndexed { idx, (label, rawValue) ->
            canvas.drawText(label, leftX, cursorY, labelPaint)
            val lines = wrapText(rawValue.ifBlank { "N/A" }, valuePaint, maxValWidth, maxLines = 2)
            lines.forEachIndexed { lineIdx, lineText ->
                canvas.drawText(lineText, rightX, cursorY + (lineIdx * 36f), valuePaint)
            }
            cursorY += if (lines.size > 1) 88f else 58f
            if (idx < rows.lastIndex) {
                canvas.drawLine(leftX, cursorY - 22f, rightX, cursorY - 22f, hairlinePaint)
                cursorY += 28f
            }
        }

        // 5. Dedicated Transaction Reference Box
        val refBoxTop = cursorY + 12f
        val refTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_SECONDARY
            textSize = 21f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val refValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_PRIMARY
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val refMaxWidth = (rightX - leftX) - 64f
        val refLines = wrapText(data.reference.ifBlank { "N/A" }, refValuePaint, refMaxWidth, maxLines = 2)
        val refBoxHeight = if (refLines.size > 1) 144f else 110f
        val refBoxRect = RectF(leftX, refBoxTop, rightX, refBoxTop + refBoxHeight)

        val refBoxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = REF_BOX_BG
            style = Paint.Style.FILL
        }
        val refBoxBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CARD_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(refBoxRect, 24f, 24f, refBoxBgPaint)
        canvas.drawRoundRect(refBoxRect, 24f, 24f, refBoxBorderPaint)

        canvas.drawText("TRANSACTION REFERENCE", leftX + 32f, refBoxTop + 42f, refTitlePaint)
        refLines.forEachIndexed { lineIdx, lineText ->
            canvas.drawText(lineText, leftX + 32f, refBoxTop + 82f + (lineIdx * 34f), refValuePaint)
        }

        // 6. Verified Footer
        val footerCenterY = cardBottom - 68f
        val verifiedText = "Verified by IsabiCare Wallet"
        val verifiedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_SECONDARY
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val verifiedW = verifiedPaint.measureText(verifiedText)
        val badgeSize = 26f
        val totalFooterW = badgeSize + 12f + verifiedW
        val footerStartX = centerX - totalFooterW / 2f

        val checkCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SUCCESS_GREEN
            style = Paint.Style.FILL
        }
        val checkCx = footerStartX + badgeSize / 2f
        val checkCy = footerCenterY - 8f
        canvas.drawCircle(checkCx, checkCy, badgeSize / 2f, checkCirclePaint)
        val miniCheckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val miniCheckPath = Path().apply {
            moveTo(checkCx - 5.5f, checkCy + 0.5f)
            lineTo(checkCx - 1.5f, checkCy + 4.5f)
            lineTo(checkCx + 6f, checkCy - 4f)
        }
        canvas.drawPath(miniCheckPath, miniCheckPaint)
        canvas.drawText(verifiedText, footerStartX + badgeSize + 12f, footerCenterY, verifiedPaint)

        val subFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_MUTED
            textSize = 21f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("care.isabi.cloud", centerX, footerCenterY + 34f, subFooterPaint)

        return bitmap
    }

    private fun drawBrandShieldBadge(canvas: Canvas, left: Float, top: Float, size: Float) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_NAVY
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), 18f, 18f, bgPaint)

        // Crisp medical/care plus emblem inside badge
        val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cx = left + size / 2f
        val cy = top + size / 2f
        val armLen = size * 0.48f
        val armThick = size * 0.16f
        canvas.drawRoundRect(
            RectF(cx - armThick / 2f, cy - armLen / 2f, cx + armThick / 2f, cy + armLen / 2f),
            4f,
            4f,
            crossPaint
        )
        canvas.drawRoundRect(
            RectF(cx - armLen / 2f, cy - armThick / 2f, cx + armLen / 2f, cy + armThick / 2f),
            4f,
            4f,
            crossPaint
        )
    }

    private fun drawStatusGlyph(canvas: Canvas, cx: Float, cy: Float, normalizedStatus: String) {
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 6.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        when (normalizedStatus) {
            "completed", "successful", "success", "finalized" -> {
                val path = Path().apply {
                    moveTo(cx - 15f, cy + 1f)
                    lineTo(cx - 4f, cy + 12f)
                    lineTo(cx + 16f, cy - 11f)
                }
                canvas.drawPath(path, glyphPaint)
            }
            "pending", "processing" -> {
                canvas.drawLine(cx, cy - 13f, cx, cy + 2f, glyphPaint)
                canvas.drawLine(cx, cy + 2f, cx + 11f, cy + 8f, glyphPaint)
            }
            else -> {
                canvas.drawLine(cx, cy - 14f, cx, cy + 3f, glyphPaint)
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, cy + 14f, 4f, dotPaint)
            }
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val result = mutableListOf<String>()
        var remaining = text.trim()
        while (remaining.isNotEmpty() && result.size < maxLines) {
            if (result.size == maxLines - 1) {
                var candidate = remaining
                while (candidate.length > 3 && paint.measureText("$candidate…") > maxWidth) {
                    candidate = candidate.dropLast(1)
                }
                result.add(if (candidate.length < remaining.length) "$candidate…" else candidate)
                break
            }
            val count = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
            val splitAt = remaining.substring(0, count).lastIndexOf(' ').takeIf { it > 0 } ?: count
            result.add(remaining.substring(0, splitAt).trim())
            remaining = remaining.substring(splitAt).trim()
        }
        return result
    }
}
