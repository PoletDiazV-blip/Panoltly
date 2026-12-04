# 📜 Contrato de Arquitectura y Reglas del Proyecto Panoltli (Backend Spring Boot)

## ⚠️ REGLA DE ORO (OBLIGATORIO)
**No romper la compilación.** Antes de dar por terminado cualquier cambio, se debe ejecutar `./gradlew compileJava` y verificar que diga `BUILD SUCCESSFUL`.

## 🏗️ Arquitectura Global
- **Patrón:** Controller -> Service (Interfaz) -> ServiceImpl -> Repository -> Entity -> DTO.
- **Base de Datos:** PostgreSQL (Supabase). Tablas en `public.users` y `translation.*`.
- **Seguridad:** JWT con `JwtTokenFilter`. Rutas `/api/v1/auth/**` son públicas. El resto requiere token.
- **WebSocket:** Handler en `/ws/frames` (público en `SecurityConfig`). Recibe bytes de imágenes JPEG y responde con JSON (`MotionResponse`).
- **Visión Artificial:** `MotionService` usa JavaCV + MOG2 para detectar movimiento (no reconocimiento de señas).

## 🚨 Restricciones Estrictas (PROHIBIDO VIOLAR)
1. **No exponer Entidades:** Usar DTOs para Request/Response. No devolver `UserEntity` o `TranslationHistoryEntity` directamente.
2. **Validaciones:** Usar `@Valid` y anotaciones Jakarta (`@NotBlank`, `@Size`) en los DTOs.
3. **Manejo de Errores:** Usar `GlobalExceptionHandler`. Lanzar `BadCredentialsException` o `ResourceNotFoundException`.
4. **JavaCV:** La dependencia `org.bytedeco:javacv-platform` está instalada. El `MotionService` usa MOG2. **No tocar la lógica de visión sin consultar** (puede romper la compilación).
5. **WebSocket:** El `FrameWebSocketHandler` espera **bytes binarios (JPEG)**. No cambiar a mensajes de texto/JSON.
6. **DTOs del Historial:** `TranslationHistoryRequestDto` **debe** tener setters y constructor vacío (actualmente falla en el binding JSON).

## 🎯 Estado Actual del Proyecto
- **Auth:** Funcional (registro, OTP, login, Google).
- **Perfil:** Funcional (`GET /users/me`, `POST /users/me/password`).
- **Historial:** `GET /history/me` y `DELETE /history/{id}` funcionan. `POST /history` tiene un bug de deserialización (DTO sin setters).
- **Diccionario:** Funcional (`GET /dictionary`, `GET /dictionary/{id}`).
- **Traductor (WebSocket):** `MotionService` recibe JPEGs y detecta movimiento (MOG2). **Falta:** afinar la detección de señas y la lógica de feedback.

## 🧹 Deudas Técnicas Conocidas (No bloquear, pero documentar)
1. **MotionService compartido:** El MOG2 es `@Service` y `synchronized`, pero no separa el fondo por sesión (contaminación entre clientes).
2. **WebSocket sin autenticación:** `/ws/**` es público en `SecurityConfig` (útil para pruebas, pero inseguro en producción).
3. **JWT sin revocación:** No hay refresh tokens ni revocación de sesiones.
4. **OTP con Random:** Usa `java.util.Random` en vez de `SecureRandom`.
5. **Roles no usados:** `RoleEntity` no se relaciona con `UserEntity`.
6. **GlobalExceptionHandler:** Convierte `RuntimeException` en 400 (oculta errores 500).
7. **Dependencias de Google:** `GoogleAuthService` importa `GsonFactory` pero `build.gradle` declara `jackson2`. Riesgo de compilación.

## 🛠️ Comandos Útiles
- Compilar: `./gradlew compileJava`
- Arrancar: `./gradlew bootRun`
- Limpiar: `./gradlew clean`