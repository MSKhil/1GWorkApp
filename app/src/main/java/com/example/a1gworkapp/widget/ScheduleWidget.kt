package com.example.a1gworkapp.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.serialization.json.Json
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.color.ColorProvider
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.example.a1gworkapp.MainActivity
import com.example.a1gworkapp.R
import com.example.a1gworkapp.ui.home.AlarmConfig
import com.example.a1gworkapp.ui.theme.DarkPrimary
import com.example.a1gworkapp.ui.theme.LightPrimary


class ScheduleWidget : GlanceAppWidget() {
    companion object {
        private val SMALL_SQUARE = DpSize(100.dp, 100.dp)
        private val HORIZONTAL_RECT = DpSize(250.dp, 100.dp)
        private val BIG_SQUARE = DpSize(250.dp, 250.dp)
    }

    override val sizeMode = SizeMode.Responsive(
        setOf(SMALL_SQUARE, HORIZONTAL_RECT, BIG_SQUARE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                val prefs = currentState<Preferences>()
                val name = prefs[WidgetKeys.EMPLOYEE_NAME] ?: ""

                val todayJson = prefs[WidgetKeys.TODAY_DATA]
                val currentWeekJson = prefs[WidgetKeys.CURRENT_WEEK] ?: "[]"
                val nextWeekJson = prefs[WidgetKeys.NEXT_WEEK] ?: "[]"

                val alarmConfigJson = prefs[WidgetKeys.ALARM_CONFIG]
                val alarmConfig = try {
                    if (alarmConfigJson != null) Json.decodeFromString<AlarmConfig>(alarmConfigJson) else null
                } catch (e: Exception) {
                    null
                }

                android.util.Log.d("WidgetUI", "Alarm Config is: $alarmConfig")

                val todayData = try {
                    if (todayJson != null) Json.decodeFromString<WidgetDayModel>(todayJson) else null
                } catch (e: Exception) {
                    null
                }

                val currentWeekData = try {
                    Json.decodeFromString<List<WidgetDayModel>>(currentWeekJson)
                } catch (e: Exception) {
                    emptyList()
                }

                val nextWeekData = try {
                    Json.decodeFromString<List<WidgetDayModel>>(nextWeekJson)
                } catch (e: Exception) {
                    emptyList()
                }

                val size = LocalSize.current

                android.util.Log.d(
                    "WidgetUI",
                    "Size: ${size.width} x ${size.height}. Target: ${BIG_SQUARE.width} x ${BIG_SQUARE.height}"
                )

                when {
                    size.width >= BIG_SQUARE.width && size.height >= BIG_SQUARE.height -> {
                        LargeLayout(name, currentWeekData, nextWeekData, alarmConfig)
                    }

                    size.width >= HORIZONTAL_RECT.width -> {
                        MediumLayout(name, currentWeekData, alarmConfig)
                    }

                    else -> {
                        SmallLayout(name, todayData)
                    }
                }
            }
        }
    }

    val transparentBackground = ColorProvider(
        day = Color.White.copy(alpha = 0.9f),
        night = Color(0xFF1E1B25).copy(alpha = 0.8f)
    )

    @Composable
    fun SmallLayout(name: String, data: WidgetDayModel?) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(transparentBackground)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = name,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(30.dp))
                if (data != null) {
                    Text(
                        text = data?.dayName ?: name,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 22.sp,
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = data.workTime,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                } else {
                    Text("Загрузка...", style = TextStyle(color = GlanceTheme.colors.onSurface))
                }
            }
        }
    }

    @Composable
    fun MediumLayout(name: String, weekData: List<WidgetDayModel>, alarmConfig: AlarmConfig?) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(transparentBackground)
                .clickable(actionStartActivity<MainActivity>())
                .padding(15.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = name,
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        color = GlanceTheme.colors.primary
                    )
                )

                Spacer(modifier = GlanceModifier.defaultWeight())

                if (alarmConfig != null) {

                    Image(
                        provider = ImageProvider(R.drawable.ic_lock_open),
                        contentDescription = "Unlock",
                        colorFilter = ColorFilter.tint(ColorProvider(Color(0xFF2E7D32),Color(0xFF2E7D32))),
                        modifier = GlanceModifier
                            .size(30.dp)
                            .clickable(
                                actionRunCallback<SmsActionCallback>(
                                    actionParametersOf(
                                        ActionParameters.Key<String>("phone") to alarmConfig.phoneNumber,
                                        ActionParameters.Key<String>("message") to alarmConfig.disarmCommand,
                                    )
                                )
                            )
                    )

                    Spacer(modifier = GlanceModifier.width(16.dp))

                    Image(
                        provider = ImageProvider(R.drawable.ic_lock),
                        contentDescription = "Lock",
                        colorFilter = ColorFilter.tint(ColorProvider(Color(0xFFC62828), Color(0xFFC62828))),
                        modifier = GlanceModifier
                            .size(30.dp)
                            .clickable(
                                actionRunCallback<SmsActionCallback>(
                                    actionParametersOf(
                                        ActionParameters.Key<String>("phone") to alarmConfig.phoneNumber,
                                        ActionParameters.Key<String>("message") to alarmConfig.armCommand
                                    )
                                )
                            )
                    )
                }
            }


            Spacer(modifier = GlanceModifier.height(30.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Текущая неделя",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(10.dp))
                // Список дней в ряд
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    weekData.forEach { day ->
                        DayColumn(day, modifier = GlanceModifier.defaultWeight())
                    }
                }
            }
        }
    }

    @Composable
    fun LargeLayout(
        name: String,
        currentWeek: List<WidgetDayModel>,
        nextWeek: List<WidgetDayModel>,
        alarmConfig: AlarmConfig?
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(transparentBackground)
                .clickable(actionStartActivity<MainActivity>())
                .padding(15.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = name,
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        color = GlanceTheme.colors.primary
                    )
                )

                Spacer(modifier = GlanceModifier.defaultWeight())

                if (alarmConfig != null) {

                    Image(
                        provider = ImageProvider(R.drawable.ic_lock_open),
                        contentDescription = "Unlock",
                        colorFilter = ColorFilter.tint(ColorProvider(Color(0xFF2E7D32),Color(
                            0xFF2E7D32
                        )
                        )),
                        modifier = GlanceModifier
                            .size(30.dp)
                            .clickable(
                                actionRunCallback<SmsActionCallback>(
                                    actionParametersOf(
                                        ActionParameters.Key<String>("phone") to alarmConfig.phoneNumber,
                                        ActionParameters.Key<String>("message") to alarmConfig.disarmCommand,
                                    )
                                )
                            )
                    )

                    Spacer(modifier = GlanceModifier.width(16.dp))

                    Image(
                        provider = ImageProvider(R.drawable.ic_lock),
                        contentDescription = "Lock",
                        colorFilter = ColorFilter.tint(ColorProvider(Color(0xFFC62828), Color(0xFFC62828))),
                        modifier = GlanceModifier
                            .size(30.dp)
                            .clickable(
                                actionRunCallback<SmsActionCallback>(
                                    actionParametersOf(
                                        ActionParameters.Key<String>("phone") to alarmConfig.phoneNumber,
                                        ActionParameters.Key<String>("message") to alarmConfig.armCommand
                                    )
                                )
                            )
                    )
                }
            }
            Spacer(modifier = GlanceModifier.height(30.dp))
            Column(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Текущая неделя
                Text(
                    text = "Текущая неделя",
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        color = GlanceTheme.colors.primary
                    )
                )
                Spacer(modifier = GlanceModifier.height(10.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    currentWeek.forEach { DayColumn(it, GlanceModifier.defaultWeight()) }
                }

                Spacer(modifier = GlanceModifier.height(30.dp))

                // Следующая неделя
                Text(
                    text = "Следующая неделя",
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                        color = GlanceTheme.colors.primary
                    )
                )
                Spacer(modifier = GlanceModifier.height(10.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    nextWeek.forEach { DayColumn(it, GlanceModifier.defaultWeight()) }
                }
            }
        }
    }
}

@Composable
fun DayColumn(day: WidgetDayModel, modifier: GlanceModifier) {
    val textColor = if (day.isToday)
        ColorProvider(day = LightPrimary, night = DarkPrimary)
    else
        GlanceTheme.colors.onSurface

    val fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium

    val bgModifier = if (day.isToday) {
        GlanceModifier
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(8.dp)
            .padding(4.dp)
    } else {
        GlanceModifier.padding(4.dp)
    }

    Column(
        modifier = modifier.then(bgModifier),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = day.dayName,
            style = TextStyle(
                color = textColor,
                fontSize = 20.sp,
                fontWeight = fontWeight
            )
        )
        Text(
            text = day.workTime,
            style = TextStyle(
                color = textColor,
                fontSize = 18.sp,
                fontWeight = fontWeight
            )
        )
    }
}

