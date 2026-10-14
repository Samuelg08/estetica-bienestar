<script lang="ts">
  import Router from 'svelte-spa-router';
  
  // Importación de componentes
  import ServiceForm from './lib/ServiceForm.svelte';
  import SolicitarRecuperacion from './lib/SolicitarRecuperacion.svelte';
  import RestablecerPassword from './lib/RestablecerPassword.svelte';
  import { onMount } from 'svelte';
  import LoginForm from './views/LoginForm.svelte';
  import RegistrationForm from './views/RegistrationForm.svelte';
  import ServiceForm from './views/ServiceForm.svelte';
  import { cerrarSesion, consultarSesion } from './services/auth';
  import type { AuthResponse, SesionActiva } from './types/auth';

  // Mapa de rutas de la aplicación AURA
  const routes = {
    // Ruta principal (HU-06: Catálogo / Formulario de Servicios)
    '/': ServiceForm,
    '/catalogo': ServiceForm,

    // Rutas para la HU-03 (Recuperación de Contraseña)
    '/solicitar-recuperacion': SolicitarRecuperacion,
    '/restablecer-password': RestablecerPassword,

    // Ruta por defecto para URLs no reconocidas
    '*': ServiceForm
  };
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
        <a 
          href="#/solicitar-recuperacion" 
          class="text-[11px] font-bold uppercase tracking-wider px-3 py-1 bg-[#F3EFEB] text-[#0B1528] hover:bg-[#E6DED8] border border-[#E6DED8] rounded-full transition-colors no-underline"
        >
          HU-03 • Recuperación
        </a>
      </div>
    </div>
  </header>

  <!-- Contenido dinámico con enrutador -->
  <main class="flex-1 flex items-center justify-center py-8 px-4">
    <Router {routes} />
  <main class="flex-1 flex items-center justify-center py-8">
    {#if cargandoSesion}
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
      {/if}
      </div>
    {:else if vista === 'login'}
      <LoginForm onSuccess={iniciarSesion} />
    {:else}
      <RegistrationForm />
    {/if}
  </main>

  <!-- Pie de página -->
  <footer class="text-center py-5 text-xs text-[#657082] border-t border-[#E6DED8]">
    AURA Cali • Sistema Especializado en Estética y Bienestar a Domicilio
  </footer>
</div>


