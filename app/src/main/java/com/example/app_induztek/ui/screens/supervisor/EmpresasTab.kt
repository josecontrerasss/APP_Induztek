package com.example.app_induztek.ui.screens.supervisor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.app_induztek.data.remote.dto.UsuarioDto
import com.example.app_induztek.ui.components.BotonPrincipalInduztek
import com.example.app_induztek.ui.components.CampoEmpresaTexto
import com.example.app_induztek.ui.components.MensajeError
import com.example.app_induztek.ui.viewmodel.CampoEmpresa
import com.example.app_induztek.ui.viewmodel.EmpresasViewModel
import com.example.app_induztek.ui.viewmodel.NuevaEmpresaFormState
import com.example.app_induztek.ui.viewmodel.ResultadoEmpresaUiState

@Composable
fun EmpresasTab(viewModel: EmpresasViewModel) {
    val estado by viewModel.uiState.collectAsState()
    val asignacionesPorEmpresa = remember(estado.asignaciones) {
        estado.asignaciones.groupBy { it.idCliente }
    }

    LaunchedEffect(viewModel) {
        viewModel.cargar()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BotonPrincipalInduztek(texto = "Nueva empresa", onClick = viewModel::abrirNuevaEmpresa)
        }
        if (estado.cargando) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }
        estado.error?.let { error ->
            item {
                Column {
                    MensajeError(error)
                    TextButton(onClick = viewModel::cargar) { Text("Reintentar carga") }
                }
            }
        }
        if (estado.empresas.isEmpty() && !estado.cargando && estado.error == null) {
            item { Text("Aún no hay empresas registradas. Crea la primera.") }
        }
        items(estado.empresas, key = { it.idUsuario }) { empresa ->
            val asignados = asignacionesPorEmpresa[empresa.idUsuario].orEmpty()
            Card(
                onClick = { viewModel.abrirEmpresa(empresa.idUsuario) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(empresa.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("RUT: ${empresa.rut}", style = MaterialTheme.typography.bodyMedium)
                    if (asignados.isEmpty()) {
                        Text(
                            "Sin técnico asignado",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            "Técnicos: ${asignados.joinToString { it.nombreTecnico }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (estado.nuevaEmpresa.visible) {
        NuevaEmpresaDialog(
            estado = estado.nuevaEmpresa,
            tecnicos = estado.tecnicos,
            cargando = estado.cargando,
            onCambio = viewModel::onCampoEmpresaChange,
            onElegirTecnico = viewModel::elegirTecnicoNuevaEmpresa,
            onCrear = viewModel::crearEmpresa,
            onCerrar = viewModel::cerrarNuevaEmpresa
        )
    }

    estado.resultadoEmpresa?.let { resultado ->
        ResultadoEmpresaDialog(resultado = resultado, onCerrar = viewModel::cerrarResultadoEmpresa)
    }

    if (estado.detalle != null) {
        EmpresaDetalle(estado = estado, viewModel = viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NuevaEmpresaDialog(
    estado: NuevaEmpresaFormState,
    tecnicos: List<UsuarioDto>,
    cargando: Boolean,
    onCambio: (CampoEmpresa, String) -> Unit,
    onElegirTecnico: (Int) -> Unit,
    onCrear: () -> Unit,
    onCerrar: () -> Unit
) {
    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            topBar = {
                TopAppBar(
                    title = { Text("Nueva empresa") },
                    navigationIcon = {
                        IconButton(onClick = onCerrar, enabled = !estado.guardando) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar formulario de empresa")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CampoEmpresa.entries.forEach { campo ->
                    CampoEmpresaTexto(
                        campo = campo,
                        valor = estado.valores[campo].orEmpty(),
                        error = estado.errores[campo],
                        habilitado = !estado.guardando,
                        onCambio = onCambio
                    )
                }

                Text("Técnico asignado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                when {
                    cargando -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    tecnicos.isEmpty() -> Text("Primero crea un técnico en la pestaña Técnicos")
                    else -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tecnicos.forEach { tecnico ->
                            FilterChip(
                                selected = tecnico.idUsuario == estado.idTecnico,
                                onClick = { onElegirTecnico(tecnico.idUsuario) },
                                enabled = !estado.guardando,
                                label = { Text(tecnico.nombre) }
                            )
                        }
                    }
                }
                estado.errorTecnico?.let { MensajeError(it) }

                Text(
                    "La contraseña temporal se envía al correo de la empresa.",
                    style = MaterialTheme.typography.bodySmall
                )
                estado.error?.let { MensajeError(it) }
                BotonPrincipalInduztek(
                    texto = "Crear empresa",
                    onClick = onCrear,
                    cargando = estado.guardando || cargando
                )
            }
        }
    }
}

@Composable
private fun ResultadoEmpresaDialog(resultado: ResultadoEmpresaUiState, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        confirmButton = { TextButton(onClick = onCerrar) { Text("Entendido") } },
        title = { Text("Empresa creada") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(resultado.nombre, fontWeight = FontWeight.Bold)
                resultado.tecnicoAsignado?.let { Text("Técnico asignado: $it") }
                resultado.errorAsignacion?.let {
                    MensajeError("La empresa se creó, pero no se pudo asignar el técnico: $it")
                }
                Text("Se envió la contraseña temporal a ${resultado.correoDestino}.")
                Text(
                    "Al entrar por primera vez deberá crear su propia contraseña.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
