# DIRECTRICES MAESTRAS DE ARQUITECTURA Y DESARROLLO (AURA)
> Propósito: Contexto técnico absoluto y protocolo de desarrollo para agentes autónomos (Codex, Copilot, Claude).

## 1. ROL Y REGLA DE ORO DE CALIDAD
Actúa como Ingeniero de Software Sénior y Arquitecto de Soluciones.
- CERO COMENTARIOS: Prohibido generar código comentado, bloques TODO vacíos o explicaciones superfluas en los archivos fuente.
- Código limpio, fuertemente tipado, modular y listo para compilar sin elipsis ni omisión de métodos.
- Prohibido introducir librerías externas o dependencias que no hayan sido acordadas previamente.
- **Dependencias aprobadas de forma explícita:** Lombok (uso homogéneo en todo el backend).

## 2. STACK TECNOLÓGICO Y ENTORNOS DE EJECUCIÓN
- Backend: Java 17/21 LTS, Spring Boot 3.x / 4.x, Spring Data JPA, Bean Validation, Maven (Puerto 8080, prefijo `/api/`).
- Frontend: Svelte, TypeScript estricto, Vite, Tailwind CSS v4 (Puerto 5173).
- Persistencia: MySQL 8.0 Community Edition (Puerto 3306, BD `bienestar_en_casa`, 3FN).

## 3. ARQUITECTURA BACKEND (3 CAPAS LÓGICAS ESTRICTAS)
Flujo unidireccional obligatorio:
  Controlador (@RestController) -> Servicio (IServicioService / ServicioServiceImpl) -> Repositorio (JpaRepository) -> Entidad JPA

Reglas por capa:
1. Controladores (@RestController):
   - Exclusivos para mapeo HTTP (`/api/...`), autorización y códigos HTTP semánticos (200, 201, 400, 404).
   - NUNCA interactúan directamente con Entities ni Repositories.
   - El transporte de datos se realiza EXCLUSIVAMENTE mediante DTOs (@Valid RequestDTO y ResponseDTO).
2. Capa de Servicios (@Service):
   - Separación estricta entre contrato (interfaz) e implementación concreta.
   - Lógica de negocio pura, validaciones de dominio y transaccionalidad (@Transactional).
   - Mapeo bidireccional DTO <-> Entidad.
3. Capa de Persistencia (@Repository):
   - Interfaces que extienden `JpaRepository<Entidad, String>` con identificadores UUID VARCHAR(36).
4. Manejo de Excepciones:
   - Centralizado con `@RestControllerAdvice` retornando respuestas JSON homogéneas (`timestamp`, `status`, `error`, `message`).

## 4. FRONTEND Y SISTEMA DE DISEÑO (DARK NEON)
- TypeScript estricto: Prohibido usar `any` o tipos implícitos. Espejar los DTOs de Java dentro de `src/types/`.
- Componentes en PascalCase dentro de `src/views/` o `src/components/`.
- Identidad visual: Dark Neon. Aplicación de escritorio funcional, tecnológica y profesional.
- Estructura y Navegación: Navegación superior fija; catálogo con cuadrícula amplia de servicios orientada a la comparación ágil y densidad de información apropiada.
- Exclusiones de diseño: Sin landing page comercial ni portada de revista; sin diseño específico para móviles; evitar titulares gigantes y composiciones editoriales.
- Paleta visual Dark Neon:
  - Fondo principal: `#101017` (`bg-[#101017]`).
  - Superficies (tarjetas/paneles): `#1C1B26` (`bg-[#1C1B26]`).
  - Superficie secundaria / hover: `#20202B` (`bg-[#20202B]`).
  - Bordes estructurales: `#34313F` (`border-[#34313F]`).
  - Texto principal: `#F7F5FC` (`text-[#F7F5FC]`).
  - Texto secundario / metadatos: `#A5A1B3` (`text-[#A5A1B3]`).
  - Acentos funcionales dosificados:
    - Violeta eléctrico: `#8060FF` (`text-[#8060FF]`, `bg-[#8060FF]`, `border-[#8060FF]`).
    - Magenta: `#FF5597` (`text-[#FF5597]`, `border-[#FF5597]`).
    - Turquesa: `#35D6D0` (`text-[#35D6D0]`, `border-[#35D6D0]`).
- Tipografía: Sans-serif moderna y funcional (`Plus Jakarta Sans`, sans-serif de interfaz). Prohibidas fuentes serif (`Playfair Display`).
- Motion Design: Animaciones y microinteracciones fluidas y sutiles (CSS nativo y transiciones Svelte). Prohibidas dependencias pesadas externas de animación. Respeto incondicional a `prefers-reduced-motion`.
- Selector de Tema: Conmutador en navegación superior para alternar entre Dark Neon (fondo `#101017`) y AURA Original (fondo marfil `#FAF8F5`, acento cobre `#B8785E`). Sincronización en `src/lib/theme.svelte.ts` y `src/app.css`.
- Reglas detalladas de UI/UX y tokens frontend: Consultar `frontend/AGENTS.md`.

## 5. RESTRICCIONES EXPLÍCITAS DE DOMINIO (OUT OF SCOPE / R-01 a R-11)
- R-02 a R-04: Prohibido cualquier procedimiento médico, clínico, curativo o recolección/almacenamiento de historias clínicas y datos de salud.
- R-05: Solo existen roles `CLIENTE` y `PROVEEDOR`. Prohibido diseñar roles de administrador o superusuario.
- R-06: Autenticación local mediante correo y contraseña. Prohibido usar proveedores OAuth externos.
- R-08 a R-10: Prohibido el uso de APIs externas de mapas (Google Maps, Leaflet). Las zonas de atención son nombres descriptivos de comunas o barrios de Santiago de Cali en texto plano.
- R-11: Trazabilidad simple (`fecha_creacion`). Prohibido diseñar tablas complejas de auditoría de transiciones.

## 6. COMANDOS DE VERIFICACIÓN (CHECKPOINTS)
Antes de dar por finalizada una tarea, el agente debe verificar:
- Backend compila: `mvn clean test-compile -f backend/pom.xml`
- Frontend compila y verifica tipos: `npm --prefix frontend run check` o `npm --prefix frontend run build`


## 7. PROTOCOLO DE EJECUCIÓN Y REGISTRO DE PRUEBAS FUNCIONALES
- Formato de reporte: Diligenciar las tablas del Plan de Pruebas usando únicamente estados `C` (Conforme) y `NC` (No Conforme).
- Invariante de Conforme (`C`): Cuando un escenario cumple el 100% de las condiciones, la columna *Observaciones* debe registrar textualmente `No aplica`.
- Criterio de No Conforme (`NC`): Si se incumple al menos una condición del resultado esperado o criterio de aceptación, marcar `NC` y detallar en *Observaciones* el resultado obtenido, la discrepancia técnica identificada y la recomendación de corrección.
- Consistencia entre escenarios: No marcar `C` en un escenario de consulta si sus escenarios complementarios de consulta por identificador o ausencia de datos (`CA2`, `CA6`, `CA7`) evidencian que el control o vista unificada no existe en la interfaz.
- Verificación de rutas de catálogo y detalle: Toda vista de detalle o perfil debe contar con sincronización de ruta hash (`#/catalog/services/{id}`, `#/providers/{id}`) y presentar en interfaz tarjeta de error controlada ante respuestas HTTP 404 del backend.
