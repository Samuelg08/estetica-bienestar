<script lang="ts">
  import { onMount } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import { restablecerPassword } from '../services/auth';
  import { transicionEntradaVista, transicionSuave } from '../lib/motion';

  let token = $state('');
  let nuevaPassword = $state('');
  let confirmarPassword = $state('');
  let mensaje = $state('');
  let error = $state('');
  let cargando = $state(false);
  let exito = $state(false);

  onMount(() => {
    const hash = window.location.hash;
    if (hash.includes('?')) {
      const params = new URLSearchParams(hash.split('?')[1]);
      token = params.get('token') || '';
    }

    if (!token) {
      error = 'No se encontró un token válido en el enlace. Por favor, solicita una nueva recuperación.';
    }
  });

  function validar(): string | null {
    const bytes = new TextEncoder().encode(nuevaPassword).length;

    if (nuevaPassword.length < 8 || nuevaPassword.length > 70 || !/\p{L}/u.test(nuevaPassword) || !/\d/.test(nuevaPassword)) {
      return 'Usa entre 8 y 70 caracteres, con una letra y un número.';
    }
    if (bytes > 72) return 'La contraseña no puede exceder 72 bytes en UTF-8.';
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

    const problema = validar();
    if (problema) {
      error = problema;
      return;
    }

    cargando = true;
    try {
      mensaje = await restablecerPassword(token, nuevaPassword);
      exito = true;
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
        Ir al Catálogo / Inicio
      </a>
    </div>
  {:else}
    <form onsubmit={handleRestablecer} class="space-y-4" novalidate>
      <div>
        <label for="nuevaPassword" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
          Nueva Contraseña
        </label>
        <input
          id="nuevaPassword"
          type="password"
          bind:value={nuevaPassword}
          maxlength="70"
          autocomplete="new-password"
          placeholder="Mínimo 8 caracteres"
          required
          class="w-full px-4 py-2.5 text-sm bg-[#20202B] border border-[#34313F] rounded-xl text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors"
        />
        <span class="text-[10px] text-[#A5A1B3] mt-1 block">Incluye al menos una letra y un número.</span>
      </div>

      <div>
        <label for="confirmarPassword" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
          Confirmar Contraseña
        </label>
        <input
          id="confirmarPassword"
          type="password"
          bind:value={confirmarPassword}
          maxlength="70"
          autocomplete="new-password"
          placeholder="Repite la nueva contraseña"
          required
          class="w-full px-4 py-2.5 text-sm bg-[#20202B] border border-[#34313F] rounded-xl text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors"
        />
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
