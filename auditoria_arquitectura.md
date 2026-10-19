# REPORTE DE AUDITORÍA ARQUITECTÓNICA Y CONFORMIDAD TÉCNICA (AURA)

> **Plataforma:** AURA — Estética, Bienestar y Masajes a Domicilio  
> **Ámbito de Inspección:** Repositorio Completo (`backend/`, `frontend/`, `database/`, `docs/`)  
> **Fecha de Emisión:** 2026-10-01  
> **Estado del Dictamen:** **CONFORME CONDICIONADO A REMEDIACIÓN ARQUITECTÓNICA**  
> **Auditoría Técnica:** Teamwork Architecture Review Team  

---

## 1. RESUMEN EJECUTIVO

### 1.1 Propósito y Alcance de la Auditoría
El presente informe de auditoría técnica y arquitectónica tiene como objetivo evaluar de manera rigurosa, exhaustiva e imparcial la conformidad del código fuente del proyecto **AURA (Bienestar en Casa)** frente a las directrices maestras definidas en `AGENTS.md`, la `GUIA_DESARROLLO.md`, el esquema relacional de base de datos (`database/schema.sql`) y los documentos formales de especificación de requisitos de software (documentos PDF del proyecto de ingeniería).

El alcance comprendió la totalidad de los componentes implementados en el repositorio:
- **Backend:** Código Java 17/21, configuración de compilación Maven (`pom.xml`), controladores REST, servicios, repositorios Spring Data JPA, entidades de dominio, DTOs, configuración de seguridad JWT y suites de pruebas automatizadas.
- **Frontend:** Aplicación web cliente en Svelte 5 con TypeScript estricto, configuración de Vite, hojas de estilo Tailwind CSS v4, sistema de tipos (`src/types/`), servicios HTTP (`src/services/`) y vistas/componentes (`src/lib/`).
- **Persistencia y Dominio:** Scripts SQL DDL, reglas de validación Bean Validation, restricciones de exclusión médica (R-02..R-04), roles de usuario (R-05), autenticación local (R-06) y manejo de cobertura geográfica sin mapas (R-08..R-10).

### 1.2 Estado General del Sistema
En términos de operatividad básica y salud de compilación, el proyecto exhibe un estado funcional y ejecutable:
- **Backend:** Compilación exitosa (`mvn clean test-compile` finaliza en `BUILD SUCCESS`). Las suites de pruebas automatizadas existentes (`AuthServiceTests`, `ServicioServiceTests`, `UsuarioServiceTests`) reportan **9 de 9 pruebas aprobadas (100% pass)**.
- **Frontend:** Tipado y compilación exitosos (`npm run check` reporta 0 errores y 0 advertencias; `npm run build` transforma 115 módulos y genera los artefactos de producción en `dist/` en 356 ms sin errores).
- **Restricciones Críticas de Bioseguridad y Negocio:** El sistema cumple estrictamente con el aislamiento frente a procedimientos clínicos/médicos, no almacena datos de salud protegida (R-02 a R-04), restringe de forma innegociable los roles a `CLIENTE` y `PROVEEDOR` (R-05), no utiliza proveedores externos OAuth (R-06), y gestiona las zonas territoriales en texto plano sin APIs externas de mapas (R-08 a R-10).

A pesar de esta estabilidad operativa, la auditoría identificó **25 desviaciones técnicas y arquitectónicas** respecto a los contratos normativos vigentes, distribuidas en:
- **3 Desviaciones de Severidad Alta (Backend)**
- **4 Desviaciones de Severidad Alta (Frontend)**
- **6 Desviaciones de Severidad Media (Backend)**
- **4 Desviaciones de Severidad Media (Frontend)**
- **3 Desviaciones de Severidad Baja (Backend)**
- **4 Desviaciones de Severidad Baja (Frontend)**
- **1 Observación Informativa (Frontend)**

### 1.3 Cuadro de Mando de Métricas de Auditoría

| Métrica de Inspección | Backend (`backend/`) | Frontend (`frontend/`) | Consolidado Global |
|---|:---:|:---:|:---:|
| **Archivos Inspeccionados** | 29 archivos fuente Java + 1 `pom.xml` | 13 archivos (`.svelte`, `.ts`, `.json`, `.css`) | 43 archivos de código y config |
| **Estado de Compilación** | `BUILD SUCCESS` (0 errores) | `BUILD SUCCESS` (0 errores) | Operativo / Compilable |
| **Pruebas Automatizadas** | 9 ejecutadas / 9 aprobadas (100%) | N/A (Tests end-to-end pendientes) | 9 tests unitarios/integración |
| **Hallazgos Severidad Alta (High)** | 3 | 4 | **7** |
| **Hallazgos Severidad Media (Medium)** | 6 | 4 | **10** |
| **Hallazgos Severidad Baja (Low)** | 3 | 4 | **7** |
| **Observaciones Informativas (Info)** | 0 | 1 | **1** |
| **TOTAL DESVIACIONES DETECTADAS** | **12** | **13** | **25** |

---

## 2. DOCUMENTOS BASE DE REFERENCIA

La auditoría se fundamentó contractualmente en el cotejo minucioso contra las siguientes fuentes documentales oficiales:

| Identificador | Ruta / Ubicación | Tipo de Documento | Alcance y Contenido Técnico Normativo |
|---|---|---|---|
| **DOC-01** | `c:\estetica-bienestar\AGENTS.md` | Directrices Maestras de Arquitectura | Regla de cero comentarios, stack tecnológico oficial (Java 17/21, Spring Boot 3.x, Svelte 5, Tailwind v4), arquitectura de 3 capas lógicas, paleta AURA (`#FAF8F5`, `#0B1528`, `#B8785E`), tipografías, restricciones de dominio R-01 a R-11 y checkpoints de verificación. |
| **DOC-02** | `c:\estetica-bienestar\docs\GUIA_DESARROLLO.md` | Guía Técnica de Integración | Contratos de arquitectura compartida, flujo Git, estándares de nomenclatura REST (`/api/...`), convención de carpetas modular (`controllers/`, `services/impl/`, `dto/request/`, `dto/response/`, `views/`, `components/`), y reglas de negocio para HU-01, HU-02 y HU-06. |
| **DOC-03** | `c:\estetica-bienestar\database\schema.sql` | Esquema DDL Relacional (MySQL 8.0) | Modelo formal en 3FN de tablas `usuarios`, `clientes`, `proveedores`, `servicios`, llaves UUID `VARCHAR(36)`, integridad referencial, checks de categorías válidas y columnas de auditoría simple (`fecha_creacion`). |
| **DOC-04** | `c:\estetica-bienestar\database\migration_hu02.sql` | Migración DDL Complementaria | Incorporación de la columna `version_sesion BIGINT NOT NULL DEFAULT 1` en la tabla `usuarios` para invalidación atómica de tokens JWT en logout. |
| **DOC-05** | `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\Requisitos-1.pdf` | Especificación de Requisitos de Software | Catálogo de Requisitos Funcionales (RF-01 a RF-36), Requisitos No Funcionales (RNF-01 a RNF-14), Restricciones de Dominio (R-01 a R-11) y Reglas de Negocio (RN-01 a RN-14). |
| **DOC-06** | `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\Product_Backlog_inicial_del_proyecto.pdf` | Product Backlog Oficial | Definición de Épicas (EP-01 a EP-07) e Historias de Usuario (HU-001 a HU-019), roles asignados, valor de negocio y priorización. |
| **DOC-07** | `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\Historias de Uusuario Refinadas.pdf` | Especificación Refinada de HU | Criterios de Aceptación estructurados en formato BDD/Gherkin (Escenarios Dado/Cuando/Entonces) para validaciones de entrada, control de concurrencia y transiciones de estado. |
| **DOC-08** | `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\Proyecto_de_curso.pdf` | Marco de Proyecto de Curso (UAO) | Lineamientos académicos y metodológicos de calidad de software, buenas prácticas de desarrollo y requisitos de entregables de ingeniería. |

---

## 3. MATRIZ GLOBAL DE CONFORMIDAD DE DIRECTRICES MAESTRAS

Cotejo sistemático de cada sección de `AGENTS.md` contra la implementación real del repositorio:

| Sección `AGENTS.md` | Directriz Contractual | Estado | Resumen de Observaciones y Desviaciones | Severidad |
|---|---|:---:|---|:---:|
| **1. Calidad y Cero Comentarios** | Cero comentarios en código fuente, sin TODOs ni explicaciones superfluas. | **DESVIACIÓN** | El código Java y Svelte en `src/` está limpio de comentarios. No obstante, persisten comentarios XML residuales en `backend/pom.xml`, comentario JSDoc en `frontend/svelte.config.js` y bloques de comentarios en `tsconfig.app.json` y `tsconfig.node.json`. | **BAJA** |
| **1. Calidad y Cero Comentarios** | Tipado estricto, sin librerías no acordadas, sin elipsis ni omisión de métodos. | **DESVIACIÓN** | Se introdujo Lombok en `backend/pom.xml` de forma asimétrica (usado en módulo de servicios pero no en autenticación/usuarios). En frontend se omitió el DTO `LoginRequest`. | **MEDIA** |
| **2. Stack Tecnológico (Backend)** | Java 17/21 LTS, Spring Boot 3.x, Spring Data JPA, Bean Validation, Maven, puerto 8080. | **DESVIACIÓN** | `backend/pom.xml` declara `spring-boot-starter-parent` en versión experimental `4.1.1` e incluye la dependencia `spring-boot-starter-webmvc` en lugar del estándar `spring-boot-starter-web` para Spring Boot 3.x. | **ALTA** |
| **2. Stack Tecnológico (Frontend)** | Svelte, TypeScript estricto, Vite, Tailwind CSS v4, puerto 5173. | **CUMPLE** | Svelte 5.57, TypeScript en modo estricto sin `any`, Vite 8.3, Tailwind CSS v4.3.3 configurado vía `@tailwindcss/vite`. | **CONFORME** |
| **2. Stack Tecnológico (Persistencia)**| MySQL 8.0 Community, 3FN, UTF-8, identificadores UUID `VARCHAR(36)`. | **CUMPLE** | Esquema DDL en 3FN, tablas normalizadas, UUIDs generados como `VARCHAR(36)`, motor InnoDB y constraints relacionales. | **CONFORME** |
| **3. Arquitectura Backend: 3 Capas** | Flujo unidireccional estricto: Controlador -> Servicio -> Repositorio -> Entidad JPA. | **DESVIACIÓN** | 1. La clase de configuración `JwtConfig` accede directamente a `UsuarioRepository` y manipula la entidad `Usuario`.<br>2. `RegistroExceptionHandler` importa directamente la excepción estática interna de `AuthServiceImpl`. | **MEDIA** |
| **3. Arquitectura Backend: Controladores**| Mapeo HTTP semántico, nunca interactúan con entidades/repos, transporte EXCLUSIVO con DTOs. | **DESVIACIÓN** | El endpoint `POST /api/auth/logout` en `AuthController` retorna `Map<String, String>` en vez de un DTO tipado formal (`LogoutResponseDTO`). | **MEDIA** |
| **3. Arquitectura Backend: Servicios** | Separación interfaz/implementación, validaciones de dominio, transaccionalidad, mapeo DTO. | **DESVIACIÓN** | `ServicioServiceImpl` no valida que el `proveedorId` exista en la tabla `proveedores` antes de persistir, delegando la falla a una excepción no controlada de BD. | **ALTA** |
| **3. Arquitectura Backend: Persistencia** | Interfaces `JpaRepository<Entidad, String>` con UUIDs `VARCHAR(36)`. | **CUMPLE** | Repositorios `UsuarioRepository`, `ProveedorRepository`, `ServicioRepository` extienden correctamente de `JpaRepository`. | **CONFORME** |
| **3. Arquitectura Backend: Excepciones** | Centralizado con `@RestControllerAdvice` retornando JSON homogéneo (`timestamp`, `status`, `error`, `message`). | **DESVIACIÓN** | `RegistroExceptionHandler` incumple el formato homogéneo en 5 de sus 6 manejadores, retornando mapas heterogéneos sin `timestamp`, `status` ni `error`. | **ALTA** |
| **4. Frontend: Tipado y DTOs** | TypeScript estricto, sin `any`, espejar los DTOs de Java dentro de `src/types/`. | **DESVIACIÓN** | Falta `LoginRequest` en `src/types/auth.ts`. El campo `categoria` en `src/types/service.ts` se declaró como `string` genérico en vez de unión estricta. | **MEDIA** |
| **4. Frontend: Componentes** | Componentes en PascalCase dentro de `src/views/` o `src/components/`. | **DESVIACIÓN** | No existen las carpetas `src/views/` ni `src/components/`. Todos los formularios (`LoginForm`, `RegistrationForm`, `ServiceForm`) residen en `src/lib/`. | **MEDIA** |
| **4. Frontend: Paleta AURA** | Marfil (`#FAF8F5`), Azul Medianoche (`#0B1528`), Cobre (`#B8785E`). | **DESVIACIÓN CRÍTICA** | Múltiples componentes (`App.svelte`, `LoginForm`, `RegistrationForm`, `ServiceForm`) utilizan clases no institucionales de Tailwind (`rose-*` y `emerald-*`) para alertas y estados. | **ALTA** |
| **4. Frontend: Tipografía** | Serif (`Playfair Display`) en encabezados; Sans-serif (`Plus Jakarta Sans`) en textos/inputs. | **DESVIACIÓN** | El encabezado `<h2>` de `RegistrationForm.svelte` omite la clase de tipografía serif (`font-editorial`), renderizándose en la sans-serif por defecto. | **MEDIA** |
| **5. Restricciones de Dominio (R-01..11)**| R-01 a R-11: Sin procedimientos médicos, solo CLIENTE/PROVEEDOR, sin OAuth externo, sin mapas, trazabilidad simple. | **DESVIACIÓN PARCIAL** | Se cumplen plenamente R-01 a R-10. En R-11, la entidad JPA `Usuario.java` omite el mapeo de la columna `fecha_creacion` existente en la base de datos. | **MEDIA** |
| **6. Checkpoints de Verificación** | Backend compila (`mvn test-compile`) y Frontend verifica tipos/compila (`npm run check` / `npm run build`). | **CUMPLE** | Ambos comandos se ejecutan limpiamente en el entorno de desarrollo y producen código listo para ejecución. | **CONFORME** |

---

## 4. AUDITORÍA EXHAUSTIVA DE BACKEND (`backend/`)

### 4.1 Análisis de Arquitectura de 3 Capas Lógicas
El backend implementa formalmente la división en capas Controlador, Servicio, Repositorio y Entidad. La inyección de dependencias se realiza de manera canónica mediante constructores, garantizando la inmutabilidad de los beans de Spring.

No obstante, se detectaron fisuras en el aislamiento unidireccional:
1. **Acoplamiento de capa web a implementación interna de servicio:** En `RegistroExceptionHandler.java` (línea 5), el manejador web importa directamente la clase `com.bienestar.backend.services.impl.AuthServiceImpl.CredencialesInvalidasException`. Esta excepción es una clase estática interna declarada dentro de la clase de implementación del servicio (`AuthServiceImpl`). Los componentes web deben desacoplarse de las clases concretas en `services.impl.*` y consumir excepciones situadas en un paquete común (`com.bienestar.backend.exceptions`).
2. **Bypass de la capa de servicio en configuración de seguridad:** En `JwtConfig.java` (líneas 43 y 54-57), el validador de token inyecta directamente `UsuarioRepository` y manipula la entidad JPA `Usuario` para validar la versión de sesión (`version_sesion`), eludiendo por completo la capa de servicios (`IAuthService` o `IUsuarioService`).
3. **Colisión de rutas base:** `AuthController.java` y `UsuarioController.java` mapean simultáneamente el prefijo `@RequestMapping("/api/auth")`. Mientras que `UsuarioController` atiende exclusivamente el registro, `AuthController` gestiona login, me y logout, dispersando la cohesión del módulo.

### 4.2 Transporte y Aislamiento de Entidades JPA mediante DTOs
La regla de aislar las entidades de persistencia respecto a las capas externas se cumple en un 95%:
- Los endpoints de registro y creación de servicios reciben DTOs validados con `@Valid` (`RegistroUsuarioRequestDTO`, `ServicioRequestDTO`).
- Las respuestas mapean atributos hacia DTOs de salida (`AuthResponseDTO`, `UsuarioResponseDTO`, `ServicioResponseDTO`), evitando la fuga de hashes de contraseñas o atributos internos.
- **Desviación identificada:** El método `cerrarSesion` en `AuthController.java` (líneas 40-45) retorna un `ResponseEntity<Map<String, String>>` arbitrario con el mensaje `{"message": "La sesión se cerró correctamente"}` en lugar de un DTO de respuesta fuertemente tipado (`LogoutResponseDTO` o `MensajeResponseDTO`).

### 4.3 Manejo Centralizado de Excepciones (`@RestControllerAdvice`)
El manejo de excepciones está centralizado en la clase `RegistroExceptionHandler.java`, pero sufre una desviación estructural grave frente a la Sección 3.4 de `AGENTS.md`.

La directriz exige un contrato JSON homogéneo:
```json
{
  "timestamp": "ISO-8601",
  "status": 400,
  "error": "Bad Request",
  "message": "Detalle del error"
}
```
En la práctica, de los 6 manejadores registrados, **5 devuelven estructuras ad-hoc**:
- `manejarCredencialesInvalidas`: Retorna `Map.of("message", "Las credenciales no son válidas")` (sin `timestamp`, `status`, `error`).
- `manejarValidacion`: Retorna `Map.of("message", "Revisa los datos del registro", "errors", errores)` (sin `timestamp`, `status`, `error`).
- `manejarDatosSegunRol`: Retorna `Map.of("message", ..., "errors", ...)` (sin `timestamp`, `status`, `error`).
- `manejarCorreoDuplicado`: Retorna `Map.of("message", ...)` (sin `timestamp`, `status`, `error`).
- `manejarSolicitudMalFormada`: Retorna `Map.of("message", ...)` (sin `timestamp`, `status`, `error`).
- **Única excepción conforme:** `manejarInvariantesServicio` (líneas 51-57), que sí incluye `timestamp`, `status`, `error` y `message`.

Esta inconsistencia rompe la capacidad del cliente frontend para parsear de manera predecible los errores de red.

### 4.4 Persistencia, JPA, UUIDs y Compatibilidad con MySQL 8.0
- **Identificadores:** Las entidades `Usuario`, `Proveedor` y `Servicio` emplean llaves primarias `String` con longitud 36 (`@Column(length = 36)`), generadas mediante `UUID.randomUUID().toString()`.
- **Integridad:** Las restricciones de clave foránea e índices en `database/schema.sql` están correctamente articuladas.
- **Desviación de trazabilidad (R-11):** La tabla `usuarios` define `fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP`. Sin embargo, la entidad JPA `Usuario.java` omite completamente la propiedad `fechaCreacion`. En consecuencia, la aplicación es incapaz de leer o exponer la marca de tiempo de registro del usuario.

### 4.5 Dependencias, Starter Parent y Control de Librerías (`pom.xml`)
Se identificaron tres irregularidades significativas en el archivo de construcción Maven:
1. **Versión de Spring Boot no autorizada:** `backend/pom.xml` fija el parent en `4.1.1`. `AGENTS.md` estipula con claridad `Spring Boot 3.x`. Spring Boot 4 es una línea no lanzada/experimental que genera advertencias de bytecode en Java 21 y desacopla el proyecto del ecosistema de librerías estables.
2. **Dependencia `spring-boot-starter-webmvc`:** Se incluyó un artefacto no estándar en lugar de la dependencia canónica `spring-boot-starter-web`.
3. **Inclusión no acordada y asimétrica de Lombok:** `pom.xml` incorpora `lombok` (versión provista por parent). Su aplicación en el código es dispar:
   - Se utiliza intensivamente en `Servicio.java`, `ServicioRequestDTO.java` y `ServicioResponseDTO.java`.
   - Se prescinde completamente de él en `Usuario.java`, `Proveedor.java`, `RegistroUsuarioRequestDTO.java` y `LoginRequestDTO.java`, los cuales fueron construidos mediante getters/setters manuales o records.

### 4.6 Regla de Cero Comentarios en Backend
El código Java en `backend/src/` cumple al 100% con la prohibición de comentarios (`//`, `/* */`, `TODO`). No existe una sola línea comentada en las clases de producción ni en las pruebas.
- **Desviación menor:** En `backend/pom.xml`, en la línea 9, permanece un comentario XML generado por el asistente de Spring Initializr:
  ```xml
  <relativePath/> <!-- lookup parent from repository -->
  ```

### 4.7 Restricciones de Dominio (R-01 a R-11) en Backend
- **R-02..R-04 (Exclusión médica):** El DTO `ServicioRequestDTO` aplica una expresión regular estricta (`@Pattern`) que únicamente autoriza cinco categorías cosméticas y de bienestar: `Masajes Corporales`, `Cuidado Facial`, `Manicura & Pedicura`, `Depilación` y `Terapias Holísticas`. En `ServicioServiceTests.java` se verifica mediante pruebas que solicitudes con términos médicos (ej. "Cirugía estética") sean rechazadas con HTTP 400.
- **R-05 (Solo roles CLIENTE y PROVEEDOR):** El enum `RolUsuario` contiene únicamente `CLIENTE` y `PROVEEDOR`. Cualquier otro rol es rechazado por el serializador JSON.
- **R-06 (Autenticación local sin OAuth):** Contraseñas procesadas mediante `BCryptPasswordEncoder`. La tabla `usuarios` almacena el hash con sal. No existen dependencias ni clientes OAuth externos.
- **R-08..R-10 (Sin cálculo geográfico):** Cero librerías de georreferenciación. Las direcciones y barrios se persisten en texto plano.
- **Falta de Validación de Dominio (HU-06):** En `ServicioServiceImpl.java`, el método `registrarServicio` asocia el servicio al `proveedorId` extraído del JWT sin consultar previamente si el proveedor existe en la tabla `proveedores`. Si un usuario con credenciales válidas carece del registro en la tabla de proveedores, la base de datos aborta con una violación de clave foránea (`DataIntegrityViolationException`), produciendo un error interno no manejado.

---

### 4.8 Tabla Detallada de Hallazgos en Backend

| ID | Archivo Afectado | Líneas | Regla Violada (Cita Exacta) | Severidad | Descripción Técnica del Problema | Snippet de Código Infractor | Recomendación de Remediación |
|---|---|:---:|---|:---:|---|---|---|
| **BE-01** | `backend/pom.xml` | 5–10 | `AGENTS.md` Sec. 2: *"Backend: Java 17/21 LTS, Spring Boot 3.x, Spring Data JPA..."* | **ALTA** | El archivo `pom.xml` configura Spring Boot en versión `4.1.1` como parent en lugar de la versión de producción aprobada `3.x`. Esto causa advertencias de reflexión profunda y desalineación de starters. | ```xml<parent><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-parent</artifactId><version>4.1.1</version><relativePath/></parent>``` | Modificar la versión en `<parent>` a una versión oficial de la línea 3.x (ej. `3.3.4` o `3.4.x` estable). |
| **BE-02** | `backend/pom.xml` | 50–52 | `AGENTS.md` Sec. 1: *"Prohibido introducir librerías externas o dependencias que no hayan sido acordadas previamente."* | **MEDIA** | Inclusión de `spring-boot-starter-webmvc` en lugar del starter estándar `spring-boot-starter-web` establecido en la arquitectura de Spring Boot 3.x. | ```xml<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-webmvc</artifactId></dependency>``` | Sustituir la dependencia por `spring-boot-starter-web`. |
| **BE-03** | `backend/pom.xml`, `Servicio.java`, DTOs | `pom.xml`: 60-63; `Servicio.java`: 7, 13-17; DTOs: 9, 13-17 | `AGENTS.md` Sec. 1: *"Código limpio, fuertemente tipado, modular y listo para compilar sin elipsis ni omisión de métodos."* | **MEDIA** | Uso asimétrico e introducción no estandarizada de Lombok. Está presente en el módulo de servicios pero ausente en autenticación y usuarios. Genera advertencias de compilación en Java 21 por acceso a `sun.misc.Unsafe`. | ```java@Getter@Setter@NoArgsConstructor@AllArgsConstructor@Builderpublic class Servicio { ... }``` | Homogeneizar la base de código: o bien prescindir de Lombok utilizando Java Records y constructores estándar, o estandarizar formalmente su uso en toda la solución actualizando `AGENTS.md`. |
| **BE-04** | `backend/pom.xml` | 9 | `AGENTS.md` Sec. 1: *"CERO COMENTARIOS: Prohibido generar código comentado, bloques TODO vacíos o explicaciones superfluas en los archivos fuente."* | **BAJA** | Presencia de un comentario XML residual generado por Spring Initializr en la etiqueta `<relativePath/>`. | ```xml<relativePath/> <!-- lookup parent from repository -->``` | Eliminar el comentario `<!-- lookup parent from repository -->` dejando únicamente `<relativePath/>`. |
| **BE-05** | `backend/src/main/java/.../controllers/RegistroExceptionHandler.java` | 23–26, 29–38, 61–66, 69–71, 74–78 | `AGENTS.md` Sec. 3.4: *"4. Manejo de Excepciones: Centralizado con `@RestControllerAdvice` retornando respuestas JSON homogéneas (`timestamp`, `status`, `error`, `message`)."* | **ALTA** | Cinco manejadores de excepción retornan mapas heterogéneos (`Map<String, String>` o `Map<String, Object>`) que omiten las claves mandatorias `timestamp`, `status` y `error`. Solo un manejador cumple el contrato. | ```java@ExceptionHandler(CredencialesInvalidasException.class)public ResponseEntity<Map<String, String>> manejarCredencialesInvalidas(...) {    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)            .body(Map.of("message", "Las credenciales no son válidas"));}``` | Crear una clase DTO inmutable `ErrorResponseDTO` con campos `timestamp`, `status`, `error`, `message` y `errors` opcional, y retornar esta estructura en todos los `@ExceptionHandler`. |
| **BE-06** | `backend/src/main/java/.../controllers/RegistroExceptionHandler.java` | 5 | `AGENTS.md` Sec. 3: *"Arquitectura Backend (3 capas lógicas estrictas). Flujo unidireccional obligatorio: Controlador -> Servicio -> Repositorio -> Entidad JPA."* | **MEDIA** | La clase controladora `@RestControllerAdvice` acopla la capa web directamente con la implementación interna del servicio al importar `AuthServiceImpl.CredencialesInvalidasException`. | ```javaimport com.bienestar.backend.services.impl.AuthServiceImpl.CredencialesInvalidasException;``` | Extraer `CredencialesInvalidasException` a una clase pública dentro de un paquete dedicado `com.bienestar.backend.exceptions`. |
| **BE-07** | `backend/src/main/java/.../controllers/AuthController.java` | 40–45 | `AGENTS.md` Sec. 3.1: *"El transporte de datos se realiza EXCLUSIVAMENTE mediante DTOs (@Valid RequestDTO y ResponseDTO)."* | **MEDIA** | El endpoint de cierre de sesión (`/api/auth/logout`) retorna una estructura débilmente tipada `Map<String, String>` en lugar de un DTO formal. | ```java@PostMapping("/logout")public ResponseEntity<Map<String, String>> cerrarSesion(@AuthenticationPrincipal Jwt jwt) {    authService.cerrarSesion(jwt.getSubject());    return ResponseEntity.status(HttpStatus.OK)            .body(Map.of("message", "La sesión se cerró correctamente"));}``` | Declarar un DTO de respuesta `LogoutResponseDTO(String message)` o `MensajeResponseDTO(String message)` y utilizarlo como tipo de retorno en el controlador. |
| **BE-08** | `backend/src/main/java/.../config/JwtConfig.java` | 43, 54–57 | `AGENTS.md` Sec. 3: *"Flujo unidireccional obligatorio: Controlador -> Servicio -> Repositorio -> Entidad JPA."* | **MEDIA** | La clase de configuración de seguridad `JwtConfig` inyecta directamente `UsuarioRepository` y manipula la entidad JPA `Usuario` en el validador del token, puenteando la capa de servicio. | ```javaUsuario usuario = usuarioRepository.findById(jwt.getSubject()).orElse(null);if (usuario == null || usuario.getVersionSesion() != version.longValue()) {    return invalidToken();}``` | Delegar la verificación a un método de la capa de servicio (ej. `authService.esVersionSesionValida(userId, version)`) desacoplando la configuración del repositorio. |
| **BE-09** | `backend/src/main/java/.../services/impl/ServicioServiceImpl.java` | 25–50 | `AGENTS.md` Sec. 3.2: *"Lógica de negocio pura, validaciones de dominio y transaccionalidad (@Transactional)."* | **ALTA** | Omisión de validación de dominio previa: no se comprueba la existencia del proveedor en `proveedores` antes de guardar el servicio. Provoca excepciones de clave foránea de base de datos no controladas. | ```javaServicio servicio = Servicio.builder()        .id(UUID.randomUUID().toString())        .proveedorId(proveedorId)        ...        .build();Servicio guardado = servicioRepository.save(servicio);``` | Inyectar `ProveedorRepository` en `ServicioServiceImpl` y validar `if (!proveedorRepository.existsById(proveedorId)) throw new EntidadNoEncontradaException("Proveedor no registrado");` antes de persistir. |
| **BE-10** | `backend/src/main/java/.../entities/Usuario.java` | 10–61 | `AGENTS.md` Sec. 5 (R-11): *"R-11: Trazabilidad simple (`fecha_creacion`)."* y `schema.sql` (línea 13). | **MEDIA** | La entidad JPA `Usuario` omite el atributo `fecha_creacion`, a pesar de que está definida como obligatoria en el esquema relacional (`DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP`). El backend no puede consultar la fecha de alta. | ```java@Entity@Table(name = "USUARIOS")public class Usuario {    @Id private String id;    // fecha_creacion ausente}``` | Mapear el campo en la entidad: `@Column(name = "fecha_creacion", insertable = false, updatable = false) private LocalDateTime fechaCreacion;` con su respectivo getter. |
| **BE-11** | Estructura de paquetes en `backend/.../` | N/A | `docs/GUIA_DESARROLLO.md` Sec. 4: *"DICCIONARIO DE CARPETAS DEL PROYECTO"* | **MEDIA** | Desalineación estructural de paquetes: no existe el paquete `exceptions/` (las excepciones están dispersas en `services/` y `controllers/`), y los DTOs están planos sin los subpaquetes `dto/request/` y `dto/response/`. | N/A (Estructura de directorios) | Crear el paquete `com.bienestar.backend.exceptions/` y reubicar las excepciones y el advice; segmentar DTOs en subcarpetas `dto.request` y `dto.response`. |
| **BE-12** | `AuthController.java` y `UsuarioController.java` | `Auth`: 21; `Usuario`: 15 | `docs/GUIA_DESARROLLO.md` Sec. 2: *"Un `@RestController` dedicado para tu módulo"* | **BAJA** | Dos clases controladoras independientes compiten por la misma ruta base `@RequestMapping("/api/auth")`. `UsuarioController` atiende solo el registro y `AuthController` atiende el resto de operaciones. | ```java// En AuthController: @RequestMapping("/api/auth")// En UsuarioController: @RequestMapping("/api/auth")``` | Unificar los endpoints de autenticación y registro bajo un único `AuthController.java` cohesivo o renombrar `UsuarioController` hacia `/api/usuarios`. |

---

## 5. AUDITORÍA EXHAUSTIVA DE FRONTEND (`frontend/`)

### 5.1 Salud de Compilación, Ejecución y Tipado Estricto
La base de código del frontend fue sometida a análisis estático mediante el compilador de TypeScript y las herramientas de verificación de Svelte:
- **`npm --prefix frontend run check`:** Se ejecutó con resultado totalmente limpio (**0 errores, 0 advertencias**).
- **`npm --prefix frontend run build`:** Compilación de Vite ejecutada en 356 ms sin errores de empaquetado, generando los bundles en `frontend/dist/`.
- **Ausencia total de `any`:** Se inspeccionaron todos los archivos `.ts` y `.svelte` en `frontend/src/`. No existe una sola declaración de tipo `any` ni tipos implícitos. Todas las variables reactivas (`$state`) y propiedades (`$props`) se encuentran explícitamente tipadas.

### 5.2 Estructura y Ubicación de Componentes
La Sección 4 de `AGENTS.md` y la Sección 4 de `GUIA_DESARROLLO.md` establecen con precisión la jerarquía visual:
- `src/views/`: Para pantallas completas correspondientes a Historias de Usuario.
- `src/components/` (o `src/components/common/`): Para widgets y componentes de UI reutilizables.

**Desviación crítica identificada:** En el árbol de directorios de `frontend/src/` **no existen las carpetas `views/` ni `components/`**. Todos los componentes de la aplicación (`LoginForm.svelte`, `RegistrationForm.svelte`, `ServiceForm.svelte`) fueron ubicados dentro de la carpeta genérica `src/lib/`, e importados directamente por `src/App.svelte`.

### 5.3 Sistema de Diseño AURA: Paleta Cromática y Colores No Autorizados
`AGENTS.md` define de manera restrictiva la paleta visual AURA:
1. **Fondo Marfil:** `#FAF8F5` (`bg-[#FAF8F5]`).
2. **Azul Medianoche:** `#0B1528` (`text-[#0B1528]`, `bg-[#0B1528]`).
3. **Cobre:** `#B8785E` (`text-[#B8785E]`, `border-[#B8785E]`).

Aunque las tres variables maestras están correctamente declaradas en `src/app.css` (`--color-aura-sand`, `--color-aura-midnight`, `--color-aura-copper`), **en los componentes se introdujeron colores de la paleta estándar de Tailwind CSS totalmente ajenos a AURA**:
- **Tonos Esmeralda:** `bg-emerald-400` (pulso en `App.svelte`), `border-emerald-300`, `text-emerald-950` (banners de éxito en `RegistrationForm` y `ServiceForm`).
- **Tonos Rosa/Rojo:** `border-rose-300`, `bg-rose-600`, `text-rose-700`, `text-rose-800`, `text-rose-950` (usados masivamente para mensajes de error de validación y alertas en `App.svelte`, `LoginForm.svelte`, `RegistrationForm.svelte` y `ServiceForm.svelte`).

Se contabilizaron más de 18 usos de clases `rose-*` y `emerald-*`, lo cual subvierte la identidad gráfica exclusiva del sistema AURA.

### 5.4 Sistema de Diseño AURA: Tipografía Editorial y Funcional
- **Tipografía Editorial (`Playfair Display` - Serif):** Configurada en `app.css` mediante la clase `.font-editorial`. Se utiliza de forma correcta en los títulos principales `<h1>` de las tres pantallas.
- **Tipografía Funcional (`Plus Jakarta Sans` - Sans-serif):** Configurada como fuente base en el selector `body` y aplicada adecuadamente en textos, botones, inputs y tablas.
- **Desviación detectada:** En `RegistrationForm.svelte` (línea 145), el encabezado de sección `<h2>Información profesional</h2>` omite la clase `font-editorial`, renderizándose en la fuente sans-serif general, lo que incumple la regla: *"Tipografía: Serif (`Playfair Display`) en encabezados"*.

### 5.5 Modularización y Capa de Servicios HTTP
La arquitectura del frontend exige que todas las llamadas de red hacia `/api/...` estén encapsuladas en funciones dentro de `src/services/`.
- El módulo de autenticación cumple la regla: `src/services/auth.ts` encapsula `iniciarSesion`, `registrarUsuario`, `consultarSesion` y `cerrarSesion`.
- **Desviación en HU-06:** En `src/lib/ServiceForm.svelte` (líneas 62–75), el formulario realiza directamente la llamada `fetch(`${apiBase}/services`, ...)` dentro del controlador de evento del componente visual. No existe el archivo `src/services/service.ts`, rompiendo la modularidad y dificultando el testing unitario de la capa de interfaz.

### 5.6 Espejado de DTOs en `src/types/`
Se comprobó la existencia de interfaces de tipos en `src/types/auth.ts` y `src/types/service.ts`. Se detectaron dos fallas de coherencia contractual:
1. **Ausencia del DTO `LoginRequest`:** En `src/types/auth.ts` no se declaró la interfaz correspondiente a `LoginRequestDTO` de Java. Como consecuencia, la función `iniciarSesion(correo, contrasena)` en `src/services/auth.ts` recibe dos parámetros sueltos primitivos en lugar de un objeto fuertemente tipado.
2. **Tipado amplio en categoría de servicio:** En `src/types/service.ts`, la interfaz `ServicioRequest` declara `categoria: string`. En el backend, la categoría está rígidamente acotada a una lista fija de 5 categorías estéticas. En TypeScript debió definirse un tipo unión (`CategoriaServicio = 'Masajes Corporales' | ...`) para evitar que el frontend permita el ingreso de valores no conformes antes del envío.

### 5.7 Regla de Cero Comentarios en Frontend
Los archivos fuente `.svelte` y `.ts` en `frontend/src/` cumplen rigurosamente la regla de cero comentarios.
No obstante, se detectaron residuos en archivos de configuración del proyecto:
- `frontend/svelte.config.js` (línea 1): Comentario JSDoc `/** @type {import("@sveltejs/vite-plugin-svelte").SvelteConfig} */`.
- `frontend/tsconfig.app.json` (líneas 10–15): Bloque de comentarios multilínea generado por Vite explicando `Typecheck JS in .svelte`.
- `frontend/tsconfig.node.json` (líneas 9 y 16): Comentarios `/* Bundler mode */` y `/* Linting */`.

### 5.8 Restricciones de Dominio (R-01 a R-11) en Frontend
- **R-02..R-04 (Sin servicios médicos ni datos de salud):** Los formularios capturan únicamente datos de contacto y servicios cosméticos. No existen campos clínicos.
- **R-05 (Solo roles CLIENTE y PROVEEDOR):** El selector de rol en el registro ofrece exclusivamente las opciones `CLIENTE` y `PROVEEDOR`. No existe interfaz para roles administrativos.
- **R-06 (Autenticación local):** La interfaz ofrece únicamente campos de correo y contraseña; no existen botones ni SDKs de "Iniciar sesión con Google" o redes sociales.
- **R-08..R-10 (Sin mapas):** El perfil del proveedor y los formularios muestran la cobertura en texto plano descriptivo (`"Santiago de Cali: Zonas Sur, Norte, Oeste y Tequendama"`). No se importan scripts de Leaflet ni Google Maps.

---

### 5.9 Tabla Detallada de Hallazgos en Frontend

| ID | Archivo Afectado | Líneas | Regla Violada (Cita Exacta) | Severidad | Descripción Técnica del Problema | Snippet de Código Infractor | Recomendación de Remediación |
|---|---|:---:|---|:---:|---|---|---|
| **FE-01** | `frontend/src/lib/` e imports en `App.svelte` | `App.svelte`: 3–5; ubicación de archivos | `AGENTS.md` Sec. 4: *"Componentes en PascalCase dentro de `src/views/` o `src/components/`."* y `GUIA_DESARROLLO.md` Sec. 4. | **MEDIA** | No existen las carpetas `src/views/` ni `src/components/`. Todos los formularios (`LoginForm`, `RegistrationForm`, `ServiceForm`) residen en la carpeta genérica `src/lib/`. | ```svelteimport LoginForm from './lib/LoginForm.svelte';import RegistrationForm from './lib/RegistrationForm.svelte';import ServiceForm from './lib/ServiceForm.svelte';``` | Crear los directorios `frontend/src/views/` y `frontend/src/components/`, reubicar las pantallas de HU en `views/`, y actualizar las rutas de importación en `App.svelte`. |
| **FE-02** | `frontend/src/App.svelte` | 68, 130 | `AGENTS.md` Sec. 4: *"Paleta visual AURA: Fondo Marfil: `#FAF8F5`, Azul Medianoche: `#0B1528`, Cobre: `#B8785E`."* | **ALTA** | Introducción de clases de colores estándar de Tailwind ajenos a la paleta AURA (`bg-emerald-400`, `border-rose-300`, `text-rose-800`). | ```svelte<span class="inline-block w-2 h-2 rounded-full bg-emerald-400 animate-pulse"></span>...<div class="mt-6 p-4 bg-[#FAF8F5] border border-rose-300 rounded-2xl text-sm text-rose-800" role="alert">``` | Sustituir `bg-emerald-400` por cobre (`bg-[#B8785E]`) o token de estado; reemplazar `border-rose-300` y `text-rose-800` por bordes cobre o tokens semánticos institucionales AURA en `app.css`. |
| **FE-03** | `frontend/src/lib/LoginForm.svelte` | 54, 55, 66, 74 | `AGENTS.md` Sec. 4: Paleta visual AURA (`#FAF8F5`, `#0B1528`, `#B8785E`). | **ALTA** | Uso de utilidades `border-rose-300`, `text-rose-800`, `text-rose-950` y `text-rose-700` para errores de validación de credenciales. | ```svelte<div class="mb-6 p-4 bg-[#FAF8F5] border border-rose-300 rounded-2xl text-sm text-rose-800" role="alert">    <strong class="font-bold block text-rose-950">No se pudo iniciar sesión</strong></div>...<span class="text-xs text-rose-700 mt-1 block">{errores.correo}</span>``` | Rediseñar los mensajes y bordes de validación utilizando acentos en tono cobre AURA (`#B8785E`) y fondos marfil institucionales. |
| **FE-04** | `frontend/src/lib/RegistrationForm.svelte` | 102, 109, 110, 131, 140, 149, 154, 160, 165 | `AGENTS.md` Sec. 4: Paleta visual AURA (`#FAF8F5`, `#0B1528`, `#B8785E`). | **ALTA** | Empleo masivo de clases no autorizadas (`emerald-300`, `emerald-950`, `rose-300`, `rose-700`, `rose-800`, `rose-950`) en alertas de éxito y mensajes de error en 9 líneas distintas. | ```svelte<div class="mb-6 p-4 bg-[#FAF8F5] border border-emerald-300 rounded-2xl text-sm text-emerald-950" role="status">...<div class="mb-6 p-4 bg-[#FAF8F5] border border-rose-300 rounded-2xl text-sm text-rose-800" role="alert">``` | Estandarizar contenedores de éxito y error utilizando exclusivamente tokens AURA (`#0B1528`, `#B8785E`, `#FAF8F5` y `--color-aura-border: #D8CCC3`). |
| **FE-05** | `frontend/src/lib/ServiceForm.svelte` | 146, 147, 160, 161, 163, 164 | `AGENTS.md` Sec. 4: Paleta visual AURA (`#FAF8F5`, `#0B1528`, `#B8785E`). | **ALTA** | Utilización de `border-emerald-300`, `text-emerald-950`, `border-rose-300`, `bg-rose-600`, `text-rose-950` y `text-rose-700` en notificaciones del formulario. | ```svelte<div class="mb-6 p-4 bg-[#FAF8F5] border border-emerald-300 rounded-2xl text-[#0B1528]" role="status">...<div class="w-5 h-5 rounded-full bg-rose-600 text-white ...">!</div>``` | Refactorizar los indicadores y alertas de servicio para adherirse a los colores corporativos AURA. |
| **FE-06** | `frontend/src/lib/ServiceForm.svelte` | 62–75 | `docs/GUIA_DESARROLLO.md` Sec. 4: *"frontend/src/services/ -> Funciones fetch hacia localhost:8080"* y `AGENTS.md` Sec. 1. | **MEDIA** | La petición HTTP `fetch` para guardar el servicio se ejecuta directamente dentro del componente visual, sin modularizarse en la capa de servicios. | ```svelteconst response = await fetch(`${apiBase}/services`, {    method: 'POST',    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${accessToken}` },    body: JSON.stringify(formData)});``` | Crear el módulo `frontend/src/services/service.ts`, implementar la función `crearServicio(servicio, token)` e invocarla desde `ServiceForm.svelte`. |
| **FE-07** | `frontend/src/types/auth.ts` | 1–35 (ausencia de interfaz) | `AGENTS.md` Sec. 4: *"Espejar los DTOs de Java dentro de `src/types/`."* | **MEDIA** | Omisión de la interfaz `LoginRequest` correspondiente a `LoginRequestDTO` de Java. Origina firmas de funciones con parámetros escalares sueltos. | ```typescript// src/types/auth.ts contiene RegistroRequest, AuthResponse, etc., pero NO LoginRequest.// En src/services/auth.ts:export async function iniciarSesion(correo: string, contrasena: string)``` | Declarar `export interface LoginRequest { correo: string; contrasena: string; }` en `src/types/auth.ts` y actualizar la firma en `src/services/auth.ts`. |
| **FE-08** | `frontend/src/types/service.ts` | 3 | `AGENTS.md` Sec. 4: *"Espejar los DTOs de Java dentro de `src/types/`."* | **BAJA** | El campo `categoria` se tipó como `string` amplio, ignorando que el backend valida exclusivamente 5 categorías cosméticas permitidas. | ```typescriptexport interface ServicioRequest {    nombre: string;    categoria: string; // Tipo amplio no restringido    ...}``` | Definir el tipo unión `export type CategoriaServicio = 'Masajes Corporales' \| 'Cuidado Facial' \| 'Manicura & Pedicura' \| 'Depilación' \| 'Terapias Holísticas';` y aplicarlo en la interfaz. |
| **FE-09** | `frontend/src/lib/RegistrationForm.svelte` | 145 | `AGENTS.md` Sec. 4: *"Tipografía: Serif (`Playfair Display`) en encabezados; Sans-serif (`Plus Jakarta Sans`) en textos..."* | **MEDIA** | El elemento `<h2>Información profesional</h2>` omite la clase serif institucional (`font-editorial`), renderizándose en tipografía sans-serif. | ```svelte<h2 class="text-sm font-bold text-[#0B1528]">Información profesional</h2>``` | Añadir la clase `font-editorial` al elemento `<h2>`: `<h2 class="font-editorial text-base font-bold text-[#0B1528]">...</h2>`. |
| **FE-10** | `frontend/svelte.config.js` | 1 | `AGENTS.md` Sec. 1: *"CERO COMENTARIOS: Prohibido generar código comentado, bloques TODO vacíos o explicaciones superfluas en los archivos fuente."* | **BAJA** | Presencia de anotación JSDoc generada por la plantilla base en archivo de configuración. | ```javascript/** @type {import("@sveltejs/vite-plugin-svelte").SvelteConfig} */export default {}``` | Eliminar el bloque de comentario JSDoc. |
| **FE-11** | `frontend/tsconfig.app.json` | 10–15 | `AGENTS.md` Sec. 1: Regla de Cero Comentarios. | **BAJA** | Bloque de comentarios explicativos multilínea en el archivo JSON de configuración TypeScript. | ```json/** * Typecheck JS in `.svelte` and `.js` files by default. * Disable checkJs if you'd like to use dynamic types in JS. * ... */``` | Eliminar las líneas 10 a 15 de comentarios en `tsconfig.app.json`. |
| **FE-12** | `frontend/tsconfig.node.json` | 9, 16 | `AGENTS.md` Sec. 1: Regla de Cero Comentarios. | **BAJA** | Comentarios de encabezado de sección (`/* Bundler mode */` y `/* Linting */`) dentro del archivo JSON. | ```json/* Bundler mode */.../* Linting */``` | Eliminar los comentarios en `tsconfig.node.json`. |
| **FE-13** | `frontend/index.html` y `src/assets/` | `index.html`: 5; directorio de assets | `AGENTS.md` Sec. 1 y `GUIA_DESARROLLO.md` Sec. 1: Código limpio e higiene de proyecto. | **INFORMATIVA** | `index.html` apunta al favicon genérico `/vite.svg` existiendo `public/favicon.svg`; y en `src/assets/` existen imágenes no utilizadas (`hero.png`, `svelte.svg`, `vite.svg`). | ```html<link rel="icon" type="image/svg+xml" href="/vite.svg" />``` | Cambiar la referencia del favicon a `href="/favicon.svg"` y depurar assets huérfanos. |

---

## 6. PLAN DE REMEDIACIÓN Y HOJA DE RUTA PRIORIZADA

Para subsanar el 100% de los hallazgos y alcanzar plena conformidad con `AGENTS.md` sin interrumpir las pruebas existentes, se propone la siguiente hoja de ruta secuencial dividida en tres fases:

```text
┌────────────────────────────────────────────────────────────────────────┐
│  FASE 1: Remediaciones Críticas y de Alta Prioridad (Inmediata)        │
│  - Degradar Spring Boot 4.1.1 -> 3.3.4 en pom.xml                      │
│  - Unificar @RestControllerAdvice con DTO ErrorResponse homogéneo      │
│  - Validar existencia de proveedor en ServicioServiceImpl              │
│  - Sustituir clases rose-* y emerald-* por paleta AURA en Frontend     │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│  FASE 2: Remediaciones de Prioridad Media (Refactorización Estructural) │
│  - Reubicar componentes de src/lib/ a src/views/ y src/components/     │
│  - Desacoplar JwtConfig de UsuarioRepository vía IAuthService          │
│  - Crear src/services/service.ts y desacoplar fetch en ServiceForm     │
│  - Mapear fecha_creacion en entidad Usuario (R-11)                     │
│  - Espejar DTO LoginRequest y tipar CategoriaServicio en TypeScript    │
│  - Retornar LogoutResponseDTO tipado en AuthController                 │
│  - Corregir tipografía font-editorial en encabezado h2 de registro     │
└───────────────────────────────────┬────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│  FASE 3: Remediaciones de Prioridad Baja e Higiene de Repositorio      │
│  - Purgar comentarios XML en pom.xml y JSON en tsconfig.*              │
│  - Reorganizar estructura de paquetes Java (exceptions/, dto.request)  │
│  - Resolver colisión de ruta /api/auth entre Auth y UsuarioController   │
│  - Corregir referencia de favicon y limpiar assets huérfanos           │
└────────────────────────────────────────────────────────────────────────┘
```

### 6.1 Fase 1: Remediaciones Críticas y de Alta Prioridad (Inmediata)
- **Acción 1.1 (BE-01 y BE-02):** En `backend/pom.xml`, cambiar la versión del parent `<version>4.1.1</version>` a la versión estable de Spring Boot 3.x (ej. `3.3.4`). Reemplazar la dependencia `spring-boot-starter-webmvc` por `spring-boot-starter-web`. Ejecutar `mvn clean test-compile` para verificar compatibilidad.
- **Acción 1.2 (BE-05):** Crear el DTO inmutable `ErrorResponseDTO` en el backend con la estructura canónica exigida en `AGENTS.md` Sec. 3.4 (`timestamp`, `status`, `error`, `message`, `errors`). Refactorizar todos los métodos de `RegistroExceptionHandler.java` para que retornen unívocamente este objeto.
- **Acción 1.3 (BE-09):** En `ServicioServiceImpl.java`, inyectar la interfaz `ProveedorRepository`. Antes de instanciar y guardar la entidad `Servicio`, verificar que `proveedorRepository.existsById(proveedorId)` sea verdadero; en caso contrario, arrojar una excepción de entidad no encontrada que devuelva HTTP 404/400 estructurado.
- **Acción 1.4 (FE-02, FE-03, FE-04, FE-05):** En `App.svelte`, `LoginForm.svelte`, `RegistrationForm.svelte` y `ServiceForm.svelte`, erradicar todas las clases `rose-*` y `emerald-*`. Sustituirlas por tokens y utilidades de la paleta AURA: fondo `#FAF8F5`, textos en Azul Medianoche `#0B1528`, acentos en Cobre `#B8785E`, y bordes institucionales `#D8CCC3`.

### 6.2 Fase 2: Remediaciones de Prioridad Media (Refactorización Estructural)
- **Acción 2.1 (FE-01):** Crear las carpetas `frontend/src/views/` y `frontend/src/components/`. Trasladar `LoginForm.svelte`, `RegistrationForm.svelte` y `ServiceForm.svelte` a `src/views/` (o modularizarlos en vistas). Actualizar los imports en `src/App.svelte`.
- **Acción 2.2 (FE-06):** Crear el archivo `frontend/src/services/service.ts`. Exportar la función `crearServicio(servicio: ServicioRequest, token: string): Promise<ServicioResponse>`. Refactorizar `ServiceForm.svelte` para invocar este servicio.
- **Acción 2.3 (BE-08):** Agregar en `IAuthService` el método `boolean esVersionSesionValida(String usuarioId, long versionSesion)`. Modificar `JwtConfig.java` para que inyecte `IAuthService` en lugar de `UsuarioRepository`, restableciendo el flujo unidireccional estricto de 3 capas.
- **Acción 2.4 (BE-10):** En `Usuario.java`, incorporar el atributo `@Column(name = "fecha_creacion", insertable = false, updatable = false) private LocalDateTime fechaCreacion;` con su respectivo getter para garantizar el cumplimiento pleno de la regla R-11.
- **Acción 2.5 (FE-07 y FE-08):** En `frontend/src/types/auth.ts`, declarar la interfaz `LoginRequest`. En `frontend/src/types/service.ts`, definir `CategoriaServicio` como tipo unión de las 5 categorías oficiales y tipar `ServicioRequest.categoria`.
- **Acción 2.6 (BE-06 y BE-07):** Extraer `CredencialesInvalidasException` de `AuthServiceImpl` a una clase pública en el paquete de excepciones. Crear `LogoutResponseDTO` y actualizar el endpoint `/api/auth/logout` de `AuthController.java`.
- **Acción 2.7 (FE-09):** Agregar la clase `.font-editorial` al encabezado `<h2>` de `RegistrationForm.svelte`.

### 6.3 Fase 3: Remediaciones de Prioridad Baja e Higiene de Repositorio
- **Acción 3.1 (BE-04, FE-10, FE-11, FE-12):** Eliminar el comentario XML en la línea 9 de `backend/pom.xml`, el bloque JSDoc en `svelte.config.js`, y los comentarios multilínea en `tsconfig.app.json` y `tsconfig.node.json`.
- **Acción 3.2 (BE-11 y BE-12):** Reestructurar el paquete Java creando `com.bienestar.backend.exceptions/` y subpaquetes `dto.request/` y `dto.response/`. Unificar o renombrar controladores que comparten la ruta `/api/auth`.
- **Acción 3.3 (FE-13):** En `frontend/index.html`, corregir el favicon hacia `/favicon.svg` y eliminar los archivos de imagen sin uso en `src/assets/`.

### 6.4 Matriz de Estimación de Esfuerzo e Impacto

| Fase | Tareas Clave | Impacto Arquitectónico | Esfuerzo Estimado | Riesgo de Regresión |
|---|---|:---:|:---:|:---:|
| **Fase 1 (Inmediata)** | Spring Boot 3.3.4, Advice JSON homogéneo, validación proveedor, purga paleta no AURA. | **CRÍTICO** | 4 - 6 horas | Bajo (cubierto por suites de pruebas) |
| **Fase 2 (Estructural)** | Reubicación a `src/views/`, servicio frontend `service.ts`, desacoplamiento `JwtConfig`, DTOs espejados. | **ALTO** | 3 - 5 horas | Muy Bajo |
| **Fase 3 (Higiene)** | Limpieza de comentarios residuales en XML/JSON, organización de paquetes y favicon. | **MEDIO / ESTÉTICO** | 1 - 2 horas | Nulo |

---

## 7. CONCLUSIÓN Y DICTAMEN DE LA AUDITORÍA

### 7.1 Evaluación Global de Calidad
El proyecto **AURA (Bienestar en Casa)** evidencia un alto rigor de ingeniería en aspectos de bioseguridad, control de dominio y seguridad criptográfica:
- La regla de **Cero Comentarios** fue respetada con disciplina en la totalidad del código fuente de aplicación (`.java`, `.svelte`, `.ts`).
- El tipado estricto en el frontend se cumple al 100% sin recurrir al tipo `any`.
- Las restricciones normativas más delicadas de la plataforma (exclusión médica R-02..R-04, prohibición de roles administrativos R-05, prohibición de OAuth de terceros R-06 y abstención de mapas con cobertura en texto plano R-08..R-10) están rigurosamente blindadas.
- La totalidad de las pruebas unitarias y de integración del backend compilan y superan el 100% de aserciones.

### 7.2 Dictamen Final
Se emite un dictamen de **CONFORMIDAD CONDICIONADA A REMEDIACIÓN ARQUITECTÓNICA**. 

El sistema es funcional y apto para continuar su ciclo de desarrollo, pero requiere la ejecución inmediata de la **Fase 1 del Plan de Remediación** para corregir la versión no estándar de Spring Boot en `pom.xml`, uniformar el contrato de excepciones en la API REST y restablecer la coherencia visual del Sistema de Diseño AURA en el frontend.

La ejecución disciplinada de las remediaciones aquí documentadas garantizará que el producto conserve la máxima calidad de software, mantenibilidad a largo plazo y estricta fidelidad a las especificaciones maestras del proyecto.
