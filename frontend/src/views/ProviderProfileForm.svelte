<script lang="ts">
  import { fade, fly } from 'svelte/transition';
  import type { PerfilProveedor, PerfilProveedorRequest, ZonaAtencion } from '../types/provider-profile';
  import { actualizarPerfilProveedor, consultarPerfilProveedor, consultarZonasAtencion } from '../services/provider-profile';
  import { transicionEntradaVista, transicionSuave } from '../lib/motion';
  import CambiarContrasena from '../components/CambiarContrasena.svelte';
  import { MENSAJE_CON_LETRAS, MENSAJE_NOMBRE, MENSAJE_TELEFONO, PATRON_CON_LETRAS, PATRON_NOMBRE, PATRON_TELEFONO } from '../lib/validacion';

  let { accessToken, providerId } = $props<{ accessToken: string; providerId: string }>();
  const MAX_ANIOS_EXPERIENCIA = 50;
  let correo = $state('');
  let nombres = $state('');
  let apellidos = $state('');
  let telefono = $state('');
  let tituloProfesional = $state('');
  let aniosExperiencia = $state<number | null>(0);
  let descripcionProfesional = $state('');
  let especialidades = $state('');
  let zonasDisponibles = $state<ZonaAtencion[]>([]);
  let zonasSeleccionadas = $state<ZonaAtencion[]>([]);
  let busquedaZona = $state('');
  let mostrarOpciones = $state(false);
  let cargando = $state(true);
  let guardando = $state(false);
  let errorCarga = $state<string | null>(null);
  let errorGuardado = $state<string | null>(null);
  let exito = $state<string | null>(null);
  let zonasFiltradas = $derived(zonasDisponibles.filter((zona) =>
    !zonasSeleccionadas.some((seleccionada) => seleccionada.id === zona.id)
      && zona.nombre.toLocaleLowerCase('es').includes(busquedaZona.trim().toLocaleLowerCase('es'))
  ));

  function aplicarPerfil(perfil: PerfilProveedor): void {
    if (perfil.proveedorId !== providerId) {
      throw new Error('Acceso denegado. No tienes permisos para editar este perfil.');
    }
    correo = perfil.correo ?? '';
    nombres = perfil.nombres ?? '';
    apellidos = perfil.apellidos ?? '';
    telefono = perfil.telefono ?? '';
    tituloProfesional = perfil.tituloProfesional;
    aniosExperiencia = perfil.aniosExperiencia;
    descripcionProfesional = perfil.descripcionProfesional ?? '';
    especialidades = perfil.especialidades ?? '';
    zonasSeleccionadas = perfil.zonasAtencion;
  }

  async function cargarPerfil(): Promise<void> {
    cargando = true;
    errorCarga = null;
    try {
      const [perfil, catalogo] = await Promise.all([
        consultarPerfilProveedor(accessToken),
        consultarZonasAtencion(accessToken)
      ]);
      zonasDisponibles = catalogo;
      aplicarPerfil(perfil);
    } catch (err) {
      errorCarga = err instanceof Error ? err.message : 'No se pudo conectar con el servidor.';
    } finally {
      cargando = false;
    }
  }

  function agregarZona(zona: ZonaAtencion): void {
    if (zonasSeleccionadas.length >= 37 || zonasSeleccionadas.some((seleccionada) => seleccionada.id === zona.id)) return;
    zonasSeleccionadas = [...zonasSeleccionadas, zona];
    busquedaZona = '';
    mostrarOpciones = false;
  }

  function quitarZona(zonaId: string): void {
    zonasSeleccionadas = zonasSeleccionadas.filter((zona) => zona.id !== zonaId);
  }

  function validarFormulario(): string[] {
    const errores: string[] = [];
    if (!nombres.trim() || !apellidos.trim()) errores.push('Ingresa tus nombres y apellidos.');
    else if (!PATRON_NOMBRE.test(nombres) || !PATRON_NOMBRE.test(apellidos)) errores.push(`Nombres y apellidos: ${MENSAJE_NOMBRE}`);
    if (!PATRON_TELEFONO.test(telefono)) errores.push(MENSAJE_TELEFONO);
    if (!tituloProfesional.trim()) errores.push('El título profesional es obligatorio.');
    else if (!PATRON_CON_LETRAS.test(tituloProfesional)) errores.push(`Título profesional: ${MENSAJE_CON_LETRAS}`);
    if (aniosExperiencia === null || !Number.isInteger(aniosExperiencia)
      || aniosExperiencia < 0 || aniosExperiencia > MAX_ANIOS_EXPERIENCIA) {
      errores.push(`Los años de experiencia deben ser un número entero entre 0 y ${MAX_ANIOS_EXPERIENCIA}.`);
    }
    if (zonasSeleccionadas.length === 0) errores.push('Selecciona al menos una zona de atención.');
    if (zonasSeleccionadas.length > 37) errores.push('Puedes seleccionar hasta 37 zonas de atención.');
    return errores;
  }

  async function guardarPerfil(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    errorGuardado = null;
    exito = null;
    const erroresValidacion = validarFormulario();
    if (erroresValidacion.length > 0 || aniosExperiencia === null) {
      errorGuardado = erroresValidacion.join('\n');
      return;
    }
    guardando = true;
    const request: PerfilProveedorRequest = {
      nombres: nombres.trim(),
      apellidos: apellidos.trim(),
      telefono: telefono.trim(),
      tituloProfesional: tituloProfesional.trim(),
      aniosExperiencia,
      descripcionProfesional: descripcionProfesional.trim(),
      especialidades: especialidades.trim(),
      zonasAtencionIds: zonasSeleccionadas.map((zona) => zona.id)
    };
    try {
      aplicarPerfil(await actualizarPerfilProveedor(request, accessToken));
      exito = 'Perfil actualizado correctamente';
    } catch (err) {
      errorGuardado = err instanceof Error ? err.message : 'No se pudo conectar con el servidor.';
    } finally {
      guardando = false;
    }
  }

  void cargarPerfil();
</script>

<section class="max-w-3xl mx-auto w-full px-6 motion-screen-enter" in:fly={transicionEntradaVista()}>
  <div class="bg-[#1C1B26] border border-[#34313F] rounded-2xl p-6 lg:p-8 shadow-xl">
    <header class="border-b border-[#34313F] pb-5 mb-6">
      <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#8060FF]">HU-05 • RF-08 y RF-09</span>
      <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight mt-1.5">Perfil profesional</h1>
      <p class="text-[#A5A1B3] text-sm mt-1.5 leading-relaxed">Cuéntales a tus clientes sobre tu experiencia, especialidades y zonas generales de atención.</p>
    </header>

    {#if errorCarga}
      <p role="alert" class="mb-5 p-4 rounded-xl border border-[#FF5597]/60 bg-[#20202B] text-[#FF5597] text-sm" in:fade={transicionSuave()}>
        {errorCarga}
      </p>
    {/if}

    {#if cargando}
      <div class="space-y-4 py-2" role="status" aria-live="polite" aria-busy="true">
        <p class="text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">Cargando perfil y zonas de atención…</p>
        <div class="h-24 w-full rounded-xl motion-skeleton"></div>
        <div class="grid sm:grid-cols-2 gap-4">
          <div class="h-11 w-full rounded-xl motion-skeleton"></div>
          <div class="h-11 w-full rounded-xl motion-skeleton"></div>
        </div>
        <div class="h-11 w-full rounded-xl motion-skeleton"></div>
        <div class="h-20 w-full rounded-xl motion-skeleton"></div>
      </div>
    {:else if !errorCarga}
      <form onsubmit={guardarPerfil} class="space-y-5" novalidate>
        <div>
          <span class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Correo de la cuenta</span>
          <p class="w-full px-4 py-3 bg-[#20202B]/60 border border-[#34313F] rounded-xl text-sm text-[#A5A1B3]">{correo}</p>
        </div>
        <div class="grid sm:grid-cols-2 gap-4">
          <div>
            <label for="nombres" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Nombres</label>
            <input id="nombres" bind:value={nombres} maxlength="50" autocomplete="given-name" required class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
          </div>
          <div>
            <label for="apellidos" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Apellidos</label>
            <input id="apellidos" bind:value={apellidos} maxlength="50" autocomplete="family-name" required class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
          </div>
        </div>
        <div>
          <label for="telefono" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Teléfono de contacto</label>
          <input id="telefono" type="tel" bind:value={telefono} maxlength="20" autocomplete="tel" placeholder="Ej. 300 123 4567" required class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
        </div>
        <div>
          <label for="descripcionProfesional" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Descripción profesional</label>
          <textarea id="descripcionProfesional" bind:value={descripcionProfesional} maxlength="1000" rows="4" class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="Presenta tu experiencia y forma de trabajar"></textarea>
          <p class="text-xs text-[#A5A1B3] mt-1">{descripcionProfesional.length}/1000 caracteres</p>
        </div>
        <div class="grid sm:grid-cols-2 gap-4">
          <div>
            <label for="tituloProfesional" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Título profesional</label>
            <input id="tituloProfesional" bind:value={tituloProfesional} maxlength="120" required class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
          </div>
          <div>
            <label for="experiencia" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Años de experiencia</label>
            <input id="experiencia" type="number" bind:value={aniosExperiencia} min="0" max="50" step="1" required class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
          </div>
        </div>
        <div>
          <label for="especialidades" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Especialidades</label>
          <input id="especialidades" bind:value={especialidades} maxlength="500" class="w-full px-4 py-3 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="Ej. masajes relajantes, cuidado facial" />
        </div>
        <div>
          <label for="zonas" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Zonas de atención</label>
          <div class="relative rounded-xl border border-[#34313F] bg-[#20202B] p-3 focus-within:border-[#8060FF] focus-within:ring-2 focus-within:ring-[#8060FF]/30 transition-colors" onfocusout={(event) => { if (!event.currentTarget.contains(event.relatedTarget as Node | null)) mostrarOpciones = false; }}>
            <div class="flex flex-wrap gap-2 mb-2" aria-label="Zonas seleccionadas">
              {#each zonasSeleccionadas as zona (zona.id)}
                <span class="inline-flex items-center gap-2 rounded-full border border-[#8060FF]/50 bg-[#1C1B26] px-3 py-1 text-xs font-semibold text-[#F7F5FC]" in:fade={transicionSuave(120)}>
                  {zona.nombre}
                  <button type="button" onclick={() => quitarZona(zona.id)} aria-label={`Eliminar ${zona.nombre}`} class="motion-btn font-bold text-[#FF5597] hover:text-[#F7F5FC] cursor-pointer">×</button>
                </span>
              {/each}
            </div>
            <input
              id="zonas"
              value={busquedaZona}
              oninput={(event) => { busquedaZona = event.currentTarget.value; mostrarOpciones = true; }}
              onfocus={() => mostrarOpciones = true}
              onkeydown={(event) => { if (event.key === 'Escape') mostrarOpciones = false; }}
              disabled={zonasSeleccionadas.length >= 37}
              aria-expanded={mostrarOpciones && zonasSeleccionadas.length < 37}
              aria-controls="opciones-zonas"
              autocomplete="off"
              class="w-full bg-transparent px-1 py-2 text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 outline-none disabled:cursor-not-allowed disabled:opacity-60"
              placeholder={zonasSeleccionadas.length >= 37 ? 'Seleccionaste las 37 zonas disponibles' : 'Busca y selecciona tus comunas o corregimientos...'}
            />
            {#if mostrarOpciones && zonasSeleccionadas.length < 37}
              <div id="opciones-zonas" role="listbox" aria-label="Zonas disponibles" class="absolute left-0 right-0 top-full z-20 mt-2 max-h-56 overflow-y-auto rounded-xl border border-[#34313F] bg-[#1C1B26] p-2 shadow-2xl" in:fade={transicionSuave(140)}>
                {#if zonasFiltradas.length > 0}
                  {#each zonasFiltradas as zona (zona.id)}
                    <button type="button" role="option" aria-selected="false" onclick={() => agregarZona(zona)} class="motion-btn block w-full rounded-lg px-3 py-2 text-left text-sm text-[#F7F5FC] hover:bg-[#20202B] hover:text-[#35D6D0] cursor-pointer">
                      {zona.nombre}
                    </button>
                  {/each}
                {:else}
                  <p class="px-3 py-2 text-sm text-[#A5A1B3]">No hay zonas que coincidan con la búsqueda.</p>
                {/if}
              </div>
            {/if}
          </div>
          <p class="mt-2 text-xs text-[#A5A1B3]">ℹ️ Tenemos 37 zonas. Son informativas; es decir, no calculamos distancias ni validamos cobertura.</p>
          <p class="mt-1 text-xs font-semibold text-[#35D6D0]">{zonasSeleccionadas.length} {zonasSeleccionadas.length === 1 ? 'seleccionada' : 'seleccionadas'}</p>
        </div>
        {#if errorGuardado}
          <p role="alert" class="p-4 rounded-xl border border-[#FF5597]/60 bg-[#20202B] text-[#FF5597] text-sm whitespace-pre-line" in:fade={transicionSuave()}>
            {errorGuardado}
          </p>
        {/if}
        {#if exito}
          <p role="status" class="p-4 rounded-xl border border-[#35D6D0]/60 bg-[#20202B] text-[#35D6D0] text-sm" in:fade={transicionSuave()}>
            {exito}
          </p>
        {/if}
        <button type="submit" disabled={guardando || cargando} class="motion-btn w-full py-3.5 px-6 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-sm disabled:opacity-60 cursor-pointer">
          {guardando ? 'Guardando…' : 'Guardar perfil'}
        </button>
      </form>

      <CambiarContrasena {accessToken} />
    {/if}
  </div>
</section>
