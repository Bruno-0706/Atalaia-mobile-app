
package com.example.atalaia.ui.components

import androidx.compose.foundation.layout.Column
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
import com.google.android.gms.maps.model.LatLng
import java.util.Date

@Composable
fun Formulario(
    localizacaoUsuario: LatLng?,
    aoBuscar: (Date?, Date?, LatLng?, Float) -> Unit
)
{
    var raioKM by remember { mutableStateOf(0f) }

    // Controla a abertura do diálogo
    var mostrarCalendario by remember {
        mutableStateOf(false)
    }

    // Guarda as datas confirmadas
    var dataInicio by remember {
        mutableStateOf<Date?>(null)
    }

    var dataFim by remember {
        mutableStateOf<Date?>(null)
    }

    // Estado interno do calendário
    val dateRangeState = rememberDateRangePickerState()

    Column {
        Text("Formulário")

        Text(text = "Raio: ${raioKM.toInt()} km")
        Slider(
            value = raioKM,
            onValueChange = { raioKM = it },
            valueRange = 0f..100f
        )

        Button(
            onClick = { mostrarCalendario = true }
        ) {
            Text("Selecionar período")
        }
        // Exibe as datas confirmadas
        Text(
            text = "Data inicial: ${dataInicio ?: "Não selecionada"}"
        )
        Text(
            text = "Data final: ${dataFim ?: "Não selecionada"}"
        )

        // dialogo pra data, fica menos feio
        if (mostrarCalendario) {
            DatePickerDialog(
                onDismissRequest = {
                    mostrarCalendario = false
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            dataInicio = dateRangeState
                                .selectedStartDateMillis
                                ?.let { Date(it) }

                            dataFim = dateRangeState
                                .selectedEndDateMillis
                                ?.let { Date(it) }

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

        // Buscar
        Button(
            onClick = {
                //TODO()
                aoBuscar(dataInicio, dataFim, localizacaoUsuario,  raioKM)
            }
        ) {
            Text("Buscar")
        }
    }
}
