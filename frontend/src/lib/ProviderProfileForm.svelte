<script lang="ts">
  import type { PerfilProveedor, PerfilProveedorRequest } from '../types/provider-profile';

  let { accessToken } = $props<{ accessToken: string }>();
  const apiUrl = 'http://localhost:8080/api/providers/profile';

  let descripcionProfesional = $state('');
  let experienciaAnios = $state<number | null>(null);
  let especialidades = $state('');
  let zonasTexto = $state('');
  let cargando = $state(true);
  let guardando = $state(false);
  let error = $state<string | null>(null);
  let exito = $state<string | null>(null);

  async function cargarPerfil() {
    cargando = true;
    error = null;
    try {
      const response = await fetch(apiUrl, { headers: { Authorization: `Bearer ${accessToken}` } });
      if (!response.ok) throw new Error(`No se pudo cargar el perfil (${response.status}).`);
      const perfil: PerfilProveedor = await response.json();
      descripcionProfesional = perfil.descripcionProfesional ?? '';
      experienciaAnios = perfil.experienciaAnios;
      especialidades = perfil.especialidades ?? '';
      zonasTexto = perfil.zonasAtencion.join('\n');
    } catch (err) {
      error = err instanceof Error ? err.message : 'No se pudo conectar con el servidor.';
    } finally {
      cargando = false;
    }
  }

  async function guardarPerfil(event: SubmitEvent) {
    event.preventDefault();
    error = null;
    exito = null;
    const zonasAtencion = [...new Set(zonasTexto.split(/[\n,;]/).map((zona) => zona.trim()).filter(Boolean))];
    if (zonasAtencion.length > 30) {
      error = 'Puedes registrar hasta 30 ciudades, barrios o sectores.';
      return;
    }
    guardando = true;
    const request: PerfilProveedorRequest = {
      descripcionProfesional: descripcionProfesional.trim(),
      experienciaAnios,
      especialidades: especialidades.trim(),
      zonasAtencion
    };
    try {
      const response = await fetch(apiUrl, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${accessToken}` },
        body: JSON.stringify(request)
      });
      if (!response.ok) {
        const body = await response.json().catch(() => null);
        const message = typeof body === 'object' && body !== null && 'message' in body && typeof body.message === 'string'
          ? body.message
          : `No se pudo guardar el perfil (${response.status}).`;
        throw new Error(message);
      }
      const perfil: PerfilProveedor = await response.json();
      zonasTexto = perfil.zonasAtencion.join('\n');
      exito = 'Tu perfil profesional y tus zonas de atención se actualizaron.';
    } catch (err) {
      error = err instanceof Error ? err.message : 'No se pudo conectar con el servidor.';
    } finally {
      guardando = false;
    }
  }

  cargarPerfil();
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
      <p class="text-sm text-[#657082]">Cargando perfil…</p>
    {:else}
      <form onsubmit={guardarPerfil} class="space-y-5">
        <div>
          <label for="descripcionProfesional" class="block text-sm font-semibold mb-1.5">Descripción profesional</label>
          <textarea id="descripcionProfesional" bind:value={descripcionProfesional} maxlength="1000" rows="4" class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E]" placeholder="Presenta tu experiencia y forma de trabajar"></textarea>
          <span class="text-xs text-[#657082]">Hasta 1000 caracteres.</span>
        </div>
        <div class="grid sm:grid-cols-2 gap-4">
          <div>
            <label for="experiencia" class="block text-sm font-semibold mb-1.5">Años de experiencia</label>
            <input id="experiencia" type="number" bind:value={experienciaAnios} min="0" max="80" class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E]" />
          </div>
          <div>
            <label for="especialidades" class="block text-sm font-semibold mb-1.5">Especialidades</label>
            <input id="especialidades" bind:value={especialidades} maxlength="500" class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E]" placeholder="Ej. masajes relajantes, cuidado facial" />
          </div>
        </div>
        <div>
          <label for="zonas" class="block text-sm font-semibold mb-1.5">Ciudades, barrios o sectores de atención</label>
          <textarea id="zonas" bind:value={zonasTexto} rows="5" class="w-full px-4 py-3 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E]" placeholder="Una zona por línea"></textarea>
          <p class="text-xs text-[#657082] mt-1">Hasta 30 zonas. Son informativas; no calculamos distancias ni validamos cobertura.</p>
        </div>
        <button type="submit" disabled={guardando} class="w-full py-3.5 px-6 bg-[#0B1528] hover:bg-[#182A4A] text-white font-bold rounded-xl text-sm disabled:opacity-60">{guardando ? 'Guardando…' : 'Guardar perfil'}</button>
      </form>
    {/if}
  </div>
</section>
