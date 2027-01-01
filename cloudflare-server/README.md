# Servidor FenixTalk en Cloudflare

Backend efímero para conectar **FenixTalk** en Android (y en el futuro una PWA o app de iPhone) usando:
- **Cloudflare Workers** (API REST + señales de toques en tiempo real + Cron de limpieza)
- **Durable Objects + WebSockets** (`RoomHub`: audio en vivo, toques en tiempo real y estado «hablando» en memoria, sin guardar nada en disco)
- **Cloudflare D1** (`fenixtalk-db`: usuarios, administradores de app, canales, membresías, cola temporal de entregas pendientes y archivos temporales en fragmentos — **sin necesidad de R2 ni tarjeta**)

## Reglas integradas
1. **Borrado inmediato tras entrega total:** cada mensaje/archivo enviado guarda una fila de entrega por destinatario. Cuando todos confirman recepción (`/api/messages/:id/ack`), el mensaje y sus fragmentos temporales en D1 se borran inmediatamente.
2. **Límite de video de 5 MB:** tanto el servidor como la app rechazan cualquier video mayor a `5242880` bytes (5 MB).
3. **Expiración de 3 días:** un Cron Trigger (`0 * * * *`) se ejecuta cada hora y elimina todo mensaje pendiente y archivo temporal en D1 con más de 3 días sin entregarse.
4. **Toques de 10 segundos y señales en vivo:** `POST /api/toque/signal` solo transmite `toque_accepted` y `toque_cancel`. Rechazar («No me interesa») es silencioso y nunca se envía al emisor.
5. **Roles administrativos:** las cuentas de administrador del servidor usan `is_app_admin = 1` en D1; solo un administrador autenticado (o el primer registro inicial cuando aún no existe ninguno) puede registrar nuevos administradores.

## Guía desde la web (Cloudflare Dashboard + GitHub)

### 1. Sube el proyecto a GitHub
Asegúrate de tener la carpeta `cloudflare-server` en tu repositorio de GitHub.

### 2. Crea la base de datos D1 (`fenixtalk-db`)
1. Entra a **dash.cloudflare.com → Storage & Databases → D1 SQL Database**.
2. Pulsa **Create** y nómbrala **`fenixtalk-db`**.
3. Copia el **Database ID** que se genera.
4. Entra a la pestaña **Console** de `fenixtalk-db`, pega todo el contenido de **`cloudflare-server/schema.sql`** y pulsa **Execute**.
   - Esto crea todas las tablas necesarias en D1.

### 3. Revisa `database_id` en `wrangler.toml`
En `cloudflare-server/wrangler.toml` asegúrate de que `database_id` sea el **Database ID** real de `fenixtalk-db` (ya no se usa R2).

### 4. Despliega el Worker desde la web
1. Ve a **Compute (Workers) → Workers & Pages → Create**.
2. Selecciona **Connect to Git** y elige tu repositorio de GitHub.
3. Configura:
   - **Project/Worker name:** `fenixtalk-server`
   - **Root directory:** `cloudflare-server`
   - **Build command:** *(déjalo vacío)*
   - **Deploy command:** `npx wrangler deploy`
4. Pulsa **Save and Deploy**.

### 5. Verifica bindings, Durable Object y Cron
Dentro de `fenixtalk-server → Settings → Bindings` confirma que estén activos:
- **D1 Database:** variable `DB` → `fenixtalk-db`
- **Durable Object:** variable `ROOM_HUB` → clase `RoomHub`
- **Variables de entorno:** `MAX_VIDEO_BYTES = 5242880`, `MAX_FILE_BYTES = 15728640`, `PENDING_TTL_MS = 259200000`
- **Triggers → Cron Triggers:** `0 * * * *` (limpieza automática cada hora)

### 7. Prueba el servidor
Abre en el navegador:
```text
https://fenixtalk-server.tu-sitio.workers.dev/health
```
Si responde `"ok": true` y `"service": "fenixtalk-server"`, ya está funcionando.

### 8. Conecta la app Android (servidor único)
FenixTalk usa **un único servidor fijo** para toda la app (ya no se edita desde el registro ni desde ajustes).
En `app/src/main/java/com/example/data/remote/CloudflareConfig.kt` está configurado:
```kotlin
const val SERVER_URL: String = "https://fenixtalk-server.tu-sitio.workers.dev"
```

## Nota de seguridad y cuentas
- **Registro e inicio de sesión:** usuario, contraseña (hash **PBKDF2-HMAC-SHA256** con salt aleatorio) y repetición de contraseña.
- **Anti-multicuenta:** cada cuenta queda ligada al hash del **Android ID** del teléfono.
- **Sesión única activa:** si inicias sesión en otro dispositivo, el servidor actualiza el identificador al nuevo teléfono, invalida la sesión anterior y cierra la sesión en el equipo antiguo mostrando el aviso correspondiente.
- Las consultas D1 están parametrizadas, los tokens de sesión se guardan con hash SHA-256, no hay CORS abierto en rutas privadas y la descarga de archivos temporales en D1 exige ser miembro del canal.
