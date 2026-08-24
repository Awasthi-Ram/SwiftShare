package com.swiftshare.ui.files

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.swiftshare.core.model.FileCategory
import com.swiftshare.core.model.FileItem
import com.swiftshare.feature_transfer.data.TransferEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FilePickerUiState(
    val selectedCategory: FileCategory = FileCategory.IMAGES,
    val files: List<FileItem> = emptyList(),
    val selectedFileIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val categoryCounts: Map<FileCategory, Int> = emptyMap()
) {
    val selectedFiles: List<FileItem>
        get() = files.filter { selectedFileIds.contains(it.id) }

    val totalSelectedSize: Long
        get() = selectedFiles.sumOf { it.size }

    fun getFormattedSelectedSize(): String {
        val bytes = totalSelectedSize
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val formatted = "%.1f".format(bytes / Math.pow(1024.0, digitGroups.toDouble()))
        return "$formatted ${units[digitGroups]}"
    }
}

class FilePickerViewModel(
    private val context: Context,
    private val transferEngine: TransferEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(FilePickerUiState())
    val uiState: StateFlow<FilePickerUiState> = _uiState.asStateFlow()

    init {
        loadFilesForCategory(FileCategory.IMAGES)
    }

    fun selectCategory(category: FileCategory) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
        loadFilesForCategory(category)
    }

    fun toggleFileSelection(fileId: String) {
        val currentSelected = _uiState.value.selectedFileIds.toMutableSet()
        if (currentSelected.contains(fileId)) {
            currentSelected.remove(fileId)
        } else {
            currentSelected.add(fileId)
        }
        _uiState.value = _uiState.value.copy(selectedFileIds = currentSelected)
    }

    fun selectAll() {
        val allIds = _uiState.value.files.map { it.id }.toSet()
        _uiState.value = _uiState.value.copy(selectedFileIds = allIds)
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedFileIds = emptySet())
    }

    fun startTransfer(targetIp: String, peerName: String) {
        val selected = _uiState.value.selectedFiles
        if (selected.isNotEmpty()) {
            transferEngine.sendFiles(selected, targetIp, peerDeviceName = peerName)
        }
    }

    private fun loadFilesForCategory(category: FileCategory) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val loadedFiles = withContext(Dispatchers.IO) {
                queryMediaStore(category)
            }
            _uiState.value = _uiState.value.copy(
                files = loadedFiles,
                isLoading = false
            )
        }
    }

    private fun queryMediaStore(category: FileCategory): List<FileItem> {
        val items = mutableListOf<FileItem>()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.DATE_MODIFIED
        )

        val contentUri: Uri = when (category) {
            FileCategory.IMAGES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            FileCategory.VIDEOS -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            FileCategory.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            FileCategory.DOCUMENTS, FileCategory.ALL, FileCategory.FOLDERS, FileCategory.APPS ->
                MediaStore.Files.getContentUri("external")
        }

        try {
            val cursor = context.contentResolver.query(
                contentUri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )

            cursor?.use {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val mimeColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val dataColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
                val dateColumn = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)

                var count = 0
                while (it.moveToNext() && count < 100) {
                    val id = it.getLong(idColumn)
                    val name = it.getString(nameColumn) ?: "File"
                    val size = it.getLong(sizeColumn)
                    val mime = it.getString(mimeColumn) ?: "application/octet-stream"
                    val path = it.getString(dataColumn) ?: ""
                    val modified = it.getLong(dateColumn) * 1000

                    val uri = ContentUris.withAppendedId(contentUri, id)
                    items.add(
                        FileItem(
                            id = id.toString(),
                            name = name,
                            size = size,
                            uri = uri,
                            path = path,
                            mimeType = mime,
                            category = category,
                            lastModified = modified
                        )
                    )
                    count++
                }
            }
        } catch (e: Exception) {
            // Permissions fallback
        }

        return items
    }

    class Factory(
        private val context: Context,
        private val transferEngine: TransferEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FilePickerViewModel(context, transferEngine) as T
        }
    }
}
