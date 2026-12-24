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
    private val archiveData: KeralaArchiveData

    init {
        val appContext = context.applicationContext
        officialRecords = loadOfficialDataset(appContext)
        archiveData = KeralaArchiveData(appContext)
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
        val archivePublic = archiveData.publicHolidaysByDate[iso].orEmpty()
        val archiveHolidayEn = archivePublic.map { it.titleEn }
        val archiveHolidayMl = archiveData.getMalayalamHolidayTitles(iso, date.year, govtHolidays)
        val holidays = mergeHolidays(govtHolidays, mergeHolidays(archiveHolidayEn, datasetHolidays))

        val monthMeta = archiveData.monthMeta[date.year to date.month]
        val localHolidays = archiveData.localHolidaysByDate[iso].orEmpty()
        val restrictedHolidays = RESTRICTED_HOLIDAYS[iso].orEmpty() + archiveData.restrictedHolidaysByDate[iso].orEmpty()
        val notableEvents = archiveData.notableEventsByDate[iso].orEmpty()
        val isBankHolidayFlag = monthMeta?.bankHolidayDays?.contains(date.day) == true || BANK_ONLY_HOLIDAYS.containsKey(iso)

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

        val archiveMoon = archiveData.moonPhasesByDate[iso]
        val moonPhase = when {
            archiveMoon != null -> archiveMoon.phase
            date.year in 2019..2027 -> MoonPhase.NONE
            tithi.equals("Purnima", ignoreCase = true) -> MoonPhase.FULL
            tithi.equals("Amavasya", ignoreCase = true) -> MoonPhase.NEW
            tithi.equals("Ashtami", ignoreCase = true) && paksham == "Shukla Paksham" -> MoonPhase.FIRST_QUARTER
            tithi.equals("Ashtami", ignoreCase = true) && paksham == "Krishna Paksham" -> MoonPhase.LAST_QUARTER
            else -> MoonPhase.NONE
        }

        val timings = computeKeralaTimings(date)
        val sakaDateLabel = computeSakaDate(date)

        return KeralaDayDetails(
            date = date,
            malayalamYear = malYear,
            malayalamMonth = malMonth,
            malayalamMonthScript = malMonthScript,
            malayalamDay = malDay,
            malayalamDateLabel = malLabelScript,
            malayalamDateEnglish = malLabelEnglish,
            sakaDateLabel = sakaDateLabel,
            sakaMonthsLabel = monthMeta?.sakaMonthsLabel.orEmpty(),
            hijriEraLabel = monthMeta?.hijriLabel.orEmpty(),
            star = star,
            starMalayalam = starMalayalam,
            tithi = tithi,
            tithiMalayalam = tithiMalayalam,
            paksham = paksham,
            pakshamMalayalam = pakshamMalayalam,
            moonPhase = moonPhase,
            moonPhaseNote = archiveMoon?.label.orEmpty(),
            holidays = holidays,
            holidayMalayalamTitles = archiveHolidayMl,
            localHolidays = localHolidays,
            restrictedHolidays = restrictedHolidays,
            notableEvents = notableEvents,
            isBankHolidayFlag = isBankHolidayFlag,
            bankHolidayNote = BANK_ONLY_HOLIDAYS[iso],
            sunrise = timings.sunrise,
            sunset = timings.sunset,
            rahuKalam = timings.rahuKalam,
            gulikaKalam = timings.gulikaKalam,
            yamaganda = timings.yamaganda,
            fromOfficialDataset = official != null || monthMeta != null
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
        val allDates = (
            officialRecords.keys +
                KERALA_GOVT_HOLIDAYS.keys +
                archiveData.getAllPublicHolidayDatesForYear(year).map { it.toIso() }
            )
            .mapNotNull { CalendarDate.parseIso(it) }
            .filter { it.year == year }
            .distinct()
            .sorted()
        return allDates
            .map { getDayDetails(it) }
            .filter { it.hasHoliday }
    }

    fun getLocalHolidaysForYear(year: Int): List<LocalHoliday> =
        archiveData.getLocalHolidaysForYear(year)

    fun getLocalHolidaysForMonth(year: Int, month: Int): List<LocalHoliday> =
        archiveData.getLocalHolidaysForMonth(year, month)

    fun getNotableEventsForMonth(year: Int, month: Int): List<Pair<CalendarDate, List<String>>> =
        archiveData.getNotableEventsForMonth(year, month)

    fun getMonthEraSubtitle(year: Int, month: Int): String? {
        val meta = archiveData.monthMeta[year to month] ?: return null
        return buildString {
            if (meta.sakaEra.isNotBlank()) append("Saka ${meta.sakaEra}")
            if (meta.hijriEra.isNotBlank()) {
                if (isNotEmpty()) append("  •  ")
                append("Hijri ${meta.hijriEra}")
            }
        }.takeIf { it.isNotBlank() }
    }

    fun getYearKollavarshamSpan(year: Int): String {
        val first = getDayDetails(CalendarDate(year, 1, 1)).malayalamYear
        val last = getDayDetails(CalendarDate(year, 12, 31)).malayalamYear
        return if (first == last) "$first" else "$first – $last"
    }

    fun getYearNote(year: Int): String? = archiveData.yearNotes[year]

    fun getRestrictedHolidaysForYear(year: Int): List<RestrictedHoliday> =
        (RESTRICTED_HOLIDAYS.entries
            .flatMap { it.value }
            .filter { it.date.year == year } + archiveData.getRestrictedHolidaysForYear(year))
            .distinctBy { it.date to it.name }
            .sortedBy { it.date }

    fun getBankHolidaysForYear(year: Int): List<Pair<CalendarDate, String>> =
        BANK_ONLY_HOLIDAYS.entries
            .mapNotNull { (iso, label) ->
                CalendarDate.parseIso(iso)?.takeIf { it.year == year }?.let { it to label }
            }
            .sortedBy { it.first }

    fun getDelhiHoliNoteForYear(year: Int): String? = when (year) {
        2026 -> "4-3-2026 (Wednesday) is a holiday for Kerala State Government offices in New Delhi on account of Holi."
        2027 -> "23-3-2027 (Tuesday) is a holiday for Kerala State Government offices in New Delhi on account of Holi."
        else -> null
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

    private fun computeSakaDate(date: CalendarDate): String {
        var active = SAKA_MONTH_STARTS.first()
        for (start in SAKA_MONTH_STARTS) {
            if (start.date <= date) {
                active = start
            } else {
                break
            }
        }
        val day = (active.date.daysUntil(date).toInt() + 1).coerceAtLeast(1)
        return "$day-${active.monthNumber}-${active.sakaYear}"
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

    private data class SakaMonthStart(
        val date: CalendarDate,
        val sakaYear: Int,
        val monthNumber: Int
    )

    private fun floorMod(value: Int, modulus: Int): Int {
        val r = value % modulus
        return if (r < 0) r + modulus else r
    }

    companion object {
        const val MIN_YEAR = 2019
        const val MAX_YEAR = 2027
        private const val TAG = "KeralaCalendarRepo"
        private const val ASSET_FILE = "calendar_database_2026_2027.json"

        private val MALAYALAM_MONTH_STARTS = listOf(
            // 2019–2023 (aligned with user-provided Kerala Calendar 2019–2023 JSON anchors)
            MalMonthStart(CalendarDate(2018, 12, 16), 1194, "Dhanu"),
            MalMonthStart(CalendarDate(2019, 1, 15), 1194, "Makaram"),
            MalMonthStart(CalendarDate(2019, 2, 13), 1194, "Kumbham"),
            MalMonthStart(CalendarDate(2019, 3, 15), 1194, "Meenam"),
            MalMonthStart(CalendarDate(2019, 4, 15), 1194, "Medam"),
            MalMonthStart(CalendarDate(2019, 5, 15), 1194, "Edavam"),
            MalMonthStart(CalendarDate(2019, 6, 16), 1194, "Mithunam"),
            MalMonthStart(CalendarDate(2019, 7, 17), 1194, "Karkidakam"),
            MalMonthStart(CalendarDate(2019, 8, 17), 1195, "Chingam"),
            MalMonthStart(CalendarDate(2019, 9, 17), 1195, "Kanni"),
            MalMonthStart(CalendarDate(2019, 10, 18), 1195, "Thulam"),
            MalMonthStart(CalendarDate(2019, 11, 17), 1195, "Vrischikam"),
            MalMonthStart(CalendarDate(2019, 12, 17), 1195, "Dhanu"),
            MalMonthStart(CalendarDate(2020, 1, 15), 1195, "Makaram"),
            MalMonthStart(CalendarDate(2020, 2, 14), 1195, "Kumbham"),
            MalMonthStart(CalendarDate(2020, 3, 14), 1195, "Meenam"),
            MalMonthStart(CalendarDate(2020, 4, 14), 1195, "Medam"),
            MalMonthStart(CalendarDate(2020, 5, 15), 1195, "Edavam"),
            MalMonthStart(CalendarDate(2020, 6, 15), 1195, "Mithunam"),
            MalMonthStart(CalendarDate(2020, 7, 16), 1195, "Karkidakam"),
            MalMonthStart(CalendarDate(2020, 8, 17), 1196, "Chingam"),
            MalMonthStart(CalendarDate(2020, 9, 17), 1196, "Kanni"),
            MalMonthStart(CalendarDate(2020, 10, 17), 1196, "Thulam"),
            MalMonthStart(CalendarDate(2020, 11, 16), 1196, "Vrischikam"),
            MalMonthStart(CalendarDate(2020, 12, 16), 1196, "Dhanu"),
            MalMonthStart(CalendarDate(2021, 1, 14), 1196, "Makaram"),
            MalMonthStart(CalendarDate(2021, 2, 13), 1196, "Kumbham"),
            MalMonthStart(CalendarDate(2021, 3, 15), 1196, "Meenam"),
            MalMonthStart(CalendarDate(2021, 4, 14), 1196, "Medam"),
            MalMonthStart(CalendarDate(2021, 5, 15), 1196, "Edavam"),
            MalMonthStart(CalendarDate(2021, 6, 15), 1196, "Mithunam"),
            MalMonthStart(CalendarDate(2021, 7, 17), 1196, "Karkidakam"),
            MalMonthStart(CalendarDate(2021, 8, 17), 1197, "Chingam"),
            MalMonthStart(CalendarDate(2021, 9, 17), 1197, "Kanni"),
            MalMonthStart(CalendarDate(2021, 10, 17), 1197, "Thulam"),
            MalMonthStart(CalendarDate(2021, 11, 16), 1197, "Vrischikam"),
            MalMonthStart(CalendarDate(2021, 12, 16), 1197, "Dhanu"),
            MalMonthStart(CalendarDate(2022, 1, 15), 1197, "Makaram"),
            MalMonthStart(CalendarDate(2022, 2, 13), 1197, "Kumbham"),
            MalMonthStart(CalendarDate(2022, 3, 15), 1197, "Meenam"),
            MalMonthStart(CalendarDate(2022, 4, 14), 1197, "Medam"),
            MalMonthStart(CalendarDate(2022, 5, 15), 1197, "Edavam"),
            MalMonthStart(CalendarDate(2022, 6, 15), 1197, "Mithunam"),
            MalMonthStart(CalendarDate(2022, 7, 17), 1197, "Karkidakam"),
            MalMonthStart(CalendarDate(2022, 8, 17), 1198, "Chingam"),
            MalMonthStart(CalendarDate(2022, 9, 17), 1198, "Kanni"),
            MalMonthStart(CalendarDate(2022, 10, 18), 1198, "Thulam"),
            MalMonthStart(CalendarDate(2022, 11, 17), 1198, "Vrischikam"),
            MalMonthStart(CalendarDate(2022, 12, 16), 1198, "Dhanu"),
            MalMonthStart(CalendarDate(2023, 1, 15), 1198, "Makaram"),
            MalMonthStart(CalendarDate(2023, 2, 13), 1198, "Kumbham"),
            MalMonthStart(CalendarDate(2023, 3, 15), 1198, "Meenam"),
            MalMonthStart(CalendarDate(2023, 4, 15), 1198, "Medam"),
            MalMonthStart(CalendarDate(2023, 5, 15), 1198, "Edavam"),
            MalMonthStart(CalendarDate(2023, 6, 16), 1198, "Mithunam"),
            MalMonthStart(CalendarDate(2023, 7, 17), 1198, "Karkidakam"),
            MalMonthStart(CalendarDate(2023, 8, 17), 1199, "Chingam"),
            MalMonthStart(CalendarDate(2023, 9, 18), 1199, "Kanni"),
            MalMonthStart(CalendarDate(2023, 10, 18), 1199, "Thulam"),
            MalMonthStart(CalendarDate(2023, 11, 17), 1199, "Vrischikam"),
            MalMonthStart(CalendarDate(2023, 12, 17), 1199, "Dhanu"),
            // 2024–2025 (computed using calibrated Kerala Aparahna Sankramam rule)
            MalMonthStart(CalendarDate(2024, 1, 15), 1199, "Makaram"),
            MalMonthStart(CalendarDate(2024, 2, 14), 1199, "Kumbham"),
            MalMonthStart(CalendarDate(2024, 3, 14), 1199, "Meenam"),
            MalMonthStart(CalendarDate(2024, 4, 14), 1199, "Medam"),
            MalMonthStart(CalendarDate(2024, 5, 15), 1199, "Edavam"),
            MalMonthStart(CalendarDate(2024, 6, 15), 1199, "Mithunam"),
            MalMonthStart(CalendarDate(2024, 7, 16), 1199, "Karkidakam"),
            MalMonthStart(CalendarDate(2024, 8, 17), 1200, "Chingam"),
            MalMonthStart(CalendarDate(2024, 9, 17), 1200, "Kanni"),
            MalMonthStart(CalendarDate(2024, 10, 17), 1200, "Thulam"),
            MalMonthStart(CalendarDate(2024, 11, 16), 1200, "Vrischikam"),
            MalMonthStart(CalendarDate(2024, 12, 16), 1200, "Dhanu"),
            MalMonthStart(CalendarDate(2025, 1, 14), 1200, "Makaram"),
            MalMonthStart(CalendarDate(2025, 2, 13), 1200, "Kumbham"),
            MalMonthStart(CalendarDate(2025, 3, 15), 1200, "Meenam"),
            MalMonthStart(CalendarDate(2025, 4, 14), 1200, "Medam"),
            MalMonthStart(CalendarDate(2025, 5, 15), 1200, "Edavam"),
            MalMonthStart(CalendarDate(2025, 6, 15), 1200, "Mithunam"),
            MalMonthStart(CalendarDate(2025, 7, 17), 1200, "Karkidakam"),
            MalMonthStart(CalendarDate(2025, 8, 17), 1201, "Chingam"),
            MalMonthStart(CalendarDate(2025, 9, 17), 1201, "Kanni"),
            MalMonthStart(CalendarDate(2025, 10, 18), 1201, "Thulam"),
            MalMonthStart(CalendarDate(2025, 11, 17), 1201, "Vrischikam"),
            // 2026–2027 (official Kerala Gazette G.O.(P) No.14/2025/GAD & No.22/2026/GAD)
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
            MalMonthStart(CalendarDate(2026, 10, 18), 1202, "Thulam"),
            MalMonthStart(CalendarDate(2026, 11, 17), 1202, "Vrischikam"),
            MalMonthStart(CalendarDate(2026, 12, 16), 1202, "Dhanu"),
            MalMonthStart(CalendarDate(2027, 1, 15), 1202, "Makaram"),
            MalMonthStart(CalendarDate(2027, 2, 13), 1202, "Kumbham"),
            MalMonthStart(CalendarDate(2027, 3, 15), 1202, "Meenam"),
            MalMonthStart(CalendarDate(2027, 4, 15), 1202, "Medam"),
            MalMonthStart(CalendarDate(2027, 5, 15), 1202, "Edavam"),
            MalMonthStart(CalendarDate(2027, 6, 16), 1202, "Mithunam"),
            MalMonthStart(CalendarDate(2027, 7, 17), 1202, "Karkidakam"),
            MalMonthStart(CalendarDate(2027, 8, 18), 1203, "Chingam"),
            MalMonthStart(CalendarDate(2027, 9, 18), 1203, "Kanni"),
            MalMonthStart(CalendarDate(2027, 10, 18), 1203, "Thulam"),
            MalMonthStart(CalendarDate(2027, 11, 17), 1203, "Vrischikam"),
            MalMonthStart(CalendarDate(2027, 12, 17), 1203, "Dhanu")
        )

        // Indian National (Saka) Calendar month starts for 2019–2027 (leap years 2020 & 2024 start Chaitra on Mar 21)
        private val SAKA_MONTH_STARTS = listOf(
            SakaMonthStart(CalendarDate(2018, 12, 22), 1940, 10),
            SakaMonthStart(CalendarDate(2019, 1, 21), 1940, 11),
            SakaMonthStart(CalendarDate(2019, 2, 20), 1940, 12),
            SakaMonthStart(CalendarDate(2019, 3, 22), 1941, 1),
            SakaMonthStart(CalendarDate(2019, 4, 21), 1941, 2),
            SakaMonthStart(CalendarDate(2019, 5, 22), 1941, 3),
            SakaMonthStart(CalendarDate(2019, 6, 22), 1941, 4),
            SakaMonthStart(CalendarDate(2019, 7, 23), 1941, 5),
            SakaMonthStart(CalendarDate(2019, 8, 23), 1941, 6),
            SakaMonthStart(CalendarDate(2019, 9, 23), 1941, 7),
            SakaMonthStart(CalendarDate(2019, 10, 23), 1941, 8),
            SakaMonthStart(CalendarDate(2019, 11, 22), 1941, 9),
            SakaMonthStart(CalendarDate(2019, 12, 22), 1941, 10),
            SakaMonthStart(CalendarDate(2020, 1, 21), 1941, 11),
            SakaMonthStart(CalendarDate(2020, 2, 20), 1941, 12),
            SakaMonthStart(CalendarDate(2020, 3, 21), 1942, 1),
            SakaMonthStart(CalendarDate(2020, 4, 21), 1942, 2),
            SakaMonthStart(CalendarDate(2020, 5, 22), 1942, 3),
            SakaMonthStart(CalendarDate(2020, 6, 22), 1942, 4),
            SakaMonthStart(CalendarDate(2020, 7, 23), 1942, 5),
            SakaMonthStart(CalendarDate(2020, 8, 23), 1942, 6),
            SakaMonthStart(CalendarDate(2020, 9, 23), 1942, 7),
            SakaMonthStart(CalendarDate(2020, 10, 23), 1942, 8),
            SakaMonthStart(CalendarDate(2020, 11, 22), 1942, 9),
            SakaMonthStart(CalendarDate(2020, 12, 22), 1942, 10),
            SakaMonthStart(CalendarDate(2021, 1, 21), 1942, 11),
            SakaMonthStart(CalendarDate(2021, 2, 20), 1942, 12),
            SakaMonthStart(CalendarDate(2021, 3, 22), 1943, 1),
            SakaMonthStart(CalendarDate(2021, 4, 21), 1943, 2),
            SakaMonthStart(CalendarDate(2021, 5, 22), 1943, 3),
            SakaMonthStart(CalendarDate(2021, 6, 22), 1943, 4),
            SakaMonthStart(CalendarDate(2021, 7, 23), 1943, 5),
            SakaMonthStart(CalendarDate(2021, 8, 23), 1943, 6),
            SakaMonthStart(CalendarDate(2021, 9, 23), 1943, 7),
            SakaMonthStart(CalendarDate(2021, 10, 23), 1943, 8),
            SakaMonthStart(CalendarDate(2021, 11, 22), 1943, 9),
            SakaMonthStart(CalendarDate(2021, 12, 22), 1943, 10),
            SakaMonthStart(CalendarDate(2022, 1, 21), 1943, 11),
            SakaMonthStart(CalendarDate(2022, 2, 20), 1943, 12),
            SakaMonthStart(CalendarDate(2022, 3, 22), 1944, 1),
            SakaMonthStart(CalendarDate(2022, 4, 21), 1944, 2),
            SakaMonthStart(CalendarDate(2022, 5, 22), 1944, 3),
            SakaMonthStart(CalendarDate(2022, 6, 22), 1944, 4),
            SakaMonthStart(CalendarDate(2022, 7, 23), 1944, 5),
            SakaMonthStart(CalendarDate(2022, 8, 23), 1944, 6),
            SakaMonthStart(CalendarDate(2022, 9, 23), 1944, 7),
            SakaMonthStart(CalendarDate(2022, 10, 23), 1944, 8),
            SakaMonthStart(CalendarDate(2022, 11, 22), 1944, 9),
            SakaMonthStart(CalendarDate(2022, 12, 22), 1944, 10),
            SakaMonthStart(CalendarDate(2023, 1, 21), 1944, 11),
            SakaMonthStart(CalendarDate(2023, 2, 20), 1944, 12),
            SakaMonthStart(CalendarDate(2023, 3, 22), 1945, 1),
            SakaMonthStart(CalendarDate(2023, 4, 21), 1945, 2),
            SakaMonthStart(CalendarDate(2023, 5, 22), 1945, 3),
            SakaMonthStart(CalendarDate(2023, 6, 22), 1945, 4),
            SakaMonthStart(CalendarDate(2023, 7, 23), 1945, 5),
            SakaMonthStart(CalendarDate(2023, 8, 23), 1945, 6),
            SakaMonthStart(CalendarDate(2023, 9, 23), 1945, 7),
            SakaMonthStart(CalendarDate(2023, 10, 23), 1945, 8),
            SakaMonthStart(CalendarDate(2023, 11, 22), 1945, 9),
            SakaMonthStart(CalendarDate(2023, 12, 22), 1945, 10),
            SakaMonthStart(CalendarDate(2024, 1, 21), 1945, 11),
            SakaMonthStart(CalendarDate(2024, 2, 20), 1945, 12),
            SakaMonthStart(CalendarDate(2024, 3, 21), 1946, 1),
            SakaMonthStart(CalendarDate(2024, 4, 21), 1946, 2),
            SakaMonthStart(CalendarDate(2024, 5, 22), 1946, 3),
            SakaMonthStart(CalendarDate(2024, 6, 22), 1946, 4),
            SakaMonthStart(CalendarDate(2024, 7, 23), 1946, 5),
            SakaMonthStart(CalendarDate(2024, 8, 23), 1946, 6),
            SakaMonthStart(CalendarDate(2024, 9, 23), 1946, 7),
            SakaMonthStart(CalendarDate(2024, 10, 23), 1946, 8),
            SakaMonthStart(CalendarDate(2024, 11, 22), 1946, 9),
            SakaMonthStart(CalendarDate(2024, 12, 22), 1946, 10),
            SakaMonthStart(CalendarDate(2025, 1, 21), 1946, 11),
            SakaMonthStart(CalendarDate(2025, 2, 20), 1946, 12),
            SakaMonthStart(CalendarDate(2025, 3, 22), 1947, 1),
            SakaMonthStart(CalendarDate(2025, 4, 21), 1947, 2),
            SakaMonthStart(CalendarDate(2025, 5, 22), 1947, 3),
            SakaMonthStart(CalendarDate(2025, 6, 22), 1947, 4),
            SakaMonthStart(CalendarDate(2025, 7, 23), 1947, 5),
            SakaMonthStart(CalendarDate(2025, 8, 23), 1947, 6),
            SakaMonthStart(CalendarDate(2025, 9, 23), 1947, 7),
            SakaMonthStart(CalendarDate(2025, 10, 23), 1947, 8),
            SakaMonthStart(CalendarDate(2025, 11, 22), 1947, 9),
            SakaMonthStart(CalendarDate(2025, 12, 22), 1947, 10),
            SakaMonthStart(CalendarDate(2026, 1, 21), 1947, 11),
            SakaMonthStart(CalendarDate(2026, 2, 20), 1947, 12),
            SakaMonthStart(CalendarDate(2026, 3, 22), 1948, 1),
            SakaMonthStart(CalendarDate(2026, 4, 21), 1948, 2),
            SakaMonthStart(CalendarDate(2026, 5, 22), 1948, 3),
            SakaMonthStart(CalendarDate(2026, 6, 22), 1948, 4),
            SakaMonthStart(CalendarDate(2026, 7, 23), 1948, 5),
            SakaMonthStart(CalendarDate(2026, 8, 23), 1948, 6),
            SakaMonthStart(CalendarDate(2026, 9, 23), 1948, 7),
            SakaMonthStart(CalendarDate(2026, 10, 23), 1948, 8),
            SakaMonthStart(CalendarDate(2026, 11, 22), 1948, 9),
            SakaMonthStart(CalendarDate(2026, 12, 22), 1948, 10),
            SakaMonthStart(CalendarDate(2027, 1, 21), 1948, 11),
            SakaMonthStart(CalendarDate(2027, 2, 20), 1948, 12),
            SakaMonthStart(CalendarDate(2027, 3, 22), 1949, 1),
            SakaMonthStart(CalendarDate(2027, 4, 21), 1949, 2),
            SakaMonthStart(CalendarDate(2027, 5, 22), 1949, 3),
            SakaMonthStart(CalendarDate(2027, 6, 22), 1949, 4),
            SakaMonthStart(CalendarDate(2027, 7, 23), 1949, 5),
            SakaMonthStart(CalendarDate(2027, 8, 23), 1949, 6),
            SakaMonthStart(CalendarDate(2027, 9, 23), 1949, 7),
            SakaMonthStart(CalendarDate(2027, 10, 23), 1949, 8),
            SakaMonthStart(CalendarDate(2027, 11, 22), 1949, 9),
            SakaMonthStart(CalendarDate(2027, 12, 22), 1949, 10)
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
        // and G.O.(P) No.22/2026/GAD for 2027), plus festivals falling on Sundays / Second Saturdays.
        private val KERALA_GOVT_HOLIDAYS: Map<String, List<String>> = mapOf(
            // --- 2026 Official Kerala Public Holidays (1–22) & Sunday Festivals (1–3) ---
            "2026-01-02" to listOf("Mannam Jayanthi"),
            "2026-01-26" to listOf("Republic Day"),
            "2026-02-15" to listOf("Mahasivarathri"), // Sunday festival
            "2026-03-20" to listOf("Id-ul-Fitr (Ramzan)*"),
            "2026-04-02" to listOf("Maundy Thursday"),
            "2026-04-03" to listOf("Good Friday"),
            "2026-04-05" to listOf("Easter"), // Sunday festival
            "2026-04-14" to listOf("Dr. B. R. Ambedkar Jayanthi"),
            "2026-04-15" to listOf("Vishu"),
            "2026-05-01" to listOf("May Day"),
            "2026-05-27" to listOf("Id-ul-Ad'ha (Bakrid)*"),
            "2026-06-25" to listOf("Muharram*"),
            "2026-08-12" to listOf("Karkadaka Vavu"),
            "2026-08-15" to listOf("Independence Day"),
            "2026-08-25" to listOf("First Onam", "Milad-i-Sherif* (Birthday of Prophet Muhammed)"),
            "2026-08-26" to listOf("Thiruvonam"),
            "2026-08-27" to listOf("Third Onam"),
            "2026-08-28" to listOf("Fourth Onam", "Sree Narayana Guru Jayanthi", "Ayyankali Jayanthi"),
            "2026-09-04" to listOf("Sreekrishna Jayanthi"),
            "2026-09-21" to listOf("Sree Narayana Guru Samadhi Day"),
            "2026-10-02" to listOf("Gandhi Jayanthi"),
            "2026-10-20" to listOf("Mahanavami"),
            "2026-10-21" to listOf("Vijayadasami"),
            "2026-11-08" to listOf("Deepavali"), // Sunday festival
            "2026-12-25" to listOf("Christmas"),
            // --- 2027 Official Kerala Public Holidays (1–21) & 2nd Sat / Sunday Festivals (1–7) ---
            "2027-01-02" to listOf("Mannam Jayanthi"),
            "2027-01-26" to listOf("Republic Day"),
            "2027-03-06" to listOf("Maha Sivarathri"),
            "2027-03-10" to listOf("Id-ul-Fitr (Ramzan)*"),
            "2027-03-25" to listOf("Maundy Thursday"),
            "2027-03-26" to listOf("Good Friday"),
            "2027-03-28" to listOf("Easter"), // Sunday festival
            "2027-04-14" to listOf("Dr. B.R. Ambedkar Jayanthi"),
            "2027-04-15" to listOf("Vishu"),
            "2027-05-01" to listOf("May Day"),
            "2027-05-17" to listOf("Id-ul-Ad'ha (Bakrid)*"),
            "2027-06-15" to listOf("Muharram*"),
            "2027-08-02" to listOf("Karkadaka Vavu"),
            "2027-08-14" to listOf("Milad-i-Sherif (Birthday of Prophet Muhammed)"), // 2nd Saturday
            "2027-08-15" to listOf("Independence Day"), // Sunday festival
            "2027-08-24" to listOf("Sreekrishna Jayanthi"),
            "2027-08-28" to listOf("Ayyan Kali Jayanthi"),
            "2027-09-11" to listOf("First Onam"), // 2nd Saturday
            "2027-09-12" to listOf("Thiruvonam"), // Sunday festival
            "2027-09-13" to listOf("Third Onam"),
            "2027-09-14" to listOf("Fourth Onam"),
            "2027-09-15" to listOf("Sree Narayana Guru Jayanthi"),
            "2027-09-22" to listOf("Sree Narayana Guru Samadhi"),
            "2027-10-02" to listOf("Gandhi Jayanthi"),
            "2027-10-09" to listOf("Mahanavami"), // 2nd Saturday
            "2027-10-10" to listOf("Vijayadasami"), // Sunday festival
            "2027-10-28" to listOf("Deepavali"),
            "2027-12-25" to listOf("Christmas")
        )

        // Restricted Holidays as per G.O.(P) No.14/2025/GAD (2026) and G.O.(P) No.22/2026/GAD (2027)
        private val RESTRICTED_HOLIDAYS: Map<String, List<RestrictedHoliday>> = mapOf(
            "2026-03-04" to listOf(
                RestrictedHoliday(
                    date = CalendarDate(2026, 3, 4),
                    name = "Ayya Vaikunda Swami Jayanthi",
                    eligibility = "Nadar Community (Govt / Quasi-Govt / PSU / Teachers)"
                )
            ),
            "2026-08-28" to listOf(
                RestrictedHoliday(
                    date = CalendarDate(2026, 8, 28),
                    name = "Avani Avittom",
                    eligibility = "Brahmin Community (Govt Employees)"
                )
            ),
            "2026-09-17" to listOf(
                RestrictedHoliday(
                    date = CalendarDate(2026, 9, 17),
                    name = "Vishwakarma day",
                    eligibility = "Vishwakarma Community (Govt / Quasi-Govt / PSU / Teachers)"
                )
            ),
            "2027-03-04" to listOf(
                RestrictedHoliday(
                    date = CalendarDate(2027, 3, 4),
                    name = "Ayya Vaikunda Swami Jayanthi",
                    eligibility = "Nadar Community (Govt / Quasi-Govt / PSU / Teachers)"
                )
            ),
            "2027-08-17" to listOf(
                RestrictedHoliday(
                    date = CalendarDate(2027, 8, 17),
                    name = "Avani Avittom",
                    eligibility = "Brahmin Community (Govt Employees)"
                )
            ),
            "2027-09-17" to listOf(
                RestrictedHoliday(
                    date = CalendarDate(2027, 9, 17),
                    name = "Vishwakarma Day",
                    eligibility = "Vishwakarma Community (Govt / Quasi-Govt / PSU / Teachers)"
                )
            )
        )

        // Additional Negotiable Instruments Act (Bank-only) holiday from G.O.(P) No.15/2025/GAD
        private val BANK_ONLY_HOLIDAYS: Map<String, String> = mapOf(
            "2026-04-01" to "Annual closing of accounts of Commercial and Co-operative banks (NI Act)"
        )
    }
}
