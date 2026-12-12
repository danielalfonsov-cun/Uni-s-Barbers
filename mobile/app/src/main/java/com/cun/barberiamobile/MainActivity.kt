package com.cun.barberiamobile

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var listaBarberos: List<Barbero> = emptyList()
    private var listaServicios: List<Servicio> = emptyList()

    private lateinit var viewCatalogo: View
    private lateinit var viewAgendar: View
    private lateinit var viewCitas: View

    private lateinit var tvListaBarberos: TextView
    private lateinit var tvListaServicios: TextView

    private lateinit var etClienteNombre: EditText
    private lateinit var etClienteTelefono: EditText
    private lateinit var spinnerBarberos: Spinner
    private lateinit var spinnerServicios: Spinner
    private lateinit var etFechaCita: EditText
    private lateinit var spinnerHoras: Spinner
    private lateinit var btnConsultarHoras: Button
    private lateinit var btnConfirmarCita: Button

    private lateinit var etFiltroFecha: EditText
    private lateinit var contenedorCitas: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewCatalogo = findViewById(R.id.viewCatalogo)
        viewAgendar = findViewById(R.id.viewAgendar)
        viewCitas = findViewById(R.id.viewCitas)

        findViewById<Button>(R.id.btnTabCatalogo).setOnClickListener { mostrarPantalla(1) }
        findViewById<Button>(R.id.btnTabAgendar).setOnClickListener {
            mostrarPantalla(2)
            if (listaBarberos.isEmpty()) cargarCatalogo()
        }
        findViewById<Button>(R.id.btnTabCitas).setOnClickListener {
            mostrarPantalla(3)
            cargarCitas()
        }

        tvListaBarberos = findViewById(R.id.tvListaBarberos)
        tvListaServicios = findViewById(R.id.tvListaServicios)
        findViewById<Button>(R.id.btnRecargarCatalogo).setOnClickListener { cargarCatalogo() }

        etClienteNombre = findViewById(R.id.etClienteNombre)
        etClienteTelefono = findViewById(R.id.etClienteTelefono)
        spinnerBarberos = findViewById(R.id.spinnerBarberos)
        spinnerServicios = findViewById(R.id.spinnerServicios)
        etFechaCita = findViewById(R.id.etFechaCita)
        spinnerHoras = findViewById(R.id.spinnerHoras)
        btnConsultarHoras = findViewById(R.id.btnConsultarHoras)
        btnConfirmarCita = findViewById(R.id.btnConfirmarCita)

        val fechaHoy = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        etFechaCita.setText(fechaHoy)

        btnConsultarHoras.setOnClickListener { consultarHorasDisponibles() }
        btnConfirmarCita.setOnClickListener { reservarCita() }

        etFiltroFecha = findViewById(R.id.etFiltroFecha)
        etFiltroFecha.setText(fechaHoy)
        contenedorCitas = findViewById(R.id.contenedorCitas)
        findViewById<Button>(R.id.btnBuscarCitas).setOnClickListener { cargarCitas() }

        cargarCatalogo()
    }

    private fun mostrarPantalla(numero: Int) {
        viewCatalogo.visibility = if (numero == 1) View.VISIBLE else View.GONE
        viewAgendar.visibility = if (numero == 2) View.VISIBLE else View.GONE
        viewCitas.visibility = if (numero == 3) View.VISIBLE else View.GONE
    }

    private fun cargarCatalogo() {
        tvListaBarberos.text = "Cargando barberos..."
        tvListaServicios.text = "Cargando servicios..."

        lifecycleScope.launch {
            try {
                val resBarberos = RetrofitClient.api.getBarberos()
                val resServicios = RetrofitClient.api.getServicios()

                if (resBarberos.isSuccessful && resServicios.isSuccessful) {
                    listaBarberos = resBarberos.body() ?: emptyList()
                    listaServicios = resServicios.body() ?: emptyList()

                    tvListaBarberos.text = if (listaBarberos.isEmpty()) "No hay barberos registrados."
                    else listaBarberos.joinToString("\n\n") { "• ${it.nombre}\n  Especialidad: ${it.especialidad}" }

                    tvListaServicios.text = if (listaServicios.isEmpty()) "No hay servicios registrados."
                    else listaServicios.joinToString("\n\n") { "• ${it.nombre} (${it.duracion_min} min)\n  Precio: $${it.precio.toInt()}" }

                    val nombresBarberos = listaBarberos.map { "${it.nombre} (${it.especialidad})" }
                    spinnerBarberos.adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, nombresBarberos)

                    val nombresServicios = listaServicios.map { "${it.nombre} - $${it.precio.toInt()}" }
                    spinnerServicios.adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, nombresServicios)

                    consultarHorasDisponibles()
                } else {
                    Toast.makeText(this@MainActivity, "Error del servidor: ${resBarberos.code()}", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                tvListaBarberos.text = "No se pudo conectar al servidor. Verifica que el backend esté encendido."
                tvListaServicios.text = "Error: ${e.message}"
            }
        }
    }

    private fun consultarHorasDisponibles() {
        if (listaBarberos.isEmpty() || spinnerBarberos.selectedItemPosition < 0) {
            Toast.makeText(this, "Espera a que cargue el catálogo de barberos", Toast.LENGTH_SHORT).show()
            return
        }

        val barberoSeleccionado = listaBarberos[spinnerBarberos.selectedItemPosition]
        val fecha = etFechaCita.text.toString().trim()

        if (fecha.isEmpty()) {
            Toast.makeText(this, "Ingresa una fecha (YYYY-MM-DD)", Toast.LENGTH_SHORT).show()
            return
        }

        btnConsultarHoras.isEnabled = false
        btnConsultarHoras.text = "Consultando..."

        lifecycleScope.launch {
            try {
                val res = RetrofitClient.api.getDisponibilidad(barberoSeleccionado.id, fecha)
                if (res.isSuccessful) {
                    val horas = res.body()?.horas_disponibles ?: emptyList()
                    val listaMostrar = if (horas.isEmpty()) listOf("Sin horarios disponibles") else horas
                    spinnerHoras.adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listaMostrar)
                } else {
                    Toast.makeText(this@MainActivity, "Fecha inválida o pasada (Error ${res.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error consultando horas", Toast.LENGTH_SHORT).show()
            } finally {
                btnConsultarHoras.isEnabled = true
                btnConsultarHoras.text = "Consultar Horas"
            }
        }
    }

    private fun reservarCita() {
        if (listaBarberos.isEmpty() || listaServicios.isEmpty() ||
            spinnerBarberos.selectedItemPosition < 0 || spinnerServicios.selectedItemPosition < 0) {
            Toast.makeText(this, "Aún no se ha cargado el catálogo desde el servidor", Toast.LENGTH_SHORT).show()
            return
        }

        val nombre = etClienteNombre.text.toString().trim()
        val telefono = etClienteTelefono.text.toString().trim()
        val fecha = etFechaCita.text.toString().trim()
        val hora = spinnerHoras.selectedItem?.toString() ?: ""

        if (nombre.isEmpty() || telefono.isEmpty() || fecha.isEmpty() || hora.isEmpty() || hora == "Sin horarios disponibles") {
            Toast.makeText(this, "Completa todos los campos y elige una hora válida", Toast.LENGTH_SHORT).show()
            return
        }

        val barbero = listaBarberos[spinnerBarberos.selectedItemPosition]
        val servicio = listaServicios[spinnerServicios.selectedItemPosition]

        val nuevaCita = CitaRequest(
            cliente_nombre = nombre,
            cliente_telefono = telefono,
            barbero_id = barbero.id,
            servicio_id = servicio.id,
            fecha = fecha,
            hora = hora
        )

        btnConfirmarCita.isEnabled = false
        btnConfirmarCita.text = "Agendando..."

        lifecycleScope.launch {
            try {
                val token = RetrofitClient.obtenerTokenValido()
                if (token == null) {
                    Toast.makeText(this@MainActivity, "No se pudo autenticar con el servidor", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                var res = RetrofitClient.api.crearCita(token, nuevaCita)
                if (res.code() == 401) {
                    RetrofitClient.bearerToken = null
                    val nuevoToken = RetrofitClient.obtenerTokenValido() ?: return@launch
                    res = RetrofitClient.api.crearCita(nuevoToken, nuevaCita)
                }

                if (res.isSuccessful) {
                    Toast.makeText(this@MainActivity, "¡Cita agendada con éxito!", Toast.LENGTH_LONG).show()
                    etClienteNombre.text.clear()
                    etClienteTelefono.text.clear()
                    consultarHorasDisponibles()
                    mostrarPantalla(3)
                    etFiltroFecha.setText(fecha)
                    cargarCitas()
                } else if (res.code() == 409) {
                    Toast.makeText(this@MainActivity, "Ese horario ya fue ocupado. Elige otro.", Toast.LENGTH_LONG).show()
                    consultarHorasDisponibles()
                } else {
                    Toast.makeText(this@MainActivity, "No se pudo agendar (Error ${res.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error de red al reservar: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                btnConfirmarCita.isEnabled = true
                btnConfirmarCita.text = "Confirmar Cita"
            }
        }
    }

    private fun cargarCitas() {
        val fechaFiltro = etFiltroFecha.text.toString().trim().ifEmpty { null }
        contenedorCitas.removeAllViews()

        val tvCargando = TextView(this).apply {
            text = "Cargando citas..."
            setPadding(16, 16, 16, 16)
        }
        contenedorCitas.addView(tvCargando)

        lifecycleScope.launch {
            try {
                val token = RetrofitClient.obtenerTokenValido() ?: return@launch
                var res = RetrofitClient.api.getCitas(token, fechaFiltro)
                if (res.code() == 401) {
                    RetrofitClient.bearerToken = null
                    val nuevoToken = RetrofitClient.obtenerTokenValido() ?: return@launch
                    res = RetrofitClient.api.getCitas(nuevoToken, fechaFiltro)
                }

                contenedorCitas.removeAllViews()

                if (res.isSuccessful) {
                    val citas = res.body() ?: emptyList()
                    if (citas.isEmpty()) {
                        val tvVacio = TextView(this@MainActivity).apply {
                            text = "No hay citas registradas para esta fecha."
                            setPadding(16, 16, 16, 16)
                        }
                        contenedorCitas.addView(tvVacio)
                        return@launch
                    }

                    for (cita in citas) {
                        val tarjeta = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            setBackgroundColor(Color.WHITE)
                            setPadding(32, 24, 32, 24)
                            val params = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            )
                            params.setMargins(0, 0, 0, 24)
                            layoutParams = params
                        }

                        val info = TextView(this@MainActivity).apply {
                            text = "Cita #${cita.id} — [${cita.estado}]\n" +
                                    "Cliente: ${cita.cliente_nombre} (${cita.cliente_telefono})\n" +
                                    "Barbero: ${cita.barbero_nombre}\n" +
                                    "Servicio: ${cita.servicio_nombre} ($${cita.servicio_precio.toInt()})\n" +
                                    "Fecha y Hora: ${cita.fecha} a las ${cita.hora}"
                            setTextColor(Color.parseColor("#1E293B"))
                            textSize = 14f
                        }
                        tarjeta.addView(info)

                        if (cita.estado == "PENDIENTE" || cita.estado == "CONFIRMADA") {
                            val btnCancelar = Button(this@MainActivity).apply {
                                text = "Cancelar Cita"
                                setBackgroundColor(Color.parseColor("#DC2626"))
                                setTextColor(Color.WHITE)
                                setOnClickListener {
                                    isEnabled = false
                                    text = "Cancelando..."
                                    cancelarCita(cita.id)
                                }
                            }
                            tarjeta.addView(btnCancelar)
                        }

                        contenedorCitas.addView(tarjeta)
                    }
                } else {
                    Toast.makeText(this@MainActivity, "Error listando citas (${res.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                contenedorCitas.removeAllViews()
                Toast.makeText(this@MainActivity, "Error cargando citas", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun cancelarCita(citaId: Int) {
        lifecycleScope.launch {
            try {
                val token = RetrofitClient.obtenerTokenValido() ?: return@launch
                var res = RetrofitClient.api.actualizarEstadoCita(token, citaId, EstadoCitaRequest("CANCELADA"))
                if (res.code() == 401) {
                    RetrofitClient.bearerToken = null
                    val nuevoToken = RetrofitClient.obtenerTokenValido() ?: return@launch
                    res = RetrofitClient.api.actualizarEstadoCita(nuevoToken, citaId, EstadoCitaRequest("CANCELADA"))
                }

                if (res.isSuccessful) {
                    Toast.makeText(this@MainActivity, "Cita #$citaId cancelada", Toast.LENGTH_SHORT).show()
                    cargarCitas()
                } else {
                    Toast.makeText(this@MainActivity, "No se pudo cancelar (${res.code()})", Toast.LENGTH_SHORT).show()
                    cargarCitas()
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error de conexión", Toast.LENGTH_SHORT).show()
                cargarCitas()
            }
        }
    }
}