package com.example.data.repository

import com.example.data.local.entities.QuestionPaperEntity

/** Creates a saved file record without inventing content analysis that has not run. */
internal fun createUploadedQuestionPaper(
    id: String,
    fileName: String,
    subject: String,
    examType: String,
    academicYear: String,
    department: String,
    semester: String,
    fileType: String,
    fileSizeFormatted: String,
    storagePath: String,
    uploadDate: Long
): QuestionPaperEntity = QuestionPaperEntity(
    id = id,
    fileName = fileName,
    subject = subject,
    examType = examType,
    academicYear = academicYear,
    department = department,
    semester = semester,
    fileType = fileType,
    fileSizeFormatted = fileSizeFormatted,
    storagePath = storagePath,
    uploadDate = uploadDate,
    isBookmarked = false,
    isDownloaded = true
)
