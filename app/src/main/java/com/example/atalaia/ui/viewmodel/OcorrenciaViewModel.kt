package com.example.atalaia.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.atalaia.data.fb.FBDatabase
import com.example.atalaia.domain.Ocorrencia
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Date

class OcorrenciaViewModel(
    private val database: FBDatabase = FBDatabase()
) : ViewModel(), FBDatabase.OcorrenciaListener {

    private val _ocorrencias =
        MutableStateFlow<List<Ocorrencia>>(emptyList())

    val ocorrencias: StateFlow<List<Ocorrencia>> =
        _ocorrencias.asStateFlow()

    private val _ocorrenciasFiltradas =
        MutableStateFlow<List<Ocorrencia>>(emptyList())

    val ocorrenciasFiltradas: StateFlow<List<Ocorrencia>> =
        _ocorrenciasFiltradas.asStateFlow()

    init {
        database.setOcorrenciaListener(this)
    }

    override fun onOcorrenciaAdded(ocorrencia: Ocorrencia) {
        _ocorrencias.value = _ocorrencias.value
            .filterNot { it.id == ocorrencia.id } + ocorrencia
    }

    override fun onOcorrenciaUpdated(ocorrencia: Ocorrencia) {
        _ocorrencias.value = _ocorrencias.value.map {
            if (it.id == ocorrencia.id) ocorrencia else it
        }
    }

    override fun onOcorrenciaRemoved(ocorrencia: Ocorrencia) {
        _ocorrencias.value = _ocorrencias.value.filterNot {
            it.id == ocorrencia.id
        }
    }

    override fun onError(exception: Exception) {
        exception.printStackTrace()
    }

    fun carregarOcorrencias() {
        // O listener já carrega os documentos e acompanha
        // automaticamente as alterações no Firestore.
    }

    override fun onCleared() {
        database.removerOcorrenciaListener()
        super.onCleared()
    }

    fun buscarFiltro(dataInicio : Date?, dataFim : Date?, localizacao : LatLng?, raioKM : Float){
        val temPeriodo = dataInicio != null && dataFim != null
        val temRaio = raioKM > 0f

        if(localizacao == null){
            return // não deixar
        }

        when {
            // 1. Período + raio
            temPeriodo && temRaio -> {
                database.buscarOcorrenciasRaioTempo(
                    dataInicio!!,
                    dataFim!!,
                    localizacao!!,
                    raioKM.toDouble(),

                    onSuccess = { resultado ->
                        _ocorrenciasFiltradas.value = resultado
                    },

                    onFailure = { erro ->
                        erro.printStackTrace()
                    }
                )
            }

            // 2. Somente período
            temPeriodo -> {
                database.buscarOcorrenciasPorPeriodo(
                    dataInicio!!,
                    dataFim!!,

                    onSuccess = { resultado ->
                        _ocorrenciasFiltradas.value = resultado
                    },

                    onFailure = { erro ->
                        erro.printStackTrace()
                    }
                )
            }

            // 3. Somente raio
            temRaio -> {
                database.buscarOcorrenciasPorRaio(
                    localizacao!!,
                    raioKM.toDouble(),

                    onSuccess = { resultado ->
                        _ocorrenciasFiltradas.value = resultado
                    },

                    onFailure = { erro ->
                        erro.printStackTrace()
                    }
                )
            }

            // 4. Nenhum filtro
            else -> {
                // Nenhum critério selecionado.
                // Posteriormente podemos atualizar o estado de erro da interface.
            }
        }
    }
}