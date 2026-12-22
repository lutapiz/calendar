package com.example.data

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline Kerala State Calendar repository backed by the user-uploaded
 * `calendar_database_2026_2027.json` asset, seamlessly extended across every day of 2026–2027.
 */
class KeralaCalendarRepository(context: Context) {

    private data class JsonDayRecord(
        val englishDate: String,
        val malayalamDate: String,
        val star: String,
        val tithi: String,
        val holidays: List<String>
    )

    private val officialRecords: Map<String, JsonDayRecord>

    init {
        officialRecords = loadOfficialDataset(context.applicationContext)
    }

    private fun loadOfficialDataset(context: Context): Map<String, JsonDayRecord> {
        val map = mutableMapOf<String, JsonDayRecord>()
        try {
            val rawJson = context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
            val root = JSONObject(rawJson)
            listOf("calendar_2026", "calendar_2027").forEach { key ->
                val arr: JSONArray = root.optJSONArray(key) ?: return@forEach
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val eng = obj.optString("englishDate").trim()
                    if (eng.isEmpty()) continue
                    val mal = obj.optString("malayalamDate").trim()
                    val star = obj.optString("star").trim()
                    val rawTithi = obj.optString("tithi").trim()
                    val cleanTithi = if (rawTithi.equals("ThTrayodashi", ignoreCase = true)) {
                        "Trayodashi"
                    } else {
                        rawTithi
                    }
                    val holidayArr = obj.optJSONArray("holidays")
                    val holidays = buildList {
                        if (holidayArr != null) {
                            for (j in 0 until holidayArr.length()) {
                                val h = holidayArr.optString(j).trim()
                                if (h.isNotEmpty()) add(h)
                            }
                        }
                    }
                    map[eng] = JsonDayRecord(eng, mal, star, cleanTithi, holidays)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse $ASSET_FILE", e)
        }
        return map
    }

    fun getDayDetails(date: CalendarDate): KeralaDayDetails {
        val iso = date.toIso()
        val computedMal = computeKollavarsham(date)
        val anchorEpoch = CalendarDate(2026, 1, 1).toEpochDay()
        val deltaDays = (date.toEpochDay() - anchorEpoch).toInt()
        val starIndex = floorMod(ROHINI_INDEX + deltaDays, NAKSHATRAS.size)
        val tithiIndex = floorMod(TRAYODASHI_INDEX + deltaDays, TITHIS.size)

        val official = officialRecords[iso]
        val malYear: Int
        val malMonth: String
        val malDay: Int
        val star: String
        val tithi: String
        val datasetHolidays: List<String>

        if (official != null) {
            val parts = official.malayalamDate.split(" ")
            malYear = parts.getOrNull(0)?.toIntOrNull() ?: computedMal.first
            malMonth = parts.getOrNull(1) ?: computedMal.second
            malDay = parts.getOrNull(2)?.toIntOrNull() ?: computedMal.third
            star = official.star.ifBlank { NAKSHATRAS[starIndex] }
            tithi = official.tithi.ifBlank { TITHIS[tithiIndex] }
            datasetHolidays = official.holidays
        } else {
            malYear = computedMal.first
            malMonth = computedMal.second
            malDay = computedMal.third
            star = NAKSHATRAS[starIndex]
            tithi = TITHIS[tithiIndex]
            datasetHolidays = emptyList()
        }

        val govtHolidays = KERALA_GOVT_HOLIDAYS[iso].orEmpty()
        val holidays = mergeHolidays(govtHolidays, datasetHolidays)

        val malMonthScript = toMalayalamMonth(malMonth)
        val malLabelEnglish = "$malYear $malMonth $malDay"
        val malLabelScript = "$malYear $malMonthScript $malDay"
        val starMalayalam = toMalayalamStar(star)
        val tithiMalayalam = toMalayalamTithi(tithi)

        val paksham = if (tithiIndex < 15 || tithi.equals("Purnima", ignoreCase = true)) {
            "Shukla Paksham"
        } else {
            "Krishna Paksham"
        }
        val pakshamMalayalam = if (paksham == "Shukla Paksham") "ശുക്ലപക്ഷം" else "കൃഷ്ണപക്ഷം"

        val moonPhase = when {
            tithi.equals("Purnima", ignoreCase = true) -> MoonPhase.FULL
            tithi.equals("Amavasya", ignoreCase = true) -> MoonPhase.NEW
            tithi.equals("Ashtami", ignoreCase = true) && paksham == "Shukla Paksham" -> MoonPhase.FIRST_QUARTER
            tithi.equals("Ashtami", ignoreCase = true) && paksham == "Krishna Paksham" -> MoonPhase.LAST_QUARTER
            else -> MoonPhase.NONE
        }

        val timings = computeKeralaTimings(date)

        return KeralaDayDetails(
            date = date,
            malayalamYear = malYear,
            malayalamMonth = malMonth,
            malayalamMonthScript = malMonthScript,
            malayalamDay = malDay,
            malayalamDateLabel = malLabelScript,
            malayalamDateEnglish = malLabelEnglish,
            star = star,
            starMalayalam = starMalayalam,
            tithi = tithi,
            tithiMalayalam = tithiMalayalam,
            paksham = paksham,
            pakshamMalayalam = pakshamMalayalam,
            moonPhase = moonPhase,
            holidays = holidays,
            sunrise = timings.sunrise,
            sunset = timings.sunset,
            rahuKalam = timings.rahuKalam,
            gulikaKalam = timings.gulikaKalam,
            yamaganda = timings.yamaganda,
            fromOfficialDataset = official != null
        )
    }

    /** Returns the Malayalam month span header in Malayalam script (e.g. "വൃശ്ചികം – ധനു 1202"). */
    fun getMonthMalayalamHeader(year: Int, month: Int): String {
        val first = getDayDetails(CalendarDate(year, month, 1))
        val last = getDayDetails(CalendarDate(year, month, CalendarDate.lengthOfMonth(year, month)))
        return if (first.malayalamMonthScript == last.malayalamMonthScript) {
            "${first.malayalamMonthScript} ${first.malayalamYear}"
        } else if (first.malayalamYear == last.malayalamYear) {
            "${first.malayalamMonthScript} – ${last.malayalamMonthScript} ${first.malayalamYear}"
        } else {
            "${first.malayalamMonthScript} ${first.malayalamYear} – ${last.malayalamMonthScript} ${last.malayalamYear}"
        }
    }

    /** Compact Malayalam month span without year for year-view mini-month cards (e.g. "ധനു – മകരം"). */
    fun getMonthMalayalamCompactSpan(year: Int, month: Int): String {
        val first = getDayDetails(CalendarDate(year, month, 1))
        val last = getDayDetails(CalendarDate(year, month, CalendarDate.lengthOfMonth(year, month)))
        return if (first.malayalamMonthScript == last.malayalamMonthScript) {
            first.malayalamMonthScript
        } else {
            "${first.malayalamMonthScript} – ${last.malayalamMonthScript}"
        }
    }

    fun getHolidaysForMonth(year: Int, month: Int): List<KeralaDayDetails> {
        val daysInMonth = CalendarDate.lengthOfMonth(year, month)
        return (1..daysInMonth)
            .map { getDayDetails(CalendarDate(year, month, it)) }
            .filter { it.hasHoliday }
    }

    fun getHolidaysForYear(year: Int): List<KeralaDayDetails> {
        val allDates = (officialRecords.keys + KERALA_GOVT_HOLIDAYS.keys)
            .mapNotNull { CalendarDate.parseIso(it) }
            .filter { it.year == year }
            .distinct()
            .sorted()
        return allDates
            .map { getDayDetails(it) }
            .filter { it.hasHoliday }
    }

    private fun mergeHolidays(primary: List<String>, secondary: List<String>): List<String> {
        if (primary.isEmpty()) return secondary
        if (secondary.isEmpty()) return primary
        val result = primary.toMutableList()
        val seenKeys = primary.map { it.lowercase().replace(Regex("[^a-z0-9]"), "") }.toMutableSet()
        secondary.forEach { item ->
            val key = item.lowercase().replace(Regex("[^a-z0-9]"), "")
            val alreadyCovered = seenKeys.any { existing ->
                existing.contains(key) || key.contains(existing)
            }
            if (!alreadyCovered) {
                result.add(item)
                seenKeys.add(key)
            }
        }
        return result
    }

    private fun computeKollavarsham(date: CalendarDate): Triple<Int, String, Int> {
        var active = MALAYALAM_MONTH_STARTS.first()
        for (start in MALAYALAM_MONTH_STARTS) {
            if (start.date <= date) {
                active = start
            } else {
                break
            }
        }
        val day = (active.date.daysUntil(date).toInt() + 1).coerceAtLeast(1)
        return Triple(active.malYear, active.monthName, day)
    }

    private data class DayTimings(
        val sunrise: String,
        val sunset: String,
        val rahuKalam: String,
        val gulikaKalam: String,
        val yamaganda: String
    )

    private fun computeKeralaTimings(date: CalendarDate): DayTimings {
        val (sunrise, sunset) = SEASONAL_SUN_TIMES[date.month - 1]
        val dow = date.dayOfWeekIndex() // 0=Sun..6=Sat
        return DayTimings(
            sunrise = sunrise,
            sunset = sunset,
            rahuKalam = RAHU_KALAM_BY_DOW[dow],
            gulikaKalam = GULIKA_BY_DOW[dow],
            yamaganda = YAMAGANDA_BY_DOW[dow]
        )
    }

    private data class MalMonthStart(
        val date: CalendarDate,
        val malYear: Int,
        val monthName: String
    )

    private fun floorMod(value: Int, modulus: Int): Int {
        val r = value % modulus
        return if (r < 0) r + modulus else r
    }

    companion object {
        private const val TAG = "KeralaCalendarRepo"
        private const val ASSET_FILE = "calendar_database_2026_2027.json"

        private val MALAYALAM_MONTH_STARTS = listOf(
            MalMonthStart(CalendarDate(2025, 12, 16), 1201, "Dhanu"),
            MalMonthStart(CalendarDate(2026, 1, 15), 1201, "Makaram"),
            MalMonthStart(CalendarDate(2026, 2, 13), 1201, "Kumbham"),
            MalMonthStart(CalendarDate(2026, 3, 15), 1201, "Meenam"),
            MalMonthStart(CalendarDate(2026, 4, 14), 1201, "Medam"),
            MalMonthStart(CalendarDate(2026, 5, 15), 1201, "Edavam"),
            MalMonthStart(CalendarDate(2026, 6, 15), 1201, "Mithunam"),
            MalMonthStart(CalendarDate(2026, 7, 17), 1201, "Karkidakam"),
            MalMonthStart(CalendarDate(2026, 8, 17), 1202, "Chingam"),
            MalMonthStart(CalendarDate(2026, 9, 17), 1202, "Kanni"),
            MalMonthStart(CalendarDate(2026, 10, 17), 1202, "Thulam"),
            MalMonthStart(CalendarDate(2026, 11, 16), 1202, "Vrischikam"),
            MalMonthStart(CalendarDate(2026, 12, 16), 1202, "Dhanu"),
            MalMonthStart(CalendarDate(2027, 1, 15), 1202, "Makaram"),
            MalMonthStart(CalendarDate(2027, 2, 13), 1202, "Kumbham"),
            MalMonthStart(CalendarDate(2027, 3, 15), 1202, "Meenam"),
            MalMonthStart(CalendarDate(2027, 4, 14), 1202, "Medam"),
            MalMonthStart(CalendarDate(2027, 5, 15), 1202, "Edavam"),
            MalMonthStart(CalendarDate(2027, 6, 15), 1202, "Mithunam"),
            MalMonthStart(CalendarDate(2027, 7, 17), 1202, "Karkidakam"),
            MalMonthStart(CalendarDate(2027, 8, 17), 1203, "Chingam"),
            MalMonthStart(CalendarDate(2027, 9, 17), 1203, "Kanni"),
            MalMonthStart(CalendarDate(2027, 10, 17), 1203, "Thulam"),
            MalMonthStart(CalendarDate(2027, 11, 16), 1203, "Vrischikam"),
            MalMonthStart(CalendarDate(2027, 12, 16), 1203, "Dhanu")
        )

        private val NAKSHATRAS = listOf(
            "Ashwathi", "Bharani", "Karthika", "Rohini", "Makayiram", "Thiruvathira",
            "Punartham", "Pooyam", "Ayilyam", "Magha", "Pooram", "Uthram",
            "Atham", "Chithira", "Chothi", "Vishakham", "Anizham", "Thrikketta",
            "Moolam", "Pooradam", "Uthradam", "Thiruvonam", "Avittam", "Chathayam",
            "Pooruruttathi", "Uthrattathi", "Revathi"
        )
        private const val ROHINI_INDEX = 3 // anchored to 2026-01-01 JSON record

        private val TITHIS = listOf(
            "Prathama", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
            "Shashti", "Saptami", "Ashtami", "Navami", "Dashami",
            "Ekadasi", "Dwadasi", "Trayodashi", "Chaturdashi", "Purnima",
            "Prathama", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
            "Shashti", "Saptami", "Ashtami", "Navami", "Dashami",
            "Ekadasi", "Dwadasi", "Trayodashi", "Chaturdashi", "Amavasya"
        )
        private const val TRAYODASHI_INDEX = 12 // anchored to 2026-01-01 JSON record

        // Representative Kerala (Kochi / Thiruvananthapuram IST) seasonal sunrise/sunset by month
        private val SEASONAL_SUN_TIMES = listOf(
            "6:46 AM" to "6:20 PM",
            "6:42 AM" to "6:31 PM",
            "6:28 AM" to "6:34 PM",
            "6:09 AM" to "6:35 PM",
            "5:58 AM" to "6:41 PM",
            "5:59 AM" to "6:48 PM",
            "6:06 AM" to "6:48 PM",
            "6:10 AM" to "6:39 PM",
            "6:08 AM" to "6:21 PM",
            "6:06 AM" to "6:04 PM",
            "6:12 AM" to "5:56 PM",
            "6:28 AM" to "6:03 PM"
        )

        // Traditional Kerala Rahu, Gulika & Yamaganda Kalam by weekday (0 = Sun .. 6 = Sat)
        private val RAHU_KALAM_BY_DOW = listOf(
            "4:30 – 6:00 PM", // Sun
            "7:30 – 9:00 AM", // Mon
            "3:00 – 4:30 PM", // Tue
            "12:00 – 1:30 PM", // Wed
            "1:30 – 3:00 PM", // Thu
            "10:30 – 12:00 PM", // Fri
            "9:00 – 10:30 AM" // Sat
        )

        private val GULIKA_BY_DOW = listOf(
            "3:00 – 4:30 PM",
            "1:30 – 3:00 PM",
            "12:00 – 1:30 PM",
            "10:30 – 12:00 PM",
            "9:00 – 10:30 AM",
            "7:30 – 9:00 AM",
            "6:00 – 7:30 AM"
        )

        private val YAMAGANDA_BY_DOW = listOf(
            "12:00 – 1:30 PM",
            "10:30 – 12:00 PM",
            "9:00 – 10:30 AM",
            "7:30 – 9:00 AM",
            "6:00 – 7:30 AM",
            "3:00 – 4:30 PM",
            "1:30 – 3:00 PM"
        )

        private val MALAYALAM_MONTH_SCRIPT = mapOf(
            "chingam" to "ചിങ്ങം",
            "kanni" to "കന്നി",
            "thulam" to "തുലാം",
            "tulam" to "തുലാം",
            "vrischikam" to "വൃശ്ചികം",
            "vrishchikam" to "വൃശ്ചികം",
            "dhanu" to "ധനു",
            "makaram" to "മകരം",
            "kumbham" to "കുംഭം",
            "meenam" to "മീനം",
            "medam" to "മേടം",
            "edavam" to "ഇടവം",
            "idavam" to "ഇടവം",
            "mithunam" to "മിഥുനം",
            "karkidakam" to "കർക്കടകം",
            "karkitakam" to "കർക്കടകം"
        )

        private val NAKSHATRA_MALAYALAM = mapOf(
            "ashwathi" to "അശ്വതി",
            "bharani" to "ഭരണി",
            "karthika" to "കാർത്തിക",
            "rohini" to "രോഹിണി",
            "makayiram" to "മകയിരം",
            "makaram" to "മകയിരം",
            "thiruvathira" to "തിരുവാതിര",
            "punartham" to "പുണർതം",
            "pooyam" to "പൂയം",
            "ayilyam" to "ആയില്യം",
            "magha" to "മകം",
            "pooram" to "പൂരം",
            "uthram" to "ഉത്രം",
            "atham" to "അത്തം",
            "chithira" to "ചിത്തിര",
            "chothi" to "ചോതി",
            "vishakham" to "വിശാഖം",
            "anizham" to "അനിഴം",
            "thrikketta" to "തൃക്കേട്ട",
            "moolam" to "മൂലം",
            "pooradam" to "പൂരാടം",
            "uthradam" to "ഉത്രാടം",
            "thiruvonam" to "തിരുവോണം",
            "sravana" to "തിരുവോണം",
            "avittam" to "അവിട്ടം",
            "chathayam" to "ചതയം",
            "pooruruttathi" to "പൂരൂരുട്ടാതി",
            "uthrattathi" to "ഉത്രട്ടാതി",
            "revathi" to "രേവതി"
        )

        private val TITHI_MALAYALAM = mapOf(
            "prathama" to "പ്രഥമ",
            "dwitiya" to "ദ്വിതീയ",
            "tritiya" to "തൃതീയ",
            "chaturthi" to "ചതുർത്ഥി",
            "panchami" to "പഞ്ചമി",
            "shashti" to "ഷഷ്ഠി",
            "saptami" to "സപ്തമി",
            "ashtami" to "അഷ്ടമി",
            "navami" to "നവമി",
            "dashami" to "ദശമി",
            "ekadasi" to "ഏകാദശി",
            "dwadasi" to "ദ്വാദശി",
            "trayodashi" to "ത്രയോദശി",
            "thtrayodashi" to "ത്രയോദശി",
            "chaturdashi" to "ചതുർദ്ദശി",
            "purnima" to "പൗർണമി",
            "amavasya" to "അമാവാസി"
        )

        fun toMalayalamMonth(english: String): String =
            MALAYALAM_MONTH_SCRIPT[english.trim().lowercase()] ?: english

        fun toMalayalamStar(english: String): String =
            NAKSHATRA_MALAYALAM[english.trim().lowercase()] ?: english

        fun toMalayalamTithi(english: String): String =
            TITHI_MALAYALAM[english.trim().lowercase()] ?: english

        // Official Kerala Government Public Holidays (G.O.(P) No.14/2025/GAD for 2026
        // and G.O.(P) No.22/2026/GAD for 2027), plus major festivals falling on Sun / 2nd Sat.
        private val KERALA_GOVT_HOLIDAYS: Map<String, List<String>> = mapOf(
            // --- 2026 ---
            "2026-01-02" to listOf("Mannam Jayanthi"),
            "2026-01-26" to listOf("Republic Day"),
            "2026-02-15" to listOf("Maha Shivaratri"),
            "2026-03-20" to listOf("Id-ul-Fitr (Ramzan)"),
            "2026-04-02" to listOf("Maundy Thursday"),
            "2026-04-03" to listOf("Good Friday"),
            "2026-04-05" to listOf("Easter"),
            "2026-04-14" to listOf("Dr. B.R. Ambedkar Jayanthi"),
            "2026-04-15" to listOf("Vishu"),
            "2026-05-01" to listOf("May Day (Labour Day)"),
            "2026-05-27" to listOf("Id-ul-Ad'ha (Bakrid)"),
            "2026-06-25" to listOf("Muharram"),
            "2026-08-12" to listOf("Karkadaka Vavu"),
            "2026-08-15" to listOf("Independence Day"),
            "2026-08-25" to listOf("First Onam", "Milad-i-Sherif"),
            "2026-08-26" to listOf("Thiruvonam"),
            "2026-08-27" to listOf("Third Onam"),
            "2026-08-28" to listOf("Fourth Onam", "Sree Narayana Guru Jayanthi", "Ayyankali Jayanthi"),
            "2026-09-04" to listOf("Sreekrishna Jayanthi"),
            "2026-09-21" to listOf("Sree Narayana Guru Samadhi Day"),
            "2026-10-02" to listOf("Gandhi Jayanthi"),
            "2026-10-20" to listOf("Mahanavami"),
            "2026-10-21" to listOf("Vijayadasami"),
            "2026-11-08" to listOf("Deepavali"),
            "2026-12-25" to listOf("Christmas"),
            // --- 2027 ---
            "2027-01-02" to listOf("Mannam Jayanthi"),
            "2027-01-26" to listOf("Republic Day"),
            "2027-03-06" to listOf("Maha Shivaratri"),
            "2027-03-10" to listOf("Id-ul-Fitr (Ramzan)"),
            "2027-03-25" to listOf("Maundy Thursday"),
            "2027-03-26" to listOf("Good Friday"),
            "2027-03-28" to listOf("Easter"),
            "2027-04-14" to listOf("Dr. B.R. Ambedkar Jayanthi"),
            "2027-04-15" to listOf("Vishu"),
            "2027-05-01" to listOf("May Day (Labour Day)"),
            "2027-05-17" to listOf("Id-ul-Ad'ha (Bakrid)"),
            "2027-06-15" to listOf("Muharram"),
            "2027-08-02" to listOf("Karkadaka Vavu"),
            "2027-08-14" to listOf("Milad-i-Sherif"),
            "2027-08-15" to listOf("Independence Day"),
            "2027-08-24" to listOf("Sreekrishna Jayanthi"),
            "2027-08-28" to listOf("Ayyankali Jayanthi"),
            "2027-09-11" to listOf("First Onam"),
            "2027-09-12" to listOf("Thiruvonam"),
            "2027-09-13" to listOf("Third Onam"),
            "2027-09-14" to listOf("Fourth Onam"),
            "2027-09-15" to listOf("Sree Narayana Guru Jayanthi"),
            "2027-09-22" to listOf("Sree Narayana Guru Samadhi Day"),
            "2027-10-02" to listOf("Gandhi Jayanthi"),
            "2027-10-09" to listOf("Mahanavami"),
            "2027-10-28" to listOf("Deepavali"),
            "2027-12-25" to listOf("Christmas")
        )
    }
}
