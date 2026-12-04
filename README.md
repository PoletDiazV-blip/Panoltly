# Panoltli — Backend

Spring Boot 3.3.5 / Java 21, PostgreSQL (Supabase), JWT, JavaCV (OpenCV/MOG2).

- REST para Auth, Perfil, Historial y Diccionario.
- WebSocket (`/ws/frames`) para el traductor: recibe fotos JPEG, las compara con las señas de `sign_dictionary` y devuelve la palabra en texto plano.
- Recuperación de contraseña por correo con código de 6 dígitos (`/api/v1/auth/forgot-password` y `/api/v1/auth/reset-password`).
