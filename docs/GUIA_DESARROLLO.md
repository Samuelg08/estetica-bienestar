# GUÍA DE DESARROLLO, INTEGRACIÓN Y CONTRATOS COMPARTIDOS
> **Proyecto:** Bienestar en Casa / AURA  
> **Propósito:** Manual práctico para desarrolladores y agentes de IA. Explica qué hace cada archivo existente, en qué carpetas programar cada Historia de Usuario (HU), cuándo crear un archivo nuevo y cuándo está permitido modificar uno existente.

---

## 1. MAPA DEL SISTEMA: ¿QUÉ HACE CADA ARCHIVO EXISTENTE?

Antes de modificar código, este es el propósito de los archivos activos del repositorio:

### A. Base de Datos (`database/`)
* **`database/schema.sql`:** Contiene la estructura formal (DDL) de la base de datos `bienestar_en_casa`. Define las tablas `usuarios` (con `version_sesion`), `proveedores` y `servicios`.
* **`database/seed.sql`:** Registros semilla de prueba para pruebas manuales locales.

### B. Backend Spring Boot (`backend/src/main/java/com/bienestar/backend/`)
* **`BackendApplication.java`:** Punto de entrada del servidor Spring Boot. **No se modifica.**
* **`config/CorsConfig.java`:** Habilita la comunicación HTTP entre el puerto `5173` (Svelte) y el `8080` (Spring Boot).
* **`entities/` (`Usuario.java`, `Proveedor.java`, `Servicio.java`):** Clases JPA que representan las tablas físicas de MySQL.
* **`repositories/ServicioRepository.java`:** Interfaz de Spring Data JPA para consultar y persistir en la tabla `servicios`.
* **`services/IServicioService.java` y `services/impl/ServicioServiceImpl.java`:** Lógica de negocio de la HU-06 (validaciones de precio, duración y asociación al proveedor).
* **`controllers/ServicioController.java`:** Endpoint `POST /api/services` que recibe las solicitudes de creación de servicios.
* **`dto/request/ServicioRequestDTO.java` y `dto/response/ServicioResponseDTO.java`:** Objetos de transferencia que definen el contrato JSON exacto que viaja por la red.
* **`resources/application.properties`:** Parámetros de conexión JDBC a MySQL local.

### C. Frontend Svelte + TypeScript (`frontend/`)
* **`index.html`:** Contenedor HTML base con las fuentes de interfaz sans-serif (`Plus Jakarta Sans`).
* **`src/main.ts`:** Inicializa y monta la aplicación Svelte en el DOM. **No se modifica.**
* **`src/app.css`:** Importa Tailwind CSS v4 y define los tokens visuales del sistema **Dark Neon** (`#101017`, superficies `#1C1B26` / `#20202B`, bordes `#34313F`, textos `#F7F5FC` / `#A5A1B3` y acentos violeta, magenta y turquesa).
* **`src/App.svelte`:** Componente raíz integrador que renderiza condicionalmente las pantallas del sistema.
* **`src/types/service.ts`:** Tipos TypeScript (`ServicioRequest`, `ServicioResponse`) que reflejan los DTOs del backend.
* **`src/lib/ServiceForm.svelte`:** Formulario visual de registro de servicios de la HU-06.

---

## 2. LA REGLA DE ORO: ¿CREO UN ARCHIVO NUEVO O MODIFICO UNO EXISTENTE?

**El 90% de una nueva Historia de Usuario se resuelve creando archivos nuevos dentro de tu propio espacio modular.**

| Elemento a Construir | ¿Crear archivo nuevo o Modificar existente? | ¿Dónde se ubica? | Regla obligatoria |
| :--- | :--- | :--- | :--- |
| **Tabla de Base de Datos** | **Modificar existente** (`database/schema.sql`) | Al final del archivo | Usar `CREATE TABLE IF NOT EXISTS`. Prohibido usar `DROP TABLE` o alterar columnas existentes. |
| **Entidad JPA de tu HU** | **Crear archivo nuevo** | `backend/.../entities/` | Si tu HU usa una tabla nueva (ej. `Cliente.java`), crea su propia entidad. |
| **Repositorio JPA** | **Crear archivo nuevo** | `backend/.../repositories/` | Crea una interfaz nueva que extienda `JpaRepository<T, String>`. |
| **Lógica de Negocio** | **Crear archivos nuevos** | `backend/.../services/` y `/impl/` | Crea contrato e implementación (ej. `IClientService.java` y `ClientServiceImpl.java`). |
| **Controlador REST** | **Crear archivo nuevo** | `backend/.../controllers/` | Un `@RestController` dedicado para tu módulo (ej. `ClientController.java` para `/api/clients`). |
| **DTOs de Entrada/Salida** | **Crear archivos nuevos** | `backend/.../dto/request/` y `/response/` | Clases dedicadas (ej. `ClientProfileDTO.java`). Prohibido exponer entidades directamente. |
| **Contratos TypeScript** | **Crear archivo nuevo** | `frontend/src/types/` | Crea el espejo estricto de tus DTOs (ej. `client.ts` o `auth.ts`). |
| **Pantalla / Vista Svelte** | **Crear archivo nuevo** | `frontend/src/views/` (o `src/lib/`) | Construye tu pantalla completa en su propio archivo (ej. `ClientProfileView.svelte`). |
| **Ver tu pantalla en el navegador** | **Modificar existente** (`frontend/src/App.svelte`) | Sección `<script>` y `<main>` | Importa tu vista y úsala condicionalmente para probar sin borrar las de tus compañeros. |

---

## 3. SECUENCIA PASO A PASO PARA IMPLEMENTAR UNA HU

Sigue este orden de persistencia hacia la interfaz:

```text
[1. Base de Datos] ──► [2. DTOs & Entidades] ──► [3. Repositorio & Servicio] ──► [4. Controlador REST] ──► [5. Frontend Svelte]
```

### Paso 1: Base de Datos (`database/schema.sql`)
1. Verifica si los atributos requeridos ya existen en `schema.sql`.
2. Si requieres tablas adicionales (ej. tabla `clientes` para HU-04), agrégala al final del script mediante `CREATE TABLE IF NOT EXISTS` con llaves `VARCHAR(36)`.

### Paso 2: Backend — DTOs y Entidad JPA
1. Crea la entidad en `backend/src/main/java/com/bienestar/backend/entities/` mapeando tipos exactos de MySQL.
2. En `backend/.../dto/request/`, crea los DTOs de entrada con Bean Validation (`@NotNull`, `@NotBlank`, `@Positive`, `@Size`).
3. En `backend/.../dto/response/`, crea los DTOs de respuesta limpia.

### Paso 3: Backend — Repositorio y Servicio
1. En `backend/.../repositories/`, define la interfaz extendiendo `JpaRepository<TuEntidad, String>`.
2. En `backend/.../services/`, declara la interfaz con las operaciones de negocio (ej. `IClientService.java`).
3. En `backend/.../services/impl/`, crea la clase concreta con `@Service` y `@Transactional` implementando la lógica y el mapeo DTO <-> Entidad.

### Paso 4: Backend — Controlador REST
1. En `backend/.../controllers/`, crea tu clase con `@RestController`, inyectando únicamente la interfaz del servicio.
2. Configura rutas bajo `/api/...`, validación de entrada con `@Valid` y retornos de estado semánticos (`200 OK`, `201 Created`, `400 Bad Request`, `404 Not Found`).
3. Valida la respuesta con Swagger (`http://localhost:8080/swagger-ui.html`) o Postman antes de pasar al frontend.

### Paso 5: Frontend — Tipos TypeScript y Vista Svelte
1. **Tipos:** Crea tus interfaces en `frontend/src/types/` replicando fielmente los DTOs de Java.
2. **Vista:** Diseña el componente `.svelte` en `frontend/src/views/` utilizando `<script lang="ts">` y clases utilitarias de Tailwind CSS v4 bajo la dirección visual **Dark Neon** (consultar `frontend/AGENTS.md`):
   - Fondo principal: `bg-[#101017]`
   - Superficies de tarjetas y paneles: `bg-[#1C1B26]`, secundaria `bg-[#20202B]`
   - Bordes estructurales: `border-[#34313F]`
   - Textos: principal `text-[#F7F5FC]`, secundario `text-[#A5A1B3]`
   - Acentos funcionales: Violeta eléctrico (`#8060FF`), Magenta (`#FF5597`), Turquesa (`#35D6D0`)
   - Tipografía y estructura: Sans-serif funcional (`Plus Jakarta Sans`), catálogo en cuadrícula amplia de escritorio, microinteracciones sutiles y transiciones nativas respetando `prefers-reduced-motion`.
3. **Prueba:** Enlaza la vista en `frontend/src/App.svelte` mediante un selector condicional para probar la interacción sin pisar el trabajo de otros.

---

## 4. DICCIONARIO DE CARPETAS DEL PROYECTO

Referencia de ubicación de archivos en el árbol del repositorio:

```text
estetica-bienestar/
├── database/                      -> SOLO scripts SQL (schema.sql, seed.sql)
├── backend/src/main/java/com/bienestar/backend/
│   ├── config/                    -> Clases @Configuration (CORS, Seguridad)
│   ├── controllers/               -> Clases @RestController (rutas /api/...)
│   ├── dto/request/               -> DTOs de entrada con @Valid
│   ├── dto/response/              -> DTOs de salida retornados al frontend
│   ├── entities/                  -> Modelos @Entity de persistencia JPA
│   ├── exceptions/                -> Clases de excepción y @RestControllerAdvice
│   ├── repositories/              -> Interfaces JpaRepository
│   └── services/                  -> Interfaces de negocio (ej. IServicioService)
│       └── impl/                  -> Clases @Service con la lógica transaccional
└── frontend/src/
    ├── app.css                    -> Directivas de Tailwind CSS y variables de marca
    ├── App.svelte                 -> Shell integrador de componentes y vistas
    ├── components/common/         -> Elementos reutilizables (Navbar, Alert, Modal)
    ├── services/                  -> Funciones fetch hacia localhost:8080
    ├── types/                     -> Interfaces TypeScript de contratos compartidos
    └── views/                     -> Pantallas completas de cada Historia de Usuario
```

---

## 5. FLUJO DE ENTREGA EN GIT (SIN CONFLICTOS)

Protocolo obligatorio para no sobrescribir el código de los demás integrantes:

1. **Partir de la rama base actualizada:**
   ```bash
   git checkout main
   git pull origin main
   git checkout -b feature/HU-XX-nombre-tarea
   ```
2. **Validar compilación local:** Confirmar que el backend compila con `mvn clean test-compile -f backend/pom.xml` y el frontend con `npm --prefix frontend run check`.
3. **Limpieza de código:** Eliminar `console.log`, `System.out.println` o bloques de código comentado.
4. **Sincronizar antes de subir:**
   ```bash
   git checkout main
   git pull origin main
   git checkout feature/HU-XX-nombre-tarea
   git merge main
   ```
5. **Commit semántico vinculado a la Issue:**
   ```bash
   git add .
   git commit -m "feat(modulo): implementacion de HU-XX closes #ID"
   git push origin feature/HU-XX-nombre-tarea
   ```
   *(Sustituye `#ID` por el número de Issue en GitHub Projects para automatizar la transición a Done).*
