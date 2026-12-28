package com.aistudio.knockoutalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.aistudio.knockoutalarm.data.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val result = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = AlarmRepository(appContext)
                val scheduler = AlarmScheduler(appContext)
                repository.getEnabledAlarms().forEach { scheduler.scheduleAlarm(it) }
            } catch (e: Exception) {
                Log.e("BootReceiver", "Unable to restore scheduled alarms", e)
            } finally {
                result.finish()
            }
        }
    }
}
