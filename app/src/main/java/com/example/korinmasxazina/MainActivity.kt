package com.example.korinmasxazina

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.random.Random

data class Daraja(
    val raqam: Int,
    val olcham: Int,
    val tuzoqSoni: Int,
    val boshJon: Int,
    val boshRadar: Int
)

val darajalar = listOf(
    Daraja(raqam = 1, olcham = 4, tuzoqSoni = 2, boshJon = 3, boshRadar = 8),
    Daraja(raqam = 2, olcham = 5, tuzoqSoni = 4, boshJon = 3, boshRadar = 10),
    Daraja(raqam = 3, olcham = 6, tuzoqSoni = 6, boshJon = 4, boshRadar = 12),
    Daraja(raqam = 4, olcham = 6, tuzoqSoni = 8, boshJon = 4, boshRadar = 12)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF38BDF8),
                    background = Color(0xFF0F172A),
                    surface = Color(0xFF1E293B)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    KorinmasXazinaOyini()
                }
            }
        }
    }
}

@Composable
fun KorinmasXazinaOyini() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("korinmas_xazina_prefs", Context.MODE_PRIVATE)
    }

    var jamiGalaba by remember { mutableStateOf(prefs.getInt("jami_galaba", 0)) }
    var engYuqoriDaraja by remember { mutableStateOf(prefs.getInt("eng_yuqori_daraja", 1)) }
    var qoidalarOchiq by remember { mutableStateOf(false) }

    var darajaIndex by remember { mutableStateOf(0) }
    val joriyDaraja = darajalar[darajaIndex]

    var xazina by remember {
        mutableStateOf(Pair(Random.nextInt(joriyDaraja.olcham), Random.nextInt(joriyDaraja.olcham)))
    }
    var tuzoqlar by remember {
        mutableStateOf(yangiTuzoqlar(joriyDaraja.olcham, xazina, joriyDaraja.tuzoqSoni))
    }
    var jonlar by remember { mutableStateOf(joriyDaraja.boshJon) }
    var radarQuvvati by remember { mutableStateOf(joriyDaraja.boshRadar) }
    var ochilganlar by remember { mutableStateOf(setOf<Pair<Int, Int>>()) }
    var radarKatak by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var faqatTebranish by remember { mutableStateOf(false) }
    var xabar by remember { mutableStateOf("Silab skanerlang, bosib oching!") }
    var gridSize by remember { mutableStateOf(IntSize.Zero) }

    val yutdi = xazina in ochilganlar
    val yutqazdi = jonlar <= 0
    val oyinTugadi = yutdi || yutqazdi

    fun oyinniYangila(yangiIndex: Int) {
        darajaIndex = yangiIndex
        val d = darajalar[yangiIndex]
        val yangiXazina = Pair(Random.nextInt(d.olcham), Random.nextInt(d.olcham))
        xazina = yangiXazina
        tuzoqlar = yangiTuzoqlar(d.olcham, yangiXazina, d.tuzoqSoni)
        jonlar = d.boshJon
        radarQuvvati = d.boshRadar
        ochilganlar = emptySet()
        radarKatak = null
        xabar = "${d.raqam}-daraja: Silab skanerlang, bosib oching!"
    }

    fun katakniOch(katak: Pair<Int, Int>) {
        if (oyinTugadi || katak in ochilganlar) return
        ochilganlar = ochilganlar + katak

        when {
            katak == xazina -> {
                jamiGalaba++
                val keyingiDaraja = minOf(darajalar.size, joriyDaraja.raqam + 1)
                if (keyingiDaraja > engYuqoriDaraja) {
                    engYuqoriDaraja = keyingiDaraja
                }
                prefs.edit()
                    .putInt("jami_galaba", jamiGalaba)
                    .putInt("eng_yuqori_daraja", engYuqoriDaraja)
                    .apply()

                xabar = if (darajaIndex == darajalar.lastIndex) {
                    "TABRIKLAYMIZ! Barcha darajalarni yutdingiz!"
                } else {
                    "TOPDINGIZ! Keyingi darajaga o‘ting."
                }
                ritmliTebrat(context, longArrayOf(0, 120, 60, 120, 60, 300))
            }
            katak in tuzoqlar -> {
                jonlar--
                xabar = if (jonlar <= 0) {
                    "O‘yin tugadi! Tuzoqqa tushdingiz."
                } else {
                    "Tuzoq! $jonlar ta jon qoldi."
                }
                ritmliTebrat(context, longArrayOf(0, 400))
            }
            else -> {
                val (naqsh, izoh) = katakSignali(katak, xazina, tuzoqlar)
                ritmliTebrat(context, naqsh)
                xabar = if (faqatTebranish) "Tebranish ritmiga e’tibor bering..." else izoh
            }
        }
    }

    fun radarniIshlat(katak: Pair<Int, Int>) {
        if (oyinTugadi || katak in ochilganlar) return
        if (radarQuvvati <= 0) {
            xabar = "📡 Radar quvvati tugadi! Endi bosib oching."
            return
        }
        radarQuvvati--
        val (naqsh, izoh) = katakSignali(katak, xazina, tuzoqlar)
        ritmliTebrat(context, naqsh)
        xabar = if (faqatTebranish) {
            "📡 Skanerlandi ($radarQuvvati qoldi)..."
        } else {
            "📡 $izoh"
        }
    }

    val joriyOnTap by rememberUpdatedState { pos: Offset ->
        katakTop(pos, gridSize, joriyDaraja.olcham)?.let { katakniOch(it) }
    }
    val joriyOnDrag by rememberUpdatedState { pos: Offset ->
        val katak = katakTop(pos, gridSize, joriyDaraja.olcham)
        if (katak != null && katak != radarKatak) {
            radarKatak = katak
            radarniIshlat(katak)
        }
    }

    if (qoidalarOchiq) {
        AlertDialog(
            onDismissRequest = { qoidalarOchiq = false },
            title = { Text("O‘yin qoidalari") },
            text = {
                Text(
                    "• Silang (📡): Barmoqni kataklar ustida yurgizib tebranishni sezing (katak ochilmaydi).\n" +
                    "• Bosing: Katakni ochadi.\n\n" +
                    "Tebranish tili:\n" +
                    "• 1 ta uzun: Xazina yaqin!\n" +
                    "• 2 ta qisqa «tuk-tuk»: Atrofda tuzoq bor!\n" +
                    "• Uzun + 2 ta qisqa: Ikkalasi ham yaqin!"
                )
            },
            confirmButton = {
                TextButton(onClick = { qoidalarOchiq = false }) {
                    Text("Tushunarli")
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Ko‘rinmas Xazina — ${joriyDaraja.raqam}-daraja",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "🏆 Xazinalar: $jamiGalaba   |   ⭐ Rekord: $engYuqoriDaraja-daraja",
            fontSize = 14.sp,
            color = Color(0xFF94A3B8)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Jonlar: ${"❤️".repeat(jonlar)}   |   📡 Radar: $radarQuvvati",
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "Faqat tebranish rejimi: ", fontSize = 14.sp)
            Switch(
                checked = faqatTebranish,
                onCheckedChange = { faqatTebranish = it }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(text = xabar, fontSize = 15.sp, color = Color(0xFF38BDF8))
        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .onSizeChanged { gridSize = it }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { offset -> joriyOnTap(offset) })
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset -> joriyOnDrag(offset) },
                        onDrag = { change, _ ->
                            change.consume()
                            joriyOnDrag(change.position)
                        },
                        onDragEnd = { radarKatak = null },
                        onDragCancel = { radarKatak = null }
                    )
                },
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (qator in 0 until joriyDaraja.olcham) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (ustun in 0 until joriyDaraja.olcham) {
                        val katak = Pair(qator, ustun)
                        val ochilgan = katak in ochilganlar

                        val matn = when {
                            oyinTugadi && katak == xazina -> "💎"
                            (katak in tuzoqlar) && (ochilgan || yutqazdi) -> "💥"
                            ochilgan -> "✓"
                            else -> "?"
                        }

                        val rang = when {
                            oyinTugadi && katak == xazina -> Color(0xFFD97706)
                            (katak in tuzoqlar) && (ochilgan || yutqazdi) -> Color(0xFFDC2626)
                            ochilgan -> Color(0xFF334155)
                            else -> Color(0xFF1E3A8A)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(rang)
                                .then(
                                    if (katak == radarKatak) {
                                        Modifier.border(3.dp, Color(0xFF22D3EE), RoundedCornerShape(10.dp))
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = matn,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (joriyDaraja.olcham >= 6) 16.sp else 20.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { qoidalarOchiq = true }) {
                Text("❓ Qoidalar")
            }
            Button(onClick = {
                when {
                    yutdi && darajaIndex < darajalar.lastIndex -> oyinniYangila(darajaIndex + 1)
                    yutdi -> oyinniYangila(0)
                    else -> oyinniYangila(darajaIndex)
                }
            }) {
                val tugmaMatni = when {
                    yutdi && darajaIndex < darajalar.lastIndex -> "Keyingi daraja ➡️"
                    yutdi -> "1-darajadan boshlash"
                    else -> "Qayta urinish"
                }
                Text(text = tugmaMatni)
            }
        }
    }
}

fun katakTop(offset: Offset, gridSize: IntSize, olcham: Int): Pair<Int, Int>? {
    if (gridSize.width <= 0 || gridSize.height <= 0) return null
    if (offset.x < 0f || offset.x >= gridSize.width || offset.y < 0f || offset.y >= gridSize.height) {
        return null
    }
    val ustun = ((offset.x / gridSize.width) * olcham).toInt().coerceIn(0, olcham - 1)
    val qator = ((offset.y / gridSize.height) * olcham).toInt().coerceIn(0, olcham - 1)
    return Pair(qator, ustun)
}

fun katakSignali(
    katak: Pair<Int, Int>,
    xazina: Pair<Int, Int>,
    tuzoqlar: Set<Pair<Int, Int>>
): Pair<LongArray, String> {
    val xazinaMasofa = abs(katak.first - xazina.first) + abs(katak.second - xazina.second)
    val tuzoqYaqin = tuzoqlar.any {
        abs(katak.first - it.first) + abs(katak.second - it.second) <= 1
    }

    return when {
        xazinaMasofa <= 1 && tuzoqYaqin ->
            longArrayOf(0, 220, 100, 60, 60, 60) to "Ham xazina, ham xavf yaqin!"
        tuzoqYaqin ->
            longArrayOf(0, 60, 70, 60) to "Ehtiyot bo‘ling, atrofda tuzoq bor!"
        xazinaMasofa <= 1 ->
            longArrayOf(0, 250) to "Juda issiq! Xazina shundoq shu atrofda!"
        xazinaMasofa == 2 ->
            longArrayOf(0, 100) to "Iliq... Yaqinlashyapsiz"
        else ->
            longArrayOf(0, 35) to "Sovuq — uzoqdasiz"
    }
}

fun yangiTuzoqlar(olcham: Int, xazina: Pair<Int, Int>, soni: Int): Set<Pair<Int, Int>> {
    val barchaKataklar = mutableListOf<Pair<Int, Int>>()
    for (q in 0 until olcham) {
        for (u in 0 until olcham) {
            val katak = Pair(q, u)
            if (katak != xazina) barchaKataklar.add(katak)
        }
    }
    return barchaKataklar.shuffled().take(soni).toSet()
}

fun ritmliTebrat(context: Context, naqsh: LongArray) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    vibrator.vibrate(VibrationEffect.createWaveform(naqsh, -1))
}
