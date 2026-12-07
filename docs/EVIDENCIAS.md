# Evidencias del proyecto

**Sistema de Reportes de Notas y Notificación Académica por Telegram** (EPIS · UPT)

## Enlaces

| Qué | Enlace |
|---|---|
| Repositorio (código fuente) | <https://github.com/Buttersxc/reportes-notificaciones-academicas> |
| Pipeline CI/CD (GitHub Actions) | <https://github.com/Buttersxc/reportes-notificaciones-academicas/actions> |
| Calidad del código (SonarQube Cloud) | <https://sonarcloud.io/project/overview?id=Buttersxc_reportes-notificaciones-academicas> |
| Imágenes Docker publicadas (GHCR) | <https://github.com/Buttersxc?tab=packages&repo_name=reportes-notificaciones-academicas> |

## Qué pide la arquitectura y dónde se ve

| Elemento del diagrama | Cómo está hecho | Evidencia |
|---|---|---|
| Microservicios Spring Boot | 6 microservicios + API Gateway (Spring Boot 3.5, Java 17) | [Repositorio](https://github.com/Buttersxc/reportes-notificaciones-academicas), figuras 4 y 6 |
| Arquitectura hexagonal | Cada servicio con `domain`, `application` (puertos) e `infrastructure` (adaptadores) | README, *Arquitectura hexagonal* |
| MySQL | `academica_db` y `notificaciones_db` | Figuras 6 a 10 (datos reales) |
| Docker | Un `Dockerfile` para los 7 servicios, `docker-compose.yml` y `docker-compose.prod.yml` | Figura 4 (7 imágenes en GHCR) |
| GitHub + GitHub Actions | Compila, ejecuta 133 pruebas, analiza y publica las imágenes en cada push | Figuras 1 y 2 |
| SonarQube | Quality Gate obligatorio: si falla, no se publican imágenes | Figura 3 (Passed, 80.7 % de cobertura, 0 incidencias) |
| IA | `ia-service` genera resumen y recomendaciones con cada nota | Figura 10 |
| Telegram | Bot real: el estudiante vincula su cuenta y recibe cada nota | Figuras 11 y 12 |
| Roles Estudiante / Docente / Administrador | JWT con roles; cada rol ve su propio menú | Figuras 6 a 10 |
| Panel | Panel administrativo con indicadores y auditoría | Figuras 6 y 7 |

## Capturas

### 1. Ejecuciones del pipeline CI/CD

Las ejecuciones 2 y 3 fallaron a propósito en el Quality Gate de SonarQube (código con incidencias o sin cobertura);
se corrigió el código y las siguientes pasaron. Así se ve que el control de calidad sí detiene el pipeline.

![Ejecuciones de GitHub Actions](evidencias/01-github-actions-ejecuciones.jpg)

### 2. Etapas del pipeline

Compilar, probar y analizar → construir y publicar las 7 imágenes Docker → desplegar.

![Detalle del pipeline](evidencias/02-github-actions-pipeline.jpg)

### 3. SonarQube Cloud: Quality Gate aprobado

![SonarQube Cloud](evidencias/03-sonarcloud-quality-gate.jpg)

### 4. Imágenes Docker publicadas en GitHub Container Registry

![Paquetes en GHCR](evidencias/04-ghcr-imagenes-docker.jpg)

### 5. Inicio de sesión (cliente web en el API Gateway)

![Login](evidencias/05-login.jpg)

### 6. Administrador: panel

![Panel administrativo](evidencias/06-admin-panel.jpg)

### 7. Administrador: auditoría de todos los microservicios

![Auditoría](evidencias/07-admin-auditoria.jpg)

### 8. Docente: notas de su sección (publicar y corregir)

![Notas de la sección](evidencias/08-docente-notas-seccion.jpg)

### 9. Estudiante: sus notas con promedio ponderado

![Mis notas](evidencias/09-estudiante-mis-notas.jpg)

### 10. Estudiante: recomendaciones generadas por la IA

![Recomendaciones IA](evidencias/10-estudiante-recomendaciones-ia.jpg)

### 11. Telegram: vinculación del estudiante con el bot

<img src="evidencias/11-telegram-vinculacion.png" alt="Vinculación con el bot de Telegram" width="360">

### 12. Telegram: aviso automático al publicar o corregir una nota

<img src="evidencias/12-telegram-aviso-nota.png" alt="Aviso de nota en Telegram" width="360">

## Guía de demostración en vivo (sin Docker)

Requisitos: JDK 17, Maven 3.9 y MySQL/MariaDB (por ejemplo XAMPP con `root` sin contraseña).

1. Inicia MySQL (XAMPP → *Start* en MySQL).
2. Compila una vez, en la carpeta del proyecto:

   ```powershell
   mvn clean install
   ```

3. Arranca cada servicio en su propia terminal. Con XAMPP define antes `$env:DB_PASSWORD = ""`; para que lleguen los
   mensajes de Telegram, en la terminal de `notificaciones-service` define también `$env:TELEGRAM_BOT_TOKEN` (el token
   lo da @BotFather; nunca se sube al repositorio).

   ```powershell
   java -jar auditoria-service/target/auditoria-service-1.0.0.jar
   java -jar usuarios-service/target/usuarios-service-1.0.0.jar
   java -jar estudiantes-service/target/estudiantes-service-1.0.0.jar
   java -jar ia-service/target/ia-service-1.0.0.jar
   java -jar notificaciones-service/target/notificaciones-service-1.0.0.jar
   java -jar reportes-service/target/reportes-service-1.0.0.jar
   java -jar api-gateway/target/api-gateway-1.0.0.jar
   ```

4. Abre <http://localhost:8080>. Usuarios de demostración (contraseña `Cambiar123*`): `admin`, `docente`, `estudiante`.
5. Recorrido sugerido:
   1. **estudiante** → *Telegram* → genera el código y envíalo al bot (queda vinculado, figura 11).
   2. **docente** → *Publicar nota* o *Notas de la sección* → *Corregir* una nota de Ana Torres Quispe.
   3. En segundos llega el aviso al Telegram del estudiante con la nota y el promedio (figura 12).
   4. **estudiante** → *Mis notas* (promedio ponderado) y *Recomendaciones* (IA).
   5. **admin** → *Panel* (envíos, vínculos, recomendaciones) y *Auditoría* (quién hizo qué, en qué servicio).

Con Docker basta `docker compose up -d --build` (ver README, *Ejecución*). El despliegue a un servidor propio es
opcional: el pipeline ya lo tiene preparado y solo falta configurar los secretos `DEPLOY_*` (README, *Despliegue en producción*).
