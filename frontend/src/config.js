// Ajusta aquí los "key" para que coincidan con los DTO del backend (ver docs/DATABASE.md)
export const recursos = {
  users: {
    titulo: 'Usuarios',
    campos: [
      { key: 'studentCode', label: 'Código', opcional: true },
      { key: 'name', label: 'Nombre' },
      { key: 'email', label: 'Correo', type: 'email' },
      { key: 'role', label: 'Rol', opciones: ['ESTUDIANTE', 'DOCENTE', 'ADMIN'] },
    ],
  },
  resources: {
    titulo: 'Recursos',
    campos: [
      { key: 'name', label: 'Nombre del recurso' },
      { key: 'category', label: 'Categoría', opciones: ['LABORATORIO', 'SALA_ESTUDIO', 'EQUIPO'] },
      { key: 'status', label: 'Estado', opciones: ['DISPONIBLE', 'EN_MANTENIMIENTO', 'FUERA_DE_SERVICIO'] },
    ],
  },
  bookings: {
    titulo: 'Reservas',
    campos: [
      { key: 'userId', label: 'ID del usuario', type: 'number' },
      { key: 'resourceId', label: 'ID del recurso', type: 'number' },
      { key: 'startDate', label: 'Inicio', type: 'datetime-local' },
      { key: 'endDate', label: 'Fin', type: 'datetime-local' },
    ],
  },
  incidents: {
    titulo: 'Incidentes',
    campos: [
      { key: 'bookingId', label: 'ID de la reserva', type: 'number' },
      { key: 'damageDescription', label: 'Descripción del daño' },
    ],
  },
};
