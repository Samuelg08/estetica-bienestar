<script lang="ts">
  import { onMount } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import { restablecerPassword } from '../services/auth';
  import { transicionEntradaVista, transicionSuave } from '../lib/motion';
  import InputContrasena from '../components/InputContrasena.svelte';
  import { MENSAJE_CONTRASENA, esContrasenaValida } from './validacion';
  import { notificarSesionExpirada } from './http';

  const MENSAJE_ENLACE_EXPIRADO = 'Este enlace de recuperación ya expiró. Solicita uno nuevo.';

  let token = $state('');
  let nuevaPassword = $state('');
  let confirmarPassword = $state('');
  let mensaje = $state('');
  let error = $state('');
  let cargando = $state(false);
  let exito = $state(false);

  function tokenExpirado(valor: string): boolean {
    const partes = valor.split('.');
    if (partes.length !== 3) return true;
    try {
      const base64 = partes[1].replace(/-/g, '+').replace(/_/g, '/');
      const datos: unknown = JSON.parse(atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '=')));
      if (typeof datos !== 'object' || datos === null || !('exp' in datos) || typeof datos.exp !== 'number') return false;
      return datos.exp * 1000 <= Date.now();
    } catch {
      return true;
    }
  }

  function leerTokenDelEnlace(): void {
    const hash = window.location.hash;
    token = hash.includes('?') ? new URLSearchParams(hash.split('?')[1]).get('token') ?? '' : '';
    mensaje = '';
    exito = false;
    if (!token) {
      error = 'No se encontró un token válido en el enlace. Por favor, solicita una nueva recuperación.';
    } else if (tokenExpirado(token)) {
      error = MENSAJE_ENLACE_EXPIRADO;
    } else {
      error = '';
    }
  }

  onMount(() => {
    leerTokenDelEnlace();
    window.addEventListener('hashchange', leerTokenDelEnlace);
    return () => window.removeEventListener('hashchange', leerTokenDelEnlace);
  });

  function validar(): string | null {
    if (!esContrasenaValida(nuevaPassword)) return MENSAJE_CONTRASENA;
    if (nuevaPassword !== confirmarPassword) return 'Las contraseñas no coinciden.';
    return null;
  }

  async function handleRestablecer(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    mensaje = '';
    error = '';

    if (!token) {
      error = 'El token de recuperación es requerido.';
      return;
    }
    if (tokenExpirado(token)) {
      error = MENSAJE_ENLACE_EXPIRADO;
      return;
    }

    const problema = validar();
    if (problema) {
      error = problema;
      return;
    }

    cargando = true;
    try {
      mensaje = await restablecerPassword(token, nuevaPassword);
      exito = true;
      notificarSesionExpirada('Tu contraseña cambió. Inicia sesión con la nueva contraseña.');
      nuevaPassword = '';
      confirmarPassword = '';
    } catch (err) {
      if (err instanceof TypeError) {
        error = 'No se pudo conectar con el servidor backend.';
      } else {
        error = err instanceof Error ? err.message : 'El enlace ha expirado o el token es inválido.';
      }
    } finally {
      cargando = false;
    }
  }
</script>

<div class="w-full max-w-md mx-auto p-6 sm:p-8 bg-[#1C1B26] border border-[#34313F] rounded-2xl shadow-xl my-4 motion-screen-enter" in:fly={transicionEntradaVista()}>
  <div class="text-center mb-6">
    <div class="w-12 h-12 mx-auto mb-3 rounded-2xl bg-[#20202B] border border-[#8060FF]/50 flex items-center justify-center text-[#35D6D0]">
      <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z"/>
      </svg>
    </div>
    <h2 class="text-xl font-extrabold text-[#F7F5FC] tracking-tight">Restablecer Contraseña</h2>
    <p class="text-xs text-[#A5A1B3] mt-1">Ingresa tu nueva clave para actualizar el acceso a tu cuenta AURA.</p>
  </div>

  {#if exito}
    <div class="p-5 bg-[#20202B] border border-[#35D6D0]/60 rounded-xl text-center space-y-3" role="status" in:fade={transicionSuave()}>
      <div class="text-[#35D6D0] font-bold text-sm">¡Operación Exitosa!</div>
      <p class="text-xs text-[#F7F5FC]">{mensaje}</p>
      <a
        href="#/"
        class="motion-btn inline-block mt-2 px-4 py-2.5 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] text-xs font-bold rounded-xl no-underline"
      >
        Ir a iniciar sesión
      </a>
    </div>
  {:else}
    <form onsubmit={handleRestablecer} class="space-y-4" novalidate>
      <div>
        <label for="nuevaPassword" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
          Nueva Contraseña
        </label>
        <InputContrasena id="nuevaPassword" bind:value={nuevaPassword} autocomplete="new-password" placeholder="Mínimo 8 caracteres" clase="w-full px-4 py-2.5 text-sm bg-[#20202B] border border-[#34313F] rounded-xl text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors" />
        <span class="text-[10px] text-[#A5A1B3] mt-1 block">Mayúscula, minúscula y número, sin espacios.</span>
      </div>

      <div>
        <label for="confirmarPassword" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
          Confirmar Contraseña
        </label>
        <InputContrasena id="confirmarPassword" bind:value={confirmarPassword} autocomplete="new-password" placeholder="Repite la nueva contraseña" clase="w-full px-4 py-2.5 text-sm bg-[#20202B] border border-[#34313F] rounded-xl text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors" />
      </div>

      {#if error}
        <div class="p-3.5 bg-[#20202B] border border-[#FF5597]/60 text-[#FF5597] text-xs rounded-xl" role="alert" in:fade={transicionSuave()}>
          {error}
        </div>
      {/if}

      <button
        type="submit"
        disabled={cargando || !token}
        class="motion-btn w-full py-3 px-4 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] text-xs font-bold tracking-wider uppercase rounded-xl disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer"
      >
        {cargando ? 'Guardando...' : 'Guardar Nueva Contraseña'}
      </button>
    </form>

    <div class="mt-5 text-center">
      <a href="#/solicitar-recuperacion" class="motion-btn text-xs text-[#35D6D0] hover:underline font-semibold no-underline">
        ¿El enlace expiró? Solicita uno nuevo aquí
      </a>
    </div>
  {/if}
</div>
