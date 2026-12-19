package com.example.atalaia.data.fb

import com.example.atalaia.domain.Ocorrencia
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class FBOcorrencia(
    var titulo: String? = null,
    var latitude: Double? = null,
    var longitude: Double? = null,
    var usuarioId: String? = null,
    var tagIds: List<String>? = null,

    @ServerTimestamp
    var dataCriacao: Date? = null,

    //votes
    var upvotes: Int = 0,
    var downvotes: Int = 0,
)

fun Ocorrencia.toFBOcorrencia(): FBOcorrencia {
    return FBOcorrencia(
        titulo = titulo,
        latitude = localizacao?.latitude,
        longitude = localizacao?.longitude,
        usuarioId = usuarioId,
        tagIds = tagIds,
        dataCriacao = dataCriacao,
        upvotes = upvotes,
        downvotes = downvotes
    )
}