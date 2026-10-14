<script lang="ts">
    import { onMount } from 'svelte';
    import { obtenerDetalleServicio } from '../services/catalog';
    import type { DetalleServicioPublico } from '../types/catalog';
    let { servicioId, accessToken, onVolver } = $props<{ servicioId: string; accessToken: string; onVolver: () => void; }>();
    
    let detalle = $state<DetalleServicioPublico | null>(null);
    let cargando = $state(true); let error =$state<string | null>(null);
    const formatoPrecio = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });
    
    onMount(() => { void cargarDetalle(); });
    async function cargarDetalle() {
        cargando = true; error = null;
        try { detalle = await obtenerDetalleServicio(servicioId, accessToken); } catch (e) { error = e instanceof Error ? e.message : 'Error al cargar.'; } finally { cargando = false; }
    }
</script>
<div class="max-w-4xl mx-auto w-full px-4 sm:px-6 space-y-6">
    <button type="button" onclick={onVolver} class="inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[#0B1528] hover:text-[#B8785E]">← Volver al catálogo</button>
    {#if error}<div class="p-6 bg-white border border-[#B8785E] rounded-3xl text-sm text-[#0B1528]">{error}</div>
    {:else if cargando}<div class="p-12 text-center text-sm text-[#657082]">Cargando información…</div>
    {:else if detalle}
        <article class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9 space-y-6">
            <header class="flex flex-wrap justify-between items-start gap-4 border-b border-[#E6DED8] pb-6">
                <div><span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">{detalle.categoria} • HU-10</span><h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] mt-1">{detalle.nombre}</h1></div>
                <div class="text-right"><span class="text-xs uppercase text-[#657082] block font-semibold">Precio</span><span class="font-editorial text-2xl font-bold text-[#0B1528]">{formatoPrecio.format(detalle.precio)}</span></div>
            </header>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div><h2 class="text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-2">Descripción del Servicio</h2><p class="text-sm text-[#657082] leading-relaxed">{detalle.descripcion || 'No hay descripción.'}</p><div class="mt-4 inline-block px-3 py-1.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-xs font-semibold text-[#0B1528]">⏱ Duración: {detalle.duracionMinutos} mins</div></div>
                <div class="bg-[#FAF8F5] border border-[#E6DED8] rounded-2xl p-5 space-y-3">
                    <span class="text-[10px] font-bold uppercase tracking-wider text-[#B8785E]">Especialista a cargo</span>
                    <div><h3 class="font-editorial text-xl font-bold text-[#0B1528]">{detalle.proveedorNombre}</h3><p class="text-xs text-[#657082] font-medium">{detalle.proveedorTitulo} • {detalle.aniosExperiencia} años exp.</p></div>
                    {#if detalle.descripcionProfesional}<p class="text-xs text-[#657082] italic border-t border-[#E6DED8] pt-3">"{detalle.descripcionProfesional}"</p>{/if}
                    {#if detalle.especialidades}<div class="pt-2"><span class="text-[10px] font-bold uppercase tracking-wider text-[#151C28] block mb-1">Especialidades</span><p class="text-xs text-[#657082]">{detalle.especialidades}</p></div>{/if}
                    <div class="pt-2 border-t border-[#E6DED8]"><span class="text-[10px] font-bold uppercase tracking-wider text-[#151C28] block">Contacto</span><span class="text-xs font-semibold text-[#0B1528]">📞 {detalle.telefono}</span></div>
                </div>
            </div>
            <section class="border-t border-[#E6DED8] pt-6"><h2 class="text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-3">Zonas de Cobertura en Cali</h2>
                {#if detalle.zonasCobertura.length === 0}<p class="text-xs text-[#657082]">Sin zonas registradas.</p>
                {:else}<div class="flex flex-wrap gap-2">{#each detalle.zonasCobertura as zona}<span class="px-3 py-1 bg-white border border-[#D8CCC3] rounded-full text-xs font-medium text-[#0B1528]">📍 {zona}</span>{/each}</div>{/if}
            </section>
        </article>
    {/if}
</div>
