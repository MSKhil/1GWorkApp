package com.example.a1gworkapp.workers

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import java.util.Locale
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.a1gworkapp.data.DataRepository
import com.example.a1gworkapp.data.UserPreferencesRepository
import com.example.a1gworkapp.ui.home.AlarmConfig
import com.example.a1gworkapp.widget.ScheduleWidget
import com.example.a1gworkapp.widget.WidgetDayModel
import com.example.a1gworkapp.widget.WidgetKeys
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.json.Json
import java.lang.Exception
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields

@HiltWorker
class WidgetUpdateWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val dataRepository: DataRepository,
    private val userPrefs: UserPreferencesRepository
) : CoroutineWorker(context, workerParams) {

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun doWork(): Result {
        Log.d("WidgetWorker", "Worker стартовал")

        return try {
            val credentials = userPrefs.fetchInitialCredentials()
            if (credentials == null) {
                Log.e("WidgetWorker", "Юзер не залогинен")
                updateWidgetState(
                    name = "",
                    todayJson = null,
                    currentWeekJson = "[]",
                    nextWeekJson = "[]",
                    alarmConfigJson = null
                )
                return Result.success()
            }

            Log.d("WidgetWorker", "Юзер: ${credentials.employeeName}")

            val scheduleList = dataRepository.getScheduleStream().firstOrNull() ?: emptyList()
            Log.d("WidgetWorker", "Загружено смен из БД: ${scheduleList.size}")

            if (scheduleList.isEmpty()) {
                updateWidgetState(
                    name = credentials.employeeName,
                    todayJson = null,
                    currentWeekJson = "[]",
                    nextWeekJson = "[]",
                    alarmConfigJson = null
                )
                return Result.success()
            }

            val today = LocalDate.now()
            val apiDateFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

            fun parseDate(dateStr: String): LocalDate? {
                return try {
                    ZonedDateTime.parse(dateStr, apiDateFormatter)
                        .withZoneSameInstant(java.time.ZoneId.systemDefault())
                        .toLocalDate()
                } catch (e: Exception) {
                    null
                }
            }

            val mySchedule = scheduleList.filter {
                it.employee.equals(credentials.employeeName, ignoreCase = true)
            }

            val todayEntry = mySchedule.find {
                parseDate(it.date)?.isEqual(today) == true
            }

            val todayModel = WidgetDayModel(
                dayName = todayEntry?.day ?: "",
                date = todayEntry?.date ?: "",
                workTime = todayEntry?.workTime ?: "Выходной",
                isToday = true
            )

            val weekFields = WeekFields.ISO
            val currentWeekNumber = today.get(weekFields.weekOfWeekBasedYear())

            val currentWeekModels = mySchedule.filter {
                val date = parseDate(it.date)
                date != null && date.get(weekFields.weekOfWeekBasedYear()) == currentWeekNumber
            }.map {
                val date = parseDate(it.date)
                WidgetDayModel(
                    dayName = toShortDay(it.day),
                    date = it.date,
                    workTime = it.workTime,
                    isToday = date?.isEqual(today) ==true
                )
            }

            val nextWeekModels = mySchedule.filter {
                val date = parseDate(it.date)
                date != null && date.get(weekFields.weekOfWeekBasedYear()) == currentWeekNumber + 1
            }.map {
                val date = parseDate(it.date)
                WidgetDayModel(
                    dayName = toShortDay(it.day),
                    date = it.date,
                    workTime = it.workTime,
                    isToday = date?.isEqual(today) ==true
                )
            }

            Log.d("WidgetWorker", "Юзер: ${credentials.employeeName}")
            val alarmConfig = getAlarmConfig(credentials.employeeName)

            Log.d("WidgetWorker", "AlarmConfig для ${credentials.employeeName}: $alarmConfig")

            updateWidgetState(
                name = credentials.employeeName,
                todayJson = Json.encodeToString(todayModel),
                currentWeekJson = Json.encodeToString(currentWeekModels),
                nextWeekJson = Json.encodeToString(nextWeekModels),
                alarmConfigJson = if (alarmConfig != null) Json.encodeToString(alarmConfig) else null

            )

            Log.d("WidgetWorker", "Виджет обновлен успешно")
            Result.success()

        } catch (e: Exception) {
            Log.e("WidgetWorker", "КРИТИЧЕСКАЯ ОШИБКА", e)
            Result.failure()
        }
    }

    private suspend fun updateWidgetState(
        name: String,
        todayJson: String?,
        currentWeekJson: String,
        nextWeekJson: String,
        alarmConfigJson: String?
    ) {
        val manager = GlanceAppWidgetManager(context)
        val widget = ScheduleWidget()
        val glanceIds = manager.getGlanceIds(ScheduleWidget::class.java)

        glanceIds.forEach { glanceId ->
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[WidgetKeys.EMPLOYEE_NAME] = name
                    if (todayJson != null) this[WidgetKeys.TODAY_DATA] = todayJson
                    this[WidgetKeys.CURRENT_WEEK] = currentWeekJson
                    this[WidgetKeys.NEXT_WEEK] = nextWeekJson

                    if (alarmConfigJson != null) {
                        this[WidgetKeys.ALARM_CONFIG] = alarmConfigJson
                    } else {
                        this.remove(WidgetKeys.ALARM_CONFIG)
                    }
                }
            }
            widget.update(context, glanceId)
        }
    }

    private fun toShortDay(fullDayName: String): String {
        return when (fullDayName.trim().lowercase()) {
            "понедельник" -> "Пн"
            "вторник" -> "Вт"
            "среда" -> "Ср"
            "четверг" -> "Чт"
            "пятница" -> "Пт"
            "суббота" -> "Сб"
            "воскресенье" -> "Вс"
            else -> fullDayName.take(2).uppercase()
        }
    }

    private fun getAlarmConfig(name: String): AlarmConfig?{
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
}