<script lang="ts">
  import { onMount } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import { completarSolicitud, obtenerAgendaProveedor } from '../services/solicitud-proveedor';
  import { cancelarSolicitud } from '../services/solicitud';
  import { fechaDesdeBackend } from '../lib/fecha';
  import type { PaginaAgendaProveedor, SolicitudProveedorResponse } from '../types/solicitud';
  import { transicionEntradaVista, transicionSuave } from '../lib/motion';

  interface Props { accessToken: string }
  let { accessToken }: Props = $props();
  function hoyBogota(): string {
    const partes = new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Bogota', year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(new Date());
    const valor = (tipo: string) => partes.find((parte) => parte.type === tipo)?.value ?? '';
    return `${valor('year')}-${valor('month')}-${valor('day')}`;
  }

  const formatoPrecio = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });
  let pagina = $state(0);
  let incluirPasadas = $state(false);
  let desde = $state(hoyBogota());
  let hasta = $state('');
  let datos = $state<PaginaAgendaProveedor | null>(null);
  let error = $state<string | null>(null);
  let mensajeExito = $state<string | null>(null);
  let cargando = $state(false);

  let reservaACompletar = $state<SolicitudProveedorResponse | null>(null);
  let completando = $state(false);
  let errorCompletar = $state<string | null>(null);
  let reservaACancelar = $state<SolicitudProveedorResponse | null>(null);
  let motivoCancelacion = $state('');
  let cancelando = $state(false);
  let errorCancelar = $state<string | null>(null);

  async function cargar(): Promise<void> {
    if (desde && hasta && desde > hasta) {
      datos = null;
      error = 'La fecha "Desde" no puede ser posterior a "Hasta".';
      return;
    }
    cargando = true;
    error = null;
    try {
      const resultado = await obtenerAgendaProveedor(accessToken, pagina, desde, hasta);
      if (resultado.contenido.length === 0 && pagina > 0) {
        pagina -= 1;
        cargando = false;
        await cargar();
        return;
      }
      datos = resultado;
    } catch (cause) {
      datos = null;
      error = cause instanceof Error ? cause.message : 'No se pudo consultar la agenda.';
    } finally {
      cargando = false;
    }
  }

  function irAHoy(): void {
    incluirPasadas = false;
    desde = hoyBogota();
    hasta = hoyBogota();
    aplicarRango();
  }

  function limpiarFiltros(): void {
    desde = incluirPasadas ? '' : hoyBogota();
    hasta = '';
    aplicarRango();
  }

  function alternarPasadas(): void {
    desde = incluirPasadas ? '' : hoyBogota();
    aplicarRango();
  }

  function yaInicio(reserva: SolicitudProveedorResponse): boolean {
    return fechaDesdeBackend(reserva.fechaHoraInicio).getTime() <= Date.now();
  }

  function abrirModalCancelar(reserva: SolicitudProveedorResponse): void {
    reservaACancelar = reserva;
    motivoCancelacion = '';
    errorCancelar = null;
  }

  async function confirmarCancelacion(): Promise<void> {
    if (!reservaACancelar || cancelando) return;
    const motivo = motivoCancelacion.trim();
    if (!motivo) {
      errorCancelar = 'Escribe el motivo de la cancelación.';
      return;
    }
    if (motivo.length > 255) {
      errorCancelar = 'El motivo no puede superar los 255 caracteres.';
      return;
    }
    cancelando = true;
    errorCancelar = null;
    mensajeExito = null;
    try {
      await cancelarSolicitud(reservaACancelar.id, { motivo }, accessToken);
      reservaACancelar = null;
      mensajeExito = 'La reserva fue cancelada y el cliente verá el motivo.';
      await cargar();
    } catch (cause) {
      errorCancelar = cause instanceof Error ? cause.message : 'No fue posible cancelar la reserva.';
    } finally {
      cancelando = false;
    }
  }

  function fechaHora(valor: string): string {
    return new Intl.DateTimeFormat('es-CO', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'America/Bogota' })
      .format(new Date(`${valor}${valor.endsWith('Z') ? '' : '-05:00'}`));
  }

  function finReserva(reserva: SolicitudProveedorResponse): string {
    const inicio = new Date(`${reserva.fechaHoraInicio}${reserva.fechaHoraInicio.endsWith('Z') ? '' : '-05:00'}`);
    return fechaHora(new Date(inicio.getTime() + reserva.servicioDuracionMinutos * 60_000).toISOString());
  }

  function aplicarRango(): void { pagina = 0; void cargar(); }

  function abrirModalCompletar(reserva: SolicitudProveedorResponse): void {
    reservaACompletar = reserva;
    errorCompletar = null;
  }

  function cerrarModalCompletar(): void {
    if (completando) {
      return;
    }
    reservaACompletar = null;
    errorCompletar = null;
  }

  function manejarTeclaModal(event: KeyboardEvent): void {
    if (event.key === 'Escape' && reservaACompletar !== null && !completando) {
      cerrarModalCompletar();
    }
    if (event.key === 'Escape' && reservaACancelar !== null && !cancelando) {
      reservaACancelar = null;
    }
  }

  async function confirmarFinalizacion(): Promise<void> {
    if (!reservaACompletar || completando) {
      return;
    }
    completando = true;
    errorCompletar = null;
    mensajeExito = null;
    try {
      await completarSolicitud(reservaACompletar.id, accessToken);
      reservaACompletar = null;
      mensajeExito = 'La reserva fue marcada como completada exitosamente.';
      await cargar();
    } catch (cause) {
      errorCompletar = cause instanceof Error ? cause.message : 'No fue posible marcar la reserva como completada.';
    } finally {
      completando = false;
    }
  }

  onMount(() => { void cargar(); });
</script>

<svelte:window onkeydown={manejarTeclaModal} />

<section class="mx-auto max-w-6xl px-6 py-8 text-[#F7F5FC]">
  <div class="mb-6 flex items-end justify-between gap-4">
    <div>
      <p class="text-xs font-bold uppercase tracking-widest text-[#35D6D0]">Gestión profesional</p>
      <h1 class="mt-1 text-2xl font-bold">Agenda de reservas</h1>
      <p class="mt-1 text-sm text-[#A5A1B3]">Reservas aceptadas ordenadas por fecha y hora, en hora de Cali.</p>
    </div>
    <button type="button" onclick={() => void cargar()} disabled={cargando} class="motion-btn rounded-xl border border-[#34313F] bg-[#20202B] px-4 py-2 text-sm hover:border-[#8060FF] cursor-pointer disabled:opacity-50">Actualizar</button>
  </div>

  <form class="mb-5 flex items-end gap-3 rounded-2xl border border-[#34313F] bg-[#1C1B26] p-4" onsubmit={(event) => { event.preventDefault(); aplicarRango(); }}>
    <label class="text-xs font-semibold text-[#A5A1B3]">Desde<input type="date" bind:value={desde} class="mt-1 block rounded-lg border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm text-[#F7F5FC]" /></label>
    <label class="text-xs font-semibold text-[#A5A1B3]">Hasta<input type="date" bind:value={hasta} class="mt-1 block rounded-lg border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm text-[#F7F5FC]" /></label>
    <button type="submit" class="motion-btn rounded-lg bg-[#8060FF] px-4 py-2 text-sm font-bold cursor-pointer">Filtrar</button>
    <button type="button" onclick={irAHoy} class="rounded-xl border border-[#34313F] px-4 py-2 text-sm font-bold text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer">Hoy</button>
    <button type="button" onclick={limpiarFiltros} class="rounded-xl border border-[#34313F] px-4 py-2 text-sm font-bold text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer">Limpiar</button>
    <label class="flex items-center gap-2 text-xs font-semibold text-[#A5A1B3] cursor-pointer"><input type="checkbox" bind:checked={incluirPasadas} onchange={alternarPasadas} class="accent-[#8060FF]" />Incluir citas pasadas</label>
  </form>

  {#if error}<div role="alert" class="mb-4 rounded-xl border border-[#FF5597] bg-[#20202B] p-4 text-sm text-[#FF5597]">{error}</div>{/if}
  {#if mensajeExito}<div role="status" class="mb-4 rounded-xl border border-[#35D6D0]/60 bg-[#1C1B26] p-4 text-sm text-[#35D6D0]" transition:fade={transicionSuave()}>{mensajeExito}</div>{/if}
  {#if cargando}<p role="status" class="py-8 text-center text-sm text-[#A5A1B3]">Cargando agenda…</p>
  {:else if datos && datos.contenido.length === 0}<div class="rounded-2xl border border-[#34313F] bg-[#1C1B26] p-8 text-center"><h2 class="font-semibold">No hay reservas aceptadas</h2><p class="mt-1 text-sm text-[#A5A1B3]">No existen reservas para el rango seleccionado.</p></div>
  {:else if datos}
    <div class="overflow-hidden rounded-2xl border border-[#34313F] bg-[#1C1B26]">
      <div class="grid grid-cols-[1.2fr_1fr_1fr_1.4fr_auto] gap-4 border-b border-[#34313F] px-5 py-3 text-[10px] font-bold uppercase tracking-wider text-[#A5A1B3]"><span>Servicio</span><span>Inicio</span><span>Fin</span><span>Dirección de atención</span><span>Acciones</span></div>
      {#each datos.contenido as reserva (reserva.id)}
        <article class="grid grid-cols-[1.2fr_1fr_1fr_1.4fr_auto] items-center gap-4 border-b border-[#34313F]/70 px-5 py-4 last:border-0">
          <div>
            <h2 class="font-semibold">{reserva.servicioNombre}</h2>
            <p class="mt-1 text-xs text-[#A5A1B3]">{reserva.servicioDuracionMinutos} min{#if reserva.servicioPrecio !== undefined && reserva.servicioPrecio !== null} · Cobrar {formatoPrecio.format(reserva.servicioPrecio)}{/if}</p>
            {#if reserva.clienteNombre}<p class="mt-1 text-xs text-[#F7F5FC]">👤 {reserva.clienteNombre}{#if reserva.clienteTelefono} · 📞 {reserva.clienteTelefono}{/if}</p>{/if}
          </div>
          <time class="text-sm">{fechaHora(reserva.fechaHoraInicio)}</time>
          <time class="text-sm">{finReserva(reserva)}</time>
          <p class="text-sm">{reserva.direccionAtencion}<span class="mt-1 block text-xs text-[#A5A1B3]">{reserva.barrio}</span>{#if reserva.informacionComplementaria}<span class="mt-1 block text-xs text-[#A5A1B3]">🏢 {reserva.informacionComplementaria}</span>{/if}{#if reserva.observaciones}<span class="mt-1 block text-xs text-[#A5A1B3]">📝 {reserva.observaciones}</span>{/if}</p>
          <div>
            {#if yaInicio(reserva)}
            <button
              type="button"
              onclick={() => abrirModalCompletar(reserva)}
              class="motion-btn rounded-xl border border-[#35D6D0]/70 px-3 py-1.5 text-xs font-bold uppercase tracking-wider text-[#35D6D0] hover:bg-[#35D6D0]/10 cursor-pointer"
            >
              Completar
            </button>
            {:else}
              <span class="text-xs text-[#A5A1B3]">Completar disponible desde la hora de inicio</span>
            {/if}
            {#if !yaInicio(reserva)}
              <button type="button" onclick={() => abrirModalCancelar(reserva)} class="mt-2 block rounded-xl border border-[#FF5597]/50 px-3 py-1.5 text-xs font-bold text-[#FF5597] hover:bg-[#FF5597]/10 cursor-pointer">Cancelar</button>
            {/if}
          </div>
        </article>
      {/each}
      <footer class="flex items-center justify-between border-t border-[#34313F] px-5 py-3 text-xs text-[#A5A1B3]">
        <span>{datos.totalElementos} reservas · Página {datos.pagina + 1} de {Math.max(datos.totalPaginas, 1)}</span>
        <div class="flex gap-2"><button type="button" onclick={() => { pagina = Math.max(0, pagina - 1); void cargar(); }} disabled={pagina === 0 || cargando} class="rounded-lg border border-[#34313F] px-3 py-1.5 disabled:opacity-40">Anterior</button><button type="button" onclick={() => { pagina += 1; void cargar(); }} disabled={pagina + 1 >= datos.totalPaginas || cargando} class="rounded-lg border border-[#34313F] px-3 py-1.5 disabled:opacity-40">Siguiente</button></div>
      </footer>
    </div>
  {/if}

  {#if reservaACancelar}
    <div class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs" transition:fade={transicionSuave()}>
      <div role="dialog" aria-modal="true" aria-labelledby="titulo-dialogo-cancelar-agenda" class="w-full max-w-md rounded-2xl border border-[#34313F] bg-[#1C1B26] p-6 shadow-xl" in:fly={transicionEntradaVista()}>
        <h3 id="titulo-dialogo-cancelar-agenda" class="text-base font-bold text-[#F7F5FC]">Cancelar reserva</h3>
        <p class="text-xs text-[#A5A1B3] mt-1">{reservaACancelar.servicioNombre} · {fechaHora(reservaACancelar.fechaHoraInicio)}</p>
        <label for="motivo-cancelacion-agenda" class="block mt-4 text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Motivo (lo verá el cliente)</label>
        <textarea id="motivo-cancelacion-agenda" bind:value={motivoCancelacion} maxlength="255" rows="3" class="w-full px-3 py-2 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF]"></textarea>
        {#if errorCancelar}<p role="alert" class="mt-3 text-sm text-[#FF5597]">{errorCancelar}</p>{/if}
        <div class="mt-5 flex justify-end gap-2">
          <button type="button" onclick={() => (reservaACancelar = null)} disabled={cancelando} class="rounded-xl border border-[#34313F] px-4 py-2 text-sm font-bold text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer">Volver</button>
          <button type="button" onclick={confirmarCancelacion} disabled={cancelando} class="rounded-xl bg-[#FF5597] px-4 py-2 text-sm font-bold text-[#101017] hover:brightness-110 cursor-pointer disabled:opacity-60">{cancelando ? 'Cancelando…' : 'Confirmar cancelación'}</button>
        </div>
      </div>
    </div>
  {/if}

  {#if reservaACompletar}
    <div
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-xs"
      transition:fade={transicionSuave()}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="titulo-dialogo-completar-agenda"
        class="w-full max-w-md p-6 rounded-2xl border border-[#34313F] bg-[#1C1B26] shadow-xl text-left"
        in:fly={transicionEntradaVista()}
      >
        <div class="flex items-start justify-between gap-3 mb-4">
          <div>
            <h3 id="titulo-dialogo-completar-agenda" class="text-base font-bold text-[#F7F5FC]">
              Confirmar finalización del servicio
            </h3>
            <p class="text-xs text-[#A5A1B3] mt-1">
              {reservaACompletar.servicioNombre} · {fechaHora(reservaACompletar.fechaHoraInicio)} – {finReserva(reservaACompletar)}
            </p>
            <p class="text-xs text-[#A5A1B3] mt-0.5">
              {reservaACompletar.direccionAtencion} · {reservaACompletar.barrio}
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

        {#if errorCompletar}
          <div role="alert" class="p-3 mb-4 rounded-xl border border-[#FF5597] text-xs text-[#FF5597] bg-[#20202B]">
            {errorCompletar}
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
            onclick={confirmarFinalizacion}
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
