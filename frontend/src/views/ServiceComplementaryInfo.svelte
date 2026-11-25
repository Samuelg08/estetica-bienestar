<script lang="ts">
    import { onMount } from 'svelte';
    import type { InsumoResponse, MultimediaResponse, TipoMultimedia } from '../types/service';
    import {
        actualizarInsumo,
        actualizarMultimedia,
        agregarInsumo,
        agregarMultimedia,
        eliminarInsumo,
        eliminarMultimedia,
        listarInsumos,
        listarMultimedia,
        reordenarMultimedia
    } from '../services/service';
    import {
        EXTENSIONES_MULTIMEDIA,
        MAX_INSUMOS,
        MAX_MULTIMEDIA,
        claveNombre,
        claveUrl,
        esUrlHttpSegura,
        extensionDeUrl
    } from '../lib/multimedia';

    let { servicioId, accessToken } = $props<{ servicioId: string; accessToken: string }>();

    const CLASE_INPUT = 'w-full px-3 py-2 bg-[#20202B] border border-[#34313F] rounded-xl text-xs text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF]';
    const CLASE_BOTON = 'motion-btn px-3 py-2 rounded-xl text-xs font-bold cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed';
    const CLASE_PRIMARIO = `${CLASE_BOTON} bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC]`;
    const CLASE_SECUNDARIO = `${CLASE_BOTON} border border-[#34313F] text-[#A5A1B3] hover:text-[#F7F5FC]`;
    const CLASE_PELIGRO = `${CLASE_BOTON} border border-[#FF5597]/50 text-[#FF5597] hover:bg-[#FF5597]/15`;
    const CLASE_FILA = 'flex flex-wrap items-center justify-between gap-2 px-3 py-2 rounded-xl bg-[#20202B] border border-[#34313F]';

    let insumos = $state<InsumoResponse[]>([]);
    let medios = $state<MultimediaResponse[]>([]);
    let nombreInsumo = $state('');
    let nombreMedio = $state('');
    let urlMedio = $state('');
    let tipoMedio = $state<TipoMultimedia>('F');
    let cargando = $state(true);
    let guardando = $state(false);
    let ocupadoId = $state<string | null>(null);
    let confirmandoEliminarId = $state<string | null>(null);
    let editandoInsumoId = $state<string | null>(null);
    let nombreInsumoEditado = $state('');
    let editandoMedioId = $state<string | null>(null);
    let medioEditado = $state<{ nombre: string; url: string; tipo: TipoMultimedia }>({ nombre: '', url: '', tipo: 'F' });
    let vistaPreviaFallida = $state(false);
    let error = $state<string | null>(null);
    let exito = $state<string | null>(null);

    let urlPrevia = $derived(esUrlHttpSegura(urlMedio) && extensionDeUrl(urlMedio) !== null ? urlMedio.trim() : null);

    onMount(() => {
        void cargarContenido();
    });

    function limpiarMensajes(): void {
        error = null;
        exito = null;
    }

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

    function validarNombreInsumo(nombre: string, excluirId: string | null): string | null {
        if (!nombre) return 'El nombre del insumo es obligatorio.';
        if (nombre.length < 3 || nombre.length > 30) return 'El nombre del insumo debe tener entre 3 y 30 caracteres.';
        if (!/\p{L}/u.test(nombre)) return 'El nombre del insumo debe contener letras.';
        if (insumos.some((item) => item.id !== excluirId && claveNombre(item.nombre) === claveNombre(nombre))) {
            return 'Este insumo ya está agregado al servicio.';
        }
        return null;
    }

    function validarMedio(nombre: string, url: string, tipo: TipoMultimedia, excluirId: string | null): string | null {
        if (!nombre) return 'El nombre del recurso es obligatorio.';
        if (nombre.length < 3 || nombre.length > 50) return 'El nombre debe tener entre 3 y 50 caracteres.';
        if (!/\p{L}/u.test(nombre)) return 'El nombre debe contener letras.';
        if (!url) return 'La URL es obligatoria.';
        if (!esUrlHttpSegura(url)) return 'La URL debe comenzar con https:// (los enlaces http:// se bloquean en el navegador).';
        const extension = extensionDeUrl(url);
        if (!extension || !EXTENSIONES_MULTIMEDIA[tipo].includes(extension)) {
            return tipo === 'F'
                ? 'La URL de la foto debe terminar en .jpg, .jpeg, .png o .webp.'
                : 'La URL del video debe terminar en .mp4, .webm, .ogg, .ogv, .m4v o .mov.';
        }
        if (medios.some((item) => item.id !== excluirId && claveUrl(item.url) === claveUrl(url))) {
            return 'Esta URL ya está agregada al servicio (se ignoran mayúsculas del dominio y parámetros como ?v=1).';
        }
        return null;
    }

    async function guardarInsumo(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        limpiarMensajes();
        const nombre = nombreInsumo.trim().replace(/\s+/g, ' ');
        if (insumos.length >= MAX_INSUMOS) {
            error = `Un servicio puede tener máximo ${MAX_INSUMOS} insumos.`;
            return;
        }
        const problema = validarNombreInsumo(nombre, null);
        if (problema) {
            error = problema;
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

    function editarInsumo(insumo: InsumoResponse): void {
        limpiarMensajes();
        confirmandoEliminarId = null;
        editandoInsumoId = insumo.id;
        nombreInsumoEditado = insumo.nombre;
    }

    async function guardarEdicionInsumo(id: string): Promise<void> {
        limpiarMensajes();
        const nombre = nombreInsumoEditado.trim().replace(/\s+/g, ' ');
        const problema = validarNombreInsumo(nombre, id);
        if (problema) {
            error = problema;
            return;
        }
        ocupadoId = id;
        try {
            const actualizado = await actualizarInsumo(servicioId, id, { nombre }, accessToken);
            insumos = insumos.map((item) => (item.id === id ? actualizado : item)).sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'));
            editandoInsumoId = null;
            exito = 'Insumo actualizado.';
        } catch (err) {
            error = err instanceof Error ? err.message : 'No se pudo actualizar el insumo.';
        } finally {
            ocupadoId = null;
        }
    }

    async function guardarMedio(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        limpiarMensajes();
        const nombre = nombreMedio.trim().replace(/\s+/g, ' ');
        const url = urlMedio.trim();
        if (medios.length >= MAX_MULTIMEDIA) {
            error = `Un servicio puede tener máximo ${MAX_MULTIMEDIA} fotos o videos.`;
            return;
        }
        const problema = validarMedio(nombre, url, tipoMedio, null);
        if (problema) {
            error = problema;
            return;
        }
        guardando = true;
        try {
            const creado = await agregarMultimedia(servicioId, { nombre, url, tipo: tipoMedio }, accessToken);
            medios = [...medios, creado];
            nombreMedio = '';
            urlMedio = '';
            vistaPreviaFallida = false;
            exito = 'Enlace multimedia agregado.';
        } catch (err) {
            error = err instanceof Error ? err.message : 'No se pudo guardar el enlace.';
        } finally {
            guardando = false;
        }
    }

    function editarMedio(medio: MultimediaResponse): void {
        limpiarMensajes();
        confirmandoEliminarId = null;
        editandoMedioId = medio.id;
        medioEditado = { nombre: medio.nombre, url: medio.url, tipo: medio.tipo };
    }

    async function guardarEdicionMedio(id: string): Promise<void> {
        limpiarMensajes();
        const nombre = medioEditado.nombre.trim().replace(/\s+/g, ' ');
        const url = medioEditado.url.trim();
        const problema = validarMedio(nombre, url, medioEditado.tipo, id);
        if (problema) {
            error = problema;
            return;
        }
        ocupadoId = id;
        try {
            const actualizado = await actualizarMultimedia(servicioId, id, { nombre, url, tipo: medioEditado.tipo }, accessToken);
            medios = medios.map((item) => (item.id === id ? actualizado : item));
            editandoMedioId = null;
            exito = 'Recurso actualizado.';
        } catch (err) {
            error = err instanceof Error ? err.message : 'No se pudo actualizar el recurso.';
        } finally {
            ocupadoId = null;
        }
    }

    async function moverMedio(indice: number, desplazamiento: -1 | 1): Promise<void> {
        const destino = indice + desplazamiento;
        if (destino < 0 || destino >= medios.length) return;
        limpiarMensajes();
        const nuevoOrden = [...medios];
        [nuevoOrden[indice], nuevoOrden[destino]] = [nuevoOrden[destino], nuevoOrden[indice]];
        const anterior = medios;
        medios = nuevoOrden;
        ocupadoId = nuevoOrden[destino].id;
        try {
            medios = await reordenarMultimedia(servicioId, nuevoOrden.map((item) => item.id), accessToken);
            exito = 'Orden actualizado. El primero se muestra como portada.';
        } catch (err) {
            medios = anterior;
            error = err instanceof Error ? err.message : 'No se pudo cambiar el orden.';
        } finally {
            ocupadoId = null;
        }
    }

    async function confirmarEliminacion(id: string, accion: () => Promise<void>, actualizar: () => void): Promise<void> {
        limpiarMensajes();
        if (confirmandoEliminarId !== id) {
            confirmandoEliminarId = id;
            return;
        }
        confirmandoEliminarId = null;
        ocupadoId = id;
        try {
            await accion();
            actualizar();
            exito = 'Elemento eliminado.';
        } catch (err) {
            error = err instanceof Error ? err.message : 'No se pudo eliminar el elemento.';
        } finally {
            ocupadoId = null;
        }
    }
</script>

<section class="mt-5 border-t border-[#34313F] pt-5 space-y-6" aria-label="Insumos y contenido multimedia">
    <div>
        <h4 class="text-sm font-bold text-[#F7F5FC]">Insumos utilizados <span class="text-[11px] font-semibold text-[#A5A1B3]">({insumos.length}/{MAX_INSUMOS})</span></h4>
        <p class="text-[11px] text-[#A5A1B3] mt-1">Registra productos, insumos o equipos usados en este servicio.</p>
        <form onsubmit={guardarInsumo} class="mt-3 flex flex-col sm:flex-row gap-2" novalidate>
            <label class="sr-only" for={`insumo-${servicioId}`}>Nombre del insumo</label>
            <input id={`insumo-${servicioId}`} bind:value={nombreInsumo} maxlength="30" placeholder="Ej. Aceite esencial" class={CLASE_INPUT} />
            <button type="submit" disabled={guardando || insumos.length >= MAX_INSUMOS} class={CLASE_PRIMARIO}>Agregar insumo</button>
        </form>
        {#if !cargando && insumos.length === 0}
            <p class="text-[11px] text-[#A5A1B3] mt-3">Aún no hay insumos registrados.</p>
        {:else}
            <ul class="mt-3 space-y-2">
                {#each insumos as insumo (insumo.id)}
                    <li class={CLASE_FILA}>
                        {#if editandoInsumoId === insumo.id}
                            <label class="sr-only" for={`editar-insumo-${insumo.id}`}>Nuevo nombre del insumo</label>
                            <input id={`editar-insumo-${insumo.id}`} bind:value={nombreInsumoEditado} maxlength="30" class={`${CLASE_INPUT} flex-1 min-w-[140px]`} />
                            <div class="flex gap-2">
                                <button type="button" onclick={() => void guardarEdicionInsumo(insumo.id)} disabled={ocupadoId === insumo.id} class={CLASE_PRIMARIO}>Guardar</button>
                                <button type="button" onclick={() => (editandoInsumoId = null)} class={CLASE_SECUNDARIO}>Cancelar</button>
                            </div>
                        {:else}
                            <span class="text-xs text-[#F7F5FC]">{insumo.nombre}</span>
                            <div class="flex flex-wrap gap-2 items-center">
                                {#if confirmandoEliminarId === insumo.id}
                                    <span class="text-[11px] text-[#FF5597]">¿Eliminar este insumo?</span>
                                    <button type="button" onclick={() => void confirmarEliminacion(insumo.id, () => eliminarInsumo(servicioId, insumo.id, accessToken), () => { insumos = insumos.filter((item) => item.id !== insumo.id); })} disabled={ocupadoId === insumo.id} class={CLASE_PELIGRO}>Sí, eliminar</button>
                                    <button type="button" onclick={() => (confirmandoEliminarId = null)} class={CLASE_SECUNDARIO}>No</button>
                                {:else}
                                    <button type="button" onclick={() => editarInsumo(insumo)} class={CLASE_SECUNDARIO}>Editar</button>
                                    <button type="button" onclick={() => void confirmarEliminacion(insumo.id, () => eliminarInsumo(servicioId, insumo.id, accessToken), () => { insumos = insumos.filter((item) => item.id !== insumo.id); })} disabled={ocupadoId === insumo.id} class={CLASE_PELIGRO}>{ocupadoId === insumo.id ? 'Eliminando…' : 'Eliminar'}</button>
                                {/if}
                            </div>
                        {/if}
                    </li>
                {/each}
            </ul>
        {/if}
    </div>

    <div>
        <h4 class="text-sm font-bold text-[#F7F5FC]">Fotos y videos por URL <span class="text-[11px] font-semibold text-[#A5A1B3]">({medios.length}/{MAX_MULTIMEDIA})</span></h4>
        <p class="text-[11px] text-[#A5A1B3] mt-1">Pega un enlace público <strong>https://</strong> a la foto (.jpg, .png, .webp) o video (.mp4, .webm, .ogg, .m4v, .mov). El primero de la lista es la portada; usa ↑ ↓ para cambiar el orden.</p>
        <form onsubmit={guardarMedio} class="mt-3 grid grid-cols-1 sm:grid-cols-2 gap-2" novalidate>
            <label class="sr-only" for={`medio-nombre-${servicioId}`}>Nombre del contenido</label>
            <input id={`medio-nombre-${servicioId}`} bind:value={nombreMedio} maxlength="50" placeholder="Nombre o descripción" class={CLASE_INPUT} />
            <label class="sr-only" for={`medio-tipo-${servicioId}`}>Tipo de contenido</label>
            <select id={`medio-tipo-${servicioId}`} bind:value={tipoMedio} class={`${CLASE_INPUT} cursor-pointer`}>
                <option value="F">Foto</option>
                <option value="V">Video</option>
            </select>
            <label class="sr-only" for={`medio-url-${servicioId}`}>URL de foto o video</label>
            <input id={`medio-url-${servicioId}`} bind:value={urlMedio} oninput={() => (vistaPreviaFallida = false)} type="url" maxlength="500" placeholder="https://ejemplo.com/foto.jpg" class={CLASE_INPUT} />
            <button type="submit" disabled={guardando || medios.length >= MAX_MULTIMEDIA} class={CLASE_PRIMARIO}>Agregar enlace</button>
        </form>
        {#if urlPrevia}
            <div class="mt-3 p-3 rounded-xl bg-[#20202B] border border-[#34313F]">
                <p class="text-[10px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-2">Vista previa</p>
                {#if tipoMedio === 'F'}
                    <img src={urlPrevia} alt="Vista previa del enlace" class="max-h-32 rounded-lg" onerror={() => (vistaPreviaFallida = true)} onload={() => (vistaPreviaFallida = false)} />
                {:else}
                    <video src={urlPrevia} class="max-h-32 rounded-lg" muted preload="metadata" onerror={() => (vistaPreviaFallida = true)} onloadedmetadata={() => (vistaPreviaFallida = false)}></video>
                {/if}
                {#if vistaPreviaFallida}
                    <p class="text-[11px] text-[#FF5597] mt-2" role="alert">No pudimos cargar este enlace. Verifica que sea un archivo público de {tipoMedio === 'F' ? 'imagen' : 'video'} y no una página web.</p>
                {/if}
            </div>
        {/if}
        {#if !cargando && medios.length === 0}
            <p class="text-[11px] text-[#A5A1B3] mt-3">Aún no hay fotos o videos asociados.</p>
        {:else}
            <ul class="mt-3 space-y-2">
                {#each medios as medio, indice (medio.id)}
                    <li class={CLASE_FILA}>
                        {#if editandoMedioId === medio.id}
                            <div class="grid grid-cols-1 sm:grid-cols-3 gap-2 w-full">
                                <label class="sr-only" for={`editar-medio-nombre-${medio.id}`}>Nombre</label>
                                <input id={`editar-medio-nombre-${medio.id}`} bind:value={medioEditado.nombre} maxlength="50" class={CLASE_INPUT} />
                                <label class="sr-only" for={`editar-medio-tipo-${medio.id}`}>Tipo</label>
                                <select id={`editar-medio-tipo-${medio.id}`} bind:value={medioEditado.tipo} class={`${CLASE_INPUT} cursor-pointer`}>
                                    <option value="F">Foto</option>
                                    <option value="V">Video</option>
                                </select>
                                <label class="sr-only" for={`editar-medio-url-${medio.id}`}>URL</label>
                                <input id={`editar-medio-url-${medio.id}`} bind:value={medioEditado.url} maxlength="500" class={CLASE_INPUT} />
                            </div>
                            <div class="flex gap-2">
                                <button type="button" onclick={() => void guardarEdicionMedio(medio.id)} disabled={ocupadoId === medio.id} class={CLASE_PRIMARIO}>Guardar</button>
                                <button type="button" onclick={() => (editandoMedioId = null)} class={CLASE_SECUNDARIO}>Cancelar</button>
                            </div>
                        {:else}
                            <div class="min-w-0 flex-1">
                                <span class="text-[10px] font-bold uppercase text-[#35D6D0]">{indice === 0 ? 'Portada · ' : ''}{medio.tipo === 'F' ? 'Foto' : 'Video'}</span>
                                <p class="text-xs text-[#F7F5FC]">{medio.nombre}</p>
                                <a href={medio.url} target="_blank" rel="noopener noreferrer" class="text-[11px] text-[#A5A1B3] hover:text-[#8060FF] break-all">{medio.url}</a>
                            </div>
                            <div class="flex flex-wrap gap-2 items-center">
                                <button type="button" onclick={() => void moverMedio(indice, -1)} disabled={indice === 0 || ocupadoId !== null} aria-label={`Subir ${medio.nombre}`} class={CLASE_SECUNDARIO}>↑</button>
                                <button type="button" onclick={() => void moverMedio(indice, 1)} disabled={indice === medios.length - 1 || ocupadoId !== null} aria-label={`Bajar ${medio.nombre}`} class={CLASE_SECUNDARIO}>↓</button>
                                {#if confirmandoEliminarId === medio.id}
                                    <span class="text-[11px] text-[#FF5597]">¿Eliminar?</span>
                                    <button type="button" onclick={() => void confirmarEliminacion(medio.id, () => eliminarMultimedia(servicioId, medio.id, accessToken), () => { medios = medios.filter((item) => item.id !== medio.id); })} disabled={ocupadoId === medio.id} class={CLASE_PELIGRO}>Sí, eliminar</button>
                                    <button type="button" onclick={() => (confirmandoEliminarId = null)} class={CLASE_SECUNDARIO}>No</button>
                                {:else}
                                    <button type="button" onclick={() => editarMedio(medio)} class={CLASE_SECUNDARIO}>Editar</button>
                                    <button type="button" onclick={() => void confirmarEliminacion(medio.id, () => eliminarMultimedia(servicioId, medio.id, accessToken), () => { medios = medios.filter((item) => item.id !== medio.id); })} disabled={ocupadoId === medio.id} class={CLASE_PELIGRO}>Eliminar</button>
                                {/if}
                            </div>
                        {/if}
                    </li>
                {/each}
            </ul>
        {/if}
    </div>

    {#if cargando}
        <p class="text-[11px] text-[#A5A1B3]" role="status">Cargando información complementaria…</p>
    {/if}
    {#if error}
        <p class="text-xs p-3 rounded-xl border border-[#FF5597]/60 bg-[#20202B] text-[#FF5597]" role="alert">{error}</p>
    {/if}
    {#if exito}
        <p class="text-xs p-3 rounded-xl border border-[#35D6D0]/60 bg-[#20202B] text-[#35D6D0]" role="status">{exito}</p>
    {/if}
</section>
