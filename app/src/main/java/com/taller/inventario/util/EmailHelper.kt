package com.taller.inventario.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.taller.inventario.data.remote.dto.ReposicionProveedorGroupDto
import java.text.NumberFormat
import java.util.Locale

object EmailHelper {

    fun construirCuerpoReposicion(grupo: ReposicionProveedorGroupDto): String {
        val clp = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply {
            maximumFractionDigits = 0
        }
        val sb = StringBuilder()
        sb.appendLine("Estimados ${grupo.proveedorNombre},")
        sb.appendLine()
        sb.appendLine("Junto con saludar, desde Taller Mecánico Puente Alto solicitamos cotización y reposición de los siguientes repuestos:")
        sb.appendLine()
        var totalEstimado = 0.0
        grupo.productos.forEachIndexed { idx, item ->
            val subtotal = item.cantidadSugerida * item.precioCompra
            totalEstimado += subtotal
            sb.appendLine("${idx + 1}. [${item.codigo}] ${item.nombre} (${item.marca})")
            sb.appendLine("   - Stock actual: ${item.cantidadActual} | Mínimo: ${item.stockMinimo}")
            sb.appendLine("   - Cantidad sugerida a pedir: ${item.cantidadSugerida} ${item.unidadMedida}")
            sb.appendLine("   - Costo ref.: ${clp.format(item.precioCompra)} c/u")
        }
        sb.appendLine()
        sb.appendLine("Total referencial estimado: ${clp.format(totalEstimado)}")
        sb.appendLine()
        sb.appendLine("Favor confirmar disponibilidad y plazo de entrega.")
        sb.appendLine("Saludos cordiales,")
        sb.appendLine("Taller Mecánico Puente Alto")
        return sb.toString()
    }

    fun abrirBorradorCorreo(context: Context, grupo: ReposicionProveedorGroupDto): Boolean {
        val destinatario = grupo.proveedorCorreo?.trim().orEmpty()
        val asunto = "Solicitud de Reposición de Repuestos - ${grupo.proveedorNombre}"
        val cuerpo = construirCuerpoReposicion(grupo)

        val uriString = "mailto:${Uri.encode(destinatario)}" +
                "?subject=${Uri.encode(asunto)}" +
                "&body=${Uri.encode(cuerpo)}"

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse(uriString)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Abrir cliente de correo"))
            true
        } catch (_: Exception) {
            false
        }
    }
}
