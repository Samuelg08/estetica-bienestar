<script lang="ts">
    type Rol = 'CLIENTE' | 'PROVEEDOR';

    interface RegistroRequest {
        correo: string;
        contrasena: string;
        rol: Rol;
        nombreCompleto?: string;
        tituloProfesional?: string;
        aniosExperiencia?: number;
        telefono?: string;
    }

    interface RegistroResponse {
        id: string;
        correo: string;
        rol: Rol;
    }

    let rol: Rol = 'CLIENTE';
    let correo = '';
    let contrasena = '';
    let nombreCompleto = '';
    let tituloProfesional = '';
    let aniosExperiencia: number | undefined = undefined;
    let telefono = '';
    let cargando = false;
    let mensajeExito: string | null = null;
    let mensajeError: string | null = null;
    let errores: Record<string, string> = {};

    function validar(): boolean {
        errores = {};
        const correoLimpio = correo.trim();

        if (!correoLimpio) {
            errores.correo = 'El correo electrónico es obligatorio.';
        } else if (correoLimpio.length > 100 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correoLimpio)) {
            errores.correo = 'Ingresa un correo electrónico válido (máximo 100 caracteres).';
        }

        const longitudUtf8 = new TextEncoder().encode(contrasena).length;
        if (contrasena.length < 8 || !/[\p{L}]/u.test(contrasena) || !/\d/.test(contrasena)) {
            errores.contrasena = 'Usa al menos 8 caracteres, con una letra y un número.';
        } else if (longitudUtf8 > 72) {
            errores.contrasena = 'La contraseña no puede exceder 72 bytes en UTF-8.';
        }

        if (rol === 'PROVEEDOR') {
            if (!nombreCompleto.trim()) errores.nombreCompleto = 'Ingresa tu nombre completo.';
            if (!tituloProfesional.trim()) errores.tituloProfesional = 'Ingresa tu título profesional.';
            if (aniosExperiencia === undefined || !Number.isInteger(aniosExperiencia) || aniosExperiencia < 0) {
                errores.aniosExperiencia = 'Ingresa un número entero de años igual o mayor a cero.';
            }
            if (!telefono.trim()) errores.telefono = 'Ingresa tu teléfono.';
            if (nombreCompleto.trim().length > 100) errores.nombreCompleto = 'Máximo 100 caracteres.';
            if (tituloProfesional.trim().length > 120) errores.tituloProfesional = 'Máximo 120 caracteres.';
            if (telefono.trim().length > 20) errores.telefono = 'Máximo 20 caracteres.';
        }

        return Object.keys(errores).length === 0;
    }

    async function handleSubmit(event: SubmitEvent) {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;
        errores = {};

        if (!validar()) return;

        const registro: RegistroRequest = {
            correo: correo.trim(),
            contrasena,
            rol
        };

        if (rol === 'PROVEEDOR') {
            registro.nombreCompleto = nombreCompleto.trim();
            registro.tituloProfesional = tituloProfesional.trim();
            registro.aniosExperiencia = aniosExperiencia ?? 0;
            registro.telefono = telefono.trim();
        }

        cargando = true;
        try {
            const response = await fetch('http://localhost:8080/api/auth/register', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(registro)
            });
            const payload = await response.json().catch(() => null);

            if (!response.ok) {
                if (payload?.errors && typeof payload.errors === 'object') {
                    errores = payload.errors as Record<string, string>;
                }
                throw new Error(payload?.message ?? `No fue posible completar el registro (${response.status}).`);
            }

            const cuenta = payload as RegistroResponse;
            mensajeExito = `La cuenta de ${cuenta.rol === 'CLIENTE' ? 'cliente' : 'proveedor'} quedó creada para ${cuenta.correo}.`;
            correo = '';
            contrasena = '';
            nombreCompleto = '';
            tituloProfesional = '';
            aniosExperiencia = undefined;
            telefono = '';
        } catch (error) {
            mensajeError = error instanceof Error ? error.message : 'No se pudo conectar con el servidor.';
        } finally {
            cargando = false;
        }
    }
</script>

<div class="max-w-xl mx-auto w-full px-4">
    <section class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
        <header class="border-b border-[#E6DED8] pb-5 mb-6">
            <div class="flex items-center justify-between mb-2">
                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">Acceso y gestión de cuenta • HU-01</span>
                <span class="text-[11px] font-semibold text-[#657082]">Cali, Colombia</span>
            </div>
            <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight">Crea tu cuenta AURA</h1>
            <p class="text-[#657082] text-xs sm:text-sm mt-1.5 leading-relaxed">
                Regístrate como cliente o proveedor para comenzar a usar la plataforma.
            </p>
        </header>

        {#if mensajeExito}
            <div class="mb-6 p-4 bg-[#FAF8F5] border border-emerald-300 rounded-2xl text-sm text-emerald-950" role="status">
                <strong class="font-bold block">Cuenta creada</strong>
                <span>{mensajeExito}</span>
            </div>
        {/if}

        {#if mensajeError}
            <div class="mb-6 p-4 bg-[#FAF8F5] border border-rose-300 rounded-2xl text-sm text-rose-800" role="alert">
                <strong class="font-bold block text-rose-950">No se pudo completar el registro</strong>
                <span>{mensajeError}</span>
            </div>
        {/if}

        <form onsubmit={handleSubmit} class="space-y-5" novalidate>
            <div>
                <label for="rol" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                    Quiero registrarme como <span class="text-[#B8785E]">*</span>
                </label>
                <select id="rol" bind:value={rol} required class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]">
                    <option value="CLIENTE">Cliente</option>
                    <option value="PROVEEDOR">Proveedor</option>
                </select>
            </div>

            <div>
                <label for="correo" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                    Correo electrónico <span class="text-[#B8785E]">*</span>
                </label>
                <input id="correo" type="email" bind:value={correo} maxlength="100" autocomplete="email" required aria-invalid={!!errores.correo} aria-describedby={errores.correo ? 'error-correo' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" placeholder="nombre@correo.com" />
                {#if errores.correo}<span id="error-correo" class="text-xs text-rose-700 mt-1 block">{errores.correo}</span>{/if}
            </div>

            <div>
                <label for="contrasena" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                    Contraseña <span class="text-[#B8785E]">*</span>
                </label>
                <input id="contrasena" type="password" bind:value={contrasena} minlength="8" maxlength="72" autocomplete="new-password" required aria-invalid={!!errores.contrasena} aria-describedby={errores.contrasena ? 'error-contrasena' : 'ayuda-contrasena'} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" placeholder="Mínimo 8 caracteres" />
                <span id="ayuda-contrasena" class="text-[10px] text-[#657082] mt-1 block">Incluye al menos una letra y un número.</span>
                {#if errores.contrasena}<span id="error-contrasena" class="text-xs text-rose-700 mt-1 block">{errores.contrasena}</span>{/if}
            </div>

            {#if rol === 'PROVEEDOR'}
                <div class="border-t border-[#E6DED8] pt-5 space-y-5">
                    <h2 class="text-sm font-bold text-[#0B1528]">Información profesional</h2>
                    <div>
                        <label for="nombreCompleto" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Nombre completo <span class="text-[#B8785E]">*</span></label>
                        <input id="nombreCompleto" type="text" bind:value={nombreCompleto} maxlength="100" autocomplete="name" required aria-invalid={!!errores.nombreCompleto} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" />
                        {#if errores.nombreCompleto}<span class="text-xs text-rose-700 mt-1 block">{errores.nombreCompleto}</span>{/if}
                    </div>
                    <div>
                        <label for="tituloProfesional" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Título profesional <span class="text-[#B8785E]">*</span></label>
                        <input id="tituloProfesional" type="text" bind:value={tituloProfesional} maxlength="120" required aria-invalid={!!errores.tituloProfesional} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" />
                        {#if errores.tituloProfesional}<span class="text-xs text-rose-700 mt-1 block">{errores.tituloProfesional}</span>{/if}
                    </div>
                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                        <div>
                            <label for="aniosExperiencia" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Años de experiencia <span class="text-[#B8785E]">*</span></label>
                            <input id="aniosExperiencia" type="number" bind:value={aniosExperiencia} min="0" step="1" required aria-invalid={!!errores.aniosExperiencia} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" />
                            {#if errores.aniosExperiencia}<span class="text-xs text-rose-700 mt-1 block">{errores.aniosExperiencia}</span>{/if}
                        </div>
                        <div>
                            <label for="telefono" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Teléfono <span class="text-[#B8785E]">*</span></label>
                            <input id="telefono" type="tel" bind:value={telefono} maxlength="20" autocomplete="tel" required aria-invalid={!!errores.telefono} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" />
                            {#if errores.telefono}<span class="text-xs text-rose-700 mt-1 block">{errores.telefono}</span>{/if}
                        </div>
                    </div>
                </div>
            {/if}

            <button type="submit" disabled={cargando} class="w-full py-3.5 px-6 bg-[#0B1528] hover:bg-[#182A4A] active:bg-[#060D1A] text-[#FAF8F5] font-bold rounded-xl text-sm shadow-[0_4px_25px_-4px_rgba(11,21,40,0.18)] transition-all disabled:opacity-60 disabled:cursor-not-allowed">
                {cargando ? 'Creando cuenta…' : 'Crear cuenta'}
            </button>
        </form>
    </section>
</div>
