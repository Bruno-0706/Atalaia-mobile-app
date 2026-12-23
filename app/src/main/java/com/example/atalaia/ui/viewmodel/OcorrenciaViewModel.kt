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

    private val _filtroAtivo = MutableStateFlow(false)
    val filtroAtivo: StateFlow<Boolean> = _filtroAtivo.asStateFlow()

    // Filtro para exibir somente as ocorrências do usuário autenticado.
    private val _somenteMinhasOcorrencias = MutableStateFlow(false)

    val somenteMinhasOcorrencias: StateFlow<Boolean> =
        _somenteMinhasOcorrencias.asStateFlow()

    private val _erroFiltro = MutableStateFlow<String?>(null)
    val erroFiltro: StateFlow<String?> = _erroFiltro.asStateFlow()

    private val _filtroCarregando = MutableStateFlow(false)
    val filtroCarregando: StateFlow<Boolean> =
        _filtroCarregando.asStateFlow()

    // Critérios atualmente aplicados.
    private var dataInicioFiltro: Date? = null
    private var dataFimFiltro: Date? = null
    private var localizacaoFiltro: LatLng? = null
    private var raioFiltro: Double = 0.0


    //estado para voto do usuario
    private val _meuVoto = MutableStateFlow<Int?>(null)
    val meuVoto: StateFlow<Int?> = _meuVoto.asStateFlow()

    //estado para verificar se uam votação está rolando
    private val _votando = MutableStateFlow(false)
    val votando : StateFlow<Boolean> = _votando.asStateFlow()

    //estado de erro
    private val _erroVoto = MutableStateFlow<String?>(null)
    val erroVoto: StateFlow<String?> = _erroVoto.asStateFlow()
    // a ocorrencia em questão
    private var ocorrenciaVotoId: String? = null

    init {
        database.setOcorrenciaListener(this)
    }

    // LISTENER DE OCORRÊNCIAS

    override fun onOcorrenciaAdded(ocorrencia: Ocorrencia) {
        _ocorrencias.value = _ocorrencias.value
            .filterNot { it.id == ocorrencia.id } + ocorrencia

        reaplicarFiltroSeAtivo()
    }

    override fun onOcorrenciaUpdated(ocorrencia: Ocorrencia) {
        _ocorrencias.value = _ocorrencias.value.map {
            if (it.id == ocorrencia.id) ocorrencia else it
        }

        reaplicarFiltroSeAtivo()
    }

    override fun onOcorrenciaRemoved(ocorrencia: Ocorrencia) {
        _ocorrencias.value = _ocorrencias.value.filterNot {
            it.id == ocorrencia.id
        }

        reaplicarFiltroSeAtivo()
    }

    override fun onError(exception: Exception) {
        exception.printStackTrace()
    }

    fun carregarOcorrencias() {
        // O listener já carrega e acompanha as alterações.
    }

    // Galera da filtragem

    fun buscarFiltro(
        dataInicio: Date?,
        dataFim: Date?,
        localizacao: LatLng?,
        raioKM: Float
    ) {
        val temInicio = dataInicio != null
        val temFim = dataFim != null

        if (temInicio != temFim) {
            rejeitarFiltro(
                "Selecione a data inicial e a data final."
            )
            return
        }

        val temPeriodo = temInicio && temFim
        val temRaio = raioKM > 0f
        val temMinhas = _somenteMinhasOcorrencias.value

        if (!temPeriodo && !temRaio && !temMinhas) {
            rejeitarFiltro(
                "Selecione um filtro de período, localização ou minhas ocorrências."
            )
            return
        }

        if (temRaio && localizacao == null) {
            rejeitarFiltro(
                "Não foi possível obter sua localização."
            )
            return
        }

        if (temPeriodo && dataInicio!!.after(dataFim)) {
            rejeitarFiltro(
                "A data inicial não pode ser posterior à data final."
            )
            return
        }

        // Guardar os critérios para reaplicar quando houver alterações.
        dataInicioFiltro = dataInicio
        dataFimFiltro = dataFim
        localizacaoFiltro = localizacao
        raioFiltro = raioKM.toDouble()

        _erroFiltro.value = null
        _filtroAtivo.value = true

        aplicarFiltro()
    }

    private fun aplicarFiltro() {
        _filtroCarregando.value = true

        val temPeriodo = dataInicioFiltro != null &&
                dataFimFiltro != null

        val temRaio = raioFiltro > 0.0

        val temMinhas = _somenteMinhasOcorrencias.value
        val usuarioId = if (temMinhas) database.usuarioAtualId() else null

        if (temMinhas && usuarioId == null) {
            _filtroCarregando.value = false
            _erroFiltro.value = "Não foi possível identificar o usuário autenticado."
            return
        }

        var latMin = 0.0
        var latMax = 0.0
        var lonMin = 0.0
        var lonMax = 0.0

        if (temRaio) {
            val centro = localizacaoFiltro!!

            val deltaLat = raioFiltro / 111.32

            val cosLatitude = cos(
                Math.toRadians(centro.latitude)
            )

            if (abs(cosLatitude) < 0.000001) {
                _filtroCarregando.value = false
                _erroFiltro.value =
                    "Não foi possível calcular os limites geográficos."
                return
            }

            val deltaLon = raioFiltro / (111.32 * cosLatitude)

            latMin = centro.latitude - deltaLat
            latMax = centro.latitude + deltaLat

            lonMin = centro.longitude - deltaLon
            lonMax = centro.longitude + deltaLon
        }

        val resultado = _ocorrencias.value.filter { ocorrencia ->

            val atendePeriodo = if (temPeriodo) {
                val data = ocorrencia.dataCriacao

                data != null &&
                        !data.before(dataInicioFiltro!!) &&
                        !data.after(dataFimFiltro!!)
            } else {
                true
            }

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

            val atendeUsuario = if (temMinhas) {
                ocorrencia.usuarioId == usuarioId
            } else {
                true
            }

            atendePeriodo && atendeRaio && atendeUsuario
        }

        _ocorrenciasFiltradas.value = resultado
        _filtroCarregando.value = false
    }

    private fun reaplicarFiltroSeAtivo() {
        if (_filtroAtivo.value) {
            aplicarFiltro()
        }
    }

    private fun rejeitarFiltro(mensagem: String) {
        _erroFiltro.value = mensagem
        _filtroCarregando.value = false
    }

    fun alternarFiltroMinhasOcorrencias() {
        val ativar = !_somenteMinhasOcorrencias.value

        if (ativar && database.usuarioAtualId() == null) {
            _erroFiltro.value =
                "É necessário estar autenticado para consultar suas ocorrências."
            return
        }

        _somenteMinhasOcorrencias.value = ativar
        _erroFiltro.value = null

        val temPeriodo = dataInicioFiltro != null && dataFimFiltro != null
        val temRaio = raioFiltro > 0.0

        _filtroAtivo.value = ativar || temPeriodo || temRaio

        if (_filtroAtivo.value) {
            aplicarFiltro()
        } else {
            _ocorrenciasFiltradas.value = emptyList()
            _filtroCarregando.value = false
        }
    }

    fun limparFiltro() {
        dataInicioFiltro = null
        dataFimFiltro = null
        localizacaoFiltro = null
        raioFiltro = 0.0

        _somenteMinhasOcorrencias.value = false

        _ocorrenciasFiltradas.value = emptyList()
        _filtroAtivo.value = false
        _erroFiltro.value = null
        _filtroCarregando.value = false
    }

    override fun onCleared() {
        database.removerOcorrenciaListener()
        super.onCleared()
    }



    // voto
    fun carregarMeuVoto(ocorrenciaId: String) {
        ocorrenciaVotoId = ocorrenciaId
        _meuVoto.value = null
        _erroVoto.value = null

        database.obterMeuVoto(
            ocorrenciaId = ocorrenciaId,
            onResult = { voto ->
                // Evita atualizar o voto de outra ocorrência selecionada.
                if (ocorrenciaVotoId == ocorrenciaId) {
                    _meuVoto.value = voto
                }
            },
            onFailure = { erro ->
                if (ocorrenciaVotoId == ocorrenciaId) {
                    _erroVoto.value = erro.message
                }
            }
        )
    }

    fun votar(ocorrenciaId: String, novoVoto: Int) {
        if (_votando.value) return

        _votando.value = true
        _erroVoto.value = null

        database.votar(
            ocorrenciaId = ocorrenciaId,
            novoVoto = novoVoto,
            onSuccess = {
                if (ocorrenciaVotoId == ocorrenciaId) {
                    // Se clicou no mesmo voto, ele foi removido.
                    // Caso contrário, o novo voto foi registrado.
                    _meuVoto.value =
                        if (_meuVoto.value == novoVoto) null
                        else novoVoto
                }

                _votando.value = false
            },
            onFailure = { erro ->
                if (ocorrenciaVotoId == ocorrenciaId) {
                    _erroVoto.value = erro.message
                }
                _votando.value = false
            }
        )
    }
    fun limparMeuVoto() {
        ocorrenciaVotoId = null
        _meuVoto.value = null
        _erroVoto.value = null
    }
}