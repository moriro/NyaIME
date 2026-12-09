package com.kingzcheung.xime.ui.theme

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kingzcheung.xime.R
import com.kingzcheung.xime.platform.AndroidPlatform
import com.kingzcheung.xime.settings.SettingsPreferences

enum class NyaIconPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val aliasClassName: String,
    @param:DrawableRes val previewRes: Int,
) {
    NYA_BOARD_1(
        id = "nya_board_1",
        title = "Nya board 1",
        subtitle = "默认",
        aliasClassName = "com.kingzcheung.xime.launcher.IconOriginal",
        previewRes = R.drawable.ic_nya_board_1,
    ),
    NYA_BOARD_2(
        id = "nya_board_2",
        title = "Nya board 2",
        subtitle = "极光键盘猫",
        aliasClassName = "com.kingzcheung.xime.launcher.IconNyaBoard2",
        previewRes = R.drawable.ic_nya_board_2,
    ),
    NYA_1(
        id = "nya_1",
        title = "Nya1",
        subtitle = "紫晶透光",
        aliasClassName = "com.kingzcheung.xime.launcher.IconNya1",
        previewRes = R.drawable.ic_nya_1,
    ),
    NYA_2(
        id = "nya_2",
        title = "Nya2",
        subtitle = "极光偏光",
        aliasClassName = "com.kingzcheung.xime.launcher.IconNya2",
        previewRes = R.drawable.ic_nya_2,
    );

    companion object {
        fun fromId(id: String?): NyaIconPreset =
            entries.firstOrNull { it.id == id } ?: NYA_BOARD_1
    }
}

object IconAppearance {
    const val KEY_ICON_PRESET = "nyaime_icon_preset"

    var selectedPreset by mutableStateOf(NyaIconPreset.NYA_BOARD_1)
        private set

    fun reload(context: Context) {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        selectedPreset = NyaIconPreset.fromId(prefs.getString(KEY_ICON_PRESET, null))
    }

    fun setPreset(context: Context, preset: NyaIconPreset) {
        reload(context)
        LauncherIcons.apply(context, preset)
        selectedPreset = preset
        SettingsPreferences.getPrefsPublic(context).edit()
            .putString(KEY_ICON_PRESET, preset.id)
            .apply()
    }

    /** 仅更新键盘材质，不改变桌面图标。 */
    fun setKeyboardStyle(context: Context, style: VisualStyle) {
        val keyboardStyle = VisualStyle.forKeyboard(style)
        SettingsPreferences.getPrefsPublic(context).edit()
            .putString(SettingsPreferences.KEY_VISUAL_STYLE, keyboardStyle.id)
            .apply()
        VisualStyles.current = keyboardStyle
    }

    /** 字幕快捷方式颜色仍随主题更新；主桌面图标固定为用户所选的 4 套之一。 */
    fun onKeyboardThemeChanged(context: Context, themeId: String) {
        runCatching { com.kingzcheung.xime.ui.caption.CaptionLauncherIcon.refresh(context, themeId) }
    }
}

/** 键盘主题 → 字幕快捷方式图标配色。 */
object ThemeIconColors {
    val ids = listOf("lavender", "softblue", "sakura", "sunset", "aurora", "mint", "cream", "desert", "mono")

    fun forTheme(themeId: String): String = when (themeId) {
        SoftBlueTheme.ID -> "softblue"
        PureBlackTheme.ID, TransparentGlassTheme.ID -> "mono"
        "sakura_pink" -> "sakura"
        "sunset_gradient" -> "sunset"
        "aurora_gradient" -> "aurora"
        "mint_green" -> "mint"
        "cream_beige" -> "cream"
        "olivcelso_desert" -> "desert"
        CustomImageTheme.ID -> forTheme(CustomImageTheme.baseThemeId)
        else -> "lavender"
    }
}

object LauncherIcons {
    fun component(context: Context, preset: NyaIconPreset = IconAppearance.selectedPreset): ComponentName =
        ComponentName(context.packageName, preset.aliasClassName)

    fun apply(context: Context, preset: NyaIconPreset = IconAppearance.selectedPreset) {
        val pm = context.packageManager
        val target = component(context, preset)
        val changes = NyaIconPreset.entries.map { item ->
            val cn = component(context, item)
            cn to if (cn == target) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }.filter { (name, state) -> pm.getComponentEnabledSetting(name) != state }
        if (changes.isEmpty()) return
        val disabled = changes.filter { it.second == PackageManager.COMPONENT_ENABLED_STATE_DISABLED }.mapTo(HashSet()) { it.first }
        if (AndroidPlatform.batchComponentState) {
            pm.setComponentEnabledSettings(changes.map { (name, state) ->
                PackageManager.ComponentEnabledSetting(name, state, PackageManager.DONT_KILL_APP)
            })
        } else {
            pm.setComponentEnabledSetting(target, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            changes.filter { it.first != target }.forEach { (name, state) ->
                pm.setComponentEnabledSetting(name, state, PackageManager.DONT_KILL_APP)
            }
        }
        reopenIfHosted(context, disabled, target)
    }

    private fun reopenIfHosted(context: Context, disabled: Set<ComponentName>, target: ComponentName) {
        val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull() ?: return
        if (activity.componentName !in disabled || activity.isFinishing) return
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(target)
            .putExtra("open_fragment", com.kingzcheung.xime.ui.settings.SettingsRoutes.Theme)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        runCatching { activity.startActivity(intent) }.recoverCatching {
            activity.startActivity(intent.setComponent(ComponentName(activity, "com.kingzcheung.xime.MainActivity")))
        }.onSuccess {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(0, 0)
        }.onFailure { com.kingzcheung.xime.util.FileLogger.e("LauncherIcons", "Reopen settings failed", it) }
    }
}
