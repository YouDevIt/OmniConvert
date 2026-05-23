package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.db.AppDatabase
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class ConverterWidgetProvider : AppWidgetProvider() {

    @OptIn(DelicateCoroutinesApi::class)
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Run update query in a global coroutine scope to read from SQLite Room DB safely without blocking
        GlobalScope.launch {
            val db = AppDatabase.getDatabase(context)
            val dao = db.converterDao()

            // Fetch favorite preferences
            val favPref = dao.getSetting("pinned_favorites")?.value ?: "EUR-USD,GBP-USD"
            val favorites = favPref.split(",").filter { it.contains("-") }.map {
                val parts = it.split("-")
                parts[0] to parts[1]
            }

            // Retrieve live offline cached rates
            val offlineRates = dao.getAllOfflineRates().associate { it.currency to it.rateToUsd }
            val fallbackRates = mapOf("USD" to 1.0, "EUR" to 0.92, "GBP" to 0.79, "JPY" to 155.0)

            val text1: String
            val text2: String

            if (favorites.isNotEmpty()) {
                val first = favorites[0]
                val fromVal = 1.0
                val rFrom = offlineRates[first.first] ?: fallbackRates[first.first] ?: 1.0
                val rTo = offlineRates[first.second] ?: fallbackRates[first.second] ?: 1.0
                val outVal = (fromVal / rFrom) * rTo
                text1 = "1 ${first.first} = ${String.format("%.4f", outVal)} ${first.second}"

                if (favorites.size > 1) {
                    val second = favorites[1]
                    val rFrom2 = offlineRates[second.first] ?: fallbackRates[second.first] ?: 1.0
                    val rTo2 = offlineRates[second.second] ?: fallbackRates[second.second] ?: 1.0
                    val outVal2 = (fromVal / rFrom2) * rTo2
                    text2 = "1 ${second.first} = ${String.format("%.4f", outVal2)} ${second.second}"
                } else {
                    text2 = "Appunta altre conversioni in-app!"
                }
            } else {
                text1 = "1 EUR = ${String.format("%.4f", (1.0 / 0.92) * 1.0)} USD"
                text2 = "1 GBP = ${String.format("%.4f", (1.0 / 0.79) * 1.0)} USD"
            }

            // Apply updates to all widget instances
            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_layout)
                
                // Set text fields in RemoteViews
                views.setTextViewText(R.id.widget_rate_row1, text1)
                views.setTextViewText(R.id.widget_rate_row2, text2)

                // PendingIntent to launch app upon tapping widget body
                val intent = Intent(context, MainActivity::class.java)
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_content_container, pendingIntent)

                // Update widget
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
