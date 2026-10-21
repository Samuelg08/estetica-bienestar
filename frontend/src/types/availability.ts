export type DiaSemana = 'LUNES' | 'MARTES' | 'MIERCOLES' | 'JUEVES' | 'VIERNES' | 'SABADO' | 'DOMINGO';

export type TipoDisponibilidad = 'DISPONIBLE' | 'NO_DISPONIBLE';

export interface Disponibilidad {
  id: string;
  tipo: TipoDisponibilidad;
  diaSemana: DiaSemana | null;
  horaInicio: string | null;
  horaFin: string | null;
  fechaInicio: string | null;
  fechaFin: string | null;
}

export type DisponibilidadRequest =
  | {
      tipo: 'DISPONIBLE';
      diaSemana: DiaSemana;
      horaInicio: string;
      horaFin: string;
      fechaInicio: null;
      fechaFin: null;
    }
  | {
      tipo: 'NO_DISPONIBLE';
      diaSemana: null;
      horaInicio: null;
      horaFin: null;
      fechaInicio: string;
      fechaFin: string;
    };
