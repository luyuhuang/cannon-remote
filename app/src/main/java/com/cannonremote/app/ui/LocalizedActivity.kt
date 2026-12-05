package com.cannonremote.app.ui

import android.content.Context
import androidx.activity.ComponentActivity
import com.cannonremote.app.data.AppLanguage

/**
 * 按应用内语言设置显示文字的 Activity 基类：
 * attachBaseContext 时按设置包装资源语言；从设置页返回时若语言已变则自动重建。
 * 设置页切换语言后立即 recreate 自己，其他页面靠 onResume 的检测跟进。
 */
abstract class LocalizedActivity : ComponentActivity() {

    private var attachedLanguage: AppLanguage? = null

    override fun attachBaseContext(newBase: Context) {
        val language = AppLanguage.read(newBase)
        attachedLanguage = language
        super.attachBaseContext(AppLanguage.wrapFor(newBase, language))
    }

    override fun onResume() {
        super.onResume()
        if (attachedLanguage != AppLanguage.read(this)) recreate()
    }
}
