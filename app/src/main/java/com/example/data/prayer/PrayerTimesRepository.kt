package com.example.data.prayer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

interface PrayerTimesRepository {
    suspend fun fetchDailyPrayerTimes(
        latitude: Double,
        longitude: Double,
        dateKey: String,
    ): Result<Map<String, String>>
}

class AladhanPrayerTimesRepository : PrayerTimesRepository {

    override suspend fun fetchDailyPrayerTimes(
        latitude: Double,
        longitude: Double,
        dateKey: String,
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        val parts = parseDateKey(dateKey)
        val networkResult = runCatching {
            val apiDate = if (parts != null) {
                String.format(Locale.US, "%02d-%02d-%04d", parts.third, parts.second, parts.first)
            } else {
                ""
            }
            val path = if (apiDate.isNotEmpty()) apiDate else ""
            val url = "https://api.aladhan.com/v1/timings/$path?latitude=$latitude&longitude=$longitude"
            val body = httpGetString(url)
            parseAladhanTimings(body)
        }
        if (networkResult.isSuccess) {
            return@withContext networkResult
        }
        // Offline / error fallback: accurate astronomical calculation using city coordinates
        if (parts != null) {
            val tzHours = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0
            return@withContext Result.success(
                calculateLocalPrayerTimes(
                    year = parts.first,
                    month = parts.second,
                    day = parts.third,
                    latitude = latitude,
                    longitude = longitude,
                    timeZoneOffsetHours = tzHours,
                ),
            )
        }
        networkResult
    }

    private fun httpGetString(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private val TIME_REGEX = Regex("""\b(\d{1,2}):(\d{2})\b""")
        private val TIMINGS_BLOCK_REGEX = Regex(""""timings"\s*:\s*\{([^}]*)\}""")

        internal fun parseAladhanTimings(jsonBody: String): Map<String, String> {
            val block = TIMINGS_BLOCK_REGEX.find(jsonBody)?.groupValues?.get(1)
                ?: error("Missing timings object")
            val names = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
            val result = linkedMapOf<String, String>()
            for (name in names) {
                val fieldRegex = Regex(""""$name"\s*:\s*"([^"]+)"""")
                val raw = fieldRegex.find(block)?.groupValues?.get(1)?.trim()
                    ?: error("Missing $name timing")
                val match = TIME_REGEX.find(raw) ?: error("Invalid $name timing: $raw")
                val h = match.groupValues[1].toInt().coerceIn(0, 23)
                val m = match.groupValues[2].toInt().coerceIn(0, 59)
                result[name] = String.format(Locale.US, "%02d:%02d", h, m)
            }
            return result
        }

        internal fun parseDateKey(dateKey: String): Triple<Int, Int, Int>? {
            val tokens = dateKey.trim().split("-")
            if (tokens.size != 3) return null
            val year = tokens[0].toIntOrNull() ?: return null
            val month = tokens[1].toIntOrNull() ?: return null
            val day = tokens[2].toIntOrNull() ?: return null
            if (month !in 1..12 || day !in 1..31) return null
            return Triple(year, month, day)
        }
    }
}

fun buildNamazSyncKey(dateKey: String, city: String, latitude: Double, longitude: Double): String {
    val cleanCity = city.trim().lowercase(Locale.US).replace("|", "_")
    return String.format(Locale.US, "%s|%s|%.2f|%.2f", dateKey.trim(), cleanCity, latitude, longitude)
}

/**
 * Standard NOAA / PrayTimes astronomical calculation (MWL: Fajr 18°, Isha 17°, Shafi Asr factor 1).
 * Used as an offline fallback when Aladhan API is unreachable.
 */
internal fun calculateLocalPrayerTimes(
    year: Int,
    month: Int,
    day: Int,
    latitude: Double,
    longitude: Double,
    timeZoneOffsetHours: Double,
): Map<String, String> {
    val jd = julianDay(year, month, day) - longitude / (15.0 * 24.0)
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
    val e = 23.439 - 0.00000036 * d

    val ra = radToDeg(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
    val decl = radToDeg(asin(sinDeg(e) * sinDeg(l)))
    val eqt = q / 15.0 - fixHour(ra)

    val dhuhr = fixHour(12.0 + timeZoneOffsetHours - longitude / 15.0 - eqt)

    val fajr = dhuhr - hourAngle(latitude, decl, -18.0) / 15.0
    val asrAlt = radToDeg(atan(1.0 / (1.0 + tanDeg(abs(latitude - decl)))))
    val asr = dhuhr + hourAngle(latitude, decl, asrAlt) / 15.0
    val maghrib = dhuhr + hourAngle(latitude, decl, -0.833) / 15.0
    val isha = dhuhr + hourAngle(latitude, decl, -17.0) / 15.0

    return linkedMapOf(
        "Fajr" to formatDecimalHour(fajr),
        "Dhuhr" to formatDecimalHour(dhuhr),
        "Asr" to formatDecimalHour(asr),
        "Maghrib" to formatDecimalHour(maghrib),
        "Isha" to formatDecimalHour(isha),
    )
}

private fun julianDay(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
        y -= 1
        m += 12
    }
    val a = floor(y / 100.0)
    val b = 2.0 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
}

private fun hourAngle(lat: Double, decl: Double, altitudeDeg: Double): Double {
    val cosH = (sinDeg(altitudeDeg) - sinDeg(lat) * sinDeg(decl)) /
        (cosDeg(lat) * cosDeg(decl))
    return radToDeg(acos(cosH.coerceIn(-1.0, 1.0)))
}

private fun formatDecimalHour(hour: Double): String {
    val wrapped = fixHour(hour)
    val totalMinutes = (wrapped * 60.0).roundToInt() % (24 * 60)
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

private fun fixAngle(a: Double): Double {
    var res = a % 360.0
    if (res < 0.0) res += 360.0
    return res
}

private fun fixHour(h: Double): Double {
    var res = h % 24.0
    if (res < 0.0) res += 24.0
    return res
}

private fun sinDeg(d: Double): Double = sin(d * PI / 180.0)
private fun cosDeg(d: Double): Double = cos(d * PI / 180.0)
private fun tanDeg(d: Double): Double = tan(d * PI / 180.0)
private fun radToDeg(r: Double): Double = r * 180.0 / PI
