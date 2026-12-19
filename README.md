# Nexo Gamer

**Matias Muñoz** · Ingeniería en Desarrollo de Software · Duoc UC

**Seguridad y calidad en el desarrollo de software (ISY2202)** · Evaluación Final Transversal · Semana 9

Nexo Gamer es un catálogo de eventos gamer con Spring Boot, Spring Security, Thymeleaf y MySQL. Esta versión incorpora registro de usuarios, perfil con avatar y preferencias, cuentas de empresa con avisos por sección o evento, datos de servicios y expositores, publicación multimedia, difusión, comentarios y valoraciones.

## Ejecutar localmente

Abre Docker Desktop. Desde la raíz del repositorio ejecuta en PowerShell:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\iniciar.ps1
```

Abre `http://localhost:8090/eventos`. El inicializador genera claves aleatorias y levanta la aplicación junto a MySQL. Los cambios se guardan en un volumen de Docker.

| Cuenta de demostración local | Contraseña local | Rol |
| --- | --- | --- |
| `jugador@nexogamer.test` | `NexoDemo!27A` | Jugador |
| `invitado@nexogamer.test` | `NexoDemo!27B` | Jugador |
| `organizador@nexogamer.test` | `NexoDemo!27C` | Organizador |

En **Publicar**, el organizador crea un evento y carga medios desde su ficha. Puede difundirlo en **Comunidad** o abrir el enlace de WhatsApp o X. Los usuarios autenticados pueden publicar comentarios y mantener una valoración por evento.

## Capas y rutas

| Carpeta | Responsabilidad |
| --- | --- |
| `src/main/java/cl/nexogamer/seguridad` | Acceso, emisión de JWT, roles y reglas de Spring Security. |
| `src/main/java/cl/nexogamer/eventos` | Catálogo, publicación, participación y validación de archivos. |
| `src/main/resources/templates` y `static` | Vistas Thymeleaf, estilos y recursos. |
| `base-datos` | Esquema MySQL, datos de evaluación y tablas de participación. |
| `analisis-estatico` | Perfil de Semgrep y referencia inmutable de la imagen. |
| `pruebas` | Verificación del entorno local con Node.js. |

La portada, la búsqueda y el inicio de sesión son públicos. Las fichas, medios y funciones de participación requieren sesión web o JWT, según la ruta. `POST /api/login` devuelve un JWT con vigencia de 15 minutos. La renovación se realiza mediante POST /api/renovar con Bearer válido y un máximo de una hora desde la autenticación original. El permiso de organizador y la autoría se comprueban en las operaciones de gestión.

## Verificar y analizar

La entrega de Semana 9 usa JaCoCo para medir por separado el Java de presentación MVC y el backend. Las pruebas de las vistas renderizan las plantillas Thymeleaf con MockMvc. La comprobación de base de datos utiliza MySQL 8.4 y las cuentas de demostración de los scripts. `/recetas` y `/eventos` abren la misma portada pública.

Para reproducir la medición en Windows, usa Java 21, Maven, Python y Docker Desktop. Crea `.env` en la raíz con `CLAVE_BD`, `CLAVE_RAIZ` y una `CLAVE_JWT` aleatoria de al menos 32 bytes codificada en Base64. Carga los valores locales y levanta la base aislada:

```powershell
docker compose -p nexo-gamer-s9 -f compose.yaml -f compose.pruebas.yaml up -d --wait base-datos
foreach ($linea in Get-Content .env) {
    if ($linea -match '^([A-Z_]+)=(.+)$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
    }
}
$env:URL_BD = 'jdbc:mysql://127.0.0.1:3307/eventos_gamer?connectionTimeZone=UTC'
mvn clean verify
python pruebas/verificar-cobertura.py
```

El HTML de JaCoCo queda en `target/site/jacoco/index.html` y el resultado de JUnit en `target/surefire-reports`. El verificador de cobertura exige al menos 90 % de líneas ejecutadas en cada capa.

Con Docker Desktop y Node.js, después de iniciar la aplicación:

```powershell
node pruebas/verificar.mjs
powershell -NoProfile -File .\analisis-estatico\ejecutar.ps1 -Destino resultado-semgrep.json
```

La verificación crea un evento de integración y comprueba los permisos, la recuperación de una foto, la difusión, los comentarios y la actualización de la valoración. Semgrep revisa Java, Thymeleaf y CSS con el perfil versionado del proyecto.

## Cambios y controles de Semana 9

El esquema 04_usuarios_empresa.sql incorpora datos de cuenta, detalle de evento y anuncios. Se aplica automáticamente en una base nueva. En una instalación previa de Semana 5/8, respalda primero los datos y aplica la migración una sola vez. Si se actualiza desde Semana 3, aplica previamente 02_comunidad.sql. El acceso a la empresa exige rol EMPRESA y toda edición de avisos identifica al propietario autenticado.

Las contraseñas nuevas se validan y se almacenan con BCrypt. Se limita el número de intentos fallidos, se valida la longitud real en bytes, se exige la expiración y la identidad vigente en JWT, y se restringen enlaces externos. La renovación no extiende indefinidamente la sesión. La matriz de revisión estática manual se reproduce con `python analisis-estatico/verificar-controles.py` en el repositorio Git que contiene la línea base.

Los reportes descargados de GitHub Actions incluyen JUnit, JaCoCo, Semgrep, SonarQube y ZAP cuando cada etapa finaliza. El archivo sonar-project.properties configura la importación del XML JaCoCo.

## Desplegar en una VM con Docker

Con un dominio que apunte a la IP pública de la VM y los puertos 80 y 443 habilitados, prepara `.env` con claves propias y las variables de `.env.azure.ejemplo`. El directorio de datos de MySQL se conserva en un volumen dedicado.

```sh
docker compose -f compose.yaml -f compose.azure.yaml up -d --build base-datos aplicacion
bash infraestructura/renovar-accesos.sh
docker compose -f compose.yaml -f compose.azure.yaml up -d proxy
```

Distribuye los accesos de evaluación generados en `.accesos-evaluacion` por un canal privado. El proxy redirige `http://IP/eventos` al dominio HTTPS. Todavía se puede abrir la instancia local en el puerto 8090 desde la VM.

El origen y la licencia de las fotografías de referencia se indican en [CREDITOS.md](CREDITOS.md).
