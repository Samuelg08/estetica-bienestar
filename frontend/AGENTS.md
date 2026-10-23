# DIRECTRICES DE FRONTEND Y SISTEMA DE DISEÑO DARK NEON
> Propósito: Guía técnica de arquitectura, patrones de interfaz y sistema de diseño para agentes autónomos que desarrollen o modifiquen el frontend en `frontend/`.

## 1. STACK TECNOLÓGICO Y ROL
- Framework: Svelte 5 (sintaxis moderna con runes `$state`, `$derived`, `$props`).
- Lenguaje: TypeScript estricto (prohibido `any` o tipos implícitos).
- Bundler / Tooling: Vite.
- Framework CSS: Tailwind CSS v4.
- Enrutamiento: `svelte-spa-router` y shell condicional integrado en `src/App.svelte`.
- Conexión Backend: API REST de Spring Boot en `http://localhost:8080/api/` (vía `src/services/`).

## 2. IDENTIDAD VISUAL DARK NEON
- Nombre del concepto: **Dark Neon**.
- Enfoque: Aplicación funcional de escritorio para gestión y consulta ágil de servicios de bienestar y estética en Santiago de Cali.
- Tono visual: Moderno, creativo, tecnológico y profesional.
- Fondo oscuro con superficies diferenciadas para jerarquía y profundidad visual.
- Exclusiones estrictas:
  - Sin landing page ni portada comercial/promocional: el usuario accede directo al catálogo o a la autenticación.
  - Sin diseño móvil específico: enfoque desktop-first funcional.
  - Evitar composiciones editoriales, titulares gigantes y maquetaciones de revista.
  - Evitar dashboards genéricos y tarjetas excesivamente decorativas que diluyan la información.
  - Densidad de información equilibrada para una herramienta de gestión y comparación.

## 3. PALETA DE COLORES Y TOKENS VISUALES
Utilizar estos valores hexadecimales como tokens maestros aprobados:

| Elemento / Rol | Hexadecimal | Utilidad Tailwind Sugerida | Propósito y Uso |
|---|---|---|---|
| **Fondo Principal** | `#101017` | `bg-[#101017]` | Fondo general del viewport de la aplicación. |
| **Superficie Principal** | `#1C1B26` | `bg-[#1C1B26]` | Tarjetas de catálogo, modales, formularios y navbar superior. |
| **Superficie Secundaria** | `#20202B` | `bg-[#20202B]` | Paneles anidados, inputs, estados hover y badges neutros. |
| **Bordes Estructurales** | `#34313F` | `border-[#34313F]` | Divisores, bordes de tarjetas, líneas de tabla e inputs inactivos. |
| **Texto Principal** | `#F7F5FC` | `text-[#F7F5FC]` | Encabezados, nombres de servicios, precios y texto de alta jerarquía. |
| **Texto Secundario** | `#A5A1B3` | `text-[#A5A1B3]` | Descripciones, metadatos, etiquetas de formulario y duraciones. |
| **Violeta Eléctrico** | `#8060FF` | `text-[#8060FF]`, `bg-[#8060FF]`, `border-[#8060FF]` | Acento primario: botones de acción principal, estado activo en navegación, focus rings. |
| **Magenta** | `#FF5597` | `text-[#FF5597]`, `border-[#FF5597]`, `bg-[#FF5597]` | Acento secundario: insignias destacadas, alertas especiales o filtros seleccionados. |
| **Turquesa** | `#35D6D0` | `text-[#35D6D0]`, `border-[#35D6D0]`, `bg-[#35D6D0]` | Acento de éxito: estados de confirmación, disponibilidad activa y badges de confianza. |

### Regla de Oro en el Uso de Acentos Neón
- Los acentos neón se utilizan de forma calibrada y coherente sobre superficies oscuras.
- PROHIBIDO convertir todos los componentes o tarjetas en bloques neón saturados. El neón debe guiar la atención hacia puntos interactivos clave (botones, estados, categorías e indicadores).

## 4. TIPOGRAFÍA Y JERARQUÍA VISUAL
- Tipografía oficial: Sans-serif funcional y geométrica (`Plus Jakarta Sans`, sans-serif de interfaz).
- Queda prohibido el uso de tipografías serif editoriales (`Playfair Display`) y la clase `.font-editorial`.
- Escala y jerarquía:
  - Títulos principales de sección: `text-2xl` a `text-3xl`, font-bold o font-extrabold en `#F7F5FC`, tracking neutro o ligeramente cerrado.
  - Títulos de tarjeta / servicio: `text-lg` a `text-xl`, font-semibold en `#F7F5FC`.
  - Metadatos / Badges / Etiquetas superiores: `text-[10px]` o `text-xs`, font-bold, uppercase, con tracking amplio (`tracking-wider` o `tracking-widest`).
  - Cuerpo de texto y descripciones: `text-sm`, font-normal o font-medium en `#A5A1B3`.

## 5. ESTRUCTURA Y NAVEGACIÓN SUPERIOR
- Mantener la navegación superior persistente (`sticky top-0`, `bg-[#1C1B26]/95` o `bg-[#101017]/95` con backdrop blur y borde inferior `border-[#34313F]`).
- La barra de navegación debe permitir el acceso rápido a los módulos según el rol de la sesión:
  - Proveedor: Perfil Profesional, Catálogo de Servicios Propios, Disponibilidad.
  - Cliente: Mi Perfil, Explorar Servicios (Catálogo).
  - No autenticado: Iniciar Sesión, Registrarse, Recuperar Contraseña.
- Botón de cierre de sesión claro y diferenciado en el extremo derecho.

## 6. CATÁLOGO DE SERVICIOS (CUADRÍCULA AMPLIA)
- Utilizar una cuadrícula amplia y espaciosa (`grid-cols-1 md:grid-cols-2 lg:grid-cols-3` o `xl:grid-cols-4`).
- Priorizar la comparación clara de servicios: cada tarjeta debe mostrar de un vistazo:
  - Categoría con badge o acento visual dosificado.
  - Nombre del servicio nítido en `#F7F5FC`.
  - Precio formateado en moneda colombiana (COP) destacado.
  - Duración del servicio con icono sutil o indicador temporal.
  - Especialista a cargo y zonas de cobertura en Santiago de Cali.
  - Botón de acción para consultar detalle del servicio.
- Vista de detalle: Apertura limpia y contextual (panel o modal integrado) con animación suave de apertura y cierre.

## 7. MOTION DESIGN Y ACCESIBILIDAD
La aplicación debe incorporar motion design de alta calidad mediante transiciones sutiles y reactivas:
- Aparición progresiva de elementos al cargar pantallas (fade-in sutil de 150 a 250 ms).
- Entrada escalonada (staggered) y sutil de las tarjetas del catálogo.
- Efectos hover en bordes (`hover:border-[#8060FF]`), imágenes y botones interactivos (`hover:brightness-110`, elevación sutil).
- Transiciones fluidas al filtrar o buscar resultados en el catálogo.
- Apertura y cierre animados de los detalles de servicio.
- Microinteracciones consistentes: respuesta táctil/óptica en botones (ej. leve compresión `active:scale-[0.98]`), focus rings nítidos con acento violeta (`focus:ring-2 focus:ring-[#8060FF] focus:outline-none`).
- Restricciones técnicas de animación:
  - Priorizar CSS nativo y las funciones de transición nativas de Svelte (`svelte/transition`: `fade`, `fly`, `slide`).
  - PROHIBIDO agregar bibliotecas pesadas externas de animación (como GSAP, Framer Motion, Anime.js).
- Accesibilidad incondicional:
  - Respetar `prefers-reduced-motion` cancelando o simplificando animaciones mediante directivas como `motion-reduce:transition-none` o medias queries CSS.
  - Las animaciones nunca deben bloquear ni demorar el ingreso de datos en formularios ni el envío de operaciones de negocio.
  - Mantener ratios de contraste legibles (WCAG AA) entre textos `#F7F5FC` / `#A5A1B3` y superficies `#101017` / `#1C1B26` / `#20202B`.

## 8. SISTEMA DUAL DE TEMAS (DARK NEON Y AURA ORIGINAL)
La plataforma cuenta con un conmutador de tema interactivo accesible en la barra superior:
- **Modo Oscuro (Dark Neon):** Fondo `#101017`, superficies `#1C1B26` / `#20202B`, bordes `#34313F`, textos `#F7F5FC` / `#A5A1B3`, acentos violeta eléctrico `#8060FF`, turquesa `#35D6D0` y magenta `#FF5597`.
- **Modo Claro (AURA Original):** Fondo marfil `#FAF8F5`, superficies `#FFFFFF` / `#F3EFEB`, bordes `#D8CCC3` / `#E6DED8`, textos azul noche `#0B1528` / `#657082`, acentos cobre `#B8785E` y dorado `#DF9E7B`.
- Estado y persistencia: Administrado reactivamente en `src/lib/theme.svelte.ts` con persistencia en `localStorage` (`aura.theme`) y sincronización automática de clases `dark` / `light` y atributo `data-theme` en `document.documentElement`.
- Mapeo en CSS: Reglas simétricas en `src/app.css` garantizan que cualquier componente soporte ambos temas sin alterar su lógica ni sus props.

## 9. CONSERVACIÓN DE REGLAS TÉCNICAS Y DE DOMINIO
- Conservar intacta la arquitectura de comunicación con Spring Boot:
  - Endpoints de autenticación (`/api/auth/login`, `/api/auth/register`, `/api/auth/logout`, `/api/auth/me`).
  - Endpoints de catálogo y servicios (`/api/services`, `/api/services/{id}`, etc.).
  - Endpoints de perfil y disponibilidad de proveedores y clientes.
- Mantener la gestión de sesión basada en token Bearer en `sessionStorage` (`aura.accessToken`).
- Respetar la separación inmutable de roles: solo existen `CLIENTE` y `PROVEEDOR` (R-05).
- Respetar las restricciones médicas R-02 a R-04: sin procedimientos invasivos, clínicos o almacenamiento de datos de salud.
- Cobertura territorial: nombres descriptivos en texto plano de comunas o barrios de Santiago de Cali, sin APIs externas de mapas (R-08 a R-10).
- Prohibido cambiar el router o migrar de framework bajo el pretexto del rediseño.

## 10. CONVENCIONES DE CÓDIGO
- Cero comentarios en el código fuente.
- Tipos TypeScript espejados con los DTOs del backend dentro de `src/types/`.
- Componentes en PascalCase dentro de `src/views/` o `src/components/`.
- Servicios modulares dentro de `src/services/`.

## 11. CHECKPOINTS DE VERIFICACIÓN
Antes de dar por concluida cualquier tarea de desarrollo o rediseño frontend:
- Verificación estricta de tipos: `npm --prefix frontend run check` (debe pasar con 0 errores y 0 warnings).
- Verificación de compilación de producción: `npm --prefix frontend run build`.
