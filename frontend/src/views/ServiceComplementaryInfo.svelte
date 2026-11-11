<script lang="ts">
    import { onMount } from 'svelte';
    import type { InsumoResponse, MultimediaResponse, TipoMultimedia } from '../types/service';
    import {
        agregarInsumo,
        agregarMultimedia,
        eliminarInsumo,
        eliminarMultimedia,
        listarInsumos,
        listarMultimedia
    } from '../services/service';

    let { servicioId, accessToken } = $props<{ servicioId: string; accessToken: string }>();

    let insumos = $state<InsumoResponse[]>([]);
    let medios = $state<MultimediaResponse[]>([]);
    let nombreInsumo = $state('');
    let nombreMedio = $state('');
    let urlMedio = $state('');
    let tipoMedio = $state<TipoMultimedia>('F');
    let cargando = $state(true);
    let guardando = $state(false);
    let eliminandoId = $state<string | null>(null);
    let error = $state<string | null>(null);
    let exito = $state<string | null>(null);

    onMount(() => {
        void cargarContenido();
    });

    async function cargarContenido(): Promise<void> {
        cargando = true;
        error = null;
        try {
            const [insumosCargados, mediosCargados] = await Promise.all([
                listarInsumos(servicioId, accessToken),
                listarMultimedia(servicioId, accessToken)
            ]);
            insumos = insumosCargados;
            medios = mediosCargados;
        } catch (err) {
            error = err instanceof Error ? err.message : 'No fue posible cargar los datos complementarios.';
        } finally {
            cargando = false;
        }
    }

    async function guardarInsumo(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        error = null;
        exito = null;
        const nombre = nombreInsumo.trim();
        if (!nombre || nombre.length > 30) {
            error = 'El nombre del insumo es obligatorio y admite máximo 30 caracteres.';
            return;
        }
        const normalizarNombre = (valor: string): string => valor.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLocaleLowerCase('es');
        if (insumos.some((item) => normalizarNombre(item.nombre.trim()) === normalizarNombre(nombre))) {
            error = 'Este insumo ya está agregado al servicio.';
            return;
        }
        guardando = true;
        try {
            const creado = await agregarInsumo(servicioId, { nombre }, accessToken);
            insumos = [...insumos, creado].sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'));
            nombreInsumo = '';
            exito = 'Insumo agregado.';
        } catch (err) {
            error = err instanceof Error ? err.message : 'No se pudo guardar el insumo.';
        } finally {
            guardando = false;
        }
    }

    async function guardarMedio(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        error = null;
        exito = null;
        const nombre = nombreMedio.trim();
        const url = urlMedio.trim();
        try {
            const parsed = new URL(url);
            if (!['http:', 'https:'].includes(parsed.protocol)) {
                throw new Error('Usa una dirección que comience con http:// o https://.');
            }
        } catch (err) {
            error = err instanceof Error && err.message.startsWith('Usa')
                ? err.message
                : 'Ingresa una URL válida que comience con http:// o https://.';
            return;
        }
        if (!nombre || nombre.length > 50) {
            error = 'El nombre es obligatorio y admite máximo 50 caracteres.';
            return;
        }
        const extension = new URL(url).pathname.split('.').pop()?.toLowerCase();
        const extensionesAdmitidas: Record<TipoMultimedia, string[]> = {
            F: ['jpg', 'jpeg', 'png', 'webp'],
            V: ['mp4', 'webm']
        };
        if (!extension || !extensionesAdmitidas[tipoMedio].includes(extension)) {
            error = tipoMedio === 'F'
                ? 'La URL de la foto debe terminar en .jpg, .jpeg, .png o .webp.'
                : 'La URL del video debe terminar en .mp4 o .webm.';
            return;
        }
        if (medios.some((item) => item.url.trim() === url)) {
            error = 'Esta URL ya está agregada al servicio.';
            return;
        }
        guardando = true;
        try {
            const creado = await agregarMultimedia(servicioId, { nombre, url, tipo: tipoMedio }, accessToken);
            medios = [...medios, creado];
            nombreMedio = '';
            urlMedio = '';
            exito = 'Enlace multimedia agregado.';
        } catch (err) {
            error = err instanceof Error ? err.message : 'No se pudo guardar el enlace.';
        } finally {
            guardando = false;
        }
    }

    async function borrarInsumo(id: string): Promise<void> {
        await eliminarElemento(id, () => eliminarInsumo(servicioId, id, accessToken), () => {
            insumos = insumos.filter((item) => item.id !== id);
        });
    }

    async function borrarMedio(id: string): Promise<void> {
        await eliminarElemento(id, () => eliminarMultimedia(servicioId, id, accessToken), () => {
            medios = medios.filter((item) => item.id !== id);
        });
    }

    async function eliminarElemento(id: string, accion: () => Promise<void>, actualizar: () => void): Promise<void> {
        error = null;
        exito = null;
        eliminandoId = id;
        try {
            await accion();
            actualizar();
            exito = 'Elemento eliminado.';
        } catch (err) {
            error = err instanceof Error ? err.message : 'No se pudo eliminar el elemento.';
        } finally {
            eliminandoId = null;
        }
    }
</script>

<section class="mt-5 border-t border-[#34313F] pt-5 space-y-6" aria-label="Insumos y contenido multimedia">
    <div>
        <h4 class="text-sm font-bold text-[#F7F5FC]">Insumos utilizados</h4>
        <p class="text-[11px] text-[#A5A1B3] mt-1">Registra productos, insumos o equipos usados en este servicio.</p>
        <form onsubmit={guardarInsumo} class="mt-3 flex flex-col sm:flex-row gap-2">
            <label class="sr-only" for={`insumo-${servicioId}`}>Nombre del insumo</label>
            <input id={`insumo-${servicioId}`} bind:value={nombreInsumo} maxlength="30" required placeholder="Ej. Aceite esencial" class="min-w-0 flex-1 px-3 py-2 bg-[#1C1B26] border border-[#34313F] rounded-lg text-xs text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF]" />
            <button type="submit" disabled={guardando} class="motion-btn px-4 py-2 bg-[#8060FF] text-white rounded-lg text-xs font-bold disabled:opacity-60">Agregar insumo</button>
        </form>
        {#if !cargando && insumos.length === 0}
            <p class="text-[11px] text-[#A5A1B3] mt-3">Aún no hay insumos registrados.</p>
        {:else}
            <ul class="mt-3 space-y-2">
                {#each insumos as insumo (insumo.id)}
                    <li class="flex items-center justify-between gap-3 rounded-lg bg-[#1C1B26] px-3 py-2">
                        <span class="text-xs text-[#F7F5FC]">{insumo.nombre}</span>
                        <button type="button" onclick={() => void borrarInsumo(insumo.id)} disabled={eliminandoId === insumo.id} class="text-[11px] font-semibold text-[#FF5597] hover:underline disabled:opacity-50">{eliminandoId === insumo.id ? 'Eliminando…' : 'Eliminar'}</button>
                    </li>
                {/each}
            </ul>
        {/if}
    </div>

    <div>
        <h4 class="text-sm font-bold text-[#F7F5FC]">Fotos y videos por URL</h4>
        <p class="text-[11px] text-[#A5A1B3] mt-1">Pega un enlace público HTTP o HTTPS a la foto o video. El archivo no se carga en AURA.</p>
        <form onsubmit={guardarMedio} class="mt-3 grid grid-cols-1 sm:grid-cols-2 gap-2">
            <label class="sr-only" for={`medio-nombre-${servicioId}`}>Nombre del contenido</label>
            <input id={`medio-nombre-${servicioId}`} bind:value={nombreMedio} maxlength="50" required placeholder="Nombre o descripción" class="px-3 py-2 bg-[#1C1B26] border border-[#34313F] rounded-lg text-xs text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF]" />
            <label class="sr-only" for={`medio-tipo-${servicioId}`}>Tipo de contenido</label>
            <select id={`medio-tipo-${servicioId}`} bind:value={tipoMedio} class="px-3 py-2 bg-[#1C1B26] border border-[#34313F] rounded-lg text-xs text-[#F7F5FC] focus:outline-none focus:border-[#8060FF]">
                <option value="F">Foto</option>
                <option value="V">Video</option>
            </select>
            <label class="sr-only" for={`medio-url-${servicioId}`}>URL de foto o video</label>
            <input id={`medio-url-${servicioId}`} bind:value={urlMedio} type="url" maxlength="500" required placeholder="https://ejemplo.com/foto.jpg" class="sm:col-span-2 px-3 py-2 bg-[#1C1B26] border border-[#34313F] rounded-lg text-xs text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF]" />
            <button type="submit" disabled={guardando} class="sm:col-span-2 motion-btn px-4 py-2 bg-[#8060FF] text-white rounded-lg text-xs font-bold disabled:opacity-60">Agregar enlace</button>
        </form>
        {#if !cargando && medios.length === 0}
            <p class="text-[11px] text-[#A5A1B3] mt-3">Aún no hay fotos o videos asociados.</p>
        {:else}
            <ul class="mt-3 space-y-2">
                {#each medios as medio (medio.id)}
                    <li class="flex flex-wrap items-center justify-between gap-3 rounded-lg bg-[#1C1B26] px-3 py-2">
                        <div class="min-w-0">
                            <span class="text-[10px] font-bold uppercase text-[#35D6D0]">{medio.tipo === 'F' ? 'Foto' : 'Video'}</span>
                            <p class="text-xs text-[#F7F5FC]">{medio.nombre}</p>
                            <a href={medio.url} target="_blank" rel="noopener noreferrer" class="block max-w-full truncate text-[11px] text-[#A5A1B3] hover:text-[#35D6D0]">{medio.url}</a>
                        </div>
                        <button type="button" onclick={() => void borrarMedio(medio.id)} disabled={eliminandoId === medio.id} class="text-[11px] font-semibold text-[#FF5597] hover:underline disabled:opacity-50">{eliminandoId === medio.id ? 'Eliminando…' : 'Eliminar'}</button>
                    </li>
                {/each}
            </ul>
        {/if}
    </div>

    {#if cargando}
        <p class="text-[11px] text-[#A5A1B3]" role="status">Cargando información complementaria…</p>
    {/if}
    {#if error}
        <p class="rounded-lg border border-[#FF5597]/40 bg-[#FF5597]/10 px-3 py-2 text-xs text-[#FF5597]" role="alert">{error}</p>
    {/if}
    {#if exito}
        <p class="text-xs text-[#35D6D0]" role="status">{exito}</p>
    {/if}
</section>
