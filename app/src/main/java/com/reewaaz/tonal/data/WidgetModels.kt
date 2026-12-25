package com.reewaaz.tonal.data

import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

enum class WidgetCategory(val label: String) {
    TIME("Time"),
    DAILY("Daily"),
    WORDS("Words"),
    PLANS("Plans"),
}

enum class WidgetForm(val label: String) {
    WIDE("4 × 2"),
    SQUARE("2 × 2"),
    TALL("4 × 3"),
}

/** Material 3 tonal role combinations offered as one-tap widget moods. */
enum class ToneStyle(val label: String, val blurb: String) {
    NIGHT("Night", "Inverse surface with bright tonal blocks"),
    TONAL("Tonal", "Primary container with a soft accent"),
    BLOOM("Bloom", "Tertiary container, playful and warm"),
    VIVID("Vivid", "Bold primary field with contrasting blocks"),
    SOFT("Soft", "Surface container with calm tonal colour"),
}

enum class TempUnits(val label: String, val symbol: String) {
    CELSIUS("°C", "°"),
    FAHRENHEIT("°F", "°"),
}

/** The nine hand-built Tonal widgets. Each one has its own home-screen provider. */
enum class WidgetType(
    val id: String,
    val title: String,
    val tagline: String,
    val category: WidgetCategory,
    val form: WidgetForm,
    val defaultStyle: ToneStyle,
) {
    CLOCK_DAYLIGHT(
        id = "clock_daylight",
        title = "Daylight Clock",
        tagline = "A bold live clock with today's date in full colour.",
        category = WidgetCategory.TIME,
        form = WidgetForm.WIDE,
        defaultStyle = ToneStyle.TONAL,
    ),
    CLOCK_SPLIT(
        id = "clock_split",
        title = "Split Clock",
        tagline = "Stacked hours and minutes on a punchy square tile.",
        category = WidgetCategory.TIME,
        form = WidgetForm.SQUARE,
        defaultStyle = ToneStyle.NIGHT,
    ),
    BATTERY_BLOOM(
        id = "battery_bloom",
        title = "Battery Bloom",
        tagline = "A playful ring that shows your charge at a glance.",
        category = WidgetCategory.DAILY,
        form = WidgetForm.SQUARE,
        defaultStyle = ToneStyle.TONAL,
    ),
    WEATHER_NOW(
        id = "weather_now",
        title = "Weather Now",
        tagline = "Today's sky and temperature for a city you choose.",
        category = WidgetCategory.DAILY,
        form = WidgetForm.WIDE,
        defaultStyle = ToneStyle.BLOOM,
    ),
    MONTH_GRID(
        id = "month_grid",
        title = "Month Grid",
        tagline = "The whole month at a glance, with today picked out.",
        category = WidgetCategory.TIME,
        form = WidgetForm.TALL,
        defaultStyle = ToneStyle.SOFT,
    ),
    HYDRATION(
        id = "hydration",
        title = "Sip Counter",
        tagline = "Tap to log a glass and keep your water goal in sight.",
        category = WidgetCategory.DAILY,
        form = WidgetForm.SQUARE,
        defaultStyle = ToneStyle.BLOOM,
    ),
    DAILY_QUOTE(
        id = "daily_quote",
        title = "Daily Quote",
        tagline = "A pocket-sized lift. Tap to shuffle, or make it yours.",
        category = WidgetCategory.WORDS,
        form = WidgetForm.WIDE,
        defaultStyle = ToneStyle.NIGHT,
    ),
    DAILY_NOTE(
        id = "daily_note",
        title = "Daily Note",
        tagline = "A handwritten-style card for one thought worth keeping.",
        category = WidgetCategory.WORDS,
        form = WidgetForm.WIDE,
        defaultStyle = ToneStyle.BLOOM,
    ),
    COUNTDOWN(
        id = "countdown",
        title = "Countdown",
        tagline = "Big days, one date. Keep what's next in view.",
        category = WidgetCategory.PLANS,
        form = WidgetForm.SQUARE,
        defaultStyle = ToneStyle.VIVID,
    );

    /** Preview canvas size in logical dp. Home-screen widgets are rendered against the same grid. */
    val previewWidthDp: Int
        get() = when (form) {
            WidgetForm.WIDE -> 300
            WidgetForm.SQUARE -> 140
            WidgetForm.TALL -> 300
        }
    val previewHeightDp: Int
        get() = when (form) {
            WidgetForm.WIDE -> 140
            WidgetForm.SQUARE -> 140
            WidgetForm.TALL -> 214
        }

    val isCustomisable: Boolean
        get() = this == WEATHER_NOW || this == HYDRATION || this == DAILY_QUOTE ||
            this == DAILY_NOTE || this == COUNTDOWN || this == CLOCK_DAYLIGHT || this == CLOCK_SPLIT

    companion object {
        fun fromId(id: String?): WidgetType? = entries.firstOrNull { it.id == id }
    }
}

/** Templates available in the Studio tab. */
enum class StudioTemplate(
    val type: WidgetType,
    val title: String,
    val blurb: String,
) {
    NOTE(WidgetType.DAILY_NOTE, "Write a note", "A handwritten card for a thought, a plan or a tiny win."),
    QUOTE(WidgetType.DAILY_QUOTE, "Make a quote card", "Your words in a big expressive frame, or borrow from the deck."),
    COUNTDOWN(WidgetType.COUNTDOWN, "Start a countdown", "A date that matters, with the days front and centre."),
    HYDRATION(WidgetType.HYDRATION, "Track a habit", "A tap-to-count tile for water — or any daily goal."),
    WEATHER(WidgetType.WEATHER_NOW, "Pin the sky", "Live conditions for a city you pick, refreshed in the background."),
}

data class WeatherSnapshot(
    val tempC: Double = 0.0,
    val feelsLikeC: Double = 0.0,
    val highC: Double = 0.0,
    val lowC: Double = 0.0,
    val code: Int = 0,
    val isDay: Boolean = true,
    val windKmh: Double = 0.0,
    val humidity: Int = 0,
    val fetchedAt: Long = 0L,
    val cityLabel: String = "",
)

data class WidgetConfig(
    val id: String = UUID.randomUUID().toString(),
    val type: WidgetType,
    val style: ToneStyle = type.defaultStyle,
    /** Note title / countdown title / hydration label. */
    val title: String = "",
    /** Note body / custom quote text. */
    val body: String = "",
    /** Custom quote author. */
    val author: String = "",
    /** "script" | "clean" for notes, "serif" | "sans" for quotes. Empty means the type default. */
    val textStyle: String = "",
    /** ISO local date, e.g. 2027-01-01. */
    val targetDate: String = "",
    val goal: Int = 8,
    val count: Int = 0,
    val countDate: String = "",
    /** -1 picks the quote of the day; any other value indexes the bundled deck. */
    val quoteIndex: Int = -1,
    val cityName: String = "Kathmandu",
    val cityCountry: String = "NP",
    val latitude: Double = 27.7172,
    val longitude: Double = 85.3240,
    val units: TempUnits = TempUnits.CELSIUS,
    val weather: WeatherSnapshot? = null,
    /** True when the config started life as a built-in widget rather than a Studio creation. */
    val fromBuiltIn: Boolean = false,
    /**
     * False only for default configs auto-created when Android reports a brand-new launcher widget
     * that the app didn't pin. Those disappear again if the widget is removed without being edited.
     */
    val keepInLibrary: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val displayName: String
        get() = when (type) {
            WidgetType.WEATHER_NOW -> "Weather · ${cityName.ifBlank { "Kathmandu" }}"
            WidgetType.HYDRATION -> title.ifBlank { "Sip Counter" }
            WidgetType.DAILY_QUOTE -> if (body.isBlank()) "Daily Quote" else "Quote · ${author.ifBlank { "My words" }}"
            WidgetType.DAILY_NOTE -> title.ifBlank { "Daily Note" }
            WidgetType.COUNTDOWN -> title.ifBlank { "Countdown" }
            else -> type.title
        }

    val isCustomContent: Boolean
        get() = when (type) {
            WidgetType.WEATHER_NOW, WidgetType.HYDRATION, WidgetType.DAILY_QUOTE,
            WidgetType.DAILY_NOTE, WidgetType.COUNTDOWN -> true
            else -> false
        }
}

object WidgetDefaults {
    fun nextNewYear(today: LocalDate = LocalDate.now()): LocalDate {
        val thisYear = LocalDate.of(today.year, Month.JANUARY, 1)
        return if (thisYear.isAfter(today)) thisYear else thisYear.plusYears(1)
    }

    fun create(
        type: WidgetType,
        style: ToneStyle = type.defaultStyle,
        fromBuiltIn: Boolean = true,
        today: LocalDate = LocalDate.now(),
    ): WidgetConfig {
        val base = WidgetConfig(type = type, style = style, fromBuiltIn = fromBuiltIn)
        return when (type) {
            WidgetType.DAILY_NOTE -> base.copy(
                title = "A little note",
                body = "Tap to write a thought, a reminder, or a tiny win worth keeping.",
                textStyle = "script",
            )
            WidgetType.DAILY_QUOTE -> base.copy(
                title = "",
                body = "",
                author = "",
                textStyle = "serif",
                quoteIndex = -1,
            )
            WidgetType.COUNTDOWN -> base.copy(
                title = "New Year",
                targetDate = nextNewYear(today).toString(),
            )
            WidgetType.HYDRATION -> base.copy(
                title = "Hydration",
                goal = 8,
                count = 0,
                countDate = today.toString(),
            )
            WidgetType.WEATHER_NOW -> base.copy(
                cityName = "Kathmandu",
                cityCountry = "NP",
                latitude = 27.7172,
                longitude = 85.3240,
                units = TempUnits.CELSIUS,
            )
            else -> base
        }
    }
}

/** Small, hand-picked public-domain and original lines for the Daily Quote widget. */
data class Quote(val text: String, val author: String)

val QuoteDeck: List<Quote> = listOf(
    Quote("Simplicity is the ultimate sophistication.", "Leonardo da Vinci"),
    Quote("Well done is better than well said.", "Benjamin Franklin"),
    Quote("The best way out is always through.", "Robert Frost"),
    Quote("Nothing in life is to be feared, it is only to be understood.", "Marie Curie"),
    Quote("It is never too late to be what you might have been.", "George Eliot"),
    Quote("Whether you think you can, or you think you can't — you're right.", "Henry Ford"),
    Quote("The only way to do great work is to love what you do.", "Steve Jobs"),
    Quote("In the middle of difficulty lies opportunity.", "Albert Einstein"),
    Quote("What you do makes a difference, and you have to decide what kind of difference you want to make.", "Jane Goodall"),
    Quote("Courage is grace under pressure.", "Ernest Hemingway"),
    Quote("The journey of a thousand miles begins with one step.", "Lao Tzu"),
    Quote("We are what we repeatedly do. Excellence, then, is not an act, but a habit.", "Will Durant"),
    Quote("Small steps still move the mountain.", "Tonal"),
    Quote("Begin again, as often as needed.", "Tonal"),
    Quote("Make room for slow mornings and clear afternoons.", "Tonal"),
    Quote("What you tend to, grows.", "Tonal"),
    Quote("A calmer phone makes room for a clearer head.", "Tonal"),
    Quote("One thing at a time, done with care.", "Tonal"),
    Quote("Rest is part of the work.", "Tonal"),
    Quote("Keep the promise you made to yourself.", "Tonal"),
    Quote("Let the next small step be enough.", "Tonal"),
    Quote("Light is best seen through what it touches.", "Tonal"),
    Quote("A good day starts with noticing it.", "Tonal"),
    Quote("You don't have to hurry to go far.", "Tonal"),
)

fun quoteForToday(today: LocalDate = LocalDate.now()): Int =
    Math.floorMod(today.toEpochDay().toInt(), QuoteDeck.size)

fun quoteForConfig(config: WidgetConfig, today: LocalDate = LocalDate.now()): Quote {
    if (config.body.isNotBlank()) {
        return Quote(config.body.trim(), config.author.trim())
    }
    val index = if (config.quoteIndex >= 0) {
        Math.floorMod(config.quoteIndex, QuoteDeck.size)
    } else {
        quoteForToday(today)
    }
    return QuoteDeck[index]
}

fun Month.displayName(locale: Locale = Locale.getDefault()): String =
    getDisplayName(TextStyle.FULL, locale)

fun formatCountdownDate(iso: String): String {
    val date = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return "Pick a date"
    return "${date.dayOfMonth} ${date.month.displayName(Locale.ENGLISH).take(3)} ${date.year}"
}
