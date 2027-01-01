<div align="center">
  <img src="app/src/main/res/drawable/fenixtalk_logo.png" alt="Logo de FenixTalk" width="120" />
  <h1>FenixTalk</h1>
  <p><strong>Walkie-talkie en vivo y chat efímero para Android</strong></p>

  <p>
    <a href="https://github.com/cyberworks91/FENIXTALK/releases/latest/download/FenixTalk.apk">
      <img src="https://img.shields.io/badge/Descargar_APK-%C3%9Altima_versi%C3%B3n-FF6B1A?style=for-the-badge&logo=android&logoColor=white" alt="Descargar FenixTalk APK" />
    </a>
    <a href="https://github.com/cyberworks91/FENIXTALK/releases">
      <img src="https://img.shields.io/badge/Ver-Versiones_y_cambios-1E2430?style=for-the-badge&logo=github&logoColor=white" alt="Ver versiones y cambios" />
    </a>
  </p>

  <p><sub>Cada cambio enviado a <code>main</code> genera automáticamente un nuevo archivo <strong>FenixTalk.apk</strong> y lo publica en <em>Releases</em>.</sub></p>
</div>

---

## ¿Qué es FenixTalk?

**FenixTalk** combina la rapidez de un **radio walkie-talkie en tiempo real** con la comodidad de un **chat privado y canales**, conectado a un servidor ligero y efímero en **Cloudflare Workers + D1** (sin necesidad de R2 ni tarjeta).

### ¿Para qué sirve y qué incluye?

- **Modo Radio y Chat en un mismo canal:** transmite voz en vivo al instante (mantener para hablar o toque para abrir/cerrar) o cambia a chat de texto, fotos, audios y archivos.
- **Toques de 10 segundos (en lugar de llamadas):** envía un «Toque» que suena como llamada entrante con las opciones **Me interesa** (abre el chat con efecto de confirmación en el emisor) y **No me interesa** (silencia de forma discreta sin avisar al otro usuario). El emisor también puede pulsar **Terminar toque** antes de los 10 segundos.
- **Campanita de eventos pendientes:** aparece en la barra superior cuando hay toques perdidos o mensajes sin leer; al tocar un evento te lleva directo al chat correspondiente.
- **Ajustes de micrófono y filtros de voz:** prueba de nivel en vivo (VU meter), ganancia del 50% al 200%, audio HD, supresión de ruido, AGC, cancelación de eco y 7 filtros de voz opcionales con control de intensidad.
- **Apariencia personalizable:** modo **Oscuro**, **Claro** o **Automático** según el sistema, foto de perfil propia o selector de iconos en pantalla completa.
- **Cuenta única por dispositivo:** registro e inicio de sesión con usuario y contraseña ligados al **Android ID**; si inicias sesión en otro teléfono, la sesión anterior se cierra automáticamente con aviso.
- **Mensajería efímera:** los mensajes y archivos temporales (videos máx. 5 MB, otros archivos máx. 15 MB) se eliminan del servidor en cuanto todos los reciben o automáticamente a los **3 días**.
- **Actualizaciones integradas:** desde **Mi usuario y ajustes → Actualización**, la app consulta la última versión publicada en GitHub, muestra las novedades y te lleva a descargar el nuevo APK.

### Cuenta de prueba

- **Usuario:** `admin`
- **Contraseña:** `123456`

---

## Instalación y actualización en Android

1. Pulsa el botón **Descargar APK (Última versión)** al principio de esta página.
2. Abre el archivo **`FenixTalk.apk`** en tu teléfono Android.
3. Si es la primera vez, permite instalar apps desde tu navegador y confirma la instalación.
4. Para futuras versiones, puedes revisar y descargar novedades directamente desde **Ajustes de usuario → Actualización**.

---

## Cambios importantes entre versiones

Consulta el historial completo en [CHANGELOG.md](./CHANGELOG.md).

| Versión | Cambios destacados |
| :--- | :--- |
| **v1.0.x (Automática)** | Compilación automática en GitHub Actions en cada cambio, notas de versión generadas desde los commits, botón de descarga en el README y sección **Actualización** dentro de ajustes de usuario. |
| **v1.0.0** | Identidad y logo **FenixTalk**, modo oscuro/claro/automático, subida de foto de perfil, ajustes de micrófono con filtros de voz, Toques de 10 segundos con celebración y rechazo silencioso, campanita de eventos pendientes, cuenta de prueba `admin/123456` y servidor único Cloudflare con almacenamiento temporal en **D1** (sin R2). |

---

## Configuración rápida en GitHub (solo una vez)

1. El repositorio ya está vinculado a **`cyberworks91/FENIXTALK`**.
2. En GitHub, ve a **Settings → Actions → General → Workflow permissions**, selecciona **Read and write permissions** y pulsa **Save**.
3. En cada `git push` a `main`, el flujo `.github/workflows/build-apk.yml` compila `FenixTalk.apk`, incrementa la versión (`v1.0.<número>`) y publica una nueva Release con los cambios entre versiones.
