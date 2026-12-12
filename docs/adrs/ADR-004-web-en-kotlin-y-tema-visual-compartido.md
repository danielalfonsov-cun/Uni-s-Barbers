# ADR-004: Sitio Web en Kotlin y Tema Visual Compartido entre los 3 Entornos

- **Estado:** Propuesto (pendiente de revisión en el Pull Request de la rama `Santiago`)
- **Fecha:** 2026-12-10
- **Autor:** Santiago (Integrante 2 — Frontend Web)
- **Contexto del curso:** Temáticas 5 y 6 (`G5`, `G6`) + indicación del docente sobre los lenguajes del proyecto.

## Contexto y Problema
1. El docente indicó que el sistema debe construirse con **Kotlin, Java y Python**. El `README.md` asignaba el Sitio Web a HTML5 + CSS3 + JavaScript, un lenguaje que no está en esa lista.
2. Los tres entornos (Web, Escritorio `.jar` y Móvil `.apk`) deben verse como **un solo producto**. Si cada integrante define sus propios colores, la identidad visual se desalinea y cualquier cambio se tiene que repetir tres veces.

## Decisión
1. **El Sitio Web se desarrolla en Kotlin (Kotlin/JS).** Kotlin se compila a JavaScript que se ejecuta en el navegador y manipula HTML y CSS. La Capa de Presentación web sigue siendo HTML/CSS/JS como describe `G5`, pero se escribe en uno de los lenguajes indicados por el docente. El backend sigue en **Python (FastAPI)** y el escritorio en **Java (Swing)**.
2. **El tema visual vive en un único módulo Kotlin Multiplatform, `shared/theme`** (fuente única de verdad), compilado para dos plataformas:
   - **JVM (bytecode Java 17):** lo puede usar la APK en Kotlin y el escritorio en Java Swing (`new java.awt.Color(TemaBarberia.primario.getFondo().getArgb(), true)`).
   - **JS:** lo usa el Sitio Web, que genera variables CSS (`--ub-primario`, `--ub-fondo`, …) a partir del mismo módulo.
3. **Build Gradle en la raíz del monorepo** (`settings.gradle.kts`) solo para los módulos Kotlin (`:shared:theme` y, después, `:web`). El backend Python y el proyecto Maven del escritorio no se modifican. Móvil puede incluirse en este mismo build (`include(":mobile:app")`) o copiar los valores del tema.
4. **TDD con `kotlin.test`** (JUnit en JVM, Node en JS): las pruebas verifican el formato de los colores, el **contraste WCAG AA (≥ 4.5:1)** de cada combinación de texto sobre fondo y que existan colores para los 4 estados de cita del contrato.

## Alternativas Evaluadas
* **HTML + CSS + JavaScript plano (plan original del README):** Descartada porque JavaScript no es uno de los lenguajes indicados por el docente, y la paleta tendría que duplicarse a mano en CSS.
* **Compose Multiplatform para Web (Wasm, dibujado en canvas):** Descartada por ahora: no genera HTML real (peor accesibilidad e inspección) y produce archivos más pesados. Compose HTML / Kotlin/JS conserva el HTML de la página.
* **Paleta definida solo en un documento (tabla de colores):** Descartada como fuente principal porque no se puede verificar automáticamente. Se mantiene como documentación derivada del módulo.

## Consecuencias y Compromisos (*Trade-offs*)
* **Ventajas:** Cumple la indicación del docente (Kotlin, Java y Python). Un cambio de color en `shared/theme` se refleja en los 3 entornos. El contraste accesible queda garantizado por pruebas automáticas. El módulo compartido es una evidencia concreta de **reutilización y bajo acoplamiento** para el Cap. 2.3.
* **Desventajas y mitigación:**
  * Hace falta un **JDK 17+** para compilar la web. Se mitiga con el *Gradle Wrapper* (`gradlew`), que descarga Gradle automáticamente.
  * El escritorio usa **Maven** y no comparte el build de Gradle. Se mitiga exponiendo valores ARGB simples (`int`) fáciles de consumir desde Java, o copiando los valores documentados si integrar el `.jar` del módulo resulta costoso.
  * Kotlin/JS tiene **menos ejemplos y comunidad** que JavaScript plano. Se mitiga manteniendo la web en el alcance MVP (3 pantallas) definido en `web/README.md`.
