package com.swiftshare.core.network

import com.swiftshare.core.model.FileCategory
import com.swiftshare.core.model.FileItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartBatcherTest {

    private val smartBatcher = SmartBatcher()

    @Test
    fun testEmptyFileList() {
        val plan = smartBatcher.plan(emptyList())
        assertEquals(0, plan.parallelFiles.size)
        assertEquals(0, plan.batchedFiles.size)
        assertEquals(0L, plan.totalPayloadBytes)
        assertEquals(1, plan.estimatedStreamCount)
    }

    @Test
    fun testSmallFilesAreBatched() {
        val smallFiles = (1..5).map { i ->
            FileItem(
                id = "$i",
                name = "photo$i.jpg",
                size = 2L * 1024 * 1024, // 2MB <= 10MB threshold
                category = FileCategory.IMAGES
            )
        }

        val plan = smartBatcher.plan(smallFiles)
        assertEquals(0, plan.parallelFiles.size)
        assertEquals(5, plan.batchedFiles.size)
        assertEquals(10L * 1024 * 1024, plan.totalPayloadBytes)
        assertEquals(1, plan.estimatedStreamCount)
    }

    @Test
    fun testLargeFilesAreParallelized() {
        val largeFiles = listOf(
            FileItem(
                id = "1",
                name = "movie.mp4",
                size = 500L * 1024 * 1024, // 500MB > 10MB threshold
                category = FileCategory.VIDEOS
            ),
            FileItem(
                id = "2",
                name = "game.apk",
                size = 100L * 1024 * 1024, // 100MB > 10MB threshold
                category = FileCategory.APPS
            )
        )

        val plan = smartBatcher.plan(largeFiles)
        assertEquals(2, plan.parallelFiles.size)
        assertEquals(0, plan.batchedFiles.size)
        assertEquals(600L * 1024 * 1024, plan.totalPayloadBytes)
        assertEquals(TransferConfig.PARALLEL_STREAMS, plan.estimatedStreamCount)
    }

    @Test
    fun testMixedFilesPartitioning() {
        val mixedFiles = listOf(
            FileItem(id = "1", name = "clip.mp4", size = 50L * 1024 * 1024),
            FileItem(id = "2", name = "doc.pdf", size = 1L * 1024 * 1024),
            FileItem(id = "3", name = "song.mp3", size = 4L * 1024 * 1024)
        )

        val plan = smartBatcher.plan(mixedFiles)
        assertEquals(1, plan.parallelFiles.size)
        assertEquals(2, plan.batchedFiles.size)
        assertEquals(55L * 1024 * 1024, plan.totalPayloadBytes)
        assertEquals(TransferConfig.PARALLEL_STREAMS, plan.estimatedStreamCount)
    }

    @Test
    fun testManySmallFilesIncreasesStreamCount() {
        val manySmallFiles = (1..25).map { i ->
            FileItem(id = "$i", name = "item$i.txt", size = 100L * 1024)
        }

        val plan = smartBatcher.plan(manySmallFiles)
        assertEquals(25, plan.batchedFiles.size)
        assertEquals(0, plan.parallelFiles.size)
        assertEquals(2, plan.estimatedStreamCount) // dual stream for >20 files
    }
}
