<script lang="ts">
  import { onMount } from 'svelte';
  import LoginForm from './views/LoginForm.svelte';
  import RegistrationForm from './views/RegistrationForm.svelte';
  import ProviderProfileForm from './views/ProviderProfileForm.svelte';
  import ServiceForm from './views/ServiceForm.svelte';
  import ClientProfileView from './views/ClientProfileView.svelte';
  import ExploracionCatalogo from './views/ExploracionCatalogo.svelte';
  import ServiceDetailView from './views/ServiceDetailView.svelte';
  import { cerrarSesion, consultarSesion } from './services/auth';
  import type { AuthResponse, SesionActiva } from './types/auth';

  const SESSION_TOKEN_KEY = 'aura.auth.token';
  let vista: 'login' | 'registro' | 'perfil' | 'catalogo' = 'login';
  let vistaCliente: 'perfil' | 'catalogo' | 'detalle' = 'perfil';
  let servicioSeleccionadoId: string | null = null;

  let sesion: SesionActiva | null = null;
  let cargandoSesion = true; let cerrandoSesion = false; let mensajeError: string | null = null;

  onMount(() => {
    const token = sessionStorage.getItem(SESSION_TOKEN_KEY);
    if (!token) { cargandoSesion = false; return; }
    void consultarSesion(token).then((usuario) => {
        sesion = { accessToken: token, usuario };
        if (usuario.rol === 'PROVEEDOR') vista = 'perfil';
      }).catch(() => sessionStorage.removeItem(SESSION_TOKEN_KEY)).finally(() => cargandoSesion = false);
  });

  function iniciarSesion(session: AuthResponse) {
    sessionStorage.setItem(SESSION_TOKEN_KEY, session.accessToken);
    sesion = { accessToken: session.accessToken, usuario: { id: session.id, correo: session.correo, rol: session.rol } };
    if (session.rol === 'PROVEEDOR') vista = 'perfil';
    if (session.rol === 'CLIENTE') vistaCliente = 'perfil';
    mensajeError = null;
  }

  async function cerrarSesionActual() {
    if (!sesion || cerrandoSesion) return;
    cerrandoSesion = true; mensajeError = null;
    try {
      await cerrarSesion(sesion.accessToken); sessionStorage.removeItem(SESSION_TOKEN_KEY);
      sesion = null; vista = 'login'; servicioSeleccionadoId = null;
    } catch (e) { mensajeError = 'Error cerrando sesión.'; } finally { cerrandoSesion = false; }
  }
</script>

<div class="min-h-screen bg-[#FAF8F5] text-[#151C28] flex flex-col justify-between">
  <header class="bg-[#FAF8F5]/90 backdrop-blur-md border-b border-[#D8CCC3] sticky top-0 z-30">
    <div class="max-w-5xl mx-auto px-4 sm:px-6 min-h-20 py-3 flex flex-col sm:flex-row items-center justify-between gap-4">
      <div class="flex items-center gap-3">
        <div class="w-10 h-10 rounded-full bg-[#0B1528] flex items-center justify-center text-[#DF9E7B] shadow-sm"><svg class="w-5 h-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path stroke-linecap="round" stroke-linejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" /></svg></div>
        <div><span class="font-editorial text-2xl font-extrabold text-[#0B1528] block leading-none">AURA</span></div>
      </div>
      {#if sesion}
        <div class="flex flex-wrap items-center justify-center gap-2">
          <span class="text-[11px] font-bold uppercase tracking-wider px-3 py-1 bg-white text-[#0B1528] border border-[#E6DED8] rounded-full">
            {sesion.usuario.rol === 'CLIENTE' ? 'Cliente' : 'Proveedor'}
          </span>
          {#if sesion.usuario.rol === 'PROVEEDOR'}
            <button type="button" onclick={() => (vista = 'perfil')} class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border ${vista === 'perfil' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>Perfil</button>
            <button type="button" onclick={() => (vista = 'catalogo')} class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border ${vista === 'catalogo' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>Catálogo</button>
          {:else}
            <button type="button" onclick={() => (vistaCliente = 'perfil')} class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border ${vistaCliente === 'perfil' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>Mi Perfil</button>
            <button type="button" onclick={() => { vistaCliente = 'catalogo'; servicioSeleccionadoId = null; }} class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border ${vistaCliente === 'catalogo' || vistaCliente === 'detalle' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>Explorar Servicios</button>
          {/if}
          <button type="button" onclick={cerrarSesionActual} disabled={cerrandoSesion} class="text-sm font-semibold text-[#0B1528] ml-2">{cerrandoSesion ? 'Cerrando…' : 'Cerrar sesión'}</button>
        </div>
      {:else}
        <nav class="flex items-center gap-2" aria-label="Acceso a la cuenta">
          <button type="button" onclick={() => (vista = 'login')} aria-current={vista === 'login' ? 'page' : undefined} class={`text-[11px] font-bold uppercase tracking-wider px-3 py-2 rounded-full border ${vista === 'login' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>
            Iniciar sesión
          </button>
          <button type="button" onclick={() => (vista = 'registro')} aria-current={vista === 'registro' ? 'page' : undefined} class={`text-[11px] font-bold uppercase tracking-wider px-3 py-2 rounded-full border ${vista === 'registro' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}>
            Crear cuenta
          </button>
        </nav>
      {/if}
    </div>
  </header>
  <main class="flex-1 flex items-center justify-center py-8">
    {#if cargandoSesion}<p class="text-sm text-[#657082]">Verificando sesión…</p>
    {:else if sesion}
      <div class="w-full py-4">
        <section class="max-w-xl mx-auto w-full px-4 mb-8">
          <div class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
            <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">Sesión activa</span>
            <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight mt-2">
              Hola, {sesion.usuario.correo}
            </h1>
            <p class="text-[#657082] text-sm mt-2 leading-relaxed">
              Iniciaste sesión como {sesion.usuario.rol === 'CLIENTE' ? 'cliente' : 'proveedor'}. Tu cuenta accede a las funciones correspondientes a este perfil.
            </p>
          </div>
        </section>
        {#if sesion.usuario.rol === 'PROVEEDOR'}
          {#if vista === 'perfil'}<ProviderProfileForm accessToken={sesion.accessToken} providerId={sesion.usuario.id} />{:else}<ServiceForm accessToken={sesion.accessToken} />{/if}
        {:else}
          {#if vistaCliente === 'perfil'}<ClientProfileView accessToken={sesion.accessToken} />
          {:else if vistaCliente === 'catalogo'}<ExploracionCatalogo accessToken={sesion.accessToken} onSeleccionarServicio={(id) => { servicioSeleccionadoId = id; vistaCliente = 'detalle'; }} />
          {:else if vistaCliente === 'detalle' && servicioSeleccionadoId}<ServiceDetailView servicioId={servicioSeleccionadoId} accessToken={sesion.accessToken} onVolver={() => (vistaCliente = 'catalogo')} />{/if}
        {/if}
      </div>
    {:else if vista === 'login'}<LoginForm onSuccess={iniciarSesion} />
    {:else}<RegistrationForm />{/if}
  </main>
</div>
