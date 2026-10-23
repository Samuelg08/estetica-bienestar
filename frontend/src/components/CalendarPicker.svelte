<script lang="ts">
  import { onMount } from 'svelte';

  let {
    value = $bindable(''),
    minDate = '',
    disabled = false,
    label = 'Fecha de Atención *',
    diasDisponibles = []
  } = $props<{
    value: string;
    minDate?: string;
    disabled?: boolean;
    label?: string;
    diasDisponibles?: string[];
  }>();

  let abierto = $state(false);
  let fechaVisual = $state(new Date());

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

  const anioVisual = $derived(fechaVisual.getFullYear());
  const mesVisual = $derived(fechaVisual.getMonth());

  const diasMatriz = $derived.by(() => {
    const primerDiaMes = new Date(anioVisual, mesVisual, 1);
    const ultimoDiaMes = new Date(anioVisual, mesVisual + 1, 0);

    let offsetInicio = primerDiaMes.getDay() - 1;
    if (offsetInicio === -1) offsetInicio = 6;

    const totalDias = ultimoDiaMes.getDate();
    const celdas: Array<{
      dia: number;
      fechaStr: string;
      enMesActual: boolean;
      esPasado: boolean;
      esHoy: boolean;
      esSeleccionado: boolean;
      esDiaAtencion: boolean;
    }> = [];

    const hoy = new Date();
    const hoyStr = formatearFechaISO(hoy);
    const limiteMinStr = minDate || hoyStr;

    const mesAnteriorUltimoDia = new Date(anioVisual, mesVisual, 0).getDate();
    for (let i = offsetInicio - 1; i >= 0; i--) {
      const d = mesAnteriorUltimoDia - i;
      const fechaObj = new Date(anioVisual, mesVisual - 1, d);
      const str = formatearFechaISO(fechaObj);
      celdas.push({
        dia: d,
        fechaStr: str,
        enMesActual: false,
        esPasado: str < limiteMinStr,
        esHoy: str === hoyStr,
        esSeleccionado: str === value,
        esDiaAtencion: false
      });
    }

    for (let d = 1; d <= totalDias; d++) {
      const fechaObj = new Date(anioVisual, mesVisual, d);
      const str = formatearFechaISO(fechaObj);
      const codigoDia = mapaCodigoDia[fechaObj.getDay()] || '';
      const esDiaAtencion = diasDisponibles.length === 0 || diasDisponibles.includes(codigoDia);

      celdas.push({
        dia: d,
        fechaStr: str,
        enMesActual: true,
        esPasado: str < limiteMinStr,
        esHoy: str === hoyStr,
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
        esPasado: str < limiteMinStr,
        esHoy: str === hoyStr,
        esSeleccionado: str === value,
        esDiaAtencion: false
      });
    }

    return celdas;
  });

  const textoFechaSeleccionada = $derived.by(() => {
    if (!value) return '';
    const partes = value.split('-');
    if (partes.length !== 3) return value;
    const anio = parseInt(partes[0], 10);
    const mes = parseInt(partes[1], 10) - 1;
    const dia = parseInt(partes[2], 10);
    const d = new Date(anio, mes, dia);
    const diasNombres = ['Domingo', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado'];
    return `${diasNombres[d.getDay()]}, ${dia} de ${meses[mes]} de ${anio}`;
  });

  function formatearFechaISO(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function mesAnterior() {
    fechaVisual = new Date(anioVisual, mesVisual - 1, 1);
  }

  function mesSiguiente() {
    fechaVisual = new Date(anioVisual, mesVisual + 1, 1);
  }

  function irAHoy() {
    const hoy = new Date();
    fechaVisual = new Date(hoy.getFullYear(), hoy.getMonth(), 1);
    value = formatearFechaISO(hoy);
    abierto = false;
  }

  function seleccionarDia(celda: typeof diasMatriz[0]) {
    if (celda.esPasado || disabled) return;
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
  <label for="fecha-input-btn" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-2">
    {label}
  </label>

  <button
    id="fecha-input-btn"
    type="button"
    {disabled}
    onclick={() => (abierto = !abierto)}
    class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#D8CCC3] rounded-2xl text-sm text-left flex items-center justify-between text-[#0B1528] focus:outline-none focus:border-[#B8785E] transition-all cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed hover:bg-white"
    aria-haspopup="dialog"
    aria-expanded={abierto}
  >
    <div class="flex items-center gap-2.5 truncate">
      <svg class="w-4 h-4 text-[#B8785E] shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
      </svg>
      {#if textoFechaSeleccionada}
        <span class="font-medium text-[#0B1528] truncate">{textoFechaSeleccionada}</span>
      {:else}
        <span class="text-[#657082]">Elige el día de atención…</span>
      {/if}
    </div>
    <span class="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded-full bg-[#E6DED8] text-[#0B1528]">
      Calendario
    </span>
  </button>

  <input type="hidden" name="fecha" {value} required />

  {#if abierto}
    <div
      class="absolute z-50 mt-2 left-0 sm:left-auto right-0 sm:right-auto w-full sm:w-80 bg-white border border-[#D8CCC3] rounded-3xl shadow-xl p-4 animate-in fade-in zoom-in-95 duration-150"
      role="dialog"
      aria-label="Calendario de atención"
    >
      <div class="flex items-center justify-between mb-3 pb-2 border-b border-[#E6DED8]">
        <button
          type="button"
          onclick={mesAnterior}
          class="p-1.5 rounded-full hover:bg-[#FAF8F5] text-[#0B1528] transition-colors cursor-pointer"
          aria-label="Mes anterior"
        >
          <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7" />
          </svg>
        </button>

        <span class="font-bold text-sm text-[#0B1528] capitalize">
          {meses[mesVisual]} {anioVisual}
        </span>

        <button
          type="button"
          onclick={mesSiguiente}
          class="p-1.5 rounded-full hover:bg-[#FAF8F5] text-[#0B1528] transition-colors cursor-pointer"
          aria-label="Mes siguiente"
        >
          <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7" />
          </svg>
        </button>
      </div>

      <div class="grid grid-cols-7 gap-1 text-center mb-1.5">
        {#each diasSemana as d}
          <span class="text-[10px] font-bold text-[#657082] uppercase tracking-wider py-1">
            {d}
          </span>
        {/each}
      </div>

      <div class="grid grid-cols-7 gap-1 text-center">
        {#each diasMatriz as celda}
          <button
            type="button"
            disabled={celda.esPasado}
            onclick={() => seleccionarDia(celda)}
            class="h-8 w-8 mx-auto rounded-full flex flex-col items-center justify-center text-xs font-medium transition-all relative
              {celda.esSeleccionado ? 'bg-[#0B1528] text-white font-bold shadow-sm' : ''}
              {!celda.esSeleccionado && celda.enMesActual && !celda.esPasado ? 'text-[#0B1528] hover:bg-[#FAF8F5]' : ''}
              {!celda.enMesActual ? 'text-[#A5A1B3] opacity-40' : ''}
              {celda.esPasado ? 'text-[#D8CCC3] cursor-not-allowed opacity-40' : 'cursor-pointer'}
              {celda.esHoy && !celda.esSeleccionado ? 'border border-[#B8785E] text-[#B8785E]' : ''}
            "
          >
            <span>{celda.dia}</span>
            {#if celda.esDiaAtencion && celda.enMesActual && !celda.esPasado && !celda.esSeleccionado}
              <span class="w-1 h-1 rounded-full bg-emerald-500 absolute bottom-1"></span>
            {/if}
          </button>
        {/each}
      </div>

      <div class="mt-3 pt-2.5 border-t border-[#E6DED8] flex items-center justify-between text-xs">
        <button
          type="button"
          onclick={irAHoy}
          class="font-bold text-[#B8785E] hover:underline cursor-pointer text-[11px]"
        >
          Hoy
        </button>
        <button
          type="button"
          onclick={() => (abierto = false)}
          class="text-[#657082] hover:text-[#0B1528] cursor-pointer text-[11px]"
        >
          Cerrar
        </button>
      </div>
    </div>
  {/if}
</div>
