package com.unideck.app.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.DrawableRes
import com.unideck.app.R

enum class AppIconCategory(val label: String) {
    CLASSIC("Classic"),
    RARE_ENDANGERED("Rare & Endangered"),
    COMPANIONS("Companions")
}

enum class ConservationStatus(val label: String) {
    CLASSIC("Classic"),
    CRITICALLY_ENDANGERED("Critically Endangered"),
    ENDANGERED("Endangered"),
    VULNERABLE("Vulnerable"),
    NEAR_THREATENED("Near Threatened"),
    COMPANION("Companion")
}

data class AppIconOption(
    val key: String,
    val label: String,
    val aliasClassName: String,
    @DrawableRes val bgDrawable: Int,
    @DrawableRes val fgDrawable: Int,
    @DrawableRes val previewRes: Int = 0,
    val category: AppIconCategory = AppIconCategory.COMPANIONS,
    val status: ConservationStatus = ConservationStatus.COMPANION,
    val description: String = "",
    val isLegacy: Boolean = false,
    val isSecret: Boolean = false
)

object AppIconManager {

    private const val TAG = "AppIconManager"
    const val DEFAULT_ICON_KEY = "classic_obsidian"

    /**
     * All 29 showcase app icons (5 Classic + 18 Rare & Endangered + 6 Companions).
     * Classics and the 6 overlapping animals map directly onto their existing <activity-alias>
     * entries so updating users automatically receive the upgraded art without losing shortcuts.
     */
    val showcaseIcons: List<AppIconOption> = listOf(
        // Classic (5)
        AppIconOption(
            key = "classic_obsidian",
            label = "Obsidian",
            aliasClassName = "com.unideck.app.IconDark",
            bgDrawable = R.drawable.ic_app_classic_obsidian,
            fgDrawable = R.drawable.ic_app_classic_obsidian,
            previewRes = R.drawable.ic_app_classic_obsidian,
            category = AppIconCategory.CLASSIC,
            status = ConservationStatus.CLASSIC,
            description = "Deep matte obsidian with a glowing lavender accent"
        ),
        AppIconOption(
            key = "classic_porcelain",
            label = "Porcelain",
            aliasClassName = "com.unideck.app.IconWhite",
            bgDrawable = R.drawable.ic_app_classic_porcelain,
            fgDrawable = R.drawable.ic_app_classic_porcelain,
            previewRes = R.drawable.ic_app_classic_porcelain,
            category = AppIconCategory.CLASSIC,
            status = ConservationStatus.CLASSIC,
            description = "Warm porcelain white with an emerald accent dot"
        ),
        AppIconOption(
            key = "classic_aurora",
            label = "Aurora",
            aliasClassName = "com.unideck.app.IconMinimal",
            bgDrawable = R.drawable.ic_app_classic_aurora,
            fgDrawable = R.drawable.ic_app_classic_aurora,
            previewRes = R.drawable.ic_app_classic_aurora,
            category = AppIconCategory.CLASSIC,
            status = ConservationStatus.CLASSIC,
            description = "Deep indigo gradient with frosted mark and mint glow"
        ),
        AppIconOption(
            key = "classic_scholar",
            label = "Scholar",
            aliasClassName = "com.unideck.app.IconScholar",
            bgDrawable = R.drawable.ic_app_classic_scholar,
            fgDrawable = R.drawable.ic_app_classic_scholar,
            previewRes = R.drawable.ic_app_classic_scholar,
            category = AppIconCategory.CLASSIC,
            status = ConservationStatus.CLASSIC,
            description = "Midnight navy paired with brushed satin gold"
        ),
        AppIconOption(
            key = "classic_mono",
            label = "Mono",
            aliasClassName = "com.unideck.app.IconMono",
            bgDrawable = R.drawable.ic_app_classic_mono,
            fgDrawable = R.drawable.ic_app_classic_mono,
            previewRes = R.drawable.ic_app_classic_mono,
            category = AppIconCategory.CLASSIC,
            status = ConservationStatus.CLASSIC,
            description = "Jet-black AMOLED outline with a coral-pink dot"
        ),

        // Rare & Endangered (18)
        AppIconOption(
            key = "amur_leopard",
            label = "Amur Leopard",
            aliasClassName = "com.unideck.app.IconAmurLeopard",
            bgDrawable = R.drawable.ic_app_amur_leopard,
            fgDrawable = R.drawable.ic_app_amur_leopard,
            previewRes = R.drawable.ic_app_amur_leopard,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.CRITICALLY_ENDANGERED,
            description = "Elusive spotted forest cat native to Far East Russia (~130 est. left)"
        ),
        AppIconOption(
            key = "axolotl",
            label = "Mexican Axolotl",
            aliasClassName = "com.unideck.app.IconAxolotl",
            bgDrawable = R.drawable.ic_app_axolotl,
            fgDrawable = R.drawable.ic_app_axolotl,
            previewRes = R.drawable.ic_app_axolotl,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.CRITICALLY_ENDANGERED,
            description = "Rare aquatic salamander native to Lake Xochimilco (~50-1,000 est. left)"
        ),
        AppIconOption(
            key = "kakapo",
            label = "Kakapo",
            aliasClassName = "com.unideck.app.IconKakapo",
            bgDrawable = R.drawable.ic_app_kakapo,
            fgDrawable = R.drawable.ic_app_kakapo,
            previewRes = R.drawable.ic_app_kakapo,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.CRITICALLY_ENDANGERED,
            description = "Flightless nocturnal parrot native to New Zealand (~250 est. left)"
        ),
        AppIconOption(
            key = "javan_rhino",
            label = "Javan Rhino",
            aliasClassName = "com.unideck.app.IconJavanRhino",
            bgDrawable = R.drawable.ic_app_javan_rhino,
            fgDrawable = R.drawable.ic_app_javan_rhino,
            previewRes = R.drawable.ic_app_javan_rhino,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.CRITICALLY_ENDANGERED,
            description = "Rare single-horned forest rhino of western Java (~76 est. left)"
        ),
        AppIconOption(
            key = "vaquita",
            label = "Vaquita",
            aliasClassName = "com.unideck.app.IconVaquita",
            bgDrawable = R.drawable.ic_app_vaquita,
            fgDrawable = R.drawable.ic_app_vaquita,
            previewRes = R.drawable.ic_app_vaquita,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.CRITICALLY_ENDANGERED,
            description = "Tiny dark-eyed porpoise of the Gulf of California (~10 est. left)"
        ),
        AppIconOption(
            key = "pangolin",
            label = "Sunda Pangolin",
            aliasClassName = "com.unideck.app.IconPangolin",
            bgDrawable = R.drawable.ic_app_pangolin,
            fgDrawable = R.drawable.ic_app_pangolin,
            previewRes = R.drawable.ic_app_pangolin,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.CRITICALLY_ENDANGERED,
            description = "Shy scale-armored mammal of Southeast Asian forests (count unknown)"
        ),
        AppIconOption(
            key = "philippine_eagle",
            label = "Philippine Eagle",
            aliasClassName = "com.unideck.app.IconPhilippineEagle",
            bgDrawable = R.drawable.ic_app_philippine_eagle,
            fgDrawable = R.drawable.ic_app_philippine_eagle,
            previewRes = R.drawable.ic_app_philippine_eagle,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.CRITICALLY_ENDANGERED,
            description = "Giant crested rainforest eagle of the Philippines (~400-800 est. left)"
        ),
        AppIconOption(
            key = "slow_loris",
            label = "Slow Loris",
            aliasClassName = "com.unideck.app.IconSlowLoris",
            bgDrawable = R.drawable.ic_app_slow_loris,
            fgDrawable = R.drawable.ic_app_slow_loris,
            previewRes = R.drawable.ic_app_slow_loris,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.CRITICALLY_ENDANGERED,
            description = "Nocturnal primate with huge amber eyes from SE Asia (count unknown)"
        ),
        AppIconOption(
            key = "red_panda",
            label = "Red Panda",
            aliasClassName = "com.unideck.app.IconRedPanda",
            bgDrawable = R.drawable.ic_app_red_panda,
            fgDrawable = R.drawable.ic_app_red_panda,
            previewRes = R.drawable.ic_app_red_panda,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.ENDANGERED,
            description = "Fluffy Himalayan tree-climber with a ringed tail (<10,000 est. left)"
        ),
        AppIconOption(
            key = "tree_kangaroo",
            label = "Tree Kangaroo",
            aliasClassName = "com.unideck.app.IconTreeKangaroo",
            bgDrawable = R.drawable.ic_app_tree_kangaroo,
            fgDrawable = R.drawable.ic_app_tree_kangaroo,
            previewRes = R.drawable.ic_app_tree_kangaroo,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.ENDANGERED,
            description = "Rare cloud-forest marsupial of Papua New Guinea (count unknown)"
        ),
        AppIconOption(
            key = "pika",
            label = "Ili Pika",
            aliasClassName = "com.unideck.app.IconPika",
            bgDrawable = R.drawable.ic_app_pika,
            fgDrawable = R.drawable.ic_app_pika,
            previewRes = R.drawable.ic_app_pika,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.ENDANGERED,
            description = "Elusive mountain rabbit of the Tianshan range (~1,000 est. left)"
        ),
        AppIconOption(
            key = "sea_otter",
            label = "Sea Otter",
            aliasClassName = "com.unideck.app.IconSeaOtter",
            bgDrawable = R.drawable.ic_app_sea_otter,
            fgDrawable = R.drawable.ic_app_sea_otter,
            previewRes = R.drawable.ic_app_sea_otter,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.ENDANGERED,
            description = "Keystone marine mammal that holds paws while floating (~100k-150k est. left)"
        ),
        AppIconOption(
            key = "panda",
            label = "Giant Panda",
            aliasClassName = "com.unideck.app.IconPanda",
            bgDrawable = R.drawable.ic_app_panda,
            fgDrawable = R.drawable.ic_app_panda,
            previewRes = R.drawable.ic_app_panda,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.VULNERABLE,
            description = "Bamboo-loving icon of global wildlife conservation (~1,860 est. left)"
        ),
        AppIconOption(
            key = "quokka",
            label = "Quokka",
            aliasClassName = "com.unideck.app.IconQuokka",
            bgDrawable = R.drawable.ic_app_quokka,
            fgDrawable = R.drawable.ic_app_quokka,
            previewRes = R.drawable.ic_app_quokka,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.VULNERABLE,
            description = "Cheerful island marsupial native to western Australia (~7,500-15,000 est. left)"
        ),
        AppIconOption(
            key = "snow_leopard",
            label = "Snow Leopard",
            aliasClassName = "com.unideck.app.IconSnowLeopard",
            bgDrawable = R.drawable.ic_app_snow_leopard,
            fgDrawable = R.drawable.ic_app_snow_leopard,
            previewRes = R.drawable.ic_app_snow_leopard,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.VULNERABLE,
            description = "Elusive high-altitude ghost of the mountains (~4,000 est. left)"
        ),
        AppIconOption(
            key = "kiwi",
            label = "Kiwi Bird",
            aliasClassName = "com.unideck.app.IconKiwi",
            bgDrawable = R.drawable.ic_app_kiwi,
            fgDrawable = R.drawable.ic_app_kiwi,
            previewRes = R.drawable.ic_app_kiwi,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.VULNERABLE,
            description = "Flightless nocturnal national bird of New Zealand (~70,000 est. left)"
        ),
        AppIconOption(
            key = "saiga",
            label = "Saiga Antelope",
            aliasClassName = "com.unideck.app.IconSaiga",
            bgDrawable = R.drawable.ic_app_saiga,
            fgDrawable = R.drawable.ic_app_saiga,
            previewRes = R.drawable.ic_app_saiga,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.NEAR_THREATENED,
            description = "Recovering steppe antelope famous for its tubular nose"
        ),
        AppIconOption(
            key = "platypus",
            label = "Platypus",
            aliasClassName = "com.unideck.app.IconPlatypus",
            bgDrawable = R.drawable.ic_app_platypus,
            fgDrawable = R.drawable.ic_app_platypus,
            previewRes = R.drawable.ic_app_platypus,
            category = AppIconCategory.RARE_ENDANGERED,
            status = ConservationStatus.NEAR_THREATENED,
            description = "Duck-billed, egg-laying mammal of eastern Australia"
        ),

        // Companions (6)
        AppIconOption(
            key = "fox",
            label = "Red Fox",
            aliasClassName = "com.unideck.app.IconFox",
            bgDrawable = R.drawable.ic_app_fox,
            fgDrawable = R.drawable.ic_app_fox,
            previewRes = R.drawable.ic_app_fox,
            category = AppIconCategory.COMPANIONS,
            status = ConservationStatus.COMPANION,
            description = "Clever woodland companion with warm autumn fur"
        ),
        AppIconOption(
            key = "cat",
            label = "Ginger Cat",
            aliasClassName = "com.unideck.app.IconCat",
            bgDrawable = R.drawable.ic_app_cat,
            fgDrawable = R.drawable.ic_app_cat,
            previewRes = R.drawable.ic_app_cat,
            category = AppIconCategory.COMPANIONS,
            status = ConservationStatus.COMPANION,
            description = "Cozy cream-and-ginger tabby built for study sessions"
        ),
        AppIconOption(
            key = "penguin",
            label = "Lo-Fi Penguin",
            aliasClassName = "com.unideck.app.IconPenguin",
            bgDrawable = R.drawable.ic_app_penguin,
            fgDrawable = R.drawable.ic_app_penguin,
            previewRes = R.drawable.ic_app_penguin,
            category = AppIconCategory.COMPANIONS,
            status = ConservationStatus.COMPANION,
            description = "Chill snow-day buddy with cozy studio headphones"
        ),
        AppIconOption(
            key = "rabbit",
            label = "White Bunny",
            aliasClassName = "com.unideck.app.IconRabbit",
            bgDrawable = R.drawable.ic_app_rabbit,
            fgDrawable = R.drawable.ic_app_rabbit,
            previewRes = R.drawable.ic_app_rabbit,
            category = AppIconCategory.COMPANIONS,
            status = ConservationStatus.COMPANION,
            description = "Soft lavender-tinted bunny with rosy cheeks"
        ),
        AppIconOption(
            key = "fennec_fox",
            label = "Fennec Fox",
            aliasClassName = "com.unideck.app.IconFennecFox",
            bgDrawable = R.drawable.ic_app_fennec_fox,
            fgDrawable = R.drawable.ic_app_fennec_fox,
            previewRes = R.drawable.ic_app_fennec_fox,
            category = AppIconCategory.COMPANIONS,
            status = ConservationStatus.COMPANION,
            description = "Desert fox with oversized ears for beating the heat"
        ),
        AppIconOption(
            key = "manul",
            label = "Pallas's Cat",
            aliasClassName = "com.unideck.app.IconManul",
            bgDrawable = R.drawable.ic_app_manul,
            fgDrawable = R.drawable.ic_app_manul,
            previewRes = R.drawable.ic_app_manul,
            category = AppIconCategory.COMPANIONS,
            status = ConservationStatus.COMPANION,
            description = "Ultra-fluffy, mildly grumpy wildcat of the steppes"
        )
    )

    /**
     * Retired legacy-only aliases kept intact in AndroidManifest.xml so existing users on older
     * icons never lose their home-screen shortcut on update. Hidden from the picker grid unless
     * currently active.
     */
    val legacyIcons: List<AppIconOption> = listOf(
        AppIconOption(
            key = "bee",
            label = "Bee",
            aliasClassName = "com.unideck.app.IconBee",
            bgDrawable = R.drawable.ic_bg_bee,
            fgDrawable = R.drawable.ic_fg_bee,
            isLegacy = true
        ),
        AppIconOption(
            key = "ladybug",
            label = "Ladybug",
            aliasClassName = "com.unideck.app.IconLadybug",
            bgDrawable = R.drawable.ic_bg_ladybug,
            fgDrawable = R.drawable.ic_fg_ladybug,
            isLegacy = true
        ),
        AppIconOption(
            key = "flamingo",
            label = "Flamingo",
            aliasClassName = "com.unideck.app.IconFlamingo",
            bgDrawable = R.drawable.ic_bg_flamingo,
            fgDrawable = R.drawable.ic_fg_flamingo,
            isLegacy = true
        ),
        AppIconOption(
            key = "giraffe",
            label = "Giraffe",
            aliasClassName = "com.unideck.app.IconGiraffe",
            bgDrawable = R.drawable.ic_bg_giraffe,
            fgDrawable = R.drawable.ic_fg_giraffe,
            isLegacy = true
        ),
        AppIconOption(
            key = "owl",
            label = "Owl",
            aliasClassName = "com.unideck.app.IconOwl",
            bgDrawable = R.drawable.ic_bg_owl,
            fgDrawable = R.drawable.ic_fg_owl,
            isLegacy = true
        ),
        AppIconOption(
            key = "crocodile",
            label = "Crocodile",
            aliasClassName = "com.unideck.app.IconCrocodile",
            bgDrawable = R.drawable.ic_bg_crocodile,
            fgDrawable = R.drawable.ic_fg_crocodile,
            isLegacy = true
        ),
        AppIconOption(
            key = "turtle",
            label = "Turtle",
            aliasClassName = "com.unideck.app.IconTurtle",
            bgDrawable = R.drawable.ic_bg_turtle,
            fgDrawable = R.drawable.ic_fg_turtle,
            isLegacy = true
        ),
        AppIconOption(
            key = "whale",
            label = "Whale",
            aliasClassName = "com.unideck.app.IconWhale",
            bgDrawable = R.drawable.ic_bg_whale,
            fgDrawable = R.drawable.ic_fg_whale,
            isLegacy = true
        ),
        AppIconOption(
            key = "chameleon",
            label = "Chameleon",
            aliasClassName = "com.unideck.app.IconChameleon",
            bgDrawable = R.drawable.ic_bg_chameleon,
            fgDrawable = R.drawable.ic_fg_chameleon,
            isLegacy = true
        ),
        AppIconOption(
            key = "parrot",
            label = "Parrot",
            aliasClassName = "com.unideck.app.IconParrot",
            bgDrawable = R.drawable.ic_bg_parrot,
            fgDrawable = R.drawable.ic_fg_parrot,
            isLegacy = true
        ),
        AppIconOption(
            key = "pig",
            label = "Pig",
            aliasClassName = "com.unideck.app.IconPig",
            bgDrawable = R.drawable.ic_bg_pig,
            fgDrawable = R.drawable.ic_fg_pig,
            isLegacy = true
        ),
        AppIconOption(
            key = "mouse",
            label = "Mouse",
            aliasClassName = "com.unideck.app.IconMouse",
            bgDrawable = R.drawable.ic_bg_mouse,
            fgDrawable = R.drawable.ic_fg_mouse,
            isLegacy = true
        ),
        AppIconOption(
            key = "sheep",
            label = "Sheep",
            aliasClassName = "com.unideck.app.IconSheep",
            bgDrawable = R.drawable.ic_bg_sheep,
            fgDrawable = R.drawable.ic_fg_sheep,
            isLegacy = true
        ),
        AppIconOption(
            key = "clownfish",
            label = "Clownfish",
            aliasClassName = "com.unideck.app.IconClownfish",
            bgDrawable = R.drawable.ic_bg_clownfish,
            fgDrawable = R.drawable.ic_fg_clownfish,
            isLegacy = true
        ),
        AppIconOption(
            key = "llama",
            label = "Llama",
            aliasClassName = "com.unideck.app.IconLlama",
            bgDrawable = R.drawable.ic_bg_llama,
            fgDrawable = R.drawable.ic_fg_llama,
            isLegacy = true
        ),
        AppIconOption(
            key = "beetle",
            label = "Beetle",
            aliasClassName = "com.unideck.app.IconBeetle",
            bgDrawable = R.drawable.ic_bg_beetle,
            fgDrawable = R.drawable.ic_fg_beetle,
            isLegacy = true
        ),
        AppIconOption(
            key = "chicken",
            label = "Chicken",
            aliasClassName = "com.unideck.app.IconChicken",
            bgDrawable = R.drawable.ic_bg_chicken,
            fgDrawable = R.drawable.ic_fg_chicken,
            isLegacy = true
        ),
        AppIconOption(
            key = "spider",
            label = "Spider",
            aliasClassName = "com.unideck.app.IconSpider",
            bgDrawable = R.drawable.ic_bg_spider,
            fgDrawable = R.drawable.ic_fg_spider,
            isLegacy = true
        ),
        AppIconOption(
            key = "horse",
            label = "Horse",
            aliasClassName = "com.unideck.app.IconHorse",
            bgDrawable = R.drawable.ic_bg_horse,
            fgDrawable = R.drawable.ic_fg_horse,
            isLegacy = true
        ),
        AppIconOption(
            key = "bull",
            label = "Bull",
            aliasClassName = "com.unideck.app.IconBull",
            bgDrawable = R.drawable.ic_bg_bull,
            fgDrawable = R.drawable.ic_fg_bull,
            isLegacy = true
        ),
        AppIconOption(
            key = "gorilla",
            label = "Gorilla",
            aliasClassName = "com.unideck.app.IconGorilla",
            bgDrawable = R.drawable.ic_bg_gorilla,
            fgDrawable = R.drawable.ic_fg_gorilla,
            isLegacy = true
        ),
        AppIconOption(
            key = "beaver",
            label = "Beaver",
            aliasClassName = "com.unideck.app.IconBeaver",
            bgDrawable = R.drawable.ic_bg_beaver,
            fgDrawable = R.drawable.ic_fg_beaver,
            isLegacy = true
        ),
        AppIconOption(
            key = "golden_cap",
            label = "Golden Cap",
            aliasClassName = "com.unideck.app.IconGoldenCap",
            bgDrawable = R.drawable.ic_bg_golden_cap,
            fgDrawable = R.drawable.ic_fg_golden_cap,
            isLegacy = true,
            isSecret = true
        )
    )

    val availableIcons: List<AppIconOption>
        get() = showcaseIcons + legacyIcons

    val allIcons: List<AppIconOption>
        get() = showcaseIcons

    fun visibleIcons(
        includeSecret: Boolean = false,
        activeKey: String? = null
    ): List<AppIconOption> {
        val activeLegacy = activeKey?.let { key ->
            legacyIcons.firstOrNull { it.key == key && (!it.isSecret || includeSecret) }
        }
        return if (activeLegacy != null) showcaseIcons + activeLegacy else showcaseIcons
    }

    fun normalizeIconKey(rawKey: String?): String {
        val normalized = rawKey?.trim()?.lowercase()
        val mapped = when (normalized) {
            "dark" -> "classic_obsidian"
            "white" -> "classic_porcelain"
            "minimal" -> "classic_aurora"
            "scholar", "classic_scolar" -> "classic_scholar"
            "mono" -> "classic_mono"
            "kitty" -> "cat"
            "snow_lorris" -> "slow_loris"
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
            ?: showcaseIcons.first { it.key == DEFAULT_ICON_KEY }
    }

    /**
     * Non-destructive launcher icon switch designed to avoid PackageManager IPC storms and
     * force-close kills on HyperOS/Android:
     * 1. Enables the target <activity-alias> FIRST with `DONT_KILL_APP` (skipping if already enabled).
     * 2. Disables ONLY the previously active / default / currently-enabled launcher alias(es) SECOND
     *    with `DONT_KILL_APP`, instead of blasting all 51 manifest-disabled aliases (whose state is
     *    `COMPONENT_ENABLED_STATE_DEFAULT`, not `COMPONENT_ENABLED_STATE_DISABLED`).
     * Never calls `finish()`, `finishAffinity()`, or kills the process.
     */
    fun applyAppIcon(
        context: Context,
        selectedKey: String,
        previousKey: String? = null
    ): Result<Unit> = runCatching {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkgName = appContext.packageName
        val target = resolveIcon(selectedKey)
        val targetAlias = target.aliasClassName
        val targetComponent = ComponentName(pkgName, targetAlias)

        // 1. Enable the target <activity-alias> FIRST with DONT_KILL_APP.
        val currentTargetState = runCatching { pm.getComponentEnabledSetting(targetComponent) }
            .onFailure { err ->
                Log.w(TAG, "Failed reading state for $targetAlias: ${err.javaClass.simpleName}: ${err.message}")
            }
            .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        Log.i(
            TAG,
            "Switching icon: prev=${previousKey ?: "none"} -> target=${target.key} ($targetAlias, state=$currentTargetState)"
        )
        if (currentTargetState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            runCatching {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }.onFailure { err ->
                Log.e(TAG, "Failed enabling $targetAlias: ${err.javaClass.simpleName}: ${err.message}")
            }.getOrThrow()
        }

        // 2. Collect only the alias(es) that may actually be enabled right now.
        val knownAliasNames = availableIcons.map { it.aliasClassName }.toSet()
        val defaultAlias = resolveIcon(DEFAULT_ICON_KEY).aliasClassName
        val aliasesToDisable = linkedSetOf<String>()

        previousKey?.let { prev ->
            val prevAlias = resolveIcon(prev).aliasClassName
            if (prevAlias != targetAlias) {
                aliasesToDisable.add(prevAlias)
            }
        }
        if (defaultAlias != targetAlias) {
            aliasesToDisable.add(defaultAlias)
        }

        // Single IPC query for our own package's currently enabled launcher aliases.
        runCatching {
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(pkgName)
            }
            val activeInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
            activeInfos.forEach { info ->
                val aliasName = info.activityInfo?.name
                if (!aliasName.isNullOrBlank() && aliasName != targetAlias && knownAliasNames.contains(aliasName)) {
                    aliasesToDisable.add(aliasName)
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "queryIntentActivities failed: ${err.javaClass.simpleName}: ${err.message}")
        }

        // 3. Disable each candidate only if it is actually enabled (or manifest-default-enabled).
        var disabledCount = 0
        aliasesToDisable.forEach { aliasName ->
            val comp = ComponentName(pkgName, aliasName)
            runCatching {
                val state = pm.getComponentEnabledSetting(comp)
                val isManifestDefaultEnabled = aliasName == defaultAlias &&
                    state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || isManifestDefaultEnabled) {
                    pm.setComponentEnabledSetting(
                        comp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                    disabledCount++
                    Log.i(TAG, "Disabled alias $aliasName (was state=$state)")
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed disabling $aliasName: ${err.javaClass.simpleName}: ${err.message}")
            }
        }
        Log.i(TAG, "Icon switch complete: enabled=$targetAlias, disabledCount=$disabledCount")
    }
}
