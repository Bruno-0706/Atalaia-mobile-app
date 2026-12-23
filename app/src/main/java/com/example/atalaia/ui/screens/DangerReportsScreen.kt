package com.example.atalaia.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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

    val filtroAtivo by
    ocorrenciaViewModel.filtroAtivo.collectAsState()

    val somenteMinhas by
    ocorrenciaViewModel.somenteMinhasOcorrencias.collectAsState()

    val filtroCarregando by
    ocorrenciaViewModel.filtroCarregando.collectAsState()

    val erroFiltro by
    ocorrenciaViewModel.erroFiltro.collectAsState()

    val tagState by tagViewModel.uiState.collectAsState()

    var filtrosExpandidos by rememberSaveable {
        mutableStateOf(true)
    }

    val context = LocalContext.current

    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    var localizacaoAtual by remember {
        mutableStateOf<LatLng?>(null)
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

    val ocorrenciasExibidas = if (filtroAtivo) {
        ocorrenciasFiltradas
    } else {
        ocorrencias
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        // PERFIL E RETORNO AO MAPA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            FilterChip(
                selected = somenteMinhas,
                onClick = {
                    ocorrenciaViewModel.alternarFiltroMinhasOcorrencias()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = if (somenteMinhas) {
                            "Minhas · Ativo"
                        } else {
                            "Minhas ocorrências"
                        }
                    )
                }
            )

            MapButton(navController = navController)
        }

        // TÍTULO E CONTROLE DE EXPANSÃO
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = "Registros de perigo",
                style = MaterialTheme.typography.headlineSmall
            )

            IconButton(
                onClick = {
                    filtrosExpandidos = !filtrosExpandidos
                }
            ) {
                Icon(
                    imageVector = if (filtrosExpandidos) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                    contentDescription = if (filtrosExpandidos) {
                        "Recolher filtros"
                    } else {
                        "Expandir filtros"
                    }
                )
            }
        }

        // FORMULÁRIO PERMANECE NA COMPOSIÇÃO.
        Formulario(
            localizacaoUsuario = localizacaoAtual,
            expandido = filtrosExpandidos,

            aoBuscar = { inicio, fim, localizacao, raio ->
                ocorrenciaViewModel.buscarFiltro(
                    inicio,
                    fim,
                    localizacao,
                    raio
                )
            },

            aoLimpar = {
                ocorrenciaViewModel.limparFiltro()
            }
        )

        // INFORMAÇÕES DOS FILTROS
        if (filtrosExpandidos) {

            if (erroFiltro != null) {
                Text(
                    text = erroFiltro!!,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (filtroCarregando) {
                Text("Aplicando filtros...")
            }

            if (filtroAtivo) {
                Text(
                    text = if (somenteMinhas) {
                        "Minhas ocorrências: ${ocorrenciasFiltradas.size}"
                    } else {
                        "${ocorrenciasFiltradas.size} ocorrência(s) encontrada(s)."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        when {
            ocorrenciasExibidas.isEmpty() && filtroAtivo -> {
                Text(
                    text = if (somenteMinhas && !filtroCarregando) {
                        "Nenhuma ocorrência sua corresponde aos filtros selecionados."
                    } else {
                        "Nenhuma ocorrência encontrada para os filtros selecionados."
                    },
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            ocorrenciasExibidas.isEmpty() -> {
                Text(
                    text = "Nenhuma ocorrência registrada.",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        // LISTA DE OCORRÊNCIAS
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(
                items = ocorrenciasExibidas,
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