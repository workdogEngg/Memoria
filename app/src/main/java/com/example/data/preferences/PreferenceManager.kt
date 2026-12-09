package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences

class PreferenceManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("flashcard_app_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_BG_URL = "selected_bg_url"
        private const val KEY_BG_THUMB = "selected_bg_thumb"
        private const val KEY_BG_AUTHOR = "selected_bg_author"
        private const val KEY_BG_DIM = "selected_bg_dim"
        private const val KEY_BG_BLUR = "selected_bg_blur"
        private const val KEY_WIDGET_LAST_ROTATION = "widget_last_rotation"
        private const val KEY_WIDGET_CARD_IDS = "widget_card_ids"
        private const val KEY_WIDGET_INDEX = "widget_current_index"
        private const val KEY_WIDGET_SHOW_BACK = "widget_show_back"
        private const val KEY_WIDGET_CARD_LIMIT = "widget_card_limit"

        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ID = "user_unique_id"
        private const val KEY_USER_AVATAR_EMOJI = "user_avatar_emoji"
        private const val KEY_LOCK_TYPE = "security_lock_type" // "NONE", "PIN", "BIOMETRIC"
        private const val KEY_SECURITY_PIN_ENABLED = "security_pin_enabled"
        private const val KEY_SECURITY_PIN = "security_pin"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_LAST_BACKUP_TIME = "last_backup_time"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_WALLPAPER_SEED_ARGB = "wallpaper_seed_argb"

        const val THEME_SYSTEM = "SYSTEM"
        const val THEME_LIGHT = "LIGHT"
        const val THEME_DARK = "DARK"

        private const val KEY_DOCK_STYLE = "floating_dock_style"
        private const val KEY_DOCK_TRANSPARENCY = "floating_dock_transparency"

        const val DOCK_STYLE_FROSTED = "FROSTED"
        const val DOCK_STYLE_SOLID = "SOLID"

        const val LOCK_NONE = "NONE"
        const val LOCK_PIN = "PIN"
        const val LOCK_BIOMETRIC = "BIOMETRIC"

        const val ROTATION_INTERVAL_MS = 12 * 60 * 60 * 1000L // 12 Hours

        const val DEFAULT_BG_URL =
            "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=1600&auto=format&fit=crop&q=80"
        const val DEFAULT_BG_THUMB =
            "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=400&auto=format&fit=crop&q=80"
    }

    var backgroundImageUrl: String
        get() = prefs.getString(KEY_BG_URL, DEFAULT_BG_URL) ?: DEFAULT_BG_URL
        set(value) = prefs.edit().putString(KEY_BG_URL, value).apply()

    var backgroundThumbnailUrl: String
        get() = prefs.getString(KEY_BG_THUMB, DEFAULT_BG_THUMB) ?: DEFAULT_BG_THUMB
        set(value) = prefs.edit().putString(KEY_BG_THUMB, value).apply()

    var backgroundAuthor: String
        get() = prefs.getString(KEY_BG_AUTHOR, "Benjamin Davies") ?: "Benjamin Davies"
        set(value) = prefs.edit().putString(KEY_BG_AUTHOR, value).apply()

    var backgroundDimLevel: Float
        get() = prefs.getFloat(KEY_BG_DIM, 0.45f)
        set(value) = prefs.edit().putFloat(KEY_BG_DIM, value).apply()

    var backgroundBlur: Float
        get() = prefs.getFloat(KEY_BG_BLUR, 0f)
        set(value) = prefs.edit().putFloat(KEY_BG_BLUR, value).apply()

    var widgetLastRotationTime: Long
        get() = prefs.getLong(KEY_WIDGET_LAST_ROTATION, 0L)
        set(value) = prefs.edit().putLong(KEY_WIDGET_LAST_ROTATION, value).apply()

    var widgetCurrentIndex: Int
        get() = prefs.getInt(KEY_WIDGET_INDEX, 0)
        set(value) = prefs.edit().putInt(KEY_WIDGET_INDEX, value).apply()

    var widgetShowBack: Boolean
        get() = prefs.getBoolean(KEY_WIDGET_SHOW_BACK, false)
        set(value) = prefs.edit().putBoolean(KEY_WIDGET_SHOW_BACK, value).apply()

    var widgetCardLimit: Int
        get() = prefs.getInt(KEY_WIDGET_CARD_LIMIT, 7).coerceIn(3, 15)
        set(value) = prefs.edit().putInt(KEY_WIDGET_CARD_LIMIT, value.coerceIn(3, 15)).apply()

    var userName: String
        get() = prefs.getString(KEY_USER_NAME, "Flash User") ?: "Flash User"
        set(value) = prefs.edit().putString(KEY_USER_NAME, value.trim()).apply()

    var userId: String
        get() {
            var id = prefs.getString(KEY_USER_ID, "") ?: ""
            if (id.isBlank()) {
                id = "FLASH-" + java.util.UUID.randomUUID().toString().substring(0, 8).uppercase()
                prefs.edit().putString(KEY_USER_ID, id).apply()
            }
            return id
        }
        set(value) = prefs.edit().putString(KEY_USER_ID, value.trim()).apply()

    var userAvatarEmoji: String
        get() = prefs.getString(KEY_USER_AVATAR_EMOJI, "🧠") ?: "🧠"
        set(value) = prefs.edit().putString(KEY_USER_AVATAR_EMOJI, value).apply()

    var lockType: String
        get() {
            val saved = prefs.getString(KEY_LOCK_TYPE, null)
            if (saved != null) return saved
            return if (isSecurityPinEnabled && securityPin.isNotBlank()) LOCK_PIN else LOCK_NONE
        }
        set(value) = prefs.edit().putString(KEY_LOCK_TYPE, value).apply()

    var isBiometricEnabled: Boolean
        get() = lockType == LOCK_BIOMETRIC
        set(value) {
            if (value) {
                lockType = LOCK_BIOMETRIC
                isSecurityPinEnabled = false
            } else if (lockType == LOCK_BIOMETRIC) {
                lockType = LOCK_NONE
            }
        }

    var isSecurityPinEnabled: Boolean
        get() = prefs.getBoolean(KEY_SECURITY_PIN_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_SECURITY_PIN_ENABLED, value).apply()

    var securityPin: String
        get() = prefs.getString(KEY_SECURITY_PIN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SECURITY_PIN, value).apply()

    var lastBackupTimestamp: Long
        get() = prefs.getLong(KEY_LAST_BACKUP_TIME, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_BACKUP_TIME, value).apply()

    var themeMode: String
        get() = prefs.getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value).apply()

    var wallpaperSeedArgb: Int
        get() = prefs.getInt(KEY_WALLPAPER_SEED_ARGB, 0)
        set(value) = prefs.edit().putInt(KEY_WALLPAPER_SEED_ARGB, value).apply()

    var dockStyle: String
        get() = prefs.getString(KEY_DOCK_STYLE, DOCK_STYLE_FROSTED) ?: DOCK_STYLE_FROSTED
        set(value) = prefs.edit().putString(KEY_DOCK_STYLE, value).apply()

    var dockTransparency: Float
        get() = prefs.getFloat(KEY_DOCK_TRANSPARENCY, 0.68f).coerceIn(0.15f, 0.90f)
        set(value) = prefs.edit().putFloat(KEY_DOCK_TRANSPARENCY, value.coerceIn(0.15f, 0.90f)).apply()

    fun getWidgetCardIds(): List<Long> {
        val raw = prefs.getString(KEY_WIDGET_CARD_IDS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }
    }

    fun setWidgetCardIds(ids: List<Long>) {
        val raw = ids.joinToString(",")
        prefs.edit().putString(KEY_WIDGET_CARD_IDS, raw).apply()
    }

    fun isRotationNeeded(): Boolean {
        val last = widgetLastRotationTime
        val now = System.currentTimeMillis()
        return (now - last) >= ROTATION_INTERVAL_MS || getWidgetCardIds().isEmpty()
    }

    fun getRemainingMillisToNextRotation(): Long {
        val nextTime = widgetLastRotationTime + ROTATION_INTERVAL_MS
        val remaining = nextTime - System.currentTimeMillis()
        return if (remaining > 0) remaining else 0L
    }
}
