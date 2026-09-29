<script lang="ts">
  let correoElectronico = '';
  let mensaje = '';
  let error = '';
  let cargando = false;

  const API_URL = 'http://localhost:8080/api/v1/auth/recuperacion-password/solicitar';

  async function handleSolicitar() {
    mensaje = '';
    error = '';
    cargando = true;

    try {
      const response = await fetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ correoElectronico })
      });

      const data = await response.json();

      if (response.ok) {
        mensaje = data.mensaje || 'Si el correo está registrado, recibirás un enlace de recuperación.';
      } else {
        error = data.mensaje || 'Ocurrió un error al procesar la solicitud.';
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
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 8l7.89 5.26a2 2 0 002.22 0L21 8M5 19h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z"/>
      </svg>
    </div>
    <h2 class="text-xl font-extrabold text-[#0B1528] tracking-tight">Recuperar Contraseña</h2>
    <p class="text-xs text-[#657082] mt-1">Ingresa tu correo registrado para enviarte las instrucciones de acceso.</p>
  </div>

  <form on:submit|preventDefault={handleSolicitar} class="space-y-4">
    <div>
      <label for="correoElectronico" class="block text-xs font-bold uppercase tracking-wider text-[#0B1528] mb-1">
        Correo Electrónico
      </label>
      <input 
        id="correoElectronico"
        type="correoElectronico" 
        bind:value={correoElectronico}
        placeholder="ejemplo@correo.com"
        required
        class="w-full px-3 py-2 text-sm bg-[#FAF8F5] border border-[#D8CCC3] rounded-xl focus:outline-none focus:border-[#0B1528] transition-colors"
      />
    </div>

    {#if mensaje}
      <div class="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs rounded-xl">
        {mensaje}
      </div>
    {/if}

    {#if error}
      <div class="p-3 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-xl">
        {error}
      </div>
    {/if}

    <button 
      type="submit" 
      disabled={cargando}
      class="w-full py-2.5 px-4 bg-[#0B1528] hover:bg-[#15243f] text-[#FAF8F5] text-xs font-bold tracking-wider uppercase rounded-xl transition-colors disabled:opacity-50 shadow-sm"
    >
      {cargando ? 'Enviando...' : 'Enviar Enlace de Recuperación'}
    </button>
  </form>

  <div class="mt-5 text-center">
    <a href="#/" class="text-xs text-[#B8785E] hover:underline font-medium no-underline">
      ← Volver al inicio
    </a>
  </div>
</div>
