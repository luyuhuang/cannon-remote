package com.cannonremote.app.data

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import android.annotation.SuppressLint
import com.cannonremote.app.R

/** 应用界面语言（默认跟随系统；各语言一份资源，其余语言回退到默认英文） */
enum class AppLanguage {
    SYSTEM, CHINESE, TRADITIONAL_CHINESE, ENGLISH;

    /** 覆盖界面语言用的 BCP-47 标签；SYSTEM 表示不覆盖、跟随系统 */
    val languageTag: String?
        get() = when (this) {
            SYSTEM -> null
            CHINESE -> "zh"
            TRADITIONAL_CHINESE -> "zh-Hant"
            ENGLISH -> "en"
        }

    /** 设置页显示名。语言名用各自原文（中文/繁體中文/English），“跟随系统”随界面语言翻译 */
    val labelRes: Int
        get() = when (this) {
            SYSTEM -> R.string.language_system
            CHINESE -> R.string.language_chinese
            TRADITIONAL_CHINESE -> R.string.language_traditional_chinese
            ENGLISH -> R.string.language_english
        }

    companion object {
        private const val KEY = "app_language"

        fun read(context: Context): AppLanguage =
            context.getSharedPreferences("canon_remote_prefs", Context.MODE_PRIVATE)
                .getString(KEY, null)
                ?.let { name -> runCatching { valueOf(name) }.getOrNull() }
                ?: SYSTEM

        fun save(context: Context, language: AppLanguage) {
            context.getSharedPreferences("canon_remote_prefs", Context.MODE_PRIVATE)
                .edit().putString(KEY, language.name).apply()
        }

        /** 用应用内语言设置包装 context，使其字符串资源按所选语言解析 */
        fun wrap(base: Context): Context = wrapFor(base, read(base))

        /** 已知设置时按指定语言包装（Activity 重建时避免重复读盘） */
        // 本项目发布 APK、语言资源随包全量安装，不适用 App Bundle 语言分包
        @SuppressLint("AppBundleLocaleChanges")
        fun wrapFor(base: Context, language: AppLanguage): Context {
            val tag = language.languageTag ?: return base
            val config = Configuration(base.resources.configuration)
            config.setLocales(LocaleList.forLanguageTags(tag))
            return base.createConfigurationContext(config)
        }
    }
}
