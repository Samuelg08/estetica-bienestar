<script lang="ts">
    interface Props {
        id: string;
        value?: string;
        autocomplete: 'current-password' | 'new-password';
        clase: string;
        placeholder?: string;
        maxlength?: number;
        minlength?: number;
        invalido?: boolean;
        describedby?: string;
        oninput?: () => void;
    }

    let {
        id,
        value = $bindable(''),
        autocomplete,
        clase,
        placeholder = '',
        maxlength = 70,
        minlength,
        invalido = false,
        describedby,
        oninput
    }: Props = $props();

    let visible = $state(false);
</script>

<div class="relative">
    <input
        {id}
        type={visible ? 'text' : 'password'}
        bind:value
        {autocomplete}
        {placeholder}
        {maxlength}
        {minlength}
        required
        aria-invalid={invalido}
        aria-describedby={describedby}
        class={`${clase} pr-20`}
        {oninput}
    />
    <button
        type="button"
        onclick={() => (visible = !visible)}
        aria-label={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
        aria-pressed={visible}
        aria-controls={id}
        class="motion-btn absolute right-2 top-1/2 -translate-y-1/2 px-2.5 py-1 rounded-lg text-[11px] font-bold text-[#A5A1B3] hover:text-[#F7F5FC] hover:bg-[#1C1B26] cursor-pointer"
    >
        {visible ? 'Ocultar' : 'Mostrar'}
    </button>
</div>
