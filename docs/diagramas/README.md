# Diagramas UML 4+1 de Uni’s Barbers

Responsable de la documentación: **Jonathan (Integrante 3)**. Las vistas siguen el [ADR-002](../adrs/ADR-002-modelo-4-mas-1-vistas-kruchten.md) y describen los tres clientes y la API tras la [integración de Android en main](https://github.com/danielalfonsov-cun/Uni-s-Barbers/pull/5).

| Vista | Editable | Exportación | Evidencia principal |
| --- | --- | --- | --- |
| 1. Lógica · Clases | [Mermaid](01_vista_logica_clases.mmd) | [SVG](01_vista_logica_clases.svg) | [Entidades del backend](../../backend/dominio/entidades.py) y [esquema SQLite](../../database/schema.sql). |
| 2. Desarrollo · Componentes | [Mermaid](02_vista_desarrollo_componentes.mmd) | [SVG](02_vista_desarrollo_componentes.svg) | [Composición del backend](../../backend/main.py), [Desktop](../../desktop/README.md), [Web](../../web/README.md) y [ADR-004](../adrs/ADR-004-web-en-kotlin-y-tema-visual-compartido.md). |
| 3. Procesos · Secuencia | [Mermaid](03_vista_procesos_secuencia.mmd) | [SVG](03_vista_procesos_secuencia.svg) | [Formulario Swing](../../desktop/src/main/java/com/unisbarbers/desktop/ui/CitaPresencialDialog.java), [rutas FastAPI](../../backend/presentacion/routes.py) y [contrato de citas](../api-contract.md#5-disponibilidad-y-citas). |
| 4. Física · Despliegue | [Mermaid](04_vista_fisica_despliegue.mmd) | [SVG](04_vista_fisica_despliegue.svg) | [Arranque de la API](../../README.md), [servidor Web de desarrollo](../../web/README.md#levantar-la-web-desde-la-raíz-del-repositorio) y [ruta de SQLite](../../backend/repositorio/db.py). |
| +1. Escenarios · Casos de uso | [Mermaid](05_escenarios_casos_uso.mmd) | [SVG](05_escenarios_casos_uso.svg) | [Funciones de Web por rol](../../web/README.md#qué-hace-cada-rol), [agenda Desktop](../../desktop/README.md) y [permisos de la API](../api-contract.md#5-disponibilidad-y-citas). |

## Alcance de las vistas

- En una cita presencial, `usuario_id` identifica a la cuenta `ADMIN` que la registra. El nombre y teléfono identifican al cliente atendido. Las citas anteriores a la migración pueden tener `usuario_id` nulo.
- El barbero se modela como una entidad del catálogo y como interesado del negocio. Los roles de cuenta implementados son `ADMIN` y `CLIENTE`.
- Web genera variables CSS y Android aplica colores ARGB de la misma paleta de `shared/theme`. Desktop define sus colores en Swing. [Tema en Android](https://github.com/danielalfonsov-cun/Uni-s-Barbers/blob/6923441e01e258d077fc0096dc9a6caa5465b796/mobile/app/src/main/java/com/cun/barberiamobile/MainActivity.kt) · [Configuración de Gradle](https://github.com/danielalfonsov-cun/Uni-s-Barbers/blob/6923441e01e258d077fc0096dc9a6caa5465b796/mobile/app/build.gradle.kts)
- La vista física representa la topología local. El navegador carga la Web desde el servidor de desarrollo en el puerto `8080`. Web y Desktop acceden al backend local por `127.0.0.1:8000`. El emulador Android usa `10.0.2.2:8000` para llegar al mismo servidor. [render.yaml](../../render.yaml) describe una opción de despliegue y configura SQLite en `/tmp/barberia.db`.

## Actualizar las exportaciones

Edita el archivo `.mmd` y vuelve a exportarlo con Mermaid CLI. Ejemplo desde la raíz del repositorio:

```powershell
mmdc -i docs/diagramas/03_vista_procesos_secuencia.mmd -o docs/diagramas/03_vista_procesos_secuencia.svg -b white
```
