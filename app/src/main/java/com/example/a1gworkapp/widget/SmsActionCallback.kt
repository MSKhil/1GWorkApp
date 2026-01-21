package com.example.a1gworkapp.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.example.a1gworkapp.common.SmsSender

class SmsActionCallback: ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val phone = parameters[ActionParameters.Key<String>("phone")] ?: return
        val message = parameters[ActionParameters.Key<String>("message")] ?: return
        SmsSender.sendSms(context, phone, message)
    }
}