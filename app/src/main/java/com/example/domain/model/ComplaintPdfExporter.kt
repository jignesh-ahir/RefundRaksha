package com.example.domain.model

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withTranslation
import com.example.core.security.InputSanitizer
import java.io.File
import java.io.FileOutputStream

/**
 * Generates clean, multi-page A4 complaint PDFs completely on-device (free, offline-capable,
 * full Unicode/Hindi/Gujarati rendering via Android StaticLayout) and saves strictly inside
 * app-private exports directory with canonical path confinement.
 */
object ComplaintPdfExporter {
    private const val PAGE_WIDTH = 595   // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 44f
    private const val MARGIN_TOP = 52f
    private const val MARGIN_BOTTOM = 48f

    data class ExportedPdf(
        val relativePath: String,
        val file: File,
        val contentUri: Uri
    )

    fun exportDraftToPdf(
        context: Context,
        userId: String,
        caseId: String,
        draftTitle: String,
        draftBody: String,
        templateVersion: String
    ): Result<ExportedPdf> {
        return try {
            require(InputSanitizer.isValidFirestoreId(userId)) { "Invalid user identifier." }
            require(InputSanitizer.isValidFirestoreId(caseId)) { "Invalid case identifier." }

            val exportsRoot = File(context.filesDir, "exports").apply { mkdirs() }
            val userExportDir = File(exportsRoot, userId).apply { mkdirs() }
            val fileName = "complaint_${caseId}_${System.currentTimeMillis()}.pdf"
            val outFile = File(userExportDir, fileName)

            // Strict path confinement check
            val canonicalRoot = exportsRoot.canonicalPath + File.separator
            check(outFile.canonicalPath.startsWith(canonicalRoot)) {
                "Blocked path traversal attempt during PDF export."
            }

            val document = PdfDocument()
            try {
                val contentWidth = (PAGE_WIDTH - (MARGIN_X * 2)).toInt()

                val headerBgPaint = Paint().apply {
                    color = "#0F2B46".toColorInt()
                    style = Paint.Style.FILL
                }
                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 14f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = "#D6E4F0".toColorInt()
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = "#111C27".toColorInt()
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                }
                val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = "#5A6978".toColorInt()
                    textSize = 8.5f
                }

                val safeTitle = InputSanitizer.sanitizeSingleLine(draftTitle, 140)
                val safeBody = InputSanitizer.sanitizeMultiLine(draftBody, 8000)

                val bodyLayout = StaticLayout.Builder
                    .obtain(safeBody, 0, safeBody.length, bodyPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(3.5f, 1.0f)
                    .setIncludePad(false)
                    .build()

                var currentLine = 0
                var pageNumber = 1
                val totalLines = bodyLayout.lineCount

                while (currentLine < totalLines || pageNumber == 1) {
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    val page = document.startPage(pageInfo)
                    val canvas = page.canvas

                    var cursorY = MARGIN_TOP
                    if (pageNumber == 1) {
                        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, headerBgPaint)
                        canvas.drawText("RefundRaksha — Factual Consumer Complaint Draft", MARGIN_X, 32f, titlePaint)
                        canvas.drawText(
                            "Template $templateVersion  •  Independent Consumer Record (Not Legal Advice)",
                            MARGIN_X,
                            52f,
                            subHeaderPaint
                        )
                        cursorY = 96f

                        val titleLayout = StaticLayout.Builder
                            .obtain(safeTitle, 0, safeTitle.length, TextPaint(bodyPaint).apply {
                                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                                textSize = 12f
                            }, contentWidth)
                            .build()
                        canvas.withTranslation(MARGIN_X, cursorY) {
                            titleLayout.draw(this)
                        }
                        cursorY += titleLayout.height + 16f
                    }

                    val maxY = PAGE_HEIGHT - MARGIN_BOTTOM
                    while (currentLine < totalLines) {
                        val lineHeight = (bodyLayout.getLineBottom(currentLine) - bodyLayout.getLineTop(currentLine)).toFloat()
                        if (cursorY + lineHeight > maxY && cursorY > MARGIN_TOP + 20f) {
                            break
                        }
                        val lineStart = bodyLayout.getLineStart(currentLine)
                        val lineEnd = bodyLayout.getLineEnd(currentLine)
                        val lineText = safeBody.substring(lineStart, lineEnd).trimEnd('\n')
                        canvas.drawText(lineText, MARGIN_X, cursorY - bodyPaint.ascent(), bodyPaint)
                        cursorY += lineHeight
                        currentLine++
                    }

                    canvas.drawText(
                        "Page $pageNumber  •  Review carefully before submitting independently",
                        MARGIN_X,
                        PAGE_HEIGHT - 22f,
                        footerPaint
                    )
                    document.finishPage(page)
                    pageNumber++
                    if (currentLine >= totalLines) break
                }

                FileOutputStream(outFile).use { fos ->
                    document.writeTo(fos)
                }
            } finally {
                document.close()
            }

            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, outFile)
            val relativePath = "exports/$userId/$fileName"
            Result.success(ExportedPdf(relativePath = relativePath, file = outFile, contentUri = uri))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
