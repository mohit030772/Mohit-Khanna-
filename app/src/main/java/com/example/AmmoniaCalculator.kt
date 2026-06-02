package com.example

import kotlin.math.ln

data class SatPoint(
    val t: Double,       // Temperature in Celsius
    val pSat: Double,    // Saturation pressure in kPa absolute
    val vf: Double,      // Specific volume of liquid, m3/kg
    val vg: Double,      // Specific volume of vapor, m3/kg
    val hf: Double,      // Enthalpy of liquid, kJ/kg
    val hg: Double,      // Enthalpy of vapor, kJ/kg
    val sf: Double,      // Entropy of liquid, kJ/kg-K
    val sg: Double       // Entropy of vapor, kJ/kg-K
)

object AmmoniaCalculator {
    val saturationPoints = listOf(
        SatPoint(-50.0, 40.85, 0.001423, 2.628, -44.4, 1373.1, -0.198, 6.160),
        SatPoint(-40.0, 71.74, 0.001449, 1.554, 0.0, 1389.0, 0.0, 5.957),
        SatPoint(-30.0, 119.5, 0.001476, 0.963, 44.7, 1403.9, 0.187, 5.774),
        SatPoint(-20.0, 190.2, 0.001504, 0.622, 89.8, 1417.8, 0.367, 5.611),
        SatPoint(-10.0, 290.7, 0.001534, 0.418, 135.4, 1430.7, 0.542, 5.464),
        SatPoint(0.0, 429.4, 0.001566, 0.2892, 181.5, 1442.2, 0.711, 5.332),
        SatPoint(10.0, 614.9, 0.001601, 0.2054, 227.6, 1452.9, 0.876, 5.201),
        SatPoint(20.0, 857.5, 0.001639, 0.1492, 274.3, 1461.5, 1.044, 5.086),
        SatPoint(30.0, 1167.0, 0.001680, 0.1105, 322.2, 1468.9, 1.203, 4.981),
        SatPoint(40.0, 1554.9, 0.001725, 0.0831, 371.4, 1474.1, 1.362, 4.881),
        SatPoint(50.0, 2033.4, 0.001777, 0.0634, 422.3, 1477.5, 1.517, 4.787),
        SatPoint(60.0, 2614.1, 0.001837, 0.0487, 475.2, 1478.0, 1.673, 4.694),
        SatPoint(70.0, 3312.4, 0.001907, 0.0378, 530.4, 1476.0, 1.831, 4.601),
        SatPoint(80.0, 4138.1, 0.001993, 0.0294, 588.7, 1470.5, 1.996, 4.502),
        SatPoint(90.0, 5102.4, 0.002100, 0.0229, 650.6, 1461.2, 2.164, 4.398),
        SatPoint(100.0, 6254.3, 0.002230, 0.0181, 720.6, 1445.6, 2.348, 4.288),
        SatPoint(110.0, 7530.0, 0.002420, 0.0141, 794.5, 1422.3, 2.531, 4.167),
        SatPoint(120.0, 9110.0, 0.002750, 0.0108, 880.2, 1385.4, 2.748, 4.021),
        SatPoint(130.0, 10950.0, 0.003500, 0.0062, 980.0, 1280.0, 2.980, 3.780)
    )

    /**
     * Performs standard linear interpolation between two known data points (x1, y1) and (x2, y2).
     * For a given coordinate x, returns the corresponding y coordinate.
     */
    fun linearInterpolate(x: Double, x1: Double, y1: Double, x2: Double, y2: Double): Double {
        if (x1 == x2) return y1
        return y1 + (y2 - y1) * (x - x1) / (x2 - x1)
    }

    fun interpolate(t: Double, selector: (SatPoint) -> Double): Double {
        if (t <= -50.0) return selector(saturationPoints.first())
        if (t >= 130.0) return selector(saturationPoints.last())
        
        for (i in 0 until saturationPoints.size - 1) {
            val p1 = saturationPoints[i]
            val p2 = saturationPoints[i + 1]
            if (t >= p1.t && t <= p2.t) {
                return linearInterpolate(t, p1.t, selector(p1), p2.t, selector(p2))
            }
        }
        return selector(saturationPoints.first())
    }

    fun getPsat(t: Double): Double = interpolate(t, SatPoint::pSat)

    fun getTsat(pAbs: Double): Double {
        val firstPat = saturationPoints.first().pSat
        val lastPat = saturationPoints.last().pSat
        if (pAbs <= firstPat) return saturationPoints.first().t
        if (pAbs >= lastPat) return saturationPoints.last().t
        
        for (i in 0 until saturationPoints.size - 1) {
            val p1 = saturationPoints[i]
            val p2 = saturationPoints[i + 1]
            if (pAbs >= p1.pSat && pAbs <= p2.pSat) {
                return linearInterpolate(pAbs, p1.pSat, p1.t, p2.pSat, p2.t)
            }
        }
        return saturationPoints.first().t
    }

    data class CalculationResult(
        val phase: String,            // "Subcooled Liquid", "Superheated Vapour", "Two-Phase"
        val t: Double,                 // Display temperature in Celsius
        val pGauge: Double,            // Display pressure in kPa gauge
        val pAbs: Double,              // Display pressure in kPa absolute
        val v: Double,                 // Specific volume m3/kg
        val d: Double,                 // Density kg/m3
        val h: Double,                 // Enthalpy kJ/kg
        val s: Double,                 // Entropy kJ/kg-K
        val tSat: Double,              // Saturation Temp at local Pressure
        val pSat: Double,              // Saturation Pressure at local Temp
        val subcoolingOrSuperheat: Double, // degrees C (0 if Saturated)
        val quality: Double?           // Dryness fraction if Saturated
    )

    fun calculate(tInput: Double, pGaugeInput: Double, fixToSaturation: Boolean, qualityInput: Double): CalculationResult {
        // Atmospheric pressure
        val pAtm = 101.325
        
        if (fixToSaturation) {
            // Lock state to the saturation line based on input temperature
            val t = tInput.coerceIn(-50.0, 130.0)
            val pSat = getPsat(t)
            val pAbs = pSat
            val pGauge = pSat - pAtm
            val vf = interpolate(t, SatPoint::vf)
            val vg = interpolate(t, SatPoint::vg)
            val hf = interpolate(t, SatPoint::hf)
            val hg = interpolate(t, SatPoint::hg)
            val sf = interpolate(t, SatPoint::sf)
            val sg = interpolate(t, SatPoint::sg)
            
            val x = qualityInput.coerceIn(0.0, 1.0)
            val v = vf + x * (vg - vf)
            val h = hf + x * (hg - hf)
            val s = sf + x * (sg - sf)
            val d = 1.0 / v
            
            val phase = when {
                x == 0.0 -> "Saturated Liquid"
                x == 1.0 -> "Saturated Vapor"
                else -> "Two-Phase Blend (Quality: ${(x*100).toInt()}%)"
            }
            
            return CalculationResult(
                phase = phase,
                t = t,
                pGauge = pGauge,
                pAbs = pAbs,
                v = v,
                d = d,
                h = h,
                s = s,
                tSat = t,
                pSat = pSat,
                subcoolingOrSuperheat = 0.0,
                quality = x
            )
        } else {
            // Temperature and Pressure are completely independent parameters
            val t = tInput.coerceIn(-50.0, 150.0)
            val pGauge = pGaugeInput.coerceIn(-60.0, 11500.0)
            val pAbs = pGauge + pAtm
            
            val tSat = getTsat(pAbs)
            val pSat = getPsat(t)
            
            val tCritical = 132.4
            val pCritical = 11333.0
            
            return when {
                t >= tCritical && pAbs >= pCritical -> {
                    // Supercritical Fluid
                    val vg130 = interpolate(130.0, SatPoint::vg)
                    val hg130 = interpolate(130.0, SatPoint::hg)
                    val sg130 = interpolate(130.0, SatPoint::sg)
                    val v = vg130 * (t + 273.15) / (130.0 + 273.15)
                    val cp = 2.15
                    val h = hg130 + cp * (t - 130.0)
                    val s = sg130 + cp * ln((t + 273.15) / (130.0 + 273.15))
                    val d = 1.0 / v
                    
                    CalculationResult(
                        phase = "Supercritical Fluid",
                        t = t,
                        pGauge = pGauge,
                        pAbs = pAbs,
                        v = v,
                        d = d,
                        h = h,
                        s = s,
                        tSat = tCritical,
                        pSat = pCritical,
                        subcoolingOrSuperheat = t - tCritical,
                        quality = null
                    )
                }
                t >= tCritical && pAbs < pCritical -> {
                    // Superheat gas at supercritical temperature but low pressure
                    val vgAtTsat = interpolate(tSat, SatPoint::vg)
                    val hgAtTsat = interpolate(tSat, SatPoint::hg)
                    val sgAtTsat = interpolate(tSat, SatPoint::sg)
                    val v = vgAtTsat * (t + 273.15) / (tSat + 273.15)
                    val superheat = t - tSat
                    val cp = 2.15
                    val h = hgAtTsat + cp * superheat
                    val s = sgAtTsat + cp * ln((t + 15.0) / (tSat + 273.15)) // guard ln arguments
                    val d = 1.0 / v
                    
                    CalculationResult(
                        phase = "Superheated Gas (Supercritical Temp)",
                        t = t,
                        pGauge = pGauge,
                        pAbs = pAbs,
                        v = v,
                        d = d,
                        h = h,
                        s = s,
                        tSat = tSat,
                        pSat = pSat,
                        subcoolingOrSuperheat = superheat,
                        quality = 1.0
                    )
                }
                t < tCritical && pAbs >= pCritical -> {
                    // Compressed Fluid (dense liquid-like state)
                    val vf130 = interpolate(130.0, SatPoint::vf)
                    val hf130 = interpolate(130.0, SatPoint::hf)
                    val sf130 = interpolate(130.0, SatPoint::sf)
                    val v = vf130
                    val h = hf130
                    val s = sf130
                    val d = 1.0 / v
                    
                    CalculationResult(
                        phase = "Compressed Fluid (Dense Phase)",
                        t = t,
                        pGauge = pGauge,
                        pAbs = pAbs,
                        v = v,
                        d = d,
                        h = h,
                        s = s,
                        tSat = tCritical,
                        pSat = pCritical,
                        subcoolingOrSuperheat = tCritical - t,
                        quality = 0.0
                    )
                }
                else -> {
                    // Normal subcritical state
                    if (t < tSat - 0.05) {
                        // Liquid Phase (Subcooled)
                        val vf = interpolate(t, SatPoint::vf)
                        val hf = interpolate(t, SatPoint::hf)
                        val sf = interpolate(t, SatPoint::sf)
                        val v = vf
                        val h = hf
                        val s = sf
                        val d = 1.0 / v
                        val subcooling = tSat - t
                        
                        CalculationResult(
                            phase = "Subcooled Liquid (Highly Compressed)",
                            t = t,
                            pGauge = pGauge,
                            pAbs = pAbs,
                            v = v,
                            d = d,
                            h = h,
                            s = s,
                            tSat = tSat,
                            pSat = pSat,
                            subcoolingOrSuperheat = subcooling,
                            quality = 0.0
                        )
                    } else if (t > tSat + 0.05) {
                        // Gas/Vapor Phase (Superheated)
                        val vgAtTsat = interpolate(tSat, SatPoint::vg)
                        val hgAtTsat = interpolate(tSat, SatPoint::hg)
                        val sgAtTsat = interpolate(tSat, SatPoint::sg)
                        
                        // Real-gas temperature corrections
                        val v = vgAtTsat * (t + 273.15) / (tSat + 273.15)
                        val superheat = t - tSat
                        val cp = 2.15 // average specific heat of Ammonia superheated vapor, kJ/kg-K
                        val h = hgAtTsat + cp * superheat
                        val s = sgAtTsat + cp * ln((t + 273.15) / (tSat + 273.15))
                        val d = 1.0 / v
                        
                        CalculationResult(
                            phase = "Superheated Vapor (Dry Gas)",
                            t = t,
                            pGauge = pGauge,
                            pAbs = pAbs,
                            v = v,
                            d = d,
                            h = h,
                            s = s,
                            tSat = tSat,
                            pSat = pSat,
                            subcoolingOrSuperheat = superheat,
                            quality = 1.0
                        )
                    } else {
                        // Near Saturated Two-Phase Blend boundary
                        val vf = interpolate(tSat, SatPoint::vf)
                        val vg = interpolate(tSat, SatPoint::vg)
                        val hf = interpolate(tSat, SatPoint::hf)
                        val hg = interpolate(tSat, SatPoint::hg)
                        val sf = interpolate(tSat, SatPoint::sf)
                        val sg = interpolate(tSat, SatPoint::sg)
                        
                        // Assume default quality of 0.5 (or we can estimate a slider)
                        val x = 0.5
                        val v = vf + x * (vg - vf)
                        val h = hf + x * (hg - hf)
                        val s = sf + x * (sg - sf)
                        val d = 1.0 / v
                        
                        CalculationResult(
                            phase = "Saturated Two-Phase Mixture",
                            t = t,
                            pGauge = pGauge,
                            pAbs = pAbs,
                            v = v,
                            d = d,
                            h = h,
                            s = s,
                            tSat = tSat,
                            pSat = pSat,
                            subcoolingOrSuperheat = 0.0,
                            quality = x
                        )
                    }
                }
            }
        }
    }
}
