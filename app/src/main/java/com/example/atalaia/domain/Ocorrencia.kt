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
    val dataCriacao: Date? = null
)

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
        dataCriacao = dataCriacao
    )
}