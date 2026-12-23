package com.example.atalaia.data.fb

//Não coloquei a referencia do id do usuário ou id da ocorrenica porque
// o próprio "caminho" onde vai ser salva já serve de "identificação"
// ocorrencias/{ocorrenciaId}/votos/{usuarioId}
data class FBVoto(
    var valor: Int? = null
)
