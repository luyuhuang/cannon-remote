package com.cannonremote.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cannonremote.app.data.AppLanguage
import com.cannonremote.app.data.AppPrefs
import com.cannonremote.app.data.ThemeMode
import com.cannonremote.app.data.VolumeKeyAction
import com.cannonremote.app.mediakey.VolumeKeyAccessibilityService
import com.cannonremote.app.ui.LocalizedActivity
import com.cannonremote.app.ui.theme.CanonRemoteTheme
import com.cannonremote.app.ui.theme.applyWindowTheme
import com.cannonremote.app.ui.theme.extended

private const val PROJECT_HOME_URL = "https://github.com/luyuhuang/cannon-remote"

class SettingsActivity : LocalizedActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as CanonRemoteApp
        // 窗口背景、系统栏图标明暗按应用主题设置（默认跟随系统，可在设置中切换）
        applyWindowTheme(app.prefs.themeMode)
        setContent {
            val themeMode by app.prefs.themeModeFlow.collectAsStateWithLifecycle()
            CanonRemoteTheme(themeMode) {
                SettingsScreen(
                    app = app,
                    onBack = { finish() },
                    onChangeLanguage = { recreate() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    app: CanonRemoteApp,
    onBack: () -> Unit,
    onChangeLanguage: () -> Unit,
) {
    var holdMsText by remember { mutableStateOf(app.prefs.shutterHoldMs.toString()) }
    var savedTick by remember { mutableIntStateOf(0) }

    val holdMs = holdMsText.toIntOrNull()
    val valid = holdMs != null && holdMs >= AppPrefs.MIN_SHUTTER_HOLD_MS && holdMs <= AppPrefs.MAX_SHUTTER_HOLD_MS

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                // 底部多留一些，避免滚到头时末尾内容被屏幕圆角裁掉
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // —— 外观 ——
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.section_appearance), style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary)

                val themeMode by app.prefs.themeModeFlow.collectAsStateWithLifecycle()
                DropdownSettingRow(
                    label = stringResource(R.string.theme_label),
                    selected = themeMode,
                    options = ThemeMode.entries.toList(),
                    optionLabelRes = { it.labelRes },
                    onSelect = {
                        app.prefs.themeMode = it
                        savedTick++
                    },
                )
            }

            // —— 语言 ——
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.section_language), style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary)

                DropdownSettingRow(
                    label = stringResource(R.string.section_language),
                    selected = AppLanguage.read(app),
                    options = AppLanguage.entries.toList(),
                    optionLabelRes = { it.labelRes },
                    onSelect = { language ->
                        AppLanguage.save(app, language)
                        // 语言切换依赖重建界面重新解析资源，保存后立即重建
                        onChangeLanguage()
                    },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.section_shooting), style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary)

                OutlinedTextField(
                    value = holdMsText,
                    onValueChange = { text ->
                        val filtered = text.filter { it.isDigit() }.take(5)
                        holdMsText = filtered
                        val value = filtered.toIntOrNull()
                        if (value != null && value >= AppPrefs.MIN_SHUTTER_HOLD_MS) {
                            app.prefs.shutterHoldMs = value
                            savedTick++
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.shutter_hold_label)) },
                    supportingText = {
                        Text(
                            if (valid || holdMsText.isBlank()) {
                                stringResource(R.string.shutter_hold_hint, AppPrefs.DEFAULT_SHUTTER_HOLD_MS)
                            } else {
                                stringResource(
                                    R.string.shutter_hold_error,
                                    AppPrefs.MIN_SHUTTER_HOLD_MS,
                                    AppPrefs.MAX_SHUTTER_HOLD_MS,
                                )
                            },
                            color = if (valid || holdMsText.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !valid && holdMsText.isNotBlank(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100, 150, 200, 300).forEach { preset ->
                        AssistChip(
                            onClick = {
                                holdMsText = preset.toString()
                                app.prefs.shutterHoldMs = preset
                                savedTick++
                            },
                            label = { Text("${preset}ms") },
                        )
                    }
                }
            }

            Text(
                stringResource(R.string.shutter_hold_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // —— 音量键映射 ——
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.section_volume_keys), style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary)

                DropdownSettingRow(
                    label = stringResource(R.string.volume_up_key),
                    selected = app.prefs.volumeUpAction,
                    options = VolumeKeyAction.entries.toList(),
                    optionLabelRes = { it.labelRes },
                    onSelect = {
                        app.prefs.volumeUpAction = it
                        savedTick++
                    },
                )
                DropdownSettingRow(
                    label = stringResource(R.string.volume_down_key),
                    selected = app.prefs.volumeDownAction,
                    options = VolumeKeyAction.entries.toList(),
                    optionLabelRes = { it.labelRes },
                    onSelect = {
                        app.prefs.volumeDownAction = it
                        savedTick++
                    },
                )

                // —— 熄屏音量键开关 ——
                var screenOffKeys by remember { mutableStateOf(app.prefs.screenOffVolumeKeys) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.screen_off_keys), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.screen_off_keys_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = screenOffKeys,
                        onCheckedChange = { checked ->
                            screenOffKeys = checked
                            app.prefs.screenOffVolumeKeys = checked
                            savedTick++
                        },
                    )
                }

                // —— 无障碍按键服务状态（音量键拦截的必经之路） ——
                val context = LocalContext.current
                val a11yEnabled = remember { mutableStateOf(false) }
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            a11yEnabled.value =
                                VolumeKeyAccessibilityService.isEnabled(context)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (a11yEnabled.value) stringResource(R.string.a11y_on)
                            else stringResource(R.string.a11y_off),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (a11yEnabled.value) MaterialTheme.extended.success
                            else MaterialTheme.colorScheme.error,
                        )
                        if (!a11yEnabled.value) {
                            Text(
                                stringResource(R.string.a11y_needed),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!a11yEnabled.value) {
                        OutlinedButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        }) {
                            Text(stringResource(R.string.a11y_go_enable))
                        }
                    }
                }
            }

            val showSaved = remember { mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(savedTick) {
                if (savedTick > 0) {
                    showSaved.value = true
                    kotlinx.coroutines.delay(1500)
                    showSaved.value = false
                }
            }
            if (showSaved.value) {
                Text(
                    stringResource(R.string.saved),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.extended.success,
                )
            }

            // —— 关于 ——
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.section_about), style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary)

                Text(stringResource(R.string.project_homepage), style = MaterialTheme.typography.bodyLarge)

                val linkColor = MaterialTheme.colorScheme.secondary
                val linkStyle = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                Text(
                    buildAnnotatedString {
                        withLink(
                            LinkAnnotation.Url(
                                PROJECT_HOME_URL,
                                // LinkAnnotation 的默认样式是固定蓝色，这里改成跟随主题
                                TextLinkStyles(
                                    style = linkStyle,
                                    pressedStyle = linkStyle.copy(color = linkColor.copy(alpha = 0.7f)),
                                ),
                            ),
                        ) { append(PROJECT_HOME_URL) }
                    },
                    style = MaterialTheme.typography.bodySmall,
                )

                Text(
                    stringResource(R.string.ai_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> DropdownSettingRow(
    label: String,
    selected: T,
    options: List<T>,
    optionLabelRes: (T) -> Int,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = stringResource(optionLabelRes(selected)),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(optionLabelRes(option))) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
