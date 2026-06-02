package com.example

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// Professional Polish styling color definitions (extracted from theme design)
val CosmicDarkBg = Color(0xFFF3F4F9)         // Canvas Background slate (#F3F4F9)
val CosmicSurface = Color(0xFFE1E2EC)        // Soft gray-blue container background (#E1E2EC)
val CosmicCardBg = Color(0xFFFFFFFF)         // White cards background (#FFFFFF)
val CosmicCyanGlow = Color(0xFF4459A9)       // Deep Indigo brand primary (#4459A9)
val CosmicTeal = Color(0xFF0F766E)           // Polished Teal Mixture Accent
val CosmicAmber = Color(0xFFC2410C)          // Bronze Amber Vapor Accent
val CosmicBlue = Color(0xFF2E63D2)           // Cobalt Blue Liquid Accent
val CosmicTextPrimary = Color(0xFF1B1B1F)    // Obsidian Black primary text (#1B1B1F)
val CosmicTextSecondary = Color(0xFF44464F)  // Polished slate gray secondary text (#44464F)

// Highlight background for computed state card
val PolishHighlightCardBg = Color(0xFFDDE1FF) // Lavender Blue highlight card (#DDE1FF)
val PolishBorder = Color(0xFFC7C6D0)          // Subtle card border grey (#C7C6D0)
val PolishTextMuted = Color(0xFF767680)       // Clean muted labels text (#767680)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmmoniaPropertiesScreen(
    viewModel: AmmoniaViewModel,
    modifier: Modifier = Modifier
) {
    val tCelsius by viewModel.tCelsius.collectAsStateWithLifecycle()
    val pGaugeKpa by viewModel.pGaugeKpa.collectAsStateWithLifecycle()
    val fixToSaturation by viewModel.fixToSaturation.collectAsStateWithLifecycle()
    val quality by viewModel.quality.collectAsStateWithLifecycle()
    val tempUnit by viewModel.tempUnit.collectAsStateWithLifecycle()
    val pressUnit by viewModel.pressUnit.collectAsStateWithLifecycle()

    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    val csvContent = viewModel.generateCsvData()
                    outputStream.write(csvContent.toByteArray(Charsets.UTF_8))
                    Toast.makeText(context, "CSV exported successfully", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error saving file: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Dynamically calculate the properties using our model
    val calcResult = remember(tCelsius, pGaugeKpa, fixToSaturation, quality) {
        AmmoniaCalculator.calculate(tCelsius, pGaugeKpa, fixToSaturation, quality)
    }

    val copySummary = remember(calcResult, tempUnit, pressUnit, quality, fixToSaturation) {
        val tempLabel = when (tempUnit) {
            "K" -> String.format(java.util.Locale.US, "%.2f K", tCelsius + 273.15)
            "°F" -> String.format(java.util.Locale.US, "%.2f °F", tCelsius * 1.8 + 32.0)
            else -> String.format(java.util.Locale.US, "%.2f °C", tCelsius)
        }
        val pressLabel = when (pressUnit) {
            "kg/cm²(g)" -> String.format(java.util.Locale.US, "%.3f kg/cm²(g)", pGaugeKpa / 98.0665)
            "bar(g)" -> String.format(java.util.Locale.US, "%.3f bar(g)", pGaugeKpa / 100.0)
            "psi(g)" -> String.format(java.util.Locale.US, "%.3f psi(g)", pGaugeKpa / 6.89476)
            else -> String.format(java.util.Locale.US, "%.3f kPa(g)", pGaugeKpa)
        }

        """
        AMMONIA (NH₃) THERMODYNAMIC COMPUTE STATE SUMMARY
        --------------------------------------------------
        Status Phase: ${calcResult.phase.uppercase()}
        Temperature: $tempLabel
        Gauge Pressure: $pressLabel
        Absolute Pressure: ${String.format(java.util.Locale.US, "%.3f kPa(a)", calcResult.pAbs)} (${String.format(java.util.Locale.US, "%.3f bar(a)", calcResult.pAbs / 100.0)})

        THERMODYNAMIC ENVELOPE PROPERTIES:
        Specific Volume (v): ${String.format(java.util.Locale.US, "%.6f", calcResult.v)} m³/kg
        Density (ρ): ${String.format(java.util.Locale.US, "%.2f", calcResult.d)} kg/m³
        Enthalpy (h): ${String.format(java.util.Locale.US, "%.1f", calcResult.h)} kJ/kg
        Entropy (s): ${String.format(java.util.Locale.US, "%.4f", calcResult.s)} kJ/kg·K

        DIAGNOSTICS:
        Saturation Temperature (T_sat): ${String.format(java.util.Locale.US, "%.2f °C", calcResult.tSat)}
        Saturation Pressure (P_sat): ${String.format(java.util.Locale.US, "%.3f kPa(a)", calcResult.pSat)}
        ${if (fixToSaturation) "Vapor Quality (x): " + String.format(java.util.Locale.US, "%.2f", quality) else ""}
        --------------------------------------------------
        Generated via Android Ammonia Properties Engine
        """.trimIndent()
    }

    // Dynamic color coding based on the current phase
    val phaseColor by animateColorAsState(
        targetValue = when {
            calcResult.phase.contains("Liquid") -> CosmicBlue
            calcResult.phase.contains("Vapor") || calcResult.phase.contains("Vapour") -> CosmicAmber
            else -> CosmicTeal
        },
        label = "phaseColor"
    )

    var isTempFocused by remember { mutableStateOf(false) }
    var localTempStr by remember { mutableStateOf("") }

    LaunchedEffect(tCelsius, tempUnit) {
        if (!isTempFocused) {
            val displayVal = when (tempUnit) {
                "K" -> tCelsius + 273.15
                "°F" -> tCelsius * 1.8 + 32.0
                else -> tCelsius
            }
            localTempStr = String.format("%.2f", displayVal)
        }
    }

    var isPressFocused by remember { mutableStateOf(false) }
    var localPressStr by remember { mutableStateOf("") }

    LaunchedEffect(pGaugeKpa, pressUnit) {
        if (!isPressFocused) {
            val displayVal = when (pressUnit) {
                "kg/cm²(g)" -> pGaugeKpa / 98.0665
                "bar(g)" -> pGaugeKpa / 100.0
                "psi(g)" -> pGaugeKpa / 6.89476
                else -> pGaugeKpa
            }
            localPressStr = String.format("%.3f", displayVal)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "AMMONIA NH₃ PROPERTIES",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CosmicCyanGlow,
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(phaseColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .border(1.dp, phaseColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "OFFLINE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = phaseColor
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CosmicDarkBg
                ),
                actions = {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CosmicSurface) // Matches #E1E2EC gray-blue container bg
                            .clickable {
                                viewModel.setTemperatureCelsius(25.0)
                                viewModel.setPressureGaugeKpa(500.0)
                                viewModel.setFixToSaturation(false)
                                viewModel.setQuality(0.5)
                            }
                            .padding(8.dp)
                            .testTag("reset_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset parameters to default values",
                            tint = CosmicTextPrimary // Dark Obsidian color
                        )
                    }
                }
            )
        },
        containerColor = CosmicDarkBg,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(CosmicDarkBg, CosmicSurface)
                    )
                )
                .verticalScroll(scrollState)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // QUICK DESCRIPTION BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CosmicCardBg)
                    .border(BorderStroke(1.dp, PolishBorder), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "info icon",
                        tint = CosmicCyanGlow,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Engineering calculator for saturated and superheated Ammonia (R-717) thermodynamic states. Fully offline formulas.",
                        fontSize = 12.sp,
                        color = CosmicTextSecondary,
                        lineHeight = 18.sp
                    )
                }
            }

            // SECTION 1: UNIT SELECTORS & CONTROL CARD
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicCardBg),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PolishBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "DISPLAY UNITS CONFIGURATION",
                        fontWeight = FontWeight.Bold,
                        color = CosmicCyanGlow,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )

                    // METRIC VS IMPERIAL MASTER TOGGLE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Imperial Unit System",
                                color = CosmicTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                if (tempUnit == "°F" && pressUnit == "psi(g)") 
                                    "Fahrenheit (°F) and psi(g)" 
                                else if (tempUnit == "°C" && pressUnit == "bar(g)")
                                    "Metric: Celsius (°C) and bar(g)"
                                else
                                    "Custom mix; toggle for Imperial",
                                color = CosmicTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = tempUnit == "°F" && pressUnit == "psi(g)",
                            onCheckedChange = { isImperial ->
                                if (isImperial) {
                                    viewModel.setTempUnit("°F")
                                    viewModel.setPressUnit("psi(g)")
                                } else {
                                    viewModel.setTempUnit("°C")
                                    viewModel.setPressUnit("bar(g)")
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CosmicCyanGlow,
                                uncheckedThumbColor = CosmicTextSecondary,
                                uncheckedTrackColor = CosmicDarkBg
                            ),
                            modifier = Modifier.testTag("unit_system_toggle")
                        )
                    }

                    HorizontalDivider(color = CosmicSurface, thickness = 1.dp)

                    // TEMP UNIT PILLED SELECTOR
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Temperature", color = CosmicTextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CosmicDarkBg) // Matches #F3F4F9 canvas bg
                                .border(1.dp, CosmicSurface, RoundedCornerShape(10.dp))
                                .padding(2.dp)
                        ) {
                            listOf("°C", "K", "°F").forEach { unit ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (tempUnit == unit) PolishHighlightCardBg else Color.Transparent) // Highlight pill background
                                        .clickable { viewModel.setTempUnit(unit) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                        .testTag("temp_unit_$unit"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unit,
                                        fontWeight = FontWeight.Bold,
                                        color = if (tempUnit == unit) CosmicCyanGlow else CosmicTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // PRESSURE UNIT PILLED SELECTOR
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pressure gauge", color = CosmicTextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CosmicDarkBg)
                                .border(1.dp, CosmicSurface, RoundedCornerShape(10.dp))
                                .padding(2.dp)
                        ) {
                            listOf("kPa(g)", "kg/cm²(g)", "bar(g)", "psi(g)").forEach { unit ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (pressUnit == unit) PolishHighlightCardBg else Color.Transparent)
                                        .clickable { viewModel.setPressUnit(unit) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("press_unit_$unit"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unit.substringBefore("(g)"),
                                        fontWeight = FontWeight.Bold,
                                        color = if (pressUnit == unit) CosmicCyanGlow else CosmicTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = CosmicSurface, thickness = 1.dp)

                    // FIXED TO SATURATION SWITCH
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Lock State to Saturation Curve",
                                color = CosmicTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                "Fix pressure automatically to P_sat(T)",
                                color = CosmicTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = fixToSaturation,
                            onCheckedChange = { viewModel.setFixToSaturation(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CosmicCyanGlow,
                                uncheckedThumbColor = CosmicTextSecondary,
                                uncheckedTrackColor = CosmicDarkBg
                            ),
                            modifier = Modifier.testTag("saturation_lock_switch")
                        )
                    }
                }
            }

            // SECTION 2: VARIABLE CONTROLLERS (SLIDERS & NUMBERS)
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicCardBg),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PolishBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "THERMODYNAMIC INPUT STATES",
                        fontWeight = FontWeight.Bold,
                        color = CosmicCyanGlow,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    // TEMPERATURE CONTROLLER
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Temperature ($tempUnit)",
                                color = CosmicTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedTextField(
                                    value = localTempStr,
                                    onValueChange = {
                                        localTempStr = it
                                        it.toDoubleOrNull()?.let { doubleVal ->
                                            val cVal = viewModel.convertTempToCelsius(doubleVal, tempUnit)
                                            viewModel.setTemperatureCelsius(cVal)
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CosmicCyanGlow,
                                        unfocusedBorderColor = PolishBorder,
                                        focusedTextColor = CosmicTextPrimary,
                                        unfocusedTextColor = CosmicTextPrimary
                                    ),
                                    modifier = Modifier
                                        .width(90.dp)
                                        .height(48.dp)
                                        .testTag("t_input_text")
                                        .onFocusChanged { focusState ->
                                            isTempFocused = focusState.isFocused
                                            if (!focusState.isFocused) {
                                                val displayVal = when (tempUnit) {
                                                    "K" -> tCelsius + 273.15
                                                    "°F" -> tCelsius * 1.8 + 32.0
                                                    else -> tCelsius
                                                }
                                                localTempStr = String.format("%.2f", displayVal)
                                            }
                                        }
                                )
                            }
                        }

                        // Display Slider for Celsius internally
                        val displayTVal = when (tempUnit) {
                            "K" -> tCelsius + 273.15
                            "°F" -> tCelsius * 1.8 + 32.0
                            else -> tCelsius
                        }
                        val minT = when (tempUnit) {
                            "K" -> 223.15
                            "°F" -> -58.0
                            else -> -50.0
                        }
                        val maxT = when (tempUnit) {
                            "K" -> 423.15
                            "°F" -> 302.0
                            else -> 150.0
                        }

                        Slider(
                            value = displayTVal.toFloat().coerceIn(minT.toFloat(), maxT.toFloat()),
                            onValueChange = {
                                val cVal = viewModel.convertTempToCelsius(it.toDouble(), tempUnit)
                                viewModel.setTemperatureCelsius(cVal)
                            },
                            valueRange = minT.toFloat()..maxT.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = CosmicCyanGlow,
                                activeTrackColor = CosmicCyanGlow,
                                inactiveTrackColor = CosmicSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("t_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(viewModel.getTempRangeString(tempUnit), color = CosmicTextSecondary, fontSize = 10.sp)
                        }
                    }

                    // PRESSURE CONTROLLER (Enabled if not fixed to Saturation)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pressure ($pressUnit)",
                                color = if (fixToSaturation) CosmicTextSecondary else CosmicTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            OutlinedTextField(
                                value = localPressStr,
                                enabled = !fixToSaturation,
                                onValueChange = {
                                    localPressStr = it
                                    it.toDoubleOrNull()?.let { doubleVal ->
                                        val kpaVal = viewModel.convertPressToGaugeKpa(doubleVal, pressUnit)
                                        viewModel.setPressureGaugeKpa(kpaVal)
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CosmicCyanGlow,
                                    unfocusedBorderColor = PolishBorder,
                                    disabledBorderColor = CosmicDarkBg,
                                    focusedTextColor = CosmicTextPrimary,
                                    unfocusedTextColor = CosmicTextPrimary,
                                    disabledTextColor = CosmicTextSecondary
                                ),
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(48.dp)
                                    .testTag("p_input_text")
                                    .onFocusChanged { focusState ->
                                        isPressFocused = focusState.isFocused
                                        if (!focusState.isFocused) {
                                            val displayVal = when (pressUnit) {
                                                "kg/cm²(g)" -> pGaugeKpa / 98.0665
                                                "bar(g)" -> pGaugeKpa / 100.0
                                                "psi(g)" -> pGaugeKpa / 6.89476
                                                else -> pGaugeKpa
                                            }
                                            localPressStr = String.format("%.3f", displayVal)
                                        }
                                    }
                            )
                        }

                        val displayPVal = when (pressUnit) {
                            "kg/cm²(g)" -> pGaugeKpa / 98.0665
                            "bar(g)" -> pGaugeKpa / 100.0
                            "psi(g)" -> pGaugeKpa / 6.89476
                            else -> pGaugeKpa
                        }
                        val minP = when (pressUnit) {
                            "kg/cm²(g)" -> -0.61
                            "bar(g)" -> -0.60
                            "psi(g)" -> -8.7
                            else -> -60.0
                        }
                        val maxP = when (pressUnit) {
                            "kg/cm²(g)" -> 117.0
                            "bar(g)" -> 115.0
                            "psi(g)" -> 1660.0
                            else -> 11500.0
                        }

                        Slider(
                            value = displayPVal.toFloat().coerceIn(minP.toFloat(), maxP.toFloat()),
                            enabled = !fixToSaturation,
                            onValueChange = {
                                val kpaVal = viewModel.convertPressToGaugeKpa(it.toDouble(), pressUnit)
                                viewModel.setPressureGaugeKpa(kpaVal)
                            },
                            valueRange = minP.toFloat()..maxP.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = if (fixToSaturation) CosmicTextSecondary else CosmicCyanGlow,
                                activeTrackColor = if (fixToSaturation) CosmicTextSecondary else CosmicCyanGlow,
                                inactiveTrackColor = CosmicSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("p_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (fixToSaturation) "PRESSURE LOCKED TO SATURATION STATE" else viewModel.getPressRangeString(pressUnit),
                                color = if (fixToSaturation) CosmicTeal else CosmicTextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (fixToSaturation) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    // QUALITY CONTROLLER (Visible only if Fixed to Saturation)
                    AnimatedVisibility(
                        visible = fixToSaturation,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Vapor Quality (Dryness Fraction)",
                                        color = CosmicTextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = String.format("%.2f", quality),
                                    color = CosmicTeal,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }

                            Slider(
                                value = quality.toFloat(),
                                onValueChange = { viewModel.setQuality(it.toDouble()) },
                                valueRange = 0.0f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CosmicTeal,
                                    activeTrackColor = CosmicTeal,
                                    inactiveTrackColor = CosmicSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quality_slider")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("0.0 (Saturated Liquid)", color = CosmicTextSecondary, fontSize = 9.sp)
                                Text("1.0 (Saturated Vapor)", color = CosmicTextSecondary, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }

            // SECTION 3: CALCULATION RESULTS CARD
            Card(
                colors = CardDefaults.cardColors(containerColor = PolishHighlightCardBg), // Lavender Blue
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, CosmicCyanGlow), // Professional Indigo outlined
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Title and Dynamic State Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "COMPUTED STATE",
                                fontWeight = FontWeight.Bold,
                                color = CosmicCyanGlow,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            TextButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(copySummary))
                                    Toast.makeText(context, "Summary copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("copy_summary_button")
                            ) {
                                Text(
                                    text = "COPY",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CosmicCyanGlow,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .background(shapeColorBg(calcResult.phase), RoundedCornerShape(8.dp))
                                .border(1.dp, phaseColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = calcResult.phase.uppercase(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = phaseColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // MAIN PRIMARY PARAMETERS SPLIT GRID
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutputDisplay(
                                label = "SP. VOLUME (v)",
                                value = String.format("%.6f", calcResult.v),
                                unit = "m³/kg"
                            )
                            OutputDisplay(
                                label = "ENTHALPY (h)",
                                value = String.format("%.1f", calcResult.h),
                                unit = "kJ/kg"
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutputDisplay(
                                label = "DENSITY (ρ)",
                                value = String.format("%.2f", calcResult.d),
                                unit = "kg/m³"
                            )
                            OutputDisplay(
                                label = "ENTROPY (s)",
                                value = String.format("%.4f", calcResult.s),
                                unit = "kJ/kg·K"
                            )
                        }
                    }

                    HorizontalDivider(color = CosmicCyanGlow.copy(alpha = 0.2f), thickness = 1.dp)

                    // DIAGNOSTIC DATA
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "STATE DIAGNOSTICS & LIMITS",
                            fontWeight = FontWeight.Bold,
                            color = CosmicTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )

                        DiagnosticRow(
                            label = "Saturation Temperature T_sat(P):",
                            value = viewModel.formatTemperature(calcResult.tSat, tempUnit)
                        )
                        DiagnosticRow(
                            label = "Saturation Pressure P_sat(T):",
                            value = viewModel.formatPressure(calcResult.pSat - 101.325, pressUnit)
                        )
                        if (calcResult.subcoolingOrSuperheat > 0.0 && !fixToSaturation) {
                            val subLabel = if (calcResult.phase.contains("Liquid")) "Subcooling Degree:" else "Superheat Degree:"
                            DiagnosticRow(
                                label = subLabel,
                                value = String.format("%.2f °K", calcResult.subcoolingOrSuperheat),
                                highlightColor = phaseColor
                            )
                        }
                    }
                }
            }

            // SECTION 4: REFERENCE TABLES (SATURATION AT INPUT CONDITIONS)
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicCardBg),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PolishBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SATURATION REFERENCE AT ${String.format("%.1f", tCelsius)} °C",
                            fontWeight = FontWeight.Bold,
                            color = CosmicCyanGlow,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                csvLauncher.launch("ammonia_saturation_properties.csv")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("download_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Download CSV Table",
                                tint = CosmicCyanGlow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "EXPORT CSV",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = CosmicCyanGlow,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Gather saturation properties at the current temperature
                    val sat_p = calcResult.pSat
                    val sat_vf = remember(tCelsius) { AmmoniaCalculator.interpolate(tCelsius, SatPoint::vf) }
                    val sat_vg = remember(tCelsius) { AmmoniaCalculator.interpolate(tCelsius, SatPoint::vg) }
                    val sat_hf = remember(tCelsius) { AmmoniaCalculator.interpolate(tCelsius, SatPoint::hf) }
                    val sat_hg = remember(tCelsius) { AmmoniaCalculator.interpolate(tCelsius, SatPoint::hg) }
                    val sat_sf = remember(tCelsius) { AmmoniaCalculator.interpolate(tCelsius, SatPoint::sf) }
                    val sat_sg = remember(tCelsius) { AmmoniaCalculator.interpolate(tCelsius, SatPoint::sg) }

                    // Reference table rows in a highly responsive Grid
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CosmicDarkBg) // Light gray bg
                            .border(BorderStroke(1.dp, PolishBorder), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Table header
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Property", modifier = Modifier.weight(1.5f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = CosmicCyanGlow)
                            Text("Liquid (f)", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = CosmicCyanGlow, textAlign = TextAlign.End)
                            Text("Vapor (g)", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = CosmicCyanGlow, textAlign = TextAlign.End)
                            Text("Delta (fg)", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 10.sp, color = CosmicCyanGlow, textAlign = TextAlign.End)
                        }
                        
                        HorizontalDivider(color = CosmicCardBg, thickness = 1.dp)

                        ReferenceTableRow(
                            name = "Pressure (kPa abs)",
                            fVal = String.format("%.1f", sat_p),
                            gVal = String.format("%.1f", sat_p),
                            fgVal = "0.0"
                        )
                        ReferenceTableRow(
                            name = "Vol (m³/kg)",
                            fVal = String.format("%.5f", sat_vf),
                            gVal = String.format("%.4f", sat_vg),
                            fgVal = String.format("%.4f", sat_vg - sat_vf)
                        )
                        ReferenceTableRow(
                            name = "Enthalpy (kJ/kg)",
                            fVal = String.format("%.1f", sat_hf),
                            gVal = String.format("%.1f", sat_hg),
                            fgVal = String.format("%.1f", sat_hg - sat_hf)
                        )
                        ReferenceTableRow(
                            name = "Entropy (kJ/kgK)",
                            fVal = String.format("%.3f", sat_sf),
                            gVal = String.format("%.3f", sat_sg),
                            fgVal = String.format("%.3f", sat_sg - sat_sf)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OutputDisplay(
    label: String,
    value: String,
    unit: String
) {
    Column {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = CosmicTextSecondary,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CosmicTextPrimary,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = unit,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = CosmicCyanGlow,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
fun DiagnosticRow(
    label: String,
    value: String,
    highlightColor: Color = CosmicTextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = CosmicTextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = highlightColor,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )
    }
}

@Composable
fun ReferenceTableRow(
    name: String,
    fVal: String,
    gVal: String,
    fgVal: String
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(name, modifier = Modifier.weight(1.5f), fontSize = 10.sp, color = CosmicTextSecondary)
        Text(fVal, modifier = Modifier.weight(1f), fontSize = 10.sp, color = CosmicTextPrimary, textAlign = TextAlign.End, fontFamily = FontFamily.Monospace)
        Text(gVal, modifier = Modifier.weight(1f), fontSize = 10.sp, color = CosmicTextPrimary, textAlign = TextAlign.End, fontFamily = FontFamily.Monospace)
        Text(fgVal, modifier = Modifier.weight(1f), fontSize = 10.sp, color = CosmicCyanGlow, textAlign = TextAlign.End, fontFamily = FontFamily.Monospace)
    }
}

// Helper styling functions
private fun phraseSelectedBg(unit: String): Color {
    return when (unit) {
        "°C", "K", "°F" -> CosmicCyanGlow
        else -> CosmicTeal
    }
}

private fun shapeColorBg(phase: String): Color {
    return when {
        phase.contains("Liquid") -> CosmicBlue.copy(alpha = 0.2f)
        phase.contains("Vapor") || phase.contains("Vapour") -> CosmicAmber.copy(alpha = 0.2f)
        else -> CosmicTeal.copy(alpha = 0.2f)
    }
}
