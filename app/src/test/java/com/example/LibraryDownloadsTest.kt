package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CachedDownloadEntity
import com.example.data.local.CachedExamPaperEntity
import com.example.data.local.CachedMaterialEntity
import com.example.data.local.StudyHubDatabase
import com.example.data.model.DownloadRecord
import com.example.data.model.ExamPaper
import com.example.data.model.LibraryDownloadsHelper
import com.example.data.model.StudyMaterial
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LibraryDownloadsTest {

    @Test
    fun `mergeVisibleDownloads includes downloaded exam papers and materials without duplicates`() {
        val visibleMaterial = StudyMaterial(
            id = "mat_1",
            classGrade = 7L,
            subjectId = "sub_sci",
            subjectName = "Science",
            title = "Acids & Bases Notes",
            fileSizeLabel = "1.2 MB",
            published = true
        )
        val visiblePaper = ExamPaper(
            id = "paper_eng_1",
            classGrade = 7L,
            subjectId = "sub_eng",
            subjectName = "English",
            title = "English",
            fileSizeLabel = "PDF • 864 KB",
            published = true
        )
        val hiddenPaper = ExamPaper(
            id = "paper_deleted",
            classGrade = 7L,
            subjectId = "sub_eng",
            subjectName = "English",
            title = "Removed Paper",
            fileSizeLabel = "PDF • 500 KB",
            published = true
        )

        val persistedDownloads = listOf(
            DownloadRecord(
                id = "dl_mat_1",
                materialId = "mat_1",
                title = "Old Title",
                subjectName = "Science",
                classGrade = 7L,
                fileSizeLabel = "1.2 MB"
            ),
            DownloadRecord(
                id = "dl_paper_deleted",
                materialId = hiddenPaper.id,
                title = hiddenPaper.title,
                subjectName = hiddenPaper.subjectName,
                classGrade = 7L,
                fileSizeLabel = hiddenPaper.fileSizeLabel
            )
        )

        val merged = LibraryDownloadsHelper.mergeVisibleDownloads(
            downloads = persistedDownloads,
            visibleMaterials = listOf(visibleMaterial),
            downloadedMaterialIds = setOf("mat_1"),
            visibleExamPapers = listOf(visiblePaper),
            downloadedPaperIds = setOf("paper_eng_1")
        )

        assertEquals(listOf("mat_1", "paper_eng_1"), merged.map { it.materialId })
        assertEquals("Acids & Bases Notes", merged[0].title)
        assertEquals("English", merged[1].title)
        assertEquals("PDF • 864 KB", merged[1].fileSizeLabel)
    }

    @Test
    fun `replaceUserDownloads restores both material and exam paper offline flags`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, StudyHubDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.studyHubDao()
        val uid = "student_test"

        try {
            dao.upsertMaterials(
                listOf(
                    CachedMaterialEntity(
                        id = "mat_1",
                        classGrade = 7L,
                        subjectId = "sub_1",
                        subjectName = "Science",
                        chapterId = "ch_1",
                        chapterTitle = "Ch 1",
                        title = "Science Notes",
                        description = "",
                        materialType = "short_notes",
                        contentMarkdown = "",
                        fileSizeLabel = "1.0 MB",
                        tagsCsv = "",
                        important = false,
                        premiumOnly = false,
                        published = true,
                        downloadedOffline = false
                    )
                )
            )
            dao.upsertExamPapers(
                listOf(
                    CachedExamPaperEntity(
                        id = "paper_eng_1",
                        classGrade = 7L,
                        subjectId = "sub_eng",
                        subjectName = "English",
                        title = "English PYQ",
                        paperCategory = "previous_year",
                        year = 2025L,
                        fileSizeLabel = "PDF • 864 KB",
                        contentText = "",
                        published = true,
                        downloadedOffline = false
                    )
                )
            )

            dao.replaceUserDownloads(
                uid,
                listOf(
                    CachedDownloadEntity("dl_mat_1", uid, "mat_1", "Science Notes", "Science", 7L, "1.0 MB", 100L),
                    CachedDownloadEntity("dl_paper_eng_1", uid, "paper_eng_1", "English PYQ", "English", 7L, "PDF • 864 KB", 200L)
                )
            )

            val downloads = dao.observeDownloads(uid).first()
            assertEquals(2, downloads.size)
            assertTrue(dao.observeAllMaterials().first().first { it.id == "mat_1" }.downloadedOffline)
            assertTrue(dao.observeAllExamPapers().first().first { it.id == "paper_eng_1" }.downloadedOffline)

            dao.replaceUserDownloads(uid, emptyList())
            assertTrue(dao.observeDownloads(uid).first().isEmpty())
            assertFalse(dao.observeAllMaterials().first().first { it.id == "mat_1" }.downloadedOffline)
            assertFalse(dao.observeAllExamPapers().first().first { it.id == "paper_eng_1" }.downloadedOffline)
        } finally {
            db.close()
        }
    }
}
