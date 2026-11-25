<script lang="ts">
    import { fade } from 'svelte/transition';
    import InputContrasena from './InputContrasena.svelte';
    import { cambiarContrasena } from '../services/auth';
    import { MENSAJE_CONTRASENA, esContrasenaValida } from '../lib/validacion';
    import { notificarTokenActualizado } from '../lib/http';
    import { transicionSuave } from '../lib/motion';

    let { accessToken } = $props<{ accessToken: string }>();

    const CLASE_INPUT = 'w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors';

    let contrasenaActual = $state('');
    let nuevaContrasena = $state('');
    let confirmarContrasena = $state('');
    let errores = $state<Record<string, string>>({});
    let guardando = $state(false);
    let mensajeExito = $state<string | null>(null);
    let mensajeError = $state<string | null>(null);

    function validar(): boolean {
        const nuevos: Record<string, string> = {};
        if (!contrasenaActual.trim()) nuevos.contrasenaActual = 'Ingresa tu contraseña actual.';
        if (!esContrasenaValida(nuevaContrasena)) nuevos.nuevaContrasena = MENSAJE_CONTRASENA;
        else if (nuevaContrasena === contrasenaActual) nuevos.nuevaContrasena = 'La nueva contraseña debe ser diferente a la actual.';
        if (confirmarContrasena !== nuevaContrasena) nuevos.confirmarContrasena = 'Las contraseñas no coinciden.';
        errores = nuevos;
        return Object.keys(nuevos).length === 0;
    }

    async function guardar(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;
        if (!validar()) return;

        guardando = true;
        try {
            const auth = await cambiarContrasena(accessToken, contrasenaActual, nuevaContrasena);
            notificarTokenActualizado(auth);
            contrasenaActual = '';
            nuevaContrasena = '';
            confirmarContrasena = '';
            mensajeExito = 'Tu contraseña se actualizó. Las demás sesiones abiertas se cerraron.';
        } catch (error) {
            mensajeError = error instanceof Error ? error.message : 'No se pudo conectar con el servidor.';
        } finally {
            guardando = false;
        }
    }
</script>

<section class="mt-8 pt-6 border-t border-[#34313F]" aria-labelledby="titulo-cambiar-contrasena">
    <h2 id="titulo-cambiar-contrasena" class="text-base font-bold text-[#F7F5FC]">Cambiar contraseña</h2>
    <p class="text-xs text-[#A5A1B3] mt-1 mb-5">Por seguridad, al cambiarla se cerrarán tus sesiones en otros dispositivos.</p>

    <form onsubmit={guardar} class="space-y-4" novalidate>
        <div>
            <label for="contrasenaActual" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Contraseña actual</label>
            <InputContrasena id="contrasenaActual" bind:value={contrasenaActual} autocomplete="current-password" invalido={!!errores.contrasenaActual} describedby={errores.contrasenaActual ? 'error-contrasenaActual' : undefined} clase={CLASE_INPUT} />
            {#if errores.contrasenaActual}<span id="error-contrasenaActual" class="text-xs text-[#FF5597] mt-1 block">{errores.contrasenaActual}</span>{/if}
        </div>
        <div class="grid sm:grid-cols-2 gap-4">
            <div>
                <label for="nuevaContrasena" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Nueva contraseña</label>
                <InputContrasena id="nuevaContrasena" bind:value={nuevaContrasena} autocomplete="new-password" placeholder="Mínimo 8 caracteres" invalido={!!errores.nuevaContrasena} describedby={errores.nuevaContrasena ? 'error-nuevaContrasena' : undefined} clase={CLASE_INPUT} />
                {#if errores.nuevaContrasena}<span id="error-nuevaContrasena" class="text-xs text-[#FF5597] mt-1 block">{errores.nuevaContrasena}</span>{/if}
            </div>
            <div>
                <label for="confirmarContrasena" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Confirmar nueva contraseña</label>
                <InputContrasena id="confirmarContrasena" bind:value={confirmarContrasena} autocomplete="new-password" invalido={!!errores.confirmarContrasena} describedby={errores.confirmarContrasena ? 'error-confirmarContrasena' : undefined} clase={CLASE_INPUT} />
                {#if errores.confirmarContrasena}<span id="error-confirmarContrasena" class="text-xs text-[#FF5597] mt-1 block">{errores.confirmarContrasena}</span>{/if}
            </div>
        </div>

        {#if mensajeExito}
            <p role="status" class="p-4 rounded-xl border border-[#35D6D0]/60 bg-[#20202B] text-[#35D6D0] text-sm" in:fade={transicionSuave()}>{mensajeExito}</p>
        {/if}
        {#if mensajeError}
            <p role="alert" class="p-4 rounded-xl border border-[#FF5597]/60 bg-[#20202B] text-[#FF5597] text-sm whitespace-pre-line" in:fade={transicionSuave()}>{mensajeError}</p>
        {/if}

        <button type="submit" disabled={guardando} class="motion-btn w-full py-3 px-6 bg-[#20202B] border border-[#8060FF]/60 hover:border-[#8060FF] text-[#F7F5FC] font-bold rounded-xl text-sm disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer">
            {guardando ? 'Actualizando…' : 'Actualizar contraseña'}
        </button>
    </form>
</section>

<style>
    :global(#contrasenaActual[aria-invalid='true']),
    :global(#nuevaContrasena[aria-invalid='true']),
    :global(#confirmarContrasena[aria-invalid='true']) {
        border-color: #ff5597;
    }
</style>
