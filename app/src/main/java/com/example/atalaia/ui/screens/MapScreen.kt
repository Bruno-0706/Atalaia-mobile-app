package com.example.atalaia.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import com.example.atalaia.ui.components.OccurrenceMonitoringButton

import com.example.atalaia.ui.components.OcorrenciaInfoSheet
import com.example.atalaia.ui.viewmodel.OcorrenciaViewModel

import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.example.atalaia.ui.viewmodel.TagViewModel

@Composable
fun MapScreen() {
    val context = LocalContext.current
    val ocorrenciaViewModel: OcorrenciaViewModel = viewModel()
    val tagViewModel: TagViewModel = viewModel()

    // Estado das tags recebidas do Firebase
    val tagUiState by tagViewModel.uiState.collectAsState()

    val ocorrencias by ocorrenciaViewModel.ocorrencias.collectAsState()

    // Estados relacionados à votação
    val meuVoto by ocorrenciaViewModel.meuVoto.collectAsState()
    val votando by ocorrenciaViewModel.votando.collectAsState()
    val erroVoto by ocorrenciaViewModel.erroVoto.collectAsState()

    var ocorrenciaSelecionadaId by remember {
        mutableStateOf<String?>(null)
    }

    // Carrega o voto do usuário quando uma ocorrência é selecionada
    LaunchedEffect(ocorrenciaSelecionadaId) {
        ocorrenciaSelecionadaId?.let { id ->
            ocorrenciaViewModel.carregarMeuVoto(id)
        }
    }

    LaunchedEffect(Unit) {
        ocorrenciaViewModel.carregarOcorrencias()
    }

    var hasLocationPermission by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(-8.0476, -34.8770),
            13f
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // MAPA: somente elementos próprios do Google Maps.
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = hasLocationPermission
            ),
            uiSettings = MapUiSettings(
                myLocationButtonEnabled = hasLocationPermission
            )
        ) {
            ocorrencias.forEach { ocorrencia ->
                ocorrencia.localizacao?.let { posicao ->
                    key(ocorrencia.id) {
                        val markerState = rememberMarkerState(
                            position = posicao
                        )

                        Marker(
                            state = markerState,
                            title = ocorrencia.titulo,
                            onClick = {
                                ocorrenciaSelecionadaId = ocorrencia.id
                                true
                            }
                        )
                    }
                }
            }
        } // IMPORTANTE: GoogleMap termina aqui!

        // BOTÃO NORMAL DO COMPOSE: fora do GoogleMap.
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            OccurrenceMonitoringButton()
        }

        // PAINEL DE INFORMAÇÕES: também fora do GoogleMap.
        ocorrenciaSelecionadaId?.let { id ->
            val ocorrencia = ocorrencias.find { it.id == id }

            ocorrencia?.let {
                OcorrenciaInfoSheet(
                    ocorrencia = it,
                    nomesTags = tagUiState.tags
                        .filter { tag -> tag.id in it.tagIds }
                        .map { tag -> tag.nome },
                    meuVoto = meuVoto,
                    votando = votando,
                    erroVoto = erroVoto,

                    onDismiss = {
                        ocorrenciaSelecionadaId = null
                        ocorrenciaViewModel.limparMeuVoto()
                    },

                    onUpvote = {
                        ocorrenciaViewModel.votar(it.id, 1)
                    },

                    onDownvote = {
                        ocorrenciaViewModel.votar(it.id, -1)
                    }
                )
            }
        }

        // SOLICITAÇÃO DE PERMISSÃO.
        if (!hasLocationPermission) {
            Button(
                onClick = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
            ) {
                Text("Ativar minha localização")
            }
        }
    }
}
