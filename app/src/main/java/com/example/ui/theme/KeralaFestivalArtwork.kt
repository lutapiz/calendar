package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.data.KeralaCalendarRepository
import com.example.data.KeralaDayDetails
import java.util.Locale

data class NaturalPhotoVariant(
    val moodLabel: String,
    val focalX: Float,
    val focalY: Float,
    val colorMatrixValues: FloatArray?,
    val tintWash: Color
)

data class MonthlyFestivalArtwork(
    @DrawableRes val imageRes: Int,
    val badgeText: String,
    val titleMl: String,
    val titleEn: String,
    val subtitle: String,
    val landscapeTag: String,
    val accentColor: Color,
    val scrimBottomColor: Color,
    val variant: NaturalPhotoVariant
)

data class YearFestivalTheme(
    val id: String,
    @DrawableRes val imageRes: Int,
    val themeNameMl: String,
    val themeNameEn: String,
    val scrimTopColor: Color,
    val scrimBottomColor: Color,
    val accentColor: Color,
    val borderColor: Color,
    val badgeContainerColor: Color,
    val badgeTextColor: Color,
    val cardTintColor: Color
)

data class YearCombinedFestivalHighlight(
    val label: String,
    val month: Int
)

/**
 * Reusable asynchronous raster image loader for bundled natural Kerala photography.
 * Supports subtle per-year focal framing and natural daylight grading so every year's
 * monthly card presents a unique visual mood while staying authentic and lightweight offline.
 */
@Composable
fun FestivalArtworkImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    variant: NaturalPhotoVariant? = null
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(id = resId)
    } else {
        null
    }
    val colorFilter = variant?.colorMatrixValues?.let { values ->
        ColorFilter.colorMatrix(ColorMatrix(values))
    }
    val alignment = if (variant != null) {
        BiasAlignment(horizontalBias = variant.focalX, verticalBias = variant.focalY)
    } else {
        BiasAlignment(0f, 0f)
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        alignment = alignment,
        colorFilter = colorFilter,
        modifier = modifier.clipToBounds()
    )
}

/**
 * Four distinct natural, inclusive "All Seasons & Harmony Combined" Kerala photography themes
 * cycled automatically across every year — including future years (2028, 2029, 2030, ...).
 */
val YEAR_FESTIVAL_THEMES: List<YearFestivalTheme> = listOf(
    YearFestivalTheme(
        id = "twilight_lights",
        imageRes = R.drawable.img_nat_year_twilight_lights_1798291085106,
        themeNameMl = "പ്രകാശവും സൗഹാർദ്ദവും",
        themeNameEn = "Twilight Harmony",
        scrimTopColor = Color(0x1F091A34),
        scrimBottomColor = Color(0xEB09172E),
        accentColor = Color(0xFFFFDC85),
        borderColor = Color(0xFF7EA6E6),
        badgeContainerColor = Color(0xCC132C54),
        badgeTextColor = Color(0xFFFFE6A3),
        cardTintColor = Color(0x141F4A93)
    ),
    YearFestivalTheme(
        id = "sunset_harvest",
        imageRes = R.drawable.img_nat_year_sunset_harvest_1798291086650,
        themeNameMl = "വിളവെടുപ്പും ഒരുമയും",
        themeNameEn = "Golden Harvest",
        scrimTopColor = Color(0x1F3D210C),
        scrimBottomColor = Color(0xEC321A09),
        accentColor = Color(0xFFFFD88F),
        borderColor = Color(0xFFE09A5E),
        badgeContainerColor = Color(0xCC5B2E12),
        badgeTextColor = Color(0xFFFFE5B5),
        cardTintColor = Color(0x14B86522)
    ),
    YearFestivalTheme(
        id = "emerald_harmony",
        imageRes = R.drawable.img_nat_year_emerald_harmony_1798291085652,
        themeNameMl = "കായൽ സൗഹാർദ്ദം",
        themeNameEn = "Emerald Backwaters",
        scrimTopColor = Color(0x1F063125),
        scrimBottomColor = Color(0xEB05251B),
        accentColor = Color(0xFFF6D984),
        borderColor = Color(0xFF4CA384),
        badgeContainerColor = Color(0xCC0C4735),
        badgeTextColor = Color(0xFFFCE6A6),
        cardTintColor = Color(0x140E6B4F)
    ),
    YearFestivalTheme(
        id = "misty_hills",
        imageRes = R.drawable.img_nat_year_misty_hills_1798291087674,
        themeNameMl = "മലനിരകളും കായലും",
        themeNameEn = "Hills to Backwaters",
        scrimTopColor = Color(0x1F183024),
        scrimBottomColor = Color(0xEB0D221A),
        accentColor = Color(0xFFF8DF88),
        borderColor = Color(0xFF9EB564),
        badgeContainerColor = Color(0xCC284122),
        badgeTextColor = Color(0xFFFCEBA8),
        cardTintColor = Color(0x14658336)
    )
)

/**
 * Deterministically assigns a unique combined Kerala landscape & harmony theme to every year.
 */
fun getYearFestivalTheme(year: Int): YearFestivalTheme {
    val index = Math.floorMod(year, YEAR_FESTIVAL_THEMES.size)
    return YEAR_FESTIVAL_THEMES[index]
}

/**
 * Subtle, true-to-life photographic light grades so every (year, month) looks like a distinct
 * natural photograph captured in different lighting and framing without harsh filters.
 */
private val NATURAL_PHOTO_VARIANTS: List<NaturalPhotoVariant> = listOf(
    NaturalPhotoVariant(
        moodLabel = "Golden Dawn",
        focalX = 0f,
        focalY = 0f,
        colorMatrixValues = null,
        tintWash = Color(0x12FFD580)
    ),
    NaturalPhotoVariant(
        moodLabel = "Soft Mist",
        focalX = -0.35f,
        focalY = -0.15f,
        colorMatrixValues = floatArrayOf(
            0.97f, 0f, 0f, 0f, 4f,
            0f, 1.01f, 0f, 0f, 6f,
            0f, 0f, 1.05f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f
        ),
        tintWash = Color(0x10CFE7F5)
    ),
    NaturalPhotoVariant(
        moodLabel = "Amber Dusk",
        focalX = 0.35f,
        focalY = 0.1f,
        colorMatrixValues = floatArrayOf(
            1.05f, 0f, 0f, 0f, 5f,
            0f, 0.99f, 0f, 0f, 1f,
            0f, 0f, 0.92f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f
        ),
        tintWash = Color(0x14FFB067)
    ),
    NaturalPhotoVariant(
        moodLabel = "Dewy Emerald",
        focalX = -0.2f,
        focalY = 0.2f,
        colorMatrixValues = floatArrayOf(
            0.95f, 0f, 0f, 0f, -2f,
            0f, 1.04f, 0f, 0f, 4f,
            0f, 0f, 0.99f, 0f, 1f,
            0f, 0f, 0f, 1f, 0f
        ),
        tintWash = Color(0x1055B38E)
    ),
    NaturalPhotoVariant(
        moodLabel = "Sunlit Honey",
        focalX = 0.25f,
        focalY = -0.2f,
        colorMatrixValues = floatArrayOf(
            1.04f, 0f, 0f, 0f, 6f,
            0f, 1.02f, 0f, 0f, 3f,
            0f, 0f, 0.94f, 0f, -2f,
            0f, 0f, 0f, 1f, 0f
        ),
        tintWash = Color(0x12FFE08A)
    ),
    NaturalPhotoVariant(
        moodLabel = "Cool Breeze",
        focalX = -0.4f,
        focalY = 0.05f,
        colorMatrixValues = floatArrayOf(
            0.94f, 0f, 0f, 0f, -2f,
            0f, 1.00f, 0f, 0f, 3f,
            0f, 0f, 1.06f, 0f, 7f,
            0f, 0f, 0f, 1f, 0f
        ),
        tintWash = Color(0x1076B4DC)
    ),
    NaturalPhotoVariant(
        moodLabel = "Warm Coral",
        focalX = 0.4f,
        focalY = -0.1f,
        colorMatrixValues = floatArrayOf(
            1.06f, 0f, 0f, 0f, 6f,
            0f, 0.98f, 0f, 0f, 0f,
            0f, 0f, 0.96f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ),
        tintWash = Color(0x12F5A88C)
    ),
    NaturalPhotoVariant(
        moodLabel = "Crisp Daylight",
        focalX = 0.1f,
        focalY = 0.25f,
        colorMatrixValues = floatArrayOf(
            1.02f, 0f, 0f, 0f, 3f,
            0f, 1.03f, 0f, 0f, 3f,
            0f, 0f, 1.02f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f
        ),
        tintWash = Color(0x0CFFFFFF)
    ),
    NaturalPhotoVariant(
        moodLabel = "Botanical Calm",
        focalX = -0.15f,
        focalY = -0.25f,
        colorMatrixValues = floatArrayOf(
            0.96f, 0f, 0f, 0f, 0f,
            0f, 1.03f, 0f, 0f, 5f,
            0f, 0f, 0.97f, 0f, -1f,
            0f, 0f, 0f, 1f, 0f
        ),
        tintWash = Color(0x106AC19E)
    )
)

/**
 * Generates a unique natural photo variant for every (year, month) combination so that no two
 * consecutive years show the exact same lighting/framing for the same month, including future years.
 */
private fun variantForYearMonth(year: Int, month: Int): NaturalPhotoVariant {
    val idx = Math.floorMod((year - 2019) * 5 + (month - 1) * 3, NATURAL_PHOTO_VARIANTS.size)
    return NATURAL_PHOTO_VARIANTS[idx]
}

/**
 * Selects a natural, secular, harmony-focused Kerala landscape & festival photo for each month.
 * Across years, months rotate between their primary seasonal photo and compatible natural harmony
 * scenes where appropriate, while always keeping the month's signature Kerala identity (e.g., Vishu
 * in April, Vallam Kali/Onam in August–September, Monsoon in June–July, Stars in December).
 */
fun getMonthlyFestivalArtwork(
    year: Int,
    month: Int,
    monthDays: List<KeralaDayDetails> = emptyList()
): MonthlyFestivalArtwork {
    val combinedEvents = monthDays.flatMap { day ->
        day.holidays + day.notableEvents
    }.map { it.lowercase(Locale.US) }

    val hasVishu = combinedEvents.any { "vishu" in it }
    val hasThiruvonam = combinedEvents.any { "thiruvonam" in it || "onam" in it }
    val hasDeepavali = combinedEvents.any { "deepavali" in it || "diwali" in it }
    val variant = variantForYearMonth(year, month)
    val altSlot = Math.floorMod(year + month, 3)

    val base = when (month) {
        1 -> MonthlyFestivalArtwork(
            imageRes = if (altSlot == 2) R.drawable.img_nat_year_misty_hills_1798291087674
            else R.drawable.img_nat_jan_munnar_1798291031989,
            badgeText = "മകരം • JAN",
            titleMl = "മഞ്ഞും വിളവെടുപ്പും",
            titleEn = "Munnar Harvest",
            subtitle = "Tea Hills, Sugarcane & New Year Harmony",
            landscapeTag = "Munnar Hills",
            accentColor = Color(0xFFF6D984),
            scrimBottomColor = Color(0xE00A2B1D),
            variant = variant
        )
        2 -> MonthlyFestivalArtwork(
            imageRes = R.drawable.img_nat_feb_varkala_1798291033260,
            badgeText = "കുംഭം • FEB",
            titleMl = "തീരസന്ധ്യ & വസന്തം",
            titleEn = "Varkala Coast",
            subtitle = "Golden Cliffs, Sea Breeze & Seasonal Garlands",
            landscapeTag = "Varkala Cliffs",
            accentColor = Color(0xFFFFD885),
            scrimBottomColor = Color(0xE02F1D10),
            variant = variant
        )
        3 -> MonthlyFestivalArtwork(
            imageRes = if (altSlot == 1) R.drawable.img_nat_year_sunset_harvest_1798291086650
            else R.drawable.img_nat_mar_palakkad_1798291033609,
            badgeText = "മീനം • MAR",
            titleMl = "വസന്തപ്പാടം & കുടകൾ",
            titleEn = "Palakkad Spring",
            subtitle = "Paddy Fields, Colorful Umbrellas & Unity",
            landscapeTag = "Palakkad Valley",
            accentColor = Color(0xFFFFDC85),
            scrimBottomColor = Color(0xE01A2B12),
            variant = variant
        )
        4 -> MonthlyFestivalArtwork(
            imageRes = R.drawable.img_nat_apr_vishu_1798291032875,
            badgeText = "മേടം • APR",
            titleMl = "വിഷുക്കണി",
            titleEn = "Vishu in Kuttanad",
            subtitle = "Kanikonna, Harvest Fruits, Kasavu & Morning Lamp",
            landscapeTag = "Kuttanad Groves",
            accentColor = Color(0xFFF7DB84),
            scrimBottomColor = Color(0xE0261F08),
            variant = variant
        )
        5 -> MonthlyFestivalArtwork(
            imageRes = R.drawable.img_nat_may_athirappilly_1798291034623,
            badgeText = "ഇടവം • MAY",
            titleMl = "വേനൽ സമൃദ്ധി",
            titleEn = "Athirappilly Harvest",
            subtitle = "Waterfalls, Tropical Mangoes, Jackfruit & May Day",
            landscapeTag = "Athirappilly Falls",
            accentColor = Color(0xFFFFE08D),
            scrimBottomColor = Color(0xE00C2B1A),
            variant = variant
        )
        6 -> MonthlyFestivalArtwork(
            imageRes = R.drawable.img_nat_jun_monsoon_1798291035587,
            badgeText = "മിഥുനം • JUN",
            titleMl = "ഇടവപ്പാതി മഴക്കാലം",
            titleEn = "Alappuzha Monsoon",
            subtitle = "Backwater Rain, Paper Boats & Warm Tea",
            landscapeTag = "Alappuzha Canals",
            accentColor = Color(0xFFC2EEE2),
            scrimBottomColor = Color(0xE0082A2A),
            variant = variant
        )
        7 -> MonthlyFestivalArtwork(
            imageRes = R.drawable.img_nat_jul_wayanad_1798291054676,
            badgeText = "കർക്കടകം • JUL",
            titleMl = "മൂടൽമഞ്ഞും മലനിരയും",
            titleEn = "Wayanad Mist",
            subtitle = "Bamboo Valleys, Herbal Warmth & Monsoon Calm",
            landscapeTag = "Wayanad Hills",
            accentColor = Color(0xFFD5F0E4),
            scrimBottomColor = Color(0xE00C2521),
            variant = variant
        )
        8 -> MonthlyFestivalArtwork(
            imageRes = if (altSlot == 2 && !hasThiruvonam) R.drawable.img_nat_year_emerald_harmony_1798291085652
            else R.drawable.img_nat_aug_vallamkali_1798291055200,
            badgeText = "ചിങ്ങം • AUG",
            titleMl = if (hasThiruvonam) "വള്ളംകളി & തിരുവോണം" else "വള്ളംകളി & ചിങ്ങം",
            titleEn = if (hasThiruvonam) "Vallam Kali & Onam" else "Punnamada Boat Race",
            subtitle = "Snake Boats, Teamwork & Shared Celebration",
            landscapeTag = "Punnamada Lake",
            accentColor = Color(0xFFF6D984),
            scrimBottomColor = Color(0xE00B2A1E),
            variant = variant
        )
        9 -> MonthlyFestivalArtwork(
            imageRes = if (altSlot == 0 && !hasThiruvonam) R.drawable.img_nat_year_emerald_harmony_1798291085652
            else R.drawable.img_nat_sep_onam_sadya_1798291058316,
            badgeText = "കന്നി • SEP",
            titleMl = if (hasThiruvonam) "തിരുവോണം & ഓണസദ്യ" else "ഓണസദ്യ & പൂക്കളം",
            titleEn = "Onam Feast & Harmony",
            subtitle = "Shared Banana-Leaf Sadya, Pookalam & Lotus Canals",
            landscapeTag = "Kumarakom Backwaters",
            accentColor = Color(0xFFFFDC87),
            scrimBottomColor = Color(0xE02A1A0D),
            variant = variant
        )
        10 -> MonthlyFestivalArtwork(
            imageRes = if (altSlot == 2) R.drawable.img_nat_year_twilight_lights_1798291085106
            else R.drawable.img_nat_oct_kochi_lights_1798291055582,
            badgeText = "തുലാം • OCT",
            titleMl = if (hasDeepavali) "ദീപങ്ങളും തീരവും" else "ഉത്സവദീപങ്ങൾ",
            titleEn = if (hasDeepavali) "Fort Kochi Lights" else "Coastal Lanterns",
            subtitle = "Chinese Fishing Nets, Marigolds & Evening Breeze",
            landscapeTag = "Fort Kochi Shore",
            accentColor = Color(0xFFFFD885),
            scrimBottomColor = Color(0xE0141F32),
            variant = variant
        )
        11 -> MonthlyFestivalArtwork(
            imageRes = R.drawable.img_nat_nov_bekal_lanterns_1798291056594,
            badgeText = "വൃശ്ചികം • NOV",
            titleMl = "പ്രകാശസന്ധ്യ",
            titleEn = "Festival of Lights",
            subtitle = "Shoreline Diyas, Floating Lanterns & Starry Bay",
            landscapeTag = "Bekal Coastline",
            accentColor = Color(0xFFFFDB82),
            scrimBottomColor = Color(0xE6081633),
            variant = variant
        )
        else -> MonthlyFestivalArtwork(
            imageRes = R.drawable.img_nat_dec_coastal_stars_1798291059641,
            badgeText = "ധനു • DEC",
            titleMl = "നക്ഷത്രരാത്രി & സന്തോഷം",
            titleEn = "Year-End Stars",
            subtitle = "Glowing Paper Stars, Backwaters & Shared Cheer",
            landscapeTag = "Kerala Coast",
            accentColor = Color(0xFFFFE29A),
            scrimBottomColor = Color(0xE6081C2B),
            variant = variant
        )
    }

    return if (hasVishu && month != 4) {
        base.copy(
            imageRes = R.drawable.img_nat_apr_vishu_1798291032875,
            titleMl = "വിഷുക്കണി",
            titleEn = "Vishu in Kuttanad",
            subtitle = "Kanikonna, Harvest Fruits, Kasavu & Morning Lamp",
            landscapeTag = "Kuttanad Groves"
        )
    } else {
        base
    }
}

/**
 * Combines the year's inclusive cultural & seasonal Kerala milestones into tappable chips.
 * Automatically picks up dates from KeralaCalendarRepository for any present or future year.
 */
fun getCombinedYearFestivalHighlights(
    year: Int,
    calendarRepository: KeralaCalendarRepository
): List<YearCombinedFestivalHighlight> {
    val yearHolidays = calendarRepository.getHolidaysForYear(year)
    if (yearHolidays.isEmpty()) {
        return DEFAULT_ANNUAL_FESTIVAL_HIGHLIGHTS
    }

    val seen = LinkedHashSet<String>()
    val result = mutableListOf<YearCombinedFestivalHighlight>()

    fun maybeAdd(label: String, month: Int) {
        if (seen.add(label)) {
            result.add(YearCombinedFestivalHighlight(label = label, month = month))
        }
    }

    yearHolidays.forEach { day ->
        val joined = day.holidays.joinToString(" ").lowercase(Locale.US)
        when {
            "pongal" in joined || "makara" in joined -> maybeAdd("Harvest / Pongal", day.date.month)
            "republic" in joined -> maybeAdd("Republic Day", day.date.month)
            "vishu" in joined -> maybeAdd("Vishu", day.date.month)
            "may day" in joined -> maybeAdd("May Day", day.date.month)
            "independence" in joined -> maybeAdd("Independence Day", day.date.month)
            "thiruvonam" in joined -> maybeAdd("Onam / Vallam Kali", day.date.month)
            "gandhi" in joined -> maybeAdd("Gandhi Jayanthi", day.date.month)
            "deepavali" in joined || "diwali" in joined -> maybeAdd("Festival of Lights", day.date.month)
            "christmas" in joined -> maybeAdd("Year-End Stars", day.date.month)
        }
    }

    if (result.none { it.label == "Vishu" }) maybeAdd("Vishu", 4)
    if (result.none { it.label == "Monsoon" }) maybeAdd("Monsoon", 6)
    if (result.none { it.label == "Onam / Vallam Kali" }) maybeAdd("Onam / Vallam Kali", 8)
    if (result.none { it.label == "Year-End Stars" }) maybeAdd("Year-End Stars", 12)

    return result.sortedBy { it.month }
}

private val DEFAULT_ANNUAL_FESTIVAL_HIGHLIGHTS = listOf(
    YearCombinedFestivalHighlight("Munnar Harvest", 1),
    YearCombinedFestivalHighlight("Varkala Coast", 2),
    YearCombinedFestivalHighlight("Palakkad Spring", 3),
    YearCombinedFestivalHighlight("Vishu", 4),
    YearCombinedFestivalHighlight("Athirappilly", 5),
    YearCombinedFestivalHighlight("Monsoon", 6),
    YearCombinedFestivalHighlight("Wayanad Mist", 7),
    YearCombinedFestivalHighlight("Vallam Kali", 8),
    YearCombinedFestivalHighlight("Onam Feast", 9),
    YearCombinedFestivalHighlight("Fort Kochi", 10),
    YearCombinedFestivalHighlight("Bekal Lights", 11),
    YearCombinedFestivalHighlight("Year-End Stars", 12)
)
