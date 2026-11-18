<script lang="ts">
  import { onMount } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import {
    aceptarSolicitud,
    obtenerSolicitudesRecibidas,
    obtenerSolicitudRecibida,
    proponerHorario,
    rechazarSolicitud
  } from '../services/solicitud-proveedor';
  import type { SolicitudProveedorResponse } from '../types/solicitud';
  import { transicionEntradaVista, transicionSuave, transicionTarjetaEscalonada } from '../lib/motion';

  let { accessToken } = $props<{ accessToken: string }>();

  let solicitudes = $state<SolicitudProveedorResponse[]>([]);
  let detalle = $state<SolicitudProveedorResponse | null>(null);
  let cargando = $state(true);
  let cargandoDetalle = $state(false);
  let error = $state<string | null>(null);
  let motivoRechazo = $state('');
  let fechaHoraPropuesta = $state('');
  let guardando = $state(false);

  const formatoFechaHora = new Intl.DateTimeFormat('es-CO', { dateStyle: 'medium', timeStyle: 'short' });
  const formatoPrecio = new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0
  });

  function fechaHora(valor: string): string {
    return formatoFechaHora.format(new Date(valor));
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
    try {
      detalle = await obtenerSolicitudRecibida(id, accessToken);
      motivoRechazo = '';
      fechaHoraPropuesta = '';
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
    error = null;
    try {
      if (accion === 'aceptar') {
        await aceptarSolicitud(detalle.id, accessToken);
      } else if (accion === 'rechazar') {
        await rechazarSolicitud(detalle.id, accessToken, motivoRechazo);
      } else {
        await proponerHorario(solicitudId, accessToken, fechaHoraPropuesta);
      }
      detalle = await obtenerSolicitudRecibida(solicitudId, accessToken);
      solicitudes = await obtenerSolicitudesRecibidas(accessToken);
    } catch (e) {
      error = e instanceof Error ? e.message : 'No se pudo actualizar la solicitud.';
    } finally {
      guardando = false;
    }
  }

  onMount(cargarSolicitudes);
</script>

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
                    <dd class="text-[#35D6D0]">{fechaHora(detalle.fechaContrapropuestaInicio)}</dd>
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
                {#if detalle.motivoCierre}
                  <div class="sm:col-span-2">
                    <dt class="text-xs text-[#A5A1B3]">Motivo</dt>
                    <dd class="text-[#FF5597]">{detalle.motivoCierre}</dd>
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
                      type="datetime-local"
                      bind:value={fechaHoraPropuesta}
                      class="rounded-xl border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm font-normal normal-case tracking-normal text-[#F7F5FC]"
                    />
                  </label>
                  <button
                    type="button"
                    onclick={() => ejecutarRespuesta('proponer')}
                    disabled={guardando || !fechaHoraPropuesta}
                    class="motion-btn rounded-xl border border-[#35D6D0]/60 px-4 py-2.5 text-sm font-bold text-[#35D6D0] hover:bg-[#35D6D0]/10 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    Enviar propuesta
                  </button>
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
</section>
