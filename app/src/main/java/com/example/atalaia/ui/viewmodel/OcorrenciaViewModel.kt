package com.example.atalaia.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.atalaia.data.fb.FBDatabase
import com.example.atalaia.domain.Ocorrencia
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Date
import kotlin.math.abs
import kotlin.math.cos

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

    private val _filtroCarregando = MutableStateFlow(false)
    val filtroCarregando: StateFlow<Boolean> =
        _filtroCarregando.asStateFlow()

    private val _erroFiltro = MutableStateFlow<String?>(null)
    val erroFiltro: StateFlow<String?> =
        _erroFiltro.asStateFlow()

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
        // O listener já carrega e acompanha as alterações.
    }

    fun buscarFiltro(
        dataInicio: Date?,
        dataFim: Date?,
        localizacao: LatLng?,
        raioKM: Float
    ) {

        val temInicio = dataInicio != null
        val temFim = dataFim != null

        if (temInicio != temFim) {
            rejeitarFiltro("Selecione a data inicial e a data final.")
            return
        }

        val temPeriodo = temInicio && temFim
        val temRaio = raioKM > 0f

        if (!temPeriodo && !temRaio) {
            rejeitarFiltro(
                "Selecione um período ou defina um raio maior que zero."
            )
            return
        }

        if (temRaio && localizacao == null) {
            rejeitarFiltro(
                "Não foi possível obter sua localização para aplicar o filtro."
            )
            return
        }

        if (temPeriodo && dataInicio!!.after(dataFim)) {
            rejeitarFiltro(
                "A data inicial não pode ser posterior à data final."
            )
            return
        }

        _erroFiltro.value = null
        _filtroCarregando.value = true
        _ocorrenciasFiltradas.value = emptyList()

        // Limites geográficos do retângulo.
        var latMin = 0.0
        var latMax = 0.0
        var lonMin = 0.0
        var lonMax = 0.0

        if (temRaio) {
            val centro = localizacao!!

            val deltaLat = raioKM.toDouble() / 111.32

            val cosLatitude = cos(
                Math.toRadians(centro.latitude)
            )

            if (abs(cosLatitude) < 0.000001) {
                rejeitarFiltro(
                    "Não foi possível calcular os limites geográficos."
                )
                return
            }

            val deltaLon = raioKM.toDouble() /
                    (111.32 * cosLatitude)

            latMin = centro.latitude - deltaLat
            latMax = centro.latitude + deltaLat

            lonMin = centro.longitude - deltaLon
            lonMax = centro.longitude + deltaLon
        }

        val resultado = _ocorrencias.value.filter { ocorrencia ->

            // Verificação do período.
            val atendePeriodo = if (temPeriodo) {
                val data = ocorrencia.dataCriacao

                data != null &&
                        !data.before(dataInicio!!) &&
                        !data.after(dataFim!!)
            } else {
                true
            }

            // Verificação da localização dentro do retângulo.
            val atendeRaio = if (temRaio) {
                val posicao = ocorrencia.localizacao

                posicao != null &&
                        posicao.latitude >= latMin &&
                        posicao.latitude <= latMax &&
                        posicao.longitude >= lonMin &&
                        posicao.longitude <= lonMax
            } else {
                true
            }

            atendePeriodo && atendeRaio
        }

        _ocorrenciasFiltradas.value = resultado
        _filtroCarregando.value = false
    }

    private fun rejeitarFiltro(mensagem: String) {
        _ocorrenciasFiltradas.value = emptyList()
        _filtroCarregando.value = false
        _erroFiltro.value = mensagem
    }

    override fun onCleared() {
        database.removerOcorrenciaListener()
        super.onCleared()
    }
}