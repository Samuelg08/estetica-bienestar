<script lang="ts">
  import { onMount } from 'svelte';
  import type { SlotHorario } from '../types/solicitud';

  let {
    value = $bindable(''),
    disabled = false,
    label = 'Hora de Inicio *',
    horaFinEstimada = null,
    slotsDisponibles = [],
    cargandoSlots = false,
    requiereSeleccionPrevia = false
  } = $props<{
    value: string;
    disabled?: boolean;
    label?: string;
    horaFinEstimada?: string | null;
    slotsDisponibles?: SlotHorario[];
    cargandoSlots?: boolean;
    requiereSeleccionPrevia?: boolean;
  }>();

  let abierto = $state(false);
  let contenedorRef = $state<HTMLDivElement | null>(null);

  function formatearHora12(hora24: string): string {
    const partes = hora24.split(':');
    if (partes.length < 2) return hora24;
    const h24 = parseInt(partes[0], 10);
    const m = partes[1];
    if (isNaN(h24)) return hora24;
    const sufijo = h24 >= 12 ? 'PM' : 'AM';
    let h = h24 % 12;
    if (h === 0) h = 12;
    return `${String(h).padStart(2, '0')}:${m} ${sufijo}`;
  }

  const textoHoraFormateada = $derived.by(() => {
    if (!value) return '';
    return `${formatearHora12(value)} (${value})`;
  });

  function seleccionarSlot(horaStr: string) {
    value = horaStr;
    abierto = false;
  }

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
  <label for="hora-input-btn" class="block text-xs font-bold uppercase tracking-wider text-[#F7F5FC] mb-2">
    {label}
  </label>

  <button
    id="hora-input-btn"
    type="button"
    disabled={disabled || requiereSeleccionPrevia || cargandoSlots}
    onclick={() => {
      abierto = !abierto;
    }}
    class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-2xl text-sm text-left flex items-center justify-between text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] transition-all cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed hover:bg-[#20202B]"
    aria-haspopup="dialog"
    aria-expanded={abierto}
  >
    <div class="flex items-center gap-2.5 truncate">
      <svg class="w-4 h-4 text-[#8060FF] shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
      </svg>
      {#if cargandoSlots}
        <span class="text-[#A5A1B3]">Calculando bloques disponibles…</span>
      {:else if requiereSeleccionPrevia}
        <span class="text-[#A5A1B3]">Selecciona proveedor, servicio y fecha…</span>
      {:else if textoHoraFormateada}
        <span class="font-medium text-[#F7F5FC] truncate">{textoHoraFormateada}</span>
      {:else if slotsDisponibles.length === 0}
        <span class="text-[#FF5597] font-medium">Sin bloques disponibles en esta fecha</span>
      {:else}
        <span class="text-[#A5A1B3]">Elige un bloque horario ({slotsDisponibles.length} disponibles)…</span>
      {/if}
    </div>
    <span class="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded-full bg-[#34313F] text-[#F7F5FC] shrink-0">
      Bloques 30m
    </span>
  </button>

  <input type="hidden" name="hora" {value} required />

  {#if horaFinEstimada}
    <p class="text-[11px] text-[#A5A1B3] mt-1.5">
      Finalización del servicio: <strong>{horaFinEstimada}</strong> <span class="text-[10px] opacity-80">(+30 min margen de traslado entre citas)</span>
    </p>
  {/if}

  {#if abierto}
    <div
      class="absolute z-50 mt-2 left-0 right-0 sm:w-96 bg-[#1C1B26] border border-[#34313F] rounded-3xl shadow-xl p-5 animate-in fade-in zoom-in-95 duration-150"
      role="dialog"
      aria-label="Selector de bloques horarios disponibles"
    >
      <div class="pb-3 border-b border-[#34313F] mb-3 flex items-center justify-between">
        <div>
          <span class="text-xs font-bold uppercase tracking-wider text-[#F7F5FC] block">
            Horarios Disponibles
          </span>
          <span class="text-[11px] text-[#A5A1B3]">
            Intervalos optimizados con margen de 30 min entre citas
          </span>
        </div>
        <button
          type="button"
          onclick={() => (abierto = false)}
          class="text-xs font-bold text-[#A5A1B3] hover:text-[#F7F5FC] px-2 py-1 cursor-pointer"
        >
          Cerrar
        </button>
      </div>

      {#if slotsDisponibles.length === 0}
        <div class="py-6 text-center text-xs text-[#A5A1B3] space-y-1.5">
          <p class="font-bold text-[#F7F5FC]">No hay bloques horarios libres para este día</p>
          <p>Por favor selecciona otra fecha en el calendario o verifica las franjas del proveedor.</p>
        </div>
      {:else}
        <div class="grid grid-cols-2 sm:grid-cols-3 gap-2 max-h-60 overflow-y-auto pr-1">
          {#each slotsDisponibles as slot (slot.horaInicio)}
            {@const seleccionado = value === slot.horaInicio}
            <button
              type="button"
              onclick={() => seleccionarSlot(slot.horaInicio)}
              class="px-3 py-2.5 rounded-xl border text-left transition-all cursor-pointer flex flex-col justify-center
                {seleccionado
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF] shadow-xs'
                  : 'bg-[#20202B] text-[#F7F5FC] border-[#34313F] hover:border-[#8060FF] hover:bg-[#20202B]'}"
            >
              <span class="text-xs font-bold font-mono">{formatearHora12(slot.horaInicio)}</span>
              <span class="text-[10px] {seleccionado ? 'text-[#A5A1B3]/50' : 'text-[#A5A1B3]'}">
                {slot.horaInicio} – {slot.horaFin}
              </span>
            </button>
          {/each}
        </div>
      {/if}
    </div>
  {/if}
</div>

