package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.currency.CurrencyInfo
import com.example.data.currency.CurrencyRateRepository
import com.example.data.currency.ExchangeRatesSnapshot
import com.example.data.currency.SUPPORTED_CURRENCIES
import com.example.ui.components.LunarSpaceBackdrop
import com.example.ui.components.NexisBrandMark
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisError
import com.example.ui.theme.NexisOrange
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisOrangeCore
import com.example.ui.theme.NexisSerifFontFamily
import com.example.ui.theme.NexisSurfaceElevated
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.theme.NexisTextSecondary
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private val QuickCompareCodes = listOf("USD", "EUR", "GBP", "CAD", "JMD", "JPY", "INR", "MXN")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyConverterScreen(
    onAskLunar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val repo = remember { CurrencyRateRepository(context) }
    val scope = rememberCoroutineScope()

    var amountText by remember { mutableStateOf("100") }
    var fromCurrency by remember { mutableStateOf(SUPPORTED_CURRENCIES.first { it.code == "USD" }) }
    var toCurrency by remember { mutableStateOf(SUPPORTED_CURRENCIES.first { it.code == "EUR" }) }
    var snapshot by remember { mutableStateOf<ExchangeRatesSnapshot?>(repo.getCachedSnapshot()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var swapSpinTarget by remember { mutableFloatStateOf(0f) }

    var pickingFor by remember { mutableStateOf<String?>(null) } // "from" or "to"
    var searchQuery by remember { mutableStateOf("") }

    val swapRotation by animateFloatAsState(
        targetValue = swapSpinTarget,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 280f),
        label = "swapSpin",
    )

    fun refreshRates() {
        scope.launch {
            isLoading = true
            errorMessage = null
            val res = repo.fetchLiveRates()
            isLoading = false
            res.onSuccess {
                snapshot = it
            }.onFailure { err ->
                errorMessage = if (snapshot != null) {
                    "Offline — showing last saved rates (${snapshot?.updatedLabel})."
                } else {
                    err.localizedMessage ?: "Couldn't load live exchange rates. Check your internet connection."
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshRates()
    }

    val amountVal = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
    val rates = snapshot?.ratesPerUsd
    val convertedVal = if (rates != null) {
        repo.convert(amountVal, fromCurrency.code, toCurrency.code, rates)
    } else null
    val unitRate = if (rates != null) {
        repo.convert(1.0, fromCurrency.code, toCurrency.code, rates)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NexisBlack),
    ) {
        LunarSpaceBackdrop(
            energy = if (isLoading) 0.55f else 0.14f,
            scrimAlpha = 0.56f,
            showMeteors = true,
            modifier = Modifier.fillMaxSize(),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .testTag("money_converter_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NexisBrandMark(size = 24.dp, glowEnergy = if (isLoading) 0.8f else 0.2f)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Money Converter",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = NexisSerifFontFamily,
                            ),
                            color = NexisTextPrimary,
                        )
                        Text(
                            text = when {
                                isLoading -> "Updating live rates..."
                                snapshot != null && snapshot?.fromCache == false -> "Live · ${snapshot?.updatedLabel}"
                                snapshot != null -> "Saved · ${snapshot?.updatedLabel}"
                                else -> "Tap refresh to fetch live rates"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (snapshot?.fromCache == false) NexisOrangeCore else NexisTextMuted,
                        )
                    }
                    IconButton(
                        onClick = { refreshRates() },
                        enabled = !isLoading,
                        modifier = Modifier.testTag("fx_refresh_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = NexisOrangeBright,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh live rates",
                                tint = NexisOrangeBright,
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = NexisCharcoal.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, NexisError.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = NexisTextPrimary,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // Main realistic dual-card converter with floating Swap button
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // FROM card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = NexisCharcoal.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, NexisOrange.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "YOU SEND",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                                        color = NexisTextMuted,
                                    )
                                    CurrencyPickerPill(
                                        currency = fromCurrency,
                                        onClick = {
                                            searchQuery = ""
                                            pickingFor = "from"
                                        },
                                        testTag = "fx_from_picker",
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = fromCurrency.symbol,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = NexisOrangeBright,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    BasicTextField(
                                        value = amountText,
                                        onValueChange = { raw ->
                                            val filtered = raw.filter { it.isDigit() || it == '.' }
                                            if (filtered.count { it == '.' } <= 1 && filtered.length <= 14) {
                                                amountText = filtered
                                            }
                                        },
                                        textStyle = MaterialTheme.typography.displayMedium.copy(
                                            color = NexisTextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        cursorBrush = SolidColor(NexisOrangeCore),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("fx_amount_input"),
                                    )
                                }
                                // Quick amount chips
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("10", "50", "100", "500", "1000").forEach { preset ->
                                        Surface(
                                            onClick = { amountText = preset },
                                            shape = RoundedCornerShape(50),
                                            color = if (amountText == preset) NexisOrangeContainer else NexisSurfaceElevated,
                                            border = BorderStroke(
                                                1.dp,
                                                if (amountText == preset) NexisOrangeBright else NexisOrange.copy(alpha = 0.2f),
                                            ),
                                        ) {
                                            Text(
                                                text = preset,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (amountText == preset) NexisOrangeCore else NexisTextSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // TO card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = NexisSurfaceElevated.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "CONVERTED",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                                        color = NexisOrangeCore,
                                    )
                                    CurrencyPickerPill(
                                        currency = toCurrency,
                                        onClick = {
                                            searchQuery = ""
                                            pickingFor = "to"
                                        },
                                        testTag = "fx_to_picker",
                                    )
                                }
                                Text(
                                    text = if (convertedVal != null) {
                                        "${toCurrency.symbol} ${formatCurrencyAmount(convertedVal)}"
                                    } else {
                                        "—"
                                    },
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        color = NexisOrangeCore,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("fx_converted_output"),
                                )
                                Text(
                                    text = if (unitRate != null) {
                                        "1 ${fromCurrency.code} = ${formatCurrencyAmount(unitRate, 4)} ${toCurrency.code}"
                                    } else {
                                        "Waiting for live exchange rates..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NexisTextSecondary,
                                )
                            }
                        }
                    }

                    // Floating animated Swap button centered between cards
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(NexisOrangeCore, NexisOrangeBright, NexisOrange)))
                            .clickable {
                                val oldFrom = fromCurrency
                                fromCurrency = toCurrency
                                toCurrency = oldFrom
                                swapSpinTarget += 180f
                            }
                            .testTag("fx_swap_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapVert,
                            contentDescription = "Swap currencies",
                            tint = NexisBlack,
                            modifier = Modifier
                                .size(26.dp)
                                .graphicsLayer { rotationZ = swapRotation },
                        )
                    }
                }
            }

            // Ask Lunar about this conversion
            item {
                Button(
                    onClick = {
                        val summary = if (convertedVal != null) {
                            "What can ${fromCurrency.symbol}$amountText ${fromCurrency.code} (about ${toCurrency.symbol}${formatCurrencyAmount(convertedVal)} ${toCurrency.code}) buy, and any quick currency tips?"
                        } else {
                            "Give me a quick overview of the ${fromCurrency.code} to ${toCurrency.code} exchange rate."
                        }
                        onAskLunar(summary)
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NexisOrangeContainer,
                        contentColor = NexisOrangeCore,
                    ),
                    border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("fx_ask_lunar_button"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ask Lunar about this rate", fontWeight = FontWeight.SemiBold)
                }
            }

            // Live multi-currency breakdown table
            if (rates != null) {
                item {
                    Text(
                        text = "Quick Compare (${fromCurrency.symbol}${formatCurrencyAmount(amountVal)} ${fromCurrency.code})",
                        style = MaterialTheme.typography.titleSmall,
                        color = NexisTextSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
                val compareList = SUPPORTED_CURRENCIES.filter {
                    it.code in QuickCompareCodes && it.code != fromCurrency.code
                }
                items(compareList, key = { it.code }) { target ->
                    val valOut = repo.convert(amountVal, fromCurrency.code, target.code, rates)
                    val oneUnit = repo.convert(1.0, fromCurrency.code, target.code, rates)
                    Surface(
                        onClick = { toCurrency = target },
                        shape = RoundedCornerShape(18.dp),
                        color = NexisCharcoal.copy(alpha = 0.84f),
                        border = BorderStroke(
                            1.dp,
                            if (target.code == toCurrency.code) NexisOrangeBright.copy(alpha = 0.65f)
                            else NexisOrange.copy(alpha = 0.16f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = target.flag, fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${target.code} · ${target.name}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = NexisTextPrimary,
                                )
                                Text(
                                    text = if (oneUnit != null) "1 ${fromCurrency.code} = ${formatCurrencyAmount(oneUnit, 4)} ${target.code}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NexisTextMuted,
                                )
                            }
                            Text(
                                text = if (valOut != null) "${target.symbol}${formatCurrencyAmount(valOut)}" else "—",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = NexisOrangeBright,
                            )
                        }
                    }
                }
            }
        }
    }

    if (pickingFor != null) {
        val filtered = remember(searchQuery) {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            if (q.isEmpty()) SUPPORTED_CURRENCIES
            else SUPPORTED_CURRENCIES.filter {
                it.code.lowercase().contains(q) || it.name.lowercase().contains(q)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { pickingFor = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = NexisCharcoal,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CurrencyExchange, contentDescription = null, tint = NexisOrangeBright)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (pickingFor == "from") "Select source currency" else "Select target currency",
                        style = MaterialTheme.typography.titleLarge,
                        color = NexisTextPrimary,
                    )
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search USD, JMD, Euro, Yen...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NexisOrangeBright,
                        unfocusedBorderColor = NexisOrange.copy(alpha = 0.28f),
                        focusedTextColor = NexisTextPrimary,
                        unfocusedTextColor = NexisTextPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                ) {
                    items(filtered, key = { it.code }) { info ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (pickingFor == "from") fromCurrency = info else toCurrency = info
                                    pickingFor = null
                                }
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = info.flag, fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(info.code, style = MaterialTheme.typography.titleMedium, color = NexisTextPrimary)
                                Text(info.name, style = MaterialTheme.typography.bodySmall, color = NexisTextMuted)
                            }
                            Text(info.symbol, style = MaterialTheme.typography.titleMedium, color = NexisOrangeBright)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyPickerPill(
    currency: CurrencyInfo,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = NexisBlack.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.40f)),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = currency.flag, fontSize = 18.sp)
            Text(
                text = currency.code,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = NexisTextPrimary,
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Choose currency",
                tint = NexisOrangeBright,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatCurrencyAmount(value: Double, maxDecimals: Int = 2): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (value >= 1000.0 && maxDecimals == 2) 2 else 0
        maximumFractionDigits = maxDecimals
    }
    return nf.format(value)
}
