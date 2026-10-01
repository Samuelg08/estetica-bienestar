## 2026-10-01T16:56:00Z
You are a teamwork_preview_explorer specializing in Frontend Architecture.
Your working directory is: c:\estetica-bienestar\.agents\teamwork\frontend_explorer_1

MANDATORY: You MUST read c:\estetica-bienestar\.agents\teamwork\ORIGINAL_REQUEST.md and c:\estetica-bienestar\AGENTS.md before starting work.
Also check any relevant files in c:\estetica-bienestar\docs\ if applicable.

OBJECTIVE:
Conduct an exhaustive technical architecture and compliance audit of the entire frontend codebase in c:\estetica-bienestar\frontend\.

Verify strict compliance against AGENTS.md and project docs, specifically checking:
1. Tech Stack & Configuration:
   - Svelte, Vite, Tailwind CSS v4, TypeScript strict.
   - Check package.json for unauthorized external libraries or map libraries (e.g. Leaflet, Google Maps, Mapbox).
2. TypeScript strictness:
   - Prohibited use of `any` or implicit types.
   - Are backend DTOs mirrored in src/types/? Are components and services using them strictly?
3. Component conventions:
   - Are components named in PascalCase inside src/views/ or src/components/?
4. AURA Design System & Palette:
   - Ivory background: #FAF8F5 (bg-[#FAF8F5]).
   - Midnight Blue (text/primary buttons): #0B1528 (text-[#0B1528], bg-[#0B1528]).
   - Copper (accents/borders/hover): #B8785E (text-[#B8785E], border-[#B8785E]).
   - Are there unauthorized colors (e.g. standard Tailwind colors blue-500, red-600, gray-200, etc.) that violate the AURA palette?
5. Typography:
   - Serif (Playfair Display) in headers.
   - Sans-serif (Plus Jakarta Sans) in body text, buttons, inputs.
   - Check fonts configuration and usage.
6. Quality rules:
   - ZERO COMMENTS: Is there ANY commented-out code, TODO comment, or superfluous explanation in .svelte, .ts, .js, .css files?
7. Domain restrictions (R-01 to R-11):
   - R-02..R-04: Medical/clinical procedures or clinical history fields?
   - R-05: Roles other than CLIENTE and PROVEEDOR? (e.g. admin panels/views).
   - R-06: External OAuth buttons/providers?
   - R-08..R-10: Map components, Leaflet/Google Maps scripts, coordinates instead of plain text Cali neighborhoods?

SCOPE:
Read-only! Do NOT modify any existing source code. Inspect all Svelte, TypeScript, HTML, CSS, config files in frontend/.

OUTPUT:
Write your exhaustive findings report to:
c:\estetica-bienestar\.agents\teamwork\frontend_explorer_1\frontend_audit.md
and write a standard handoff report to:
c:\estetica-bienestar\.agents\teamwork\frontend_explorer_1\handoff.md

Each finding MUST specify:
- Offending file path
- Line number(s) or section
- Exact code snippet
- Specific rule violated (from AGENTS.md / docs)
- Severity / impact

When complete, send a message back to the orchestrator with the summary of findings and the path to frontend_audit.md.
