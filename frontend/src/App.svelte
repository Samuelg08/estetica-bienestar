<script lang="ts">
  import { onMount } from 'svelte';
  import { fade, fly } from 'svelte/transition';
  import SolicitarRecuperacion from './lib/SolicitarRecuperacion.svelte';
  import RestablecerPassword from './lib/RestablecerPassword.svelte';
  import LoginForm from './views/LoginForm.svelte';
  import RegistrationForm from './views/RegistrationForm.svelte';
  import ProviderProfileForm from './views/ProviderProfileForm.svelte';
  import ServiceForm from './views/ServiceForm.svelte';
  import AvailabilityManager from './views/AvailabilityManager.svelte';
  import SolicitudesRecibidasView from './views/SolicitudesRecibidasView.svelte';
  import AgendaProveedorView from './views/AgendaProveedorView.svelte';
  import ClientProfileView from './views/ClientProfileView.svelte';
  import ExploracionCatalogo from './views/ExploracionCatalogo.svelte';
  import ProviderPublicProfileView from './views/ProviderPublicProfileView.svelte';
  import ServiceDetailView from './views/ServiceDetailView.svelte';
  import SolicitudServicioForm from './views/SolicitudServicioForm.svelte';
  import MisSolicitudesView from './views/MisSolicitudesView.svelte';
  import { cerrarSesion, consultarSesion } from './services/auth';
  import { obtenerMisSolicitudes } from './services/solicitud';
  import { obtenerSolicitudesRecibidas } from './services/solicitud-proveedor';
  import type { AuthResponse, SesionActiva } from './types/auth';
  import { transicionEntradaVista, transicionSuave } from './lib/motion';
  import { theme } from './lib/theme.svelte';
  import { EVENTO_SESION_EXPIRADA, EVENTO_TOKEN_ACTUALIZADO, MENSAJE_SESION_EXPIRADA } from './lib/http';

  const TOKEN_KEY = 'aura.accessToken';

  let sesion = $state<SesionActiva | null>(null);
  let cargandoSesion = $state(true);
  let cerrandoSesion = $state(false);
  let mensajeError = $state<string | null>(null);
  let vista = $state<'login' | 'registro' | 'perfil' | 'catalogo' | 'disponibilidad' | 'solicitudes' | 'agenda'>('login');
  let vistaCliente = $state<'perfil' | 'catalogo' | 'proveedor' | 'solicitar' | 'solicitudes' | 'detalle'>('perfil');
  let origenDetalle = $state<'catalogo' | 'proveedor' | 'directo'>('directo');
  let proveedorSeleccionadoId = $state<string | null>(null);
  let servicioSeleccionadoId = $state<string | null>(null);

  function decodificarSeguro(valor: string): string {
    try {
      return decodeURIComponent(valor);
    } catch {
      return valor;
    }
  }

  function rutaActual(): string {
    if (window.location.hash.length > 0) {
      const hash = window.location.hash.replace(/^#/, '').split('?')[0];
      if (!hash || hash === '/') {
        return '/';
      }
      return hash.startsWith('/') ? hash : `/${hash}`;
    }
    const path = window.location.pathname.split('?')[0];
    return path && path !== '/' ? path : '/';
  }

  function normalizarSegmentoId(crudo: string): string {
    const decodificado = decodificarSeguro(crudo);
    const limpio = decodificado.trim();
    return limpio || ' ';
  }

  function extraerProveedorRuta(valor: string): string | null {
    const limpio = valor.replace(/\/+$/, '');
    const coincidenciaCatalogo = /^\/(?:catalog\/providers|catalogo\/proveedores)\/(.+)$/i.exec(limpio);
    if (coincidenciaCatalogo) {
      return normalizarSegmentoId(coincidenciaCatalogo[1]);
    }
    const coincidenciaDirecta = /^\/(?:providers|proveedores|provider|proveedor)\/(.+)$/i.exec(limpio);
    if (!coincidenciaDirecta) return null;
    const resto = coincidenciaDirecta[1];
    if (/^(?:profile|availability)(?:\/|$)/i.test(resto.trim())) {
      return null;
    }
    return normalizarSegmentoId(resto);
  }

  function extraerServicioRuta(valor: string): string | null {
    const limpio = valor.replace(/\/+$/, '');
    const coincidenciaCatalogo = /^\/(?:catalog\/services|catalogo\/servicios)\/(.+)$/i.exec(limpio);
    if (coincidenciaCatalogo) {
      return normalizarSegmentoId(coincidenciaCatalogo[1]);
    }
    const coincidenciaDirecta = /^\/(?:services|servicios|service|servicio)\/(.+)$/i.exec(limpio);
    if (!coincidenciaDirecta) return null;
    const resto = coincidenciaDirecta[1];
    if (/^me(?:\/|$)/i.test(resto.trim())) {
      return null;
    }
    return normalizarSegmentoId(resto);
  }

  function esRutaCatalogoGeneral(valor: string): boolean {
    const limpio = valor.replace(/\/+$/, '').toLowerCase();
    return (
      limpio === '/catalog' ||
      limpio === '/catalogo' ||
      limpio === '/catalog/providers' ||
      limpio === '/catalogo/proveedores' ||
      limpio === '/catalog/services' ||
      limpio === '/catalogo/servicios' ||
      limpio === '/providers' ||
      limpio === '/proveedores' ||
      limpio === '/services' ||
      limpio === '/servicios'
    );
  }

  type VistaProveedor = 'perfil' | 'catalogo' | 'disponibilidad' | 'solicitudes' | 'agenda';
  type VistaClienteFija = 'perfil' | 'solicitar' | 'solicitudes';

  const RUTAS_PROVEEDOR: Record<VistaProveedor, string> = {
    perfil: '/panel/perfil',
    catalogo: '/panel/servicios',
    disponibilidad: '/panel/disponibilidad',
    solicitudes: '/panel/solicitudes',
    agenda: '/panel/agenda'
  };

  const RUTAS_CLIENTE: Record<VistaClienteFija, string> = {
    perfil: '/cliente/perfil',
    solicitar: '/cliente/solicitar',
    solicitudes: '/cliente/solicitudes'
  };

  function vistaProveedorDesdeRuta(valor: string): VistaProveedor | null {
    const limpio = valor.replace(/\/+$/, '');
    const entrada = (Object.entries(RUTAS_PROVEEDOR) as [VistaProveedor, string][]).find(([, rutaVista]) => rutaVista === limpio);
    return entrada ? entrada[0] : null;
  }

  function vistaClienteDesdeRuta(valor: string): VistaClienteFija | null {
    const limpio = valor.replace(/\/+$/, '');
    const entrada = (Object.entries(RUTAS_CLIENTE) as [VistaClienteFija, string][]).find(([, rutaVista]) => rutaVista === limpio);
    return entrada ? entrada[0] : null;
  }

  function irAVistaProveedor(destino: VistaProveedor): void {
    vista = destino;
    actualizarUrlHash(`#${RUTAS_PROVEEDOR[destino]}`);
  }

  let reservaInicial = $state<{ proveedorId: string; servicioId: string } | null>(null);
  let pendientesProveedor = $state(0);
  let sugeridasCliente = $state(0);

  async function actualizarAvisos(token: string, rol: string): Promise<void> {
    try {
      if (rol === 'PROVEEDOR') {
        const recibidas = await obtenerSolicitudesRecibidas(token);
        pendientesProveedor = recibidas.filter((solicitud) => solicitud.estado === 'Pendiente').length;
      } else {
        const pagina = await obtenerMisSolicitudes(token, { estado: 'Sugerida', tamano: 1 });
        sugeridasCliente = pagina.totalElementos;
      }
    } catch {
      return;
    }
  }

  $effect(() => {
    const actual = sesion;
    void vista;
    void vistaCliente;
    if (actual) void actualizarAvisos(actual.accessToken, actual.usuario.rol);
  });

  function irASolicitarServicio(proveedorId: string, servicioId: string): void {
    irAVistaCliente('solicitar');
    reservaInicial = { proveedorId, servicioId };
  }

  function irAVistaCliente(destino: VistaClienteFija): void {
    reservaInicial = null;
    vistaCliente = destino;
    origenDetalle = 'directo';
    proveedorSeleccionadoId = null;
    servicioSeleccionadoId = null;
    actualizarUrlHash(`#${RUTAS_CLIENTE[destino]}`);
  }

  function esRutaPanelProveedor(valor: string): boolean {
    return /^\/(?:panel|providers\/profile|providers\/availability)(?:\/|$)/i.test(valor.replace(/\/+$/, ''));
  }

  function esRutaPrivadaCliente(valor: string): boolean {
    return /^\/cliente(?:\/|$)/i.test(valor.replace(/\/+$/, ''));
  }

  function esRutaProtegidaCatalogo(valor: string): boolean {
    const limpio = valor.replace(/\/+$/, '');
    if (esRutaPanelProveedor(limpio)) {
      return false;
    }
    return /^\/(?:catalog|catalogo|providers|proveedores|provider|proveedor|services|servicios|service|servicio)(?:\/|$)/i.test(limpio);
  }

  let ruta = $state(rutaActual());
  const enSolicitudRecuperacion = $derived(ruta.startsWith('/solicitar-recuperacion'));
  const enRestablecerPassword = $derived(ruta.startsWith('/restablecer-password'));
  const intentoAccesoSinSesion = $derived(
    !cargandoSesion &&
    !sesion &&
    !enSolicitudRecuperacion &&
    !enRestablecerPassword &&
    (esRutaProtegidaCatalogo(ruta) || esRutaPanelProveedor(ruta) || esRutaPrivadaCliente(ruta))
  );
  const avisoAccesoRestringido = $derived(
    esRutaPanelProveedor(ruta)
      ? 'Debes iniciar sesión como proveedor para entrar a esta sección de tu panel.'
      : esRutaPrivadaCliente(ruta)
        ? 'Debes iniciar sesión como cliente para ver tu perfil, solicitar un servicio o consultar tus solicitudes.'
        : 'Debes iniciar sesión para consultar el perfil de un proveedor, su catálogo o el detalle de un servicio.'
  );

  function actualizarUrlHash(nuevoHash: string): void {
    if (window.location.pathname !== '/') {
      window.history.pushState(null, '', `/${nuevoHash}`);
    } else if (window.location.hash !== nuevoHash) {
      window.location.hash = nuevoHash;
    }
    ruta = rutaActual();
  }

  function irAInicio(event?: MouseEvent): void {
    event?.preventDefault();
    if (sesion) {
      if (sesion.usuario.rol === 'PROVEEDOR') {
        irAVistaProveedor('perfil');
      } else {
        irACatalogoCliente();
      }
      return;
    }
    vista = 'login';
    actualizarUrlHash('#/');
  }

  function aplicarRutaCliente(rutaDestino: string): boolean {
    const vistaFija = vistaClienteDesdeRuta(rutaDestino);
    if (vistaFija !== null) {
      proveedorSeleccionadoId = null;
      servicioSeleccionadoId = null;
      origenDetalle = 'directo';
      vistaCliente = vistaFija;
      return true;
    }
    const provId = extraerProveedorRuta(rutaDestino);
    if (provId !== null) {
      proveedorSeleccionadoId = provId;
      servicioSeleccionadoId = null;
      origenDetalle = 'directo';
      vistaCliente = 'proveedor';
      return true;
    }
    const servId = extraerServicioRuta(rutaDestino);
    if (servId !== null) {
      proveedorSeleccionadoId = null;
      servicioSeleccionadoId = servId;
      origenDetalle = 'directo';
      vistaCliente = 'detalle';
      return true;
    }
    if (esRutaCatalogoGeneral(rutaDestino)) {
      proveedorSeleccionadoId = null;
      servicioSeleccionadoId = null;
      origenDetalle = 'directo';
      vistaCliente = 'catalogo';
      return true;
    }
    return false;
  }

  function irACatalogoCliente(): void {
    proveedorSeleccionadoId = null;
    servicioSeleccionadoId = null;
    origenDetalle = 'directo';
    vistaCliente = 'catalogo';
    actualizarUrlHash('#/catalog');
  }

  function irAPerfilProveedor(id: string): void {
    proveedorSeleccionadoId = id;
    servicioSeleccionadoId = null;
    origenDetalle = 'directo';
    vistaCliente = 'proveedor';
    actualizarUrlHash(`#/catalog/providers/${encodeURIComponent(id)}`);
  }

  function irADetalleServicioDesdeCatalogo(id: string): void {
    proveedorSeleccionadoId = null;
    servicioSeleccionadoId = id;
    origenDetalle = 'catalogo';
    vistaCliente = 'detalle';
    actualizarUrlHash(`#/catalog/services/${encodeURIComponent(id)}`);
  }

  function irADetalleServicioDesdeProveedor(id: string): void {
    servicioSeleccionadoId = id;
    origenDetalle = 'proveedor';
    vistaCliente = 'detalle';
    actualizarUrlHash(`#/catalog/services/${encodeURIComponent(id)}`);
  }

  function cerrarDetalleServicio(): void {
    servicioSeleccionadoId = null;
    if (origenDetalle === 'proveedor' && proveedorSeleccionadoId) {
      origenDetalle = 'directo';
      vistaCliente = 'proveedor';
      actualizarUrlHash(`#/catalog/providers/${encodeURIComponent(proveedorSeleccionadoId)}`);
    } else {
      proveedorSeleccionadoId = null;
      origenDetalle = 'directo';
      vistaCliente = 'catalogo';
      actualizarUrlHash('#/catalog');
    }
  }

  function manejarSesionExpirada(mensaje: string): void {
    if (!sesion) return;
    borrarToken();
    sesion = null;
    proveedorSeleccionadoId = null;
    servicioSeleccionadoId = null;
    origenDetalle = 'directo';
    vista = 'login';
    mensajeError = mensaje;
  }

  onMount(() => {
    const actualizarRuta = () => {
      const nueva = rutaActual();
      ruta = nueva;
      if (sesion && sesion.usuario.rol === 'CLIENTE') {
        if (!aplicarRutaCliente(nueva) && nueva === '/' && (vistaCliente === 'detalle' || vistaCliente === 'proveedor')) {
          proveedorSeleccionadoId = null;
          servicioSeleccionadoId = null;
          origenDetalle = 'directo';
          vistaCliente = 'catalogo';
        }
      } else if (sesion && sesion.usuario.rol === 'PROVEEDOR') {
        const vistaPanel = vistaProveedorDesdeRuta(nueva);
        if (vistaPanel !== null) vista = vistaPanel;
      } else if (!sesion && (esRutaProtegidaCatalogo(nueva) || esRutaPanelProveedor(nueva) || esRutaPrivadaCliente(nueva))) {
        vista = 'login';
      }
    };
    const alExpirarSesion = (event: Event) => {
      manejarSesionExpirada(event instanceof CustomEvent && typeof event.detail === 'string' ? event.detail : MENSAJE_SESION_EXPIRADA);
    };
    window.addEventListener('hashchange', actualizarRuta);
    window.addEventListener('popstate', actualizarRuta);
    const alActualizarToken = (event: Event) => {
      if (!(event instanceof CustomEvent) || !sesion) return;
      const auth: AuthResponse = event.detail;
      guardarToken(auth.accessToken);
      sesion = { ...sesion, accessToken: auth.accessToken };
    };
    window.addEventListener(EVENTO_SESION_EXPIRADA, alExpirarSesion);
    window.addEventListener(EVENTO_TOKEN_ACTUALIZADO, alActualizarToken);
    return () => {
      window.removeEventListener(EVENTO_TOKEN_ACTUALIZADO, alActualizarToken);
      window.removeEventListener('hashchange', actualizarRuta);
      window.removeEventListener('popstate', actualizarRuta);
      window.removeEventListener(EVENTO_SESION_EXPIRADA, alExpirarSesion);
    };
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
    const rutaInicial = rutaActual();
    if (token) {
      try {
        const usuario = await consultarSesion(token);
        sesion = { accessToken: token, usuario };
        if (usuario.rol === 'PROVEEDOR') {
          vista = vistaProveedorDesdeRuta(rutaInicial) ?? 'perfil';
        } else if (!aplicarRutaCliente(rutaInicial)) {
          vistaCliente = 'catalogo';
        }
      } catch {
        borrarToken();
        if (esRutaProtegidaCatalogo(rutaInicial)) {
          vista = 'login';
        }
      }
    } else if (esRutaProtegidaCatalogo(rutaInicial)) {
      vista = 'login';
    }
    cargandoSesion = false;
  });

  function iniciarSesion(auth: AuthResponse): void {
    mensajeError = null;
    guardarToken(auth.accessToken);
    sesion = {
      accessToken: auth.accessToken,
      usuario: { id: auth.id, correo: auth.correo, nombre: auth.nombre ?? null, apellido: auth.apellido ?? null, rol: auth.rol }
    };
    if (auth.rol === 'PROVEEDOR') {
      irAVistaProveedor(vistaProveedorDesdeRuta(rutaActual()) ?? 'perfil');
    } else {
      const destinoInicial = rutaActual();
      if (aplicarRutaCliente(destinoInicial)) {
        if (window.location.pathname !== '/') {
          window.history.replaceState(null, '', `/#${destinoInicial}`);
          ruta = rutaActual();
        }
      } else {
        vistaCliente = 'catalogo';
        actualizarUrlHash('#/catalog');
      }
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
      mensajeError = `No pudimos cerrar tu sesión en el servidor, así que sigue activa. Intenta de nuevo. Detalle: ${detalle}`;
      cerrandoSesion = false;
      return;
    }
    cerrandoSesion = false;

    borrarToken();
    sesion = null;
    vista = 'login';
    vistaCliente = 'catalogo';
    origenDetalle = 'directo';
    proveedorSeleccionadoId = null;
    servicioSeleccionadoId = null;
    actualizarUrlHash('#/');
  }
</script>

<div class="min-h-screen bg-[#101017] text-[#F7F5FC] flex flex-col justify-between">
  <div class="bg-[#1C1B26] text-[#A5A1B3] text-xs font-medium py-2 px-4 border-b border-[#34313F]">
    <div class="max-w-7xl mx-auto flex items-center justify-center sm:justify-start gap-2">
      <span class="inline-block w-2 h-2 rounded-full bg-[#35D6D0] animate-pulse"></span>
      <span class="text-[11px] sm:text-xs tracking-wide">
        Cobertura orientativa en <strong class="text-[#F7F5FC]">Santiago de Cali</strong>: 22 comunas y 15 corregimientos
      </span>
    </div>
  </div>

  <header class="bg-[#1C1B26]/90 backdrop-blur-md border-b border-[#34313F] sticky top-0 z-30">
    <div class="max-w-7xl mx-auto px-6 min-h-20 py-3 flex flex-wrap items-center justify-between gap-4">
      <a href="#/" onclick={irAInicio} class="flex items-center gap-3 no-underline group">
        <div class="w-10 h-10 rounded-xl bg-[#20202B] border border-[#8060FF]/50 group-hover:border-[#8060FF] flex items-center justify-center text-[#35D6D0] transition-colors">
          <svg class="w-5 h-5 motion-icon group-hover:rotate-12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">
            <path stroke-linecap="round" stroke-linejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
          </svg>
        </div>
        <div>
          <span class="text-xl font-extrabold text-[#F7F5FC] tracking-tight block leading-none">AURA</span>
          <span class="text-[10px] tracking-[0.18em] uppercase text-[#35D6D0] font-bold block mt-1">Portal Profesional • Cali</span>
        </div>
      </a>

      {#if sesion}
        <nav class="flex flex-wrap items-center justify-center gap-2" aria-label="Navegación principal">
          <span class="text-[11px] font-bold uppercase tracking-wider px-3 py-1.5 bg-[#20202B] text-[#35D6D0] border border-[#35D6D0]/40 rounded-full">
            {sesion.usuario.rol === 'CLIENTE' ? 'Cliente' : 'Proveedor'}
          </span>
          {#if sesion.usuario.rol === 'PROVEEDOR'}
            <button
              type="button"
              onclick={() => irAVistaProveedor('perfil')}
              class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
                vista === 'perfil'
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                  : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
              }`}
            >
              Mi Perfil
            </button>
            <button
              type="button"
              onclick={() => irAVistaProveedor('catalogo')}
              class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
                vista === 'catalogo'
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                  : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
              }`}
            >
              Mis Servicios
            </button>
            <button
              type="button"
              onclick={() => irAVistaProveedor('disponibilidad')}
              class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
                vista === 'disponibilidad'
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                  : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
              }`}
            >
              Disponibilidad
            </button>
            <button
              type="button"
              onclick={() => irAVistaProveedor('solicitudes')}
              class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
                vista === 'solicitudes'
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                  : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
              }`}
            >
              Solicitudes
              {#if pendientesProveedor > 0}
                <span class="ml-1.5 inline-flex min-w-5 h-5 px-1.5 items-center justify-center rounded-full bg-[#FF5597] text-[#101017] text-[10px] font-extrabold" aria-label={`${pendientesProveedor} solicitudes pendientes`}>{pendientesProveedor}</span>
              {/if}
            </button>
            <button type="button" onclick={() => irAVistaProveedor('agenda')} class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${vista === 'agenda' ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]' : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'}`}>Agenda</button>
          {:else}
            <button
              type="button"
              onclick={irACatalogoCliente}
              class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
                vistaCliente === 'catalogo' || vistaCliente === 'detalle' || vistaCliente === 'proveedor'
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                  : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
              }`}
            >
              Explorar Catálogo
            </button>
            <button
              type="button"
              onclick={() => irAVistaCliente('solicitar')}
              class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
                vistaCliente === 'solicitar'
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                  : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
              }`}
            >
              Solicitar Servicio
            </button>
            <button
              type="button"
              onclick={() => irAVistaCliente('solicitudes')}
              class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
                vistaCliente === 'solicitudes'
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                  : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
              }`}
            >
              Mis Solicitudes
              {#if sugeridasCliente > 0}
                <span class="ml-1.5 inline-flex min-w-5 h-5 px-1.5 items-center justify-center rounded-full bg-[#FF5597] text-[#101017] text-[10px] font-extrabold" aria-label={`${sugeridasCliente} contrapropuestas por responder`}>{sugeridasCliente}</span>
              {/if}
            </button>
            <button
              type="button"
              onclick={() => irAVistaCliente('perfil')}
              class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
                vistaCliente === 'perfil'
                  ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                  : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
              }`}
            >
              Mi Perfil
            </button>
          {/if}
          <button
            type="button"
            onclick={() => theme.toggle()}
            title={theme.current === 'dark' ? 'Cambiar a modo claro (AURA Original)' : 'Cambiar a modo oscuro (Dark Neon)'}
            aria-label={theme.current === 'dark' ? 'Cambiar a modo claro (AURA Original)' : 'Cambiar a modo oscuro (Dark Neon)'}
            class="motion-btn w-9 h-9 flex items-center justify-center rounded-xl border bg-[#20202B] text-[#F7F5FC] border-[#34313F] hover:border-[#8060FF]/60 cursor-pointer"
          >
            {#key theme.current}
              <span class="motion-theme-icon flex items-center justify-center">
                {#if theme.current === 'dark'}
                  <svg class="w-4 h-4 text-[#35D6D0]" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
                  </svg>
                {:else}
                  <svg class="w-4 h-4 text-[#8060FF]" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M20.354 15.354A9 9 0 018.646 3.646 9.003 9.003 0 0012 21a9.003 9.003 0 008.354-5.646z" />
                  </svg>
                {/if}
              </span>
            {/key}
          </button>
          <button
            type="button"
            onclick={salir}
            disabled={cerrandoSesion}
            class="motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 bg-[#20202B] hover:bg-[#FF5597]/20 text-[#F7F5FC] hover:text-[#FF5597] border border-[#34313F] hover:border-[#FF5597]/60 rounded-xl cursor-pointer disabled:opacity-60"
          >
            {cerrandoSesion ? 'Cerrando…' : 'Cerrar sesión'}
          </button>
        </nav>
      {:else}
        <nav class="flex flex-wrap items-center gap-2" aria-label="Acceso a la cuenta">
          <button
            type="button"
            onclick={() => { mensajeError = null; actualizarUrlHash('#/'); vista = 'login'; }}
            aria-current={!enSolicitudRecuperacion && !enRestablecerPassword && vista === 'login' ? 'page' : undefined}
            class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
              !enSolicitudRecuperacion && !enRestablecerPassword && vista === 'login'
                ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
            }`}
          >
            Iniciar sesión
          </button>
          <button
            type="button"
            onclick={() => { mensajeError = null; actualizarUrlHash('#/'); vista = 'registro'; }}
            aria-current={!enSolicitudRecuperacion && !enRestablecerPassword && vista === 'registro' ? 'page' : undefined}
            class={`motion-btn text-xs font-bold uppercase tracking-wider px-3.5 py-1.5 rounded-xl border cursor-pointer ${
              !enSolicitudRecuperacion && !enRestablecerPassword && vista === 'registro'
                ? 'bg-[#8060FF] text-[#F7F5FC] border-[#8060FF]'
                : 'bg-[#20202B] text-[#A5A1B3] border-[#34313F] hover:text-[#F7F5FC] hover:border-[#8060FF]/60'
            }`}
          >
            Registrarse
          </button>
          <button
            type="button"
            onclick={() => theme.toggle()}
            title={theme.current === 'dark' ? 'Cambiar a modo claro (AURA Original)' : 'Cambiar a modo oscuro (Dark Neon)'}
            aria-label={theme.current === 'dark' ? 'Cambiar a modo claro (AURA Original)' : 'Cambiar a modo oscuro (Dark Neon)'}
            class="motion-btn w-9 h-9 flex items-center justify-center rounded-xl border bg-[#20202B] text-[#F7F5FC] border-[#34313F] hover:border-[#8060FF]/60 cursor-pointer"
          >
            {#key theme.current}
              <span class="motion-theme-icon flex items-center justify-center">
                {#if theme.current === 'dark'}
                  <svg class="w-4 h-4 text-[#35D6D0]" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
                  </svg>
                {:else}
                  <svg class="w-4 h-4 text-[#8060FF]" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M20.354 15.354A9 9 0 018.646 3.646 9.003 9.003 0 0012 21a9.003 9.003 0 008.354-5.646z" />
                  </svg>
                {/if}
              </span>
            {/key}
          </button>
        </nav>
      {/if}
    </div>
  </header>

  <main class="flex-1 flex items-center justify-center py-8">
    {#if enSolicitudRecuperacion}
      {#key 'solicitar-recuperacion'}
        <div class="w-full px-6" in:fly={transicionEntradaVista()}>
          <SolicitarRecuperacion />
        </div>
      {/key}
    {:else if enRestablecerPassword}
      {#key 'restablecer-password'}
        <div class="w-full px-6" in:fly={transicionEntradaVista()}>
          <RestablecerPassword />
        </div>
      {/key}
    {:else if cargandoSesion}
      <div class="max-w-xl mx-auto w-full px-6 space-y-4" role="status" aria-live="polite" aria-busy="true">
        <p class="text-xs font-semibold uppercase tracking-wider text-[#A5A1B3] text-center">Verificando tu sesión…</p>
        <div class="p-7 rounded-2xl bg-[#1C1B26] border border-[#34313F] space-y-4">
          <div class="h-3 w-32 rounded motion-skeleton"></div>
          <div class="h-7 w-2/3 rounded motion-skeleton"></div>
          <div class="h-4 w-full rounded motion-skeleton"></div>
        </div>
      </div>
    {:else if sesion}
      <div class="w-full space-y-6">
        <section class="max-w-7xl mx-auto w-full px-6">
          <div class="bg-[#1C1B26] border border-[#34313F] rounded-2xl p-5 lg:px-7 flex flex-wrap items-center justify-between gap-4">
            <div>
              <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#8060FF]">Sesión activa • HU-02</span>
              <h2 class="text-lg font-extrabold text-[#F7F5FC] tracking-tight mt-0.5">
                Hola, {sesion.usuario.nombre?.trim() || sesion.usuario.correo}
              </h2>
            </div>
            <p class="text-[#A5A1B3] text-xs leading-relaxed">
              Iniciaste sesión como <span class="text-[#F7F5FC] font-semibold">{sesion.usuario.rol === 'CLIENTE' ? 'cliente' : 'proveedor'}</span>. Tu cuenta solo puede acceder a las funciones autorizadas para ese rol.
            </p>
            {#if mensajeError}
              <div class="w-full p-4 bg-[#20202B] border border-[#FF5597]/60 rounded-xl text-sm text-[#F7F5FC]" role="alert" in:fade={transicionSuave()}>
                {mensajeError}
              </div>
            {/if}
          </div>
        </section>

        {#if sesion.usuario.rol === 'PROVEEDOR'}
          {#key vista}
            <div in:fly={transicionEntradaVista()}>
              {#if vista === 'perfil'}
                <ProviderProfileForm accessToken={sesion.accessToken} providerId={sesion.usuario.id} />
              {:else if vista === 'disponibilidad'}
                <AvailabilityManager accessToken={sesion.accessToken} />
              {:else if vista === 'solicitudes'}
                <SolicitudesRecibidasView accessToken={sesion.accessToken} />
              {:else if vista === 'agenda'}
                <AgendaProveedorView accessToken={sesion.accessToken} />
              {:else}
                <ServiceForm accessToken={sesion.accessToken} />
              {/if}
            </div>
          {/key}
        {:else}
          {#if vistaCliente === 'perfil'}
            {#key 'cliente-perfil'}
              <div in:fly={transicionEntradaVista()}>
                <ClientProfileView accessToken={sesion.accessToken} />
              </div>
            {/key}
          {:else if vistaCliente === 'solicitar'}
            {#key 'cliente-solicitar'}
              <div in:fly={transicionEntradaVista()}>
                <SolicitudServicioForm accessToken={sesion.accessToken} proveedorInicialId={reservaInicial?.proveedorId ?? null} servicioInicialId={reservaInicial?.servicioId ?? null} />
              </div>
            {/key}
          {:else if vistaCliente === 'solicitudes'}
            {#key 'cliente-solicitudes'}
              <div in:fly={transicionEntradaVista()}>
                <MisSolicitudesView accessToken={sesion.accessToken} />
              </div>
            {/key}
          {:else if vistaCliente === 'detalle' && origenDetalle === 'directo' && servicioSeleccionadoId !== null}
            <ServiceDetailView
              servicioId={servicioSeleccionadoId}
              accessToken={sesion.accessToken}
              modo="pagina"
              onVolver={cerrarDetalleServicio}
              onVerPerfilProveedor={irAPerfilProveedor}
              onSesionExpirada={manejarSesionExpirada}
              onSolicitar={irASolicitarServicio}
            />
          {:else if (vistaCliente === 'proveedor' || (vistaCliente === 'detalle' && origenDetalle === 'proveedor')) && proveedorSeleccionadoId !== null}
            <ProviderPublicProfileView
              proveedorId={proveedorSeleccionadoId}
              accessToken={sesion.accessToken}
              servicioActivoId={servicioSeleccionadoId}
              onVolver={irACatalogoCliente}
              onSeleccionarServicio={irADetalleServicioDesdeProveedor}
              onSesionExpirada={manejarSesionExpirada}
            />
            {#if vistaCliente === 'detalle' && servicioSeleccionadoId !== null}
              <ServiceDetailView
                servicioId={servicioSeleccionadoId}
                accessToken={sesion.accessToken}
                modo="panel"
                onVolver={cerrarDetalleServicio}
                onVerPerfilProveedor={irAPerfilProveedor}
                onSesionExpirada={manejarSesionExpirada}
                onSolicitar={irASolicitarServicio}
              />
            {/if}
          {:else}
            <ExploracionCatalogo
              accessToken={sesion.accessToken}
              servicioActivoId={servicioSeleccionadoId}
              onSeleccionarServicio={irADetalleServicioDesdeCatalogo}
              onSeleccionarProveedor={irAPerfilProveedor}
            />
            {#if vistaCliente === 'detalle' && servicioSeleccionadoId !== null}
              <ServiceDetailView
                servicioId={servicioSeleccionadoId}
                accessToken={sesion.accessToken}
                modo="panel"
                onVolver={cerrarDetalleServicio}
                onVerPerfilProveedor={irAPerfilProveedor}
                onSesionExpirada={manejarSesionExpirada}
                onSolicitar={irASolicitarServicio}
              />
            {/if}
          {/if}
        {/if}
      </div>
    {:else}
      <div class="w-full">
        {#if intentoAccesoSinSesion}
          <div class="max-w-xl mx-auto w-full px-6 mb-6" in:fade={transicionSuave()}>
            <div class="p-4 bg-[#1C1B26] border border-[#FF5597]/60 rounded-2xl text-sm text-[#F7F5FC]" role="alert">
              <strong class="text-[#FF5597]">Acceso restringido:</strong> {avisoAccesoRestringido}
            </div>
          </div>
        {/if}

        {#if mensajeError}
          <div class="max-w-xl mx-auto w-full px-6 mb-6" in:fade={transicionSuave()}>
            <div class="p-4 bg-[#1C1B26] border border-[#FF5597]/60 rounded-2xl text-sm text-[#F7F5FC]" role="alert">
              {mensajeError}
            </div>
          </div>
        {/if}

        {#key vista}
          <div in:fly={transicionEntradaVista()}>
            {#if vista === 'login'}
              <LoginForm onSuccess={iniciarSesion} />
              <p class="text-center text-xs text-[#A5A1B3] mt-5 px-4">
                ¿No tienes cuenta?
                <button type="button" onclick={() => (vista = 'registro')} class="motion-btn text-[#8060FF] font-bold hover:text-[#35D6D0] hover:underline cursor-pointer">
                  Crear cuenta
                </button>
                <span class="mx-1.5 text-[#34313F]" aria-hidden="true">•</span>
                <a
                  href="#/solicitar-recuperacion"
                  onclick={(event) => { event.preventDefault(); actualizarUrlHash('#/solicitar-recuperacion'); }}
                  class="motion-btn text-[#35D6D0] font-bold hover:underline no-underline"
                >
                  Olvidé mi contraseña
                </a>
              </p>
            {:else}
              <RegistrationForm onIrALogin={() => { mensajeError = null; actualizarUrlHash('#/'); vista = 'login'; }} />
              <p class="text-center text-xs text-[#A5A1B3] mt-5 px-4">
                ¿Ya tienes cuenta?
                <button type="button" onclick={() => (vista = 'login')} class="motion-btn text-[#8060FF] font-bold hover:text-[#35D6D0] hover:underline cursor-pointer">
                  Iniciar sesión
                </button>
              </p>
            {/if}
          </div>
        {/key}
      </div>
    {/if}
  </main>

  <footer class="border-t border-[#34313F] bg-[#101017] py-6 px-6 text-center text-xs text-[#A5A1B3]">
    <div class="max-w-7xl mx-auto flex items-center justify-center gap-2">
      <span class="w-2 h-2 rounded-full bg-[#35D6D0]"></span>
      <span>AURA • Estética y Bienestar en Casa (Santiago de Cali)</span>
    </div>
  </footer>
</div>
