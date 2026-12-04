package com.cannonremote.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
import androidx.activity.ComponentActivity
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cannonremote.app.data.AppPrefs
import com.cannonremote.app.data.ThemeMode
import com.cannonremote.app.data.VolumeKeyAction
import com.cannonremote.app.mediakey.VolumeKeyAccessibilityService
import com.cannonremote.app.ui.theme.CanonRemoteTheme
import com.cannonremote.app.ui.theme.applyWindowTheme
import com.cannonremote.app.ui.theme.extended

private const val PROJECT_HOME_URL = "https://github.com/luyuhuang/cannon-remote"

class SettingsActivity : ComponentActivity() {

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
) {
    var holdMsText by remember { mutableStateOf(app.prefs.shutterHoldMs.toString()) }
    var savedTick by remember { mutableIntStateOf(0) }

    val holdMs = holdMsText.toIntOrNull()
    val valid = holdMs != null && holdMs >= AppPrefs.MIN_SHUTTER_HOLD_MS && holdMs <= AppPrefs.MAX_SHUTTER_HOLD_MS

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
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
                Text("外观", style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary)

                val themeMode by app.prefs.themeModeFlow.collectAsStateWithLifecycle()
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = mode == themeMode,
                            onClick = {
                                app.prefs.themeMode = mode
                                savedTick++
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                            label = { Text(mode.label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("拍摄", style = MaterialTheme.typography.titleSmall,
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
                    label = { Text("快门按下→松开间隔 (毫秒)") },
                    supportingText = {
                        Text(
                            if (valid || holdMsText.isBlank()) {
                                "“拍一张”时按下与松开快门指令的间隔。一般 100–300ms，默认 " +
                                    "${AppPrefs.DEFAULT_SHUTTER_HOLD_MS}ms"
                            } else {
                                "请输入 ${AppPrefs.MIN_SHUTTER_HOLD_MS}–${AppPrefs.MAX_SHUTTER_HOLD_MS} 之间的数字"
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
                "说明：间隔值过小可能造成相机来不及响应，过大则影响连拍速度。" +
                    "如遇到漏拍，可适当增大该值。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // —— 音量键映射 ——
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("音量键", style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary)

                VolumeKeySettingRow(
                    label = "音量+ 键",
                    selected = app.prefs.volumeUpAction,
                    onSelect = {
                        app.prefs.volumeUpAction = it
                        savedTick++
                    },
                )
                VolumeKeySettingRow(
                    label = "音量- 键",
                    selected = app.prefs.volumeDownAction,
                    onSelect = {
                        app.prefs.volumeDownAction = it
                        savedTick++
                    },
                )

                // —— 熄屏音量键开关 ——
                var screenOffKeys by remember { mutableStateOf(app.prefs.screenOffVolumeKeys) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("熄屏时音量键仍可用", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "需开启下方系统无障碍服务，相机已连接后生效。",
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
                            if (a11yEnabled.value) "系统无障碍服务：已开启 ✓"
                            else "系统无障碍服务：未开启",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (a11yEnabled.value) MaterialTheme.extended.success
                            else MaterialTheme.colorScheme.error,
                        )
                        if (!a11yEnabled.value) {
                            Text(
                                "拦截音量键必须开启该服务，" +
                                    "开启后音量键才会在应用外的界面生效",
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
                            Text("去开启")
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
                    "已保存 ✓",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.extended.success,
                )
            }

            // —— 关于 ——
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("关于", style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary)

                Text("项目主页", style = MaterialTheme.typography.bodyLarge)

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
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VolumeKeySettingRow(
    label: String,
    selected: VolumeKeyAction,
    onSelect: (VolumeKeyAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selected.label,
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
            VolumeKeyAction.entries.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        onSelect(action)
                        expanded = false
                    },
                )
            }
        }
    }
}
