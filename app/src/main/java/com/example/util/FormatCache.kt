package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reusable, thread-safe formatter cache to eliminate per-row SimpleDateFormat
 * and NumberFormat allocations during LazyColumn scrolling.
 */
object FormatCache {

    private val localeIn = Locale("en", "IN")

    private val currencyFormatter = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(localeIn).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
    }

    private val wholeCurrencyFormatter = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(localeIn).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
    }

    private val txTimeShortFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("h:mm a, d MMM", Locale.getDefault())
    }

    private val txTimeFullFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault())
    }

    private val deletedTimeFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())
    }

    private val dayMonthFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("d MMM", Locale.getDefault())
    }

    private val dayMonthYearFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    }

    private val monthYearFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    }

    private val monthYearShortFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("MMM yyyy", Locale.getDefault())
    }

    private val monthShortFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("MMM", Locale.getDefault())
    }

    private val dayOfWeekShortFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("EEE", Locale.getDefault())
    }

    private val dayHeaderShortFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("EEE, d MMM", Locale.getDefault())
    }

    private val dayHeaderFullFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())
    }

    fun formatCurrency(amount: Double): String =
        currencyFormatter.get()!!.format(amount)

    fun formatCurrencyWhole(amount: Double): String =
        wholeCurrencyFormatter.get()!!.format(amount)

    fun formatTxTimeShort(timestamp: Long): String =
        txTimeShortFormatter.get()!!.format(Date(timestamp))

    fun formatTxTimeFull(timestamp: Long): String =
        txTimeFullFormatter.get()!!.format(Date(timestamp))

    fun formatDeletedTime(timestamp: Long): String =
        deletedTimeFormatter.get()!!.format(Date(timestamp))

    fun formatDayMonth(timestamp: Long): String =
        dayMonthFormatter.get()!!.format(Date(timestamp))

    fun formatDayMonthYear(timestamp: Long): String =
        dayMonthYearFormatter.get()!!.format(Date(timestamp))

    fun formatMonthYear(timestamp: Long): String =
        monthYearFormatter.get()!!.format(Date(timestamp))

    fun formatMonthYearShort(timestamp: Long): String =
        monthYearShortFormatter.get()!!.format(Date(timestamp))

    fun formatMonthShort(timestamp: Long): String =
        monthShortFormatter.get()!!.format(Date(timestamp))

    fun formatDayOfWeekShort(timestamp: Long): String =
        dayOfWeekShortFormatter.get()!!.format(Date(timestamp))

    fun formatDayHeaderShort(timestamp: Long): String =
        dayHeaderShortFormatter.get()!!.format(Date(timestamp))

    fun formatDayHeaderFull(timestamp: Long): String =
        dayHeaderFullFormatter.get()!!.format(Date(timestamp))
}
