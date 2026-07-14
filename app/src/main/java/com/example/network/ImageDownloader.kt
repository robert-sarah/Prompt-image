package com.example.network

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ImageDownloader(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun generateAndDownload(
        prompt: String,
        width: Int,
        height: Int,
        seed: Long,
        stylePreset: String
    ): Result<Pair<String, String>> { // returns Pair<SavedLocalUriStr, FileName>
        return try {
            // Build style preset enhancements
            val styleTags = when (stylePreset) {
                "Photorealistic" -> "photorealistic, highly detailed, 8k resolution, cinematic lighting, sharp focus, dslr"
                "Anime" -> "vibrant anime key visual style, masterfully illustrated, cute anime style, high contrast"
                "Digital Art" -> "digital art painting, artstation trend, fantasy concept art, colorful, highly detailed"
                "3D Render" -> "3D render, octane render, unreal engine 5 style, detailed, raytracing, cinematic depth of field"
                "Cyberpunk" -> "cyberpunk street aesthetic, glowing neon lights, futuristic high-tech, dark reflections"
                "Fantasy" -> "epic fantasy painting, mythical landscape, magical ambient light, ethereal glow, fairytale"
                "Watercolor" -> "artistic watercolor style, hand drawn, textured paper, fluid color washes, soft edges"
                else -> ""
            }

            val finalPrompt = if (styleTags.isNotEmpty()) {
                "$prompt, $styleTags"
            } else {
                prompt
            }

            val encodedPrompt = URLEncoder.encode(finalPrompt, "UTF-8")
            val url = "https://image.pollinations.ai/prompt/$encodedPrompt?width=$width&height=$height&nologo=true&seed=$seed"

            Log.d("ImageDownloader", "Downloading from URL: $url")

            val request = Request.Builder()
                .url(url)
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return Result.failure(IOException("Le serveur a retourné une erreur: ${response.code}"))
            }

            val imageBytes = response.body?.bytes() ?: return Result.failure(IOException("Corps de réponse vide"))

            // Sanitize filename to be clean and safe
            val cleanPromptName = prompt.take(30)
                .replace(Regex("[^a-zA-Z0-9_\\s-]"), "")
                .trim()
                .replace("\\s+".toRegex(), "_")
            val finalFileName = "prompt_${System.currentTimeMillis()}_$cleanPromptName.jpg"

            val savedUriStr = saveImageToPublicFolder(context, imageBytes, finalFileName)
                ?: return Result.failure(IOException("Impossible d'enregistrer l'image dans le stockage public"))

            Result.success(Pair(savedUriStr, finalFileName))
        } catch (e: Exception) {
            Log.e("ImageDownloader", "Erreur lors du téléchargement de l'image", e)
            Result.failure(e)
        }
    }

    private fun saveImageToPublicFolder(
        context: Context,
        imageBytes: ByteArray,
        fileName: String,
        subFolder: String = "PromptImages"
    ): String? {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$subFolder")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return null

        return try {
            resolver.openOutputStream(imageUri)?.use { outputStream ->
                outputStream.write(imageBytes)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(imageUri, contentValues, null, null)
            }
            imageUri.toString()
        } catch (e: Exception) {
            resolver.delete(imageUri, null, null)
            Log.e("ImageDownloader", "Failed to write image to stream", e)
            null
        }
    }
}
