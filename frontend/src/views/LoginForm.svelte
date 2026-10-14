<script lang="ts">
    import { iniciarSesion } from '../services/auth';
    import type { AuthResponse } from '../types/auth';

    let { onSuccess } = $props<{ onSuccess: (session: AuthResponse) => void }>();

    let correo = $state('');
    let contrasena = $state('');
    let cargando = $state(false);
    let mensajeError = $state<string | null>(null);
    let errores = $state<Record<string, string>>({});

    async function handleSubmit(event: SubmitEvent) {
        event.preventDefault();
        mensajeError = null;
        errores = {};

        const correoLimpio = correo.trim();
        if (!correoLimpio) errores.correo = 'Ingresa tu correo electrónico.';
        else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correoLimpio)) {
            errores.correo = 'Ingresa un correo electrónico válido.';
        }
        if (!contrasena) errores.contrasena = 'Ingresa tu contraseña.';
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

<div class="max-w-xl mx-auto w-full px-4">
    <section class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
        <header class="border-b border-[#E6DED8] pb-5 mb-6">
            <div class="flex items-center justify-between mb-2">
                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">Acceso seguro • HU-02</span>
                <span class="text-[11px] font-semibold text-[#657082]">Cali, Colombia</span>
            </div>
            <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight">Bienvenido de nuevo</h1>
            <p class="text-[#657082] text-xs sm:text-sm mt-1.5 leading-relaxed">
                Inicia sesión para acceder a las funciones de tu cuenta.
            </p>
        </header>

        {#if mensajeError}
            <div class="mb-6 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-sm text-[#0B1528]" role="alert">
                <strong class="font-bold block text-[#0B1528]">No se pudo iniciar sesión</strong>
                <span>{mensajeError}</span>
            </div>
        {/if}

        <form onsubmit={handleSubmit} class="space-y-5" novalidate>
            <div>
                <label for="login-correo" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                    Correo electrónico <span class="text-[#B8785E]">*</span>
                </label>
                <input id="login-correo" type="email" bind:value={correo} maxlength="100" autocomplete="username" required aria-invalid={!!errores.correo} aria-describedby={errores.correo ? 'login-error-correo' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" placeholder="nombre@correo.com" />
                {#if errores.correo}<span id="login-error-correo" class="text-xs text-[#B8785E] mt-1 block">{errores.correo}</span>{/if}
            </div>

            <div>
                <label for="login-contrasena" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                    Contraseña <span class="text-[#B8785E]">*</span>
                </label>
                <input id="login-contrasena" type="password" bind:value={contrasena} autocomplete="current-password" required aria-invalid={!!errores.contrasena} aria-describedby={errores.contrasena ? 'login-error-contrasena' : undefined} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E]" />
                {#if errores.contrasena}<span id="login-error-contrasena" class="text-xs text-[#B8785E] mt-1 block">{errores.contrasena}</span>{/if}
            </div>

            <button type="submit" disabled={cargando} class="w-full py-3.5 px-6 bg-[#0B1528] hover:bg-[#182A4A] active:bg-[#060D1A] text-[#FAF8F5] font-bold rounded-xl text-sm shadow-[0_4px_25px_-4px_rgba(11,21,40,0.18)] transition-all disabled:opacity-60 disabled:cursor-not-allowed">
                {cargando ? 'Verificando…' : 'Iniciar sesión'}
            </button>
        </form>
    </section>
</div>
