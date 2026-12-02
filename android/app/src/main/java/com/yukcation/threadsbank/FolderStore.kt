package com.yukcation.threadsbank

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Two independent, checksummed snapshots. A save only overwrites the older or
 * damaged slot, so an interrupted write cannot destroy the last valid version.
 * The folder URI and its grant are managed by the Activity, not this store.
 */
class FolderStore(private val context: Context, private val treeUri: Uri) {
    private val names = listOf("threads-bank-a.json", "threads-bank-b.json")
    private val format = "yukcation-folder-v1"
    private var observedRevision: Long? = null
    private var observedChecksum: String? = null

    data class Snapshot(val file: DocumentFile, val revision: Long, val state: JSONObject)
    data class Scan(val files: List<DocumentFile?>, val valid: List<Snapshot>)

    private fun folder(): DocumentFile {
        val folder = DocumentFile.fromTreeUri(context, treeUri) ?: error("Folder tidak tersedia.")
        check(folder.isDirectory && folder.canRead() && folder.canWrite()) { "Izin baca/tulis folder tidak tersedia." }
        return folder
    }

    private fun checksum(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun parseSnapshot(file: DocumentFile): Snapshot? {
        // I/O errors are not treated as corruption or an empty folder.
        val bytes = context.contentResolver.openInputStream(file.uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var count: Int
            while (input.read(buffer).also { count = it } != -1) {
                check(output.size() + count <= 10_000_000) { "File data terlalu besar." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: error("File data tidak dapat dibuka.")
        return try {
            val envelope = JSONObject(bytes.toString(Charsets.UTF_8))
            if (envelope.optString("format") != format) return null
            val revision = envelope.getLong("revision")
            val state = envelope.getJSONObject("state")
            if (revision < 1 || state.optJSONArray("threads") == null || state.optJSONObject("settings") == null) return null
            if (envelope.getString("sha256") != checksum(state.toString())) return null
            Snapshot(file, revision, state)
        } catch (_: org.json.JSONException) { null }
    }

    private fun scan(): Scan {
        val dir = folder()
        val files = names.map { dir.findFile(it) }
        return Scan(files, files.mapNotNull { it?.let(::parseSnapshot) })
    }

    private fun latestValid(scan: Scan): Snapshot? {
        val latest = scan.valid.maxByOrNull { it.revision } ?: return null
        check(scan.valid.none { it.revision == latest.revision && checksum(it.state.toString()) != checksum(latest.state.toString()) }) {
            "Dua salinan memiliki revisi sama dengan isi berbeda."
        }
        return latest
    }

    /** Return an envelope for the web UI; never interpret damaged files as an empty dataset. */
    @Synchronized fun read(): String = try {
        val scan = scan()
        val latest = latestValid(scan)
        if (latest == null && scan.files.any { it != null }) {
            JSONObject().put("status", "error").put("message", "File data ada tetapi tidak lolos pemeriksaan. Data tidak ditimpa; pulihkan dari backup JSON.").toString()
        } else if (latest == null) {
            observedRevision = 0
            observedChecksum = ""
            JSONObject().put("status", "empty").toString()
        } else {
            observedRevision = latest.revision
            observedChecksum = checksum(latest.state.toString())
            JSONObject().put("status", if (scan.files.count { it != null } > scan.valid.size) "recovered" else "ok")
                .put("data", latest.state).put("revision", latest.revision).toString()
        }
    } catch (e: Exception) {
        JSONObject().put("status", "error").put("message", "Folder tidak dapat dibaca. Periksa izin dan ketersediaan penyimpanan.").toString()
    }

    /** Does not advance revision until the new snapshot has been read back and verified. */
    @Synchronized fun save(raw: String): String = try {
        check(raw.toByteArray(Charsets.UTF_8).size <= 9_000_000) { "Data terlalu besar." }
        val state = JSONObject(raw)
        check(state.optJSONArray("threads") != null && state.optJSONObject("settings") != null) { "Struktur data tidak valid." }
        val scan = scan()
        val latest = latestValid(scan)
        check(latest != null || scan.files.all { it == null }) { "Data lama rusak; penyimpanan dihentikan." }
        val currentRevision = latest?.revision ?: 0
        val currentChecksum = latest?.let { checksum(it.state.toString()) } ?: ""
        check(observedRevision != null && observedRevision == currentRevision && observedChecksum == currentChecksum) { "File folder berubah di luar aplikasi. Backup perubahan, lalu buka ulang aplikasi." }
        val target = if (scan.files[0] == null || scan.valid.none { it.file.uri == scan.files[0]?.uri }) 0
            else if (scan.files[1] == null || scan.valid.none { it.file.uri == scan.files[1]?.uri }) 1
            else if (scan.valid.first { it.file.uri == scan.files[0]?.uri }.revision <= scan.valid.first { it.file.uri == scan.files[1]?.uri }.revision) 0 else 1
        val file = scan.files[target] ?: folder().createFile("application/json", names[target]) ?: error("Tidak bisa membuat file data.")
        val revision = currentRevision + 1
        val envelope = JSONObject().put("format", format).put("revision", revision)
            .put("sha256", checksum(state.toString())).put("state", state)
        val output = context.contentResolver.openOutputStream(file.uri, "wt") ?: error("File tidak dapat ditulis.")
        output.use { it.write(envelope.toString(2).toByteArray(Charsets.UTF_8)); it.flush() }
        val verified = parseSnapshot(file)
        check(verified != null && verified.revision == revision && verified.state.toString() == state.toString()) { "Verifikasi simpan gagal." }
        observedRevision = revision
        observedChecksum = checksum(state.toString())
        JSONObject().put("ok", true).put("revision", revision).toString()
    } catch (e: Exception) {
        JSONObject().put("ok", false).put("message", e.message ?: "Penyimpanan gagal.").toString()
    }
}
