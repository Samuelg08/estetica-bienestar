<script lang="ts">
    import { fade, fly } from 'svelte/transition';
    import {
        obtenerDetalleServicio,
        RecursoNoEncontradoError,
        SesionNoAutenticadaError
    } from '../services/catalog';
    import type { DetalleServicioPublico } from '../types/catalog';
    import { esArchivoVideoDirecto, esUrlHttpSegura } from '../lib/multimedia';
    import { transicionEntradaVista, transicionPanelLateral, transicionSuave } from '../lib/motion';

    let {
        servicioId,
        accessToken,
        modo = 'panel',
        onVolver,
        onVerPerfilProveedor,
        onSesionExpirada,
        onSolicitar
    } = $props<{
        servicioId: string;
        accessToken: string;
        modo?: 'panel' | 'pagina';
        onVolver: () => void;
        onVerPerfilProveedor?: (proveedorId: string) => void;
        onSesionExpirada?: (mensaje: string) => void;
        onSolicitar?: (proveedorId: string, servicioId: string) => void;
    }>();

    let detalle = $state<DetalleServicioPublico | null>(null);
    let cargando = $state(true);
    let error = $state<string | null>(null);
    let noEncontrado = $state(false);
    let imagenesConError = $state<Record<string, boolean>>({});
    let videosConError = $state<Record<string, boolean>>({});

    const formatoPrecio = new Intl.NumberFormat('es-CO', {
        style: 'currency',
        currency: 'COP',
        minimumFractionDigits: 0,
        maximumFractionDigits: 2
    });

    $effect(() => {
        if (!servicioId || !accessToken) return;
        const controller = new AbortController();
        void cargarDetalle(servicioId, accessToken, controller.signal);
        return () => controller.abort();
    });

    async function cargarDetalle(id: string, token: string, signal: AbortSignal): Promise<void> {
        cargando = true;
        detalle = null;
        error = null;
        noEncontrado = false;
        imagenesConError = {};
        videosConError = {};
        try {
            const respuesta = await obtenerDetalleServicio(id, token, signal);
            if (signal.aborted) return;
            detalle = respuesta;
        } catch (e) {
            if (signal.aborted || (e instanceof DOMException && e.name === 'AbortError')) {
                return;
            }
            if (e instanceof SesionNoAutenticadaError && onSesionExpirada) {
                onSesionExpirada(e.message);
                return;
            }
            detalle = null;
            noEncontrado = e instanceof RecursoNoEncontradoError;
            error = e instanceof Error ? e.message : 'No fue posible cargar el detalle del servicio.';
        } finally {
            if (!signal.aborted) {
                cargando = false;
            }
        }
    }

    function marcarErrorImagen(id: string): void {
        imagenesConError = { ...imagenesConError, [id]: true };
    }

    function marcarErrorVideo(id: string): void {
        videosConError = { ...videosConError, [id]: true };
    }


    function manejarTecla(event: KeyboardEvent): void {
        if (modo === 'panel' && event.key === 'Escape') {
            onVolver();
        }
    }
</script>

<svelte:window onkeydown={manejarTecla} />

{#snippet contenidoDetalle()}
    {#if error}
        <div class="p-6 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl text-sm text-[#F7F5FC] space-y-4" role="alert" in:fade={transicionSuave()}>
            <div class="flex items-center gap-3">
                <span class="w-9 h-9 rounded-xl bg-[#FF5597]/15 border border-[#FF5597]/40 text-[#FF5597] flex items-center justify-center font-extrabold text-sm shrink-0">
                    !
                </span>
                <div>
                    <h1 class="text-lg font-extrabold text-[#F7F5FC]">
                        {noEncontrado ? 'Servicio no encontrado' : 'No se pudo cargar el servicio'}
                    </h1>
                    <p class="text-sm text-[#A5A1B3] mt-0.5">{error}</p>
                </div>
            </div>
            <div>
                <button
                    type="button"
                    onclick={onVolver}
                    class="motion-btn px-4 py-2 rounded-xl bg-[#8060FF] hover:bg-[#6f4ef2] text-xs font-bold text-[#F7F5FC] cursor-pointer"
                >
                    Explorar servicios disponibles
                </button>
            </div>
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
        {@const aniosExp = detalle.aniosExperiencia ?? 0}
        {@const perfilCompleto = (detalle.proveedorTitulo ?? '').trim() !== ''}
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

            {#if detalle.multimedia && detalle.multimedia.length > 0}
                <section class="p-5 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-4" aria-label="Contenido multimedia del servicio">
                    <div class="flex items-center justify-between gap-2">
                        <h2 class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">
                            Contenido Multimedia ({detalle.multimedia.length})
                        </h2>
                        <span class="text-[10px] font-bold uppercase tracking-wider text-[#35D6D0]">
                            Referencia visual
                        </span>
                    </div>

                    <div class="grid grid-cols-1 gap-4">
                        {#each detalle.multimedia as medio (medio.id)}
                            {@const esFoto = medio.tipo?.toUpperCase() === 'F'}
                            {@const urlSegura = esUrlHttpSegura(medio.url)}
                            <div class="rounded-xl bg-[#1C1B26] border border-[#34313F] overflow-hidden">
                                {#if urlSegura && esFoto && !imagenesConError[medio.id]}
                                    <img
                                        src={medio.url}
                                        alt={medio.nombre}
                                        loading="lazy"
                                        onerror={() => marcarErrorImagen(medio.id)}
                                        class="w-full max-h-60 object-cover border-b border-[#34313F]"
                                    />
                                {:else if urlSegura && !esFoto && esArchivoVideoDirecto(medio.url) && !videosConError[medio.id]}
                                    <video
                                        src={medio.url}
                                        controls
                                        preload="metadata"
                                        onerror={() => marcarErrorVideo(medio.id)}
                                        class="w-full max-h-60 bg-[#101017] border-b border-[#34313F]"
                                    >
                                        <track kind="captions" />
                                    </video>
                                {:else}
                                    {#if imagenesConError[medio.id] || videosConError[medio.id]}
                                        <p class="text-[11px] font-semibold text-[#FF5597] p-3" role="alert">⚠️ No se pudo cargar {esFoto ? 'esta foto' : 'este video'}: el enlace puede estar roto o no ser un archivo directo.</p>
                                    {/if}
                                    <div class="px-4 py-5 bg-[#101017] border-b border-[#34313F] flex items-center gap-3">
                                        <span class="w-9 h-9 rounded-xl bg-[#20202B] border border-[#34313F] flex items-center justify-center text-[#35D6D0] text-sm font-bold shrink-0">
                                            {esFoto ? '🖼' : '▶'}
                                        </span>
                                        <div class="min-w-0">
                                            <p class="text-xs font-semibold text-[#F7F5FC] truncate">{medio.nombre}</p>
                                            <p class="text-[11px] text-[#A5A1B3] truncate">
                                                {esFoto ? 'Recurso fotográfico asociado al servicio' : 'Recurso de video asociado al servicio'}
                                            </p>
                                        </div>
                                    </div>
                                {/if}

                                <div class="p-3.5 flex items-center justify-between gap-3">
                                    <div class="min-w-0">
                                        <span class="inline-block text-[10px] font-extrabold uppercase tracking-wider px-2 py-0.5 rounded-full bg-[#20202B] border border-[#34313F] text-[#35D6D0]">
                                            {esFoto ? 'Fotografía' : 'Video'}
                                        </span>
                                        <p class="text-xs font-bold text-[#F7F5FC] mt-1.5 truncate">{medio.nombre}</p>
                                    </div>
                                    {#if urlSegura}
                                        <a
                                            href={medio.url}
                                            target="_blank"
                                            rel="noopener noreferrer"
                                            class="motion-btn shrink-0 px-3 py-1.5 rounded-lg bg-[#20202B] border border-[#34313F] hover:border-[#8060FF] text-[11px] font-bold text-[#F7F5FC] no-underline"
                                        >
                                            {esFoto ? 'Ver imagen' : 'Abrir video'}
                                        </a>
                                    {/if}
                                </div>
                            </div>
                        {/each}
                    </div>
                </section>
            {/if}

            {#if detalle.insumos && detalle.insumos.length > 0}
                <section class="p-5 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-3" aria-label="Productos, insumos y equipos asociados">
                    <h2 class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">
                        Productos, Insumos o Equipos Asociados
                    </h2>
                    <ul class="flex flex-wrap gap-2">
                        {#each detalle.insumos as insumo (insumo.id)}
                            <li class="px-3 py-1.5 rounded-xl bg-[#1C1B26] border border-[#34313F] text-xs font-semibold text-[#F7F5FC] inline-flex items-center gap-1.5">
                                <span class="w-1.5 h-1.5 rounded-full bg-[#35D6D0]"></span>
                                <span>{insumo.nombre}</span>
                            </li>
                        {/each}
                    </ul>
                </section>
            {/if}

            <section class="p-5 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-4">
                <div class="flex items-center justify-between gap-2">
                    <span class="text-[10px] font-bold uppercase tracking-wider text-[#FF5597]">Especialista a cargo</span>
                    {#if perfilCompleto}
                        <span class="px-2.5 py-0.5 rounded-full bg-[#1C1B26] border border-[#34313F] text-[11px] font-semibold text-[#A5A1B3]">
                            {aniosExp} {aniosExp === 1 ? 'año exp.' : 'años exp.'}
                        </span>
                    {/if}
                </div>

                <div class="flex flex-wrap items-center justify-between gap-3">
                    <div>
                        <h3 class="text-lg font-bold text-[#F7F5FC]">{detalle.proveedorNombre}</h3>
                        {#if perfilCompleto}
                            <p class="text-xs text-[#A5A1B3] font-medium mt-0.5">{detalle.proveedorTitulo}</p>
                        {:else}
                            <p class="text-xs italic text-[#A5A1B3]/80 font-medium mt-0.5">Perfil sin completar</p>
                        {/if}
                    </div>

                    {#if onVerPerfilProveedor}
                        <button
                            type="button"
                            onclick={() => detalle && onVerPerfilProveedor(detalle.proveedorId)}
                            class="motion-btn px-3.5 py-2 rounded-xl bg-[#1C1B26] border border-[#8060FF]/50 hover:border-[#8060FF] text-xs font-bold text-[#F7F5FC] cursor-pointer"
                        >
                            Ver perfil y catálogo
                        </button>
                    {/if}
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

                {#if detalle.telefono}
                    <div class="pt-3 border-t border-[#34313F] flex items-center justify-between">
                        <span class="text-[10px] font-bold uppercase tracking-wider text-[#A5A1B3]">Contacto directo</span>
                        <span class="text-xs font-bold text-[#35D6D0]">📞 {detalle.telefono}</span>
                    </div>
                {:else}
                    <p class="text-xs text-[#A5A1B3]">📞 El teléfono se comparte cuando el proveedor acepte tu solicitud.</p>
                {/if}
            </section>

            <section class="p-5 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-3">
                <h2 class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">Zonas de Atención en Cali</h2>
                {#if detalle.zonasCobertura.length === 0}
                    <p class="text-xs text-[#A5A1B3]">No existen zonas de atención registradas para este proveedor.</p>
                {:else}
                    <div class="flex flex-wrap gap-2">
                        {#each detalle.zonasCobertura as zona (zona)}
                            <span class="px-3 py-1 bg-[#1C1B26] border border-[#34313F] rounded-full text-xs font-medium text-[#F7F5FC]">
                                📍 {zona}
                            </span>
                        {/each}
                    </div>
                    <p class="text-[11px] text-[#A5A1B3] leading-relaxed pt-2 border-t border-[#34313F]">
                        Información orientativa de referencia; el sistema no calcula distancias ni valida cobertura geográfica.
                    </p>
                {/if}
            </section>
        </article>
    {/if}
{/snippet}

{#if modo === 'pagina'}
    <div class="max-w-4xl mx-auto w-full px-6 space-y-6 motion-screen-enter" in:fly={transicionEntradaVista()}>
        <section class="bg-[#1C1B26] border border-[#34313F] rounded-2xl p-6 lg:p-8 shadow-xl space-y-6">
            <div class="flex flex-wrap items-center justify-between gap-4 pb-4 border-b border-[#34313F]">
                <button
                    type="button"
                    onclick={onVolver}
                    class="motion-btn inline-flex items-center gap-2 px-3.5 py-2 rounded-xl bg-[#20202B] border border-[#34313F] hover:border-[#8060FF] text-xs font-bold uppercase tracking-wider text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer group"
                >
                    <span class="motion-icon group-hover:-translate-x-0.5">←</span>
                    <span>Volver al catálogo</span>
                </button>

                <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#20202B] border border-[#34313F]">
                    <span class="w-2 h-2 rounded-full bg-[#8060FF]"></span>
                    <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#A5A1B3]">Detalle del Servicio • HU-10</span>
                </div>
            </div>

            {@render contenidoDetalle()}
        </section>
    </div>
{:else}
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

                {@render contenidoDetalle()}
            </div>

            <footer class="p-5 border-t border-[#34313F] bg-[#1C1B26]/95 backdrop-blur-md flex items-center justify-end gap-3 sticky bottom-0">
                <button
                    type="button"
                    onclick={onVolver}
                    class="motion-btn px-5 py-2.5 rounded-xl bg-[#20202B] hover:bg-[#282838] border border-[#34313F] hover:border-[#8060FF] text-xs font-bold text-[#F7F5FC] cursor-pointer"
                >
                    Cerrar ficha
                </button>
                {#if onSolicitar && detalle}
                    <button
                        type="button"
                        onclick={() => detalle && onSolicitar(detalle.proveedorId, detalle.id)}
                        class="motion-btn px-4 py-2.5 rounded-xl bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] text-sm font-bold cursor-pointer"
                    >
                        Solicitar este servicio
                    </button>
                {/if}
            </footer>
        </aside>
    </div>
{/if}
