package cat.oscar.plantyourday.ui.screens

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cat.oscar.plantyourday.R
import cat.oscar.plantyourday.data.ActivityStat
import cat.oscar.plantyourday.data.StatsData
import cat.oscar.plantyourday.data.TodoApi
import cat.oscar.plantyourday.network.RetrofitClient
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Stats for a single day, built from the calendar endpoint */
data class DayStats(
    val date: LocalDate,
    val totalTasks: Int,
    val completedTasks: Int,
    val pendingTasks: Int,
    val tasks: List<DayTaskInfo>
)

data class DayTaskInfo(
    val name: String,
    val coverUrl: String?,
    val validated: Boolean,
    val done: Boolean,
    val hourFrom: Int
)

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    alumno: Alumno,
    stats: StatsData?,
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val apiDateFormatter = remember { DateTimeFormatter.ofPattern("dd-MM-yyyy") }

    // Daily stats state
    var dailyStats by remember { mutableStateOf<List<DayStats>>(emptyList()) }
    var isLoadingDaily by remember { mutableStateOf(true) }
    var selectedDay by remember { mutableStateOf<DayStats?>(null) }

    // Load last 7 days
    LaunchedEffect(alumno.id) {
        isLoadingDaily = true
        val today = LocalDate.now()
        val days = mutableListOf<DayStats>()

        for (i in 6 downTo 0) {
            val date = today.minusDays(i.toLong())
            try {
                val dateStr = date.format(apiDateFormatter)
                val response = RetrofitClient.instance.getActivitiesForDay(alumno.id, dateStr)
                if (response.successful) {
                    val dayApi = response.data?.days?.firstOrNull()
                    val todos = dayApi?.todo.orEmpty()
                    val completed = todos.count { it.validated || it.done }
                    val taskInfos = todos.map { todo ->
                        DayTaskInfo(
                            name = todo.activity.name,
                            coverUrl = todo.activity.cover,
                            validated = todo.validated,
                            done = todo.done,
                            hourFrom = todo.hourFrom
                        )
                    }
                    days.add(
                        DayStats(
                            date = date,
                            totalTasks = todos.size,
                            completedTasks = completed,
                            pendingTasks = todos.size - completed,
                            tasks = taskInfos.sortedBy { it.hourFrom }
                        )
                    )
                } else {
                    days.add(DayStats(date, 0, 0, 0, emptyList()))
                }
            } catch (e: Exception) {
                Log.e("StatsScreen", "Error loading day ${date}: ${e.message}")
                days.add(DayStats(date, 0, 0, 0, emptyList()))
            }
        }

        dailyStats = days
        isLoadingDaily = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            stringResource(R.string.statistics),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF2D3748)
                        )
                        Text(
                            alumno.nombre,
                            fontSize = 13.sp,
                            color = Color(0xFF8893A7)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back_desc), tint = Color(0xFF2D3748))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF0F4F8)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // ═══════════════════════════════════════════
            // SECTION 1: Daily Stats (last 7 days)
            // ═══════════════════════════════════════════
            Text(
                stringResource(R.string.daily_stats_title),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = Color(0xFF2D3748),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (isLoadingDaily) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                }
            } else {
                // ── Week bar chart ──
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            stringResource(R.string.last_7_days),
                            fontSize = 13.sp,
                            color = Color(0xFF8893A7),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Bar chart row
                        val maxTasks = dailyStats.maxOfOrNull { it.totalTasks } ?: 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            dailyStats.forEach { day ->
                                val isSelected = selectedDay?.date == day.date
                                val isToday = day.date == LocalDate.now()
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable { selectedDay = if (isSelected) null else day },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    // Task count label
                                    if (day.totalTasks > 0) {
                                        Text(
                                            "${day.completedTasks}/${day.totalTasks}",
                                            fontSize = 8.sp,
                                            color = Color(0xFF8893A7),
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }

                                    // Bar
                                    val barHeight = if (maxTasks > 0 && day.totalTasks > 0)
                                        (day.totalTasks.toFloat() / maxTasks * 80).dp
                                    else 4.dp

                                    val completedFraction = if (day.totalTasks > 0)
                                        day.completedTasks.toFloat() / day.totalTasks
                                    else 0f

                                    val barColor = when {
                                        day.totalTasks == 0 -> Color(0xFFE2E8F0)
                                        completedFraction >= 1f -> Color(0xFF48BB78)
                                        completedFraction >= 0.5f -> Color(0xFFF6AD55)
                                        else -> Color(0xFFF56565)
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(barHeight)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                if (isSelected) barColor
                                                else barColor.copy(alpha = 0.7f)
                                            )
                                            .then(
                                                if (isSelected) Modifier.background(
                                                    barColor,
                                                    RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                                )
                                                else Modifier
                                            )
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Day label
                                    val dayLabel = day.date.dayOfWeek
                                        .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                                        .take(2)
                                        .uppercase()

                                    Text(
                                        dayLabel,
                                        fontSize = 10.sp,
                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isSelected) Color(0xFF5B8DEF)
                                        else if (isToday) Color(0xFF2D3748)
                                        else Color(0xFF8893A7)
                                    )

                                    // Day number
                                    Text(
                                        "${day.date.dayOfMonth}",
                                        fontSize = 9.sp,
                                        color = if (isSelected) Color(0xFF5B8DEF)
                                        else Color(0xFFAEB8C8)
                                    )
                                }
                            }
                        }

                        // Week summary
                        Spacer(modifier = Modifier.height(12.dp))
                        val weekCompleted = dailyStats.sumOf { it.completedTasks }
                        val weekTotal = dailyStats.sumOf { it.totalTasks }
                        val weekPercent = if (weekTotal > 0) weekCompleted * 100 / weekTotal else 0

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                stringResource(R.string.week_completed, weekCompleted, weekTotal),
                                fontSize = 12.sp,
                                color = Color(0xFF8893A7)
                            )
                            Text(
                                "$weekPercent%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF5B8DEF)
                            )
                        }
                    }
                }

                // ── Selected day detail ──
                if (selectedDay != null) {
                    val day = selectedDay!!
                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            val dayName = day.date.dayOfWeek
                                .getDisplayName(TextStyle.FULL, Locale.getDefault())
                                .replaceFirstChar { it.uppercase() }
                            val dateStr = day.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        dayName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color(0xFF2D3748)
                                    )
                                    Text(
                                        dateStr,
                                        fontSize = 12.sp,
                                        color = Color(0xFF8893A7)
                                    )
                                }
                                val pct = if (day.totalTasks > 0)
                                    day.completedTasks * 100 / day.totalTasks else 0
                                Text(
                                    "$pct%",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        pct >= 100 -> Color(0xFF48BB78)
                                        pct >= 50 -> Color(0xFFF6AD55)
                                        else -> Color(0xFFF56565)
                                    }
                                )
                            }

                            if (day.tasks.isEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    stringResource(R.string.no_tasks_this_day),
                                    fontSize = 13.sp,
                                    color = Color(0xFFAEB8C8),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Spacer(modifier = Modifier.height(12.dp))

                                // Progress bar for the day
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    if (day.totalTasks > 0 && day.completedTasks > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(fraction = day.completedTasks.toFloat() / day.totalTasks)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Color(0xFF48BB78))
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Task list for this day
                                day.tasks.forEach { task ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (task.validated || task.done)
                                                Icons.Default.CheckCircle
                                            else
                                                Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (task.validated || task.done)
                                                Color(0xFF48BB78)
                                            else
                                                Color(0xFFCBD5E1),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            String.format("%02d:00", task.hourFrom),
                                            fontSize = 11.sp,
                                            color = Color(0xFF8893A7),
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.width(42.dp)
                                        )
                                        Text(
                                            task.name,
                                            fontSize = 13.sp,
                                            color = Color(0xFF2D3748),
                                            fontWeight = if (task.validated || task.done)
                                                FontWeight.Normal else FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ═══════════════════════════════════════════
            // SECTION 2: Global Stats (existing)
            // ═══════════════════════════════════════════
            if (stats == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.loading_stats),
                            color = Color(0xFF8893A7),
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                // Global summary card
                Text(
                    stringResource(R.string.global_stats_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF2D3748),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            stringResource(R.string.summary),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color(0xFF2D3748)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        val totalCompleted = stats.topCompleted.sumOf { it.count }
                        val totalSkipped = stats.topSkipped.sumOf { it.count }
                        val total = totalCompleted + totalSkipped
                        val completedPercent = if (total > 0) (totalCompleted * 100 / total) else 0

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatCard(
                                label = stringResource(R.string.stat_done),
                                count = totalCompleted,
                                color = Color(0xFF48BB78),
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                label = stringResource(R.string.stat_skipped),
                                count = totalSkipped,
                                color = Color(0xFFF56565),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            stringResource(R.string.overall_progress),
                            fontSize = 12.sp,
                            color = Color(0xFF8893A7),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Progress bar using fillMaxWidth(fraction) instead of weight()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFE2E8F0))
                        ) {
                            if (total > 0 && totalCompleted > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fraction = totalCompleted.toFloat() / total)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF48BB78))
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "$completedPercent% ${stringResource(R.string.completion_rate)}",
                            fontSize = 12.sp,
                            color = Color(0xFF5B8DEF),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Top completed activities
                if (stats.topCompleted.isNotEmpty()) {
                    Text(
                        stringResource(R.string.top_completed_activities),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF2D3748),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stats.topCompleted.forEach { activity ->
                            ActivityStatCard(activity, isCompleted = true)
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Top skipped activities
                if (stats.topSkipped.isNotEmpty()) {
                    Text(
                        stringResource(R.string.top_skipped_activities),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF2D3748),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stats.topSkipped.forEach { activity ->
                            ActivityStatCard(activity, isCompleted = false)
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Empty state
                if (stats.topCompleted.isEmpty() && stats.topSkipped.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(R.string.no_activity_data),
                            color = Color(0xFF8893A7),
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun StatCard(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                fontSize = 12.sp,
                color = color,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "$count",
                fontSize = 24.sp,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ActivityStatCard(activity: ActivityStat, isCompleted: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) Color(0xFFF0FDF4) else Color(0xFFFEF2F2)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    activity.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF2D3748)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .background(
                        if (isCompleted) Color(0xFF48BB78) else Color(0xFFF56565),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${activity.count}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
