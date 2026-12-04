package com.example.util

import androidx.compose.ui.graphics.Color
import com.example.data.AppLanguage
import com.example.data.WeekStartDay
import java.util.Calendar
import java.util.Locale

data class DaySlot(
    val dateKey: String,
    val isoDayOfWeek: Int, // 1=Mon..7=Sun
    val dayOfMonth: Int,
    val isToday: Boolean,
    val shortLabelEn: String,
    val shortLabelBn: String
) {
    fun shortLabel(lang: AppLanguage): String = if (lang == AppLanguage.BN) shortLabelBn else shortLabelEn
}

object DateTimeUtils {

    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun localizeDigits(input: String, lang: AppLanguage): String {
        if (lang != AppLanguage.BN) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(bnDigits[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun dateKeyOf(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return dateKeyOf(cal)
    }

    fun minutesOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun secondsOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)
    }

    /** Returns ISO weekday: 1=Mon, 2=Tue, 3=Wed, 4=Thu, 5=Fri, 6=Sat, 7=Sun */
    fun isoDayOfWeek(cal: Calendar): Int {
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun todayIsoDayOfWeek(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return isoDayOfWeek(cal)
    }

    fun shortWeekday(isoDay: Int, lang: AppLanguage): String = when (isoDay) {
        1 -> if (lang == AppLanguage.BN) "সোম" else "Mon"
        2 -> if (lang == AppLanguage.BN) "মঙ্গল" else "Tue"
        3 -> if (lang == AppLanguage.BN) "বুধ" else "Wed"
        4 -> if (lang == AppLanguage.BN) "বৃহঃ" else "Thu"
        5 -> if (lang == AppLanguage.BN) "শুক্র" else "Fri"
        6 -> if (lang == AppLanguage.BN) "শনি" else "Sat"
        7 -> if (lang == AppLanguage.BN) "রবি" else "Sun"
        else -> ""
    }

    fun fullWeekday(isoDay: Int, lang: AppLanguage): String = when (isoDay) {
        1 -> if (lang == AppLanguage.BN) "সোমবার" else "Monday"
        2 -> if (lang == AppLanguage.BN) "মঙ্গলবার" else "Tuesday"
        3 -> if (lang == AppLanguage.BN) "বুধবার" else "Wednesday"
        4 -> if (lang == AppLanguage.BN) "বৃহস্পতিবার" else "Thursday"
        5 -> if (lang == AppLanguage.BN) "শুক্রবার" else "Friday"
        6 -> if (lang == AppLanguage.BN) "শনিবার" else "Saturday"
        7 -> if (lang == AppLanguage.BN) "রবিবার" else "Sunday"
        else -> ""
    }

    private val enMonths = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val enMonthsShort = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val bnMonths = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    fun formatDateFull(nowMillis: Long, lang: AppLanguage): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        return if (lang == AppLanguage.BN) {
            localizeDigits("$day ${bnMonths[month]}, $year", lang)
        } else {
            "${enMonths[month]} $day, $year"
        }
    }

    fun formatDateShort(nowMillis: Long, lang: AppLanguage): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH)
        val iso = isoDayOfWeek(cal)
        return if (lang == AppLanguage.BN) {
            localizeDigits("${shortWeekday(iso, lang)}, $day ${bnMonths[month]}", lang)
        } else {
            "${shortWeekday(iso, lang)}, ${enMonthsShort[month]} $day"
        }
    }

    fun formatMinutes(minutes: Int, is24Hour: Boolean, lang: AppLanguage): String {
        val safe = ((minutes % 1440) + 1440) % 1440
        val h = safe / 60
        val m = safe % 60
        val raw = if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", h, m)
        } else {
            val h12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            val period = if (h < 12) {
                if (lang == AppLanguage.BN) "AM" else "AM"
            } else {
                if (lang == AppLanguage.BN) "PM" else "PM"
            }
            String.format(Locale.US, "%d:%02d %s", h12, m, period)
        }
        return localizeDigits(raw, lang)
    }

    fun formatLiveClock(
        nowMillis: Long,
        is24Hour: Boolean,
        showSeconds: Boolean,
        lang: AppLanguage
    ): Pair<String, String?> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val s = cal.get(Calendar.SECOND)
        val displayH = if (is24Hour) h else when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val main = if (showSeconds) {
            String.format(Locale.US, "%02d:%02d:%02d", displayH, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", displayH, m)
        }
        val period = if (is24Hour) null else if (h < 12) "AM" else "PM"
        return localizeDigits(main, lang) to period
    }

    fun formatTimerMmSs(totalSeconds: Int, lang: AppLanguage): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return localizeDigits(String.format(Locale.US, "%02d:%02d", m, s), lang)
    }

    fun formatCountdown(secondsUntil: Int, lang: AppLanguage): String {
        val safe = secondsUntil.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        val raw = when {
            hrs > 0 -> String.format(Locale.US, "%dh %02dm %02ds", hrs, mins, secs)
            mins > 0 -> String.format(Locale.US, "%dm %02ds", mins, secs)
            else -> String.format(Locale.US, "%ds", secs)
        }
        return if (lang == AppLanguage.BN) {
            localizeDigits(
                raw.replace("h", "ঘ").replace("m", "মি").replace("s", "সে"),
                lang
            )
        } else raw
    }

    fun currentWeekSlots(
        weekStartDay: WeekStartDay,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DaySlot> {
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayKey = dateKeyOf(todayCal)

        val startCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            firstDayOfWeek = weekStartDay.calendarConstant
            val target = weekStartDay.calendarConstant
            var diff = get(Calendar.DAY_OF_WEEK) - target
            if (diff < 0) diff += 7
            add(Calendar.DAY_OF_MONTH, -diff)
        }

        return (0 until 7).map { offset ->
            val c = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
            val iso = isoDayOfWeek(c)
            val key = dateKeyOf(c)
            DaySlot(
                dateKey = key,
                isoDayOfWeek = iso,
                dayOfMonth = c.get(Calendar.DAY_OF_MONTH),
                isToday = key == todayKey,
                shortLabelEn = shortWeekday(iso, AppLanguage.EN),
                shortLabelBn = shortWeekday(iso, AppLanguage.BN)
            )
        }
    }

    fun orderedWeekdays(weekStartDay: WeekStartDay): List<Int> = when (weekStartDay) {
        WeekStartDay.SATURDAY -> listOf(6, 7, 1, 2, 3, 4, 5)
        WeekStartDay.SUNDAY -> listOf(7, 1, 2, 3, 4, 5, 6)
        WeekStartDay.MONDAY -> listOf(1, 2, 3, 4, 5, 6, 7)
    }

    fun parseColorSafe(hex: String, fallback: Color = Color(0xFF10B981)): Color {
        return try {
            val cleaned = hex.trim().removePrefix("#")
            val parsed = when (cleaned.length) {
                6 -> (0xFF000000L or cleaned.toLong(16))
                8 -> cleaned.toLong(16)
                else -> return fallback
            }
            Color(parsed)
        } catch (_: Exception) {
            fallback
        }
    }

    fun colorToHex(color: Color): String {
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
    }
}
