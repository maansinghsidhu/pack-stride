package io.appfactory.packstride.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import io.appfactory.packstride.domain.model.CategoryWeightSlice
import io.appfactory.packstride.domain.model.TripManifestModel
import java.io.File
import java.io.FileOutputStream

object TripManifestRenderer {
    fun renderVisualGridPng(context: Context, model: TripManifestModel, slices: List<CategoryWeightSlice>): File {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            drawPngManifest(canvas, width, height, model, slices)

            val file = exportFile(context, "${sanitizeName(model.tripName)}-gear-grid.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file
        } finally {
            bitmap.recycle()
        }
    }

    fun renderPdfManifest(context: Context, model: TripManifestModel): File {
        val doc = PdfDocument()
        return try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            drawPdfPage(page.canvas, model)
            doc.finishPage(page)

            val file = exportFile(context, "${sanitizeName(model.tripName)}-manifest.pdf")
            FileOutputStream(file).use { out ->
                doc.writeTo(out)
            }
            file
        } finally {
            doc.close()
        }
    }

    fun writeTextArtifact(context: Context, filename: String, content: String): File {
        val file = exportFile(context, filename)
        file.writeText(content)
        return file
    }

    fun shareText(context: Context, text: String, subject: String, chooserTitle: String) {
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun drawPngManifest(
        canvas: Canvas,
        width: Int,
        height: Int,
        model: TripManifestModel,
        slices: List<CategoryWeightSlice>,
    ) {
        canvas.drawColor(0xFFF5F4F0.toInt())
        val headerPaint = Paint().apply { color = 0xFF0F766E.toInt() }
        canvas.drawRect(0f, 0f, width.toFloat(), 240f, headerPaint)

        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = 54f
                typeface = Typeface.DEFAULT_BOLD
            }
        val subPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFCCFBF1.toInt()
                textSize = 28f
            }
        val bodyPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF141A1C.toInt()
                textSize = 26f
            }
        val monoPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F766E.toInt()
                textSize = 30f
                typeface = Typeface.MONOSPACE
            }

        canvas.drawText(model.tripName, 56f, 108f, titlePaint)
        canvas.drawText(
            model.subtitle.ifBlank { "PackStride Offline Gear Manifest" },
            56f,
            160f,
            subPaint,
        )
        canvas.drawText("Base ${model.baseWeightLabel} · Pack ${model.packWeightLabel}", 56f, 206f, subPaint)

        var y = 310f
        canvas.drawText("Skin-Out: ${model.skinOutWeightLabel} · ${model.packedProgressLabel}", 56f, y, monoPaint)
        y += 42f
        model.airlineStatusLabel?.let { status ->
            canvas.drawText(status, 56f, y, bodyPaint)
            y += 46f
        }

        val divider = Paint().apply { color = 0xFFD2CEC4.toInt() }
        canvas.drawRect(56f, y, (width - 56).toFloat(), y + 2f, divider)
        y += 40f

        slices.take(6).forEach { slice ->
            val pct = (slice.fractionOfSkinOut * 100).toInt()
            canvas.drawText("${slice.category.displayName} ($pct%)", 56f, y, bodyPaint)
            y += 34f
        }
        y += 16f
        canvas.drawRect(56f, y, (width - 56).toFloat(), y + 2f, divider)
        y += 44f

        model.checklistLines.take(18).forEach { line ->
            if (y < height - 64f) {
                canvas.drawText(line.take(64), 56f, y, bodyPaint)
                y += 38f
            }
        }
    }

    private fun drawPdfPage(canvas: Canvas, model: TripManifestModel) {
        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F766E.toInt()
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
            }
        val bodyPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF141A1C.toInt()
                textSize = 11f
            }
        val monoPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF141A1C.toInt()
                textSize = 11f
                typeface = Typeface.MONOSPACE
            }

        var y = 44f
        canvas.drawText(model.tripName, 36f, y, titlePaint)
        y += 18f
        if (model.subtitle.isNotBlank()) {
            canvas.drawText(model.subtitle, 36f, y, bodyPaint)
            y += 16f
        }
        canvas.drawText(
            "Base: ${model.baseWeightLabel} | Pack: ${model.packWeightLabel} | " +
                "Skin-Out: ${model.skinOutWeightLabel} | ${model.packedProgressLabel}",
            36f,
            y,
            monoPaint,
        )
        y += 18f
        model.airlineStatusLabel?.let { airline ->
            canvas.drawText(airline, 36f, y, bodyPaint)
            y += 18f
        }

        y += 10f
        model.categoryRows.forEach { (cat, wt) ->
            canvas.drawText("• $cat: $wt", 36f, y, bodyPaint)
            y += 15f
        }
        y += 12f
        model.checklistLines.forEach { line ->
            if (y < 805f) {
                canvas.drawText(line.take(86), 36f, y, bodyPaint)
                y += 14f
            }
        }
    }

    private fun exportFile(context: Context, filename: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        return File(dir, filename)
    }

    private fun sanitizeName(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "packstride-trip" }
}
