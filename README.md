# PLUMI Translator 💜

**Traductor automático de historietas para Android.** Lee el texto que aparece en tu pantalla y muestra la traducción al español encima, sin que tengas que seleccionar cada globo.

- ✅ Gratis, sin anuncios, sin suscripciones y sin créditos
- 🔒 La lectura y la traducción ocurren en tu teléfono
- 📖 Pensada para webtoons, mangas, manhwas, manhuas y cómics

> ⚠️ **Versión experimental (0.8.1-beta).** Funciona, pero se ha probado en pocos teléfonos (Moto G24 Power, Android 14). Puede fallar o traducir de forma imperfecta.

---

## Instalación en Android

Necesitas Android 8.0 o superior.

1. Entra a la sección **Releases** de este repositorio y descarga el archivo **`app-debug.apk`** de la última versión.
2. Ábrelo desde la app **Archivos** de tu teléfono.
3. Si Android avisa de apps desconocidas, toca **Ajustes** y activa **Permitir desde esta fuente** para la app con la que abriste el archivo. Vuelve atrás y toca el APK otra vez.
4. Si aparece una advertencia de **Play Protect**, toca **Más detalles → Instalar de todas formas**. Aparece porque la app no viene de la tienda.
5. Toca **Instalar**.

Si no se instala o no pasa nada al tocarlo, puedes instalarlo desde un computador con el cable USB y la depuración USB activada:

```
adb install -r app-debug.apk
```

> **Actualizar:** si Android dice que no se puede actualizar sobre la versión anterior, desinstala PLUMI primero e instala la nueva.

---

## Cómo usarla

1. Abre **PLUMI** y elige el idioma de la interfaz, el de origen (por ejemplo, **English**) y el de destino (por ejemplo, **Español**). Elegir el idioma de origen es más rápido que dejarlo en automático. **Tus elecciones se guardan.**
2. Prueba primero con **Probar con una imagen** y elige una página de historieta. La primera vez descarga el modelo de idioma, así que necesitas internet.
3. Toca **ACTIVAR PLUMI** y concede los permisos:
   - **Mostrar sobre otras apps**: para poner las traducciones encima.
   - **Notificaciones**: PLUMI escribe ahí qué está haciendo.
   - **Captura de pantalla**: elige **Toda la pantalla**. Android lo pide cada vez.
4. Abre tu historieta y **deja la pantalla quieta 2 o 3 segundos**. Aparecen recuadros con la traducción.
5. Al deslizar, los recuadros desaparecen y se traduce la nueva pantalla.

### La bolita flotante

| Símbolo | Qué pasa |
|---|---|
| **P** | Activa, esperando que la pantalla se quede quieta |
| **…** | Leyendo y traduciendo |
| **✓** | Tradujo algo |
| **0** | No encontró texto |
| **■** | Pantalla negra: la app bloquea la captura |
| **II** | En pausa |
| **!** | Error (el detalle está en la notificación) |

- **Tocar la bolita:** pausa o continúa.
- **Mantenerla pulsada:** detiene PLUMI.
- **Tocar un recuadro:** lo oculta y deja ver el original.
- **Baja la cortina de notificaciones** para leer qué está haciendo PLUMI.

---

## Idiomas

- **Interfaz (11):** español (predeterminado), English, Português, Français, Deutsch, Italiano, العربية, Русский, 日本語, 한국어 y 中文. Cámbiala desde la primera lista de la pantalla principal. Las traducciones de la interfaz las hizo una IA y **pueden tener errores**: si hablas alguno de estos idiomas, tus correcciones son bienvenidas.
- **Idiomas que PLUMI puede leer (origen):** 42, entre ellos los de alfabeto latino (inglés, español, francés, alemán, portugués, italiano, turco, indonesio, vietnamita, polaco y otros), japonés, coreano, chino y los de alfabeto devanagari (hindi y maratí).
- **Idiomas a los que puede traducir (destino):** los 59 que ofrece ML Kit, incluidos árabe, ruso, ucraniano, hindi, tailandés, hebreo, persa, bengalí y urdu.
- **Todavía no puede leer** texto en árabe, persa, urdu, cirílico (ruso, ucraniano, búlgaro), tailandés, hebreo, griego ni otros alfabetos que el lector de ML Kit no incluye, dentro de las imágenes. Sí puede **traducir hacia** esos idiomas. La calidad de lectura y traducción varía según el idioma, la letra y el fondo.

---

## Qué esperar (límites)

- **Algunas apps bloquean la captura de pantalla.** En nuestras pruebas, la app oficial de Webtoon no funcionó (probablemente la bloquea), pero **sí funcionó en el navegador** (Chrome). Android deja que cada app lo decida y PLUMI no intenta saltarse esa protección.
- **No se promete compatibilidad universal.** La precisión depende del idioma, la fuente, el tamaño y el fondo.
- Las letras muy decorativas, el texto vertical y los efectos de sonido pueden no leerse bien.
- Por ahora el recuadro es blanco y **no reconstruye el fondo** del dibujo.
- El APK es una versión de pruebas ("debug"), por eso es pesado y no pasa por la tienda de apps.

---

## Privacidad

- No hay anuncios, cuentas ni rastreadores propios de PLUMI.
- Las capturas **no se guardan ni se envían**: se procesan en memoria en tu teléfono.
- Internet solo se usa para **descargar los modelos de idioma** (una vez por idioma).
- PLUMI usa [Google ML Kit](https://developers.google.com/ml-kit) para leer y traducir. Esas bibliotecas pueden enviar a Google datos técnicos de uso; revisa sus políticas si esto te importa.

---

## Problemas frecuentes

| Problema | Qué probar |
|---|---|
| No aparece la bolita | Revisa **Ajustes → Apps → PLUMI → Mostrar sobre otras apps** |
| No traduce nada | Mira el mensaje de la notificación y el símbolo de la bolita |
| Dice "Pantalla negra" | Esa app bloquea la captura. Lee en el navegador |
| Dice que el texto ya está en el idioma de destino | Cambia el idioma de origen |
| Error al descargar el modelo | Conéctate a Wi-Fi y desactiva **Descargar solo con Wi-Fi** si usas datos |
| Tarda mucho | Elige el idioma de origen en vez de **Detectar automáticamente** |

---

## Compilarla tú mismo

El proyecto es Android nativo en Kotlin con Jetpack Compose.

- **Con GitHub:** al subir cambios, la pestaña **Actions** compila el APK y lo deja en **Artifacts → PLUMI-apk**.
- **Con Android Studio:** abre la carpeta del proyecto, espera a que Gradle sincronice y pulsa **Run**. Requiere JDK 17.

Estructura principal en `app/src/main/java/com/plumi/translator/`:

| Archivo | Qué hace |
|---|---|
| `PlumiEngine.kt` | Lectura de texto, detección de idioma y traducción |
| `CaptureService.kt` | Captura de pantalla, detección de cambios y estado |
| `OverlayController.kt` | Bolita y recuadros flotantes |
| `GalleryTest.kt` | Prueba con una imagen de la galería |
| `MainActivity.kt` | Pantalla principal |

---

## Hoja de ruta

Lectura, traducción, captura y ventana flotante funcionan. Pendiente: reconstruir el fondo bajo el texto, mejorar la agrupación de globos, orden de lectura del manga, leer más alfabetos (árabe, cirílico, tailandés, hindi), firma de la app, publicación en tiendas y más optimización de batería.

Ver [`PROYECTO.md`](PROYECTO.md) para la definición y el estado del proyecto.

---

## Apoyar el proyecto

PLUMI es y seguirá siendo **100% gratis y sin anuncios**. Todo funciona igual si no donas. Si quieres invitarle un cafecito al desarrollador, en la versión de GitHub aparece una tarjeta discreta al final de la pantalla principal cuando hay un enlace de apoyo configurado. No hay ventanas emergentes ni funciones bloqueadas.

☕ **Ko-fi:** https://ko-fi.com/greenplum359

---

## Aviso

PLUMI es una herramienta de lectura personal. No está afiliada a ninguna plataforma de webtoons, mangas o cómics. Respeta los derechos de autor y los términos de las apps y sitios que uses.


## PLUMI 0.7.0

- Añadida una detección más robusta de capturas prácticamente negras, que puede indicar que otra aplicación protege su ventana contra capturas de pantalla.
- Cuando se detecta ese caso, PLUMI informa al usuario y evita ejecutar OCR repetidamente sobre una imagen negra.
- Se conserva la captura MediaProjection, el OCR multilingüe, la traducción, la burbuja flotante, las preferencias y el enlace de apoyo Ko-fi existente.
- Esta detección es diagnóstica: no elude ni desactiva las protecciones de otras aplicaciones.
