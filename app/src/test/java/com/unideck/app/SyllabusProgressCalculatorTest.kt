package com.unideck.app

import com.unideck.app.domain.SyllabusCodec
import com.unideck.app.domain.SyllabusExamTag
import com.unideck.app.domain.SyllabusMasteryState
import com.unideck.app.domain.SyllabusModule
import com.unideck.app.domain.SyllabusProgressCalculator
import com.unideck.app.domain.SyllabusProgressMode
import com.unideck.app.domain.SyllabusTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyllabusProgressCalculatorTest {

    private fun module(
        id: String,
        completed: Int,
        total: Int,
        tags: List<SyllabusExamTag> = emptyList()
    ): SyllabusModule {
        val topics = List(total) { index ->
            SyllabusTopic(
                id = "${id}_t$index",
                text = "Topic $index",
                masteryState = if (index < completed) {
                    SyllabusMasteryState.MASTERED
                } else {
                    SyllabusMasteryState.NOT_STARTED
                }
            )
        }
        return SyllabusModule(
            id = id,
            title = "Module $id",
            examTags = tags,
            topics = topics
        )
    }

    @Test
    fun equalModule_fullAndEmptyModules_yieldExpectedPercentages() {
        val m1FullM5Empty = listOf(
            module("1", completed = 15, total = 15),
            module("5", completed = 0, total = 6)
        )
        val res1 = SyllabusProgressCalculator.calculate(m1FullM5Empty, SyllabusProgressMode.EQUAL_MODULE)
        assertEquals(50, res1.percent)
        assertEquals(0.5f, res1.fraction, 0.0001f)
        assertFalse(res1.isComplete)
        assertEquals(1, res1.completedModules)
        assertEquals(2, res1.totalModules)

        val m1EmptyM5Full = listOf(
            module("1", completed = 0, total = 15),
            module("5", completed = 6, total = 6)
        )
        val res2 = SyllabusProgressCalculator.calculate(m1EmptyM5Full, SyllabusProgressMode.EQUAL_MODULE)
        assertEquals(50, res2.percent)
        assertEquals(0.5f, res2.fraction, 0.0001f)
        assertFalse(res2.isComplete)
        assertEquals(1, res2.completedModules)
        assertEquals(2, res2.totalModules)

        val bothFull = listOf(
            module("1", completed = 15, total = 15),
            module("5", completed = 6, total = 6)
        )
        val res3 = SyllabusProgressCalculator.calculate(bothFull, SyllabusProgressMode.EQUAL_MODULE)
        assertEquals(100, res3.percent)
        assertEquals(1f, res3.fraction, 0.0001f)
        assertTrue(res3.isComplete)
        assertEquals(2, res3.completedModules)
        assertEquals(2, res3.totalModules)
    }

    @Test
    fun equalModule_partialProgress_returns48Percent() {
        val modules = listOf(
            module("1", completed = 7, total = 15),
            module("5", completed = 3, total = 6)
        )
        val result = SyllabusProgressCalculator.calculate(modules, SyllabusProgressMode.EQUAL_MODULE)
        assertEquals(48, result.percent)
        assertFalse(result.isComplete)
        assertEquals(0, result.completedModules)
        assertEquals(2, result.totalModules)
    }

    @Test
    fun topicCount_fullAndEmptyModules_returns71Percent() {
        val modules = listOf(
            module("1", completed = 15, total = 15),
            module("5", completed = 0, total = 6)
        )
        val result = SyllabusProgressCalculator.calculate(modules, SyllabusProgressMode.TOPIC_COUNT)
        assertEquals(71, result.percent)
        assertEquals(15f / 21f, result.fraction, 0.0001f)
        assertFalse(result.isComplete)
        assertEquals(15, result.completedTopics)
        assertEquals(21, result.totalTopics)
    }

    @Test
    fun emptyModuleGuard_ignoresZeroTopicModulesWithoutNaN() {
        val mixed = listOf(
            module("1", completed = 5, total = 5),
            module("empty", completed = 0, total = 0),
            module("2", completed = 0, total = 10)
        )
        val mixedResult = SyllabusProgressCalculator.calculate(mixed, SyllabusProgressMode.EQUAL_MODULE)
        assertFalse(mixedResult.fraction.isNaN())
        assertEquals(50, mixedResult.percent)
        assertEquals(1, mixedResult.completedModules)
        assertEquals(2, mixedResult.totalModules)
        assertFalse(mixedResult.isComplete)

        val allEmpty = listOf(
            module("e1", completed = 0, total = 0),
            module("e2", completed = 0, total = 0)
        )
        val allEmptyResult = SyllabusProgressCalculator.calculate(allEmpty, SyllabusProgressMode.EQUAL_MODULE)
        assertFalse(allEmptyResult.fraction.isNaN())
        assertEquals(0, allEmptyResult.percent)
        assertEquals(0f, allEmptyResult.fraction, 0.0001f)
        assertEquals(0, allEmptyResult.totalModules)
        assertFalse(allEmptyResult.isComplete)
        assertNull(SyllabusCodec.computeReadinessPercent(allEmpty))
    }

    @Test
    fun roundingGuard_capsIncompleteProgressAt99Percent() {
        // 199/200 = 99.5%, rounds to 100%, must be capped to 99 with isComplete = false
        val modules = listOf(
            module("1", completed = 199, total = 200)
        )
        val equalRes = SyllabusProgressCalculator.calculate(modules, SyllabusProgressMode.EQUAL_MODULE)
        assertEquals(99, equalRes.percent)
        assertFalse(equalRes.isComplete)

        val topicRes = SyllabusProgressCalculator.calculate(modules, SyllabusProgressMode.TOPIC_COUNT)
        assertEquals(99, topicRes.percent)
        assertFalse(topicRes.isComplete)
    }

    @Test
    fun examFilterSubset_calculatesOnlyOverMatchingModules() {
        val modules = listOf(
            module("1", completed = 4, total = 4, tags = listOf(SyllabusExamTag.MID_SEM)),
            module("2", completed = 2, total = 4, tags = listOf(SyllabusExamTag.MID_SEM, SyllabusExamTag.QUIZ_1)),
            module("3", completed = 0, total = 10, tags = listOf(SyllabusExamTag.END_SEM))
        )

        val midSem = SyllabusProgressCalculator.calculateForScope(
            modules = modules,
            examTag = SyllabusExamTag.MID_SEM,
            mode = SyllabusProgressMode.EQUAL_MODULE
        )
        assertEquals(75, midSem.percent)
        assertEquals(1, midSem.completedModules)
        assertEquals(2, midSem.totalModules)
        assertFalse(midSem.isComplete)

        val endSem = SyllabusProgressCalculator.calculateForScope(
            modules = modules,
            examTag = SyllabusExamTag.END_SEM,
            mode = SyllabusProgressMode.EQUAL_MODULE
        )
        assertEquals(0, endSem.percent)
        assertEquals(0, endSem.completedModules)
        assertEquals(1, endSem.totalModules)
        assertFalse(endSem.isComplete)

        val quiz2 = SyllabusProgressCalculator.calculateForScope(
            modules = modules,
            examTag = SyllabusExamTag.QUIZ_2,
            mode = SyllabusProgressMode.EQUAL_MODULE
        )
        assertEquals(0, quiz2.percent)
        assertEquals(0, quiz2.totalModules)
        assertFalse(quiz2.isComplete)
    }
}
