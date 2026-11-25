<script lang="ts">
    import { onMount } from 'svelte';
    import { fade, fly } from 'svelte/transition';
    import { buscarServicios, listarCategorias, listarProveedoresDisponibles } from '../services/exploracion';
    import type { ProveedorDisponible, ServicioExploracion } from '../types/exploracion';
    import { transicionEntradaVista, transicionSuave, transicionTarjetaEscalonada } from '../lib/motion';

    let {
        accessToken,
        servicioActivoId = null,
        onSeleccionarServicio,
        onSeleccionarProveedor
    } = $props<{
        accessToken: string;
        servicioActivoId?: string | null;
        onSeleccionarServicio?: (id: string) => void;
        onSeleccionarProveedor?: (proveedorId: string) => void;
    }>();

    let nombre = $state('');
    let categoria = $state('');
    let proveedores = $state<ProveedorDisponible[]>([]);
    let servicios = $state<ServicioExploracion[]>([]);
    let cargandoProveedores = $state(true);
    let buscando = $state(true);
    let errorProveedores = $state<string | null>(null);
    let errorBusqueda = $state<string | null>(null);

    const SERVICIOS_POR_PAGINA = 9;
    let categorias = $state<string[]>([
        'Masajes Corporales',
        'Cuidado Facial',
        'Manicura & Pedicura',
        'Depilación',
        'Terapias Holísticas'
    ]);
    let totalCatalogo = $state<number | null>(null);
    let imagenesFallidas = $state<Record<string, boolean>>({});
    let filtroZona = $state('');
    let precioMaximo = $state<number | null>(null);
    let pagina = $state(1);
    let controladorBusqueda: AbortController | null = null;
    let zonasDisponibles = $derived([...new Set(servicios.flatMap((servicio) => servicio.zonasCobertura ?? []))].sort((a, b) => a.localeCompare(b, 'es')));
    let serviciosFiltrados = $derived(servicios.filter((servicio) =>
        (!filtroZona || (servicio.zonasCobertura ?? []).includes(filtroZona))
        && (precioMaximo === null || precioMaximo <= 0 || servicio.precio <= precioMaximo)
    ));
    let totalPaginas = $derived(Math.max(1, Math.ceil(serviciosFiltrados.length / SERVICIOS_POR_PAGINA)));
    let serviciosPagina = $derived(serviciosFiltrados.slice((Math.min(pagina, totalPaginas) - 1) * SERVICIOS_POR_PAGINA, Math.min(pagina, totalPaginas) * SERVICIOS_POR_PAGINA));

    const formatoPrecio = new Intl.NumberFormat('es-CO', {
        style: 'currency',
        currency: 'COP',
        maximumFractionDigits: 0
    });

    const esqueletosCatalogo = [0, 1, 2, 3, 4, 5];
    const esqueletosProveedores = [0, 1, 2];

    onMount(() => {
        void cargarProveedores();
        void buscar();
        void listarCategorias(accessToken).then((lista) => {
            if (lista.length > 0) categorias = lista;
        }).catch(() => undefined);
    });

    async function cargarProveedores(): Promise<void> {
        cargandoProveedores = true;
        errorProveedores = null;
        try {
            proveedores = await listarProveedoresDisponibles(accessToken);
        } catch (e) {
            errorProveedores = e instanceof Error ? e.message : 'Error';
        } finally {
            cargandoProveedores = false;
        }
    }

    async function buscar(event?: SubmitEvent): Promise<void> {
        event?.preventDefault();
        controladorBusqueda?.abort();
        const controlador = new AbortController();
        controladorBusqueda = controlador;
        buscando = true;
        errorBusqueda = null;
        try {
            const resultado = await buscarServicios(accessToken, { nombre, categoria }, controlador.signal);
            if (controlador.signal.aborted) return;
            servicios = resultado;
            pagina = 1;
            if (!nombre.trim() && !categoria) totalCatalogo = resultado.length;
        } catch (e) {
            if (controlador.signal.aborted) return;
            servicios = [];
            errorBusqueda = e instanceof Error ? e.message : 'Error';
        } finally {
            if (controladorBusqueda === controlador) buscando = false;
        }
    }

    async function limpiarBusqueda(): Promise<void> {
        nombre = '';
        categoria = '';
        await buscar();
    }

    async function seleccionarCategoriaRapida(nuevaCategoria: string): Promise<void> {
        if (categoria === nuevaCategoria && !buscando) return;
        categoria = nuevaCategoria;
        await buscar();
    }

    function resumirZonas(zonas: string[]): string {
        if (!zonas || zonas.length === 0) {
            return 'Sin zonas de atención registradas';
        }
        const primeras = zonas.slice(0, 2).join(', ');
        return zonas.length > 2 ? `${primeras} +${zonas.length - 2}` : primeras;
    }

    function estiloAcentoCategoria(cat: string): {
        badge: string;
        dot: string;
        banner: string;
        icono: string;
    } {
        switch (cat) {
            case 'Masajes Corporales':
                return {
                    badge: 'border-[#8060FF]/40 bg-[#8060FF]/15 text-[#F7F5FC] group-hover:border-[#8060FF] group-hover:bg-[#8060FF]/25',
                    dot: 'bg-[#8060FF]',
                    banner: 'from-[#8060FF]/25 via-[#1C1B26] to-[#20202B]',
                    icono: 'text-[#8060FF]'
                };
            case 'Cuidado Facial':
                return {
                    badge: 'border-[#35D6D0]/40 bg-[#35D6D0]/15 text-[#35D6D0] group-hover:border-[#35D6D0] group-hover:bg-[#35D6D0]/25',
                    dot: 'bg-[#35D6D0]',
                    banner: 'from-[#35D6D0]/20 via-[#1C1B26] to-[#20202B]',
                    icono: 'text-[#35D6D0]'
                };
            case 'Manicura & Pedicura':
                return {
                    badge: 'border-[#FF5597]/40 bg-[#FF5597]/15 text-[#FF5597] group-hover:border-[#FF5597] group-hover:bg-[#FF5597]/25',
                    dot: 'bg-[#FF5597]',
                    banner: 'from-[#FF5597]/20 via-[#1C1B26] to-[#20202B]',
                    icono: 'text-[#FF5597]'
                };
            case 'Depilación':
                return {
                    badge: 'border-[#35D6D0]/40 bg-[#35D6D0]/15 text-[#35D6D0] group-hover:border-[#35D6D0] group-hover:bg-[#35D6D0]/25',
                    dot: 'bg-[#35D6D0]',
                    banner: 'from-[#35D6D0]/20 via-[#20202B] to-[#1C1B26]',
                    icono: 'text-[#35D6D0]'
                };
            default:
                return {
                    badge: 'border-[#8060FF]/40 bg-[#8060FF]/15 text-[#F7F5FC] group-hover:border-[#8060FF] group-hover:bg-[#8060FF]/25',
                    dot: 'bg-[#FF5597]',
                    banner: 'from-[#8060FF]/20 via-[#FF5597]/10 to-[#1C1B26]',
                    icono: 'text-[#FF5597]'
                };
        }
    }
</script>

<div class="max-w-7xl mx-auto w-full px-6 space-y-6 motion-screen-enter" in:fly={transicionEntradaVista()}>
    <section class="bg-[#1C1B26] border border-[#34313F] rounded-2xl p-6 lg:p-8 shadow-xl">
        <header class="flex flex-wrap items-end justify-between gap-4 pb-6 border-b border-[#34313F]">
            <div>
                <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-[#20202B] border border-[#34313F] mb-3">
                    <span class="w-2 h-2 rounded-full bg-[#35D6D0]"></span>
                    <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#A5A1B3]">Exploración • HU-09 / HU-10</span>
                </div>
                <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight">
                    Encuentra tu próximo servicio
                </h1>
                <p class="text-sm text-[#A5A1B3] mt-1">
                    Compara tarifas, duraciones y consulta el perfil profesional de especialistas en Santiago de Cali.
                </p>
            </div>

            <div class="flex items-center gap-3">
                <div class="px-3.5 py-2 rounded-xl bg-[#20202B] border border-[#34313F] text-xs text-[#A5A1B3]">
                    <span class="font-bold text-[#F7F5FC]">{buscando ? '…' : serviciosFiltrados.length}</span> {serviciosFiltrados.length === 1 ? 'resultado' : 'resultados'}{#if totalCatalogo !== null} de <span class="font-bold text-[#F7F5FC]">{totalCatalogo}</span> en catálogo{/if}
                </div>
                <div class="px-3.5 py-2 rounded-xl bg-[#20202B] border border-[#34313F] text-xs text-[#A5A1B3]">
                    <span class="font-bold text-[#35D6D0]">{cargandoProveedores ? '…' : proveedores.length}</span> especialistas activos
                </div>
            </div>
        </header>

        <form onsubmit={buscar} class="grid grid-cols-1 md:grid-cols-[1fr_260px_auto_auto] gap-3 items-end mt-6">
            <div>
                <label for="nombre-servicio" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Nombre del servicio
                </label>
                <div class="relative">
                    <input
                        id="nombre-servicio"
                        bind:value={nombre}
                        placeholder="Buscar por nombre (ej. masaje, limpieza, spa)..."
                        class="w-full pl-10 pr-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors"
                    />
                    <svg class="w-4 h-4 text-[#A5A1B3] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-4.35-4.35M17 11a6 6 0 11-12 0 6 6 0 0112 0z" />
                    </svg>
                </div>
            </div>

            <div>
                <label for="categoria-servicio" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Categoría
                </label>
                <select
                    id="categoria-servicio"
                    bind:value={categoria}
                    onchange={() => void buscar()}
                    class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors cursor-pointer"
                >
                    <option value="">Todas</option>
                    {#each categorias as c (c)}
                        <option value={c}>{c}</option>
                    {/each}
                </select>
            </div>

            <button
                type="submit"
                disabled={buscando}
                class="motion-btn py-2.5 px-5 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-sm cursor-pointer disabled:opacity-60 inline-flex items-center justify-center gap-2 group"
            >
                <svg class="w-4 h-4 motion-icon group-hover:scale-110" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-4.35-4.35M17 11a6 6 0 11-12 0 6 6 0 0112 0z" />
                </svg>
                <span>Buscar</span>
            </button>

            <button
                type="button"
                onclick={limpiarBusqueda}
                class="motion-btn py-2.5 px-5 bg-[#20202B] hover:bg-[#282838] border border-[#34313F] hover:border-[#A5A1B3]/50 text-[#F7F5FC] font-bold rounded-xl text-sm cursor-pointer"
            >
                Limpiar
            </button>
        </form>

        <div class="mt-5 pt-4 border-t border-[#34313F]/70 flex flex-wrap items-center gap-2" role="group" aria-label="Filtrado rápido por categoría">
            <span class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mr-1">Categorías:</span>
            <button
                type="button"
                onclick={() => void seleccionarCategoriaRapida('')}
                aria-pressed={categoria === ''}
                class={`motion-btn text-xs font-semibold px-3.5 py-1.5 rounded-full border cursor-pointer ${
                    categoria === ''
                        ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                        : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:border-[#8060FF]/60 hover:text-[#F7F5FC]'
                }`}
            >
                Todas
            </button>
            {#each categorias as cat (cat)}
                <button
                    type="button"
                    onclick={() => void seleccionarCategoriaRapida(cat)}
                    aria-pressed={categoria === cat}
                    class={`motion-btn text-xs font-semibold px-3.5 py-1.5 rounded-full border cursor-pointer ${
                        categoria === cat
                            ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                            : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:border-[#8060FF]/60 hover:text-[#F7F5FC]'
                    }`}
                >
                    {cat}
                </button>
            {/each}
        </div>

        <div class="mt-5 pt-4 border-t border-[#34313F]/70">
            <div class="flex flex-wrap items-center justify-between gap-2 mb-2.5">
                <span class="text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3]">
                    Especialistas disponibles (selecciona uno para ver su perfil y catálogo)
                </span>
            </div>
            {#if cargandoProveedores}
                <div class="grid grid-cols-1 md:grid-cols-3 gap-3" role="status" aria-label="Cargando especialistas disponibles">
                    {#each esqueletosProveedores as item (item)}
                        <div class="p-3 rounded-xl bg-[#20202B] border border-[#34313F] flex items-center gap-3">
                            <div class="w-9 h-9 rounded-lg motion-skeleton shrink-0"></div>
                            <div class="flex-1 space-y-2">
                                <div class="h-3 w-2/3 rounded motion-skeleton"></div>
                                <div class="h-2.5 w-1/2 rounded motion-skeleton"></div>
                            </div>
                        </div>
                    {/each}
                </div>
            {:else if errorProveedores}
                <p class="text-xs text-[#FF5597] bg-[#20202B] border border-[#FF5597]/40 rounded-xl px-3.5 py-2.5" role="alert">
                    {errorProveedores}
                </p>
            {:else if proveedores.length > 0}
                <div class="flex flex-wrap gap-2.5">
                    {#each proveedores as prov (prov.usuarioId)}
                        <button
                            type="button"
                            onclick={() => onSeleccionarProveedor?.(prov.usuarioId)}
                            class="motion-btn inline-flex items-center gap-2.5 px-3.5 py-2 rounded-xl bg-[#20202B] hover:bg-[#282838] border border-[#34313F] hover:border-[#8060FF] text-xs cursor-pointer group text-left"
                        >
                            <span class="w-2 h-2 rounded-full bg-[#35D6D0]"></span>
                            <span class="font-bold text-[#F7F5FC] group-hover:text-[#8060FF] transition-colors">{prov.nombreCompleto}</span>
                            {#if prov.tituloProfesional}
                                <span class="text-[#A5A1B3]">• {prov.tituloProfesional}</span>
                            {/if}
                            <span class="px-2 py-0.5 rounded-md bg-[#1C1B26] border border-[#34313F] text-[10px] font-bold text-[#35D6D0]">
                                {prov.serviciosActivos} {prov.serviciosActivos === 1 ? 'servicio' : 'servicios'}
                            </span>
                            <span class="text-[11px] font-bold text-[#8060FF]">Ver perfil →</span>
                        </button>
                    {/each}
                </div>
            {/if}
        </div>

        {#if errorBusqueda}
            <div class="mt-6 p-5 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl text-sm text-[#F7F5FC] flex items-center justify-between gap-4" role="alert" in:fade={transicionSuave()}>
                <div class="flex items-center gap-3">
                    <span class="w-6 h-6 rounded-full bg-[#FF5597]/20 text-[#FF5597] flex items-center justify-center font-bold text-xs shrink-0">!</span>
                    <p>{errorBusqueda}</p>
                </div>
                <button
                    type="button"
                    onclick={() => void buscar()}
                    class="motion-btn px-3.5 py-1.5 rounded-xl bg-[#1C1B26] border border-[#34313F] hover:border-[#FF5597] text-xs font-bold text-[#F7F5FC] cursor-pointer"
                >
                    Reintentar
                </button>
            </div>
        {:else if buscando}
            <div class="mt-6 space-y-4" role="status" aria-live="polite" aria-busy="true">
                <p class="text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">Buscando servicios…</p>
                <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
                    {#each esqueletosCatalogo as item (item)}
                        <div class="border border-[#34313F] rounded-2xl bg-[#20202B]/70 overflow-hidden flex flex-col justify-between">
                            <div class="h-28 w-full motion-skeleton border-b border-[#34313F]"></div>
                            <div class="p-5 space-y-4">
                                <div class="flex justify-between items-start gap-3">
                                    <div class="space-y-2 flex-1">
                                        <div class="h-3 w-24 rounded motion-skeleton"></div>
                                        <div class="h-5 w-3/4 rounded motion-skeleton"></div>
                                    </div>
                                    <div class="h-6 w-20 rounded-lg motion-skeleton"></div>
                                </div>
                                <div class="space-y-2">
                                    <div class="h-3 w-full rounded motion-skeleton"></div>
                                    <div class="h-3 w-4/5 rounded motion-skeleton"></div>
                                </div>
                                <div class="pt-3 border-t border-[#34313F] flex justify-between items-center">
                                    <div class="h-4 w-20 rounded motion-skeleton"></div>
                                    <div class="h-8 w-28 rounded-xl motion-skeleton"></div>
                                </div>
                            </div>
                        </div>
                    {/each}
                </div>
            </div>
        {:else if servicios.length === 0}
            <div class="mt-6 p-8 bg-[#20202B] border border-[#34313F] rounded-2xl text-center space-y-3" in:fade={transicionSuave()}>
                <p class="font-bold text-base text-[#F7F5FC]">No encontramos servicios.</p>
                <p class="text-xs text-[#A5A1B3] max-w-md mx-auto">
                    Prueba ajustando el término de búsqueda o seleccionando otra categoría del catálogo.
                </p>
                {#if nombre || categoria}
                    <button
                        type="button"
                        onclick={limpiarBusqueda}
                        class="motion-btn mt-2 inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-[#8060FF] hover:bg-[#6f4ef2] text-xs font-bold text-[#F7F5FC] cursor-pointer"
                    >
                        Restablecer filtros
                    </button>
                {/if}
            </div>
        {:else}
            <div class="flex flex-wrap items-end gap-3 mt-6">
                <div>
                    <label for="filtro-zona" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Zona</label>
                    <select id="filtro-zona" bind:value={filtroZona} onchange={() => (pagina = 1)} class="px-3 py-2 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] cursor-pointer">
                        <option value="">Todas las zonas</option>
                        {#each zonasDisponibles as zona (zona)}
                            <option value={zona}>{zona}</option>
                        {/each}
                    </select>
                </div>
                <div>
                    <label for="filtro-precio" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Precio máximo (COP)</label>
                    <input id="filtro-precio" type="number" min="0" step="10000" bind:value={precioMaximo} oninput={() => (pagina = 1)} placeholder="Sin límite" class="w-40 px-3 py-2 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF]" />
                </div>
                {#if totalPaginas > 1}
                    <nav class="flex items-center gap-2 ml-auto" aria-label="Páginas del catálogo">
                        <button type="button" onclick={() => (pagina = Math.max(1, pagina - 1))} disabled={pagina <= 1} class="motion-btn px-3 py-2 rounded-xl border border-[#34313F] text-xs font-bold text-[#A5A1B3] hover:text-[#F7F5FC] disabled:opacity-50 cursor-pointer">← Anterior</button>
                        <span class="text-xs text-[#A5A1B3]">Página {Math.min(pagina, totalPaginas)} de {totalPaginas}</span>
                        <button type="button" onclick={() => (pagina = Math.min(totalPaginas, pagina + 1))} disabled={pagina >= totalPaginas} class="motion-btn px-3 py-2 rounded-xl border border-[#34313F] text-xs font-bold text-[#A5A1B3] hover:text-[#F7F5FC] disabled:opacity-50 cursor-pointer">Siguiente →</button>
                    </nav>
                {/if}
            </div>
            <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5 mt-6">
                {#each serviciosPagina as servicio, indice (servicio.id)}
                    {@const acento = estiloAcentoCategoria(servicio.categoria)}
                    {@const activo = servicioActivoId === servicio.id}
                    <article
                        style:--stagger-index={indice}
                        in:fly={transicionTarjetaEscalonada(indice)}
                        out:fade={transicionSuave(130)}
                        class={`motion-card-interactive group rounded-2xl overflow-hidden flex flex-col justify-between border ${
                            activo
                                ? 'bg-[#20202B] border-[#8060FF] ring-1 ring-[#8060FF]'
                                : 'bg-[#20202B]/75 border-[#34313F] hover:border-[#8060FF]/70 hover:bg-[#20202B]'
                        }`}
                    >
                        <div>
                            <div class="relative h-28 overflow-hidden border-b border-[#34313F] bg-[#1C1B26]">
                                <div class={`motion-card-media absolute inset-0 bg-gradient-to-br ${acento.banner} flex items-center justify-between px-5`}>
                                    <div class="space-y-1">
                                        <span class={`inline-flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider px-2.5 py-1 rounded-full border transition-colors ${acento.badge}`}>
                                            <span class={`w-1.5 h-1.5 rounded-full ${acento.dot}`}></span>
                                            {servicio.categoria}
                                        </span>
                                        <p class="text-[11px] text-[#A5A1B3] font-medium pl-1">
                                            {servicio.proveedorTitulo?.trim() || 'Perfil profesional sin completar'}{#if servicio.proveedorTitulo?.trim()} · {servicio.proveedorAniosExperiencia} {servicio.proveedorAniosExperiencia === 1 ? 'año' : 'años'} exp.{/if} · {servicio.duracionMinutos} min
                                        </p>
                                    </div>
                                    <div class={`w-11 h-11 rounded-2xl bg-[#101017]/60 border border-[#34313F] group-hover:border-[#8060FF]/60 flex items-center justify-center transition-colors ${acento.icono}`}>
                                        <svg class="w-5 h-5 motion-icon group-hover:scale-110" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.8" d="M5 3v4M3 5h4M6 17v4m-2-2h4m5-16l2.286 6.857L21 12l-5.714 2.143L13 21l-2.286-6.857L5 12l5.714-2.143L13 3z" />
                                        </svg>
                                    </div>
                                </div>
                            </div>
                            {#if servicio.imagenPortadaUrl && !imagenesFallidas[servicio.id]}
                                <img src={servicio.imagenPortadaUrl} alt={`Foto de ${servicio.nombre}`} loading="lazy" class="w-full h-36 object-cover border-b border-[#34313F]" onerror={() => { imagenesFallidas = { ...imagenesFallidas, [servicio.id]: true }; }} />
                            {/if}

                            <div class="p-5">
                                <div class="flex justify-between items-start gap-3">
                                    <h2 class="text-lg font-bold text-[#F7F5FC] group-hover:text-[#8060FF] transition-colors leading-snug">
                                        {servicio.nombre}
                                    </h2>
                                    <span class="shrink-0 px-2.5 py-1 rounded-lg bg-[#101017] border border-[#34313F] group-hover:border-[#35D6D0]/50 font-bold text-sm text-[#35D6D0] transition-colors">
                                        {formatoPrecio.format(servicio.precio)}
                                    </span>
                                </div>

                                <p class="text-sm text-[#A5A1B3] mt-2.5 line-clamp-2 leading-relaxed">
                                    {servicio.descripcion || 'Sin descripción disponible.'}
                                </p>

                                <div class="mt-3 pt-2.5 border-t border-[#34313F]/60 space-y-1.5">
                                    <div class="flex items-center justify-between gap-2 text-xs">
                                        <span class="text-[#A5A1B3] truncate">
                                            Ofrecido por <span class="text-[#F7F5FC] font-medium">{servicio.proveedorNombre}</span>
                                        </span>
                                        <button
                                            type="button"
                                            onclick={() => onSeleccionarProveedor?.(servicio.proveedorId)}
                                            class="shrink-0 text-[11px] font-bold text-[#8060FF] hover:text-[#35D6D0] hover:underline cursor-pointer"
                                        >
                                            Ver perfil
                                        </button>
                                    </div>
                                    <p class="text-[11px] text-[#A5A1B3] truncate">
                                        📍 {resumirZonas(servicio.zonasCobertura)}
                                    </p>
                                </div>
                            </div>
                        </div>

                        <div class="px-5 pb-5 pt-3 border-t border-[#34313F]/80 flex justify-between items-center">
                            <span class="inline-flex items-center gap-1.5 text-xs font-semibold text-[#A5A1B3]">
                                <svg class="w-3.5 h-3.5 text-[#35D6D0]" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
                                </svg>
                                ⏱ {servicio.duracionMinutos} mins
                            </span>

                            <button
                                type="button"
                                onclick={() => onSeleccionarServicio?.(servicio.id)}
                                class="motion-btn py-2 px-4 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-xs inline-flex items-center gap-1.5 cursor-pointer group/btn"
                            >
                                <span>Ver detalle</span>
                                <svg class="w-3.5 h-3.5 motion-icon group-hover/btn:translate-x-0.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                    <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7" />
                                </svg>
                            </button>
                        </div>
                    </article>
                {/each}
            </div>
        {/if}
    </section>
</div>
