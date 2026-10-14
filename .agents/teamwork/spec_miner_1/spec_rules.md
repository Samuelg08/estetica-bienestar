# CATÁLOGO MAESTRO DE ESPECIFICACIONES, REGLAS ARQUITECTURALES Y REQUISITOS (AURA)

> **Documento Generado por:** Specification Miner (`spec_miner_1`)  
> **Fecha de Emisión:** 2026-10-01  
> **Estado:** Autorizado / Referencia Absoluta para Auditoría y Desarrollo  
> **Fuentes de Autoridad Primaria:**
> 1. `c:\estetica-bienestar\AGENTS.md` (Directrices Maestras de Arquitectura y Desarrollo AURA)
> 2. `c:\estetica-bienestar\docs\GUIA_DESARROLLO.md` (Guía de Desarrollo, Integración y Contratos Compartidos)
> 3. `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\Proyecto_de_curso.pdf` (Documento Base de Proyecto de Curso - UAO)
> 4. `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\Requisitos-1.pdf` (Especificación de Requisitos de Software: RF-01..36, RNF-01..14, R-01..11, RN-01..14)
> 5. `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\Product_Backlog_inicial_del_proyecto.pdf` (Product Backlog Inicial: Épicas EP-01..07, Historias HU-01..19)
> 6. `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\Historias de Uusuario Refinadas.pdf` (Criterios de Aceptación Gherkin y Condiciones de Desarrollo HU-001..019)
> 7. `c:\estetica-bienestar\database\schema.sql` y `database/migration_hu02.sql` (Esquema relacional formal)

---

## 1. REGLAS DE ORO DE CALIDAD E INGENIERÍA DE SOFTWARE

| # | Regla | Descripción | Ámbito / Aplicabilidad |
|---|-------|-------------|-------------------------|
| **Q-01** | **Cero Comentarios** | Está estrictamente prohibido generar código comentado, bloques `TODO` vacíos o explicaciones superfluas dentro de los archivos de código fuente (`.java`, `.ts`, `.svelte`, `.sql`). El código debe ser autoexplicativo mediante nombres expresivos. | Backend, Frontend, Scripts SQL |
| **Q-02** | **Tipado Estricto** | Prohibido el uso de tipos implícitos o el tipo `any` en TypeScript. En Java se deben utilizar tipos explícitos, genéricos y colecciones tipadas sin raw types. Espejado obligatorio de DTOs en `src/types/`. | Backend (Java), Frontend (TypeScript) |
| **Q-03** | **Dependencias No Autorizadas** | Prohibido introducir librerías externas o dependencias que no hayan sido acordadas previamente en el stack base (Spring Boot Starter, MySQL Connector, Lombok, Tailwind v4, Vite). Se prohíbe el uso de bibliotecas no aprobadas (ej. bibliotecas externas de mapas, clientes OAuth pesados no acordados, utilitarios no autorizados). | Backend (`pom.xml`), Frontend (`package.json`) |
| **Q-04** | **Completitud de Implementación** | Código limpio, modular y listo para compilar sin elipsis, métodos mock inconclusos o firmas con cuerpo vacío (`throw UnsupportedOperationException`). | Backend, Frontend |
| **Q-05** | **Modularidad y Separación** | Cumplimiento del 90% de aislamiento modular por HU. Archivos nuevos por HU en lugar de sobrecargar archivos existentes sin necesidad. | Repositorio general |
| **Q-06** | **Limpieza de Trazas de Depuración** | Prohibido dejar `console.log`, `console.debug`, `System.out.println` o trazas manuales en commits de producción o integración. | Backend, Frontend |

---

## 2. STACK TECNOLÓGICO Y ENTORNOS DE EJECUCIÓN

| Componente | Tecnología Seleccionada | Versión / Entorno | Puerto / Ruta Base | Restricciones Específicas |
|------------|-------------------------|-------------------|--------------------|----------------------------|
| **Lenguaje Backend** | Java | Java 17 o 21 LTS | N/A | Tipado estricto, records o clases DTO limpias con Lombok. |
| **Framework Backend** | Spring Boot | 3.x (Spring Data JPA, Bean Validation, Spring Security) | Puerto `8080`, Prefijo `/api/` | Enrutamiento REST bajo `/api/...`. Habilitación de CORS para `http://localhost:5173`. |
| **Persistencia** | MySQL Community Edition | 8.0 (Motor InnoDB, 3FN) | Puerto `3306`, BD `bienestar_en_casa` | Charset `utf8mb4`, Collate `utf8mb4_unicode_ci`. Llaves primarias y foráneas UUID `VARCHAR(36)`. |
| **Framework Frontend** | Svelte | Svelte 5 / Runes | Puerto `5173` | Componentes con `<script lang="ts">`. |
| **Lenguaje Frontend** | TypeScript | Modo estricto | N/A | Prohibido `any`. Contratos de DTO espejados en `src/types/`. |
| **Bundler / Build** | Vite | Última estable | N/A | Configuración con `@sveltejs/vite-plugin-svelte` y `@tailwindcss/vite`. |
| **Framework CSS** | Tailwind CSS | v4.x | N/A | Tokens y clases de diseño AURA configurados en `src/app.css`. |

---

## 3. ARQUITECTURA BACKEND (3 CAPAS LÓGICAS ESTRICTAS)

### Flujo Unidireccional Obligatorio
```text
Controlador (@RestController) ──► Servicio (IServicioService / Impl) ──► Repositorio (JpaRepository) ──► Entidad JPA (@Entity)
```

### Reglas Estrictas por Capa

1. **Capa de Controladores (`@RestController` en `backend/.../controllers/`):**
   - Exclusivos para mapeo HTTP semántico bajo `/api/...`, autorización y retorno de estados HTTP semánticos (`200 OK`, `201 Created`, `400 Bad Request`, `404 Not Found`).
   - **PROHIBICIÓN ABSOLUTA:** NUNCA deben inyectar ni interactuar directamente con Entidades JPA (`@Entity`) ni con Repositorios (`JpaRepository`).
   - El transporte de datos bidireccional se realiza EXCLUSIVAMENTE mediante DTOs anotados con Bean Validation (`@Valid RequestDTO` de entrada y `ResponseDTO` de salida).
2. **Capa de Servicios (`@Service` en `backend/.../services/` e `impl/`):**
   - Separación estricta entre contrato (interfaz Java `IService`) e implementación concreta (`ServiceImpl`).
   - Aloja la lógica de negocio pura, validaciones de dominio, transaccionalidad atómica (`@Transactional`) y control de concurrencia.
   - Responsable exclusiva del mapeo bidireccional DTO `<->` Entidad JPA.
3. **Capa de Persistencia (`@Repository` en `backend/.../repositories/`):**
   - Interfaces que extienden `JpaRepository<Entidad, String>` con identificadores UUID de tipo `VARCHAR(36)`.
   - Consultas derivadas o JPQL tipadas. Prohibida la lógica de negocio en consultas SQL.
4. **Manejo Centralizado de Excepciones (`@RestControllerAdvice` en `backend/.../exceptions/`):**
   - Respuestas JSON de error homogéneas con la siguiente estructura formal:
     ```json
     {
       "timestamp": "2026-10-01T12:00:00Z",
       "status": 400,
       "error": "Bad Request",
       "message": "Descripción detallada del error de validación o regla de negocio violada"
     }
     ```

---

## 4. FRONTEND Y SISTEMA DE DISEÑO AURA

| Atributo | Especificación Formal | Token / Clase CSS | Regla de Aplicación |
|----------|-----------------------|-------------------|---------------------|
| **Fondo Marfil** | `#FAF8F5` | `bg-[#FAF8F5]` (`--color-aura-sand`) | Fondo general de páginas, tarjetas de contraste suave y paneles. |
| **Azul Medianoche** | `#0B1528` | `text-[#0B1528]`, `bg-[#0B1528]` (`--color-aura-midnight`) | Textos de alto contraste, encabezados, botones de acción primaria y navbar. |
| **Cobre AURA** | `#B8785E` | `text-[#B8785E]`, `border-[#B8785E]`, `bg-[#B8785E]` (`--color-aura-copper`) | Acentos visuales, bordes activos, estados hover, insignias y botones secundarios. |
| **Tipografía Editorial** | `Playfair Display` (Serif) | `font-serif` | Encabezados de página, títulos de sección, marcas y logotipos. |
| **Tipografía Funcional** | `Plus Jakarta Sans` (Sans-serif) | `font-sans` | Cuerpo de texto, etiquetas de formularios, inputs, botones y tablas. |
| **Nomenclatura Componentes**| PascalCase | Ej. `ServiceForm.svelte`, `LoginForm.svelte` | Ubicados en `src/views/` (pantallas completas) o `src/components/` (widgets reutilizables). |
| **Espejado de Tipos** | Interfaces TypeScript en `src/types/` | `src/types/auth.ts`, `src/types/service.ts` | Deben replicar exactamente los DTOs de entrada y salida del backend sin usar `any`. |

---

## 5. RESTRICCIONES EXPLÍCITAS DE DOMINIO (OUT OF SCOPE: R-01 A R-11)

| Código | Restricción | Descripción y Alcance | Regla de Exclusión / Prohibición |
|--------|-------------|-----------------------|----------------------------------|
| **R-01** | **Tipo de Producto** | La solución debe desarrollarse estrictamente como un Producto Mínimo Viable (PMV) de una aplicación web. | No construir aplicaciones móviles nativas, paneles de administración pesados ni arquitecturas innecesariamente dispersas. |
| **R-02** | **Dominio Exclusivo** | El sistema se limitará exclusivamente a servicios de estética, bienestar y masajes no médicos prestados a domicilio. | Prohibido abarcar servicios médicos, fisioterapéuticos clínicos, de peluquería invasiva o procedimientos quirúrgicos. |
| **R-03** | **Exclusión de Servicios Médicos** | El sistema no gestionará servicios médicos, diagnósticos clínicos ni tratamientos curativos o terapéuticos regulados por salud pública. | Ningún servicio puede catalogarse o comercializarse bajo terminología de prescripción médica. |
| **R-04** | **Exclusión de Datos Clínicos** | El sistema no recolectará ni almacenará historias clínicas, antecedentes médicos, alergias patológicas, diagnósticos ni datos clínicos de los usuarios. | Prohibido crear tablas, campos o formularios para captura de información de salud protegida. |
| **R-05** | **Roles Exclusivos (Cliente / Proveedor)** | El PMV contará únicamente con dos roles de usuario: `CLIENTE` y `PROVEEDOR`. | **ESTRICTAMENTE PROHIBIDO** diseñar, registrar o codificar roles de Administrador, Superusuario, Moderador o Staff. |
| **R-06** | **Registro y Autenticación Local** | Registro e inicio de sesión manuales mediante correo electrónico y contraseña almacenada con hash seguro con sal. | **PROHIBIDO** el uso de proveedores OAuth externos (Google, Facebook, Apple, GitHub) o inicio de sesión con redes sociales. |
| **R-07** | **Comunicación Exclusiva API REST** | La comunicación entre el frontend web y el backend se realizará únicamente mediante una API REST sin acoplamientos cerrados. | Prohibido el uso de GraphQL, gRPC o acoplamientos basados en estado de sesión en memoria del servidor. |
| **R-08** | **Cobertura Geográfica Orientativa** | Las ciudades, barrios o sectores registrados por el proveedor tendrán carácter puramente orientativo e informativo. | Se registran en texto plano (ej. nombres de comunas o barrios de Santiago de Cali). |
| **R-09** | **Exclusión de Cálculo Geográfico** | El sistema no utilizará APIs de mapas externas (Google Maps, Leaflet, Mapbox), coordenadas lat/long, cálculo de distancias ni validación automática de cobertura. | Prohibido integrar geolocalización automática o librerías cartográficas. |
| **R-10** | **Decisión Humana de Cobertura** | El proveedor es el único responsable de revisar la dirección escrita por el cliente y decidir si presta o no el servicio en dicha ubicación. | El sistema nunca debe rechazar o aceptar solicitudes basándose en reglas geográficas automáticas. |
| **R-11** | **Trazabilidad Simple (Sin Historial Complejo)**| El sistema conservará únicamente el estado actual y las marcas de tiempo principales (`fecha_creacion`, `fecha_ultima_actualizacion`). | **PROHIBIDO** diseñar tablas complejas de auditoría histórica de transiciones de estados o logs de auditoría relacionales. |

---

## 6. REGLAS DE NEGOCIO PRINCIPALES DEL DOMINIO (RN-01 A RN-14)

```text
                                       ┌─────────────────────────┐
                                       │   SOLICITUD: Pendiente  │
                                       └────────────┬────────────┘
                                                    │
                   ┌────────────────────────────────┼────────────────────────────────┐
                   │                                │                                │
                   ▼ (Proveedor Acepta)             ▼ (Proveedor Rechaza)            ▼ (Proveedor Propone Horario)
       ┌─────────────────────────┐      ┌─────────────────────────┐      ┌─────────────────────────┐
       │    RESERVA: Aceptada    │      │   SOLICITUD: Rechazada  │      │   SOLICITUD: Sugerida   │
       └────────────┬────────────┘      │    (Motivo Obligatorio) │      └────────────┬────────────┘
                    │                   └─────────────────────────┘                   │
      ┌─────────────┴─────────────┐                                      ┌────────────┴────────────┐
      │                           │                                      │                         │
      ▼ (Servicio completado)     ▼ (Cancelada por Cliente/Proveedor)    ▼ (Cliente Acepta)        ▼ (Cliente Rechaza)
┌───────────┐           ┌─────────────────────────┐          ┌───────────────────────┐ ┌─────────────────────────┐
│Completada │           │   RESERVA: Cancelada    │          │   RESERVA: Aceptada   │ │   SOLICITUD: Cancelada  │
└───────────┘           │  (Motivo Obligatorio)   │          └───────────────────────┘ └─────────────────────────┘
                        └─────────────────────────┘
```

| Código | Nombre de la Regla | Formulación Formal y Condiciones |
|--------|---------------------|-----------------------------------|
| **RN-01** | **Estado Inicial de Solicitud** | Toda nueva solicitud de servicio creada por un cliente debe registrarse en estado `Pendiente`. |
| **RN-02** | **Autoridad sobre Solicitud Recibida** | Solamente el proveedor destinatario de la solicitud tiene autorización para aceptarla, rechazarla o proponer una contrapropuesta de horario. |
| **RN-03** | **Justificación Obligatoria de Rechazo** | Toda solicitud rechazada por el proveedor debe contener obligatoriamente el motivo del rechazo registrado. |
| **RN-04** | **Transición a Sugerida por Contrapropuesta** | Cuando el proveedor propone un horario alternativo, la solicitud pasa inmediatamente al estado `Sugerida` conservando la nueva fecha y hora propuesta. |
| **RN-05** | **Autoridad sobre Contrapropuesta** | Solamente el cliente emisor original de la solicitud tiene autorización para aceptar o rechazar la contrapropuesta de horario enviada por el proveedor. |
| **RN-06** | **Aceptación de Contrapropuesta** | Cuando el cliente acepta la contrapropuesta, la solicitud pasa inmediatamente al estado `Aceptada`. |
| **RN-07** | **Rechazo de Contrapropuesta** | Cuando el cliente rechaza la contrapropuesta de horario, la solicitud pasa inmediatamente al estado `Cancelada`. |
| **RN-08** | **Ciclo de Vida de Reserva Aceptada** | Una reserva en estado `Aceptada` solo puede transicionar posteriormente a `Completada` (tras prestar el servicio) o a `Cancelada` (por el cliente o el proveedor). |
| **RN-09** | **Justificación Obligatoria de Cancelación** | Cualquier cancelación realizada por el cliente o el proveedor (sobre solicitudes o reservas) debe incluir obligatoriamente el motivo de cancelación. |
| **RN-10** | **Cálculo del Periodo Ocupado de Reserva** | El periodo ocupado de una reserva se calcula de forma determinista sumando a la fecha y hora de inicio la duración en minutos conservada del servicio: `fecha_fin = fecha_inicio + duracion_minutos_conservada`. |
| **RN-11** | **Prevención de Solapamiento de Reservas** | Un proveedor no puede tener dos reservas en estado `Aceptada` cuyos intervalos de tiempo se intersequen (`[inicioA, finA) ∩ [inicioB, finB) ≠ ∅`). |
| **RN-12** | **Revalidación Atómica de Disponibilidad** | El no solapamiento y la disponibilidad deben revalidarse obligatoriamente de forma atómica en el backend tanto al momento en que el proveedor intenta aceptar una solicitud como cuando el cliente intenta aceptar un horario sugerido. |
| **RN-13** | **Inmutabilidad de Condiciones (Snapshot)** | Al crear una solicitud, el sistema debe registrar una copia instantánea del nombre, precio y duración del servicio. Cualquier modificación posterior en el catálogo del proveedor NO alterará los valores conservados en las solicitudes o reservas ya existentes. |
| **RN-14** | **Responsabilidad Humana sobre Ubicación** | La viabilidad del desplazamiento hacia la dirección del cliente es potestad y responsabilidad exclusiva del proveedor; el sistema no la valida ni la rechaza de oficio. |

---

## 7. REQUISITOS NO FUNCIONALES (RNF-01 A RNF-14)

| Categoría | Código | Requisito | Especificación Formal |
|-----------|--------|-----------|------------------------|
| **Seguridad** | **RNF-01** | **Protección de Contraseñas** | Las contraseñas deben almacenarse mediante una función hash criptográfica irreversible con sal (BCrypt). Prohibido texto plano o cifrado reversible. |
| **Seguridad** | **RNF-02** | **Protección de la API REST** | Todos los endpoints que procesen o expongan información protegida deben exigir autenticación válida (JWT en cabecera `Authorization: Bearer <token>`). |
| **Seguridad** | **RNF-03** | **Autorización y Propiedad de Recursos** | El backend debe comprobar estrictamente el rol (`CLIENTE` o `PROVEEDOR`), la identidad del token y la relación de propiedad con el recurso antes de permitir la operación. |
| **Seguridad** | **RNF-04** | **Validación de Datos en Backend** | Los datos deben validarse en el frontend para UX, pero la validación exhaustiva con Bean Validation en el backend es obligatoria e infranqueable. |
| **Seguridad** | **RNF-05** | **Seguridad en Recuperación de Claves** | Los códigos OTP o enlaces temporales deben tener vigencia limitada, ser de un solo uso e invalidarse al ser consumidos o al generarse una nueva solicitud. |
| **Rendimiento**| **RNF-06** | **Tiempos de Respuesta** | Operaciones habituales de consulta, registro y actualización deben responder dentro del umbral de rendimiento aceptable del PMV. |
| **Rendimiento**| **RNF-07** | **Carga Concurrente** | El backend y la persistencia deben soportar concurrencia sin inconsistencias de reserva ni carreras críticas. |
| **Rendimiento**| **RNF-08** | **Eficiencia en Consultas** | Consultas a catálogo, disponibilidad, solicitudes y reservas deben usar índices sobre llaves foráneas y campos clave de filtrado. |
| **Escalabilidad**|**RNF-09** | **Crecimiento de Capacidad** | La arquitectura debe permitir escalamiento de procesamiento sin alterar la lógica de negocio nuclear. |
| **Escalabilidad**|**RNF-10** | **Independencia de Estado Local (Stateless)** | La API REST debe ser sin estado en memoria (stateless), permitiendo que cualquier réplica atienda peticiones con token. |
| **Mantenibilidad**|**RNF-11**| **Organización de Código** | Organización estricta en 3 capas lógicas desacopladas: Controlador, Servicio, Repositorio, Entidad. |
| **Mantenibilidad**|**RNF-12**| **Separación de Responsabilidades** | La lógica de negocio jamás debe estar en controladores, entidades, repositorios ni en la vista frontend. |
| **Mantenibilidad**|**RNF-13**| **Documentación Técnica** | Disponibilidad de manuales de configuración, despliegue y scripts DDL limpios. |
| **Mantenibilidad**|**RNF-14**| **Documentación de la API** | Documentación de operaciones REST mediante OpenAPI/Swagger o equivalente (`/swagger-ui.html`). |

---

## 8. CATÁLOGO COMPLETO DE ÉPICAS E HISTORIAS DE USUARIO (EP-01 A EP-07, HU-001 A HU-019)

| Épica | Historia de Usuario | Título Oficial | Rol Principal | RF Vinculados | Criterio Central de Negocio |
|-------|---------------------|----------------|---------------|---------------|------------------------------|
| **EP-01 Acceso y Gestión de Cuenta** | **HU-001** | Registro de usuario según rol | Persona interesada | RF-01 | Selección excluyente de rol `CLIENTE` o `PROVEEDOR`, email válido único, password hash con sal. |
| **EP-01 Acceso y Gestión de Cuenta** | **HU-002** | Gestión de inicio y cierre de sesión | Cliente / Proveedor | RF-02, RF-03, RF-06 | Validación de credenciales sin revelar cuál falló, emisión de token, cierre con invalidación de sesión (`version_sesion`). |
| **EP-01 Acceso y Gestión de Cuenta** | **HU-003** | Recuperación y restablecimiento de contraseña | Cliente / Proveedor | RF-04, RF-05 | OTP/enlace temporal al email registrado, expiración, un solo uso, respuesta neutra si email no existe. |
| **EP-02 Gestión de Perfiles y Zonas** | **HU-004** | Consulta y actualización del perfil del cliente | Cliente | RF-06, RF-07 | Consulta/edición de datos personales y dirección principal. Prohibido acceso a perfiles ajenos. |
| **EP-02 Gestión de Perfiles y Zonas** | **HU-005** | Gestión del perfil profesional y zonas de atención del proveedor | Proveedor | RF-06, RF-08, RF-09 | Perfil profesional, zonas en texto plano de carácter orientativo (sin cálculo de distancias ni mapas). |
| **EP-03 Administración del Catálogo**| **HU-006** | Registro de un servicio en el catálogo | Proveedor | RF-06, RF-10 | Nombre (<=30), categoría (<=50), descripción (<=200), duración (>0 min), precio (>0), estado inicial `ACTIVO`. Solo servicios de estética/bienestar. |
| **EP-03 Administración del Catálogo**| **HU-007** | Actualización y cambio de estado de un servicio | Proveedor | RF-06, RF-11, RF-12 | Modificación de atributos, toggle Activo/Inactivo. Servicios modificados no alteran solicitudes existentes (RN-13). |
| **EP-03 Administración del Catálogo**| **HU-008** | Gestión de información complementaria del servicio | Proveedor | RF-06, RF-13, RF-14 | Asociación de fotos, videos de referencia y lista de productos/insumos/equipos empleados. |
| **EP-04 Exploración de Proveedores y Servicios** | **HU-009** | Exploración de proveedores y búsqueda de servicios | Cliente | RF-15, RF-17 | Listado de proveedores disponibles, búsqueda por texto o categoría. |
| **EP-04 Exploración de Proveedores y Servicios** | **HU-010** | Consulta del perfil del proveedor y detalle del servicio | Cliente | RF-16, RF-18 | Vista detallada del proveedor, zonas orientativas, servicios activos, multimedia e insumos asociados. Manejo 404 si no existe. |
| **EP-05 Gestión de Disponibilidad** | **HU-011** | Configuración de disponibilidad y periodos no disponibles | Proveedor | RF-19, RF-20 | Franjas horarias por día (`hora_inicio < hora_fin`), fechas/periodos de indisponibilidad (`inicio <= fin`). |
| **EP-06 Creación y Consulta de Solicitudes** | **HU-012** | Creación de una solicitud de servicio | Cliente | RF-06, RF-21, RF-22, RF-23, RF-32, RF-34 | Verificación contra disponibilidad del proveedor. Snapshot inmutable de nombre, precio y duración. Estado inicial `Pendiente`. |
| **EP-06 Creación y Consulta de Solicitudes** | **HU-013** | Consulta de solicitudes y reservas del cliente | Cliente | RF-06, RF-24, RF-32 | Lista de solicitudes propias, estado actual, motivo de rechazo/cancelación si aplica, fechas principales. |
| **EP-06 Creación y Consulta de Solicitudes** | **HU-014** | Consulta de solicitudes recibidas por el proveedor | Proveedor | RF-06, RF-25, RF-32 | Lista de solicitudes dirigidas al proveedor con dirección, barrio, observaciones y condiciones conservadas del servicio. |
| **EP-07 Negociación, Reservas y Agenda** | **HU-015** | Gestión de la respuesta del proveedor a una solicitud | Proveedor | RF-06, RF-21, RF-26, RF-27, RF-28, RF-32, RF-34, RF-35, RF-36 | Aceptar (revalida disponibilidad y solapamiento), Rechazar (motivo obligatorio), Proponer horario (pasa a `Sugerida`). Concurrencia atómica. |
| **EP-07 Negociación, Reservas y Agenda** | **HU-016** | Gestión de la respuesta del cliente a una contrapropuesta | Cliente | RF-06, RF-21, RF-29, RF-32, RF-34, RF-35, RF-36 | Aceptar propuesta (revalida disponibilidad/solapamiento -> `Aceptada`) o Rechazar propuesta -> `Cancelada`. |
| **EP-07 Negociación, Reservas y Agenda** | **HU-017** | Cancelación de una solicitud o reserva | Cliente / Proveedor | RF-06, RF-30, RF-32 | Cliente cancela en Pendiente, Sugerida o Aceptada con motivo. Proveedor cancela en Aceptada con motivo. Libera periodo de solapamiento. |
| **EP-07 Negociación, Reservas y Agenda** | **HU-018** | Finalización del servicio | Proveedor | RF-06, RF-31, RF-32 | Marcar reserva en estado `Aceptada` como `Completada` una vez prestado el servicio. Prohibido completar reservas canceladas o pendientes. |
| **EP-07 Negociación, Reservas y Agenda** | **HU-019** | Consulta de la agenda del proveedor | Proveedor | RF-06, RF-33, RF-34 | Vista cronológica ordenada por fecha/hora de inicio de reservas en estado `Aceptada` con hora calculada de fin. |

---

## 9. FEATURES DISCOVERED (TABLA FORMAL DE ESPECIFICACIÓN)

| # | Category | Feature | Description | Inputs | Outputs | Error Behavior | Discovered Via |
|---|----------|---------|-------------|--------|---------|----------------|----------------|
| **1** | Gestión de Acceso | Registro Manual de Usuarios | Registro de personas como Cliente o Proveedor. Almacenamiento seguro de contraseña con hash y sal. | `email`, `password`, `rol` ('CLIENTE' o 'PROVEEDOR'), datos obligatorios del perfil | `UsuarioResponseDTO` (id UUID, email, rol, fecha_creacion), HTTP 201 Created | 400 Bad Request si correo inválido, incompleto, rol no permitido o correo duplicado. | `AGENTS.md`, `Requisitos-1.pdf` (RF-01), `Historias Refinadas` (HU-001) |
| **2** | Gestión de Acceso | Autenticación y Emisión de Sesión | Inicio de sesión mediante credenciales locales y retorno de token de acceso. | `email`, `password` | `AuthResponseDTO` (token, rol, id, email), HTTP 200 OK | 400 Bad Request si campos vacíos; 401 Unauthorized / 400 con mensaje genérico si credenciales inválidas (sin revelar cuál falló). | `AGENTS.md`, `Requisitos-1.pdf` (RF-02), `Historias Refinadas` (HU-002) |
| **3** | Gestión de Acceso | Cierre de Sesión Seguro | Finalización de sesión del usuario e invalidación del token/sesión mediante versión de sesión. | Token en cabecera `Authorization: Bearer <token>` | Confirmación HTTP 200 OK | 401 Unauthorized si token es inexistente o inválido. | `Requisitos-1.pdf` (RF-03), `database/schema.sql` (`version_sesion`), `Historias Refinadas` (HU-002) |
| **4** | Gestión de Acceso | Solicitud de Recuperación de Contraseña | Generación y envío al correo de OTP o enlace temporal de un solo uso con expiración. | `email` | Mensaje neutro de éxito (HTTP 200 OK) para evitar enumeración de correos | Si el correo no existe, responder con éxito aparente neutro sin revelar información sensible. | `Proyecto_de_curso.pdf`, `Requisitos-1.pdf` (RF-04), `Historias Refinadas` (HU-003) |
| **5** | Gestión de Acceso | Restablecimiento de Contraseña | Validación de OTP/enlace temporal y cambio a nueva contraseña válida. | `token_o_codigo`, `nueva_password` | Confirmación HTTP 200 OK de cambio de clave; invalidación del código/enlace | 400 Bad Request si código es incorrecto, expirado, ya utilizado o si la contraseña no cumple la política. | `Requisitos-1.pdf` (RF-05), `Historias Refinadas` (HU-003) |
| **6** | Control de Acceso | Autorización de Endpoints por Rol y Propiedad | Verificación de que el usuario autenticado tiene el rol adecuado y es propietario del recurso. | Token Bearer, URL, método HTTP, ID del recurso | Acceso autorizado y ejecución normal | 401 Unauthorized si no autenticado; 403 Forbidden si el rol o la titularidad no coinciden con el recurso solicitado. | `AGENTS.md`, `Requisitos-1.pdf` (RF-06, RNF-03), `Historias Refinadas` (HU-002) |
| **7** | Gestión de Perfiles | Perfil del Cliente | Consulta y actualización de datos personales y dirección principal del cliente. | DTO de cliente (`nombre`, `telefono`, `direccion_principal`, `barrio`) | `ClienteProfileResponseDTO`, HTTP 200 OK | 400 Bad Request por validación; 403 Forbidden al intentar ver/editar perfil ajeno. | `Requisitos-1.pdf` (RF-07), `Historias Refinadas` (HU-004) |
| **8** | Gestión de Perfiles | Perfil Profesional del Proveedor | Consulta y actualización de experiencia, título, teléfono y datos profesionales. | DTO proveedor (`nombreCompleto`, `tituloProfesional`, `aniosExperiencia`, `telefono`) | `ProveedorResponseDTO`, HTTP 200 OK | 400 Bad Request si datos son inválidos o faltantes; 403 Forbidden a terceros. | `Requisitos-1.pdf` (RF-08), `Historias Refinadas` (HU-005) |
| **9** | Gestión de Perfiles | Zonas de Atención Orientativas | Registro y consulta de ciudades, comunas o barrios de atención en texto plano. | Lista de zonas o cadenas de texto descriptivo | Lista de zonas registradas, HTTP 200 OK | Prohibido cálculo de coordenadas o mapas (R-08, R-09). 400 Bad Request si vacío. | `AGENTS.md` (R-08), `Requisitos-1.pdf` (RF-09), `Historias Refinadas` (HU-005) |
| **10** | Catálogo de Servicios | Registro de Servicios | Creación de un servicio en el catálogo propio con nombre, categoría, descripción, duración, precio y estado. | `nombre` (max 30), `categoria` (max 50), `descripcion` (max 200), `duracionMinutos` (>0), `precio` (>0.00), `estado` | `ServicioResponseDTO`, HTTP 201 Created | 400 Bad Request si duración <=0, precio <=0, campos nulos o categoría no médica; 403 Forbidden si rol != PROVEEDOR. | `AGENTS.md`, `Requisitos-1.pdf` (RF-10), `Historias Refinadas` (HU-006) |
| **11** | Catálogo de Servicios | Actualización y Estado de Servicios | Modificación de datos del servicio y cambio de estado entre `ACTIVO` e `INACTIVO`. | `id_servicio`, DTO de actualización (`nombre`, `precio`, `duracionMinutos`, `estado`, etc.) | `ServicioResponseDTO` actualizado, HTTP 200 OK | 404 Not Found si no existe; 403 Forbidden si el servicio pertenece a otro proveedor; 400 por validación. No afecta solicitudes previas. | `Requisitos-1.pdf` (RF-11, RF-12), `Historias Refinadas` (HU-007) |
| **12** | Catálogo de Servicios | Multimedia e Insumos del Servicio | Registro de URLs de imágenes, videos y detalle de insumos o equipos no médicos empleados. | `id_servicio`, lista de fotos/videos, lista de insumos/equipos | Detalle complementario asociado al servicio, HTTP 200 OK | 403 Forbidden si no es el proveedor propietario; 404 Not Found si el servicio no existe. | `Requisitos-1.pdf` (RF-13, RF-14), `Historias Refinadas` (HU-008) |
| **13** | Consulta y Búsqueda | Exploración de Proveedores | Listado público o autenticado de proveedores disponibles con catálogo activo. | Filtros opcionales (zona, nombre) | Lista de perfiles de proveedores con sus datos generales, HTTP 200 OK | 200 OK con lista vacía si no hay coincidencias. | `Requisitos-1.pdf` (RF-15), `Historias Refinadas` (HU-009) |
| **14** | Consulta y Búsqueda | Búsqueda de Servicios | Búsqueda por texto (nombre) o filtro por categoría de bienestar/estética. | `query` (nombre) o `categoria` | Lista de servicios activos coincidentes, HTTP 200 OK | 200 OK con mensaje o lista vacía indicando que no se hallaron resultados. | `Requisitos-1.pdf` (RF-17), `Historias Refinadas` (HU-009) |
| **15** | Consulta y Búsqueda | Detalle de Proveedor y Servicio | Visualización del catálogo de un proveedor, zonas orientativas, multimedia e insumos. | `id_proveedor` o `id_servicio` | Detalle completo de la oferta, HTTP 200 OK | 404 Not Found si el proveedor o servicio solicitado no existe. | `Requisitos-1.pdf` (RF-16, RF-18), `Historias Refinadas` (HU-010) |
| **16** | Disponibilidad | Configuración de Días y Horarios | Configuración de disponibilidad semanal del proveedor (`diaSemana`, `horaInicio`, `horaFin`). | Días de atención, franjas horarias con `hora_inicio < hora_fin` | Horario de atención guardado, HTTP 200 OK | 400 Bad Request si hora_inicio >= hora_fin; 403 Forbidden si intenta modificar agenda de otro proveedor. | `Requisitos-1.pdf` (RF-19), `Historias Refinadas` (HU-011) |
| **17** | Disponibilidad | Registro de Periodos No Disponibles | Bloqueo de fechas o rangos específicos de vacaciones o indisponibilidad. | `fechaInicio`, `fechaFin` donde `fechaInicio <= fechaFin` | Periodo no disponible persistido, HTTP 200 OK | 400 Bad Request si rango de fechas es inconsistente (`fechaInicio > fechaFin`). | `Requisitos-1.pdf` (RF-20), `Historias Refinadas` (HU-011) |
| **18** | Agendamiento | Creación de Solicitud de Reserva | Solicitud de servicio por parte del cliente con copia inmutable (snapshot) de condiciones. | `id_proveedor`, `id_servicio`, `fechaHora`, `direccion`, `barrio`, `detalles`, `observaciones` | `SolicitudResponseDTO` con estado `Pendiente`, copia de precio y duración, HTTP 201 Created | 400 Bad Request si el horario está fuera de disponibilidad o campos obligatorios faltan; 403 si rol != CLIENTE. | `Requisitos-1.pdf` (RF-21..23, RN-01, RN-13), `Historias Refinadas` (HU-012) |
| **19** | Agendamiento | Consulta de Solicitudes del Cliente | Listado de solicitudes y reservas creadas por el cliente con su estado actual y fechas. | Token de Cliente autenticado, filtros opcionales de estado | Lista de solicitudes propias, HTTP 200 OK | 403 Forbidden si intenta consultar solicitudes de otro cliente. Lista vacía si no tiene. | `Requisitos-1.pdf` (RF-24, RF-32), `Historias Refinadas` (HU-013) |
| **20** | Agendamiento | Consulta de Solicitudes Recibidas | Listado de solicitudes recibidas por el proveedor con dirección completa y datos congelados. | Token de Proveedor autenticado | Lista de solicitudes dirigidas al proveedor, HTTP 200 OK | 403 Forbidden si intenta acceder a solicitudes dirigidas a otro proveedor. | `Requisitos-1.pdf` (RF-25, RF-32), `Historias Refinadas` (HU-014) |
| **21** | Negociación | Aceptación de Solicitud por Proveedor | Confirmación del servicio por el proveedor; revalida disponibilidad y solapamiento. | `id_solicitud` | Solicitud actualizada a estado `Aceptada`, HTTP 200 OK | 409 Conflict si el periodo se solapa con otra reserva aceptada; 400 si estado != Pendiente; 403 si proveedor ajeno. | `Requisitos-1.pdf` (RF-26, RF-35, RF-36, RN-02, RN-11), `Historias Refinadas` (HU-015) |
| **22** | Negociación | Rechazo de Solicitud por Proveedor | Rechazo explícito de solicitud pendiente registrando obligatoriamente el motivo. | `id_solicitud`, `motivo_rechazo` (no vacío) | Solicitud en estado `Rechazada` con motivo guardado, HTTP 200 OK | 400 Bad Request si falta el motivo o solicitud no está en Pendiente; 403 si proveedor ajeno. | `Requisitos-1.pdf` (RF-27, RN-03), `Historias Refinadas` (HU-015) |
| **23** | Negociación | Contrapropuesta de Horario por Proveedor | Propuesta de nueva fecha y hora para una solicitud pendiente; cambia a estado `Sugerida`. | `id_solicitud`, `nuevaFechaHora` | Solicitud en estado `Sugerida` con nuevo horario propuesto, HTTP 200 OK | 400 Bad Request si el nuevo horario no corresponde a la disponibilidad o solicitud no está Pendiente; 403 a terceros. | `Requisitos-1.pdf` (RF-28, RN-04), `Historias Refinadas` (HU-015) |
| **24** | Negociación | Respuesta del Cliente a Contrapropuesta | Cliente acepta o rechaza el horario sugerido; al aceptar revalida solapamiento. | `id_solicitud`, `decision` ('ACEPTAR' o 'RECHAZAR') | Estado `Aceptada` (si acepta) o `Cancelada` (si rechaza), HTTP 200 OK | 409 Conflict si al aceptar existe solapamiento sobrevenido; 400 si estado != Sugerida; 403 si cliente no emisor. | `Requisitos-1.pdf` (RF-29, RN-05..07), `Historias Refinadas` (HU-016) |
| **25** | Negociación | Cancelación de Solicitud o Reserva | Cancelación por cliente o proveedor con motivo obligatorio; libera el horario en la agenda. | `id_solicitud`, `motivo_cancelacion` | Estado `Cancelada`, horario liberado de solapamientos, HTTP 200 OK | 400 Bad Request si falta el motivo, si ya está cancelada o completada; 403 si usuario no relacionado. | `Requisitos-1.pdf` (RF-30, RN-08, RN-09), `Historias Refinadas` (HU-017) |
| **26** | Negociación | Finalización del Servicio | Marcación de una reserva aceptada como `Completada` una vez prestado el servicio a domicilio. | `id_reserva` | Estado `Completada`, HTTP 200 OK | 400 Bad Request si la reserva no está en estado `Aceptada`; 403 Forbidden si proveedor no titular. | `Requisitos-1.pdf` (RF-31, RN-08), `Historias Refinadas` (HU-018) |
| **27** | Agenda | Consulta de Agenda del Proveedor | Listado cronológico de reservas en estado `Aceptada` con hora de inicio y fin calculada. | Token de Proveedor autenticado, rango opcional de fechas | Lista ordenada cronológicamente de reservas aceptadas, HTTP 200 OK | 403 Forbidden si intenta ver la agenda de otro proveedor. 200 OK con lista vacía si no tiene reservas. | `Requisitos-1.pdf` (RF-33, RF-34), `Historias Refinadas` (HU-019) |

---

## 10. EDGE CASES (TABLA FORMAL DE CASOS BORDE Y COMPORTAMIENTO OBSERVADO)

| # | Feature | Input / Contexto | Observed Behavior (Comportamiento Requerido según Especificación) |
|---|---------|------------------|-------------------------------------------------------------------|
| **EC-01** | Registro de Usuario (HU-001) | Formato de correo electrónico inválido (ej. sin `@` o dominio incompleto). | El backend rechaza el registro con código HTTP 400 Bad Request e indica en el JSON de error que el formato no es válido. |
| **EC-02** | Registro de Usuario (HU-001) | Omisión de campos obligatorios en el cuerpo JSON de registro. | El backend rechaza con HTTP 400 Bad Request, listando los campos pendientes exigidos por Bean Validation. |
| **EC-03** | Registro de Usuario (HU-001) | Envío de rol inválido en el registro (ej. `ADMIN`, `SUPERUSER`, `MOD`). | El backend rechaza con HTTP 400 Bad Request. El sistema solo acepta los valores enumerados `CLIENTE` o `PROVEEDOR` (R-05). |
| **EC-04** | Inicio de Sesión (HU-002) | Credenciales incorrectas (correo no existe o contraseña incorrecta). | El backend rechaza con error 400 o 401 mostrando un mensaje genérico. **PROHIBIDO** revelar si el fallo fue por el correo o por la contraseña. |
| **EC-05** | Inicio de Sesión (HU-002) | Intento de inicio de sesión con campos vacíos o cuerpo incompleto. | El sistema rechaza la solicitud sin procesarla ni generar sesión, devolviendo HTTP 400 con los campos pendientes. |
| **EC-06** | Control de Sesión (HU-002) | Petición a endpoint protegido tras haber ejecutado `logout`. | El backend deniega el acceso con HTTP 401 Unauthorized debido a que la versión de sesión (`version_sesion`) fue incrementada o el token invalidado. |
| **EC-07** | Control de Acceso (HU-002, RF-06) | Un usuario con rol `CLIENTE` intenta acceder a endpoints exclusivos de `PROVEEDOR` (ej. `POST /api/services`). | El backend deniega el acceso inmediatamente con HTTP 403 Forbidden sin ejecutar la lógica del controlador ni tocar la base de datos. |
| **EC-08** | Control de Acceso (HU-002, RF-06) | Usuario sin cabecera `Authorization` intenta acceder a endpoints protegidos. | El sistema deniega el acceso con HTTP 401 Unauthorized sin revelar información protegida. |
| **EC-09** | Recuperación de Clave (HU-003) | Solicitud de recuperación proporcionando un correo electrónico que no está registrado. | El sistema retorna una respuesta genérica de éxito (HTTP 200 OK) sin revelar que el correo no existe, impidiendo la enumeración maliciosa de cuentas. |
| **EC-10** | Recuperación de Clave (HU-003) | Se genera una nueva solicitud de recuperación mientras había un OTP previo vigente. | El sistema invalida automáticamente el OTP/enlace previo y genera uno nuevo con temporizador reiniciado. |
| **EC-11** | Recuperación de Clave (HU-003) | Intento de uso de un OTP o enlace temporal vencido o ya utilizado previamente. | El backend rechaza la operación con HTTP 400 Bad Request informando que el mecanismo ha expirado o ya no es válido. |
| **EC-12** | Perfil de Cliente (HU-004) | Cliente intenta consultar o actualizar el perfil de otro cliente mediante manipulación de ID en la URL. | El backend verifica la identidad del token contra el recurso y deniega la operación con HTTP 403 Forbidden. |
| **EC-13** | Catálogo de Servicios (HU-006) | Proveedor intenta registrar un servicio con categoría o descripción de procedimiento médico o quirúrgico. | El backend rechaza la solicitud con HTTP 400 Bad Request en cumplimiento estricto de las restricciones R-02 y R-03. |
| **EC-14** | Catálogo de Servicios (HU-006) | Proveedor ingresa `duracionMinutos <= 0` o `precio <= 0.00`. | El backend rechaza con HTTP 400 Bad Request por Bean Validation (`@Positive`) y la base de datos aborta por `CHECK CONSTRAINT`. |
| **EC-15** | Catálogo de Servicios (HU-007) | Proveedor modifica el precio o duración de un servicio en su catálogo activo. | El servicio se actualiza para futuras solicitudes, pero todas las solicitudes y reservas previas mantienen inmutables los valores conservados al crearse (RN-13). |
| **EC-16** | Catálogo de Servicios (HU-007) | Proveedor intenta modificar o eliminar un servicio perteneciente al catálogo de otro proveedor. | El backend deniega la operación con HTTP 403 Forbidden y mantiene intacto el servicio sin modificaciones. |
| **EC-17** | Disponibilidad (HU-011) | Proveedor intenta registrar una franja donde `hora_inicio >= hora_fin` o periodo donde `fecha_inicio > fecha_fin`. | El backend rechaza con HTTP 400 Bad Request indicando que el rango horario o de fechas es inconsistente. |
| **EC-18** | Solicitud de Reserva (HU-012) | Cliente solicita un servicio en una fecha u hora fuera de la disponibilidad configurada por el proveedor. | El backend rechaza la creación de la solicitud con HTTP 400 Bad Request informando que el horario seleccionado no está disponible. |
| **EC-19** | Solicitud de Reserva (HU-012) | Cliente ingresa dirección de atención sin mapas ni coordenadas. | El backend almacena la dirección y barrio en texto plano sin intentar validar georreferenciación ni calcular distancias (R-08, R-09, R-10). |
| **EC-20** | Respuesta a Solicitud (HU-015) | Proveedor intenta rechazar una solicitud pendiente sin proporcionar el motivo. | El sistema impide la operación con HTTP 400 Bad Request, manteniendo la solicitud en estado `Pendiente` (RN-03). |
| **EC-21** | Respuesta a Solicitud (HU-015) | Proveedor intenta aceptar una solicitud cuyo periodo se cruza con otra reserva ya aceptada. | El backend bloquea la confirmación con HTTP 409 Conflict, conserva la solicitud en `Pendiente` e informa del conflicto de solapamiento (RN-11). |
| **EC-22** | Concurrencia de Aceptación (HU-015) | Dos solicitudes pendientes dirigidas al mismo proveedor con horarios que se solapan se intentan aceptar concurrentemente. | Mediante control de concurrencia y `@Transactional`, el backend confirma como máximo una de ellas (pasa a `Aceptada`) y rechaza la segunda informando conflicto, permaneciendo en `Pendiente`. |
| **EC-23** | Contrapropuesta (HU-015) | Proveedor propone contrapropuesta de horario fuera de su propia disponibilidad configurada. | El backend rechaza la contrapropuesta con HTTP 400 Bad Request y conserva la solicitud en estado `Pendiente`. |
| **EC-24** | Respuesta a Contrapropuesta (HU-016) | El cliente intenta aceptar un horario sugerido que, tras el paso del tiempo, ahora se cruza con una reserva confirmada posteriormente. | El backend revalida atómicamente el no solapamiento al momento de la aceptación, bloquea la transición a Aceptada con HTTP 409 Conflict y conserva el estado `Sugerida` (RN-12). |
| **EC-25** | Cancelación de Reserva (HU-017) | Un usuario intenta cancelar una reserva en estado `Completada`. | El backend rechaza la operación con HTTP 400 Bad Request; un servicio completado no puede ser cancelado (RN-08). |
| **EC-26** | Cancelación de Reserva (HU-017) | Cancelación solicitada por un tercero no involucrado o sin proporcionar motivo obligatorio. | El backend deniega con HTTP 403 Forbidden (si es ajeno) o HTTP 400 Bad Request (si el motivo está vacío) (RN-09). |
| **EC-27** | Finalización de Servicio (HU-018) | Proveedor intenta marcar como `Completada` una reserva que se encuentra en estado `Pendiente`, `Sugerida` o `Cancelada`. | El backend rechaza con HTTP 400 Bad Request; únicamente reservas en estado `Aceptada` pueden completarse. |
| **EC-28** | Trazabilidad y Auditoría (HU-013, HU-014) | Cliente o Proveedor consulta el detalle de una solicitud que ha pasado por múltiples estados. | El sistema presenta únicamente el estado actual y las fechas principales (`fecha_creacion`, `fecha_ultima_actualizacion`). Prohibido exigir o consultar tabla de historial detallado de estados (R-11). |

---

## 11. MATRIZ DE TRAZABILIDAD REQUISITOS VS. HISTORIAS DE USUARIO

| Requisito Funcional (RF) | Historias de Usuario Asociadas (Backlog Oficial) |
|--------------------------|--------------------------------------------------|
| **RF-01** (Registro de usuarios) | HU-001 |
| **RF-02** (Inicio de sesión) | HU-002 |
| **RF-03** (Cierre de sesión) | HU-002 |
| **RF-04** (Recuperación de contraseña) | HU-003 |
| **RF-05** (Restablecimiento de contraseña) | HU-003 |
| **RF-06** (Control de acceso por rol y recurso) | HU-002, HU-004, HU-005, HU-006, HU-007, HU-008, HU-011, HU-012, HU-013, HU-014, HU-015, HU-016, HU-017, HU-018, HU-019 |
| **RF-07** (Gestión perfil cliente) | HU-004 |
| **RF-08** (Gestión perfil profesional proveedor) | HU-005 |
| **RF-09** (Registro zonas de atención orientativas) | HU-005 |
| **RF-10** (Registro de servicios) | HU-006 |
| **RF-11** (Actualización de servicios) | HU-007 |
| **RF-12** (Activación/desactivación de servicios) | HU-007 |
| **RF-13** (Gestión multimedia) | HU-008 |
| **RF-14** (Gestión de insumos y equipos) | HU-008 |
| **RF-15** (Consulta de proveedores) | HU-009 |
| **RF-16** (Consulta de perfil de proveedor) | HU-010 |
| **RF-17** (Búsqueda de servicios) | HU-009 |
| **RF-18** (Consulta de detalle de servicio) | HU-010 |
| **RF-19** (Configuración de disponibilidad) | HU-011 |
| **RF-20** (Registro de periodos no disponibles) | HU-011 |
| **RF-21** (Validación de disponibilidad) | HU-012, HU-015, HU-016 |
| **RF-22** (Registro de solicitudes de servicio) | HU-012 |
| **RF-23** (Conservación snapshot de servicio) | HU-012 |
| **RF-24** (Consulta de solicitudes del cliente) | HU-013 |
| **RF-25** (Consulta de solicitudes del proveedor) | HU-014 |
| **RF-26** (Aceptación de solicitudes) | HU-015 |
| **RF-27** (Rechazo de solicitudes con motivo) | HU-015 |
| **RF-28** (Contrapropuesta de horario) | HU-015 |
| **RF-29** (Respuesta del cliente a contrapropuesta) | HU-016 |
| **RF-30** (Cancelación de solicitudes y reservas) | HU-017 |
| **RF-31** (Finalización del servicio completado) | HU-018 |
| **RF-32** (Consulta de estado actual y fechas) | HU-012, HU-013, HU-014, HU-015, HU-016, HU-017, HU-018 |
| **RF-33** (Consulta de agenda cronológica) | HU-019 |
| **RF-34** (Cálculo de hora de fin de reserva) | HU-012, HU-015, HU-016, HU-017, HU-019 |
| **RF-35** (Prevención de solapamiento de reservas) | HU-015, HU-016, HU-017 |
| **RF-36** (Revalidación de disponibilidad/solapamiento) | HU-015, HU-016 |

---

## 12. CHECKPOINTS DE COMPILACIÓN Y PROTOCOLO GIT

### Comandos de Verificación Innegociables
1. **Backend compila y verifica contratos:**
   ```bash
   mvn clean test-compile -f backend/pom.xml
   ```
2. **Frontend compila y verifica tipos TypeScript estrictos:**
   ```bash
   npm --prefix frontend run check
   ```
   o alternativamente:
   ```bash
   npm --prefix frontend run build
   ```

### Protocolo de Integración Git (Sin Sobrescrituras)
- Rama base: `main`.
- Nomenclatura de ramas: `feature/HU-XX-nombre-tarea`.
- Formato de Commit Semántico vinculado a Issue:
  ```bash
  git commit -m "feat(modulo): implementacion de HU-XX closes #ID"
  ```
- Obligatorio rebase/merge previo de `main` antes de someter PR.
