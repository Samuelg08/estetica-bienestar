# INFORME EXHAUSTIVO DE AUDITORÍA TÉCNICA Y DE ARQUITECTURA: BACKEND
**Proyecto:** Bienestar en Casa / AURA  
**Fecha de Auditoría:** 2026-10-01  
**Auditor:** Teamwork Backend Architecture Explorer (`backend_explorer_1`)  
**Documentos Base de Referencia:**  
- `AGENTS.md` (Directrices Maestras de Arquitectura y Desarrollo AURA)  
- `docs/GUIA_DESARROLLO.md` (Guía de Desarrollo, Integración y Contratos Compartidos)  
- `database/schema.sql` (Esquema DDL de Base de Datos MySQL 8.0)  

---

## 1. RESUMEN EJECUTIVO
Se realizó una inspección estática y dinámica exhaustiva de la totalidad de los archivos que componen el backend Java/Spring Boot (`backend/pom.xml`, archivos de configuración, controladores, DTOs, entidades JPA, repositorios, servicios, excepciones, recursos y pruebas unitarias/integración).

El backend se encuentra actualmente en un estado funcionalmente operativo y compila sin errores (`BUILD SUCCESS`, 29 archivos fuente y 3 suites de pruebas que superan 9/9 tests). Sin embargo, se identificaron **12 hallazgos de desviación arquitectónica y normativa**, de los cuales **3 son de Severidad Alta (High)**, **6 de Severidad Media (Medium)** y **3 de Severidad Baja (Low)**.

Las desviaciones críticas se concentran en:
1. **Incompatibilidad de versión del framework en `pom.xml`:** Configuración de `Spring Boot 4.1.1` cuando la directriz maestra exige explícitamente `Spring Boot 3.x`.
2. **Heterogeneidad de respuestas de error en `@RestControllerAdvice`:** Incumplimiento del contrato JSON estándar (`timestamp`, `status`, `error`, `message`) en 5 de 6 manejadores de excepción.
3. **Ausencia de validación de dominio en la asociación Servicio-Proveedor:** El servicio `ServicioServiceImpl` no valida la existencia del proveedor en `PROVEEDORES` antes de guardar, derivando en excepciones no controladas de integridad referencial.
4. **Introducción no estandarizada de librerías externas (Lombok) y comentarios residuales en archivos de configuración.**

---

## 2. MATRIZ CONSOLIDADA DE HALLAZGOS

| ID | Componente / Archivo | Líneas | Regla Afectada | Severidad | Descripción Resumida |
|---|---|---|---|---|---|
| **H-01** | `backend/pom.xml` | 8 | `AGENTS.md` Sec. 2 (Spring Boot 3.x) | **ALTA** | Uso de Spring Boot `4.1.1` en vez de `3.x`. |
| **H-02** | `backend/pom.xml` | 50-52 | `AGENTS.md` Sec. 1 y 2 | **MEDIA** | Inclusión de `spring-boot-starter-webmvc` en vez de `spring-boot-starter-web`. |
| **H-03** | `backend/pom.xml`, `Servicio.java`, DTOs | Múltiples | `AGENTS.md` Sec. 1 (Librerías externas) | **MEDIA** | Uso asimétrico y no estandarizado de Lombok. |
| **H-04** | `backend/pom.xml` | 9 | `AGENTS.md` Sec. 1 (Cero comentarios) | **BAJA** | Comentario XML residual de Spring Initializr. |
| **H-05** | `RegistroExceptionHandler.java` | 23-78 | `AGENTS.md` Sec. 3.4 (Manejo excepciones) | **ALTA** | Respuestas JSON heterogéneas sin `timestamp`, `status`, `error`. |
| **H-06** | `RegistroExceptionHandler.java` | 5 | `AGENTS.md` Sec. 3 (Flujo 3 capas) | **MEDIA** | Acoplamiento web directo a clase interna de `services.impl`. |
| **H-07** | `AuthController.java` | 40-45 | `AGENTS.md` Sec. 3.1 (Uso exclusivo DTOs) | **MEDIA** | Endpoint `/logout` retorna `Map<String, String>` en vez de un DTO. |
| **H-08** | `JwtConfig.java` | 43, 54-57 | `AGENTS.md` Sec. 3 (Flujo 3 capas) | **MEDIA** | Configuración accede directamente a `UsuarioRepository` y entidad JPA. |
| **H-09** | `ServicioServiceImpl.java` | 25-50 | `AGENTS.md` Sec. 3.2 y `GUIA_DESARROLLO.md` | **ALTA** | Omisión de validación de existencia del proveedor antes de persistir. |
| **H-10** | `Usuario.java` | N/A | `AGENTS.md` Sec. 5 (R-11) y `schema.sql` | **MEDIA** | Entidad `Usuario` no mapea el atributo `fecha_creacion`. |
| **H-11** | Estructura de paquetes | N/A | `GUIA_DESARROLLO.md` Sec. 4 | **MEDIA** | Ausencia del paquete `exceptions/` y subcarpetas `dto/request`, `dto/response`. |
| **H-12** | `AuthController.java` y `UsuarioController.java` | 21, 15 | `GUIA_DESARROLLO.md` Sec. 2 | **BAJA** | Colisión de ruta base `@RequestMapping("/api/auth")` entre dos controladores. |

---

## 3. DETALLE EXHAUSTIVO DE DESVIACIONES Y EVIDENCIA DE CÓDIGO

### H-01: Incompatibilidad de versión del framework en `pom.xml` (Spring Boot 4.1.1 vs 3.x)
- **Archivo infractor:** `backend/pom.xml`
- **Líneas:** 5 a 10
- **Código exacto:**
  ```xml
  <parent>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-parent</artifactId>
      <version>4.1.1</version>
      <relativePath/> <!-- lookup parent from repository -->
  </parent>
  ```
- **Regla violada:** `AGENTS.md` - Sección 2:
  > *"Backend: Java 17/21 LTS, Spring Boot 3.x, Spring Data JPA, Bean Validation, Maven (Puerto 8080, prefijo `/api/`)."*
- **Severidad:** **ALTA**
- **Impacto y Razón Técnica:** La configuración del proyecto utiliza `4.1.1` como parent de Spring Boot. Spring Boot 4.x corresponde a hitos experimentales/futuros (la versión LTS de producción acordada es 3.x). Esto introduce artefactos no estandarizados (como `spring-boot-starter-webmvc`), incompatibilidades con agentes de prueba (ej. advertencias de Mockito y ByteBuddy en Java 21/24) y rompe la directriz contractual expresa.

---

### H-02: Dependencia no estándar `spring-boot-starter-webmvc`
- **Archivo infractor:** `backend/pom.xml`
- **Líneas:** 50 a 52
- **Código exacto:**
  ```xml
  <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-webmvc</artifactId>
  </dependency>
  ```
- **Regla violada:** `AGENTS.md` - Sección 1 ("Prohibido introducir librerías externas o dependencias que no hayan sido acordadas previamente") y Sección 2 ("Spring Boot 3.x").
- **Severidad:** **MEDIA**
- **Impacto y Razón Técnica:** En el ecosistema oficial de Spring Boot 3.x, el starter requerido para aplicaciones servlet REST es `spring-boot-starter-web`. La adopción de `spring-boot-starter-webmvc` es un artefacto derivado de la versión 4.x.

---

### H-03: Uso asimétrico e introducción de Lombok sin autorización
- **Archivos infractores:**
  - `backend/pom.xml` (líneas 60-63, 88-94, 103-109)
  - `backend/src/main/java/com/bienestar/backend/entities/Servicio.java` (líneas 7, 13-17)
  - `backend/src/main/java/com/bienestar/backend/dto/ServicioRequestDTO.java` (líneas 9, 13-17)
  - `backend/src/main/java/com/bienestar/backend/dto/ServicioResponseDTO.java` (líneas 3, 7-11)
- **Código exacto:**
  En `pom.xml`:
  ```xml
  <dependency>
      <groupId>org.projectlombok</groupId>
      <artifactId>lombok</artifactId>
      <optional>true</optional>
  </dependency>
  ```
  En `Servicio.java`:
  ```java
  import lombok.*;
  ...
  @Getter
  @Setter
  @NoArgsConstructor
  @AllArgsConstructor
  @Builder
  ```
- **Regla violada:** `AGENTS.md` - Sección 1:
  > *"Prohibido introducir librerías externas o dependencias que no hayan sido acordadas previamente."*
  > *"Código limpio, fuertemente tipado, modular y listo para compilar sin elipsis ni omisión de métodos."*
- **Severidad:** **MEDIA**
- **Impacto y Razón Técnica:** Lombok no forma parte del stack aprobado en la Sección 2 de `AGENTS.md`. Su uso es asimétrico e inconsistente en el repositorio: las clases del módulo de servicios (`Servicio`, `ServicioRequestDTO`, `ServicioResponseDTO`) dependen de Lombok, mientras que los módulos de usuarios y proveedores (`Usuario`, `Proveedor`, `RegistroUsuarioRequestDTO`, `LoginRequestDTO`, `AuthResponseDTO`) están construidos puramente con POJOs estándar y Java Records. Además, Lombok genera advertencias de compilación por invocación de `sun.misc.Unsafe` en JDKs modernos.

---

### H-04: Comentarios en archivo de configuración `pom.xml`
- **Archivo infractor:** `backend/pom.xml`
- **Línea:** 9
- **Código exacto:**
  ```xml
  <relativePath/> <!-- lookup parent from repository -->
  ```
- **Regla violada:** `AGENTS.md` - Sección 1:
  > *"CERO COMENTARIOS: Prohibido generar código comentado, bloques TODO vacíos o explicaciones superfluas en los archivos fuente."*
- **Severidad:** **BAJA**
- **Impacto y Razón Técnica:** Aunque el código fuente Java en `src/main/java` está 100% libre de comentarios (`//`, `/* */`, `TODO`), persiste un comentario XML residual generado por Spring Initializr en `pom.xml`.

---

### H-05: Incumplimiento del contrato JSON homogéneo en `@RestControllerAdvice`
- **Archivo infractor:** `backend/src/main/java/com/bienestar/backend/controllers/RegistroExceptionHandler.java`
- **Líneas:** 23-26, 29-38, 61-66, 69-71, 74-78
- **Código exacto:**
  ```java
  @ExceptionHandler(CredencialesInvalidasException.class)
  public ResponseEntity<Map<String, String>> manejarCredencialesInvalidas(CredencialesInvalidasException exception) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
              .body(Map.of("message", "Las credenciales no son válidas"));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> manejarValidacion(MethodArgumentNotValidException exception) {
      Map<String, String> errores = new LinkedHashMap<>();
      for (FieldError error : exception.getBindingResult().getFieldErrors()) {
          errores.putIfAbsent(error.getField(), error.getDefaultMessage());
      }
      return ResponseEntity.badRequest().body(Map.of(
              "message", "Revisa los datos del registro",
              "errors", errores
      ));
  }

  @ExceptionHandler(DatosRegistroInvalidosException.class)
  public ResponseEntity<Map<String, Object>> manejarDatosSegunRol(DatosRegistroInvalidosException exception) {
      return ResponseEntity.badRequest().body(Map.of(
              "message", exception.getMessage(),
              "errors", exception.getErrores()
      ));
  }

  @ExceptionHandler(CorreoDuplicadoException.class)
  public ResponseEntity<Map<String, String>> manejarCorreoDuplicado(CorreoDuplicadoException exception) {
      return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Map<String, String>> manejarSolicitudMalFormada(HttpMessageNotReadableException exception) {
      return ResponseEntity.badRequest().body(Map.of(
              "message", "La solicitud no es válida. El rol debe ser CLIENTE o PROVEEDOR"
      ));
  }
  ```
- **Regla violada:** `AGENTS.md` - Sección 3.4:
  > *"4. Manejo de Excepciones: Centralizado con `@RestControllerAdvice` retornando respuestas JSON homogéneas (`timestamp`, `status`, `error`, `message`)."*
- **Severidad:** **ALTA**
- **Impacto y Razón Técnica:** Cinco de los seis métodos manejadores de excepción en `RegistroExceptionHandler` devuelven mapas arbitrarios que contienen únicamente `{"message": "..."}` o `{"message": "...", "errors": ...}`, omitiendo completamente las claves obligatorias `timestamp`, `status` y `error`. El único método que cumple la estructura homogénea es `manejarInvariantesServicio` (líneas 51-57). Esta disparidad imposibilita que clientes HTTP y frontend gestionen errores de forma estándar.

---

### H-06: Acoplamiento de la capa web a la implementación interna del servicio
- **Archivo infractor:** `backend/src/main/java/com/bienestar/backend/controllers/RegistroExceptionHandler.java`
- **Línea:** 5
- **Código exacto:**
  ```java
  import com.bienestar.backend.services.impl.AuthServiceImpl.CredencialesInvalidasException;
  ```
  y en `backend/src/main/java/com/bienestar/backend/services/impl/AuthServiceImpl.java` (líneas 89-93):
  ```java
  public static class CredencialesInvalidasException extends RuntimeException {
      public CredencialesInvalidasException() {
          super("Las credenciales no son válidas");
      }
  }
  ```
- **Regla violada:** `AGENTS.md` - Sección 3:
  > *"Arquitectura Backend (3 capas lógicas estrictas). Flujo unidireccional obligatorio: Controlador -> Servicio -> Repositorio -> Entidad JPA."*
- **Severidad:** **MEDIA**
- **Impacto y Razón Técnica:** La clase `RegistroExceptionHandler` (capa web/controlador) importa directamente una clase estática interna definida dentro de `AuthServiceImpl` (capa de implementación de servicio). Los controladores y manejadores web deben depender exclusivamente de contratos o de excepciones ubicadas en un paquete común (`exceptions/`), nunca de la clase concreta `*.services.impl.*`.

---

### H-07: Violación de la regla de transporte exclusivo mediante DTOs en `AuthController`
- **Archivo infractor:** `backend/src/main/java/com/bienestar/backend/controllers/AuthController.java`
- **Líneas:** 40 a 45
- **Código exacto:**
  ```java
  @PostMapping("/logout")
  public ResponseEntity<Map<String, String>> cerrarSesion(@AuthenticationPrincipal Jwt jwt) {
      authService.cerrarSesion(jwt.getSubject());
      return ResponseEntity.status(HttpStatus.OK)
              .body(Map.of("message", "La sesión se cerró correctamente"));
  }
  ```
- **Regla violada:** `AGENTS.md` - Sección 3.1:
  > *"El transporte de datos se realiza EXCLUSIVAMENTE mediante DTOs (@Valid RequestDTO y ResponseDTO)."*
- **Severidad:** **MEDIA**
- **Impacto y Razón Técnica:** En lugar de retornar un DTO tipado (ej. `LogoutResponseDTO` o `MensajeResponseDTO`), el endpoint responde con un `Map<String, String>`. Esto vulnera el principio de tipado fuerte y contratos consistentes entre frontend y backend.

---

### H-08: Bypass de la capa de servicio en la configuración de seguridad (`JwtConfig`)
- **Archivo infractor:** `backend/src/main/java/com/bienestar/backend/config/JwtConfig.java`
- **Líneas:** 43 y 54 a 57
- **Código exacto:**
  ```java
  @Bean
  public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, UsuarioRepository usuarioRepository) {
  ...
      OAuth2TokenValidator<Jwt> sessionVersionValidator = jwt -> {
          ...
          Usuario usuario = usuarioRepository.findById(jwt.getSubject()).orElse(null);
          if (usuario == null || usuario.getVersionSesion() != version.longValue()) {
              return invalidToken();
          }
          return OAuth2TokenValidatorResult.success();
      };
  ```
- **Regla violada:** `AGENTS.md` - Sección 3: Flujo unidireccional estricto entre capas.
- **Severidad:** **MEDIA**
- **Impacto y Razón Técnica:** La clase de configuración `@Configuration JwtConfig` inyecta directamente la interfaz `UsuarioRepository` y manipula la entidad JPA `Usuario` dentro del validador de token, obviando la existencia de la capa de servicios (`IAuthService` / `IUsuarioService`). Debería existir un método en la capa de servicios (ej. `authService.esVersionSesionValida(id, version)`) para no acoplar la configuración de seguridad directamente a la persistencia.

---

### H-09: Falta de validación de existencia del proveedor en `ServicioServiceImpl`
- **Archivo infractor:** `backend/src/main/java/com/bienestar/backend/services/impl/ServicioServiceImpl.java`
- **Líneas:** 25 a 50
- **Código exacto:**
  ```java
  @Override
  @Transactional
  public ServicioResponseDTO registrarServicio(ServicioRequestDTO dto, String proveedorId) {
      Servicio servicio = Servicio.builder()
              .id(UUID.randomUUID().toString())
              .nombre(dto.getNombre().trim())
              .categoria(dto.getCategoria())
              .descripcion(dto.getDescripcion() == null ? null : dto.getDescripcion().trim())
              .duracionMinutos(dto.getDuracionMinutos())
              .precio(dto.getPrecio())
              .estado(dto.getEstado())
              .proveedorId(proveedorId)
              .build();

      Servicio guardado = servicioRepository.save(servicio);
  ```
- **Regla violada:** `AGENTS.md` - Sección 3.2 ("Lógica de negocio pura, validaciones de dominio y transaccionalidad") y `docs/GUIA_DESARROLLO.md` Sección 1.B:
  > *"services/IServicioService.java y services/impl/ServicioServiceImpl.java: Lógica de negocio de la HU-06 (validaciones de precio, duración y asociación al proveedor)."*
- **Severidad:** **ALTA**
- **Impacto y Razón Técnica:** El método `registrarServicio` no inyecta `ProveedorRepository` ni verifica si el `proveedorId` (obtenido del JWT) existe en la tabla `PROVEEDORES`. Dado que la base de datos define la restricción `CONSTRAINT fk_servicios_proveedores FOREIGN KEY (PROVEEDORES_USUARIO_id) REFERENCES PROVEEDORES (USUARIO_id) ON DELETE RESTRICT`, si el usuario autenticado tiene rol proveedor pero su registro de perfil en `PROVEEDORES` no existe o no concuerda, la llamada a `save()` provocará una excepción de integridad de base de datos no controlada (`DataIntegrityViolationException`), devolviendo un error 500 no estructurado al cliente en lugar de un error 400/404 de dominio.

---

### H-10: Omisión del atributo `fecha_creacion` en la entidad `Usuario`
- **Archivo infractor:** `backend/src/main/java/com/bienestar/backend/entities/Usuario.java`
- **Líneas:** 10 a 61
- **Código exacto:**
  La clase `Usuario.java` contiene únicamente:
  ```java
  @Id @Column(name = "id", length = 36, nullable = false) private String id;
  @Column(name = "email", length = 100, nullable = false, unique = true) private String correo;
  @Column(name = "password_hash", length = 255, nullable = false) private String passwordHash;
  @Enumerated(EnumType.STRING) @Column(name = "rol", nullable = false) private RolUsuario rol;
  @Column(name = "version_sesion", nullable = false) private long versionSesion;
  ```
  No existe el atributo `fecha_creacion`. En contraste, `database/schema.sql` (línea 13) define:
  ```sql
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ```
- **Regla violada:** `AGENTS.md` - Sección 5 (R-11):
  > *"R-11: Trazabilidad simple (`fecha_creacion`). Prohibido diseñar tablas complejas de auditoría de transiciones."*
- **Severidad:** **MEDIA**
- **Impacto y Razón Técnica:** La entidad no refleja el esquema relacional completo de trazabilidad simple prescrito en R-11. Aunque Hibernate con `ddl-auto=validate` no falla porque la columna en la BD tiene valor por defecto (`CURRENT_TIMESTAMP`), el backend no tiene capacidad de leer ni consultar la fecha de registro del usuario.

---

### H-11: Desalineación en la estructura de paquetes respecto a `GUIA_DESARROLLO.md`
- **Archivos infractores:**
  - `backend/src/main/java/com/bienestar/backend/controllers/RegistroExceptionHandler.java`
  - `backend/src/main/java/com/bienestar/backend/services/UsuarioServiceExceptions.java`
  - `backend/src/main/java/com/bienestar/backend/dto/*`
- **Regla violada:** `docs/GUIA_DESARROLLO.md` - Sección 4 ("DICCIONARIO DE CARPETAS DEL PROYECTO"):
  ```text
  backend/src/main/java/com/bienestar/backend/
  ├── config/        -> Clases @Configuration (CORS, Seguridad)
  ├── controllers/   -> Clases @RestController (rutas /api/...)
  ├── dto/request/   -> DTOs de entrada con @Valid
  ├── dto/response/  -> DTOs de salida retornados al frontend
  ├── entities/      -> Modelos @Entity de persistencia JPA
  ├── exceptions/    -> Clases de excepción y @RestControllerAdvice
  ├── repositories/  -> Interfaces JpaRepository
  └── services/      -> Interfaces de negocio (ej. IServicioService)
      └── impl/      -> Clases @Service con la lógica transaccional
  ```
- **Severidad:** **MEDIA**
- **Impacto y Razón Técnica:**
  1. El paquete `exceptions/` no existe. El `@RestControllerAdvice` está alojado en `controllers/` y las excepciones están dispersas en `services/` y `services/impl/`.
  2. Los subpaquetes `dto/request/` y `dto/response/` no existen; todos los DTOs están planos bajo `com.bienestar.backend.dto`.
  3. El archivo `config/CorsConfig.java` referenciado en la guía no existe, ya que su lógica fue integrada dentro de `SecurityConfig.java`.

---

### H-12: Coexistencia de dos controladores en la misma ruta base (`/api/auth`)
- **Archivos infractores:**
  - `backend/src/main/java/com/bienestar/backend/controllers/AuthController.java` (línea 21: `@RequestMapping("/api/auth")`)
  - `backend/src/main/java/com/bienestar/backend/controllers/UsuarioController.java` (línea 15: `@RequestMapping("/api/auth")`)
- **Regla violada:** `docs/GUIA_DESARROLLO.md` - Sección 2:
  > *"Un `@RestController` dedicado para tu módulo (ej. `ClientController.java` para `/api/clients`)."*
- **Severidad:** **BAJA**
- **Impacto y Razón Técnica:** `UsuarioController` atiende exclusivamente `POST /api/auth/register` mientras que `AuthController` atiende `/api/auth/login`, `/api/auth/me` y `/api/auth/logout`. Aunque Spring MVC resuelve los métodos HTTP sin conflicto en tiempo de ejecución, fragmentar el mismo prefijo de API en múltiples clases controladoras genera confusión arquitectónica y dispersión en la documentación de endpoints.

---

## 4. AUDITORÍA ESPECÍFICA DE RESTRICCIONES DE DOMINIO (R-01 A R-11)

| Restricción | Descripción | Estado | Evidencia Observada |
|---|---|---|---|
| **R-01** | Catálogo acotado a belleza y bienestar | **CUMPLE** | `ServicioRequestDTO` (líneas 25-29) valida por regex únicamente las 5 categorías permitidas: *Masajes Corporales, Cuidado Facial, Manicura & Pedicura, Depilación, Terapias Holísticas*. |
| **R-02 a R-04** | Prohibido procedimientos médicos/clínicos/curativos o historias de salud | **CUMPLE** | No existen tablas, entidades ni campos médicos. `ServicioServiceTests` (líneas 55-57) valida que "Cirugía estética" sea rechazada. |
| **R-05** | Solo roles `CLIENTE` y `PROVEEDOR` (sin admin) | **CUMPLE** | `RolUsuario.java` define exclusivamente `CLIENTE` y `PROVEEDOR`. `RegistroExceptionHandler` fuerza el mensaje: "El rol debe ser CLIENTE o PROVEEDOR". |
| **R-06** | Autenticación local mediante correo y contraseña (sin OAuth externo) | **CUMPLE** | Contraseñas protegidas mediante BCrypt (`PasswordEncoderConfig`), validación contra tabla local `USUARIOS`. No hay integraciones con Google, Facebook ni GitHub. |
| **R-07** | Invalidación de sesión mediante versión de sesión | **CUMPLE** | `Usuario.versionSesion` incrementada atómicamente en BD (`incrementarVersionSesion`) e incorporada como claim en el JWT validado por `JwtConfig`. |
| **R-08 a R-10** | Prohibición de mapas externos (Google Maps, Leaflet); zonas como texto plano | **CUMPLE** | Cero dependencias geográficas o de mapas en backend. |
| **R-11** | Trazabilidad simple (`fecha_creacion`), sin auditoría compleja de transiciones | **CUMPLE PARCIAL** | La BD incluye `fecha_creacion DATETIME` y no hay tablas complejas de auditoría. Sin embargo, la entidad JPA `Usuario.java` no mapea la columna (reportado en H-10). |

---

## 5. RECOMENDACIONES TÉCNICAS PRIORIZADAS

1. **Ajustar `backend/pom.xml` a Spring Boot 3.x:**
   - Cambiar parent version a `3.3.4` (o la versión 3.x estable más reciente).
   - Reemplazar `spring-boot-starter-webmvc` por `spring-boot-starter-web`.
   - Evaluar si se retira Lombok o si se formaliza como dependencia aprobada en `AGENTS.md` homogeneizando su adopción en todos los DTOs y entidades.
   - Eliminar el comentario XML residual en la línea 9 de `pom.xml`.

2. **Homogeneizar el manejo de excepciones:**
   - Crear una clase DTO inmutable `ErrorResponseDTO(Instant timestamp, int status, String error, String message, Map<String, String> errors)`.
   - Mover `RegistroExceptionHandler` a `com.bienestar.backend.exceptions.GlobalExceptionHandler` y refactorizar cada `@ExceptionHandler` para retornar siempre dicho DTO.
   - Mover `CredencialesInvalidasException`, `CorreoDuplicadoException` y `DatosRegistroInvalidosException` al paquete `exceptions/`.

3. **Fortalecer la lógica de negocio en `ServicioServiceImpl`:**
   - Inyectar `ProveedorRepository` en `ServicioServiceImpl`.
   - Validar `if (!proveedorRepository.existsById(proveedorId)) throw new EntidadNoEncontradaException("Proveedor no registrado");` antes de persistir.

4. **Completar mapeo de entidad `Usuario.java`:**
   - Agregar `@Column(name = "fecha_creacion", insertable = false, updatable = false) private LocalDateTime fechaCreacion;`.

5. **Alinear estructura de paquetes con `GUIA_DESARROLLO.md`:**
   - Reorganizar DTOs en `dto.request` y `dto.response`.
   - Crear DTO tipado para la respuesta de cierre de sesión (`LogoutResponseDTO`).
