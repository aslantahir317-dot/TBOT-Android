package com.tbot.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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

private val Night = Color(0xFF080D1B)
private val Panel = Color(0xFF141D33)
private val Blue = Color(0xFF36A3FF)
private val Purple = Color(0xFF9167FF)
private val Muted = Color(0xFF9AA8C4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TBotApp() }
    }
}

@Composable
fun TBotApp() {
    var eggs by remember { mutableIntStateOf(0) }
    var coins by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Night,
            surface = Panel,
            primary = Blue,
            secondary = Purple
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Night) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("T BOT", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                        Text("OYUN TAKİP ASİSTANI", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
                    }
                    Surface(color = Blue.copy(alpha = 0.15f), shape = RoundedCornerShape(50)) {
                        Text("● HAZIR", color = Blue, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), fontSize = 11.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabButton("Takip", tab == 0, Modifier.weight(1f)) { tab = 0 }
                    TabButton("Anket güvenliği", tab == 1, Modifier.weight(1f)) { tab = 1 }
                }

                if (tab == 0) {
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
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Hedefini veya notunu yaz…", color = Muted) },
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Blue,
                                    unfocusedBorderColor = Muted
                                )
                            )
                            Text("Bu sayaçlar elle güncellenir; oyun hesabına bağlanmaz.", color = Muted, fontSize = 12.sp)
                        }
                    }
                } else {
                    Text("Robux anket güvenliği", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Bir ankete başlamadan önce bunları kontrol et:", color = Muted)
                    SafetyItem("Şifreni veya iki aşamalı doğrulama kodunu isteyen anketi kapat.")
                    SafetyItem("Roblox oturum çerezi veya hesap erişimi isteyen sitelerden uzak dur.")
                    SafetyItem("Ödül, yaş ve ülke koşullarını önceden oku.")
                    SafetyItem("Gerçek bilgilerini kullan; cevapları otomatikleştirme veya uydurma.")
                    SafetyItem("Ödül için ön ödeme isteyen tekliflere güvenme.")
                    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                        Text(
                            "T BOT anketleri senin yerine doldurmaz ve Robux garantisi vermez. Yalnızca güvenlik kontrolü yapmana yardımcı olur.",
                            color = Color.White,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("T BOT • Yerel takip modu", color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

@Composable
private fun TabButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Blue.copy(alpha = 0.22f) else Panel,
            contentColor = if (selected) Blue else Muted
        ),
        shape = RoundedCornerShape(12.dp)
    ) { Text(label, fontSize = 12.sp) }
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
