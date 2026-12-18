// "key" debe coincidir con los campos de los DTO del backend.
// editar: muestra el botón Editar (PUT). eliminar: texto del botón de baja (DELETE).
// soloCrear: el campo solo aparece al crear (la API no permite cambiarlo).
// extra: columnas que solo se muestran en el listado.
export const recursos = {
  users: {
    titulo: 'Usuarios',
    editar: true,
    eliminar: 'Eliminar',
    campos: [
      { key: 'studentCode', label: 'Código', opcional: true },
      { key: 'name', label: 'Nombre' },
      { key: 'email', label: 'Correo', type: 'email' },
      { key: 'role', label: 'Rol', opciones: ['ESTUDIANTE', 'DOCENTE', 'ADMIN'] },
    ],
  },
  resources: {
    titulo: 'Recursos',
    editar: true,
    eliminar: 'Eliminar',
    campos: [
      { key: 'name', label: 'Nombre del recurso' },
      { key: 'category', label: 'Categoría', opciones: ['LABORATORIO', 'SALA_ESTUDIO', 'EQUIPO'] },
      { key: 'status', label: 'Estado', opciones: ['DISPONIBLE', 'EN_MANTENIMIENTO', 'FUERA_DE_SERVICIO'] },
    ],
  },
  bookings: {
    titulo: 'Reservas',
    editar: true,
    eliminar: 'Cancelar',
    extra: [{ key: 'status', label: 'Estado' }],
    campos: [
      { key: 'userId', label: 'ID del usuario', type: 'number', soloCrear: true },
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
