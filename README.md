# Sistema de Reportes de Notas y Notificación Académica por Telegram

EPIS · UPT — Microservicios · Arquitectura Hexagonal · Spring Boot · MySQL · Docker · SonarQube · GitHub Actions · IA · Telegram

El docente publica una nota; el sistema busca la matrícula del estudiante, genera una recomendación de estudio con IA,
se la envía por Telegram y deja el historial y la trazabilidad de todo el proceso.

**Evidencias (capturas, enlaces y guía de demostración): [docs/EVIDENCIAS.md](docs/EVIDENCIAS.md)**

## Arquitectura

```
Cliente Web / Postman ──► API Gateway :8080 (Spring Cloud Gateway · OAuth2 Resource Server JWT · Swagger agregado)
                              │
   ┌──────────────┬───────────┼───────────────┬──────────────────┬─────────────┬──────────────┐
 Usuarios y     Estudiantes  Reportes de    Notificaciones     IA Académica  Auditoría e
 Autenticación  y Matrícula  Notas          Telegram                         Historial
   :8081          :8082        :8083          :8084              :8085         :8086
      └──────── academica_db ───────┘     └──────────── notificaciones_db ───────────┘      (MySQL)
                                   RabbitMQ (opcional): Reportes ──evento──► Notificaciones

GitHub ──► GitHub Actions: pruebas ─► SonarQube (Quality Gate) ─► 7 imágenes Docker en GHCR ─► despliegue por SSH
```

| Módulo | Responsabilidad | Base de datos |
|---|---|---|
| `common` | Emisión y validación de JWT (OAuth2 Resource Server, HS256), roles, seguridad por método, manejo de errores, cliente de auditoría | — |
| `usuarios-service` | Login, usuarios y roles | `academica_db` |
| `estudiantes-service` | Estudiantes, cursos, secciones y matrículas | `academica_db` |
| `reportes-service` | Evaluaciones con peso, publicación y corrección de notas, reportes con promedio ponderado (pasos 1–3 del flujo) | `academica_db` |
| `notificaciones-service` | Vínculo con Telegram, envío e historial (pasos 4–6) | `notificaciones_db` |
| `ia-service` | Recomendación breve, resumen del desempeño y sugerencia de refuerzo | `notificaciones_db` |
| `auditoria-service` | Registro de acciones y consulta de trazabilidad | `notificaciones_db` |
| `api-gateway` | Enrutamiento, OAuth2 Resource Server (valida el JWT en el borde), Swagger único y cliente web (`/`) | — |

### Arquitectura hexagonal (cada microservicio)

```
domain/                      modelo y reglas de negocio puras (sin Spring)
application/port/in          casos de uso (puertos de entrada)
application/port/out         lo que el núcleo necesita del exterior (puertos de salida)
application/service          implementación de los casos de uso (sin anotaciones de framework)
infrastructure/adapter/in    REST (controladores) y mensajería (listener RabbitMQ)
infrastructure/adapter/out   JPA/MySQL, clientes HTTP, Telegram, OpenAI, RabbitMQ
infrastructure/config        ensamblado de beans
```

## Roles

| Rol | Puede |
|---|---|
| **Estudiante** | Ver su reporte de notas, sus recomendaciones y sus notificaciones; vincular su propio Telegram con un código y el bot |
| **Docente** | Definir las evaluaciones (con peso) de **sus** secciones, publicar y corregir notas en ellas, ver las notas y la lista de alumnos de sus secciones y el reporte de **sus** alumnos |
| **Administrador** | Supervisar todo desde el **Panel administrativo**; gestionar usuarios (crear, editar rol y código, restablecer contraseña, activar/desactivar y eliminar), estudiantes, cursos, secciones y matrículas; ver vínculos, historial de envíos y auditoría |

Los tres roles cambian su propia contraseña en **Mi cuenta** (`PUT /api/auth/password`, pidiendo la actual).

El docente solo ve a **sus** alumnos: en *Mis alumnos* elige una de sus secciones y ve a los matriculados
(`GET /api/secciones/{id}/estudiantes`), con un botón para abrir el reporte de cada uno; al publicar una nota elige al
estudiante de esa misma lista. El reporte de un estudiante (`GET /api/reportes/estudiantes/{codigo}`) se le muestra solo
si está matriculado en alguna de sus secciones (si no, 403) y únicamente con los cursos que él dicta. El padrón completo
de estudiantes, el historial de avisos y las recomendaciones de IA de un estudiante quedan para el administrador y el
propio estudiante. El administrador ve todas las secciones (pestaña *Alumnos*) y el reporte completo.

El **Panel administrativo** es la primera pestaña del administrador. Cada microservicio expone sus totales
(`GET /api/{academico,reportes,notificaciones,ia,auditoria}/resumen`, solo Administrador) y el panel los pide por
separado: si uno está caído, su tarjeta dice "MS … no disponible" y el resto se muestra igual. Incluye:

- **Totales**: usuarios por rol y activos, estudiantes y matrículas, cursos y secciones, notas publicadas (corregidas,
  % de aprobación), notificaciones por estado, vínculos de Telegram activos, recomendaciones de IA por origen y
  eventos de auditoría (y los de las últimas 24 h).
- **Por atender**: secciones cuyo docente está inactivo o no tiene cuenta, estudiantes sin cuenta para ingresar,
  estudiantes sin Telegram activo y envíos fallidos, cada uno con un botón a la pestaña donde se resuelve.
- **Últimos envíos** y **actividad reciente** (auditoría).

Se actualiza solo cada 30 s mientras está a la vista, o con el botón *Actualizar*. En *Académico*, al registrar un
estudiante o crear un curso o una sección las listas se actualizan sin recargar la página.
`SERVICIO` es un rol interno (solo llamadas entre microservicios): nunca se asigna a un usuario y el gateway lo rechaza desde fuera.
La escala de notas es vigesimal (0 a 20, se aprueba con 11).

### Evaluaciones y promedio ponderado

- Cada sección tiene sus **evaluaciones** (tabla `evaluaciones`: nombre, peso en % y fecha opcional). Los pesos de una
  sección suman como máximo 100 % y no se repiten nombres. Una evaluación con notas no se puede eliminar.
- Cada nota pertenece a una evaluación y un estudiante tiene **una sola nota por evaluación**. Si hubo un error, el docente
  la **corrige** indicando el motivo: queda en auditoría (valor anterior → nuevo y motivo) y el estudiante recibe un
  aviso de "Nota corregida" por Telegram.
- El promedio del curso es **ponderado sobre lo ya evaluado**: con una práctica de 30 % (14) y un examen de 70 % (8) es
  9.80; el reporte indica además qué porcentaje del curso ya está evaluado.
- Las notas publicadas antes de que existieran las evaluaciones se enlazan solas al arrancar `reportes-service`: se
  crea una evaluación por cada nombre distinto, repartiendo el peso libre de la sección en partes iguales. No se borra
  ninguna nota: si un estudiante tenía dos con el mismo nombre se enlaza la más reciente y la otra queda como
  «histórica» (visible, sin peso en el promedio).

### Gestión de usuarios

- El nombre de usuario no se edita (secciones, notas y auditoría lo usan); sí el rol y el código de estudiante.
  Un `ESTUDIANTE` necesita su código y cada código pertenece a un solo usuario.
- Contraseñas: mínimo 8 caracteres y máximo 72 bytes (lo que BCrypt usa); se guardan con hash BCrypt.
- El administrador no puede desactivarse, eliminarse ni cambiarse el rol a sí mismo, y siempre queda al menos un
  administrador activo. Desactivar impide entrar sin borrar nada; eliminar es definitivo.
- La auditoría registra quién hizo cada cambio (`USUARIO_CREADO`, `USUARIO_ACTUALIZADO`, `USUARIO_DESACTIVADO`,
  `USUARIO_ELIMINADO`, `PASSWORD_RESTABLECIDA`, `PASSWORD_CAMBIADA`).
- Un token ya emitido sigue siendo válido hasta que expira (`JWT_EXPIRACION_MIN`, 60 min por defecto), aunque se
  desactive al usuario o se cambie su contraseña.

### Seguridad: OAuth2 Resource Server con JWT

El MS Usuarios emite el token al iniciar sesión (`POST /api/auth/login`) con el `NimbusJwtEncoder` de Spring Security:
JWT firmado con **HS256** y `JWT_SECRET`, con los claims estándar `iss` (`epis-upt-reportes-notificaciones`), `sub`
(usuario), `iat` y `exp`, más `rol` y, para estudiantes, `codigoEstudiante`.

El **gateway** y **cada microservicio** son **OAuth2 Resource Server** (`spring-boot-starter-oauth2-resource-server`):
Spring Security lee el `Authorization: Bearer`, y un `JwtDecoder` comprueba la firma, el emisor, el vencimiento (con
60 s de tolerancia de reloj) y que el rol exista. Sin token, o con uno inválido o vencido, la respuesta es **401** con la
cabecera estándar `WWW-Authenticate: Bearer` (RFC 6750) y un JSON `{"error": ...}`; el cliente web cierra la sesión.

- **Gateway** (Resource Server reactivo): exige token en `/api/**` salvo el login y **no acepta tokens internos**
  (rol `SERVICIO`). El token llega intacto al microservicio.
- **Microservicios** (Resource Server servlet): vuelven a validar el token (defensa en profundidad, por si alguien
  llama al puerto del servicio sin pasar por el gateway) y aplican los roles con `@PreAuthorize`; el usuario llega
  al controlador como `@AuthenticationPrincipal JwtUsuario`. Sin permiso → **403**.
- **Entre microservicios**: cada llamada interna lleva un token propio de 5 minutos con rol `SERVICIO`.

### Validaciones entre microservicios

Cada servicio comprueba los datos que pertenecen a otro llamándolo con un token de servicio:

| Al… | Se comprueba | Consulta |
|---|---|---|
| crear o editar un usuario `ESTUDIANTE` | que su código esté registrado como estudiante | Usuarios → Estudiantes |
| crear una sección o reasignar su docente | que el docente exista, tenga el rol `DOCENTE` y esté activo | Estudiantes → Usuarios |
| generar un código de vínculo o vincular un Telegram | que el código esté registrado como estudiante | Notificaciones → Estudiantes |

Si el servicio consultado no responde, la operación se rechaza con 503 y no se guarda nada. Las semillas de demostración
no hacen estas consultas (sus datos son coherentes entre sí y los servicios pueden arrancar en cualquier orden).
El docente de una sección se reasigna con `PUT /api/secciones/{id}/docente` (pestaña *Académico*), por ejemplo si el
anterior se desactivó. Un vínculo de Telegram se puede **desactivar** sin borrarlo: no recibe avisos (quedan en el
historial como `SIN_VINCULO`, "vínculo desactivado") hasta reactivarlo; lo hace el administrador o el propio estudiante.

## Flujo automatizado de notificación

1. **Publicación de notas** — el docente elige una evaluación de su sección y envía `POST /api/notas` (o corrige una con `PUT /api/notas/{id}`).
2. **Búsqueda del estudiante y su matrícula** — Reportes consulta al MS Estudiantes.
3. **Curso, sección y nota** — se guardan en MySQL y se calcula el promedio ponderado del curso.
4. **Recomendación con IA** — Notificaciones pide al MS IA el resumen, la recomendación y el refuerzo.
5. **Envío por Telegram** — nota, curso, sección, evaluación y recomendación.
6. **Historial y trazabilidad** — `historial_envios` y `registros_auditoria`.

Si falla la IA se usan reglas de respaldo; si falla Telegram o el estudiante no tiene Telegram vinculado, el intento queda en el
historial como `FALLIDO` o `SIN_VINCULO`. La nota publicada nunca se pierde.

## Ejecución

Requisitos: JDK 17 o superior y Maven 3.9 (el proyecto se abre directamente en Apache NetBeans, IntelliJ o VS Code).
Probado con Spring Boot 3.5 y Spring Cloud 2025.0.

### Con Docker (recomendado)

```powershell
Copy-Item .env.example .env      # y edita las claves
docker compose up -d --build
```

Abre <http://localhost:8080> (cliente web) o <http://localhost:8080/swagger-ui.html> (todas las APIs).

Cada contenedor tiene un *healthcheck* sobre `/actuator/health`; `docker compose ps` muestra `healthy` cuando el servicio
ya responde. El gateway espera a que los seis microservicios estén `healthy` antes de arrancar (el primer arranque tarda
uno o dos minutos).

- RabbitMQ opcional: `MENSAJERIA=rabbitmq` en `.env` y `docker compose --profile mensajeria up -d --build` (consola en `:15672`).
- SonarQube: `docker compose --profile calidad up -d` y entra a <http://localhost:9000> (usuario inicial `admin`/`admin`).

### Con Apache NetBeans

1. *File → Open Project* y elige la carpeta raíz (el proyecto padre `Reportes y Notificaciones Académicas`).
   NetBeans lo reconoce como proyecto Maven con sus 8 módulos; usa JDK 17 o superior.
2. Clic derecho en el proyecto padre → **Clean and Build** (instala el módulo `common` que usan los demás).
3. Abre cada módulo (*Modules*) y pulsa **Run** (F6) o **Debug**: cada microservicio trae su `nbactions.xml`
   y arranca con `spring-boot:run`, sin pedir la clase principal. Necesitas MySQL local (ver *Sin Docker*).

### Sin Docker

1. Crea una base MySQL local (usuario `root`, clave `root`, o define `DB_USER` / `DB_PASSWORD`). Las bases `academica_db` y `notificaciones_db` se crean solas.
2. Compila y prueba: `mvn clean install`
3. Arranca cada servicio en su propia terminal (`auditoria-service` primero es lo ideal):

```powershell
mvn -pl auditoria-service spring-boot:run
mvn -pl usuarios-service spring-boot:run
mvn -pl estudiantes-service spring-boot:run
mvn -pl ia-service spring-boot:run
mvn -pl notificaciones-service spring-boot:run
mvn -pl reportes-service spring-boot:run
mvn -pl api-gateway spring-boot:run
```

### Usuarios de demostración

Se crean al primer arranque (`SEED_ENABLED=true`) con la contraseña de `SEED_PASSWORD` (por defecto `Cambiar123*`).
**Cámbiala y pon `SEED_ENABLED=false` fuera de pruebas.** En producción no hay usuarios de demostración: el primer
administrador sale de `ADMIN_USERNAME` / `ADMIN_PASSWORD` (ver *Despliegue en producción*).

| Usuario | Rol | Datos |
|---|---|---|
| `admin` | Administrador | — |
| `docente` | Docente | Sección A del curso INF-101 (2026-II) |
| `estudiante` | Estudiante | Código `2021000001`, matriculado en esa sección |

## Configuración

| Variable | Descripción | Por defecto |
|---|---|---|
| `JWT_SECRET` | Clave HS256 (mínimo 32 bytes; si es más corta el servicio no arranca), **igual en todos los servicios** | valor de desarrollo |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión MySQL | `localhost:3306`, `root`/`root` |
| `TELEGRAM_BOT_TOKEN` | Token del bot (@BotFather). Vacío = envío **SIMULADO** (queda en el log y en el historial) | vacío |
| `TELEGRAM_POLLING` | Con token, leer los mensajes del bot (`/start CÓDIGO`) por long polling | `true` |
| `IA_PROVEEDOR` | `reglas`, `openai` o `local` (modelo compatible con OpenAI, p. ej. Ollama) | `reglas` |
| `OPENAI_API_KEY`, `IA_BASE_URL`, `IA_MODELO` | Datos del proveedor de IA | OpenAI / `gpt-4o-mini` |
| `MENSAJERIA` | `rest` (llamada directa) o `rabbitmq` (evento asíncrono) | `rest` |
| `RABBIT_USER`, `RABBIT_PASSWORD` | Usuario de RabbitMQ (con `MENSAJERIA=rabbitmq`; `guest` solo entra desde localhost) | `reportes` |
| `ADMIN_USERNAME`, `ADMIN_PASSWORD` | Primer administrador: se crea al arrancar si `ADMIN_PASSWORD` tiene valor y aún no hay ningún administrador activo | `admin`, vacío |

**Telegram:** crea el bot con @BotFather y copia su token a `TELEGRAM_BOT_TOKEN` (nunca lo subas al repositorio). Con
token, el MS Notificaciones lee los mensajes del bot por **long polling** (`getUpdates`): no hace falta webhook, dominio
ni IP pública. Solo un proceso puede leer el bot a la vez; si hay más instancias, deja `TELEGRAM_POLLING=false` en las
demás. El estudiante se vincula solo:

1. En la web, pestaña *Telegram*, pulsa **Generar código** (`POST /api/notificaciones/vinculos/{codigo}/codigo`).
   El código es de **un solo uso**, vale **15 minutos** y generar otro anula el anterior.
2. Abre el enlace `https://t.me/<bot>?start=<CÓDIGO>` y pulsa *Iniciar*, o escribe `/start CÓDIGO` al bot.
3. El bot guarda el chat desde el que llegó el mensaje (solo chats privados), le responde "¡Listo!" y la página se
   actualiza sola. Un código vencido o ya usado no vincula nada.

Así nadie puede dirigir los avisos a un chat que no controla. El administrador conserva el vínculo manual con un
`chatId` conocido (`POST /api/notificaciones/vinculos`) como soporte.

**Sin token (modo simulado):** no hay bot real; los mensajes quedan en el log y en el historial como `SIMULADO`. Para
probar el vínculo, la web muestra el código y un botón que simula el `/start` desde un chatId de prueba
(`POST /api/notificaciones/telegram/simular`, rechazado si hay un bot real).

**IA:** a OpenAI o al modelo local solo se envían curso, evaluación, nota y promedio; nunca nombre ni código del estudiante.

## Calidad y CI/CD

- Pruebas: `mvn verify` (JUnit 5, Mockito, MockMvc con H2; cobertura con JaCoCo).
- SonarQube: `mvn verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<token>`
  (la versión del scanner está fijada en el `pom.xml` padre).
- SonarQube Cloud: el análisis del repositorio se publica en
  <https://sonarcloud.io/project/overview?id=Buttersxc_reportes-notificaciones-academicas>. Lo hace el CI (el
  *Automatic Analysis* de SonarCloud está apagado para que use la cobertura de JaCoCo) con el secreto `SONAR_TOKEN`
  y las variables `SONAR_ORGANIZATION` y `SONAR_PROJECT_KEY`. Con un SonarQube propio, usa los secretos
  `SONAR_TOKEN` y `SONAR_HOST_URL`.
- GitHub Actions (`.github/workflows/ci.yml`): compila y prueba → análisis SonarQube con **Quality Gate** (si el
  código no lo supera, el pipeline se detiene) → construye las
  7 imágenes Docker y, en `main`, las publica en GHCR con las etiquetas `latest` y `sha-<commit>` → **despliega** esa
  versión en el servidor (ver abajo). En un *pull request* solo compila, prueba y construye las imágenes, sin publicar.
- Salud: `GET /actuator/health` en cada servicio. Con `MENSAJERIA=rest` RabbitMQ no se usa y no afecta el estado;
  con `MENSAJERIA=rabbitmq` el estado incluye la conexión real con el broker.

## Despliegue en producción

`docker-compose.prod.yml` levanta el sistema con las imágenes publicadas en GHCR (en el servidor no se compila nada).
Frente a `docker-compose.yml` de desarrollo: claves obligatorias (si falta una, `docker compose` no arranca y dice
cuál), los microservicios entran a MySQL con un usuario propio y no como root, **solo el gateway publica un puerto**
(MySQL y los microservicios quedan en la red interna de Docker), no hay usuarios de demostración, y cada contenedor
tiene reinicio automático, rotación de logs y memoria limitada (`MEMORIA_SERVICIO`, 512 MB por defecto).

### 1. Preparar el servidor (una sola vez)

Un Linux con Docker Engine y el plugin `docker compose` (unos 4 GB de RAM libres para los 7 servicios). Crea un usuario
para el despliegue que pueda usar Docker, su carpeta y el `.env` con las claves (nunca se sube al repositorio):

```bash
mkdir -p ~/reportes-academicos && cd ~/reportes-academicos
# copia aquí .env.prod.example como .env (el CI también deja una copia de .env.prod.example en esta carpeta)
nano .env     # MYSQL_ROOT_PASSWORD, MYSQL_PASSWORD, JWT_SECRET, ADMIN_PASSWORD, TELEGRAM_BOT_TOKEN...
```

Genera cada clave con `openssl rand -base64 48`. `MYSQL_USER` / `MYSQL_PASSWORD` se crean al iniciar **por primera vez**
el volumen de MySQL; si cambias esa contraseña después, cámbiala también dentro de MySQL.

Pon delante del puerto del gateway (`PUERTO_GATEWAY`, 8080) un proxy con HTTPS (Nginx, Caddy o Traefik): el token
JWT viaja en cada petición y no debe ir en texto plano.

### 2. Configurar GitHub (una sola vez)

En *Settings → Secrets and variables → Actions* del repositorio (o en el entorno `produccion`):

| Nombre | Tipo | Valor |
|---|---|---|
| `DEPLOY_HOST` | secreto | IP o dominio del servidor |
| `DEPLOY_USER` | secreto | usuario SSH del despliegue (con permiso para usar Docker) |
| `DEPLOY_SSH_KEY` | secreto | clave **privada** SSH sin frase (su pública va en `~/.ssh/authorized_keys` del servidor) |
| `DEPLOY_KNOWN_HOSTS` | secreto (recomendado) | salida de `ssh-keyscan <servidor>`; sin él se acepta la huella que devuelva el servidor |
| `DEPLOY_PATH` | variable (opcional) | carpeta en el servidor, relativa al home o absoluta (por defecto `reportes-academicos`) |
| `DEPLOY_PORT` | variable (opcional) | puerto SSH (por defecto `22`) |
| `DEPLOY_URL` | variable (opcional) | URL pública, se muestra en el entorno `produccion` |

Sin los tres primeros secretos el job `desplegar` termina sin hacer nada (aviso en el resumen del pipeline). Para
pedir aprobación manual antes de cada despliegue, agrega *Required reviewers* al entorno `produccion`
(*Settings → Environments*).

### 3. Cada push a `main`

Si las pruebas y el Quality Gate pasan y las 7 imágenes se publican, el job `desplegar`:

1. copia por SSH `docker-compose.prod.yml`, `desplegar.sh`, `.env.prod.example` y los scripts de `docker/mysql/`;
2. inicia sesión en GHCR en el servidor con el token temporal del propio job (que solo vale mientras dura el job) y la
   cierra al terminar;
3. ejecuta `sh desplegar.sh sha-<commit> <dueño>`: guarda `IMAGE_TAG` y `GHCR_OWNER` en el `.env`, descarga las
   imágenes de **ese commit** y espera a que todos los contenedores estén `healthy`. Si alguno no lo logra, vuelve a la
   versión anterior y el pipeline queda en rojo.

En el **primer** despliegue se crea el administrador `ADMIN_USERNAME` con `ADMIN_PASSWORD`. Entra con él, cambia la
contraseña desde la web (*Mi cuenta*) y, si quieres, vacía `ADMIN_PASSWORD`: en los arranques siguientes ya existe un
administrador activo y esa variable no se usa.

### Operación en el servidor

```bash
cd ~/reportes-academicos
docker compose -f docker-compose.prod.yml ps                 # estado (healthy) de cada contenedor
docker compose -f docker-compose.prod.yml logs -f reportes-service
sh desplegar.sh sha-<commit anterior>                        # volver a una versión anterior
docker image prune                                           # liberar imágenes que ya no se usan
```

Si los paquetes de GHCR son privados, un despliegue manual necesita antes `docker login ghcr.io` con un token
personal de GitHub con permiso `read:packages`. Con RabbitMQ: pon en el `.env` `MENSAJERIA=rabbitmq`,
`RABBIT_PASSWORD` y `COMPOSE_PROFILES=mensajeria` (así `docker compose` y `desplegar.sh` incluyen el broker).

## API REST

Documentación interactiva en `/swagger-ui.html` y colección Postman en
[`postman/Reportes-Notificaciones-Academicas.postman_collection.json`](postman/Reportes-Notificaciones-Academicas.postman_collection.json)
(ejecuta primero un *Login*; el token se guarda solo).

| Método y ruta | Roles |
|---|---|
| `POST /api/auth/login` | público |
| `PUT /api/auth/password` (la propia contraseña) | autenticado |
| `POST·GET /api/usuarios`, `PUT·DELETE /api/usuarios/{id}`, `PUT /api/usuarios/{id}/password`, `PATCH /api/usuarios/{id}/estado` | Administrador |
| `POST·GET /api/estudiantes`, `POST /api/cursos`, `POST /api/secciones`, `PUT /api/secciones/{id}/docente`, `POST /api/matriculas` | Administrador |
| `GET /api/cursos`, `GET /api/secciones[/{id}]` | autenticado |
| `GET /api/estudiantes/{codigo}[/matriculas]` | Administrador, interno (token de servicio) o el propio estudiante |
| `GET /api/secciones/{id}/estudiantes` (alumnos matriculados) | Docente de la sección, Administrador |
| `GET /api/evaluaciones?seccionId=` | autenticado |
| `POST /api/evaluaciones`, `PUT·DELETE /api/evaluaciones/{id}` | Docente de la sección, Administrador |
| `POST /api/notas`, `PUT /api/notas/{id}` (corrección), `GET /api/notas/seccion/{id}` | Docente de la sección, Administrador |
| `GET /api/reportes/estudiantes/{codigo}` | Docente (solo sus alumnos y los cursos que dicta), Administrador |
| `GET /api/reportes/mis-notas` | Estudiante |
| `POST /api/notificaciones/vinculos/{codigo}/codigo`, `GET /api/notificaciones/vinculos/{codigo}`, `PATCH /api/notificaciones/vinculos/{codigo}/estado` | Administrador o el propio Estudiante |
| `POST /api/notificaciones/telegram/simular` (solo sin bot real) | Administrador, Estudiante |
| `POST·GET /api/notificaciones/vinculos` (vínculo manual y listado) | Administrador |
| `GET /api/usuarios/username/{username}` | interno (token de servicio) y Administrador |
| `GET /api/notificaciones/historial[/{codigo}]` | Administrador (por código también el propio estudiante) |
| `GET /api/ia/recomendaciones/{codigo}` | Administrador o el propio estudiante |
| `GET /api/auditoria` | Administrador |
| `GET /api/academico/resumen`, `GET /api/reportes/resumen`, `GET /api/notificaciones/resumen`, `GET /api/ia/resumen`, `GET /api/auditoria/resumen` (totales del panel) | Administrador |
