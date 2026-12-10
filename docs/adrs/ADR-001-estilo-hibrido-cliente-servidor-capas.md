# ADR-001: Modelo Híbrido Cliente-Servidor (API REST) + Arquitectura en Capas

- **Estado:** Aceptado
- **Fecha:** 2026-12-09
- **Contexto del curso:** Temáticas 1, 3 y 5 (`G1.pdf`, `G3 (1).pdf`, `G5 (1).pdf`) + `ACA_Final_Arq.txt`.

## Contexto y Problema
El proyecto **Generador de Citas para una Barbería** debe operar obligatoriamente en **tres entornos funcionales e integrados** (Sitio Web, Software de Escritorio `.jar` en Java y App Móvil `.apk` en Kotlin) en un plazo de 2.5 semanas con un equipo de 4 integrantes. Todos los entornos deben consultar y reservar citas sobre la misma agenda sin generar reservas duplicadas.

## Decisión
Adoptar un **Modelo Híbrido** que combina:
1. **Arquitectura Cliente-Servidor Multicliente vía API REST (`/api/v1/...`, HTTP/JSON):** Un único servidor central atiende a los tres entornos heterogéneos (HTML/JS, Java Swing y Kotlin Android).
2. **Arquitectura en 3 Capas en el servidor Python (FastAPI):**
   - **Capa de Presentación / API (`presentacion/`):** Controladores HTTP y validación de esquemas.
   - **Capa de Dominio (`dominio/`):** Entidades, servicios de negocio (disponibilidad y agendamiento) e interfaces de repositorio (**Inversión de Dependencias — SOLID D e I**).
   - **Capa de Repositorio (`repositorio/`):** Acceso a datos SQLite encapsulado tras las interfaces del dominio.

## Alternativas Evaluadas y Descartadas
* **Microservicios (`G3`):** Descartada por sobreingeniería (principio KISS/YAGNI); requiere múltiples bases de datos, API Gateway y complejidad operativa incompatible con un plazo de 17 días.
* **MVC tradicional acoplado sin API (`G1`):** Descartada porque renderizar vistas HTML desde el servidor no permite integrar limpiamente un ejecutable Java `.jar` y una app Android Kotlin `.apk` sin duplicar reglas de negocio.
* **Arquitectura basada en Eventos / EDA (`G3`):** Descartada porque agendar una cita exige confirmación síncrona con consistencia fuerte para evitar solapamientos.

## Consecuencias y Compromisos (*Trade-offs*)
* **Ventajas:** Interoperabilidad real entre Python, HTML/JS, Java y Kotlin; cero duplicación de lógica; trabajo paralelo para 4 integrantes; alta testabilidad en la Capa de Dominio.
* **Desventajas y mitigación:** Dependencia de conectividad hacia el servidor central y punto único de fallo (se mitiga con manejo claro de errores en los clientes, respaldos de BD y despliegue estable); riesgo de *double booking* concurrente (se mitiga con validación de dominio + índice único parcial y transacciones ACID en SQLite).
