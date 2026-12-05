# Timbre bench: primera pasada completa

## Objetivo

Comparar el nivel del mismo instrumento en dos capas:

- **CPL**: CaosPercLib directo, con los defaults de la clase.
- **CB**: los defaults de arranque de CaosBox.

La idea es separar el desbalance que nace en la libreria del que agrega
CaosBox al pasar amps y envelopes. Esta pasada es cruda: sin master y sin FX.

## Metodo

- Render offline con `scsynth -N`.
- Nota 60 para los melodicos; percusion con su nota fija.
- Mismo gate y ventana de render por caso.
- Medicion de pico, RMS y crest desde PCM de 16 bits.
- Audio y scores en `timbre_test/`, ignorado por Git.
- CSV versionado en `dev-docs/30-timbre-measurements.csv`.

Archivos del proceso:

- `DevTest/timbre-bench.scd`: define los 28 casos y genera los scores NRT.
- `DevTest/timbre-render.sh`: renderiza y llama al analisis.
- `DevTest/timbre-analyze.py`: mide pico, RMS y crest.
- `dev-docs/30-timbre-measurements.csv`: resultados.

Para reproducirlo:

```bash
./DevTest/timbre-render.sh
```

## Resultados

| Caso | Capa | amp1 | amp2 | ratio | peak dBFS | RMS dBFS | crest dB |
|---|---|---:|---:|---:|---:|---:|---:|
| kick | CPL | 0.75 | 0.25 | 3.00 | -2.69 | -23.92 | 21.23 |
| kick | CB | 1.00 | 0.20 | 5.00 | -1.29 | -24.99 | 23.70 |
| kick2 | CPL | 1.00 | 0.75 | 1.33 | -0.29 | -22.11 | 21.82 |
| kick2 | CB | 0.10 | 0.75 | 0.13 | -2.26 | -26.36 | 24.09 |
| snare | CPL | 1.00 | 1.00 | 1.00 | -4.99 | -31.93 | 26.94 |
| snare | CB | 0.75 | 0.50 | 1.50 | -9.09 | -36.36 | 27.27 |
| snare2 | CPL | 0.50 | 0.40 | 1.25 | -4.67 | -37.39 | 32.72 |
| snare2 | CB | 0.10 | 0.05 | 2.00 | -15.80 | -44.27 | 28.46 |
| hihats | CPL | 0.95 | 0.90 | 1.06 | -13.02 | -45.99 | 32.96 |
| hihats | CB | 0.35 | 0.01 | 35.00 | -33.42 | -63.72 | 30.30 |
| hihats2 | CPL | 1.00 | 1.00 | 1.00 | -14.86 | -41.51 | 26.65 |
| hihats2 | CB | 0.50 | 0.30 | 1.67 | -17.83 | -47.59 | 29.76 |
| bass | CPL | 1.00 | 1.00 | 1.00 | -0.87 | -22.19 | 21.32 |
| bass | CB | 0.50 | 0.50 | 1.00 | -6.64 | -32.57 | 25.93 |
| bass2 | CPL | 1.00 | 1.00 | 1.00 | -14.26 | -29.38 | 15.12 |
| bass2 | CB | 0.50 | 0.50 | 1.00 | -23.58 | -43.24 | 19.66 |
| pad sin | CPL | 0.50 | — | — | -7.47 | -15.83 | 8.36 |
| pad sin | CB | 0.75 | — | — | -4.96 | -22.45 | 17.49 |
| pad tri | CPL | 0.50 | — | — | -7.67 | -17.46 | 9.79 |
| pad tri | CB | 0.75 | — | — | -5.01 | -24.11 | 19.10 |
| pad pulse | CPL | 0.50 | — | — | -9.12 | -18.10 | 8.98 |
| pad pulse | CB | 0.75 | — | — | -5.02 | -26.25 | 21.23 |
| pad2 | CPL | 0.50 | 0.50 | 1.00 | -20.06 | -34.52 | 14.46 |
| pad2 | CB | 0.50 | 0.50 | 1.00 | -20.80 | -37.56 | 16.76 |
| chords | CPL | 0.50 | — | — | 0.00 | -23.09 | 23.09 |
| chords | CB | 0.50 | — | — | 0.00 | -23.09 | 23.09 |
| chords2 | CPL | 0.40 | — | — | -4.28 | -23.57 | 19.29 |
| chords2 | CB | 0.50 | — | — | -2.67 | -21.89 | 19.22 |

## Lectura inicial

- **Hihats CB** es el outlier mas grande: -33.4 dBFS de pico y -63.7 dBFS
  de RMS, contra -13.0/-46.0 en CPL. El ratio `amp1/amp2` de 35 es
  sospechoso; probablemente no es intencional.
- **Snare2 CB** queda 11 dB abajo en pico y 7 dB abajo en RMS.
- **Bass y bass2 CB** quedan entre 7 y 13 dB abajo. En bass, el ratio se
  mantiene; en bass2 tambien. Eso apunta a un ajuste global de nivel, no a
  un cambio de caracter.
- **Kick2 CB** tiene un ratio muy bajo (`0.13` contra `1.33` de CPL); mas
  cuerpo que ataque. Puede ser intencional, pero hay que deliberarlo.
- **Chords** llega a **0 dBFS** en crudo, en ambas capas. Es clipping
  potencial; hay que bajar antes del master.
- **Pad CPL** tiene ataque de 3 s y CB de 0.25 s; la comparacion de RMS no
  es totalmente equivalente. Para pads habria que medir con un envelope
  comun o agregar LUFS con ventana.
- **Pad2** y **chords2** son los mas parejos entre capas.

## Regla para corregir

No se tocan `amp1` y `amp2` por separado. Si un instrumento necesita nivel:

```text
gain    = 10 ^ (trim_dB / 20)
amp1'   = amp1 * gain
amp2'   = amp2 * gain
```

Asi se conserva la relacion que define el timbre. Si el problema es el
balance interno, se reporta como decision de diseño, no se “arregla” con
volumen.

## Pendiente

- Decidir que diferencias son intencionales y cuales son bugs de defaults.
- Agregar LUFS y true peak.
- Medir notas 36/48/72 en melodicos.
- Repetir con master y FX.
- No cambiar defaults hasta cerrar la tabla.
