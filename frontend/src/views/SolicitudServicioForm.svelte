<script lang="ts">
  import { onMount } from 'svelte';
  import type {
    Disponibilidad,
    ProveedorResumen,
    SlotHorario,
    SolicitudServicioRequest,
    SolicitudServicioResponse
  } from '../types/solicitud';
  import type { ServicioResponse } from '../types/service';
  import {
    crearSolicitud,
    obtenerDisponibilidadProveedor,
    obtenerProveedores,
    obtenerSlotsDisponibles
  } from '../services/solicitud';
  import CalendarPicker from '../components/CalendarPicker.svelte';
  import ClockPicker from '../components/ClockPicker.svelte';
  import { consultarPerfil } from '../services/client';
  import { obtenerDetalleServicio } from '../services/catalog';

  const HORIZONTE_RESERVA_DIAS = 90;
  const MARGEN_DESPLAZAMIENTO_MINUTOS = 30;

  let {
    accessToken,
    proveedorInicialId = null,
    servicioInicialId = null
  } = $props<{ accessToken: string; proveedorInicialId?: string | null; servicioInicialId?: string | null }>();

  let proveedores = $state<ProveedorResumen[]>([]);
  let proveedorSeleccionadoId = $state<string>('');
  let servicioSeleccionadoId = $state<string>('');
  let serviciosDisponibles = $state<ServicioResponse[]>([]);
  let disponibilidadesProveedor = $state<Disponibilidad[]>([]);
  let slotsDisponibles = $state<SlotHorario[]>([]);
  let cargandoSlots = $state<boolean>(false);

  let fecha = $state<string>('');
  let hora = $state<string>('');
  let direccion = $state<string>('');
  let barrio = $state<string>('');
  let informacionComplementaria = $state<string>('');
  let observaciones = $state<string>('');

  let cargandoDatos = $state<boolean>(true);
  let guardando = $state<boolean>(false);
  let mensajeExito = $state<string | null>(null);
  let mensajeError = $state<string | null>(null);
  let solicitudCreada = $state<SolicitudServicioResponse | null>(null);
  let insumosServicio = $state<string[]>([]);
  let fotosServicio = $state(0);
  let controladorProveedor: AbortController | null = null;
  let controladorServicio: AbortController | null = null;

  const periodosBloqueados = $derived(disponibilidadesProveedor
    .filter((d) => d.tipo === 'N' && d.fechaInicio && d.fechaFin)
    .map((d) => ({ inicio: d.fechaInicio as string, fin: d.fechaFin as string })));

  const fechaMaxima = $derived.by(() => {
    const d = new Date(Date.now() + HORIZONTE_RESERVA_DIAS * 86400000);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  });

  function claveZona(valor: string): string {
    return valor.normalize('NFD').replace(/\p{Diacritic}/gu, '').toLocaleLowerCase('es').trim();
  }

  const barrioFueraDeZonas = $derived.by(() => {
    const escrito = claveZona(barrio);
    if (!escrito || zonasProveedorActual.length === 0) return false;
    return !zonasProveedorActual.some((zona) => {
      const clave = claveZona(zona);
      return clave.includes(escrito) || escrito.includes(clave);
    });
  });

  $effect(() => {
    const id = servicioSeleccionadoId;
    controladorServicio?.abort();
    insumosServicio = [];
    fotosServicio = 0;
    if (!id) return;
    const controlador = new AbortController();
    controladorServicio = controlador;
    obtenerDetalleServicio(id, accessToken, controlador.signal)
      .then((detalle) => {
        if (controlador.signal.aborted) return;
        insumosServicio = detalle.insumos.map((insumo) => insumo.nombre);
        fotosServicio = detalle.multimedia.length;
      })
      .catch(() => undefined);
  });

  const diasSemanaNombres: Record<string, string> = {
    'L': 'Lunes',
    'M': 'Martes',
    'W': 'Miércoles',
    'J': 'Jueves',
    'V': 'Viernes',
    'S': 'Sábado',
    'D': 'Domingo'
  };

  const formatoPrecio = new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    maximumFractionDigits: 0
  });

  const servicioActual = $derived(
    serviciosDisponibles.find((s) => s.id === servicioSeleccionadoId) || null
  );

  const proveedorActual = $derived(
    proveedores.find((p) => p.id === proveedorSeleccionadoId) || null
  );

  const horaFinEstimada = $derived.by(() => {
    if (!hora || !servicioActual) return null;
    const partes = hora.split(':');
    if (partes.length < 2) return null;
    const h = parseInt(partes[0], 10);
    const m = parseInt(partes[1], 10);
    if (isNaN(h) || isNaN(m)) return null;

    const totalMinutos = h * 60 + m + servicioActual.duracionMinutos;
    const finalH = Math.floor(totalMinutos / 60) % 24;
    const finalM = totalMinutos % 60;
    return `${String(finalH).padStart(2, '0')}:${String(finalM).padStart(2, '0')}`;
  });

  const zonasProveedorActual = $derived.by<string[]>(() => {
    if (!proveedorActual) return [];
    if (proveedorActual.zonasAtencion && proveedorActual.zonasAtencion.length > 0) {
      return proveedorActual.zonasAtencion;
    }
    if (proveedorActual.zonaAtencion) {
      return proveedorActual.zonaAtencion.split(',').map((z) => z.trim()).filter(Boolean);
    }
    return [];
  });

  const diasAtencionProveedor = $derived.by<string[]>(() => {
    return disponibilidadesProveedor
      .filter((d) => d.tipo === 'D' && d.diaSemana)
      .map((d) => d.diaSemana as string);
  });

  const fechaMinimaHoy = $derived.by(() => {
    const d = new Date();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  });

  $effect(() => {
    const provId = proveedorSeleccionadoId;
    const servId = servicioSeleccionadoId;
    const fechaSel = fecha;

    if (!provId || !servId || !fechaSel) {
      slotsDisponibles = [];
      hora = '';
      cargandoSlots = false;
      return;
    }

    let cancelado = false;
    cargandoSlots = true;
    obtenerSlotsDisponibles(provId, servId, fechaSel, accessToken)
      .then((slots) => {
        if (cancelado) return;
        slotsDisponibles = slots;
        if (hora && !slots.some((s) => s.horaInicio === hora)) {
          hora = '';
        }
      })
      .catch(() => {
        if (cancelado) return;
        slotsDisponibles = [];
        hora = '';
      })
      .finally(() => {
        if (!cancelado) {
          cargandoSlots = false;
        }
      });

    return () => {
      cancelado = true;
    };
  });

  function seleccionarZonaSugerida(zona: string) {
    barrio = zona;
  }

  onMount(async () => {
    cargandoDatos = true;
    try {
      proveedores = await obtenerProveedores(accessToken);
      if (proveedorInicialId && proveedores.some((p) => p.id === proveedorInicialId)) {
        proveedorSeleccionadoId = proveedorInicialId;
        await alCambiarProveedor();
        if (servicioInicialId && serviciosDisponibles.some((s) => s.id === servicioInicialId)) {
          servicioSeleccionadoId = servicioInicialId;
        }
      }
      try {
        const perfil = await consultarPerfil(accessToken);
        direccion = perfil.direccionAtencion ?? '';
        barrio = perfil.barrioComuna ?? '';
      } catch {
        mensajeError = 'No fue posible precargar tu dirección y barrio. Puedes ingresarlos manualmente.';
      }
    } catch (err) {
      mensajeError = err instanceof Error ? err.message : 'Error al cargar lista de proveedores.';
    } finally {
      cargandoDatos = false;
    }
  });

  async function alCambiarProveedor() {
    controladorProveedor?.abort();
    const controlador = new AbortController();
    controladorProveedor = controlador;
    servicioSeleccionadoId = '';
    disponibilidadesProveedor = [];
    slotsDisponibles = [];
    hora = '';
    fecha = '';
    mensajeExito = null;
    mensajeError = null;
    solicitudCreada = null;
    const prov = proveedores.find((p) => p.id === proveedorSeleccionadoId);
    serviciosDisponibles = prov ? prov.servicios : [];

    if (proveedorSeleccionadoId) {
      try {
        const disponibilidad = await obtenerDisponibilidadProveedor(
          proveedorSeleccionadoId,
          accessToken,
          controlador.signal
        );
        if (!controlador.signal.aborted) disponibilidadesProveedor = disponibilidad;
      } catch {
        if (!controlador.signal.aborted) disponibilidadesProveedor = [];
      }
    }
  }

  async function handleSubmit(event: SubmitEvent) {
    event.preventDefault();
    mensajeExito = null;
    mensajeError = null;
    solicitudCreada = null;

    if (direccion.trim() && !/\p{L}/u.test(direccion)) {
      mensajeError = 'La dirección debe contener letras (por ejemplo, Calle 5 # 10-20).';
      return;
    }
    if (barrio.trim() && !/\p{L}/u.test(barrio)) {
      mensajeError = 'El barrio debe contener letras.';
      return;
    }
    if (direccion.trim() && direccion.trim().length < 5) {
      mensajeError = 'La dirección debe tener al menos 5 caracteres.';
      return;
    }
    if (barrio.trim() && barrio.trim().length < 3) {
      mensajeError = 'El barrio o sector debe tener al menos 3 caracteres.';
      return;
    }

    if (!proveedorSeleccionadoId) {
      mensajeError = 'Por favor selecciona un proveedor.';
      return;
    }
    if (!servicioSeleccionadoId) {
      mensajeError = 'Por favor selecciona un servicio.';
      return;
    }
    if (!fecha || !hora) {
      mensajeError = 'Por favor selecciona la fecha y un bloque horario disponible.';
      return;
    }
    if (!direccion.trim()) {
      mensajeError = 'Por favor ingresa la dirección de atención.';
      return;
    }
    if (!barrio.trim()) {
      mensajeError = 'Por favor ingresa el barrio o sector.';
      return;
    }

    const fechaHora = `${fecha}T${hora}:00`;

    const requestPayload: SolicitudServicioRequest = {
      proveedorId: proveedorSeleccionadoId,
      servicioId: servicioSeleccionadoId,
      fechaHora,
      direccion: direccion.trim(),
      barrio: barrio.trim(),
      informacionComplementaria: informacionComplementaria.trim() || undefined,
      observaciones: observaciones.trim() || undefined
    };

    guardando = true;
    try {
      solicitudCreada = await crearSolicitud(requestPayload, accessToken);
      mensajeExito = `¡Solicitud registrada con éxito! Tu servicio está en estado "Pendiente" y conservará las tarifas vigentes acordadas.`;

      proveedorSeleccionadoId = '';
      servicioSeleccionadoId = '';
      serviciosDisponibles = [];
      disponibilidadesProveedor = [];
      slotsDisponibles = [];
      fecha = '';
      hora = '';
      informacionComplementaria = '';
      observaciones = '';
    } catch (err) {
      mensajeError = err instanceof Error ? err.message : 'Error al registrar la solicitud.';
    } finally {
      guardando = false;
    }
  }
</script>

<div class="max-w-3xl mx-auto px-4 py-8">
  <div class="bg-[#1C1B26] border border-[#34313F] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-6 sm:p-10">
    <div class="border-b border-[#34313F] pb-6 mb-8">
      <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#8060FF]">
        Agendamiento a Domicilio • HU-012
      </span>
      <h1 class=" text-3xl font-extrabold text-[#F7F5FC] tracking-tight mt-2">
        Crear Solicitud de Servicio
      </h1>
      <p class="text-[#A5A1B3] text-sm mt-2 leading-relaxed">
        Selecciona un especialista de bienestar y el servicio que deseas recibir a domicilio en Santiago de Cali. Conservarás las condiciones del catálogo vigentes al momento del envío.
      </p>
    </div>

    {#if mensajeError}
      <div class="mb-6 p-4 bg-[#20202B] border border-[#FF5597]/50 text-[#FF5597] rounded-2xl text-sm flex items-start gap-3" role="alert">
        <svg class="w-5 h-5 text-[#FF5597] shrink-0 mt-0.5" viewBox="0 0 20 20" fill="currentColor">
          <path fill-rule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zM8.28 7.22a.75.75 0 00-1.06 1.06L8.94 10l-1.72 1.72a.75.75 0 101.06 1.06L10 11.06l1.72 1.72a.75.75 0 101.06-1.06L11.06 10l1.72-1.72a.75.75 0 00-1.06-1.06L10 8.94 8.28 7.22z" clip-rule="evenodd" />
        </svg>
        <span>{mensajeError}</span>
      </div>
    {/if}

    {#if mensajeExito && solicitudCreada}
      <div class="mb-8 p-6 bg-[#20202B] border border-[#8060FF] rounded-3xl text-[#F7F5FC]" role="status">
        <div class="flex items-center gap-2 mb-3">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-[#35D6D0]"></span>
          <h3 class="font-bold text-base text-[#F7F5FC]">{mensajeExito}</h3>
        </div>
        <div class="mt-4 pt-4 border-t border-[#34313F] grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
          <div>
            <span class="text-[#A5A1B3] block">Código de Solicitud:</span>
            <span class="font-mono font-bold text-[#F7F5FC] text-[11px] break-all">{solicitudCreada.id}</span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Estado inicial:</span>
            <span class="inline-block px-2.5 py-0.5 mt-0.5 font-bold rounded-full bg-[#8060FF] text-[#F7F5FC]">
              {solicitudCreada.estado}
            </span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Servicio Solicitado (Snapshot):</span>
            <span class="font-bold text-[#F7F5FC]">{solicitudCreada.servicioNombre}</span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Tarifa Congelada:</span>
            <span class="font-bold text-[#8060FF]">{formatoPrecio.format(solicitudCreada.servicioPrecio)}</span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Periodo Calculado:</span>
            <span class="font-bold text-[#F7F5FC]">
              {solicitudCreada.fechaHoraInicio.replace('T', ' ')} a {solicitudCreada.fechaHoraFin.substring(11, 16)} ({solicitudCreada.servicioDuracionMinutos} min)
            </span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Lugar de Atención:</span>
            <span class="font-bold text-[#F7F5FC]">{solicitudCreada.direccionAtencion}, {solicitudCreada.barrio}</span>
          </div>
          {#if solicitudCreada.zonasAtencionProveedor && solicitudCreada.zonasAtencionProveedor.length > 0}
            <div class="col-span-1 sm:col-span-2 pt-2 border-t border-[#34313F]">
              <span class="text-[#A5A1B3] block">Zonas Generales de Atención del Especialista (HU-005):</span>
              <div class="flex flex-wrap gap-1.5 mt-1">
                {#each solicitudCreada.zonasAtencionProveedor as z}
                  <span class="px-2.5 py-0.5 bg-[#20202B] border border-[#35D6D0]/60 text-[#35D6D0] rounded-full font-medium text-[11px]">
                    📍 {z}
                  </span>
                {/each}
              </div>
              <p class="text-[10.5px] text-[#A5A1B3] mt-1.5 italic">
                {solicitudCreada.notaOrientativaZona || 'Información orientativa para coordinar el domicilio. Sin cálculo automático de distancias ni validación de cobertura.'}
              </p>
            </div>
          {/if}
        </div>
      </div>
    {/if}

    <form onsubmit={handleSubmit} class="space-y-6">
      <div class="grid grid-cols-1 sm:grid-cols-2 gap-6">
        <div>
          <label for="proveedor" class="block text-xs font-bold uppercase tracking-wider text-[#F7F5FC] mb-2">
            Proveedor / Especialista *
          </label>
          <select
            id="proveedor"
            bind:value={proveedorSeleccionadoId}
            onchange={alCambiarProveedor}
            disabled={cargandoDatos || guardando}
            class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-2xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] transition-colors"
            required
          >
            <option value="">Selecciona un especialista…</option>
            {#each proveedores as p}
              <option value={p.id}>
                {p.nombreCompleto}{p.zonaAtencion ? ` (${p.zonaAtencion})` : ''}
              </option>
            {/each}
          </select>
          {#if proveedorActual?.descripcionPerfil}
            <p class="text-[11px] text-[#A5A1B3] mt-1.5 italic">
              "{proveedorActual.descripcionPerfil}"
            </p>
          {/if}
        </div>

        <div>
          <label for="servicio" class="block text-xs font-bold uppercase tracking-wider text-[#F7F5FC] mb-2">
            Servicio a Domicilio *
          </label>
          <select
            id="servicio"
            bind:value={servicioSeleccionadoId}
            disabled={!proveedorSeleccionadoId || guardando}
            class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-2xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] transition-colors disabled:opacity-60"
            required
          >
            <option value="">
              {#if !proveedorSeleccionadoId}
                Primero selecciona un proveedor…
              {:else if serviciosDisponibles.length === 0}
                El proveedor no tiene servicios activos
              {:else}
                Selecciona un servicio…
              {/if}
            </option>
            {#each serviciosDisponibles as s}
              <option value={s.id}>
                {s.nombre} — {formatoPrecio.format(s.precio)} ({s.duracionMinutos} min)
              </option>
            {/each}
          </select>
        </div>
      </div>

      {#if proveedorActual}
        <div class="p-4 bg-[#20202B] border border-[#35D6D0]/40 rounded-2xl text-xs space-y-2">
          <div class="flex items-center justify-between flex-wrap gap-2">
            <div class="flex items-center gap-2 font-bold text-[#F7F5FC]">
              <span class="inline-block w-2.5 h-2.5 rounded-full bg-[#35D6D0]"></span>
              <span>Zonas Generales de Atención del Especialista (HU-005)</span>
            </div>
            <span class="text-[10px] uppercase font-bold tracking-wider px-2 py-0.5 bg-[#35D6D0]/15 text-[#35D6D0] rounded-full">
              Informativo / Orientativo
            </span>
          </div>

          {#if zonasProveedorActual.length > 0}
            <div class="flex flex-wrap items-center gap-1.5 pt-1">
              <span class="text-[11px] text-[#A5A1B3]">Zonas de cobertura orientativa:</span>
              {#each zonasProveedorActual as zona}
                <button
                  type="button"
                  onclick={() => seleccionarZonaSugerida(zona)}
                  title="Haz clic para seleccionar este sector en el formulario"
                  class="px-2.5 py-0.5 bg-[#1C1B26] border border-[#35D6D0]/60 hover:border-[#35D6D0] hover:bg-[#35D6D0]/10 text-[11px] text-[#F7F5FC] rounded-full transition-colors cursor-pointer"
                >
                  📍 {zona}
                </button>
              {/each}
            </div>
          {:else}
            <p class="text-[11px] text-[#A5A1B3]">
              El especialista atiende en Santiago de Cali y coordinará la ubicación exacta contigo tras registrar la solicitud.
            </p>
          {/if}

          <p class="text-[10.5px] text-[#A5A1B3] leading-tight pt-1 border-t border-[#35D6D0]/40">
            ℹ️ Carácter exclusivamente orientativo: Estas zonas orientan a los clientes sobre los sectores habituales del especialista. Puedes indicar libremente tu dirección y barrio en Cali; el sistema no calcula distancias ni restringe la creación de la solicitud.
          </p>
        </div>
      {/if}

      {#if servicioActual}
        <div class="p-4 bg-[#20202B] border border-[#34313F] rounded-2xl flex flex-wrap justify-between items-center gap-3 text-xs">
          <div>
            <span class="text-[#A5A1B3] block text-[11px]">Categoría</span>
            <span class="font-bold text-[#F7F5FC]">{servicioActual.categoria}</span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block text-[11px]">Duración Estimada</span>
            <span class="font-bold text-[#F7F5FC]">{servicioActual.duracionMinutos} minutos</span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block text-[11px]">Tarifa Oficial</span>
            <span class="font-bold text-[#8060FF] text-sm">{formatoPrecio.format(servicioActual.precio)}</span>
          </div>
          {#if servicioActual.descripcion}
            <div class="w-full pt-2 border-t border-[#34313F] text-[#A5A1B3] text-[11px]">
              {servicioActual.descripcion}
            </div>
          {/if}
          <div class="w-full pt-2 border-t border-[#34313F] text-[11px]">
            <span class="text-[#A5A1B3] block mb-1">Insumos incluidos</span>
            {#if insumosServicio.length > 0}
              <span class="text-[#F7F5FC]">{insumosServicio.join(', ')}</span>
            {:else}
              <span class="text-[#A5A1B3]">El proveedor no registró insumos para este servicio.</span>
            {/if}
            {#if fotosServicio > 0}
              <span class="block text-[#A5A1B3] mt-1">📷 {fotosServicio} {fotosServicio === 1 ? 'foto o video' : 'fotos o videos'} en la ficha del servicio (Explorar Catálogo → Ver detalle).</span>
            {/if}
          </div>
          <p class="w-full pt-2 border-t border-[#34313F] text-[11px] text-[#A5A1B3]">
            ⏱️ Entre una cita y otra el proveedor reserva {MARGEN_DESPLAZAMIENTO_MINUTOS} minutos para desplazarse. Es un margen estándar: si vives lejos de su zona, coordina la llegada en las observaciones.
          </p>
        </div>
      {/if}

      {#if disponibilidadesProveedor.length > 0}
        <div class="p-4 bg-[#20202B] border border-[#8060FF]/40 rounded-2xl text-xs">
          <span class="font-bold text-[#F7F5FC] block mb-1">
            Horarios de disponibilidad registrados por el proveedor:
          </span>
          <div class="flex flex-wrap gap-2 mt-1.5">
            {#each disponibilidadesProveedor as d}
              <span class="px-2.5 py-1 bg-[#1C1B26] border border-[#8060FF]/40 rounded-full text-[11px] text-[#F7F5FC] font-medium">
                {#if d.tipo === 'D' && d.diaSemana && d.horaInicio && d.horaFin}
                  {diasSemanaNombres[d.diaSemana] || `Día ${d.diaSemana}`}: {d.horaInicio.substring(0, 5)} - {d.horaFin.substring(0, 5)}
                {:else if d.tipo === 'N' && d.fechaInicio && d.fechaFin}
                  No disponible: {d.fechaInicio} a {d.fechaFin}
                {/if}
              </span>
            {/each}
          </div>
        </div>
      {/if}

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-6">
        {#key proveedorSeleccionadoId}
          <CalendarPicker
            bind:value={fecha}
            minDate={fechaMinimaHoy}
            maxDate={fechaMaxima}
            disabled={guardando}
            diasDisponibles={diasAtencionProveedor}
            {periodosBloqueados}
          />
        {/key}

        <ClockPicker
          bind:value={hora}
          disabled={guardando}
          {horaFinEstimada}
          {slotsDisponibles}
          {cargandoSlots}
          requiereSeleccionPrevia={!proveedorSeleccionadoId || !servicioSeleccionadoId || !fecha}
        />
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-6">
        <div>
          <label for="direccion" class="block text-xs font-bold uppercase tracking-wider text-[#F7F5FC] mb-2">
            Dirección de Atención *
          </label>
          <input
            type="text"
            id="direccion"
            bind:value={direccion}
            placeholder="Ej. Calle 5 # 38 - 25"
            disabled={guardando}
            minlength="5"
            maxlength="100"
            class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-2xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] transition-colors"
            required
          />
        </div>

        <div>
          <label for="barrio" class="block text-xs font-bold uppercase tracking-wider text-[#F7F5FC] mb-2">
            Barrio o Sector (Cali) *
          </label>
          <input
            type="text"
            id="barrio"
            bind:value={barrio}
            placeholder="Ej. Tequendama, San Fernando, Granada"
            disabled={guardando}
            minlength="3"
            maxlength="50"
            class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-2xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] transition-colors"
            required
          />
          {#if barrioFueraDeZonas}
            <p class="mt-2 text-[11px] text-[#A5A1B3] p-2.5 rounded-xl border border-[#8060FF]/40 bg-[#20202B]">
              ℹ️ Aviso orientativo: "{barrio.trim()}" no aparece entre las zonas que declaró este proveedor ({zonasProveedorActual.join(', ')}). Puedes enviar la solicitud igual; el proveedor decide si la atiende.
            </p>
          {/if}
          {#if zonasProveedorActual.length > 0}
            <div class="mt-1.5 flex flex-wrap items-center gap-1.5 text-[11px] text-[#A5A1B3]">
              <span>Zonas orientativas del especialista:</span>
              {#each zonasProveedorActual as zona}
                <button
                  type="button"
                  onclick={() => seleccionarZonaSugerida(zona)}
                  class="underline text-[#F7F5FC] hover:text-[#8060FF] text-[10.5px] cursor-pointer"
                >
                  {zona}
                </button>
              {/each}
            </div>
          {/if}
        </div>
      </div>

      <div>
        <label for="complemento" class="block text-xs font-bold uppercase tracking-wider text-[#F7F5FC] mb-2">
          Información Complementaria del Lugar (Opcional)
        </label>
        <input
          type="text"
          id="complemento"
          bind:value={informacionComplementaria}
          placeholder="Ej. Edificio Las Palmas, Apto 401, Torre B"
          disabled={guardando}
          maxlength="255"
          class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-2xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] transition-colors"
        />
      </div>

      <div>
        <label for="observaciones" class="block text-xs font-bold uppercase tracking-wider text-[#F7F5FC] mb-2">
          Observaciones para el Especialista (Opcional)
        </label>
        <textarea
          id="observaciones"
          bind:value={observaciones}
          rows="3"
          placeholder="Ej. Disponer de espacio iluminado para camilla portátil; timbre no funciona."
          disabled={guardando}
          maxlength="255"
          class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-2xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] transition-colors resize-none"
        ></textarea>
      </div>

      <div class="pt-4 border-t border-[#34313F] flex flex-col sm:flex-row items-center justify-between gap-4">
        <p class="text-xs text-[#A5A1B3]">
          Al confirmar, se enviará la solicitud al especialista en estado <strong>Pendiente</strong>.
        </p>

        <button
          type="submit"
          disabled={guardando || cargandoDatos}
          class="w-full sm:w-auto px-8 py-3.5 bg-[#8060FF] text-[#F7F5FC] hover:bg-[#6f4ef2] disabled:opacity-50 text-xs font-bold uppercase tracking-widest rounded-full shadow-sm transition-colors cursor-pointer"
        >
          {guardando ? 'Registrando…' : 'Crear Solicitud de Servicio'}
        </button>
      </div>
    </form>
  </div>
</div>
