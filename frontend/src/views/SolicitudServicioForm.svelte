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
    servicioSeleccionadoId = '';
    disponibilidadesProveedor = [];
    slotsDisponibles = [];
    hora = '';
    const prov = proveedores.find((p) => p.id === proveedorSeleccionadoId);
    serviciosDisponibles = prov ? prov.servicios : [];

    if (proveedorSeleccionadoId) {
      try {
        disponibilidadesProveedor = await obtenerDisponibilidadProveedor(
          proveedorSeleccionadoId,
          accessToken
        );
      } catch {
        disponibilidadesProveedor = [];
      }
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
  <div class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-6 sm:p-10">
    <div class="border-b border-[#E6DED8] pb-6 mb-8">
      <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">
        Agendamiento a Domicilio • HU-012
      </span>
      <h2 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight mt-2">
        Crear Solicitud de Servicio
      </h2>
      <p class="text-[#657082] text-sm mt-2 leading-relaxed">
        Selecciona un especialista de bienestar y el servicio que deseas recibir a domicilio en Santiago de Cali. Conservarás las condiciones del catálogo vigentes al momento del envío.
      </p>
    </div>

    {#if mensajeError}
      <div class="mb-6 p-4 bg-red-50/80 border border-red-200 text-red-800 rounded-2xl text-sm flex items-start gap-3" role="alert">
        <svg class="w-5 h-5 text-red-600 shrink-0 mt-0.5" viewBox="0 0 20 20" fill="currentColor">
          <path fill-rule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zM8.28 7.22a.75.75 0 00-1.06 1.06L8.94 10l-1.72 1.72a.75.75 0 101.06 1.06L10 11.06l1.72 1.72a.75.75 0 101.06-1.06L11.06 10l1.72-1.72a.75.75 0 00-1.06-1.06L10 8.94 8.28 7.22z" clip-rule="evenodd" />
        </svg>
        <span>{mensajeError}</span>
      </div>
    {/if}

    {#if mensajeExito && solicitudCreada}
      <div class="mb-8 p-6 bg-[#FAF8F5] border border-[#B8785E] rounded-3xl text-[#0B1528]" role="status">
        <div class="flex items-center gap-2 mb-3">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-emerald-600"></span>
          <h3 class="font-bold text-base text-[#0B1528]">{mensajeExito}</h3>
        </div>
        <div class="mt-4 pt-4 border-t border-[#E6DED8] grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
          <div>
            <span class="text-[#657082] block">Código de Solicitud:</span>
            <span class="font-mono font-bold text-[#0B1528] text-[11px] break-all">{solicitudCreada.id}</span>
          </div>
          <div>
            <span class="text-[#657082] block">Estado inicial:</span>
            <span class="inline-block px-2.5 py-0.5 mt-0.5 font-bold rounded-full bg-[#0B1528] text-[#FAF8F5]">
              {solicitudCreada.estado}
            </span>
          </div>
          <div>
            <span class="text-[#657082] block">Servicio Solicitado (Snapshot):</span>
            <span class="font-bold text-[#0B1528]">{solicitudCreada.servicioNombre}</span>
          </div>
          <div>
            <span class="text-[#657082] block">Tarifa Congelada:</span>
            <span class="font-bold text-[#B8785E]">{formatoPrecio.format(solicitudCreada.servicioPrecio)}</span>
          </div>
          <div>
            <span class="text-[#657082] block">Periodo Calculado:</span>
            <span class="font-bold text-[#0B1528]">
              {solicitudCreada.fechaHoraInicio.replace('T', ' ')} a {solicitudCreada.fechaHoraFin.substring(11, 16)} ({solicitudCreada.servicioDuracionMinutos} min)
            </span>
          </div>
          <div>
            <span class="text-[#657082] block">Lugar de Atención:</span>
            <span class="font-bold text-[#0B1528]">{solicitudCreada.direccionAtencion}, {solicitudCreada.barrio}</span>
          </div>
          {#if solicitudCreada.zonasAtencionProveedor && solicitudCreada.zonasAtencionProveedor.length > 0}
            <div class="col-span-1 sm:col-span-2 pt-2 border-t border-[#E6DED8]">
              <span class="text-[#657082] block">Zonas Generales de Atención del Especialista (HU-005):</span>
              <div class="flex flex-wrap gap-1.5 mt-1">
                {#each solicitudCreada.zonasAtencionProveedor as z}
                  <span class="px-2.5 py-0.5 bg-emerald-50 border border-emerald-300 text-emerald-900 rounded-full font-medium text-[11px]">
                    📍 {z}
                  </span>
                {/each}
              </div>
              <p class="text-[10.5px] text-[#657082] mt-1.5 italic">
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
          <label for="proveedor" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-2">
            Proveedor / Especialista *
          </label>
          <select
            id="proveedor"
            bind:value={proveedorSeleccionadoId}
            onchange={alCambiarProveedor}
            disabled={cargandoDatos || guardando}
            class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#D8CCC3] rounded-2xl text-sm text-[#0B1528] focus:outline-none focus:border-[#B8785E] transition-colors"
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
            <p class="text-[11px] text-[#657082] mt-1.5 italic">
              "{proveedorActual.descripcionPerfil}"
            </p>
          {/if}
        </div>

        <div>
          <label for="servicio" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-2">
            Servicio a Domicilio *
          </label>
          <select
            id="servicio"
            bind:value={servicioSeleccionadoId}
            disabled={!proveedorSeleccionadoId || guardando}
            class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#D8CCC3] rounded-2xl text-sm text-[#0B1528] focus:outline-none focus:border-[#B8785E] transition-colors disabled:opacity-60"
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
        <div class="p-4 bg-emerald-50/70 border border-emerald-200/80 rounded-2xl text-xs space-y-2">
          <div class="flex items-center justify-between flex-wrap gap-2">
            <div class="flex items-center gap-2 font-bold text-[#0B1528]">
              <span class="inline-block w-2.5 h-2.5 rounded-full bg-emerald-500"></span>
              <span>Zonas Generales de Atención del Especialista (HU-005)</span>
            </div>
            <span class="text-[10px] uppercase font-bold tracking-wider px-2 py-0.5 bg-emerald-100 text-emerald-800 rounded-full">
              Informativo / Orientativo
            </span>
          </div>

          {#if zonasProveedorActual.length > 0}
            <div class="flex flex-wrap items-center gap-1.5 pt-1">
              <span class="text-[11px] text-[#657082]">Zonas de cobertura orientativa:</span>
              {#each zonasProveedorActual as zona}
                <button
                  type="button"
                  onclick={() => seleccionarZonaSugerida(zona)}
                  title="Haz clic para seleccionar este sector en el formulario"
                  class="px-2.5 py-0.5 bg-white border border-emerald-300 hover:border-emerald-600 hover:bg-emerald-50 text-[11px] text-[#0B1528] rounded-full transition-colors cursor-pointer"
                >
                  📍 {zona}
                </button>
              {/each}
            </div>
          {:else}
            <p class="text-[11px] text-[#657082]">
              El especialista atiende en Santiago de Cali y coordinará la ubicación exacta contigo tras registrar la solicitud.
            </p>
          {/if}

          <p class="text-[10.5px] text-[#657082] leading-tight pt-1 border-t border-emerald-200/60">
            ℹ️ Carácter exclusivamente orientativo: Estas zonas orientan a los clientes sobre los sectores habituales del especialista. Puedes indicar libremente tu dirección y barrio en Cali; el sistema no calcula distancias ni restringe la creación de la solicitud.
          </p>
        </div>
      {/if}

      {#if servicioActual}
        <div class="p-4 bg-[#FAF8F5] border border-[#E6DED8] rounded-2xl flex flex-wrap justify-between items-center gap-3 text-xs">
          <div>
            <span class="text-[#657082] block text-[11px]">Categoría</span>
            <span class="font-bold text-[#0B1528]">{servicioActual.categoria}</span>
          </div>
          <div>
            <span class="text-[#657082] block text-[11px]">Duración Estimada</span>
            <span class="font-bold text-[#0B1528]">{servicioActual.duracionMinutos} minutos</span>
          </div>
          <div>
            <span class="text-[#657082] block text-[11px]">Tarifa Oficial</span>
            <span class="font-bold text-[#B8785E] text-sm">{formatoPrecio.format(servicioActual.precio)}</span>
          </div>
          {#if servicioActual.descripcion}
            <div class="w-full pt-2 border-t border-[#E6DED8] text-[#657082] text-[11px]">
              {servicioActual.descripcion}
            </div>
          {/if}
        </div>
      {/if}

      {#if disponibilidadesProveedor.length > 0}
        <div class="p-4 bg-amber-50/60 border border-amber-200/70 rounded-2xl text-xs">
          <span class="font-bold text-[#0B1528] block mb-1">
            Horarios de disponibilidad registrados por el proveedor:
          </span>
          <div class="flex flex-wrap gap-2 mt-1.5">
            {#each disponibilidadesProveedor as d}
              <span class="px-2.5 py-1 bg-white border border-amber-200 rounded-full text-[11px] text-[#0B1528] font-medium">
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
        <CalendarPicker
          bind:value={fecha}
          minDate={fechaMinimaHoy}
          disabled={guardando}
          diasDisponibles={diasAtencionProveedor}
        />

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
          <label for="direccion" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-2">
            Dirección de Atención *
          </label>
          <input
            type="text"
            id="direccion"
            bind:value={direccion}
            placeholder="Ej. Calle 5 # 38 - 25"
            disabled={guardando}
            maxlength="100"
            class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#D8CCC3] rounded-2xl text-sm text-[#0B1528] focus:outline-none focus:border-[#B8785E] transition-colors"
            required
          />
        </div>

        <div>
          <label for="barrio" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-2">
            Barrio o Sector (Cali) *
          </label>
          <input
            type="text"
            id="barrio"
            bind:value={barrio}
            placeholder="Ej. Tequendama, San Fernando, Granada"
            disabled={guardando}
            maxlength="50"
            class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#D8CCC3] rounded-2xl text-sm text-[#0B1528] focus:outline-none focus:border-[#B8785E] transition-colors"
            required
          />
          {#if zonasProveedorActual.length > 0}
            <div class="mt-1.5 flex flex-wrap items-center gap-1.5 text-[11px] text-[#657082]">
              <span>Zonas orientativas del especialista:</span>
              {#each zonasProveedorActual as zona}
                <button
                  type="button"
                  onclick={() => seleccionarZonaSugerida(zona)}
                  class="underline text-[#0B1528] hover:text-[#B8785E] text-[10.5px] cursor-pointer"
                >
                  {zona}
                </button>
              {/each}
            </div>
          {/if}
        </div>
      </div>

      <div>
        <label for="complemento" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-2">
          Información Complementaria del Lugar (Opcional)
        </label>
        <input
          type="text"
          id="complemento"
          bind:value={informacionComplementaria}
          placeholder="Ej. Edificio Las Palmas, Apto 401, Torre B"
          disabled={guardando}
          maxlength="255"
          class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#D8CCC3] rounded-2xl text-sm text-[#0B1528] focus:outline-none focus:border-[#B8785E] transition-colors"
        />
      </div>

      <div>
        <label for="observaciones" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-2">
          Observaciones para el Especialista (Opcional)
        </label>
        <textarea
          id="observaciones"
          bind:value={observaciones}
          rows="3"
          placeholder="Ej. Disponer de espacio iluminado para camilla portátil; timbre no funciona."
          disabled={guardando}
          maxlength="255"
          class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#D8CCC3] rounded-2xl text-sm text-[#0B1528] focus:outline-none focus:border-[#B8785E] transition-colors resize-none"
        ></textarea>
      </div>

      <div class="pt-4 border-t border-[#E6DED8] flex flex-col sm:flex-row items-center justify-between gap-4">
        <p class="text-xs text-[#657082]">
          Al confirmar, se enviará la solicitud al especialista en estado <strong>Pendiente</strong>.
        </p>

        <button
          type="submit"
          disabled={guardando || cargandoDatos}
          class="w-full sm:w-auto px-8 py-3.5 bg-[#0B1528] text-[#FAF8F5] hover:bg-[#182A4A] disabled:opacity-50 text-xs font-bold uppercase tracking-widest rounded-full shadow-sm transition-colors cursor-pointer"
        >
          {guardando ? 'Registrando…' : 'Crear Solicitud de Servicio'}
        </button>
      </div>
    </form>
  </div>
</div>
