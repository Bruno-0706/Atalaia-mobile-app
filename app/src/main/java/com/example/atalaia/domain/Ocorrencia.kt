package com.example.atalaia.domain

import com.example.atalaia.data.fb.FBOcorrencia
import com.google.android.gms.maps.model.LatLng
import java.util.Date

data class Ocorrencia(
    val id: String,
    val titulo: String,
    val localizacao: LatLng?,
    val usuarioId: String,
    val tagIds: List<String>,
    val dataCriacao: Date? = null,

    //upvote e downvote
    val upvotes: Int = 0,
    val downvotes: Int = 0
) {
    val pontuacao: Int get() = (upvotes - downvotes)
}

fun FBOcorrencia.toOcorrencia(id: String): Ocorrencia {
    return Ocorrencia(
        id = id,
        titulo = titulo ?: "",
        localizacao = if (latitude != null && longitude != null) {
            LatLng(latitude!!, longitude!!)
        } else {
            null
        },
        usuarioId = usuarioId ?: "",
        tagIds = tagIds ?: emptyList(),
        dataCriacao = dataCriacao,
        upvotes = upvotes,
        downvotes = downvotes
    )
}