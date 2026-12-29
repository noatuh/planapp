package com.example.planapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.example.planapp.ui.theme.PlanappTheme
import java.util.Calendar

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(Calendar.getInstance())
    private val dateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            today = Calendar.getInstance()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = getSharedPreferences("weekly_plan", MODE_PRIVATE)
        var plan by mutableStateOf(WeekPlan.fromPreferences(preferences.all))
        setContent {
            PlanappTheme {
                LiftSchedule(plan, today) { updated ->
                    preferences.edit {
                        updated.toPreferences().forEach { (key, value) -> putString(key, value) }
                    }
                    plan = updated
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        today = Calendar.getInstance()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, dateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStop() {
        unregisterReceiver(dateReceiver)
        super.onStop()
    }
}
