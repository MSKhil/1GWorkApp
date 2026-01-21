package com.example.a1gworkapp.widget

import androidx.datastore.preferences.core.stringPreferencesKey

object WidgetKeys {
    //val TODAY_WORK_TIME = stringPreferencesKey("today_work_time")
    val EMPLOYEE_NAME = stringPreferencesKey("employee_name")
    val TODAY_DATA = stringPreferencesKey("today_data")
    val CURRENT_WEEK = stringPreferencesKey("current_week")
    val NEXT_WEEK = stringPreferencesKey("next_week")
    val ALARM_CONFIG = stringPreferencesKey("alarm_config_json")
}