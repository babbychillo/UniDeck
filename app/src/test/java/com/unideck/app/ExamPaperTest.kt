package com.unideck.app

import com.unideck.app.backup.BackupManager
import com.unideck.app.backup.PendingBackupImport
import com.unideck.app.data.local.CourseEntity
import com.unideck.app.data.local.ExamPaperEntity
import com.unideck.app.data.local.scoreForComponent
import com.unideck.app.data.local.withUpdatedComponentScore
import com.unideck.app.data.prefs.GradeCutoffs
import com.unideck.app.domain.AcademicCalculator
import com.unideck.app.domain.ExamPaperCategory
import com.unideck.app.domain.ExamPaperCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamPaperTest {

    @Test
    fun parser_handlesFencesBomSubPartsOrChoicesAndMissingMarks() {
        val fenced = "\uFEFF\u200B```text\n" +
            "[Exam] Mid-Sem 2026 | Max: 25\n" +
            "[Q1 | 5] Explain the difference between stack and heap memory.\n" +
            "[Q2 | 5] Answer any one:\n" +
            "- (a) Derive the time complexity of Merge Sort. | 5\n" +
            "- (b) OR: Explain Red-Black tree balancing rules. | 5\n" +
            "[Q3 | 10] Database Normalization:\n" +
            "- (a) Define 1NF, 2NF, and 3NF with examples. | 6\n" +
            "- (b) Convert the given relation to BCNF. | 4\n" +
            "[Q4 | 5] Bonus conceptual question without part marks:\n" +
            "- (a) Short note on indexing.\n" +
            "```"

        val parsed = ExamPaperCodec.parse(fenced).getOrThrow()
        assertEquals("Mid-Sem 2026", parsed.title)
        assertEquals(25f, parsed.maxMarks, 0.01f)
        assertEquals("2026", parsed.year)
        assertEquals(ExamPaperCategory.MID_SEM, parsed.category)
        assertEquals(4, parsed.questions.size)

        // OR question detection
        val q2 = parsed.questions[1]
        assertTrue(q2.isOrQuestion())
        assertEquals(2, q2.parts.size)
        assertTrue(q2.parts.all { it.isOrChoice })

        // Standard sub-parts
        val q3 = parsed.questions[2]
        assertFalse(q3.isOrQuestion())
        assertEquals(6f, q3.parts[0].maxMarks, 0.01f)
        assertEquals(4f, q3.parts[1].maxMarks, 0.01f)

        // Missing marks default to 0
        val q4 = parsed.questions[3]
        assertEquals(0f, q4.parts[0].maxMarks, 0.01f)

        // Unfenced variant also parses cleanly
        val unfenced = "[Exam] Quiz I 2026 | Max: 10\n[Q1 | 10] Prove correctness of Dijkstra."
        val parsedUnfenced = ExamPaperCodec.parse(unfenced).getOrThrow()
        assertEquals(ExamPaperCategory.QUIZ_1, parsedUnfenced.category)
        assertEquals(1, parsedUnfenced.questions.size)
    }

    @Test
    fun expectedMarks_clampsValuesAndTakesBestBranchForOrQuestions() {
        val raw = """
            [Exam] Mid-Sem 2026 | Max: 20
            [Q1 | 5] Short answer.
            [Q2 | 5] Answer any one:
            - (a) Option A. | 5
            - (b) OR: Option B. | 5
            [Q3 | 10] Two parts:
            - (a) Part A. | 6
            - (b) Part B. | 4
        """.trimIndent()
        val parsed = ExamPaperCodec.parse(raw).getOrThrow()

        // Clamp negative and over-max inputs
        assertEquals(0f, ExamPaperCodec.clampMarks("-2", 5f)!!, 0.01f)
        assertEquals(5f, ExamPaperCodec.clampMarks("9", 5f)!!, 0.01f)
        assertEquals(3.5f, ExamPaperCodec.clampMarks("3.5", 5f)!!, 0.01f)

        // Score both OR branches (3 and 4.5): only 4.5 should count, NOT 7.5!
        val scored = parsed.copy(
            questions = listOf(
                parsed.questions[0].copy(expectedMarks = 4f),
                parsed.questions[1].copy(
                    parts = listOf(
                        parsed.questions[1].parts[0].copy(expectedMarks = 3f),
                        parsed.questions[1].parts[1].copy(expectedMarks = 4.5f)
                    )
                ),
                parsed.questions[2].copy(
                    parts = listOf(
                        parsed.questions[2].parts[0].copy(expectedMarks = 5.5f),
                        parsed.questions[2].parts[1].copy(expectedMarks = 3f)
                    )
                )
            )
        )
        // 4 + max(3, 4.5) + (5.5 + 3) = 17.0
        assertEquals(17f, scored.computeEstimatedMarks(), 0.01f)
        assertTrue(scored.hasAnyExpectedMarks())
    }

    @Test
    fun ghostEstimate_isExcludedFromSgpaUntilExplicitlyApplied() {
        val course = CourseEntity(
            id = 1L,
            semesterId = 1L,
            code = "CS301",
            name = "OS",
            credits = 4.0,
            endSem = 35f
        )
        val cutoffs = GradeCutoffs()
        val baselineSgpa = AcademicCalculator.computeSgpa(listOf(course), cutoffs)

        // Parsed paper holds an estimate of 24/25 for Mid-Sem
        val paper = ExamPaperEntity(
            id = 1L,
            courseId = course.id,
            semesterId = course.semesterId,
            title = "Mid-Sem 2026",
            category = ExamPaperCategory.MID_SEM.name,
            maxMarks = 25f,
            contentJson = ExamPaperCodec.encode(
                ExamPaperCodec.parse("[Exam] Mid-Sem 2026 | Max: 25\n[Q1 | 25] Full paper.")
                    .getOrThrow()
                    .let { p -> p.copy(questions = listOf(p.questions[0].copy(expectedMarks = 24f))) }
            )
        )
        // Course has NO actual Mid-Sem score entered yet -> SGPA stays untouched!
        assertEquals(0f, course.scoreForComponent("mid_sem"), 0.01f)
        assertEquals(baselineSgpa, AcademicCalculator.computeSgpa(listOf(course), cutoffs), 0.0001)

        // Explicit Apply copies estimate into official Mid-Sem score -> SGPA updates!
        val estimate = ExamPaperCodec.decode(paper.contentJson)!!.computeEstimatedMarks()
        val appliedCourse = course.withUpdatedComponentScore("mid_sem", estimate)
        assertEquals(24f, appliedCourse.scoreForComponent("mid_sem"), 0.01f)
        assertTrue(AcademicCalculator.computeSgpa(listOf(appliedCourse), cutoffs) > baselineSgpa)
    }

    @Test
    fun backupJson_withoutExamPapers_importsCleanlyWithEmptyDefault() {
        val legacyBackupJson = """
            {
              "version": 6,
              "semesters": [{ "id": 1, "name": "Sem 1", "isCurrent": true }],
              "courses": [{ "id": 10, "semesterId": 1, "code": "CS101", "name": "Intro" }],
              "schedules": [],
              "attendanceLogs": [],
              "preferences": {}
            }
        """.trimIndent()
        val parsed = BackupManager.parseAndValidateImportJson(legacyBackupJson).getOrThrow()
        assertTrue(parsed is PendingBackupImport.FullBackup)
        val full = parsed as PendingBackupImport.FullBackup
        assertTrue(full.payload.examPapers.isEmpty())
    }

    @Test
    fun suggestCategory_usesTotalMarksAndComponentWeights_withoutMutatingSelection() {
        val componentMaxMarks = mapOf(
            ExamPaperCategory.MID_SEM to 25f,
            ExamPaperCategory.END_SEM to 50f,
            ExamPaperCategory.QUIZ_1 to 10f
        )

        // 50-mark paper with neutral title suggests End-Sem from configured components
        val fiftyMarkPaper = ExamPaperCodec.parse(
            """
            [Exam] Theory Paper 2026 | Max: 50
            [Q1 | 25] Part A.
            [Q2 | 25] Part B.
            """.trimIndent(),
            fallbackCategory = ExamPaperCategory.OTHER
        ).getOrThrow()
        assertEquals(50f, fiftyMarkPaper.resolvedMaxMarks(), 0.01f)
        // Must NOT auto-mutate the paper's category
        assertEquals(ExamPaperCategory.OTHER, fiftyMarkPaper.category)
        assertEquals(
            ExamPaperCategory.END_SEM,
            ExamPaperCodec.suggestCategory(fiftyMarkPaper, componentMaxMarks)
        )

        // Missing header max falls back to sum of question max marks (15 + 10 = 25 -> Mid-Sem)
        val sumFallbackPaper = ExamPaperCodec.parse(
            """
            [Exam] Spring Exam 2026
            [Q1 | 15] Question one.
            [Q2 | 10] Question two.
            """.trimIndent(),
            fallbackCategory = ExamPaperCategory.OTHER
        ).getOrThrow()
        assertEquals(25f, sumFallbackPaper.resolvedMaxMarks(), 0.01f)
        assertEquals(
            ExamPaperCategory.MID_SEM,
            ExamPaperCodec.suggestCategory(sumFallbackPaper, componentMaxMarks)
        )

        // No component map -> falls back to standard weight range (10 marks -> Quiz I)
        val tenMarkPaper = ExamPaperCodec.parse(
            "[Exam] Surprise Test | Max: 10\n[Q1 | 10] Problem.",
            fallbackCategory = ExamPaperCategory.OTHER
        ).getOrThrow()
        assertEquals(
            ExamPaperCategory.QUIZ_1,
            ExamPaperCodec.suggestCategory(tenMarkPaper, emptyMap())
        )
    }

    @Test
    fun caseStudyBlock_parsesAndRoundTripsThroughJsonAndRawText() {
        val raw = """
            [Exam] End-Sem 2026 | Max: 25
            [Q1 | 15] Case Study
            [Case] Apex Motors saw a 22% drop in Q3 dealer retention after shifting to direct online booking.
            - (a) Identify the core channel conflict. | 7
            - (b) Recommend a two-step recovery plan. | 8
            [Q2 | 10]
            Case: Secondary short case passage.
            - (a) Summarize the risk. | 10
        """.trimIndent()

        val parsed = ExamPaperCodec.parse(raw).getOrThrow()
        assertEquals(2, parsed.questions.size)
        assertEquals(
            "Apex Motors saw a 22% drop in Q3 dealer retention after shifting to direct online booking.",
            parsed.questions[0].caseText
        )
        assertEquals("Secondary short case passage.", parsed.questions[1].caseText)

        // JSON round-trip preserves caseText
        val encoded = ExamPaperCodec.encode(parsed)
        val decoded = ExamPaperCodec.decode(encoded)!!
        assertEquals(parsed.questions[0].caseText, decoded.questions[0].caseText)
        assertEquals(parsed.questions[1].caseText, decoded.questions[1].caseText)

        // Raw-text re-serialization + re-parse preserves caseText and blank main prompt
        val reserialized = ExamPaperCodec.serializeToRawText(decoded)
        val reparsed = ExamPaperCodec.parse(reserialized).getOrThrow()
        assertEquals(parsed.questions[0].caseText, reparsed.questions[0].caseText)
        assertEquals("", reparsed.questions[1].text)
        assertEquals(parsed.questions[1].caseText, reparsed.questions[1].caseText)
    }

    @Test
    fun blankMainPrompt_staysBlankWithoutInventingTopicTitle() {
        val raw = """
            [Exam] End-Sem 2026 | Max: 10
            [Q1 | 10]
            - (a) Explain stack vs heap. | 5
            - (b) Derive Merge Sort complexity. | 5
        """.trimIndent()

        val parsed = ExamPaperCodec.parse(raw).getOrThrow()
        assertEquals(1, parsed.questions.size)
        assertEquals("", parsed.questions[0].text)
        assertEquals(2, parsed.questions[0].parts.size)
        val serialized = ExamPaperCodec.serializeToRawText(parsed)
        assertTrue(serialized.contains("[Q1 | 10]\n- (a)"))
    }

    @Test
    fun autoApplyCategory_appliesDetectedTagWithoutOverridingManualEdit() {
        val componentMaxMarks = mapOf(
            ExamPaperCategory.MID_SEM to 25f,
            ExamPaperCategory.END_SEM to 50f
        )
        val paper = ExamPaperCodec.parse(
            "[Exam] Theory Paper 2026 | Max: 50\n[Q1 | 50] Full exam."
        ).getOrThrow()

        // No manual override -> auto-applies End-Sem
        assertEquals(
            ExamPaperCategory.END_SEM,
            ExamPaperCodec.resolveCategoryWithAutoApply(paper, componentMaxMarks, manualCategory = null)
        )
        // Manual override -> keeps user's chosen tag
        assertEquals(
            ExamPaperCategory.ASSIGNMENT,
            ExamPaperCodec.resolveCategoryWithAutoApply(paper, componentMaxMarks, manualCategory = ExamPaperCategory.ASSIGNMENT)
        )
    }

    @Test
    fun preserveExpectedMarks_keepsMatchingScoresAndClampsToUpdatedMax() {
        val original = ExamPaperCodec.parse(
            """
            [Exam] Mid-Sem 2026 | Max: 25
            [Q1 | 10] Explain paging.
            [Q2 | 15]
            - (a) Define BCNF. | 7
            - (b) Normalize schema. | 8
            """.trimIndent()
        ).getOrThrow().let { p ->
            p.copy(
                questions = listOf(
                    p.questions[0].copy(expectedMarks = 9f),
                    p.questions[1].copy(
                        parts = listOf(
                            p.questions[1].parts[0].copy(expectedMarks = 6.5f),
                            p.questions[1].parts[1].copy(expectedMarks = 7f)
                        )
                    )
                )
            )
        }

        // Edit lowers Q1 max to 6, Q2(a) max to 5, drops Q2(b), adds Q3
        val edited = ExamPaperCodec.parse(
            """
            [Exam] Mid-Sem 2026 | Max: 20
            [Q1 | 6] Explain demand paging.
            [Q2 | 5]
            - (a) Define BCNF with example. | 5
            [Q3 | 9] New question.
            """.trimIndent()
        ).getOrThrow()

        val merged = ExamPaperCodec.preserveExpectedMarks(original, edited)
        // Q1 preserved and clamped from 9 -> 6
        assertEquals(6f, merged.questions[0].expectedMarks!!, 0.01f)
        // Q2(a) preserved and clamped from 6.5 -> 5
        assertEquals(5f, merged.questions[1].parts[0].expectedMarks!!, 0.01f)
        // New Q3 has no expected mark
        assertEquals(null, merged.questions[2].expectedMarks)
    }
}
