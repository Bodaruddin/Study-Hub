package com.example.data.model

object LibraryDownloadsHelper {

    fun mergeVisibleDownloads(
        downloads: List<DownloadRecord>,
        visibleMaterials: List<StudyMaterial>,
        downloadedMaterialIds: Set<String>,
        visibleExamPapers: List<ExamPaper>,
        downloadedPaperIds: Set<String>
    ): List<DownloadRecord> {
        val materialById = visibleMaterials.associateBy { it.id }
        val paperById = visibleExamPapers.associateBy { it.id }
        val seenIds = HashSet<String>()
        val merged = ArrayList<DownloadRecord>()

        downloads.forEach { dl ->
            val mat = materialById[dl.materialId]
            val paper = paperById[dl.materialId]
            if ((mat != null || paper != null) && seenIds.add(dl.materialId)) {
                val resolved = when {
                    mat != null -> dl.copy(
                        title = mat.title,
                        subjectName = mat.subjectName,
                        classGrade = mat.classGrade,
                        fileSizeLabel = mat.fileSizeLabel
                    )
                    paper != null -> dl.copy(
                        title = paper.title,
                        subjectName = paper.subjectName,
                        classGrade = paper.classGrade,
                        fileSizeLabel = paper.fileSizeLabel
                    )
                    else -> dl
                }
                merged.add(resolved)
            }
        }

        visibleMaterials.forEach { mat ->
            if (mat.id in downloadedMaterialIds && seenIds.add(mat.id)) {
                merged.add(
                    DownloadRecord(
                        id = "dl_${mat.id}",
                        materialId = mat.id,
                        title = mat.title,
                        subjectName = mat.subjectName,
                        classGrade = mat.classGrade,
                        fileSizeLabel = mat.fileSizeLabel
                    )
                )
            }
        }

        visibleExamPapers.forEach { paper ->
            if (paper.id in downloadedPaperIds && seenIds.add(paper.id)) {
                merged.add(
                    DownloadRecord(
                        id = "dl_${paper.id}",
                        materialId = paper.id,
                        title = paper.title,
                        subjectName = paper.subjectName,
                        classGrade = paper.classGrade,
                        fileSizeLabel = paper.fileSizeLabel
                    )
                )
            }
        }

        return merged
    }
}
