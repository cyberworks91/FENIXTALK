# Servidor FenixTalk en Cloudflare

Backend efímero para conectar **FenixTalk** en Android (y en el futuro una PWA o app de iPhone) usando:
- **Cloudflare Workers** (API REST + Cron de limpieza)
- **Durable Objects + WebSockets** (audio en vivo y estado «hablando» en memoria, sin guardar nada en disco)
- **Cloudflare D1** (usuarios, canales, membresías y cola temporal de entregas pendientes)
- **Cloudflare R2** (archivos/videos temporales con límite estricto de **5 MB para videos**)

## Reglas integradas
1. **Borrado inmediato tras entrega total:** cada mensaje/archivo enviado guarda una fila de entrega por destinatario. Cuando todos confirman recepción (`/api/messages/:id/ack`), el mensaje y su archivo en R2 se borran inmediatamente.
2. **Límite de video de 5 MB:** tanto el servidor como la app rechazan cualquier video mayor a `5242880` bytes (5 MB).
3. **Expiración de 3 días:** un Cron Trigger se ejecuta cada hora y elimina todo mensaje pendiente y archivo en R2 con más de 3 días sin entregarse.

## Despliegue rápido

```bash
cd cloudflare-server
npm install

# 1. Inicia sesión en Cloudflare
npx wrangler login

# 2. Crea la base de datos D1 y copia su database_id en wrangler.toml
npx wrangler d1 create fenixtalk-db

# 3. Crea el bucket R2 temporal
npx wrangler r2 bucket create fenixtalk-media

# 4. Aplica el esquema D1
npm run db:init

# 5. Despliega el servidor
npm run deploy
```

Al terminar verás la URL del servidor (por ejemplo: `https://fenixtalk-server.tu-usuario.workers.dev`).
Pégala en la app Android dentro de **Mi usuario → Servidor Cloudflare** y toca **Conectar**.

## Nota de seguridad y cuentas
- **Registro e inicio de sesión:** usuario, contraseña (hash **PBKDF2-HMAC-SHA256** con salt aleatorio) y repetición de contraseña.
- **Anti-multicuenta:** cada cuenta queda ligada al hash del **Android ID** del teléfono. No se permite crear otra cuenta en el mismo dispositivo.
- **Sesión única activa:** si inicias sesión en otro dispositivo, el servidor actualiza el identificador al nuevo teléfono, invalida la sesión anterior y cierra la sesión en el equipo antiguo mostrando el aviso correspondiente.
- Las consultas D1 están parametrizadas, los tokens de sesión se guardan con hash SHA-256, no hay CORS abierto en rutas privadas y la descarga de archivos en R2 exige ser miembro del canal.
