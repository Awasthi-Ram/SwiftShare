package com.swiftshare.core.model

import android.net.Uri

enum class FileCategory(val title: String) {
    ALL("All Files"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCUMENTS("Docs"),
    APPS("Apps"),
    FOLDERS("Folders")
}

data class FileItem(
    val id: String,
    val name: String,
    val size: Long,
    val uri: Uri? = null,
    val path: String = "",
    val mimeType: String = "application/octet-stream",
    val category: FileCategory = FileCategory.ALL,
    val isFolder: Boolean = false,
    val childCount: Int = 0,
    val lastModified: Long = System.currentTimeMillis(),
    val isSelected: Boolean = false
) {
    fun getFormattedSize(): String {
        if (size <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
        val formatted = "%.1f".format(size / Math.pow(1024.0, digitGroups.toDouble()))
        return "$formatted ${units[digitGroups]}"
    }
}
