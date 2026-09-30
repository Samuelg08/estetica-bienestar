<script lang="ts">
  import { onMount } from 'svelte';

  let token = '';
  let nuevaPassword = '';
  let confirmarPassword = '';
  let mensaje = '';
  let error = '';
  let cargando = false;
  let exito = false;

  const API_URL = 'http://localhost:8080/api/v1/auth/recuperacion-password/restablecer';

  onMount(() => {
    // Extraer token desde la URL con hash (#/restablecer-password?token=...)
    const hash = window.location.hash;
    if (hash.includes('?')) {
      const queryString = hash.split('?')[1];
      const params = new URLSearchParams(queryString);
      token = params.get('token') || '';
    }

    if (!token) {
      error = 'No se encontró un token válido en el enlace. Por favor, solicita una nueva recuperación.';
    }
  });

  async function handleRestablecer() {
    mensaje = '';
    error = '';

    if (nuevaPassword.length < 8) {
      error = 'La contraseña debe tener al menos 8 caracteres.';
      return;
    }

    if (nuevaPassword !== confirmarPassword) {
      error = 'Las contraseñas no coinciden.';
      return;
    }

    if (!token) {
      error = 'El token de recuperación es requerido.';
      return;
    }

    cargando = true;

    try {
      const response = await fetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ 
          token: token, 
          nuevaContrasena: nuevaPassword // Coincide con RestablecerPasswordDTO en Spring Boot
        })
      });

      const data = await response.json();

      if (response.ok) {
        exito = true;
        mensaje = data.mensaje || '¡Tu contraseña ha sido restablecida con éxito!';
      } else {
        error = data.mensaje || 'El enlace ha expirado o el token es inválido.';
      }
    } catch (err) {
      error = 'No se pudo conectar con el servidor backend.';
    } finally {
      cargando = false;
    }
  }
</script>

<div class="w-full max-w-md mx-auto p-6 sm:p-8 bg-white border border-[#E6DED8] rounded-2xl shadow-sm my-4">
  <div class="text-center mb-6">
    <div class="w-12 h-12 mx-auto mb-3 rounded-full bg-[#0B1528] flex items-center justify-center text-[#DF9E7B]">
      <svg class="w-6 h-6" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z"/>
      </svg>
    </div>
    <h2 class="text-xl font-extrabold text-[#0B1528] tracking-tight">Restablecer Contraseña</h2>
    <p class="text-xs text-[#657082] mt-1">Ingresa tu nueva clave para actualizar el acceso a tu cuenta AURA.</p>
  </div>

  {#if exito}
    <!-- Bloque ejecutado cuando el restablecimiento es exitoso -->
    <div class="p-4 bg-emerald-50 border border-emerald-200 rounded-xl text-center space-y-3">
      <div class="text-emerald-700 font-bold text-sm">¡Operación Exitosa!</div>
      <p class="text-xs text-emerald-800">{mensaje}</p>
      <a 
        href="#/" 
        class="inline-block mt-2 px-4 py-2 bg-[#0B1528] text-[#FAF8F5] text-xs font-bold rounded-xl hover:bg-[#15243f] transition-colors no-underline"
      >
        Ir al Catálogo / Inicio
      </a>
    </div>
  {:else}
    <!-- Formulario de ingreso de nueva contraseña -->
    <form on:submit|preventDefault={handleRestablecer} class="space-y-4">
      <div>
        <label for="nuevaPassword" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-1">
          Nueva Contraseña
        </label>
        <input 
          id="nuevaPassword"
          type="password" 
          bind:value={nuevaPassword}
          placeholder="Mínimo 8 caracteres"
          required
          class="w-full px-3 py-2 text-sm bg-[#FAF8F5] border border-[#D8CCC3] rounded-xl focus:outline-none focus:border-[#0B1528] transition-colors"
        />
      </div>

      <div>
        <label for="confirmarPassword" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-1">
          Confirmar Contraseña
        </label>
        <input 
          id="confirmarPassword"
          type="password" 
          bind:value={confirmarPassword}
          placeholder="Repite la nueva contraseña"
          required
          class="w-full px-3 py-2 text-sm bg-[#FAF8F5] border border-[#D8CCC3] rounded-xl focus:outline-none focus:border-[#0B1528] transition-colors"
        />
      </div>

      {#if error}
        <div class="p-3 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-xl">
          {error}
        </div>
      {/if}

      <button 
        type="submit" 
        disabled={cargando || !token}
        class="w-full py-2.5 px-4 bg-[#0B1528] hover:bg-[#15243f] text-[#FAF8F5] text-xs font-bold tracking-wider uppercase rounded-xl transition-colors disabled:opacity-50 disabled:cursor-not-allowed shadow-sm"
      >
        {cargando ? 'Guardando...' : 'Guardar Nueva Contraseña'}
      </button>
    </form>

    <div class="mt-5 text-center">
      <a href="#/solicitar-recuperacion" class="text-xs text-[#B8785E] hover:underline font-medium no-underline">
        ¿El enlace expiró? Solicita uno nuevo aquí
      </a>
    </div>
  {/if}
</div>