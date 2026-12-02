package com.yukcation.threadsbank

import android.app.Activity
import android.app.AlertDialog
import androidx.documentfile.provider.DocumentFile
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.webkit.WebViewAssetLoader
import java.io.ByteArrayInputStream

/** Local folder is the primary store. Google Drive integration is not yet implemented. */
class MainActivity : Activity() {
    private lateinit var webView: WebView
    private var pickerCallback: ValueCallback<Array<Uri>>? = null
    private var exportBytes: ByteArray? = null
    private val pickerRequest = 101
    private val exportRequest = 102
    private val localHost = "appassets.androidplatform.net"
    private val folderRequest = 103
    private val preferences by lazy { getSharedPreferences("folder_settings", MODE_PRIVATE) }
    private var folderUri: Uri? = null
    private var folderStore: FolderStore? = null
    private var webLoaded = false
    @Volatile private var failedSave = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.userAgentString += " YukcationAndroid/0.1"
            addJavascriptInterface(ExportBridge(), "AndroidBackup")
            addJavascriptInterface(StorageBridge(), "AndroidStorage")
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    val uri = request.url
                    if (uri.scheme == "https" && uri.host == localHost) {
                        return assetLoader.shouldInterceptRequest(uri)
                            ?: WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                    }
                    // The app shell must not load arbitrary network content or execute remote code.
                    return WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val uri = request.url
                    if (uri.scheme == "https" && uri.host == localHost && uri.path?.startsWith("/assets/") == true) return false
                    if (uri.scheme == "https" || uri.scheme == "http") {
                        try { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        catch (_: Exception) { Toast.makeText(this@MainActivity, "Tidak ada browser untuk membuka tautan", Toast.LENGTH_SHORT).show() }
                    }
                    return true
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                    pickerCallback?.onReceiveValue(null)
                    pickerCallback = callback
                    return try {
                        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "text/csv", "text/markdown", "application/octet-stream"))
                        }
                        @Suppress("DEPRECATION")
                        startActivityForResult(intent, pickerRequest)
                        true
                    } catch (_: Exception) {
                        pickerCallback = null
                        callback.onReceiveValue(null)
                        false
                    }
                }
            }
        }
        setContentView(webView)
        val saved = preferences.getString("localFolderUri", null)?.let(Uri::parse)
        val stillGranted = saved != null && contentResolver.persistedUriPermissions.any {
            it.uri == saved && it.isReadPermission && it.isWritePermission
        }
        if (saved != null && stillGranted) {
            folderUri = saved
            folderStore = FolderStore(this, saved)
            showDashboard()
        } else {
            folderUri = saved
            askForFolder(if (saved == null) "Pilih folder penyimpanan lokal" else "Izinkan lagi folder penyimpanan")
        }
    }

    private fun showDashboard() {
        webLoaded = true
        webView.loadUrl("https://$localHost/assets/index.html")
    }

    private fun askForFolder(title: String) {
        AlertDialog.Builder(this).setTitle(title)
            .setMessage("Pilih folder di penyimpanan internal Android. Saran: Documents/Yukcation-Threads. Data aplikasi akan disimpan di folder yang kamu pilih, bukan di Google Drive. Jika memilih folder lain, data dari folder lama tidak dipindahkan otomatis.")
            .setPositiveButton("Pilih folder") { _, _ -> launchFolderPicker() }
            .setNegativeButton(if (webLoaded) "Batal" else "Tutup aplikasi") { _, _ -> if (!webLoaded) finish() }
            .setCancelable(false).show()
    }

    private fun launchFolderPicker() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
            }
            @Suppress("DEPRECATION")
            startActivityForResult(intent, folderRequest)
        } catch (_: Exception) {
            Toast.makeText(this, "Pemilih folder Android tidak tersedia", Toast.LENGTH_LONG).show()
            if (!webLoaded) askForFolder("Folder diperlukan")
        }
    }

    private fun acceptFolder(uri: Uri, grantFlags: Int) {
        if (uri.authority != "com.android.externalstorage.documents") {
            Toast.makeText(this, "Pilih folder di penyimpanan internal, bukan Google Drive", Toast.LENGTH_LONG).show()
            if (!webLoaded) askForFolder("Pilih folder lokal")
            return
        }
        if (failedSave && folderUri != null && folderUri != uri) {
            Toast.makeText(this, "Ada perubahan belum tersimpan. Pilih kembali folder yang sama, lalu coba simpan.", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val flags = grantFlags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            check(flags == (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION))
            contentResolver.takePersistableUriPermission(uri, flags)
            val dir = DocumentFile.fromTreeUri(this, uri)
            check(dir != null && dir.isDirectory && dir.canRead() && dir.canWrite())
        } catch (_: Exception) {
            Toast.makeText(this, "Izin baca/tulis folder tidak tersedia", Toast.LENGTH_LONG).show()
            if (!webLoaded) askForFolder("Pilih folder yang dapat ditulis")
            return
        }
        val sameFolder = uri == folderUri
        preferences.edit().putString("localFolderUri", uri.toString()).apply()
        folderUri = uri
        if (sameFolder && webLoaded && folderStore != null) {
            Toast.makeText(this, "Izin folder diperbarui. Coba simpan lagi jika diperlukan.", Toast.LENGTH_LONG).show()
        } else {
            folderStore = FolderStore(this, uri)
            failedSave = false
            showDashboard()
        }
    }

    inner class StorageBridge {
        @JavascriptInterface fun read(): String = folderStore?.read()
            ?: "{\"status\":\"error\",\"message\":\"Folder belum dipilih.\"}"
        @JavascriptInterface fun save(raw: String): String {
            failedSave = true
            val result = try { folderStore?.save(raw) ?: "{\"ok\":false,\"message\":\"Folder belum dipilih.\"}" }
                catch (_: Exception) { "{\"ok\":false,\"message\":\"Gagal menyimpan data.\"}" }
            failedSave = !org.json.JSONObject(result).optBoolean("ok", false)
            return result
        }
        @JavascriptInterface fun folderName(): String = try {
            folderUri?.let { DocumentFile.fromTreeUri(this@MainActivity, it)?.name } ?: "Folder lokal"
        } catch (_: Exception) { "Folder lokal" }
        @JavascriptInterface fun selectFolder() { runOnUiThread { askForFolder("Pilih ulang folder lokal") } }
    }

    /** Exports the JSON/template through Android's system save dialog. Not an automatic Drive update. */
    inner class ExportBridge {
        @JavascriptInterface
        fun exportFile(filename: String, content: String, mime: String) {
            runOnUiThread {
                if (exportBytes != null) {
                    Toast.makeText(this@MainActivity, "Selesaikan penyimpanan sebelumnya", Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }
                val safeName = filename.substringAfterLast('/').substringAfterLast('\\').take(128)
                exportBytes = content.toByteArray(Charsets.UTF_8)
                try {
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = if (mime.startsWith("text/") || mime == "application/json") mime else "application/octet-stream"
                        putExtra(Intent.EXTRA_TITLE, safeName.ifBlank { "backup.json" })
                    }
                    @Suppress("DEPRECATION")
                    startActivityForResult(intent, exportRequest)
                } catch (_: Exception) {
                    exportBytes = null
                    Toast.makeText(this@MainActivity, "Tidak dapat membuka penyimpanan", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    @Deprecated("Uses Android document picker for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            folderRequest -> {
                val uri = if (resultCode == RESULT_OK) data?.data else null
                if (uri == null) { if (!webLoaded) askForFolder("Folder diperlukan") }
                else acceptFolder(uri, data?.flags ?: 0)
            }
            pickerRequest -> {
                val uri = if (resultCode == RESULT_OK) data?.data else null
                pickerCallback?.onReceiveValue(uri?.let { arrayOf(it) })
                pickerCallback = null
            }
            exportRequest -> {
                val bytes = exportBytes
                exportBytes = null
                val uri = if (resultCode == RESULT_OK) data?.data else null
                if (uri != null && bytes != null) {
                    try {
                        val stream = contentResolver.openOutputStream(uri, "wt") ?: error("Unable to open output")
                        stream.use { it.write(bytes) }
                        Toast.makeText(this, "File tersimpan", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                        Toast.makeText(this, "Gagal menyimpan file; coba lagi", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    @Deprecated("Retained for WebView back navigation on older Android versions")
    override fun onBackPressed() {
        if (failedSave) {
            AlertDialog.Builder(this).setTitle("Perubahan belum tersimpan")
                .setMessage("Perbaiki izin atau ruang penyimpanan, lalu tekan Coba simpan. Jika keluar, perubahan terakhir dapat hilang.")
                .setPositiveButton("Kembali ke aplikasi", null)
                .setNegativeButton("Keluar tanpa menyimpan") { _, _ -> finish() }.show()
        } else if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
    override fun onDestroy() {
        pickerCallback?.onReceiveValue(null)
        pickerCallback = null
        webView.removeJavascriptInterface("AndroidStorage")
        webView.removeJavascriptInterface("AndroidBackup")
        webView.destroy()
        super.onDestroy()
    }
}
