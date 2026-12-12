# Tema Visual Compartido — Uni's Barbers

> **Fuente única:** [`shared/theme/.../TemaBarberia.kt`](../shared/theme/src/commonMain/kotlin/com/unisbarbers/theme/TemaBarberia.kt). Esta tabla es solo una copia de referencia: si un color cambia, se cambia primero en el módulo, se corren las pruebas y luego se actualiza esta tabla. Decisión: [ADR-004](adrs/ADR-004-web-en-kotlin-y-tema-visual-compartido.md).

Identidad: **rojo y azul del poste de barbería**, **latón** de las sillas clásicas y **crema** de fondo.

## Roles (fondo + texto)

| Rol | Fondo | Texto | Contraste | Uso |
| :--- | :--- | :--- | :--- | :--- |
| `primario` | `#8E1B1B` | `#FFFFFF` | 9.04 | Botones principales, barra superior |
| `secundario` | `#C9A227` | `#1C1B1F` | 7.08 | Detalles destacados (latón) |
| `acento` | `#1F3A5F` | `#FFFFFF` | 11.48 | Enlaces y acciones secundarias |
| `fondo` | `#F8F4EC` | `#1C1B1F` | 15.61 | Fondo general de pantallas |
| `superficie` | `#FFFFFF` | `#1C1B1F` | 17.13 | Tarjetas, diálogos, formularios |
| `superficieVariante` | `#EFE7D8` | `#4A4540` | 7.71 | Encabezados de tabla, chips |
| `error` | `#B3261E` | `#FFFFFF` | 6.54 | Mensajes de error |
| `exito` | `#1E6B3A` | `#FFFFFF` | 6.52 | Confirmaciones |
| `borde` | `#7A7468` | — | 4.23 vs. fondo | Bordes de campos y separadores |

## Estados de cita (contrato API)

| Estado | Fondo | Texto | Contraste |
| :--- | :--- | :--- | :--- |
| `PENDIENTE` | `#FFF0C2` | `#5C4300` | 8.19 |
| `CONFIRMADA` | `#D6E4F5` | `#1F3A5F` | 8.90 |
| `ATENDIDA` | `#D4EDDA` | `#1E5631` | 6.96 |
| `CANCELADA` | `#F6D5D3` | `#8C1D18` | 6.67 |

Todo texto cumple **WCAG AA (≥ 4.5:1)** y el borde cumple **≥ 3:1** como componente de interfaz. Lo verifican las pruebas `TemaBarberiaTest`.

## Cómo usarlo en cada entorno

**Web (Kotlin/JS):** `CssTema.variables()` genera `:root { --ub-primario: #8E1B1B; --ub-primario-texto: #FFFFFF; … }`.

**Móvil (Kotlin/Android, Compose):**
```kotlin
val primario = androidx.compose.ui.graphics.Color(TemaBarberia.primario.fondo.argb)
```

**Escritorio (Java Swing):**
```java
java.awt.Color primario = new java.awt.Color(TemaBarberia.primario.getFondo().getArgb(), true);
```
