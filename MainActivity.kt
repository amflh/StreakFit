package com.amflh.streakfit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.ChronoUnit

private val Black = Color(0xFF000000)
private val Panel = Color(0xFF151515)
private val White = Color(0xFFF4F4F4)
private val Muted = Color(0xFF929292)
private val Red = Color(0xFFFF3B30)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("streakfit", MODE_PRIVATE)
        setContent {
            var activities by remember {
                mutableStateOf(loadActivities(prefs.getString("activities", null)))
            }
            fun persist(list: List<FitActivity>) {
                activities = list
                prefs.edit().putString("activities", saveActivities(list)).apply()
            }
            StreakFitApp(
                activities = activities,
                onAdd = { name, days ->
                    if (name.isNotBlank()) persist(activities + FitActivity(
                        id = System.currentTimeMillis().toString(), name = name.trim(), days = days
                    ))
                },
                onToggle = { item ->
                    val today = LocalDate.now().toString()
                    val updated = if (today in item.completed) item.copy(completed = item.completed - today)
                    else item.copy(completed = item.completed + today)
                    persist(activities.map { if (it.id == item.id) updated else it })
                },
                onDelete = { item -> persist(activities.filterNot { it.id == item.id }) }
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

private fun loadActivities(raw: String?): List<FitActivity> = try {
    val arr = JSONArray(raw ?: "[]")
    (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        val d = o.getJSONArray("days")
        val c = o.getJSONArray("completed")
        FitActivity(o.getString("id"), o.getString("name"),
            (0 until d.length()).map { d.getInt(it) }.toSet(),
            (0 until c.length()).map { c.getString(it) }.toSet())
    }
} catch (_: Exception) { emptyList() }

private fun saveActivities(items: List<FitActivity>): String {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(JSONObject().put("id", item.id).put("name", item.name)
            .put("days", JSONArray(item.days.sorted())).put("completed", JSONArray(item.completed.sorted())))
    }
    return arr.toString()
}

private fun streak(item: FitActivity): Int {
    var date = LocalDate.now()
    if (date.toString() !in item.completed && date.dayOfWeek.value in item.days) date = date.minusDays(1)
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

@Composable
private fun StreakFitApp(
    activities: List<FitActivity>,
    onAdd: (String, Set<Int>) -> Unit,
    onToggle: (FitActivity) -> Unit,
    onDelete: (FitActivity) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5, 6, 7)) }
    val today = LocalDate.now().toString()
    MaterialTheme(colorScheme = darkColorScheme(
        background = Black, surface = Panel, primary = Red, onBackground = White,
        onSurface = White, secondary = Muted
    )) {
        Scaffold(containerColor = Black, floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = Red, contentColor = White) {
                Text("+", fontSize = 28.sp)
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().background(Black).padding(padding).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("STREAK", color = White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("FIT", color = Red, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
                Text("MAŁE KROKI. REGULARNY POSTĘP.", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("DZISIAJ", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                        Text(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")), color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("AKTYWNOŚCI", color = Muted, fontSize = 11.sp, letterSpacing = 1.2.sp)
                        Text(activities.size.toString().padStart(2, '0'), color = Red, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("TWOJE AKTYWNOŚCI", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(10.dp))
                if (activities.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("—", color = Red, fontSize = 42.sp)
                            Text("Jeszcze nic tu nie ma", color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text("Dodaj pierwszą aktywność przyciskiem +", color = Muted, fontSize = 12.sp)
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
                        items(activities, key = { it.id }) { item ->
                            val done = today in item.completed
                            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.days.sorted().joinToString(" · ") { dayLabel(it) }}   /   PASSA ${streak(item)} DNI", color = Muted, fontSize = 10.sp)
                                    }
                                    Box(Modifier.size(42.dp).background(if (done) Red else Color(0xFF292929), CircleShape)
                                        .clickable { onToggle(item) }, contentAlignment = Alignment.Center) {
                                        Text(if (done) "✓" else "○", color = White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (done) "ZALICZONE DZISIAJ" else "DO ZROBIENIA DZISIAJ", color = if (done) Red else Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                                    Text("Usuń", color = Muted, fontSize = 11.sp, modifier = Modifier.clickable { onDelete(item) })
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showAdd) {
            AlertDialog(
                onDismissRequest = { showAdd = false },
                containerColor = Panel,
                title = { Text("Nowa aktywność", color = White) },
                text = {
                    Column {
                        BasicTextField(value = name, onValueChange = { name = it }, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = White, fontSize = 16.sp),
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF252525), RoundedCornerShape(8.dp)).padding(12.dp),
                            decorationBox = { inner -> if (name.isEmpty()) Text("Np. trening siłowy", color = Muted); inner() })
                        Spacer(Modifier.height(16.dp))
                        Text("DNI AKTYWNOŚCI", color = Muted, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            (1..7).forEach { day ->
                                val chosen = day in selectedDays
                                Box(Modifier.weight(1f).aspectRatio(1f).background(if (chosen) Red else Color(0xFF292929), CircleShape)
                                    .clickable { selectedDays = if (chosen) selectedDays - day else selectedDays + day }, contentAlignment = Alignment.Center) {
                                    Text(dayLabel(day).take(1), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    if (name.isNotBlank() && selectedDays.isNotEmpty()) {
                        onAdd(name, selectedDays); name = ""; selectedDays = setOf(1,2,3,4,5,6,7); showAdd = false
                    }
                }) { Text("DODAJ", color = Red) } },
                dismissButton = { TextButton(onClick = { showAdd = false }) { Text("ANULUJ", color = Muted) } }
            )
        }
    }
}

private fun dayLabel(day: Int): String = when (day) {
    1 -> "Pon"; 2 -> "Wt"; 3 -> "Śr"; 4 -> "Czw"; 5 -> "Pt"; 6 -> "Sob"; else -> "Ndz"
}
