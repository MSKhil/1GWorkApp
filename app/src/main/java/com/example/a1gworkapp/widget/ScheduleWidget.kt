package com.example.a1gworkapp.widget

import android.content.Context
import android.text.Layout
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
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
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.unit.ColorProvider
import com.example.a1gworkapp.MainActivity
import com.example.a1gworkapp.R
import com.example.a1gworkapp.ui.theme.DarkBackground
import com.example.a1gworkapp.ui.theme.LightBackground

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

                when {
                    size.width >= BIG_SQUARE.width && size.height >= BIG_SQUARE.height -> {
                        LargeLayout(name, currentWeekData, nextWeekData)
                    }

                    size.width >= HORIZONTAL_RECT.width -> {
                        MediumLayout(name, currentWeekData)
                    }

                    else -> {
                        SmallLayout(name, todayData)
                    }
                }
            }
        }
    }

    @Composable
    fun SmallLayout(name: String, data: WidgetDayModel?) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = name,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                if (data != null) {
                    Text(
                        text = data?.dayName ?: name,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 20.sp,
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = data.workTime,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 20.sp,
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
    fun MediumLayout(name: String, weekData: List<WidgetDayModel>) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .clickable(actionStartActivity<MainActivity>())
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = name,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 25.sp,
                    color = GlanceTheme.colors.primary
                )
            )
            Spacer(modifier = GlanceModifier.height(20.dp))
            Text(
                text = "Текущая неделя",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(20.dp))
            // Список дней в ряд
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                weekData.forEach { day ->
                    DayColumn(day, modifier = GlanceModifier.defaultWeight())
                }
            }
        }
    }

    @Composable
    fun LargeLayout(
        name: String,
        currentWeek: List<WidgetDayModel>,
        nextWeek: List<WidgetDayModel>
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .clickable(actionStartActivity<MainActivity>())
                .padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Текущая неделя
            Text(
                text = name,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 25.sp,
                    color = GlanceTheme.colors.primary
                )
            )
            Spacer(modifier = GlanceModifier.height(20.dp))
            Text(
                text = "Текущая неделя",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = GlanceTheme.colors.onSurface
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
                    fontSize = 20.sp,
                    color = GlanceTheme.colors.onSurface
                )
            )
            Spacer(modifier = GlanceModifier.height(10.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                nextWeek.forEach { DayColumn(it, GlanceModifier.defaultWeight()) }
            }
        }
    }
}

@Composable
fun DayColumn(day: WidgetDayModel, modifier: GlanceModifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = day.dayName,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 20.sp
            )
        )
        Text(
            text = day.workTime,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

