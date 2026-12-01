# Parámetros de creación

## Usuarios — `POST /api/usuarios`

```json
{
  "nombre": "Ana",
  "apellido": "Pérez",
  "email": "ana@ejemplo.com",
  "password": "ClaveSegura123",
  "rol": "ESTUDIANTE"
}
```

Campos obligatorios: `nombre`, `apellido`, `email`, `password`, `rol`.
Roles permitidos: `ESTUDIANTE`, `DOCENTE`, `ADMINISTRADOR` (también se acepta `ADMIN` y se normaliza).

## Espacios — `POST /api/v1/espacios`

```json
{
  "nombre": "Aula 101",
  "tipoEspacio": "AULA_COMUN",
  "capacidadMax": 30,
  "tieneProyector": false,
  "esLaboratorio": false,
  "ubicacion": "Edificio principal, primer piso",
  "estado": "ACTIVO"
}
```

Obligatorios: `nombre`, `tipoEspacio`, `capacidadMax`.
Opcionales: `tieneProyector` (default `false`), `esLaboratorio` (default `false`), `ubicacion`, `estado` (default `ACTIVO`).
Tipos válidos: `AULA_COMUN`, `LABORATORIO`, `BOX_ESTUDIO`. Capacidad máxima: 500.

## Reservas — `POST /api/reservas`

```json
{
  "usuarioId": 1,
  "espacioId": 10,
  "cantidadEstudiantes": 5,
  "fechaHoraInicio": "2026-11-16T10:00:00"
}
```
Campos obligatorios: `usuarioId`, `espacioId`, `cantidadEstudiantes`, `fechaHoraInicio`.
Roles permitidos: `ESTUDIANTE`, `DOCENTE`, `ADMINISTRADOR`.


