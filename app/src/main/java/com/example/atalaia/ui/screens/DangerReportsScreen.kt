package com.example.atalaia.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.atalaia.ui.components.Formulario
import com.example.atalaia.ui.components.MapButton
import com.example.atalaia.ui.components.OcorrenciaCard
import com.example.atalaia.ui.viewmodel.OcorrenciaViewModel
import com.example.atalaia.ui.viewmodel.TagViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLng

@Composable
fun DangerReportsScreen(navController: NavHostController) {

    val ocorrenciaViewModel: OcorrenciaViewModel = viewModel()
    val tagViewModel: TagViewModel = viewModel()

    val ocorrencias by ocorrenciaViewModel.ocorrencias.collectAsState()
    val ocorrenciasFiltradas by
    ocorrenciaViewModel.ocorrenciasFiltradas.collectAsState()

    val filtroCarregando by
    ocorrenciaViewModel.filtroCarregando.collectAsState()

    val erroFiltro by
    ocorrenciaViewModel.erroFiltro.collectAsState()

    val tagState by tagViewModel.uiState.collectAsState()

    val context = LocalContext.current

    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    var localizacaoAtual by remember {
        mutableStateOf<LatLng?>(null)
    }

    var mostrarDialogoResultados by remember {
        mutableStateOf(false)
    }

    val permissaoLocalizacao = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissoes ->

        val permitido = permissoes.values.any { it }

        if (permitido) {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        localizacaoAtual = LatLng(
                            location.latitude,
                            location.longitude
                        )
                    }
                }
        }
    }

    LaunchedEffect(Unit) {

        val permissaoPrecisa = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val permissaoAproximada = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (permissaoPrecisa || permissaoAproximada) {

            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        localizacaoAtual = LatLng(
                            location.latitude,
                            location.longitude
                        )
                    }
                }

        } else {
            permissaoLocalizacao.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        ocorrenciaViewModel.carregarOcorrencias()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MapButton(navController = navController)
        }

        Text(text = "Registros de perigo")

        Formulario(
            localizacaoUsuario = localizacaoAtual,
            aoBuscar = { inicio, fim, localizacao, raio ->

                mostrarDialogoResultados = true

                ocorrenciaViewModel.buscarFiltro(
                    inicio,
                    fim,
                    localizacao,
                    raio
                )
            }
        )

        if (tagState.erro != null) {
            Text(
                text = tagState.erro!!,
                color = MaterialTheme.colorScheme.error
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(
                items = ocorrencias,
                key = { ocorrencia -> ocorrencia.id }
            ) { ocorrencia ->

                OcorrenciaCard(
                    ocorrencia = ocorrencia,
                    tags = tagState.tags
                )
            }
        }
    }

    if (mostrarDialogoResultados) {

        Dialog(
            onDismissRequest = {
                mostrarDialogoResultados = false
            }
        ) {

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Text(
                        text = "Resultados da busca",
                        style = MaterialTheme.typography.titleLarge
                    )

                    when {

                        filtroCarregando -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text("Buscando ocorrências...")
                            }
                        }

                        erroFiltro != null -> {
                            Text(
                                text = erroFiltro!!,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        ocorrenciasFiltradas.isEmpty() -> {
                            Text(
                                "Nenhuma ocorrência encontrada para os filtros selecionados."
                            )
                        }

                        else -> {
                            Text(
                                text = "${ocorrenciasFiltradas.size} ocorrência(s) encontrada(s).",
                                style = MaterialTheme.typography.bodyMedium
                            )

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(
                                    items = ocorrenciasFiltradas,
                                    key = { ocorrencia -> ocorrencia.id }
                                ) { ocorrencia ->

                                    OcorrenciaCard(
                                        ocorrencia = ocorrencia,
                                        tags = tagState.tags
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            mostrarDialogoResultados = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Fechar resultados")
                    }
                }
            }
        }
    }
}