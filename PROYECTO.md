# PLUMI Translator — definición oficial (diciembre 2026)

App Android que traduce automáticamente el texto de historietas (webtoons, mangas, manhwas,
manhuas, cómics) mientras se lee, sin seleccionar cada globo.

## Principios
Gratuita, sin anuncios, sin suscripciones, sin créditos. Privacidad primero.
Procesamiento local siempre que sea posible. Sin depender de servicios de pago.
No prometer compatibilidad universal sin probarla.

## Funciones objetivo
OCR, detección de idioma, traducción al español, superposición sobre otras apps, detección
de zonas de texto, limpieza del original, reconstrucción de fondo, traducción continua,
configuración, y no retraducir lo mismo.

## Estado (v0.8.1-beta)
| Fase | Estado |
|---|---|
| 1 Reconocimiento | Funciona (Moto G24 Power, Android 14); lector mejorado con ampliación y contraste |
| 2 Traducción | Funciona; los globos se traducen en paralelo |
| 3 Captura (MediaProjection) | Funciona en navegador; la app de Webtoon no (probable bloqueo de captura) |
| 4 Ventana flotante | Funciona |
| 5 Limpieza | Solo recuadro blanco; falta reconstruir fondo |
| 6 Optimización | En curso: caché, espera a pantalla estable, menos copias de imagen |
| 7 Versión final | Pendiente: firma de la app, pruebas en más teléfonos, publicación |
| Idiomas | Interfaz en 11 idiomas con selector; ajustes guardados; origen 42 idiomas (latino, japonés, coreano, chino, devanagari) y destino 59 (según ML Kit); logo propio |
| Extras 0.8 | OCR Elite, modo novelas, glosario, color de fondo del globo, aviso de pantalla negra |

## Límites conocidos
- Apps que bloquean la captura de pantalla no se pueden traducir.
- Letras decorativas, texto vertical y efectos de sonido se leen peor.
- Probada solo en un teléfono.
- No lee texto en árabe, persa, urdu, cirílico, tailandés, hebreo ni griego (el lector de ML Kit no los incluye); para esos habría que sumar otro motor de lectura (por ejemplo Tesseract o PaddleOCR), por evaluar.
- Traducciones de la interfaz hechas por IA, sin revisión nativa.
- Idea pendiente: publicar en Play Store (prueba cerrada de 12 testers por 14 días, declaración de captura de pantalla, política de privacidad) y donaciones voluntarias. Decisión: la tarjeta de apoyo (enlace externo, p. ej. Ko-fi) va solo en la versión de GitHub; en la de Play se deja `donate_url` vacío, porque la política de pagos de Google no permite llevar a medios de pago externos (salvo donaciones exentas de impuestos o programas en países elegibles). Revisar la política al publicar.
