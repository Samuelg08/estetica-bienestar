<script lang="ts">
    import { fade, fly } from 'svelte/transition';
    import { iniciarSesion } from '../services/auth';
    import type { AuthResponse } from '../types/auth';
    import { transicionEntradaVista, transicionSuave } from '../lib/motion';
    import InputContrasena from '../components/InputContrasena.svelte';
    import { MENSAJE_CORREO, PATRON_CORREO } from '../lib/validacion';

    let { onSuccess } = $props<{ onSuccess: (session: AuthResponse) => void }>();

    let correo = $state('');
    let contrasena = $state('');
    let cargando = $state(false);
    let mensajeError = $state<string | null>(null);
    let errores = $state<Record<string, string>>({});

    async function handleSubmit(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        mensajeError = null;
        errores = {};

        const correoLimpio = correo.trim();
        if (!correoLimpio) errores.correo = 'Ingresa tu correo electrónico.';
        else if (!PATRON_CORREO.test(correoLimpio)) errores.correo = MENSAJE_CORREO;
        if (!contrasena.trim()) errores.contrasena = 'Ingresa tu contraseña.';
        if (Object.keys(errores).length > 0) return;

        cargando = true;
        try {
            const session = await iniciarSesion(correoLimpio, contrasena);
            onSuccess(session);
            correo = '';
            contrasena = '';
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
                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#8060FF]">Acceso seguro</span>
                <span class="text-[11px] font-semibold text-[#A5A1B3]">Cali, Colombia</span>
            </div>
            <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight">Bienvenido de nuevo</h1>
            <p class="text-[#A5A1B3] text-xs sm:text-sm mt-1.5 leading-relaxed">
                Inicia sesión para acceder a las funciones de tu cuenta.
            </p>
        </header>

        {#if mensajeError}
            <div class="mb-6 p-4 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl text-sm text-[#F7F5FC]" role="alert" in:fade={transicionSuave()}>
                <strong class="font-bold block text-[#FF5597]">No se pudo iniciar sesión</strong>
                <span class="text-[#A5A1B3]">{mensajeError}</span>
            </div>
        {/if}

        <form onsubmit={handleSubmit} class="space-y-5" novalidate>
            <div>
                <label for="login-correo" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Correo electrónico <span class="text-[#FF5597]">*</span>
                </label>
                <input id="login-correo" type="email" bind:value={correo} maxlength="50" autocomplete="username" required aria-invalid={!!errores.correo} aria-describedby={errores.correo ? 'login-error-correo' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="nombre@correo.com" />
                {#if errores.correo}<span id="login-error-correo" class="text-xs text-[#FF5597] mt-1 block">{errores.correo}</span>{/if}
            </div>

            <div>
                <label for="login-contrasena" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Contraseña <span class="text-[#FF5597]">*</span>
                </label>
                <InputContrasena id="login-contrasena" bind:value={contrasena} autocomplete="current-password" invalido={!!errores.contrasena} describedby={errores.contrasena ? 'login-error-contrasena' : undefined} clase="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
                {#if errores.contrasena}<span id="login-error-contrasena" class="text-xs text-[#FF5597] mt-1 block">{errores.contrasena}</span>{/if}
            </div>

            <button type="submit" disabled={cargando} class="motion-btn w-full py-3.5 px-6 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-sm disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer">
                {cargando ? 'Verificando…' : 'Iniciar sesión'}
            </button>
        </form>
    </section>
</div>
