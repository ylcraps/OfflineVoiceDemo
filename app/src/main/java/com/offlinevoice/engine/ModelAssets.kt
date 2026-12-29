package com.offlinevoice.engine

import android.content.Context
import java.io.File

object ModelAssets {
    fun install(context: Context, voiceFolder: String): File {
        val target = File(context.filesDir, "models/$voiceFolder")
        val marker = File(target, "model.onnx")
        if (marker.exists() && File(target, "tokens.txt").exists() &&
            File(target, "espeak-ng-data").isDirectory) return target

        target.deleteRecursively()
        target.mkdirs()
        copyAssetTree(context, "models/$voiceFolder", target)
        check(marker.isFile && marker.length() > 0) { "Не найдена модель $voiceFolder/model.onnx" }
        check(File(target, "tokens.txt").isFile) { "Не найден tokens.txt" }
        check(File(target, "espeak-ng-data").isDirectory) { "Не найдены данные eSpeak-NG" }
        return target
    }

    private fun copyAssetTree(context: Context, assetPath: String, destination: File) {
        val children = context.assets.list(assetPath).orEmpty()
        if (children.isEmpty()) {
            destination.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
        } else {
            destination.mkdirs()
            children.forEach { child ->
                copyAssetTree(context, "$assetPath/$child", File(destination, child))
            }
        }
    }
}
