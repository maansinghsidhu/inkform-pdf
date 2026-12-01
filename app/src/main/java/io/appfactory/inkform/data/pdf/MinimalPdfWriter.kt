package io.appfactory.inkform.data.pdf

import android.graphics.pdf.PdfDocument
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets

/**
 * PDF file writing helpers, including a lightweight pure-Kotlin PDF-1.4 fallback writer
 * used only when `android.graphics.pdf.PdfDocument` native libraries are unavailable (such as Robolectric).
 */
internal object MinimalPdfWriter {
    fun writeAndroidPdf(
        outFile: File,
        block: (PdfDocument) -> Unit,
    ): Boolean {
        val isRobolectric = Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
        return !isRobolectric &&
            runCatching {
                val pdfDoc = PdfDocument()
                try {
                    block(pdfDoc)
                    FileOutputStream(outFile).use { stream -> pdfDoc.writeTo(stream) }
                } finally {
                    runCatching { pdfDoc.close() }
                }
            }.isSuccess
    }
    fun writeTextPages(
        outFile: File,
        pageLines: List<List<String>>,
    ) {
        val safePages = if (pageLines.isEmpty()) listOf(listOf("InkForm Document")) else pageLines
        val out = ByteArrayOutputStream()
        fun writeAscii(text: String) {
            out.write(text.toByteArray(StandardCharsets.ISO_8859_1))
        }

        val offsets = mutableListOf<Int>()
        writeAscii("%PDF-1.4\n")

        // Object 1: Catalog, Object 2: Pages, Object 3: Helvetica Font
        val pageCount = safePages.size
        val firstPageObj = 4
        val pageObjIds = (0 until pageCount).map { firstPageObj + it * 2 }

        offsets += out.size()
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        offsets += out.size()
        val kids = pageObjIds.joinToString(" ") { "$it 0 R" }
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [$kids] /Count $pageCount >>\nendobj\n")

        offsets += out.size()
        writeAscii("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")

        for ((idx, lines) in safePages.withIndex()) {
            val pageObjId = firstPageObj + idx * 2
            val contentObjId = pageObjId + 1
            val streamText = buildContentStream(lines)
            val streamBytes = streamText.toByteArray(StandardCharsets.ISO_8859_1)

            offsets += out.size()
            writeAscii(
                "$pageObjId 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] " +
                    "/Resources << /Font << /F1 3 0 R >> >> /Contents $contentObjId 0 R >>\nendobj\n",
            )

            offsets += out.size()
            writeAscii("$contentObjId 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n")
            out.write(streamBytes)
            writeAscii("\nendstream\nendobj\n")
        }

        val xrefOffset = out.size()
        writeAscii("xref\n0 ${offsets.size + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (offset in offsets) {
            writeAscii("%010d 00000 n \n".format(offset))
        }
        writeAscii("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")

        FileOutputStream(outFile).use { stream ->
            stream.write(out.toByteArray())
        }
    }

    private fun buildContentStream(lines: List<String>): String = buildString {
        append("BT\n/F1 11 Tf\n")
        var y = 740
        for (line in lines.take(40)) {
            val escaped = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
            append("1 0 0 1 54 $y Tm ($escaped) Tj\n")
            y -= 16
        }
        append("ET")
    }
}
