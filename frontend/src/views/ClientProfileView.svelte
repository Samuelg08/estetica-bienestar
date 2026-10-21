<script lang="ts">
    import { onMount } from 'svelte';
    import { actualizarPerfil, consultarPerfil } from '../services/client';
    import type { ClientProfileRequest, ClientProfileResponse } from '../types/client';

    let { accessToken } = $props<{ accessToken: string }>();

    let formData: ClientProfileRequest = $state({
        nombreCompleto: '',
        telefono: '',
        direccionAtencion: '',
        barrioComuna: ''
    });
    let correoCuenta = $state('');
    let cargando = $state(true);
    let guardando = $state(false);
    let mensajeExito = $state<string | null>(null);
    let mensajeError = $state<string | null>(null);

    onMount(() => {
        void cargarPerfil();
    });

    function aplicarPerfil(perfil: ClientProfileResponse) {
        correoCuenta = perfil.correo;
        formData = {
            nombreCompleto: perfil.nombreCompleto ?? '',
            telefono: perfil.telefono ?? '',
            direccionAtencion: perfil.direccionAtencion ?? '',
            barrioComuna: perfil.barrioComuna ?? ''
        };
    }

    async function cargarPerfil() {
        cargando = true;
        mensajeError = null;
        try {
            aplicarPerfil(await consultarPerfil(accessToken));
        } catch (err) {
            mensajeError = err instanceof Error ? err.message : 'No fue posible cargar tu perfil.';
        } finally {
            cargando = false;
        }
    }

    async function guardarPerfil(event: SubmitEvent) {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;

        if (!formData.nombreCompleto.trim() || !formData.telefono.trim()
            || !formData.direccionAtencion.trim() || !formData.barrioComuna.trim()) {
            mensajeError = 'Por favor completa todos los campos requeridos (*).';
            return;
        }

        guardando = true;
        try {
            aplicarPerfil(await actualizarPerfil(formData, accessToken));
            mensajeExito = 'Tu perfil se actualizó correctamente.';
        } catch (err) {
            mensajeError = err instanceof Error ? err.message : 'No fue posible guardar tu perfil.';
        } finally {
            guardando = false;
        }
    }
</script>

<div class="max-w-xl mx-auto w-full px-4">
    <div class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
        <header class="border-b border-[#E6DED8] pb-5 mb-6">
            <div class="flex items-center justify-between mb-2">
                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">
                    Mi perfil • HU-04
                </span>
                <span class="text-[11px] font-semibold text-[#657082]">Cali, Colombia</span>
            </div>
            <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight">
                Mi Perfil de Cliente
            </h1>
            <p class="text-[#657082] text-xs sm:text-sm mt-1.5 leading-relaxed">
                Mantén actualizados tus datos de contacto y la dirección donde recibirás los servicios en Cali.
            </p>
        </header>

        {#if cargando}
            <p class="text-sm text-[#657082]" role="status">Cargando tu perfil…</p>
        {:else}
            {#if mensajeExito}
                <div class="mb-6 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-[#0B1528]" role="status">
                    <strong class="font-bold block text-[#0B1528]">Perfil guardado</strong>
                    <p class="text-sm text-[#657082] mt-1">{mensajeExito}</p>
                </div>
            {/if}

            {#if mensajeError}
                <div class="mb-6 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl flex items-start gap-3 text-[#0B1528]" role="alert">
                    <div class="w-5 h-5 rounded-full bg-[#B8785E] text-white flex items-center justify-center text-xs font-bold mt-0.5 shrink-0">!</div>
                    <div class="text-xs sm:text-sm">
                        <strong class="font-bold block text-[#0B1528]">Revisa tu perfil</strong>
                        <span class="text-[#B8785E]">{mensajeError}</span>
                    </div>
                </div>
            {/if}

            <form onsubmit={guardarPerfil} class="space-y-5" novalidate>
                <div>
                    <span class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Correo de la cuenta
                    </span>
                    <p class="w-full px-4 py-2.5 bg-[#F3EFEB] border border-[#E6DED8] rounded-xl text-sm text-[#657082]">
                        {correoCuenta}
                    </p>
                </div>

                <div>
                    <label for="nombreCompleto" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Nombre completo <span class="text-[#B8785E]">*</span>
                    </label>
                    <input
                            id="nombreCompleto"
                            type="text"
                            bind:value={formData.nombreCompleto}
                            maxlength="100"
                            autocomplete="name"
                            required
                            class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] placeholder:text-[#657082]/60 focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all"
                    />
                </div>

                <div>
                    <label for="telefono" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Teléfono de contacto <span class="text-[#B8785E]">*</span>
                    </label>
                    <input
                            id="telefono"
                            type="tel"
                            bind:value={formData.telefono}
                            maxlength="20"
                            autocomplete="tel"
                            placeholder="Ej. 300 123 4567"
                            required
                            class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] placeholder:text-[#657082]/60 focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all"
                    />
                    <span class="text-[10px] text-[#657082] mt-1 block">
                        Entre 7 y 20 caracteres: números, +, espacios, paréntesis y guiones.
                    </span>
                </div>

                <div>
                    <label for="direccionAtencion" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Dirección de atención <span class="text-[#B8785E]">*</span>
                    </label>
                    <input
                            id="direccionAtencion"
                            type="text"
                            bind:value={formData.direccionAtencion}
                            maxlength="200"
                            autocomplete="street-address"
                            placeholder="Ej. Calle 5 # 38-20, Apto 301"
                            required
                            class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] placeholder:text-[#657082]/60 focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all"
                    />
                </div>

                <div>
                    <label for="barrioComuna" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Barrio o comuna <span class="text-[#B8785E]">*</span>
                    </label>
                    <input
                            id="barrioComuna"
                            type="text"
                            bind:value={formData.barrioComuna}
                            maxlength="60"
                            placeholder="Ej. Comuna 17 - Ciudad Jardín"
                            required
                            class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] placeholder:text-[#657082]/60 focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all"
                    />
                </div>

                <div class="pt-3">
                    <button
                            type="submit"
                            disabled={guardando}
                            class="w-full py-3.5 px-6 bg-[#0B1528] hover:bg-[#182A4A] active:bg-[#060D1A] text-[#FAF8F5] font-bold rounded-xl text-sm shadow-[0_4px_25px_-4px_rgba(11,21,40,0.18)] hover:shadow-lg transition-all disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer"
                    >
                        {guardando ? 'Guardando…' : 'Guardar perfil'}
                    </button>
                </div>
            </form>
        {/if}
    </div>
</div>
