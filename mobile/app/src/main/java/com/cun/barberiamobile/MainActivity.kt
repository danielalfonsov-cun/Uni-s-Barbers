package com.cun.barberiamobile

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.unisbarbers.theme.TemaBarberia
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

    private lateinit var btnTabCatalogo: Button
    private lateinit var btnTabAgendar: Button
    private lateinit var btnTabCitas: Button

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

        window.statusBarColor = TemaBarberia.primario.fondo.argb
        findViewById<View>(android.R.id.content).setBackgroundColor(TemaBarberia.fondo.fondo.argb)

        viewCatalogo = findViewById(R.id.viewCatalogo)
        viewAgendar = findViewById(R.id.viewAgendar)
        viewCitas = findViewById(R.id.viewCitas)

        btnTabCatalogo = findViewById(R.id.btnTabCatalogo)
        btnTabAgendar = findViewById(R.id.btnTabAgendar)
        btnTabCitas = findViewById(R.id.btnTabCitas)

        btnTabCatalogo.setOnClickListener { mostrarPantalla(1) }
        btnTabAgendar.setOnClickListener {
            mostrarPantalla(2)
            if (listaBarberos.isEmpty()) cargarCatalogo()
        }
        btnTabCitas.setOnClickListener {
            mostrarPantalla(3)
            if (RetrofitClient.bearerToken.isNullOrEmpty()) {
                mostrarDialogoLogin { cargarCitas() }
            } else {
                cargarCitas()
            }
        }
        // Mantener pulsado "Mis Citas" permite cambiar de usuario (Cliente / Admin)
        btnTabCitas.setOnLongClickListener {
            RetrofitClient.cerrarSesion()
            mostrarDialogoLogin {
                if (viewCitas.visibility == View.VISIBLE) cargarCitas()
            }
            true
        }

        tvListaBarberos = findViewById(R.id.tvListaBarberos)
        tvListaServicios = findViewById(R.id.tvListaServicios)
        findViewById<Button>(R.id.btnRecargarCatalogo).apply {
            setBackgroundColor(TemaBarberia.acento.fondo.argb)
            setTextColor(TemaBarberia.acento.texto.argb)
            setOnClickListener { cargarCatalogo() }
        }

        etClienteNombre = findViewById(R.id.etClienteNombre)
        etClienteTelefono = findViewById(R.id.etClienteTelefono)
        spinnerBarberos = findViewById(R.id.spinnerBarberos)
        spinnerServicios = findViewById(R.id.spinnerServicios)
        etFechaCita = findViewById(R.id.etFechaCita)
        spinnerHoras = findViewById(R.id.spinnerHoras)
        btnConsultarHoras = findViewById(R.id.btnConsultarHoras)
        btnConfirmarCita = findViewById(R.id.btnConfirmarCita)

        btnConsultarHoras.setBackgroundColor(TemaBarberia.acento.fondo.argb)
        btnConsultarHoras.setTextColor(TemaBarberia.acento.texto.argb)
        btnConfirmarCita.setBackgroundColor(TemaBarberia.primario.fondo.argb)
        btnConfirmarCita.setTextColor(TemaBarberia.primario.texto.argb)

        val fechaHoy = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        etFechaCita.setText(fechaHoy)

        btnConsultarHoras.setOnClickListener { consultarHorasDisponibles() }
        btnConfirmarCita.setOnClickListener { reservarCita() }

        etFiltroFecha = findViewById(R.id.etFiltroFecha)
        etFiltroFecha.setText(fechaHoy)
        contenedorCitas = findViewById(R.id.contenedorCitas)
        findViewById<Button>(R.id.btnBuscarCitas).apply {
            setBackgroundColor(TemaBarberia.acento.fondo.argb)
            setTextColor(TemaBarberia.acento.texto.argb)
            setOnClickListener {
                if (RetrofitClient.bearerToken.isNullOrEmpty()) {
                    mostrarDialogoLogin { cargarCitas() }
                } else {
                    cargarCitas()
                }
            }
        }

        mostrarPantalla(1)
        cargarCatalogo()
        mostrarDialogoLogin()
    }

    private fun mostrarDialogoLogin(alAutenticar: (() -> Unit)? = null) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(TemaBarberia.superficie.fondo.argb)
            setPadding(48, 36, 48, 24)
        }

        val tvTitulo = TextView(this).apply {
            text = "Iniciar Sesión — Uni's Barbers"
            textSize = 18f
            setTextColor(TemaBarberia.primario.fondo.argb)
            setPadding(0, 0, 0, 12)
        }
        layout.addView(tvTitulo)

        val tvSubtitulo = TextView(this).apply {
            text = "Ingresa tus credenciales registradas (Cliente o Admin):"
            textSize = 13f
            setTextColor(TemaBarberia.superficie.texto.argb)
            setPadding(0, 0, 0, 24)
        }
        layout.addView(tvSubtitulo)

        val etEmail = EditText(this).apply {
            hint = "Correo electrónico (ej. cliente@barberia.com)"
            inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setText(RetrofitClient.usuarioEmail.ifEmpty { "cliente@barberia.com" })
            setTextColor(TemaBarberia.superficie.texto.argb)
            setHintTextColor(TemaBarberia.superficieVariante.texto.argb)
        }
        layout.addView(etEmail)

        val etPassword = EditText(this).apply {
            hint = "Contraseña"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(TemaBarberia.superficie.texto.argb)
            setHintTextColor(TemaBarberia.superficieVariante.texto.argb)
        }
        layout.addView(etPassword)

        val tvEstadoLogin = TextView(this).apply {
            textSize = 13f
            setTextColor(TemaBarberia.error.fondo.argb)
            setPadding(0, 12, 0, 12)
            visibility = View.GONE
        }
        layout.addView(tvEstadoLogin)

        val btnIngresar = Button(this).apply {
            text = "Ingresar"
            setBackgroundColor(TemaBarberia.primario.fondo.argb)
            setTextColor(TemaBarberia.primario.texto.argb)
        }
        layout.addView(btnIngresar)

        val dialog = AlertDialog.Builder(this)
            .setView(layout)
            .setCancelable(false)
            .create()

        btnIngresar.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            if (email.isEmpty() || password.isEmpty()) {
                tvEstadoLogin.text = "Completa correo y contraseña."
                tvEstadoLogin.visibility = View.VISIBLE
                return@setOnClickListener
            }

            btnIngresar.isEnabled = false
            btnIngresar.text = "Verificando..."
            tvEstadoLogin.visibility = View.GONE

            lifecycleScope.launch {
                val resultado = RetrofitClient.iniciarSesion(email, password)
                btnIngresar.isEnabled = true
                btnIngresar.text = "Ingresar"

                resultado.onSuccess { auth ->
                    if (etClienteNombre.text.isNullOrBlank()) {
                        etClienteNombre.setText(auth.nombre)
                    }
                    Toast.makeText(
                        this@MainActivity,
                        "Bienvenido ${auth.nombre} (${auth.rol})",
                        Toast.LENGTH_SHORT
                    ).show()
                    dialog.dismiss()
                    alAutenticar?.invoke()
                }.onFailure { err ->
                    tvEstadoLogin.text = err.message ?: "Error al iniciar sesión"
                    tvEstadoLogin.visibility = View.VISIBLE
                }
            }
        }

        dialog.show()
    }

    private fun mostrarPantalla(numero: Int) {
        viewCatalogo.visibility = if (numero == 1) View.VISIBLE else View.GONE
        viewAgendar.visibility = if (numero == 2) View.VISIBLE else View.GONE
        viewCitas.visibility = if (numero == 3) View.VISIBLE else View.GONE

        val tabs = listOf(1 to btnTabCatalogo, 2 to btnTabAgendar, 3 to btnTabCitas)
        for ((idx, boton) in tabs) {
            val par = if (idx == numero) TemaBarberia.primario else TemaBarberia.superficieVariante
            boton.setBackgroundColor(par.fondo.argb)
            boton.setTextColor(par.texto.argb)
        }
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
                    tvListaBarberos.text = "Error del servidor (${resBarberos.code()})"
                    tvListaServicios.text = "No se pudieron cargar los servicios."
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
        if (RetrofitClient.bearerToken.isNullOrEmpty()) {
            mostrarDialogoLogin { reservarCita() }
            return
        }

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

        val letrasNombre = nombre.count { it.isLetter() }
        if (letrasNombre < 2) {
            Toast.makeText(this, "El nombre debe tener mínimo 2 letras", Toast.LENGTH_SHORT).show()
            return
        }

        val digitosTelefono = telefono.count { it.isDigit() }
        if (digitosTelefono < 7) {
            Toast.makeText(this, "El teléfono debe tener mínimo 7 dígitos", Toast.LENGTH_SHORT).show()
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
                    mostrarDialogoLogin { reservarCita() }
                    return@launch
                }

                var res = RetrofitClient.api.crearCita(token, nuevaCita)
                if (res.code() == 401) {
                    RetrofitClient.bearerToken = null
                    val nuevoToken = RetrofitClient.obtenerTokenValido()
                    if (nuevoToken == null) {
                        mostrarDialogoLogin { reservarCita() }
                        return@launch
                    }
                    res = RetrofitClient.api.crearCita(nuevoToken, nuevaCita)
                }

                if (res.isSuccessful) {
                    Toast.makeText(this@MainActivity, "¡Cita agendada con éxito!", Toast.LENGTH_LONG).show()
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
            setTextColor(TemaBarberia.fondo.texto.argb)
            setPadding(16, 16, 16, 16)
        }
        contenedorCitas.addView(tvCargando)

        lifecycleScope.launch {
            var mensajeEstadoFinal: String? = "No se pudo conectar con el servidor para cargar las citas."
            try {
                val token = RetrofitClient.obtenerTokenValido()
                if (token == null) {
                    mensajeEstadoFinal = "Inicia sesión para consultar las citas."
                    mostrarDialogoLogin { cargarCitas() }
                    return@launch
                }

                var res = RetrofitClient.api.getCitas(token, fechaFiltro)
                if (res.code() == 401) {
                    RetrofitClient.bearerToken = null
                    val nuevoToken = RetrofitClient.obtenerTokenValido()
                    if (nuevoToken == null) {
                        mensajeEstadoFinal = "Sesión expirada. Inicia sesión nuevamente."
                        mostrarDialogoLogin { cargarCitas() }
                        return@launch
                    }
                    res = RetrofitClient.api.getCitas(nuevoToken, fechaFiltro)
                }

                if (res.isSuccessful) {
                    mensajeEstadoFinal = null
                    contenedorCitas.removeAllViews()
                    val citas = res.body() ?: emptyList()
                    if (citas.isEmpty()) {
                        mensajeEstadoFinal = "No hay citas registradas para esta fecha (${RetrofitClient.usuarioEmail})."
                        return@launch
                    }

                    for (cita in citas) {
                        val tarjeta = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            setBackgroundColor(TemaBarberia.superficie.fondo.argb)
                            setPadding(32, 24, 32, 24)
                            val params = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            )
                            params.setMargins(0, 0, 0, 24)
                            layoutParams = params
                        }

                        val colorEstado = runCatching { TemaBarberia.colorDeEstado(cita.estado) }
                            .getOrDefault(TemaBarberia.superficieVariante)

                        val badgeEstado = TextView(this@MainActivity).apply {
                            text = " ${cita.estado.uppercase()} "
                            setBackgroundColor(colorEstado.fondo.argb)
                            setTextColor(colorEstado.texto.argb)
                            setPadding(16, 6, 16, 6)
                            textSize = 12f
                        }
                        tarjeta.addView(badgeEstado)

                        val info = TextView(this@MainActivity).apply {
                            text = "\nCita #${cita.id}\n" +
                                    "Cliente: ${cita.cliente_nombre} (${cita.cliente_telefono})\n" +
                                    "Barbero: ${cita.barbero_nombre}\n" +
                                    "Servicio: ${cita.servicio_nombre} ($${cita.servicio_precio.toInt()})\n" +
                                    "Fecha y Hora: ${cita.fecha} a las ${cita.hora}"
                            setTextColor(TemaBarberia.superficie.texto.argb)
                            textSize = 14f
                        }
                        tarjeta.addView(info)

                        if (cita.estado == "PENDIENTE" || cita.estado == "CONFIRMADA") {
                            val btnCancelar = Button(this@MainActivity).apply {
                                text = "Cancelar Cita"
                                setBackgroundColor(TemaBarberia.error.fondo.argb)
                                setTextColor(TemaBarberia.error.texto.argb)
                                setOnClickListener {
                                    cancelarCita(cita.id, this)
                                }
                            }
                            tarjeta.addView(btnCancelar)
                        }

                        contenedorCitas.addView(tarjeta)
                    }
                } else {
                    mensajeEstadoFinal = "Error listando citas (${res.code()})."
                    Toast.makeText(this@MainActivity, mensajeEstadoFinal, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                mensajeEstadoFinal = "Error de conexión al cargar citas: ${e.message}"
                Toast.makeText(this@MainActivity, "Error cargando citas", Toast.LENGTH_SHORT).show()
            } finally {
                if (mensajeEstadoFinal != null) {
                    contenedorCitas.removeAllViews()
                    val tvEstado = TextView(this@MainActivity).apply {
                        text = mensajeEstadoFinal
                        setTextColor(TemaBarberia.fondo.texto.argb)
                        setPadding(16, 16, 16, 16)
                    }
                    contenedorCitas.addView(tvEstado)
                }
            }
        }
    }

    private fun cancelarCita(citaId: Int, botonCancelar: Button) {
        botonCancelar.isEnabled = false
        botonCancelar.text = "Cancelando..."

        lifecycleScope.launch {
            var recargarDespues = false
            try {
                val token = RetrofitClient.obtenerTokenValido()
                if (token == null) {
                    mostrarDialogoLogin { cancelarCita(citaId, botonCancelar) }
                    return@launch
                }

                var res = RetrofitClient.api.actualizarEstadoCita(token, citaId, EstadoCitaRequest("CANCELADA"))
                if (res.code() == 401) {
                    RetrofitClient.bearerToken = null
                    val nuevoToken = RetrofitClient.obtenerTokenValido()
                    if (nuevoToken == null) {
                        mostrarDialogoLogin { cancelarCita(citaId, botonCancelar) }
                        return@launch
                    }
                    res = RetrofitClient.api.actualizarEstadoCita(nuevoToken, citaId, EstadoCitaRequest("CANCELADA"))
                }

                if (res.isSuccessful) {
                    Toast.makeText(this@MainActivity, "Cita #$citaId cancelada", Toast.LENGTH_SHORT).show()
                    recargarDespues = true
                } else {
                    Toast.makeText(this@MainActivity, "No se pudo cancelar (${res.code()})", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Error de conexión al cancelar", Toast.LENGTH_SHORT).show()
            } finally {
                botonCancelar.isEnabled = true
                botonCancelar.text = "Cancelar Cita"
                if (recargarDespues) {
                    cargarCitas()
                }
            }
        }
    }
}
