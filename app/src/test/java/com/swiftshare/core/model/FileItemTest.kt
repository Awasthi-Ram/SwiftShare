package com.swiftshare.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileItemTest {

    @Test
    fun testFormattedSizeZeroBytes() {
        val file = FileItem(id = "1", name = "empty.txt", size = 0)
        assertEquals("0 B", file.getFormattedSize())
    }

    @Test
    fun testFormattedSizeKilobytes() {
        val file = FileItem(id = "2", name = "doc.txt", size = 1536) // 1.5 KB
        assertEquals("1.5 KB", file.getFormattedSize())
    }

    @Test
    fun testFormattedSizeMegabytes() {
        val file = FileItem(id = "3", name = "photo.jpg", size = 5242880) // 5.0 MB
        assertEquals("5.0 MB", file.getFormattedSize())
    }

    @Test
    fun testFormattedSizeGigabytes() {
        val file = FileItem(id = "4", name = "video.mp4", size = 2684354560L) // 2.5 GB
        assertEquals("2.5 GB", file.getFormattedSize())
    }

    @Test
    fun testFileCategoryAssignments() {
        val image = FileItem(id = "1", name = "p.png", size = 100, category = FileCategory.IMAGES)
        val video = FileItem(id = "2", name = "v.mp4", size = 200, category = FileCategory.VIDEOS)
        val audio = FileItem(id = "3", name = "a.mp3", size = 300, category = FileCategory.AUDIO)
        val doc = FileItem(id = "4", name = "d.pdf", size = 400, category = FileCategory.DOCUMENTS)
        val app = FileItem(id = "5", name = "app.apk", size = 500, category = FileCategory.APPS)
        val folder = FileItem(id = "6", name = "folder", size = 0, isFolder = true, category = FileCategory.FOLDERS)

        assertEquals("Images", image.category.title)
        assertEquals("Videos", video.category.title)
        assertEquals("Audio", audio.category.title)
        assertEquals("Docs", doc.category.title)
        assertEquals("Apps", app.category.title)
        assertEquals("Folders", folder.category.title)
        assertTrue(folder.isFolder)
        assertFalse(image.isFolder)
    }
}
