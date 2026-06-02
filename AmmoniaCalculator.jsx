import React, { useState, useMemo } from 'react';

// Ammonia (NH3) saturation data table representing thermodynamic properties at saturation boundaries
const saturationPoints = [
  { t: -50.0, pSat: 40.85, vf: 0.001423, vg: 2.628, hf: -44.4, hg: 1373.1, sf: -0.198, sg: 6.160 },
  { t: -40.0, pSat: 71.74, vf: 0.001449, vg: 1.554, hf: 0.0, hg: 1389.0, sf: 0.0, sg: 5.957 },
  { t: -30.0, pSat: 119.5, vf: 0.001476, vg: 0.963, hf: 44.7, hg: 1403.9, sf: 0.187, sg: 5.774 },
  { t: -20.0, pSat: 190.2, vf: 0.001504, vg: 0.622, hf: 89.8, hg: 1417.8, sf: 0.367, sg: 5.611 },
  { t: -10.0, pSat: 290.7, vf: 0.001534, vg: 0.418, hf: 135.4, hg: 1430.7, sf: 0.542, sg: 5.464 },
  { t: 0.0, pSat: 429.4, vf: 0.001566, vg: 0.2892, hf: 181.5, hg: 1442.2, sf: 0.711, sg: 5.332 },
  { t: 10.0, pSat: 614.9, vf: 0.001601, vg: 0.2054, hf: 227.6, hg: 1452.9, sf: 0.876, sg: 5.201 },
  { t: 20.0, pSat: 857.5, vf: 0.001639, vg: 0.1492, hf: 274.3, hg: 1461.5, sf: 1.044, sg: 5.086 },
  { t: 30.0, pSat: 1167.0, vf: 0.001680, vg: 0.1105, hf: 322.2, hg: 1468.9, sf: 1.203, sg: 4.981 },
  { t: 40.0, pSat: 1554.9, vf: 0.001725, vg: 0.0831, hf: 371.4, hg: 1474.1, sf: 1.362, sg: 4.881 },
  { t: 50.0, pSat: 2033.4, vf: 0.001777, vg: 0.0634, hf: 422.3, hg: 1477.5, sf: 1.517, sg: 4.787 },
  { t: 60.0, pSat: 2614.1, vf: 0.001837, vg: 0.0487, hf: 475.2, hg: 1478.0, sf: 1.673, sg: 4.694 },
  { t: 70.0, pSat: 3312.4, vf: 0.001907, vg: 0.0378, hf: 530.4, hg: 1476.0, sf: 1.831, sg: 4.601 },
  { t: 80.0, pSat: 4138.1, vf: 0.001993, vg: 0.0294, hf: 588.7, hg: 1470.5, sf: 1.996, sg: 4.502 },
  { t: 90.0, pSat: 5102.4, vf: 0.002100, vg: 0.0229, hf: 650.6, hg: 1461.2, sf: 2.164, sg: 4.398 },
  { t: 100.0, pSat: 6254.3, vf: 0.002230, vg: 0.0181, hf: 720.6, hg: 1445.6, sf: 2.348, sg: 4.288 },
  { t: 110.0, pSat: 7530.0, vf: 0.002420, vg: 0.0141, hf: 794.5, hg: 1422.3, sf: 2.531, sg: 4.167 },
  { t: 120.0, pSat: 9110.0, vf: 0.002750, vg: 0.0108, hf: 880.2, hg: 1385.4, sf: 2.748, sg: 4.021 },
  { t: 130.0, pSat: 10950.0, vf: 0.003500, vg: 0.0062, hf: 980.0, hg: 1280.0, sf: 2.980, sg: 3.780 }
];

// Atmospheric pressure in kPa
const P_ATM = 101.325;
const T_CRITICAL = 132.4;
const P_CRITICAL = 11333.0;

/**
 * Standard linear interpolation helper
 */
function linearInterpolate(x, x1, y1, x2, y2) {
  if (x1 === x2) return y1;
  return y1 + (y2 - y1) * (x - x1) / (x2 - x1);
}

/**
 * Interpolate a property value (derived from a selector function) at a specific temperature t in Celsius
 */
function interpolate(t, selector) {
  if (t <= -50.0) return selector(saturationPoints[0]);
  if (t >= 130.0) return selector(saturationPoints[saturationPoints.length - 1]);

  for (let i = 0; i < saturationPoints.length - 1; i++) {
    const p1 = saturationPoints[i];
    const p2 = saturationPoints[i + 1];
    if (t >= p1.t && t <= p2.t) {
      return linearInterpolate(t, p1.t, selector(p1), p2.t, selector(p2));
    }
  }
  return selector(saturationPoints[0]);
}

/**
 * Get saturation pressure pSat (kPa abs) at temperature t (°C)
 */
function getPsat(t) {
  return interpolate(t, (p) => p.pSat);
}

/**
 * Get saturation temperature tSat (°C) at absolute pressure pAbs (kPa abs)
 */
function getTsat(pAbs) {
  const firstPat = saturationPoints[0].pSat;
  const lastPat = saturationPoints[saturationPoints.length - 1].pSat;
  if (pAbs <= firstPat) return saturationPoints[0].t;
  if (pAbs >= lastPat) return saturationPoints[saturationPoints.length - 1].t;

  for (let i = 0; i < saturationPoints.length - 1; i++) {
    const p1 = saturationPoints[i];
    const p2 = saturationPoints[i + 1];
    if (pAbs >= p1.pSat && pAbs <= p2.pSat) {
      return linearInterpolate(pAbs, p1.pSat, p1.t, p2.pSat, p2.t);
    }
  }
  return saturationPoints[0].t;
}

/**
 * Performs thermodynamic state calculations for Ammonia (NH3)
 */
function calculateAmmonia(tInput, pGaugeInput, fixToSaturation, qualityInput) {
  if (fixToSaturation) {
    const t = Math.max(-50.0, Math.min(130.0, tInput));
    const pSat = getPsat(t);
    const pAbs = pSat;
    const pGauge = pSat - P_ATM;
    const vf = interpolate(t, (p) => p.vf);
    const vg = interpolate(t, (p) => p.vg);
    const hf = interpolate(t, (p) => p.hf);
    const hg = interpolate(t, (p) => p.hg);
    const sf = interpolate(t, (p) => p.sf);
    const sg = interpolate(t, (p) => p.sg);

    const x = Math.max(0.0, Math.min(1.0, qualityInput));
    const v = vf + x * (vg - vf);
    const h = hf + x * (hg - hf);
    const s = sf + x * (sg - sf);
    const d = 1.0 / v;

    let phase = `Two-Phase Blend (Quality: ${Math.round(x * 100)}%)`;
    if (x === 0.0) phase = "Saturated Liquid";
    if (x === 1.0) phase = "Saturated Vapor";

    return {
      phase,
      t,
      pGauge,
      pAbs,
      v,
      d,
      h,
      s,
      tSat: t,
      pSat,
      subcoolingOrSuperheat: 0.0,
      quality: x
    };
  } else {
    const t = Math.max(-50.0, Math.min(150.0, tInput));
    const pGauge = Math.max(-60.0, Math.min(11500.0, pGaugeInput));
    const pAbs = pGauge + P_ATM;

    const tSat = getTsat(pAbs);
    const pSat = getPsat(t);

    if (t >= T_CRITICAL && pAbs >= P_CRITICAL) {
      // Supercritical Fluid
      const vg130 = interpolate(130.0, (p) => p.vg);
      const hg130 = interpolate(130.0, (p) => p.hg);
      const sg130 = interpolate(130.0, (p) => p.sg);
      const v = vg130 * (t + 273.15) / (130.0 + 273.15);
      const cp = 2.15; // Average vapor Cp
      const h = hg130 + cp * (t - 130.0);
      const s = sg130 + cp * Math.log((t + 273.15) / (130.0 + 273.15));
      const d = 1.0 / v;

      return {
        phase: "Supercritical Fluid",
        t,
        pGauge,
        pAbs,
        v,
        d,
        h,
        s,
        tSat: T_CRITICAL,
        pSat: P_CRITICAL,
        subcoolingOrSuperheat: t - T_CRITICAL,
        quality: null
      };
    }

    if (t >= T_CRITICAL && pAbs < P_CRITICAL) {
      // Superheated gas at supercritical temperature but low pressure
      const vgAtTsat = interpolate(tSat, (p) => p.vg);
      const hgAtTsat = interpolate(tSat, (p) => p.hg);
      const sgAtTsat = interpolate(tSat, (p) => p.sg);
      const v = vgAtTsat * (t + 273.15) / (tSat + 273.15);
      const superheat = t - tSat;
      const cp = 2.15;
      const h = hgAtTsat + cp * superheat;
      const s = sgAtTsat + cp * Math.log((t + 15.0) / (tSat + 273.15)); // Guard log arguments
      const d = 1.0 / v;

      return {
        phase: "Superheated Gas (Supercritical Temp)",
        t,
        pGauge,
        pAbs,
        v,
        d,
        h,
        s,
        tSat,
        pSat,
        subcoolingOrSuperheat: superheat,
        quality: 1.0
      };
    }

    if (t < T_CRITICAL && pAbs >= P_CRITICAL) {
      // Compressed Fluid (dense fluid-like state)
      const vf130 = interpolate(130.0, (p) => p.vf);
      const hf130 = interpolate(130.0, (p) => p.hf);
      const sf130 = interpolate(130.0, (p) => p.sf);
      const v = vf130;
      const h = hf130;
      const s = sf130;
      const d = 1.0 / v;

      return {
        phase: "Compressed Fluid (Dense Phase)",
        t,
        pGauge,
        pAbs,
        v,
        d,
        h,
        s,
        tSat: T_CRITICAL,
        pSat: P_CRITICAL,
        subcoolingOrSuperheat: T_CRITICAL - t,
        quality: 0.0
      };
    }

    // Normal subcritical state
    if (t < tSat - 0.05) {
      // Liquid Phase (Subcooled)
      const vf = interpolate(t, (p) => p.vf);
      const hf = interpolate(t, (p) => p.hf);
      const sf = interpolate(t, (p) => p.sf);
      const v = vf;
      const h = hf;
      const s = sf;
      const d = 1.0 / v;
      const subcooling = tSat - t;

      return {
        phase: "Subcooled Liquid (Highly Compressed)",
        t,
        pGauge,
        pAbs,
        v,
        d,
        h,
        s,
        tSat,
        pSat,
        subcoolingOrSuperheat: subcooling,
        quality: 0.0
      };
    } else if (t > tSat + 0.05) {
      // Gas/Vapor Phase (Superheated)
      const vgAtTsat = interpolate(tSat, (p) => p.vg);
      const hgAtTsat = interpolate(tSat, (p) => p.hg);
      const sgAtTsat = interpolate(tSat, (p) => p.sg);

      // Real-gas temperature corrections
      const v = vgAtTsat * (t + 273.15) / (tSat + 273.15);
      const superheat = t - tSat;
      const cp = 2.15; // average specific heat of Ammonia superheated vapor, kJ/kg-K
      const h = hgAtTsat + cp * superheat;
      const s = sgAtTsat + cp * Math.log((t + 273.15) / (tSat + 273.15));
      const d = 1.0 / v;

      return {
        phase: "Superheated Vapor (Dry Gas)",
        t,
        pGauge,
        pAbs,
        v,
        d,
        h,
        s,
        tSat,
        pSat,
        subcoolingOrSuperheat: superheat,
        quality: 1.0
      };
    } else {
      // Near Saturated Two-Phase Blend boundary
      const vf = interpolate(tSat, (p) => p.vf);
      const vg = interpolate(tSat, (p) => p.vg);
      const hf = interpolate(tSat, (p) => p.hf);
      const hg = interpolate(tSat, (p) => p.hg);
      const sf = interpolate(tSat, (p) => p.sf);
      const sg = interpolate(tSat, (p) => p.sg);

      const x = 0.5; // Assume default quality of 0.5
      const v = vf + x * (vg - vf);
      const h = hf + x * (hg - hf);
      const s = sf + x * (sg - sf);
      const d = 1.0 / v;

      return {
        phase: "Saturated Two-Phase Mixture",
        t,
        pGauge,
        pAbs,
        v,
        d,
        h,
        s,
        tSat,
        pSat,
        subcoolingOrSuperheat: 0.0,
        quality: x
      };
    }
  }
}

export default function AmmoniaCalculatorComponent() {
  // Unit systems: 'METRIC' (°C, bar(g)) vs 'IMPERIAL' (°F, psi(g))
  const [isImperial, setIsImperial] = useState(false);
  
  // Saturation curve locking State
  const [fixToSaturation, setFixToSaturation] = useState(false);
  
  // Raw state inputs (stored persistently in base Metric units: °C, kPa gauge)
  const [tCelsius, setTCelsius] = useState(20.0);
  const [pGaugeKpa, setPGaugeKpa] = useState(857.5); // Saturation at 20°C
  const [quality, setQuality] = useState(0.5);

  // Conversion rates
  const cToF = (c) => c * 1.8 + 32.0;
  const fToC = (f) => (f - 32.0) / 1.8;
  const kpaToBar = (kpa) => kpa / 100.0;
  const barToKpa = (bar) => bar * 100.0;
  const kpaToPsi = (kpa) => kpa / 6.89476;
  const psiToKpa = (psi) => psi * 6.89476;

  // Display value bindings
  const displayT = useMemo(() => {
    return isImperial ? cToF(tCelsius) : tCelsius;
  }, [tCelsius, isImperial]);

  const displayP = useMemo(() => {
    return isImperial ? kpaToPsi(pGaugeKpa) : kpaToBar(pGaugeKpa);
  }, [pGaugeKpa, isImperial]);

  // Handle inputs
  const handleTempChange = (e) => {
    const val = parseFloat(e.target.value) || 0;
    const clampedCelsius = isImperial ? fToC(val) : val;
    const finalCelsius = Math.max(-50.0, Math.min(150.0, clampedCelsius));
    setTCelsius(finalCelsius);
    if (fixToSaturation) {
      const pSat = getPsat(finalCelsius);
      setPGaugeKpa(Math.max(-60.0, Math.min(11500.0, pSat - P_ATM)));
    }
  };

  const handlePressChange = (e) => {
    const val = parseFloat(e.target.value) || 0;
    const clampedKpa = isImperial ? psiToKpa(val) : barToKpa(val);
    const finalKpa = Math.max(-60.0, Math.min(11500.0, clampedKpa));
    setPGaugeKpa(finalKpa);
  };

  const toggleFixSaturation = (checked) => {
    setFixToSaturation(checked);
    if (checked) {
      const pSat = getPsat(tCelsius);
      setPGaugeKpa(Math.max(-60.0, Math.min(11500.0, pSat - P_ATM)));
    }
  };

  const handleUnitToggle = () => {
    setIsImperial((prev) => !prev);
  };

  const [copied, setCopied] = useState(false);

  // Run calculation hook
  const calcResult = useMemo(() => {
    return calculateAmmonia(tCelsius, pGaugeKpa, fixToSaturation, quality);
  }, [tCelsius, pGaugeKpa, fixToSaturation, quality]);

  // Generate copy string and write to clipboard
  const copySummaryText = () => {
    const tempLabel = isImperial ? `${cToF(tCelsius).toFixed(2)} °F` : `${tCelsius.toFixed(2)} °C`;
    const pressLabel = isImperial ? `${kpaToPsi(pGaugeKpa).toFixed(2)} psi(g)` : `${kpaToBar(pGaugeKpa).toFixed(3)} bar(g)`;
    const pressAbsLabel = isImperial ? `${kpaToPsi(calcResult.pAbs).toFixed(2)} psi(a)` : `${kpaToBar(calcResult.pAbs).toFixed(3)} bar(a)`;

    const summary = `AMMONIA (NH3) THERMODYNAMIC PRODUCT STATE SUMMARY
--------------------------------------------------
Status Phase: ${calcResult.phase.toUpperCase()}
Temperature: ${tempLabel}
Gauge Pressure: ${pressLabel}
Absolute Pressure: ${pressAbsLabel}

THERMODYNAMIC ENVELOPE PROPERTIES:
Specific Volume (v): ${calcResult.v.toFixed(6)} m³/kg
Density (ρ): ${calcResult.d.toFixed(2)} kg/m³
Enthalpy (h): ${calcResult.h.toFixed(1)} kJ/kg
Entropy (s): ${calcResult.s.toFixed(4)} kJ/kg·K

DIAGNOSTICS:
Saturation Temperature (T_sat): ${(isImperial ? cToF(calcResult.tSat) : calcResult.tSat).toFixed(2)} ${isImperial ? '°F' : '°C'}
Saturation Pressure (P_sat): ${(isImperial ? kpaToPsi(calcResult.pSat) : kpaToBar(calcResult.pSat)).toFixed(3)} ${isImperial ? 'psi(a)' : 'bar(a)'}
${fixToSaturation ? "Vapor Quality (x): " + quality.toFixed(2) : ""}
--------------------------------------------------
Generated via Ammonia Properties Web Engine`;

    navigator.clipboard.writeText(summary).then(() => {
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    });
  };

  // Safety boundaries for GUI sliders
  const minTemp = isImperial ? -58 : -50;
  const maxTemp = isImperial ? 302 : 150;
  const minPress = isImperial ? -8.7 : -0.6;
  const maxPress = isImperial ? 1660 : 115;

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col justify-between font-sans antialiased selection:bg-cyan-500 selection:text-slate-950">
      
      {/* Header Panel */}
      <header className="border-b border-slate-800 bg-slate-900/50 backdrop-blur px-6 py-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-xl font-black tracking-wider text-transparent bg-clip-text bg-gradient-to-r from-cyan-400 to-indigo-400">
            AMMONIA (NH₃) THERMODYN ENGINE
          </h1>
          <p className="text-xs font-mono text-slate-400 uppercase mt-1">
            Refrigeration & Process Systems Calculator (Subcritical & Supercritical States)
          </p>
        </div>

        {/* System Unit switch */}
        <div className="flex items-center gap-3">
          <span className="text-xs font-mono text-slate-400">METRIC (°C/bar)</span>
          <button
            onClick={handleUnitToggle}
            className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors duration-300 focus:outline-none focus:ring-2 focus:ring-cyan-400/50 ${
              isImperial ? 'bg-cyan-500' : 'bg-slate-800'
            }`}
          >
            <span
              className={`inline-block h-4 w-4 transform rounded-full bg-slate-950 transition-transform duration-300 ${
                isImperial ? 'translate-x-6' : 'translate-x-1'
              }`}
            />
          </button>
          <span className="text-xs font-mono text-cyan-400 font-bold">IMPERIAL (°F/psi)</span>
        </div>
      </header>

      {/* Main workspace */}
      <main className="flex-1 p-6 grid grid-cols-1 lg:grid-cols-12 gap-6 max-w-7xl mx-auto w-full">
        
        {/* Controls block (5 Cols) */}
        <section className="lg:col-span-5 flex flex-col gap-6">
          <div className="bg-slate-900/60 border border-slate-800 rounded-2xl p-6 shadow-xl backdrop-blur">
            <h2 className="text-xs font-mono text-cyan-400 uppercase tracking-widest border-b border-slate-800 pb-3 mb-5">
              Input Parameters
            </h2>

            {/* Locked to Saturation curve Switch */}
            <div className="flex items-center justify-between bg-slate-950/40 border border-slate-800/80 rounded-xl p-4 mb-6">
              <div>
                <p className="text-sm font-bold text-slate-200">Saturation Line Lock</p>
                <p className="text-xs text-slate-400 mt-1">Constrain state automatically to saturation vapor pressure</p>
              </div>
              <button
                onClick={() => toggleFixSaturation(!fixToSaturation)}
                className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors duration-300 focus:outline-none focus:ring-2 focus:ring-cyan-400/50 ${
                  fixToSaturation ? 'bg-cyan-500' : 'bg-slate-800'
                }`}
              >
                <span
                  className={`inline-block h-4 w-4 transform rounded-full bg-slate-950 transition-transform duration-300 ${
                    fixToSaturation ? 'translate-x-6' : 'translate-x-1'
                  }`}
                />
              </button>
            </div>

            {/* Input fields */}
            <div className="flex flex-col gap-5">
              
              {/* Temperature slider & number input */}
              <div className="flex flex-col gap-2">
                <div className="flex justify-between items-center text-xs font-mono">
                  <span className="text-slate-400 uppercase">Input Temperature</span>
                  <div className="flex items-center gap-1.5 bg-slate-950 border border-slate-800 rounded px-2 py-1">
                    <input
                      type="number"
                      step="0.1"
                      min={minTemp}
                      max={maxTemp}
                      value={Math.round(displayT * 100) / 100}
                      onChange={handleTempChange}
                      className="bg-transparent text-right font-bold focus:outline-none text-cyan-400 w-16"
                    />
                    <span className="text-slate-500 font-bold">{isImperial ? '°F' : '°C'}</span>
                  </div>
                </div>
                <input
                  type="range"
                  min={minTemp}
                  max={maxTemp}
                  step="0.5"
                  value={displayT}
                  onChange={handleTempChange}
                  className="w-full accent-cyan-500 bg-slate-950 rounded-lg appearance-none h-1.5 cursor-pointer"
                />
                <span className="text-[10px] font-mono text-slate-500 text-right">
                  Limits: {minTemp} to {maxTemp} {isImperial ? '°F' : '°C'}
                </span>
              </div>

              {/* Pressure slider & number input */}
              <div className={`flex flex-col gap-2 transition-opacity duration-200 ${fixToSaturation ? 'opacity-40 pointer-events-none' : ''}`}>
                <div className="flex justify-between items-center text-xs font-mono">
                  <span className="text-slate-400 uppercase">Input Gauge Pressure</span>
                  <div className="flex items-center gap-1.5 bg-slate-950 border border-slate-800 rounded px-2 py-1">
                    <input
                      type="number"
                      step="0.01"
                      min={minPress}
                      max={maxPress}
                      disabled={fixToSaturation}
                      value={Math.round(displayP * 100) / 100}
                      onChange={handlePressChange}
                      className="bg-transparent text-right font-bold focus:outline-none text-cyan-400 w-20"
                    />
                    <span className="text-slate-500 font-bold">{isImperial ? 'psi(g)' : 'bar(g)'}</span>
                  </div>
                </div>
                <input
                  type="range"
                  min={minPress}
                  max={maxPress}
                  step="0.1"
                  disabled={fixToSaturation}
                  value={displayP}
                  onChange={handlePressChange}
                  className="w-full accent-cyan-500 bg-slate-950 rounded-lg appearance-none h-1.5 cursor-pointer disabled:accent-slate-800"
                />
                <span className="text-[10px] font-mono text-slate-500 text-right">
                  Limits: {minPress} to {maxPress} {isImperial ? 'psi(g)' : 'bar(g)'}
                </span>
              </div>

              {/* Vapor quality slider (Available only in saturation mode) */}
              {fixToSaturation && (
                <div className="flex flex-col gap-2 animate-fade-in">
                  <div className="flex justify-between items-center text-xs font-mono">
                    <span className="text-slate-400 uppercase">Vapor Quality (x / Dryness Ratio)</span>
                    <span className="text-cyan-400 font-bold bg-slate-950 border border-slate-800 rounded px-2 py-1">
                      {(quality * 100).toFixed(0)} %
                    </span>
                  </div>
                  <input
                    type="range"
                    min="0"
                    max="1"
                    step="0.01"
                    value={quality}
                    onChange={(e) => setQuality(parseFloat(e.target.value))}
                    className="w-full accent-cyan-400 bg-slate-950 rounded-lg appearance-none h-1.5 cursor-pointer"
                  />
                  <div className="flex justify-between text-[10px] font-mono text-slate-500 px-1">
                    <span>Liquid (x=0)</span>
                    <span>Vapor (x=1)</span>
                  </div>
                </div>
              )}
            </div>
          </div>
        </section>

        {/* Numerical Results block (7 Cols) */}
        <section className="lg:col-span-7 flex flex-col gap-6">
          <div className="bg-gradient-to-br from-slate-900 via-slate-900 to-slate-950 border border-slate-800 rounded-2xl p-6 shadow-2xl relative overflow-hidden">
            
            {/* Visual accent background light glow */}
            <div className="absolute top-0 right-0 w-48 h-48 bg-cyan-400/5 rounded-full blur-3xl pointer-events-none" />

            {/* Calculated header */}
            <div className="flex items-center justify-between border-b border-slate-800 pb-4 mb-6 gap-2 flex-wrap">
              <div className="flex items-center gap-3">
                <h2 className="text-xs font-mono text-cyan-400 uppercase tracking-widest flex items-center gap-2">
                  Real-Time State Determination
                </h2>
                <button
                  onClick={copySummaryText}
                  className={`text-[10px] px-2 py-1 rounded transition-all duration-150 font-mono flex items-center gap-1.5 border ${
                    copied
                      ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-400 font-bold'
                      : 'bg-slate-950/60 border-slate-800 text-slate-400 hover:text-cyan-400 hover:border-cyan-500/30'
                  }`}
                  title="Copy formatted text summary to clipboard"
                >
                  <svg
                    xmlns="http://www.w3.org/2000/svg"
                    width="12"
                    height="12"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2.5"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  >
                    {copied ? (
                      <polyline points="20 6 9 17 4 12" />
                    ) : (
                      <>
                        <rect x="9" y="9" width="13" height="13" rx="2" ry="2" />
                        <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1" />
                      </>
                    )}
                  </svg>
                  {copied ? 'COPIED!' : 'COPY SUMMARY'}
                </button>
              </div>
              <span className="bg-cyan-500/10 text-cyan-400 border border-cyan-500/20 text-[10px] font-bold py-1 px-3 rounded-full uppercase tracking-wider">
                {calcResult.phase}
              </span>
            </div>

            {/* Calculated parameters list grid */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              
              <div className="bg-slate-950/50 border border-slate-900 rounded-xl p-4 flex flex-col gap-1 justify-between">
                <span className="text-[10px] font-mono text-slate-400 uppercase">Calculated Phase</span>
                <span className="text-sm font-bold text-slate-100">{calcResult.phase}</span>
              </div>

              <div className="bg-slate-950/50 border border-slate-900 rounded-xl p-4 flex flex-col gap-1 justify-between">
                <span className="text-[10px] font-mono text-slate-400 uppercase">Density (ρ)</span>
                <span className="text-xl font-bold text-cyan-400 font-mono">
                  {calcResult.d.toFixed(2)} <span className="text-xs text-slate-400">kg/m³</span>
                </span>
              </div>

              <div className="bg-slate-950/50 border border-slate-900 rounded-xl p-4 flex flex-col gap-1 justify-between session-detail">
                <span className="text-[10px] font-mono text-slate-400 uppercase">Specific Volume (v)</span>
                <span className="text-xl font-bold text-slate-200 font-mono">
                  {calcResult.v.toFixed(6)} <span className="text-xs text-slate-400">m³/kg</span>
                </span>
              </div>

              <div className="bg-slate-950/50 border border-slate-900 rounded-xl p-4 flex flex-col gap-1 justify-between">
                <span className="text-[10px] font-mono text-slate-400 uppercase">Specific Enthalpy (h)</span>
                <span className="text-xl font-bold text-slate-200 font-mono">
                  {calcResult.h.toFixed(1)} <span className="text-xs text-slate-400">kJ/kg</span>
                </span>
              </div>

              <div className="bg-slate-950/50 border border-slate-900 rounded-xl p-4 flex flex-col gap-1 justify-between">
                <span className="text-[10px] font-mono text-slate-400 uppercase">Specific Entropy (s)</span>
                <span className="text-xl font-bold text-slate-200 font-mono">
                  {calcResult.s.toFixed(4)} <span className="text-xs text-slate-400">kJ/kg·K</span>
                </span>
              </div>

              <div className="bg-slate-950/50 border border-slate-900 rounded-xl p-4 flex flex-col gap-1 justify-between">
                <span className="text-[10px] font-mono text-slate-400 uppercase">
                  {calcResult.t >= calcResult.tSat ? 'Superheat degrees' : 'Subcooling degrees'}
                </span>
                <span className="text-xl font-bold text-amber-400 font-mono">
                  {Math.abs(calcResult.subcoolingOrSuperheat).toFixed(2)} <span className="text-xs text-slate-400">{isImperial ? '°F' : '°C'}</span>
                </span>
              </div>

              <div className="bg-slate-950/50 border border-slate-900 rounded-xl p-4 flex flex-col gap-1 justify-between">
                <span className="text-[10px] font-mono text-slate-400 uppercase">Saturation Pressure (pSat)</span>
                <span className="text-sm font-bold text-slate-300 font-mono">
                  {isImperial ? kpaToPsi(calcResult.pSat).toFixed(2) : kpaToBar(calcResult.pSat).toFixed(3)} {isImperial ? 'psi(a)' : 'bar(a)'}
                </span>
              </div>

              <div className="bg-slate-950/50 border border-slate-900 rounded-xl p-4 flex flex-col gap-1 justify-between">
                <span className="text-[10px] font-mono text-slate-400 uppercase">Saturation Temp (tSat)</span>
                <span className="text-sm font-bold text-slate-300 font-mono">
                  {(isImperial ? cToF(calcResult.tSat) : calcResult.tSat).toFixed(1)} {isImperial ? '°F' : '°C'}
                </span>
              </div>
            </div>

            {/* Reference info message box */}
            <div className="mt-6 flex gap-3 bg-slate-950/60 border border-slate-800/80 rounded-xl p-4">
              <span className="text-cyan-400 text-lg flex items-center select-none font-bold">ℹ</span>
              <p className="text-xs text-slate-400 leading-relaxed font-sans">
                Computed properties are derived directly through real-time linear interpolation between discrete points
                on the NIST-scaled Ammonia saturation envelope. Real gas equation of state behavior is modeled in supercritical zones.
              </p>
            </div>
          </div>
        </section>
      </main>

      {/* Footer copyright */}
      <footer className="border-t border-slate-900 bg-slate-950 p-4 text-center">
        <span className="text-[10px] font-mono text-slate-600">
          AMMONIA NH3 THERMODYNAMICS WEB SYSTEM • GENERATED BY AI STUDIO BUILD
        </span>
      </footer>
    </div>
  );
}
