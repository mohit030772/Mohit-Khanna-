package com.example

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AmmoniaViewModel : ViewModel() {

    // Internal state stored in base SI units: Temperature in Celsius, Pressure in kPa(g)
    private val _tCelsius = MutableStateFlow(25.0)
    val tCelsius: StateFlow<Double> = _tCelsius.asStateFlow()

    private val _pGaugeKpa = MutableStateFlow(500.0)
    val pGaugeKpa: StateFlow<Double> = _pGaugeKpa.asStateFlow()

    private val _fixToSaturation = MutableStateFlow(false)
    val fixToSaturation: StateFlow<Boolean> = _fixToSaturation.asStateFlow()

    private val _quality = MutableStateFlow(0.5)
    val quality: StateFlow<Double> = _quality.asStateFlow()

    // Display Units State
    private val _tempUnit = MutableStateFlow("°C") // "°C", "K", "°F"
    val tempUnit: StateFlow<String> = _tempUnit.asStateFlow()

    private val _pressUnit = MutableStateFlow("kPa(g)") // "kPa(g)", "kg/cm²(g)", "bar(g)", "psi(g)"
    val pressUnit: StateFlow<String> = _pressUnit.asStateFlow()

    // Actions
    fun setTemperatureCelsius(value: Double) {
        val clampedT = value.coerceIn(-50.0, 150.0)
        _tCelsius.value = clampedT
        if (_fixToSaturation.value) {
            val pSat = AmmoniaCalculator.getPsat(clampedT)
            _pGaugeKpa.value = (pSat - 101.325).coerceIn(-60.0, 11500.0)
        }
    }

    fun setPressureGaugeKpa(value: Double) {
        _pGaugeKpa.value = value.coerceIn(-60.0, 11500.0)
    }

    fun setFixToSaturation(value: Boolean) {
        _fixToSaturation.value = value
        if (value) {
            // Force pressure to match saturation pressure at current temperature
            val pSat = AmmoniaCalculator.getPsat(_tCelsius.value)
            _pGaugeKpa.value = (pSat - 101.325).coerceIn(-60.0, 11500.0)
        }
    }

    fun setQuality(value: Double) {
        _quality.value = value.coerceIn(0.0, 1.0)
    }

    fun setTempUnit(unit: String) {
        _tempUnit.value = unit
    }

    fun setPressUnit(unit: String) {
        _pressUnit.value = unit
    }

    // Convert Celsius to other display units
    fun formatTemperature(celsiusVal: Double, unit: String): String {
        return when (unit) {
            "K" -> String.format("%.2f K", celsiusVal + 273.15)
            "°F" -> String.format("%.2f °F", celsiusVal * 1.8 + 32.0)
            else -> String.format("%.2f °C", celsiusVal)
        }
    }

    // Convert display temperature value to Celsius
    fun convertTempToCelsius(displayVal: Double, unit: String): Double {
        return when (unit) {
            "K" -> displayVal - 273.15
            "°F" -> (displayVal - 32.0) / 1.8
            else -> displayVal
        }
    }

    fun getTempRangeString(unit: String): String {
        return when (unit) {
            "K" -> "223.15 K to 423.15 K"
            "°F" -> "-58.0 °F to 302.0 °F"
            else -> "-50.0 °C to 150.0 °C"
        }
    }

    // Convert kPa(g) to other display pressure units
    fun formatPressure(kpaGaugeVal: Double, unit: String): String {
        return when (unit) {
            "kg/cm²(g)" -> String.format("%.3f kg/cm²(g)", kpaGaugeVal / 98.0665)
            "bar(g)" -> String.format("%.3f bar(g)", kpaGaugeVal / 100.0)
            "psi(g)" -> String.format("%.2f psi(g)", kpaGaugeVal / 6.89476)
            else -> String.format("%.1f kPa(g)", kpaGaugeVal)
        }
    }

    fun convertPressToGaugeKpa(displayVal: Double, unit: String): Double {
        return when (unit) {
            "kg/cm²(g)" -> displayVal * 98.0665
            "bar(g)" -> displayVal * 100.0
            "psi(g)" -> displayVal * 6.89476
            else -> displayVal
        }
    }

    fun getPressRangeString(unit: String): String {
        return when (unit) {
            "kg/cm²(g)" -> "-0.61 to 117.0 kg/cm²(g)"
            "bar(g)" -> "-0.60 to 115.0 bar(g)"
            "psi(g)" -> "-8.7 to 1660.0 psi(g)"
            else -> "-60.0 to 11500.0 kPa(g)"
        }
    }

    fun generateCsvData(): String {
        val tUnit = _tempUnit.value
        val pUnit = _pressUnit.value
        val tVal = _tCelsius.value
        val pKpa = _pGaugeKpa.value
        val isLocked = _fixToSaturation.value
        val qual = _quality.value

        val calc = AmmoniaCalculator.calculate(tVal, pKpa, isLocked, qual)

        val csvBuilder = StringBuilder()
        csvBuilder.append("AMMONIA NH3 THERMODYNAMIC PROPERTY EXPORT\n")
        csvBuilder.append("Generated: 2026-06-02\n\n")

        csvBuilder.append("--- CURRENT COMPUTED STATE ---\n")
        csvBuilder.append("Parameter,Value,Unit\n")
        csvBuilder.append("Input Temperature,${formatTemperatureValue(tVal, tUnit)},$tUnit\n")
        csvBuilder.append("Input Gauge Pressure,${formatPressureValue(pKpa, pUnit)},$pUnit\n")
        csvBuilder.append("Phase State,${calc.phase},\n")
        csvBuilder.append("Specific Volume (v),${String.format(java.util.Locale.US, "%.6f", calc.v)},m3/kg\n")
        csvBuilder.append("Density (r),${String.format(java.util.Locale.US, "%.2f", calc.d)},kg/m3\n")
        csvBuilder.append("Enthalpy (h),${String.format(java.util.Locale.US, "%.1f", calc.h)},kJ/kg\n")
        csvBuilder.append("Entropy (s),${String.format(java.util.Locale.US, "%.4f", calc.s)},kJ/kg-K\n")
        csvBuilder.append("Lock State to Saturation Curve,${if (isLocked) "YES" else "NO"},\n")
        if (isLocked) {
            csvBuilder.append("Vapor Quality (x),${String.format(java.util.Locale.US, "%.2f", qual)},\n")
        }
        csvBuilder.append("\n")

        csvBuilder.append("--- SATURATION TABLE REFERENCE ---\n")
        csvBuilder.append("Temperature ($tUnit),Saturation Pressure ($pUnit),Liquid Volume vf (m3/kg),Vapor Volume vg (m3/kg),Liquid Enthalpy hf (kJ/kg),Vapor Enthalpy hg (kJ/kg),Liquid Entropy sf (kJ/kg-K),Vapor Entropy sg (kJ/kg-K)\n")

        for (point in AmmoniaCalculator.saturationPoints) {
            val tc = when (tUnit) {
                "K" -> point.t + 273.15
                "°F" -> point.t * 1.8 + 32.0
                else -> point.t
            }
            val pGaugeKpa = point.pSat - 101.325
            val pc = when (pUnit) {
                "kg/cm²(g)" -> pGaugeKpa / 98.0665
                "bar(g)" -> pGaugeKpa / 100.0
                "psi(g)" -> pGaugeKpa / 6.89476
                else -> pGaugeKpa
            }
            csvBuilder.append(String.format(
                java.util.Locale.US,
                "%.2f,%.3f,%.6f,%.4f,%.1f,%.1f,%.3f,%.3f\n",
                tc, pc, point.vf, point.vg, point.hf, point.hg, point.sf, point.sg
            ))
        }

        return csvBuilder.toString()
    }

    private fun formatTemperatureValue(cVal: Double, unit: String): String {
        val displayVal = when (unit) {
            "K" -> cVal + 273.15
            "°F" -> cVal * 1.8 + 32.0
            else -> cVal
        }
        return String.format(java.util.Locale.US, "%.2f", displayVal)
    }

    private fun formatPressureValue(pKpa: Double, unit: String): String {
        val displayVal = when (unit) {
            "kg/cm²(g)" -> pKpa / 98.0665
            "bar(g)" -> pKpa / 100.0
            "psi(g)" -> pKpa / 6.89476
            else -> pKpa
        }
        return String.format(java.util.Locale.US, "%.3f", displayVal)
    }
}
