# Despliegue de AdBrand.AI en un servidor

Guía para publicar AdBrand.AI en un servidor Linux (por ejemplo, un VPS con **Ubuntu 24.04**) con un dominio propio. Para trabajar en tu PC sigue la sección "Cómo arrancar" del [README](../README.md).

> **Nunca subas al repositorio** los archivos `.env`, `google-services.json` ni las credenciales de Firebase. En el servidor se crean a mano.

## Diagramas

Antes de los pasos, los tres diagramas del sistema. Cada uno está en Mermaid (GitHub lo dibuja) y debajo va la misma imagen, guardada en [`diagramas/`](diagramas/).

### Arquitectura

La web del usuario y la app móvil hablan solo con Spring Boot (`adbrand-core-api`); la web del administrador, solo con Django (`adbrand-admin-api`). Las dos APIs no se llaman entre sí: comparten la base PostgreSQL. En el servidor, Nginx recibe todo por HTTPS y lo reparte como se ve en la [sección 1](#1-qué-se-despliega).

```mermaid
flowchart LR
    subgraph Usuario["Lado del usuario (PYME)"]
        WEB["Web del usuario<br/>React + Vite (MVVM)"]
        MOV["App móvil<br/>Kotlin + Jetpack Compose (MVVM)"]
    end
    subgraph Admin["Lado de administración"]
        AWEB["Web del administrador<br/>React + Vite (MVVM)"]
    end
    subgraph Servidor["Servidor"]
        SPRING["adbrand-core-api<br/>Spring Boot 4 · Java 17<br/>JWT · Flyway"]
        DJANGO["adbrand-admin-api<br/>Django 5 + DRF"]
        DB[("PostgreSQL 17<br/>base única 'adbrand'")]
    end
    subgraph Externos["Servicios externos"]
        IA["IA de texto<br/>Gemini"]
        IMG["IA de imágenes y video<br/>Cloudflare · OpenRouter (Veo)"]
        FB["Firebase<br/>push y login móvil"]
        MP["Mercado Pago<br/>tarjeta y Yape"]
        MAIL["Gmail SMTP<br/>correos"]
    end

    WEB -- "HTTPS / JSON" --> SPRING
    MOV -- "HTTPS / JSON" --> SPRING
    AWEB -- "HTTPS / JSON" --> DJANGO
    SPRING --> DB
    DJANGO --> DB
    SPRING --> IA
    SPRING --> IMG
    SPRING --> FB
    SPRING --> MP
    SPRING --> MAIL
    DJANGO --> MAIL
```

![Diagrama de arquitectura](diagramas/arquitectura.png)

### MER (tablas principales)

Las tablas principales y sus relaciones. Spring crea la base con Flyway al arrancar (migraciones V1 a V91), como se explica en la [sección 3](#3-base-de-datos); Django solo la lee. Las tablas de apoyo y todas las migraciones están en [`modelo-datos/tablas.md`](modelo-datos/tablas.md).

```mermaid
erDiagram
    usuario ||--o| perfil_negocio : "tiene"
    usuario ||--o{ kit_marca : "crea"
    kit_marca ||--o{ kit_marca_version : "versiones"
    usuario ||--o{ generacion_anuncio : "pide"
    generacion_anuncio ||--|{ opcion_anuncio : "4 opciones"
    opcion_anuncio ||--o{ version_anuncio : "retoques"
    opcion_anuncio |o--o| contenido : "al elegir"
    usuario ||--o{ contenido : "anuncios"
    contenido ||--o{ video_ia : "videos con IA"
    contenido ||--o{ interaccion_anuncio : "clics y compartidos"
    usuario ||--o{ campana : "campañas y eventos"
    campana ||--o{ publicacion_programada : "agrupa"
    contenido |o--o{ publicacion_programada : "se programa"
    usuario ||--o| preferencia_anuncio_auto : "anuncios automáticos"
    usuario ||--o{ producto_auto : "producto por fecha"
    usuario ||--o{ anuncio_sugerido : "creados por la IA"
    plan ||--o{ suscripcion : "se contrata"
    usuario ||--o{ suscripcion : "tiene"
    usuario ||--o{ pago : "paga"
    usuario ||--o{ consumo_token : "gasta tokens"
    usuario ||--o{ consumo_imagen : "gasta imágenes"
    usuario ||--o{ aviso_usuario : "campanita"
    usuario ||--o{ user_devices : "celulares (push)"
    usuario ||--o| notification_preferences : "preferencias"
    usuario ||--o{ infraccion_contenido : "infracciones"
    rol ||--o{ usuario_admin : "permisos"
    usuario_admin ||--o{ auditoria_admin : "acciones"
    usuario_admin |o--o{ contenido : "modera"

    usuario {
        bigint id PK
        varchar correo
        varchar nombre_empresa
        varchar estado
        timestamptz suspendida_hasta
    }
    perfil_negocio {
        bigint id PK
        bigint usuario_id FK
        varchar rubro
        varchar publico_objetivo
        varchar tono
    }
    kit_marca {
        bigint id PK
        bigint usuario_id FK
        text logo_imagen
        varchar paleta_colores
        varchar eslogan
        boolean activo
    }
    contenido {
        bigint id PK
        bigint usuario_id FK
        varchar oferta
        text texto
        varchar estado
        varchar red_social
    }
    opcion_anuncio {
        bigint id PK
        bigint generacion_id FK
        int numero
        text imagen_base64
        boolean elegida
    }
    campana {
        bigint id PK
        bigint usuario_id FK
        varchar nombre
        date fecha_inicio
        date fecha_fin
        boolean anuncio_auto
    }
    publicacion_programada {
        bigint id PK
        bigint contenido_id FK
        bigint campana_id FK
        date fecha
        time hora
        varchar estado
    }
    plan {
        bigint id PK
        varchar nombre
        numeric precio
        int anuncios_mes
        bigint limite_tokens
    }
    suscripcion {
        bigint id PK
        bigint usuario_id FK
        varchar plan
        date fecha_vencimiento
    }
    consumo_token {
        bigint id PK
        bigint usuario_id FK
        varchar origen
        int tokens_total
    }
    video_ia {
        bigint id PK
        bigint contenido_id FK
        varchar estado
        numeric costo
    }
    aviso_usuario {
        bigint id PK
        bigint usuario_id FK
        varchar tipo
        varchar titulo
        boolean leido
    }
    usuario_admin {
        bigint id PK
        bigint rol_id FK
        varchar correo
    }
```

![Diagrama MER](diagramas/mer.png)

### GANTT

Cronograma de los cuatro sprints, desde la planificación del repositorio hasta la entrega final.

```mermaid
gantt
    title AdBrand.AI — cronograma del proyecto (2026)
    dateFormat YYYY-MM-DD
    axisFormat %d %b

    section Sprint 1
    Planificación y estructura del repo        :done, s1a, 2026-09-30, 3d
    Admins, roles y auditoría (HU 1-4)         :done, s1b, 2026-10-02, 6d
    Panel financiero (HU 5-8)                  :done, s1c, 2026-10-03, 6d
    Perfil, anuncios con IA y kit (HU 9-12)    :done, s1d, 2026-10-03, 8d
    Filtro y moderación (HU 13-15)             :done, s1e, 2026-10-06, 6d

    section Sprint 2
    Historial, tokens y servidor (HU 16-20)    :done, s2a, 2026-10-13, 10d
    Cuenta del usuario y sesión (HU 21-24)     :done, s2b, 2026-10-13, 10d
    Pagos tarjeta y Yape (HU 25-28)            :done, s2c, 2026-10-16, 12d
    Edición del kit y calendario (HU 32-33)    :done, s2d, 2026-10-20, 12d

    section Sprint 3
    Personalización del kit (HU 29-31)         :done, s3a, 2026-11-03, 7d
    Campañas y programación (HU 34-36)         :done, s3b, 2026-11-03, 7d
    Informes PDF y Word (HU 37-40)             :done, s3c, 2026-11-03, 7d
    App móvil, login y sesión (HU 41-45)       :done, s3d, 2026-11-03, 7d

    section Sprint 4
    App móvil completa (HU 46-60)              :done, s4a, 2026-11-11, 12d
    Opciones, retoques, afiche y video (HU 61-67) :done, s4b, 2026-11-14, 14d
    Anuncios automáticos y notificaciones      :done, s4c, 2026-11-24, 6d
    Pruebas, mejoras y guía de despliegue      :done, s4d, 2026-11-26, 5d
    Informe, PPT y videos de demostración      :active, s4e, 2026-11-30, 4d
```

![Diagrama de Gantt](diagramas/gantt.png)

## 1. Qué se despliega

```
                         ┌───────────────────── Nginx (HTTPS :443) ─────────────────────┐
  adbrand.tu-dominio.pe  │  /         → adbrand-web/dist          (web del usuario)     │
                         │  /api/     → Spring Boot :8080         (adbrand-core-api)    │
  admin.tu-dominio.pe    │  /         → adbrand-admin-web/dist    (web de administración)│
                         │  /api/     → Django (Gunicorn) :8000   (adbrand-admin-api)    │
                         └──────────────────────────────────────────────────────────────┘
                                         │
                                   PostgreSQL :5432 (base "adbrand", solo local)
```

- **Spring Boot** crea y actualiza todas las tablas con **Flyway** al arrancar. Django solo las lee (`managed = False`): no se corre `migrate` sobre ellas.
- Las dos webs son archivos estáticos (React compilado con Vite) que sirve Nginx.
- La app **Android** no se despliega en el servidor: se compila apuntando a la URL pública (paso 8).

## 2. Requisitos del servidor

| Componente | Versión |
|---|---|
| Ubuntu | 22.04 o 24.04, 2 GB de RAM como mínimo (4 GB recomendado) |
| Java | 17 (OpenJDK) |
| Python | 3.12 o superior |
| Node.js | 20 o superior (solo para compilar las webs) |
| PostgreSQL | 16 |
| Nginx y Certbot | los de Ubuntu |

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk python3 python3-venv python3-pip postgresql nginx certbot python3-certbot-nginx git
curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash - && sudo apt install -y nodejs
```

Dos registros DNS tipo **A** apuntando a la IP del servidor: `adbrand.tu-dominio.pe` y `admin.tu-dominio.pe`.

## 3. Base de datos

```bash
sudo -u postgres psql -c "CREATE USER adbrand WITH PASSWORD 'una-clave-segura';"
sudo -u postgres psql -c "CREATE DATABASE adbrand OWNER adbrand ENCODING 'UTF8';"
```

PostgreSQL queda escuchando solo en `localhost` (no se abre el puerto 5432 al exterior).

## 4. Código

```bash
sudo useradd -m -s /bin/bash adbrand
sudo -iu adbrand
git clone https://github.com/josedev123-eng/adbrandAI.git
cd adbrandAI
git checkout main
```

## 5. Backend del usuario: Spring Boot (`adbrand-core-api`)

### 5.1 Variables de entorno

Crea `/home/adbrand/adbrandAI/adbrand-core-api/.env` (solo legible por el usuario `adbrand`: `chmod 600 .env`). Estos son los **nombres**; los valores los define el equipo:

| Variable | Para qué |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/adbrand` |
| `DB_USER`, `DB_PASSWORD` | Usuario y clave de PostgreSQL del paso 3 |
| `CORS_ORIGENES` | `https://adbrand.tu-dominio.pe` (la web del usuario) |
| `JWT_SECRET`, `JWT_HORAS`, `JWT_RENOVACION_DIAS` | Firma y duración de las sesiones (secreto largo y aleatorio) |
| `AI_MOCK`, `AI_BASE_URL`, `AI_CHAT_PATH`, `AI_API_KEY`, `AI_MODEL`, `AI_TIMEOUT_SECONDS` | IA de texto (`AI_MOCK=false` en producción; modelo recomendado: gemini-flash) |
| `AI_IMAGE_MOCK`, `CF_ACCOUNT_ID`, `CF_API_TOKEN`, `CF_IMAGE_MODEL` | Imágenes borrador (Cloudflare, gratis) |
| `AI_IMAGE_API_KEY`, `AI_IMAGE_MODEL`, `AI_IMAGE_RETOUCH_LIMIT`, `AI_IMAGE_TIMEOUT_SECONDS` | Retoques con OpenRouter (de pago) |
| `AI_VIDEO_MODEL`, `AI_VIDEO_COSTO_MAXIMO`, `AI_VIDEO_LIMITE_MES`, `AI_VIDEO_PLAN`, `AI_VIDEO_RESOLUCION`, `AI_VIDEO_DURACION`, `AI_VIDEO_AUDIO` | Video con IA (Premium) |
| `MP_PUBLIC_KEY`, `MP_ACCESS_TOKEN`, `MP_API`, `MP_TIMEOUT_SECONDS` | Mercado Pago (credenciales de **producción** solo cuando se cobre de verdad) |
| `MAIL_MOCK`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`, `MAIL_SMTP_AUTH`, `MAIL_STARTTLS` | Correos (códigos, avisos y alertas al administrador) |
| `FIREBASE_ENABLED`, `FIREBASE_PROJECT_ID`, `FIREBASE_CREDENTIALS` | Notificaciones push y login con Google (ruta al JSON de credenciales, fuera del repo) |
| `NOTIFICACIONES_CRON`, `NOTIFICACIONES_SUSCRIPCIONES_CRON`, `NOTIFICACIONES_ZONA` | Horario de los recordatorios (`America/Lima`) |

### 5.2 Compilar

```bash
cd ~/adbrandAI/adbrand-core-api
./mvnw -q clean package -DskipTests      # genera target/adbrand-core-api-0.0.1-SNAPSHOT.jar
```

### 5.3 Servicio (systemd)

`/etc/systemd/system/adbrand-core.service`:

```ini
[Unit]
Description=AdBrand.AI - Spring Boot (core API)
After=network.target postgresql.service

[Service]
User=adbrand
WorkingDirectory=/home/adbrand/adbrandAI/adbrand-core-api
EnvironmentFile=/home/adbrand/adbrandAI/adbrand-core-api/.env
ExecStart=/usr/bin/java -Xms256m -Xmx768m -jar target/adbrand-core-api-0.0.1-SNAPSHOT.jar
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now adbrand-core
journalctl -u adbrand-core -f     # esperar "Started AdbrandCoreApiApplication" (Flyway crea las tablas)
```

## 6. Backend de administración: Django (`adbrand-admin-api`)

### 6.1 Variables de entorno

`/home/adbrand/adbrandAI/adbrand-admin-api/.env` (`chmod 600`):

| Variable | Para qué |
|---|---|
| `DJANGO_SECRET_KEY` | Clave secreta larga y aleatoria (obligatoria en producción) |
| `DJANGO_DEBUG` | `false` |
| `DJANGO_ALLOWED_HOSTS` | `admin.tu-dominio.pe` |
| `CORS_ORIGENES` | `https://admin.tu-dominio.pe` |
| `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_HOST`, `DB_PORT` | La misma base que Spring (`adbrand`, `localhost`, `5432`) |
| `CORE_API_URL` | `http://localhost:8080` (para el "Estado del servidor") |
| `AI_IMAGE_RETOUCH_LIMIT` | El mismo tope de retoques que Spring |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | Correos de moderación |

### 6.2 Instalar y preparar

```bash
cd ~/adbrandAI/adbrand-admin-api
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt gunicorn
python manage.py collectstatic --noinput      # archivos del admin de Django en staticfiles/
python manage.py check --deploy               # revisa la configuración de seguridad
```

> Spring debe haber arrancado **antes** (paso 5): las tablas las crea Flyway.

### 6.3 Servicio (systemd)

`/etc/systemd/system/adbrand-admin.service`:

```ini
[Unit]
Description=AdBrand.AI - Django (admin API)
After=network.target adbrand-core.service

[Service]
User=adbrand
WorkingDirectory=/home/adbrand/adbrandAI/adbrand-admin-api
EnvironmentFile=/home/adbrand/adbrandAI/adbrand-admin-api/.env
ExecStart=/home/adbrand/adbrandAI/adbrand-admin-api/venv/bin/gunicorn config.wsgi:application --bind 127.0.0.1:8000 --workers 3
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now adbrand-admin
```

## 7. Las dos webs (React + Vite)

Cada web lee la URL de su API de `VITE_API_URL` **al compilar**:

```bash
cd ~/adbrandAI/adbrand-web
npm ci
VITE_API_URL=https://adbrand.tu-dominio.pe/api npm run build     # genera dist/

cd ~/adbrandAI/adbrand-admin-web
npm ci
VITE_API_URL=https://admin.tu-dominio.pe/api npm run build
```

### 7.1 Nginx

`/etc/nginx/sites-available/adbrand`:

```nginx
# Web del usuario + API de Spring Boot
server {
    server_name adbrand.tu-dominio.pe;
    root /home/adbrand/adbrandAI/adbrand-web/dist;
    client_max_body_size 12m;            # fotos del producto y logos

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_read_timeout 200s;          # la IA puede tardar
    }

    location / {
        try_files $uri /index.html;       # rutas de React (SPA)
    }
}

# Web de administración + API de Django
server {
    server_name admin.tu-dominio.pe;
    root /home/adbrand/adbrandAI/adbrand-admin-web/dist;

    location /api/ {
        proxy_pass http://127.0.0.1:8000;
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    location /static/ {
        alias /home/adbrand/adbrandAI/adbrand-admin-api/staticfiles/;
    }

    location / {
        try_files $uri /index.html;
    }
}
```

```bash
sudo ln -s /etc/nginx/sites-available/adbrand /etc/nginx/sites-enabled/
sudo chmod o+x /home/adbrand                      # Nginx necesita leer las carpetas dist/
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d adbrand.tu-dominio.pe -d admin.tu-dominio.pe     # HTTPS gratis (Let's Encrypt)
```

Firewall: solo SSH y web.

```bash
sudo ufw allow OpenSSH && sudo ufw allow 'Nginx Full' && sudo ufw enable
```

## 8. App móvil (Android)

La app toma las URLs al compilar (`apiBaseUrl` y `webUrl` en `adbrand-mobile/app/build.gradle.kts`):

```bash
cd adbrand-mobile
./gradlew assembleRelease -PapiBaseUrl=https://adbrand.tu-dominio.pe/api/ -PwebUrl=https://adbrand.tu-dominio.pe
```

- El APK queda en `app/build/outputs/apk/release/`. Para la Play Store se firma con la llave del equipo (fuera del repo).
- `google-services.json` se copia a `adbrand-mobile/app/` solo en la máquina que compila; **no se sube** al repositorio.

## 9. Comprobar que todo funciona

| Prueba | Resultado esperado |
|---|---|
| Abrir `https://adbrand.tu-dominio.pe` | Landing de AdBrand.AI con candado HTTPS |
| Crear cuenta e iniciar sesión | Llega el código al correo y entra al inicio |
| Abrir `https://admin.tu-dominio.pe` e iniciar sesión | Panel de administración |
| Admin → "Estado del servidor" | Spring y la IA en verde |
| Crear un anuncio | 4 opciones con texto e imagen |
| `journalctl -u adbrand-core -u adbrand-admin --since "10 min ago"` | Sin errores |

## 10. Actualizar a una versión nueva

```bash
sudo -iu adbrand
cd ~/adbrandAI && git pull origin main
cd adbrand-core-api && ./mvnw -q clean package -DskipTests
cd ../adbrand-admin-api && source venv/bin/activate && pip install -r requirements.txt && python manage.py collectstatic --noinput
cd ../adbrand-web && npm ci && VITE_API_URL=https://adbrand.tu-dominio.pe/api npm run build
cd ../adbrand-admin-web && npm ci && VITE_API_URL=https://admin.tu-dominio.pe/api npm run build
exit
sudo systemctl restart adbrand-core adbrand-admin     # Flyway aplica las migraciones nuevas al arrancar
```

## 11. Respaldos

Copia diaria de la base (por ejemplo con `cron` a las 3:00 a. m.):

```bash
0 3 * * * pg_dump -U adbrand -h localhost adbrand | gzip > /home/adbrand/respaldos/adbrand-$(date +\%F).sql.gz
```

Guarda los respaldos también fuera del servidor y prueba restaurarlos de vez en cuando (`gunzip -c archivo.sql.gz | psql ...`).

## 12. Lista de seguridad antes de abrir al público

- [ ] `DJANGO_DEBUG=false`, `DJANGO_SECRET_KEY` y `JWT_SECRET` propios, largos y distintos.
- [ ] `.env` con permisos `600` y fuera de Git.
- [ ] HTTPS activo (Certbot) y renovación automática (`sudo certbot renew --dry-run`).
- [ ] PostgreSQL y los puertos 8080/8000 cerrados al exterior (solo Nginx en 80/443).
- [ ] `AI_MOCK=false`, `AI_IMAGE_MOCK=false` y `MAIL_MOCK=false` solo cuando las llaves reales estén configuradas.
- [ ] Mercado Pago con credenciales de producción solo cuando se vaya a cobrar de verdad.
- [ ] Respaldos diarios funcionando.
