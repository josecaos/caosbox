# Timbre bench: CPL v1.3.9

## Objetivo

Comparar el nivel del mismo instrumento en dos capas:

- **CPL**: CaosPercLib v1.3.9 directo, con los defaults de la clase.
- **CB**: los defaults de CaosBox, normalizados a -3 dBFS de pico.

La idea es separar el desbalance que nace en la libreria del que agrega
CaosBox al pasar amps y envelopes. Esta pasada es cruda: sin master y sin FX.

## Metodo

- Render offline con `scsynth -N`.
- `RandSeed` fijo 2025 en cada SynthDef.
- Nota 48 para los melodicos; percusion sin nota.
- Mismo gate y ventana de render para CPL y CB de cada instrumento.
- Medicion de pico, true peak, RMS y crest desde PCM de 16 bits.
- True peak con sobremuestreo 4x; LUFS-I y LUFS-S con K-weighting BS.1770.
- LUFS-S usa ventana de 3 s; los casos de 2.6 s quedan sin dato.
- El CSV incluye mediana por grupo, trim de pico a -6 dB y outliers.
- Audio y scores en `timbre_test/`, ignorado por Git.
- CSV versionado en `dev-docs/30-timbre-measurements.csv`.

Archivos del proceso:

- `DevTest/timbre-bench.scd`: define los 28 casos y genera los scores NRT.
- `DevTest/timbre-render.sh`: renderiza y llama al analisis.
- `DevTest/timbre-analyze.py`: mide pico, true peak, RMS, crest y loudness.
- `dev-docs/30-timbre-measurements.csv`: resultados.

Para reproducirlo:

```bash
./DevTest/timbre-render.sh
```

## Resultados

| Caso | Capa | amp1 | amp2 | ratio | peak dBFS | true peak dBTP | RMS dBFS | crest dB | LUFS-S | LUFS-I |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| kick | CPL | 1.00 | 0.33 | 3.03 | -3.03 | -3.02 | -24.26 | 21.23 | — | -16.26 |
| kick | CB | 1.11 | 0.22 | 5.00 | -3.01 | -3.01 | -26.71 | 23.70 | — | -16.72 |
| kick2 | CPL | 1.00 | 0.75 | 1.33 | -2.97 | -2.75 | -24.76 | 21.79 | — | -16.62 |
| kick2 | CB | 0.12 | 0.89 | 0.13 | -3.00 | -3.00 | -27.54 | 24.55 | — | -20.55 |
| snare | CPL | 1.00 | 0.88 | 1.14 | -2.97 | -2.93 | -32.66 | 29.68 | — | -22.94 |
| snare | CB | 0.76 | 0.51 | 1.50 | -3.13 | -3.13 | -32.06 | 28.93 | — | -22.79 |
| snare2 | CPL | 1.00 | 0.65 | 1.54 | -2.98 | -2.17 | -33.75 | 30.77 | — | -22.11 |
| snare2 | CB | 1.80 | 0.90 | 2.00 | -3.03 | -2.70 | -33.21 | 30.18 | — | -21.43 |
| hihats | CPL | 1.00 | 0.95 | 1.05 | -3.01 | -2.21 | -33.36 | 30.34 | — | -18.91 |
| hihats | CB | 0.06 | 0.00 | 35.00 | -2.98 | -2.98 | -30.12 | 27.14 | — | -18.04 |
| hihats2 | CPL | 1.00 | 1.00 | 1.00 | -3.00 | -2.25 | -31.42 | 28.42 | — | -19.53 |
| hihats2 | CB | 1.02 | 0.61 | 1.67 | -3.24 | -3.24 | -35.38 | 32.13 | — | -22.73 |
| bass | CPL | 1.00 | 1.00 | 1.00 | -3.00 | -3.00 | -23.10 | 20.10 | -21.42 | -14.88 |
| bass | CB | 0.84 | 0.84 | 1.00 | -3.00 | -3.00 | -28.41 | 25.40 | -26.65 | -19.40 |
| bass2 | CPL | 1.00 | 1.00 | 1.00 | -3.03 | -3.03 | -22.60 | 19.57 | -21.25 | -14.19 |
| bass2 | CB | 5.11 | 5.11 | 1.00 | -3.00 | -3.00 | -22.20 | 19.20 | -29.04 | -22.79 |
| pad sin | CPL | 1.00 | — | — | -3.05 | -3.05 | -11.41 | 8.35 | -5.79 | -6.82 |
| pad sin | CB | 1.01 | — | — | -3.00 | -3.00 | -20.49 | 17.49 | -14.61 | -8.93 |
| pad tri | CPL | 1.00 | — | — | -3.21 | -3.21 | -13.03 | 9.82 | -7.41 | -8.43 |
| pad tri | CB | 1.01 | — | — | -3.14 | -3.13 | -22.11 | 18.97 | -16.23 | -10.54 |
| pad pulse | CPL | 1.00 | — | — | -2.94 | -2.90 | -14.12 | 11.18 | -8.14 | -9.16 |
| pad pulse | CB | 1.01 | — | — | -1.98 | -1.97 | -24.37 | 22.39 | -17.90 | -12.22 |
| pad2 | CPL | 1.00 | 1.00 | 1.00 | -2.70 | -2.62 | -23.12 | 20.43 | -15.56 | -12.43 |
| pad2 | CB | 1.01 | 1.01 | 1.00 | -3.01 | -3.01 | -20.29 | 17.28 | -16.80 | -11.13 |
| chords | CPL | 1.00 | — | — | -3.00 | -2.79 | -28.36 | 25.36 | -27.36 | -22.07 |
| chords | CB | 1.00 | — | — | -3.00 | -2.79 | -28.36 | 25.36 | -27.36 | -22.07 |
| chords2 | CPL | 1.00 | — | — | -4.91 | -4.91 | -24.51 | 19.60 | -22.66 | -17.35 |
| chords2 | CB | 1.27 | — | — | -3.00 | -3.00 | -22.50 | 19.50 | -20.66 | -15.35 |

## Lectura

- **CPL** queda cerca de -3 dBFS; `chords2` con `Mmaj7` queda en -4.91 y
  `pad2` en -2.70 por sus defaults y acorde.
- **CB** quedo normalizado a -3 dBFS de pico conservando los ratios
  `amp1/amp2`. Kick, kick2, hihats, snare2, bass, bass2, pad sin, pad2,
  chords y chords2 quedan dentro de ±0.05 dB.
- **Snare CB** se queda en -3.13 y **hihats2 CB** en -3.24: el compresor y
  el limitador internos ya no suben mas al aumentar los amps.
- **Pad pulse CB** queda en -1.98 con el mismo `amp` del pad; el default de
  `CaosGear.pad` es `sin`, que queda en -3.00. La cresta de la onda cambia.
- **CaosGear.hihats** y **CaosGear.hihats2** tambien quedan limitados por su
  compresor alrededor de -3.9, aun con los amps al maximo util.
- **Hihats CB** conserva el ratio legacy de 35; se normalizo el nivel, no el
  balance interno.
- **Kick2 CB** conserva su ratio de `0.13` contra `1.33` de CPL:
  mas cuerpo que ataque.
- **Pad CPL** tiene ataque de 3 s y CB de 0.25 s; comparar solo RMS no es
  equivalente.
- **Loudness**: con picos iguales, LUFS-I sigue mostrando diferencias de
  timbre y envelope. Por ejemplo, bass CB queda en -19.40 contra -14.88 de
  CPL, bass2 CB en -22.79 contra -14.19 y pad sin CB en -8.93 contra -6.82.
- **True peak** se acerca al pico de muestra en la mayoria de los casos;
  hihats y snare2 muestran overshoot de intersample de entre 0.6 y 0.8 dB.
- **Hihats2 CPL** queda en -3.00 con el `RandSeed` fijo; la lectura anterior
  variaba por el ruido sin semilla.

## Regla aplicada

Se aplico el mismo gain a `amp1` y `amp2` para conservar la relacion que
define el timbre:

```text
gain    = 10 ^ (trim_dB / 20)
amp1'   = amp1 * gain
amp2'   = amp2 * gain
```

Los casos que no alcanzaron -3 dBFS quedaron limitados por compresion o
limitacion interna, no por falta de rango de amp.

## Pendiente

- Decidir si se aceptan los topes de compresor o se compensan con un trim
  posterior en CaosBox.
- Medir notas 36/48/72 en melodicos.
- Repetir con master y FX.
- Volver a correr el bench si cambia algun default o timbre.
