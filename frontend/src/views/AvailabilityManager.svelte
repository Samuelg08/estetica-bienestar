<script lang="ts">
  import { tick } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import {
    actualizarDisponibilidad,
    consultarDisponibilidad,
    crearDisponibilidad,
    eliminarDisponibilidad,
    nombreTipoDisponibilidad
  } from '../services/availability';
  import type { Disponibilidad, DisponibilidadRequest, DiaSemana, TipoDisponibilidad } from '../types/availability';
  import { transicionEntradaVista, transicionSuave, transicionTarjetaEscalonada } from '../lib/motion';

  let { accessToken } = $props<{ accessToken: string }>();

  const diasSemana: { value: DiaSemana; label: string }[] = [
    { value: 'LUNES', label: 'Lunes' },
    { value: 'MARTES', label: 'Martes' },
    { value: 'MIERCOLES', label: 'Miércoles' },
    { value: 'JUEVES', label: 'Jueves' },
    { value: 'VIERNES', label: 'Viernes' },
    { value: 'SABADO', label: 'Sábado' },
    { value: 'DOMINGO', label: 'Domingo' }
  ];

  let registros = $state<Disponibilidad[]>([]);
  let tipo = $state<TipoDisponibilidad>('DISPONIBLE');
  let diaSemana = $state<DiaSemana>('LUNES');
  let horaInicio = $state('09:00');
  let horaFin = $state('17:00');
  let fechaInicio = $state('');
  let fechaFin = $state('');
  let idEditando = $state<string | null>(null);
  let idConfirmarEliminacion = $state<string | null>(null);
  let cargando = $state(true);
  let guardando = $state(false);
  let error = $state<string | null>(null);
  let exito = $state<string | null>(null);

  const ORDEN_DIAS: DiaSemana[] = diasSemana.map((dia) => dia.value);
  const OPCIONES_HORA: string[] = Array.from({ length: 48 }, (_, indice) =>
    `${String(Math.floor(indice / 2)).padStart(2, '0')}:${indice % 2 === 0 ? '00' : '30'}`);
  const hoyIso = new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 10);
  const limiteIso = new Date(Date.now() - new Date().getTimezoneOffset() * 60000 + 365 * 86400000).toISOString().slice(0, 10);
  let eliminandoId = $state<string | null>(null);
  const horarios = $derived(registros
    .filter((registro) => registro.tipo === 'DISPONIBLE')
    .sort((a, b) => ORDEN_DIAS.indexOf(a.diaSemana ?? 'LUNES') - ORDEN_DIAS.indexOf(b.diaSemana ?? 'LUNES')
      || (a.horaInicio ?? '').localeCompare(b.horaInicio ?? '')));
  const periodosNoDisponibles = $derived(registros.filter((registro) => registro.tipo === 'NO_DISPONIBLE'));
  const esqueletosDisponibilidad = [0, 1, 2];

  async function cargarDisponibilidad(): Promise<void> {
    cargando = true;
    error = null;
    try {
      registros = await consultarDisponibilidad(accessToken);
    } catch (err) {
      error = err instanceof Error ? err.message : 'No se pudo consultar la disponibilidad.';
    } finally {
      cargando = false;
    }
  }

  function cambiarTipo(nuevoTipo: TipoDisponibilidad): void {
    tipo = nuevoTipo;
    idEditando = null;
    fechaInicio = '';
    fechaFin = '';
    horaInicio = '09:00';
    horaFin = '17:00';
    exito = null;
    error = null;
  }

  function editar(registro: Disponibilidad): void {
    tipo = registro.tipo;
    idEditando = registro.id;
    diaSemana = registro.diaSemana ?? 'LUNES';
    horaInicio = registro.horaInicio?.slice(0, 5) ?? '09:00';
    horaFin = registro.horaFin?.slice(0, 5) ?? '17:00';
    fechaInicio = registro.fechaInicio ?? '';
    fechaFin = registro.fechaFin ?? '';
    error = null;
    exito = null;
    void tick().then(() => {
      const reducirMovimiento = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
      document.getElementById('form-disponibilidad')?.scrollIntoView({ behavior: reducirMovimiento ? 'auto' : 'smooth', block: 'start' });
      document.getElementById(registro.tipo === 'DISPONIBLE' ? 'diaSemana' : 'fechaInicio')?.focus({ preventScroll: true });
    });
  }

  function limpiarFormulario(): void {
    idEditando = null;
    fechaInicio = '';
    fechaFin = '';
    horaInicio = '09:00';
    horaFin = '17:00';
    exito = null;
  }

  async function guardar(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    error = null;
    exito = null;

    let request: DisponibilidadRequest;
    if (tipo === 'DISPONIBLE') {
      if (!horaInicio || !horaFin || horaInicio >= horaFin) {
        error = 'La hora inicial debe ser anterior a la hora final.';
        return;
      }
      request = {
        tipo,
        diaSemana,
        horaInicio,
        horaFin,
        fechaInicio: null,
        fechaFin: null
      };
    } else {
      if (!fechaInicio || !fechaFin || fechaInicio > fechaFin) {
        error = 'La fecha inicial debe ser anterior o igual a la fecha final.';
        return;
      }
      request = {
        tipo,
        diaSemana: null,
        horaInicio: null,
        horaFin: null,
        fechaInicio,
        fechaFin
      };
    }

    guardando = true;
    try {
      const mensaje = idEditando
        ? 'Disponibilidad actualizada correctamente.'
        : 'Disponibilidad registrada correctamente.';
      if (idEditando) {
        await actualizarDisponibilidad(accessToken, idEditando, request);
      } else {
        await crearDisponibilidad(accessToken, request);
      }
      registros = await consultarDisponibilidad(accessToken);
      limpiarFormulario();
      exito = mensaje;
    } catch (err) {
      error = err instanceof Error ? err.message : 'No se pudo guardar la disponibilidad.';
    } finally {
      guardando = false;
    }
  }

  async function confirmarEliminacion(id: string): Promise<void> {
    if (eliminandoId !== null) return;
    error = null;
    exito = null;
    eliminandoId = id;
    try {
      await eliminarDisponibilidad(accessToken, id);
      registros = registros.filter((registro) => registro.id !== id);
      if (idEditando === id) limpiarFormulario();
      idConfirmarEliminacion = null;
      exito = 'Registro eliminado correctamente.';
    } catch (err) {
      error = err instanceof Error ? err.message : 'No se pudo eliminar el registro.';
    } finally {
      eliminandoId = null;
    }
  }

  function etiquetaDia(valor: DiaSemana | null): string {
    return diasSemana.find((dia) => dia.value === valor)?.label ?? '';
  }

  void cargarDisponibilidad();
</script>

<section class="max-w-4xl mx-auto w-full px-6 motion-screen-enter" in:fly={transicionEntradaVista()}>
  <div class="bg-[#1C1B26] border border-[#34313F] rounded-2xl p-6 lg:p-8 shadow-xl">
    <header class="border-b border-[#34313F] pb-5 mb-6">
      <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#35D6D0]">HU-11 • Disponibilidad del proveedor</span>
      <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight mt-1.5">Días y horarios de atención</h1>
      <p class="text-[#A5A1B3] text-sm mt-1.5 leading-relaxed">Configura tus franjas semanales y señala fechas en las que no podrás atender. Los horarios se interpretan en la hora local de Cali.</p>
    </header>

    {#if error}
      <p role="alert" class="mb-5 p-4 rounded-xl border border-[#FF5597]/60 bg-[#20202B] text-[#FF5597] text-sm" in:fade={transicionSuave()}>
        {error}
      </p>
    {/if}
    {#if exito}
      <p role="status" class="mb-5 p-4 rounded-xl border border-[#35D6D0]/60 bg-[#20202B] text-[#35D6D0] text-sm" in:fade={transicionSuave()}>
        {exito}
      </p>
    {/if}

    <form id="form-disponibilidad" onsubmit={guardar} class="scroll-mt-24 space-y-5 rounded-2xl bg-[#20202B] border border-[#34313F] p-5 sm:p-6">
      <div>
        <label for="tipoDisponibilidad" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Tipo de registro</label>
        <select id="tipoDisponibilidad" value={tipo} onchange={(event) => cambiarTipo(event.currentTarget.value as TipoDisponibilidad)} class="w-full px-4 py-3 bg-[#1C1B26] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors cursor-pointer">
          <option value="DISPONIBLE">Horario semanal de atención</option>
          <option value="NO_DISPONIBLE">Periodo no disponible</option>
        </select>
      </div>

      {#if tipo === 'DISPONIBLE'}
        <div class="space-y-4" in:fade={transicionSuave(140)}>
          <div>
            <label for="diaSemana" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Día de atención</label>
            <select id="diaSemana" bind:value={diaSemana} class="w-full px-4 py-3 bg-[#1C1B26] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors cursor-pointer">
              {#each diasSemana as dia (dia.value)}<option value={dia.value}>{dia.label}</option>{/each}
            </select>
          </div>
          <div class="grid sm:grid-cols-2 gap-4">
            <div>
              <label for="horaInicio" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Hora inicial</label>
              <select id="horaInicio" bind:value={horaInicio} required class="w-full px-4 py-3 bg-[#1C1B26] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors">
                {#each OPCIONES_HORA as opcion (opcion)}
                  <option value={opcion}>{opcion}</option>
                {/each}
              </select>
            </div>
            <div>
              <label for="horaFin" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Hora final</label>
              <select id="horaFin" bind:value={horaFin} required class="w-full px-4 py-3 bg-[#1C1B26] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors">
                {#each OPCIONES_HORA as opcion (opcion)}
                  <option value={opcion}>{opcion}</option>
                {/each}
              </select>
            </div>
          </div>
        </div>
      {:else}
        <div class="space-y-3" in:fade={transicionSuave(140)}>
          <div class="grid sm:grid-cols-2 gap-4">
            <div>
              <label for="fechaInicio" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Desde</label>
              <input id="fechaInicio" type="date" bind:value={fechaInicio} min={idEditando ? undefined : hoyIso} max={limiteIso} required class="w-full px-4 py-3 bg-[#1C1B26] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
            </div>
            <div>
              <label for="fechaFin" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Hasta</label>
              <input id="fechaFin" type="date" bind:value={fechaFin} min={hoyIso} max={limiteIso} required class="w-full px-4 py-3 bg-[#1C1B26] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
            </div>
          </div>
          <p class="text-xs text-[#A5A1B3]">Las dos fechas se incluyen en el periodo no disponible.</p>
        </div>
      {/if}

      <div class="flex flex-wrap gap-3">
        <button type="submit" disabled={guardando} class="motion-btn px-5 py-3 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-sm disabled:opacity-60 cursor-pointer">
          {guardando ? 'Guardando…' : idEditando ? 'Guardar cambios' : 'Agregar disponibilidad'}
        </button>
        {#if idEditando}
          <button type="button" onclick={limpiarFormulario} class="motion-btn px-5 py-3 bg-[#1C1B26] border border-[#34313F] text-[#F7F5FC] font-semibold rounded-xl text-sm cursor-pointer">
            Cancelar edición
          </button>
        {/if}
      </div>
    </form>

    {#if cargando}
      <div class="mt-7 space-y-4" role="status" aria-live="polite" aria-busy="true">
        <p class="text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">Cargando disponibilidad…</p>
        {#each esqueletosDisponibilidad as item (item)}
          <div class="p-4 rounded-xl bg-[#20202B] border border-[#34313F] flex justify-between items-center">
            <div class="space-y-2 w-1/3">
              <div class="h-4 w-24 rounded motion-skeleton"></div>
              <div class="h-3 w-32 rounded motion-skeleton"></div>
            </div>
            <div class="flex gap-2">
              <div class="h-8 w-16 rounded-lg motion-skeleton"></div>
              <div class="h-8 w-20 rounded-lg motion-skeleton"></div>
            </div>
          </div>
        {/each}
      </div>
    {:else}
      <section class="mt-8" aria-labelledby="horarios-heading">
        <h2 id="horarios-heading" class="text-lg font-bold text-[#F7F5FC]">Horarios semanales</h2>
        {#if horarios.length === 0}
          <p class="text-sm text-[#A5A1B3] mt-3">Aún no registras horarios de atención.</p>
        {:else}
          <ul class="mt-3 space-y-2.5">
            {#each horarios as horario, indice (horario.id)}
              <li
                in:fly={transicionTarjetaEscalonada(indice)}
                class="motion-card-interactive p-4 rounded-xl bg-[#20202B] border border-[#34313F] hover:border-[#8060FF]/60 flex flex-wrap items-center justify-between gap-3"
              >
                <div>
                  <p class="font-bold text-sm text-[#F7F5FC]">{etiquetaDia(horario.diaSemana)}</p>
                  <p class="text-xs text-[#35D6D0] font-semibold mt-0.5">{horario.horaInicio?.slice(0, 5)} – {horario.horaFin?.slice(0, 5)}</p>
                </div>
                <div class="flex items-center gap-2">
                  <button type="button" onclick={() => editar(horario)} class="motion-btn px-3 py-1.5 text-xs font-semibold text-[#F7F5FC] bg-[#1C1B26] border border-[#34313F] hover:border-[#8060FF] rounded-lg cursor-pointer">Editar</button>
                  {#if idConfirmarEliminacion === horario.id}
                    <span class="text-xs text-[#A5A1B3]">¿Eliminar?</span>
                    <button type="button" onclick={() => confirmarEliminacion(horario.id)} disabled={eliminandoId === horario.id} class="motion-btn px-3 py-1.5 text-xs font-bold text-[#F7F5FC] bg-[#FF5597] rounded-lg cursor-pointer">Sí</button>
                    <button type="button" onclick={() => (idConfirmarEliminacion = null)} class="motion-btn px-3 py-1.5 text-xs font-semibold text-[#F7F5FC] bg-[#1C1B26] border border-[#34313F] rounded-lg cursor-pointer">No</button>
                  {:else}
                    <button type="button" onclick={() => (idConfirmarEliminacion = horario.id)} class="motion-btn px-3 py-1.5 text-xs font-semibold text-[#FF5597] bg-[#1C1B26] border border-[#FF5597]/40 hover:border-[#FF5597] rounded-lg cursor-pointer">Eliminar</button>
                  {/if}
                </div>
              </li>
            {/each}
          </ul>
        {/if}
      </section>

      <section class="mt-8" aria-labelledby="periodos-heading">
        <h2 id="periodos-heading" class="text-lg font-bold text-[#F7F5FC]">Periodos no disponibles</h2>
        {#if periodosNoDisponibles.length === 0}
          <p class="text-sm text-[#A5A1B3] mt-3">No registras fechas bloqueadas.</p>
        {:else}
          <ul class="mt-3 space-y-2.5">
            {#each periodosNoDisponibles as periodo, indice (periodo.id)}
              <li
                in:fly={transicionTarjetaEscalonada(indice)}
                class="motion-card-interactive p-4 rounded-xl bg-[#20202B] border border-[#34313F] hover:border-[#FF5597]/60 flex flex-wrap items-center justify-between gap-3"
              >
                <div>
                  <p class="font-bold text-sm text-[#F7F5FC]">{periodo.fechaInicio} – {periodo.fechaFin}</p>
                  <p class="text-xs text-[#FF5597] mt-0.5">{nombreTipoDisponibilidad(periodo.tipo)} · fechas inclusivas</p>
                </div>
                <div class="flex items-center gap-2">
                  <button type="button" onclick={() => editar(periodo)} class="motion-btn px-3 py-1.5 text-xs font-semibold text-[#F7F5FC] bg-[#1C1B26] border border-[#34313F] hover:border-[#8060FF] rounded-lg cursor-pointer">Editar</button>
                  {#if idConfirmarEliminacion === periodo.id}
                    <span class="text-xs text-[#A5A1B3]">¿Eliminar?</span>
                    <button type="button" onclick={() => confirmarEliminacion(periodo.id)} disabled={eliminandoId === periodo.id} class="motion-btn px-3 py-1.5 text-xs font-bold text-[#F7F5FC] bg-[#FF5597] rounded-lg cursor-pointer">Sí</button>
                    <button type="button" onclick={() => (idConfirmarEliminacion = null)} class="motion-btn px-3 py-1.5 text-xs font-semibold text-[#F7F5FC] bg-[#1C1B26] border border-[#34313F] rounded-lg cursor-pointer">No</button>
                  {:else}
                    <button type="button" onclick={() => (idConfirmarEliminacion = periodo.id)} class="motion-btn px-3 py-1.5 text-xs font-semibold text-[#FF5597] bg-[#1C1B26] border border-[#FF5597]/40 hover:border-[#FF5597] rounded-lg cursor-pointer">Eliminar</button>
                  {/if}
                </div>
              </li>
            {/each}
          </ul>
        {/if}
      </section>
    {/if}
  </div>
</section>
