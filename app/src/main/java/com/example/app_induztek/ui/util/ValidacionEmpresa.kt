package com.example.app_induztek.ui.util

import com.example.app_induztek.data.remote.dto.ClienteCrearDto
import com.example.app_induztek.security.ContactoValidator
import com.example.app_induztek.security.RutValidator
import com.example.app_induztek.ui.viewmodel.CampoEmpresa

object ValidacionEmpresa {

    fun filtrar(campo: CampoEmpresa, valor: String): String = when (campo) {
        CampoEmpresa.RUT -> FiltrosEntrada.rut(valor)
        CampoEmpresa.RAZON_SOCIAL -> FiltrosEntrada.razonSocial(valor)
        CampoEmpresa.GIRO -> FiltrosEntrada.textoLibre(valor, 150)
        CampoEmpresa.CONTACTO_NOMBRE, CampoEmpresa.CONTACTO_CARGO -> FiltrosEntrada.soloLetras(valor, 60)
        CampoEmpresa.TELEFONO -> FiltrosEntrada.telefono(valor)
        CampoEmpresa.CORREO -> FiltrosEntrada.correo(valor)
    }

    fun errores(
        valores: Map<CampoEmpresa, String>,
        contactoObligatorio: Boolean = false
    ): Map<CampoEmpresa, String> = buildMap {
        if (!RutValidator.esValido(valores[CampoEmpresa.RUT].orEmpty())) {
            put(CampoEmpresa.RUT, "RUT inválido")
        }
        if (!ContactoValidator.razonSocialValida(valores[CampoEmpresa.RAZON_SOCIAL].orEmpty())) {
            put(CampoEmpresa.RAZON_SOCIAL, "Entre 2 y 150 caracteres y al menos una letra")
        }
        val contacto = valores[CampoEmpresa.CONTACTO_NOMBRE].orEmpty()
        when {
            contacto.isBlank() && contactoObligatorio ->
                put(CampoEmpresa.CONTACTO_NOMBRE, "Indica quién es el contacto de la empresa")
            contacto.isNotBlank() && !ContactoValidator.nombreCompletoValido(contacto) ->
                put(CampoEmpresa.CONTACTO_NOMBRE, "Solo letras, entre 2 y 60")
        }
        if (!ContactoValidator.telefonoValido(valores[CampoEmpresa.TELEFONO].orEmpty())) {
            put(CampoEmpresa.TELEFONO, "Teléfono inválido. Ejemplo: +56 9 1234 5678")
        }
        if (!ContactoValidator.correoValido(valores[CampoEmpresa.CORREO].orEmpty())) {
            put(CampoEmpresa.CORREO, "Correo electrónico inválido")
        }
    }

    fun clienteDesde(valores: Map<CampoEmpresa, String>, idSolicitud: Int?): ClienteCrearDto = ClienteCrearDto(
        rut = RutValidator.formatear(valor(valores, CampoEmpresa.RUT)),
        razonSocial = valor(valores, CampoEmpresa.RAZON_SOCIAL),
        giro = valor(valores, CampoEmpresa.GIRO).ifBlank { null },
        contactoNombre = valor(valores, CampoEmpresa.CONTACTO_NOMBRE).ifBlank { null },
        contactoCargo = valor(valores, CampoEmpresa.CONTACTO_CARGO).ifBlank { null },
        telefono = valor(valores, CampoEmpresa.TELEFONO),
        correo = valor(valores, CampoEmpresa.CORREO).lowercase(),
        idSolicitud = idSolicitud
    )

    private fun valor(valores: Map<CampoEmpresa, String>, campo: CampoEmpresa): String =
        valores[campo].orEmpty().trim()
}
