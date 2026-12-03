package com.unideck.app.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.unideck.app.R

data class AppIconOption(
    val key: String,
    val label: String,
    val aliasClassName: String,
    @DrawableRes val bgDrawable: Int,
    @DrawableRes val fgDrawable: Int
)

object AppIconManager {

    const val DEFAULT_ICON_KEY = "penguin"

    val availableIcons: List<AppIconOption> = listOf(
        AppIconOption(
            key = "rabbit",
            label = "Rabbit",
            aliasClassName = "com.unideck.app.IconRabbit",
            bgDrawable = R.drawable.ic_bg_rabbit,
            fgDrawable = R.drawable.ic_fg_rabbit
        ),
        AppIconOption(
            key = "bee",
            label = "Bee",
            aliasClassName = "com.unideck.app.IconBee",
            bgDrawable = R.drawable.ic_bg_bee,
            fgDrawable = R.drawable.ic_fg_bee
        ),
        AppIconOption(
            key = "penguin",
            label = "Penguin",
            aliasClassName = "com.unideck.app.IconPenguin",
            bgDrawable = R.drawable.ic_bg_penguin,
            fgDrawable = R.drawable.ic_fg_penguin
        ),
        AppIconOption(
            key = "cat",
            label = "Cat",
            aliasClassName = "com.unideck.app.IconCat",
            bgDrawable = R.drawable.ic_bg_cat,
            fgDrawable = R.drawable.ic_fg_cat
        )
    )

    val allIcons: List<AppIconOption>
        get() = availableIcons

    fun normalizeIconKey(rawKey: String?): String {
        val normalized = rawKey?.trim()?.lowercase()
        val mapped = when (normalized) {
            "kitty" -> "cat"
            else -> normalized
        }
        return if (availableIcons.any { it.key == mapped }) {
            mapped!!
        } else {
            DEFAULT_ICON_KEY
        }
    }

    fun resolveIcon(rawKey: String?): AppIconOption {
        val key = normalizeIconKey(rawKey)
        return availableIcons.firstOrNull { it.key == key }
            ?: availableIcons.first { it.key == DEFAULT_ICON_KEY }
    }

    fun switchIcon(context: Context, selectedKey: String) = applyAppIcon(context, selectedKey)

    fun applyAppIcon(context: Context, selectedKey: String) {
        val pm = context.packageManager
        val pkgName = context.packageName
        val target = resolveIcon(selectedKey)
        val targetComponent = ComponentName(pkgName, target.aliasClassName)

        try {
            val currentTargetState = pm.getComponentEnabledSetting(targetComponent)
            val alreadyEnabled = currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && target.key == DEFAULT_ICON_KEY)

            if (!alreadyEnabled) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            availableIcons.filter { it.key != target.key }.forEach { option ->
                val comp = ComponentName(pkgName, option.aliasClassName)
                val currentState = pm.getComponentEnabledSetting(comp)
                if (currentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        comp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        } catch (_: Exception) {
            // Safe fallback in test or preview environments
        }
    }
}
