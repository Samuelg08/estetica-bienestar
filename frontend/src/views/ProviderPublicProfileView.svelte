<script lang="ts">
    import { fade, fly } from 'svelte/transition';
    import {
        obtenerPerfilProveedor,
        RecursoNoEncontradoError,
        SesionNoAutenticadaError
    } from '../services/catalog';
    import type { DetalleProveedorPublico } from '../types/catalog';
    import { transicionEntradaVista, transicionSuave, transicionTarjetaEscalonada } from '../lib/motion';

    let {
        proveedorId,
        accessToken,
        servicioActivoId = null,
        onVolver,
        onSeleccionarServicio,
        onSesionExpirada
    } = $props<{
        proveedorId: string;
        accessToken: string;
        servicioActivoId?: string | null;
        onVolver: () => void;
        onSeleccionarServicio?: (servicioId: string) => void;
        onSesionExpirada?: (mensaje: string) => void;
    }>();

    let perfil = $state<DetalleProveedorPublico | null>(null);
    let cargando = $state(true);
    let error = $state<string | null>(null);
    let noEncontrado = $state(false);

    const formatoPrecio = new Intl.NumberFormat('es-CO', {
        style: 'currency',
        currency: 'COP',
        minimumFractionDigits: 0,
        maximumFractionDigits: 2
    });

    const esqueletosServicios = [0, 1, 2];

    $effect(() => {
        if (!proveedorId || !accessToken) return;
        const controller = new AbortController();
        void cargarPerfil(proveedorId, accessToken, controller.signal);
        return () => controller.abort();
    });

    async function cargarPerfil(id: string, token: string, signal: AbortSignal): Promise<void> {
        cargando = true;
        perfil = null;
        error = null;
        noEncontrado = false;
        try {
            const respuesta = await obtenerPerfilProveedor(id, token, signal);
            if (signal.aborted) return;
            perfil = respuesta;
        } catch (e) {
            if (signal.aborted || (e instanceof DOMException && e.name === 'AbortError')) {
                return;
            }
            if (e instanceof SesionNoAutenticadaError && onSesionExpirada) {
                onSesionExpirada(e.message);
                return;
            }
            perfil = null;
            noEncontrado = e instanceof RecursoNoEncontradoError;
            error = e instanceof Error ? e.message : 'No fue posible cargar el perfil del proveedor.';
        } finally {
            if (!signal.aborted) {
                cargando = false;
            }
        }
    }
</script>

<div class="max-w-7xl mx-auto w-full px-6 space-y-6 motion-screen-enter" in:fly={transicionEntradaVista()}>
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
                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#A5A1B3]">Perfil del Proveedor • HU-10</span>
            </div>
        </div>

        {#if error}
            <div class="p-7 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl space-y-4" role="alert" in:fade={transicionSuave()}>
                <div class="flex items-center gap-3">
                    <span class="w-9 h-9 rounded-xl bg-[#FF5597]/15 border border-[#FF5597]/40 text-[#FF5597] flex items-center justify-center font-extrabold text-sm shrink-0">
                        !
                    </span>
                    <div>
                        <h1 class="text-lg font-extrabold text-[#F7F5FC]">
                            {noEncontrado ? 'Proveedor no encontrado' : 'No se pudo cargar el perfil'}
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
                        Explorar proveedores disponibles
                    </button>
                </div>
            </div>
        {:else if cargando}
            <div class="space-y-6" role="status" aria-live="polite" aria-busy="true">
                <p class="text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">Cargando perfil profesional…</p>
                <div class="p-6 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-4">
                    <div class="h-4 w-36 rounded motion-skeleton"></div>
                    <div class="h-8 w-1/2 rounded motion-skeleton"></div>
                    <div class="h-4 w-3/4 rounded motion-skeleton"></div>
                </div>
                <div class="grid grid-cols-1 md:grid-cols-3 gap-5">
                    {#each esqueletosServicios as item (item)}
                        <div class="p-5 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-3">
                            <div class="h-4 w-24 rounded motion-skeleton"></div>
                            <div class="h-6 w-2/3 rounded motion-skeleton"></div>
                            <div class="h-4 w-full rounded motion-skeleton"></div>
                        </div>
                    {/each}
                </div>
            </div>
        {:else if perfil}
            {@const aniosExp = perfil.aniosExperiencia ?? 0}
            {@const perfilCompleto = perfil.tituloProfesional.trim() !== ''}
            <div class="space-y-6" in:fade={transicionSuave(170)}>
                <div class="grid grid-cols-1 lg:grid-cols-[1.35fr_1fr] gap-6">
                    <article class="p-6 rounded-2xl bg-[#20202B] border border-[#34313F] space-y-4">
                        <div class="flex flex-wrap items-start justify-between gap-4">
                            <div>
                                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#35D6D0]">
                                    Información Profesional
                                </span>
                                <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight mt-1">
                                    {perfil.nombreCompleto}
                                </h1>
                                {#if perfilCompleto}
                                    <p class="text-sm font-semibold text-[#A5A1B3] mt-1">{perfil.tituloProfesional}</p>
                                {:else}
                                    <p class="text-sm font-semibold italic text-[#A5A1B3]/80 mt-1">Perfil sin completar</p>
                                {/if}
                            </div>

                            {#if perfilCompleto}
                                <span class="px-3 py-1.5 rounded-xl bg-[#1C1B26] border border-[#34313F] text-xs font-bold text-[#35D6D0]">
                                    {aniosExp} {aniosExp === 1 ? 'año' : 'años'} de experiencia
                                </span>
                            {/if}
                        </div>

                        <div class="pt-3 border-t border-[#34313F] space-y-2">
                            <h2 class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">Descripción Profesional</h2>
                            <p class="text-sm text-[#F7F5FC] leading-relaxed">
                                {perfil.descripcionProfesional || 'Sin descripción profesional registrada.'}
                            </p>
                        </div>

                        {#if perfil.especialidades}
                            <div class="pt-3 border-t border-[#34313F] space-y-1.5">
                                <h2 class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">Especialidades</h2>
                                <p class="text-sm text-[#F7F5FC]">{perfil.especialidades}</p>
                            </div>
                        {/if}

                        {#if perfil.telefono}
                            <div class="pt-3 border-t border-[#34313F] flex items-center justify-between gap-3">
                                <span class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">Teléfono de contacto</span>
                                <span class="text-xs font-bold text-[#35D6D0]">📞 {perfil.telefono}</span>
                            </div>
                        {:else}
                            <p class="text-xs text-[#A5A1B3]">📞 El teléfono se comparte cuando el proveedor acepte tu solicitud.</p>
                        {/if}
                    </article>

                    <section class="p-6 rounded-2xl bg-[#20202B] border border-[#34313F] flex flex-col justify-between gap-4" aria-label="Zonas generales de atención">
                        <div class="space-y-3">
                            <div class="flex items-center justify-between gap-2">
                                <h2 class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">
                                    Zonas generales de atención
                                </h2>
                                <span class="text-[10px] font-bold uppercase tracking-wider px-2.5 py-0.5 rounded-full bg-[#1C1B26] border border-[#34313F] text-[#8060FF]">
                                    Referencia orientativa
                                </span>
                            </div>

                            {#if perfil.zonasCobertura.length === 0}
                                <div class="p-4 rounded-xl bg-[#1C1B26] border border-[#34313F] text-sm text-[#A5A1B3]">
                                    No existen zonas de atención registradas para este proveedor.
                                </div>
                            {:else}
                                <div class="flex flex-wrap gap-2">
                                    {#each perfil.zonasCobertura as zona (zona)}
                                        <span class="px-3 py-1.5 bg-[#1C1B26] border border-[#34313F] rounded-full text-xs font-semibold text-[#F7F5FC]">
                                            📍 {zona}
                                        </span>
                                    {/each}
                                </div>
                            {/if}
                        </div>

                        <p class="text-xs text-[#A5A1B3] leading-relaxed pt-3 border-t border-[#34313F]">
                            Información de carácter orientativo sobre sectores de atención en Santiago de Cali. El sistema no calcula distancias ni valida automáticamente si una ubicación está dentro de la cobertura.
                        </p>
                    </section>
                </div>

                <section class="pt-4 border-t border-[#34313F] space-y-4" aria-label="Catálogo disponible del proveedor">
                    <div class="flex flex-wrap items-center justify-between gap-3">
                        <div>
                            <h2 class="text-xl font-extrabold text-[#F7F5FC] tracking-tight">
                                Catálogo disponible
                            </h2>
                            <p class="text-xs text-[#A5A1B3] mt-0.5">
                                Servicios activos ofrecidos actualmente por {perfil.nombreCompleto}.
                            </p>
                        </div>
                        <span class="px-3.5 py-1.5 rounded-xl bg-[#20202B] border border-[#34313F] text-xs font-bold text-[#35D6D0]">
                            {perfil.catalogoDisponible.length} {perfil.catalogoDisponible.length === 1 ? 'servicio disponible' : 'servicios disponibles'}
                        </span>
                    </div>

                    {#if perfil.catalogoDisponible.length === 0}
                        <div class="p-6 rounded-2xl bg-[#20202B] border border-[#34313F] text-center">
                            <p class="text-sm font-semibold text-[#F7F5FC]">Sin servicios disponibles actualmente</p>
                            <p class="text-xs text-[#A5A1B3] mt-1">
                                Este proveedor aún no cuenta con servicios activos publicados en su catálogo.
                            </p>
                        </div>
                    {:else}
                        <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                            {#each perfil.catalogoDisponible as servicio, indice (servicio.id)}
                                {@const activo = servicioActivoId === servicio.id}
                                <article
                                    style:--stagger-index={indice}
                                    in:fly={transicionTarjetaEscalonada(indice)}
                                    class={`motion-card-interactive group rounded-2xl p-5 flex flex-col justify-between border ${
                                        activo
                                            ? 'bg-[#20202B] border-[#8060FF] ring-1 ring-[#8060FF]'
                                            : 'bg-[#20202B]/80 border-[#34313F] hover:border-[#8060FF]/70 hover:bg-[#20202B]'
                                    }`}
                                >
                                    <div class="space-y-3">
                                        <div class="flex items-start justify-between gap-3">
                                            <span class="inline-flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider px-2.5 py-1 rounded-full bg-[#1C1B26] border border-[#8060FF]/40 text-[#8060FF]">
                                                {servicio.categoria}
                                            </span>
                                            <span class="shrink-0 px-2.5 py-1 rounded-lg bg-[#101017] border border-[#34313F] font-bold text-sm text-[#35D6D0]">
                                                {formatoPrecio.format(servicio.precio)}
                                            </span>
                                        </div>

                                        <h3 class="text-lg font-bold text-[#F7F5FC] group-hover:text-[#8060FF] transition-colors leading-snug">
                                            {servicio.nombre}
                                        </h3>

                                        <p class="text-sm text-[#A5A1B3] line-clamp-2 leading-relaxed">
                                            {servicio.descripcion || 'Sin descripción disponible.'}
                                        </p>
                                    </div>

                                    <div class="mt-4 pt-3 border-t border-[#34313F]/80 flex items-center justify-between gap-3">
                                        <span class="text-xs font-semibold text-[#A5A1B3]">
                                            ⏱ {servicio.duracionMinutos} mins
                                        </span>
                                        <button
                                            type="button"
                                            onclick={() => onSeleccionarServicio?.(servicio.id)}
                                            class="motion-btn py-2 px-4 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-xs inline-flex items-center gap-1.5 cursor-pointer"
                                        >
                                            <span>Ver detalle</span>
                                            <span>→</span>
                                        </button>
                                    </div>
                                </article>
                            {/each}
                        </div>
                    {/if}
                </section>
            </div>
        {/if}
    </section>
</div>
