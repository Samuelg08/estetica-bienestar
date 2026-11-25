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
  import type { DetalleServicioPublico } from '../types/catalog';
  import {
    crearSolicitud,
    obtenerDisponibilidadProveedor,
    obtenerProveedores,
    obtenerSlotsDisponibles
  } from '../services/solicitud';
  import { obtenerDetalleServicio } from '../services/catalog';
  import { consultarPerfil } from '../services/client';
  import CalendarPicker from '../components/CalendarPicker.svelte';
  import ClockPicker from '../components/ClockPicker.svelte';
  import {
    HORIZONTE_MAXIMO_DIAS,
    fechaActualCaliISO,
    formatearFechaHoraCali,
    sumarDiasISO
  } from '../lib/fecha';

  let {
    accessToken,
    onVerDetalleServicio
  } = $props<{
    accessToken: string;
    onVerDetalleServicio?: (servicioId: string) => void;
  }>();

  let proveedores = $state<ProveedorResumen[]>([]);
  let proveedorSeleccionadoId = $state<string>('');
  let servicioSeleccionadoId = $state<string>('');
  let serviciosDisponibles = $state<ServicioResponse[]>([]);
  let disponibilidadesProveedor = $state<Disponibilidad[]>([]);
  let slotsDisponibles = $state<SlotHorario[]>([]);
  let detalleServicio = $state<DetalleServicioPublico | null>(null);
  let imagenesConError = $state<Record<string, boolean>>({});

  let cargandoSlots = $state<boolean>(false);
  let cargandoDetalleServicio = $state<boolean>(false);
  let cargandoDatos = $state<boolean>(true);
  let guardando = $state<boolean>(false);

  let fecha = $state<string>('');
  let hora = $state<string>('');
  let direccion = $state<string>('');
  let barrio = $state<string>('');
  let informacionComplementaria = $state<string>('');
  let observaciones = $state<string>('');

  let mensajeExito = $state<string | null>(null);
  let mensajeError = $state<string | null>(null);
  let errorDisponibilidad = $state<string | null>(null);
  let errorSlots = $state<string | null>(null);
  let solicitudCreada = $state<SolicitudServicioResponse | null>(null);

  let controladorDisponibilidad: AbortController | null = null;

  const PATRON_DIRECCION = /^(?=.*[\p{L}])[\p{L}\p{N}\s#.,\-/º°]{5,100}$/u;
  const PATRON_BARRIO = /^(?=.*[\p{L}])[\p{L}\p{N}\s.,\-/()]{3,50}$/u;

  const diasSemanaNombres: Record<string, string> = {
    L: 'Lunes',
    M: 'Martes',
    W: 'Miércoles',
    J: 'Jueves',
    V: 'Viernes',
    S: 'Sábado',
    D: 'Domingo'
  };

  const formatoPrecio = new Intl.NumberFormat('es-CO', {
    style: 'currency',
    currency: 'COP',
    minimumFractionDigits: 0,
    maximumFractionDigits: 2
  });

  const servicioActual = $derived(
    serviciosDisponibles.find((s) => s.id === servicioSeleccionadoId) || null
  );

  const proveedorActual = $derived(
    proveedores.find((p) => p.id === proveedorSeleccionadoId) || null
  );

  const horaFinEstimada = $derived.by(() => {
    if (!hora || !servicioActual) return null;
    const slotEncontrado = slotsDisponibles.find((s) => s.horaInicio === hora);
    if (slotEncontrado) {
      return slotEncontrado.horaFin;
    }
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

  const periodosNoDisponiblesProveedor = $derived.by(() => {
    return disponibilidadesProveedor
      .filter((d): d is Disponibilidad & { fechaInicio: string; fechaFin: string } =>
        d.tipo === 'N' && Boolean(d.fechaInicio) && Boolean(d.fechaFin)
      )
      .map((d) => ({ fechaInicio: d.fechaInicio, fechaFin: d.fechaFin }));
  });

  const fechaMinimaHoy = $derived.by(() => fechaActualCaliISO());
  const fechaMaximaPermitida = $derived.by(() => sumarDiasISO(fechaMinimaHoy, HORIZONTE_MAXIMO_DIAS));

  function normalizarTextoZona(texto: string): string {
    return texto
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase()
      .trim();
  }

  const barrioFueraDeZonasOrientativas = $derived.by(() => {
    const barrioNormalizado = normalizarTextoZona(barrio);
    if (!proveedorActual || zonasProveedorActual.length === 0 || barrioNormalizado.length < 3) {
      return false;
    }
    const coincide = zonasProveedorActual.some((zona) => {
      const zonaNormalizada = normalizarTextoZona(zona);
      return (
        zonaNormalizada.length > 0 &&
        (zonaNormalizada.includes(barrioNormalizado) || barrioNormalizado.includes(zonaNormalizada))
      );
    });
    return !coincide;
  });

  function esUrlHttpSegura(url: string): boolean {
    return /^https?:\/\//i.test(url.trim());
  }

  function marcarErrorImagen(id: string): void {
    imagenesConError = { ...imagenesConError, [id]: true };
  }

  $effect(() => {
    const servId = servicioSeleccionadoId;
    if (!servId) {
      detalleServicio = null;
      cargandoDetalleServicio = false;
      imagenesConError = {};
      return;
    }

    const controller = new AbortController();
    cargandoDetalleServicio = true;
    imagenesConError = {};
    obtenerDetalleServicio(servId, accessToken, controller.signal)
      .then((detalle) => {
        if (controller.signal.aborted) return;
        detalleServicio = detalle;
      })
      .catch((err) => {
        if (controller.signal.aborted || (err instanceof DOMException && err.name === 'AbortError')) {
          return;
        }
        detalleServicio = null;
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          cargandoDetalleServicio = false;
        }
      });

    return () => {
      controller.abort();
    };
  });

  $effect(() => {
    const provId = proveedorSeleccionadoId;
    const servId = servicioSeleccionadoId;
    const fechaSel = fecha;

    if (!provId || !servId || !fechaSel) {
      slotsDisponibles = [];
      hora = '';
      errorSlots = null;
      cargandoSlots = false;
      return;
    }

    const controller = new AbortController();
    cargandoSlots = true;
    errorSlots = null;
    obtenerSlotsDisponibles(provId, servId, fechaSel, accessToken, controller.signal)
      .then((slots) => {
        if (controller.signal.aborted) return;
        slotsDisponibles = slots;
        if (hora && !slots.some((s) => s.horaInicio === hora)) {
          hora = '';
        }
      })
      .catch((err) => {
        if (controller.signal.aborted || (err instanceof DOMException && err.name === 'AbortError')) {
          return;
        }
        slotsDisponibles = [];
        hora = '';
        errorSlots = err instanceof Error ? err.message : 'No se pudieron consultar los horarios.';
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          cargandoSlots = false;
        }
      });

    return () => {
      controller.abort();
    };
  });

  function seleccionarZonaSugerida(zona: string) {
    barrio = zona;
  }

  onMount(() => {
    void (async () => {
      cargandoDatos = true;
      try {
        proveedores = await obtenerProveedores(accessToken);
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
    })();

    return () => {
      controladorDisponibilidad?.abort();
    };
  });

  async function alCambiarProveedor() {
    controladorDisponibilidad?.abort();
    controladorDisponibilidad = null;

    servicioSeleccionadoId = '';
    fecha = '';
    hora = '';
    disponibilidadesProveedor = [];
    slotsDisponibles = [];
    detalleServicio = null;
    imagenesConError = {};
    mensajeExito = null;
    solicitudCreada = null;
    mensajeError = null;
    errorDisponibilidad = null;
    errorSlots = null;

    const prov = proveedores.find((p) => p.id === proveedorSeleccionadoId);
    serviciosDisponibles = prov ? prov.servicios : [];

    if (!proveedorSeleccionadoId) {
      return;
    }

    const controller = new AbortController();
    controladorDisponibilidad = controller;
    try {
      const respuesta = await obtenerDisponibilidadProveedor(
        proveedorSeleccionadoId,
        accessToken,
        controller.signal
      );
      if (controller.signal.aborted) return;
      disponibilidadesProveedor = respuesta;
    } catch (err) {
      if (controller.signal.aborted || (err instanceof DOMException && err.name === 'AbortError')) {
        return;
      }
      disponibilidadesProveedor = [];
      errorDisponibilidad =
        err instanceof Error ? err.message : 'No fue posible consultar la disponibilidad del especialista.';
    }
  }

  async function handleSubmit(event: SubmitEvent) {
    event.preventDefault();
    mensajeExito = null;
    mensajeError = null;
    solicitudCreada = null;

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
    if (fecha < fechaMinimaHoy || fecha > fechaMaximaPermitida) {
      mensajeError = `La fecha de la cita debe estar entre hoy y los próximos ${HORIZONTE_MAXIMO_DIAS} días.`;
      return;
    }

    const direccionLimpia = direccion.trim();
    const barrioLimpio = barrio.trim();
    if (!direccionLimpia || !PATRON_DIRECCION.test(direccionLimpia)) {
      mensajeError =
        'Ingresa una dirección legible en Santiago de Cali con letras y entre 5 y 100 caracteres (ej. Calle 5 # 38 - 25).';
      return;
    }
    if (!barrioLimpio || !PATRON_BARRIO.test(barrioLimpio)) {
      mensajeError =
        'Ingresa un nombre de barrio o comuna legible con letras y entre 3 y 50 caracteres (ej. Tequendama).';
      return;
    }

    const fechaHora = `${fecha}T${hora}:00`;

    const requestPayload: SolicitudServicioRequest = {
      proveedorId: proveedorSeleccionadoId,
      servicioId: servicioSeleccionadoId,
      fechaHora,
      direccion: direccionLimpia,
      barrio: barrioLimpio,
      informacionComplementaria: informacionComplementaria.trim() || undefined,
      observaciones: observaciones.trim() || undefined
    };

    guardando = true;
    try {
      solicitudCreada = await crearSolicitud(requestPayload, accessToken);
      mensajeExito =
        'Solicitud registrada con éxito. Tu servicio quedó en estado "Pendiente" con las condiciones vigentes acordadas.';

      proveedorSeleccionadoId = '';
      servicioSeleccionadoId = '';
      serviciosDisponibles = [];
      disponibilidadesProveedor = [];
      slotsDisponibles = [];
      detalleServicio = null;
      imagenesConError = {};
      fecha = '';
      hora = '';
      informacionComplementaria = '';
      observaciones = '';
      errorDisponibilidad = null;
      errorSlots = null;
    } catch (err) {
      mensajeError = err instanceof Error ? err.message : 'Error al registrar la solicitud.';
    } finally {
      guardando = false;
    }
  }
</script>

<div class="max-w-4xl mx-auto px-6 py-4 motion-screen-enter">
  <div class="bg-[#1C1B26] border border-[#34313F] rounded-2xl p-6 sm:p-9 space-y-6">
    <div class="border-b border-[#34313F] pb-5">
      <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#35D6D0]">
        Agendamiento a Domicilio • HU-12
      </span>
      <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight mt-1.5">
        Crear Solicitud de Servicio
      </h1>
      <p class="text-[#A5A1B3] text-sm mt-2 leading-relaxed">
        Selecciona un especialista de bienestar y el servicio que deseas recibir a domicilio en Santiago de Cali. Reservas habilitadas con mínimo 60 minutos de antelación hoy y hasta {HORIZONTE_MAXIMO_DIAS} días en adelante.
      </p>
    </div>

    {#if mensajeError}
      <div class="p-4 bg-[#20202B] border border-[#FF5597]/60 text-[#FF5597] rounded-xl text-sm flex items-start gap-3" role="alert">
        <svg class="w-5 h-5 shrink-0 mt-0.5" viewBox="0 0 20 20" fill="currentColor">
          <path fill-rule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zM8.28 7.22a.75.75 0 00-1.06 1.06L8.94 10l-1.72 1.72a.75.75 0 101.06 1.06L10 11.06l1.72 1.72a.75.75 0 101.06-1.06L11.06 10l1.72-1.72a.75.75 0 00-1.06-1.06L10 8.94 8.28 7.22z" clip-rule="evenodd" />
        </svg>
        <span class="text-[#F7F5FC]">{mensajeError}</span>
      </div>
    {/if}

    {#if mensajeExito && solicitudCreada}
      <div class="p-6 bg-[#20202B] border border-[#35D6D0]/60 rounded-2xl text-[#F7F5FC]" role="status">
        <div class="flex items-center gap-2.5 mb-3">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-[#35D6D0]"></span>
          <h2 class="font-bold text-base text-[#35D6D0]">{mensajeExito}</h2>
        </div>
        <div class="mt-4 pt-4 border-t border-[#34313F] grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
          <div>
            <span class="text-[#A5A1B3] block">Código de Solicitud</span>
            <span class="font-mono font-bold text-[#F7F5FC] text-[11px] break-all">{solicitudCreada.id}</span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Estado inicial</span>
            <span class="inline-block px-2.5 py-0.5 mt-1 font-bold rounded-full bg-[#8060FF] text-[#F7F5FC]">
              {solicitudCreada.estado}
            </span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Servicio Solicitado</span>
            <span class="font-bold text-[#F7F5FC]">{solicitudCreada.servicioNombre}</span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Tarifa Acordada</span>
            <span class="font-bold text-[#35D6D0]">{formatoPrecio.format(solicitudCreada.servicioPrecio)}</span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Horario Programado</span>
            <span class="font-bold text-[#F7F5FC]">
              {formatearFechaHoraCali(solicitudCreada.fechaHoraInicio)} – {solicitudCreada.fechaHoraFin.substring(11, 16)} ({solicitudCreada.servicioDuracionMinutos} min)
            </span>
          </div>
          <div>
            <span class="text-[#A5A1B3] block">Lugar de Atención</span>
            <span class="font-bold text-[#F7F5FC]">{solicitudCreada.direccionAtencion}, {solicitudCreada.barrio}</span>
          </div>
          {#if solicitudCreada.zonasAtencionProveedor && solicitudCreada.zonasAtencionProveedor.length > 0}
            <div class="col-span-1 sm:col-span-2 pt-3 border-t border-[#34313F]">
              <span class="text-[#A5A1B3] block">Zonas Generales de Atención del Especialista (HU-05)</span>
              <div class="flex flex-wrap gap-1.5 mt-1.5">
                {#each solicitudCreada.zonasAtencionProveedor as z}
                  <span class="px-2.5 py-0.5 bg-[#1C1B26] border border-[#35D6D0]/50 text-[#35D6D0] rounded-full font-medium text-[11px]">
                    {z}
                  </span>
                {/each}
              </div>
              <p class="text-[11px] text-[#A5A1B3] mt-2">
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
          <label for="proveedor" class="block text-xs font-bold uppercase tracking-wider text-[#A5A1B3] mb-2">
            Proveedor / Especialista *
          </label>
          <select
            id="proveedor"
            bind:value={proveedorSeleccionadoId}
            onchange={alCambiarProveedor}
            disabled={cargandoDatos || guardando}
            class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors"
            required
          >
            <option value="">Selecciona un especialista…</option>
            {#each proveedores as p}
              <option value={p.id}>
                {p.nombreCompleto}{p.zonaAtencion ? ` — ${p.zonaAtencion}` : ''}
              </option>
            {/each}
          </select>
          {#if proveedorActual?.descripcionPerfil}
            <p class="text-[11px] text-[#A5A1B3] mt-1.5">
              "{proveedorActual.descripcionPerfil}"
            </p>
          {/if}
        </div>

        <div>
          <label for="servicio" class="block text-xs font-bold uppercase tracking-wider text-[#A5A1B3] mb-2">
            Servicio a Domicilio *
          </label>
          <select
            id="servicio"
            bind:value={servicioSeleccionadoId}
            disabled={!proveedorSeleccionadoId || guardando}
            class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors disabled:opacity-60"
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
        <div class="p-4 bg-[#20202B] border border-[#35D6D0]/50 rounded-2xl text-xs space-y-2.5">
          <div class="flex items-center justify-between flex-wrap gap-2">
            <div class="flex items-center gap-2 font-bold text-[#F7F5FC]">
              <span class="inline-block w-2 h-2 rounded-full bg-[#35D6D0]"></span>
              <span>Zonas Generales de Atención del Especialista</span>
            </div>
            <span class="text-[10px] uppercase font-bold tracking-wider px-2.5 py-0.5 bg-[#35D6D0]/15 text-[#35D6D0] border border-[#35D6D0]/40 rounded-full">
              Orientativo
            </span>
          </div>

          {#if zonasProveedorActual.length > 0}
            <div class="flex flex-wrap items-center gap-1.5 pt-1">
              <span class="text-[11px] text-[#A5A1B3]">Sectores sugeridos en Cali:</span>
              {#each zonasProveedorActual as zona}
                <button
                  type="button"
                  onclick={() => seleccionarZonaSugerida(zona)}
                  title="Haz clic para completar este sector en el formulario"
                  class="motion-btn px-2.5 py-1 bg-[#1C1B26] border border-[#34313F] hover:border-[#35D6D0] text-[11px] text-[#F7F5FC] rounded-full cursor-pointer"
                >
                  {zona}
                </button>
              {/each}
            </div>
          {:else}
            <p class="text-[11px] text-[#A5A1B3]">
              El especialista atiende en Santiago de Cali y coordinará la ubicación exacta contigo tras registrar la solicitud.
            </p>
          {/if}

          <p class="text-[11px] text-[#A5A1B3] leading-relaxed pt-2 border-t border-[#34313F]">
            Estas zonas son exclusivamente orientativas. Puedes ingresar libremente tu dirección y barrio en Cali; el sistema no calcula distancias ni restringe la solicitud por ubicación.
          </p>
        </div>
      {/if}

      {#if servicioActual}
        <div class="p-5 bg-[#20202B] border border-[#34313F] rounded-2xl space-y-4 text-xs">
          <div class="flex flex-wrap justify-between items-start gap-4">
            <div class="flex flex-wrap gap-6">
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
                <span class="font-bold text-[#35D6D0] text-sm">{formatoPrecio.format(servicioActual.precio)}</span>
              </div>
            </div>

            {#if onVerDetalleServicio}
              <button
                type="button"
                onclick={() => onVerDetalleServicio(servicioActual.id)}
                class="motion-btn px-3 py-1.5 rounded-xl bg-[#1C1B26] border border-[#8060FF]/60 text-[#8060FF] hover:bg-[#8060FF] hover:text-[#F7F5FC] text-[11px] font-bold uppercase tracking-wider cursor-pointer"
              >
                Ver ficha completa
              </button>
            {/if}
          </div>

          {#if servicioActual.descripcion}
            <p class="pt-3 border-t border-[#34313F] text-[#A5A1B3] text-xs leading-relaxed">
              {servicioActual.descripcion}
            </p>
          {/if}

          {#if cargandoDetalleServicio}
            <p class="pt-3 border-t border-[#34313F] text-[#A5A1B3] text-[11px]">
              Cargando insumos y galería de referencia del servicio…
            </p>
          {:else if detalleServicio}
            <div class="pt-3 border-t border-[#34313F] space-y-3">
              <div>
                <span class="text-[#A5A1B3] font-bold uppercase tracking-wider text-[10px] block mb-1.5">
                  Insumos incluidos en la atención
                </span>
                {#if detalleServicio.insumos.length > 0}
                  <div class="flex flex-wrap gap-1.5">
                    {#each detalleServicio.insumos as insumo (insumo.id)}
                      <span class="px-2.5 py-1 rounded-full bg-[#1C1B26] border border-[#34313F] text-[#F7F5FC] text-[11px]">
                        {insumo.nombre}
                      </span>
                    {/each}
                  </div>
                {:else}
                  <p class="text-[11px] text-[#A5A1B3]">
                    Este servicio no registra insumos específicos en su ficha; si tienes alergias, indícalo en observaciones.
                  </p>
                {/if}
              </div>

              {#if detalleServicio.multimedia.length > 0}
                <div>
                  <span class="text-[#A5A1B3] font-bold uppercase tracking-wider text-[10px] block mb-1.5">
                    Material visual de referencia ({detalleServicio.multimedia.length})
                  </span>
                  <div class="flex flex-wrap gap-2">
                    {#each detalleServicio.multimedia.slice(0, 4) as recurso (recurso.id)}
                      {#if esUrlHttpSegura(recurso.url)}
                        {#if recurso.tipo === 'F' && !imagenesConError[recurso.id]}
                          <a
                            href={recurso.url}
                            target="_blank"
                            rel="noopener noreferrer"
                            class="group flex items-center gap-2 p-1.5 pr-3 rounded-xl bg-[#1C1B26] border border-[#34313F] hover:border-[#8060FF]/60 no-underline"
                          >
                            <img
                              src={recurso.url}
                              alt={recurso.nombre}
                              onerror={() => marcarErrorImagen(recurso.id)}
                              class="w-9 h-9 rounded-lg object-cover bg-[#101017]"
                            />
                            <span class="text-[11px] text-[#F7F5FC] group-hover:text-[#8060FF] max-w-36 truncate">
                              {recurso.nombre}
                            </span>
                          </a>
                        {:else}
                          <a
                            href={recurso.url}
                            target="_blank"
                            rel="noopener noreferrer"
                            class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[#1C1B26] border border-[#34313F] hover:border-[#35D6D0]/60 text-[11px] text-[#35D6D0] no-underline"
                          >
                            <span>{recurso.tipo === 'V' ? 'Video' : 'Imagen'}: {recurso.nombre}</span>
                          </a>
                        {/if}
                      {/if}
                    {/each}
                  </div>
                </div>
              {/if}
            </div>
          {/if}
        </div>
      {/if}

      {#if errorDisponibilidad}
        <div class="p-4 bg-[#20202B] border border-[#FF5597]/60 rounded-xl text-xs text-[#FF5597]" role="alert">
          {errorDisponibilidad}
        </div>
      {:else if disponibilidadesProveedor.length > 0}
        <div class="p-4 bg-[#20202B] border border-[#8060FF]/40 rounded-2xl text-xs space-y-2">
          <span class="font-bold text-[#F7F5FC] block">
            Franjas y excepciones registradas por el especialista:
          </span>
          <div class="flex flex-wrap gap-2">
            {#each disponibilidadesProveedor as d}
              {#if d.tipo === 'D' && d.diaSemana && d.horaInicio && d.horaFin}
                <span class="px-2.5 py-1 bg-[#1C1B26] border border-[#34313F] rounded-full text-[11px] text-[#F7F5FC] font-medium">
                  {diasSemanaNombres[d.diaSemana] || `Día ${d.diaSemana}`}: {d.horaInicio.substring(0, 5)} – {d.horaFin.substring(0, 5)}
                </span>
              {:else if d.tipo === 'N' && d.fechaInicio && d.fechaFin}
                <span class="px-2.5 py-1 bg-[#FF5597]/10 border border-[#FF5597]/50 rounded-full text-[11px] text-[#FF5597] font-medium">
                  No disponible: {d.fechaInicio} a {d.fechaFin}
                </span>
              {/if}
            {/each}
          </div>
          <p class="text-[11px] text-[#A5A1B3]">
            Los horarios disponibles incorporan un margen estándar de 30 minutos entre citas en Santiago de Cali.
          </p>
        </div>
      {:else if proveedorSeleccionadoId && !errorDisponibilidad}
        <div class="p-4 bg-[#20202B] border border-[#FF5597]/50 rounded-xl text-xs text-[#FF5597]">
          Este especialista aún no tiene franjas de disponibilidad configuradas. Elige otro proveedor o inténtalo más tarde.
        </div>
      {/if}

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-6">
        <CalendarPicker
          bind:value={fecha}
          minDate={fechaMinimaHoy}
          maxDate={fechaMaximaPermitida}
          disabled={guardando}
          diasDisponibles={diasAtencionProveedor}
          periodosNoDisponibles={periodosNoDisponiblesProveedor}
          proveedorSeleccionado={Boolean(proveedorSeleccionadoId)}
        />

        <ClockPicker
          bind:value={hora}
          disabled={guardando}
          {horaFinEstimada}
          {slotsDisponibles}
          {cargandoSlots}
          {errorSlots}
          requiereSeleccionPrevia={!proveedorSeleccionadoId || !servicioSeleccionadoId || !fecha}
        />
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-6">
        <div>
          <label for="direccion" class="block text-xs font-bold uppercase tracking-wider text-[#A5A1B3] mb-2">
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
            class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors"
            required
          />
        </div>

        <div>
          <label for="barrio" class="block text-xs font-bold uppercase tracking-wider text-[#A5A1B3] mb-2">
            Barrio o Comuna (Santiago de Cali) *
          </label>
          <input
            type="text"
            id="barrio"
            bind:value={barrio}
            placeholder="Ej. Tequendama, San Fernando, Granada"
            disabled={guardando}
            minlength="3"
            maxlength="50"
            class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors"
            required
          />
          {#if zonasProveedorActual.length > 0}
            <div class="mt-1.5 flex flex-wrap items-center gap-1.5 text-[11px] text-[#A5A1B3]">
              <span>Sectores orientativos:</span>
              {#each zonasProveedorActual as zona}
                <button
                  type="button"
                  onclick={() => seleccionarZonaSugerida(zona)}
                  class="underline text-[#35D6D0] hover:text-[#F7F5FC] text-[10.5px] cursor-pointer"
                >
                  {zona}
                </button>
              {/each}
            </div>
          {/if}
          {#if barrioFueraDeZonasOrientativas}
            <p class="mt-2 p-2.5 rounded-xl bg-[#20202B] border border-[#8060FF]/50 text-[11px] text-[#A5A1B3]" role="note">
              Aviso orientativo: este sector no coincide literalmente con las zonas habituales del especialista. Esto no impide enviar la solicitud; el proveedor evaluará los tiempos de traslado al responder.
            </p>
          {/if}
        </div>
      </div>

      <div>
        <label for="complemento" class="block text-xs font-bold uppercase tracking-wider text-[#A5A1B3] mb-2">
          Información Complementaria del Lugar (Opcional)
        </label>
        <input
          type="text"
          id="complemento"
          bind:value={informacionComplementaria}
          placeholder="Ej. Edificio Las Palmas, Apto 401, Torre B"
          disabled={guardando}
          maxlength="255"
          class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors"
        />
      </div>

      <div>
        <label for="observaciones" class="block text-xs font-bold uppercase tracking-wider text-[#A5A1B3] mb-2">
          Observaciones para el Especialista (Opcional)
        </label>
        <textarea
          id="observaciones"
          bind:value={observaciones}
          rows="3"
          placeholder="Ej. Disponer de espacio iluminado para camilla portátil; timbre no funciona."
          disabled={guardando}
          maxlength="255"
          class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors resize-none"
        ></textarea>
      </div>

      <div class="pt-4 border-t border-[#34313F] flex flex-col sm:flex-row items-center justify-between gap-4">
        <p class="text-xs text-[#A5A1B3]">
          Al confirmar, se enviará la solicitud al especialista en estado <strong class="text-[#F7F5FC]">Pendiente</strong>.
        </p>

        <button
          type="submit"
          disabled={guardando || cargandoDatos}
          class="motion-btn w-full sm:w-auto px-8 py-3.5 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] disabled:opacity-50 text-xs font-bold uppercase tracking-widest rounded-xl cursor-pointer"
        >
          {guardando ? 'Registrando…' : 'Crear Solicitud de Servicio'}
        </button>
      </div>
    </form>
  </div>
</div>
