package com.reewaaz.tonal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reewaaz.tonal.data.CityResult
import com.reewaaz.tonal.data.Quote
import com.reewaaz.tonal.data.QuoteDeck
import com.reewaaz.tonal.data.StudioTemplate
import com.reewaaz.tonal.data.TempUnits
import com.reewaaz.tonal.data.WeatherPresets
import com.reewaaz.tonal.data.WeatherRepository
import com.reewaaz.tonal.data.WidgetConfig
import com.reewaaz.tonal.data.WidgetType
import com.reewaaz.tonal.data.formatCountdownDate
import com.reewaaz.tonal.data.quoteForConfig
import com.reewaaz.tonal.data.quoteForToday
import com.reewaaz.tonal.data.simulatedWeather
import com.reewaaz.tonal.widget.PaintData
import com.reewaaz.tonal.widget.WidgetRenderer
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale
import kotlin.random.Random

@Composable
fun EditorScreen(
    state: TonalAppState,
    route: Route.Editor,
    scheme: ColorScheme,
) {
    val context = LocalContext.current
    var draft by remember(route) { mutableStateOf(route.draft) }
    val type = draft.type
    val isNew = route.existingId == null
    val scrollState = rememberScrollState()

    // Preview-only interactive state ---------------------------------------------------------
    var demoCount by remember(route) {
        mutableIntStateOf(
            if (draft.countDate == LocalDate.now().toString() && draft.count > 0) draft.count else 5
        )
    }
    var demoQuoteIndex by remember(route) {
        mutableIntStateOf(if (draft.quoteIndex >= 0) draft.quoteIndex else quoteForToday())
    }
    val quoteInteractive = type == WidgetType.DAILY_QUOTE && draft.body.isBlank()

    // Weather search state ------------------------------------------------------------------
    var cityQuery by rememberSaveable { mutableStateOf("") }
    var cityResults by remember { mutableStateOf<List<CityResult>>(emptyList()) }
    var citySearching by remember { mutableStateOf(false) }
    var cityError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun searchCities() {
        val query = cityQuery.trim()
        if (query.length < 2 || citySearching) return
        citySearching = true
        cityError = null
        scope.launch {
            runCatching { WeatherRepository.searchCities(query) }
                .onSuccess { list ->
                    cityResults = list
                    cityError = if (list.isEmpty()) "No cities matched “$query”. Try another spelling." else null
                }
                .onFailure {
                    cityResults = emptyList()
                    cityError = "Couldn't reach the city search. Check your connection or pick a preset."
                }
            citySearching = false
        }
    }

    // Preview data ---------------------------------------------------------------------------
    val previewData: PaintData = remember(draft, demoCount, demoQuoteIndex) {
        val base = WidgetRenderer.previewData(draft, countOverride = if (type == WidgetType.HYDRATION) demoCount else null)
        when {
            type == WidgetType.DAILY_QUOTE && draft.body.isBlank() -> {
                val idx = Math.floorMod(demoQuoteIndex, QuoteDeck.size)
                base.copy(quote = QuoteDeck[idx])
            }
            type == WidgetType.WEATHER_NOW && draft.weather == null -> base.copy(weather = simulatedWeather())
            else -> base
        }
    }

    fun onPreviewTap() {
        when {
            type == WidgetType.HYDRATION -> {
                val goal = draft.goal.coerceAtLeast(1)
                demoCount = if (demoCount >= goal) 0 else demoCount + 1
            }
            quoteInteractive -> {
                val step = if (QuoteDeck.size > 1) 1 + Random.nextInt(QuoteDeck.size - 1) else 1
                demoQuoteIndex = Math.floorMod(demoQuoteIndex + step, QuoteDeck.size)
            }
        }
    }

    // Save actions ---------------------------------------------------------------------------
    fun cleaned(): WidgetConfig = draft.copy(
        title = draft.title.trim(),
        body = draft.body.trim(),
        author = draft.author.trim(),
    )

    val canTryPreview = type == WidgetType.HYDRATION || quoteInteractive
    val hintText: String? = when {
        type == WidgetType.HYDRATION -> "Tap the preview to add a glass — this demo doesn't change your real count."
        quoteInteractive -> "Tap the preview to shuffle the deck. Your home screen widget picks one daily."
        type == WidgetType.CLOCK_DAYLIGHT || type == WidgetType.CLOCK_SPLIT ->
            "Live digits are drawn by Android's TextClock, so the time stays exact while your phone sleeps."
        type == WidgetType.WEATHER_NOW && draft.weather == null ->
            "Showing sample conditions. Real weather loads as soon as this widget is added to your home screen."
        type == WidgetType.MONTH_GRID -> "Always shows the current month, with today highlighted in your palette."
        type == WidgetType.COUNTDOWN -> "Today is ${LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))}. Days update every day."
        type == WidgetType.DAILY_NOTE -> "Tap the note on your home screen to rewrite it any time."
        else -> null
    }

    BackHandler { state.closeEditor() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = scheme.surface,
        contentColor = scheme.onSurface,
    ) {
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Top bar ---------------------------------------------------------------------------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { state.closeEditor() }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = scheme.onSurface)
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = editorTitle(route, draft),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        route.placed -> "On your home screen · edits update it live"
                        isNew -> if (route.custom) "New from Studio" else "Built-in · restyle and add"
                        else -> "Saved in My widgets"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Pill("${type.form.label}", scheme.primaryContainer, scheme.onPrimaryContainer)
        }

        // Scrollable content ----------------------------------------------------------------
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp),
        ) {
            PreviewStage(
                scheme = scheme,
                decorated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .then(if (canTryPreview) Modifier.clickable(onClick = { onPreviewTap() }) else Modifier),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    WidgetPreview(
                        config = draft,
                        scheme = scheme,
                        data = previewData,
                        scale = 3.0f,
                        modifier = if (type.form == com.reewaaz.tonal.data.WidgetForm.SQUARE) {
                            Modifier.width(204.dp)
                        } else {
                            Modifier.fillMaxWidth()
                        },
                    )
                }
            }
            if (hintText != null) {
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp),
                )
            }

            // Type-specific controls ---------------------------------------------------------
            when (type) {
                WidgetType.DAILY_NOTE -> NoteFields(draft, scheme) { draft = it }
                WidgetType.DAILY_QUOTE -> QuoteFields(
                    draft = draft,
                    scheme = scheme,
                    onChange = {
                        draft = it
                        if (it.body.isBlank()) {
                            demoQuoteIndex = if (it.quoteIndex >= 0) it.quoteIndex else quoteForToday()
                        }
                    },
                )
                WidgetType.COUNTDOWN -> CountdownFields(draft, scheme) { draft = it }
                WidgetType.HYDRATION -> HydrationFields(
                    draft = draft,
                    scheme = scheme,
                    onChange = {
                        draft = it
                        demoCount = demoCount.coerceAtMost(it.goal)
                    },
                )
                WidgetType.WEATHER_NOW -> WeatherFields(
                    draft = draft,
                    scheme = scheme,
                    query = cityQuery,
                    onQueryChange = { cityQuery = it },
                    results = cityResults,
                    searching = citySearching,
                    error = cityError,
                    onSearch = { searchCities() },
                    onPickCity = { city ->
                        draft = draft.copy(
                            cityName = city.name,
                            cityCountry = city.countryCode,
                            latitude = city.latitude,
                            longitude = city.longitude,
                            weather = null,
                        )
                        cityQuery = ""
                        cityResults = emptyList()
                        cityError = null
                    },
                    onChange = { draft = it },
                )
                else -> BuiltInInfo(type, scheme)
            }

            // Tone ---------------------------------------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Tone", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        draft.style.blurb + ".",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
            }
            ToneStylePicker(
                scheme = scheme,
                selected = draft.style,
                onSelect = { draft = draft.copy(style = it) },
                modifier = Modifier.padding(top = 10.dp),
            )

            Text(
                text = "Colors come from your ${com.reewaaz.tonal.core.paletteOption(state.paletteId).label.lowercase()} palette. Change it in Mine → Appearance.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp, start = 4.dp, end = 4.dp, bottom = 24.dp),
            )
        }

        // Bottom actions --------------------------------------------------------------------
        Surface(
            color = scheme.surfaceContainer,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (route.placed) {
                    Button(
                        onClick = {
                            val config = cleaned()
                            state.savePlaced(config)
                            state.closeEditor()
                            state.say("Widget updated on your home screen.")
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save & update widget", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            state.saveToLibrary(cleaned())
                            state.closeEditor(Tab.MINE)
                            state.say("Saved to My widgets.")
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(0.38f)
                            .height(54.dp),
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val config = cleaned()
                            val requested = state.saveAndPin(config)
                            state.closeEditor(Tab.MINE)
                            if (requested) {
                                state.say("Confirm in the launcher to place your widget.")
                            } else {
                                state.say("Saved. Add it from your home-screen widget picker.")
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(0.62f)
                            .height(54.dp),
                    ) {
                        Text("Add to home screen", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
    }
}

private fun editorTitle(route: Route.Editor, draft: WidgetConfig): String {
    val type = draft.type
    return when {
        route.placed -> "Edit ${draft.displayName}"
        route.existingId != null -> "Edit ${draft.displayName}"
        route.custom -> when (route.template) {
            StudioTemplate.NOTE -> "New note"
            StudioTemplate.QUOTE -> "New quote card"
            StudioTemplate.COUNTDOWN -> "New countdown"
            StudioTemplate.HYDRATION -> "New sip counter"
            StudioTemplate.WEATHER -> "New weather card"
            null -> "New ${type.title}"
        }
        else -> "Restyle ${type.title}"
    }
}

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        modifier = modifier.padding(top = 20.dp, bottom = 8.dp, start = 4.dp),
    )
}

@Composable
private fun TonalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    maxLength: Int = 200,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= maxLength) onValueChange(it) },
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(20.dp),
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        supportingText = { Text("${value.length}/$maxLength") },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun ChoiceRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (id, label) ->
            SelectionChip(label = label, selected = selected == id, onClick = { onSelect(id) })
        }
    }
}

@Composable
private fun NoteFields(draft: WidgetConfig, scheme: ColorScheme, onChange: (WidgetConfig) -> Unit) {
    FieldLabel("Title")
    TonalTextField(
        value = draft.title,
        onValueChange = { onChange(draft.copy(title = it)) },
        label = "Note title",
        maxLength = 28,
    )
    FieldLabel("Note")
    TonalTextField(
        value = draft.body,
        onValueChange = { onChange(draft.copy(body = it)) },
        label = "Write something worth keeping",
        singleLine = false,
        minLines = 3,
        maxLines = 4,
        maxLength = 150,
    )
    FieldLabel("Lettering")
    ChoiceRow(
        options = listOf("script" to "Handwritten", "clean" to "Clean sans"),
        selected = draft.textStyle.ifBlank { "script" },
        onSelect = { onChange(draft.copy(textStyle = it)) },
    )
}

@Composable
private fun QuoteFields(draft: WidgetConfig, scheme: ColorScheme, onChange: (WidgetConfig) -> Unit) {
    FieldLabel("Your quote")
    TonalTextField(
        value = draft.body,
        onValueChange = { onChange(draft.copy(body = it)) },
        label = "Quote",
        placeholder = "Leave empty to use the daily deck",
        singleLine = false,
        minLines = 2,
        maxLines = 4,
        maxLength = 130,
    )
    FieldLabel("Author")
    TonalTextField(
        value = draft.author,
        onValueChange = { onChange(draft.copy(author = it)) },
        label = "Who said it?",
        placeholder = "You",
        maxLength = 26,
    )
    FieldLabel("Lettering")
    ChoiceRow(
        options = listOf("serif" to "Editorial serif", "sans" to "Clean sans"),
        selected = draft.textStyle.ifBlank { "serif" },
        onSelect = { onChange(draft.copy(textStyle = it)) },
    )
    Text(
        "Leave the quote empty to borrow from Tonal's deck. On your home screen, tap the widget to shuffle it; the edit chip opens this screen.",
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
    )
}

@Composable
private fun CountdownFields(draft: WidgetConfig, scheme: ColorScheme, onChange: (WidgetConfig) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    FieldLabel("Event")
    TonalTextField(
        value = draft.title,
        onValueChange = { onChange(draft.copy(title = it)) },
        label = "What are you counting to?",
        placeholder = "New Year",
        maxLength = 24,
    )
    FieldLabel("Date")
    Surface(
        onClick = { showPicker = true },
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.DateRange, contentDescription = null, tint = scheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    formatCountdownDate(draft.targetDate),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    "Tap to change the date",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Pill("Change", scheme.primaryContainer, scheme.onPrimaryContainer)
        }
    }
    if (showPicker) {
        val initialMillis = remember(draft.targetDate) {
            runCatching {
                LocalDate.parse(draft.targetDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull() ?: LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onChange(draft.copy(targetDate = date.toString()))
                    }
                    showPicker = false
                }) { Text("Pick date") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState, showModeToggle = false)
        }
    }
    val target = runCatching { LocalDate.parse(draft.targetDate) }.getOrNull()
    val days = target?.let { java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), it) }
    if (days != null) {
        val note = when {
            days > 0 -> "${days} ${if (days == 1L) "day" else "days"} to go."
            days == 0L -> "That's today — the widget will say TODAY."
            else -> "That date is in the past, so the widget shows ${-days} ${if (days == -1L) "day" else "days"} ago."
        }
        Text(
            note,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
        )
    }
}

@Composable
private fun HydrationFields(draft: WidgetConfig, scheme: ColorScheme, onChange: (WidgetConfig) -> Unit) {
    FieldLabel("Name in Tonal")
    TonalTextField(
        value = draft.title,
        onValueChange = { onChange(draft.copy(title = it)) },
        label = "Widget name",
        placeholder = "Hydration",
        maxLength = 20,
    )
    FieldLabel("Daily goal")
    ChoiceRow(
        options = listOf("6" to "6 glasses", "8" to "8 glasses", "10" to "10 glasses", "12" to "12 glasses"),
        selected = draft.goal.toString(),
        onSelect = { value -> value.toIntOrNull()?.let { onChange(draft.copy(goal = it)) } },
    )
    Text(
        "The name is shown in Tonal's lists; the widget itself keeps its friendly “Tap to add a glass” prompt. On your home screen, tap the tile to add a glass and tap the reset chip to start the day over. The count resets automatically at midnight.",
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
    )
}

@Composable
private fun WeatherFields(
    draft: WidgetConfig,
    scheme: ColorScheme,
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<CityResult>,
    searching: Boolean,
    error: String?,
    onSearch: () -> Unit,
    onPickCity: (CityResult) -> Unit,
    onChange: (WidgetConfig) -> Unit,
) {
    FieldLabel("City")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search any city") },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, capitalization = KeyboardCapitalization.Words),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            trailingIcon = {
                if (searching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = scheme.primary,
                    )
                } else {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search cities", tint = scheme.primary)
                    }
                }
            },
            modifier = Modifier.weight(1f),
        )
    }
    Text(
        "${draft.cityName}${if (draft.cityCountry.isNotBlank()) ", ${draft.cityCountry}" else ""} · ${"%.2f".format(draft.latitude)}°, ${"%.2f".format(draft.longitude)}°",
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
    )
    if (error != null) {
        Text(
            error,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.error,
            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
        )
    }
    if (results.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = scheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = 4.dp)) {
                results.forEach { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPickCity(city) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(city.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (city.subtitle.isNotBlank()) {
                                Text(
                                    city.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    FieldLabel("Popular cities")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WeatherPresets.forEach { city ->
            val selected = city.name == draft.cityName &&
                kotlin.math.abs(city.latitude - draft.latitude) < 0.02 &&
                kotlin.math.abs(city.longitude - draft.longitude) < 0.02
            SelectionChip(label = city.name, selected = selected, onClick = { onPickCity(city) })
        }
    }

    FieldLabel("Units")
    ChoiceRow(
        options = listOf(
            TempUnits.CELSIUS.name to "Celsius (°C)",
            TempUnits.FAHRENHEIT.name to "Fahrenheit (°F)",
        ),
        selected = draft.units.name,
        onSelect = { name -> runCatching { TempUnits.valueOf(name) }.getOrNull()?.let { onChange(draft.copy(units = it)) } },
    )
    Text(
        "Weather comes from Open-Meteo and refreshes about every 45 minutes. Tap the widget on your home screen for an instant refresh; the edit chip opens this screen.",
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
    )
}

@Composable
private fun BuiltInInfo(type: WidgetType, scheme: ColorScheme) {
    val text = when (type) {
        WidgetType.CLOCK_DAYLIGHT, WidgetType.CLOCK_SPLIT ->
            "This clock is hand-drawn by Tonal, with live digits layered by Android. Pick a tone below and it will match your palette. Tap the clock on your home screen to open your alarm clock."
        WidgetType.BATTERY_BLOOM ->
            "Battery Bloom reads your charge and charging state, then paints a tonal ring. Tap the widget on your home screen to refresh it instantly."
        WidgetType.MONTH_GRID ->
            "Month Grid always shows the current month, with today's date picked out in your palette. Tap it on your home screen to open your calendar."
        else -> "Choose a tone below. The widget follows your palette automatically."
    }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}
