package com.unideck.app.system

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.unideck.app.R

data class AppIconOption(
    val key: String,
    val label: String,
    val aliasClassName: String,
    @DrawableRes val bgDrawable: Int,
    @DrawableRes val fgDrawable: Int,
    val isSecret: Boolean = false
)

object AppIconManager {

    const val DEFAULT_ICON_KEY = "dark"

    val availableIcons: List<AppIconOption> = listOf(
        // Classic Black "U" Default & Mascot Icons
        AppIconOption(
            key = "dark",
            label = "Dark",
            aliasClassName = "com.unideck.app.IconDark",
            bgDrawable = R.drawable.ic_launcher_background,
            fgDrawable = R.drawable.ic_launcher_foreground
        ),
        AppIconOption(
            key = "penguin",
            label = "Penguin",
            aliasClassName = "com.unideck.app.IconPenguin",
            bgDrawable = R.drawable.ic_bg_penguin,
            fgDrawable = R.drawable.ic_fg_penguin
        ),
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
            key = "cat",
            label = "Cat",
            aliasClassName = "com.unideck.app.IconCat",
            bgDrawable = R.drawable.ic_bg_cat,
            fgDrawable = R.drawable.ic_fg_cat
        ),
        // Core Deck Icons
        AppIconOption(
            key = "scholar",
            label = "Scholar",
            aliasClassName = "com.unideck.app.IconScholar",
            bgDrawable = R.drawable.ic_bg_scholar,
            fgDrawable = R.drawable.ic_fg_scholar
        ),
        AppIconOption(
            key = "white",
            label = "White",
            aliasClassName = "com.unideck.app.IconWhite",
            bgDrawable = R.drawable.ic_bg_white,
            fgDrawable = R.drawable.ic_fg_white
        ),
        AppIconOption(
            key = "mono",
            label = "Mono",
            aliasClassName = "com.unideck.app.IconMono",
            bgDrawable = R.drawable.ic_bg_mono,
            fgDrawable = R.drawable.ic_fg_mono
        ),
        AppIconOption(
            key = "minimal",
            label = "Minimal",
            aliasClassName = "com.unideck.app.IconMinimal",
            bgDrawable = R.drawable.ic_bg_minimal,
            fgDrawable = R.drawable.ic_fg_minimal
        ),
        // Restored Animal Icons
        AppIconOption(
            key = "fox",
            label = "Fox",
            aliasClassName = "com.unideck.app.IconFox",
            bgDrawable = R.drawable.ic_bg_fox,
            fgDrawable = R.drawable.ic_fg_fox
        ),
        AppIconOption(
            key = "ladybug",
            label = "Ladybug",
            aliasClassName = "com.unideck.app.IconLadybug",
            bgDrawable = R.drawable.ic_bg_ladybug,
            fgDrawable = R.drawable.ic_fg_ladybug
        ),
        AppIconOption(
            key = "flamingo",
            label = "Flamingo",
            aliasClassName = "com.unideck.app.IconFlamingo",
            bgDrawable = R.drawable.ic_bg_flamingo,
            fgDrawable = R.drawable.ic_fg_flamingo
        ),
        AppIconOption(
            key = "giraffe",
            label = "Giraffe",
            aliasClassName = "com.unideck.app.IconGiraffe",
            bgDrawable = R.drawable.ic_bg_giraffe,
            fgDrawable = R.drawable.ic_fg_giraffe
        ),
        AppIconOption(
            key = "owl",
            label = "Owl",
            aliasClassName = "com.unideck.app.IconOwl",
            bgDrawable = R.drawable.ic_bg_owl,
            fgDrawable = R.drawable.ic_fg_owl
        ),
        AppIconOption(
            key = "panda",
            label = "Panda",
            aliasClassName = "com.unideck.app.IconPanda",
            bgDrawable = R.drawable.ic_bg_panda,
            fgDrawable = R.drawable.ic_fg_panda
        ),
        AppIconOption(
            key = "crocodile",
            label = "Crocodile",
            aliasClassName = "com.unideck.app.IconCrocodile",
            bgDrawable = R.drawable.ic_bg_crocodile,
            fgDrawable = R.drawable.ic_fg_crocodile
        ),
        AppIconOption(
            key = "turtle",
            label = "Turtle",
            aliasClassName = "com.unideck.app.IconTurtle",
            bgDrawable = R.drawable.ic_bg_turtle,
            fgDrawable = R.drawable.ic_fg_turtle
        ),
        AppIconOption(
            key = "whale",
            label = "Whale",
            aliasClassName = "com.unideck.app.IconWhale",
            bgDrawable = R.drawable.ic_bg_whale,
            fgDrawable = R.drawable.ic_fg_whale
        ),
        AppIconOption(
            key = "chameleon",
            label = "Chameleon",
            aliasClassName = "com.unideck.app.IconChameleon",
            bgDrawable = R.drawable.ic_bg_chameleon,
            fgDrawable = R.drawable.ic_fg_chameleon
        ),
        AppIconOption(
            key = "parrot",
            label = "Parrot",
            aliasClassName = "com.unideck.app.IconParrot",
            bgDrawable = R.drawable.ic_bg_parrot,
            fgDrawable = R.drawable.ic_fg_parrot
        ),
        AppIconOption(
            key = "pig",
            label = "Pig",
            aliasClassName = "com.unideck.app.IconPig",
            bgDrawable = R.drawable.ic_bg_pig,
            fgDrawable = R.drawable.ic_fg_pig
        ),
        AppIconOption(
            key = "mouse",
            label = "Mouse",
            aliasClassName = "com.unideck.app.IconMouse",
            bgDrawable = R.drawable.ic_bg_mouse,
            fgDrawable = R.drawable.ic_fg_mouse
        ),
        AppIconOption(
            key = "sheep",
            label = "Sheep",
            aliasClassName = "com.unideck.app.IconSheep",
            bgDrawable = R.drawable.ic_bg_sheep,
            fgDrawable = R.drawable.ic_fg_sheep
        ),
        AppIconOption(
            key = "clownfish",
            label = "Clownfish",
            aliasClassName = "com.unideck.app.IconClownfish",
            bgDrawable = R.drawable.ic_bg_clownfish,
            fgDrawable = R.drawable.ic_fg_clownfish
        ),
        AppIconOption(
            key = "llama",
            label = "Llama",
            aliasClassName = "com.unideck.app.IconLlama",
            bgDrawable = R.drawable.ic_bg_llama,
            fgDrawable = R.drawable.ic_fg_llama
        ),
        AppIconOption(
            key = "beetle",
            label = "Beetle",
            aliasClassName = "com.unideck.app.IconBeetle",
            bgDrawable = R.drawable.ic_bg_beetle,
            fgDrawable = R.drawable.ic_fg_beetle
        ),
        AppIconOption(
            key = "chicken",
            label = "Chicken",
            aliasClassName = "com.unideck.app.IconChicken",
            bgDrawable = R.drawable.ic_bg_chicken,
            fgDrawable = R.drawable.ic_fg_chicken
        ),
        AppIconOption(
            key = "spider",
            label = "Spider",
            aliasClassName = "com.unideck.app.IconSpider",
            bgDrawable = R.drawable.ic_bg_spider,
            fgDrawable = R.drawable.ic_fg_spider
        ),
        AppIconOption(
            key = "horse",
            label = "Horse",
            aliasClassName = "com.unideck.app.IconHorse",
            bgDrawable = R.drawable.ic_bg_horse,
            fgDrawable = R.drawable.ic_fg_horse
        ),
        AppIconOption(
            key = "bull",
            label = "Bull",
            aliasClassName = "com.unideck.app.IconBull",
            bgDrawable = R.drawable.ic_bg_bull,
            fgDrawable = R.drawable.ic_fg_bull
        ),
        AppIconOption(
            key = "platypus",
            label = "Platypus",
            aliasClassName = "com.unideck.app.IconPlatypus",
            bgDrawable = R.drawable.ic_bg_platypus,
            fgDrawable = R.drawable.ic_fg_platypus
        ),
        AppIconOption(
            key = "gorilla",
            label = "Gorilla",
            aliasClassName = "com.unideck.app.IconGorilla",
            bgDrawable = R.drawable.ic_bg_gorilla,
            fgDrawable = R.drawable.ic_fg_gorilla
        ),
        AppIconOption(
            key = "beaver",
            label = "Beaver",
            aliasClassName = "com.unideck.app.IconBeaver",
            bgDrawable = R.drawable.ic_bg_beaver,
            fgDrawable = R.drawable.ic_fg_beaver
        ),
        // Secret Easter Egg Icon (unlocked via 7 taps on version in Settings)
        AppIconOption(
            key = "golden_cap",
            label = "Golden Cap",
            aliasClassName = "com.unideck.app.IconGoldenCap",
            bgDrawable = R.drawable.ic_bg_golden_cap,
            fgDrawable = R.drawable.ic_fg_golden_cap,
            isSecret = true
        )
    )

    val allIcons: List<AppIconOption>
        get() = availableIcons.filterNot { it.isSecret }

    fun visibleIcons(includeSecret: Boolean): List<AppIconOption> =
        if (includeSecret) availableIcons else availableIcons.filterNot { it.isSecret }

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

    /**
     * Safely swaps the launcher `<activity-alias>` in strict order (enable target FIRST,
     * disable all others SECOND with `DONT_KILL_APP`) and cleanly restarts the task into
     * the newly enabled alias without calling `exitProcess` or `Process.killProcess`.
     */
    fun applyAndRestart(activity: Activity, selectedKey: String): Result<Unit> = runCatching {
        val appContext = activity.applicationContext
        val target = resolveIcon(selectedKey)
        val targetComponent = ComponentName(appContext.packageName, target.aliasClassName)

        applyAppIcon(appContext, target.key).getOrThrow()

        val restartIntent = Intent.makeRestartActivityTask(targetComponent).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        appContext.startActivity(restartIntent)
        activity.finishAffinity()
    }

    fun applyAppIcon(context: Context, selectedKey: String): Result<Unit> = runCatching {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkgName = appContext.packageName
        val target = resolveIcon(selectedKey)
        val targetComponent = ComponentName(pkgName, target.aliasClassName)

        // 1. Enable the target <activity-alias> FIRST with DONT_KILL_APP.
        pm.setComponentEnabledSetting(
            targetComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )

        // 2. Disable all other launcher <activity-alias> entries SECOND with DONT_KILL_APP.
        availableIcons.filter { it.key != target.key }.forEach { option ->
            val comp = ComponentName(pkgName, option.aliasClassName)
            pm.setComponentEnabledSetting(
                comp,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
