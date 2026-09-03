package com.app.torrent_app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

// ---- CHANGE THIS to your mini PC's Tailscale IP + backend port ----
const val DEFAULT_BASE_URL = "http://100.67.223.3:5001"

// ---- data models (field names match the Flask JSON) ----
data class SearchResult(
    val title: String? = null,
    val size: Long? = null,
    val seeders: Int? = null,
    val leechers: Int? = null,
    val indexer: String? = null,
    val magnetUrl: String? = null,
    val downloadUrl: String? = null,
    val infoUrl: String? = null,
)

data class DownloadRequest(
    val magnetUrl: String? = null,
    val downloadUrl: String? = null,
    val dest: String? = null,   // "movies" or "shows"
)

data class StatusItem(
    val name: String? = null,
    val hash: String? = null,
    val state: String? = null,
    val progress: Double = 0.0,
    val dlspeed: Long? = null,
    val eta: Long? = null,
    val size: Long? = null,
    val transfer: String? = null,
)

// ---- Retrofit API ----
interface TorrentApi {
    @GET("/search")
    suspend fun search(@Query("q") q: String): List<SearchResult>

    @POST("/download")
    suspend fun download(@Body body: DownloadRequest): Map<String, String>

    @GET("/status")
    suspend fun status(): List<StatusItem>
}

fun makeApi(baseUrl: String): TorrentApi =
    Retrofit.Builder()
        .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(TorrentApi::class.java)

// ---- state ----
class MainViewModel : ViewModel() {
    var baseUrl by mutableStateOf(DEFAULT_BASE_URL)
    private val api get() = makeApi(baseUrl)

    var query by mutableStateOf("")
    var results by mutableStateOf<List<SearchResult>>(emptyList())
    var searching by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)

    var statusItems by mutableStateOf<List<StatusItem>>(emptyList())

    fun search() {
        val q = query.trim()
        if (q.isEmpty()) return
        searching = true
        message = null
        viewModelScope.launch {
            try {
                results = api.search(q)
                if (results.isEmpty()) message = "No results."
            } catch (e: Exception) {
                message = "Search failed: ${e.message}"
            } finally {
                searching = false
            }
        }
    }

    fun download(r: SearchResult, dest: String) {
        viewModelScope.launch {
            try {
                api.download(DownloadRequest(magnetUrl = r.magnetUrl, downloadUrl = r.downloadUrl, dest = dest))
                message = "Added to ${dest.replaceFirstChar { it.uppercase() }}: ${r.title?.take(40) ?: ""}"
            } catch (e: Exception) {
                message = "Download failed: ${e.message}"
            }
        }
    }

    fun refreshStatus() {
        viewModelScope.launch {
            try {
                statusItems = api.status()
            } catch (_: Exception) {
                // stay quiet on background refresh failures
            }
        }
    }
}

// ---- UI ----
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { AppScreen() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(vm: MainViewModel = viewModel()) {
    var tab by remember { mutableStateOf(0) }

    // poll status every 3s while the Downloads tab is open
    LaunchedEffect(tab) {
        while (tab == 1) {
            vm.refreshStatus()
            delay(3000)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Torrent Remote") }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = vm.baseUrl,
                onValueChange = { vm.baseUrl = it },
                label = { Text("Backend URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            )
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Search") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Downloads") })
            }
            vm.message?.let {
                Text(it, Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.primary)
            }
            when (tab) {
                0 -> SearchTab(vm)
                else -> StatusTab(vm)
            }
        }
    }
}

@Composable
fun SearchTab(vm: MainViewModel) {
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = vm.query,
                onValueChange = { vm.query = it },
                label = { Text("Search") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { vm.search() }) { Text("Go") }
        }
        Spacer(Modifier.height(8.dp))
        if (vm.searching) {
            CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.results) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(r.title ?: "(no title)", maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text("${humanSize(r.size)}  ·  ${r.seeders ?: 0} seeders  ·  ${r.indexer ?: ""}",
                            style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.align(Alignment.End)) {
                            OutlinedButton(onClick = { vm.download(r, "movies") }) { Text("Movies") }
                            Button(onClick = { vm.download(r, "shows") }) { Text("Shows") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusTab(vm: MainViewModel) {
    LazyColumn(Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (vm.statusItems.isEmpty()) {
            item { Text("Nothing downloading yet.") }
        }
        items(vm.statusItems) { s ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(s.name ?: "(unknown)", maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    // Material3 1.2+ progress API (lambda). If your Compose version
                    // complains, use the old form:  progress = pct
                    val pct = (s.progress / 100.0).toFloat().coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text("${s.progress}%  ·  ${s.state ?: ""}  ·  transfer: ${s.transfer ?: "-"}",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

fun humanSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return "?"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var v = bytes.toDouble()
    var i = 0
    while (v >= 1024 && i < units.size - 1) { v /= 1024; i++ }
    return "%.1f %s".format(v, units[i])
}