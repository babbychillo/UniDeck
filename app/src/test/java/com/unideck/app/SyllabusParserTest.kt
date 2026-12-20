package com.unideck.app

import com.unideck.app.domain.SyllabusCodec
import com.unideck.app.domain.SyllabusExamTag
import com.unideck.app.ui.screens.UNIDECK_AI_SYLLABUS_PROMPT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyllabusParserTest {

    @Test
    fun parseRawText_stripsMarkdownFencesAndInvisibleChars() {
        val variants = listOf(
            "```",
            "```text",
            "```plaintext",
            "```markdown"
        )
        for (fence in variants) {
            val input = "\uFEFF\u200B$fence\r\n" +
                "[Module 1] Linear Algebra (Mid-Sem, Quiz I)\r\n" +
                "- Vector spaces\r\n" +
                "- Eigenvalues\u200C\r\n" +
                "\r\n" +
                "[Module 2] Differential Equations (End-Sem, Viva / Lab)\r\n" +
                "- First order ODEs\r\n" +
                "```\u200D"

            val modules = SyllabusCodec.parseRawText(input)
            assertEquals("Expected 2 modules for fence '$fence'", 2, modules.size)
            assertEquals("Linear Algebra", modules[0].title)
            assertEquals(listOf(SyllabusExamTag.MID_SEM, SyllabusExamTag.QUIZ_1), modules[0].examTags)
            assertEquals(listOf("Vector spaces", "Eigenvalues"), modules[0].topics.map { it.text })

            assertEquals("Differential Equations", modules[1].title)
            assertEquals(listOf(SyllabusExamTag.END_SEM, SyllabusExamTag.VIVA_LAB), modules[1].examTags)
            assertEquals(listOf("First order ODEs"), modules[1].topics.map { it.text })
        }
    }

    @Test
    fun parseRawText_unfencedPlainTextPreservesModulesAndAllExamTags() {
        val input = """
            [Module 1] Foundations (Mid-Sem, Quiz II, Assignment)
            - Logic gates
            - Boolean algebra

            [Module 2] Systems (End-Sem, Viva / Lab)
            - Pipelining
            - Cache memory
        """.trimIndent()

        val modules = SyllabusCodec.parseRawText(input)
        assertEquals(2, modules.size)
        assertEquals("Foundations", modules[0].title)
        assertEquals(
            listOf(SyllabusExamTag.MID_SEM, SyllabusExamTag.QUIZ_2, SyllabusExamTag.ASSIGNMENT),
            modules[0].examTags
        )
        assertEquals(listOf("Logic gates", "Boolean algebra"), modules[0].topics.map { it.text })
        assertEquals("Systems", modules[1].title)
        assertEquals(listOf(SyllabusExamTag.END_SEM, SyllabusExamTag.VIVA_LAB), modules[1].examTags)
        assertEquals(listOf("Pipelining", "Cache memory"), modules[1].topics.map { it.text })
    }

    @Test
    fun parseRawText_mixedLeadingAndTrailingCommentaryAroundFence() {
        val input = """
            Sure! Here is the extracted syllabus:

            ```text
            [Module 1] Data Structures (Mid-Sem)
            - Arrays and Linked Lists
            - Stacks and Queues

            [Module 2] Graphs (End-Sem)
            - BFS and DFS
            ```

            Let me know if you'd like me to refine any module!
        """.trimIndent()

        val modules = SyllabusCodec.parseRawText(input)
        assertEquals(2, modules.size)
        assertEquals("Data Structures", modules[0].title)
        assertEquals(listOf("Arrays and Linked Lists", "Stacks and Queues"), modules[0].topics.map { it.text })
        assertEquals("Graphs", modules[1].title)
        assertEquals(listOf("BFS and DFS"), modules[1].topics.map { it.text })
    }

    @Test
    fun parseRawText_trimsLeadingProseWhenNoModuleHeaderAtLineZero() {
        val input = """
            Extracted syllabus below:
            [Module 1] Thermodynamics (Quiz I)
            - First law
            - Enthalpy
        """.trimIndent()

        val modules = SyllabusCodec.parseRawText(input)
        assertEquals(1, modules.size)
        assertEquals("Thermodynamics", modules[0].title)
        assertEquals(listOf(SyllabusExamTag.QUIZ_1), modules[0].examTags)
        assertEquals(listOf("First law", "Enthalpy"), modules[0].topics.map { it.text })
    }

    @Test
    fun aiSyllabusPrompt_usesSingleFencedContractWithoutContradiction() {
        assertFalse(UNIDECK_AI_SYLLABUS_PROMPT.contains("no markdown fences", ignoreCase = true))
        assertTrue(UNIDECK_AI_SYLLABUS_PROMPT.contains("single ```text code block"))
        assertTrue(UNIDECK_AI_SYLLABUS_PROMPT.contains("NO text before or after it"))
        assertTrue(UNIDECK_AI_SYLLABUS_PROMPT.contains("Preserve exact module numbering"))
        assertTrue(UNIDECK_AI_SYLLABUS_PROMPT.contains("Do not invent topics"))
        assertTrue(UNIDECK_AI_SYLLABUS_PROMPT.contains("omit empty/filler lines"))
    }
}
