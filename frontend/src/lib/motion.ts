import { cubicOut } from 'svelte/easing';
import type { FadeParams, FlyParams } from 'svelte/transition';

export function prefiereMovimientoReducido(): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false;
  }
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

export function transicionEntradaVista(delay = 0): FlyParams {
  if (prefiereMovimientoReducido()) {
    return { duration: 0, delay: 0, x: 0, y: 0, opacity: 1 };
  }
  return {
    y: 10,
    duration: 210,
    delay,
    opacity: 0,
    easing: cubicOut
  };
}

export function transicionTarjetaEscalonada(indice: number): FlyParams {
  if (prefiereMovimientoReducido()) {
    return { duration: 0, delay: 0, x: 0, y: 0, opacity: 1 };
  }
  const delay = Math.min(indice, 8) * 35;
  return {
    y: 12,
    duration: 230,
    delay,
    opacity: 0,
    easing: cubicOut
  };
}

export function transicionPanelLateral(salida = false): FlyParams {
  if (prefiereMovimientoReducido()) {
    return { duration: 0, delay: 0, x: 0, y: 0, opacity: 1 };
  }
  return {
    x: 340,
    duration: salida ? 190 : 250,
    opacity: 0,
    easing: cubicOut
  };
}

export function transicionSuave(duration = 160): FadeParams {
  if (prefiereMovimientoReducido()) {
    return { duration: 0, delay: 0 };
  }
  return {
    duration,
    easing: cubicOut
  };
}
