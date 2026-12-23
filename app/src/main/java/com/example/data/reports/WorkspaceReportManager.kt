package com.example.data.reports

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.ui.home.TaskCategory
import com.example.ui.home.TaskStatus
import com.example.ui.home.WorkspaceTask
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

data class ImportedTaskRow(
    val title: String,
    val category: TaskCategory,
    val status: TaskStatus,
    val dueLabel: String,
)

data class WorkspaceReportRow(
    val serialNo: Int,
    val taskTitle: String,
    val bossAndAreaText: String,
    val remarksText: String,
    val statusLabel: String,
    val finalRemark: String = "",
)

object WorkspaceReportManager {

    private const val REMARK_DATE_PATTERN = "dd MMM yyyy, hh:mm a"

    /**
     * Builds rows sorted alphabetically by task name (A-Z, case-insensitive),
     * with Boss/Area metadata and all remarks in descending time order (latest first).
     */
    fun buildReportRows(
        tasks: List<WorkspaceTask>,
        locale: Locale = Locale.getDefault(),
    ): List<WorkspaceReportRow> {
        val formatter = SimpleDateFormat(REMARK_DATE_PATTERN, locale)
        val sortedTasks = tasks.sortedWith(
            compareBy<WorkspaceTask, String>(String.CASE_INSENSITIVE_ORDER) { it.title.trim() }
                .thenBy { it.id },
        )
        return sortedTasks.mapIndexed { index, task ->
            val metaParts = buildList {
                if (task.bossName.isNotBlank()) add("Boss: ${task.bossName.trim()}")
                if (task.areaName.isNotBlank()) add("Area: ${task.areaName.trim()}")
            }
            val remarksDesc = task.remarkHistory
                .filter { it.text.isNotBlank() }
                .sortedByDescending { it.timestampMillis }
                .ifEmpty {
                    if (task.remark.isNotBlank()) {
                        listOf(com.example.ui.home.TaskRemarkEntry(text = task.remark.trim(), timestampMillis = 0L))
                    } else {
                        emptyList()
                    }
                }
            val formattedRemarks = remarksDesc.joinToString(separator = "\n") { entry ->
                val cleanText = entry.text.trim()
                if (entry.timestampMillis > 0L) {
                    "[${formatter.format(Date(entry.timestampMillis))}] $cleanText"
                } else {
                    cleanText
                }
            }
            WorkspaceReportRow(
                serialNo = index + 1,
                taskTitle = task.title.trim(),
                bossAndAreaText = metaParts.joinToString(" | "),
                remarksText = formattedRemarks,
                statusLabel = task.status.label,
                finalRemark = "",
            )
        }
    }

    /**
     * Generates a real Office Open XML (.xlsx) workbook with two sheets:
     * 1. "Tasks" — Sr. No., Task Name (Boss / Area), Remarks (Latest First), Status, Final Remark
     * 2. "Summary" — Pending, Waiting, Done, Completion %, Home Category Sums
     */
    fun writeExcelWorkbook(
        tasks: List<WorkspaceTask>,
        pendingCount: Int,
        waitingCount: Int,
        doneCount: Int,
        workCount: Int,
        homeCount: Int,
        focusCount: Int,
        output: OutputStream,
        reportScopeLabel: String = "All Tasks",
    ) {
        val total = pendingCount + waitingCount + doneCount
        val rate = if (total > 0) (doneCount * 100) / total else 0
        val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val rows = buildReportRows(tasks)

        val tasksSheetXml = buildTasksWorksheetXml(rows)
        val summarySheetXml = buildSummaryWorksheetXml(
            reportScopeLabel = reportScopeLabel,
            pendingCount = pendingCount,
            waitingCount = waitingCount,
            doneCount = doneCount,
            totalCount = total,
            completionRate = rate,
            workCount = workCount,
            homeCount = homeCount,
            focusCount = focusCount,
            exportedAt = exportedAt,
        )

        ZipOutputStream(output).use { zip ->
            writeZipTextEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
            writeZipTextEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            writeZipTextEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
            writeZipTextEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            writeZipTextEntry(zip, "xl/styles.xml", STYLES_XML)
            writeZipTextEntry(zip, "xl/worksheets/sheet1.xml", tasksSheetXml)
            writeZipTextEntry(zip, "xl/worksheets/sheet2.xml", summarySheetXml)
        }
    }

    /**
     * Generates a multi-page A4 Portrait PDF meeting report using Android's native PdfDocument API.
     * Columns: Sr. No. | Task Name (Boss / Area) | Remarks (Latest First) | Status | Final Remark
     */
    fun writePdfReport(
        tasks: List<WorkspaceTask>,
        pendingCount: Int,
        waitingCount: Int,
        doneCount: Int,
        workCount: Int,
        homeCount: Int,
        focusCount: Int,
        output: OutputStream,
        reportScopeLabel: String = "All Tasks",
    ) {
        val total = pendingCount + waitingCount + doneCount
        val rate = if (total > 0) (doneCount * 100) / total else 0
        val generatedAt = SimpleDateFormat("EEE, dd MMM yyyy hh:mm a", Locale.getDefault()).format(Date())
        val rows = buildReportRows(tasks)

        // A4 Portrait (595 x 842 pt) preset for standard easy printing
        val pageWidth = 595
        val pageHeight = 842
        val margin = 24f
        val contentWidth = pageWidth - margin * 2f // 547f

        val colSerialW = 28f
        val colTaskW = 132f
        val colRemarksW = 212f
        val colStatusW = 55f
        val colFinalW = contentWidth - colSerialW - colTaskW - colRemarksW - colStatusW // 120f

        val x0 = margin
        val x1 = x0 + colSerialW
        val x2 = x1 + colTaskW
        val x3 = x2 + colRemarksW
        val x4 = x3 + colStatusW
        val x5 = x4 + colFinalW

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 22, 20)
            textSize = 14.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(86, 94, 90)
            textSize = 8.0f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 24, 22)
            textSize = 10.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(240, 246, 242)
            style = Paint.Style.FILL
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 34, 28)
            style = Paint.Style.FILL
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(163, 255, 71)
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 249)
            style = Paint.Style.FILL
        }
        val whiteFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 35, 32)
            textSize = 7.6f
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(82, 92, 86)
            textSize = 6.9f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 20, 18)
            textSize = 7.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(186, 196, 190)
            strokeWidth = 0.7f
            style = Paint.Style.STROKE
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(108, 116, 112)
            textSize = 7.6f
        }

        val cellPadX = 4.5f
        val cellPadTop = 5.5f
        val cellPadBottom = 5.5f
        val titleLineH = 10.2f
        val metaLineH = 9.0f
        val remarkLineH = 9.6f
        val minRowHeight = 38f
        val maxBodyY = pageHeight - 36f
        val headerHeight = 28f

        val pdf = PdfDocument()
        try {
            var pageNumber = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas: Canvas = page.canvas
            var y = 34f

            fun drawFooter(c: Canvas, pNum: Int) {
                c.drawText(
                    "MD Home Workspace Report  \u2022  Page $pNum",
                    x0,
                    pageHeight - 16f,
                    footerPaint,
                )
            }

            fun drawTableHeader(c: Canvas, topY: Float): Float {
                c.drawRect(x0, topY, x5, topY + headerHeight, headerBgPaint)
                c.drawText("Sr.", x0 + cellPadX, topY + 12f, headerTextPaint)
                c.drawText("No.", x0 + cellPadX, topY + 22f, headerTextPaint)
                c.drawText("Task Name", x1 + cellPadX, topY + 12f, headerTextPaint)
                c.drawText("(Boss / Area)", x1 + cellPadX, topY + 22f, headerTextPaint)
                c.drawText("Remarks (Latest First)", x2 + cellPadX, topY + 12f, headerTextPaint)
                c.drawText("with Date & Time", x2 + cellPadX, topY + 22f, headerTextPaint)
                c.drawText("Status", x3 + cellPadX, topY + 17f, headerTextPaint)
                c.drawText("Final Remark", x4 + cellPadX, topY + 12f, headerTextPaint)
                c.drawText("(Meeting Notes)", x4 + cellPadX, topY + 22f, headerTextPaint)
                // Column separators in header
                listOf(x1, x2, x3, x4).forEach { colX ->
                    c.drawLine(colX, topY, colX, topY + headerHeight, gridPaint)
                }
                return topY + headerHeight
            }

            // Title & Timestamp
            canvas.drawText("MD Home \u2014 Workspace Report ($reportScopeLabel)", x0, y, titlePaint)
            y += 14f
            canvas.drawText(
                "Generated: $generatedAt  |  Sorted A\u2013Z by Task Name  |  Remarks: Latest First",
                x0,
                y,
                subtitlePaint,
            )
            y += 12f

            // Compact two-line Summary Bar tuned for A4 Portrait width
            canvas.drawRoundRect(x0, y, x5, y + 34f, 5f, 5f, cardFillPaint)
            canvas.drawText(
                "Pending: $pendingCount   |   Waiting: $waitingCount   |   Done: $doneCount   |   Total: $total   |   Completion: $rate%",
                x0 + 8f,
                y + 13.5f,
                boldBodyPaint,
            )
            canvas.drawText(
                "Home Panel \u2014 Work: $workCount   |   Personal: $homeCount   |   Focus: $focusCount",
                x0 + 8f,
                y + 26.5f,
                subtitlePaint,
            )
            y += 46f

            canvas.drawText("Tasks (${rows.size})", x0, y, sectionPaint)
            y += 8f
            y = drawTableHeader(canvas, y)

            if (rows.isEmpty()) {
                canvas.drawRect(x0, y, x5, y + 36f, whiteFillPaint)
                canvas.drawRect(x0, y, x5, y + 36f, gridPaint)
                canvas.drawText("No tasks available in Workspace.", x0 + 10f, y + 21f, subtitlePaint)
                drawFooter(canvas, pageNumber)
            } else {
                rows.forEach { row ->
                    val taskLines = wrapTextToLines(row.taskTitle, boldBodyPaint, colTaskW - cellPadX * 2f)
                    val metaLines = if (row.bossAndAreaText.isNotBlank()) {
                        wrapTextToLines(row.bossAndAreaText, metaPaint, colTaskW - cellPadX * 2f)
                    } else {
                        emptyList()
                    }
                    val remarkLines = if (row.remarksText.isNotBlank()) {
                        wrapTextToLines(row.remarksText, bodyPaint, colRemarksW - cellPadX * 2f)
                    } else {
                        listOf("\u2014")
                    }

                    val taskCellH = taskLines.size * titleLineH +
                        (if (metaLines.isNotEmpty()) 3f + metaLines.size * metaLineH else 0f)
                    val remarkCellH = remarkLines.size * remarkLineH
                    val rowHeight = maxOf(minRowHeight, maxOf(taskCellH, remarkCellH) + cellPadTop + cellPadBottom)

                    val maxRowSpaceOnFreshPage = maxBodyY - (52f + headerHeight)
                    if (y + rowHeight > maxBodyY && y > 52f + headerHeight + 2f) {
                        drawFooter(canvas, pageNumber)
                        pdf.finishPage(page)
                        pageNumber += 1
                        page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                        canvas = page.canvas
                        y = 32f
                        canvas.drawText(
                            "MD Home \u2014 Workspace Report ($reportScopeLabel, cont.)",
                            x0,
                            y,
                            subtitlePaint,
                        )
                        y += 10f
                        y = drawTableHeader(canvas, y)
                    }

                    val effectiveRowHeight = rowHeight.coerceAtMost(maxRowSpaceOnFreshPage)
                    val isAlt = row.serialNo % 2 == 0
                    // Row background (keep Final Remark crisp white for handwriting)
                    canvas.drawRect(x0, y, x4, y + effectiveRowHeight, if (isAlt) altRowPaint else whiteFillPaint)
                    canvas.drawRect(x4, y, x5, y + effectiveRowHeight, whiteFillPaint)

                    // Clip drawing inside row rect in case of extreme overflow
                    canvas.save()
                    canvas.clipRect(x0, y, x5, y + effectiveRowHeight)

                    // Serial No.
                    canvas.drawText(row.serialNo.toString(), x0 + cellPadX, y + cellPadTop + 9f, bodyPaint)

                    // Task Name + Boss/Area
                    var ty = y + cellPadTop + 8.5f
                    taskLines.forEach { line ->
                        canvas.drawText(line, x1 + cellPadX, ty, boldBodyPaint)
                        ty += titleLineH
                    }
                    if (metaLines.isNotEmpty()) {
                        ty += 2f
                        metaLines.forEach { line ->
                            canvas.drawText(line, x1 + cellPadX, ty, metaPaint)
                            ty += metaLineH
                        }
                    }

                    // All Remarks (latest first with date & time)
                    var ry = y + cellPadTop + 8.5f
                    remarkLines.forEach { line ->
                        canvas.drawText(line, x2 + cellPadX, ry, bodyPaint)
                        ry += remarkLineH
                    }

                    // Status
                    canvas.drawText(row.statusLabel, x3 + cellPadX, y + cellPadTop + 9f, boldBodyPaint)

                    // Final Remark left blank for handwritten meeting notes
                    canvas.restore()

                    // Full grid border
                    canvas.drawRect(x0, y, x5, y + effectiveRowHeight, gridPaint)
                    listOf(x1, x2, x3, x4).forEach { colX ->
                        canvas.drawLine(colX, y, colX, y + effectiveRowHeight, gridPaint)
                    }

                    y += effectiveRowHeight
                }
                drawFooter(canvas, pageNumber)
            }

            pdf.finishPage(page)
            pdf.writeTo(output)
        } finally {
            pdf.close()
        }
    }

    private fun wrapTextToLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty() || maxWidth <= 8f) return listOf(text)
        val result = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            val trimmedPara = paragraph.trimEnd('\r')
            if (trimmedPara.isEmpty()) {
                result.add("")
                return@forEach
            }
            val words = trimmedPara.split(' ')
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current = StringBuilder()
                    }
                    // Break single overlong token cleanly
                    if (paint.measureText(word) <= maxWidth) {
                        current.append(word)
                    } else {
                        var chunk = StringBuilder()
                        for (ch in word) {
                            val next = "$chunk$ch"
                            if (chunk.isNotEmpty() && paint.measureText(next) > maxWidth) {
                                result.add(chunk.toString())
                                chunk = StringBuilder().append(ch)
                            } else {
                                chunk.append(ch)
                            }
                        }
                        if (chunk.isNotEmpty()) current.append(chunk)
                    }
                }
            }
            if (current.isNotEmpty()) result.add(current.toString())
        }
        return result.ifEmpty { listOf("") }
    }

    /**
     * Parses tasks from an Excel (.xlsx) workbook or CSV/TSV file.
     * Supports header-based column detection ("Title"/"Task", "Category", "Status", "Due")
     * as well as positional columns ([ID], Title, Category, Status, Due).
     */
    fun parseTasksFromExcelOrCsv(
        input: InputStream,
        fileNameHint: String? = null,
    ): List<ImportedTaskRow> {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) {
            throw IllegalArgumentException("Selected file is empty.")
        }

        // Legacy binary .xls header (OLE2 D0 CF 11 E0)
        if (bytes.size >= 4 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()
        ) {
            throw IllegalArgumentException("Legacy .xls format is not supported. Please save as .xlsx or .csv.")
        }

        val isZipPackage = bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        val rows = if (isZipPackage) {
            parseXlsxRows(bytes)
        } else if (fileNameHint?.endsWith(".xlsx", ignoreCase = true) == true && !isZipPackage) {
            parseCsvRows(bytes.toString(StandardCharsets.UTF_8))
        } else {
            parseCsvRows(bytes.toString(StandardCharsets.UTF_8))
        }

        return mapRowsToImportedTasks(rows)
    }

    private fun parseXlsxRows(bytes: ByteArray): List<List<String>> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) }.orEmpty()

        val sheetBytes = entries["xl/worksheets/sheet1.xml"]
            ?: entries.entries
                .filter { it.key.startsWith("xl/worksheets/sheet") && it.key.endsWith(".xml") }
                .minByOrNull { it.key }
                ?.value
            ?: throw IllegalArgumentException("No worksheet found inside Excel file.")

        return parseWorksheetXml(sheetBytes, sharedStrings)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val doc = newSecureDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val siNodes = doc.getElementsByTagName("si")
        val result = ArrayList<String>(siNodes.length)
        for (i in 0 until siNodes.length) {
            val siElement = siNodes.item(i) as? Element ?: continue
            val tNodes = siElement.getElementsByTagName("t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent.orEmpty())
            }
            result.add(sb.toString())
        }
        return result
    }

    private fun parseWorksheetXml(
        xmlBytes: ByteArray,
        sharedStrings: List<String>,
    ): List<List<String>> {
        val doc = newSecureDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val rowNodes = doc.getElementsByTagName("row")
        val rows = ArrayList<List<String>>(rowNodes.length)

        for (i in 0 until rowNodes.length) {
            val rowElement = rowNodes.item(i) as? Element ?: continue
            val cellNodes = rowElement.getElementsByTagName("c")
            val cellMap = mutableMapOf<Int, String>()
            var fallbackCol = 0

            for (j in 0 until cellNodes.length) {
                val cell = cellNodes.item(j) as? Element ?: continue
                val ref = cell.getAttribute("r")
                val colIndex = if (ref.isNotBlank()) columnIndexFromRef(ref) else fallbackCol
                fallbackCol = colIndex + 1

                val type = cell.getAttribute("t")
                val value = when (type) {
                    "s" -> {
                        val idxText = firstChildTagText(cell, "v")?.trim().orEmpty()
                        val idx = idxText.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                    }
                    "inlineStr" -> {
                        val isNodes = cell.getElementsByTagName("t")
                        buildString {
                            for (k in 0 until isNodes.length) {
                                append(isNodes.item(k).textContent.orEmpty())
                            }
                        }
                    }
                    "str", "b", "e", "" -> firstChildTagText(cell, "v").orEmpty()
                    else -> firstChildTagText(cell, "v").orEmpty()
                }
                cellMap[colIndex] = value.trim()
            }

            if (cellMap.isNotEmpty()) {
                val maxCol = cellMap.keys.maxOrNull() ?: 0
                val rowList = MutableList(maxCol + 1) { col -> cellMap[col].orEmpty() }
                if (rowList.any { it.isNotBlank() }) {
                    rows.add(rowList)
                }
            }
        }
        return rows
    }

    private fun parseCsvRows(rawText: String): List<List<String>> {
        val cleaned = rawText.removePrefix("\uFEFF")
        val firstLine = cleaned.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        val delimiter = when {
            firstLine.count { it == '\t' } > firstLine.count { it == ',' } -> '\t'
            firstLine.count { it == ';' } > firstLine.count { it == ',' } -> ';'
            else -> ','
        }

        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentCell = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < cleaned.length) {
            val ch = cleaned[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < cleaned.length && cleaned[i + 1] == '"') {
                            currentCell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentCell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == delimiter -> {
                    currentRow.add(currentCell.toString().trim())
                    currentCell.clear()
                }
                ch == '\r' -> {
                    if (i + 1 < cleaned.length && cleaned[i + 1] == '\n') {
                        i++
                    }
                    currentRow.add(currentCell.toString().trim())
                    currentCell.clear()
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                ch == '\n' -> {
                    currentRow.add(currentCell.toString().trim())
                    currentCell.clear()
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> currentCell.append(ch)
            }
            i++
        }

        if (currentCell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentCell.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }

    private fun mapRowsToImportedTasks(rows: List<List<String>>): List<ImportedTaskRow> {
        if (rows.isEmpty()) return emptyList()

        val firstRow = rows.first().map { it.trim().lowercase(Locale.getDefault()) }
        val hasHeader = firstRow.any { cell ->
            cell in setOf("title", "task", "task title", "task name", "name", "category", "status", "due", "due date", "id", "#", "sr", "sr.", "sr. no.", "serial no") ||
                cell.contains("task name")
        }

        var idCol = -1
        var titleCol = 0
        var categoryCol = 1
        var statusCol = 2
        var dueCol = 3
        val dataRows: List<List<String>>

        if (hasHeader) {
            idCol = firstRow.indexOfFirst { it == "id" || it == "#" || it.startsWith("sr") || it.contains("serial") }
            titleCol = firstRow.indexOfFirst {
                it.contains("title") || it.contains("task") || it == "name"
            }.takeIf { it >= 0 } ?: if (idCol == 0) 1 else 0
            categoryCol = firstRow.indexOfFirst { it.contains("category") || it.contains("group") }
            statusCol = firstRow.indexOfFirst { it.contains("status") || it.contains("state") }
            dueCol = firstRow.indexOfFirst { it.contains("due") || it.contains("date") || it.contains("when") }
            dataRows = rows.drop(1)
        } else {
            dataRows = rows
        }

        return dataRows.mapNotNull { row ->
            // If no header and row starts with an integer ID, shift positional columns by 1
            val shiftForNumericId = !hasHeader &&
                row.size >= 3 &&
                row[0].toIntOrNull() != null &&
                row[1].toIntOrNull() == null
            val effTitleIdx = if (shiftForNumericId) 1 else titleCol
            val effCatIdx = if (shiftForNumericId) 2 else categoryCol
            val effStatusIdx = if (shiftForNumericId) 3 else statusCol
            val effDueIdx = if (shiftForNumericId) 4 else dueCol

            val title = row.getOrNull(effTitleIdx)?.trim().orEmpty()
            if (title.isBlank()) return@mapNotNull null

            val rawCategory = if (effCatIdx >= 0) row.getOrNull(effCatIdx).orEmpty() else ""
            val rawStatus = if (effStatusIdx >= 0) row.getOrNull(effStatusIdx).orEmpty() else ""
            val rawDue = if (effDueIdx >= 0) row.getOrNull(effDueIdx)?.trim().orEmpty() else ""

            ImportedTaskRow(
                title = title,
                category = parseCategory(rawCategory),
                status = parseStatus(rawStatus),
                dueLabel = rawDue.ifBlank { "Today" },
            )
        }
    }

    private fun parseCategory(raw: String): TaskCategory {
        val norm = raw.trim().lowercase(Locale.getDefault())
        return when {
            norm.contains("personal") || norm.contains("home") -> TaskCategory.PERSONAL
            norm.contains("goal") || norm.contains("focus") -> TaskCategory.GOALS
            else -> TaskCategory.WORK
        }
    }

    private fun parseStatus(raw: String): TaskStatus {
        val norm = raw.trim().lowercase(Locale.getDefault())
        return when {
            norm.contains("wait") -> TaskStatus.WAITING
            norm.contains("done") || norm.contains("complete") || norm == "yes" || norm == "true" -> TaskStatus.DONE
            else -> TaskStatus.PENDING
        }
    }

    internal fun buildTasksWorksheetXml(rows: List<WorkspaceReportRow>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>""")
        sb.append("<cols>")
        sb.append("""<col min="1" max="1" width="7" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="26" customWidth="1"/>""")
        sb.append("""<col min="3" max="3" width="38" customWidth="1"/>""")
        sb.append("""<col min="4" max="4" width="11" customWidth="1"/>""")
        sb.append("""<col min="5" max="5" width="22" customWidth="1"/>""")
        sb.append("</cols>")
        sb.append("<sheetData>")

        // Header Row (Row 1, style 1 = Bold dark header with lime text & border)
        sb.append("""<row r="1" ht="28" customHeight="1">""")
        sb.append(inlineStringCell("A1", "Sr. No.", style = 1))
        sb.append(inlineStringCell("B1", "Task Name (Boss / Area)", style = 1))
        sb.append(inlineStringCell("C1", "Remarks (Latest First)", style = 1))
        sb.append(inlineStringCell("D1", "Status", style = 1))
        sb.append(inlineStringCell("E1", "Final Remark (Meeting Notes)", style = 1))
        sb.append("</row>")

        rows.forEachIndexed { idx, row ->
            val r = idx + 2
            val taskCellText = if (row.bossAndAreaText.isNotBlank()) {
                "${row.taskTitle}\n${row.bossAndAreaText}"
            } else {
                row.taskTitle
            }
            val estTaskLines = estimateWrappedLineCount(taskCellText, charsPerLine = 23)
            val estRemarkLines = estimateWrappedLineCount(row.remarksText, charsPerLine = 34)
            val maxLines = maxOf(estTaskLines, estRemarkLines, 2)
            val rowHeightPt = (maxLines * 14 + 10).coerceAtLeast(36)

            sb.append("""<row r="$r" ht="$rowHeightPt" customHeight="1">""")
            sb.append("""<c r="A$r" s="2"><v>${row.serialNo}</v></c>""")
            sb.append(inlineStringCell("B$r", taskCellText, style = 2))
            sb.append(inlineStringCell("C$r", row.remarksText, style = 2))
            sb.append(inlineStringCell("D$r", row.statusLabel, style = 2))
            sb.append(inlineStringCell("E$r", row.finalRemark, style = 2))
            sb.append("</row>")
        }

        sb.append("</sheetData>")
        sb.append("""<pageMargins left="0.3" right="0.3" top="0.4" bottom="0.4" header="0.2" footer="0.2"/>""")
        sb.append("""<pageSetup paperSize="9" orientation="portrait" fitToWidth="1" fitToHeight="0"/>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun estimateWrappedLineCount(text: String, charsPerLine: Int): Int {
        if (text.isBlank()) return 1
        val cap = charsPerLine.coerceAtLeast(10)
        return text.split('\n').sumOf { line ->
            if (line.isEmpty()) 1 else ((line.length + cap - 1) / cap).coerceAtLeast(1)
        }
    }

    private fun buildSummaryWorksheetXml(
        reportScopeLabel: String,
        pendingCount: Int,
        waitingCount: Int,
        doneCount: Int,
        totalCount: Int,
        completionRate: Int,
        workCount: Int,
        homeCount: Int,
        focusCount: Int,
        exportedAt: String,
    ): String {
        val rows = listOf(
            "Metric" to "Value",
            "Report Scope" to reportScopeLabel,
            "Pending Tasks" to pendingCount.toString(),
            "Waiting Tasks" to waitingCount.toString(),
            "Done Tasks" to doneCount.toString(),
            "Total Tasks" to totalCount.toString(),
            "Completion Rate" to "$completionRate%",
            "Home Panel - Work (Pending + Waiting)" to workCount.toString(),
            "Home Panel - Personal (Pending + Waiting)" to homeCount.toString(),
            "Home Panel - Focus (Pending + Waiting)" to focusCount.toString(),
            "Exported At" to exportedAt,
        )
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>""")
        sb.append("<cols>")
        sb.append("""<col min="1" max="1" width="40" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="22" customWidth="1"/>""")
        sb.append("</cols>")
        sb.append("<sheetData>")
        rows.forEachIndexed { idx, (label, value) ->
            val r = idx + 1
            val style = if (idx == 0) 1 else 0
            sb.append("""<row r="$r">""")
            sb.append(inlineStringCell("A$r", label, style = style))
            sb.append(inlineStringCell("B$r", value, style = style))
            sb.append("</row>")
        }
        sb.append("</sheetData>")
        sb.append("""<pageMargins left="0.3" right="0.3" top="0.4" bottom="0.4" header="0.2" footer="0.2"/>""")
        sb.append("""<pageSetup paperSize="9" orientation="portrait" fitToWidth="1" fitToHeight="0"/>""")
        sb.append("</worksheet>")
        return sb.toString()
    }

    private fun inlineStringCell(ref: String, text: String, style: Int = 0): String {
        val sAttr = if (style > 0) """ s="$style"""" else ""
        return """<c r="$ref"$sAttr t="inlineStr"><is><t xml:space="preserve">${escapeXml(text)}</t></is></c>"""
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') append(ch)
            }
        }
    }

    private fun columnIndexFromRef(ref: String): Int {
        var result = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                result = result * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                result = result * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    private fun firstChildTagText(parent: Element, tagName: String): String? {
        val nodes = parent.getElementsByTagName(tagName)
        return if (nodes.length > 0) nodes.item(0).textContent else null
    }

    private fun newSecureDocumentBuilder() = DocumentBuilderFactory.newInstance().apply {
        runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        isExpandEntityReferences = false
    }.newDocumentBuilder()

    private fun writeZipTextEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun ellipsizeText(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 1) + "\u2026"

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Tasks" sheetId="1" r:id="rId1"/>
    <sheet name="Summary" sheetId="2" r:id="rId2"/>
  </sheets>
  <definedNames>
    <definedName name="_xlnm.Print_Titles" localSheetId="0">Tasks!$1:$1</definedName>
  </definedNames>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="3">
    <font><sz val="10"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFA3FF47"/><name val="Calibri"/></font>
    <font><sz val="10"/><color rgb="FF161A18"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF18221C"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFBAC4BE"/></left>
      <right style="thin"><color rgb="FFBAC4BE"/></right>
      <top style="thin"><color rgb="FFBAC4BE"/></top>
      <bottom style="thin"><color rgb="FFBAC4BE"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
      <alignment vertical="center" wrapText="1"/>
    </xf>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1">
      <alignment vertical="top" wrapText="1"/>
    </xf>
  </cellXfs>
</styleSheet>"""
}
