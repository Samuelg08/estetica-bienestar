<script lang="ts">
  import type { PerfilProveedor, PerfilProveedorRequest, ZonaAtencion } from '../types/provider-profile';
  import { actualizarPerfilProveedor, consultarPerfilProveedor, consultarZonasAtencion } from '../services/provider-profile';

  let { accessToken, providerId } = $props<{ accessToken: string; providerId: string }>();
  let tituloProfesional = $state('');
  let aniosExperiencia = $state(0);
  let descripcionProfesional = $state('');
  let especialidades = $state('');
  let zonasDisponibles = $state<ZonaAtencion[]>([]);
  let zonasSeleccionadas = $state<ZonaAtencion[]>([]);
  let busquedaZona = $state('');
  let mostrarOpciones = $state(false);
  let cargando = $state(true);
  let guardando = $state(false);
  let error = $state<string | null>(null);
  let exito = $state<string | null>(null);
  let zonasFiltradas = $derived(zonasDisponibles.filter((zona) =>
    !zonasSeleccionadas.some((seleccionada) => seleccionada.id === zona.id)
      && zona.nombre.toLocaleLowerCase('es').includes(busquedaZona.trim().toLocaleLowerCase('es'))
  ));

  async function cargarPerfil() {
    cargando = true;
    error = null;
    try {
      const [perfil, catalogo] = await Promise.all([
        consultarPerfilProveedor(accessToken),
        consultarZonasAtencion(accessToken)
      ]);
      if (perfil.proveedorId !== providerId) {
        throw new Error('Acceso denegado. No tienes permisos para editar este perfil.');
      }
      tituloProfesional = perfil.tituloProfesional;
      aniosExperiencia = perfil.aniosExperiencia;
      descripcionProfesional = perfil.descripcionProfesional ?? '';
      especialidades = perfil.especialidades ?? '';
      zonasDisponibles = catalogo;
      zonasSeleccionadas = perfil.zonasAtencion;
    } catch (err) {
      error = err instanceof Error ? err.message : 'No se pudo conectar con el servidor.';
    } finally {
      cargando = false;
    }
  }

  function agregarZona(zona: ZonaAtencion) {
    if (zonasSeleccionadas.length >= 37 || zonasSeleccionadas.some((seleccionada) => seleccionada.id === zona.id)) return;
    zonasSeleccionadas = [...zonasSeleccionadas, zona];
    busquedaZona = '';
    mostrarOpciones = false;
  }

  function quitarZona(zonaId: string) {
    zonasSeleccionadas = zonasSeleccionadas.filter((zona) => zona.id !== zonaId);
  }

  async function guardarPerfil(event: SubmitEvent) {
    event.preventDefault();
    error = null;
    exito = null;
    if (zonasSeleccionadas.length > 37) {
      error = 'Puedes seleccionar hasta 37 zonas de atención.';
      return;
    }
    guardando = true;
    const request: PerfilProveedorRequest = {
      tituloProfesional: tituloProfesional.trim(),
      aniosExperiencia,
      descripcionProfesional: descripcionProfesional.trim(),
      especialidades: especialidades.trim(),
      zonasAtencionIds: zonasSeleccionadas.map((zona) => zona.id)
    };
    try {
      const perfil: PerfilProveedor = await actualizarPerfilProveedor(request, accessToken);
      if (perfil.proveedorId !== providerId) {
        throw new Error('Acceso denegado. No tienes permisos para editar este perfil.');
      }
      tituloProfesional = perfil.tituloProfesional;
      aniosExperiencia = perfil.aniosExperiencia;
      descripcionProfesional = perfil.descripcionProfesional ?? '';
      especialidades = perfil.especialidades ?? '';
      zonasSeleccionadas = perfil.zonasAtencion;
      exito = 'Perfil actualizado correctamente';
    } catch (err) {
      error = err instanceof Error ? err.message : 'No se pudo conectar con el servidor.';
    } finally {
      guardando = false;
    }
  }

  void cargarPerfil();
</script>

<section class="max-w-2xl mx-auto w-full px-4">
  <div class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
    <header class="border-b border-[#E6DED8] pb-5 mb-6">
      <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">HU-05 • RF-08 y RF-09</span>
      <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight mt-2">Perfil profesional</h1>
      <p class="text-[#657082] text-sm mt-2 leading-relaxed">Cuéntales a tus clientes sobre tu experiencia, especialidades y zonas generales de atención.</p>
    </header>

    {#if error}<p role="alert" class="mb-5 p-3 rounded-xl border border-rose-300 bg-rose-50 text-rose-800 text-sm">{error}</p>{/if}
    {#if exito}<p role="status" class="mb-5 p-3 rounded-xl border border-emerald-300 bg-emerald-50 text-emerald-900 text-sm">{exito}</p>{/if}

    {#if cargando}
      <p class="text-sm text-[#657082]" role="status">Cargando perfil y zonas de atención…</p>
    {:else if !error}
      <form onsubmit={guardarPerfil} class="space-y-5">
        <div>
          <label for="descripcionProfesional" class="block text-sm font-semibold mb-1.5">Descripción profesional</label>
          <textarea id="descripcionProfesional" bind:value={descripcionProfesional} maxlength="1000" rows="4" class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E]" placeholder="Presenta tu experiencia y forma de trabajar"></textarea>
          <p class="text-xs text-[#657082] mt-1">{descripcionProfesional.length}/1000 caracteres</p>
        </div>
        <div class="grid sm:grid-cols-2 gap-4">
          <div>
            <label for="tituloProfesional" class="block text-sm font-semibold mb-1.5">Título profesional</label>
            <input id="tituloProfesional" bind:value={tituloProfesional} maxlength="120" required class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E]" />
          </div>
          <div>
            <label for="experiencia" class="block text-sm font-semibold mb-1.5">Años de experiencia</label>
            <input id="experiencia" type="number" bind:value={aniosExperiencia} min="0" max="80" step="1" required class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E]" />
          </div>
        </div>
        <div>
          <label for="especialidades" class="block text-sm font-semibold mb-1.5">Especialidades</label>
          <input id="especialidades" bind:value={especialidades} maxlength="500" class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E]" placeholder="Ej. masajes relajantes, cuidado facial" />
        </div>
        <div>
          <label for="zonas" class="block text-sm font-semibold mb-1.5">Zonas de atención</label>
          <div class="relative rounded-xl border border-[#D8CCC3] bg-[#FAF8F5] p-3 focus-within:ring-1 focus-within:ring-[#B8785E]">
            <div class="flex flex-wrap gap-2 mb-2" aria-label="Zonas seleccionadas">
              {#each zonasSeleccionadas as zona (zona.id)}
                <span class="inline-flex items-center gap-2 rounded-full border border-[#B8785E]/50 bg-white px-3 py-1 text-xs font-semibold text-[#0B1528]">
                  {zona.nombre}
                  <button type="button" onclick={() => quitarZona(zona.id)} aria-label={`Eliminar ${zona.nombre}`} class="font-bold text-[#B8785E] hover:text-[#0B1528]">×</button>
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
              class="w-full bg-transparent px-1 py-2 text-sm outline-none disabled:cursor-not-allowed disabled:opacity-60"
              placeholder={zonasSeleccionadas.length >= 37 ? 'Seleccionaste las 37 zonas disponibles' : 'Busca y selecciona tus comunas o corregimientos...'}
            />
            {#if mostrarOpciones && zonasSeleccionadas.length < 37}
              <div id="opciones-zonas" role="listbox" aria-label="Zonas disponibles" class="absolute left-0 right-0 top-full z-20 mt-2 max-h-56 overflow-y-auto rounded-xl border border-[#D8CCC3] bg-white p-2 shadow-lg">
                {#if zonasFiltradas.length > 0}
                  {#each zonasFiltradas as zona (zona.id)}
                    <button type="button" role="option" aria-selected="false" onclick={() => agregarZona(zona)} class="block w-full rounded-lg px-3 py-2 text-left text-sm text-[#0B1528] hover:bg-[#FAF8F5]">
                      {zona.nombre}
                    </button>
                  {/each}
                {:else}
                  <p class="px-3 py-2 text-sm text-[#657082]">No hay zonas que coincidan con la búsqueda.</p>
                {/if}
              </div>
            {/if}
          </div>
          <p class="mt-2 text-xs text-[#657082]">ℹ️ Hasta 37 zonas. Son informativas; no calculamos distancias ni validamos cobertura.</p>
          <p class="mt-1 text-xs text-[#657082]">{zonasSeleccionadas.length}/37 seleccionadas</p>
        </div>
        <button type="submit" disabled={guardando || cargando} class="w-full py-3.5 px-6 bg-[#0B1528] hover:bg-[#182A4A] text-white font-bold rounded-xl text-sm disabled:opacity-60">{guardando ? 'Guardando…' : 'Guardar perfil'}</button>
      </form>
    {/if}
  </div>
</section>
