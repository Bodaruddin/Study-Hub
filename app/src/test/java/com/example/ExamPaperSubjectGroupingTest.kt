package com.example

import com.example.data.model.ExamPaper
import com.example.data.model.ExamPaperGrouping
import com.example.data.model.PaperCategory
import com.example.data.model.SubjectItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamPaperSubjectGroupingTest {

    @Test
    fun `previous year papers are strictly separated by subject and class without mixing`() {
        val subjects = listOf(
            SubjectItem(id = "sub_eng_7", classGrade = 7L, name = "English", published = true),
            SubjectItem(id = "sub_math_7", classGrade = 7L, name = "Mathematics", published = true),
            SubjectItem(id = "sub_eng_8", classGrade = 8L, name = "English", published = true)
        )
        val papers = listOf(
            ExamPaper(
                id = "ep_eng_2025",
                classGrade = 7L,
                subjectId = "sub_eng_7",
                subjectName = "English",
                title = "English Annual 2025",
                paperCategory = PaperCategory.PREVIOUS_YEAR.key,
                year = 2025L,
                published = true
            ),
            ExamPaper(
                id = "ep_math_2024",
                classGrade = 7L,
                subjectId = "sub_math_7",
                subjectName = "Mathematics",
                title = "Math Board 2024",
                paperCategory = PaperCategory.PREVIOUS_YEAR.key,
                year = 2024L,
                published = true
            ),
            ExamPaper(
                id = "ep_eng_model",
                classGrade = 7L,
                subjectId = "sub_eng_7",
                subjectName = "English",
                title = "English Model 2026",
                paperCategory = PaperCategory.MODEL_PAPER.key,
                year = 2026L,
                published = true
            ),
            ExamPaper(
                id = "ep_eng_8",
                classGrade = 8L,
                subjectId = "sub_eng_8",
                subjectName = "English",
                title = "Class 8 English 2025",
                paperCategory = PaperCategory.PREVIOUS_YEAR.key,
                year = 2025L,
                published = true
            )
        )

        val class7PrevGroups = ExamPaperGrouping.groupBySubject(
            classGrade = 7L,
            subjects = subjects,
            papers = papers,
            categoryKey = PaperCategory.PREVIOUS_YEAR.key,
            includeEmptySubjects = true,
            publishedOnly = true
        )

        assertEquals(2, class7PrevGroups.size)
        val engGroup = class7PrevGroups.first { it.subject.id == "sub_eng_7" }
        val mathGroup = class7PrevGroups.first { it.subject.id == "sub_math_7" }

        assertEquals(listOf("ep_eng_2025"), engGroup.papers.map { it.id })
        assertEquals(listOf("ep_math_2024"), mathGroup.papers.map { it.id })
    }

    @Test
    fun `newly created admin subject appears as folder even before any papers are uploaded`() {
        val subjects = listOf(
            SubjectItem(id = "sub_bio_10", classGrade = 10L, name = "Biology", published = true)
        )

        val groups = ExamPaperGrouping.groupBySubject(
            classGrade = 10L,
            subjects = subjects,
            papers = emptyList(),
            categoryKey = PaperCategory.PREVIOUS_YEAR.key,
            includeEmptySubjects = true,
            publishedOnly = true
        )

        assertEquals(1, groups.size)
        assertEquals("Biology", groups.first().subject.name)
        assertTrue(groups.first().papers.isEmpty())
    }

    @Test
    fun `unpublished subjects and papers are hidden in student mode but visible in admin mode`() {
        val subjects = listOf(
            SubjectItem(id = "sub_phy_9", classGrade = 9L, name = "Physics", published = true),
            SubjectItem(id = "sub_chem_9", classGrade = 9L, name = "Chemistry", published = false)
        )
        val papers = listOf(
            ExamPaper(
                id = "ep_phy_draft",
                classGrade = 9L,
                subjectId = "sub_phy_9",
                subjectName = "Physics",
                title = "Physics 2025 Draft",
                paperCategory = PaperCategory.PREVIOUS_YEAR.key,
                year = 2025L,
                published = false
            ),
            ExamPaper(
                id = "ep_chem_pub",
                classGrade = 9L,
                subjectId = "sub_chem_9",
                subjectName = "Chemistry",
                title = "Chemistry 2025",
                paperCategory = PaperCategory.PREVIOUS_YEAR.key,
                year = 2025L,
                published = true
            )
        )

        val studentGroups = ExamPaperGrouping.groupBySubject(
            classGrade = 9L,
            subjects = subjects,
            papers = papers,
            categoryKey = PaperCategory.PREVIOUS_YEAR.key,
            includeEmptySubjects = true,
            publishedOnly = true
        )
        // Student sees only Physics folder with 0 published papers; unpublished Chemistry and its papers are excluded
        assertEquals(1, studentGroups.size)
        val physicsStudent = studentGroups.first()
        assertEquals("sub_phy_9", physicsStudent.subject.id)
        assertTrue(physicsStudent.papers.isEmpty())

        val adminGroups = ExamPaperGrouping.groupBySubject(
            classGrade = 9L,
            subjects = subjects,
            papers = papers,
            categoryKey = null,
            includeEmptySubjects = true,
            publishedOnly = false
        )
        assertEquals(2, adminGroups.size)
        assertEquals(listOf("ep_phy_draft"), adminGroups.first { it.subject.id == "sub_phy_9" }.papers.map { it.id })
        assertEquals(listOf("ep_chem_pub"), adminGroups.first { it.subject.id == "sub_chem_9" }.papers.map { it.id })
    }
}
