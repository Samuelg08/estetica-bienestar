<script lang="ts">
  import { onMount } from 'svelte';

  let {
    value = $bindable(''),
    disabled = false,
    label = 'Hora de Inicio *',
    horaFinEstimada = null
  } = $props<{
    value: string;
    disabled?: boolean;
    label?: string;
    horaFinEstimada?: string | null;
  }>();

  let abierto = $state(false);
  let modo = $state<'horas' | 'minutos'>('horas');

  let hora12 = $state<number>(10);
  let minuto = $state<number>(0);
  let periodo = $state<'AM' | 'PM'>('AM');

  const horasReloj = [12, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11];
  const minutosReloj = [0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55];

  const accesosRapidos = [
    { label: '08:00 AM', valor: '08:00' },
    { label: '10:00 AM', valor: '10:00' },
    { label: '02:00 PM', valor: '14:00' },
    { label: '04:00 PM', valor: '16:00' }
  ];

  function sincronizarDesdeValor() {
    if (!value) return;
    const partes = value.split(':');
    if (partes.length < 2) return;
    const h24 = parseInt(partes[0], 10);
    const m = parseInt(partes[1], 10);
    if (isNaN(h24) || isNaN(m)) return;

    minuto = m;
    if (h24 === 0) {
      hora12 = 12;
      periodo = 'AM';
    } else if (h24 === 12) {
      hora12 = 12;
      periodo = 'PM';
    } else if (h24 > 12) {
      hora12 = h24 - 12;
      periodo = 'PM';
    } else {
      hora12 = h24;
      periodo = 'AM';
    }
  }

  function actualizarValor() {
    let h24 = hora12;
    if (periodo === 'AM') {
      if (h24 === 12) h24 = 0;
    } else {
      if (h24 !== 12) h24 += 12;
    }
    const hh = String(h24).padStart(2, '0');
    const mm = String(minuto).padStart(2, '0');
    value = `${hh}:${mm}`;
  }

  function seleccionarHora(h: number) {
    hora12 = h;
    actualizarValor();
    modo = 'minutos';
  }

  function seleccionarMinuto(m: number) {
    minuto = m;
    actualizarValor();
  }

  function cambiarPeriodo(nuevoPeriodo: 'AM' | 'PM') {
    periodo = nuevoPeriodo;
    actualizarValor();
  }

  function aplicarAccesoRapido(horaStr: string) {
    value = horaStr;
    sincronizarDesdeValor();
    abierto = false;
  }

  const textoHoraFormateada = $derived.by(() => {
    if (!value) return '';
    const partes = value.split(':');
    if (partes.length < 2) return value;
    const h24 = parseInt(partes[0], 10);
    const m = partes[1];
    const sufijo = h24 >= 12 ? 'PM' : 'AM';
    let h = h24 % 12;
    if (h === 0) h = 12;
    return `${String(h).padStart(2, '0')}:${m} ${sufijo} (${value})`;
  });

  const anguloManecilla = $derived.by(() => {
    if (modo === 'horas') {
      return (hora12 % 12) * 30;
    } else {
      return (minuto % 60) * 6;
    }
  });

  let contenedorRef = $state<HTMLDivElement | null>(null);

  function alHacerClicFuera(event: MouseEvent) {
    if (contenedorRef && !contenedorRef.contains(event.target as Node)) {
      abierto = false;
    }
  }

  onMount(() => {
    sincronizarDesdeValor();
    window.addEventListener('click', alHacerClicFuera);
    return () => {
      window.removeEventListener('click', alHacerClicFuera);
    };
  });
</script>

<div class="relative" bind:this={contenedorRef}>
  <label for="hora-input-btn" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-2">
    {label}
  </label>

  <button
    id="hora-input-btn"
    type="button"
    {disabled}
    onclick={() => {
      sincronizarDesdeValor();
      abierto = !abierto;
    }}
    class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#D8CCC3] rounded-2xl text-sm text-left flex items-center justify-between text-[#0B1528] focus:outline-none focus:border-[#B8785E] transition-all cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed hover:bg-white"
    aria-haspopup="dialog"
    aria-expanded={abierto}
  >
    <div class="flex items-center gap-2.5 truncate">
      <svg class="w-4 h-4 text-[#B8785E] shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
      </svg>
      {#if textoHoraFormateada}
        <span class="font-medium text-[#0B1528] truncate">{textoHoraFormateada}</span>
      {:else}
        <span class="text-[#657082]">Elige la hora de inicio…</span>
      {/if}
    </div>
    <span class="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded-full bg-[#E6DED8] text-[#0B1528]">
      Reloj
    </span>
  </button>

  <input type="hidden" name="hora" {value} required />

  {#if horaFinEstimada}
    <p class="text-[11px] text-[#657082] mt-1.5">
      Hora de finalización estimada: <strong>{horaFinEstimada}</strong>
    </p>
  {/if}

  {#if abierto}
    <div
      class="absolute z-50 mt-2 left-0 sm:left-auto right-0 sm:right-auto w-full sm:w-80 bg-white border border-[#D8CCC3] rounded-3xl shadow-xl p-5 animate-in fade-in zoom-in-95 duration-150"
      role="dialog"
      aria-label="Selector de hora analógico"
    >
      <div class="flex items-center justify-between pb-3 border-b border-[#E6DED8] mb-3">
        <div class="flex items-baseline gap-1">
          <button
            type="button"
            onclick={() => (modo = 'horas')}
            class="text-2xl font-bold font-mono px-2 py-0.5 rounded-xl transition-colors cursor-pointer
              {modo === 'horas' ? 'bg-[#0B1528] text-white' : 'text-[#0B1528] hover:bg-[#FAF8F5]'}"
          >
            {String(hora12).padStart(2, '0')}
          </button>
          <span class="text-xl font-bold text-[#657082]">:</span>
          <button
            type="button"
            onclick={() => (modo = 'minutos')}
            class="text-2xl font-bold font-mono px-2 py-0.5 rounded-xl transition-colors cursor-pointer
              {modo === 'minutos' ? 'bg-[#0B1528] text-white' : 'text-[#0B1528] hover:bg-[#FAF8F5]'}"
          >
            {String(minuto).padStart(2, '0')}
          </button>
        </div>

        <div class="flex rounded-xl bg-[#FAF8F5] p-1 border border-[#D8CCC3] text-xs font-bold">
          <button
            type="button"
            onclick={() => cambiarPeriodo('AM')}
            class="px-2.5 py-1 rounded-lg transition-colors cursor-pointer
              {periodo === 'AM' ? 'bg-[#0B1528] text-white shadow-xs' : 'text-[#657082] hover:text-[#0B1528]'}"
          >
            AM
          </button>
          <button
            type="button"
            onclick={() => cambiarPeriodo('PM')}
            class="px-2.5 py-1 rounded-lg transition-colors cursor-pointer
              {periodo === 'PM' ? 'bg-[#0B1528] text-white shadow-xs' : 'text-[#657082] hover:text-[#0B1528]'}"
          >
            PM
          </button>
        </div>
      </div>

      <div class="relative w-56 h-56 mx-auto my-2 rounded-full bg-[#FAF8F5] border-2 border-[#D8CCC3] flex items-center justify-center select-none shadow-inner">
        <div class="absolute w-2.5 h-2.5 rounded-full bg-[#B8785E] z-20"></div>

        <div
          class="absolute w-0.5 bg-[#B8785E] origin-bottom z-10 transition-transform duration-200"
          style="height: 72px; bottom: 50%; transform: rotate({anguloManecilla}deg);"
        >
          <div class="w-6 h-6 rounded-full bg-[#B8785E] -top-3 -left-[11px] absolute flex items-center justify-center">
            <div class="w-1.5 h-1.5 rounded-full bg-white"></div>
          </div>
        </div>

        {#if modo === 'horas'}
          {#each horasReloj as h, idx}
            {@const angulo = (h % 12) * 30}
            {@const radio = 80}
            {@const x = Math.round(radio * Math.sin((angulo * Math.PI) / 180))}
            {@const y = Math.round(-radio * Math.cos((angulo * Math.PI) / 180))}
            <button
              type="button"
              onclick={() => seleccionarHora(h)}
              style="transform: translate({x}px, {y}px);"
              class="absolute w-7 h-7 rounded-full flex items-center justify-center text-xs font-semibold z-20 transition-all cursor-pointer
                {hora12 === h ? 'text-white font-bold' : 'text-[#0B1528] hover:bg-white hover:shadow-xs'}"
            >
              {h}
            </button>
          {/each}
        {:else}
          {#each minutosReloj as m}
            {@const angulo = m * 6}
            {@const radio = 80}
            {@const x = Math.round(radio * Math.sin((angulo * Math.PI) / 180))}
            {@const y = Math.round(-radio * Math.cos((angulo * Math.PI) / 180))}
            <button
              type="button"
              onclick={() => seleccionarMinuto(m)}
              style="transform: translate({x}px, {y}px);"
              class="absolute w-7 h-7 rounded-full flex items-center justify-center text-[11px] font-semibold z-20 transition-all cursor-pointer
                {minuto === m ? 'text-white font-bold' : 'text-[#0B1528] hover:bg-white hover:shadow-xs'}"
            >
              {String(m).padStart(2, '0')}
            </button>
          {/each}
        {/if}
      </div>

      <div class="mt-3 pt-2 border-t border-[#E6DED8]">
        <span class="text-[10px] font-bold uppercase tracking-wider text-[#657082] block mb-1.5">
          Horarios habituales:
        </span>
        <div class="grid grid-cols-4 gap-1">
          {#each accesosRapidos as acceso}
            <button
              type="button"
              onclick={() => aplicarAccesoRapido(acceso.valor)}
              class="px-1.5 py-1 rounded-lg border border-[#D8CCC3] hover:border-[#B8785E] hover:bg-[#FAF8F5] text-[10px] font-medium text-[#0B1528] text-center transition-colors cursor-pointer"
            >
              {acceso.label}
            </button>
          {/each}
        </div>
      </div>

      <div class="mt-3 pt-2.5 border-t border-[#E6DED8] flex items-center justify-between">
        <button
          type="button"
          onclick={() => (modo = modo === 'horas' ? 'minutos' : 'horas')}
          class="font-bold text-[#B8785E] hover:underline cursor-pointer text-[11px]"
        >
          {modo === 'horas' ? 'Cambiar a Minutos →' : '← Volver a Horas'}
        </button>
        <button
          type="button"
          onclick={() => {
            actualizarValor();
            abierto = false;
          }}
          class="px-3 py-1 bg-[#0B1528] text-white rounded-full font-bold text-[11px] hover:bg-[#182A4A] cursor-pointer"
        >
          Listo
        </button>
      </div>
    </div>
  {/if}
</div>
