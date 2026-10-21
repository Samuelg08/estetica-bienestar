<script lang="ts">
  import { onMount } from 'svelte';
  import SolicitarRecuperacion from './lib/SolicitarRecuperacion.svelte';
  import RestablecerPassword from './lib/RestablecerPassword.svelte';
  import LoginForm from './views/LoginForm.svelte';
  import RegistrationForm from './views/RegistrationForm.svelte';
  import ProviderProfileForm from './views/ProviderProfileForm.svelte';
  import ServiceForm from './views/ServiceForm.svelte';
  import AvailabilityManager from './views/AvailabilityManager.svelte';
  import ClientProfileView from './views/ClientProfileView.svelte';
  import ExploracionCatalogo from './views/ExploracionCatalogo.svelte';
  import ServiceDetailView from './views/ServiceDetailView.svelte';
  import { cerrarSesion, consultarSesion } from './services/auth';
  import type { AuthResponse, SesionActiva } from './types/auth';

  const TOKEN_KEY = 'aura.accessToken';

  let sesion = $state<SesionActiva | null>(null);
  let cargandoSesion = $state(true);
  let cerrandoSesion = $state(false);
  let mensajeError = $state<string | null>(null);
  let vista = $state<'login' | 'registro' | 'perfil' | 'catalogo' | 'disponibilidad'>('login');
  let vistaCliente = $state<'perfil' | 'catalogo' | 'detalle'>('perfil');
  let servicioSeleccionadoId = $state<string | null>(null);

  function rutaActual(): string {
    const hash = window.location.hash.replace(/^#/, '');
    return hash.split('?')[0] || '/';
  }

  let ruta = $state(rutaActual());
  const enSolicitudRecuperacion = $derived(ruta.startsWith('/solicitar-recuperacion'));
  const enRestablecerPassword = $derived(ruta.startsWith('/restablecer-password'));

  onMount(() => {
    const actualizarRuta = () => {
      ruta = rutaActual();
    };
    window.addEventListener('hashchange', actualizarRuta);
    return () => window.removeEventListener('hashchange', actualizarRuta);
  });

  function leerToken(): string | null {
    try {
      return sessionStorage.getItem(TOKEN_KEY);
    } catch {
      return null;
    }
  }

  function guardarToken(token: string): void {
    try {
      sessionStorage.setItem(TOKEN_KEY, token);
    } catch {
      return;
    }
  }

  function borrarToken(): void {
    try {
      sessionStorage.removeItem(TOKEN_KEY);
    } catch {
      return;
    }
  }

  onMount(async () => {
    const token = leerToken();
    if (token) {
      try {
        const usuario = await consultarSesion(token);
        sesion = { accessToken: token, usuario };
        if (usuario.rol === 'PROVEEDOR') {
          vista = 'perfil';
        } else {
          vistaCliente = 'perfil';
        }
      } catch {
        borrarToken();
      }
    }
    cargandoSesion = false;
  });

  function iniciarSesion(auth: AuthResponse): void {
    mensajeError = null;
    guardarToken(auth.accessToken);
    sesion = {
      accessToken: auth.accessToken,
      usuario: { id: auth.id, correo: auth.correo, rol: auth.rol }
    };
    if (auth.rol === 'PROVEEDOR') {
      vista = 'perfil';
    } else {
      vistaCliente = 'perfil';
    }
  }

  async function salir(): Promise<void> {
    if (!sesion || cerrandoSesion) return;
    const { accessToken } = sesion;
    cerrandoSesion = true;
    mensajeError = null;

    try {
      await cerrarSesion(accessToken);
    } catch (error) {
      const detalle = error instanceof Error ? error.message : 'No se pudo conectar con el servidor.';
      mensajeError = `Cerramos tu sesión en este dispositivo, pero el servidor no confirmó el cierre: ${detalle}`;
    } finally {
      cerrandoSesion = false;
    }

    borrarToken();
    sesion = null;
    vista = 'login';
    vistaCliente = 'perfil';
    servicioSeleccionadoId = null;
  }
</script>

<div class="min-h-screen bg-[#FAF8F5] text-[#151C28] flex flex-col justify-between">
  <header class="bg-[#FAF8F5]/90 backdrop-blur-md border-b border-[#D8CCC3] sticky top-0 z-30">
    <div class="max-w-5xl mx-auto px-4 sm:px-6 min-h-20 py-3 flex flex-col sm:flex-row items-center justify-between gap-4">
      <a href="#/" class="flex items-center gap-3 no-underline">
        <div class="w-10 h-10 rounded-full bg-[#0B1528] flex items-center justify-center text-[#DF9E7B] shadow-sm">
          <svg class="w-5 h-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path stroke-linecap="round" stroke-linejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
          </svg>
        </div>
        <div>
          <span class="font-editorial text-2xl font-extrabold text-[#0B1528] block leading-none">AURA</span>
          <span class="text-[9px] tracking-[0.2em] uppercase text-[#B8785E] font-bold block mt-1">Portal Profesional • Cali</span>
        </div>
      </a>

      {#if sesion}
        <div class="flex flex-wrap items-center justify-center gap-2">
          <span class="text-[11px] font-bold uppercase tracking-wider px-3 py-1 bg-white text-[#0B1528] border border-[#E6DED8] rounded-full">
            {sesion.usuario.rol === 'CLIENTE' ? 'Cliente' : 'Proveedor'}
          </span>
          {#if sesion.usuario.rol === 'PROVEEDOR'}
            <button
              type="button"
              onclick={() => (vista = 'perfil')}
              class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border cursor-pointer ${vista === 'perfil' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}
            >
              Perfil
            </button>
            <button
              type="button"
              onclick={() => (vista = 'catalogo')}
              class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border cursor-pointer ${vista === 'catalogo' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}
            >
              Catálogo
            </button>
            <button
              type="button"
              onclick={() => (vista = 'disponibilidad')}
              class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border cursor-pointer ${vista === 'disponibilidad' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}
            >
              Disponibilidad
            </button>
          {:else}
            <button
              type="button"
              onclick={() => (vistaCliente = 'perfil')}
              class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border cursor-pointer ${vistaCliente === 'perfil' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}
            >
              Mi Perfil
            </button>
            <button
              type="button"
              onclick={() => { vistaCliente = 'catalogo'; servicioSeleccionadoId = null; }}
              class={`text-[11px] font-bold uppercase px-3 py-2 rounded-full border cursor-pointer ${vistaCliente === 'catalogo' || vistaCliente === 'detalle' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}
            >
              Explorar Servicios
            </button>
          {/if}
          <button
            type="button"
            onclick={salir}
            disabled={cerrandoSesion}
            class="text-[11px] font-bold uppercase tracking-wider px-3 py-2 bg-[#0B1528] text-[#FAF8F5] hover:bg-[#182A4A] rounded-full transition-colors cursor-pointer disabled:opacity-60"
          >
            {cerrandoSesion ? 'Cerrando…' : 'Cerrar sesión'}
          </button>
        </div>
      {:else}
        <nav class="flex flex-wrap items-center gap-2" aria-label="Acceso a la cuenta">
          <button
            type="button"
            onclick={() => { window.location.hash = '#/'; vista = 'login'; }}
            aria-current={!enSolicitudRecuperacion && !enRestablecerPassword && vista === 'login' ? 'page' : undefined}
            class={`text-[11px] font-bold uppercase tracking-wider px-3 py-2 rounded-full border cursor-pointer ${!enSolicitudRecuperacion && !enRestablecerPassword && vista === 'login' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}
          >
            Iniciar sesión
          </button>
          <button
            type="button"
            onclick={() => { window.location.hash = '#/'; vista = 'registro'; }}
            aria-current={!enSolicitudRecuperacion && !enRestablecerPassword && vista === 'registro' ? 'page' : undefined}
            class={`text-[11px] font-bold uppercase tracking-wider px-3 py-2 rounded-full border cursor-pointer ${!enSolicitudRecuperacion && !enRestablecerPassword && vista === 'registro' ? 'bg-[#0B1528] text-white border-[#0B1528]' : 'bg-white text-[#0B1528] border-[#E6DED8]'}`}
          >
            Crear cuenta
          </button>
          <a
            href="#/solicitar-recuperacion"
            class="text-[11px] font-bold uppercase tracking-wider px-3 py-2 bg-[#F3EFEB] text-[#0B1528] hover:bg-[#E6DED8] border border-[#E6DED8] rounded-full transition-colors no-underline"
          >
            HU-03 • Recuperación
          </a>
        </nav>
      {/if}
    </div>
  </header>

  <main class="flex-1 flex items-center justify-center py-8">
    {#if enSolicitudRecuperacion}
      <div class="w-full px-4">
        <SolicitarRecuperacion />
      </div>
    {:else if enRestablecerPassword}
      <div class="w-full px-4">
        <RestablecerPassword />
      </div>
    {:else if cargandoSesion}
      <p class="text-sm text-[#657082]" role="status">Verificando tu sesión…</p>
    {:else if sesion}
      <div class="w-full space-y-8 py-4">
        <section class="max-w-xl mx-auto w-full px-4">
          <div class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
            <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">Sesión activa • HU-02</span>
            <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight mt-2">
              Hola, {sesion.usuario.correo}
            </h1>
            <p class="text-[#657082] text-sm mt-2 leading-relaxed">
              Iniciaste sesión como {sesion.usuario.rol === 'CLIENTE' ? 'cliente' : 'proveedor'}. Tu cuenta solo puede acceder a las funciones autorizadas para ese rol.
            </p>
            {#if mensajeError}
              <div class="mt-6 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-sm text-[#0B1528]" role="alert">
                {mensajeError}
              </div>
            {/if}
          </div>
        </section>

        {#if sesion.usuario.rol === 'PROVEEDOR'}
          {#if vista === 'perfil'}
            <ProviderProfileForm accessToken={sesion.accessToken} providerId={sesion.usuario.id} />
          {:else if vista === 'disponibilidad'}
            <AvailabilityManager accessToken={sesion.accessToken} />
          {:else}
            <ServiceForm accessToken={sesion.accessToken} />
          {/if}
        {:else}
          {#if vistaCliente === 'perfil'}
            <ClientProfileView accessToken={sesion.accessToken} />
          {:else if vistaCliente === 'catalogo'}
            <ExploracionCatalogo
              accessToken={sesion.accessToken}
              onSeleccionarServicio={(id) => {
                servicioSeleccionadoId = id;
                vistaCliente = 'detalle';
              }}
            />
          {:else if vistaCliente === 'detalle' && servicioSeleccionadoId}
            <ServiceDetailView
              servicioId={servicioSeleccionadoId}
              accessToken={sesion.accessToken}
              onVolver={() => (vistaCliente = 'catalogo')}
            />
          {/if}
        {/if}
      </div>
    {:else}
      <div class="w-full">
        {#if mensajeError}
          <div class="max-w-xl mx-auto w-full px-4 mb-6">
            <div class="p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-sm text-[#0B1528]" role="alert">
              {mensajeError}
            </div>
          </div>
        {/if}

        {#if vista === 'login'}
          <LoginForm onSuccess={iniciarSesion} />
          <p class="text-center text-xs text-[#657082] mt-5 px-4">
            ¿No tienes cuenta?
            <button type="button" onclick={() => (vista = 'registro')} class="text-[#B8785E] font-bold hover:underline cursor-pointer">
              Crear cuenta
            </button>
            <span class="mx-1" aria-hidden="true">•</span>
            <a href="#/solicitar-recuperacion" class="text-[#B8785E] font-bold hover:underline no-underline">
              Olvidé mi contraseña
            </a>
          </p>
        {:else}
          <RegistrationForm />
          <p class="text-center text-xs text-[#657082] mt-5 px-4">
            ¿Ya tienes cuenta?
            <button type="button" onclick={() => (vista = 'login')} class="text-[#B8785E] font-bold hover:underline cursor-pointer">
              Iniciar sesión
            </button>
          </p>
        {/if}
      </div>
    {/if}
  </main>
</div>
