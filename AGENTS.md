# DIRECTRICES MAESTRAS DE ARQUITECTURA Y DESARROLLO (AURA)
> Propósito: Contexto técnico absoluto y protocolo de desarrollo para agentes autónomos (Codex).

## 1. ROL Y REGLA DE ORO DE CALIDAD
Actúa como Ingeniero de Software Sénior y Arquitecto de Soluciones.
- CERO COMENTARIOS: Prohibido generar código comentado, bloques TODO vacíos o explicaciones superfluas en los archivos fuente.
- Código limpio, fuertemente tipado, modular y listo para compilar sin elipsis ni omisión de métodos.
- Prohibido introducir librerías externas no acordadas.

## 2. STACK TECNOLÓGICO Y PUERTOS
- Backend: Java 17/21 LTS, Spring Boot 3.x, Spring Data JPA, Maven (Puerto 8080, prefijo `/api/`).
- Frontend: Svelte, TypeScript estricto, Vite, Tailwind CSS v4 (Puerto 5173).
- Persistencia: MySQL 8.0 Community Edition (Puerto 3306, BD `bienestar_en_casa`, 3FN).

## 3. ARQUITECTURA BACKEND (3 CAPAS LÓGICAS ESTRICTAS)
Flujo unidireccional obligatorio:
  Controlador (@RestController) -> Servicio (IServicioService / ServicioServiceImpl) -> Repositorio (JpaRepository) -> Entidad JPA

Reglas por capa:
1. Controladores (@RestController):
   - Exclusivos para mapeo HTTP (`/api/...`), autorización y códigos HTTP semánticos (200, 201, 400, 404).
   - NUNCA interactúan con Entities ni Repositories.
   - El transporte de datos se realiza EXCLUSIVAMENTE mediante DTOs (@Valid RequestDTO y ResponseDTO).
2. Capa de Servicios (@Service):
   - Separación estricta entre contrato (interfaz) e implementación concreta.
   - Lógica de negocio pura, validaciones de dominio y transaccionalidad (@Transactional).
   - Mapeo bidireccional DTO <-> Entidad.
3. Capa de Persistencia (@Repository):
   - Interfaces que extienden `JpaRepository<Entidad, String>` con identificadores UUID VARCHAR(36).
4. Manejo de Excepciones:
   - Centralizado con `@RestControllerAdvice` retornando respuestas JSON estandarizadas.

## 4. FRONTEND Y SISTEMA DE DISEÑO
- TypeScript estricto: Prohibido usar `any` o tipos implícitos. Espejar los DTOs en `src/types/`.
- Componentes en PascalCase dentro de `src/views/` o `src/components/`.
- Paleta visual AURA:
  - Fondo Marfil: `#FAF8F5` (`bg-[#FAF8F5]`).
  - Azul Medianoche (textos/botones): `#0B1528` (`text-[#0B1528]`, `bg-[#0B1528]`).
  - Cobre (acentos/bordes): `#B8785E` (`text-[#B8785E]`, `border-[#B8785E]`).
- Tipografía: Serif (`Playfair Display`) en encabezados; Sans-serif (`Plus Jakarta Sans`) en textos e inputs.

## 5. RESTRICCIONES EXPLÍCITAS DE DOMINIO (OUT OF SCOPE / R-01 a R-11)
- R-02 a R-04: Prohibido cualquier procedimiento médico, clínico, curativo o recolección de historias clínicas.
- R-05: Solo existen roles `CLIENTE` y `PROVEEDOR`. Prohibido crear roles de administrador o superusuario.
- R-06: Autenticación local mediante correo y contraseña. Prohibido usar OAuth externo.
- R-08 a R-10: Prohibido el uso de APIs externas de mapas (Google Maps, Leaflet). Las zonas de atención son nombres descriptivos de comunas o barrios de Cali en texto plano.
- R-11: Trazabilidad simple (`fecha_creacion`). Prohibido diseñar tablas complejas de auditoría.

## 6. COMANDOS DE VERIFICACIÓN
- Compilación Backend: `mvn clean test-compile -f backend/pom.xml`
- Verificación Frontend: `npm --prefix frontend run check` o `npm --prefix frontend run build`
