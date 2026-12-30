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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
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
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class Denom(val cents: Int, val label: String, val kind: String)
private data class CurrencyOption(val code: String, val name: String, val symbol: String)
private data class HistoryRecord(
    val id: Long,
    val type: String, // "sale" o "count"
    val timestamp: String,
    val currency: String,
    val mainAmount: Int,
    val secondaryAmount: Int,
    val tertiaryAmount: Int,
    val itemsCount: Int,
    val summaryText: String
)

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

private fun loadHistory(prefs: android.content.SharedPreferences): List<HistoryRecord> {
    val raw = prefs.getString("history_json", "[]") ?: "[]"
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            HistoryRecord(
                id = obj.optLong("id", i.toLong()),
                type = obj.optString("type", "sale"),
                timestamp = obj.optString("timestamp", ""),
                currency = obj.optString("currency", "USD"),
                mainAmount = obj.optInt("mainAmount", 0),
                secondaryAmount = obj.optInt("secondaryAmount", 0),
                tertiaryAmount = obj.optInt("tertiaryAmount", 0),
                itemsCount = obj.optInt("itemsCount", 0),
                summaryText = obj.optString("summaryText", "")
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveHistory(prefs: android.content.SharedPreferences, list: List<HistoryRecord>) {
    val arr = JSONArray()
    list.take(60).forEach { r ->
        arr.put(JSONObject().apply {
            put("id", r.id)
            put("type", r.type)
            put("timestamp", r.timestamp)
            put("currency", r.currency)
            put("mainAmount", r.mainAmount)
            put("secondaryAmount", r.secondaryAmount)
            put("tertiaryAmount", r.tertiaryAmount)
            put("itemsCount", r.itemsCount)
            put("summaryText", r.summaryText)
        })
    }
    prefs.edit().putString("history_json", arr.toString()).apply()
}

private fun nowTimestamp(): String {
    return SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault()).format(Date())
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

    val historyList = remember { mutableStateListOf<HistoryRecord>().apply { addAll(loadHistory(prefs)) } }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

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

    BackHandler(enabled = tab == 2 || tab == 3) { tab = previousTab }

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
            surfaceContainer = Color(0xFF121212),
            surfaceContainerLow = Color.Black,
            surfaceContainerHigh = Color(0xFF1A1A1A),
            surfaceVariant = Color(0xFF161616)
        ) else dynamicLightColorScheme(context).copy(
            background = Color(0xFFFAFAFA),
            surface = Color(0xFFFAFAFA)
        )
    } else if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.26f),
            onPrimaryContainer = Color.White,
            secondary = accent.copy(alpha = .85f),
            secondaryContainer = accent.copy(alpha = 0.24f),
            onSecondaryContainer = Color.White,
            tertiary = accent.copy(alpha = .65f),
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color(0xFF121212),
            surfaceContainerLow = Color.Black,
            surfaceContainerHigh = Color(0xFF1A1A1A),
            surfaceVariant = Color(0xFF161616),
            outlineVariant = Color(0xFF282828),
            onSurface = Color.White,
            onBackground = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = accent,
            secondary = accent.copy(alpha = .80f),
            secondaryContainer = accent.copy(alpha = 0.16f),
            onSecondaryContainer = accent,
            tertiary = accent.copy(alpha = .60f),
            background = Color(0xFFFDFDFD),
            surface = Color(0xFFFDFDFD),
            surfaceContainer = Color(0xFFF3F5F4),
            surfaceContainerLow = Color.White,
            surfaceContainerHigh = Color(0xFFECEFEE),
            surfaceVariant = Color(0xFFEFF2F1),
            outlineVariant = Color(0xFFDADEDD),
            onSurface = Color(0xFF151716)
        )
    }

    MaterialTheme(colorScheme = scheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (tab == 0 || tab == 1) TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column {
                                Text("Cash Counter", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                Text(
                                    tr(language, "Control de efectivo", "Cash management", "现金管理", "नकद प्रबंधन", "Gestion des espèces", "নগদ ব্যবস্থাপনা", "Gestão de dinheiro", "Gestão de dinheiro"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                onClick = { pendingCode = currencyCode; showCurrencyDialog = true },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    currencyCode,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { previousTab = tab; tab = 3 }) {
                            BadgedBox(
                                badge = {
                                    if (historyList.isNotEmpty()) Badge {
                                        Text(historyList.size.coerceAtMost(99).toString(), fontSize = 9.sp)
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = tr(language, "Historial", "History", "历史记录", "इतिहास", "Historique", "ইতিহাস", "Histórico", "Histórico")
                                )
                            }
                        }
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
                if (tab == 0 || tab == 1) Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                    NavigationBar(
                        containerColor = if (dark) Color(0xFF0A0A0A) else MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier.height(64.dp)
                    ) {
                        NavigationBarItem(
                            selected = tab == 0,
                            onClick = { tab = 0 },
                            icon = { Icon(Icons.Default.Payments, contentDescription = null) },
                            label = {
                                Text(
                                    tr(language, "Contar", "Count", "计数", "गिनें", "Compter", "গণনা", "Contar", "Contar"),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                        NavigationBarItem(
                            selected = tab == 1,
                            onClick = { tab = 1 },
                            icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                            label = {
                                Text(
                                                                      tr(language, "Cambio", "Change", "找零", "बदलाव", "Monnaie", "খুচরা", "Troco", "Troco"),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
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
                    dark,
                    onSaveRecord = { rec ->
                        historyList.add(0, rec)
                        saveHistory(prefs, historyList)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                tr(language, "Conteo guardado en historial", "Count saved to history", "计数已保存", "गिनती सहेजी गई", "Comptage enregistré", "গণনা সংরক্ষিত", "Contagem salva no histórico", "Contagem guardada no histórico")
                            )
                        }
                    }
                )
                1 -> ChangeScreen(
                    Modifier.padding(padding),
                    denominations,
                    language,
                    currencyCode,
                    accent,
                    dark,
                    onSaveRecord = { rec ->
                        historyList.add(0, rec)
                        saveHistory(prefs, historyList)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                tr(language, "Venta guardada en historial", "Sale saved to history", "销售已保存", "बिक्री सहेजी गई", "Vente enregistrée", "বিক্রয় সংরক্ষিত", "Venda salva no histórico", "Venda guardada no histórico")
                            )
                        }
                    }
                )
                2 -> SettingsScreen(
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
                else -> HistoryScreen(
                    Modifier.fillMaxSize(),
                    historyList,
                    language,
                    onBack = { tab = previousTab },
                    onDelete = { rec ->
                        historyList.remove(rec)
                        saveHistory(prefs, historyList)
                    },
                    onClearAll = {
                        historyList.clear()
                        saveHistory(prefs, historyList)
                    }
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
  
private fun buildCountSummary(
    denoms: List<Denom>,
    counts: Map<Int, Int>,
    total: Int,
    bills: Int,
    coins: Int,
    language: String,
    code: String
): String {
    val title = "Cash Counter · " + tr(language, "Conteo", "Count", "计数", "गिनती", "Comptage", "গণনা", "Contagem", "Contagem") + " ($code)"
    val totalLabel = tr(language, "Total contado", "Total counted", "已计总额", "कुल गिनती", "Total compté", "মোট গণনা", "Total contado", "Total contado")
    val billsLabel = tr(language, "Billetes", "Bills", "纸币", "नोट", "Billets", "নোট", "Notas", "Notas")
    val coinsLabel = tr(language, "Monedas", "Coins", "硬币", "सिक्के", "Pièces", "কয়েন", "Moedas", "Moedas")
    val itemsLabel = tr(language, "Piezas", "Items", "张数", "वस्तुएँ", "Articles", "টি", "Unidades", "Unidades")
    val totalItems = denoms.sumOf { counts[it.cents] ?: 0 }

    return buildString {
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
    }.trimEnd()
}

private fun buildSaleSummary(
    denoms: List<Denom>,
    breakdown: Map<Int, Int>,
    sale: Int,
    received: Int,
    change: Int,
    language: String,
    code: String
): String {
    val title = "Cash Counter · " + tr(language, "Venta y cambio", "Sale & change", "销售与找零", "बिक्री और छुट्टा", "Vente et monnaie", "বিক্রয় ও খুচরা", "Venda e troco", "Venda e troco") + " ($code)"
    val saleLabel = tr(language, "Total de compra", "Purchase total", "购买总额", "खरीद कुल", "Total achat", "মোট কেনা", "Total da compra", "Total da compra")
    val recLabel = tr(language, "Dinero recibido", "Money received", "收到金额", "प्राप्त धन", "Montant reçu", "প্রাপ্ত টাকা", "Dinheiro recebido", "Dinheiro recebido")
    val chgLabel = tr(language, "Cambio entregado", "Change given", "找零金额", "दिया गया छुट्टा", "Monnaie rendue", "দেওয়া খুচরা", "Troco entregue", "Troco entregue")

    return buildString {
        appendLine(title)
        appendLine("━━━━━━━━━━━━━━")
        appendLine("$saleLabel: ${money(sale, code, language)}")
        appendLine("$recLabel: ${money(received, code, language)}")
        appendLine("$chgLabel: ${money(change, code, language)}")
        val activeDenoms = denoms.filter { (breakdown[it.cents] ?: 0) > 0 }
        if (activeDenoms.isNotEmpty()) {
            appendLine()
            appendLine(tr(language, "Desglose entregado:", "Breakdown given:", "交付明细：", "दिया गया विवरण:", "Détail rendu :", "দেওয়া হিসাব:", "Distribuição entregue:", "Distribuição entregue:"))
            activeDenoms.forEach { d ->
                val qty = breakdown[d.cents] ?: 0
                appendLine("• ${d.label} × $qty = ${money(d.cents * qty, code, language)}")
            }
        }
    }.trimEnd()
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
    dark: Boolean,
    onSaveRecord: (HistoryRecord) -> Unit
) {
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    val shareLabel = tr(language, "Compartir", "Share", "分享", "साझा करें", "Partager", "শেয়ার", "Compartilhar", "Partilhar")
    val saveLabel = tr(language, "Guardar", "Save", "保存", "सहेजें", "Enregistrer", "সংরক্ষণ", "Salvar", "Guardar")

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        ElevatedCard(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    tr(language, "TOTAL CONTADO", "TOTAL COUNTED", "已计总额", "कुल गिनती", "TOTAL COMPTÉ", "মোট গণনা", "TOTAL CONTADO", "TOTAL CONTADO"),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .82f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    money(total, code, language),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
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
                        val summary = buildCountSummary(denoms, counts, total, bills, coins, language, code)
                        val totalItems = denoms.sumOf { counts[it.cents] ?: 0 }
                        onSaveRecord(
                            HistoryRecord(
                                id = System.currentTimeMillis(),
                                type = "count",
                                timestamp = nowTimestamp(),
                                currency = code,
                                mainAmount = total,
                                secondaryAmount = bills,
                                tertiaryAmount = coins,
                                itemsCount = totalItems,
                                summaryText = summary
                            )
                        )
                    },
                    enabled = total > 0,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = saveLabel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(saveLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(
                    onClick = {
                        val text = buildCountSummary(denoms, counts, total, bills, coins, language, code)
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
                    Spacer(Modifier.width(3.dp))
                    Text(shareLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(
                    onClick = { confirmClear = true },
                    enabled = total > 0,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = tr(language, "Borrar todo", "Clear", "全部清除", "सब साफ़ करें", "Tout effacer", "সব মুছুন", "Limpar tudo", "Limpar tudo"),
                        tint = if (total > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        modifier = Modifier.size(18.dp)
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
                Column(Modifier.weight(1f)) {
                    Text(
                        if (kind == "bill") tr(language, "BILLETES", "BILLS", "纸币", "नोट", "BILLETS", "নোট", "NOTAS", "NOTAS")
                        else tr(language, "MONEDAS", "COINS", "硬币", "सिक्के", "PIÈCES", "কয়েন", "MOEDAS", "MOEDAS"),
                        modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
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
    val cardBg = if (dark) Color(0xFF101010) else MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = if (dark) Color(0xFF242424) else MaterialTheme.colorScheme.outlineVariant

    OutlinedCard(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(d.label, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                modifier = Modifier.padding(vertical = 3.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        val next = (count - 1).coerceAtLeast(0)
                        if (next != count) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChange(next)
                        text = next.toString()
                    },
                    modifier = Modifier.size(30.dp),
                    shape = CircleShape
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
                        .width(56.dp)
                        .onFocusChanged {
                            if (it.isFocused && text == "0") text = ""
                            else if (!it.isFocused && text.isBlank()) text = "0"
                        },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                FilledTonalIconButton(
                    onClick = {
                        val next = (count + 1).coerceAtMost(99999)
                        if (next != count) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChange(next)
                        text = next.toString()
                    },
                    modifier = Modifier.size(30.dp),
                    shape = CircleShape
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
    dark: Boolean,
    onSaveRecord: (HistoryRecord) -> Unit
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

    val headerLabel = when {
        delta == 0 -> tr(language, "CAMBIO COMPLETO", "EXACT CHANGE", "金额准确", "सटीक छुट्टा", "MONTANT EXACT", "সঠিক খুচরা", "TROCO EXATO", "TROCO EXATO")
        delta > 0 -> tr(language, "TE FALTA POR ENTREGAR", "STILL TO GIVE", "还需交付", "अभी देना बाकी", "RESTE À RENDRE", "এখনও দিতে হবে", "FALTA ENTREGAR", "FALTA ENTREGAR")
        else -> tr(language, "ESTÁS ENTREGANDO DE MÁS", "GIVING TOO MUCH", "多交付了", "अधिक दे रहे हैं", "VOUS DONNEZ TROP", "বেশি দিচ্ছেন", "ENTREGANDO A MAIS", "A ENTREGAR A MAIS")
    }
    val mainDisplayCents = if (delta >= 0) delta else -delta

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            tr(language, "Calculadora de cambio", "Change calculator", "找零计算器", "खुल्ले पैसे कैलकुलेटर", "Calculatrice de monnaie", "খুচরা ক্যালকুলেটর", "Calculadora de troco", "Calculadora de troco"),
            fontSize = 18.sp,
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

        ElevatedCard(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        headerLabel,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        money(mainDisplayCents, code, language),
                        modifier = Modifier.offset(x = alertShake.value.dp),
                        color = if (delta == 0) MaterialTheme.colorScheme.onPrimary else alertColor,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (received > 0 && received < sale) {
                        Text(
                            tr(language, "El dinero recibido no alcanza.", "Insufficient amount received.", "收到的金额不足。", "प्राप्त धन अपर्याप्त है।", "Montant reçu insuffisant.", "প্রাপ্ত টাকা যথেষ্ট নয়।", "O valor recebido é insuficiente.", "O valor recebido é insuficiente."),
                            color = Color(0xFFFFE0B2),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (change > 0) {
                        Text(
                            tr(language, "Cambio total: ", "Total change: ", "总找零：", "कुल छुट्टा: ", "Monnaie totale : ", "মোট খুচরা: ", "Troco total: ", "Troco total: ") + money(change, code, language),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .80f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalIconButton(
                            onClick = {
                                val summary = buildSaleSummary(denoms, breakdown, sale, received, change, language, code)
                                val totalItems = denoms.sumOf { breakdown[it.cents] ?: 0 }
                                onSaveRecord(
                                    HistoryRecord(
                                        id = System.currentTimeMillis(),
                                        type = "sale",
                                        timestamp = nowTimestamp(),
                                        currency = code,
                                        mainAmount = change,
                                        secondaryAmount = sale,
                                        tertiaryAmount = received,
                                        itemsCount = totalItems,
                                        summaryText = summary
                                    )
                                )
                            },
                            enabled = sale > 0 || received > 0,
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                Icons.Default.BookmarkAdd,
                                contentDescription = tr(language, "Guardar venta", "Save sale", "保存销售", "बिक्री सहेजें", "Enregistrer la vente", "বিক্রয় সংরক্ষণ", "Salvar venda", "Guardar venda"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { denoms.forEach { breakdown[it.cents] = 0 } },
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = tr(language, "Borrar todo el desglose", "Clear entire breakdown", "清除全部明细", "पूरा विवरण मिटाएँ", "Effacer tout le détail", "সব হিসাব মুছুন", "Limpar toda a distribuição", "Limpar toda a distribuição"),
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                modifier = Modifier.padding(start = 4.dp, bottom = 5.dp)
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
                            modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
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
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
        ),
        textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
private fun HistoryScreen(
    modifier: Modifier,
    records: List<HistoryRecord>,
    language: String,
    onBack: () -> Unit,
    onDelete: (HistoryRecord) -> Unit,
    onClearAll: () -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("all") }
    var selectedRecord by remember { mutableStateOf<HistoryRecord?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val filtered = remember(records.toList(), filter) {
        when (filter) {
            "sale" -> records.filter { it.type == "sale" }
            "count" -> records.filter { it.type == "count" }
            else -> records
        }
    }

    val shareLabel = tr(language, "Compartir", "Share", "分享", "साझा करें", "Partager", "শেয়ার", "Compartilhar", "Partilhar")

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    tr(language, "Historial", "History", "历史记录", "इतिहास", "Historique", "ইতিহাস", "Histórico", "Histórico"),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (records.isNotEmpty()) {
                IconButton(onClick = { confirmClear = true }) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = tr(language, "Borrar historial", "Clear history", "清空历史", "इतिहास मिटाएँ", "Effacer l’historique", "ইতিহাস মুছুন", "Limpar histórico", "Limpar histórico"),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "all" to tr(language, "Todos", "All", "全部", "सभी", "Tous", "সব", "Todos", "Todos"),
                "sale" to tr(language, "Ventas", "Sales", "销售", "बिक्री", "Ventes", "বিক্রয়", "Vendas", "Vendas"),
                "count" to tr(language, "Conteos", "Counts", "计数", "गिनती", "Comptages", "গণনা", "Contagens", "Contagens")
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    tr(language, "No hay operaciones guardadas.", "No saved records yet.", "暂无保存的记录。", "अभी कोई सहेजा गया रिकॉर्ड नहीं है।", "Aucun enregistrement sauvegardé.", "কোনো সংরক্ষিত তথ্য নেই।", "Nenhum registo guardado.", "Nenhum registo guardado."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        } else {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                filtered.forEach { rec ->
                    val isSale = rec.type == "sale"
                    ElevatedCard(
                        onClick = { selectedRecord = rec },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSale) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        if (isSale) tr(language, "VENTA", "SALE", "销售", "बिक्री", "VENTE", "বিক্রয়", "VENDA", "VENDA")
                                        else tr(language, "CONTEO", "COUNT", "计数", "गिनती", "COMPTAGE", "গণনা", "CONTAGEM", "CONTAGEM"),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSale) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(rec.timestamp, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (isSale) {
                                            tr(language, "Cambio: ", "Change: ", "找零：", "छुट्टा: ", "Monnaie : ", "খুচরা: ", "Troco: ", "Troco: ") + money(rec.mainAmount, rec.currency, language)
                                        } else {
                                            tr(language, "Total: ", "Total: ", "总额：", "कुल: ", "Total : ", "মোট: ", "Total: ", "Total: ") + money(rec.mainAmount, rec.currency, language)
                                        },
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val subLine = if (isSale) {
                                        tr(language, "Compra", "Sale", "购买", "खरीद", "Achat", "কেনা", "Compra", "Compra") + ": " + money(rec.secondaryAmount, rec.currency, language) + " · " + tr(language, "Recibido", "Received", "收到", "प्राप्त", "Reçu", "প্রাপ্ত", "Recebido", "Recebido") + ": " + money(rec.tertiaryAmount, rec.currency, language)
                                    } else {
                                        tr(language, "Billetes", "Bills", "纸币", "नोट", "Billets", "নোট", "Notas", "Notas") + ": " + money(rec.secondaryAmount, rec.currency, language) + " · " + tr(language, "Monedas", "Coins", "硬币", "सिक्के", "Pièces", "কয়েন", "Moedas", "Moedas") + ": " + money(rec.tertiaryAmount, rec.currency, language)
                                    }
                                    Text(subLine, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    IconButton(onClick = {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Cash Counter (${rec.currency})")
                                            putExtra(Intent.EXTRA_TEXT, rec.summaryText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, shareLabel))
                                    }) {
                                        Icon(Icons.Default.Share, contentDescription = shareLabel, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDelete(rec) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { selectedRecord = null },
            title = { Text(rec.timestamp) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(rec.summaryText, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Cash Counter (${rec.currency})")
                        putExtra(Intent.EXTRA_TEXT, rec.summaryText)
                    }
                    context.startActivity(Intent.createChooser(intent, shareLabel))
                }) {
                    Text(shareLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRecord = null }) {
                    Text(tr(language, "Cerrar", "Close", "关闭", "बंद करें", "Fermer", "বন্ধ", "Fechar", "Fechar"))
                }
            }
        )
    }

    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(tr(language, "¿Borrar todo el historial?", "Clear all history?", "清空全部历史？", "पूरा इतिहास मिटाएँ?", "Tout effacer ?", "সব ইতিহাস মুছবেন?", "Limpar todo o histórico?", "Limpar todo o histórico?")) },
        text = { Text(tr(language, "Se eliminarán todas las operaciones guardadas.", "All saved records will be removed.", "所有保存的记录将被删除。", "सभी सहेजे गए रिकॉर्ड हट जाएँगे।", "Tous les enregistrements seront supprimés.", "সব সংরক্ষিত তথ্য মুছে যাবে।", "Todos os registos guardados serão eliminados.", "Todos os registos guardados serão eliminados.")) },
        confirmButton = {
            TextButton(onClick = { onClearAll(); confirmClear = false }) {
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
        ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr(language, "Moneda", "Currency", "货币", "मुद्रा", "Devise", "মুদ্রা", "Moeda", "Moeda"), fontWeight = FontWeight.Bold)
                val currentCurrencyName = currencyOptions.firstOrNull { it.code == code }?.let { it.name + " (" + it.code + ")" } ?: code
                Text(currentCurrencyName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onEditCurrency) {
                    Text(tr(language, "Cambiar moneda", "Change currency", "更改货币", "मुद्रा बदलें", "Changer de devise", "মুদ্রা পরিবর্তন", "Alterar moeda", "Alterar moeda"))
                }
            }
        }
        ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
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
        ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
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
        ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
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
                                    shape = CircleShape,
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
        ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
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
        ElevatedCard(shape = RoundedCornerShape(20.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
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
        tr(language, "Historial guardado", "Saved history", "保存的历史", "सहेजा गया इतिहास", "Historique enregistré", "সংরক্ষিত ইতিহাস", "Histórico guardado", "Histórico guardado"),
        tr(language, "Personalizar", "Customize", "自定义", "अनुकूलित करें", "Personnaliser", "কাস্টমাইজ", "Personalizar", "Personalizar")
    )
    val details = listOf(
        tr(language, "En Contar, utiliza + y − o escribe la cantidad de billetes y monedas. Puedes guardar o compartir el conteo al instante.", "In Count, use + and − or type the number of bills and coins. You can save or share the count anytime.", "在计数页面，使用 + 和 − 或直接输入纸币和硬币数量。可随时保存或分享。", "गिनती में + और − दबाएँ या नोटों और सिक्कों की संख्या लिखें। आप गिनती सहेज या साझा कर सकते हैं।", "Dans Compter, utilisez + et − ou saisissez les quantités. Enregistrez ou partagez à tout moment.", "গণনা পাতায় + ও − ব্যবহার করুন বা পরিমাণ লিখুন। যেকোনো সময় সংরক্ষণ বা শেয়ার করুন।", "Em Contar, use + e − ou escreva a quantidade de notas e moedas. Pode guardar ou partilhar a contagem.", "Em Contar, use + e − ou escreva a quantidade de notas e moedas. Pode guardar ou partilhar a contagem."),
        tr(language, "En Cambio, el monto principal muestra cuánto falta entregar en vivo conforme eliges los billetes y monedas o pulsas Automático.", "In Change, the main display shows how much is left to give in real time as you pick bills and coins or tap Automatic.", "在找零页面，主屏幕会实时显示还需交付的金额，支持手动选择或自动计算。", "बदलाव में मुख्य स्क्रीन पर लाइव दिखता है कि कितना छुट्टा देना बाकी है।", "Dans Monnaie, l’écran principal affiche en direct ce qu’il reste à rendre.", "খুচরা পাতায় প্রধান স্ক্রিনে সরাসরি দেখা যায় আর কত খুচরা দিতে হবে।", "Em Troco, o visor principal mostra em tempo real quanto falta entregar.", "Em Troco, o visor principal mostra em tempo real quanto falta entregar."),
        tr(language, "Pulsa Guardar en Contar o Cambio para revisar o compartir tus ventas y conteos desde el ícono de Historial arriba.", "Tap Save in Count or Change to review or share your sales and counts from the History icon at the top.", "在计数或找零中点击保存，即可从顶部历史图标查看或分享记录。", "गिनती या बदलाव में सहेजें दबाएँ और ऊपर इतिहास आइकन से अपनी बिक्री और गिनती देखें।", "Appuyez sur Enregistrer pour retrouver ou partager vos ventes et comptages dans l’Historique.", "সংরক্ষণ চাপুন এবং উপরের ইতিহাস আইকন থেকে আপনার বিক্রয় ও গণনা দেখুন বা শেয়ার করুন।", "Toque em Guardar para rever ou partilhar as suas vendas e contagens no ícone de Histórico.", "Toque em Guardar para rever ou partilhar as suas vendas e contagens no ícone de Histórico."),
        tr(language, "En Configuración puedes cambiar moneda, idioma, tema claro u oscuro AMOLED y el color secundario.", "In Settings, change currency, language, light or AMOLED dark theme, and accent color.", "在设置中可更改货币、语言、浅色或 AMOLED 深色主题以及强调色。", "सेटिंग्स में मुद्रा, भाषा, हल्का या AMOLED डार्क थीम और एक्सेंट रंग बदलें।", "Dans Paramètres, changez la devise, la langue, le thème clair ou sombre AMOLED et la couleur d’accent.", "সেটিংসে মুদ্রা, ভাষা, হালকা বা ডার্ক AMOLED থিম ও অ্যাকসেন্ট রং বদলান।", "Nas definições, altere a moeda, o idioma, o tema claro ou escuro AMOLED e a cor de destaque.", "Nas definições, altere a moeda, o idioma, o tema claro ou escuro AMOLED e a cor de destaque.")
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
