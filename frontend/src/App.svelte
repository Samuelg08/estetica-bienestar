<script lang="ts">
  import { onMount } from 'svelte';

  import SolicitarRecuperacion from './lib/SolicitarRecuperacion.svelte';
  import RestablecerPassword from './lib/RestablecerPassword.svelte';
  import LoginForm from './views/LoginForm.svelte';
  import RegistrationForm from './views/RegistrationForm.svelte';
  import ServiceForm from './views/ServiceForm.svelte';
  import SolicitudServicioForm from './views/SolicitudServicioForm.svelte';
  import { cerrarSesion, consultarSesion } from './services/auth';
  import type { AuthResponse, SesionActiva } from './types/auth';

  const TOKEN_KEY = 'aura.accessToken';

  let sesion = $state<SesionActiva | null>(null);
  let cargandoSesion = $state(true);
  let mensajeError = $state<string | null>(null);
  let vista = $state<'login' | 'registro'>('login');

  // Las pantallas de recuperación (HU-03) se resuelven por la ruta con hash (#/...).
  // Se lee window.location.hash directamente, sin depender de svelte-spa-router.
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
      // Sin almacenamiento disponible: la sesión dura hasta recargar la página.
    }
  }

  function borrarToken(): void {
    try {
      sessionStorage.removeItem(TOKEN_KEY);
    } catch {
      // Nada que borrar si el almacenamiento no está disponible.
    }
  }

  onMount(async () => {
    const token = leerToken();
    if (token) {
      try {
        const usuario = await consultarSesion(token);
        sesion = { accessToken: token, usuario };
      } catch {
        // Token vencido o revocado: se descarta y se muestra el login.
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
  }

  async function salir(): Promise<void> {
    if (!sesion) return;
    const { accessToken } = sesion;
    mensajeError = null;

    try {
      await cerrarSesion(accessToken);
    } catch (error) {
      const detalle = error instanceof Error ? error.message : 'No se pudo conectar con el servidor.';
      mensajeError = `Cerramos tu sesión en este dispositivo, pero el servidor no confirmó el cierre: ${detalle}`;
    }

    borrarToken();
    sesion = null;
    vista = 'login';
  }
</script>

<div class="min-h-screen bg-[#FAF8F5] text-[#151C28] flex flex-col justify-between">
  <!-- Barra de aviso top -->
  <div class="bg-[#0B1528] text-[#FAF8F5] text-xs font-medium py-2 px-4 border-b border-[#060D1A]">
    <div class="max-w-5xl mx-auto flex flex-col sm:flex-row justify-between items-center gap-2">
      <div class="flex items-center gap-2">
        <span class="inline-block w-2 h-2 rounded-full bg-[#B8785E] animate-pulse"></span>
        <span class="text-[11px] sm:text-xs tracking-wide">
          Cobertura activa en <strong>Santiago de Cali</strong>: Zonas Sur, Norte, Oeste y Tequendama
        </span>
      </div>
      <span class="text-[11px] text-[#E6DED8]/90 font-medium hidden sm:inline">
        Protocolos de Bioseguridad Certificados • Especialistas Verificados
      </span>
    </div>
  </div>

  <!-- Encabezado principal AURA -->
  <header class="bg-[#FAF8F5]/90 backdrop-blur-md border-b border-[#D8CCC3] sticky top-0 z-30">
    <div class="max-w-5xl mx-auto px-4 sm:px-6 h-20 flex items-center justify-between">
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

      <div class="flex items-center gap-2">
        {#if sesion}
          <button
            type="button"
            onclick={salir}
            class="text-[11px] font-bold uppercase tracking-wider px-3 py-1 bg-[#0B1528] text-[#FAF8F5] hover:bg-[#182A4A] rounded-full transition-colors cursor-pointer"
          >
            Cerrar sesión
          </button>
        {:else}
          <a
            href="#/solicitar-recuperacion"
            class="text-[11px] font-bold uppercase tracking-wider px-3 py-1 bg-[#F3EFEB] text-[#0B1528] hover:bg-[#E6DED8] border border-[#E6DED8] rounded-full transition-colors no-underline"
          >
            HU-03 • Recuperación
          </a>
        {/if}
      </div>
    </div>
  </header>

  <!-- Contenido principal -->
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
          <ServiceForm accessToken={sesion.accessToken} />
        {:else if sesion.usuario.rol === 'CLIENTE'}
          <SolicitudServicioForm accessToken={sesion.accessToken} />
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

  <!-- Pie de página -->
  <footer class="text-center py-5 text-xs text-[#657082] border-t border-[#E6DED8]">
    AURA Cali • Sistema Especializado en Estética y Bienestar a Domicilio
  </footer>
</div>
