<script lang="ts">
  import { onDestroy } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import { solicitarRecuperacion } from '../services/auth';
  import { transicionEntradaVista, transicionSuave } from '../lib/motion';
  import { MENSAJE_CORREO, PATRON_CORREO } from './validacion';

  const ESPERA_REENVIO_SEGUNDOS = 60;

  let correo = $state('');
  let mensaje = $state('');
  let error = $state('');
  let cargando = $state(false);
  let segundosEspera = $state(0);
  let temporizador: ReturnType<typeof setInterval> | null = null;

  function iniciarEspera(): void {
    segundosEspera = ESPERA_REENVIO_SEGUNDOS;
    if (temporizador) clearInterval(temporizador);
    temporizador = setInterval(() => {
      segundosEspera -= 1;
      if (segundosEspera <= 0 && temporizador) {
        clearInterval(temporizador);
        temporizador = null;
      }
    }, 1000);
  }

  onDestroy(() => {
    if (temporizador) clearInterval(temporizador);
  });

  async function handleSolicitar(event: SubmitEvent): Promise<void> {
    event.preventDefault();
    mensaje = '';
    error = '';
    if (segundosEspera > 0) return;
    if (!PATRON_CORREO.test(correo)) {
      error = MENSAJE_CORREO;
      return;
    }
    cargando = true;

    try {
      mensaje = await solicitarRecuperacion(correo.trim());
      iniciarEspera();
    } catch (err) {
      if (err instanceof TypeError) {
        error = 'No se pudo conectar con el servidor backend.';
      } else {
        error = err instanceof Error ? err.message : 'Ocurrió un error al procesar la solicitud.';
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
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 8l7.89 5.26a2 2 0 002.22 0L21 8M5 19h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z"/>
      </svg>
    </div>
    <h2 class="text-xl font-extrabold text-[#F7F5FC] tracking-tight">Recuperar Contraseña</h2>
    <p class="text-xs text-[#A5A1B3] mt-1">Ingresa tu correo registrado para enviarte las instrucciones de acceso.</p>
  </div>

  <form onsubmit={handleSolicitar} class="space-y-4" novalidate>
    <div>
      <label for="correo" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
        Correo Electrónico
      </label>
      <input
        id="correo"
        type="email"
        bind:value={correo}
        maxlength="50"
        placeholder="ejemplo@correo.com"
        required
        class="w-full px-4 py-2.5 text-sm bg-[#20202B] border border-[#34313F] rounded-xl text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:border-[#8060FF] focus:ring-2 focus:ring-[#8060FF]/30 transition-colors"
      />
    </div>

    {#if mensaje}
      <div class="p-3.5 bg-[#20202B] border border-[#35D6D0]/60 text-[#35D6D0] text-xs rounded-xl" role="status" in:fade={transicionSuave()}>
        {mensaje}
      </div>
    {/if}

    {#if error}
      <div class="p-3.5 bg-[#20202B] border border-[#FF5597]/60 text-[#FF5597] text-xs rounded-xl" role="alert" in:fade={transicionSuave()}>
        {error}
      </div>
    {/if}

    <button
      type="submit"
      disabled={cargando || segundosEspera > 0}
      class="motion-btn w-full py-3 px-4 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] text-xs font-bold tracking-wider uppercase rounded-xl disabled:opacity-50 cursor-pointer"
    >
      {cargando ? 'Enviando...' : segundosEspera > 0 ? `Puedes reenviar en ${segundosEspera} s` : 'Enviar Enlace de Recuperación'}
    </button>
  </form>

  <div class="mt-5 text-center">
    <a href="#/" class="motion-btn text-xs text-[#35D6D0] hover:underline font-semibold no-underline">
      ← Volver al inicio
    </a>
  </div>
</div>
