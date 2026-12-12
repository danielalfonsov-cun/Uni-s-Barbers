# Guía del equipo — Uni's Barbers

> Resumen de todo lo que hay hoy en el repositorio, explicado en español sencillo.
> Detalle técnico de cada ruta: [`api-contract.md`](api-contract.md) · Colores: [`tema-visual.md`](tema-visual.md) · Decisiones: [`adrs/`](adrs/).

---

## 1. Panorama

El sistema es una **app para agendar citas en una barbería**. Tiene **un solo servidor** (el backend) y **tres clientes** que hablan con él por internet usando JSON:

| Pieza | Tecnología | Quién | Qué hace |
| :--- | :--- | :--- | :--- |
| **Backend (API REST)** | Python 3.11+, FastAPI | Daniel | Recibe las peticiones, aplica las reglas del negocio y guarda en la base de datos. |
| **Base de datos** | SQLite (un archivo: `backend/barberia.db`) | Daniel | Tablas `usuarios`, `barberos`, `servicios`, `citas`. Se crea sola con `database/schema.sql`. |
| **Sitio web** | Kotlin/JS (Compose HTML) | Santiago | Clientes: catálogo, agendar, mis citas. Admin: agenda del día y gestión de barberos/servicios. |
| **App móvil (`.apk`)** | Kotlin, Android | Brian | Cliente: ver catálogo, agendar y ver/cancelar sus citas. |
| **Escritorio (`.jar`)** | Java 17+, Swing | Jonathan | Recepción (admin): agenda diaria, cambiar estados, cita presencial. |
| **Tema compartido** | Kotlin Multiplatform (`shared/theme`) | Santiago | Una sola paleta de colores para web, APK y escritorio. |

**Arquitectura** (ver [ADR-001](adrs/ADR-001-estilo-hibrido-cliente-servidor-capas.md)): *Cliente-Servidor* (tres clientes, un servidor) + *3 capas* dentro del backend (presentación → dominio → repositorio). Los clientes **nunca** tocan la base de datos: solo hablan con la API.

```mermaid
flowchart LR
    subgraph Clientes
        W["Sitio web<br/>Kotlin/JS<br/>localhost:8080"]
        M["App móvil<br/>Kotlin Android (.apk)"]
        D["Escritorio<br/>Java Swing (.jar)"]
    end
    T[["shared/theme<br/>paleta de colores"]]
    subgraph Backend["Backend FastAPI (127.0.0.1:8000)"]
        P["presentacion/<br/>rutas HTTP + token"]
        DO["dominio/<br/>reglas de negocio"]
        R["repositorio/<br/>SQL"]
    end
    DB[("SQLite<br/>barberia.db")]

    W -- "HTTP + JSON<br/>Bearer token" --> P
    M -- "HTTP + JSON<br/>Bearer token" --> P
    D -- "HTTP + JSON<br/>Bearer token" --> P
    P --> DO --> R --> DB
    T -. colores .-> W
    T -. colores .-> M
    T -. colores .-> D
```

**Roles de usuario:**
- **CLIENTE**: se registra solo, agenda para sí mismo, ve y cancela **sus** citas.
- **ADMIN** (recepción): ve **todas** las citas, cambia estados, crea/edita barberos y servicios.

**Usuarios demo** (vienen en `database/schema.sql`):

| Rol | Correo | Clave |
| :--- | :--- | :--- |
| ADMIN | `admin@barberia.com` | `admin123` |
| CLIENTE | `cliente@barberia.com` | `cliente123` |

---

## 2. Qué hay en cada carpeta

```
Uni-s-Barbers/
├── backend/            Servidor API (Python)          → Daniel
│   ├── main.py           arranca FastAPI y "conecta" las capas (inyección de dependencias)
│   ├── presentacion/     rutas HTTP (routes.py), formatos JSON (schemas.py), revisa el token
│   ├── dominio/          reglas del negocio (servicios.py), entidades, interfaces, seguridad (token y hash)
│   ├── repositorio/      SQL contra SQLite (sqlite_repos.py), conexión e inicialización (db.py)
│   ├── tests/            pruebas PyTest (TDD)
│   └── requirements.txt  librerías de Python
├── database/
│   └── schema.sql        tablas + datos semilla (barberos, servicios, usuarios demo)
├── web/                Sitio web (Kotlin/JS)           → Santiago
│   └── src/jsMain/kotlin/com/unisbarbers/web/
│       ├── api/          llamadas HTTP al backend (AuthApi, CatalogoApi, CitasApi)
│       ├── sesion/       guarda el usuario y el token en localStorage
│       ├── login/, registro/   lógica de entrar y registrarse
│       ├── navegacion/   qué menú ve cada rol
│       ├── catalogo/, citas/, gestion/   "controladores": estado de cada pantalla, sin HTML
│       ├── comun/        mensajes, validaciones, formatos, calendario
│       └── ui/           pantallas (solo dibujan el estado): login, catálogo, agendar, mis citas, agenda, gestión, modales
│   └── src/jsTest/       pruebas kotlin.test (TDD)
├── shared/theme/       Paleta de colores compartida (Kotlin Multiplatform) → Santiago
│   └── TemaBarberia.kt   los colores; las pruebas verifican el contraste (WCAG AA)
├── mobile/             App Android (.apk)              → Brian
├── desktop/            App de escritorio (.jar)        → Jonathan
├── releases/           aquí van el .jar y el .apk finales para la entrega
├── docs/
│   ├── api-contract.md   contrato de la API (rutas, JSON, errores) ← leer antes de programar
│   ├── tema-visual.md    tabla de colores
│   ├── adrs/             decisiones de arquitectura (ADR-001 a ADR-004)
│   └── diagramas/        diagramas UML 4+1 (pendientes, ver sección 6)
├── build.gradle.kts, settings.gradle.kts, gradlew   build de Gradle para web y tema
└── render.yaml         configuración para publicar el backend en Render (nube)
```

**Por qué el backend está en 3 capas:** cada capa tiene un solo trabajo. Las reglas (dominio) no saben si los datos vienen de SQLite o de otra cosa: dependen de *interfaces* (`dominio/interfaces.py`). Por eso las pruebas pueden usar repositorios falsos y probar las reglas sin base de datos (SOLID, principio D).

**La web sigue la misma idea:** `api/` habla con el servidor, los *controladores* deciden qué mostrar y `ui/` solo pinta. Por eso las pruebas de la web prueban los controladores con un servidor falso.

---

## 3. Cómo viaja una petición de punta a punta

### 3.1 Login

```mermaid
sequenceDiagram
    actor U as Usuario
    participant UI as Web: PantallaLogin
    participant C as ControladorLogin
    participant A as AuthApi / ClienteHttp
    participant R as Backend: routes.py
    participant S as AuthService (dominio)
    participant Repo as SqliteUsuarioRepository
    participant DB as SQLite

    U->>UI: escribe correo y clave, clic "Ingresar"
    UI->>C: ingresar()
    C->>C: ValidadorLogin (correo válido, clave no vacía)
    C->>A: login(email, password)
    A->>R: POST /api/v1/auth/login {email, password}
    R->>S: autenticar(email, password)
    S->>Repo: buscar_por_email(email)
    Repo->>DB: SELECT ... FROM usuarios WHERE email = ?
    DB-->>Repo: fila del usuario
    Repo-->>S: Usuario
    S->>S: compara hash SHA-256 de la clave
    S-->>R: Usuario válido
    R->>R: TokenService.generar_token (firma HMAC-SHA256, dura 24 h)
    R-->>A: 200 {usuario_id, nombre, email, rol, token}
    A-->>C: Sesion
    C->>C: RepositorioSesion guarda sesión en localStorage
    C-->>UI: estado "conectado" con rol
    UI-->>U: menú según rol (CLIENTE: catálogo / ADMIN: agenda)
```

Paso a paso:
1. **Pantalla** (`ui/PantallaLogin.kt`): el usuario escribe y da clic. La pantalla solo avisa al controlador.
2. **Controlador** (`login/ControladorLogin.kt`): valida el formato (sin ir al servidor) y llama a `AuthApi`.
3. **API web** (`api/AuthApi.kt` → `api/ClienteHttp.kt`): hace `fetch` con `POST /api/v1/auth/login` y el JSON.
4. **Backend, presentación** (`presentacion/routes.py`, función `login`): recibe el JSON, lo valida con `schemas.py` y llama al dominio.
5. **Dominio** (`dominio/servicios.py`, `AuthService.autenticar`): pide el usuario al repositorio y compara el hash de la clave. Si no coincide, lanza un error que la presentación convierte en **401**.
6. **Repositorio** (`repositorio/sqlite_repos.py`): ejecuta el `SELECT` en SQLite.
7. **De vuelta**: la presentación crea el **token** (`dominio/seguridad.py`) y responde `200` con el JSON. La web guarda la sesión en `localStorage` (`sesion/RepositorioSesion.kt`) y muestra el menú del rol (`navegacion/Navegacion.kt`).

### 3.2 Agendar una cita

```mermaid
sequenceDiagram
    actor U as Cliente
    participant UI as Web: PantallaAgendar
    participant C as ControladorAgendar
    participant A as CitasApi
    participant R as Backend: routes.py
    participant D as GeneradorDisponibilidadService
    participant G as AgendamientoService
    participant DB as SQLite

    U->>UI: elige servicio, barbero y fecha
    UI->>C: elegirFecha(fecha)
    C->>A: disponibilidad(barbero, fecha)
    A->>R: GET /api/v1/disponibilidad?barbero_id=1&fecha=2026-12-18
    R->>D: obtener_horas_disponibles
    D->>DB: horas ocupadas de ese barbero ese día
    D-->>R: horas libres (09:00–17:00 menos ocupadas y, si es hoy, menos las que ya pasaron)
    R-->>UI: 200 {horas_disponibles: [...]} → se pintan como chips
    U->>UI: elige hora, escribe nombre y teléfono, "Confirmar"
    UI->>C: confirmar()
    C->>A: crear(cita, token)
    A->>R: POST /api/v1/citas + Authorization: Bearer <token>
    R->>R: requerir_usuario: verifica firma y vencimiento del token
    R->>G: generar_cita(..., usuario_id del token)
    G->>G: reglas: campos llenos, fecha no pasada, hora en horario, barbero activo, servicio existe
    G->>DB: ¿ya hay cita activa del barbero a esa hora?
    alt hora libre
        G->>DB: INSERT INTO citas (... estado PENDIENTE)
        R-->>UI: 201 {cita completa}
        UI-->>U: pantalla "¡Cita agendada!"
    else otra persona la tomó primero
        R-->>UI: 409 {detail: "El barbero ya tiene una cita activa..."}
        C->>A: vuelve a pedir las horas libres
        UI-->>U: aviso "Esa hora ya fue tomada" + horas actualizadas
    end
```

Puntos clave para la sustentación:
- **Las horas libres siempre las calcula el backend**, no el cliente. Así web, APK y escritorio muestran lo mismo.
- **Doble protección contra citas duplicadas**: el dominio revisa `existe_cita_activa` y además la base tiene un índice único (`idx_citas_barbero_slot_activo`) para un mismo barbero, fecha y hora (las canceladas no cuentan).
- **La cita queda ligada al usuario del token** (`usuario_id`). Por eso "Mis citas" solo muestra las propias.
- **Hora de Colombia (UTC−5)**: el backend usa `America/Bogota` aunque el servidor esté en otra zona.

---

## 4. Guía para Brian (APK) y Jonathan (escritorio)

### 4.1 De qué rama partir

Hoy **`main` todavía no tiene lo último**: la web, el tema compartido y tres cambios del backend (citas ligadas al usuario, token obligatorio en citas, editar barberos) están en la rama **`Santiago`**, a la espera de un Pull Request que debe aprobar Daniel.

**Lo ideal (cuando Daniel haga el merge a `main`):**
```bash
git checkout Brian            # o Jonathan
git pull origin main          # trae lo aprobado
git push origin Brian         # sube tu rama actualizada
```

**Mientras tanto, si necesitan ya el backend nuevo y el tema:**
```bash
git checkout Brian            # o Jonathan
git fetch origin
git merge origin/Santiago     # trae web + tema + backend nuevo a tu rama
git push origin Brian
```
> Si `git merge` muestra **conflictos**, no los resuelvan a ciegas: avísenle al equipo. Cuando luego Daniel fusione `Santiago` en `main`, esos mismos commits no se duplican.

Si aún no tienen el repositorio:
```bash
git clone https://github.com/danielalfonsov-cun/Uni-s-Barbers.git
cd Uni-s-Barbers
git checkout Brian            # o Jonathan
```

### 4.2 URL base del backend

| Desde dónde | URL base |
| :--- | :--- |
| El mismo PC (escritorio, web) | `http://127.0.0.1:8000/api/v1` |
| Emulador de Android | `http://10.0.2.2:8000/api/v1` (10.0.2.2 = "el PC" visto desde el emulador) |
| Celular físico en la misma Wi-Fi | `http://<IP-del-PC>:8000/api/v1` (ej. `http://192.168.1.50:8000/api/v1`, ver 4.6) |
| Documentación interactiva | `http://127.0.0.1:8000/docs` (botón **Authorize** para probar con token) |

### 4.3 Endpoints que necesitan

| Para qué | Método y ruta | Token | Brian (cliente) | Jonathan (admin) |
| :--- | :--- | :--- | :---: | :---: |
| Iniciar sesión | `POST /auth/login` | No | ✔ | ✔ |
| Registrarse (solo clientes) | `POST /auth/register` | No | ✔ | |
| Servicios | `GET /servicios` | No | ✔ | ✔ |
| Barberos activos | `GET /barberos` | No | ✔ | ✔ |
| Horas libres | `GET /disponibilidad?barbero_id=&fecha=` | No | ✔ | ✔ |
| Crear cita | `POST /citas` | **Sí** | ✔ | ✔ (cita presencial) |
| Listar citas | `GET /citas?fecha=` | **Sí** | ✔ (solo las suyas) | ✔ (todas) |
| Cambiar estado | `PATCH /citas/{id}/estado` | **Sí** | ✔ (solo a `CANCELADA`) | ✔ |
| Resumen del día | `GET /citas/resumen?fecha=` | **Sí, ADMIN** | | ✔ |
| Crear/editar barberos y servicios | `POST`/`PUT`/`PATCH` en `/barberos`, `/servicios` | **Sí, ADMIN** | | opcional |

Todos los JSON, campos y errores están en [`api-contract.md`](api-contract.md).

### 4.4 Login, guardar el token y mandarlo como Bearer

**1. Login** — `POST http://127.0.0.1:8000/api/v1/auth/login`
```json
{ "email": "cliente@barberia.com", "password": "cliente123" }
```
Respuesta `200 OK`:
```json
{
  "usuario_id": 2,
  "nombre": "Juan Pérez (Cliente)",
  "email": "cliente@barberia.com",
  "rol": "CLIENTE",
  "token": "eyJ1c3VhcmlvX2lkIjoy...firma"
}
```
Si la clave está mal: `401` con `{"detail": "Credenciales inválidas"}`.

**2. Guardar el token**: guárdenlo junto con el `rol` y el `nombre`. El token dura **24 horas**.
- Android: `SharedPreferences` (o DataStore).
- Swing: una variable en memoria (por ejemplo, una clase `Sesion` con campos estáticos) basta, porque el admin inicia sesión cada vez que abre el programa.

**3. Mandarlo** en cada ruta marcada con token, en el encabezado:
```http
Authorization: Bearer eyJ1c3VhcmlvX2lkIjoy...firma
```

**Ejemplo: crear una cita** — `POST /api/v1/citas` (con el encabezado de arriba)
```json
{
  "cliente_nombre": "Juan Pérez",
  "cliente_telefono": "3001234567",
  "barbero_id": 1,
  "servicio_id": 2,
  "fecha": "2026-12-18",
  "hora": "10:00"
}
```
Respuesta `201 Created`:
```json
{
  "id": 7, "cliente_nombre": "Juan Pérez", "cliente_telefono": "3001234567",
  "barbero_id": 1, "barbero_nombre": "Carlos Mendoza",
  "servicio_id": 2, "servicio_nombre": "Corte Fade + Perfilado", "servicio_precio": 32000,
  "fecha": "2026-12-18", "hora": "10:00", "estado": "PENDIENTE", "usuario_id": 2
}
```

**Ejemplo: cancelar** — `PATCH /api/v1/citas/7/estado` con `{ "estado": "CANCELADA" }` → `200` con la cita actualizada.

**Android (Kotlin + Retrofit):**
```kotlin
interface BarberiaApi {
    @POST("auth/login")
    suspend fun login(@Body datos: LoginRequest): LoginResponse

    @GET("disponibilidad")
    suspend fun disponibilidad(@Query("barbero_id") barberoId: Int, @Query("fecha") fecha: String): Disponibilidad

    @POST("citas")
    suspend fun crearCita(@Header("Authorization") bearer: String, @Body cita: NuevaCita): Cita

    @GET("citas")
    suspend fun misCitas(@Header("Authorization") bearer: String): List<Cita>
}

val api = Retrofit.Builder()
    .baseUrl("http://10.0.2.2:8000/api/v1/")          // termina en "/"
    .addConverterFactory(GsonConverterFactory.create())
    .build()
    .create(BarberiaApi::class.java)

// después del login
val sesion = api.login(LoginRequest("cliente@barberia.com", "cliente123"))
prefs.edit().putString("token", sesion.token).putString("rol", sesion.rol).apply()

// en cada llamada protegida
val token = prefs.getString("token", null)
val citas = api.misCitas("Bearer $token")
```
Recuerden en `AndroidManifest.xml`: `<uses-permission android:name="android.permission.INTERNET"/>` y `android:usesCleartextTraffic="true"` (el backend local usa `http`, no `https`).

**Escritorio (Java 17 + HttpClient + Gson):**
```java
HttpClient http = HttpClient.newHttpClient();
Gson gson = new Gson();
String base = "http://127.0.0.1:8000/api/v1";

// login
String cuerpo = gson.toJson(Map.of("email", "admin@barberia.com", "password", "admin123"));
HttpRequest login = HttpRequest.newBuilder(URI.create(base + "/auth/login"))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
        .build();
HttpResponse<String> r = http.send(login, HttpResponse.BodyHandlers.ofString());
if (r.statusCode() != 200) { /* mostrar "Correo o clave incorrectos" */ }
String token = gson.fromJson(r.body(), JsonObject.class).get("token").getAsString();

// agenda del día (con token)
HttpRequest agenda = HttpRequest.newBuilder(URI.create(base + "/citas?fecha=2026-12-18"))
        .header("Authorization", "Bearer " + token)
        .GET()
        .build();
String citasJson = http.send(agenda, HttpResponse.BodyHandlers.ofString()).body();
```
> Las llamadas HTTP en Swing van fuera del hilo de la interfaz (por ejemplo con `SwingWorker`) para que la ventana no se congele.

### 4.5 Cómo usar la paleta de `shared/theme`

La fuente única de colores es `TemaBarberia.kt`. La tabla completa está en [`tema-visual.md`](tema-visual.md). Lo principal:

| Rol | Fondo | Texto | Uso |
| :--- | :--- | :--- | :--- |
| `primario` | `#8E1B1B` (rojo) | `#FFFFFF` | Botones principales, barra superior |
| `secundario` | `#C9A227` (latón) | `#1C1B1F` | Detalles destacados |
| `acento` | `#1F3A5F` (azul) | `#FFFFFF` | Enlaces, acciones secundarias |
| `fondo` | `#F8F4EC` (crema) | `#1C1B1F` | Fondo de pantallas |
| `superficie` | `#FFFFFF` | `#1C1B1F` | Tarjetas, formularios |
| `error` / `exito` | `#B3261E` / `#1E6B3A` | `#FFFFFF` | Mensajes |

Estados de cita: `TemaBarberia.colorDeEstado("PENDIENTE")` devuelve el par fondo/texto de la etiqueta.

**Generar la librería (JAR) del tema** (desde la raíz del repo, requiere JDK 17+):
```powershell
.\gradlew :shared:theme:jvmJar
# queda en shared/theme/build/libs/theme-jvm-1.0.0.jar
```

**Android (Brian):** copiar el JAR a `mobile/app/libs/` y en `app/build.gradle.kts`:
```kotlin
dependencies {
    implementation(files("libs/theme-jvm-1.0.0.jar"))
}
```
```kotlin
import androidx.compose.ui.graphics.Color
import com.unisbarbers.theme.TemaBarberia

val Primario     = Color(TemaBarberia.primario.fondo.argb)
val TextoPrimario = Color(TemaBarberia.primario.texto.argb)
val Fondo        = Color(TemaBarberia.fondo.fondo.argb)

// Compose Material 3
val esquema = lightColorScheme(
    primary = Primario, onPrimary = TextoPrimario,
    secondary = Color(TemaBarberia.secundario.fondo.argb),
    background = Fondo, surface = Color(TemaBarberia.superficie.fondo.argb),
    error = Color(TemaBarberia.error.fondo.argb),
)

// Con vistas XML (sin Compose)
boton.setBackgroundColor(TemaBarberia.primario.fondo.argb)
boton.setTextColor(TemaBarberia.primario.texto.argb)
```

**Java Swing (Jonathan):** el JAR está hecho en Kotlin, así que además necesita la librería estándar de Kotlin. En el `pom.xml`:
```xml
<dependency>
  <groupId>com.unisbarbers</groupId>
  <artifactId>theme-jvm</artifactId>
  <version>1.0.0</version>
</dependency>
<dependency>
  <groupId>org.jetbrains.kotlin</groupId>
  <artifactId>kotlin-stdlib</artifactId>
  <version>2.5.0</version>
</dependency>
```
Instalar el JAR del tema en el Maven local (una vez, y cada vez que cambie un color):
```powershell
mvn install:install-file -Dfile=..\shared\theme\build\libs\theme-jvm-1.0.0.jar -DgroupId=com.unisbarbers -DartifactId=theme-jvm -Dversion=1.0.0 -Dpackaging=jar
```
```java
import com.unisbarbers.theme.ParColor;
import com.unisbarbers.theme.TemaBarberia;
import java.awt.Color;

Color primario      = new Color(TemaBarberia.primario.getFondo().getArgb(), true);
Color textoPrimario = new Color(TemaBarberia.primario.getTexto().getArgb(), true);
Color fondo         = new Color(TemaBarberia.fondo.getFondo().getArgb(), true);

JButton guardar = new JButton("Guardar");
guardar.setBackground(primario);
guardar.setForeground(textoPrimario);
guardar.setOpaque(true);
guardar.setBorderPainted(false);
ventana.getContentPane().setBackground(fondo);

// etiqueta de estado de una cita
ParColor estado = TemaBarberia.colorDeEstado("CONFIRMADA");
etiqueta.setOpaque(true);
etiqueta.setBackground(new Color(estado.getFondo().getArgb(), true));
etiqueta.setForeground(new Color(estado.getTexto().getArgb(), true));
```
Con `maven-shade-plugin` el `.jar` final ya incluye el tema y `kotlin-stdlib`.

> **Regla:** no copien códigos hex sueltos en el código. Si un color debe cambiar, se cambia en `TemaBarberia.kt`, se corren las pruebas (que revisan el contraste) y se vuelve a generar el JAR.

### 4.6 Errores comunes

| Error | Qué significa | Qué hacer |
| :--- | :--- | :--- |
| **401** `"Se requiere token Bearer de autenticación."` | No mandaron el encabezado `Authorization`. | Agregar `Authorization: Bearer <token>`. Ojo: es `Bearer` + **un espacio** + token. |
| **401** con token | El token venció (24 h), está mal copiado o el backend se reinició con otra `API_SECRET_KEY`. | Volver a la pantalla de login y pedir un token nuevo. |
| **401** `"Credenciales inválidas"` | Correo o clave incorrectos en el login. | Mostrar "Correo o clave incorrectos". |
| **403** | El token es de CLIENTE y la ruta es de ADMIN, o un cliente intenta un estado distinto de `CANCELADA`. | Revisar con qué usuario se entró. |
| **404** en `PATCH /citas/{id}` | La cita no existe **o es de otro cliente**. | Normal para un cliente: solo ve las suyas. |
| **409** al crear cita | Otro usuario tomó esa hora un momento antes. | Mostrar "Esa hora ya fue tomada", volver a pedir `GET /disponibilidad` y dejar elegir otra. |
| **409** al registrarse | El correo ya está registrado. | Mostrar "Ese correo ya tiene cuenta". |
| **400** | Datos inválidos: fecha pasada, hora fuera de 09:00–17:00, campos vacíos, formato de fecha distinto a `YYYY-MM-DD`. | Mostrar el `detail` que manda el backend. |
| **`localhost` no conecta desde el celular** | En el celular, `localhost` es **el propio celular**, no el PC. | Emulador: `10.0.2.2`. Celular físico: la IP del PC (`ipconfig` → "Dirección IPv4"), misma Wi-Fi, y el backend con `--host 0.0.0.0`. |
| **Celular físico sigue sin conectar** | El Firewall de Windows bloquea el puerto 8000. | Permitir Python/uvicorn cuando Windows lo pregunte (**pide permiso de administrador**). |
| **`CLEARTEXT communication not permitted`** (Android) | Android bloquea `http://` por defecto. | `android:usesCleartextTraffic="true"` en el manifest. |
| **"database is locked"** | DB Browser tiene cambios sin guardar en `barberia.db`. | En DB Browser: **Escribir cambios** (Ctrl+S) o **Descartar cambios**. |

Todas las respuestas de error tienen la forma `{"detail": "mensaje"}`: pueden mostrar ese texto al usuario.

---

## 5. Cómo levantar todo en un PC nuevo

### 5.1 Instalar (una sola vez)

| Programa | Para qué | Nota |
| :--- | :--- | :--- |
| **Git** | clonar y subir cambios | — |
| **Python 3.11 o superior** | backend | Marcar "Add Python to PATH" al instalar. |
| **JDK 17 o superior** (ej. Temurin 21) | web, tema y escritorio | Gradle **no** hay que instalarlo: viene `gradlew`. |
| **DB Browser for SQLite** | ver y editar la base | Opcional. |
| Android Studio (Brian) / Maven + IDE (Jonathan) | APK / JAR | — |

```bash
git clone https://github.com/danielalfonsov-cun/Uni-s-Barbers.git
cd Uni-s-Barbers
git checkout <tu-rama>
```

### 5.2 Backend
```powershell
cd backend
python -m venv .venv
.venv\Scripts\activate              # en Git Bash: source .venv/Scripts/activate
pip install -r requirements.txt
uvicorn main:app --reload --host 0.0.0.0 --port 8000
```
- Comprobar: http://127.0.0.1:8000/api/v1/health debe responder `{"status":"ok", ...}`.
- Documentación interactiva: http://127.0.0.1:8000/docs
- La base `backend/barberia.db` **se crea sola** la primera vez, con los datos semilla.
- Si PowerShell no deja activar el entorno ("ejecución de scripts deshabilitada"): `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` (no pide administrador).

### 5.3 Web (en otra terminal, desde la raíz del repo)
```powershell
.\gradlew :web:jsBrowserDevelopmentRun --continuous
```
- La primera vez descarga dependencias (puede tardar unos minutos).
- Abrir http://localhost:8080 (con el backend ya encendido).
- `--continuous` recompila solo cuando se guarda un archivo.

### 5.4 Pruebas
```powershell
# Backend (desde backend/, con el entorno activado)
pytest -v                                   # 35 pruebas

# Web y tema (desde la raíz)
.\gradlew :shared:theme:allTests :web:jsNodeTest   # 43 del tema + 112 de la web
```

### 5.5 DB Browser for SQLite
1. Abrir DB Browser → **Abrir base de datos** → `backend/barberia.db`.
2. Pestaña **Navegar datos** (*Browse Data*) → elegir la tabla (`citas`, `barberos`...).
3. DB Browser **no se actualiza solo**: pulsar **F5** para ver lo que hizo la web o la app.
4. Para editar: cambiar la celda y pulsar **Escribir cambios** (Ctrl+S) **enseguida**. Mientras haya cambios sin guardar, la base queda bloqueada y el backend falla con "database is locked".
5. **Descartar cambios** deshace lo no guardado y libera el bloqueo.
6. No editar `password_hash` a mano (es un hash SHA-256, no la clave).
7. Para volver a empezar desde cero: apagar el backend, borrar `backend/barberia.db` y volver a encenderlo (se recrea con los datos semilla).

---

## 6. Qué falta para la entrega (según la rúbrica)

> Condición obligatoria: si el sistema completo no está en el repositorio **y enlazado en el Capítulo 2** del documento, la nota es **0.0**.

| Criterio (peso) | Qué se pide | Estado | Responsable |
| :--- | :--- | :--- | :--- |
| Trabajo colaborativo (40%) | Commits de **todos** en el repo, roles en el documento, todos con **cámara** en el video. | Hay commits de Daniel y Santiago; faltan los de Brian y Jonathan. | Todos |
| Cap. 1 Anteproyecto + norma IEEE (10%) | Introducción, objetivo (qué/cómo/cuándo/dónde), justificación con **3 citas de la biblioteca CUN**, contextualización. | Pendiente. Falta también la **plantilla IEEE** (no está en el material). | Santiago |
| Cap. 2.1 Modelo arquitectónico (10%) | Modelo 4+1 de Kruchten, justificado. | ADR-002 escrito; falta redactarlo en el documento. | Daniel |
| Cap. 2.2 Tipo de arquitectura (10%) | Cliente-Servidor + 3 capas, ventajas y *trade-offs*. | ADR-001 escrito; falta redactarlo en el documento. | Daniel |
| Cap. 2.3 Estructura y relación modular (10%) | Diagramas UML 4+1: clases, componentes, secuencia, despliegue, casos de uso. | `docs/diagramas/` está **vacía**. Esta guía tiene dos diagramas de secuencia que pueden servir de base. | Jonathan |
| Cap. 2.4 Código + enlaces (parte del 10%) | Síntesis del código de los 3 entornos con fragmentos, **enlace al repo** y **enlace al video**. | Pendiente. | Brian (con aportes de cada uno sobre su entorno) |
| Cap. 3 Conclusiones (parte del 10%) | Estado final, ventajas/retos, importancia profesional. | Pendiente. | Brian |
| Sistema completo (10%) | Web, escritorio y móvil funcionando. | **Backend y web listos.** Faltan la **APK** (Brian) y el **.jar** (Jonathan), y copiarlos a `releases/`. | Brian, Jonathan |
| Video ≤ 5 min | Todos con cámara: modelo, arquitectura, relación modular y demo de los 3 entornos. | Pendiente. Reparto propuesto: Daniel 0:00–1:15, Santiago 1:15–2:30 (web), Jonathan 2:30–3:45 (escritorio), Brian 3:45–5:00 (APK + conclusiones). | Brian edita; todos graban |
| README / guía de instalación | Instrucciones para instalar y ejecutar. | README principal + `web/README.md` + esta guía. Falta actualizar el README cuando estén la APK y el .jar. | Jonathan |
| Merge a `main` | Que `main` tenga todo lo entregable. | La rama `Santiago` espera Pull Request. | Santiago abre el PR, Daniel lo aprueba |

**Orden sugerido:** (1) PR de `Santiago` a `main` → (2) Brian y Jonathan actualizan su rama y conectan APK/escritorio → (3) diagramas 4+1 → (4) documento IEEE completo → (5) `.apk` y `.jar` en `releases/` → (6) grabar el video → (7) enlaces en el Capítulo 2 y entrega.
