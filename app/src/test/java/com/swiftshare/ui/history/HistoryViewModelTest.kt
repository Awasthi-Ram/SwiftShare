package com.swiftshare.ui.history

import com.swiftshare.core.data.db.HistoryEntity
import com.swiftshare.core.model.TransferDirection
import com.swiftshare.core.model.TransferState
import com.swiftshare.ui.FakeTransferHistoryDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fakeDao = FakeTransferHistoryDao()
    private lateinit var viewModel: HistoryViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = HistoryViewModel(fakeDao)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialHistoryIsEmpty() = runTest {
        assertEquals(0, viewModel.history.value.size)
    }

    @Test
    fun testClearAllHistory() = runTest {
        fakeDao.insert(
            HistoryEntity(
                id = "1",
                peerName = "Test Peer",
                peerDeviceType = "Android",
                direction = TransferDirection.SENDING,
                fileCount = 1,
                totalSizeBytes = 1000,
                averageSpeedMBps = 10.0,
                durationSeconds = 1,
                status = TransferState.COMPLETED,
                sampleFileName = "test.txt"
            )
        )
        advanceUntilIdle()

        viewModel.clearAll()
        advanceUntilIdle()

        assertEquals(0, viewModel.history.value.size)
    }

    @Test
    fun testDeleteEntry() = runTest {
        fakeDao.insert(
            HistoryEntity(
                id = "10",
                peerName = "Test Peer",
                peerDeviceType = "Android",
                direction = TransferDirection.RECEIVING,
                fileCount = 1,
                totalSizeBytes = 2000,
                averageSpeedMBps = 20.0,
                durationSeconds = 2,
                status = TransferState.COMPLETED,
                sampleFileName = "doc.pdf"
            )
        )
        advanceUntilIdle()

        viewModel.deleteEntry("10")
        advanceUntilIdle()

        assertEquals(0, viewModel.history.value.size)
    }
}
