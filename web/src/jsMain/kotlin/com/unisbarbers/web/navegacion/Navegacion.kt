package com.unisbarbers.web.navegacion

enum class Seccion(val titulo: String) {
    CATALOGO("Catálogo"),
    AGENDAR("Agendar cita"),
    MIS_CITAS("Mis citas"),
    AGENDA("Agenda del día"),
    GESTION("Barberos y servicios"),
}

/**
 * Qué secciones ve cada rol. La seguridad real está en el backend (token + rol);
 * esto solo evita mostrar opciones que el usuario no puede usar.
 */
object Navegacion {

    private val CLIENTE = listOf(Seccion.CATALOGO, Seccion.AGENDAR, Seccion.MIS_CITAS)
    private val ADMIN = listOf(Seccion.AGENDA, Seccion.GESTION)

    /** Un rol desconocido recibe el menú con menos permisos (el de cliente). */
    fun menuPara(rol: String): List<Seccion> = if (rol == "ADMIN") ADMIN else CLIENTE

    fun inicial(rol: String): Seccion = menuPara(rol).first()

    fun permitida(rol: String, seccion: Seccion): Seccion =
        if (seccion in menuPara(rol)) seccion else inicial(rol)
}
