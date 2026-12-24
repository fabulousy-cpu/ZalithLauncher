package com.movtery.zalithlauncher.utils.file

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.movtery.zalithlauncher.task.Task
import com.movtery.zalithlauncher.task.TaskExecutors
import com.movtery.zalithlauncher.utils.ZHTools
import net.kdt.pojavlaunch.Tools
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Compresses a folder (for example a world save) into a zip, then opens the share sheet. */
object ShareFolder {
    @JvmStatic
    fun compressAndShare(context: Context, folder: File) {
        val dialog = ZHTools.showTaskRunningDialog(context)
        Task.runTask {
            zip(folder, File(context.cacheDir, "shared_zips"))
        }.ended(TaskExecutors.getAndroidUI()) { zipFile ->
            share(context, zipFile!!)
        }.onThrowable { e ->
            Tools.showErrorRemote(e)
        }.finallyTask(TaskExecutors.getAndroidUI()) {
            dialog.dismiss()
        }.execute()
    }

    private fun zip(folder: File, outputDir: File): File {
        // Only the newest zip is kept, so old ones do not fill up storage
        outputDir.deleteRecursively()
        outputDir.mkdirs()
        val output = File(outputDir, "${folder.name}.zip")

        ZipOutputStream(output.outputStream().buffered()).use { zip ->
            folder.walkTopDown().forEach { file ->
                // Minecraft locks this file while a world is open; it is not part of the save
                if (file.name == "session.lock") return@forEach
                val path = file.relativeTo(folder.parentFile!!).invariantSeparatorsPath
                if (file.isDirectory) {
                    zip.putNextEntry(ZipEntry("$path/"))
                } else {
                    zip.putNextEntry(ZipEntry(path))
                    file.inputStream().use { it.copyTo(zip) }
                }
                zip.closeEntry()
            }
        }
        return output
    }

    private fun share(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name))
    }
}
