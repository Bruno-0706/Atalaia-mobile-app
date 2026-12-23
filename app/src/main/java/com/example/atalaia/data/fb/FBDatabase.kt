package com.example.atalaia.data.fb

import com.example.atalaia.domain.Ocorrencia
import com.example.atalaia.domain.toOcorrencia
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import com.example.atalaia.domain.Tag
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Date

class FBDatabase {

    interface OcorrenciaListener {
        fun onOcorrenciaAdded(ocorrencia: Ocorrencia)
        fun onOcorrenciaUpdated(ocorrencia: Ocorrencia)
        fun onOcorrenciaRemoved(ocorrencia: Ocorrencia)
        fun onError(exception: Exception)
    }

    interface AuthListener {
        fun onUserLoaded(uid: String, user: FBUsuario)
        fun onUserSignOut()
        fun onRegisterSuccess(uid: String)
        fun onError(exception: Exception)
    }

    interface TagListener {
        fun onTagsChanged(tags: List<Tag>)
        fun onError(exception: Exception)
    }

    private val auth = Firebase.auth
    private val banco = Firebase.firestore

    private var authCallBack: AuthListener? = null
    private var ocorrenciaCallback: OcorrenciaListener? = null

    private var authListenerRegistered = false
    private var authListener: FirebaseAuth.AuthStateListener? = null

    private var ocorrenciasListReg: ListenerRegistration? = null

    private var tagCallback: TagListener? = null
    private var tagsListReg: ListenerRegistration? = null


    // --------------------------------------------------
    // AUTENTICAÇÃO
    // --------------------------------------------------

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->

        val usuarioAtual = firebaseAuth.currentUser

        if (usuarioAtual == null) {
            authCallBack?.onUserSignOut()
            return@AuthStateListener
        }

        banco.collection("usuarios")
            .document(usuarioAtual.uid)
            .get()
            .addOnSuccessListener { documento ->

                // Evita utilizar um resultado de uma sessão anterior.
                if (auth.currentUser?.uid != usuarioAtual.uid) {
                    return@addOnSuccessListener
                }

                val usuario = documento.toObject(FBUsuario::class.java)

                if (usuario != null) {
                    authCallBack?.onUserLoaded(usuarioAtual.uid, usuario)
                } else {
                    authCallBack?.onError(
                        Exception("Perfil do usuário não encontrado.")
                    )
                }
            }
            .addOnFailureListener { erro ->
                authCallBack?.onError(erro)
            }
    }

    fun setAuthListener(listener: AuthListener?) {
        authCallBack = listener

        if (listener != null && !authListenerRegistered) {
            auth.addAuthStateListener(authStateListener)
            authListenerRegistered = true
        }
    }

    fun removerAuthListener() {
        if (authListenerRegistered) {
            auth.removeAuthStateListener(authStateListener)
            authListenerRegistered = false
        }

        authCallBack = null
    }

    // --------------------------------------------------
    // OCORRÊNCIAS
    // --------------------------------------------------

    fun setOcorrenciaListener(listener: OcorrenciaListener?) {
        ocorrenciaCallback = listener

        if (listener != null && ocorrenciasListReg == null) {
            observarOcorrencias()
        } else if (listener == null) {
            removerOcorrenciaListener()
        }
    }

    private fun observarOcorrencias() {

        ocorrenciasListReg = banco.collection("ocorrencias")
            .addSnapshotListener { snapshots, erro ->

                if (erro != null) {
                    ocorrenciaCallback?.onError(erro)
                    return@addSnapshotListener
                }

                snapshots?.documentChanges?.forEach { change ->

                    val ocorrencia = change.document
                        .toObject(FBOcorrencia::class.java)
                        .toOcorrencia(change.document.id)

                    when (change.type) {
                        DocumentChange.Type.ADDED ->
                            ocorrenciaCallback?.onOcorrenciaAdded(ocorrencia)

                        DocumentChange.Type.MODIFIED ->
                            ocorrenciaCallback?.onOcorrenciaUpdated(ocorrencia)

                        DocumentChange.Type.REMOVED ->
                            ocorrenciaCallback?.onOcorrenciaRemoved(ocorrencia)
                    }
                }
            }
    }

    fun removerOcorrenciaListener() {
        ocorrenciasListReg?.remove()
        ocorrenciasListReg = null
        ocorrenciaCallback = null
    }

    // --------------------------------------------------
    // USUÁRIO
    // --------------------------------------------------

    fun usuarioAtualId(): String? {
        return auth.currentUser?.uid
    }

    fun register(nome: String, email: String, senha: String) {

        auth.createUserWithEmailAndPassword(email.trim(), senha)
            .addOnSuccessListener { resultado ->

                val uid = resultado.user?.uid

                if (uid == null) {
                    authCallBack?.onError(
                        Exception("Não foi possível obter o UID do usuário.")
                    )
                    return@addOnSuccessListener
                }

                val usuario = FBUsuario(
                    nome = nome.trim(),
                    email = email.trim()
                )

                banco.collection("usuarios")
                    .document(uid)
                    .set(usuario)
                    .addOnSuccessListener {
                        authCallBack?.onRegisterSuccess(uid)
                    }
                    .addOnFailureListener { erro ->
                        authCallBack?.onError(erro)
                    }
            }
            .addOnFailureListener { erro ->
                authCallBack?.onError(erro)
            }
    }

    fun login(email: String, senha: String) {
        auth.signInWithEmailAndPassword(email.trim(), senha)
            .addOnFailureListener { erro ->
                authCallBack?.onError(erro)
            }
    }

    fun logout() {
        auth.signOut()
    }

    // CRUD DE OCORRÊNCIAS
    fun adicionarOcorrencia(
        ocorrencia: Ocorrencia,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {

        val novaOcorrencia = ocorrencia.toFBOcorrencia()

        banco.collection("ocorrencias")
            .document(ocorrencia.id)
            .set(novaOcorrencia)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { erro ->
                onFailure(erro)
            }
    }

    fun atualizarOcorrencia(
        ocorrencia: Ocorrencia,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {

        val ocorrenciaAtualizada = ocorrencia.toFBOcorrencia()

        banco.collection("ocorrencias")
            .document(ocorrencia.id)
            .set(ocorrenciaAtualizada)
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { erro ->
                onFailure(erro)
            }
    }

    fun removerOcorrencia(
        id: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {

        banco.collection("ocorrencias")
            .document(id)
            .delete()
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { erro ->
                onFailure(erro)
            }
    }

    fun buscarOcorrenciasPorPeriodo(
        dataInicial : Date,
        dataFinal : Date,
        onSuccess: (List<Ocorrencia>) -> Unit,
        onFailure: (Exception) -> Unit
    ){
        var referencia = banco.collection("ocorrencias")

        var consulta = referencia.whereGreaterThanOrEqualTo("dataCriacao", dataInicial)
        consulta = consulta.whereLessThanOrEqualTo("dataCriacao", dataFinal)

        consulta.get()
            .addOnSuccessListener { resultado ->
                val ocorrencias = mutableListOf<Ocorrencia>()

                resultado.documents.forEach{ documento ->
                    val fbOcorrencia = documento.toObject(FBOcorrencia::class.java)
                    val ocorrencia = fbOcorrencia?.toOcorrencia(documento.id)

                    if (ocorrencia != null) {
                        ocorrencias.add(ocorrencia)
                    }
                }
                onSuccess(ocorrencias)
            }
            .addOnFailureListener { erro -> onFailure(erro)}
    }

    fun buscarOcorrenciasPorRaio(
        localizacaoUsuario: LatLng,
        raioKm: Double,
        onSuccess: (List<Ocorrencia>) -> Unit,
        onFailure: (Exception) -> Unit
    ){
        var deltaLat = raioKm / 111.32
        val latMin = localizacaoUsuario.latitude - deltaLat
        val latMax = localizacaoUsuario.latitude + deltaLat

        var deltaLgn = raioKm / (111.32 * Math.cos(Math.toRadians(localizacaoUsuario.latitude)))
        val lgnMin = localizacaoUsuario.longitude - deltaLgn
        val lgnMax = localizacaoUsuario.longitude + deltaLgn

        var referencia = banco.collection("ocorrencias")
        var consulta = referencia.whereLessThanOrEqualTo("latitude", latMax)
        consulta = consulta.whereGreaterThanOrEqualTo("latitude", latMin)

        consulta = consulta.whereGreaterThanOrEqualTo("longitude", lgnMin)
        consulta = consulta.whereLessThanOrEqualTo("longitude", lgnMax)

        consulta.get()
            .addOnSuccessListener { resultado ->
                val ocorrencias = mutableListOf<Ocorrencia>()

                resultado.documents.forEach{ documento ->
                    val fbOcorrencia = documento.toObject(FBOcorrencia::class.java)
                    val ocorrencia = fbOcorrencia?.toOcorrencia(documento.id)

                    if (ocorrencia != null) {
                        ocorrencias.add(ocorrencia)
                    }
                }
                onSuccess(ocorrencias)
            }
            .addOnFailureListener {erro -> onFailure(erro)}
    }

    fun buscarOcorrenciasRaioTempo(
        dataInicial: Date,
        dataFinal: Date,
        localizacaoUsuario: LatLng,
        raioKm: Double,
        onSuccess: (List<Ocorrencia>) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        // 1. Calculando os limites geográficos
        val deltaLat = raioKm / 111.32

        val deltaLon = raioKm / (
                111.32 * Math.cos(Math.toRadians(localizacaoUsuario.latitude))
                )

        val latMin = localizacaoUsuario.latitude - deltaLat
        val latMax = localizacaoUsuario.latitude + deltaLat

        val lonMin = localizacaoUsuario.longitude - deltaLon
        val lonMax = localizacaoUsuario.longitude + deltaLon

        // 2. Construindo a consulta
        val referencia = banco.collection("ocorrencias")

        // Filtro temporal
        var consulta = referencia.whereGreaterThanOrEqualTo(
            "dataCriacao", dataInicial
        )

        consulta = consulta.whereLessThanOrEqualTo(
            "dataCriacao", dataFinal
        )

        // Filtro espacial: latitude
        consulta = consulta.whereGreaterThanOrEqualTo(
            "latitude", latMin
        )

        consulta = consulta.whereLessThanOrEqualTo(
            "latitude", latMax
        )

        // Filtro espacial: longitude
        consulta = consulta.whereGreaterThanOrEqualTo(
            "longitude", lonMin
        )

        consulta = consulta.whereLessThanOrEqualTo(
            "longitude", lonMax
        )

        // 3. Executando a consulta
        consulta.get()
            .addOnSuccessListener { resultado ->
                val ocorrencias = mutableListOf<Ocorrencia>()

                resultado.documents.forEach { documento ->
                    val fbOcorrencia = documento.toObject(FBOcorrencia::class.java)
                    val ocorrencia = fbOcorrencia?.toOcorrencia(documento.id)

                    if (ocorrencia != null) {
                        ocorrencias.add(ocorrencia)
                    }
                }

                onSuccess(ocorrencias)
            }
            .addOnFailureListener { erro ->
                onFailure(erro)
            }
    }

    // TAGS
    fun setTagListener(listener: TagListener?) {
        tagCallback = listener

        if (listener != null && tagsListReg == null) {
            observarTags()
        } else if (listener == null) {
            removerTagListener()
        }
    }

    private fun observarTags() {

        tagsListReg = banco.collection("tags")
            .addSnapshotListener { snapshots, erro ->

                if (erro != null) {
                    tagCallback?.onError(erro)
                    return@addSnapshotListener
                }

                val tags = snapshots?.documents
                    ?.mapNotNull { documento ->
                        documento.toObject(FBTag::class.java)
                            ?.takeIf { !it.nome.isNullOrBlank() }
                            ?.toTag(documento.id)
                    }
                    ?.sortedBy { it.nome.lowercase() }
                    ?: emptyList()

                tagCallback?.onTagsChanged(tags)
            }
    }

    fun removerTagListener() {
        tagsListReg?.remove()
        tagsListReg = null
        tagCallback = null
    }

    // LIMPEZA GERAL
    fun cleanup() {
        removerAuthListener()
        removerOcorrenciaListener()
        removerTagListener()
    }


    // --------------------------------------------------
    // VOTAÇÃO DE OCORRÊNCIAS
    // --------------------------------------------------

    fun obterMeuVoto(ocorrenciaId: String, onResult: (Int?) -> Unit, onFailure: (Exception) -> Unit){
        val usuarioId = usuarioAtualId()
        if (usuarioId == null) {
            onFailure(Exception("Usuário não autenticado"))
            return
        }

        banco.collection("ocorrencias")
            .document(ocorrenciaId)
            .collection("votos")
            .document(usuarioId)
            .get()
            .addOnSuccessListener {
                documento ->
                val valor = documento.getLong("valor")?.toInt()
                onResult(valor)
            }
            .addOnFailureListener { erro -> onFailure(erro) }
    }

    fun votar(
        ocorrenciaId: String,
        novoVoto: Int,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        // Valida o tipo de voto
        if (novoVoto != 1 && novoVoto != -1) {
            onFailure(Exception("Tipo de voto inválido"))
            return
        }

        // Obtém o usuário autenticado
        val usuarioId = usuarioAtualId()
        if (usuarioId == null) {
            onFailure(Exception("Usuário não autenticado"))
            return
        }
        // Referências aos documentos
        val ocorrenciaRef = banco.collection("ocorrencias")
            .document(ocorrenciaId)
        val votoRef = ocorrenciaRef
            .collection("votos")
            .document(usuarioId)

        //TRANSAÇÃO PRA SER ATÔMICO!!!!!!!!!!!
        // não sei se transações aqui são como a do postgres e trazem uma certa proteção contra concorrenicas...
        banco.runTransaction { transacao ->
            // Primeiro, realiza as leituras
            val ocorrenciaDoc = transacao.get(ocorrenciaRef)
            val votoDoc = transacao.get(votoRef)
            if (!ocorrenciaDoc.exists()) {
                throw Exception("Ocorrência não encontrada")
            }
            // Recupera os contadores atuais
            var upvotes = ocorrenciaDoc.getLong("upvotes")?.toInt() ?: 0
            var downvotes = ocorrenciaDoc.getLong("downvotes")?.toInt() ?: 0
            // Recupera o voto anterior
            val votoAnterior = votoDoc.getLong("valor")?.toInt()
            // Calcula o novo estado
            when (votoAnterior) {
                novoVoto -> {
                    // Mesmo voto: remove
                    if (novoVoto == 1) upvotes--
                    else downvotes--
                    transacao.delete(votoRef)
                }
                else -> {
                    // Se havia voto anterior, desfaz seu efeito
                    when (votoAnterior) {
                        1 -> upvotes--
                        -1 -> downvotes--
                    }
                    // Aplica o novo voto
                    if (novoVoto == 1) upvotes++
                    else downvotes++
                    transacao.set(
                        votoRef,
                        FBVoto(valor = novoVoto)
                    )
                }
            }
            // Atualiza os contadores da ocorrência
            transacao.update(
                ocorrenciaRef,
                mapOf(
                    "upvotes" to upvotes,
                    "downvotes" to downvotes
                )
            )
        }.addOnSuccessListener {
            onSuccess()
        }.addOnFailureListener { erro ->
            onFailure(erro)
        }
    }
}