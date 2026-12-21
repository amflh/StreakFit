package com.amflh.streakfit

import android.app.DatePickerDialog
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val DefaultAccent = Color(0xFFFF453A)
private val SuccessDark = Color(0xFF35C978)
private val SuccessLight = Color(0xFF168A48)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("streakfit", MODE_PRIVATE)
        setContent {
            var activities by remember {
                mutableStateOf(loadActivities(prefs.getString("activities", null)))
            }
            var themeMode by remember {
                mutableStateOf(prefs.getString("theme_mode", "DARK") ?: "DARK")
            }
            var profile by remember { mutableStateOf(loadProfile(prefs)) }
            var showCompleted by remember {
                mutableStateOf(prefs.getBoolean("show_completed_today", true))
            }
            var accentKey by remember {
                mutableStateOf(prefs.getString("accent_color", "red") ?: "red")
            }

            fun persistActivities(updated: List<FitActivity>) {
                activities = updated
                prefs.edit().putString("activities", saveActivities(updated)).apply()
            }

            StreakFitApp(
                activities = activities,
                onAdd = { name, days ->
                    if (name.isNotBlank() && days.isNotEmpty()) {
                        persistActivities(
                            activities + FitActivity(
                                id = System.currentTimeMillis().toString(),
                                name = name.trim(),
                                days = days
                            )
                        )
                    }
                },
                onToggle = { item ->
                    val today = LocalDate.now().toString()
                    val updated = if (today in item.completed) {
                        item.copy(completed = item.completed - today)
                    } else {
                        item.copy(completed = item.completed + today)
                    }
                    persistActivities(activities.map { if (it.id == item.id) updated else it })
                },
                onDelete = { item ->
                    persistActivities(activities.filterNot { it.id == item.id })
                },
                themeMode = themeMode,
                onThemeChange = {
                    themeMode = it
                    prefs.edit().putString("theme_mode", it).apply()
                },
                profile = profile,
                onProfileChange = {
                    profile = it
                    saveProfile(prefs, it)
                },
                accentKey = accentKey,
                onAccentChange = {
                    accentKey = it
                    prefs.edit().putString("accent_color", it).apply()
                },
                showCompleted = showCompleted,
                onShowCompletedChange = {
                    showCompleted = it
                    prefs.edit().putBoolean("show_completed_today", it).apply()
                }
            )
        }
    }
}

private data class FitActivity(
    val id: String,
    val name: String,
    val days: Set<Int>,
    val completed: Set<String> = emptySet()
)

private data class ProfileData(
    val name: String = "",
    val birthDate: String = "",
    val height: String = "",
    val weight: String = "",
    val initialHeight: String = "",
    val initialWeight: String = ""
)

private enum class AppPage { TODAY, ALL, ADD, PROFILE, SETTINGS }

private data class AppPalette(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val success: Color,
    val accent: Color
)

private fun accentColor(key: String): Color = when (key) {
    "blue" -> Color(0xFF3B82F6)
    "purple" -> Color(0xFF9B6BDF)
    "green" -> Color(0xFF22A06B)
    "orange" -> Color(0xFFFF9F0A)
    "cyan" -> Color(0xFF00A6C7)
    else -> DefaultAccent
}

private fun appPalette(dark: Boolean, accent: Color) = if (dark) {
    AppPalette(
        background = Color(0xFF050505),
        surface = Color(0xFF171717),
        surfaceAlt = Color(0xFF242424),
        text = Color(0xFFF7F7F7),
        muted = Color(0xFF9A9A9A),
        border = Color(0xFF383838),
        success = SuccessDark,
        accent = accent
    )
} else {
    AppPalette(
        background = Color(0xFFF4F4F2),
        surface = Color(0xFFFFFFFF),
        surfaceAlt = Color(0xFFE9E9E6),
        text = Color(0xFF171717),
        muted = Color(0xFF777777),
        border = Color(0xFF242424),
        success = SuccessLight,
        accent = accent
    )
}

private fun loadProfile(prefs: SharedPreferences) = ProfileData(
    name = prefs.getString("profile_name", "") ?: "",
    birthDate = prefs.getString("profile_birth_date", "") ?: "",
    height = prefs.getString("profile_height", "") ?: "",
    weight = prefs.getString("profile_weight", "") ?: "",
    // Older versions only stored the current value. Use it as the starting measurement.
    initialHeight = prefs.getString("profile_initial_height", null)
        ?: (prefs.getString("profile_height", "") ?: ""),
    initialWeight = prefs.getString("profile_initial_weight", null)
        ?: (prefs.getString("profile_weight", "") ?: "")
)

private fun saveProfile(prefs: SharedPreferences, profile: ProfileData) {
    prefs.edit()
        .putString("profile_name", profile.name)
        .putString("profile_birth_date", profile.birthDate)
        .putString("profile_height", profile.height)
        .putString("profile_weight", profile.weight)
        .putString("profile_initial_height", profile.initialHeight)
        .putString("profile_initial_weight", profile.initialWeight)
        .apply()
}

private fun parseMeasure(value: String): Double? =
    value.trim().replace(',', '.').toDoubleOrNull()

private fun formatMeasureDelta(value: Double, decimals: Boolean): String =
    if (decimals) String.format(Locale("pl", "PL"), "%.1f", value)
    else value.toInt().toString()

private fun heightProgress(current: String, initial: String): String? {
    val now = parseMeasure(current) ?: return null
    val first = parseMeasure(initial) ?: return "Pierwszy pomiar wzrostu zapisze się po zakończeniu edycji."
    val change = now - first
    return when {
        change > 0 -> "Urosłeś o ${formatMeasureDelta(change, false)} cm względem pierwszego pomiaru."
        change < 0 -> "Wpisany wzrost jest o ${formatMeasureDelta(-change, false)} cm niższy niż pierwszy pomiar."
        else -> "Wzrost bez zmian względem pierwszego pomiaru."
    }
}

private fun weightProgress(current: String, initial: String): String? {
    val now = parseMeasure(current) ?: return null
    val first = parseMeasure(initial) ?: return "Pierwszy pomiar masy zapisze się po zakończeniu edycji."
    val change = now - first
    return when {
        change > 0 -> "Masa ciała wzrosła o ${formatMeasureDelta(change, true)} kg względem pierwszego pomiaru."
        change < 0 -> "Masa ciała spadła o ${formatMeasureDelta(-change, true)} kg względem pierwszego pomiaru."
        else -> "Masa ciała bez zmian względem pierwszego pomiaru."
    }
}

private fun ageLabel(birthDate: LocalDate, today: LocalDate = LocalDate.now()): String {
    val age = Period.between(birthDate, today)
    fun years(n: Int) = when {
        n % 10 == 1 && n % 100 != 11 -> "rok"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "lata"
        else -> "lat"
    }
    fun months(n: Int) = when {
        n == 1 -> "miesiąc"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "miesiące"
        else -> "miesięcy"
    }
    fun days(n: Int) = if (n == 1) "dzień" else "dni"
    return "${age.years} ${years(age.years)}, ${age.months} ${months(age.months)} i ${age.days} ${days(age.days)}"
}

private fun loadActivities(raw: String?): List<FitActivity> = try {
    val arr = JSONArray(raw ?: "[]")
    (0 until arr.length()).map { i ->
        val item = arr.getJSONObject(i)
        val days = item.getJSONArray("days")
        val completed = item.getJSONArray("completed")
        FitActivity(
            id = item.getString("id"),
            name = item.getString("name"),
            days = (0 until days.length()).map { days.getInt(it) }.toSet(),
            completed = (0 until completed.length()).map { completed.getString(it) }.toSet()
        )
    }
} catch (_: Exception) {
    emptyList()
}

private fun saveActivities(items: List<FitActivity>): String {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            JSONObject()
                .put("id", item.id)
                .put("name", item.name)
                .put("days", JSONArray(item.days.sorted()))
                .put("completed", JSONArray(item.completed.sorted()))
        )
    }
    return arr.toString()
}

private fun streak(item: FitActivity): Int {
    var date = LocalDate.now()
    if (date.dayOfWeek.value in item.days && date.toString() !in item.completed) {
        date = date.minusDays(1)
    }
    var count = 0
    var checked = 0
    while (checked < 370) {
        if (date.dayOfWeek.value in item.days) {
            if (date.toString() in item.completed) count++ else break
        }
        date = date.minusDays(1)
        checked++
    }
    return count
}

private fun longestStreak(item: FitActivity): Int {
    val first = item.completed.minOrNull() ?: return 0
    var date = LocalDate.parse(first)
    val today = LocalDate.now()
    var current = 0
    var longest = 0
    while (!date.isAfter(today)) {
        if (date.dayOfWeek.value in item.days) {
            if (date.toString() in item.completed) {
                current++
                longest = maxOf(longest, current)
            } else {
                current = 0
            }
        }
        date = date.plusDays(1)
    }
    return longest
}

private fun dayLabel(day: Int): String = when (day) {
    1 -> "Pn"
    2 -> "Wt"
    3 -> "Śr"
    4 -> "Cz"
    5 -> "Pt"
    6 -> "Sb"
    else -> "Nd"
}

@Composable
private fun StreakFitApp(
    activities: List<FitActivity>,
    onAdd: (String, Set<Int>) -> Unit,
    onToggle: (FitActivity) -> Unit,
    onDelete: (FitActivity) -> Unit,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    profile: ProfileData,
    onProfileChange: (ProfileData) -> Unit,
    accentKey: String,
    onAccentChange: (String) -> Unit,
    showCompleted: Boolean,
    onShowCompletedChange: (Boolean) -> Unit
) {
    val dark = when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    val colors = appPalette(dark, accentColor(accentKey))
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            secondary = SuccessDark,
            background = colors.background,
            surface = colors.surface,
            surfaceVariant = colors.surfaceAlt,
            onBackground = colors.text,
            onSurface = colors.text,
            onSurfaceVariant = colors.muted
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            secondary = SuccessLight,
            background = colors.background,
            surface = colors.surface,
            surfaceVariant = colors.surfaceAlt,
            onBackground = colors.text,
            onSurface = colors.text,
            onSurfaceVariant = colors.muted
        )
    }

    var page by remember { mutableStateOf(AppPage.TODAY) }
    val haptics = LocalHapticFeedback.current

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            containerColor = colors.background,
            bottomBar = {
                BottomBar(
                    page = page,
                    colors = colors,
                    onSelect = { page = it }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(haptics) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    .padding(padding)
                    .background(colors.background)
            ) {
                when (page) {
                    AppPage.TODAY -> TodayScreen(
                        activities = activities,
                        showCompleted = showCompleted,
                        colors = colors,
                        onToggle = onToggle,
                        onDelete = onDelete,
                        onAddClick = { page = AppPage.ADD }
                    )
                    AppPage.ALL -> AllActivitiesScreen(
                        activities = activities,
                        colors = colors,
                        onToggle = onToggle,
                        onDelete = onDelete,
                        onAddClick = { page = AppPage.ADD }
                    )
                    AppPage.ADD -> AddActivityScreen(
                        colors = colors,
                        onSave = { name, days ->
                            onAdd(name, days)
                            page = AppPage.TODAY
                        },
                        onCancel = { page = AppPage.TODAY }
                    )
                    AppPage.PROFILE -> ProfileScreen(
                        activities = activities,
                        profile = profile,
                        onProfileChange = onProfileChange,
                        colors = colors
                    )
                    AppPage.SETTINGS -> SettingsScreen(
                        themeMode = themeMode,
                        onThemeChange = onThemeChange,
                        accentKey = accentKey,
                        onAccentChange = onAccentChange,
                        showCompleted = showCompleted,
                        onShowCompletedChange = onShowCompletedChange,
                        colors = colors
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBar(
    page: AppPage,
    colors: AppPalette,
    onSelect: (AppPage) -> Unit
) {
    Surface(
        color = colors.surface,
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 7.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem("◷", "Dzisiaj", page == AppPage.TODAY, colors, Modifier.weight(1f)) {
                onSelect(AppPage.TODAY)
            }
            NavItem("▦", "Wszystkie", page == AppPage.ALL, colors, Modifier.weight(1f)) {
                onSelect(AppPage.ALL)
            }
            Box(
                modifier = Modifier.weight(1f).height(58.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable {
                            onSelect(if (page == AppPage.ADD) AppPage.TODAY else AppPage.ADD)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (page == AppPage.ADD) "×" else "+",
                        color = Color.White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
            NavItem("◉", "Mój panel", page == AppPage.PROFILE, colors, Modifier.weight(1f)) {
                onSelect(AppPage.PROFILE)
            }
            NavItem("⚙", "Ustawienia", page == AppPage.SETTINGS, colors, Modifier.weight(1f)) {
                onSelect(AppPage.SETTINGS)
            }
        }
    }
}

@Composable
private fun NavItem(
    symbol: String,
    label: String,
    selected: Boolean,
    colors: AppPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.surfaceAlt else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            symbol,
            color = if (selected) colors.accent else colors.muted,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            label,
            color = if (selected) colors.text else colors.muted,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ScreenHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    colors: AppPalette
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 22.dp, bottom = 18.dp)
    ) {
        Text(
            eyebrow.uppercase(),
            color = colors.accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.8.sp
        )
        Spacer(Modifier.height(5.dp))
        Text(
            title,
            color = colors.text,
            fontSize = 30.sp,
            fontWeight = FontWeight.Black
        )
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = colors.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TodayScreen(
    activities: List<FitActivity>,
    showCompleted: Boolean,
    colors: AppPalette,
    onToggle: (FitActivity) -> Unit,
    onDelete: (FitActivity) -> Unit,
    onAddClick: () -> Unit
) {
    val today = LocalDate.now()
    val planned = activities
        .filter { today.dayOfWeek.value in it.days }
        .filter { showCompleted || today.toString() !in it.completed }
        .sortedBy { today.toString() in it.completed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            eyebrow = "PLAN DNIA",
            title = "Dzisiaj",
            subtitle = today.format(DateTimeFormatter.ofPattern("EEEE, dd.MM.yyyy", Locale("pl", "PL"))),
            colors = colors
        )
        Text(
            "Przesuń w prawo, aby zaliczyć, lub w lewo, aby cofnąć. Przytrzymaj, aby usunąć.",
            color = colors.muted,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(13.dp))
        if (planned.isEmpty()) {
            EmptyState(
                title = if (activities.isEmpty()) "Zacznij od pierwszej aktywności" else "Na dziś nie ma już planu",
                subtitle = if (activities.isEmpty()) {
                    "Dodaj nawyk lub trening, a pojawi się tutaj."
                } else {
                    "Możesz dodać coś nowego albo odpocząć."
                },
                colors = colors,
                onAddClick = onAddClick,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 18.dp)
            ) {
                items(planned, key = { it.id }) { item ->
                    ActivityTile(
                        item = item,
                        completed = today.toString() in item.completed,
                        allowSwipe = true,
                        colors = colors,
                        onToggle = onToggle,
                        onDelete = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun AllActivitiesScreen(
    activities: List<FitActivity>,
    colors: AppPalette,
    onToggle: (FitActivity) -> Unit,
    onDelete: (FitActivity) -> Unit,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        ScreenHeader(
            eyebrow = "TWOJA BAZA",
            title = "Wszystkie",
            subtitle = "Każda aktywność i jej aktualna passa.",
            colors = colors
        )
        Text(
            "Przytrzymaj kafelek, aby wyświetlić opcję usuwania.",
            color = colors.muted,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(13.dp))
        if (activities.isEmpty()) {
            EmptyState(
                title = "Nie masz jeszcze aktywności",
                subtitle = "Utwórz pierwszą i zacznij budować swoją serię.",
                colors = colors,
                onAddClick = onAddClick,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 18.dp)
            ) {
                items(activities.sortedBy { it.name.lowercase() }, key = { it.id }) { item ->
                    ActivityTile(
                        item = item,
                        completed = LocalDate.now().toString() in item.completed,
                        allowSwipe = false,
                        colors = colors,
                        onToggle = onToggle,
                        onDelete = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    title: String,
    subtitle: String,
    colors: AppPalette,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(colors.surfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = colors.accent, fontSize = 45.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(
            subtitle,
            color = colors.muted,
            fontSize = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onAddClick,
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
            shape = RoundedCornerShape(15.dp)
        ) {
            Text("DODAJ AKTYWNOŚĆ", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ActivityTile(
    item: FitActivity,
    completed: Boolean,
    allowSwipe: Boolean,
    colors: AppPalette,
    onToggle: (FitActivity) -> Unit,
    onDelete: (FitActivity) -> Unit
) {
    var deleting by remember(item.id) { mutableStateOf(false) }
    var dragOffset by remember(item.id, completed) { mutableFloatStateOf(0f) }
    val thresholdPx = with(LocalDensity.current) { 88.dp.toPx() }
    val shape = RoundedCornerShape(20.dp)
    val tileColor = if (completed && allowSwipe) colors.success else colors.surface
    val foreground = if (completed && allowSwipe) Color.White else colors.text

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (allowSwipe && completed) colors.accent else if (allowSwipe) colors.success else colors.surfaceAlt)
    ) {
        if (allowSwipe && !completed) {
            Text(
                "✓  ZALICZ",
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 16.dp),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        if (allowSwipe && completed) {
            Text(
                "↶  COFNIJ",
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Column(
            modifier = Modifier
                .offset { IntOffset(dragOffset.roundToInt(), 0) }
                .fillMaxWidth()
                .background(tileColor, shape)
                .border(1.dp, if (completed && allowSwipe) colors.success else colors.border, shape)
                .then(
                    if (allowSwipe) {
                        Modifier.pointerInput(item.id, completed) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if ((!completed && dragOffset >= thresholdPx) || (completed && dragOffset <= -thresholdPx)) onToggle(item)
                                    dragOffset = 0f
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    dragOffset = (dragOffset + dragAmount).coerceIn(-thresholdPx * 1.45f, thresholdPx * 1.45f)
                                    change.consume()
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .combinedClickable(
                    onClick = { if (deleting) deleting = false },
                    onLongClick = { deleting = true }
                )
                .padding(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.name,
                        color = foreground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        item.days.sorted().joinToString("  ·  ") { dayLabel(it) },
                        color = if (completed && allowSwipe) Color.White.copy(alpha = 0.82f) else colors.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (completed && allowSwipe) Color.White.copy(alpha = 0.18f)
                            else colors.surfaceAlt
                        )
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🔥", fontSize = 15.sp)
                    Text(
                        streak(item).toString(),
                        color = if (completed && allowSwipe) Color.White else colors.accent,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        "DNI SERII",
                        color = if (completed && allowSwipe) Color.White.copy(alpha = 0.86f) else colors.muted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (completed) "✓  ZALICZONE DZISIAJ" else if (allowSwipe) "PRZESUŃ W PRAWO, ABY ZALICZYĆ" else "AKTYWNOŚĆ",
                    color = if (completed) {
                        if (allowSwipe) Color.White else colors.success
                    } else {
                        if (completed && allowSwipe) Color.White else colors.muted
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.weight(1f)
                )
                if (allowSwipe && !completed) {
                    Text("→", color = colors.muted, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (deleting) {
                Spacer(Modifier.height(13.dp))
                HorizontalDivider(color = colors.accent.copy(alpha = 0.45f))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Usunąć aktywność?",
                        color = colors.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { deleting = false }) {
                        Text("ANULUJ", color = colors.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onDelete(item) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text("USUŃ", color = Color.White, fontWeight = FontWeight.Black, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddActivityScreen(
    colors: AppPalette,
    onSave: (String, Set<Int>) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5, 6, 7)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 22.dp)
    ) {
        ScreenHeader(
            eyebrow = "NOWY PLAN",
            title = "Dodaj aktywność",
            subtitle = "Wybierz nazwę i dni, w które chcesz ją wykonywać.",
            colors = colors
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                .padding(17.dp)
        ) {
            Text("NAZWA AKTYWNOŚCI", color = colors.muted, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Np. trening siłowy") },
                singleLine = true,
                shape = RoundedCornerShape(15.dp)
            )
            Spacer(Modifier.height(22.dp))
            Text("WYBIERZ DNI", color = colors.muted, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { day ->
                    val selected = day in selectedDays
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(if (selected) colors.accent else colors.surfaceAlt)
                            .border(1.dp, if (selected) colors.accent else colors.border, CircleShape)
                            .clickable {
                                selectedDays = if (selected) selectedDays - day else selectedDays + day
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            dayLabel(day),
                            color = if (selected) Color.White else colors.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Zaznacz przynajmniej jeden dzień. Seria będzie liczona według tego planu.",
                color = colors.muted,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { onSave(name.trim(), selectedDays) },
            enabled = name.isNotBlank() && selectedDays.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
        ) {
            Text("DODAJ DO PLANU", color = Color.White, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
        }
        Spacer(Modifier.height(5.dp))
        TextButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("ANULUJ", color = colors.muted, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProfileScreen(
    activities: List<FitActivity>,
    profile: ProfileData,
    onProfileChange: (ProfileData) -> Unit,
    colors: AppPalette
) {
    val longest = activities.maxOfOrNull { longestStreak(it) } ?: 0
    val current = activities.maxOfOrNull { streak(it) } ?: 0
    val completedCount = activities.sumOf { it.completed.size }
    val context = LocalContext.current
    val parsedBirthDate = runCatching { LocalDate.parse(profile.birthDate) }.getOrNull()
        ?.takeIf { !it.isAfter(LocalDate.now()) }

    fun openBirthDatePicker() {
        val initial = parsedBirthDate ?: LocalDate.now()
        val picker = DatePickerDialog(
            context,
            { _, year, month, day ->
                val selected = LocalDate.of(year, month + 1, day)
                onProfileChange(profile.copy(birthDate = selected.toString()))
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        )
        picker.datePicker.maxDate = System.currentTimeMillis()
        picker.show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 22.dp)
    ) {
        ScreenHeader(
            eyebrow = "TWOJE POSTĘPY",
            title = profile.name.ifBlank { "Mój panel" },
            subtitle = "Twoje dane i statystyki aktywności.",
            colors = colors
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("NAJDŁUŻSZA SERIA", longest.toString(), "dni", colors, Modifier.weight(1f))
            StatCard("OBECNA SERIA", current.toString(), "dni", colors, Modifier.weight(1f))
            StatCard("ZALICZENIA", completedCount.toString(), "łącznie", colors, Modifier.weight(1f))
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "MOJE DANE",
            color = colors.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.1.sp
        )
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = profile.name,
                onValueChange = { onProfileChange(profile.copy(name = it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nazwa profilu") },
                placeholder = { Text("Jak mamy się do Ciebie zwracać?") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(13.dp))
            Text("DATA URODZENIA", color = colors.muted, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { openBirthDatePicker() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text)
            ) {
                Text(
                    parsedBirthDate?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                        ?: "Wybierz datę urodzenia",
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Start
                )
                Text("▦", color = colors.accent, fontSize = 18.sp)
            }
            if (parsedBirthDate != null) {
                Spacer(Modifier.height(7.dp))
                Text(
                    "Twój wiek: ${ageLabel(parsedBirthDate)}",
                    color = colors.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(15.dp))
            OutlinedTextField(
                value = profile.height,
                onValueChange = { onProfileChange(profile.copy(height = it.filter(Char::isDigit).take(3))) },
                modifier = Modifier.fillMaxWidth().onFocusChanged { focus ->
                    if (!focus.isFocused && profile.initialHeight.isBlank() && parseMeasure(profile.height) != null) {
                        onProfileChange(profile.copy(initialHeight = profile.height.trim()))
                    }
                },
                label = { Text("Wzrost") },
                suffix = { Text("cm") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp)
            )
            heightProgress(profile.height, profile.initialHeight)?.let { progress ->
                Spacer(Modifier.height(5.dp))
                Text(progress, color = colors.muted, fontSize = 11.sp)
                if (profile.initialHeight.isNotBlank()) {
                    Text("Pierwszy pomiar: ${profile.initialHeight} cm", color = colors.muted, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(13.dp))
            OutlinedTextField(
                value = profile.weight,
                onValueChange = { onProfileChange(profile.copy(weight = it.filter { char -> char.isDigit() || char == ',' || char == '.' }.take(5))) },
                modifier = Modifier.fillMaxWidth().onFocusChanged { focus ->
                    if (!focus.isFocused && profile.initialWeight.isBlank() && parseMeasure(profile.weight) != null) {
                        onProfileChange(profile.copy(initialWeight = profile.weight.trim()))
                    }
                },
                label = { Text("Masa ciała") },
                suffix = { Text("kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp)
            )
            weightProgress(profile.weight, profile.initialWeight)?.let { progress ->
                Spacer(Modifier.height(5.dp))
                Text(progress, color = colors.muted, fontSize = 11.sp)
                if (profile.initialWeight.isNotBlank()) {
                    Text("Pierwszy pomiar: ${profile.initialWeight} kg", color = colors.muted, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(11.dp))
            Text(
                "Wiek jest obliczany z daty urodzenia. Pierwsze zapisane wartości wzrostu i masy są punktem odniesienia dla kolejnych pomiarów.",
                color = colors.muted,
                fontSize = 11.sp
            )
            Text(
                "Dane profilu są zapisywane lokalnie na tym urządzeniu.",
                color = colors.muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    suffix: String,
    colors: AppPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(122.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(17.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title,
            color = colors.muted,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.3.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(value, color = colors.accent, fontSize = 27.sp, fontWeight = FontWeight.Black)
        Text(suffix, color = colors.muted, fontSize = 9.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingsScreen(
    themeMode: String,
    onThemeChange: (String) -> Unit,
    accentKey: String,
    onAccentChange: (String) -> Unit,
    showCompleted: Boolean,
    onShowCompletedChange: (Boolean) -> Unit,
    colors: AppPalette
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 22.dp)
    ) {
        ScreenHeader(
            eyebrow = "PERSONALIZACJA",
            title = "Ustawienia",
            subtitle = "Dostosuj wygląd i zachowanie aplikacji.",
            colors = colors
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Text("MOTYW APLIKACJI", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(5.dp))
            Text("Wybierz czarny, biały lub motyw telefonu.", color = colors.muted, fontSize = 11.sp)
            Spacer(Modifier.height(13.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ThemeButton("Czarny", "DARK", themeMode, colors, Modifier.weight(1f), onThemeChange)
                ThemeButton("Biały", "LIGHT", themeMode, colors, Modifier.weight(1f), onThemeChange)
                ThemeButton("System", "SYSTEM", themeMode, colors, Modifier.weight(1f), onThemeChange)
            }
        }
        Spacer(Modifier.height(13.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Text("KOLOR AKCENTU", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(5.dp))
            Text("Zmień czerwony kolor przycisków i wyróżnień.", color = colors.muted, fontSize = 11.sp)
            Spacer(Modifier.height(13.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(
                    Triple("Czerwony", "red", Color(0xFFFF453A)),
                    Triple("Niebieski", "blue", Color(0xFF3B82F6)),
                    Triple("Fiolet", "purple", Color(0xFF9B6BDF)),
                    Triple("Zielony", "green", Color(0xFF22A06B)),
                    Triple("Pomarańcz", "orange", Color(0xFFFF9F0A)),
                    Triple("Błękit", "cyan", Color(0xFF00A6C7))
                ).forEach { (label, key, swatch) ->
                    Column(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .clickable { onAccentChange(key) }.padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(31.dp).clip(CircleShape)
                                .background(swatch)
                                .border(
                                    if (accentKey == key) 3.dp else 1.dp,
                                    if (accentKey == key) colors.text else colors.border,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (accentKey == key) Text("✓", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(label, color = if (accentKey == key) colors.text else colors.muted, fontSize = 7.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        Spacer(Modifier.height(13.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pokazuj zaliczone aktywności", color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(3.dp))
                Text("Wyłącz, aby ukrywać je z ekranu Dzisiaj.", color = colors.muted, fontSize = 11.sp)
            }
            Switch(
                checked = showCompleted,
                onCheckedChange = onShowCompletedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accent)
            )
        }
        Spacer(Modifier.height(13.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Text("O APLIKACJI", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(5.dp))
            Text("StreakFit • wersja 2.1", color = colors.muted, fontSize = 12.sp)
            Text("Twoje aktywności i profil są przechowywane lokalnie na urządzeniu.", color = colors.muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ThemeButton(
    label: String,
    value: String,
    selected: String,
    colors: AppPalette,
    modifier: Modifier = Modifier,
    onClick: (String) -> Unit
) {
    val active = selected == value
    Button(
        onClick = { onClick(value) },
        modifier = modifier.height(43.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) colors.accent else colors.surfaceAlt,
            contentColor = if (active) Color.White else colors.text
        )
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
