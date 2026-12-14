package com.husnitalip.rekodauto.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.husnitalip.rekodauto.data.db.RecordWithItems
import com.husnitalip.rekodauto.data.db.Reminder
import com.husnitalip.rekodauto.data.db.ServiceItem
import com.husnitalip.rekodauto.data.db.ServiceRecord
import com.husnitalip.rekodauto.data.db.Vehicle
import com.husnitalip.rekodauto.data.repo.GarageRepository
import com.husnitalip.rekodauto.domain.ServiceCategory
import com.husnitalip.rekodauto.util.Fmt
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

object Exporters {

    private fun exportDir(context: Context) = File(context.cacheDir, "exports").apply { mkdirs() }
    private fun safe(name: String) = name.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').ifBlank { "car" }

    fun share(context: Context, file: File, mime: String) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ---------------------------------------------------------------- CSV
    fun csv(context: Context, vehicle: Vehicle, records: List<RecordWithItems>): File {
        fun esc(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        val sb = StringBuilder("Date,Odometer (km),Title,Categories,Workshop,Address,Items,Total (RM),Notes\n")
        records.sortedBy { it.record.date }.forEach { (r, items) ->
            sb.append(LocalDate.ofEpochDay(r.date)).append(',')
                .append(r.odometer).append(',')
                .append(esc(r.title)).append(',')
                .append(esc(ServiceCategory.parse(r.categories).joinToString("; ") { it.label })).append(',')
                .append(esc(r.workshopName)).append(',')
                .append(esc(r.workshopAddress)).append(',')
                .append(esc(items.joinToString("; ") { "${it.name} ${"%.2f".format(it.price)}" })).append(',')
                .append("%.2f".format(r.totalCost)).append(',')
                .append(esc(r.notes)).append('\n')
        }
        return File(exportDir(context), "RekodAuto_${safe(vehicle.displayName)}.csv").apply { writeText(sb.toString()) }
    }

    // ---------------------------------------------------------------- PDF
    fun pdf(context: Context, vehicle: Vehicle, records: List<RecordWithItems>): File {
        val doc = PdfDocument()
        val w = 595; val h = 842; val margin = 40f
        val navy = Color.rgb(11, 18, 32); val amber = Color.rgb(245, 177, 61)
        val title = Paint().apply { color = Color.WHITE; textSize = 22f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val sub = Paint().apply { color = Color.rgb(200, 208, 224); textSize = 11f; isAntiAlias = true }
        val head = Paint().apply { color = navy; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val body = Paint().apply { color = Color.rgb(40, 44, 52); textSize = 9.5f; isAntiAlias = true }
        val muted = Paint().apply { color = Color.rgb(120, 126, 138); textSize = 8.5f; isAntiAlias = true }
        val line = Paint().apply { color = Color.rgb(226, 230, 238); strokeWidth = 0.8f }
        val accent = Paint().apply { color = amber }
        val navyFill = Paint().apply { color = navy }

        val sorted = records.sortedBy { it.record.date }
        val total = sorted.sumOf { it.record.totalCost }
        val cols = floatArrayOf(margin, margin + 70, margin + 140, margin + 330, w - margin - 70)

        var pageNo = 0
        lateinit var page: PdfDocument.Page
        var y = 0f

        fun ellipsize(text: String, p: Paint, max: Float): String {
            if (p.measureText(text) <= max) return text
            var t = text
            while (t.isNotEmpty() && p.measureText("$t…") > max) t = t.dropLast(1)
            return "$t…"
        }

        fun newPage() {
            if (pageNo > 0) {
                page.canvas.drawText("Page $pageNo", w - margin - 40, h - 20f, muted)
                doc.finishPage(page)
            }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, pageNo).create())
            val c = page.canvas
            if (pageNo == 1) {
                c.drawRect(0f, 0f, w.toFloat(), 130f, navyFill)
                c.drawRect(0f, 130f, w.toFloat(), 134f, accent)
                c.drawText("Service History Report", margin, 52f, title)
                c.drawText(vehicle.displayName + if (vehicle.subtitle.isNotBlank()) "  ·  ${vehicle.subtitle}" else "", margin, 76f, sub)
                c.drawText("Current odometer: ${Fmt.km(vehicle.currentOdometer)}   ·   ${sorted.size} records   ·   Total spent: ${Fmt.rm(total)}", margin, 96f, sub)
                c.drawText("Generated ${Fmt.date(LocalDate.now())} with RekodAuto", margin, 114f, sub)
                y = 164f
            } else y = 56f
            listOf("Date", "Odometer", "Service", "Workshop", "Cost (RM)").forEachIndexed { i, s ->
                c.drawText(s, cols[i], y, head)
            }
            y += 6f; c.drawLine(margin, y, w - margin, y, line); y += 14f
        }

        newPage()
        for ((r, items) in sorted) {
            val detail = items.joinToString(", ") { it.name }.ifBlank {
                ServiceCategory.parse(r.categories).joinToString(", ") { it.label }
            }
            val rowH = if (detail.isNotBlank()) 28f else 18f
            if (y + rowH > h - 50) newPage()
            val c = page.canvas
            c.drawText(Fmt.date(r.date), cols[0], y, body)
            c.drawText(Fmt.num(r.odometer), cols[1], y, body)
            c.drawText(ellipsize(r.title, body, 180f), cols[2], y, body)
            c.drawText(ellipsize(r.workshopName.ifBlank { "-" }, body, 150f), cols[3], y, body)
            c.drawText("%,.2f".format(r.totalCost), cols[4], y, body)
            if (detail.isNotBlank()) c.drawText(ellipsize(detail, muted, 320f), cols[2], y + 11f, muted)
            y += rowH - 8f
            c.drawLine(margin, y, w - margin, y, line)
            y += 14f
        }
        if (y + 30 > h - 50) newPage()
        page.canvas.drawText("Total", cols[3], y + 6f, head)
        page.canvas.drawText("%,.2f".format(total), cols[4], y + 6f, head)
        page.canvas.drawText("Page $pageNo", w - margin - 40, h - 20f, muted)
        doc.finishPage(page)

        val file = File(exportDir(context), "RekodAuto_${safe(vehicle.displayName)}_history.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    // ---------------------------------------------------------------- Backup
    fun backupJson(s: GarageRepository.Snapshot): String = JSONObject().apply {
        put("app", "RekodAuto"); put("version", 1); put("exportedAt", System.currentTimeMillis())
        put("vehicles", JSONArray(s.vehicles.map { v ->
            JSONObject().put("id", v.id).put("nickname", v.nickname).put("make", v.make).put("model", v.model)
                .put("year", v.year ?: JSONObject.NULL).put("plateNumber", v.plateNumber).put("fuelType", v.fuelType)
                .put("currentOdometer", v.currentOdometer).put("odometerUpdatedAt", v.odometerUpdatedAt)
                .put("colorArgb", v.colorArgb).put("createdAt", v.createdAt)
        }))
        put("records", JSONArray(s.records.map { r ->
            JSONObject().put("id", r.id).put("vehicleId", r.vehicleId).put("date", r.date).put("odometer", r.odometer)
                .put("title", r.title).put("categories", r.categories).put("workshopName", r.workshopName)
                .put("workshopAddress", r.workshopAddress).put("latitude", r.latitude ?: JSONObject.NULL)
                .put("longitude", r.longitude ?: JSONObject.NULL).put("totalCost", r.totalCost)
                .put("notes", r.notes).put("createdAt", r.createdAt)
        }))
        put("items", JSONArray(s.items.map { i ->
            JSONObject().put("id", i.id).put("recordId", i.recordId).put("name", i.name).put("price", i.price)
        }))
        put("reminders", JSONArray(s.reminders.map { r ->
            JSONObject().put("id", r.id).put("vehicleId", r.vehicleId).put("title", r.title).put("category", r.category)
                .put("dueDate", r.dueDate ?: JSONObject.NULL).put("dueOdometer", r.dueOdometer ?: JSONObject.NULL)
                .put("baseOdometer", r.baseOdometer ?: JSONObject.NULL).put("baseDate", r.baseDate ?: JSONObject.NULL)
                .put("notes", r.notes).put("isDone", r.isDone)
        }))
    }.toString(2)

    fun parseBackup(json: String): GarageRepository.Snapshot {
        val o = JSONObject(json)
        require(o.optString("app") == "RekodAuto") { "Not a RekodAuto backup file" }
        fun JSONObject.optLongOrNull(k: String) = if (isNull(k) || !has(k)) null else getLong(k)
        fun JSONObject.optIntOrNull(k: String) = if (isNull(k) || !has(k)) null else getInt(k)
        fun JSONObject.optDoubleOrNull(k: String) = if (isNull(k) || !has(k)) null else getDouble(k)
        fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
        return GarageRepository.Snapshot(
            vehicles = o.getJSONArray("vehicles").objects().map {
                Vehicle(it.getLong("id"), it.getString("nickname"), it.optString("make"), it.optString("model"),
                    it.optIntOrNull("year"), it.optString("plateNumber"), it.optString("fuelType", "Petrol"),
                    it.optInt("currentOdometer"), it.optLong("odometerUpdatedAt"), it.optLong("colorArgb", 0xFFF5B13D),
                    it.optLong("createdAt"))
            },
            records = o.getJSONArray("records").objects().map {
                ServiceRecord(it.getLong("id"), it.getLong("vehicleId"), it.getLong("date"), it.getInt("odometer"),
                    it.getString("title"), it.optString("categories"), it.optString("workshopName"),
                    it.optString("workshopAddress"), it.optDoubleOrNull("latitude"), it.optDoubleOrNull("longitude"),
                    it.optDouble("totalCost", 0.0), it.optString("notes"), null, it.optLong("createdAt"))
            },
            items = o.getJSONArray("items").objects().map {
                ServiceItem(it.getLong("id"), it.getLong("recordId"), it.getString("name"), it.getDouble("price"))
            },
            reminders = o.getJSONArray("reminders").objects().map {
                Reminder(it.getLong("id"), it.getLong("vehicleId"), it.getString("title"), it.getString("category"),
                    it.optLongOrNull("dueDate"), it.optIntOrNull("dueOdometer"), it.optIntOrNull("baseOdometer"),
                    it.optLongOrNull("baseDate"), it.optString("notes"), it.optBoolean("isDone"))
            },
        )
    }
}
