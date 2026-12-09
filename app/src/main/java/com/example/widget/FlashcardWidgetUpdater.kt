package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.View
import android.widget.RemoteViews
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.MainActivity
import com.example.R
import com.example.data.local.FlashCardDatabase
import com.example.data.model.FlashCard
import com.example.data.preferences.PreferenceManager
import com.example.data.repository.FlashCardRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

object FlashcardWidgetUpdater {

    private val scope = CoroutineScope(Dispatchers.IO)

    fun updateAllWidgets(context: Context) {
        scope.launch {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, FlashcardAppWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds.isNotEmpty()) {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            }
        }
    }

    suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) = withContext(Dispatchers.IO) {
        val database = FlashCardDatabase.getDatabase(context)
        val prefManager = PreferenceManager(context)
        val repository = FlashCardRepository(database.flashCardDao(), prefManager)

        // Get 7 active cards (will rotate if 12h passed)
        val activeCards = repository.get7ActiveCards()
        val bgUrl = prefManager.backgroundImageUrl

        // Preload background bitmap
        val bgBitmap = loadBitmap(context, bgUrl, targetWidth = 600, targetHeight = 400)

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.flashcard_widget_layout)

            // 1. Set Background Bitmap
            if (bgBitmap != null) {
                views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)
            } else {
                views.setImageViewResource(R.id.widget_bg_image, R.drawable.ic_launcher_background)
            }

            if (activeCards.isEmpty()) {
                // Empty state
                views.setTextViewText(R.id.widget_batch_badge, "12H DECK • NO CARDS")
                views.setTextViewText(R.id.widget_card_side_badge, "EMPTY DECK")
                views.setTextViewText(R.id.widget_card_title, "No Flashcards Found")
                views.setTextViewText(
                    R.id.widget_card_content,
                    "Open the app to create flashcards and study notes!"
                )
                views.setViewVisibility(R.id.widget_card_image, View.GONE)
                views.setTextViewText(R.id.widget_card_indicator, "0 / 0")
            } else {
                val totalCards = activeCards.size // up to 7
                val currentIndex = prefManager.widgetCurrentIndex.coerceIn(0, totalCards - 1)
                val currentCard = activeCards[currentIndex]
                val showBack = prefManager.widgetShowBack

                // Batch Badge
                views.setTextViewText(
                    R.id.widget_batch_badge,
                    "12H DECK • CARD ${currentIndex + 1} OF $totalCards • ${currentCard.category.uppercase()}"
                )

                // Indicator
                views.setTextViewText(
                    R.id.widget_card_indicator,
                    "Card ${currentIndex + 1} / $totalCards"
                )

                if (!showBack) {
                    // FRONT OF CARD
                    views.setTextViewText(R.id.widget_card_side_badge, "● QUESTION / FRONT (TAP TO FLIP)")
                    views.setTextViewText(R.id.widget_card_title, currentCard.title)
                    views.setTextViewText(
                        R.id.widget_card_content,
                        "💡 Tap flip icon or card body to reveal Markdown answer and study notes..."
                    )
                } else {
                    // BACK OF CARD (Markdown Answer / Notes)
                    views.setTextViewText(R.id.widget_card_side_badge, "★ ANSWER & NOTES (TAP TO FLIP)")
                    views.setTextViewText(R.id.widget_card_title, currentCard.title)
                    views.setTextViewText(
                        R.id.widget_card_content,
                        cleanMarkdownForWidget(currentCard.contentMarkdown)
                    )
                }

                // Card Image
                if (!currentCard.imageUrl.isNullOrBlank()) {
                    val cardBitmap = loadBitmap(context, currentCard.imageUrl, 400, 200)
                    if (cardBitmap != null) {
                        views.setImageViewBitmap(R.id.widget_card_image, cardBitmap)
                        views.setViewVisibility(R.id.widget_card_image, View.VISIBLE)
                    } else {
                        views.setViewVisibility(R.id.widget_card_image, View.GONE)
                    }
                } else {
                    views.setViewVisibility(R.id.widget_card_image, View.GONE)
                }

                // Set pending intents for buttons
                setupWidgetIntents(context, views, appWidgetId, currentIndex, totalCards)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    private fun setupWidgetIntents(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        currentIndex: Int,
        totalCount: Int
    ) {
        // Previous Card Intent
        val prevIntent = Intent(context, FlashcardAppWidgetProvider::class.java).apply {
            action = FlashcardAppWidgetProvider.ACTION_PREV_CARD
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val prevPending = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 1,
            prevIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_prev, prevPending)

        // Next Card Intent
        val nextIntent = Intent(context, FlashcardAppWidgetProvider::class.java).apply {
            action = FlashcardAppWidgetProvider.ACTION_NEXT_CARD
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val nextPending = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 2,
            nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_next, nextPending)

        // Flip Card Intent
        val flipIntent = Intent(context, FlashcardAppWidgetProvider::class.java).apply {
            action = FlashcardAppWidgetProvider.ACTION_FLIP_CARD
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val flipPending = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 3,
            flipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_flip, flipPending)
        views.setOnClickPendingIntent(R.id.widget_card_click_area, flipPending)

        // Refresh 12H Deck Intent
        val refreshIntent = Intent(context, FlashcardAppWidgetProvider::class.java).apply {
            action = FlashcardAppWidgetProvider.ACTION_REFRESH_DECK
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 4,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)

        // Open App Intent
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            appWidgetId * 10 + 5,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_open_app, openPending)
    }

    private suspend fun loadBitmap(
        context: Context,
        urlOrPath: String,
        targetWidth: Int,
        targetHeight: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            if (urlOrPath.startsWith("/")) {
                // Local file
                val file = File(urlOrPath)
                if (file.exists()) {
                    return@withContext BitmapFactory.decodeFile(file.absolutePath)
                }
            }
            // Network image using Coil
            val loader = SingletonImageLoader.get(context)
            val request = ImageRequest.Builder(context)
                .data(urlOrPath)
                .size(targetWidth, targetHeight)
                .allowHardware(false) // Software bitmap required for RemoteViews
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                return@withContext result.image.toBitmap()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        null
    }

    private fun cleanMarkdownForWidget(markdown: String): String {
        return markdown
            .replace(Regex("```[a-zA-Z]*\\n"), "")
            .replace("```", "")
            .replace(Regex("^#+\\s+", RegexOption.MULTILINE), "• ")
            .replace(Regex("^>\\s+", RegexOption.MULTILINE), "“")
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
            .replace(Regex("\\*(.*?)\\*"), "$1")
            .replace(Regex("`(.*?)`"), "[$1]")
            .replace(Regex("\\[(.*?)\\]\\((.*?)\\)"), "$1")
            .replace("- [x] ", "✓ ")
            .replace("- [ ] ", "◻ ")
            .trim()
    }
}
