<script lang="ts">
  import { onMount } from 'svelte';
  import { obtenerAgendaProveedor } from '../services/solicitud-proveedor';
  import type { PaginaAgendaProveedor, SolicitudProveedorResponse } from '../types/solicitud';

  interface Props { accessToken: string }
  let { accessToken }: Props = $props();
  let pagina = $state(0);
  let desde = $state('');
  let hasta = $state('');
  let datos = $state<PaginaAgendaProveedor | null>(null);
  let error = $state<string | null>(null);
  let cargando = $state(false);

  async function cargar(): Promise<void> {
    cargando = true;
    error = null;
    try {
      datos = await obtenerAgendaProveedor(accessToken, pagina, desde, hasta);
    } catch (cause) {
      error = cause instanceof Error ? cause.message : 'No se pudo consultar la agenda.';
    } finally {
      cargando = false;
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
  onMount(() => { void cargar(); });
</script>

<section class="mx-auto max-w-6xl px-6 py-8 text-[#F7F5FC]">
  <div class="mb-6 flex items-end justify-between gap-4">
    <div>
      <p class="text-xs font-bold uppercase tracking-widest text-[#35D6D0]">Gestión profesional</p>
      <h1 class="mt-1 text-2xl font-bold">Agenda de reservas</h1>
      <p class="mt-1 text-sm text-[#A5A1B3]">Reservas aceptadas ordenadas por fecha y hora, en hora de Cali.</p>
    </div>
    <button type="button" onclick={() => void cargar()} disabled={cargando} class="rounded-xl border border-[#34313F] bg-[#20202B] px-4 py-2 text-sm hover:border-[#8060FF] disabled:opacity-50">Actualizar</button>
  </div>

  <form class="mb-5 flex items-end gap-3 rounded-2xl border border-[#34313F] bg-[#1C1B26] p-4" onsubmit={(event) => { event.preventDefault(); aplicarRango(); }}>
    <label class="text-xs font-semibold text-[#A5A1B3]">Desde<input type="date" bind:value={desde} class="mt-1 block rounded-lg border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm text-[#F7F5FC]" /></label>
    <label class="text-xs font-semibold text-[#A5A1B3]">Hasta<input type="date" bind:value={hasta} class="mt-1 block rounded-lg border border-[#34313F] bg-[#20202B] px-3 py-2 text-sm text-[#F7F5FC]" /></label>
    <button type="submit" class="rounded-lg bg-[#8060FF] px-4 py-2 text-sm font-bold">Filtrar</button>
  </form>

  {#if error}<div role="alert" class="mb-4 rounded-xl border border-[#FF5597] bg-[#20202B] p-4 text-sm text-[#FF5597]">{error}</div>{/if}
  {#if cargando}<p role="status" class="py-8 text-center text-sm text-[#A5A1B3]">Cargando agenda…</p>
  {:else if datos && datos.contenido.length === 0}<div class="rounded-2xl border border-[#34313F] bg-[#1C1B26] p-8 text-center"><h2 class="font-semibold">No hay reservas aceptadas</h2><p class="mt-1 text-sm text-[#A5A1B3]">No existen reservas para el rango seleccionado.</p></div>
  {:else if datos}
    <div class="overflow-hidden rounded-2xl border border-[#34313F] bg-[#1C1B26]">
      <div class="grid grid-cols-[1.2fr_1fr_1fr_1.5fr] gap-4 border-b border-[#34313F] px-5 py-3 text-[10px] font-bold uppercase tracking-wider text-[#A5A1B3]"><span>Servicio</span><span>Inicio</span><span>Fin</span><span>Dirección de atención</span></div>
      {#each datos.contenido as reserva (reserva.id)}
        <article class="grid grid-cols-[1.2fr_1fr_1fr_1.5fr] gap-4 border-b border-[#34313F]/70 px-5 py-4 last:border-0">
          <div><h2 class="font-semibold">{reserva.servicioNombre}</h2><p class="mt-1 text-xs text-[#A5A1B3]">{reserva.servicioDuracionMinutos} min</p></div>
          <time class="text-sm">{fechaHora(reserva.fechaHoraInicio)}</time>
          <time class="text-sm">{finReserva(reserva)}</time>
          <p class="text-sm">{reserva.direccionAtencion}<span class="mt-1 block text-xs text-[#A5A1B3]">{reserva.barrio}</span></p>
        </article>
      {/each}
      <footer class="flex items-center justify-between border-t border-[#34313F] px-5 py-3 text-xs text-[#A5A1B3]">
        <span>{datos.totalElementos} reservas · Página {datos.pagina + 1} de {Math.max(datos.totalPaginas, 1)}</span>
        <div class="flex gap-2"><button type="button" onclick={() => { pagina = Math.max(0, pagina - 1); void cargar(); }} disabled={pagina === 0 || cargando} class="rounded-lg border border-[#34313F] px-3 py-1.5 disabled:opacity-40">Anterior</button><button type="button" onclick={() => { pagina += 1; void cargar(); }} disabled={pagina + 1 >= datos.totalPaginas || cargando} class="rounded-lg border border-[#34313F] px-3 py-1.5 disabled:opacity-40">Siguiente</button></div>
      </footer>
    </div>
  {/if}
</section>
