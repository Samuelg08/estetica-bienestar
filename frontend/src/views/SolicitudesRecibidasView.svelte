<script lang="ts">
  import { onMount } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import {
    aceptarSolicitud,
    completarSolicitud,
    obtenerFechasDisponiblesContrapropuesta,
    obtenerSlotsContrapropuesta,
    obtenerSolicitudesRecibidas,
    obtenerSolicitudRecibida,
    proponerHorario,
    rechazarSolicitud
  } from '../services/solicitud-proveedor';
  import { cancelarSolicitud } from '../services/solicitud';
  import type { SlotHorario, SolicitudProveedorResponse } from '../types/solicitud';
  import { transicionEntradaVista, transicionSuave, transicionTarjetaEscalonada } from '../lib/motion';

  let { accessToken } = $props<{ accessToken: string }>();

  let solicitudes = $state<SolicitudProveedorResponse[]>([]);
  let detalle = $state<SolicitudProveedorResponse | null>(null);
  let cargando = $state(true);
  let cargandoDetalle = $state(false);
  let error = $state<string | null>(null);
  let errorAccion = $state<string | null>(null);
  let errorPropuesta = $state<string | null>(null);
  let motivoRechazo = $state('');
  let fechaDiaPropuesta = $state('');
  let mesCalendario = $state('');
  let fechasDisponiblesPropuesta = $state<string[]>([]);
  let horaPropuesta = $state('');
  let slotsContrapropuesta = $state<SlotHorario[]>([]);
  let cargandoFechasPropuesta = $state(false);
  let cargandoSlotsPropuesta = $state(false);
  let idConsultaFechas = 0;
  let idConsultaSlots = 0;
  let notaContrapropuesta = $state('');
  let guardando = $state(false);
  let mensajeExito = $state<string | null>(null);
  const SOLICITUDES_POR_PAGINA = 10;
  let filtroEstado = $state('');
  let paginaActual = $state(1);
  let solicitudesFiltradas = $derived(filtroEstado ? solicitudes.filter((solicitud) => solicitud.estado === filtroEstado) : solicitudes);
  let totalPaginasRecibidas = $derived(Math.max(1, Math.ceil(solicitudesFiltradas.length / SOLICITUDES_POR_PAGINA)));
  let solicitudesPagina = $derived(solicitudesFiltradas.slice(
    (Math.min(paginaActual, totalPaginasRecibidas) - 1) * SOLICITUDES_POR_PAGINA,
    Math.min(paginaActual, totalPaginasRecibidas) * SOLICITUDES_POR_PAGINA
  ));

  type CeldaCalendario = { fecha: string; dia: number; disponible: boolean; seleccionada: boolean };
  const etiquetasDias = ['L', 'M', 'X', 'J', 'V', 'S', 'D'];
  const celdasCalendario = $derived.by((): Array<CeldaCalendario | null> => {
    const [anioTexto, mesTexto] = mesCalendario.split('-');
    const anio = Number(anioTexto);
    const mes = Number(mesTexto);
    if (!anio || !mes) return [];
    const cantidadDias = new Date(Date.UTC(anio, mes, 0)).getUTCDate();
    const primerDia = (new Date(Date.UTC(anio, mes - 1, 1)).getUTCDay() + 6) % 7;
    const celdas: Array<CeldaCalendario | null> = Array.from({ length: primerDia }, () => null);
    for (let dia = 1; dia <= cantidadDias; dia += 1) {
      const fecha = `${anioTexto}-${mesTexto}-${String(dia).padStart(2, '0')}`;
      celdas.push({
        fecha,
        dia,
        disponible: fechasDisponiblesPropuesta.includes(fecha),
        seleccionada: fechaDiaPropuesta === fecha
      });
    }
    return celdas;
  });

  let dialogoCancelarAbierto = $state(false);
  let motivoCancelacion = $state('');
  let errorMotivo = $state<string | null>(null);
  let cancelando = $state(false);
  let errorAccionCancelar = $state<string | null>(null);

  let dialogoCompletarAbierto = $state(false);
  let completando = $state(false);
  let errorAccionCompletar = $state<string | null>(null);

  const admiteCancelacion = $derived(detalle !== null && detalle.estado === 'Aceptada');
  const admiteFinalizacion = $derived(detalle !== null && detalle.estado === 'Aceptada');
  const propuestaValida = $derived(
    detalle?.estado === 'Pendiente'
    && Boolean(fechaDiaPropuesta)
    && Boolean(horaPropuesta)
    && !cargandoFechasPropuesta
    && !cargandoSlotsPropuesta
    && fechasDisponiblesPropuesta.includes(fechaDiaPropuesta)
    && slotsContrapropuesta.some((slot) => slot.horaInicio === horaPropuesta)
    && `${fechaDiaPropuesta}T${horaPropuesta}` !== detalle.fechaHoraInicio.slice(0, 16)
  );

  const formatoFechaHora = new Intl.DateTimeFormat('es-CO', {
    dateStyle: 'medium',
    timeStyle: 'short',
    timeZone: 'America/Bogota'
  });
  const formatoPrecio = new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0
  });

  function fechaHora(valor: string | null | undefined): string {
    if (!valor) {
      return '';
    }
    const fecha = new Date(/(?:Z|[+-]\d{2}:\d{2})$/.test(valor) ? valor : `${valor}-05:00`);
    if (Number.isNaN(fecha.getTime())) {
      return valor;
    }
    return formatoFechaHora.format(fecha);
  }

  function fechaActualBogota(): string {
    const partes = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'America/Bogota',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    }).formatToParts(new Date());
    const anio = partes.find((parte) => parte.type === 'year')?.value;
    const mes = partes.find((parte) => parte.type === 'month')?.value;
    const dia = partes.find((parte) => parte.type === 'day')?.value;
    return anio && mes && dia ? `${anio}-${mes}-${dia}` : '';
  }

  function etiquetaMesCalendario(): string {
    const [anio, mes] = mesCalendario.split('-').map(Number);
    if (!anio || !mes) return '';
    return new Intl.DateTimeFormat('es-CO', {
      month: 'long',
      year: 'numeric',
      timeZone: 'America/Bogota'
    }).format(new Date(Date.UTC(anio, mes - 1, 15, 17)));
  }

  function cambiarMesCalendario(cambio: number): void {
    const [anio, mes] = mesCalendario.split('-').map(Number);
    if (!anio || !mes) return;
    const siguienteMes = new Date(Date.UTC(anio, mes - 1 + cambio, 1));
    mesCalendario = `${siguienteMes.getUTCFullYear()}-${String(siguienteMes.getUTCMonth() + 1).padStart(2, '0')}`;
    fechaDiaPropuesta = '';
    fechasDisponiblesPropuesta = [];
    horaPropuesta = '';
    slotsContrapropuesta = [];
    cargandoSlotsPropuesta = false;
    idConsultaSlots += 1;
    void cargarFechasDisponiblesContrapropuesta();
  }

  async function cargarFechasDisponiblesContrapropuesta(): Promise<void> {
    if (!detalle || !mesCalendario || detalle.estado !== 'Pendiente') return;
    const solicitudId = detalle.id;
    const mesConsultado = mesCalendario;
    const consultaActual = ++idConsultaFechas;
    ++idConsultaSlots;
    cargandoSlotsPropuesta = false;
    horaPropuesta = '';
    slotsContrapropuesta = [];
    const [anio, mes] = mesConsultado.split('-').map(Number);
    const desde = `${mesConsultado}-01`;
    const hasta = `${mesConsultado}-${String(new Date(Date.UTC(anio, mes, 0)).getUTCDate()).padStart(2, '0')}`;
    cargandoFechasPropuesta = true;
    errorPropuesta = null;
    try {
      const fechas = await obtenerFechasDisponiblesContrapropuesta(solicitudId, desde, hasta, accessToken);
      if (consultaActual !== idConsultaFechas || detalle?.id !== solicitudId || mesCalendario !== mesConsultado) return;
      fechasDisponiblesPropuesta = fechas;
      const fechaPreferida = fechas.includes(fechaDiaPropuesta) ? fechaDiaPropuesta : fechas[0] ?? '';
      fechaDiaPropuesta = fechaPreferida;
      if (fechaPreferida) {
        await cargarSlotsContrapropuesta();
      } else {
        horaPropuesta = '';
        slotsContrapropuesta = [];
      }
    } catch (e) {
      if (consultaActual === idConsultaFechas && detalle?.id === solicitudId && mesCalendario === mesConsultado) {
        fechasDisponiblesPropuesta = [];
        fechaDiaPropuesta = '';
        slotsContrapropuesta = [];
        errorPropuesta = e instanceof Error ? e.message : 'No se pudieron consultar las fechas disponibles.';
      }
    } finally {
      if (consultaActual === idConsultaFechas) cargandoFechasPropuesta = false;
    }
  }

  function seleccionarFechaPropuesta(fecha: string): void {
    if (!fechasDisponiblesPropuesta.includes(fecha)) return;
    fechaDiaPropuesta = fecha;
    void cargarSlotsContrapropuesta();
  }

  async function cargarSlotsContrapropuesta(): Promise<void> {
    const consultaActual = ++idConsultaSlots;
    horaPropuesta = '';
    slotsContrapropuesta = [];
    errorPropuesta = null;
    errorAccion = null;
    cargandoSlotsPropuesta = false;
    if (!detalle || !fechaDiaPropuesta || detalle.estado !== 'Pendiente') return;
    if (fechaDiaPropuesta < fechaActualBogota()) {
      errorPropuesta = 'Selecciona una fecha de hoy en adelante.';
      return;
    }
    const solicitudId = detalle.id;
    const fechaConsultada = fechaDiaPropuesta;
    cargandoSlotsPropuesta = true;
    try {
      const slots = await obtenerSlotsContrapropuesta(solicitudId, fechaConsultada, accessToken);
      if (consultaActual === idConsultaSlots && detalle?.id === solicitudId && fechaDiaPropuesta === fechaConsultada) {
        slotsContrapropuesta = slots;
      }
    } catch (e) {
      if (consultaActual === idConsultaSlots && detalle?.id === solicitudId && fechaDiaPropuesta === fechaConsultada) {
        errorPropuesta = e instanceof Error ? e.message : 'No se pudieron consultar los bloques disponibles.';
      }
    } finally {
      if (consultaActual === idConsultaSlots) cargandoSlotsPropuesta = false;
    }
  }

  function claseEstado(estado: string): string {
    const normalizado = estado.toLowerCase();
    if (normalizado.startsWith('rechaz') || normalizado.startsWith('cancel')) {
      return 'text-[#FF5597] border-[#FF5597]/50';
    }
    if (normalizado.startsWith('acept') || normalizado.startsWith('complet')) {
      return 'text-[#35D6D0] border-[#35D6D0]/50';
    }
    return 'text-[#8060FF] border-[#8060FF]/50';
  }

  async function cargarSolicitudes(): Promise<void> {
    cargando = true;
    error = null;
    try {
      solicitudes = await obtenerSolicitudesRecibidas(accessToken);
    } catch (e) {
      error = e instanceof Error ? e.message : 'No se pudo conectar con el servidor.';
    } finally {
      cargando = false;
    }
  }

  async function actualizarTodo(): Promise<void> {
    await cargarSolicitudes();
    if (detalle) await abrirDetalle(detalle.id);
  }

  async function abrirDetalle(id: string): Promise<void> {
    cargandoDetalle = true;
    error = null;
    mensajeExito = null;
    try {
      detalle = await obtenerSolicitudRecibida(id, accessToken);
      motivoRechazo = '';
      fechaDiaPropuesta = detalle.fechaHoraInicio.slice(0, 10);
      if (fechaDiaPropuesta < fechaActualBogota()) fechaDiaPropuesta = fechaActualBogota();
      mesCalendario = fechaDiaPropuesta.slice(0, 7);
      fechasDisponiblesPropuesta = [];
      horaPropuesta = '';
      slotsContrapropuesta = [];
      errorPropuesta = null;
      errorAccion = null;
      notaContrapropuesta = '';
      if (detalle.estado === 'Pendiente' || detalle.estado === 'Sugerida') await cargarFechasDisponiblesContrapropuesta();
    } catch (e) {
      detalle = null;
      error = e instanceof Error ? e.message : 'No se pudo conectar con el servidor.';
    } finally {
      cargandoDetalle = false;
    }
  }

  async function ejecutarRespuesta(
    accion: 'aceptar' | 'rechazar' | 'proponer'
  ): Promise<void> {
    if (!detalle || guardando) return;
    if (accion === 'rechazar' && !motivoRechazo.trim()) {
      errorAccion = 'El motivo de rechazo es obligatorio.';
      return;
    }
    if (accion === 'proponer' && !propuestaValida) {
      errorAccion = 'Selecciona una fecha y un horario disponible diferente del solicitado.';
      return;
    }
    const solicitudId = detalle.id;
    guardando = true;
    errorAccion = null;
    mensajeExito = null;
    let confirmacion = '';
    try {
      if (accion === 'aceptar') {
        await aceptarSolicitud(detalle.id, accessToken);
        confirmacion = 'Aceptaste la solicitud.';
      } else if (accion === 'rechazar') {
        await rechazarSolicitud(detalle.id, accessToken, motivoRechazo);
        confirmacion = 'Rechazaste la solicitud.';
      } else {
        await proponerHorario(solicitudId, accessToken, `${fechaDiaPropuesta}T${horaPropuesta}`, notaContrapropuesta);
        confirmacion = 'Enviaste una contrapropuesta de horario.';
      }
      detalle = await obtenerSolicitudRecibida(solicitudId, accessToken);
      solicitudes = await obtenerSolicitudesRecibidas(accessToken);
      mensajeExito = confirmacion;
    } catch (e) {
      errorAccion = e instanceof Error ? e.message : 'No se pudo actualizar la solicitud.';
    } finally {
      guardando = false;
    }
  }

  function abrirModalCancelar(): void {
    motivoCancelacion = '';
    errorMotivo = null;
    errorAccionCancelar = null;
    dialogoCancelarAbierto = true;
  }

  function cerrarModalCancelar(): void {
    if (cancelando) {
      return;
    }
    dialogoCancelarAbierto = false;
    motivoCancelacion = '';
    errorMotivo = null;
    errorAccionCancelar = null;
  }

  function manejarTeclaModal(event: KeyboardEvent): void {
    if (event.key === 'Escape' && dialogoCancelarAbierto && !cancelando) {
      cerrarModalCancelar();
    }
    if (event.key === 'Escape' && dialogoCompletarAbierto && !completando) {
      cerrarModalCompletar();
    }
  }

  function abrirModalCompletar(): void {
    errorAccionCompletar = null;
    dialogoCompletarAbierto = true;
  }

  function cerrarModalCompletar(): void {
    if (completando) {
      return;
    }
    dialogoCompletarAbierto = false;
    errorAccionCompletar = null;
  }

  async function ejecutarFinalizacion(): Promise<void> {
    if (!detalle || completando) {
      return;
    }

    errorAccionCompletar = null;
    mensajeExito = null;
    completando = true;

    try {
      const resp = await completarSolicitud(detalle.id, accessToken);

      solicitudes = solicitudes.map((item) =>
        item.id === resp.id
          ? {
              ...item,
              estado: resp.estado,
              fechaCompletada: resp.fechaCompletada,
              fechaUltimaActualizacion: resp.fechaUltimaActualizacion
            }
          : item
      );

      if (detalle && detalle.id === resp.id) {
        detalle = {
          ...detalle,
          estado: resp.estado,
          fechaCompletada: resp.fechaCompletada,
          fechaUltimaActualizacion: resp.fechaUltimaActualizacion
        };
      }

      mensajeExito = 'La reserva fue marcada como completada exitosamente.';
      dialogoCompletarAbierto = false;
    } catch (err) {
      errorAccionCompletar = err instanceof Error ? err.message : 'No fue posible marcar la reserva como completada.';
    } finally {
      completando = false;
    }
  }

  async function ejecutarCancelacion(): Promise<void> {
    if (!detalle || cancelando) {
      return;
    }

    const motivoNormalizado = motivoCancelacion.trim();
    if (motivoNormalizado.length === 0) {
      errorMotivo = 'El motivo de cancelación es obligatorio';
      return;
    }

    if (motivoNormalizado.length > 255) {
      errorMotivo = 'El motivo de cancelación no puede superar los 255 caracteres';
      return;
    }

    errorMotivo = null;
    errorAccionCancelar = null;
    cancelando = true;

    try {
      const resp = await cancelarSolicitud(detalle.id, { motivo: motivoNormalizado }, accessToken);

      solicitudes = solicitudes.map((item) =>
        item.id === resp.id
          ? {
              ...item,
              estado: resp.estado,
              motivoCierre: resp.motivoCancelacion,
              motivoCancelacion: resp.motivoCancelacion,
              canceladoPor: resp.canceladoPor,
              fechaCancelacion: resp.fechaCancelacion,
              fechaUltimaActualizacion: resp.fechaUltimaActualizacion
            }
          : item
      );

      if (detalle && detalle.id === resp.id) {
        detalle = {
          ...detalle,
          estado: resp.estado,
          motivoCierre: resp.motivoCancelacion,
          motivoCancelacion: resp.motivoCancelacion,
          canceladoPor: resp.canceladoPor,
          fechaCancelacion: resp.fechaCancelacion,
          fechaUltimaActualizacion: resp.fechaUltimaActualizacion
        };
      }

      mensajeExito = 'La reserva fue cancelada exitosamente.';
      dialogoCancelarAbierto = false;
    } catch (err) {
      errorAccionCancelar = err instanceof Error ? err.message : 'No fue posible cancelar la reserva.';
    } finally {
      cancelando = false;
    }
  }

  onMount(cargarSolicitudes);
</script>

<svelte:window onkeydown={manejarTeclaModal} />

<section class="max-w-7xl mx-auto" in:fly={transicionEntradaVista()}>
  <div class="mb-6 flex flex-wrap items-end justify-between gap-3">
    <div>
      <h1 class="text-xl font-bold text-[#F7F5FC]">Solicitudes recibidas</h1>
      <p class="text-sm text-[#A5A1B3]">Solicitudes de servicio dirigidas a tu cuenta.</p>
    </div>
    <button
      type="button"
      onclick={actualizarTodo}
      class="motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60 cursor-pointer"
    >
      Actualizar
    </button>
  </div>

  {#if error}
    <div
      role="alert"
      class="mb-4 rounded-xl border border-[#FF5597]/50 bg-[#1C1B26] px-4 py-3 text-sm text-[#FF5597]"
      transition:fade={transicionSuave()}
    >
      {error}
    </div>
  {/if}

  {#if mensajeExito}
    <div
      role="status"
      class="mb-4 rounded-xl border border-[#35D6D0]/50 bg-[#1C1B26] px-4 py-3 text-sm text-[#35D6D0]"
      transition:fade={transicionSuave()}
    >
      {mensajeExito}
    </div>
  {/if}

  <div class="flex flex-wrap items-end gap-3 mb-4">
    <div>
      <label for="filtro-estado-recibidas" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Estado</label>
      <select id="filtro-estado-recibidas" bind:value={filtroEstado} onchange={() => (paginaActual = 1)} class="px-3 py-2 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] cursor-pointer">
        <option value="">Todas ({solicitudes.length})</option>
        {#each ['Pendiente', 'Sugerida', 'Aceptada', 'Completada', 'Rechazada', 'Cancelada'] as estado (estado)}
          <option value={estado}>{estado} ({solicitudes.filter((solicitud) => solicitud.estado === estado).length})</option>
        {/each}
      </select>
    </div>
    {#if totalPaginasRecibidas > 1}
      <nav class="flex items-center gap-2 ml-auto" aria-label="Páginas de solicitudes">
        <button type="button" onclick={() => (paginaActual = Math.max(1, paginaActual - 1))} disabled={paginaActual <= 1} class="motion-btn px-3 py-2 rounded-xl border border-[#34313F] text-xs font-bold text-[#A5A1B3] hover:text-[#F7F5FC] disabled:opacity-50 cursor-pointer">← Anterior</button>
        <span class="text-xs text-[#A5A1B3]">Página {Math.min(paginaActual, totalPaginasRecibidas)} de {totalPaginasRecibidas}</span>
        <button type="button" onclick={() => (paginaActual = Math.min(totalPaginasRecibidas, paginaActual + 1))} disabled={paginaActual >= totalPaginasRecibidas} class="motion-btn px-3 py-2 rounded-xl border border-[#34313F] text-xs font-bold text-[#A5A1B3] hover:text-[#F7F5FC] disabled:opacity-50 cursor-pointer">Siguiente →</button>
      </nav>
    {/if}
  </div>

  {#if cargando}
    <p class="text-sm text-[#A5A1B3]" aria-live="polite">Cargando solicitudes...</p>
  {:else if solicitudesFiltradas.length === 0}
    <div class="rounded-2xl border border-[#34313F] bg-[#1C1B26] px-6 py-10 text-center text-sm text-[#A5A1B3]">
      Aún no has recibido solicitudes.
    </div>
  {:else}
    <div class="grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
      <ul class="grid gap-3 content-start">
        {#each solicitudesPagina as solicitud, indice (solicitud.id)}
          <li in:fly={transicionTarjetaEscalonada(indice)}>
            <button
              type="button"
              onclick={() => abrirDetalle(solicitud.id)}
              aria-pressed={detalle?.id === solicitud.id}
              class={`motion-btn w-full text-left rounded-2xl border px-4 py-3 cursor-pointer bg-[#1C1B26] hover:bg-[#20202B] ${
                detalle?.id === solicitud.id ? 'border-[#8060FF]' : 'border-[#34313F] hover:border-[#8060FF]/60'
              }`}
            >
              <div class="flex items-start justify-between gap-3">
                <span class="font-bold text-[#F7F5FC]">{solicitud.servicioNombre}</span>
                {#if solicitud.clienteNombre}<span class="block text-xs text-[#A5A1B3]">Cliente: {solicitud.clienteNombre}</span>{/if}
                <span
                  class={`text-[11px] font-bold uppercase tracking-wider px-2.5 py-1 rounded-full border bg-[#20202B] ${claseEstado(solicitud.estado)}`}
                >
                  {solicitud.estado}
                </span>
              </div>
              <p class="mt-1 text-xs text-[#A5A1B3]">{fechaHora(solicitud.fechaHoraInicio)} · {solicitud.barrio}</p>
            </button>
          </li>
        {/each}
      </ul>

      <div class="rounded-2xl border border-[#34313F] bg-[#1C1B26] p-5 content-start" aria-live="polite">
        {#if cargandoDetalle}
          <p class="text-sm text-[#A5A1B3]">Cargando detalle...</p>
        {:else if detalle}
          {#key detalle.id}
            <div in:fade={transicionSuave()} class="grid gap-4">
              <div class="flex items-start justify-between gap-3">
                <h3 class="text-lg font-bold text-[#F7F5FC]">{detalle.servicioNombre}</h3>
                <span
                  class={`text-[11px] font-bold uppercase tracking-wider px-2.5 py-1 rounded-full border bg-[#20202B] ${claseEstado(detalle.estado)}`}
                >
                  {detalle.estado}
                </span>
              </div>

              <dl class="grid gap-3 sm:grid-cols-2 text-sm">
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Cliente</dt>
                  <dd class="text-[#F7F5FC]">{detalle.clienteNombre ?? 'Cliente'}</dd>
                </div>
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Teléfono del cliente</dt>
                  <dd class="text-[#F7F5FC]">{detalle.clienteTelefono ?? 'Se muestra cuando aceptes la solicitud'}</dd>
                </div>
                {#if detalle.observacionesCierre}
                  <div class="sm:col-span-2">
                    <dt class="text-xs text-[#A5A1B3]">Tu nota de cierre</dt>
                    <dd class="text-[#F7F5FC]">{detalle.observacionesCierre}</dd>
                  </div>
                {/if}
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Precio conservado</dt>
                  <dd class="text-[#F7F5FC]">{formatoPrecio.format(detalle.servicioPrecio)}</dd>
                </div>
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Duración conservada</dt>
                  <dd class="text-[#F7F5FC]">{detalle.servicioDuracionMinutos} min</dd>
                </div>
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Inicio</dt>
                  <dd class="text-[#F7F5FC]">{fechaHora(detalle.fechaHoraInicio)}</dd>
                </div>
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Fin</dt>
                  <dd class="text-[#F7F5FC]">{fechaHora(detalle.fechaHoraFin)}</dd>
                </div>
                {#if detalle.fechaContrapropuestaInicio}
                  <div class="sm:col-span-2">
                    <dt class="text-xs text-[#A5A1B3]">Horario propuesto</dt>
                    <dd class="text-[#35D6D0]">
                      {fechaHora(detalle.fechaContrapropuestaInicio)}
                      {#if detalle.fechaContrapropuestaFin}
                        · Fin: {fechaHora(detalle.fechaContrapropuestaFin)}
                      {/if}
                    </dd>
                  </div>
                {/if}
                {#if detalle.notaContrapropuesta}
                  <div class="sm:col-span-2">
                    <dt class="text-xs text-[#A5A1B3]">Nota de la propuesta</dt>
                    <dd class="text-[#F7F5FC]">{detalle.notaContrapropuesta}</dd>
                  </div>
                {/if}
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Dirección de atención</dt>
                  <dd class="text-[#F7F5FC]">{detalle.direccionAtencion}</dd>
                </div>
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Barrio o sector</dt>
                  <dd class="text-[#F7F5FC]">{detalle.barrio}</dd>
                </div>
                {#if detalle.informacionComplementaria}
                  <div class="sm:col-span-2">
                    <dt class="text-xs text-[#A5A1B3]">Información complementaria</dt>
                    <dd class="text-[#F7F5FC]">{detalle.informacionComplementaria}</dd>
                  </div>
                {/if}
                {#if detalle.observaciones}
                  <div class="sm:col-span-2">
                    <dt class="text-xs text-[#A5A1B3]">Observaciones</dt>
                    <dd class="text-[#F7F5FC]">{detalle.observaciones}</dd>
                  </div>
                {/if}
                {#if detalle.estado === 'Cancelada'}
                  <div class="sm:col-span-2">
                    <dt class="text-xs text-[#A5A1B3]">Motivo de cancelación</dt>
                    <dd class="text-[#FF5597]">{detalle.motivoCancelacion || detalle.motivoCierre}</dd>
                  </div>
                  {#if detalle.canceladoPor}
                    <div>
                      <dt class="text-xs text-[#A5A1B3]">Cancelado por</dt>
                      <dd class="text-[#F7F5FC]">{detalle.canceladoPor}</dd>
                    </div>
                  {/if}
                  {#if detalle.fechaCancelacion}
                    <div>
                      <dt class="text-xs text-[#A5A1B3]">Fecha de cancelación</dt>
                      <dd class="text-[#F7F5FC]">{fechaHora(detalle.fechaCancelacion)}</dd>
                    </div>
                  {/if}
                {:else if detalle.motivoCierre}
                  <div class="sm:col-span-2">
                    <dt class="text-xs text-[#A5A1B3]">Motivo</dt>
                    <dd class="text-[#FF5597]">{detalle.motivoCierre}</dd>
                  </div>
                {/if}
                {#if detalle.estado === 'Completada' && detalle.fechaCompletada}
                  <div>
                    <dt class="text-xs text-[#A5A1B3]">Fecha de finalización</dt>
                    <dd class="text-[#35D6D0]">{fechaHora(detalle.fechaCompletada)}</dd>
                  </div>
                {/if}
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Fecha de creación</dt>
                  <dd class="text-[#F7F5FC]">{fechaHora(detalle.fechaCreacion)}</dd>
                </div>
                <div>
                  <dt class="text-xs text-[#A5A1B3]">Última actualización</dt>
                  <dd class="text-[#F7F5FC]">{fechaHora(detalle.fechaUltimaActualizacion)}</dd>
                </div>
              </dl>
              {#if detalle.estado === 'Pendiente' || detalle.estado === 'Sugerida'}
                <div class="grid gap-3 border-t border-[#34313F] pt-4">
                  <h4 class="text-sm font-bold text-[#F7F5FC]">{detalle.estado === 'Sugerida' ? 'Ajustar el horario que propusiste' : 'Responder solicitud'}</h4>
                  {#if errorAccion}
                    <div role="alert" class="rounded-xl border border-[#FF5597]/50 bg-[#20202B] px-3 py-2 text-sm text-[#FF5597]">
                      {errorAccion}
                    </div>
                  {/if}
                  {#if detalle.estado === 'Pendiente'}
                  <button
                    type="button"
                    onclick={() => ejecutarRespuesta('aceptar')}
                    disabled={guardando}
                    class="motion-btn rounded-xl bg-[#8060FF] px-4 py-2.5 text-sm font-bold text-white hover:brightness-110 disabled:cursor-wait disabled:opacity-60"
                  >
                    Aceptar horario solicitado
                  </button>
                  <label class="grid gap-1.5 text-xs font-bold uppercase tracking-wider text-[#A5A1B3]">
                    Motivo para rechazar *
                    <textarea
                      bind:value={motivoRechazo}
                      required
                      aria-required="true"
                      aria-describedby="ayuda-motivo-rechazo"
                      maxlength="255"
                      rows="2"
                      class="rounded-xl border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm font-normal normal-case tracking-normal text-[#F7F5FC]"
                      placeholder="Explica brevemente el motivo"
                    ></textarea>
                  </label>
                  <p id="ayuda-motivo-rechazo" class="text-xs text-[#A5A1B3]" aria-live="polite">
                    {motivoRechazo.trim() ? 'Máximo 255 caracteres.' : 'El motivo de rechazo es obligatorio.'}
                  </p>
                  <button
                    type="button"
                    onclick={() => ejecutarRespuesta('rechazar')}
                    disabled={guardando || !motivoRechazo.trim()}
                    class="motion-btn rounded-xl border border-[#FF5597]/60 px-4 py-2.5 text-sm font-bold text-[#FF5597] hover:bg-[#FF5597]/10 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    Rechazar solicitud
                  </button>
                  {:else}
                    <p class="text-xs text-[#A5A1B3]">Mientras el cliente no responda puedes cambiar la fecha u hora que le propusiste. La propuesta vence cuando llega su hora.</p>
                  {/if}
                  <h5 class="text-xs font-bold uppercase tracking-wider text-[#A5A1B3]">
                    Proponer otro horario
                  </h5>
                  <section class="grid gap-3 rounded-xl border border-[#34313F] bg-[#1C1B26] p-3" aria-label="Calendario de fechas disponibles para la contrapropuesta">
                    <div class="flex items-center justify-between gap-3">
                      <button
                        type="button"
                        aria-label="Mes anterior"
                        onclick={() => cambiarMesCalendario(-1)}
                        disabled={mesCalendario <= fechaActualBogota().slice(0, 7) || cargandoFechasPropuesta}
                        class="rounded-lg border border-[#34313F] px-3 py-2 text-sm text-[#F7F5FC] hover:border-[#8060FF] disabled:cursor-not-allowed disabled:opacity-40"
                      >
                        ‹
                      </button>
                      <h5 class="text-sm font-bold capitalize text-[#F7F5FC]" aria-live="polite">{etiquetaMesCalendario()}</h5>
                      <button
                        type="button"
                        aria-label="Mes siguiente"
                        onclick={() => cambiarMesCalendario(1)}
                        disabled={cargandoFechasPropuesta}
                        class="rounded-lg border border-[#34313F] px-3 py-2 text-sm text-[#F7F5FC] hover:border-[#8060FF] disabled:cursor-wait disabled:opacity-40"
                      >
                        ›
                      </button>
                    </div>
                    <div class="grid grid-cols-7 gap-1 text-center text-xs font-bold text-[#A5A1B3]" aria-hidden="true">
                      {#each etiquetasDias as etiqueta (etiqueta)}
                        <span class="py-1">{etiqueta}</span>
                      {/each}
                    </div>
                    <div class="grid grid-cols-7 gap-1" role="group" aria-label="Días del mes">
                      {#each celdasCalendario as celda, indice (`${mesCalendario}-${indice}`)}
                        {#if celda}
                          <button
                            type="button"
                            aria-label={`${celda.dia} ${etiquetaMesCalendario()}${celda.disponible ? ', con horarios disponibles' : ', sin horarios disponibles'}`}
                            aria-pressed={celda.seleccionada}
                            title={celda.disponible ? 'Hay horarios disponibles' : 'No hay horarios disponibles'}
                            disabled={!celda.disponible || cargandoFechasPropuesta}
                            onclick={() => seleccionarFechaPropuesta(celda.fecha)}
                            class={`aspect-square rounded-lg border text-sm transition-colors ${celda.seleccionada ? 'border-[#35D6D0] bg-[#35D6D0]/15 font-bold text-[#35D6D0]' : celda.disponible ? 'border-[#34313F] bg-[#20202B] text-[#F7F5FC] hover:border-[#8060FF]' : 'cursor-not-allowed border-transparent text-[#6E6A7A] opacity-45'}`}
                          >
                            {celda.dia}
                          </button>
                        {:else}
                          <span aria-hidden="true" class="aspect-square"></span>
                        {/if}
                      {/each}
                    </div>
                    {#if cargandoFechasPropuesta}
                      <p class="text-xs text-[#A5A1B3]" aria-live="polite">Buscando días con horarios disponibles...</p>
                    {:else if !errorPropuesta && fechasDisponiblesPropuesta.length === 0}
                      <p class="text-xs text-[#A5A1B3]" aria-live="polite">No hay fechas disponibles este mes. Prueba con otro mes.</p>
                    {/if}
                  </section>
                  <p class="text-xs text-[#A5A1B3]">
                    Los días habilitados tienen al menos un bloque de 30 minutos disponible y respetan el horario del proveedor, sus bloqueos, las reservas aceptadas, el margen entre servicios y la duración guardada de esta solicitud.
                  </p>
                  {#if errorPropuesta}
                    <div role="alert" class="rounded-xl border border-[#FF5597]/50 bg-[#20202B] px-3 py-2 text-sm text-[#FF5597]">
                      {errorPropuesta}
                    </div>
                  {:else if cargandoSlotsPropuesta}
                    <p class="text-sm text-[#A5A1B3]" aria-live="polite">Consultando horarios disponibles...</p>
                  {:else if !fechaDiaPropuesta}
                    <p class="text-sm text-[#A5A1B3]" aria-live="polite">Selecciona un día habilitado en el calendario para consultar los bloques.</p>
                  {:else if slotsContrapropuesta.length === 0}
                    <p class="text-sm text-[#A5A1B3]" aria-live="polite">No hay bloques disponibles en esta fecha. Elige otro día habilitado.</p>
                  {/if}
                  {#if !cargandoSlotsPropuesta && !errorPropuesta && slotsContrapropuesta.length > 0}
                    <div class="grid grid-cols-2 gap-2 sm:grid-cols-3" aria-label="Bloques disponibles">
                      {#each slotsContrapropuesta as slot (slot.horaInicio)}
                        <button
                          type="button"
                          aria-pressed={horaPropuesta === slot.horaInicio}
                          onclick={() => { horaPropuesta = slot.horaInicio; }}
                          class={`rounded-xl border px-3 py-2 text-sm font-semibold transition-colors ${horaPropuesta === slot.horaInicio ? 'border-[#35D6D0] bg-[#35D6D0]/15 text-[#35D6D0]' : 'border-[#34313F] bg-[#20202B] text-[#F7F5FC] hover:border-[#8060FF]'}`}
                        >
                          {slot.horaInicio} – {slot.horaFin}
                        </button>
                      {/each}
                    </div>
                  {/if}
                  <label class="grid gap-1.5 text-xs font-bold uppercase tracking-wider text-[#A5A1B3]">
                    Nota para el cliente (opcional)
                    <textarea
                      bind:value={notaContrapropuesta}
                      maxlength="255"
                      rows="2"
                      class="rounded-xl border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm font-normal normal-case tracking-normal text-[#F7F5FC]"
                      placeholder="Agrega un detalle sobre el horario propuesto"
                    ></textarea>
                  </label>
                  <button
                    type="button"
                    onclick={() => ejecutarRespuesta('proponer')}
                    disabled={guardando || !propuestaValida}
                    class="motion-btn rounded-xl border border-[#35D6D0]/60 px-4 py-2.5 text-sm font-bold text-[#35D6D0] hover:bg-[#35D6D0]/10 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    Enviar propuesta
                  </button>
                </div>
              {/if}
              {#if admiteFinalizacion || admiteCancelacion}
                <div class="mt-4 pt-3 border-t border-[#34313F] grid gap-3 sm:grid-cols-2">
                  {#if admiteFinalizacion}
                    <button
                      type="button"
                      onclick={abrirModalCompletar}
                      class="motion-btn w-full py-2 px-3 rounded-xl border border-[#35D6D0] text-[#35D6D0] hover:bg-[#35D6D0]/10 text-xs font-bold uppercase tracking-wider cursor-pointer"
                    >
                      Marcar como completada
                    </button>
                  {/if}
                  {#if admiteCancelacion}
                    <button
                      type="button"
                      onclick={abrirModalCancelar}
                      class="motion-btn w-full py-2 px-3 rounded-xl border border-[#FF5597] text-[#FF5597] hover:bg-[#FF5597]/10 text-xs font-bold uppercase tracking-wider cursor-pointer"
                    >
                      Cancelar reserva
                    </button>
                  {/if}
                </div>
              {/if}
            </div>
          {/key}
        {:else}
          <p class="text-sm text-[#A5A1B3]">Selecciona una solicitud para ver su detalle.</p>
        {/if}
      </div>
    </div>
  {/if}

  {#if dialogoCancelarAbierto && detalle}
    <div
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs"
      transition:fade={transicionSuave()}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="titulo-dialogo-cancelar-proveedor"
        class="w-full max-w-md p-6 rounded-2xl border border-[#34313F] bg-[#1C1B26] shadow-xl text-left"
        in:fly={transicionEntradaVista()}
      >
        <div class="flex items-start justify-between gap-3 mb-4">
          <div>
            <h3 id="titulo-dialogo-cancelar-proveedor" class="text-base font-bold text-[#F7F5FC]">
              Cancelar reserva
            </h3>
            <p class="text-xs text-[#A5A1B3] mt-1">
              {detalle.servicioNombre} · {fechaHora(detalle.fechaHoraInicio)}
            </p>
          </div>
          <button
            type="button"
            onclick={cerrarModalCancelar}
            disabled={cancelando}
            aria-label="Cerrar diálogo"
            class="motion-btn text-[#A5A1B3] hover:text-[#F7F5FC] text-sm p-1 cursor-pointer disabled:opacity-40"
          >
            ✕
          </button>
        </div>

        {#if errorAccionCancelar}
          <div role="alert" class="p-3 mb-4 rounded-xl border border-[#FF5597] text-xs text-[#FF5597] bg-[#20202B]">
            {errorAccionCancelar}
          </div>
        {/if}

        <form onsubmit={(e) => { e.preventDefault(); void ejecutarCancelacion(); }}>
          <div class="mb-4">
            <label for="motivo-cancelacion-proveedor" class="block text-xs font-semibold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
              Motivo de cancelación <span class="text-[#FF5597]">*</span>
            </label>
            <textarea
              id="motivo-cancelacion-proveedor"
              bind:value={motivoCancelacion}
              disabled={cancelando}
              rows="3"
              maxlength="255"
              aria-required="true"
              aria-invalid={errorMotivo !== null}
              aria-describedby="desc-motivo-prov {errorMotivo ? 'error-motivo-prov' : ''}"
              placeholder="Indica el motivo por el cual cancelas esta reserva..."
              class="w-full px-3 py-2 rounded-xl border border-[#34313F] bg-[#20202B] text-sm text-[#F7F5FC] focus:border-[#8060FF] outline-none resize-none disabled:opacity-50"
            ></textarea>
            <div class="flex items-center justify-between mt-1 text-xs text-[#A5A1B3]">
              <span id="desc-motivo-prov">Obligatorio, máximo 255 caracteres</span>
              <span>{motivoCancelacion.length} / 255</span>
            </div>
            {#if errorMotivo}
              <p id="error-motivo-prov" role="alert" class="mt-1.5 text-xs text-[#FF5597]">
                {errorMotivo}
              </p>
            {/if}
          </div>

          <div class="flex items-center justify-end gap-3 pt-2 border-t border-[#34313F]">
            <button
              type="button"
              onclick={cerrarModalCancelar}
              disabled={cancelando}
              class="motion-btn px-4 py-2 rounded-xl border border-[#34313F] bg-[#20202B] text-xs font-bold text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer disabled:opacity-40"
            >
              Volver
            </button>
            <button
              type="submit"
              disabled={cancelando}
              class="motion-btn px-4 py-2 rounded-xl bg-[#FF5597] text-white text-xs font-bold uppercase tracking-wider hover:bg-[#FF5597]/90 cursor-pointer disabled:opacity-50 flex items-center gap-2"
            >
              {#if cancelando}
                <span>Cancelando...</span>
              {:else}
                <span>Confirmar cancelación</span>
              {/if}
            </button>
          </div>
        </form>
      </div>
    </div>
  {/if}

  {#if dialogoCompletarAbierto && detalle}
    <div
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs"
      transition:fade={transicionSuave()}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="titulo-dialogo-completar-proveedor"
        class="w-full max-w-md p-6 rounded-2xl border border-[#34313F] bg-[#1C1B26] shadow-xl text-left"
        in:fly={transicionEntradaVista()}
      >
        <div class="flex items-start justify-between gap-3 mb-4">
          <div>
            <h3 id="titulo-dialogo-completar-proveedor" class="text-base font-bold text-[#F7F5FC]">
              Confirmar finalización del servicio
            </h3>
            <p class="text-xs text-[#A5A1B3] mt-1">
              {detalle.servicioNombre} · {fechaHora(detalle.fechaHoraInicio)} – {fechaHora(detalle.fechaHoraFin)}
            </p>
            <p class="text-xs text-[#A5A1B3] mt-0.5">
              {detalle.direccionAtencion} · {detalle.barrio}
            </p>
          </div>
          <button
            type="button"
            onclick={cerrarModalCompletar}
            disabled={completando}
            aria-label="Cerrar diálogo"
            class="motion-btn text-[#A5A1B3] hover:text-[#F7F5FC] text-sm p-1 cursor-pointer disabled:opacity-40"
          >
            ✕
          </button>
        </div>

        {#if errorAccionCompletar}
          <div role="alert" class="p-3 mb-4 rounded-xl border border-[#FF5597] text-xs text-[#FF5597] bg-[#20202B]">
            {errorAccionCompletar}
          </div>
        {/if}

        <p class="text-sm text-[#A5A1B3] mb-5 leading-relaxed">
          ¿Confirmas que el servicio ya fue prestado? Esta acción cambiará el estado de la reserva a
          <strong class="text-[#35D6D0]">Completada</strong> y no se puede deshacer.
        </p>

        <div class="flex items-center justify-end gap-3 pt-2 border-t border-[#34313F]">
          <button
            type="button"
            onclick={cerrarModalCompletar}
            disabled={completando}
            class="motion-btn px-4 py-2 rounded-xl border border-[#34313F] bg-[#20202B] text-xs font-bold text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer disabled:opacity-40"
          >
            Volver
          </button>
          <button
            type="button"
            onclick={ejecutarFinalizacion}
            disabled={completando}
            class="motion-btn px-4 py-2 rounded-xl bg-[#35D6D0] text-[#101017] text-xs font-bold uppercase tracking-wider hover:brightness-110 cursor-pointer disabled:opacity-50 flex items-center gap-2"
          >
            {#if completando}
              <span>Guardando...</span>
            {:else}
              <span>Confirmar finalización</span>
            {/if}
          </button>
        </div>
      </div>
    </div>
  {/if}
</section>
