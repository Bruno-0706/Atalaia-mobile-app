
package com.example.atalaia.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.maps.model.LatLng
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun inicioDoDiaLocal(millisUtc: Long): Date {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = millisUtc
    }

    return Calendar.getInstance().apply {
        clear()
        set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
        set(Calendar.MILLISECOND, 0)
    }.time
}

private fun fimDoDiaLocal(millisUtc: Long): Date {
    val inicio = inicioDoDiaLocal(millisUtc)

    return Calendar.getInstance().apply {
        time = inicio
        add(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MILLISECOND, -1)
    }.time
}

@Composable
fun Formulario(
    localizacaoUsuario: LatLng?,
    aoBuscar: (Date?, Date?, LatLng?, Float) -> Unit
) {
    var raioKM by remember { mutableStateOf(0f) }

    var expandido by remember {
        mutableStateOf(false)
    }

    var mostrarCalendario by remember {
        mutableStateOf(false)
    }

    var dataInicio by remember {
        mutableStateOf<Date?>(null)
    }

    var dataFim by remember {
        mutableStateOf<Date?>(null)
    }

    val dateRangeState = rememberDateRangePickerState()

    val formatoData = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {

            // Cabeçalho sempre visível
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Filtros de ocorrências",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Raio: ${raioKM.toInt()} km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { expandido = !expandido }
                ) {
                    Icon(
                        imageVector = if (expandido)
                            Icons.Default.ExpandLess
                        else
                            Icons.Default.ExpandMore,
                        contentDescription = if (expandido)
                            "Recolher filtros"
                        else
                            "Expandir filtros"
                    )
                }
            }

            // Conteúdo exibido somente quando expandido
            if (expandido) {

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // Distância
                    Text(
                        text = "Distância",
                        style = MaterialTheme.typography.titleSmall
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Raio de busca")

                        Text(
                            text = "${raioKM.toInt()} km",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Slider(
                        value = raioKM,
                        onValueChange = { raioKM = it },
                        valueRange = 0f..100f
                    )

                    // Período
                    Text(
                        text = "Período",
                        style = MaterialTheme.typography.titleSmall
                    )

                    OutlinedButton(
                        onClick = { mostrarCalendario = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Selecionar período")
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Data inicial: ${
                                    dataInicio?.let {
                                        formatoData.format(it)
                                    } ?: "Não selecionada"
                                }"
                            )

                            Text(
                                text = "Data final: ${
                                    dataFim?.let {
                                        formatoData.format(it)
                                    } ?: "Não selecionada"
                                }"
                            )
                        }
                    }

                    // Buscar
                    Button(
                        onClick = {
                            aoBuscar(
                                dataInicio,
                                dataFim,
                                localizacaoUsuario,
                                raioKM
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buscar ocorrências")
                    }
                }
            }
        }
    }

    // Calendário
    if (mostrarCalendario) {
        DatePickerDialog(
            onDismissRequest = {
                mostrarCalendario = false
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false
            ),
            confirmButton = {
                TextButton(
                    onClick = {
                        dataInicio = dateRangeState
                            .selectedStartDateMillis
                            ?.let { inicioDoDiaLocal(it) }

                        dataFim = dateRangeState
                            .selectedEndDateMillis
                            ?.let { fimDoDiaLocal(it) }

                        mostrarCalendario = false
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarCalendario = false
                    }
                ) {
                    Text("Cancelar")
                }
            },
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
        ) {
            DateRangePicker(
                state = dateRangeState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp),
                showModeToggle = false
            )
        }
    }
}
