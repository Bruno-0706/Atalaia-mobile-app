package com.example.atalaia.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.atalaia.domain.Ocorrencia
import androidx.compose.material3.ExperimentalMaterial3Api


@OptIn(ExperimentalMaterial3Api::class) //usando API experimental!!! ver se tem algo mais concreto que pode ser usado.
@Composable
fun OcorrenciaInfoSheet(
    // PARÂMETRO: ocorrência selecionada no mapa
    ocorrencia: Ocorrencia,
    // PARÂMETRO: nomes das tags correspondentes à ocorrência
    nomesTags: List<String>,
    // PARÂMETRO: voto atual do usuário (1, -1 ou null)
    meuVoto: Int?,
    votando: Boolean,
    erroVoto: String?,
    // PARÂMETRO: ação executada ao fechar a folha
    onDismiss: () -> Unit,
    // PARÂMETRO: ação executada ao clicar em UPvote
    onUpvote: () -> Unit,
    // PARÂMETRO: ação executada ao clicar em DOWNvote
    onDownvote: () -> Unit

) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),

            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // CABEÇALHO
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ocorrencia.titulo,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar informações"
                    )
                }
            }
            // TAGS
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Categorias",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier.horizontalScroll(
                        rememberScrollState()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    nomesTags.forEach { tag ->
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(text = tag)
                            }
                        )
                    }
                }
            }
            // INDICADORES DE VOTAÇÃO
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Avaliação da comunidade",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IndicadorVoto(
                        titulo = "UPvotes",
                        valor = ocorrencia.upvotes,
                        cor = Color(0xFF2E9D50)
                    )
                    IndicadorVoto(
                        titulo = "DOWNvotes",
                        valor = ocorrencia.downvotes,
                        cor = Color(0xFFD84343)
                    )
                    IndicadorVoto(
                        titulo = "Pontuação",
                        valor = ocorrencia.pontuacao,
                        cor = MaterialTheme.colorScheme.primary
                    )
                }
            }
            // BOTÕES DE INTERAÇÃO
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Qual sua avaliação?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // UPVOTE
                    Button(
                        onClick = onUpvote,
                        enabled = !votando,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor =
                                if (meuVoto == 1)
                                    Color(0xFF2E9D50)
                                else
                                    MaterialTheme.colorScheme.surfaceVariant,
                            contentColor =
                                if (meuVoto == 1)
                                    Color.White
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbUp,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirmar")
                    }
                    // DOWNVOTE
                    Button(
                        onClick = onDownvote,
                        enabled = !votando,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor =
                                if (meuVoto == -1)
                                    Color(0xFFD84343)
                                else
                                    MaterialTheme.colorScheme.surfaceVariant,
                            contentColor =
                                if (meuVoto == -1)
                                    Color.White
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.ThumbDown,
                            contentDescription = null
                        )

                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Contestar")
                    }
                }
                // NOVO: indicação de votação em andamento
                if (votando) {
                    Text(
                        text = "Registrando avaliação...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // NOVO: exibição de erro
                erroVoto?.let { erro ->
                    Text(
                        text = erro,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}


// COMPONENTE AUXILIAR: indicador individual
@Composable
private fun IndicadorVoto(
    titulo: String,
    valor: Int,
    cor: Color
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 12.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valor.toString(),
                style = MaterialTheme.typography.headlineSmall,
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