package com.example

import com.example.data.AiTeacherRepository
import com.example.data.CbseCatalog
import com.example.model.CbseSubject
import com.example.model.ChatAttachment
import com.example.model.InAppNotification
import com.example.model.NotificationCategory
import com.example.model.StudentLearningMemory
import com.example.model.TimetableSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyFeaturesTest {

    @Test
    fun `casual greeting detection distinguishes greetings from chapter questions`() {
        assertTrue(AiTeacherRepository.isCasualGreeting("Hi"))
        assertTrue(AiTeacherRepository.isCasualGreeting("Hello!"))
        assertTrue(AiTeacherRepository.isCasualGreeting("Hey"))
        assertTrue(AiTeacherRepository.isCasualGreeting("Good morning"))
        assertTrue(AiTeacherRepository.isCasualGreeting("How are you?"))

        assertFalse(AiTeacherRepository.isCasualGreeting("Explain this chapter."))
        assertFalse(AiTeacherRepository.isCasualGreeting("What is Ohm's Law?"))
        assertFalse(AiTeacherRepository.isCasualGreeting("Hi, can you solve quadratic equations?"))
    }

    @Test
    fun `cleanPlainText strips markdown stars hashtags dividers and decorative hyphens`() {
        val raw = """
            ### Newton's Second Law
            ---
            **Force** is *proportional* to acceleration: `F = m * a`
            - Mass in kg
            - Acceleration in m/s²
        """.trimIndent()

        val cleaned = AiTeacherRepository.cleanPlainText(raw)
        assertFalse(cleaned.contains("###"))
        assertFalse(cleaned.contains("---"))
        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("`"))
        assertFalse(cleaned.contains("*proportional*"))
        assertTrue(cleaned.contains("Newton's Second Law"))
        assertTrue(cleaned.contains("Force is proportional to acceleration: F = m * a"))
        assertTrue(cleaned.contains("• Mass in kg"))
    }

    @Test
    fun `learning memory timetable notification and attachment models hold structured state`() {
        val memory = StudentLearningMemory(
            completedChapters = listOf("Light – Reflection and Refraction"),
            recentTopicsStudied = listOf("Quadratic Equations"),
            weakAreas = listOf("Trigonometry"),
            studyGoal = "Score 95% in Boards",
            lastActiveSubject = CbseSubject.SCIENCE.label,
            lastActiveChapter = "Light – Reflection and Refraction",
        )
        assertEquals(1, memory.completedChapters.size)
        assertEquals("Score 95% in Boards", memory.studyGoal)

        val slot = TimetableSlot(
            id = "slot_1",
            dayOfWeek = "Mon",
            timeRange = "6:00 PM - 7:00 PM",
            subject = CbseSubject.MATHEMATICS.label,
            topic = "Triangles",
            reminderHour = 18,
            reminderMinute = 0,
            completedToday = false,
        )
        assertEquals("Mon", slot.dayOfWeek)
        assertEquals(18, slot.reminderHour)

        val notification = InAppNotification(
            id = "n_1",
            title = "Test Completed",
            message = "Scored 90% in Science",
            category = NotificationCategory.TEST_SCORE,
            timestampMillis = 123456L,
            isRead = false,
        )
        assertEquals(NotificationCategory.TEST_SCORE, notification.category)
        assertFalse(notification.isRead)

        val attachment = ChatAttachment(
            fileName = "sample.pdf",
            mimeType = "application/pdf",
            extractedText = "Ohm's Law",
            byteSize = 1024L,
            summaryHint = "2-page PDF • text extracted",
        )
        assertEquals("2-page PDF • text extracted", attachment.summaryHint)
        assertTrue(CbseCatalog.chaptersBySubject[CbseSubject.SCIENCE.label].orEmpty().isNotEmpty())
    }
}
