package io.appfactory.inkform.domain.pdf

import io.appfactory.inkform.domain.model.AcroFormFieldHint
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin lightweight parser for PDF AcroForm /Widget field hints.
 * Extracts field names (/T), types (/FT), and rectangles (/Rect) from uncompressed
 * PDF dictionary objects without requiring heavy desktop PDF dependencies.
 */
object AcroFormParser {
    private val objHeaderRegex = Regex("""(\d+)\s+\d+\s+obj\b""")
    private val pageTypeRegex = Regex("""/Type\s*/Page\b(?!s)""")
    private val pagesTreeRegex = Regex("""/Type\s*/Pages\b""")
    private val kidsRegex = Regex("""/Kids\s*\[(.*?)]""", RegexOption.DOT_MATCHES_ALL)
    private val annotsRegex = Regex("""/Annots\s*\[(.*?)]""", RegexOption.DOT_MATCHES_ALL)
    private val refRegex = Regex("""(\d+)\s+\d+\s+R\b""")
    private val parentPageRefRegex = Regex("""/P\s+(\d+)\s+\d+\s+R\b""")
    private val mediaBoxRegex = Regex("""/MediaBox\s*\[\s*([-\d.]+)\s+([-\d.]+)\s+([-\d.]+)\s+([-\d.]+)\s*]""")
    private val rectRegex = Regex("""/Rect\s*\[\s*([-\d.]+)\s+([-\d.]+)\s+([-\d.]+)\s+([-\d.]+)\s*]""")
    private val fieldNameRegex = Regex("""/T\s*\(([^()]*)\)""")
    private val fieldTypeRegex = Regex("""/FT\s*/([A-Za-z]+)""")

    private data class PdfObject(
        val num: Int,
        val body: String,
    )

    private data class PageMapping(
        val pageIndexByPageObj: Map<Int, Int>,
        val pageSizeByPageIndex: Map<Int, Pair<Float, Float>>,
        val pageIndexByWidgetObj: Map<Int, Int>,
    )

    fun parseWidgets(pdfBytes: ByteArray): List<AcroFormFieldHint> {
        if (pdfBytes.isEmpty()) return emptyList()
        val text = String(pdfBytes, StandardCharsets.ISO_8859_1)
        val fallbackPageSize = extractPageSize(text) ?: (612f to 792f)
        val objects = parseObjects(text)
        val pageMap = buildPageMapping(objects)
        val seenKeys = mutableSetOf<String>()
        val hints = mutableListOf<AcroFormFieldHint>()
        var sequentialPageIndex = -1

        for (obj in objects) {
            if (pageTypeRegex.containsMatchIn(obj.body)) {
                sequentialPageIndex = pageMap.pageIndexByPageObj[obj.num] ?: (sequentialPageIndex + 1)
                continue
            }
            val widgetPageIndex =
                pageMap.pageIndexByWidgetObj[obj.num]
                    ?: parentPageRefRegex.find(obj.body)?.groupValues?.get(1)?.toIntOrNull()?.let {
                        pageMap.pageIndexByPageObj[it]
                    }
                    ?: sequentialPageIndex.coerceAtLeast(0)
            val pageSize = pageMap.pageSizeByPageIndex[widgetPageIndex] ?: fallbackPageSize
            val hint = parseSingleWidget(obj.body, pageSize, widgetPageIndex, hints.size + 1)
            if (hint != null) {
                val dedupKey =
                    "${hint.pageIndex}_${hint.fieldName}_${hint.leftNorm.toIntBucket()}_${hint.topNorm.toIntBucket()}"
                if (seenKeys.add(dedupKey)) {
                    hints += hint
                }
            }
        }
        return hints
    }

    private fun parseObjects(text: String): List<PdfObject> {
        val objects = mutableListOf<PdfObject>()
        var match = objHeaderRegex.find(text)
        while (match != null) {
            val objNum = match.groupValues[1].toIntOrNull() ?: 0
            val bodyStart = match.range.last + 1
            val endObjPos = text.indexOf("endobj", bodyStart)
            if (endObjPos < 0) return objects
            objects += PdfObject(objNum, text.substring(bodyStart, endObjPos))
            match = objHeaderRegex.find(text, endObjPos + 6)
        }
        return objects
    }

    private fun buildPageMapping(objects: List<PdfObject>): PageMapping {
        val kidsOrder = mutableListOf<Int>()
        val pageObjects = linkedMapOf<Int, String>()
        for (obj in objects) {
            if (pagesTreeRegex.containsMatchIn(obj.body)) {
                val kidsBlock = kidsRegex.find(obj.body)?.groupValues?.get(1).orEmpty()
                kidsOrder += extractRefIds(kidsBlock)
            }
            if (pageTypeRegex.containsMatchIn(obj.body)) {
                pageObjects[obj.num] = obj.body
            }
        }

        val orderedPageIds =
            (kidsOrder.filter { it in pageObjects } + pageObjects.keys).distinct()

        val pageIndexByPageObj = mutableMapOf<Int, Int>()
        val pageSizeByPageIndex = mutableMapOf<Int, Pair<Float, Float>>()
        val pageIndexByWidgetObj = mutableMapOf<Int, Int>()
        orderedPageIds.forEachIndexed { index, pageObjId ->
            pageIndexByPageObj[pageObjId] = index
            val body = pageObjects[pageObjId].orEmpty()
            extractPageSize(body)?.let { pageSizeByPageIndex[index] = it }
            val annotsBlock = annotsRegex.find(body)?.groupValues?.get(1).orEmpty()
            for (widgetId in extractRefIds(annotsBlock)) {
                pageIndexByWidgetObj.putIfAbsent(widgetId, index)
            }
        }
        return PageMapping(pageIndexByPageObj, pageSizeByPageIndex, pageIndexByWidgetObj)
    }

    private fun extractRefIds(block: String): List<Int> = refRegex
        .findAll(block)
        .mapNotNull { it.groupValues[1].toIntOrNull() }
        .toList()

    private fun parseSingleWidget(
        body: String,
        pageSize: Pair<Float, Float>,
        pageIndex: Int,
        fallbackIndex: Int,
    ): AcroFormFieldHint? {
        val rectMatch =
            if (body.contains("/Widget") || body.contains("/FT")) rectRegex.find(body) else null
        val coords =
            rectMatch?.let { match ->
                listOf(1, 2, 3, 4).mapNotNull { idx -> match.groupValues[idx].toFloatOrNull() }
            }.orEmpty()
        if (coords.size < 4) return null

        val minX = minOf(coords[0], coords[2])
        val maxX = maxOf(coords[0], coords[2])
        val minY = minOf(coords[1], coords[3])
        val maxY = maxOf(coords[1], coords[3])
        val leftNorm = (minX / pageSize.first).coerceIn(0f, 1f)
        val rightNorm = (maxX / pageSize.first).coerceIn(0f, 1f)
        val topNorm = (1f - (maxY / pageSize.second)).coerceIn(0f, 1f)
        val bottomNorm = (1f - (minY / pageSize.second)).coerceIn(0f, 1f)
        val validBox = maxX > minX && maxY > minY && rightNorm - leftNorm >= 0.01f && bottomNorm - topNorm >= 0.008f
        return if (!validBox) {
            null
        } else {
            val fieldName = fieldNameRegex.find(body)?.groupValues?.get(1)?.trim().orEmpty()
            val fieldType = fieldTypeRegex.find(body)?.groupValues?.get(1)?.trim().orEmpty().ifBlank { "Tx" }
            AcroFormFieldHint(
                pageIndex = pageIndex,
                fieldName = fieldName.ifBlank { "Field $fallbackIndex" },
                fieldType = fieldType,
                leftNorm = leftNorm,
                topNorm = topNorm,
                rightNorm = rightNorm,
                bottomNorm = bottomNorm,
            )
        }
    }

    private fun extractPageSize(pdfText: String): Pair<Float, Float>? {
        val box = mediaBoxRegex.find(pdfText) ?: return null
        val x1 = box.groupValues[1].toFloatOrNull() ?: 0f
        val y1 = box.groupValues[2].toFloatOrNull() ?: 0f
        val x2 = box.groupValues[3].toFloatOrNull() ?: 612f
        val y2 = box.groupValues[4].toFloatOrNull() ?: 792f
        val width = (x2 - x1).takeIf { it > 100f } ?: 612f
        val height = (y2 - y1).takeIf { it > 100f } ?: 792f
        return width to height
    }

    private fun Float.toIntBucket(): Int = (this * 100f).toInt()
}
