# Entorno Móvil — Brian (Integrante 4 · Kotlin Android -> .apk)

Aplicación nativa en **Kotlin** para gestión y reserva de citas de **Uni's Barbers**, conectada a FastAPI (backend/).

- **Rama Git:** Brian -> Pull Request a main
- **Contrato API:** Ver [docs/api-contract.md](../docs/api-contract.md)
- **Stack:** Kotlin, Android Studio, Retrofit 2 + Gson, Coroutines.
- **URL Base Emulador:** http://10.0.2.2:8000/api/v1/
- **Vistas:** 1. Catálogo (barberos y servicios), 2. Agendar (POST /api/v1/citas), 3. Mis Citas (GET y PATCH cancelar).

## Ejecución
1. Iniciar backend en http://0.0.0.0:8000 (python -m uvicorn main:app --reload --host 0.0.0.0 --port 8000).
2. Abrir mobile/ en Android Studio y ejecutar en emulador AVD.
3. Si el Firewall bloquea 10.0.2.2, usar adb reverse tcp:8000 tcp:8000.

## Entregable
- APK funcional disponible en 
releases/barberia-mobile.apk.
