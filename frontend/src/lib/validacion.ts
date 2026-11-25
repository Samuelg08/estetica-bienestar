export const PATRON_NOMBRE = /^\s*\p{L}[\p{L} .'-]*$/u;
export const PATRON_TELEFONO = /^(?=(?:\D*\d){7,15}\D*$)\s*\+?[0-9 ()-]{7,20}\s*$/;
export const PATRON_CON_LETRAS = /\p{L}/u;
export const PATRON_CORREO = /^\s*[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}\s*$/;
export const PATRON_CONTRASENA = /^(?=.*\p{Ll})(?=.*\p{Lu})(?=.*\d)\S+$/u;

export const MENSAJE_NOMBRE = 'Usa solo letras, espacios, puntos, apóstrofes o guiones, empezando con una letra.';
export const MENSAJE_TELEFONO = 'El teléfono debe tener entre 7 y 15 dígitos; puede incluir +, espacios, paréntesis y guiones.';
export const MENSAJE_CON_LETRAS = 'Debe contener letras, no solo números o símbolos.';
export const MENSAJE_CORREO = 'Ingresa un correo válido, por ejemplo nombre@correo.com.';
export const MENSAJE_CONTRASENA = 'Usa entre 8 y 70 caracteres, con mayúscula, minúscula y número, sin espacios.';

export function esContrasenaValida(valor: string): boolean {
    return valor.length >= 8 && valor.length <= 70
        && new TextEncoder().encode(valor).length <= 72
        && PATRON_CONTRASENA.test(valor);
}
