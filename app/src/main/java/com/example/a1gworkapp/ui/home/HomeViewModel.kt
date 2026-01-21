package com.example.a1gworkapp.ui.home

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.a1gworkapp.common.Resource
import com.example.a1gworkapp.data.DataRepository
import com.example.a1gworkapp.data.UserPreferencesRepository
import com.example.a1gworkapp.network.ScheduleDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.concurrent.atomics.AtomicLongArray

data class ScheduleUiState(
    val thisWeekSchedule: List<DaySchedule> = emptyList(),
    val nextWeekSchedule: List<DaySchedule> = emptyList()
)

data class DaySchedule(
    val dayName: String,
    val date: String,
    val workers: List<String>,
    val workTimes: List<String>,
    val isToday: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: DataRepository,
    private val userPrefs: UserPreferencesRepository
) : ViewModel() {

    private val _isRefreshing = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _currentUserParams = MutableStateFlow<UserParams?>(null)

    @RequiresApi(Build.VERSION_CODES.O)
    val uiState: StateFlow<HomeUiState> = _currentUserParams
        .flatMapLatest { params ->
            if (params == null) {
                flowOf(HomeUiState())
            } else {
                combine(
                    repository.getSalaryStream(params.employeeName),
                    repository.getScheduleStream(),
                    _isRefreshing,
                    _errorMessage,
                    userPrefs.isBalanceHiddenFlow
                ) { salaries, rawSchedule, refreshing, error, isHidden ->
                    val currentSalary = salaries.lastOrNull()
                    val scheduleUiState = processSchedule(rawSchedule)
                    val config = getAlarmConfig(params.employeeName, params.salarySheetId)

                    HomeUiState(
                        currentSalary = currentSalary,
                        thisWeekSchedule = scheduleUiState.thisWeekSchedule,
                        nextWeekSchedule = scheduleUiState.nextWeekSchedule,
                        isRefreshing = refreshing,
                        errorMessage = error,
                        employeeName = params.employeeName,
                        isBalanceHidden = isHidden,
                        salarySheetId = params.salarySheetId,
                        scheduleSheetId = params.scheduleSheetId,
                        alarmConfig = config
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeUiState()
        )
    private fun getAlarmConfig(name: String, shopId: String): AlarmConfig?{
        return when {
            name.equals("ХИЛЬ", ignoreCase = true) -> AlarmConfig(
                phoneNumber = "+79165692278",
                armCommand = "11",
                disarmCommand = "12"
            )
            name.equals("ДРЕВЕТНЯК", ignoreCase = true) -> AlarmConfig(
                phoneNumber = "+79150602841",
                armCommand = "6045 11 1",
                disarmCommand = "6045 12 1"
            )
            name.equals("ОЛЕШКО", ignoreCase = true) -> AlarmConfig(
                phoneNumber = "+79150602841",
                armCommand = "6045 11 1",
                disarmCommand = "6045 12 1"
            )
            else -> null
        }
    }

    fun toggleBalanceVisibility(){
        viewModelScope.launch {
            val current = uiState.value.isBalanceHidden
            userPrefs.setBalanceHidden(!current)
        }
    }

    fun start(salarySheetId: String, scheduleSheetId: String, employeeName: String) {
        val newParams = UserParams(salarySheetId, scheduleSheetId, employeeName)
        if (_currentUserParams.value == newParams) return
        _currentUserParams.value = newParams
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _currentUserParams.value?.let { params ->
                _isRefreshing.value = true
                _errorMessage.value = null

                val result = repository.refreshData(
                    params.salarySheetId,
                    params.scheduleSheetId,
                    params.employeeName
                )

                if (result is Resource.Error) {
                    _errorMessage.value = result.message
                }

                _isRefreshing.value = false
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun processSchedule(rawScheduleList: List<ScheduleDto>): ScheduleUiState {
        val groupedByWeek = rawScheduleList.groupBy { it.week.trim().uppercase(Locale.ROOT) }
        val thisWeek = groupedByWeek["ТЕКУЩАЯ НЕДЕЛЯ"] ?: emptyList()
        val nextWeek = groupedByWeek["НЕКСТ НЕДЕЛЯ"] ?: emptyList()

        return ScheduleUiState(
            thisWeekSchedule = groupScheduleByDay(thisWeek),
            nextWeekSchedule = groupScheduleByDay(nextWeek)
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun groupScheduleByDay(scheduleList: List<ScheduleDto>): List<DaySchedule> {
        if (scheduleList.isEmpty()) return emptyList()

        val today = LocalDate.now()
        val apiDateFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

        val groupedByDate = scheduleList.groupBy { it.date }
        return groupedByDate.map { (_, entries) ->
            val firstEntry = entries.first()
            var isToday = false
            try {
                val entryDate = ZonedDateTime.parse(firstEntry.date, apiDateFormatter)
                    .withZoneSameInstant(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                isToday = entryDate.isEqual(today)
            } catch (e: Exception) {
                Log.e("DateParse", "Error parsing date: ${firstEntry.date}")
            }

            DaySchedule(
                dayName = firstEntry.day,
                date = firstEntry.date,
                workers = entries.map { it.employee },
                workTimes = entries.map { it.workTime },
                isToday = isToday
            )
        }.sortedBy { it.date }
    }

    private data class UserParams(val salarySheetId: String, val scheduleSheetId: String, val employeeName: String)
}