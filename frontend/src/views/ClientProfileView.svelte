<script lang="ts">
    import { onMount } from 'svelte';
    import { fade, fly } from 'svelte/transition';
    import { actualizarPerfil, consultarPerfil } from '../services/client';
    import type { ClientProfileRequest, ClientProfileResponse } from '../types/client';
    import { transicionEntradaVista, transicionSuave } from '../lib/motion';

    let { accessToken } = $props<{ accessToken: string }>();

    let formData: ClientProfileRequest = $state({
        nombres: '',
        apellidos: '',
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

    function aplicarPerfil(perfil: ClientProfileResponse): void {
        correoCuenta = perfil.correo;
        formData = {
            nombres: perfil.nombres ?? '',
            apellidos: perfil.apellidos ?? '',
            telefono: perfil.telefono ?? '',
            direccionAtencion: perfil.direccionAtencion ?? '',
            barrioComuna: perfil.barrioComuna ?? ''
        };
    }

    async function cargarPerfil(): Promise<void> {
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

    async function guardarPerfil(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;

        if (!formData.nombres.trim() || !formData.apellidos.trim() || !formData.telefono.trim()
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

<div class="max-w-2xl mx-auto w-full px-6 motion-screen-enter" in:fly={transicionEntradaVista()}>
    <div class="bg-[#1C1B26] border border-[#34313F] rounded-2xl p-6 lg:p-8 shadow-xl">
        <header class="border-b border-[#34313F] pb-5 mb-6">
            <div class="flex items-center justify-between mb-2">
                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#35D6D0]">
                    Mi perfil • HU-04
                </span>
                <span class="text-[11px] font-semibold text-[#A5A1B3]">Cali, Colombia</span>
            </div>
            <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight">
                Mi Perfil de Cliente
            </h1>
            <p class="text-[#A5A1B3] text-xs sm:text-sm mt-1.5 leading-relaxed">
                Mantén actualizados tus datos de contacto y la dirección donde recibirás los servicios en Cali.
            </p>
        </header>

        {#if cargando}
            <div class="space-y-4 py-2" role="status" aria-live="polite" aria-busy="true">
                <p class="text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">Cargando tu perfil…</p>
                <div class="h-11 w-full rounded-xl motion-skeleton"></div>
                <div class="h-11 w-full rounded-xl motion-skeleton"></div>
                <div class="h-11 w-full rounded-xl motion-skeleton"></div>
                <div class="h-11 w-full rounded-xl motion-skeleton"></div>
            </div>
        {:else}
            <form onsubmit={guardarPerfil} class="space-y-5" novalidate>
                <div>
                    <span class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Correo de la cuenta
                    </span>
                    <p class="w-full px-4 py-2.5 bg-[#20202B]/60 border border-[#34313F] rounded-xl text-sm text-[#A5A1B3]">
                        {correoCuenta}
                    </p>
                </div>

                <div class="grid grid-cols-2 gap-4">
                    <div>
                        <label for="nombres" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                            Nombres <span class="text-[#FF5597]">*</span>
                        </label>
                        <input
                            id="nombres"
                            type="text"
                            bind:value={formData.nombres}
                            maxlength="50"
                            autocomplete="given-name"
                            required
                            class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors"
                        />
                    </div>
                    <div>
                        <label for="apellidos" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                            Apellidos <span class="text-[#FF5597]">*</span>
                        </label>
                        <input
                            id="apellidos"
                            type="text"
                            bind:value={formData.apellidos}
                            maxlength="50"
                            autocomplete="family-name"
                            required
                            class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors"
                        />
                    </div>
                </div>

                <div>
                    <label for="telefono" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Teléfono de contacto <span class="text-[#FF5597]">*</span>
                    </label>
                    <input
                        id="telefono"
                        type="tel"
                        bind:value={formData.telefono}
                        maxlength="20"
                        autocomplete="tel"
                        placeholder="Ej. 300 123 4567"
                        required
                        class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors"
                    />
                    <span class="text-[10px] text-[#A5A1B3] mt-1 block">
                        Entre 7 y 20 caracteres: números, +, espacios, paréntesis y guiones.
                    </span>
                </div>

                <div>
                    <label for="direccionAtencion" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Dirección de atención <span class="text-[#FF5597]">*</span>
                    </label>
                    <input
                        id="direccionAtencion"
                        type="text"
                        bind:value={formData.direccionAtencion}
                        maxlength="100"
                        autocomplete="street-address"
                        placeholder="Ej. Calle 5 # 38-20, Apto 301"
                        required
                        class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors"
                    />
                </div>

                <div>
                    <label for="barrioComuna" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Barrio o comuna <span class="text-[#FF5597]">*</span>
                    </label>
                    <input
                        id="barrioComuna"
                        type="text"
                        bind:value={formData.barrioComuna}
                        maxlength="50"
                        placeholder="Ej. Comuna 17 - Ciudad Jardín"
                        required
                        class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors"
                    />
                </div>

                {#if mensajeExito}
                    <div class="p-4 bg-[#20202B] border border-[#35D6D0]/60 rounded-2xl text-[#F7F5FC]" role="status" in:fade={transicionSuave()}>
                        <strong class="font-bold block text-[#35D6D0]">Perfil guardado</strong>
                        <p class="text-sm text-[#A5A1B3] mt-1">{mensajeExito}</p>
                    </div>
                {/if}

                {#if mensajeError}
                    <div class="p-4 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl flex items-start gap-3 text-[#F7F5FC]" role="alert" in:fade={transicionSuave()}>
                        <div class="w-5 h-5 rounded-full bg-[#FF5597]/20 text-[#FF5597] flex items-center justify-center text-xs font-bold mt-0.5 shrink-0">!</div>
                        <div class="text-xs sm:text-sm">
                            <strong class="font-bold block text-[#F7F5FC]">Revisa tu perfil</strong>
                            <span class="text-[#FF5597]">{mensajeError}</span>
                        </div>
                    </div>
                {/if}

                <div class="pt-3">
                    <button
                        type="submit"
                        disabled={guardando}
                        class="motion-btn w-full py-3.5 px-6 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-sm disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer"
                    >
                        {guardando ? 'Guardando…' : 'Guardar perfil'}
                    </button>
                </div>
            </form>
        {/if}
    </div>
</div>
