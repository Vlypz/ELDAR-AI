package ai.eldar.app.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import java.io.File
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ProjectEntry(val folderName: String, val title: String, val description: String, val updatedAt: Long)

object LocalWorkspace {
    private fun root(context: Context): File =
        File(context.filesDir, "eldar-workspace/projects").apply { mkdirs() }

    fun listProjects(context: Context): List<ProjectEntry> =
        root(context).listFiles()?.filter { it.isDirectory }?.mapNotNull { folder ->
            val metadata = File(folder, "project.properties")
            if (!metadata.exists()) return@mapNotNull null
            val values = runCatching {
                metadata.readLines().associate {
                    val split = it.indexOf('=')
                    if (split <= 0) "" to "" else it.substring(0, split) to it.substring(split + 1)
                }
            }.getOrDefault(emptyMap())
            ProjectEntry(
                folderName = folder.name,
                title = values["title"]?.replace("%3D", "=")?.replace("%0A", "\n") ?: folder.name,
                description = values["description"]?.replace("%3D", "=")?.replace("%0A", "\n") ?: "",
                updatedAt = folder.lastModified()
            )
        }?.sortedByDescending { it.updatedAt } ?: emptyList()

    fun createProject(context: Context, title: String, description: String, readme: String, extraFiles: Map<String, String> = emptyMap()): ProjectEntry {
        val cleanTitle = title.trim().ifEmpty { "New ELDAR Project" }.take(70)
        val slug = cleanTitle.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "-")
            .trim('-').ifEmpty { "eldar-project" }
        var folderName = slug
        var index = 2
        while (File(root(context), folderName).exists()) {
            folderName = slug + "-" + index
            index++
        }
        val folder = File(root(context), folderName)
        check(folder.mkdirs()) { "Folder proyek tidak dapat dibuat." }
        File(folder, "README.md").writeText(readme, Charsets.UTF_8)
        var totalBytes = 0L
        extraFiles.entries.take(25).forEach { entry ->
            val relative = entry.key.replace('\\', '/').trim('/')
            require(relative.isNotBlank() && !relative.startsWith("/") &&
                relative.split('/').none { it.isBlank() || it == "." || it == ".." }) {
                "Path file proyek tidak valid."
            }
            require(relative != "README.md" && relative != "project.properties") {
                "File khusus proyek tidak boleh ditimpa."
            }
            require(entry.value.length <= 200_000) { "File proyek terlalu besar." }
            totalBytes += entry.value.toByteArray(Charsets.UTF_8).size
            require(totalBytes <= 2_000_000) { "Total file proyek melewati batas 2 MB." }
            val target = File(folder, relative).canonicalFile
            val allowedRoot = folder.canonicalPath + File.separator
            require(target.path.startsWith(allowedRoot)) { "Path file berada di luar folder proyek." }
            target.parentFile?.mkdirs()
            target.writeText(entry.value, Charsets.UTF_8)
        }
        val metadata = "title=" + encode(cleanTitle) + "\ndescription=" + encode(description.take(500)) +
            "\ncreated=" + System.currentTimeMillis() + "\n"
        File(folder, "project.properties").writeText(metadata, Charsets.UTF_8)
        return ProjectEntry(folderName, cleanTitle, description, folder.lastModified())
    }

    fun readme(context: Context, project: ProjectEntry): String =
        File(File(root(context), project.folderName), "README.md")
            .takeIf { it.exists() }?.readText(Charsets.UTF_8).orEmpty()

    fun exportProject(context: Context, project: ProjectEntry, resolver: ContentResolver, uri: Uri) {
        val folder = File(root(context), project.folderName)
        require(folder.exists() && folder.isDirectory) { "Folder proyek tidak ditemukan." }
        val output = resolver.openOutputStream(uri) ?: error("File tujuan tidak dapat dibuka.")
        output.use { stream ->
            ZipOutputStream(stream).use { zip ->
                folder.walkTopDown().filter { it.isFile }.forEach { file ->
                    val relative = file.relativeTo(folder).invariantSeparatorsPath
                    zip.putNextEntry(ZipEntry(project.folderName + "/" + relative))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    private fun encode(value: String): String =
        value.replace("%", "%25").replace("=", "%3D").replace("\n", "%0A")
}
