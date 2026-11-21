<script lang="ts">
    import { onMount } from 'svelte';
    import { fade, fly } from 'svelte/transition';
    import {
        aceptarContrapropuesta,
        obtenerDetalleSolicitud,
        obtenerMisSolicitudes,
        rechazarContrapropuesta
    } from '../services/solicitud';
    import type {
        DireccionOrden,
        EstadoSolicitud,
        OrdenSolicitud,
        PaginaResponse,
        SolicitudServicioResponse
    } from '../types/solicitud';
    import { transicionEntradaVista, transicionPanelLateral, transicionSuave, transicionTarjetaEscalonada } from '../lib/motion';

    let { accessToken } = $props<{ accessToken: string }>();

    const ESTADOS: EstadoSolicitud[] = ['Pendiente', 'Sugerida', 'Contrapropuesta', 'Aceptada', 'Rechazada', 'Cancelada', 'Completada'];
    const TAMANO_PAGINA = 10;

    let pagina = $state<PaginaResponse<SolicitudServicioResponse> | null>(null);
    let paginaActual = $state(0);
    let filtroEstado = $state<EstadoSolicitud | ''>('');
    let orden = $state<OrdenSolicitud>('fechaCreacion');
    let direccion = $state<DireccionOrden>('desc');
    let cargando = $state(true);
    let mensajeError = $state<string | null>(null);

    let detalle = $state<SolicitudServicioResponse | null>(null);
    let cargandoDetalle = $state(false);
    let errorDetalle = $state<string | null>(null);
    let errorRespuesta = $state<string | null>(null);
    let guardandoRespuesta = $state(false);
    let motivoRechazoContrapropuesta = $state('');

    onMount(() => {
        void cargarSolicitudes();
    });

    async function cargarSolicitudes(): Promise<void> {
        cargando = true;
        mensajeError = null;
        try {
            pagina = await obtenerMisSolicitudes(accessToken, {
                estado: filtroEstado === '' ? undefined : filtroEstado,
                pagina: paginaActual,
                tamano: TAMANO_PAGINA,
                orden,
                direccion
            });
        } catch (err) {
            pagina = null;
            mensajeError = err instanceof Error ? err.message : 'No fue posible cargar tus solicitudes.';
        } finally {
            cargando = false;
        }
    }

    function aplicarCriterios(): void {
        if (cargando) {
            return;
        }
        paginaActual = 0;
        void cargarSolicitudes();
    }

    function irAPagina(destino: number): void {
        if (cargando || !pagina || destino < 0 || destino >= pagina.totalPaginas) {
            return;
        }
        paginaActual = destino;
        void cargarSolicitudes();
    }

    async function abrirDetalle(id: string): Promise<void> {
        cargandoDetalle = true;
        errorDetalle = null;
        errorRespuesta = null;
        motivoRechazoContrapropuesta = '';
        detalle = null;
        try {
            detalle = await obtenerDetalleSolicitud(id, accessToken);
        } catch (err) {
            errorDetalle = err instanceof Error ? err.message : 'No fue posible cargar la solicitud.';
        } finally {
            cargandoDetalle = false;
        }
    }

    function cerrarDetalle(): void {
        detalle = null;
        errorDetalle = null;
        errorRespuesta = null;
        cargandoDetalle = false;
    }

    async function responderContrapropuesta(accion: 'aceptar' | 'rechazar'): Promise<void> {
        if (!detalle) return;
        const solicitudId = detalle.id;
        guardandoRespuesta = true;
        errorRespuesta = null;
        try {
            if (accion === 'aceptar') {
                await aceptarContrapropuesta(solicitudId, accessToken);
            } else {
                await rechazarContrapropuesta(solicitudId, accessToken, motivoRechazoContrapropuesta);
            }
            detalle = await obtenerDetalleSolicitud(solicitudId, accessToken);
            await cargarSolicitudes();
        } catch (err) {
            errorRespuesta = err instanceof Error ? err.message : 'No fue posible responder la propuesta.';
        } finally {
            guardandoRespuesta = false;
        }
    }

    const CLASES_ESTADO: Record<string, string> = {
        Pendiente: 'text-[#35D6D0] border-[#35D6D0]',
        Sugerida: 'text-[#35D6D0] border-[#35D6D0]',
        Contrapropuesta: 'text-[#35D6D0] border-[#35D6D0]',
        Aceptada: 'text-[#8060FF] border-[#8060FF]',
        Rechazada: 'text-[#FF5597] border-[#FF5597]',
        Cancelada: 'text-[#FF5597] border-[#FF5597]',
        Completada: 'text-[#8060FF] border-[#8060FF]'
    };

    function claseEstado(estado: string): string {
        return CLASES_ESTADO[estado] || 'text-[#A5A1B3] border-[#34313F]';
    }

    function formatearFecha(valor: string): string {
        const fecha = new Date(valor);
        if (Number.isNaN(fecha.getTime())) {
            return valor;
        }
        return fecha.toLocaleString('es-CO', { dateStyle: 'medium', timeStyle: 'short' });
    }

    function formatearPrecio(valor: number): string {
        return new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 }).format(valor);
    }

    const hayDetalleAbierto = $derived(cargandoDetalle || detalle !== null || errorDetalle !== null);
</script>

<section class="max-w-6xl mx-auto" aria-labelledby="titulo-mis-solicitudes">
    <header class="mb-4">
        <h2 id="titulo-mis-solicitudes" class="text-xl font-bold text-[#F7F5FC]">Mis Solicitudes</h2>
        <p class="text-sm text-[#A5A1B3]">Consulta el estado actual y las fechas principales de tus solicitudes y reservas.</p>
    </header>

    <form
        class="flex flex-wrap items-end gap-3 p-3 mb-4 rounded-xl border border-[#34313F] bg-[#1C1B26]"
        onsubmit={(event: SubmitEvent) => { event.preventDefault(); aplicarCriterios(); }}
    >
        <label class="flex flex-col gap-1 text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">
            Estado
            <select
                bind:value={filtroEstado}
                onchange={aplicarCriterios}
                class="px-3 py-1.5 rounded-lg border border-[#34313F] bg-[#20202B] text-sm normal-case tracking-normal text-[#F7F5FC] focus:border-[#8060FF] outline-none"
            >
                <option value="">Todos</option>
                {#each ESTADOS as estado (estado)}
                    <option value={estado}>{estado}</option>
                {/each}
            </select>
        </label>
        <label class="flex flex-col gap-1 text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">
            Ordenar por
            <select
                bind:value={orden}
                onchange={aplicarCriterios}
                class="px-3 py-1.5 rounded-lg border border-[#34313F] bg-[#20202B] text-sm normal-case tracking-normal text-[#F7F5FC] focus:border-[#8060FF] outline-none"
            >
                <option value="fechaCreacion">Fecha de creación</option>
                <option value="fechaHoraInicio">Fecha del servicio</option>
            </select>
        </label>
        <label class="flex flex-col gap-1 text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">
            Dirección
            <select
                bind:value={direccion}
                onchange={aplicarCriterios}
                class="px-3 py-1.5 rounded-lg border border-[#34313F] bg-[#20202B] text-sm normal-case tracking-normal text-[#F7F5FC] focus:border-[#8060FF] outline-none"
            >
                <option value="desc">Más recientes primero</option>
                <option value="asc">Más antiguas primero</option>
            </select>
        </label>
    </form>

    {#if mensajeError}
        <div role="alert" class="p-3 mb-4 rounded-xl border border-[#FF5597] text-sm text-[#FF5597] bg-[#1C1B26]" transition:fade={transicionSuave()}>
            {mensajeError}
        </div>
    {/if}

    <div class="grid gap-4 {hayDetalleAbierto ? 'lg:grid-cols-[1fr_380px]' : ''}">
        <div>
            {#if cargando}
                <div class="space-y-2" aria-busy="true" aria-label="Cargando solicitudes">
                    {#each [0, 1, 2, 3] as marcador (marcador)}
                        <div class="motion-skeleton h-16 rounded-xl border border-[#34313F]"></div>
                    {/each}
                </div>
            {:else if pagina && pagina.contenido.length === 0}
                <div class="p-8 text-center rounded-xl border border-[#34313F] bg-[#1C1B26] text-sm text-[#A5A1B3]" in:fly={transicionEntradaVista()}>
                    No existen registros para mostrar.
                </div>
            {:else if pagina}
                <ul class="space-y-2">
                    {#each pagina.contenido as solicitud, indice (solicitud.id)}
                        <li in:fly={transicionTarjetaEscalonada(indice)}>
                            <button
                                type="button"
                                onclick={() => abrirDetalle(solicitud.id)}
                                class={`motion-btn w-full text-left grid grid-cols-[1fr_auto] gap-3 items-center p-3 rounded-xl border bg-[#1C1B26] hover:bg-[#20202B] cursor-pointer ${
                                    detalle?.id === solicitud.id ? 'border-[#8060FF]' : 'border-[#34313F]'
                                }`}
                            >
                                <span class="min-w-0">
                                    <span class="block text-sm font-bold text-[#F7F5FC] truncate">{solicitud.servicioNombre}</span>
                                    <span class="block text-xs text-[#A5A1B3]">
                                        Servicio: {formatearFecha(solicitud.fechaHoraInicio)} · Creada: {formatearFecha(solicitud.fechaCreacion)}
                                    </span>
                                </span>
                                <span class={`text-[11px] font-bold uppercase tracking-wider px-2.5 py-1 rounded-lg border ${claseEstado(solicitud.estado)}`}>
                                    {solicitud.estado}
                                </span>
                            </button>
                        </li>
                    {/each}
                </ul>

                <nav class="flex items-center justify-between mt-4 text-xs text-[#A5A1B3]" aria-label="Paginación de solicitudes">
                    <span>
                        Página {pagina.pagina + 1} de {Math.max(pagina.totalPaginas, 1)} · {pagina.totalElementos} registros
                    </span>
                    <span class="flex gap-2">
                        <button
                            type="button"
                            disabled={cargando || pagina.pagina <= 0}
                            onclick={() => irAPagina(pagina ? pagina.pagina - 1 : 0)}
                            class="motion-btn px-3 py-1.5 rounded-lg border border-[#34313F] bg-[#20202B] text-[#F7F5FC] disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
                        >
                            Anterior
                        </button>
                        <button
                            type="button"
                            disabled={cargando || pagina.pagina + 1 >= pagina.totalPaginas}
                            onclick={() => irAPagina(pagina ? pagina.pagina + 1 : 0)}
                            class="motion-btn px-3 py-1.5 rounded-lg border border-[#34313F] bg-[#20202B] text-[#F7F5FC] disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
                        >
                            Siguiente
                        </button>
                    </span>
                </nav>
            {/if}
        </div>

        {#if hayDetalleAbierto}
            <aside
                class="p-4 rounded-xl border border-[#34313F] bg-[#1C1B26] h-fit"
                aria-label="Detalle de la solicitud"
                in:fly={transicionPanelLateral()}
                out:fly={transicionPanelLateral(true)}
            >
                <div class="flex items-center justify-between mb-3">
                    <h3 class="text-sm font-bold uppercase tracking-wider text-[#F7F5FC]">Detalle</h3>
                    <button
                        type="button"
                        onclick={cerrarDetalle}
                        class="motion-btn text-xs px-2.5 py-1 rounded-lg border border-[#34313F] bg-[#20202B] text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer"
                    >
                        Cerrar
                    </button>
                </div>

                {#if cargandoDetalle}
                    <div class="space-y-2" aria-busy="true">
                        <div class="motion-skeleton h-5 rounded"></div>
                        <div class="motion-skeleton h-5 rounded"></div>
                        <div class="motion-skeleton h-5 rounded"></div>
                    </div>
                {:else if errorDetalle}
                    <p role="alert" class="text-sm text-[#FF5597]">{errorDetalle}</p>
                {:else if detalle}
                    <dl class="grid grid-cols-[auto_1fr] gap-x-3 gap-y-2 text-sm">
                        <dt class="text-[#A5A1B3]">Servicio</dt>
                        <dd class="text-[#F7F5FC] font-semibold">{detalle.servicioNombre}</dd>
                        <dt class="text-[#A5A1B3]">Estado</dt>
                        <dd>
                            <span class={`text-[11px] font-bold uppercase tracking-wider px-2.5 py-1 rounded-lg border ${claseEstado(detalle.estado)}`}>
                                {detalle.estado}
                            </span>
                        </dd>
                        {#if detalle.estado === 'Rechazada' && detalle.motivoRechazo}
                            <dt class="text-[#A5A1B3]">Motivo de rechazo</dt>
                            <dd class="text-[#FF5597]">{detalle.motivoRechazo}</dd>
                        {/if}
                        {#if detalle.estado === 'Cancelada' && detalle.motivoCancelacion}
                            <dt class="text-[#A5A1B3]">Motivo de cancelación</dt>
                            <dd class="text-[#FF5597]">{detalle.motivoCancelacion}</dd>
                        {/if}
                        <dt class="text-[#A5A1B3]">Precio</dt>
                        <dd class="text-[#F7F5FC]">{formatearPrecio(detalle.servicioPrecio)}</dd>
                        <dt class="text-[#A5A1B3]">Duración</dt>
                        <dd class="text-[#F7F5FC]">{detalle.servicioDuracionMinutos} min</dd>
                        <dt class="text-[#A5A1B3]">Inicio</dt>
                        <dd class="text-[#F7F5FC]">{formatearFecha(detalle.fechaHoraInicio)}</dd>
                        <dt class="text-[#A5A1B3]">Fin</dt>
                        <dd class="text-[#F7F5FC]">{formatearFecha(detalle.fechaHoraFin)}</dd>
                        {#if detalle.fechaContrapropuestaInicio}
                            <dt class="text-[#A5A1B3]">Horario propuesto</dt>
                            <dd class="text-[#35D6D0]">{formatearFecha(detalle.fechaContrapropuestaInicio)}</dd>
                        {/if}
                        {#if detalle.notaContrapropuesta}
                            <dt class="text-[#A5A1B3]">Nota del proveedor</dt>
                            <dd class="text-[#F7F5FC]">{detalle.notaContrapropuesta}</dd>
                        {/if}
                        <dt class="text-[#A5A1B3]">Dirección</dt>
                        <dd class="text-[#F7F5FC]">{detalle.direccionAtencion}</dd>
                        <dt class="text-[#A5A1B3]">Barrio</dt>
                        <dd class="text-[#F7F5FC]">{detalle.barrio}</dd>
                        {#if detalle.zonasAtencionProveedor && detalle.zonasAtencionProveedor.length > 0}
                            <dt class="text-[#A5A1B3]">Zonas del proveedor</dt>
                            <dd class="text-[#F7F5FC]">{detalle.zonasAtencionProveedor.join(', ')}</dd>
                        {/if}
                        <dt class="text-[#A5A1B3]">Creada</dt>
                        <dd class="text-[#F7F5FC]">{formatearFecha(detalle.fechaCreacion)}</dd>
                        <dt class="text-[#A5A1B3]">Última actualización</dt>
                        <dd class="text-[#F7F5FC]">{formatearFecha(detalle.fechaUltimaActualizacion)}</dd>
                    </dl>
                    {#if detalle.estado === 'Sugerida' || detalle.estado === 'Contrapropuesta'}
                        <div class="grid gap-3 border-t border-[#34313F] pt-4 mt-4">
                            <h4 class="text-sm font-bold text-[#F7F5FC]">Responder contrapropuesta</h4>
                            <button
                                type="button"
                                onclick={() => responderContrapropuesta('aceptar')}
                                disabled={guardandoRespuesta}
                                class="motion-btn rounded-xl bg-[#8060FF] px-4 py-2.5 text-sm font-bold text-white hover:brightness-110 disabled:cursor-wait disabled:opacity-60"
                            >
                                Aceptar horario propuesto
                            </button>
                            <label class="grid gap-1.5 text-xs font-bold uppercase tracking-wider text-[#A5A1B3]">
                                Motivo para rechazar
                                <textarea
                                    bind:value={motivoRechazoContrapropuesta}
                                    maxlength="255"
                                    rows="2"
                                    class="rounded-xl border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm font-normal normal-case tracking-normal text-[#F7F5FC]"
                                    placeholder="Explica brevemente el motivo"
                                ></textarea>
                            </label>
                            <button
                                type="button"
                                onclick={() => responderContrapropuesta('rechazar')}
                                disabled={guardandoRespuesta || !motivoRechazoContrapropuesta.trim()}
                                class="motion-btn rounded-xl border border-[#FF5597]/60 px-4 py-2.5 text-sm font-bold text-[#FF5597] hover:bg-[#FF5597]/10 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                                Rechazar horario propuesto
                            </button>
                            {#if errorRespuesta}
                                <p role="alert" class="text-sm text-[#FF5597]">{errorRespuesta}</p>
                            {/if}
                        </div>
                    {/if}
                {/if}
            </aside>
        {/if}
    </div>
</section>
