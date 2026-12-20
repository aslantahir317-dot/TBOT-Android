package com.tbot.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Night = Color(0xFF080D1B)
private val Panel = Color(0xFF141D33)
private val Blue = Color(0xFF36A3FF)
private val Purple = Color(0xFF9167FF)
private val Muted = Color(0xFF9AA8C4)

private data class BotTask(val id: Long, val title: String, val done: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 410)
        }
        setContent { TBotApp(this) }
    }
}

private fun loadTasks(context: Context): List<BotTask> {
    val raw = context.getSharedPreferences("tbot", Context.MODE_PRIVATE).getString("tasks", "[]") ?: "[]"
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            BotTask(item.getLong("id"), item.getString("title"), item.getBoolean("done"))
        }
    }.getOrDefault(emptyList())
}

private fun saveTasks(context: Context, tasks: List<BotTask>) {
    val array = JSONArray()
    tasks.forEach { task ->
        array.put(JSONObject().put("id", task.id).put("title", task.title).put("done", task.done))
    }
    context.getSharedPreferences("tbot", Context.MODE_PRIVATE)
        .edit().putString("tasks", array.toString()).apply()
}

@Composable
fun TBotApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("tbot", Context.MODE_PRIVATE) }
    var eggs by remember { mutableIntStateOf(prefs.getInt("eggs", 0)) }
    var coins by remember { mutableIntStateOf(prefs.getInt("coins", 0)) }
    var note by remember { mutableStateOf(prefs.getString("note", "") ?: "") }
    LaunchedEffect(eggs, coins, note) {
        prefs.edit().putInt("eggs", eggs).putInt("coins", coins).putString("note", note).apply()
    }
    var tab by remember { mutableIntStateOf(0) }
    var forestNight by remember { mutableIntStateOf(prefs.getInt("forest_night", 0)) }
    var forestBest by remember { mutableIntStateOf(prefs.getInt("forest_best", 0)) }
    var forestAttempts by remember { mutableIntStateOf(prefs.getInt("forest_attempts", 0)) }
    LaunchedEffect(forestNight, forestBest, forestAttempts) {
        prefs.edit().putInt("forest_night", forestNight).putInt("forest_best", forestBest).putInt("forest_attempts", forestAttempts).apply()
    }
    var taskText by remember { mutableStateOf("") }
    var forestAnalysis by remember { mutableStateOf("Henüz ekran görüntüsü analiz edilmedi.") }
    var analyzingForest by remember { mutableStateOf(false) }
    val forestScreenshotPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            analyzingForest = true
            forestAnalysis = "Görüntü inceleniyor…"
            runCatching {
                val image = InputImage.fromFilePath(context, uri)
                val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
                textRecognizer.process(image)
                    .addOnSuccessListener { recognized ->
                        labeler.process(image)
                            .addOnSuccessListener { labels ->
                                val visibleText = recognized.text.trim().take(1200).ifBlank { "Ekranda okunabilir yazı bulunamadı." }
                                val objects = labels.sortedByDescending { it.confidence }.take(8)
                                    .joinToString(", ") { "${it.text} (%${(it.confidence * 100).toInt()})" }
                                    .ifBlank { "Belirgin görsel etiketi bulunamadı." }
                                forestAnalysis = "Okunan yazılar:\\n$visibleText\\n\\nGörsel ipuçları:\\n$objects\\n\\nNot: Bu sonuçlar tahmindir; tehlike veya oyun durumu kesin olarak doğrulanmaz."
                                analyzingForest = false
                                textRecognizer.close()
                                labeler.close()
                            }
                            .addOnFailureListener {
                                forestAnalysis = "Yazılar: ${recognized.text.take(1000)}\\nGörsel analiz tamamlanamadı."
                                analyzingForest = false
                                textRecognizer.close()
                                labeler.close()
                            }
                    }
                    .addOnFailureListener {
                        forestAnalysis = "Ekran görüntüsü okunamadı. Başka bir görüntü seç."
                        analyzingForest = false
                        textRecognizer.close()
                        labeler.close()
                    }
            }.onFailure {
                forestAnalysis = "Görüntü açılamadı: ${it.localizedMessage ?: "bilinmeyen hata"}"
                analyzingForest = false
            }
        }
    }
    var tasks by remember { mutableStateOf(loadTasks(context)) }

    fun updateTasks(next: List<BotTask>) {
        tasks = next
        saveTasks(context, next)
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Blue, secondary = Purple)) {
        Surface(Modifier.fillMaxSize(), color = Night) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("T BOT", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                        Text("OTOMATİK GÖREV TAKİP ASİSTANI", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                    Surface(color = Blue.copy(alpha = .15f), shape = RoundedCornerShape(50)) {
                        Text("● AKTİF", color = Blue, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), fontSize = 11.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabButton("Görevler", tab == 0, Modifier.weight(1f)) { tab = 0 }
                    TabButton("Oyun", tab == 1, Modifier.weight(1f)) { tab = 1 }
                    TabButton("Anket", tab == 2, Modifier.weight(1f)) { tab = 2 }
                    TabButton("Orman", tab == 3, Modifier.weight(1f)) { tab = 3 }
                }

                when (tab) {
                    0 -> {
                        Text("Görev takipçisi", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("Oyun hedeflerini hızlıca ekle; tamamladıklarını işaretlediğinde T BOT kaydeder.", color = Muted, fontSize = 13.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoalButton("⚡ Hız geliştir", Modifier.weight(1f)) {
                                    updateTasks(tasks + BotTask(System.currentTimeMillis(), "Hız geliştir", false))
                                }
                                GoalButton("🥚 Yumurta topla", Modifier.weight(1f)) {
                                    updateTasks(tasks + BotTask(System.currentTimeMillis(), "Yumurta topla", false))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GoalButton("🪙 Para biriktir", Modifier.weight(1f)) {
                                    updateTasks(tasks + BotTask(System.currentTimeMillis(), "Para biriktir", false))
                                }
                                GoalButton("🎯 Görev tamamla", Modifier.weight(1f)) {
                                    updateTasks(tasks + BotTask(System.currentTimeMillis(), "Görev tamamla", false))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = taskText, onValueChange = { taskText = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Yeni görev ekle…", color = Muted) },
                            singleLine = true,
                            colors = fieldColors()
                        )
                        Button(
                            onClick = {
                                val title = taskText.trim()
                                if (title.isNotEmpty()) {
                                    updateTasks(tasks + BotTask(System.currentTimeMillis(), title, false))
                                    taskText = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Görev ekle") }

                        if (tasks.isEmpty()) {
                            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                                Text("Henüz görev yok. İlk görevini ekleyebilirsin.", color = Muted, modifier = Modifier.padding(16.dp))
                            }
                        }
                        tasks.forEach { task ->
                            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = task.done,
                                        onCheckedChange = { checked ->
                                            updateTasks(tasks.map { if (it.id == task.id) it.copy(done = checked) else it })
                                        }
                                    )
                                    Text(task.title, color = if (task.done) Muted else Color.White, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { updateTasks(tasks.filterNot { it.id == task.id }) }) {
                                        Text("Sil", color = Muted)
                                    }
                                }
                            }
                        }
                        Text("Tamamlanan: ${tasks.count { it.done }} / ${tasks.size}", color = Blue, fontWeight = FontWeight.Bold)
                    }
                    1 -> {
                        Text("Oyun ilerlemen", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard("🥚 Yumurta", eggs.toString(), Modifier.weight(1f))
                            StatCard("🪙 Oyun parası", coins.toString(), Modifier.weight(1f))
                        }
                        CounterCard("Yumurta sayısı", eggs, { eggs = (eggs + 1).coerceAtMost(999999) }, { eggs = (eggs - 1).coerceAtLeast(0) })
                        CounterCard("Oyun parası", coins, { coins = (coins + 10).coerceAtMost(999999999) }, { coins = (coins - 10).coerceAtLeast(0) })
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Oyun notların", color = Color.White, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = note, onValueChange = { note = it }, modifier = Modifier.fillMaxWidth(),
                                    placeholder = { Text("Hedefini veya notunu yaz…", color = Muted) }, minLines = 3, colors = fieldColors())
                                Text("Sayaçlar elle güncellenir; oyun hesabına bağlanmaz.", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                    2 -> {
                        Text("Resmî Roblox anketleri", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("T BOT şu anda hesabına özel anket listesini okuyamaz. Yalnızca Roblox'un kendi uygulaması veya resmî roblox.com sayfalarındaki davetleri kontrol et.", color = Muted)
                        Button(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.roblox.com/")))
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Roblox'u aç") }
                        Button(
                            onClick = {
                                val request = PeriodicWorkRequestBuilder<SurveyReminderWorker>(24, TimeUnit.HOURS).build()
                                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                                    "tbot_official_survey_reminder",
                                    ExistingPeriodicWorkPolicy.UPDATE,
                                    request
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Günlük anket hatırlatmasını aç") }
                        OutlinedButton(
                            onClick = { WorkManager.getInstance(context).cancelUniqueWork("tbot_official_survey_reminder") },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Hatırlatmayı kapat") }
                        Text("Hatırlatma, Roblox'ta anket bulunduğunu doğrulamaz; yalnızca resmî Roblox uygulamasını kontrol etmeni hatırlatır.", color = Muted, fontSize = 12.sp)
                        SafetyItem("Roblox şifreni, doğrulama kodunu veya oturum çerezini hiçbir ankete verme.")
                        SafetyItem("Anketin gerçekten Roblox tarafından gönderildiğini kontrol et.")
                        SafetyItem("Cevapları doğru bilgilerle kendin ver ve resmî sayfada kendin gönder.")
                        SafetyItem("Roblox dışında Robux vaat eden anket sitelerine güvenme.")
                        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                            Text("Önemli: T BOT görevlerini ve ilerlemeni otomatik kaydeder; Roblox oyununda senin yerine oynamaz veya anketi senin yerine göndermez. Roblox'un her hesap için açık bir Robux anket kataloğu bulunmayabilir.", color = Color.White, modifier = Modifier.padding(16.dp))
                        }
                    }
                    else -> {
                        Text("99 Nights in the Forest", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Text("Bozok tarzı uzun süre hayatta kalma hedef takibi • Hedef: 320. gece", color = Muted, fontSize = 13.sp)
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Mevcut ilerleme", color = Muted)
                                Text("$forestNight / 320 gece", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                                LinearProgressIndicator(progress = { (forestNight / 320f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = Blue)
                                Text("En iyi deneme: $forestBest gece  •  Deneme sayısı: $forestAttempts", color = Muted, fontSize = 12.sp)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                forestNight = (forestNight + 1).coerceAtMost(320)
                                forestBest = maxOf(forestBest, forestNight)
                            }, modifier = Modifier.weight(1f)) { Text("Gece +1") }
                            OutlinedButton(onClick = {
                                forestAttempts += 1
                                forestBest = maxOf(forestBest, forestNight)
                                forestNight = 0
                            }, modifier = Modifier.weight(1f)) { Text("Yeni deneme") }
                        }
                        OutlinedButton(onClick = {
                            forestNight = 0
                            forestBest = 0
                            forestAttempts = 0
                        }, modifier = Modifier.fillMaxWidth()) { Text("İlerlemeyi sıfırla") }
                        Text("Ekran analizi", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Roblox'tan bir ekran görüntüsü seç. T BOT görünen yazıları ve bazı görsel ipuçlarını analiz edip yardımcı öneriler sunar.", color = Muted, fontSize = 12.sp)
                        Button(
                            onClick = { forestScreenshotPicker.launch("image/*") },
                            enabled = !analyzingForest,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (analyzingForest) "Analiz ediliyor…" else "Ekran görüntüsü seç ve analiz et") }
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                            Text(forestAnalysis, color = Color.White, modifier = Modifier.padding(14.dp), fontSize = 13.sp)
                        }
                        Text("Hayatta kalma kontrol listesi", color = Color.White, fontWeight = FontWeight.Bold)
                        SafetyItem("Gündüz kaynak ve yiyecek topla; gece için hazırlık yap.")
                        SafetyItem("Üssü geliştir ve güvenli dönüş yolunu aklında tut.")
                        SafetyItem("Gereksiz çatışmalardan kaçın; sağlık ve kaynakları takip et.")
                        SafetyItem("Bozok'un videosundaki taktikleri yalnızca gözlemlenebilen bilgilerle karşılaştır.")
                        Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                            Text("Bu sürüm ekran görüntülerini analiz eder; karakteri otomatik kontrol etmez ve oyun hesabına bağlanmaz. Gece sayısını sen güncellersin; 320 gece garanti edilemez. Telefon kapalıyken uygulama çalışmaz.", color = Muted, modifier = Modifier.padding(16.dp), fontSize = 12.sp)
                        }
                        Button(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.roblox.com/games/")) ) }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Roblox oyunlarını aç") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("T BOT • Veriler bu cihazda saklanır", color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    focusedBorderColor = Blue, unfocusedBorderColor = Muted
)

@Composable
private fun GoalButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Blue)
    ) { Text(label, fontSize = 11.sp) }
}

@Composable
private fun TabButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) Blue.copy(alpha = .22f) else Panel, contentColor = if (selected) Blue else Muted),
        shape = RoundedCornerShape(12.dp)) { Text(label, fontSize = 11.sp) }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Muted, fontSize = 12.sp)
            Text(value, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CounterCard(title: String, value: Int, plus: () -> Unit, minus: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Muted, fontSize = 12.sp)
                Text(value.toString(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = minus) { Text("−") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = plus) { Text("+") }
        }
    }
}

@Composable
private fun SafetyItem(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("✓", color = Blue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            Text(text, color = Color.White, fontSize = 14.sp)
        }
    }
}
