# Reporte de Handoff — Minería y Catalogación de Especificaciones (spec_miner_1)

## 1. Observation
- Se inspeccionó el archivo de solicitud original `c:\estetica-bienestar\.agents\teamwork\ORIGINAL_REQUEST.md` (líneas 10-31), el cual instruye auditar exhaustivamente el código del proyecto (backend y frontend) según `AGENTS.md` y cualquier PDF de requerimientos disponible.
- Se inspeccionaron directamente las directrices maestras en `c:\estetica-bienestar\AGENTS.md` (líneas 1-53):
  * Línea 6: "CERO COMENTARIOS: Prohibido generar código comentado, bloques TODO vacíos o explicaciones superfluas en los archivos fuente."
  * Líneas 10-13: "Backend: Java 17/21 LTS, Spring Boot 3.x, Spring Data JPA, Bean Validation, Maven (Puerto 8080, prefijo `/api/`). Frontend: Svelte, TypeScript estricto, Vite, Tailwind CSS v4 (Puerto 5173). Persistencia: MySQL 8.0 Community Edition (Puerto 3306, BD `bienestar_en_casa`, 3FN)."
  * Líneas 15-31: Flujo unidireccional estricto `Controlador (@RestController) -> Servicio -> Repositorio (JpaRepository) -> Entidad JPA`. Controladores nunca interactúan con entidades ni repositorios; transporte exclusivo con DTOs (`@Valid RequestDTO` y `ResponseDTO`); identificadores UUID `VARCHAR(36)`; excepciones centralizadas con `@RestControllerAdvice` (`timestamp`, `status`, `error`, `message`).
  * Líneas 34-40: Paleta visual AURA (`#FAF8F5`, `#0B1528`, `#B8785E`), tipografía `Playfair Display` y `Plus Jakarta Sans`, componentes en PascalCase, DTOs espejados en `src/types/`.
  * Líneas 42-47: Restricciones explícitas R-02 a R-04 (prohibido servicios o datos médicos/clínicos), R-05 (roles `CLIENTE` y `PROVEEDOR` únicamente), R-06 (autenticación local, no OAuth externo), R-08 a R-10 (zonas orientativas en texto plano, prohibido Google Maps/Leaflet/cálculo de distancias), R-11 (trazabilidad simple `fecha_creacion`, prohibido historial complejo de auditoría).
- Se inspeccionó `c:\estetica-bienestar\docs\GUIA_DESARROLLO.md` (líneas 1-144), identificando las convenciones de carpetas, flujos de persistencia a interfaz, y la regla del 90% de aislamiento modular por HU.
- Se inspeccionaron y analizaron mediante OCR/visión los cuatro documentos PDF del proyecto ubicados en `c:\Users\Samuel\Documents\antigravity\Ingenieria-Software\`:
  * `Proyecto_de_curso.pdf` (págs. 1-9): Contexto del negocio ("Bienestar en Casa – Sistema Web de Servicios de Estética y Bienestar a Domicilio"), actores, flujo de agendamiento y negociación, control de solapamiento y política de exclusión/evaluación.
  * `Requisitos-1.pdf` (págs. 1-6): Catálogo formal de 36 Requisitos Funcionales (`RF-01` a `RF-36`), 14 Requisitos No Funcionales (`RNF-01` a `RNF-14`), 11 Restricciones (`R-01` a `R-11`), y 14 Reglas de Negocio principales (`RN-01` a `RN-14`).
  * `Product_Backlog_inicial_del_proyecto.pdf` (págs. 1-5): 7 Épicas (`EP-01` a `EP-07`) que desglosan 19 Historias de Usuario (`HU-01` a `HU-19`) y su correspondencia con los RFs.
  * `Historias de Uusuario Refinadas.pdf` (págs. 1-28): Definición exhaustiva de criterios de aceptación en formato Gherkin para las historias `HU-001` a `HU-019`, incluyendo escenarios felices, errores de validación, manejo neutro de recuperación de cuentas, inmutabilidad de precios en solicitudes (snapshot), validación atómica de solapamiento concurrente y estados de desarrollo.
- Se observó la configuración del proyecto en `backend/pom.xml`, donde figura `spring-boot-starter-parent` versión `4.1.1` (mientras `AGENTS.md` especifica Spring Boot 3.x) y dependencia `spring-boot-starter-oauth2-resource-server`.
- Se generó el catálogo completo en `c:\estetica-bienestar\.agents\teamwork\spec_miner_1\spec_rules.md` con 27 características formales descubiertas y 28 casos borde documentados.

## 2. Logic Chain
1. A partir de la lectura de `AGENTS.md` y `Requisitos-1.pdf`, se evidencia que el proyecto tiene fronteras estrictas de alcance: el sistema es un PMV exclusivamente para servicios de estética y bienestar no médicos a domicilio, prohibiendo explícitamente cualquier entidad, campo o flujo asociado a diagnósticos médicos, historias clínicas, geolocalización automática/mapas o roles administrativos.
2. A partir de `Proyecto_de_curso.pdf` y `Historias de Uusuario Refinadas.pdf`, se extrajo la máquina de estados completa del proceso de agendamiento: las solicitudes nacen en `Pendiente`, el proveedor puede `Aceptar` (pasa a `Aceptada`), `Rechazar` (con motivo obligatorio -> `Rechazada`) o proponer otro horario (pasa a `Sugerida`). En estado `Sugerida`, el cliente puede aceptar (pasa a `Aceptada`) o rechazar (pasa a `Cancelada`). Una reserva aceptada puede finalizarse (`Completada`) o cancelarse por cualquiera de las partes con motivo obligatorio (`Cancelada`).
3. De `Requisitos-1.pdf` (RN-10, RN-11, RN-12) y `Historias Refinadas` (HU-015, HU-016), se deduce la regla crítica de no solapamiento: un proveedor no puede tener dos reservas aceptadas concurrentes en el intervalo `[horaInicio, horaInicio + duracionMinutos)`. Esta validación debe ejecutarse de forma atómica en el backend tanto en la aceptación del proveedor como en la aceptación del horario sugerido por el cliente.
4. De `Requisitos-1.pdf` (RN-13) y `Historias Refinadas` (HU-012, HU-014), se extrajo el principio de inmutabilidad contractual: la solicitud debe almacenar una copia instantánea del nombre, precio y duración del servicio; cambios posteriores en el catálogo del proveedor no afectan solicitudes ni reservas existentes.
5. De `AGENTS.md` (secciones 1 a 6) y `GUIA_DESARROLLO.md`, se consolidaron los estándares de calidad de software: prohibición absoluta de comentarios en archivos de código fuente, tipado estricto (cero `any`), encapsulamiento estricto en 3 capas (los controladores nunca interactúan con entidades ni repositorios), paleta AURA (`#FAF8F5`, `#0B1528`, `#B8785E`) y comandos de verificación mandatorios (`mvn clean test-compile`, `npm run check`).

## 3. Caveats
- No caveats. Toda la documentación técnica del repositorio (`AGENTS.md`, `GUIA_DESARROLLO.md`, `schema.sql`) y los cuatro documentos PDF del curso fueron leídos íntegramente y cotejados de manera cruzada.

## 4. Conclusion
- Se ha completado la extracción exhaustiva de especificaciones, directrices de arquitectura y reglas de negocio del sistema Bienestar en Casa / AURA.
- El artefacto generado `c:\estetica-bienestar\.agents\teamwork\spec_miner_1\spec_rules.md` sirve como la única fuente de verdad consolidada para que los auditores de código y exploradores comparen el código existente y detecten desviaciones con precisión quirúrgica.

## 5. Verification Method
- Inspeccionar el archivo generado:
  `view_file` en `c:\estetica-bienestar\.agents\teamwork\spec_miner_1\spec_rules.md`
- Verificar presencia de tablas obligatorias:
  * Tabla `Features Discovered` (27 filas categorizadas con Inputs, Outputs, Error Behavior y Fuente).
  * Tabla `Edge Cases` (28 escenarios borde analizados con comportamiento observable).
  * Secciones de Calidad, Stack Tecnológico, Arquitectura de 3 Capas, Paleta AURA, Restricciones R-01 a R-11, Reglas de Negocio RN-01 a RN-14 y Requisitos No Funcionales RNF-01 a RNF-14.
- Invalidation conditions: Cualquier adición o alteración en los PDFs oficiales de la asignatura o modificación de `AGENTS.md` requerirá una re-sincronización de `spec_rules.md`.
