<script lang="ts">
    import type { RegistroRequest, RolUsuario } from '../types/auth';
    import { registrarUsuario } from '../services/auth';

    // Límites alineados con el esquema SQL y el DTO del backend.
    const MAX_CORREO = 50;
    const MAX_NOMBRE = 50;
    const MAX_TELEFONO = 20;
    const MAX_DIRECCION = 60;
    const MAX_ZONA = 100;
    const MAX_DESCRIPCION = 500;

    let rol = $state<RolUsuario>('CLIENTE');
    let correo = $state('');
    let contrasena = $state('');
    let nombre = $state('');
    let apellido = $state('');
    let direccionPrincipal = $state('');
    let telefono = $state('');
    let zonaAtencion = $state('');
    let descripcionPerfil = $state('');
    let cargando = $state(false);
    let mensajeExito = $state<string | null>(null);
    let mensajeError = $state<string | null>(null);
    let errores = $state<Record<string, string>>({});

    function validar(): boolean {
        errores = {};
        const correoLimpio = correo.trim();

        if (!correoLimpio) {
            errores.correo = 'El correo electrónico es obligatorio.';
        } else if (correoLimpio.length > MAX_CORREO || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correoLimpio)) {
            errores.correo = `Ingresa un correo electrónico válido (máximo ${MAX_CORREO} caracteres).`;
        }

        const longitudUtf8 = new TextEncoder().encode(contrasena).length;
        if (contrasena.length < 8 || !/[\p{L}]/u.test(contrasena) || !/\d/.test(contrasena)) {
            errores.contrasena = 'Usa al menos 8 caracteres, con una letra y un número.';
        } else if (longitudUtf8 > 72) {
            errores.contrasena = 'La contraseña no puede exceder 72 bytes en UTF-8.';
        }

        if (!nombre.trim()) errores.nombre = 'Ingresa tu nombre.';
        else if (nombre.trim().length > MAX_NOMBRE) errores.nombre = `Máximo ${MAX_NOMBRE} caracteres.`;

        if (!apellido.trim()) errores.apellido = 'Ingresa tu apellido.';
        else if (apellido.trim().length > MAX_NOMBRE) errores.apellido = `Máximo ${MAX_NOMBRE} caracteres.`;

        if (rol === 'CLIENTE') {
            if (!direccionPrincipal.trim()) errores.direccionPrincipal = 'Ingresa tu dirección principal.';
            else if (direccionPrincipal.trim().length > MAX_DIRECCION) {
                errores.direccionPrincipal = `Máximo ${MAX_DIRECCION} caracteres.`;
            }
        }

        if (rol === 'PROVEEDOR') {
            if (!telefono.trim()) errores.telefono = 'Ingresa tu teléfono.';
            else if (telefono.trim().length > MAX_TELEFONO) errores.telefono = `Máximo ${MAX_TELEFONO} caracteres.`;

            if (!zonaAtencion.trim()) errores.zonaAtencion = 'Ingresa tu zona de atención.';
            else if (zonaAtencion.trim().length > MAX_ZONA) errores.zonaAtencion = `Máximo ${MAX_ZONA} caracteres.`;

            if (descripcionPerfil.trim().length > MAX_DESCRIPCION) {
                errores.descripcionPerfil = `Máximo ${MAX_DESCRIPCION} caracteres.`;
            }
        }

        return Object.keys(errores).length === 0;
    }

    function limpiarFormulario() {
        correo = '';
        contrasena = '';
        nombre = '';
        apellido = '';
        direccionPrincipal = '';
        telefono = '';
        zonaAtencion = '';
        descripcionPerfil = '';
    }

    async function handleSubmit(event: SubmitEvent) {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;

        if (!validar()) return;

        const registro: RegistroRequest = {
            correo: correo.trim(),
            contrasena,
            rol,
            nombre: nombre.trim(),
            apellido: apellido.trim()
        };

        if (rol === 'CLIENTE') {
            registro.direccionPrincipal = direccionPrincipal.trim();
        } else {
            registro.telefono = telefono.trim();
            registro.zonaAtencion = zonaAtencion.trim();
            const descripcion = descripcionPerfil.trim();
            if (descripcion) registro.descripcionPerfil = descripcion;
        }

        cargando = true;
        try {
            const cuenta = await registrarUsuario(registro);
            mensajeExito = `La cuenta de ${cuenta.rol === 'CLIENTE' ? 'cliente' : 'proveedor'} quedó creada para ${cuenta.correo}.`;
            limpiarFormulario();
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
            <div class="mb-6 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-sm text-[#0B1528]" role="status">
                <strong class="font-bold block">Cuenta creada</strong>
                <span>{mensajeExito}</span>
            </div>
        {/if}

        {#if mensajeError}
            <div class="mb-6 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-sm text-[#0B1528]" role="alert">
                <strong class="font-bold block text-[#0B1528]">No se pudo completar el registro</strong>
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

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                    <label for="nombre" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Nombre <span class="text-[#B8785E]">*</span>
                    </label>
                    <input id="nombre" type="text" bind:value={nombre} maxlength={MAX_NOMBRE} autocomplete="given-name" required aria-invalid={!!errores.nombre} aria-describedby={errores.nombre ? 'error-nombre' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" />
                    {#if errores.nombre}<span id="error-nombre" class="text-xs text-[#B8785E] mt-1 block">{errores.nombre}</span>{/if}
                </div>
                <div>
                    <label for="apellido" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Apellido <span class="text-[#B8785E]">*</span>
                    </label>
                    <input id="apellido" type="text" bind:value={apellido} maxlength={MAX_NOMBRE} autocomplete="family-name" required aria-invalid={!!errores.apellido} aria-describedby={errores.apellido ? 'error-apellido' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" />
                    {#if errores.apellido}<span id="error-apellido" class="text-xs text-[#B8785E] mt-1 block">{errores.apellido}</span>{/if}
                </div>
            </div>

            <div>
                <label for="correo" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                    Correo electrónico <span class="text-[#B8785E]">*</span>
                </label>
                <input id="correo" type="email" bind:value={correo} maxlength={MAX_CORREO} autocomplete="email" required aria-invalid={!!errores.correo} aria-describedby={errores.correo ? 'error-correo' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" placeholder="nombre@correo.com" />
                {#if errores.correo}<span id="error-correo" class="text-xs text-[#B8785E] mt-1 block">{errores.correo}</span>{/if}
            </div>

            <div>
                <label for="contrasena" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                    Contraseña <span class="text-[#B8785E]">*</span>
                </label>
                <input id="contrasena" type="password" bind:value={contrasena} minlength="8" maxlength="72" autocomplete="new-password" required aria-invalid={!!errores.contrasena} aria-describedby={errores.contrasena ? 'error-contrasena' : 'ayuda-contrasena'} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" placeholder="Mínimo 8 caracteres" />
                <span id="ayuda-contrasena" class="text-[10px] text-[#657082] mt-1 block">Incluye al menos una letra y un número.</span>
                {#if errores.contrasena}<span id="error-contrasena" class="text-xs text-[#B8785E] mt-1 block">{errores.contrasena}</span>{/if}
            </div>

            {#if rol === 'CLIENTE'}
                <div>
                    <label for="direccionPrincipal" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Dirección principal <span class="text-[#B8785E]">*</span>
                    </label>
                    <input id="direccionPrincipal" type="text" bind:value={direccionPrincipal} maxlength={MAX_DIRECCION} autocomplete="street-address" required aria-invalid={!!errores.direccionPrincipal} aria-describedby={errores.direccionPrincipal ? 'error-direccion' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" placeholder="Calle, número y barrio" />
                    {#if errores.direccionPrincipal}<span id="error-direccion" class="text-xs text-[#B8785E] mt-1 block">{errores.direccionPrincipal}</span>{/if}
                </div>
            {:else}
                <div class="border-t border-[#E6DED8] pt-5 space-y-5">
                    <h2 class="font-editorial text-base font-bold text-[#0B1528]">Información profesional</h2>
                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                        <div>
                            <label for="telefono" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Teléfono <span class="text-[#B8785E]">*</span></label>
                            <input id="telefono" type="tel" bind:value={telefono} maxlength={MAX_TELEFONO} autocomplete="tel" required aria-invalid={!!errores.telefono} aria-describedby={errores.telefono ? 'error-telefono' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" />
                            {#if errores.telefono}<span id="error-telefono" class="text-xs text-[#B8785E] mt-1 block">{errores.telefono}</span>{/if}
                        </div>
                        <div>
                            <label for="zonaAtencion" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Zona de atención <span class="text-[#B8785E]">*</span></label>
                            <input id="zonaAtencion" type="text" bind:value={zonaAtencion} maxlength={MAX_ZONA} required aria-invalid={!!errores.zonaAtencion} aria-describedby={errores.zonaAtencion ? 'error-zona' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" placeholder="Ej. Sur de Cali" />
                            {#if errores.zonaAtencion}<span id="error-zona" class="text-xs text-[#B8785E] mt-1 block">{errores.zonaAtencion}</span>{/if}
                        </div>
                    </div>
                    <div>
                        <label for="descripcionPerfil" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Descripción del perfil</label>
                        <textarea id="descripcionPerfil" bind:value={descripcionPerfil} maxlength={MAX_DESCRIPCION} rows="3" aria-invalid={!!errores.descripcionPerfil} aria-describedby="ayuda-descripcion" class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] resize-none" placeholder="Cuéntales a tus clientes sobre tu experiencia."></textarea>
                        <span id="ayuda-descripcion" class="text-[10px] text-[#657082] mt-1 block">Opcional. Máximo {MAX_DESCRIPCION} caracteres.</span>
                        {#if errores.descripcionPerfil}<span class="text-xs text-[#B8785E] mt-1 block">{errores.descripcionPerfil}</span>{/if}
                    </div>
                </div>
            {/if}

            <button type="submit" disabled={cargando} class="w-full py-3.5 px-6 bg-[#0B1528] hover:bg-[#182A4A] active:bg-[#060D1A] text-[#FAF8F5] font-bold rounded-xl text-sm shadow-[0_4px_25px_-4px_rgba(11,21,40,0.18)] transition-all disabled:opacity-60 disabled:cursor-not-allowed">
                {cargando ? 'Creando cuenta…' : 'Crear cuenta'}
            </button>
        </form>
    </section>
</div>
