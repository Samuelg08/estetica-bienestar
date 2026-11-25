<script lang="ts">
  import { onMount } from 'svelte';
  import { fechaActualCaliISO } from '../lib/fecha';

  interface PeriodoNoDisponible {
    fechaInicio: string;
    fechaFin: string;
  }

  interface CeldaCalendario {
    dia: number;
    fechaStr: string;
    enMesActual: boolean;
    esFueraDeRango: boolean;
    esBloqueado: boolean;
    esDeshabilitado: boolean;
    esHoy: boolean;
    esSeleccionado: boolean;
    esDiaAtencion: boolean;
  }

  let {
    value = $bindable(''),
    minDate = '',
    maxDate = '',
    disabled = false,
    label = 'Fecha de Atención *',
    diasDisponibles = [],
    periodosNoDisponibles = [],
    proveedorSeleccionado = false
  } = $props<{
    value: string;
    minDate?: string;
    maxDate?: string;
    disabled?: boolean;
    label?: string;
    diasDisponibles?: string[];
    periodosNoDisponibles?: PeriodoNoDisponible[];
    proveedorSeleccionado?: boolean;
  }>();

  function parsearFechaISO(iso: string): Date | null {
    const partes = iso.split('-').map(Number);
    if (partes.length !== 3 || partes.some((n) => Number.isNaN(n))) {
      return null;
    }
    return new Date(partes[0], partes[1] - 1, partes[2]);
  }

  function crearInicioMes(fecha: Date): Date {
    return new Date(fecha.getFullYear(), fecha.getMonth(), 1);
  }

  function formatearFechaISO(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  let abierto = $state(false);
  let fechaVisual = $state(crearInicioMes(parsearFechaISO(fechaActualCaliISO()) ?? new Date()));

  const meses = [
    'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
    'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'
  ];

  const diasSemana = ['Lu', 'Ma', 'Mi', 'Ju', 'Vi', 'Sá', 'Do'];

  const mapaCodigoDia: Record<number, string> = {
    1: 'L',
    2: 'M',
    3: 'W',
    4: 'J',
    5: 'V',
    6: 'S',
    0: 'D'
  };

  $effect(() => {
    if (value) {
      const parsed = parsearFechaISO(value);
      if (parsed) {
        fechaVisual = crearInicioMes(parsed);
      }
      return;
    }
    const base = parsearFechaISO(minDate || fechaActualCaliISO()) ?? new Date();
    fechaVisual = crearInicioMes(base);
  });

  const anioVisual = $derived(fechaVisual.getFullYear());
  const mesVisual = $derived(fechaVisual.getMonth());
  const hoyISO = $derived(fechaActualCaliISO());
  const limiteMinStr = $derived(minDate || hoyISO);

  function estaEnPeriodoNoDisponible(fechaStr: string): boolean {
    return periodosNoDisponibles.some(
      (periodo: PeriodoNoDisponible) =>
        Boolean(
          periodo.fechaInicio &&
            periodo.fechaFin &&
            fechaStr >= periodo.fechaInicio &&
            fechaStr <= periodo.fechaFin
        )
    );
  }

  const puedeRetrocederMes = $derived.by(() => {
    const minObj = parsearFechaISO(limiteMinStr);
    if (!minObj) return true;
    return anioVisual > minObj.getFullYear() || (anioVisual === minObj.getFullYear() && mesVisual > minObj.getMonth());
  });

  const puedeAvanzarMes = $derived.by(() => {
    if (!maxDate) return true;
    const maxObj = parsearFechaISO(maxDate);
    if (!maxObj) return true;
    return anioVisual < maxObj.getFullYear() || (anioVisual === maxObj.getFullYear() && mesVisual < maxObj.getMonth());
  });

  const hoyHabilitado = $derived.by(() => {
    if (hoyISO < limiteMinStr) return false;
    if (maxDate && hoyISO > maxDate) return false;
    if (estaEnPeriodoNoDisponible(hoyISO)) return false;
    if (!proveedorSeleccionado) return true;
    const hoyObj = parsearFechaISO(hoyISO);
    if (!hoyObj) return false;
    const codigoHoy = mapaCodigoDia[hoyObj.getDay()] || '';
    return diasDisponibles.length > 0 && diasDisponibles.includes(codigoHoy);
  });

  const diasMatriz = $derived.by<CeldaCalendario[]>(() => {
    const primerDiaMes = new Date(anioVisual, mesVisual, 1);
    const ultimoDiaMes = new Date(anioVisual, mesVisual + 1, 0);

    let offsetInicio = primerDiaMes.getDay() - 1;
    if (offsetInicio === -1) offsetInicio = 6;

    const totalDias = ultimoDiaMes.getDate();
    const celdas: CeldaCalendario[] = [];

    const mesAnteriorUltimoDia = new Date(anioVisual, mesVisual, 0).getDate();
    for (let i = offsetInicio - 1; i >= 0; i--) {
      const d = mesAnteriorUltimoDia - i;
      const fechaObj = new Date(anioVisual, mesVisual - 1, d);
      const str = formatearFechaISO(fechaObj);
      celdas.push({
        dia: d,
        fechaStr: str,
        enMesActual: false,
        esFueraDeRango: true,
        esBloqueado: false,
        esDeshabilitado: true,
        esHoy: str === hoyISO,
        esSeleccionado: str === value,
        esDiaAtencion: false
      });
    }

    for (let d = 1; d <= totalDias; d++) {
      const fechaObj = new Date(anioVisual, mesVisual, d);
      const str = formatearFechaISO(fechaObj);
      const codigoDia = mapaCodigoDia[fechaObj.getDay()] || '';
      const esFueraDeRango = str < limiteMinStr || (maxDate !== '' && str > maxDate);
      const esBloqueado = estaEnPeriodoNoDisponible(str);
      const esDiaAtencion =
        !esFueraDeRango &&
        !esBloqueado &&
        diasDisponibles.length > 0 &&
        diasDisponibles.includes(codigoDia);
      const esDeshabilitado =
        esFueraDeRango ||
        esBloqueado ||
        (proveedorSeleccionado && !esDiaAtencion);

      celdas.push({
        dia: d,
        fechaStr: str,
        enMesActual: true,
        esFueraDeRango,
        esBloqueado,
        esDeshabilitado,
        esHoy: str === hoyISO,
        esSeleccionado: str === value,
        esDiaAtencion
      });
    }

    const celdasRestantes = (7 - (celdas.length % 7)) % 7;
    for (let d = 1; d <= celdasRestantes; d++) {
      const fechaObj = new Date(anioVisual, mesVisual + 1, d);
      const str = formatearFechaISO(fechaObj);
      celdas.push({
        dia: d,
        fechaStr: str,
        enMesActual: false,
        esFueraDeRango: true,
        esBloqueado: false,
        esDeshabilitado: true,
        esHoy: str === hoyISO,
        esSeleccionado: str === value,
        esDiaAtencion: false
      });
    }

    return celdas;
  });

  const textoFechaSeleccionada = $derived.by(() => {
    if (!value) return '';
    const d = parsearFechaISO(value);
    if (!d) return value;
    const diasNombres = ['Domingo', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado'];
    return `${diasNombres[d.getDay()]}, ${d.getDate()} de ${meses[d.getMonth()]} de ${d.getFullYear()}`;
  });

  function mesAnterior() {
    if (!puedeRetrocederMes) return;
    fechaVisual = new Date(anioVisual, mesVisual - 1, 1);
  }

  function mesSiguiente() {
    if (!puedeAvanzarMes) return;
    fechaVisual = new Date(anioVisual, mesVisual + 1, 1);
  }

  function irAHoy() {
    if (!hoyHabilitado || disabled) return;
    const hoyObj = parsearFechaISO(hoyISO) ?? new Date();
    fechaVisual = crearInicioMes(hoyObj);
    value = hoyISO;
    abierto = false;
  }

  function seleccionarDia(celda: CeldaCalendario) {
    if (celda.esDeshabilitado || !celda.enMesActual || disabled) return;
    value = celda.fechaStr;
    abierto = false;
  }

  let contenedorRef = $state<HTMLDivElement | null>(null);

  function alHacerClicFuera(event: MouseEvent) {
    if (contenedorRef && !contenedorRef.contains(event.target as Node)) {
      abierto = false;
    }
  }

  onMount(() => {
    window.addEventListener('click', alHacerClicFuera);
    return () => {
      window.removeEventListener('click', alHacerClicFuera);
    };
  });
</script>

<div class="relative" bind:this={contenedorRef}>
  <label for="fecha-input-btn" class="block text-xs font-bold uppercase tracking-wider text-[#A5A1B3] mb-2">
    {label}
  </label>

  <button
    id="fecha-input-btn"
    type="button"
    {disabled}
    onclick={() => (abierto = !abierto)}
    class="motion-btn w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-left flex items-center justify-between text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed hover:border-[#8060FF]/60"
    aria-haspopup="dialog"
    aria-expanded={abierto}
  >
    <div class="flex items-center gap-2.5 truncate">
      <svg class="w-4 h-4 text-[#8060FF] shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
      </svg>
      {#if textoFechaSeleccionada}
        <span class="font-medium text-[#F7F5FC] truncate">{textoFechaSeleccionada}</span>
      {:else}
        <span class="text-[#A5A1B3]">Elige el día de atención…</span>
      {/if}
    </div>
    <span class="text-[10px] font-bold uppercase tracking-wider px-2.5 py-0.5 rounded-full bg-[#1C1B26] border border-[#34313F] text-[#35D6D0] shrink-0">
      Calendario
    </span>
  </button>

  <input type="hidden" name="fecha" {value} required />

  {#if abierto}
    <div
      class="absolute z-50 mt-2 left-0 sm:left-auto right-0 sm:right-auto w-full sm:w-80 bg-[#1C1B26] border border-[#34313F] rounded-2xl shadow-2xl p-4"
      role="dialog"
      aria-label="Calendario de atención"
    >
      <div class="flex items-center justify-between mb-3 pb-2.5 border-b border-[#34313F]">
        <button
          type="button"
          onclick={mesAnterior}
          disabled={!puedeRetrocederMes}
          class="motion-btn p-1.5 rounded-xl bg-[#20202B] border border-[#34313F] text-[#F7F5FC] hover:border-[#8060FF]/60 disabled:opacity-35 disabled:cursor-not-allowed cursor-pointer"
          aria-label="Mes anterior"
        >
          <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7" />
          </svg>
        </button>

        <span class="font-bold text-sm text-[#F7F5FC] capitalize">
          {meses[mesVisual]} {anioVisual}
        </span>

        <button
          type="button"
          onclick={mesSiguiente}
          disabled={!puedeAvanzarMes}
          class="motion-btn p-1.5 rounded-xl bg-[#20202B] border border-[#34313F] text-[#F7F5FC] hover:border-[#8060FF]/60 disabled:opacity-35 disabled:cursor-not-allowed cursor-pointer"
          aria-label="Mes siguiente"
        >
          <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7" />
          </svg>
        </button>
      </div>

      <div class="grid grid-cols-7 gap-1 text-center mb-1.5">
        {#each diasSemana as d}
          <span class="text-[10px] font-bold text-[#A5A1B3] uppercase tracking-wider py-1">
            {d}
          </span>
        {/each}
      </div>

      <div class="grid grid-cols-7 gap-1 text-center">
        {#each diasMatriz as celda}
          <button
            type="button"
            disabled={celda.esDeshabilitado}
            onclick={() => seleccionarDia(celda)}
            title={celda.esBloqueado ? 'Fecha marcada como no disponible por el especialista' : undefined}
            class="h-8 w-8 mx-auto rounded-full flex flex-col items-center justify-center text-xs font-medium transition-colors relative
              {celda.esSeleccionado ? 'bg-[#8060FF] text-[#F7F5FC] font-bold' : ''}
              {!celda.esSeleccionado && celda.enMesActual && !celda.esDeshabilitado ? 'text-[#F7F5FC] hover:bg-[#20202B] cursor-pointer' : ''}
              {!celda.enMesActual ? 'text-[#A5A1B3] opacity-25 cursor-not-allowed' : ''}
              {celda.enMesActual && celda.esBloqueado ? 'text-[#FF5597]/70 line-through cursor-not-allowed opacity-70' : ''}
              {celda.enMesActual && !celda.esBloqueado && celda.esDeshabilitado ? 'text-[#A5A1B3] opacity-35 cursor-not-allowed' : ''}
              {celda.esHoy && !celda.esSeleccionado && !celda.esDeshabilitado ? 'border border-[#35D6D0] text-[#35D6D0]' : ''}
            "
          >
            <span>{celda.dia}</span>
            {#if celda.esDiaAtencion && celda.enMesActual && !celda.esDeshabilitado && !celda.esSeleccionado}
              <span class="w-1 h-1 rounded-full bg-[#35D6D0] absolute bottom-1"></span>
            {/if}
          </button>
        {/each}
      </div>

      <div class="mt-3 pt-2.5 border-t border-[#34313F] flex flex-wrap items-center justify-between gap-2 text-[10.5px]">
        <div class="flex items-center gap-3 text-[#A5A1B3]">
          <span class="inline-flex items-center gap-1">
            <span class="w-1.5 h-1.5 rounded-full bg-[#35D6D0]"></span>
            Disponible
          </span>
          <span class="inline-flex items-center gap-1">
            <span class="w-1.5 h-1.5 rounded-full bg-[#FF5597]"></span>
            Bloqueado
          </span>
        </div>
        <div class="flex items-center gap-3">
          <button
            type="button"
            onclick={irAHoy}
            disabled={!hoyHabilitado}
            class="font-bold text-[#35D6D0] hover:underline disabled:opacity-35 disabled:no-underline disabled:cursor-not-allowed cursor-pointer text-[11px]"
          >
            Hoy
          </button>
          <button
            type="button"
            onclick={() => (abierto = false)}
            class="text-[#A5A1B3] hover:text-[#F7F5FC] cursor-pointer text-[11px]"
          >
            Cerrar
          </button>
        </div>
      </div>
    </div>
  {/if}
</div>
