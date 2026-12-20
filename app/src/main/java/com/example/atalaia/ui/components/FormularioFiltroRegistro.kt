package com.example.atalaia.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
    return Calendar.getInstance().apply {
        time = inicioDoDiaLocal(millisUtc)
        add(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MILLISECOND, -1)
    }.time
}

@Composable
fun Formulario(
    localizacaoUsuario: LatLng?,
    expandido: Boolean,
    aoBuscar: (Date?, Date?, LatLng?, Float) -> Unit,
    aoLimpar: () -> Unit
) {
    // Estes estados permanecem vivos mesmo quando o conteúdo é recolhido.
    var raioKM by remember { mutableStateOf(0f) }

    var mostrarCalendario by remember {
        mutableStateOf(false)
    }

    var dataInicio by remember {
        mutableStateOf<Date?>(null)
    }

    var dataFim by remember {
        mutableStateOf<Date?>(null)
    }

    val formatoData = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    }

    val dateRangeState = rememberDateRangePickerState()

    Column {
        if (expandido) {

            Text("Filtros de ocorrências")

            Text("Raio: ${raioKM.toInt()} km")

            Slider(
                value = raioKM,
                onValueChange = { raioKM = it },
                valueRange = 0f..100f
            )

            Button(
                onClick = {
                    mostrarCalendario = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Selecionar período")
            }

            Text(
                "Data inicial: ${
                    dataInicio?.let { formatoData.format(it) }
                        ?: "Não selecionada"
                }"
            )

            Text(
                "Data final: ${
                    dataFim?.let { formatoData.format(it) }
                        ?: "Não selecionada"
                }"
            )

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
                Text("Buscar")
            }

            Button(
                onClick = {
                    dataInicio = null
                    dataFim = null
                    raioKM = 0f
                    mostrarCalendario = false

                    dateRangeState.setSelection(
                        startDateMillis = null,
                        endDateMillis = null
                    )

                    aoLimpar()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Limpar filtros")
            }
        }
    }

    if (mostrarCalendario && expandido) {
        DatePickerDialog(
            onDismissRequest = {
                mostrarCalendario = false
            },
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
            }
        ) {
            DateRangePicker(
                state = dateRangeState
            )
        }
    }
}