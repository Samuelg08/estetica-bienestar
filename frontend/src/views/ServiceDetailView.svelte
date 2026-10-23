<script lang="ts">
    import { fade, fly } from 'svelte/transition';
    import { obtenerDetalleServicio } from '../services/catalog';
    import type { DetalleServicioPublico } from '../types/catalog';
    import { transicionPanelLateral, transicionSuave } from '../lib/motion';

    let { servicioId, accessToken, onVolver } = $props<{
        servicioId: string;
        accessToken: string;
        onVolver: () => void;
    }>();

    let detalle = $state<DetalleServicioPublico | null>(null);
    let cargando = $state(true);
    let error = $state<string | null>(null);

    const formatoPrecio = new Intl.NumberFormat('es-CO', {
        style: 'currency',
        currency: 'COP',
        maximumFractionDigits: 0
    });

    $effect(() => {
        if (servicioId && accessToken) {
            void cargarDetalle(servicioId, accessToken);
        }
    });

    async function cargarDetalle(id: string, token: string): Promise<void> {
        cargando = true;
        error = null;
        try {
            detalle = await obtenerDetalleServicio(id, token);
        } catch (e) {
            detalle = null;
            error = e instanceof Error ? e.message : 'Error al cargar.';
        } finally {
            cargando = false;
        }
    }

    function manejarTecla(event: KeyboardEvent): void {
        if (event.key === 'Escape') {
            onVolver();
        }
    }
</script>

<svelte:window onkeydown={manejarTecla} />

<div class="fixed inset-0 z-40 flex justify-end" role="dialog" aria-modal="true" aria-label="Detalle del servicio">
    <button
        type="button"
        aria-label="Cerrar detalle del servicio"
        onclick={onVolver}
        in:fade={transicionSuave(180)}
        out:fade={transicionSuave(150)}
        class="fixed inset-0 bg-[#101017]/70 backdrop-blur-xs cursor-default"
    ></button>

    <aside
        in:fly={transicionPanelLateral(false)}
        out:fly={transicionPanelLateral(true)}
        class="relative z-10 w-full max-w-xl h-full bg-[#1C1B26] border-l border-[#34313F] shadow-2xl flex flex-col justify-between overflow-y-auto"
    >
        <div class="p-6 lg:p-8 space-y-6">
            <div class="flex items-center justify-between gap-4 pb-4 border-b border-[#34313F]">
                <button
                    type="button"
                    onclick={onVolver}
                    class="motion-btn inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer group"
                >
                    <span class="motion-icon group-hover:-translate-x-0.5">←</span>
                    <span>Volver al catálogo</span>
                </button>

                <button
                    type="button"
                    onclick={onVolver}
                    aria-label="Cerrar panel"
                    class="motion-btn w-8 h-8 rounded-xl bg-[#20202B] border border-[#34313F] hover:border-[#8060FF] text-[#A5A1B3] hover:text-[#F7F5FC] flex items-center justify-center cursor-pointer"
                >
                    <svg class="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M6 18L18 6M6 6l12 12" />
                    </svg>
                </button>
            </div>

            {#if error}
                <div class="p-6 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl text-sm text-[#F7F5FC] space-y-3" role="alert" in:fade={transicionSuave()}>
                    <div class="flex items-center gap-2.5 text-[#FF5597] font-bold">
                        <span>!</span>
                        <span>No se pudo cargar el servicio</span>
                    </div>
                    <p class="text-[#A5A1B3]">{error}</p>
                </div>
            {:else if cargando}
                <div class="space-y-6 py-4" role="status" aria-live="polite" aria-busy="true">
                    <p class="text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">Cargando información…</p>
                    <div class="p-6 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-4">
                        <div class="h-4 w-32 rounded motion-skeleton"></div>
                        <div class="h-7 w-3/4 rounded motion-skeleton"></div>
                        <div class="h-8 w-28 rounded-xl motion-skeleton"></div>
                    </div>
                    <div class="p-6 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-3">
                        <div class="h-3 w-40 rounded motion-skeleton"></div>
                        <div class="h-3 w-full rounded motion-skeleton"></div>
                        <div class="h-3 w-5/6 rounded motion-skeleton"></div>
                        <div class="h-8 w-36 rounded-xl motion-skeleton mt-2"></div>
                    </div>
                    <div class="p-6 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-3">
                        <div class="h-3 w-36 rounded motion-skeleton"></div>
                        <div class="h-5 w-1/2 rounded motion-skeleton"></div>
                        <div class="h-3 w-2/3 rounded motion-skeleton"></div>
                    </div>
                </div>
            {:else if detalle}
                <article class="space-y-6" in:fade={transicionSuave(170)}>
                    <header class="p-6 rounded-2xl bg-gradient-to-br from-[#8060FF]/20 via-[#20202B] to-[#1C1B26] border border-[#34313F] space-y-4">
                        <div class="flex flex-wrap items-center justify-between gap-2">
                            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#101017]/70 border border-[#8060FF]/50 text-[10px] font-extrabold uppercase tracking-widest text-[#8060FF]">
                                {detalle.categoria} • HU-10
                            </span>
                            <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#101017]/70 border border-[#34313F] text-xs font-semibold text-[#35D6D0]">
                                ⏱ Duración: {detalle.duracionMinutos} mins
                            </span>
                        </div>

                        <div class="flex flex-wrap justify-between items-end gap-4">
                            <h1 class="text-2xl font-extrabold text-[#F7F5FC] tracking-tight leading-snug">
                                {detalle.nombre}
                            </h1>
                            <div class="text-right">
                                <span class="text-[10px] uppercase tracking-wider text-[#A5A1B3] block font-bold">Precio</span>
                                <span class="text-2xl font-extrabold text-[#35D6D0]">{formatoPrecio.format(detalle.precio)}</span>
                            </div>
                        </div>
                    </header>

                    <section class="p-5 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-2.5">
                        <h2 class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">Descripción del Servicio</h2>
                        <p class="text-sm text-[#F7F5FC] leading-relaxed">
                            {detalle.descripcion || 'No hay descripción.'}
                        </p>
                    </section>

                    <section class="p-5 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-4">
                        <div class="flex items-center justify-between">
                            <span class="text-[10px] font-bold uppercase tracking-wider text-[#FF5597]">Especialista a cargo</span>
                            <span class="px-2.5 py-0.5 rounded-full bg-[#1C1B26] border border-[#34313F] text-[11px] font-semibold text-[#A5A1B3]">
                                {detalle.aniosExperiencia} años exp.
                            </span>
                        </div>

                        <div>
                            <h3 class="text-lg font-bold text-[#F7F5FC]">{detalle.proveedorNombre}</h3>
                            <p class="text-xs text-[#A5A1B3] font-medium mt-0.5">{detalle.proveedorTitulo}</p>
                        </div>

                        {#if detalle.descripcionProfesional}
                            <p class="text-xs text-[#A5A1B3] italic border-t border-[#34313F] pt-3 leading-relaxed">
                                "{detalle.descripcionProfesional}"
                            </p>
                        {/if}

                        {#if detalle.especialidades}
                            <div class="pt-2 border-t border-[#34313F]">
                                <span class="text-[10px] font-bold uppercase tracking-wider text-[#A5A1B3] block mb-1">Especialidades</span>
                                <p class="text-xs text-[#F7F5FC]">{detalle.especialidades}</p>
                            </div>
                        {/if}

                        <div class="pt-3 border-t border-[#34313F] flex items-center justify-between">
                            <span class="text-[10px] font-bold uppercase tracking-wider text-[#A5A1B3]">Contacto directo</span>
                            <span class="text-xs font-bold text-[#35D6D0]">📞 {detalle.telefono}</span>
                        </div>
                    </section>

                    <section class="p-5 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-3">
                        <h2 class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">Zonas de Cobertura en Cali</h2>
                        {#if detalle.zonasCobertura.length === 0}
                            <p class="text-xs text-[#A5A1B3]">Sin zonas registradas.</p>
                        {:else}
                            <div class="flex flex-wrap gap-2">
                                {#each detalle.zonasCobertura as zona}
                                    <span class="px-3 py-1 bg-[#1C1B26] border border-[#34313F] rounded-full text-xs font-medium text-[#F7F5FC]">
                                        📍 {zona}
                                    </span>
                                {/each}
                            </div>
                        {/if}
                    </section>
                </article>
            {/if}
        </div>

        <footer class="p-5 border-t border-[#34313F] bg-[#1C1B26]/95 backdrop-blur-md flex items-center justify-end gap-3 sticky bottom-0">
            <button
                type="button"
                onclick={onVolver}
                class="motion-btn px-5 py-2.5 rounded-xl bg-[#20202B] hover:bg-[#282838] border border-[#34313F] hover:border-[#8060FF] text-xs font-bold text-[#F7F5FC] cursor-pointer"
            >
                Cerrar ficha
            </button>
        </footer>
    </aside>
</div>
