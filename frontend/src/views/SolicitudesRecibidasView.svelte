<script lang="ts">
  import { onMount } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import {
    aceptarSolicitud,
    completarSolicitud,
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
  let horaPropuesta = $state('');
  let slotsContrapropuesta = $state<SlotHorario[]>([]);
  let cargandoSlotsPropuesta = $state(false);
  let idConsultaSlots = 0;
  let notaContrapropuesta = $state('');
  let guardando = $state(false);
  let mensajeExito = $state<string | null>(null);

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

  async function cargarSlotsContrapropuesta(): Promise<void> {
    if (!detalle || !fechaDiaPropuesta || detalle.estado !== 'Pendiente') return;
    const solicitudId = detalle.id;
    const fechaConsultada = fechaDiaPropuesta;
    const consultaActual = ++idConsultaSlots;
    horaPropuesta = '';
    slotsContrapropuesta = [];
    errorPropuesta = null;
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

  async function abrirDetalle(id: string): Promise<void> {
    cargandoDetalle = true;
    error = null;
    mensajeExito = null;
    try {
      detalle = await obtenerSolicitudRecibida(id, accessToken);
      motivoRechazo = '';
      fechaDiaPropuesta = detalle.fechaHoraInicio.slice(0, 10);
      if (fechaDiaPropuesta < fechaActualBogota()) fechaDiaPropuesta = fechaActualBogota();
      horaPropuesta = '';
      slotsContrapropuesta = [];
      errorPropuesta = null;
      errorAccion = null;
      notaContrapropuesta = '';
      if (detalle.estado === 'Pendiente') await cargarSlotsContrapropuesta();
    } catch (e) {
      error = e instanceof Error ? e.message : 'No se pudo conectar con el servidor.';
    } finally {
      cargandoDetalle = false;
    }
  }

  async function ejecutarRespuesta(
    accion: 'aceptar' | 'rechazar' | 'proponer'
  ): Promise<void> {
    if (!detalle) return;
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
      <h2 class="text-xl font-bold text-[#F7F5FC]">Solicitudes recibidas</h2>
      <p class="text-sm text-[#A5A1B3]">Solicitudes de servicio dirigidas a tu cuenta.</p>
    </div>
    <button
      type="button"
      onclick={cargarSolicitudes}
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

  {#if cargando}
    <p class="text-sm text-[#A5A1B3]" aria-live="polite">Cargando solicitudes...</p>
  {:else if solicitudes.length === 0}
    <div class="rounded-2xl border border-[#34313F] bg-[#1C1B26] px-6 py-10 text-center text-sm text-[#A5A1B3]">
      Aún no has recibido solicitudes.
    </div>
  {:else}
    <div class="grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,1fr)]">
      <ul class="grid gap-3 content-start">
        {#each solicitudes as solicitud, indice (solicitud.id)}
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
              {#if detalle.estado === 'Pendiente'}
                <div class="grid gap-3 border-t border-[#34313F] pt-4">
                  <h4 class="text-sm font-bold text-[#F7F5FC]">Responder solicitud</h4>
                  {#if errorAccion}
                    <div role="alert" class="rounded-xl border border-[#FF5597]/50 bg-[#20202B] px-3 py-2 text-sm text-[#FF5597]">
                      {errorAccion}
                    </div>
                  {/if}
                  <button
                    type="button"
                    onclick={() => ejecutarRespuesta('aceptar')}
                    disabled={guardando}
                    class="motion-btn rounded-xl bg-[#8060FF] px-4 py-2.5 text-sm font-bold text-white hover:brightness-110 disabled:cursor-wait disabled:opacity-60"
                  >
                    Aceptar horario solicitado
                  </button>
                  <label class="grid gap-1.5 text-xs font-bold uppercase tracking-wider text-[#A5A1B3]">
                    Motivo para rechazar
                    <textarea
                      bind:value={motivoRechazo}
                      maxlength="255"
                      rows="2"
                      class="rounded-xl border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm font-normal normal-case tracking-normal text-[#F7F5FC]"
                      placeholder="Explica brevemente el motivo"
                    ></textarea>
                  </label>
                  <button
                    type="button"
                    onclick={() => ejecutarRespuesta('rechazar')}
                    disabled={guardando || !motivoRechazo.trim()}
                    class="motion-btn rounded-xl border border-[#FF5597]/60 px-4 py-2.5 text-sm font-bold text-[#FF5597] hover:bg-[#FF5597]/10 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    Rechazar solicitud
                  </button>
                  <label class="grid gap-1.5 text-xs font-bold uppercase tracking-wider text-[#A5A1B3]">
                    Proponer otro horario
                    <input
                      type="date"
                      min={fechaActualBogota()}
                      bind:value={fechaDiaPropuesta}
                      onchange={cargarSlotsContrapropuesta}
                      class="rounded-xl border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm font-normal normal-case tracking-normal text-[#F7F5FC]"
                    />
                  </label>
                  <p class="text-xs text-[#A5A1B3]">
                    Elige una fecha para consultar bloques de 30 minutos. Los horarios respetan la disponibilidad, la duración conservada del servicio, las reservas aceptadas y el margen de transición.
                  </p>
                  {#if cargandoSlotsPropuesta}
                    <p class="text-sm text-[#A5A1B3]" aria-live="polite">Consultando horarios disponibles...</p>
                  {:else if errorPropuesta}
                    <div role="alert" class="rounded-xl border border-[#FF5597]/50 bg-[#20202B] px-3 py-2 text-sm text-[#FF5597]">
                      {errorPropuesta}
                    </div>
                  {:else if slotsContrapropuesta.length === 0}
                    <p class="text-sm text-[#A5A1B3]" aria-live="polite">No hay bloques disponibles en esta fecha. Prueba otra fecha.</p>
                  {:else}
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
                    disabled={guardando || !horaPropuesta || cargandoSlotsPropuesta}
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
