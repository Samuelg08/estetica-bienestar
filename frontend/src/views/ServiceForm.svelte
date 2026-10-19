<script lang="ts">
    import { onMount } from 'svelte';
    import type { CategoriaServicio, EstadoServicio, ServicioRequest, ServicioResponse } from '../types/service';
    import {
        actualizarServicio,
        cambiarEstadoServicio,
        consultarServicioPropio,
        crearServicio,
        listarMisServicios
    } from '../services/service';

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

    let isLoading = $state(false);
    let mensajeExito = $state<string | null>(null);
    let mensajeError = $state<string | null>(null);
    let servicioGuardado = $state<ServicioResponse | null>(null);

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
        maximumFractionDigits: 2
    });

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
        mensajeExito = null;
        mensajeError = null;
        servicioGuardado = null;
        cambiandoEstadoId = servicio.id;
        const nuevoEstado: EstadoServicio = servicio.estado === 'ACTIVO' ? 'INACTIVO' : 'ACTIVO';

        try {
            const actualizado = await cambiarEstadoServicio(servicio.id, nuevoEstado, accessToken);
            sincronizarEnLista(actualizado);
            if (servicioEditandoId === actualizado.id) {
                formData.estado = actualizado.estado;
            }
            servicioGuardado = actualizado;
            mensajeExito = actualizado.estado === 'ACTIVO'
                ? `El servicio "${actualizado.nombre}" fue activado y vuelve a estar disponible para nuevas solicitudes.`
                : `El servicio "${actualizado.nombre}" fue desactivado y no se presentará como disponible para nuevas solicitudes.`;
        } catch (err) {
            mensajeError = err instanceof Error ? err.message : 'No se pudo cambiar el estado del servicio.';
        } finally {
            cambiandoEstadoId = null;
        }
    }

    async function handleSubmit(event: SubmitEvent): Promise<void> {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;
        servicioGuardado = null;

        if (!formData.nombre.trim() || !formData.categoria) {
            mensajeError = 'Por favor completa todos los campos requeridos (*).';
            return;
        }

        if (!Number.isInteger(formData.duracionMinutos) || formData.duracionMinutos <= 0) {
            mensajeError = 'La duración debe ser un número entero positivo.';
            return;
        }

        if (!Number.isFinite(formData.precio) || formData.precio <= 0 || formData.precio > 99999999.99
            || Number(formData.precio.toFixed(2)) !== formData.precio) {
            mensajeError = 'La tarifa debe estar entre 0 y 99.999.999,99 y admitir máximo dos decimales.';
            return;
        }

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
                mensajeExito = `El servicio "${creado.nombre}" ha sido registrado exitosamente.`;
                formData = estadoFormularioInicial();
            }
        } catch (err) {
            mensajeError = err instanceof Error ? err.message : 'No se pudo conectar con el servidor Spring Boot.';
        } finally {
            isLoading = false;
        }
    }
</script>

<div class="max-w-5xl mx-auto w-full px-4 space-y-8">
    <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
        <div class="lg:col-span-6 bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
            <header class="border-b border-[#E6DED8] pb-5 mb-6">
                <div class="flex items-center justify-between mb-2">
                    <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">
                        {servicioEditandoId ? 'Actualización de Servicio • HU-07' : 'Publicación de Servicios • HU-06'}
                    </span>
                    <span class="text-[11px] font-semibold text-[#657082]">Cali, Colombia</span>
                </div>
                <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight">
                    {servicioEditandoId ? 'Actualizar Servicio' : 'Registrar Nuevo Servicio'}
                </h1>
                <p class="text-[#657082] text-xs sm:text-sm mt-1.5 leading-relaxed">
                    {servicioEditandoId
                        ? 'Modifica los atributos permitidos o el estado del servicio seleccionado. Las solicitudes previas conservarán sus condiciones originales.'
                        : 'Define el servicio de bienestar, su duración y la tarifa para incorporarlo a tu perfil profesional.'}
                </p>
            </header>

            {#if mensajeExito && servicioGuardado}
                <div class="mb-6 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl text-[#0B1528]" role="status">
                    <strong class="font-bold block text-[#0B1528]">Operación realizada con éxito</strong>
                    <p class="text-sm text-[#657082] mt-1">{mensajeExito}</p>
                    <dl class="grid grid-cols-2 gap-x-4 gap-y-2 mt-3 text-xs">
                        <dt class="font-semibold">Categoría</dt><dd>{servicioGuardado.categoria}</dd>
                        <dt class="font-semibold">Descripción</dt><dd>{servicioGuardado.descripcion || 'Sin descripción'}</dd>
                        <dt class="font-semibold">Duración</dt><dd>{servicioGuardado.duracionMinutos} minutos</dd>
                        <dt class="font-semibold">Precio</dt><dd>{formatoPrecio.format(servicioGuardado.precio)}</dd>
                        <dt class="font-semibold">Estado</dt><dd>{servicioGuardado.estado === 'ACTIVO' ? 'Activo' : 'Inactivo'}</dd>
                    </dl>
                </div>
            {/if}

            {#if mensajeError}
                <div class="mb-6 p-4 bg-[#FAF8F5] border border-[#B8785E] rounded-2xl flex items-start gap-3 text-[#0B1528]" role="alert">
                    <div class="w-5 h-5 rounded-full bg-[#B8785E] text-white flex items-center justify-center text-xs font-bold mt-0.5 shrink-0">!</div>
                    <div class="text-xs sm:text-sm">
                        <strong class="font-bold block text-[#0B1528]">Validación requerida</strong>
                        <span class="text-[#B8785E]">{mensajeError}</span>
                    </div>
                </div>
            {/if}

            <form onsubmit={handleSubmit} class="space-y-5" novalidate>
                <div>
                    <label for="nombre" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Nombre del servicio <span class="text-[#B8785E]">*</span>
                    </label>
                    <input
                            id="nombre"
                            type="text"
                            bind:value={formData.nombre}
                            maxlength="30"
                            placeholder="Ej. Masaje relajante"
                            required
                            class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] placeholder:text-[#657082]/60 focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all"
                    />
                    <span class="text-[10px] text-[#657082] mt-1 block">Máximo 30 caracteres.</span>
                </div>

                <div>
                    <label for="categoria" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Categoría de bienestar <span class="text-[#B8785E]">*</span>
                    </label>
                    <select
                            id="categoria"
                            bind:value={formData.categoria}
                            required
                            class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all cursor-pointer"
                    >
                        <option value="" disabled>Selecciona una categoría</option>
                        {#each categorias as cat}
                            <option value={cat}>{cat}</option>
                        {/each}
                    </select>
                </div>

                <div>
                    <label for="estado" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Estado del servicio <span class="text-[#B8785E]">*</span>
                    </label>
                    <select
                            id="estado"
                            bind:value={formData.estado}
                            required
                            class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all cursor-pointer"
                    >
                        {#each estados as estado}
                            <option value={estado.value}>{estado.label}</option>
                        {/each}
                    </select>
                </div>

                <div>
                    <label for="descripcion" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                        Descripción del servicio
                    </label>
                    <textarea
                            id="descripcion"
                            bind:value={formData.descripcion}
                            maxlength="200"
                            rows="3"
                            placeholder="Describe la experiencia y los elementos utilizados..."
                            class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] placeholder:text-[#657082]/60 focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all resize-none"
                    ></textarea>
                    <span class="text-[10px] text-[#657082] mt-1 block">Máximo 200 caracteres.</span>
                </div>

                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                        <label for="duracionMinutos" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                            Duración estimada (min) <span class="text-[#B8785E]">*</span>
                        </label>
                        <input
                                id="duracionMinutos"
                                type="number"
                                bind:value={formData.duracionMinutos}
                                min="1"
                                step="1"
                                required
                                class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all"
                        />
                    </div>

                    <div>
                        <label for="precio" class="block text-[11px] font-bold uppercase tracking-wider text-[#151C28] mb-1.5">
                            Tarifa cerrada (COP) <span class="text-[#B8785E]">*</span>
                        </label>
                        <input
                                id="precio"
                                type="number"
                                bind:value={formData.precio}
                                min="0.01"
                                max="99999999.99"
                                step="0.01"
                                required
                                class="w-full px-4 py-2.5 bg-[#FAF8F5] border border-[#E6DED8] rounded-xl text-sm text-[#151C28] focus:bg-white focus:outline-none focus:ring-1 focus:ring-[#B8785E] focus:border-[#B8785E] transition-all"
                        />
                    </div>
                </div>

                <div class="pt-3 flex flex-col sm:flex-row gap-3">
                    <button
                            type="submit"
                            disabled={isLoading}
                            class="flex-1 py-3.5 px-6 bg-[#0B1528] hover:bg-[#182A4A] active:bg-[#060D1A] text-[#FAF8F5] font-bold rounded-xl text-sm shadow-[0_4px_25px_-4px_rgba(11,21,40,0.18)] hover:shadow-lg transition-all disabled:opacity-60 disabled:cursor-not-allowed flex items-center justify-center gap-2 cursor-pointer group"
                    >
                        {#if isLoading}
                            <svg class="animate-spin h-4 w-4 text-[#DF9E7B]" viewBox="0 0 24 24" fill="none">
                                <circle class="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" stroke-width="4"></circle>
                                <path class="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                            </svg>
                            <span>{servicioEditandoId ? 'Actualizando servicio...' : 'Guardando en catálogo...'}</span>
                        {:else}
                            <span>{servicioEditandoId ? 'Guardar Cambios' : 'Publicar Servicio en AURA'}</span>
                            <svg class="w-4 h-4 text-[#DF9E7B] group-hover:translate-x-0.5 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14 5l7 7m0 0l-7 7m7-7H3"/>
                            </svg>
                        {/if}
                    </button>

                    {#if servicioEditandoId}
                        <button
                                type="button"
                                onclick={cancelarEdicion}
                                disabled={isLoading}
                                class="py-3.5 px-5 bg-[#FAF8F5] hover:bg-[#E6DED8] text-[#0B1528] border border-[#D8CCC3] font-bold rounded-xl text-sm transition-colors cursor-pointer disabled:opacity-60"
                        >
                            Cancelar edición
                        </button>
                    {/if}
                </div>
            </form>
        </div>

        <section class="lg:col-span-6 bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
            <header class="border-b border-[#E6DED8] pb-5 mb-6 flex items-start justify-between gap-4">
                <div>
                    <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">
                        Gestión de Catálogo • HU-07 • RF-11 y RF-12
                    </span>
                    <h2 class="font-editorial text-2xl font-extrabold text-[#0B1528] tracking-tight mt-1">
                        Mis Servicios Registrados
                    </h2>
                    <p class="text-[#657082] text-xs sm:text-sm mt-1 leading-relaxed">
                        Selecciona un servicio para editar su información o cambia su disponibilidad entre Activo e Inactivo.
                    </p>
                </div>
                <button
                        type="button"
                        onclick={() => void cargarMisServicios()}
                        disabled={cargandoCatalogo}
                        class="text-[11px] font-bold uppercase tracking-wider px-3 py-1.5 bg-[#FAF8F5] hover:bg-[#E6DED8] text-[#0B1528] border border-[#D8CCC3] rounded-full transition-colors cursor-pointer disabled:opacity-60 shrink-0"
                >
                    Actualizar
                </button>
            </header>

            {#if cargandoCatalogo}
                <p class="text-sm text-[#657082] py-6 text-center" role="status">Cargando los servicios de tu catálogo…</p>
            {:else if misServicios.length === 0}
                <div class="p-6 bg-[#FAF8F5] border border-[#E6DED8] rounded-2xl text-center">
                    <p class="font-editorial text-lg font-bold text-[#0B1528]">Aún no tienes servicios en tu catálogo</p>
                    <p class="text-xs text-[#657082] mt-1">
                        Utiliza el formulario para registrar tu primer servicio y gestionar aquí su estado y condiciones.
                    </p>
                </div>
            {:else}
                <div class="space-y-4">
                    {#each misServicios as servicio (servicio.id)}
                        <article
                                class={`rounded-2xl p-5 border transition-all ${
                                    servicioEditandoId === servicio.id
                                        ? 'bg-[#FAF8F5] border-[#B8785E] ring-1 ring-[#B8785E]'
                                        : 'bg-[#FAF8F5]/70 border-[#E6DED8]'
                                }`}
                        >
                            <div class="flex flex-wrap items-start justify-between gap-2">
                                <div>
                                    <span class="text-[10px] font-bold uppercase tracking-wider text-[#B8785E]">
                                        {servicio.categoria}
                                    </span>
                                    <h3 class="font-editorial text-xl font-bold text-[#0B1528] mt-0.5">
                                        {servicio.nombre}
                                    </h3>
                                </div>
                                <span
                                        class={`text-[10px] font-extrabold uppercase tracking-wider px-3 py-1 rounded-full border ${
                                            servicio.estado === 'ACTIVO'
                                                ? 'bg-[#0B1528] text-[#FAF8F5] border-[#0B1528]'
                                                : 'bg-white text-[#B8785E] border-[#B8785E]'
                                        }`}
                                >
                                    {servicio.estado === 'ACTIVO' ? 'Activo' : 'Inactivo'}
                                </span>
                            </div>

                            <p class="text-xs text-[#657082] mt-2 leading-relaxed">
                                {servicio.descripcion || 'Sin descripción registrada.'}
                            </p>

                            <div class="flex flex-wrap items-center justify-between gap-3 mt-4 pt-3 border-t border-[#E6DED8]">
                                <div class="flex items-center gap-3 text-xs font-semibold text-[#0B1528]">
                                    <span>{formatoPrecio.format(servicio.precio)}</span>
                                    <span class="text-[#657082]">•</span>
                                    <span class="text-[#657082]">{servicio.duracionMinutos} min</span>
                                </div>

                                <div class="flex flex-wrap items-center gap-2">
                                    <button
                                            type="button"
                                            onclick={() => void seleccionarParaEditar(servicio.id)}
                                            disabled={cargandoServicioId === servicio.id || cambiandoEstadoId === servicio.id}
                                            class="py-1.5 px-3.5 bg-white hover:bg-[#FAF8F5] text-[#0B1528] border border-[#D8CCC3] font-bold rounded-xl text-xs transition-colors cursor-pointer disabled:opacity-60"
                                    >
                                        {cargandoServicioId === servicio.id ? 'Cargando…' : 'Editar'}
                                    </button>
                                    <button
                                            type="button"
                                            onclick={() => void alternarEstado(servicio)}
                                            disabled={cambiandoEstadoId === servicio.id || cargandoServicioId === servicio.id}
                                            class={`py-1.5 px-3.5 font-bold rounded-xl text-xs transition-colors cursor-pointer disabled:opacity-60 ${
                                                servicio.estado === 'ACTIVO'
                                                    ? 'bg-white hover:bg-[#FAF8F5] text-[#B8785E] border border-[#B8785E]'
                                                    : 'bg-[#0B1528] hover:bg-[#182A4A] text-[#FAF8F5] border border-[#0B1528]'
                                            }`}
                                    >
                                        {#if cambiandoEstadoId === servicio.id}
                                            Actualizando…
                                        {:else}
                                            {servicio.estado === 'ACTIVO' ? 'Desactivar' : 'Activar'}
                                        {/if}
                                    </button>
                                </div>
                            </div>
                        </article>
                    {/each}
                </div>
            {/if}
        </section>
    </div>
</div>
