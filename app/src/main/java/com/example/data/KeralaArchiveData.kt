package com.example.data

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline archive loader for `kerala_calendar_2019_2023.json`,
 * `kerala_calendar_2023_2025.json`, and `kerala_calendar_2026_2027.json` assets.
 * Stores public holidays (English + Malayalam) for 2019–2025, preserves official
 * Gazette public holiday dates unchanged for 2026–2027 while supplying Malayalam titles,
 * local district holidays, restricted holidays, bank holiday flags, moon phases
 * (amavasi/pournami with notes), notable observances, and month-level Saka / Hijri /
 * Kollavarsham metadata.
 */
internal class KeralaArchiveData(context: Context) {

    data class ArchiveHoliday(
        val titleEn: String,
        val titleMl: String
    )

    data class MonthMetadata(
        val year: Int,
        val month: Int,
        val nameEn: String,
        val nameMl: String,
        val kollavarsham: String,
        val malayalamMonths: List<String>,
        val sakaEra: String,
        val sakaMonths: List<String>,
        val hijriEra: String,
        val hijriMonths: List<String>,
        val bankHolidayDays: Set<Int>
    ) {
        val hijriLabel: String
            get() = buildString {
                if (hijriEra.isNotBlank()) append(hijriEra)
                if (hijriMonths.isNotEmpty()) {
                    if (isNotEmpty()) append(" • ")
                    append(hijriMonths.joinToString(" / "))
                }
            }

        val sakaMonthsLabel: String
            get() = sakaMonths.joinToString(" – ")
    }

    data class ArchiveMoonPhase(
        val phase: MoonPhase,
        val label: String
    )

    val monthMeta: Map<Pair<Int, Int>, MonthMetadata>
    val publicHolidaysByDate: Map<String, List<ArchiveHoliday>>
    private val holidayMalayalamByDate: Map<String, List<String>>
    private val holidayMalayalamByTitle: Map<Pair<Int, String>, String>
    val localHolidaysByDate: Map<String, List<LocalHoliday>>
    val restrictedHolidaysByDate: Map<String, List<RestrictedHoliday>>
    val moonPhasesByDate: Map<String, ArchiveMoonPhase>
    val notableEventsByDate: Map<String, List<String>>
    val yearNotes: Map<Int, String>

    init {
        val mMeta = mutableMapOf<Pair<Int, Int>, MonthMetadata>()
        val pubMap = mutableMapOf<String, MutableList<ArchiveHoliday>>()
        val mlByDate = mutableMapOf<String, MutableList<String>>()
        val mlByTitle = mutableMapOf<Pair<Int, String>, String>()
        val localMap = mutableMapOf<String, MutableList<LocalHoliday>>()
        val restMap = mutableMapOf<String, MutableList<RestrictedHoliday>>()
        val moonMap = mutableMapOf<String, ArchiveMoonPhase>()
        val eventMap = mutableMapOf<String, MutableList<String>>()
        val notesMap = mutableMapOf<Int, String>()

        ASSET_FILES.forEachIndexed { fileIndex, assetFile ->
            val isOverrideFile = fileIndex > 0
            try {
                val raw = context.assets.open(assetFile).bufferedReader().use { it.readText() }
                val root = JSONObject(raw)
                val yearsObj = root.optJSONObject("years")
                val yearKeys = yearsObj?.keys()
                while (yearKeys != null && yearKeys.hasNext()) {
                    val yrStr = yearKeys.next()
                    val year = yrStr.toIntOrNull() ?: continue
                    val yrObj = yearsObj.optJSONObject(yrStr) ?: continue

                    if (isOverrideFile) {
                        val yrPrefix = "$year-"
                        mMeta.keys.removeAll { it.first == year }
                        pubMap.keys.removeAll { it.startsWith(yrPrefix) }
                        mlByDate.keys.removeAll { it.startsWith(yrPrefix) }
                        mlByTitle.keys.removeAll { it.first == year }
                        moonMap.keys.removeAll { it.startsWith(yrPrefix) }
                        eventMap.keys.removeAll { it.startsWith(yrPrefix) }
                        notesMap.remove(year)
                    }

                    yrObj.optString("note").trim().takeIf { it.isNotEmpty() }?.let {
                        notesMap[year] = it
                    }
                    val monthsArr = yrObj.optJSONArray("months") ?: continue
                    for (i in 0 until monthsArr.length()) {
                        val mObj = monthsArr.optJSONObject(i) ?: continue
                        val month = mObj.optInt("month", 0)
                        if (month !in 1..12) continue

                        val bankSet = mutableSetOf<Int>()
                        mObj.optJSONArray("bank_holidays")?.let { arr ->
                            for (b in 0 until arr.length()) {
                                val day = arr.optInt(b, 0)
                                if (day in 1..31) bankSet.add(day)
                            }
                        }

                        mMeta[year to month] = MonthMetadata(
                            year = year,
                            month = month,
                            nameEn = mObj.optString("name_en").trim(),
                            nameMl = mObj.optString("name_ml").trim(),
                            kollavarsham = mObj.optString("kollavarsham").trim(),
                            malayalamMonths = mObj.optJSONArray("malayalam_months").toStringList(),
                            sakaEra = mObj.optString("saka_era").trim(),
                            sakaMonths = mObj.optJSONArray("saka_months").toStringList(),
                            hijriEra = mObj.optString("hijri_era").trim(),
                            hijriMonths = mObj.optJSONArray("hijri_months").toStringList(),
                            bankHolidayDays = bankSet
                        )

                        mObj.optJSONArray("public_holidays")?.let { arr ->
                            val preserveGazetteDatesOnly = year >= GAZETTE_LOCKED_FROM_YEAR
                            for (j in 0 until arr.length()) {
                                val h = arr.optJSONObject(j) ?: continue
                                val day = h.optInt("day", 0)
                                if (day !in 1..CalendarDate.lengthOfMonth(year, month)) continue
                                val iso = CalendarDate(year, month, day).toIso()
                                val en = h.optString("title_en").trim()
                                val ml = h.optString("title_ml").trim()
                                if (en.isNotEmpty() && !preserveGazetteDatesOnly) {
                                    pubMap.getOrPut(iso) { mutableListOf() }.add(ArchiveHoliday(en, ml))
                                }
                                if (ml.isNotEmpty()) {
                                    mlByDate.getOrPut(iso) { mutableListOf() }.add(ml)
                                    if (en.isNotEmpty()) {
                                        mlByTitle[year to normalizeHolidayKey(en)] = ml
                                    }
                                }
                            }
                        }

                        mObj.optJSONArray("local_holidays")?.let { arr ->
                            for (j in 0 until arr.length()) {
                                val h = arr.optJSONObject(j) ?: continue
                                val day = h.optInt("day", 0)
                                if (day !in 1..CalendarDate.lengthOfMonth(year, month)) continue
                                val date = CalendarDate(year, month, day)
                                val iso = date.toIso()
                                val en = h.optString("title_en").trim()
                                val ml = h.optString("title_ml").trim()
                                val districts = h.optJSONArray("districts").toStringList()
                                if (en.isNotEmpty()) {
                                    localMap.getOrPut(iso) { mutableListOf() }.add(
                                        LocalHoliday(date, en, ml, districts)
                                    )
                                }
                            }
                        }

                        mObj.optJSONArray("restricted_holidays")?.let { arr ->
                            for (j in 0 until arr.length()) {
                                val h = arr.optJSONObject(j) ?: continue
                                val day = h.optInt("day", 0)
                                if (day !in 1..CalendarDate.lengthOfMonth(year, month)) continue
                                val date = CalendarDate(year, month, day)
                                val iso = date.toIso()
                                val en = h.optString("title_en").trim()
                                val community = h.optString("community").trim()
                                val eligibility = if (community.isNotBlank()) {
                                    "$community Community (Restricted Holiday)"
                                } else {
                                    "Restricted Holiday"
                                }
                                if (en.isNotEmpty()) {
                                    restMap.getOrPut(iso) { mutableListOf() }.add(
                                        RestrictedHoliday(date, en, eligibility)
                                    )
                                }
                            }
                        }

                        mObj.optJSONArray("moon_phases")?.let { arr ->
                            for (j in 0 until arr.length()) {
                                val mp = arr.optJSONObject(j) ?: continue
                                val day = mp.optInt("day", 0)
                                if (day !in 1..CalendarDate.lengthOfMonth(year, month)) continue
                                val iso = CalendarDate(year, month, day).toIso()
                                val phaseStr = mp.optString("phase").trim().lowercase()
                                val phase = when (phaseStr) {
                                    "amavasi" -> MoonPhase.NEW
                                    "pournami" -> MoonPhase.FULL
                                    else -> MoonPhase.NONE
                                }
                                val label = mp.optString("label").trim()
                                if (phase != MoonPhase.NONE) {
                                    moonMap[iso] = ArchiveMoonPhase(phase, label)
                                }
                            }
                        }

                        mObj.optJSONArray("notable_events")?.let { arr ->
                            for (j in 0 until arr.length()) {
                                val ev = arr.optJSONObject(j) ?: continue
                                val day = ev.optInt("day", 0)
                                if (day !in 1..CalendarDate.lengthOfMonth(year, month)) continue
                                val iso = CalendarDate(year, month, day).toIso()
                                val text = ev.optString("event").trim()
                                if (text.isNotEmpty()) {
                                    eventMap.getOrPut(iso) { mutableListOf() }.add(text)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse $assetFile", e)
            }
        }

        monthMeta = mMeta
        publicHolidaysByDate = pubMap
        holidayMalayalamByDate = mlByDate
        holidayMalayalamByTitle = mlByTitle
        localHolidaysByDate = localMap
        restrictedHolidaysByDate = restMap
        moonPhasesByDate = moonMap
        notableEventsByDate = eventMap
        yearNotes = notesMap
    }

    fun getMalayalamHolidayTitles(iso: String, year: Int, officialHolidays: List<String>): List<String> {
        val exact = holidayMalayalamByDate[iso].orEmpty()
        if (year < GAZETTE_LOCKED_FROM_YEAR) return exact
        if (officialHolidays.isEmpty()) return emptyList()
        if (exact.isNotEmpty()) return exact

        val matched = mutableListOf<String>()
        officialHolidays.forEach { title ->
            val key = normalizeHolidayKey(title)
            val fromTitle = holidayMalayalamByTitle[year to key]
            when {
                fromTitle != null -> matched.add(fromTitle)
                key.contains("karkadaka vavu") -> matched.add("കർക്കടകവാവ്")
            }
        }
        return matched.distinct()
    }

    fun getAllPublicHolidayDatesForYear(year: Int): List<CalendarDate> {
        val prefix = "$year-"
        return publicHolidaysByDate.keys
            .filter { it.startsWith(prefix) }
            .mapNotNull { CalendarDate.parseIso(it) }
            .sorted()
    }

    fun getLocalHolidaysForYear(year: Int): List<LocalHoliday> {
        val prefix = "$year-"
        return localHolidaysByDate.entries
            .filter { it.key.startsWith(prefix) }
            .flatMap { it.value }
            .sortedBy { it.date }
    }

    fun getRestrictedHolidaysForYear(year: Int): List<RestrictedHoliday> {
        val prefix = "$year-"
        return restrictedHolidaysByDate.entries
            .filter { it.key.startsWith(prefix) }
            .flatMap { it.value }
            .sortedBy { it.date }
    }

    fun getNotableEventsForMonth(year: Int, month: Int): List<Pair<CalendarDate, List<String>>> {
        val prefix = String.format("%04d-%02d-", year, month)
        return notableEventsByDate.entries
            .filter { it.key.startsWith(prefix) }
            .mapNotNull { (iso, events) -> CalendarDate.parseIso(iso)?.let { it to events } }
            .sortedBy { it.first }
    }

    fun getLocalHolidaysForMonth(year: Int, month: Int): List<LocalHoliday> {
        val prefix = String.format("%04d-%02d-", year, month)
        return localHolidaysByDate.entries
            .filter { it.key.startsWith(prefix) }
            .flatMap { it.value }
            .sortedBy { it.date }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val item = optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun normalizeHolidayKey(raw: String): String =
        raw.lowercase().replace("*", "").replace(Regex("\\s+"), " ").trim()

    companion object {
        private const val TAG = "KeralaArchiveData"
        private const val GAZETTE_LOCKED_FROM_YEAR = 2026
        private val ASSET_FILES = listOf(
            "kerala_calendar_2019_2023.json",
            "kerala_calendar_2023_2025.json",
            "kerala_calendar_2026_2027.json"
        )
    }
}
