package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.example.data.local.FlashCardDatabase
import com.example.data.preferences.PreferenceManager
import com.example.data.repository.FlashCardRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FlashcardAppWidgetProvider : AppWidgetProvider() {

    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        const val ACTION_PREV_CARD = "com.example.widget.ACTION_PREV_CARD"
        const val ACTION_NEXT_CARD = "com.example.widget.ACTION_NEXT_CARD"
        const val ACTION_FLIP_CARD = "com.example.widget.ACTION_FLIP_CARD"
        const val ACTION_REFRESH_DECK = "com.example.widget.ACTION_REFRESH_DECK"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        scope.launch {
            FlashcardWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val prefManager = PreferenceManager(context)
        val appWidgetManager = AppWidgetManager.getInstance(context)

        when (intent.action) {
            ACTION_PREV_CARD -> {
                scope.launch {
                    val activeIds = prefManager.getWidgetCardIds()
                    val total = if (activeIds.isNotEmpty()) activeIds.size else 1
                    var current = prefManager.widgetCurrentIndex
                    // Move to previous (slidable within 0..total-1, bounded)
                    current = (current - 1).coerceAtLeast(0)
                    prefManager.widgetCurrentIndex = current
                    prefManager.widgetShowBack = false // reset to front when sliding
                    FlashcardWidgetUpdater.updateAllWidgets(context)
                }
            }

            ACTION_NEXT_CARD -> {
                scope.launch {
                    val activeIds = prefManager.getWidgetCardIds()
                    val total = if (activeIds.isNotEmpty()) activeIds.size else 1
                    var current = prefManager.widgetCurrentIndex
                    // Move to next (slidable within 0..total-1, bounded)
                    current = (current + 1).coerceAtMost(total - 1)
                    prefManager.widgetCurrentIndex = current
                    prefManager.widgetShowBack = false // reset to front when sliding
                    FlashcardWidgetUpdater.updateAllWidgets(context)
                }
            }

            ACTION_FLIP_CARD -> {
                scope.launch {
                    prefManager.widgetShowBack = !prefManager.widgetShowBack
                    FlashcardWidgetUpdater.updateAllWidgets(context)
                }
            }

            ACTION_REFRESH_DECK -> {
                scope.launch {
                    val database = FlashCardDatabase.getDatabase(context)
                    val repository = FlashCardRepository(database.flashCardDao(), prefManager)
                    // Force pick 7 new random cards
                    repository.get7ActiveCards(forceReshuffle = true)
                    prefManager.widgetCurrentIndex = 0
                    prefManager.widgetShowBack = false
                    FlashcardWidgetUpdater.updateAllWidgets(context)
                }
            }
        }
    }
}
