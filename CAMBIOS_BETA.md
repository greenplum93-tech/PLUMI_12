# PLUMI 0.8.0-beta
- OCR Elite opcional: compara OCR normal y contrastado y evita el atajo latino.
- Orden de lectura aproximado y modo novelas con agrupacion geometrica.
- Memoria de traducciones exactas durante la sesion; no interpreta contexto narrativo.
- Glosario editable, una regla original=traduccion por linea; sustitucion heuristica.
- Fondo de color muestreado y contraste de texto; no reconstruye ilustraciones.
- Traduccion por lotes de cuatro y modelos locales existentes. No captura contenido fuera de pantalla.
- Nuevos controles bilingues ES/EN. No se agregaron dependencias.
- Sin compilacion ni pruebas Android en este entorno. Probar primero en galeria y luego captura.

# PLUMI 0.8.1-beta
- Controles de OCR Elite, modo novelas y glosario traducidos a los 11 idiomas de la interfaz.
- Los textos en MAYÚSCULAS se pasan a minúsculas antes de traducir solo cuando casi todo el texto está en mayúsculas.
- El glosario solo reemplaza palabras completas y no usa términos demasiado cortos; las traducciones de términos se guardan en memoria.
- Lector devanagari de ML Kit: hindi y maratí como idiomas de origen.
- Idiomas de origen: 42. Idiomas de destino: los 59 de ML Kit.
- Sin compilación ni pruebas Android en este entorno.
