package com.example.mobile_celcat

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.PrintWriter
import java.io.StringWriter
import java.time.DayOfWeek
import java.util.Calendar
import java.io.File
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.compareTo
import kotlin.div
import kotlin.onFailure
import kotlin.rem
import kotlin.text.category
import java.time.LocalDateTime
import kotlin.collections.get
import kotlin.compareTo
import kotlin.div
import kotlin.rem
import kotlin.text.category


sealed class StatusState {
    object Idle : StatusState()
    object Loading : StatusState()
    object Success : StatusState()
    data class Error(val detail: ErrorDetail) : StatusState()
}

class CelcatViewModel : ViewModel() {

    private val repository = CelcatRepository()
    private var sessionCookies: String? = null
    private var currentGroupId: String? = null

    var apiBaseUrl = MutableStateFlow("https://lodz.celcat.cloud/cal")

    private val _statusState = MutableStateFlow<StatusState>(StatusState.Idle)
    val statusState: StateFlow<StatusState> = _statusState.asStateFlow()

    private val _groups = MutableStateFlow<List<Group>>(emptyList())
    val groups: StateFlow<List<Group>> = _groups.asStateFlow()

    private val _events = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()

    var rawDebugText = MutableStateFlow<String>("")

    private var allMasterEvents = listOf<CalendarEvent>()
    private var semesterStart: Calendar? = null
    private val _displayedEvents = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val displayedEvents: StateFlow<List<CalendarEvent>> = _displayedEvents.asStateFlow()

    private val _lastScheduleFetch = MutableStateFlow<LocalDateTime?>(null)
    val lastScheduleFetch: StateFlow<LocalDateTime?> =
        _lastScheduleFetch.asStateFlow()

    private val _isDarkTheme = MutableStateFlow<Boolean?>(null)
    val isDarkTheme: StateFlow<Boolean?> = _isDarkTheme.asStateFlow()

    val isBackgroundNotificationEnabled = MutableStateFlow(true)

    var isPermanentNotification = MutableStateFlow(false)

    private var appContext: Context? = null

    var selectedDate = MutableStateFlow<Calendar>(Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    })

    fun initAndLoad(context: Context) {
        appContext = context.applicationContext

        initNotificationManager(appContext!!)

        val prefs = context.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)

        val bgEnabled = prefs.getBoolean("is_background_notif_enabled", true)
        isBackgroundNotificationEnabled.value = bgEnabled

        if (bgEnabled) {
            scheduleBackgroundNotificationWorker(context)
        }
        val perEnabled = prefs.getBoolean("is_permanent_notif", false)
        isPermanentNotification.value = perEnabled

        if (prefs.contains("is_dark_theme")) {
            _isDarkTheme.value = prefs.getBoolean("is_dark_theme", false)
        }

        prefs.getStringSet("disabled_categories", null)?.let { savedCategories ->
            disabledCategories.value = savedCategories.toSet()
        }

        prefs.getString("last_schedule_fetch", null)?.let { savedTimestamp ->
            _lastScheduleFetch.value = runCatching { LocalDateTime.parse(savedTimestamp) }.getOrNull()
        }

        if (!sessionCookies.isNullOrBlank() && _groups.value.isNotEmpty()) {
            if (_statusState.value !is StatusState.Success) {
                _statusState.value = StatusState.Success
            }
            return
        }

        val lastGroupId = prefs.getString("cached_group_id", null)
        if (!lastGroupId.isNullOrBlank()) {
            val cachedJson = loadScheduleFromDisk(lastGroupId)
            if (!cachedJson.isNullOrBlank()) {
                parseAndApplyRawJson(cachedJson, lastGroupId)
            }
        } else {
            viewModelScope.launch {
                if (_statusState.value !is StatusState.Success) {
                    _statusState.value = StatusState.Loading
                }

                CelcatSessionManager(context).obtainSessionCookies { cookies ->
                    sessionCookies = cookies
                    fetchGroups()
                }
            }
        }
    }

    fun fetchGroups() {
        val cookies = sessionCookies?: ""
        viewModelScope.launch {
            if (_groups.value.isNotEmpty()) {
                _statusState.value = StatusState.Success
                return@launch
            }
            _statusState.value = StatusState.Loading
            repository.fetchGroups(query = "", cookies = cookies)
                .onSuccess { groupList ->
                    _groups.value = groupList
                    _statusState.value = StatusState.Success
                }
                .onFailure { exception ->
                    _statusState.value = StatusState.Error(
                        ErrorDetail(
                            title = "Failed to Fetch Groups",
                            targetUrl = "${apiBaseUrl.value}/resources",
                            rawMessage = exception.message ?: "Unknown Connection Error \n Check your internet connection",
                            stackTrace = getStackTraceString(exception)
                        )
                    )
                }
        }
    }

    fun retryOrRefreshAll(context: Context) {
        val prefs = context.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
        val cachedGroupId = prefs.getString("cached_group_id", null)

        _statusState.value = StatusState.Loading

        viewModelScope.launch {
            CelcatSessionManager(context).obtainSessionCookies { cookies ->
                sessionCookies = cookies

                viewModelScope.launch {
                    try {
                        repository.fetchGroups(
                            cookies = cookies,
                            query = ""
                        )
                            .onSuccess { groupList ->
                                _groups.value = groupList
                                _statusState.value = StatusState.Success
                                /*

                                if (!cachedGroupId.isNullOrBlank()) {
                                    fetchSchedule(cachedGroupId, forceRefresh = true)
                                } else {
                                    _statusState.value = StatusState.Success
                                }*/
                            }
                            .onFailure { exception ->
                                _statusState.value = StatusState.Error(
                                    ErrorDetail(
                                        title = "Failed to Fetch Groups",
                                        targetUrl = "${apiBaseUrl.value}/resources",
                                        rawMessage = exception.message ?: "Unknown Connection Error \n Check your internet connection",
                                        stackTrace = getStackTraceString(exception)
                                    )
                                )
                            }

                    } catch (e: Exception) {
                        _statusState.value = StatusState.Error(
                            ErrorDetail(
                                title = "Connection Failed",
                                targetUrl = "https://lodz.celcat.cloud",
                                rawMessage = e.message ?: "Could not connect to server.",
                                stackTrace = getStackTraceString(e)
                            )
                        )
                    }
                }
            }
        }
    }

    private fun saveScheduleToDisk(groupId: String, rawJson: String) {
        val ctx = appContext ?: return
        try {
            val file = File(ctx.filesDir, "cached_schedule.json")
            file.writeText(rawJson)

            val prefs = ctx.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("cached_group_id", groupId).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadScheduleFromDisk(groupId: String): String? {
        val ctx = appContext ?: return null
        return try {
            val prefs = ctx.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
            val savedGroupId = prefs.getString("cached_group_id", null)

            if (savedGroupId == groupId) {
                val file = File(ctx.filesDir, "cached_schedule.json")
                if (file.exists()) file.readText() else null
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    private fun parseAndApplyRawJson(rawJson: String, groupId: String) {
        rawDebugText.value = rawJson
        val (parsedEvents, monday) = repository.parseCelcatResponse(rawJson, groupId)

        allMasterEvents = parsedEvents
        semesterStart = monday
        _events.value = parsedEvents

        refreshDateEvents()
        _statusState.value = StatusState.Success
    }

    fun fetchSchedule(groupId: String, forceRefresh: Boolean = false) {
        if (!forceRefresh && groupId == currentGroupId && allMasterEvents.isNotEmpty()) {
            refreshDateEvents()
            _statusState.value = StatusState.Success
            return
        }

        currentGroupId = groupId

        if (!forceRefresh) {
            val cachedJson = loadScheduleFromDisk(groupId)
            if (!cachedJson.isNullOrBlank()) {
                parseAndApplyRawJson(cachedJson, groupId)
                return
            }
        }

        val cookies = sessionCookies ?: ""

        viewModelScope.launch {
            _statusState.value = StatusState.Loading

            repository.fetchRawSchedule(groupId = groupId, cookies = cookies)
                .onSuccess { rawJson ->
                    saveScheduleToDisk(groupId, rawJson)
                    _lastScheduleFetch.value = LocalDateTime.now()
                    appContext?.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
                        ?.edit()
                        ?.putString("last_schedule_fetch", LocalDateTime.now().toString())
                        ?.apply()
                    parseAndApplyRawJson(rawJson, groupId)
                }
                .onFailure { err ->
                    _statusState.value = StatusState.Error(
                        ErrorDetail(
                            title = "Failed to Fetch Schedule",
                            targetUrl = "https://lodz.celcat.cloud/cal/events?$groupId=1001",
                            rawMessage = err.message ?: "Unknown Connection Error \n Check your internet connection",
                            stackTrace = getStackTraceString(err)
                        )
                    )
                }
        }
    }

    fun changeDateOffset(offsetDays: Int) {
        val newCal = (selectedDate.value.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, offsetDays)
        }
        selectedDate.value = newCal
        refreshDateEvents()
    }

    fun selectToday() {
        val targetCalendar = overrideCalendar ?: Calendar.getInstance()

        selectedDate.value = (targetCalendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        refreshDateEvents()
    }

    var isDebugTimeOverride = MutableStateFlow(false)

    private var overrideCalendar: Calendar? = null

    fun setManualDebugDateTime(year: Int, month: Int, day: Int, hour: Int, minute: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        overrideCalendar = cal
        isDebugTimeOverride.value = true

        selectedDate.value = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        refreshDateEvents()
    }

    fun resetTimeToAutomatic() {
        overrideCalendar = null
        isDebugTimeOverride.value = false
        selectToday()
    }

    private fun refreshDateEvents() {
        val dateCopy = (selectedDate.value.clone() as Calendar)
        val freshEvents = repository.getEventsForDate(
            allEvents = allMasterEvents,
            targetDate = dateCopy,
            semesterStart = semesterStart
        )
        val disabled = disabledCategories.value

        val filteredEvents = freshEvents.filter { event ->
            val cat = event.category.trim()
            val normalizedCategory = when {
                cat.equals("Lecture", ignoreCase = true) -> "Lecture"
                cat.equals("Laboratory", ignoreCase = true) || cat.equals("Laboratories", ignoreCase = true) -> "Laboratory"
                cat.equals("Tutorials", ignoreCase = true) -> "Tutorials"
                cat.equals("Project", ignoreCase = true) -> "Project"
                cat.equals("Foreign language", ignoreCase = true) -> "Foreign language"
                else -> "Other"
            }
            !disabled.contains(normalizedCategory)
        }

        _displayedEvents.value = filteredEvents
            .distinctBy { "${it.id}_${it.startMs}_${it.dayOfWeek}" }
            .sortedBy { it.startMs }

        appContext?.let { checkAndTriggerUpcomingNotification(it) }
    }

    val disabledCategories = MutableStateFlow<Set<String>>(emptySet())

    fun toggleCategoryFilter(categoryKey: String, isVisible: Boolean) {
        val current = disabledCategories.value.toMutableSet()
        if (isVisible) {
            current.remove(categoryKey)
        } else {
            current.add(categoryKey)
        }
        disabledCategories.value = current

        appContext?.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
            ?.edit()
            ?.putStringSet("disabled_categories", current)
            ?.apply()

        refreshDateEvents()
    }

    fun toggleTheme(systemDefault: Boolean) {
        val newValue = !(_isDarkTheme.value ?: systemDefault)
        _isDarkTheme.value = newValue
        appContext?.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
            ?.edit()
            ?.putBoolean("is_dark_theme", newValue)
            ?.apply()
    }

    private fun getStackTraceString(throwable: Throwable): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }


    //NOTIFICATION FUNCTIONS


    private var notificationHelper: MobileCelcatNotificationManager? = null

    fun initNotificationManager(context: Context) {
        if (notificationHelper == null) {
            notificationHelper = MobileCelcatNotificationManager(context.applicationContext)
        }
    }
    fun setPermanentNotificationSetting(enabled: Boolean, context: Context) {
        isPermanentNotification.value = enabled

        val prefs = context.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_permanent_notif", enabled).apply()

        checkAndTriggerUpcomingNotification(context)
    }

    fun checkAndTriggerUpcomingNotification(context: Context) {
        val now = overrideCalendar ?: Calendar.getInstance()
        if(isDebugTimeOverride.value || selectedDate.value.get(Calendar.DAY_OF_WEEK) == now.get(Calendar.DAY_OF_WEEK)){

            initNotificationManager(context)

            val currentMsFromMidnight = (
                    now.get(Calendar.HOUR_OF_DAY) * 3600_000 +
                            now.get(Calendar.MINUTE) * 60_000 +
                            now.get(Calendar.SECOND) * 1_000
                    ).toLong()

            val todayEvents = _displayedEvents.value.sortedBy { it.startMs }
            val upcomingEvent = todayEvents.firstOrNull { it.startMs > currentMsFromMidnight }

            if (upcomingEvent != null) {
                val diffMs = upcomingEvent.startMs - currentMsFromMidnight
                val diffMinutes = diffMs / (1000 * 60)

                val offsetText = when {
                    diffMinutes >= 60 -> "${diffMinutes / 60}h ${diffMinutes % 60}m"
                    else -> "${diffMinutes}m"
                }

                val isPermanent = isPermanentNotification.value

                if (isPermanent || diffMinutes <= 30) {
                    notificationHelper?.showUpcomingClassNotification(
                        subject = upcomingEvent.title.ifBlank { "Class" },
                        room = upcomingEvent.location,
                        offsetText = offsetText,
                        isPermanent = isPermanent
                    )
                    return
                }
            }
        }

        notificationHelper?.dismissNotification()
    }

    fun scheduleBackgroundNotificationWorker(context: Context) {
        val workRequest = PeriodicWorkRequestBuilder<ClassNotificationWorker>(
            15, TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            "MobileCelcatClassCheck",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    fun setBackgroundNotificationEnabled(enabled: Boolean, context: Context) {
        isBackgroundNotificationEnabled.value = enabled

        val prefs = context.getSharedPreferences("portablecat_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_background_notif_enabled", enabled).apply()

        val workManager = WorkManager.getInstance(context.applicationContext)
        if (enabled) {
            scheduleBackgroundNotificationWorker(context)
        } else {
            workManager.cancelUniqueWork("MobileCelcatClassCheck")
            MobileCelcatNotificationManager(context).dismissNotification()
        }
    }
}



