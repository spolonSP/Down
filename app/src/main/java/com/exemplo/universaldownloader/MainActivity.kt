package com.exemplo.universaldownloader

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.jsoup.Jsoup

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    DownloaderScreen()
                }
            }
        }
    }
}

@Composable
fun DownloaderScreen() {
    var url by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isUpdating by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Universal Media Recovery", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Insira a URL da página") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                if (url.isBlank()) {
                    Toast.makeText(context, "Insira uma URL!", Toast.LENGTH_SHORT).show()
                } else {
                    isLoading = true
                    scope.launch(Dispatchers.IO) {
                        try {
                            val mediaUrl = extractMediaUrl(url)
                            if (mediaUrl != null) {
                                downloadFile(context, mediaUrl)
                                launch(Dispatchers.Main) {
                                    Toast.makeText(context, "Download iniciado!", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                launch(Dispatchers.Main) {
                                    Toast.makeText(context, "Não foi possível encontrar a mídia.", Toast.LENGTH_LONG).show()
                                }
                            }
                        } catch (e: Exception) {
                            launch(Dispatchers.Main) {
                                Toast.makeText(context, "Erro: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        } finally {
                            isLoading = false
                        }
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
            } else {
                Text("Baixar Arquivo")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                isUpdating = true
                scope.launch(Dispatchers.IO) {
                    try {
                        val githubApkUrl = "https://github.com/spolonSP/Down/releases/latest/download/app-release.apk"
                        downloadFile(context, githubApkUrl, "app_update_${System.currentTimeMillis()}.apk")
                        launch(Dispatchers.Main) {
                            Toast.makeText(context, "Nova versão baixada!", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        launch(Dispatchers.Main) {
                            Toast.makeText(context, "Erro ao atualizar: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    } finally {
                        isUpdating = false
                    }
                }
            },
            enabled = !isUpdating,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            if (isUpdating) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(24.dp))
            } else {
                Text("Atualizar App via GitHub")
            }
        }
    }
}

fun extractMediaUrl(url: String): String? {
    return when {
        url.contains("video") -> extractVideo(url)
        url.contains("photo") -> extractPhoto(url)
        else -> extractGeneric(url)
    }
}

fun extractVideo(url: String): String? {
    return try {
        val doc = Jsoup.connect(url + "?__a=1&__d=dis").get()
        val metaVideo = doc.select("meta[property=og:video]").attr("content")
        if (metaVideo.isNotEmpty()) return metaVideo
        null
    } catch (e: Exception) {
        null
    }
}

fun extractPhoto(url: String): String? {
    return try {
        val doc = Jsoup.connect(url + "?__a=1&__d=dis").get()
        val metaImage = doc.select("meta[property=og:image]").attr("content")
        if (metaImage.isNotEmpty()) return metaImage

        val twitterImage = doc.select("meta[name=twitter:image]").attr("content")
        if (twitterImage.isNotEmpty()) return twitterImage
        null
    } catch (e: Exception) {
        null
    }
}

fun extractGeneric(url: String): String? = extractPhoto(url)


fun downloadFile(context: Context, url: String, fileName: String = "media_${System.currentTimeMillis()}.mp4") {
    val request = DownloadManager.Request(Uri.parse(url))
        .setTitle("Arquivo Recuperado")
        .setDescription("Baixando via Recovery Tool")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        .setAllowedOverMetered(true)
        .setAllowedOverRoaming(true)

    val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    downloadManager.enqueue(request)
}
