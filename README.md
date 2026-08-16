# Mi Tracker (proyecto personal)

App Android para **tu propio teléfono** que registra localmente lo que escribes (historial de texto) y tu ubicación GPS, y te permite enviar esos registros a tu servidor, a un bot de Telegram o exportarlos por email/CSV.

> Uso exclusivo en dispositivos propios. La instalación encubierta o el rastreo sin consentimiento es ilegal y Google Play prohíbe keyloggers ocultos; esta app se instala por APK (sideload) y **no está oculta**: aparece en Ajustes > Apps y su servicio de accesibilidad se ve en Ajustes > Accesibilidad.

## Compilar

1. Instala Android Studio (con JDK 17).
2. Abre esta carpeta como proyecto (`Open` → selecciona la raíz).
3. `Build > Build APK(s)`.
4. Copia el APK a tu teléfono e instálalo (permite "instalar apps desconocidas").

## Configuración inicial (en tu teléfono)

1. **Permisos**: toca "Conceder permisos (ubicación/notificaciones)".
2. **Teclado**: toca "Activar captura de teclado" → en Ajustes de accesibilidad, activa "Mi Tracker - Teclado".
3. **GPS**: toca "Iniciar GPS" (activa la ubicación del teléfono). Acepta la petición de ignorar la optimización de batería para que el sistema no lo detenga.
4. **Destino de los datos** (al menos uno):
   - **Servidor**: URL que acepte un `POST` con JSON `{tipo, teclado:[...], gps:[...]}`. Puedes usar un endpoint tuyo o servicios como webhook.site para pruebas.
   - **Telegram**: crea un bot con @BotFather, copia el token y tu chat_id (por ejemplo con @userinfobot), y pégalos en la app.
   - **Email**: "Exportar CSV" abre el selector de correo con los registros adjuntos.

## Cómo funciona

- **Teclado**: un `AccessibilityService` (KeyLogService) captura los cambios de texto en cualquier app (solo texto visible en campos de texto; Android no permite capturar pulsaciones de teclas crudas). Se guarda en SQLite con app y fecha, cada 3 s.
- **GPS**: `LocationService` (foreground service, con notificación obligatoria) registra tu posición cada N segundos usando el `LocationManager` del sistema (sin Google Play Services).
- **Envío**: "Enviar ahora" o automático cada 10 min (si activas el interruptor). Lo pendiente se marca como enviado. Los registros antiguos (14 días) se limpian solos.
- **Arranque**: con el interruptor "Iniciar GPS al encender", se reanuda al arrancar el teléfono.

## Opción servidor propio (carpeta `server/`)

Sube `server/receive.php` y `server/view.php` a un hosting PHP con SQLite (Hostinger, Ionos, XAMPP local...), edita `$TOKEN` en ambos archivos y pon en la app la URL:

```
https://tudominio.com/receive.php?token=TU_SECRETO
```

- `receive.php` guarda lo que llega en `datos.db` (se crea solo).
- `view.php?token=TU_SECRETO` muestra los registros en una tabla con filtro y enlaces a Google Maps para el GPS.
- Se puede probar sin servidor propio con webhook.site (solo muestra el JSON recibido, no lo guarda).

## Archivos clave

| Archivo | Función |
|---|---|
| `app/src/main/java/com/personal/tracker/KeyLogService.kt` | Captura de texto (accesibilidad) |
| `app/src/main/java/com/personal/tracker/LocationService.kt` | GPS en segundo plano |
| `app/src/main/java/com/personal/tracker/Sender.kt` | Envío HTTP / Telegram / email |
| `app/src/main/java/com/personal/tracker/DataRepository.kt` | Base de datos SQLite + exportar CSV |
| `app/src/main/java/com/personal/tracker/MainActivity.kt` | Panel de control |

## Límites técnicos (importantes)

- La notificación del servicio GPS **no se puede ocultar** en Android 13+ (la exige el sistema).
- Si la app se cierra desde el menú de apps recientes, el servicio puede detenerse; usar la petición de "no optimizar batería" reduce la muerte en segundo plano, pero cada fabricante (Xiaomi, Samsung…) tiene su propia gestión de batería.
- Solo captura texto que pase por el evento de accesibilidad (campos EditText); contraseñas no (muchos apps/gestores no las exponen).