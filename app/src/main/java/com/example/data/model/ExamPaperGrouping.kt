package com.example.data.model

data class SubjectPaperGroup(
    val subject: SubjectItem,
    val papers: List<ExamPaper>,
    val allCategoryCount: Int = papers.size
)

object ExamPaperGrouping {

    fun matchPaperToSubject(paper: ExamPaper, subject: SubjectItem, allClassSubjects: List<SubjectItem>): Boolean {
        if (paper.classGrade != subject.classGrade) return false
        if (paper.subjectId.isNotBlank() && paper.subjectId == subject.id) return true
        val pointsToAnotherSubject = paper.subjectId.isNotBlank() &&
            allClassSubjects.any { it.id == paper.subjectId && it.id != subject.id }
        if (pointsToAnotherSubject) return false
        return paper.subjectName.trim().equals(subject.name.trim(), ignoreCase = true)
    }

    fun groupBySubject(
        classGrade: Long,
        subjects: List<SubjectItem>,
        papers: List<ExamPaper>,
        categoryKey: String? = null,
        includeEmptySubjects: Boolean = true,
        publishedOnly: Boolean = false
    ): List<SubjectPaperGroup> {
        val classSubjects = subjects.filter { s ->
            s.classGrade == classGrade && (!publishedOnly || s.published)
        }
        val classPapers = papers.filter { p ->
            p.classGrade == classGrade && (!publishedOnly || p.published)
        }
        val categoryPapers = if (categoryKey == null) {
            classPapers
        } else {
            classPapers.filter { PaperCategory.fromKey(it.paperCategory).key == categoryKey }
        }

        val assignedPaperIds = HashSet<String>()
        val groups = ArrayList<SubjectPaperGroup>()

        classSubjects.forEach { subj ->
            val allForSubject = classPapers.filter { p ->
                matchPaperToSubject(p, subj, classSubjects)
            }
            val inCategory = categoryPapers
                .filter { p -> matchPaperToSubject(p, subj, classSubjects) }
                .sortedWith(compareByDescending<ExamPaper> { it.year }.thenBy { it.title.lowercase() })
            inCategory.forEach { assignedPaperIds.add(it.id) }
            if (includeEmptySubjects || inCategory.isNotEmpty()) {
                groups.add(
                    SubjectPaperGroup(
                        subject = subj,
                        papers = inCategory,
                        allCategoryCount = allForSubject.size
                    )
                )
            }
        }

        val unpublishedSubjects = if (publishedOnly) {
            subjects.filter { it.classGrade == classGrade && !it.published }
        } else {
            emptyList()
        }

        // Preserve any legacy/orphan papers whose subject hasn't been explicitly created yet
        val orphanBySubjectName = categoryPapers
            .filter { p ->
                p.id !in assignedPaperIds &&
                    unpublishedSubjects.none { unpub ->
                        p.subjectId == unpub.id ||
                            p.subjectName.trim().equals(unpub.name.trim(), ignoreCase = true)
                    }
            }
            .groupBy { it.subjectName.trim().ifBlank { "General" }.lowercase() }

        orphanBySubjectName.values.forEach { orphanList ->
            val sample = orphanList.first()
            val displayName = sample.subjectName.trim().ifBlank { "General" }
            val syntheticSubject = SubjectItem(
                id = sample.subjectId.ifBlank { "sub_${displayName.lowercase().replace(" ", "_")}_$classGrade" },
                classGrade = classGrade,
                name = displayName,
                subtitle = "Question Papers",
                iconKey = "book",
                colorKey = "purple",
                published = true
            )
            val allForOrphan = classPapers.count { p ->
                p.subjectName.trim().ifBlank { "General" }.equals(displayName, ignoreCase = true)
            }
            groups.add(
                SubjectPaperGroup(
                    subject = syntheticSubject,
                    papers = orphanList.sortedWith(compareByDescending<ExamPaper> { it.year }.thenBy { it.title.lowercase() }),
                    allCategoryCount = allForOrphan
                )
            )
        }

        return groups.sortedBy { it.subject.name.lowercase() }
    }
}
