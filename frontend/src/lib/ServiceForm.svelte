<script lang="ts">
    import type { EstadoServicio, ServicioRequest, ServicioResponse } from '../types/service';

    let { accessToken } = $props<{ accessToken: string }>();

    let formData: ServicioRequest = $state({
        nombre: '',
        categoria: '',
        descripcion: '',
        duracionMinutos: 60,
        precio: 95000,
        estado: 'ACTIVO'
    });

    let isLoading = $state(false);
    let mensajeExito = $state<string | null>(null);
    let mensajeError = $state<string | null>(null);
    let servicioCreado = $state<ServicioResponse | null>(null);

    const categorias = [
        'Masajes Corporales',
        'Cuidado Facial',
        'Manicura & Pedicura',
        'Depilación',
        'Terapias Holísticas'
    ] as const;
    const estados: { value: EstadoServicio; label: string }[] = [
        { value: 'ACTIVO', label: 'Activo' },
        { value: 'INACTIVO', label: 'Inactivo' }
    ];
    const formatoPrecio = new Intl.NumberFormat('es-CO', {
        style: 'currency',
        currency: 'COP',
        maximumFractionDigits: 2
    });

    async function handleSubmit(event: SubmitEvent) {
        event.preventDefault();
        mensajeExito = null;
        mensajeError = null;
        servicioCreado = null;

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
            const apiBase = import.meta.env.VITE_API_URL || (import.meta.env.DEV ? '/api' : 'http://localhost:8080/api');
            const response = await fetch(`${apiBase}/services`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    Authorization: `Bearer ${accessToken}`
                },
                body: JSON.stringify(formData)
            });
            const payload: unknown = await response.json().catch(() => null);

            if (!response.ok) {
                throw new Error(mensajeErrorServidor(payload, response.status));
            }

            if (!esServicioResponse(payload)) {
                throw new Error('El servidor devolvió una respuesta de servicio inválida.');
            }

            servicioCreado = payload;
            mensajeExito = `El servicio "${payload.nombre}" ha sido registrado exitosamente.`;

            formData = {
                nombre: '',
                categoria: '',
                descripcion: '',
                duracionMinutos: 60,
                precio: 95000,
                estado: 'ACTIVO'
            };
        } catch (err) {
            mensajeError = err instanceof Error ? err.message : 'No se pudo conectar con el servidor Spring Boot.';
        } finally {
            isLoading = false;
        }
    }

    function mensajeErrorServidor(payload: unknown, status: number): string {
        if (typeof payload !== 'object' || payload === null || !('message' in payload)
            || typeof payload.message !== 'string') {
            return `No fue posible registrar el servicio (${status}).`;
        }

        const message = payload.message;
        if (!('errors' in payload) || typeof payload.errors !== 'object' || payload.errors === null) {
            return message;
        }

        const detalles = Object.values(payload.errors)
            .filter((error): error is string => typeof error === 'string');
        return detalles.length > 0 ? `${message}: ${detalles.join('. ')}` : message;
    }

    function esServicioResponse(value: unknown): value is ServicioResponse {
        return typeof value === 'object' && value !== null
            && 'id' in value && typeof value.id === 'string'
            && 'nombre' in value && typeof value.nombre === 'string'
            && 'categoria' in value && typeof value.categoria === 'string'
            && 'descripcion' in value && (typeof value.descripcion === 'string' || value.descripcion === null)
            && 'duracionMinutos' in value && typeof value.duracionMinutos === 'number'
            && 'precio' in value && typeof value.precio === 'number'
            && 'estado' in value && (value.estado === 'ACTIVO' || value.estado === 'INACTIVO')
            && 'proveedorId' in value && typeof value.proveedorId === 'string';
    }
</script>

<div class="max-w-xl mx-auto w-full px-4">
    <div class="bg-white border border-[#D8CCC3] rounded-3xl shadow-[0_4px_25px_-4px_rgba(11,21,40,0.08)] p-7 sm:p-9">
        <header class="border-b border-[#E6DED8] pb-5 mb-6">
            <div class="flex items-center justify-between mb-2">
        <span class="text-[10px] font-extrabold uppercase tracking-widest text-[#B8785E]">
          Publicación de Servicios • RF-10
        </span>
                <span class="text-[11px] font-semibold text-[#657082]">Cali, Colombia</span>
            </div>
            <h1 class="font-editorial text-3xl font-extrabold text-[#0B1528] tracking-tight">
                Registrar Nuevo Servicio
            </h1>
            <p class="text-[#657082] text-xs sm:text-sm mt-1.5 leading-relaxed">
                Define el servicio de bienestar, su duración y la tarifa para incorporarlo a tu perfil profesional.
            </p>
        </header>

        {#if mensajeExito && servicioCreado}
            <div class="mb-6 p-4 bg-[#FAF8F5] border border-emerald-300 rounded-2xl text-[#0B1528]" role="status">
                <strong class="font-bold block text-emerald-950">Servicio guardado con éxito</strong>
                <p class="text-sm text-[#657082] mt-1">{mensajeExito}</p>
                <dl class="grid grid-cols-2 gap-x-4 gap-y-2 mt-3 text-xs">
                    <dt class="font-semibold">Categoría</dt><dd>{servicioCreado.categoria}</dd>
                    <dt class="font-semibold">Descripción</dt><dd>{servicioCreado.descripcion || 'Sin descripción'}</dd>
                    <dt class="font-semibold">Duración</dt><dd>{servicioCreado.duracionMinutos} minutos</dd>
                    <dt class="font-semibold">Precio</dt><dd>{formatoPrecio.format(servicioCreado.precio)}</dd>
                    <dt class="font-semibold">Estado</dt><dd>{servicioCreado.estado === 'ACTIVO' ? 'Activo' : 'Inactivo'}</dd>
                </dl>
            </div>
        {/if}

        {#if mensajeError}
            <div class="mb-6 p-4 bg-[#FAF8F5] border border-rose-300 rounded-2xl flex items-start gap-3 text-[#0B1528]" role="alert">
                <div class="w-5 h-5 rounded-full bg-rose-600 text-white flex items-center justify-center text-xs font-bold mt-0.5 shrink-0">!</div>
                <div class="text-xs sm:text-sm">
                    <strong class="font-bold block text-rose-950">Validación requerida</strong>
                    <span class="text-rose-700">{mensajeError}</span>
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

            <div class="pt-3">
                <button
                        type="submit"
                        disabled={isLoading}
                        class="w-full py-3.5 px-6 bg-[#0B1528] hover:bg-[#182A4A] active:bg-[#060D1A] text-[#FAF8F5] font-bold rounded-xl text-sm shadow-[0_4px_25px_-4px_rgba(11,21,40,0.18)] hover:shadow-lg transition-all disabled:opacity-60 disabled:cursor-not-allowed flex items-center justify-center gap-2 cursor-pointer group"
                >
                    {#if isLoading}
                        <svg class="animate-spin h-4 w-4 text-[#DF9E7B]" viewBox="0 0 24 24" fill="none">
                            <circle class="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" stroke-width="4"></circle>
                            <path class="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                        </svg>
                        <span>Guardando en catálogo...</span>
                    {:else}
                        <span>Publicar Servicio en AURA</span>
                        <svg class="w-4 h-4 text-[#DF9E7B] group-hover:translate-x-0.5 transition-transform" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M14 5l7 7m0 0l-7 7m7-7H3"/>
                        </svg>
                    {/if}
                </button>
            </div>
        </form>
    </div>
</div>
