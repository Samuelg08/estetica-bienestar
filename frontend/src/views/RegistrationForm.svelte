<script lang="ts">
    import { fade, fly } from 'svelte/transition';
    import type { RegistroRequest, RolUsuario } from '../types/auth';
    import { registrarUsuario } from '../services/auth';
    import { transicionEntradaVista, transicionSuave } from '../lib/motion';

    const MAX_CORREO = 50;
    const MAX_NOMBRE = 30;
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

    function limpiarFormulario(): void {
        correo = '';
        contrasena = '';
        nombre = '';
        apellido = '';
        direccionPrincipal = '';
        telefono = '';
        zonaAtencion = '';
        descripcionPerfil = '';
    }

    async function handleSubmit(event: SubmitEvent): Promise<void> {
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

<div class="max-w-xl mx-auto w-full px-4 motion-screen-enter" in:fly={transicionEntradaVista()}>
    <section class="bg-[#1C1B26] border border-[#34313F] rounded-2xl shadow-xl p-7 sm:p-9">
        <header class="border-b border-[#34313F] pb-5 mb-6">
            <div class="flex items-center justify-between mb-2">
                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#35D6D0]">Acceso y gestión de cuenta • HU-01</span>
                <span class="text-[11px] font-semibold text-[#A5A1B3]">Cali, Colombia</span>
            </div>
            <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight">Crea tu cuenta AURA</h1>
            <p class="text-[#A5A1B3] text-xs sm:text-sm mt-1.5 leading-relaxed">
                Regístrate como cliente o proveedor para comenzar a usar la plataforma.
            </p>
        </header>

        {#if mensajeExito}
            <div class="mb-6 p-4 bg-[#20202B] border border-[#35D6D0]/60 rounded-2xl text-sm text-[#F7F5FC]" role="status" in:fade={transicionSuave()}>
                <strong class="font-bold block text-[#35D6D0]">Cuenta creada</strong>
                <span class="text-[#A5A1B3]">{mensajeExito}</span>
            </div>
        {/if}

        {#if mensajeError}
            <div class="mb-6 p-4 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl text-sm text-[#F7F5FC]" role="alert" in:fade={transicionSuave()}>
                <strong class="font-bold block text-[#FF5597]">No se pudo completar el registro</strong>
                <span class="text-[#A5A1B3]">{mensajeError}</span>
            </div>
        {/if}

        <form onsubmit={handleSubmit} class="space-y-5" novalidate>
            <div>
                <label for="rol" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Quiero registrarme como <span class="text-[#FF5597]">*</span>
                </label>
                <select id="rol" bind:value={rol} required class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors cursor-pointer">
                    <option value="CLIENTE">Cliente</option>
                    <option value="PROVEEDOR">Proveedor</option>
                </select>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                    <label for="nombre" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Nombre <span class="text-[#FF5597]">*</span>
                    </label>
                    <input id="nombre" type="text" bind:value={nombre} maxlength={MAX_NOMBRE} autocomplete="given-name" required aria-invalid={!!errores.nombre} aria-describedby={errores.nombre ? 'error-nombre' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
                    {#if errores.nombre}<span id="error-nombre" class="text-xs text-[#FF5597] mt-1 block">{errores.nombre}</span>{/if}
                </div>
                <div>
                    <label for="apellido" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Apellido <span class="text-[#FF5597]">*</span>
                    </label>
                    <input id="apellido" type="text" bind:value={apellido} maxlength={MAX_NOMBRE} autocomplete="family-name" required aria-invalid={!!errores.apellido} aria-describedby={errores.apellido ? 'error-apellido' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
                    {#if errores.apellido}<span id="error-apellido" class="text-xs text-[#FF5597] mt-1 block">{errores.apellido}</span>{/if}
                </div>
            </div>

            <div>
                <label for="correo" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Correo electrónico <span class="text-[#FF5597]">*</span>
                </label>
                <input id="correo" type="email" bind:value={correo} maxlength={MAX_CORREO} autocomplete="email" required aria-invalid={!!errores.correo} aria-describedby={errores.correo ? 'error-correo' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="nombre@correo.com" />
                {#if errores.correo}<span id="error-correo" class="text-xs text-[#FF5597] mt-1 block">{errores.correo}</span>{/if}
            </div>

            <div>
                <label for="contrasena" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Contraseña <span class="text-[#FF5597]">*</span>
                </label>
                <input id="contrasena" type="password" bind:value={contrasena} minlength="8" maxlength="72" autocomplete="new-password" required aria-invalid={!!errores.contrasena} aria-describedby={errores.contrasena ? 'error-contrasena' : 'ayuda-contrasena'} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="Mínimo 8 caracteres" />
                <span id="ayuda-contrasena" class="text-[10px] text-[#A5A1B3] mt-1 block">Incluye al menos una letra y un número.</span>
                {#if errores.contrasena}<span id="error-contrasena" class="text-xs text-[#FF5597] mt-1 block">{errores.contrasena}</span>{/if}
            </div>

            {#if rol === 'CLIENTE'}
                <div in:fade={transicionSuave(140)}>
                    <label for="direccionPrincipal" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Dirección principal <span class="text-[#FF5597]">*</span>
                    </label>
                    <input id="direccionPrincipal" type="text" bind:value={direccionPrincipal} maxlength={MAX_DIRECCION} autocomplete="street-address" required aria-invalid={!!errores.direccionPrincipal} aria-describedby={errores.direccionPrincipal ? 'error-direccion' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="Calle, número y barrio" />
                    {#if errores.direccionPrincipal}<span id="error-direccion" class="text-xs text-[#FF5597] mt-1 block">{errores.direccionPrincipal}</span>{/if}
                </div>
            {:else}
                <div class="border-t border-[#34313F] pt-5 space-y-5" in:fade={transicionSuave(140)}>
                    <h2 class="text-base font-bold text-[#F7F5FC]">Información profesional</h2>
                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                        <div>
                            <label for="telefono" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Teléfono <span class="text-[#FF5597]">*</span></label>
                            <input id="telefono" type="tel" bind:value={telefono} maxlength={MAX_TELEFONO} autocomplete="tel" required aria-invalid={!!errores.telefono} aria-describedby={errores.telefono ? 'error-telefono' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
                            {#if errores.telefono}<span id="error-telefono" class="text-xs text-[#FF5597] mt-1 block">{errores.telefono}</span>{/if}
                        </div>
                        <div>
                            <label for="zonaAtencion" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Zona de atención <span class="text-[#FF5597]">*</span></label>
                            <input id="zonaAtencion" type="text" bind:value={zonaAtencion} maxlength={MAX_ZONA} required aria-invalid={!!errores.zonaAtencion} aria-describedby={errores.zonaAtencion ? 'error-zona' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="Ej. Sur de Cali" />
                            {#if errores.zonaAtencion}<span id="error-zona" class="text-xs text-[#FF5597] mt-1 block">{errores.zonaAtencion}</span>{/if}
                        </div>
                    </div>
                    <div>
                        <label for="descripcionPerfil" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Descripción del perfil</label>
                        <textarea id="descripcionPerfil" bind:value={descripcionPerfil} maxlength={MAX_DESCRIPCION} rows="3" aria-invalid={!!errores.descripcionPerfil} aria-describedby="ayuda-descripcion" class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors resize-none" placeholder="Cuéntales a tus clientes sobre tu experiencia."></textarea>
                        <span id="ayuda-descripcion" class="text-[10px] text-[#A5A1B3] mt-1 block">Opcional. Máximo {MAX_DESCRIPCION} caracteres.</span>
                        {#if errores.descripcionPerfil}<span class="text-xs text-[#FF5597] mt-1 block">{errores.descripcionPerfil}</span>{/if}
                    </div>
                </div>
            {/if}

            <button type="submit" disabled={cargando} class="motion-btn w-full py-3.5 px-6 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-sm disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer">
                {cargando ? 'Creando cuenta…' : 'Crear cuenta'}
            </button>
        </form>
    </section>
</div>
