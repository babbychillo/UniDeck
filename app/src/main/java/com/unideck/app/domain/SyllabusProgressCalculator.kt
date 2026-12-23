package com.unideck.app.domain

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
enum class SyllabusProgressMode {
    EQUAL_MODULE,
    TOPIC_COUNT;

    companion object {
        fun fromStorage(raw: String?): SyllabusProgressMode {
            if (raw.isNullOrBlank()) return EQUAL_MODULE
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
                ?: EQUAL_MODULE
        }
    }
}

@Immutable
data class SyllabusProgressResult(
    val fraction: Float,
    val percent: Int,
    val isComplete: Boolean,
    val completedModules: Int,
    val totalModules: Int,
    val completedTopics: Int,
    val totalTopics: Int
)

object SyllabusProgressCalculator {

    fun calculate(
        modules: List<SyllabusModule>,
        mode: SyllabusProgressMode = SyllabusProgressMode.EQUAL_MODULE
    ): SyllabusProgressResult {
        val nonEmptyModules = modules.filter { it.topics.isNotEmpty() }
        if (nonEmptyModules.isEmpty()) {
            return SyllabusProgressResult(
                fraction = 0f,
                percent = 0,
                isComplete = false,
                completedModules = 0,
                totalModules = 0,
                completedTopics = 0,
                totalTopics = 0
            )
        }

        var completedModules = 0
        var completedTopics = 0
        var totalTopics = 0
        var equalWeightSum = 0.0

        for (module in nonEmptyModules) {
            val moduleTotal = module.topics.size
            val moduleCompleted = module.topics.count { it.masteryState == SyllabusMasteryState.MASTERED }
            totalTopics += moduleTotal
            completedTopics += moduleCompleted
            if (moduleCompleted == moduleTotal) {
                completedModules += 1
            }
            equalWeightSum += moduleCompleted.toDouble() / moduleTotal.toDouble()
        }

        val totalModules = nonEmptyModules.size
        val isComplete = completedModules == totalModules
        val rawFraction = when (mode) {
            SyllabusProgressMode.EQUAL_MODULE -> equalWeightSum / totalModules.toDouble()
            SyllabusProgressMode.TOPIC_COUNT -> completedTopics.toDouble() / totalTopics.toDouble()
        }
        val clampedFraction = rawFraction.coerceIn(0.0, 1.0)
        val roundedPercent = (clampedFraction * 100.0).roundToInt().coerceIn(0, 100)
        val displayPercent = if (!isComplete && roundedPercent >= 100) 99 else roundedPercent

        return SyllabusProgressResult(
            fraction = clampedFraction.toFloat(),
            percent = displayPercent,
            isComplete = isComplete,
            completedModules = completedModules,
            totalModules = totalModules,
            completedTopics = completedTopics,
            totalTopics = totalTopics
        )
    }

    fun calculateForScope(
        modules: List<SyllabusModule>,
        examTag: SyllabusExamTag?,
        mode: SyllabusProgressMode = SyllabusProgressMode.EQUAL_MODULE
    ): SyllabusProgressResult {
        val scoped = if (examTag == null) {
            modules
        } else {
            modules.filter { examTag in it.examTags }
        }
        return calculate(scoped, mode)
    }
}
