<script lang="ts">
    import { onMount } from 'svelte';
    import { fade, fly } from 'svelte/transition';
    import type { CategoriaServicio, EstadoServicio, ServicioRequest, ServicioResponse } from '../types/service';
    import {
        actualizarServicio,
        cambiarEstadoServicio,
        consultarServicioPropio,
        crearServicio,
        listarMisServicios
    } from '../services/service';
    import { transicionEntradaVista, transicionSuave, transicionTarjetaEscalonada } from '../lib/motion';
    import ServiceComplementaryInfo from './ServiceComplementaryInfo.svelte';

    let { accessToken } = $props<{ accessToken: string }>();

    function estadoFormularioInicial(): ServicioRequest {
        return {
            nombre: '',
            categoria: 'Masajes Corporales',
            descripcion: '',
            duracionMinutos: 60,
            precio: 95000,
            estado: 'ACTIVO'
        };
    }

    let formData: ServicioRequest = $state(estadoFormularioInicial());
    let misServicios = $state<ServicioResponse[]>([]);
    let cargandoCatalogo = $state(true);
    let cargandoServicioId = $state<string | null>(null);
    let cambiandoEstadoId = $state<string | null>(null);
    let servicioEditandoId = $state<string | null>(null);
    let servicioComplementarioId = $state<string | null>(null);

    let isLoading = $state(false);
    let mensajeExito = $state<string | null>(null);
    let mensajeError = $state<string | null>(null);
    let servicioGuardado = $state<ServicioResponse | null>(null);
    let mensajeLista = $state<{ id: string; texto: string; error: boolean } | null>(null);
    let confirmandoDesactivarId = $state<string | null>(null);
    let filtroTexto = $state('');
    let filtroEstado = $state<'TODOS' | EstadoServicio>('TODOS');
    let serviciosFiltrados = $derived(misServicios.filter((servicio) =>
        (filtroEstado === 'TODOS' || servicio.estado === filtroEstado)
        && servicio.nombre.toLocaleLowerCase('es').includes(filtroTexto.trim().toLocaleLowerCase('es'))
    ));
    let totalActivos = $derived(misServicios.filter((servicio) => servicio.estado === 'ACTIVO').length);

    const categorias: CategoriaServicio[] = [
        'Masajes Corporales',
        'Cuidado Facial',
        'Manicura & Pedicura',
        'Depilación',
        'Terapias Holísticas'
    ];
    const estados: { value: EstadoServicio; label: string }[] = [
        { value: 'ACTIVO', label: 'Activo' },
        { value: 'INACTIVO', label: 'Inactivo' }
    ];
    const formatoPrecio = new Intl.NumberFormat('es-CO', {
        style: 'currency',
        currency: 'COP',
        maximumFractionDigits: 0
    });
    const esqueletosMisServicios = [0, 1, 2];

    onMount(() => {
        void cargarMisServicios();
    });

    async function cargarMisServicios(): Promise<void> {
        cargandoCatalogo = true;
        try {
            misServicios = await listarMisServicios(accessToken);
        } catch (err) {
            mensajeError = err instanceof Error ? err.message : 'No fue posible cargar tu catálogo de servicios.';
        } finally {
            cargandoCatalogo = false;
        }
    }

    function sincronizarEnLista(actualizado: ServicioResponse): void {
        const existe = misServicios.some((item) => item.id === actualizado.id);
        const lista = existe
            ? misServicios.map((item) => (item.id === actualizado.id ? actualizado : item))
            : [...misServicios, actualizado];
        misServicios = [...lista].sort((a, b) => a.nombre.localeCompare(b.nombre, 'es', { sensitivity: 'base' }));
    }

    async function seleccionarParaEditar(id: string): Promise<void> {
        mensajeExito = null;
        mensajeError = null;
        servicioGuardado = null;
        cargandoServicioId = id;
        mensajeLista = null;
        if (servicioComplementarioId !== id) servicioComplementarioId = null;

        try {
            const detalle = await consultarServicioPropio(id, accessToken);
            servicioEditandoId = detalle.id;
            formData = {
                nombre: detalle.nombre,
                categoria: detalle.categoria,
                descripcion: detalle.descripcion ?? '',
                duracionMinutos: detalle.duracionMinutos,
                precio: detalle.precio,
                estado: detalle.estado
            };
            const reducirMovimiento = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
            document.getElementById('form-servicio')?.scrollIntoView({ behavior: reducirMovimiento ? 'auto' : 'smooth', block: 'start' });
        } catch (err) {
            mensajeError = err instanceof Error ? err.message : 'No fue posible cargar la información del servicio.';
        } finally {
            cargandoServicioId = null;
        }
    }

    function cancelarEdicion(): void {
        servicioEditandoId = null;
        mensajeError = null;
        formData = estadoFormularioInicial();
    }

    async function alternarEstado(servicio: ServicioResponse): Promise<void> {
        if (servicio.estado === 'ACTIVO' && confirmandoDesactivarId !== servicio.id) {
            confirmandoDesactivarId = servicio.id;
            mensajeLista = null;
            return;
        }
        confirmandoDesactivarId = null;
        mensajeLista = null;
        cambiandoEstadoId = servicio.id;
        const nuevoEstado: EstadoServicio = servicio.estado === 'ACTIVO' ? 'INACTIVO' : 'ACTIVO';

        try {
            const actualizado = await cambiarEstadoServicio(servicio.id, nuevoEstado, accessToken);
            sincronizarEnLista(actualizado);
            if (servicioEditandoId === actualizado.id) {
                formData.estado = actualizado.estado;
            }
            mensajeLista = {
                id: actualizado.id,
                error: false,
                texto: actualizado.estado === 'ACTIVO'
                    ? `"${actualizado.nombre}" está activo y disponible para nuevas solicitudes.`
                    : `"${actualizado.nombre}" fue desactivado; ya no recibe nuevas solicitudes.`
            };
        } catch (err) {
            mensajeLista = {
                id: servicio.id,
                error: true,
                texto: err instanceof Error ? err.message : 'No se pudo cambiar el estado del servicio.'
            };
        } finally {
            cambiandoEstadoId = null;
        }
    }

    async function handleSubmit(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;
        servicioGuardado = null;

        const errores: string[] = [];
        const nombre = formData.nombre.trim().replace(/\s+/g, ' ');
        if (!nombre) errores.push('El nombre del servicio es obligatorio.');
        else if (nombre.length < 3 || nombre.length > 80) errores.push('El nombre debe tener entre 3 y 80 caracteres.');
        else if (!/\p{L}/u.test(nombre)) errores.push('El nombre debe contener letras.');
        const descripcion = formData.descripcion?.trim() ?? '';
        if (!descripcion) errores.push('La descripción es obligatoria.');
        else if (descripcion.length < 20) errores.push('La descripción debe tener al menos 20 caracteres.');
        const duracion: number | null = formData.duracionMinutos;
        if (duracion === null || duracion === undefined || Number.isNaN(duracion)) errores.push('La duración es obligatoria.');
        else if (!Number.isInteger(duracion) || duracion < 30 || duracion > 360 || duracion % 30 !== 0) {
            errores.push('La duración debe ser de 30 a 360 minutos, en múltiplos de 30 (30, 60, 90…).');
        }
        const precio: number | null = formData.precio;
        if (precio === null || precio === undefined || Number.isNaN(precio)) errores.push('La tarifa es obligatoria.');
        else if (!Number.isInteger(precio) || precio < 10000 || precio > 5000000) {
            errores.push('La tarifa debe ser un valor entero entre $10.000 y $5.000.000 COP.');
        }
        if (errores.length > 0) {
            mensajeError = errores.join('\n');
            return;
        }
        formData.nombre = nombre;
        formData.descripcion = descripcion;

        isLoading = true;

        try {
            if (servicioEditandoId) {
                const actualizado = await actualizarServicio(servicioEditandoId, formData, accessToken);
                sincronizarEnLista(actualizado);
                servicioGuardado = actualizado;
                mensajeExito = `El servicio "${actualizado.nombre}" ha sido actualizado exitosamente.`;
                servicioEditandoId = null;
                formData = estadoFormularioInicial();
            } else {
                const creado = await crearServicio(formData, accessToken);
                sincronizarEnLista(creado);
                servicioGuardado = creado;
                mensajeExito = `El servicio "${creado.nombre}" ha sido registrado. Ahora puedes agregarle insumos y fotos en "Mis Servicios Registrados" (ya lo abrimos para ti).`;
                servicioComplementarioId = creado.id;
                formData = estadoFormularioInicial();
            }
        } catch (err) {
            mensajeError = err instanceof Error ? err.message : 'No se pudo conectar con el servidor Spring Boot.';
        } finally {
            isLoading = false;
        }
    }
</script>

<div class="max-w-7xl mx-auto w-full px-6 space-y-8 motion-screen-enter" in:fly={transicionEntradaVista()}>
    <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        <div class="lg:col-span-5 bg-[#1C1B26] border border-[#34313F] rounded-2xl p-6 lg:p-8 shadow-xl">
            <header class="border-b border-[#34313F] pb-5 mb-6">
                <div class="flex items-center justify-between mb-2">
                    <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#8060FF]">
                        {servicioEditandoId ? 'Actualización de Servicio • HU-07' : 'Publicación de Servicios • HU-06'}
                    </span>
                    <span class="text-[11px] font-semibold text-[#A5A1B3]">Cali, Colombia</span>
                </div>
                <h1 class="text-2xl lg:text-3xl font-extrabold text-[#F7F5FC] tracking-tight">
                    {servicioEditandoId ? 'Actualizar Servicio' : 'Registrar Nuevo Servicio'}
                </h1>
                <p class="text-[#A5A1B3] text-xs sm:text-sm mt-1.5 leading-relaxed">
                    {servicioEditandoId
                        ? 'Modifica los atributos permitidos o el estado del servicio seleccionado. Las solicitudes previas conservarán sus condiciones originales.'
                        : 'Define el servicio de bienestar, su duración y la tarifa para incorporarlo a tu perfil profesional.'}
                </p>
            </header>


            <form id="form-servicio" onsubmit={handleSubmit} class="space-y-5 scroll-mt-24" novalidate>
                <div>
                    <label for="nombre" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Nombre del servicio <span class="text-[#FF5597]">*</span>
                    </label>
                    <input
                        id="nombre"
                        type="text"
                        bind:value={formData.nombre}
                        maxlength="80"
                        placeholder="Ej. Masaje relajante"
                        required
                        class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors"
                    />
                    <span class="text-[10px] text-[#A5A1B3] mt-1 block text-right">{formData.nombre.length}/80</span>
                    <span class="text-[10px] text-[#A5A1B3] mt-1 block">Máximo 30 caracteres.</span>
                </div>

                <div>
                    <label for="categoria" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Categoría de bienestar <span class="text-[#FF5597]">*</span>
                    </label>
                    <select
                        id="categoria"
                        bind:value={formData.categoria}
                        required
                        class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors cursor-pointer"
                    >
                        <option value="" disabled>Selecciona una categoría</option>
                        {#each categorias as cat}
                            <option value={cat}>{cat}</option>
                        {/each}
                    </select>
                </div>

                <div>
                    <label for="estado" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Estado del servicio <span class="text-[#FF5597]">*</span>
                    </label>
                    <select
                        id="estado"
                        bind:value={formData.estado}
                        required
                        class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors cursor-pointer"
                    >
                        {#each estados as estado}
                            <option value={estado.value}>{estado.label}</option>
                        {/each}
                    </select>
                </div>

                <div>
                    <label for="descripcion" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                        Descripción del servicio
                    </label>
                    <textarea
                        id="descripcion"
                        bind:value={formData.descripcion}
                        maxlength="200"
                        rows="3"
                        placeholder="Describe la experiencia y los elementos utilizados..."
                        class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors resize-none"
                    ></textarea>
                    <span class="text-[10px] text-[#A5A1B3] mt-1 block">Obligatoria, entre 20 y 200 caracteres · {formData.descripcion?.length ?? 0}/200</span>
                </div>

                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                        <label for="duracionMinutos" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                            Duración estimada (min) <span class="text-[#FF5597]">*</span>
                        </label>
                        <input
                            id="duracionMinutos"
                            type="number"
                            bind:value={formData.duracionMinutos}
                            min="30"
                            max="360"
                            step="30"
                            required
                            class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors"
                        />
                    </div>

                    <div>
                        <label for="precio" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">
                            Tarifa cerrada (COP) <span class="text-[#FF5597]">*</span>
                        </label>
                        <input
                            id="precio"
                            type="number"
                            bind:value={formData.precio}
                            min="10000"
                            max="5000000"
                            step="1000"
                            required
                            class="w-full px-4 py-2.5 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] transition-colors"
                        />
                    </div>
                </div>

                <div class="pt-3 flex flex-col sm:flex-row gap-3">
                {#if mensajeExito && servicioGuardado}
                    <div class="mb-6 p-4 bg-[#20202B] border border-[#35D6D0]/60 rounded-2xl text-[#F7F5FC]" role="status" in:fade={transicionSuave()}>
                        <strong class="font-bold block text-[#35D6D0]">Operación realizada con éxito</strong>
                        <p class="text-sm text-[#A5A1B3] mt-1">{mensajeExito}</p>
                        <dl class="grid grid-cols-2 gap-x-4 gap-y-2 mt-3 text-xs text-[#F7F5FC]">
                            <dt class="font-semibold text-[#A5A1B3]">Categoría</dt><dd>{servicioGuardado.categoria}</dd>
                            <dt class="font-semibold text-[#A5A1B3]">Descripción</dt><dd>{servicioGuardado.descripcion || 'Sin descripción'}</dd>
                            <dt class="font-semibold text-[#A5A1B3]">Duración</dt><dd>{servicioGuardado.duracionMinutos} minutos</dd>
                            <dt class="font-semibold text-[#A5A1B3]">Precio</dt><dd class="text-[#35D6D0] font-bold">{formatoPrecio.format(servicioGuardado.precio)}</dd>
                            <dt class="font-semibold text-[#A5A1B3]">Estado</dt><dd>{servicioGuardado.estado === 'ACTIVO' ? 'Activo' : 'Inactivo'}</dd>
                        </dl>
                    </div>
                {/if}

                {#if mensajeError}
                    <div class="mb-6 p-4 bg-[#20202B] border border-[#FF5597]/60 rounded-2xl flex items-start gap-3 text-[#F7F5FC]" role="alert" in:fade={transicionSuave()}>
                        <div class="w-5 h-5 rounded-full bg-[#FF5597]/20 text-[#FF5597] flex items-center justify-center text-xs font-bold mt-0.5 shrink-0">!</div>
                        <div class="text-xs sm:text-sm">
                            <strong class="font-bold block text-[#F7F5FC]">Validación requerida</strong>
                            <span class="text-[#FF5597] whitespace-pre-line">{mensajeError}</span>
                        </div>
                    </div>
                {/if}
                    <button
                        type="submit"
                        disabled={isLoading}
                        class="motion-btn flex-1 py-3.5 px-6 bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] font-bold rounded-xl text-sm disabled:opacity-60 disabled:cursor-not-allowed flex items-center justify-center gap-2 cursor-pointer group"
                    >
                        {#if isLoading}
                            <svg class="animate-spin h-4 w-4 text-[#35D6D0]" viewBox="0 0 24 24" fill="none">
                                <circle class="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" stroke-width="4"></circle>
                                <path class="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                            </svg>
                            <span>{servicioEditandoId ? 'Actualizando servicio...' : 'Guardando en catálogo...'}</span>
                        {:else}
                            <span>{servicioEditandoId ? 'Guardar Cambios' : 'Publicar Servicio en AURA'}</span>
                            <svg class="w-4 h-4 text-[#35D6D0] motion-icon group-hover:translate-x-0.5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14 5l7 7m0 0l-7 7m7-7H3"/>
                            </svg>
                        {/if}
                    </button>

                    {#if servicioEditandoId}
                        <button
                            type="button"
                            onclick={cancelarEdicion}
                            disabled={isLoading}
                            class="motion-btn py-3.5 px-5 bg-[#20202B] hover:bg-[#282838] text-[#F7F5FC] border border-[#34313F] font-bold rounded-xl text-sm cursor-pointer disabled:opacity-60"
                        >
                            Cancelar edición
                        </button>
                    {/if}
                </div>
            </form>
        </div>

        <section class="lg:col-span-7 bg-[#1C1B26] border border-[#34313F] rounded-2xl p-6 lg:p-8 shadow-xl">
            <header class="border-b border-[#34313F] pb-5 mb-6 flex items-start justify-between gap-4">
                <div>
                    <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#35D6D0]">
                        Gestión de Catálogo • HU-07 • RF-11 y RF-12
                    </span>
                    <h2 class="text-2xl font-extrabold text-[#F7F5FC] tracking-tight mt-1">
                        Mis Servicios Registrados
                    </h2>
                    <p class="text-[#A5A1B3] text-xs sm:text-sm mt-1 leading-relaxed">
                        Selecciona un servicio para editar su información o cambia su disponibilidad entre Activo e Inactivo.
                    </p>
                </div>
                <button
                    type="button"
                    onclick={() => void cargarMisServicios()}
                    disabled={cargandoCatalogo}
                    class="motion-btn text-[11px] font-bold uppercase tracking-wider px-3.5 py-2 bg-[#20202B] hover:bg-[#282838] text-[#F7F5FC] border border-[#34313F] hover:border-[#8060FF]/60 rounded-xl cursor-pointer disabled:opacity-60 shrink-0"
                >
                    Actualizar
                </button>
            </header>
            <div class="flex flex-wrap items-end gap-3 mb-5">
                <div class="flex-1 min-w-[180px]">
                    <label for="filtro-servicios" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Buscar</label>
                    <input id="filtro-servicios" type="search" bind:value={filtroTexto} placeholder="Nombre del servicio" class="w-full px-3 py-2 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] placeholder:text-[#A5A1B3]/60 focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF]" />
                </div>
                <div>
                    <label for="filtro-estado" class="block text-[11px] font-bold uppercase tracking-wider text-[#A5A1B3] mb-1.5">Estado</label>
                    <select id="filtro-estado" bind:value={filtroEstado} class="px-3 py-2 bg-[#20202B] border border-[#34313F] rounded-xl text-sm text-[#F7F5FC] focus:outline-none focus:ring-2 focus:ring-[#8060FF]/30 focus:border-[#8060FF] cursor-pointer">
                        <option value="TODOS">Todos</option>
                        <option value="ACTIVO">Activos</option>
                        <option value="INACTIVO">Inactivos</option>
                    </select>
                </div>
                <p class="text-xs text-[#A5A1B3] pb-2">{misServicios.length} servicios · {totalActivos} activos · mostrando {serviciosFiltrados.length}</p>
            </div>


            {#if cargandoCatalogo}
                <div class="space-y-4 py-2" role="status" aria-live="polite" aria-busy="true">
                    <p class="text-xs font-semibold uppercase tracking-wider text-[#A5A1B3]">Cargando los servicios de tu catálogo…</p>
                    {#each esqueletosMisServicios as item (item)}
                        <div class="rounded-2xl p-5 bg-[#20202B] border border-[#34313F] space-y-3">
                            <div class="flex justify-between items-start gap-2">
                                <div class="space-y-2 w-1/2">
                                    <div class="h-3 w-24 rounded motion-skeleton"></div>
                                    <div class="h-5 w-3/4 rounded motion-skeleton"></div>
                                </div>
                                <div class="h-6 w-20 rounded-full motion-skeleton"></div>
                            </div>
                            <div class="h-3 w-4/5 rounded motion-skeleton"></div>
                            <div class="pt-3 border-t border-[#34313F] flex justify-between items-center">
                                <div class="h-4 w-32 rounded motion-skeleton"></div>
                                <div class="flex gap-2">
                                    <div class="h-7 w-16 rounded-xl motion-skeleton"></div>
                                    <div class="h-7 w-20 rounded-xl motion-skeleton"></div>
                                </div>
                            </div>
                        </div>
                    {/each}
                </div>
            {:else if misServicios.length === 0}
                <div class="p-8 bg-[#20202B] border border-[#34313F] rounded-2xl text-center" in:fade={transicionSuave()}>
                    <p class="text-lg font-bold text-[#F7F5FC]">Aún no tienes servicios en tu catálogo</p>
                    <p class="text-xs text-[#A5A1B3] mt-1">
                        Utiliza el formulario para registrar tu primer servicio y gestionar aquí su estado y condiciones.
                    </p>
                </div>
            {:else}
                <div class="space-y-4">
                    {#each serviciosFiltrados as servicio, indice (servicio.id)}
                        <article
                            in:fly={transicionTarjetaEscalonada(indice)}
                            class={`motion-card-interactive group rounded-2xl p-5 border ${
                                servicioEditandoId === servicio.id
                                    ? 'bg-[#20202B] border-[#8060FF] ring-1 ring-[#8060FF]'
                                    : 'bg-[#20202B]/80 border-[#34313F] hover:border-[#8060FF]/60 hover:bg-[#20202B]'
                            }`}
                        >
                            <div class="flex flex-wrap items-start justify-between gap-2">
                                <div>
                                    <span class="text-[10px] font-bold uppercase tracking-wider text-[#8060FF]">
                                        {servicio.categoria}
                                    </span>
                                    <h3 class="text-lg font-bold text-[#F7F5FC] group-hover:text-[#8060FF] transition-colors mt-0.5">
                                        {servicio.nombre}
                                    </h3>
                                </div>
                                <span
                                    class={`text-[10px] font-extrabold uppercase tracking-wider px-3 py-1 rounded-full border ${
                                        servicio.estado === 'ACTIVO'
                                            ? 'bg-[#35D6D0]/15 text-[#35D6D0] border-[#35D6D0]/40'
                                            : 'bg-[#FF5597]/15 text-[#FF5597] border-[#FF5597]/40'
                                    }`}
                                >
                                    {servicio.estado === 'ACTIVO' ? 'Activo' : 'Inactivo'}
                                </span>
                            </div>

                            <p class="text-xs text-[#A5A1B3] mt-2 leading-relaxed">
                                {servicio.descripcion || 'Sin descripción registrada.'}
                            </p>

                            <div class="flex flex-wrap items-center justify-between gap-3 mt-4 pt-3 border-t border-[#34313F]">
                                <div class="flex items-center gap-3 text-xs font-semibold">
                                    <span class="text-[#35D6D0] font-bold">{formatoPrecio.format(servicio.precio)}</span>
                                    <span class="text-[#34313F]">•</span>
                                    <span class="text-[#A5A1B3]">{servicio.duracionMinutos} min</span>
                                </div>

                                <div class="flex flex-wrap items-center gap-2">
                                    <button
                                        type="button"
                                        onclick={() => void seleccionarParaEditar(servicio.id)}
                                        disabled={cargandoServicioId === servicio.id || cambiandoEstadoId === servicio.id}
                                        class="motion-btn py-1.5 px-3.5 bg-[#1C1B26] hover:bg-[#282838] text-[#F7F5FC] border border-[#34313F] hover:border-[#8060FF] font-bold rounded-xl text-xs cursor-pointer disabled:opacity-60"
                                    >
                                        {cargandoServicioId === servicio.id ? 'Cargando…' : 'Editar'}
                                    </button>
                                    <button
                                        type="button"
                                        onclick={() => void alternarEstado(servicio)}
                                        disabled={cambiandoEstadoId === servicio.id || cargandoServicioId === servicio.id}
                                        class={`motion-btn py-1.5 px-3.5 font-bold rounded-xl text-xs cursor-pointer disabled:opacity-60 border ${
                                            servicio.estado === 'ACTIVO'
                                                ? 'bg-[#1C1B26] hover:bg-[#FF5597]/15 text-[#FF5597] border-[#FF5597]/50'
                                                : 'bg-[#8060FF] hover:bg-[#6f4ef2] text-[#F7F5FC] border-[#8060FF]'
                                        }`}
                                    >
                                        {#if cambiandoEstadoId === servicio.id}
                                            Actualizando…
                                        {:else if confirmandoDesactivarId === servicio.id}
                                            Sí, desactivar
                                        {:else}
                                            {servicio.estado === 'ACTIVO' ? 'Desactivar' : 'Activar'}
                                        {/if}
                                    </button>
                                    {#if confirmandoDesactivarId === servicio.id}
                                        <button type="button" onclick={() => (confirmandoDesactivarId = null)} class="motion-btn py-1.5 px-3.5 font-bold rounded-xl text-xs cursor-pointer border border-[#34313F] text-[#A5A1B3] hover:text-[#F7F5FC]">
                                            Cancelar
                                        </button>
                                        <span class="w-full text-xs text-[#FF5597]" role="alert">¿Desactivar "{servicio.nombre}"? Dejará de aparecer en el catálogo y no podrás aceptar sus solicitudes pendientes.</span>
                                    {/if}
                                    <button
                                        type="button"
                                        onclick={() => servicioComplementarioId = servicioComplementarioId === servicio.id ? null : servicio.id}
                                        class="motion-btn py-1.5 px-3.5 bg-[#1C1B26] hover:bg-[#282838] text-[#35D6D0] border border-[#34313F] hover:border-[#35D6D0]/60 font-bold rounded-xl text-xs cursor-pointer"
                                        aria-expanded={servicioComplementarioId === servicio.id}
                                    >
                                        {servicioComplementarioId === servicio.id ? 'Ocultar insumos y medios' : 'Gestionar insumos y medios'}
                                    </button>
                                </div>
                            </div>
                            {#if mensajeLista && mensajeLista.id === servicio.id}
                                <p role={mensajeLista.error ? 'alert' : 'status'} class={`mt-3 p-3 rounded-xl border text-xs bg-[#20202B] ${mensajeLista.error ? 'border-[#FF5597]/60 text-[#FF5597]' : 'border-[#35D6D0]/60 text-[#35D6D0]'}`} in:fade={transicionSuave()}>
                                    {mensajeLista.texto}
                                </p>
                            {/if}
                            {#if servicioComplementarioId === servicio.id}
                                <ServiceComplementaryInfo servicioId={servicio.id} {accessToken} />
                            {/if}
                        </article>
                    {/each}
                </div>
            {/if}
        </section>
    </div>
</div>
