package com.example.mobile_celcat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
//import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material3.MaterialTheme

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.activity.viewModels
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.stackTrace
import kotlin.text.category

import com.example.mobile_celcat.ui.theme.*
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.component3
import kotlin.text.category

import java.time.format.DateTimeFormatter
import kotlin.collections.get
import kotlin.text.contains


class MainActivity : ComponentActivity() {

    private val viewModel: CelcatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.initAndLoad(this)

        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            val savedDarkTheme by viewModel.isDarkTheme.collectAsState()
            val isDarkTheme = savedDarkTheme ?: systemDark

            Mobile_CelcatTheme(darkTheme = isDarkTheme) {
                AppContent(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { viewModel.toggleTheme(systemDark) }
                )
            }
        }
    }
}

@Composable
fun AppContent(
    viewModel: CelcatViewModel,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val statusState by viewModel.statusState.collectAsState()
    val groups by viewModel.groups.collectAsState()
    val events by viewModel.events.collectAsState()
    val apiBaseUrl by viewModel.apiBaseUrl.collectAsState()
    val lastScheduleFetch by viewModel.lastScheduleFetch.collectAsState()

    var selectedGroup by remember { mutableStateOf<Group?>(null) }
    var expandedGroupDropdown by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                viewModel.checkAndTriggerUpcomingNotification(context)
            }
        }
    )

    LaunchedEffect(Unit) {
        viewModel.initAndLoad(context)

        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CampusBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,

            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.Start,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically,) {
                        Text(
                            text = "Mobile Celcat",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = CampusText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically,) {
                        // Group Dropdown Selector
                        Box {
                            OutlinedButton(
                                onClick = {
                                    expandedGroupDropdown =
                                        true; if (groups.isEmpty()) viewModel.retryOrRefreshAll(
                                    context
                                )
                                },
                                modifier = Modifier
                                    .height(36.dp)
                                    .width(125.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = selectedGroup?.name ?: "Pick group...",
                                    fontSize = 12.sp,
                                    color = CampusText,
                                )
                            }
                            DropdownMenu(
                                expanded = expandedGroupDropdown,
                                onDismissRequest = { expandedGroupDropdown = false },
                                modifier = Modifier.background(CampusSurface2)
                            ) {
                                groups.forEach { group ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                group.name,
                                                fontSize = 12.sp,
                                                color = CampusText
                                            )
                                        },
                                        onClick = {
                                            selectedGroup = group
                                            expandedGroupDropdown = false
                                            viewModel.fetchSchedule(group.id)
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))

                        Button(
                            onClick = {
                                if (selectedGroup == null) {
                                    viewModel.retryOrRefreshAll(context)
                                } else {
                                    selectedGroup?.let { group ->
                                        viewModel.fetchSchedule(group.id, forceRefresh = true)
                                    }
                                }
                            },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CampusText)
                        ) {
                            Text("Reload", fontSize = 12.sp, color = CampusSurface)
                        }

                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            val statusState by viewModel.statusState.collectAsState()
            val displayedEvents by viewModel.displayedEvents.collectAsState()
            val selectedDate by viewModel.selectedDate.collectAsState()

            Column(modifier = Modifier.fillMaxSize()) {

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (val state = statusState) {
                        is StatusState.Error -> {
                            DebugErrorCard(state.detail)
                        }

                        is StatusState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {

                                    CircularProgressIndicator(color = CampusText2)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Loading schedule...",
                                        fontSize = 13.sp,
                                        color = CampusText2
                                    )
                                }
                            }
                        }

                        is StatusState.Success -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(60.dp)
                                ) {
                                    DateNavigationBar(
                                        selectedDate = selectedDate,
                                        onPrevDay = { viewModel.changeDateOffset(-1) },
                                        onToday = { viewModel.selectToday() },
                                        onNextDay = { viewModel.changeDateOffset(1) }
                                    )
                                }
                                if (displayedEvents.isNotEmpty()) {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(
                                            items = displayedEvents,
                                            key = { event -> "${event.id}_${event.dayOfWeek}_${event.startMs}" }
                                        ) { event ->
                                            EventCard(event = event)
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No classes scheduled for this date.",
                                            color = CampusText2,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Select your group and tap Load",
                                    color = CampusText3
                                )
                            }
                        }
                    }
                }
            }
        }
        if(!isSettingsOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    var catIcon by remember { mutableStateOf(false) }
                    IconButton(onClick = { catIcon = !catIcon }) {
                        Text(
                            if (catIcon) " \uD80C\uDCE0" else " ",
                            fontSize = 20.sp,
                            color = CampusText
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = lastScheduleFetch?.format(
                            DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm")
                        )?.let {
                            "Last schedule fetch: $it"
                        } ?: "Schedule not fetched yet",
                        fontSize = 10.sp,
                        color = CampusText3
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Column(horizontalAlignment = Alignment.End) {
                    IconButton(onClick = { isSettingsOpen = true }) {
                        Text("⚙", fontSize = 20.sp, color = CampusText)
                    }
                }
            }
        }
        if(isSettingsOpen) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .zIndex(1f),
                color = CampusSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    val isDebugOverride by viewModel.isDebugTimeOverride.collectAsState()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Settings",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = CampusText
                        )

                        IconButton(onClick = { isSettingsOpen = false }) {
                            Text("✕", fontSize = 18.sp, color = CampusText)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CampusBorder, RoundedCornerShape(12.dp)),
                        color = CampusSurface2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "App Theme",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CampusText
                                )
                                Text(
                                    text = if (isDarkTheme) "Dark Mode Active" else "Light Mode Active",
                                    fontSize = 12.sp,
                                    color = CampusText2
                                )
                            }
                            IconButton(onClick = { onToggleTheme() }) {
                                Text(
                                    if (isDarkTheme) "✩" else "☼",
                                    modifier = Modifier.offset(y = (-3).dp),
                                    fontSize = 20.sp,
                                    color = CampusText
                                )
                            }

                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CampusBorder, RoundedCornerShape(12.dp)),
                        color = CampusSurface2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Debug Time Override ⏱",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CampusText
                                    )
                                    Text(
                                        text = if (isDebugOverride) "Manual Override Active" else "Automatic System Time",
                                        fontSize = 12.sp,
                                        color = if (isDebugOverride) CampusAmberText else CampusText2
                                    )
                                }

                                if (isDebugOverride) {
                                    TextButton(
                                        onClick = { viewModel.resetTimeToAutomatic() }
                                    ) {
                                        Text(
                                            "Reset to Auto",
                                            fontSize = 12.sp,
                                            color = CampusBlueText
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val currentCal = viewModel.selectedDate.value

                                        android.app.DatePickerDialog(
                                            context,
                                            { _, year, month, dayOfMonth ->
                                                android.app.TimePickerDialog(
                                                    context,
                                                    { _, hourOfDay, minute ->
                                                        viewModel.setManualDebugDateTime(
                                                            year,
                                                            month,
                                                            dayOfMonth,
                                                            hourOfDay,
                                                            minute
                                                        )
                                                    },
                                                    currentCal.get(Calendar.HOUR_OF_DAY),
                                                    currentCal.get(Calendar.MINUTE),
                                                    true
                                                ).show()
                                            },
                                            currentCal.get(Calendar.YEAR),
                                            currentCal.get(Calendar.MONTH),
                                            currentCal.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "Set Custom Date/Time",
                                        fontSize = 12.sp,
                                        color = CampusText
                                    )
                                }
                            }
                        }
                    }

                    val disabledCategories by viewModel.disabledCategories.collectAsState()

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CampusBorder, RoundedCornerShape(12.dp)),
                        color = CampusSurface2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Visible Categories",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CampusText
                            )
                            Text(
                                text = "Toggle subject categories on or off",
                                fontSize = 12.sp,
                                color = CampusText2
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            val categories = listOf(
                                "Lecture" to "Lectures",
                                "Laboratory" to "Laboratories",
                                "Tutorials" to "Tutorials",
                                "Project" to "Projects",
                                "Foreign language" to "Foreign Language",
                                "Other" to "Other / Uncategorized"
                            )

                            categories.forEach { (key, label) ->
                                val isVisible = !disabledCategories.contains(key)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        color = CampusText
                                    )
                                    Switch(
                                        checked = isVisible,
                                        onCheckedChange = { checked ->
                                            viewModel.toggleCategoryFilter(key, checked)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val isPermanentNotif by viewModel.isPermanentNotification.collectAsState()

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CampusBorder, RoundedCornerShape(12.dp)),
                        color = CampusSurface2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Permanent Notification",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CampusText
                                )
                                Text(
                                    text = if (isPermanentNotif) "Always show next class notification" else "Show only within 30 min of class start",
                                    fontSize = 12.sp,
                                    color = CampusText2
                                )
                            }

                            Switch(
                                checked = isPermanentNotif,
                                onCheckedChange = { isChecked ->
                                    viewModel.setPermanentNotificationSetting(isChecked, context)
                                }
                            )
                        }
                    }

                    val isBackgroundNotifEnabled by viewModel.isBackgroundNotificationEnabled.collectAsState()

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CampusBorder, RoundedCornerShape(12.dp)),
                        color = CampusSurface2,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Background Notifications",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CampusText
                                )
                                Text(
                                    text = if (isBackgroundNotifEnabled) "Active outside the app" else "Disabled when app is closed",
                                    fontSize = 12.sp,
                                    color = CampusText2
                                )
                            }

                            Switch(
                                checked = isBackgroundNotifEnabled,
                                onCheckedChange = { isChecked ->
                                    viewModel.setBackgroundNotificationEnabled(isChecked, context)
                                }
                            )
                        }

                    }
                }
            }
        }
    }
}

@Composable
fun EventCard(event: CalendarEvent) {
    val context = LocalContext.current
    val (categoryBgColor, categoryLineColor, categoryTextColor) =
        when (event.category.trim()) {
            "Lecture" ->
                Triple(CampusGreenBg, CampusGreen, CampusGreenText)

            "Project" ->
                Triple(CampusAmberBg, CampusAmber, CampusAmberText)

            "Tutorials" ->
                Triple(CampusRedBg, CampusRed, CampusRedText)

            "Laboratory", "Laboratories" ->
                Triple(CampusBlueBg, CampusBlue, CampusBlueText)

            "Foreign language" ->
                Triple(CampusFuchiaBg, CampusFuchia, CampusFuchiaText)

            else ->
                Triple(CampusSurface, CampusSurface, CampusText)
        }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CampusBorder, RoundedCornerShape(10.dp)),
        colors = CardDefaults.cardColors(
            containerColor = CampusSurface2
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Colored category stripe
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(categoryLineColor)
            )


            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {

                // Time + Category row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${event.startTime} - ${event.endTime}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = CampusText3
                    )

                    if (event.category.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .background(
                                    categoryBgColor,
                                    RoundedCornerShape(100.dp)
                                )
                                .border(
                                    0.5.dp,
                                    CampusBorder,
                                    RoundedCornerShape(100.dp)
                                )
                                .padding(
                                    horizontal = 8.dp,
                                    vertical = 2.dp
                                )
                        ) {
                            Text(
                                text = event.category,
                                fontSize = 10.sp,
                                color = categoryTextColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Event title
                Text(
                    text = event.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CampusText
                )

                // Professor
                if (event.professor.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = event.professor,
                        fontSize = 12.sp,
                        color = CampusText3
                    )
                }

                // Location
                if (event.location.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    CampusSurface2,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .weight(1f, fill = false)
                        ) {
                            Text(
                                text = "○ ${event.location}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = CampusText
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = {
                                CampusBuildings.openGoogleMaps(
                                    context = context,
                                    location = event.location
                                )
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = "Open location in Google Maps",
                                tint = CampusText3,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun DebugErrorCard(detail: ErrorDetail) {
    var showError by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "⚠️ ${detail.title}",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Check your internet connection and try again.",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error
            )
            Button(onClick = { showError = !showError },
                modifier = Modifier.height(36.dp),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CampusSurface2)
            ) {
                Text(
                    text = "Show error details",
                    fontSize = 12.sp,
                    color = CampusText
                )
            }

            if (showError) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Target URL: ${detail.targetUrl}",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Error Message:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(detail.rawMessage, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Full Exception Stack Trace:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()

                        .padding(8.dp)
                ) {
                    Text(
                        text = detail.stackTrace,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
@Composable
fun DateNavigationBar(
    selectedDate: Calendar,
    onPrevDay: () -> Unit,
    onToday: () -> Unit,
    onNextDay: () -> Unit
) {
    val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
    val formattedDate = dateFormat.format(selectedDate.time)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevDay) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Previous Day", tint = CampusText)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formattedDate,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CampusText
            )
            TextButton(
                onClick = onToday,
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("Jump to Today", fontSize = 11.sp, color = CampusAmber)
            }
        }

        IconButton(onClick = onNextDay) {
            Icon(Icons.Default.ArrowForward, contentDescription = "Next Day", tint = CampusText)
        }
    }
}

private fun String?.isNull_or_Blank(): Boolean = this == null || this.trim().isEmpty()

