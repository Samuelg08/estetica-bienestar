<script lang="ts">
  import {
    actualizarDisponibilidad,
    consultarDisponibilidad,
    crearDisponibilidad,
    eliminarDisponibilidad,
    nombreTipoDisponibilidad
  } from '../services/availability';
  import type { Disponibilidad, DisponibilidadRequest, DiaSemana, TipoDisponibilidad } from '../types/availability';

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

  const horarios = $derived(registros.filter((registro) => registro.tipo === 'DISPONIBLE'));
  const periodosNoDisponibles = $derived(registros.filter((registro) => registro.tipo === 'NO_DISPONIBLE'));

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
    error = null;
    exito = null;
    try {
      await eliminarDisponibilidad(accessToken, id);
      registros = registros.filter((registro) => registro.id !== id);
      if (idEditando === id) limpiarFormulario();
      idConfirmarEliminacion = null;
      exito = 'Registro eliminado correctamente.';
    } catch (err) {
      error = err instanceof Error ? err.message : 'No se pudo eliminar el registro.';
    }
  }

  function etiquetaDia(valor: DiaSemana | null): string {
    return diasSemana.find((dia) => dia.value === valor)?.label ?? '';
  }

  void cargarDisponibilidad();
</script>

<section class="max-w-3xl mx-auto w-full px-4">
  <div class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
    <header class="border-b border-[#E6DED8] pb-5 mb-6">
      <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">HU-11 • Disponibilidad del proveedor</span>
      <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight mt-2">Días y horarios de atención</h1>
      <p class="text-[#657082] text-sm mt-2 leading-relaxed">Configura tus franjas semanales y señala fechas en las que no podrás atender. Los horarios se interpretan en la hora local de Cali.</p>
    </header>

    {#if error}<p role="alert" class="mb-5 p-3 rounded-xl border border-rose-300 bg-rose-50 text-rose-800 text-sm">{error}</p>{/if}
    {#if exito}<p role="status" class="mb-5 p-3 rounded-xl border border-emerald-300 bg-emerald-50 text-emerald-900 text-sm">{exito}</p>{/if}

    <form onsubmit={guardar} class="space-y-5 rounded-2xl bg-[#FAF8F5] p-5 sm:p-6">
      <div>
        <label for="tipoDisponibilidad" class="block text-sm font-semibold mb-1.5">Tipo de registro</label>
        <select id="tipoDisponibilidad" value={tipo} onchange={(event) => cambiarTipo(event.currentTarget.value as TipoDisponibilidad)} class="w-full px-4 py-3 bg-white border border-[#D8CCC3] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]">
          <option value="DISPONIBLE">Horario semanal de atención</option>
          <option value="NO_DISPONIBLE">Periodo no disponible</option>
        </select>
      </div>

      {#if tipo === 'DISPONIBLE'}
        <div>
          <label for="diaSemana" class="block text-sm font-semibold mb-1.5">Día de atención</label>
          <select id="diaSemana" bind:value={diaSemana} class="w-full px-4 py-3 bg-white border border-[#D8CCC3] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]">
            {#each diasSemana as dia (dia.value)}<option value={dia.value}>{dia.label}</option>{/each}
          </select>
        </div>
        <div class="grid sm:grid-cols-2 gap-4">
          <div>
            <label for="horaInicio" class="block text-sm font-semibold mb-1.5">Hora inicial</label>
            <input id="horaInicio" type="time" bind:value={horaInicio} required class="w-full px-4 py-3 bg-white border border-[#D8CCC3] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]" />
          </div>
          <div>
            <label for="horaFin" class="block text-sm font-semibold mb-1.5">Hora final</label>
            <input id="horaFin" type="time" bind:value={horaFin} required class="w-full px-4 py-3 bg-white border border-[#D8CCC3] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]" />
          </div>
        </div>
      {:else}
        <div class="grid sm:grid-cols-2 gap-4">
          <div>
            <label for="fechaInicio" class="block text-sm font-semibold mb-1.5">Desde</label>
            <input id="fechaInicio" type="date" bind:value={fechaInicio} required class="w-full px-4 py-3 bg-white border border-[#D8CCC3] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]" />
          </div>
          <div>
            <label for="fechaFin" class="block text-sm font-semibold mb-1.5">Hasta</label>
            <input id="fechaFin" type="date" bind:value={fechaFin} required class="w-full px-4 py-3 bg-white border border-[#D8CCC3] rounded-xl text-sm focus:outline-none focus:ring-1 focus:ring-[#B8785E]" />
          </div>
        </div>
        <p class="text-xs text-[#657082]">Las dos fechas se incluyen en el periodo no disponible.</p>
      {/if}

      <div class="flex flex-wrap gap-3">
        <button type="submit" disabled={guardando} class="px-5 py-3 bg-[#0B1528] text-white font-semibold rounded-xl text-sm hover:bg-[#182A4A] disabled:opacity-60">
          {guardando ? 'Guardando…' : idEditando ? 'Guardar cambios' : 'Agregar disponibilidad'}
        </button>
        {#if idEditando}<button type="button" onclick={limpiarFormulario} class="px-5 py-3 border border-[#D8CCC3] text-[#0B1528] font-semibold rounded-xl text-sm">Cancelar edición</button>{/if}
      </div>
    </form>

    {#if cargando}
      <p class="text-sm text-[#657082] mt-7" role="status">Cargando disponibilidad…</p>
    {:else}
      <section class="mt-8" aria-labelledby="horarios-heading">
        <h2 id="horarios-heading" class="font-editorial text-xl font-bold text-[#0B1528]">Horarios semanales</h2>
        {#if horarios.length === 0}
          <p class="text-sm text-[#657082] mt-3">Aún no registras horarios de atención.</p>
        {:else}
          <ul class="mt-3 divide-y divide-[#E6DED8]">
            {#each horarios as horario (horario.id)}
              <li class="py-4 flex flex-wrap items-center justify-between gap-3">
                <div><p class="font-semibold text-sm">{etiquetaDia(horario.diaSemana)}</p><p class="text-sm text-[#657082]">{horario.horaInicio?.slice(0, 5)} – {horario.horaFin?.slice(0, 5)}</p></div>
                <div class="flex items-center gap-2">
                  <button type="button" onclick={() => editar(horario)} class="px-3 py-2 text-xs font-semibold text-[#0B1528] border border-[#D8CCC3] rounded-lg">Editar</button>
                  {#if idConfirmarEliminacion === horario.id}
                    <span class="text-xs text-[#657082]">¿Eliminar?</span>
                    <button type="button" onclick={() => confirmarEliminacion(horario.id)} class="px-3 py-2 text-xs font-semibold text-white bg-rose-700 rounded-lg">Sí</button>
                    <button type="button" onclick={() => (idConfirmarEliminacion = null)} class="px-3 py-2 text-xs font-semibold border border-[#D8CCC3] rounded-lg">No</button>
                  {:else}
                    <button type="button" onclick={() => (idConfirmarEliminacion = horario.id)} class="px-3 py-2 text-xs font-semibold text-rose-700 border border-rose-200 rounded-lg">Eliminar</button>
                  {/if}
                </div>
              </li>
            {/each}
          </ul>
        {/if}
      </section>

      <section class="mt-8" aria-labelledby="periodos-heading">
        <h2 id="periodos-heading" class="font-editorial text-xl font-bold text-[#0B1528]">Periodos no disponibles</h2>
        {#if periodosNoDisponibles.length === 0}
          <p class="text-sm text-[#657082] mt-3">No registras fechas bloqueadas.</p>
        {:else}
          <ul class="mt-3 divide-y divide-[#E6DED8]">
            {#each periodosNoDisponibles as periodo (periodo.id)}
              <li class="py-4 flex flex-wrap items-center justify-between gap-3">
                <div><p class="font-semibold text-sm">{periodo.fechaInicio} – {periodo.fechaFin}</p><p class="text-xs text-[#657082]">{nombreTipoDisponibilidad(periodo.tipo)} · fechas inclusivas</p></div>
                <div class="flex items-center gap-2">
                  <button type="button" onclick={() => editar(periodo)} class="px-3 py-2 text-xs font-semibold text-[#0B1528] border border-[#D8CCC3] rounded-lg">Editar</button>
                  {#if idConfirmarEliminacion === periodo.id}
                    <span class="text-xs text-[#657082]">¿Eliminar?</span>
                    <button type="button" onclick={() => confirmarEliminacion(periodo.id)} class="px-3 py-2 text-xs font-semibold text-white bg-rose-700 rounded-lg">Sí</button>
                    <button type="button" onclick={() => (idConfirmarEliminacion = null)} class="px-3 py-2 text-xs font-semibold border border-[#D8CCC3] rounded-lg">No</button>
                  {:else}
                    <button type="button" onclick={() => (idConfirmarEliminacion = periodo.id)} class="px-3 py-2 text-xs font-semibold text-rose-700 border border-rose-200 rounded-lg">Eliminar</button>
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
