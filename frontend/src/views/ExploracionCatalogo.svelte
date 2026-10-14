<script lang="ts">
    import { onMount } from 'svelte';
    import { buscarServicios, listarProveedoresDisponibles } from '../services/exploracion';
    import type { ProveedorDisponible, ServicioExploracion } from '../types/exploracion';
    let { accessToken, onSeleccionarServicio } = $props<{ accessToken: string; onSeleccionarServicio?: (id: string) => void; }>();

    let nombre = $state(''); let categoria =$state('');
    let proveedores = $state<ProveedorDisponible[]>([]); let servicios =$state<ServicioExploracion[]>([]);
    let cargandoProveedores = $state(true); let buscando =$state(true);
    let errorProveedores = $state<string | null>(null); let errorBusqueda =$state<string | null>(null);
    const categorias = ['Masajes Corporales', 'Cuidado Facial', 'Manicura & Pedicura', 'Depilación', 'Terapias Holísticas'];
    const formatoPrecio = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 2 });

    onMount(() => { void cargarProveedores(); void buscar(); });
    async function cargarProveedores() {
        cargandoProveedores = true; errorProveedores = null;
        try { proveedores = await listarProveedoresDisponibles(accessToken); } catch (e) { errorProveedores = e instanceof Error ? e.message : 'Error'; } finally { cargandoProveedores = false; }
    }
    async function buscar(event?: SubmitEvent) {
        event?.preventDefault(); buscando = true; errorBusqueda = null;
        try { servicios = await buscarServicios(accessToken, { nombre, categoria }); } catch (e) { servicios = []; errorBusqueda = e instanceof Error ? e.message : 'Error'; } finally { buscando = false; }
    }
    async function limpiarBusqueda() { nombre = ''; categoria = ''; await buscar(); }
</script>
<div class="max-w-6xl mx-auto w-full px-4 sm:px-6 space-y-8">
    <section class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
        <header class="mb-6"><span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">Exploración • HU-09</span>
            <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight mt-2">Encuentra tu próximo servicio</h1>
        </header>
        <form onsubmit={buscar} class="grid grid-cols-1 md:grid-cols-[1fr_1fr_auto_auto] gap-3 items-end">
            <div><label for="nombre-servicio" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Nombre del servicio</label>
                <input id="nombre-servicio" bind:value={nombre} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]" /></div>
            <div><label for="categoria-servicio" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">Categoría</label>
                <select id="categoria-servicio" bind:value={categoria} class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]"><option value="">Todas</option>{#each categorias as c}<option value={c}>{c}</option>{/each}</select></div>
            <button type="submit" disabled={buscando} class="py-2.5 px-5 bg-[#0B1528] text-[#FAF8F5] font-bold rounded-xl text-sm">Buscar</button>
            <button type="button" onclick={limpiarBusqueda} class="py-2.5 px-5 bg-white border border-[#D8CCC3] text-[#0B1528] font-bold rounded-xl text-sm">Limpiar</button>
        </form>
        {#if errorBusqueda}<p class="mt-5 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-sm text-[#0B1528]">{errorBusqueda}</p>
        {:else if buscando}<p class="mt-5 text-sm text-[#657082]">Buscando servicios…</p>
        {:else if servicios.length === 0}<div class="mt-5 p-5 bg-[#FAF8F5] border border-[#E6DED8] rounded-2xl"><p class="font-semibold text-[#0B1528]">No encontramos servicios.</p></div>
        {:else}
            <div class="grid grid-cols-1 lg:grid-cols-2 gap-4 mt-6">
                {#each servicios as servicio (servicio.id)}
                    <article class="border border-[#E6DED8] rounded-2xl p-5 bg-[#FAF8F5]/60 flex flex-col justify-between">
                        <div>
                            <div class="flex justify-between items-start gap-3">
                                <div><span class="text-[10px] font-bold uppercase text-[#B8785E]">{servicio.categoria}</span><h2 class="font-editorial text-xl font-bold text-[#0B1528] mt-1">{servicio.nombre}</h2></div>
                                <span class="font-bold text-[#0B1528]">{formatoPrecio.format(servicio.precio)}</span>
                            </div>
                            <p class="text-sm text-[#657082] mt-3">{servicio.descripcion || 'Sin descripción disponible.'}</p>
                            <p class="text-xs text-[#657082] mt-2">Ofrecido por {servicio.proveedorNombre}</p>
                        </div>
                        <div class="flex justify-between items-center mt-4 border-t border-[#E6DED8] pt-3">
                            <span class="text-xs font-medium text-[#657082]">⏱ {servicio.duracionMinutos} mins</span>
                            <button type="button" onclick={() => onSeleccionarServicio?.(servicio.id)} class="py-1.5 px-4 bg-[#0B1528] hover:bg-[#182A4A] text-white font-bold rounded-xl text-xs transition-colors">Ver detalle</button>
                        </div>
                    </article>
                {/each}
            </div>
        {/if}
    </section>
</div>
