package com.joao.minhavida.data.drive

import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Google Drive is the single source of truth (/Minha Vida/).
 * Local filesDir/cache/ is disposable and used only for fast startup & offline resilience.
 * Never touches memoria-compartilhada.md.
 */
class DriveSyncManager(private val context: Context) {

    val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val cacheDir = File(context.filesDir, "cache").apply { mkdirs() }

    // Known folder IDs from /Minha Vida/
    companion object {
        const val ROOT_FOLDER_ID = "1PgCDSOJC-9YDGftijG1qPCkPJA5YB4c-"
        const val SCOPE_DRIVE = "oauth2:https://www.googleapis.com/auth/drive"

        val SUBFOLDER_IDS = mapOf(
            "academia" to "1OY1n34VOCT9WqNPB8DV0bJm-09qypIrq",
            "anotacoes" to "1rYGoMIi4JYAdLp5nlzQr6RyYdGfu_UIj",
            "wishlist" to "1Vi5F4viyQ9j0ZFHnJ75TsjRMqSLg2gVE",
            "agenda" to "14GIoRN4bUCSXilPqV3e6XPBwltFjfWsX",
            "capturas" to "1q40S01LMn2_FvJjtuDp8bqNB7S69foBR"
        )
    }

    fun isSignedIn(): Boolean = GoogleSignIn.getLastSignedInAccount(context) != null

    fun getAccountEmail(): String? = GoogleSignIn.getLastSignedInAccount(context)?.email

    private suspend fun getAccessToken(): String? = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context)?.account ?: return@withContext null
        try {
            GoogleAuthUtil.getToken(context, account, SCOPE_DRIVE)
        } catch (_: Exception) {
            null
        }
    }

    fun readCache(fileName: String): String? {
        val f = File(cacheDir, fileName.replace("/", "_"))
        return if (f.exists()) f.readText() else null
    }

    fun writeCache(fileName: String, content: String) {
        val f = File(cacheDir, fileName.replace("/", "_"))
        f.writeText(content)
    }

    suspend fun readJsonFromDriveOrCache(folderName: String, fileName: String): String? = withContext(Dispatchers.IO) {
        val cacheKey = "$folderName/$fileName"
        val token = getAccessToken()
        if (token != null) {
            try {
                val folderId = findOrGetFolderId(token, folderName)
                if (folderId != null) {
                    val fileId = findFileId(token, folderId, fileName)
                    if (fileId != null) {
                        val content = downloadFile(token, fileId)
                        if (content != null) {
                            writeCache(cacheKey, content)
                            return@withContext content
                        }
                    }
                }
            } catch (_: Exception) {
                // Fallback to cache on network error
            }
        }
        return@withContext readCache(cacheKey)
    }

    suspend fun writeJsonToDriveAndCache(folderName: String, fileName: String, content: String): Boolean = withContext(Dispatchers.IO) {
        // Safety rule: never overwrite memoria-compartilhada.md
        if (fileName == "memoria-compartilhada.md") return@withContext false

        val cacheKey = "$folderName/$fileName"
        writeCache(cacheKey, content)

        val token = getAccessToken() ?: return@withContext false
        return@withContext try {
            val folderId = findOrGetFolderId(token, folderName) ?: return@withContext false
            val existingId = findFileId(token, folderId, fileName)
            if (existingId != null) {
                updateFile(token, existingId, content)
            } else {
                createFile(token, folderId, fileName, content)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun findOrGetFolderId(token: String, folderName: String): String? {
        SUBFOLDER_IDS[folderName]?.let { return it }
        val q = URLEncoder.encode(
            "name='$folderName' and '$ROOT_FOLDER_ID' in parents and mimeType='application/vnd.google-apps.folder' and trashed=false",
            "UTF-8"
        )
        val url = URL("https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", "Bearer $token")
        }
        if (conn.responseCode != 200) return null
        val body = conn.inputStream.bufferedReader().readText()
        val files = json.parseToJsonElement(body).jsonObject["files"]?.jsonArray
        return files?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
    }

    private fun findFileId(token: String, folderId: String, fileName: String): String? {
        val q = URLEncoder.encode(
            "name='$fileName' and '$folderId' in parents and trashed=false",
            "UTF-8"
        )
        val url = URL("https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", "Bearer $token")
        }
        if (conn.responseCode != 200) return null
        val body = conn.inputStream.bufferedReader().readText()
        val files = json.parseToJsonElement(body).jsonObject["files"]?.jsonArray
        return files?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
    }

    private fun downloadFile(token: String, fileId: String): String? {
        val url = URL("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", "Bearer $token")
        }
        return if (conn.responseCode == 200) conn.inputStream.bufferedReader().readText() else null
    }

    private fun updateFile(token: String, fileId: String, content: String) {
        val url = URL("https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        conn.outputStream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
        conn.responseCode
    }

    private fun createFile(token: String, folderId: String, fileName: String, content: String) {
        val boundary = "MinhaVidaBoundary${System.currentTimeMillis()}"
        val metadata = """{"name":"$fileName","parents":["$folderId"]}"""
        val body = buildString {
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append("$metadata\r\n")
            append("--$boundary\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append("$content\r\n")
            append("--$boundary--\r\n")
        }
        val url = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        conn.responseCode
    }
}
