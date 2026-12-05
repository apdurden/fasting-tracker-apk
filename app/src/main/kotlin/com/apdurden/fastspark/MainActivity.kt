package com.apdurden.fastspark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.apdurden.fastspark.notifications.FastingMilestoneWorker
import com.apdurden.fastspark.ui.FastSparkApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        FastingMilestoneWorker.ensureNotificationChannel(this)
        setContent {
            FastSparkApp()
        }
    }
}
