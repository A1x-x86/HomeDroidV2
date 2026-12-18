package com.example.storage

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.FileRoot
import com.example.data.SharedFileItem
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale

class LocalStorageManager(private val context: Context) {

  private val textExtensions = setOf(
    "txt", "md", "html", "htm", "css", "js", "json", "xml", "csv", "log", "conf", "ini", "sh", "yaml", "yml"
  )

  init {
    ensureSeeded()
  }

  fun rootDir(root: FileRoot): File {
    val dir = File(context.filesDir, root.folderName)
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  private fun ensureSeeded() {
    val nasDir = rootDir(FileRoot.NAS)
    val welcomeFile = File(nasDir, "welcome-homedroid.txt")
    if (!welcomeFile.exists()) {
      welcomeFile.writeText(
        """
        Welcome to Homedroid NAS (Legacy Edition)
        =========================================

        This folder is shared over your local Wi-Fi when the Homedroid server is running.
        - Tap "Import" to add photos, videos, PDFs, or documents from your phone (zero broad storage permission required).
        - Open http://<phone-ip>:8800 in any computer or phone browser on the same Wi-Fi to browse, upload, and download files.
        - Switch to the "Web Host" tab to edit index.html and host your own local site at /site.
        """.trimIndent()
      )
    }
    val docsDir = File(nasDir, "Documents")
    if (!docsDir.exists()) docsDir.mkdirs()
    val mediaDir = File(nasDir, "Media")
    if (!mediaDir.exists()) mediaDir.mkdirs()

    val wwwDir = rootDir(FileRoot.WWW)
    val indexHtml = File(wwwDir, "index.html")
    if (!indexHtml.exists()) {
      indexHtml.writeText(
        """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>Hosted on Homedroid</title>
          <style>
            * { box-sizing: border-box; margin: 0; padding: 0; }
            body {
              font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
              background: #0B1110;
              color: #E7F3EE;
              min-height: 100vh;
              display: flex;
              align-items: center;
              justify-content: center;
              padding: 24px;
            }
            .card {
              max-width: 520px;
              width: 100%;
              background: #121D1A;
              border: 1px solid #223832;
              border-radius: 20px;
              padding: 32px;
            }
            .badge {
              display: inline-block;
              background: rgba(45, 212, 160, 0.14);
              color: #2DD4A0;
              font-size: 12px;
              font-weight: 600;
              padding: 5px 12px;
              border-radius: 999px;
              margin-bottom: 16px;
            }
            h1 { font-size: 28px; margin-bottom: 10px; }
            p { color: #9CB4AA; line-height: 1.6; margin-bottom: 20px; }
            a {
              display: inline-block;
              background: #2DD4A0;
              color: #062118;
              text-decoration: none;
              font-weight: 600;
              padding: 10px 18px;
              border-radius: 10px;
            }
          </style>
        </head>
        <body>
          <div class="card">
            <div class="badge">LIVE • HOSTED ON ANDROID 5.1+</div>
            <h1>Your local site is live!</h1>
            <p>Edit <code>www/index.html</code> right inside the Homedroid app under <strong>Files → Web Host</strong>, or upload your own HTML, CSS, and JavaScript files to publish on your home Wi-Fi.</p>
            <a href="/">← Back to Dashboard</a>
          </div>
        </body>
        </html>
        """.trimIndent()
      )
    }
  }

  /**
   * Resolves a relative path safely inside [root], rejecting any path traversal attempts.
   */
  fun resolveSafe(root: FileRoot, relativePath: String): File? {
    val base = rootDir(root).canonicalFile
    val cleaned = relativePath
      .replace('\\', '/')
      .trim()
      .removePrefix("/")
    val target = if (cleaned.isEmpty()) base else File(base, cleaned).canonicalFile
    val basePath = base.path
    val targetPath = target.path
    return if (targetPath == basePath || targetPath.startsWith("$basePath${File.separator}")) {
      target
    } else {
      null
    }
  }

  fun listFiles(root: FileRoot, relativeDir: String): List<SharedFileItem> {
    val dir = resolveSafe(root, relativeDir) ?: return emptyList()
    if (!dir.exists() || !dir.isDirectory) return emptyList()
    val basePath = rootDir(root).canonicalFile.path
    val children = dir.listFiles() ?: return emptyList()
    return children
      .map { file ->
        val canonical = file.canonicalFile.path
        val rel = canonical.removePrefix(basePath).trimStart(File.separatorChar).replace('\\', '/')
        val ext = file.extension.lowercase(Locale.ROOT)
        SharedFileItem(
          name = file.name,
          relativePath = rel,
          isDirectory = file.isDirectory,
          sizeBytes = if (file.isDirectory) (file.list()?.size?.toLong() ?: 0L) else file.length(),
          lastModifiedMs = file.lastModified(),
          isTextEditable = !file.isDirectory && ext in textExtensions && file.length() <= 512 * 1024,
        )
      }
      .sortedWith(compareByDescending<SharedFileItem> { it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
  }

  fun createFolder(root: FileRoot, parentRelative: String, name: String): Result<File> {
    val safeName = sanitizeName(name)
    if (safeName.isEmpty()) return Result.failure(IllegalArgumentException("Invalid folder name"))
    val parent = resolveSafe(root, parentRelative)
      ?: return Result.failure(SecurityException("Invalid path"))
    val target = File(parent, safeName)
    if (target.exists()) return Result.failure(IllegalStateException("Folder already exists"))
    return if (target.mkdirs()) Result.success(target) else Result.failure(IllegalStateException("Could not create folder"))
  }

  fun createOrUpdateTextFile(root: FileRoot, relativePath: String, content: String): Result<File> {
    val file = resolveSafe(root, relativePath)
      ?: return Result.failure(SecurityException("Invalid file path"))
    file.parentFile?.let { if (!it.exists()) it.mkdirs() }
    return try {
      file.writeText(content)
      Result.success(file)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun readTextFile(root: FileRoot, relativePath: String): String? {
    val file = resolveSafe(root, relativePath) ?: return null
    if (!file.exists() || !file.isFile || file.length() > 512 * 1024) return null
    return try {
      file.readText()
    } catch (_: Exception) {
      null
    }
  }

  fun deleteEntry(root: FileRoot, relativePath: String): Boolean {
    if (relativePath.isBlank()) return false
    val target = resolveSafe(root, relativePath) ?: return false
    if (!target.exists() || target.canonicalFile == rootDir(root).canonicalFile) return false
    return target.deleteRecursively()
  }

  fun importFromUri(root: FileRoot, parentRelative: String, uri: Uri): Result<SharedFileItem> {
    val parent = resolveSafe(root, parentRelative)
      ?: return Result.failure(SecurityException("Invalid directory"))
    val displayName = sanitizeName(resolveDisplayName(uri) ?: "imported_${System.currentTimeMillis()}")
    if (displayName.isEmpty()) return Result.failure(IllegalArgumentException("Invalid file name"))
    val target = uniqueFile(parent, displayName)
    return try {
      val input = context.contentResolver.openInputStream(uri)
        ?: return Result.failure(IllegalStateException("Could not read file"))
      input.use { copyLimited(it, target, MAX_FILE_BYTES) }
      val basePath = rootDir(root).canonicalFile.path
      val rel = target.canonicalFile.path.removePrefix(basePath).trimStart(File.separatorChar).replace('\\', '/')
      Result.success(
        SharedFileItem(
          name = target.name,
          relativePath = rel,
          isDirectory = false,
          sizeBytes = target.length(),
          lastModifiedMs = target.lastModified(),
          isTextEditable = target.extension.lowercase(Locale.ROOT) in textExtensions,
        )
      )
    } catch (e: Exception) {
      if (target.exists()) target.delete()
      Result.failure(e)
    }
  }

  fun saveStream(root: FileRoot, parentRelative: String, fileName: String, input: InputStream, contentLength: Long): Result<File> {
    val safeName = sanitizeName(fileName)
    if (safeName.isEmpty()) return Result.failure(IllegalArgumentException("Invalid filename"))
    val parent = resolveSafe(root, parentRelative)
      ?: return Result.failure(SecurityException("Invalid path"))
    if (!parent.exists()) parent.mkdirs()
    val target = uniqueFile(parent, safeName)
    return try {
      if (contentLength > MAX_FILE_BYTES) {
        return Result.failure(IllegalArgumentException("File exceeds 100 MB limit"))
      }
      copyLimited(input, target, MAX_FILE_BYTES, contentLength)
      Result.success(target)
    } catch (e: Exception) {
      if (target.exists()) target.delete()
      Result.failure(e)
    }
  }

  private fun copyLimited(
    input: InputStream,
    target: File,
    maxBytes: Long,
    expectedLength: Long = -1L,
  ) {
    FileOutputStream(target).use { out ->
      val buffer = ByteArray(16 * 1024)
      var total = 0L
      while (true) {
        val remaining = if (expectedLength >= 0L) expectedLength - total else Long.MAX_VALUE
        if (remaining <= 0L) break
        val toRead = if (remaining < buffer.size) remaining.toInt() else buffer.size
        val read = input.read(buffer, 0, toRead)
        if (read <= 0) break
        total += read
        if (total > maxBytes) {
          throw IllegalArgumentException("Upload exceeded max file size")
        }
        out.write(buffer, 0, read)
      }
      out.flush()
    }
  }

  private fun resolveDisplayName(uri: Uri): String? {
    return try {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
      }
    } catch (_: Exception) {
      uri.lastPathSegment
    }
  }

  fun sanitizeName(raw: String): String {
    return raw
      .replace('\\', '_')
      .replace('/', '_')
      .replace("..", "")
      .replace(Regex("[<>:\"|?*\\u0000-\\u001F]"), "")
      .trim()
      .take(120)
  }

  private fun uniqueFile(parent: File, name: String): File {
    var candidate = File(parent, name)
    if (!candidate.exists()) return candidate
    val dot = name.lastIndexOf('.')
    val stem = if (dot > 0) name.substring(0, dot) else name
    val ext = if (dot > 0) name.substring(dot) else ""
    var counter = 1
    while (candidate.exists() && counter < 500) {
      candidate = File(parent, "${stem}_$counter$ext")
      counter++
    }
    return candidate
  }

  companion object {
    const val MAX_FILE_BYTES = 100L * 1024L * 1024L

    fun formatBytes(bytes: Long): String {
      return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
      }
    }

    fun mimeTypeFor(name: String): String {
      return when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
        "html", "htm" -> "text/html; charset=utf-8"
        "css" -> "text/css; charset=utf-8"
        "js" -> "application/javascript; charset=utf-8"
        "json" -> "application/json; charset=utf-8"
        "txt", "md", "log", "conf", "ini", "yaml", "yml" -> "text/plain; charset=utf-8"
        "csv" -> "text/csv; charset=utf-8"
        "xml" -> "application/xml; charset=utf-8"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "pdf" -> "application/pdf"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "zip" -> "application/zip"
        else -> "application/octet-stream"
      }
    }
  }
}
