# ADR-003: Persistencia en SQLite con Interfaz de Repositorio y TDD en Dominio

- **Estado:** Aceptado
- **Fecha:** 2026-12-09
- **Contexto del curso:** Temáticas 5 y 6 (`G5 (1).pdf`, `G6.pdf`) + `G8 (1).pdf` (Ejemplo 2).

## Contexto y Problema
El equipo cuenta con 17 días (2.5 semanas) para entregar tres clientes funcionales integrados al Backend. Instalar y sincronizar motores pesados (como Oracle o instancias locales distintas de PostgreSQL/MySQL en 4 equipos) genera alto riesgo operativo. Al mismo tiempo, debemos garantizar cero citas solapadas y calidad verificable mediante pruebas automatizadas.

## Decisión
1. **Motor relacional SQLite 3** inicializado automáticamente desde `database/schema.sql`, con restricción `UNIQUE` parcial sobre `(barbero_id, fecha, hora) WHERE estado != 'CANCELADA'`.
2. **Inversión de Dependencias (SOLID D e I):** La Capa de Dominio define las interfaces abstractas (`ICitaRepository`, `IBarberoRepository`, `IServicioRepository`, `IUsuarioRepository`) y nunca importa `sqlite3`.
3. **TDD (*Red → Green → Refactor*) con `PyTest`** sobre la Capa de Dominio usando repositorios en memoria (*mocks/fakes*) para verificar reglas de negocio clave (cita sin barbero, fecha pasada, hora fuera de horario, solapamiento de cita y transiciones de estado).

## Consecuencias
* **Ventajas:** Arranque en segundos en cualquier computador (cero configuración de servidor de BD); pruebas unitarias ultrarrápidas y repetibles; migración transparente a PostgreSQL en el futuro cambiando únicamente `backend/repositorio/`.
* **Desventajas y mitigación:** SQLite no está pensado para alta escritura concurrente masiva en múltiples nodos; para el tráfico de una barbería es sobradamente suficiente y las transacciones SQLite con índice único protegen la integridad de los horarios.
