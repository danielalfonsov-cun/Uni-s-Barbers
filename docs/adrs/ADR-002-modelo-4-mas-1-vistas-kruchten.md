# ADR-002: Modelo Arquitectónico 4+1 Vistas de Philippe Kruchten (1995)

- **Estado:** Aceptado
- **Fecha:** 2026-12-09
- **Contexto del curso:** Temáticas 1, 4, 7 y 8 (`G1.pdf`, `G4.pdf`, `G7.pdf`, `G8.pdf`) + Plantilla IEEE (`Cap. 2.1`).

## Contexto y Problema
El sistema involucra múltiples *stakeholders* (clientes, barberos, recepción/administración, equipo de desarrollo de 4 roles y docente evaluador) y tres entornos de ejecución distintos. Se requiere un modelo estándar para documentar la arquitectura en el Capítulo 2.1 y 2.3 del documento IEEE según los lineamientos de ISO/IEC/IEEE 42010:2011.

## Decisión
Utilizar el **Modelo 4+1 Vistas de Philippe Kruchten (1995)** documentado mediante diagramas **UML**:
1. **Vista Lógica / Conceptual:** Diagrama de clases UML del dominio (`Usuario`, `Barbero`, `Servicio`, `Cita`).
2. **Vista de Desarrollo:** Diagrama de paquetes y componentes (Monorepo, 3 clientes y 3 capas del Backend).
3. **Vista de Procesos:** Diagrama de secuencia UML del caso crítico *"Generar cita con validación de disponibilidad"*.
4. **Vista Física:** Diagrama de despliegue UML (Navegador Web, PC Java `.jar`, Android Kotlin `.apk`, Servidor FastAPI, SQLite).
5. **Escenarios (+1):** Diagrama UML de Casos de Uso vinculando actores con los flujos del sistema.

## Alternativas Evaluadas
* **Modelo C4:** Muy claro visualmente, pero el plan de estudios del curso (`G4`, `G7`, `G8` y la referencia `[4]` de la plantilla IEEE) se centra explícitamente en el **Modelo 4+1 Vistas y UML**.

## Consecuencias
* **Ventajas:** Coherencia total con los criterios de evaluación del curso; cada vista responde a preocupaciones específicas (*concerns*) de los *stakeholders*.
* **Desventajas y mitigación:** Mantener 5 diagramas sincronizados exige disciplina; se mitiga versionándolos en `/docs/diagramas/` bajo responsabilidad de la Persona 3 y revisándolos en el Hito del Día 13.
