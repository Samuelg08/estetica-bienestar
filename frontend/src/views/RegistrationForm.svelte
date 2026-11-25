<script lang="ts">
    import { fade, fly } from 'svelte/transition';
    import type { RegistroRequest, RolUsuario } from '../types/auth';
    import type { ZonaAtencion } from '../types/provider-profile';
    import { registrarUsuario } from '../services/auth';
    import { consultarZonasAtencionPublicas } from '../services/provider-profile';
    import { transicionEntradaVista, transicionSuave } from '../lib/motion';
    import InputContrasena from '../components/InputContrasena.svelte';
    import {
        MENSAJE_CON_LETRAS, MENSAJE_CONTRASENA, MENSAJE_CORREO, MENSAJE_NOMBRE, MENSAJE_TELEFONO,
        PATRON_CON_LETRAS, PATRON_CORREO, PATRON_NOMBRE, PATRON_TELEFONO, esContrasenaValida
    } from '../lib/validacion';

    const MAX_CORREO = 50;
    const MAX_NOMBRE = 50;
    const MAX_TELEFONO = 20;
    const MAX_DIRECCION = 100;
    const MAX_DESCRIPCION = 500;

    let rol = $state<RolUsuario>('CLIENTE');
    let correo = $state('');
    let contrasena = $state('');
    let nombre = $state('');
    let apellido = $state('');
    let direccionPrincipal = $state('');
    let telefono = $state('');
    let zonasDisponibles = $state<ZonaAtencion[]>([]);
    let zonasSeleccionadas = $state<ZonaAtencion[]>([]);
    let busquedaZona = $state('');
    let mostrarOpciones = $state(false);
    let errorCargaZonas = $state<string | null>(null);
    let descripcionPerfil = $state('');
    let cargando = $state(false);
    let mensajeExito = $state<string | null>(null);
    let mensajeError = $state<string | null>(null);
    let errores = $state<Record<string, string>>({});
    let { onIrALogin } = $props<{ onIrALogin?: () => void }>();
    let zonasFiltradas = $derived(zonasDisponibles.filter((zona) =>
        !zonasSeleccionadas.some((seleccionada) => seleccionada.id === zona.id)
        && zona.nombre.toLocaleLowerCase('es').includes(busquedaZona.trim().toLocaleLowerCase('es'))
    ));

    $effect(() => {
        if (rol === 'PROVEEDOR' && zonasDisponibles.length === 0) void cargarZonas();
    });

    async function cargarZonas(): Promise<void> {
        try {
            zonasDisponibles = await consultarZonasAtencionPublicas();
            errorCargaZonas = null;
        } catch (error) {
            errorCargaZonas = error instanceof Error ? error.message : 'No se pudo cargar el catálogo de zonas.';
        }
    }

    function agregarZona(zona: ZonaAtencion): void {
        if (zonasSeleccionadas.length >= 37 || zonasSeleccionadas.some((seleccionada) => seleccionada.id === zona.id)) return;
        zonasSeleccionadas = [...zonasSeleccionadas, zona];
        busquedaZona = '';
        mostrarOpciones = false;
        delete errores.zonasAtencionIds;
    }

    function quitarZona(zonaId: string): void {
        zonasSeleccionadas = zonasSeleccionadas.filter((zona) => zona.id !== zonaId);
    }

    function limpiarError(campo: string): void {
        if (errores[campo]) {
            const { [campo]: _eliminado, ...resto } = errores;
            errores = resto;
        }
    }

    function cambiarRol(): void {
        errores = {};
        mensajeError = null;
        mensajeExito = null;
    }

    function validar(): boolean {
        errores = {};
        const correoLimpio = correo.trim();

        if (!correoLimpio) {
            errores.correo = 'El correo electrónico es obligatorio.';
        } else if (correoLimpio.length > MAX_CORREO || !PATRON_CORREO.test(correoLimpio)) {
            errores.correo = `${MENSAJE_CORREO} Máximo ${MAX_CORREO} caracteres.`;
        }

        if (!esContrasenaValida(contrasena)) errores.contrasena = MENSAJE_CONTRASENA;

        if (!nombre.trim()) errores.nombre = 'Ingresa tu nombre.';
        else if (nombre.trim().length > MAX_NOMBRE) errores.nombre = `Máximo ${MAX_NOMBRE} caracteres.`;
        else if (!PATRON_NOMBRE.test(nombre)) errores.nombre = MENSAJE_NOMBRE;

        if (!apellido.trim()) errores.apellido = 'Ingresa tu apellido.';
        else if (apellido.trim().length > MAX_NOMBRE) errores.apellido = `Máximo ${MAX_NOMBRE} caracteres.`;
        else if (!PATRON_NOMBRE.test(apellido)) errores.apellido = MENSAJE_NOMBRE;

        if (!telefono.trim()) errores.telefono = 'Ingresa tu teléfono.';
        else if (telefono.trim().length > MAX_TELEFONO || !PATRON_TELEFONO.test(telefono)) errores.telefono = MENSAJE_TELEFONO;

        if (rol === 'CLIENTE') {
            if (!direccionPrincipal.trim()) errores.direccionPrincipal = 'Ingresa tu dirección principal.';
            else if (direccionPrincipal.trim().length > MAX_DIRECCION) {
                errores.direccionPrincipal = `Máximo ${MAX_DIRECCION} caracteres.`;
            } else if (!PATRON_CON_LETRAS.test(direccionPrincipal)) {
                errores.direccionPrincipal = MENSAJE_CON_LETRAS;
            }
        }

        if (rol === 'PROVEEDOR') {
            if (zonasSeleccionadas.length === 0) {
                const mensaje = 'Selecciona al menos una zona de atención.';
                errores.zonasAtencionIds = mensaje;
            } else if (zonasSeleccionadas.length > 37) {
                const mensaje = 'Puedes seleccionar hasta 37 zonas.';
                errores.zonasAtencionIds = mensaje;
            }

            if (descripcionPerfil.trim().length > MAX_DESCRIPCION) {
                errores.descripcionPerfil = `Máximo ${MAX_DESCRIPCION} caracteres.`;
            }
        }

        return Object.keys(errores).length === 0;
    }

    function limpiarFormulario(): void {
        correo = '';
        contrasena = '';
        nombre = '';
        apellido = '';
        direccionPrincipal = '';
        telefono = '';
        zonasSeleccionadas = [];
        busquedaZona = '';
        descripcionPerfil = '';
    }

    async function handleSubmit(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;

        if (!validar()) return;

        const registro: RegistroRequest = {
            correo: correo.trim(),
            contrasena,
            rol,
            nombre: nombre.trim(),
            apellido: apellido.trim(),
            telefono: telefono.trim()
        };

        if (rol === 'CLIENTE') {
            registro.direccionPrincipal = direccionPrincipal.trim();
        } else {
            registro.zonasAtencionIds = zonasSeleccionadas.map((zona) => zona.id);
            const descripcion = descripcionPerfil.trim();
            if (descripcion) registro.descripcionPerfil = descripcion;
        }

        cargando = true;
        try {
            const cuenta = await registrarUsuario(registro);
            mensajeExito = `La cuenta de ${cuenta.rol === 'CLIENTE' ? 'cliente' : 'proveedor'} quedó creada para ${cuenta.correo}.`;
            limpiarFormulario();
        } catch (error) {
            mensajeError = error instanceof Error ? error.message : 'No se pudo conectar con el servidor.';
        } finally {
            cargando = false;
        }
    }
</script>

<div class="max-w-xl mx-auto w-full px-4 motion-screen-enter" in:fly={transicionEntradaVista()}>
    <section class="bg-[#1C1B26] border border-[#34313F] rounded-2xl shadow-xl p-7 sm:p-9">
        <header class="border-b border-[#34313F] pb-5 mb-6">
            <div class="flex items-center justify-between mb-2">
                <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#35D6D0]">Acceso y gestión de cuenta • HU-01</span>
                <span class="text-[11px] font-semibold text-[#A5A1B3]">Cali, Colombia</span>
            </div>
            <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight">Crea tu cuenta AURA</h1>
            <p class="text-[#A5A1B3] text-xs sm:text-sm mt-1.5 leading-relaxed">
                Regístrate como cliente o proveedor para comenzar a usar la plataforma.
            </p>
        </header>

        <form onsubmit={handleSubmit} class="space-y-5" novalidate>
            <div>
                <label for="rol" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Quiero registrarme como <span class="text-[#FF5597]">*</span>
                </label>
                <select id="rol" bind:value={rol} onchange={cambiarRol} required class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors cursor-pointer">
                    <option value="CLIENTE">Cliente</option>
                    <option value="PROVEEDOR">Proveedor</option>
                </select>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                    <label for="nombre" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Nombre <span class="text-[#FF5597]">*</span>
                    </label>
                    <input id="nombre" oninput={() => limpiarError('nombre')} type="text" bind:value={nombre} maxlength={MAX_NOMBRE} autocomplete="given-name" required aria-invalid={!!errores.nombre} aria-describedby={errores.nombre ? 'error-nombre' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
                    {#if errores.nombre}<span id="error-nombre" class="text-xs text-[#FF5597] mt-1 block">{errores.nombre}</span>{/if}
                </div>
                <div>
                    <label for="apellido" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Apellido <span class="text-[#FF5597]">*</span>
                    </label>
                    <input id="apellido" oninput={() => limpiarError('apellido')} type="text" bind:value={apellido} maxlength={MAX_NOMBRE} autocomplete="family-name" required aria-invalid={!!errores.apellido} aria-describedby={errores.apellido ? 'error-apellido' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
                    {#if errores.apellido}<span id="error-apellido" class="text-xs text-[#FF5597] mt-1 block">{errores.apellido}</span>{/if}
                </div>
            </div>

            <div>
                <label for="correo" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Correo electrónico <span class="text-[#FF5597]">*</span>
                </label>
                <input id="correo" oninput={() => limpiarError('correo')} type="email" bind:value={correo} maxlength={MAX_CORREO} autocomplete="email" required aria-invalid={!!errores.correo} aria-describedby={errores.correo ? 'error-correo' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="nombre@correo.com" />
                {#if errores.correo}<span id="error-correo" class="text-xs text-[#FF5597] mt-1 block">{errores.correo}</span>{/if}
            </div>

            <div>
                <label for="contrasena" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                    Contraseña <span class="text-[#FF5597]">*</span>
                </label>
                <InputContrasena id="contrasena" bind:value={contrasena} autocomplete="new-password" minlength={8} placeholder="Mínimo 8 caracteres" invalido={!!errores.contrasena} describedby={errores.contrasena ? 'error-contrasena' : 'ayuda-contrasena'} oninput={() => limpiarError('contrasena')} clase="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
                <span id="ayuda-contrasena" class="text-[10px] text-[#A5A1B3] mt-1 block">Mayúscula, minúscula y número, sin espacios.</span>
                {#if errores.contrasena}<span id="error-contrasena" class="text-xs text-[#FF5597] mt-1 block">{errores.contrasena}</span>{/if}
            </div>

            <div>
                <label for="telefono" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Teléfono <span class="text-[#FF5597]">*</span></label>
                <input id="telefono" oninput={() => limpiarError('telefono')} type="tel" bind:value={telefono} maxlength={MAX_TELEFONO} autocomplete="tel" required aria-invalid={!!errores.telefono} aria-describedby={errores.telefono ? 'error-telefono' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" />
                {#if errores.telefono}<span id="error-telefono" class="text-xs text-[#FF5597] mt-1 block">{errores.telefono}</span>{/if}
            </div>

            {#if rol === 'CLIENTE'}
                <div in:fade={transicionSuave(140)}>
                    <label for="direccionPrincipal" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Dirección principal <span class="text-[#FF5597]">*</span>
                    </label>
                    <input id="direccionPrincipal" oninput={() => limpiarError('direccionPrincipal')} type="text" bind:value={direccionPrincipal} maxlength={MAX_DIRECCION} autocomplete="street-address" required aria-invalid={!!errores.direccionPrincipal} aria-describedby={errores.direccionPrincipal ? 'error-direccion' : undefined} class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors" placeholder="Calle, número y barrio" />
                    {#if errores.direccionPrincipal}<span id="error-direccion" class="text-xs text-[#FF5597] mt-1 block">{errores.direccionPrincipal}</span>{/if}
                </div>
            {:else}
                <div class="border-t border-[#34313F] pt-5 space-y-5" in:fade={transicionSuave(140)}>
                    <h2 class="text-base font-bold text-[#F7F5FC]">Información profesional</h2>
                    <div>
                        <div>
                            <label for="zonaAtencion" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Zona de atención <span class="text-[#FF5597]">*</span></label>
                            <div class="relative rounded-xl border border-[#34313F] bg-[#20202B] p-3 focus-within:border-[#8060FF] focus-within:ring-2 focus-within:ring-[#8060FF]/30 transition-colors" onfocusout={(event) => { if (!event.currentTarget.contains(event.relatedTarget as Node | null)) mostrarOpciones = false; }}>
                                <div class="mb-2 flex flex-wrap gap-2" aria-label="Zonas seleccionadas">
                                    {#each zonasSeleccionadas as zona (zona.id)}
                                        <span class="inline-flex items-center gap-2 rounded-full border border-[#8060FF]/50 bg-[#1C1B26] px-3 py-1 text-xs font-semibold text-[#F7F5FC]" in:fade={transicionSuave(120)}>
                                            {zona.nombre}
                                            <button type="button" onclick={() => quitarZona(zona.id)} aria-label={`Eliminar ${zona.nombre}`} class="motion-btn font-bold text-[#FF5597] hover:text-[#F7F5FC] cursor-pointer">×</button>
                                        </span>
                                    {/each}
                                </div>
                                <input id="zonaAtencion" value={busquedaZona} oninput={(event) => { busquedaZona = event.currentTarget.value; mostrarOpciones = true; }} onfocus={() => mostrarOpciones = true} onkeydown={(event) => { if (event.key === 'Escape') mostrarOpciones = false; }} disabled={zonasSeleccionadas.length >= 37} aria-expanded={mostrarOpciones && zonasSeleccionadas.length < 37} aria-controls="opciones-zonas-registro" autocomplete="off" required={zonasSeleccionadas.length === 0} aria-invalid={!!errores.zonasAtencionIds} aria-describedby={errores.zonasAtencionIds ? 'error-zona' : undefined} class="w-full bg-transparent px-1 py-2 text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 outline-none disabled:cursor-not-allowed disabled:opacity-60" placeholder={zonasSeleccionadas.length >= 37 ? 'Seleccionaste las 37 zonas disponibles' : 'Busca y selecciona tus comunas o corregimientos...'} />
                                {#if mostrarOpciones && zonasSeleccionadas.length < 37}
                                    <div id="opciones-zonas-registro" role="listbox" aria-label="Zonas disponibles" class="absolute left-0 right-0 top-full z-20 mt-2 max-h-56 overflow-y-auto rounded-xl border border-[#34313F] bg-[#1C1B26] p-2 shadow-2xl" in:fade={transicionSuave(140)}>
                                        {#each zonasFiltradas as zona (zona.id)}
                                            <button type="button" role="option" aria-selected="false" onclick={() => agregarZona(zona)} class="motion-btn block w-full rounded-lg px-3 py-2 text-left text-sm text-[#F7F5FC] hover:bg-[#20202B] hover:text-[#35D6D0] cursor-pointer">{zona.nombre}</button>
                                        {:else}
                                            <p class="px-3 py-2 text-sm text-[#A5A1B3]">No hay zonas que coincidan con la búsqueda.</p>
                                        {/each}
                                    </div>
                                {/if}
                            </div>
                            <p class="mt-2 text-xs text-[#A5A1B3]">ℹ️ Tenemos 37 zonas. Son informativas; es decir, no calculamos distancias ni validamos cobertura.</p>
                            <p class="mt-1 text-xs font-semibold text-[#35D6D0]">{zonasSeleccionadas.length} {zonasSeleccionadas.length === 1 ? 'seleccionada' : 'seleccionadas'}</p>
                            {#if errorCargaZonas}<span class="mt-1 block text-xs text-[#FF5597]">{errorCargaZonas}</span>{/if}
                            {#if errores.zonasAtencionIds}<span id="error-zona" class="text-xs text-[#FF5597] mt-1 block">{errores.zonasAtencionIds}</span>{/if}
                        </div>
                    </div>
                    <div>
                        <label for="descripcionPerfil" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Descripción del perfil</label>
                        <textarea id="descripcionPerfil" oninput={() => limpiarError('descripcionPerfil')} bind:value={descripcionPerfil} maxlength={MAX_DESCRIPCION} rows="3" aria-invalid={!!errores.descripcionPerfil} aria-describedby="ayuda-descripcion" class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors resize-none" placeholder="Cuéntales a tus clientes sobre tu experiencia."></textarea>
                        <span id="ayuda-descripcion" class="text-[10px] text-[#A5A1B3] mt-1 block">Opcional. Máximo {MAX_DESCRIPCION} caracteres.</span>
                        {#if errores.descripcionPerfil}<span class="text-xs text-[#FF5597] mt-1 block">{errores.descripcionPerfil}</span>{/if}
                    </div>
                </div>
            {/if}

            {#if mensajeExito}
                <div class="p-4 bg-[#20202B] border border-[#35D6D0]/60 rounded-2xl text-sm text-[#F7F5FC]" role="status" in:fade={transicionSuave()}>
                    <strong class="font-bold block text-[#35D6D0]">Cuenta creada</strong>
                    <span class="text-[#A5A1B3]">{mensajeExito}</span>
                    {#if onIrALogin}
                        <button type="button" onclick={onIrALogin} class="motion-btn mt-3 block px-4 py-2 rounded-xl bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] text-xs font-bold cursor-pointer">
                            Ir a iniciar sesión
                        </button>
                    {/if}
                </div>
            {/if}

            {#if mensajeError}
                <div class="p-4 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl text-sm text-[#F7F5FC]" role="alert" in:fade={transicionSuave()}>
                    <strong class="font-bold block text-[#FF5597]">No se pudo completar el registro</strong>
                    <span class="text-[#A5A1B3]">{mensajeError}</span>
                </div>
            {/if}

            <button type="submit" disabled={cargando} class="motion-btn w-full py-3.5 px-6 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-sm disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer">
                {cargando ? 'Creando cuenta…' : 'Crear cuenta'}
            </button>
        </form>
    </section>
</div>

<style>
    input[aria-invalid='true'],
    textarea[aria-invalid='true'] {
        border-color: #ff5597;
    }
</style>
