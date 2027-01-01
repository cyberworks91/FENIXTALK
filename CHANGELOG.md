# Historial de cambios (Changelog) — FenixTalk

Todos los cambios importantes entre versiones de **FenixTalk** se documentan aquí.  
Además, cada publicación automática en **GitHub Releases** incluye la lista exacta de cambios realizados desde la versión anterior.

## [En desarrollo / Próxima publicación automática]
### Añadido
- Flujo automático en GitHub Actions (`.github/workflows/build-apk.yml`) que compila **FenixTalk.apk** en cada cambio enviado a `main`/`master` y lo publica en *Releases* con notas de cambios automáticas.
- Botón de descarga directa del último APK y descripción completa de la aplicación en `README.md`.
- Sección **Actualización** dentro de **Mi usuario y ajustes** para comprobar nuevas versiones en GitHub, mostrar las novedades y abrir la descarga en el navegador.

## [1.0.0] — Lanzamiento inicial FenixTalk
### Añadido
- Rebrand completo a **FenixTalk** con logo e icono adaptativo sin fondo blanco.
- Pantallas completas de **Mi usuario y ajustes** y **Ajustes de micrófono** (prueba VU en vivo, ganancia 50–200%, audio HD, reducción de ruido, AGC, cancelación de eco y 7 filtros de voz con intensidad).
- Selector de tema **Oscuro**, **Claro** o **Automático**.
- Subida de foto de perfil desde galería (Android Photo Picker) o selector de iconos.
- Sistema de **Toques de 10 segundos** en chats y contactos: pantalla entrante con **Me interesa** / **No me interesa** (rechazo silencioso), pantalla saliente con **Terminar toque** y animación de celebración al aceptar.
- **Campanita de notificaciones** en la barra superior para toques perdidos y chats pendientes.
- Registro e inicio de sesión vinculados al **Android ID** (sesión única por dispositivo) y usuario de prueba **`admin` / `123456`**.
- Servidor único en **Cloudflare Workers** con base de datos **D1** para cuentas, canales y archivos temporales en fragmentos (sin R2), WebSockets en memoria con Durable Objects (`RoomHub`) y limpieza automática cada 3 días.
