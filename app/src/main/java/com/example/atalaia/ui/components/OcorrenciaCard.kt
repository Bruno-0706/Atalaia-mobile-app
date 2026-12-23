package com.example.atalaia.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.atalaia.domain.Ocorrencia
import com.example.atalaia.domain.Tag

@Composable
fun OcorrenciaCard(
    ocorrencia: Ocorrencia,
    tags: List<Tag>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            // TÍTULO
            Text(
                text = ocorrencia.titulo,
                style = MaterialTheme.typography.titleMedium
            )

            // LOCALIZAÇÃO
            Text(
                text = ocorrencia.localizacao?.let { localizacao ->
                    "Latitude: ${localizacao.latitude}\n" +
                            "Longitude: ${localizacao.longitude}"
                } ?: "Localização não informada"
            )

            // TAGS
            ocorrencia.tagIds.forEach { tagId ->

                val tag = tags.find { it.id == tagId }

                if (tag != null) {
                    Card {
                        Text(
                            text = tag.nome,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }

            // INDICADORES DE VOTAÇÃO
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                // UPVOTES
                IndicadorVotoCard(
                    titulo = "UPvotes",
                    valor = ocorrencia.upvotes,
                    cor = Color(0xFF2E9D50),
                    icone = {
                        Icon(
                            imageVector = Icons.Default.ThumbUp,
                            contentDescription = "Upvotes",
                            tint = Color(0xFF2E9D50)
                        )
                    }
                )

                Spacer(modifier = Modifier.width(4.dp))

                // DOWNVOTES
                IndicadorVotoCard(
                    titulo = "DOWNvotes",
                    valor = ocorrencia.downvotes,
                    cor = Color(0xFFD84343),
                    icone = {
                        Icon(
                            imageVector = Icons.Default.ThumbDown,
                            contentDescription = "Downvotes",
                            tint = Color(0xFFD84343)
                        )
                    }
                )

                Spacer(modifier = Modifier.width(4.dp))

                // PONTUAÇÃO
                IndicadorVotoCard(
                    titulo = "Score",
                    valor = ocorrencia.pontuacao,
                    cor = MaterialTheme.colorScheme.primary,
                    destaque = true
                )
            }
        }
    }
}

@Composable
private fun IndicadorVotoCard(
    titulo: String,
    valor: Int,
    cor: Color,
    destaque: Boolean = false,
    icone: (@Composable () -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 8.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {

            icone?.invoke()

            Text(
                text = if (destaque && valor > 0) "+$valor" else valor.toString(),
                style = if (destaque) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.Bold,
                color = cor
            )

            Text(
                text = titulo,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}