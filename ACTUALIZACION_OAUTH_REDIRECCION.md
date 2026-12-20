# LSC Central — Inicio de sesión Discord en la misma pestaña

## Cambios
- Angular inicia la autenticación con una navegación normal, sin `window.open`.
- Spring Boot conserva el flujo OAuth2 original con Discord y comprueba el rol y que el empleado esté activo antes de permitir el acceso.
- El callback vuelve a `/login/callback` con un código aleatorio de un solo uso (5 minutos de validez), no con el JWT.
- El código solo puede canjearlo quien posea el verificador aleatorio almacenado en el sessionStorage de la pestaña que inició el login. El backend recibe inicialmente solo su hash SHA-256.
- Angular guarda la sesión con SessionService y lleva al dashboard. Las denegaciones, cuentas desactivadas y solicitudes caducadas vuelven al login con un aviso.
- Se conserva el diseño visual, la lógica de roles, la estructura de datos JWT y la monitorización de sesión existente.

## Instalación
El ZIP completo incluye el código de frontend y backend, sin dependencias, cachés ni compilaciones generadas. El ZIP de archivos modificados contiene los mismos cambios con sus rutas originales; descomprímelo en la raíz del proyecto y sobrescribe los archivos indicados.

1. Conserva una copia de la versión desplegada.
2. Actualiza backend y frontend de forma coordinada; el flujo anterior por popup y el nuevo callback no son compatibles entre versiones.
3. En Railway, conserva las variables existentes de Discord, JWT y base de datos. `FRONTEND_URL` debe ser el origen público de la web Angular, por ejemplo `https://tu-dominio.vercel.app`, sin ruta ni barra final. En local, `http://localhost:4200`.
4. No cambies `DISCORD_REDIRECT_URI` ni la URI registrada en Discord Developer Portal si ya funcionaban. Deben seguir apuntando al callback de Spring Security (`/login/oauth2/code/discord`). El nuevo `/login/callback` pertenece a Angular y NO se registra en Discord.
5. No se necesita modificar MySQL ni añadir nuevas variables de entorno. Vercel ya dispone de la reescritura para rutas Angular.
6. La web debe servirse por HTTPS (localhost también es válido) para utilizar Web Crypto. No almacenes ni registres los cuerpos del intercambio de login.

## Comprobaciones antes de publicar
- Frontend: `npm ci`, `npm run build`, `npm test -- --watch=false --include=src/app/pages/login/login.component.spec.ts`.
- Backend: con Java 21 JDK, `./mvnw -Dtest=DiscordLoginHandoffTest test` (Windows: `mvnw.cmd -Dtest=DiscordLoginHandoffTest test`).
- Prueba en Chrome con popups bloqueados y en un móvil: iniciar sesión, autorizar Discord y comprobar que el dashboard se abre en la misma pestaña.
- Prueba cancelar en Discord, usuario sin rol, usuario desactivado, volver atrás, cerrar sesión e iniciar de nuevo.
- Comprueba que los permisos de administrador y empleado y las llamadas a `/api/session/me` siguen funcionando.
- El intercambio temporal reside en memoria del backend (máximo 1000 códigos pendientes); utiliza una única réplica o almacenamiento compartido y sesiones compartidas si escalas a varias réplicas. Un reinicio entre la autenticación y el intercambio obliga a iniciar sesión de nuevo.
- La prueba de extremo a extremo con Discord real y Railway requiere el entorno desplegado y las credenciales del propietario. No se ha modificado la web publicada.

## Archivos
- taller-frontend/src/app/pages/login/login.component.ts
- taller-frontend/src/app/pages/login/login.component.html
- taller-frontend/src/app/pages/login/login.component.spec.ts (nuevo)
- taller-frontend/src/app/app.routes.ts
- backend/src/main/java/com/taller/backend/security/SecurityConfig.java
- backend/src/main/java/com/taller/backend/security/DiscordLoginHandoff.java (nuevo)
- backend/src/main/java/com/taller/backend/controller/DiscordLoginController.java (nuevo)
- backend/src/test/java/com/taller/backend/security/DiscordLoginHandoffTest.java (nuevo)
