# Nombres de archivos de grabacion

## Sintoma

Los nombres de las grabaciones y de los History se sentian fragiles:

- `~cbox_filea` se generaba una sola vez al arrancar, asi que todas las tomas
  de la sesion compartian la misma base;
- `~cbox_fecha` se capturaba al iniciar la sesion, no al grabar;
- el BPM se leia al detener la grabacion, no al empezar;
- no se revisaba si el archivo ya existia;
- Record e History generaban nombres con logica duplicada.

## Esquema

```text
loop-caosbox_f42z-126_bpm-261113-140511.aiff
loop-caosbox_yy215-126_bpm-261113-140511.aiff
```

- `loop-` o `history-`: prefijo;
- `caosbox_`: nombre base;
- `f42z` / `yy215`: token variable de 2 a 8 caracteres;
- `126_bpm`: BPM sin fraccion;
- `261113`: fecha `YYMMDD`;
- `140511`: hora `HHMMSS`.

## `CaosBox.fileName`

Se agrego un metodo unico para construir el nombre:

```supercollider
CaosBox.fileName("loop", 126);          // loop-...aiff
CaosBox.fileName("history", 126, "scd"); // history-...scd
```

- Usa `Date.getDate` en el momento de la llamada.
- Captura el BPM que se le pasa, redondeado a entero.
- Genera un token nuevo con `CaosBox.fileToken`.
- Acepta una carpeta opcional; si el nombre ya existe, agrega `-2`, `-3`, etc.
  antes de la extension.

`CaosBox.fileToken` arma un token variable de 2 a 8 caracteres:

- base obligatoria de una letra y un numero;
- extras con peso (mas letras que numeros);
- longitud con peso, mas probable entre 4 y 6;
- stutter: duplica uno o dos caracteres al azar, conservando la metafora de
  glitch y el caracter variable de los nombres viejos.

El alfabeto conserva la seleccion historica de CaosBox: letras sin `u`, digitos
`1..0`.

## Prefijo y sufijo tematicos

```supercollider
CaosBox.setNamePrefix("demo");
CaosBox.setNameSuffix("glitch");
CaosBox.fileName("loop", 126);
// loop-caosbox_demo_37xf-glitch-126_bpm-261113-140511.aiff
```

El prefijo se inserta despues de `caosbox_` y antes del token; el sufijo, despues
del token y antes de `-126_bpm`. Con `nil` se quitan.

## Integracion

- Record genera el nombre al **empezar** y lo guarda en
  `~cbox_currentRecording`; al detener no genera otro.
- History usa el mismo metodo con prefijo `history` y extension `.scd`.
- La fecha y hora son las del momento de la toma.
- El nombre no depende de `~cbox_filename`, `~cbox_filea` ni `~cbox_ftype`.

## Pruebas

- Formato `loop` / `history`.
- BPM sin fraccion y sufijo `_bpm`.
- Extension `.aiff` / `.scd`.
- Token de 2 a 8 caracteres.
- Prefijo y sufijo tematicos.

Suite completa: 694 aserciones, 0 fallos.
