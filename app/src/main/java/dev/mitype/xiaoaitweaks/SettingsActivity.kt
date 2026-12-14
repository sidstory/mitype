package dev.mitype.xiaoaitweaks

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.preference.SwitchPreference

class SettingsActivity : ComponentActivity() {
    private val launcher by lazy { ComponentName(this, "$packageName.Launcher") }

    private fun isIconHidden() =
        packageManager.getComponentEnabledSetting(launcher) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED

    private fun setIconHidden(hidden: Boolean) {
        val state = if (hidden) PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        try {
            packageManager.setComponentEnabledSetting(launcher, state, PackageManager.DONT_KILL_APP)
        } catch (_: RuntimeException) {
            Toast.makeText(this, "无法更改桌面图标，请稍后重试", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showImeDetails() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", ImeRestarter.PACKAGE, null))
        try {
            startActivity(intent)
            Toast.makeText(this, "请点「强行停止」，再打开输入框唤起小爱输入法", Toast.LENGTH_LONG).show()
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "请在系统设置中打开小爱输入法的应用详情", Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, "系统限制了打开应用详情，请手动前往设置", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = ModulePrefs.writable(this)
        setContent {
            MiuixTheme(controller = remember { ThemeController(ColorSchemeMode.System) }) {
                Scaffold(topBar = { SmallTopAppBar(title = "小爱输入法增强") }) { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding)
                            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        var material by remember { mutableStateOf(prefs.getBoolean(ModulePrefs.MATERIAL, true)) }
                        var rounded by remember { mutableStateOf(prefs.getBoolean(ModulePrefs.ROUNDED, true)) }
                        var moderation by remember { mutableStateOf(prefs.getBoolean(ModulePrefs.MODERATION, true)) }
                        var iconHidden by remember { mutableStateOf(isIconHidden()) }
                        var restarting by remember { mutableStateOf(false) }
                        val scope = rememberCoroutineScope()
                        SwitchPreference(
                            title = "启用高级材质",
                            summary = "尝试启用键盘背景的 HyperMaterial 效果",
                            checked = material,
                            onCheckedChange = { material = it; prefs.edit().putBoolean(ModulePrefs.MATERIAL, it).apply() }
                        )
                        SwitchPreference(
                            title = "启用圆角",
                            summary = "使用输入面板圆角渲染效果",
                            checked = rounded,
                            onCheckedChange = { rounded = it; prefs.edit().putBoolean(ModulePrefs.ROUNDED, it).apply() }
                        )
                        SwitchPreference(
                            title = "关闭语音识别敏感内容审核",
                            summary = "对讯飞语音识别配置关闭 contentModeration",
                            checked = moderation,
                            onCheckedChange = { moderation = it; prefs.edit().putBoolean(ModulePrefs.MODERATION, it).apply() }
                        )
                        SwitchPreference(
                            title = "隐藏桌面图标",
                            summary = "隐藏后可在 LSPosed 的「小爱输入法增强」模块页打开设置，关闭此开关即可恢复图标。",
                            checked = iconHidden,
                            onCheckedChange = {
                                setIconHidden(it)
                                iconHidden = isIconHidden()
                            }
                        )
                        TextButton(
                            text = if (restarting) "正在重启…" else "重启小爱输入法",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            enabled = !restarting,
                            onClick = {
                                if (restarting) return@TextButton
                                restarting = true
                                scope.launch {
                                    try {
                                        if (ImeRestarter.restart()) {
                                            Toast.makeText(this@SettingsActivity, "小爱输入法已重启", Toast.LENGTH_SHORT).show()
                                        } else {
                                            showImeDetails()
                                        }
                                    } finally {
                                        restarting = false
                                    }
                                }
                            }
                        )
                        Text(
                            "修改输入法功能后请重启输入法。未获得 Root 授权时，将打开应用详情页供你手动强行停止。",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
