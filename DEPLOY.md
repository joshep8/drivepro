# Despliegue de DrivePro en Render

## 1. Subir a GitHub
1. Crea un repositorio nuevo en GitHub (puede ser privado).
2. Sube el contenido de esta carpeta tal cual (incluye `Dockerfile`, `.gitignore`, `.dockerignore`).

## 2. Crear el servicio en Render
1. En Render: **New +** → **Web Service**.
2. Conecta el repositorio de GitHub.
3. En "Language/Runtime" selecciona **Docker** (Render detecta el `Dockerfile` automáticamente).
4. Plan: el free tier sirve para pruebas.

## 3. Variables de entorno obligatorias
Estas credenciales se quitaron del código (estaban hardcodeadas en `application.properties`).
Configúralas en Render → tu servicio → **Environment**:

| Variable | Valor / ejemplo |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://aws-1-us-east-1.pooler.supabase.com:5432/postgres?sslmode=require&options=-c%20TimeZone%3DAmerica%2FLima` |
| `DB_USER` | tu usuario de Supabase (ej. `postgres.nbvjsahoyxuqtrmikxav`) |
| `DB_PASSWORD` | la contraseña de tu base de datos Supabase |
| `JWT_SECRET` | una cadena larga y aleatoria (no reutilices la anterior, ya quedó expuesta) |
| `MAIL_USERNAME` | tu correo de Gmail |
| `MAIL_PASSWORD` | tu contraseña de aplicación de Gmail (genera una nueva) |

`PORT` no hace falta configurarla manualmente: Render la inyecta sola y la app ya está preparada para leerla (`server.port=${PORT:8080}`).

## ⚠️ Importante: rotar credenciales
Las credenciales que tenías en el código (contraseña de Supabase, secreto JWT y contraseña de Gmail) ya quedaron expuestas en esta conversación. Antes de desplegar:
- Cambia la contraseña del usuario de base de datos en Supabase.
- Genera una nueva contraseña de aplicación en tu cuenta de Gmail (revoca la anterior).
- Usa un `JWT_SECRET` nuevo, no el que aparecía en el archivo original.

## 4. Primer despliegue
Render compilará la imagen con el `Dockerfile` (etapa de build con Maven + etapa final con el JRE) y arrancará el contenedor. Flyway ejecutará las migraciones de `src/main/resources/db/migration` automáticamente contra la base de datos indicada en `DB_URL`.
