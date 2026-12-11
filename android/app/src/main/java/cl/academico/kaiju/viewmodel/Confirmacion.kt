package cl.academico.kaiju.viewmodel

/**
 * Mensaje breve que la interfaz muestra en un Snackbar después de guardar.
 * Si trae [codigoParaEntrada], la pantalla ofrece registrar la entrada inicial de ese producto.
 */
data class Confirmacion(val mensaje: String, val codigoParaEntrada: String? = null)
