package com.rajgarg.snapspend.ui.components

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Creates an empty file in the app's cache and returns a content:// Uri for it,
 * which the camera app can write the photo into. Only the latest photo is kept.
 */
fun createReceiptPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
    dir.listFiles()?.forEach { it.delete() }
    val file = File.createTempFile("receipt_", ".jpg", dir)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}