# Entorno Escritorio — Integrante 3 (Java 17+ Swing -> `.jar`)

- **Rama Git:** Tu rama personal (`Daniel`, `Brian`, `Santiago` o `Jonathan`) → Pull Request a `main`
- **Contrato API:** Ver [`../docs/api-contract.md`](../docs/api-contract.md)
- **Stack:** Java 17+, Java Swing, `java.net.http.HttpClient`, Gson, Maven (`maven-shade-plugin` para Fat JAR).
- **Pantallas MVP (2 vistas):**
  1. Login Admin (`POST /api/v1/auth/login` con `admin@barberia.com` / `admin123`).
  2. Agenda diaria de recepción (`GET /api/v1/citas`, botones Confirmar/Atender/Cancelar con `PATCH /api/v1/citas/{id}/estado` y modal de cita presencial con `POST /api/v1/citas`).
- **Hito Día 3:** Compilar un `.jar` ejecutable inicial y probarlo con `java -jar`.
- **Entrega final:** Copiar `barberia-desktop.jar` en `../releases/`.
