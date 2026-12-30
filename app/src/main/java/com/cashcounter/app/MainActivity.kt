package com.cashcounter.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private data class Denom(val cents: Int, val label: String, val kind: String)
private data class CurrencyOption(val code: String, val name: String, val symbol: String)

private val zeroDecimalCurrencies = setOf("COP", "CLP", "JPY")

private val currencyOptions = listOf(
    CurrencyOption("USD", "Dólar estadounidense", "$"),
    CurrencyOption("EUR", "Euro", "€"),
    CurrencyOption("COP", "Peso colombiano", "$"),
    CurrencyOption("PEN", "Sol peruano", "S/"),
    CurrencyOption("MXN", "Peso mexicano", "$"),
    CurrencyOption("ARS", "Peso argentino", "$"),
    CurrencyOption("CLP", "Peso chileno", "$"),
    CurrencyOption("BRL", "Real brasileño", "R$"),
    CurrencyOption("GBP", "Libra esterlina", "£"),
    CurrencyOption("CAD", "Dólar canadiense", "$"),
    CurrencyOption("AUD", "Dólar australiano", "$"),
    CurrencyOption("JPY", "Yen japonés", "¥"),
    CurrencyOption("CNY", "Yuan chino", "¥"),
    CurrencyOption("INR", "Rupia india", "₹"),
    CurrencyOption("BDT", "Taka bangladesí", "৳")
)

private fun presets(code: String): List<Denom> {
    val valuesAndBillFloor = when (code) {
        "USD" -> listOf(10000, 5000, 2000, 1000, 500, 100, 50, 25, 10, 5, 1) to 500
        "EUR" -> listOf(50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50, 20, 10, 5, 2, 1) to 500
        "COP" -> listOf(10000000, 5000000, 2000000, 1000000, 500000, 200000, 100000, 50000, 20000, 10000, 5000) to 100000
        "PEN" -> listOf(20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50, 20, 10) to 1000
        "MXN" -> listOf(100000, 50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50, 20, 10) to 2000
        "ARS" -> listOf(100000, 50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50, 25, 10, 5, 1) to 1000
        "CLP" -> listOf(2000000, 1000000, 500000, 200000, 100000, 50000, 10000, 5000, 1000) to 100000
        "BRL" -> listOf(20000, 10000, 5000, 2000, 1000, 500, 250, 100, 50, 25, 10, 5, 1) to 1000
        "GBP" -> listOf(50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50, 20, 10, 5, 2, 1) to 500
        "CAD", "AUD" -> listOf(10000, 5000, 2000, 1000, 500, 200, 100, 50, 25, 10, 5, 1) to 500
        "JPY" -> listOf(1000000, 500000, 200000, 100000, 50000, 10000, 5000, 1000, 500) to 100000
        "CNY" -> listOf(10000, 5000, 2000, 1000, 500, 200, 100, 50, 20, 10, 5, 1) to 1000
        "INR" -> listOf(200000, 50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50, 25, 10, 5, 1) to 10000
        "BDT" -> listOf(100000, 50000, 20000, 10000, 5000, 2000, 1000, 500, 200, 100, 50, 25, 10, 5, 1) to 1000
        else -> listOf(10000, 5000, 2000, 1000, 500, 200, 100, 50, 25, 10, 5, 1) to 500
    }
    val (values, billFloor) = valuesAndBillFloor
    return values.distinct().sortedDescending().map { value ->
        Denom(value, denomLabel(value, code), if (value >= billFloor) "bill" else "coin")
    }
}

private fun denomLabel(value: Int, code: String): String {
    val opt = currencyOptions.firstOrNull { it.code == code }
    val sym = opt?.symbol ?: code
    return if (value % 100 == 0) "$sym${value / 100}" else "$sym${String.format(Locale.US, "%.2f", value / 100.0)}"
}

private fun money(cents: Int, code: String, language: String = "es"): String {
    val opt = currencyOptions.firstOrNull { it.code == code }
    val decimalDigits = if (code in zeroDecimalCurrencies) 0 else 2
    val locale = when (language) {
        "en", "zh", "hi", "bn" -> Locale.US
        "fr" -> Locale.FRANCE
        "pt-BR" -> Locale("pt", "BR")
        "pt-PT" -> Locale("pt", "PT")
        else -> Locale("es", "EC")
    }
    val amount = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = decimalDigits
        maximumFractionDigits = decimalDigits
    }.format(cents / 100.0)
    return "${opt?.symbol ?: code} $amount"
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(this@MainActivity, InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).build()) {
                Log.d("CashCounterAds", "SDK de anuncios inicializado")
            }
        }
        setContent { CashCounterApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CashCounterApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cash_counter_settings", Context.MODE_PRIVATE) }
    var language by remember { mutableStateOf(prefs.getString("language", "es") ?: "es") }
    var themeChoice by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
    var currencyCode by remember { mutableStateOf(prefs.getString("currency", "USD") ?: "USD") }
    var accentHex by remember { mutableStateOf(prefs.getString("accent", "#176B5B") ?: "#176B5B") }
    var dynamicColor by remember { mutableStateOf(prefs.getBoolean("dynamic_color", false)) }
    var configured by remember { mutableStateOf(prefs.getBoolean("currency_configured", false)) }
    val tutorialSeenState = remember { mutableStateOf(prefs.getBoolean("tutorial_seen", false)) }
    var showTutorial by remember { mutableStateOf(!tutorialSeenState.value) }
    var tab by remember { mutableIntStateOf(0) }
    var previousTab by remember { mutableIntStateOf(0) }
    var showCurrencyDialog by remember { mutableStateOf(!configured) }
    var pendingCode by remember { mutableStateOf(currencyCode) }
    var confirmCurrencyChange by remember { mutableStateOf(false) }

    val denominations = remember(currencyCode) { presets(currencyCode) }
    val counts = remember(currencyCode, denominations) {
        mutableStateMapOf<Int, Int>().apply {
            denominations.forEach { d ->
                put(d.cents, prefs.getInt("count_${currencyCode}_${d.cents}", 0))
            }
        }
    }

    LaunchedEffect(counts.toMap(), currencyCode) {
        val editor = prefs.edit()
        denominations.forEach { d ->
            editor.putInt("count_${currencyCode}_${d.cents}", counts[d.cents] ?: 0)
        }
        editor.apply()
    }

    val total = denominations.sumOf { it.cents * (counts[it.cents] ?: 0) }
    val bills = denominations.filter { it.kind == "bill" }.sumOf { it.cents * (counts[it.cents] ?: 0) }
    val coins = total - bills

    BackHandler(enabled = tab == 2) { tab = previousTab }

    val dark = when (themeChoice) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val accent = remember(accentHex) {
        runCatching { Color(android.graphics.Color.parseColor(accentHex)) }.getOrDefault(Color(0xFF176B5B))
    }
        val scheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context).copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color(0xFF0E0E0E),
            surfaceContainerLow = Color.Black,
            surfaceVariant = Color(0xFF141414)
        ) else dynamicLightColorScheme(context).copy(
            background = Color.White,
            surface = Color.White
        )
    } else if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = accent.copy(alpha = .78f),
            tertiary = accent.copy(alpha = .58f),
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color(0xFF0E0E0E),
            surfaceContainerLow = Color.Black,
            surfaceVariant = Color(0xFF141414),
            outlineVariant = Color(0xFF242424),
            onSurface = Color.White,
            onBackground = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent,
            secondary = accent.copy(alpha = .78f),
            tertiary = accent.copy(alpha = .58f),
            onPrimary = Color.White,
            background = Color.White,
            surface = Color.White,
            surfaceContainer = Color(0xFFF6F7F7),
            surfaceContainerLow = Color.White,
            surfaceVariant = Color(0xFFF1F3F2),
            outlineVariant = Color(0xFFE0E3E2),
            onSurface = Color(0xFF171717)
        )
    }

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (tab != 2) TopAppBar(
                    title = {
                        Column {
                            Text("Cash Counter", fontWeight = FontWeight.Bold, fontSize = 21.sp)
                            Text(
                                tr(language, "Control de efectivo", "Cash management", "现金管理", "नकद प्रबंधन", "Gestion des espèces", "নগদ ব্যবস্থাপনা", "Gestão de dinheiro", "Gestão de dinheiro"),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { previousTab = tab; tab = 2 }) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = tr(language, "Configuración", "Settings", "设置", "सेटिंग्स", "Paramètres", "সেটিংস", "Configurações", "Definições")
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            bottomBar = {
                if (tab != 2) Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .background(MaterialTheme.colorScheme.background),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            tr(language, "Contar", "Count", "计数", "गिनें", "Compter", "গণনা", "Contar", "Contar") to 0,
                            tr(language, "Cambio", "Change", "找零", "बदलाव", "Monnaie", "খুচরা", "Troco", "Troco") to 1
                        ).forEach { (label, destination) ->
                            val selected = tab == destination
                            val tabBg by animateColorAsState(
                                if (selected) accent.copy(alpha = .18f) else Color.Transparent,
                                label = "tabBg"
                            )
                            Column(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 16.dp, vertical = 3.dp)
                                    .background(tabBg, RoundedCornerShape(9.dp))
                                    .clickable { tab = destination },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth(.40f)
                                        .height(2.5.dp)
                                        .background(
                                            if (selected) Color(0xFFE53935) else Color.Transparent,
                                            RoundedCornerShape(3.dp)
                                        )
                                )
                            }
                        }
                    }
                    CashCounterBannerAd(compact = true)
                }
            }
        ) { padding ->
            when (tab) {
                0 -> CountScreen(
                    Modifier.padding(padding),
                    denominations,
                    counts,
                    total,
                    bills,
                    coins,
                    language,
                    currencyCode,
                    dark
                )
                1 -> ChangeScreen(
                    Modifier.padding(padding),
                    denominations,
                    language,
                    currencyCode,
                    accent,
                    dark
                )
                else -> SettingsScreen(
                    Modifier.fillMaxSize(),
                    language,
                    themeChoice,
                    currencyCode,
                    accentHex,
                    dynamicColor,
                    onBack = { tab = previousTab },
                    onLanguage = { language = it; prefs.edit().putString("language", it).apply() },
                    onTheme = { themeChoice = it; prefs.edit().putString("theme", it).apply() },
                    onAccent = { accentHex = it; prefs.edit().putString("accent", it).apply() },
                    onDynamic = { dynamicColor = it; prefs.edit().putBoolean("dynamic_color", it).apply() },
                    onEditCurrency = { pendingCode = currencyCode; showCurrencyDialog = true },
                    onTutorial = { showTutorial = true }
                )
            }
        }

        if (showCurrencyDialog) CurrencyDialog(
            pendingCode,
            { pendingCode = it },
            language,
            firstRun = !configured,
            onDismiss = { if (configured) showCurrencyDialog = false },
            onConfirm = {
                if (configured && total > 0 && pendingCode != currencyCode) {
                    confirmCurrencyChange = true
                } else {
                    currencyCode = pendingCode
                    counts.clear()
                    prefs.edit().putString("currency", currencyCode).putBoolean("currency_configured", true).apply()
                    configured = true
                    showCurrencyDialog = false
                }
            }
        )

        if (confirmCurrencyChange) AlertDialog(
            onDismissRequest = { confirmCurrencyChange = false },
            title = {
                Text(tr(language, "Hay un conteo en curso", "A count is in progress", "计数正在进行", "गिनती जारी है", "Un comptage est en cours", "গণনা চলছে", "Há uma contagem em andamento", "Está a decorrer uma contagem"))
            },
            text = {
                Text(tr(language, "Para cambiar de moneda debes borrar el conteo actual.", "To change currency, the current count must be cleared.", "更改货币前必须清除当前计数。", "मुद्रा बदलने के लिए वर्तमान गणना साफ़ करनी होगी।", "Pour changer de devise, le comptage actuel doit être effacé.", "মুদ্রা পরিবর্তন করতে বর্তমান গণনা মুছতে হবে।", "Para mudar a moeda, é necessário limpar a contagem atual.", "Para mudar a moeda, é necessário limpar a contagem atual."))
            },
            confirmButton = {
                TextButton(onClick = {
                    val editor = prefs.edit()
                    denominations.forEach { editor.remove("count_${currencyCode}_${it.cents}") }
                    editor.apply()
                    counts.clear()
                    currencyCode = pendingCode
                    prefs.edit().putString("currency", currencyCode).putBoolean("currency_configured", true).apply()
                    configured = true
                    confirmCurrencyChange = false
                    showCurrencyDialog = false
                }) {
                    Text(tr(language, "Borrar conteo y continuar", "Clear count and continue", "清除并继续", "गणना मिटाएँ और जारी रखें", "Effacer et continuer", "মুছুন এবং চালিয়ে যান", "Limpar e continuar", "Limpar e continuar"))
                }
            },
            dismissButton = {
                              TextButton(onClick = { confirmCurrencyChange = false; showCurrencyDialog = false }) {
                    Text(tr(language, "Cancelar", "Cancel", "取消", "रद्द करें", "Annuler", "বাতিল", "Cancelar", "Cancelar"))
                }
            }
        )

        if (showTutorial) TutorialDialog(language, onClose = {
            showTutorial = false
            if (!tutorialSeenState.value) {
                tutorialSeenState.value = true
                prefs.edit().putBoolean("tutorial_seen", true).apply()
            }
        })
    }
}

private fun tr(
    lang: String,
    es: String,
    en: String,
    zh: String,
    hi: String,
    fr: String,
    bn: String,
    ptBr: String,
    ptPt: String
): String = when (lang) {
    "zh" -> zh
    "hi" -> hi
    "fr" -> fr
    "bn" -> bn
    "pt-BR" -> ptBr
    "pt-PT" -> ptPt
    "en" -> en
    else -> es
}

@Composable
private fun CashCounterBannerAd(compact: Boolean = false) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val activity = remember(context) { context.findActivity() }
    val adView = remember { AdView(context) }
    val widthDp = (context.resources.displayMetrics.widthPixels / context.resources.displayMetrics.density).toInt().coerceAtLeast(320)
    val adSize = remember(widthDp, activity) {
        activity?.let { AdSize.getLargeAnchoredAdaptiveBannerAdSize(it, widthDp) }
    }
    LaunchedEffect(adSize, isPreview) {
        if (!isPreview && adSize != null) {
            val id = if (BuildConfig.DEBUG) "ca-app-pub-3940256099942544/9214589741" else BuildConfig.ADMOB_BANNER_ID
            val request = BannerAdRequest.Builder(id, adSize).build()
            val callback = object : AdLoadCallback<BannerAd> {
                override fun onAdLoaded(ad: BannerAd) {
                    Log.d("CashCounterAds", "Banner cargado")
                }
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.w("CashCounterAds", "Error de banner: $adError")
                }
            }
            adView.loadAd(request, callback)
        }
    }
    DisposableEffect(adView) { onDispose { adView.destroy() } }
    if (!isPreview && adSize != null) {
        AndroidView(
            factory = { adView },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (compact) 52.dp else 90.dp)
        )
    }
}

private fun buildShareSummary(
    denoms: List<Denom>,
    counts: Map<Int, Int>,
    total: Int,
    bills: Int,
    coins: Int,
    language: String,
    code: String
): String {
    val title = "Cash Counter ($code)"
    val totalLabel = tr(language, "Total contado", "Total counted", "已计总额", "कुल गिनती", "Total compté", "মোট গণনা", "Total contado", "Total contado")
    val billsLabel = tr(language, "Billetes", "Bills", "纸币", "नोट", "Billets", "নোট", "Notas", "Notas")
    val coinsLabel = tr(language, "Monedas", "Coins", "硬币", "सिक्के", "Pièces", "কয়েন", "Moedas", "Moedas")
    val itemsLabel = tr(language, "Piezas", "Items", "张数", "वस्तुएँ", "Articles", "টি", "Unidades", "Unidades")
    val totalItems = denoms.sumOf { counts[it.cents] ?: 0 }

    val lines = buildString {
        appendLine(title)
        appendLine("━━━━━━━━━━━━━━")
        appendLine("$totalLabel: ${money(total, code, language)}")
        appendLine("$billsLabel: ${money(bills, code, language)} | $coinsLabel: ${money(coins, code, language)}")
        appendLine("$itemsLabel: $totalItems")
        val activeDenoms = denoms.filter { (counts[it.cents] ?: 0) > 0 }
        if (activeDenoms.isNotEmpty()) {
            appendLine()
            activeDenoms.forEach { d ->
                val qty = counts[d.cents] ?: 0
                appendLine("• ${d.label} × $qty = ${money(d.cents * qty, code, language)}")
            }
        }
    }
    return lines.trimEnd()
}

@Composable
private fun CountScreen(
    modifier: Modifier,
    denoms: List<Denom>,
    counts: MutableMap<Int, Int>,
    total: Int,
    bills: Int,
    coins: Int,
    language: String,
    code: String,
    dark: Boolean
) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    val shareLabel = tr(language, "Compartir", "Share", "分享", "साझा करें", "Partager", "শেয়ার", "Compartilhar", "Partilhar")

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    tr(language, "TOTAL CONTADO", "TOTAL COUNTED", "已计总额", "कुल गिनती", "TOTAL COMPTÉ", "মোট গণনা", "TOTAL CONTADO", "TOTAL CONTADO"),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .82f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    money(total, code, language),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SummaryItem(tr(language, "Billetes", "Bills", "纸币", "नोट", "Billets", "নোট", "Notas", "Notas"), money(bills, code, language))
                    SummaryItem(tr(language, "Monedas", "Coins", "硬币", "सिक्के", "Pièces", "কয়েন", "Moedas", "Moedas"), money(coins, code, language))
                    SummaryItem(tr(language, "Piezas", "Items", "张数", "वस्तुएँ", "Articles", "টি", "Unidades", "Unidades"), denoms.sumOf { counts[it.cents] ?: 0 }.toString())
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                tr(language, "Denominaciones", "Denominations", "面额", "मूल्यवर्ग", "Coupures", "মূল্যমান", "Denominações", "Denominações"),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(
                    onClick = {
                        val text = buildShareSummary(denoms, counts, total, bills, coins, language, code)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Cash Counter ($code)")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, shareLabel))
                    },
                    enabled = total > 0,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = shareLabel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        shareLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = { confirmClear = true },
                    enabled = total > 0,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.DeleteSweep, null, tint = if (total > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        tr(language, "Borrar todo", "Clear", "全部清除", "सब साफ़ करें", "Tout effacer", "সব মুছুন", "Limpar tudo", "Limpar tudo"),
                        color = if (total > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Row(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "bill" to denoms.filter { it.kind == "bill" },
                "coin" to denoms.filter { it.kind == "coin" }
            ).forEach { (kind, list) ->
                Column(Modifier.weight(1f)) {
                    Text(
                        if (kind == "bill") tr(language, "BILLETES", "BILLS", "纸币", "नोट", "BILLETS", "নোট", "NOTAS", "NOTAS")
                        else tr(language, "MONEDAS", "COINS", "硬币", "सिक्के", "PIÈCES", "কয়েন", "MOEDAS", "MOEDAS"),
                        modifier = Modifier.padding(start = 2.dp, bottom = 5.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    list.forEach { d ->
                                              DenominationRow(d, counts[d.cents] ?: 0, language, code, dark) {
                            counts[d.cents] = it.coerceIn(0, 99999)
                        }
                    }
                }
            }
        }
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(tr(language, "¿Borrar todo el conteo?", "Clear count?", "清除全部计数？", "पूरी गिनती मिटाएँ?", "Effacer le comptage ?", "সব গণনা মুছবেন?", "Limpar toda a contagem?", "Limpar toda a contagem?")) },
        text = { Text(tr(language, "Se pondrán en cero todas las cantidades.", "All quantities will be reset.", "所有数量将重置为零。", "सभी मात्राएँ शून्य हो जाएँगी।", "Toutes les quantités seront remises à zéro.", "সব পরিমাণ শূন্য হয়ে যাবে।", "Todas as quantidades serão repostas a zero.", "Todas as quantidades serão repostas a zero.")) },
        confirmButton = {
            TextButton(onClick = { denoms.forEach { counts[it.cents] = 0 }; confirmClear = false }) {
                Text(tr(language, "Borrar", "Clear", "清除", "मिटाएँ", "Effacer", "মুছুন", "Limpar", "Limpar"))
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmClear = false }) {
                Text(tr(language, "Cancelar", "Cancel", "取消", "रद्द करें", "Annuler", "বাতিল", "Cancelar", "Cancelar"))
            }
        }
    )
}

@Composable
private fun SummaryItem(label: String, value: String) {
    Column {
        Text(label, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .75f), fontSize = 10.sp)
        Text(value, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
private fun DenominationRow(
    d: Denom,
    count: Int,
    language: String,
    code: String,
    dark: Boolean,
    onChange: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var text by remember(d.cents, count) { mutableStateOf(count.toString()) }
    val cardBg = if (dark) Color(0xFF101010) else MaterialTheme.colorScheme.surfaceContainer
    val borderColor = if (dark) Color(0xFF222222) else MaterialTheme.colorScheme.outlineVariant

    Card(
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(d.label, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                IconButton(
                    onClick = {
                        val next = (count - 1).coerceAtLeast(0)
                        if (next != count) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChange(next)
                        text = next.toString()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.Default.Remove,
                        tr(language, "Restar", "Subtract", "减少", "घटाएँ", "Soustraire", "বিয়োগ", "Subtrair", "Subtrair"),
                        modifier = Modifier.size(16.dp)
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw ->
                        if (raw.all(Char::isDigit)) {
                            text = raw
                            onChange(raw.toIntOrNull()?.coerceAtMost(99999) ?: 0)
                        }
                    },
                    modifier = Modifier
                        .width(58.dp)
                        .onFocusChanged {
                            if (it.isFocused && text == "0") text = ""
                            else if (!it.isFocused && text.isBlank()) text = "0"
                        },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                IconButton(
                    onClick = {
                        val next = (count + 1).coerceAtMost(99999)
                        if (next != count) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChange(next)
                        text = next.toString()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        tr(language, "Sumar", "Add", "增加", "जोड़ें", "Ajouter", "যোগ", "Somar", "Somar"),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                money(d.cents * count, code, language),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ChangeScreen(
    modifier: Modifier,
    denoms: List<Denom>,
    language: String,
    code: String,
    accent: Color,
    dark: Boolean
) {
    var saleText by remember(code) { mutableStateOf("") }
    var receivedText by remember(code) { mutableStateOf("") }
    val sale = parseMoney(saleText, code)
    val received = parseMoney(receivedText, code)
    val change = (received - sale).coerceAtLeast(0)
    val breakdown = remember(denoms) {
        mutableStateMapOf<Int, Int>().apply { denoms.forEach { d -> put(d.cents, 0) } }
    }
    val breakdownTotal = denoms.sumOf { it.cents * (breakdown[it.cents] ?: 0) }
    val delta = change - breakdownTotal
    val alertShake = remember { Animatable(0f) }

    LaunchedEffect(delta) {
        if (delta != 0) {
            alertShake.snapTo(0f)
            alertShake.animateTo(0.01f, keyframes {
                durationMillis = 360
                0f at 0
                -8f at 60
                8f at 120
                -6f at 180
                6f at 240
                0.01f at 360
            })
        } else alertShake.snapTo(0f)
    }

    val alertColor = remember(accent) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(accent.toArgb(), hsv)
        hsv[0] = (hsv[0] + 180f) % 360f
        hsv[1] = maxOf(hsv[1], 0.78f)
        hsv[2] = 0.98f
        Color(android.graphics.Color.HSVToColor(hsv))
    }

    val statusText = when {
        delta == 0 -> tr(language, "Cambio completo", "Exact change", "金额准确", "सटीक छुट्टा", "Montant exact", "সঠিক খুচরা", "Troco exato", "Troco exato")
        delta > 0 -> tr(language, "Te falta entregar: ", "Still to give: ", "还需交付：", "अभी देना बाकी: ", "Il reste à rendre : ", "এখনও দিতে হবে: ", "Falta entregar: ", "Falta entregar: ") + money(delta, code, language)
        else -> tr(language, "Estás entregando de más: ", "You are giving too much: ", "多交付了：", "आप अधिक दे रहे हैं：", "Vous donnez trop : ", "আপনি বেশি দিচ্ছেন: ", "Está a entregar a mais: ", "Está a entregar a mais: ") + money(-delta, code, language)
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            tr(language, "Calculadora de cambio", "Change calculator", "找零计算器", "खुल्ले पैसे कैलकुलेटर", "Calculatrice de monnaie", "খুচরা ক্যালকুলেটর", "Calculadora de troco", "Calculadora de troco"),
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            tr(language, "Ingresa el valor de la compra y cuánto recibiste.", "Enter purchase and received amounts.", "输入购买金额和收到的金额。", "खरीद की राशि और प्राप्त धन दर्ज करें।", "Saisissez le montant de l’achat et celui reçu.", "কেনার পরিমাণ ও প্রাপ্ত টাকা লিখুন।", "Insira o valor da compra e quanto recebeu.", "Insira o valor da compra e quanto recebeu."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoneyInput(
                tr(language, "Total de compra", "Purchase total", "购买总额", "खरीद कुल", "Total achat", "মোট কেনা", "Total da compra", "Total da compra"),
                saleText,
                code,
                Modifier.weight(1f)
            ) { saleText = it }
            MoneyInput(
                tr(language, "Dinero recibido", "Money received", "收到金额", "प्राप्त धन", "Montant reçu", "প্রাপ্ত টাকা", "Dinheiro recebido", "Dinheiro recebido"),
                receivedText,
                code,
                Modifier.weight(1f)
            ) { receivedText = it }
        }

        Card(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        tr(language, "TE FALTA POR ENTREGAR", "STILL TO GIVE", "还需交付", "अभी देना बाकी", "RESTE À RENDRE", "এখনও দিতে হবে", "FALTA ENTREGAR", "FALTA ENTREGAR"),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .82f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        money(change, code, language),
                        color = alertColor,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (received > 0 && received < sale) {
                        Text(
                            tr(language, "El dinero recibido no alcanza.", "Insufficient amount received.", "收到的金额不足。", "प्राप्त धन अपर्याप्त है।", "Montant reçu insuffisant।", "প্রাপ্ত টাকা যথেষ্ট নয়।", "O valor recebido é insuficiente.", "O valor recebido é insuficiente."),
                            color = Color(0xFFFFE0B2),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        statusText,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .offset(x = alertShake.value.dp),
                        color = if (delta == 0) MaterialTheme.colorScheme.onPrimary else alertColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { denoms.forEach { breakdown[it.cents] = 0 } },
                        modifier = Modifier.size(34.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = tr(language, "Borrar todo el desglose", "Clear entire breakdown", "清除全部明细", "पूरा विवरण मिटाएँ", "Effacer tout le détail", "সব হিসাব মুছুন", "Limpar toda a distribuição", "Limpar toda a distribuição"),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            var rem = change
                            denoms.forEach { d ->
                                val q = rem / d.cents
                                breakdown[d.cents] = q
                                rem %= d.cents
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                tr(language, "Automático", "Automatic", "自动", "स्वचालित", "Automatique", "স্বয়ংক্রিয়", "Automático", "Automático"),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Text(
                tr(language, "BILLETES Y MONEDAS", "BILLS AND COINS", "纸币和硬币", "नोट और सिक्के", "BILLETS ET PIÈCES", "নোট ও কয়েন", "NOTAS E MOEDAS", "NOTAS E MOEDAS"),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
            )
            Row(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "bill" to denoms.filter { it.kind == "bill" },
                    "coin" to denoms.filter { it.kind == "coin" }
                ).forEach { (kind, list) ->
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (kind == "bill") tr(language, "BILLETES", "BILLS", "纸币", "नोट", "BILLETS", "নোট", "NOTAS", "NOTAS")
                            else tr(language, "MONEDAS", "COINS", "硬币", "सिक्के", "PIÈCES", "কয়েন", "MOEDAS", "MOEDAS"),
                            modifier = Modifier.padding(start = 2.dp, bottom = 5.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        list.forEach { d ->
                            DenominationRow(d, breakdown[d.cents] ?: 0, language, code, dark) {
                                breakdown[d.cents] = it.coerceIn(0, 99999)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoneyInput(
    label: String,
    value: String,
    code: String,
    modifier: Modifier = Modifier,
    onValue: (String) -> Unit
) {
    val symbol = currencyOptions.firstOrNull { it.code == code }?.symbol ?: code
    val allowDecimals = code !in zeroDecimalCurrencies
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val sanitized = sanitizeMoneyInput(raw, allowDecimals)
            if (sanitized != null) onValue(sanitized)
        },
        modifier = modifier,
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        prefix = { Text("$symbol ", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
        ),
        textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    )
}

private fun sanitizeMoneyInput(raw: String, allowDecimals: Boolean): String? {
    if (raw.isEmpty()) return ""
    val normalized = raw.replace(',', '.')
    if (!allowDecimals) {
        return if (normalized.all(Char::isDigit) && normalized.length <= 9) normalized else null
    }
    var dotSeen = false
    var decimals = 0
    for (c in normalized) {
        when {
            c.isDigit() -> {
                if (dotSeen) {
                    decimals++
                    if (decimals > 2) return null
                }
            }
            c == '.' -> {
                if (dotSeen) return null
                dotSeen = true
            }
            else -> return null
        }
    }
    return if (normalized.length <= 12) raw else null
}

private fun parseMoney(raw: String, code: String): Int {
    val clean = raw.trim().replace(",", ".")
    if (clean.isEmpty() || clean == ".") return 0
    val value = clean.toDoubleOrNull() ?: return 0
    val cents = (value * 100.0).roundToInt().coerceIn(0, 100_000_000)
    return if (code in zeroDecimalCurrencies) (cents / 100) * 100 else cents
}

@Composable
private fun SettingsScreen(
    modifier: Modifier,
    language: String,
    themeChoice: String,
    code: String,
    accentHex: String,
    dynamicColor: Boolean,
    onBack: () -> Unit,
    onLanguage: (String) -> Unit,
    onTheme: (String) -> Unit,
    onAccent: (String) -> Unit,
    onDynamic: (Boolean) -> Unit,
    onEditCurrency: () -> Unit,
    onTutorial: () -> Unit
) {
    val options = listOf(
        "es" to "Español",
        "en" to "English",
        "zh" to "中文（普通话）",
        "hi" to "हिन्दी",
        "fr" to "Français",
        "bn" to "বাংলা",
        "pt-BR" to "Português (Brasil)",
        "pt-PT" to "Português (Portugal)"
    )
    val palette = listOf(
        "#176B5B" to tr(language, "Verde", "Green", "绿色", "हरा", "Vert", "সবুজ", "Verde", "Verde"),
        "#1976D2" to tr(language, "Azul", "Blue", "蓝色", "नीला", "Bleu", "নীল", "Azul", "Azul"),
        "#7B1FA2" to tr(language, "Morado", "Purple", "紫色", "बैंगनी", "Violet", "বেগুনি", "Roxo", "Roxo"),
              "#E65100" to tr(language, "Naranja", "Orange", "橙色", "नारंगी", "Orange", "কমলা", "Laranja", "Laranja"),
        "#C62828" to tr(language, "Rojo", "Red", "红色", "लाल", "Rouge", "লাল", "Vermelho", "Vermelho"),
        "#00838F" to tr(language, "Turquesa", "Teal", "青色", "फ़िरोज़ी", "Turquoise", "ফিরোজা", "Turquesa", "Turquesa")
    )
    val themeOptions = listOf(
        "system" to tr(language, "Según el sistema", "System default", "跟随系统", "सिस्टम के अनुसार", "Selon le système", "সিস্টেম অনুযায়ী", "Padrão do sistema", "Predefinição do sistema"),
        "light" to tr(language, "Modo claro", "Light mode", "浅色模式", "लाइट मोड", "Mode clair", "লাইট মোড", "Modo claro", "Modo claro"),
        "dark" to tr(language, "Modo oscuro AMOLED", "AMOLED dark mode", "AMOLED 深色模式", "AMOLED डार्क मोड", "Mode sombre AMOLED", "AMOLED ডার্ক মোড", "Modo escuro AMOLED", "Modo escuro AMOLED")
    )

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                tr(language, "Configuración", "Settings", "设置", "सेटिंग्स", "Paramètres", "সেটিংস", "Configurações", "Definições"),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr(language, "Moneda", "Currency", "货币", "मुद्रा", "Devise", "মুদ্রা", "Moeda", "Moeda"), fontWeight = FontWeight.Bold)
                Text("${currencyOptions.firstOrNull { it.code == code }?.name ?: code} ($code)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onEditCurrency) {
                    Text(tr(language, "Cambiar moneda", "Change currency", "更改货币", "मुद्रा बदलें", "Changer de devise", "মুদ্রা পরিবর্তন", "Alterar moeda", "Alterar moeda"))
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(tr(language, "Idioma", "Language", "语言", "भाषा", "Langue", "ভাষা", "Idioma", "Idioma"), fontWeight = FontWeight.Bold)
                options.forEach { (id, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onLanguage(id) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = language == id, onClick = { onLanguage(id) })
                        Text(label)
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(tr(language, "Apariencia", "Appearance", "外观", "दिखावट", "Apparence", "চেহারা", "Aparência", "Aparência"), fontWeight = FontWeight.Bold)
                themeOptions.forEach { (v, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onTheme(v) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = themeChoice == v, onClick = { onTheme(v) })
                        Text(label)
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr(language, "Color secundario", "Accent color", "强调色", "एक्सेंट रंग", "Couleur d’accent", "অ্যাকসেন্ট রং", "Cor de destaque", "Cor de destaque"), fontWeight = FontWeight.Bold)
                Text(
                    tr(language, "Elige el color de los elementos secundarios. El fondo y el texto mantienen el contraste del tema.", "Choose the accent color. Background and text keep the theme contrast.", "选择强调色。背景和文字保持主题对比度。", "एक्सेंट रंग चुनें। पृष्ठभूमि और टेक्स्ट का कंट्रास्ट बना रहेगा।", "Choisissez la couleur d’accent. Le fond et le texte conservent le contraste du thème.", "অ্যাকসেন্ট রং বেছে নিন। ব্যাকগ্রাউন্ড ও লেখার কনট্রাস্ট অপরিবর্তিত থাকবে।", "Escolha a cor de destaque. O fundo e o texto mantêm o contraste do tema.", "Escolha a cor de destaque. O fundo e o texto mantêm o contraste do tema."),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                palette.chunked(3).forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        line.forEach { (hex, name) ->
                            val c = Color(android.graphics.Color.parseColor(hex))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    onClick = { onAccent(hex) },
                                    shape = RoundedCornerShape(50),
                                    color = c,
                                    modifier = Modifier.size(38.dp),
                                    border = if (accentHex == hex) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null
                                ) {}
                                Text(name, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tr(language, "Color dinámico de Android", "Android dynamic color", "Android 动态颜色", "Android डायनेमिक रंग", "Couleurs dynamiques Android", "Android ডায়নামিক রং", "Cores dinâmicas do Android", "Cores dinâmicas do Android"), fontWeight = FontWeight.Bold)
                    Text(
                        tr(language, "Usar los colores del dispositivo cuando estén disponibles.", "Use device colors when supported.", "设备支持时使用设备颜色。", "समर्थित होने पर डिवाइस के रंग इस्तेमाल करें।", "Utiliser les couleurs de l’appareil si disponibles.", "সমর্থিত হলে ডিভাইসের রং ব্যবহার করুন।", "Usar as cores do dispositivo quando disponíveis.", "Usar as cores do dispositivo quando disponíveis."),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = dynamicColor, onCheckedChange = onDynamic)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text(tr(language, "Tutorial", "Tutorial", "教程", "ट्यूटोरियल", "Tutoriel", "টিউটোরিয়াল", "Tutorial", "Tutorial"), fontWeight = FontWeight.Bold)
                Text(
                    tr(language, "Vuelve a ver cómo utilizar la aplicación.", "Review how to use the app.", "重新查看应用使用方法。", "ऐप का उपयोग फिर से सीखें।", "Revoir comment utiliser l’application.", "অ্যাপ ব্যবহারের নির্দেশনা আবার দেখুন।", "Veja novamente como usar a aplicação.", "Veja novamente como utilizar a aplicação."),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onTutorial) {
                    Text(tr(language, "Ver tutorial", "View tutorial", "查看教程", "ट्यूटोरियल देखें", "Voir le tutoriel", "টিউটোরিয়াল দেখুন", "Ver tutorial", "Ver tutorial"))
                }
            }
        }
        Text(
            tr(language, "Las denominaciones se cargan automáticamente según la moneda. Los cambios se guardan automáticamente.", "Denominations load automatically for the selected currency. Changes are saved automatically.", "面额会根据所选货币自动加载。更改会自动保存。", "चुनी गई मुद्रा के अनुसार मूल्यवर्ग अपने आप लोड होते हैं। बदलाव अपने आप सहेजे जाते हैं।", "Les coupures sont chargées selon la devise. Les changements sont enregistrés automatiquement.", "নির্বাচিত মুদ্রা অনুযায়ী মূল্যমান স্বয়ংক্রিয়ভাবে আসে। পরিবর্তন নিজে থেকেই সংরক্ষিত হয়।", "As denominações são carregadas automaticamente conforme a moeda. As alterações são guardadas automaticamente.", "As denominações são carregadas automaticamente conforme a moeda. As alterações são guardadas automaticamente."),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyDialog(
    code: String,
    onCode: (String) -> Unit,
    language: String,
    firstRun: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                            if (firstRun) tr(language, "Configura tu moneda", "Set your currency", "设置货币", "अपनी मुद्रा चुनें", "Configurez votre devise", "আপনার মুদ্রা সেট করুন", "Configure a sua moeda", "Configure a sua moeda")
                else tr(language, "Seleccionar moneda", "Select currency", "选择货币", "मुद्रा चुनें", "Choisir une devise", "মুদ্রা নির্বাচন", "Selecionar moeda", "Selecionar moeda")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr(language, "Selecciona la moneda que utilizas. Las denominaciones se ajustarán automáticamente.", "Select the currency you use. Denominations will adjust automatically.", "选择您使用的货币。面额将自动调整。", "आप जिस मुद्रा का उपयोग करते हैं उसे चुनें। मूल्यवर्ग अपने आप बदलेंगे।", "Sélectionnez votre devise. Les coupures seront ajustées automatiquement.", "আপনার ব্যবহৃত মুদ্রা নির্বাচন করুন। মূল্যমান স্বয়ংক্রিয়ভাবে বদলাবে।", "Selecione a moeda que utiliza. As denominações serão ajustadas automaticamente.", "Selecione a moeda que utiliza. As denominações serão ajustadas automaticamente."),
                    fontSize = 13.sp
                )
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    val selectedName = currencyOptions.firstOrNull { it.code == code }?.let { it.name + " (" + it.code + ")" } ?: code
                    OutlinedTextField(
                        value = selectedName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr(language, "Moneda", "Currency", "货币", "मुद्रा", "Devise", "মুদ্রা", "Moeda", "Moeda")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        currencyOptions.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.name + " (" + opt.code + ")") },
                                onClick = { onCode(opt.code); expanded = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(tr(language, "Continuar", "Continue", "继续", "जारी रखें", "Continuer", "চালিয়ে যান", "Continuar", "Continuar"))
            }
        },
        dismissButton = {
            if (!firstRun) TextButton(onClick = onDismiss) {
                Text(tr(language, "Cancelar", "Cancel", "取消", "रद्द करें", "Annuler", "বাতিল", "Cancelar", "Cancelar"))
            }
        }
    )
}

@Composable
private fun TutorialDialog(language: String, onClose: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val titles = listOf(
        tr(language, "Contar efectivo", "Count cash", "现金计数", "नकद गिनें", "Compter l’argent", "নগদ গণনা", "Contar dinheiro", "Contar dinheiro"),
        tr(language, "Calcular cambio", "Calculate change", "计算找零", "खुल्ले पैसे निकालें", "Calculer la monnaie", "খুচরা হিসাব", "Calcular troco", "Calcular troco"),
        tr(language, "Cambiar moneda", "Change currency", "更改货币", "मुद्रा बदलें", "Changer de devise", "মুদ্রা পরিবর্তন", "Alterar moeda", "Alterar moeda"),
        tr(language, "Personalizar", "Customize", "自定义", "अनुकूलित करें", "Personnaliser", "কাস্টমাইজ", "Personalizar", "Personalizar")
    )
    val details = listOf(
        tr(language, "En Contar, utiliza + y − o escribe directamente la cantidad de billetes y monedas. El total se actualiza automáticamente.", "In Count, use + and − or type the number of bills and coins. The total updates automatically.", "在计数页面，使用 + 和 − 或直接输入纸币和硬币数量。总额会自动更新。", "गिनती में + और − दबाएँ या नोटों और सिक्कों की संख्या लिखें। कुल अपने आप अपडेट होगा।", "Dans Compter, utilisez + et − ou saisissez directement les quantités. Le total se met à jour automatiquement.", "গণনা পাতায় + ও − ব্যবহার করুন বা নোট ও কয়েনের পরিমাণ লিখুন। মোট স্বয়ংক্রিয়ভাবে বদলাবে।", "Em Contar, use + e − ou escreva a quantidade de notas e moedas. O total é atualizado automaticamente.", "Em Contar, use + e − ou escreva a quantidade de notas e moedas. O total é atualizado automaticamente."),
        tr(language, "En Cambio, escribe el total de compra y el dinero recibido. Ingresa manualmente los billetes y monedas o pulsa Automático.", "In Change, enter the purchase total and amount received. Enter bills and coins manually or tap Automatic.", "在找零页面输入购买总额和收到的金额。可手动调整明细或使用自动计算。", "बदलाव में खरीद की कुल राशि और प्राप्त धन लिखें। विवरण बदलें या स्वचालित विकल्प चुनें।", "Dans Monnaie, saisissez le total et le montant reçu. Ajustez le détail ou utilisez Automatique.", "খুচরা পাতায় কেনার মোট ও প্রাপ্ত টাকা লিখুন। হিসাব নিজে ঠিক করুন বা স্বয়ংক্রিয় ব্যবহার করুন।", "Em Troco, indique o total da compra e o valor recebido. Ajuste a distribuição ou use Automático.", "Em Troco, indique o total da compra e o valor recebido. Ajuste a distribuição ou use Automático."),
        tr(language, "En Configuración puedes elegir la moneda. Si hay un conteo activo, la aplicación pedirá confirmación antes de borrarlo.", "In Settings, choose your currency. If a count is active, the app asks before clearing it.", "在设置中选择货币。如果有正在进行的计数，应用会在清除前询问。", "सेटिंग्स में मुद्रा चुनें। सक्रिय गणना होने पर ऐप उसे साफ़ करने से पहले पूछेगा।", "Dans Paramètres, choisissez la devise. Un comptage actif doit être confirmé avant effacement.", "সেটিংসে মুদ্রা বেছে নিন। গণনা চললে মুছার আগে নিশ্চিত করতে বলা হবে।", "Nas definições, escolha a moeda. Se houver uma contagem ativa, a aplicação pedirá confirmação antes de a apagar.", "Nas definições, escolha a moeda. Se houver uma contagem ativa, a aplicação pedirá confirmação antes de a apagar."),
        tr(language, "En Configuración también puedes cambiar idioma, tema claro u oscuro, color secundario y volver a ver este tutorial.", "Settings also lets you change language, light or dark theme, accent color, and replay this tutorial.", "设置还可更改语言、明暗主题、强调色并重新查看教程。", "सेटिंग्स में भाषा, हल्का या गहरा थीम, एक्सेंट रंग बदलें और ट्यूटोरियल फिर देखें।", "Les paramètres permettent aussi de changer la langue, le thème, la couleur d’accent et de revoir ce tutoriel.", "সেটিংসে ভাষা, হালকা বা গাঢ় থিম, অ্যাকসেন্ট রং বদলান এবং টিউটোরিয়াল আবার দেখুন।", "Nas definições, também pode alterar o idioma, o tema, a cor de destaque e rever este tutorial.", "Nas definições, também pode alterar o idioma, o tema, a cor de destaque e rever este tutorial.")
    )
    val stepTitle = (step + 1).toString() + "/4 · " + titles[step]
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stepTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(details[step])
                LinearProgressIndicator(progress = { (step + 1) / 4f }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { if (step == 3) onClose() else step++ }) {
                Text(
                    if (step == 3) tr(language, "Finalizar", "Finish", "完成", "समाप्त", "Terminer", "শেষ", "Concluir", "Concluir")
                    else tr(language, "Siguiente", "Next", "下一步", "अगला", "Suivant", "পরবর্তী", "Seguinte", "Seguinte")
                )
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onClose) {
                    Text(tr(language, "Saltar", "Skip", "跳过", "छोड़ें", "Passer", "এড়িয়ে যান", "Saltar", "Saltar"))
                }
                if (step > 0) TextButton(onClick = { step-- }) {
                    Text(tr(language, "Atrás", "Back", "上一步", "पीछे", "Retour", "পেছনে", "Voltar", "Voltar"))
                }
            }
        }
    )
}
