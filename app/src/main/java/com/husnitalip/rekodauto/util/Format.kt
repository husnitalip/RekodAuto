package com.husnitalip.rekodauto.util

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fmt {
    private val money = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2; maximumFractionDigits = 2
    }
    private val moneyShort = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }
    private val km = NumberFormat.getIntegerInstance(Locale.US)
    private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

    fun rm(v: Double) = "RM ${money.format(v)}"
    fun rmShort(v: Double) = "RM ${moneyShort.format(v)}"
    fun km(v: Int) = "${km.format(v)} km"
    fun num(v: Int): String = km.format(v)
    fun date(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dateFmt)
    fun date(d: LocalDate): String = d.format(dateFmt)
    fun month(d: LocalDate): String = d.format(monthFmt)

    fun daysPhrase(days: Long): String = when {
        days < -1 -> "${-days} days overdue"
        days == -1L -> "1 day overdue"
        days == 0L -> "due today"
        days == 1L -> "due tomorrow"
        days < 60 -> "in $days days"
        else -> "in ${days / 30} months"
    }

    fun kmPhrase(kmLeft: Int): String =
        if (kmLeft <= 0) "${km(-kmLeft)} overdue" else "in ${km(kmLeft)}"
}

fun String.toDoubleSafe(): Double = replace(",", "").trim().toDoubleOrNull() ?: 0.0
fun String.toIntSafe(): Int? = replace(",", "").trim().toIntOrNull()
