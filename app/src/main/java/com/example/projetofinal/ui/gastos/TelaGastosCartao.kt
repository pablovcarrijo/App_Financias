package com.example.projetofinal.ui.gastos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusModifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.projetofinal.R
import com.example.projetofinal.data.local.Gasto
import com.example.projetofinal.util.formatarReais
import java.util.Calendar

@Composable
internal fun TelaGastosCartao(
    nome: String,
    cartaoId: Long,
    mes: Int,
    onMes: (Int) -> Unit,
    viewModel: GastosViewModel,
    onVoltar: () -> Unit,
    onNovo: () -> Unit
) {
    var mostrarRelatorio by rememberSaveable(cartaoId) { mutableStateOf(false) }
    var consulta by remember(cartaoId, mes) {
        mutableStateOf(viewModel.observarMes(cartaoId, mes))
    }
    val estado by consulta.collectAsStateWithLifecycle(ListaGastos())

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Cabecalho(nome, onVoltar)

        PrimaryTabRow(selectedTabIndex = if (mostrarRelatorio) 1 else 0) {
            Tab(
                selected = !mostrarRelatorio,
                onClick = { mostrarRelatorio = false },
                text = {
                    Text(
                        text = "Gastos",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            )
            Tab(
                selected = mostrarRelatorio,
                onClick = { mostrarRelatorio = true },
                text = {
                    Text(
                        text = "Relatório",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 1.dp, color = Color.Gray, shape = RoundedCornerShape(12.dp)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { onMes(mudarMes(mes, -1)) }, enabled = mes > 190001
            ) {
                Text("‹", fontWeight = FontWeight.Bold, fontSize = 30.sp)
            }
            Text(
                nomeDoMes(mes),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(
                onClick = { onMes(mudarMes(mes, 1)) }, enabled = mes < 210012
            ) {
                Text("›", fontWeight = FontWeight.Bold, fontSize = 30.sp)
            }
        }

        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (estado.carregando) {
                CircularProgressIndicator()
            } else {
                var totalDoMes = 0L
                for (gasto in estado.itens) {
                    totalDoMes += gasto.valorCentavos
                }

                if (mostrarRelatorio) {
                    RelatorioDoMes(estado.itens, totalDoMes)
                } else {
                    ListaDeGastos(estado.itens, totalDoMes)
                }
            }
        }

        if (!mostrarRelatorio) {
            Button(
                onClick = onNovo,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("+ Adicionar gasto")
            }
        }
    }
}

@Composable
private fun ListaDeGastos(gastos: List<Gasto>, totalDoMes: Long) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                "Gastos do mês",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 20.sp
            )
            Text(
                formatarReais(totalDoMes),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Lançamentos",
                modifier = Modifier.padding(top = 16.dp),
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (gastos.isEmpty()) {
            item {
                Text(
                    "Nenhum gasto neste mês."
                )
            }
        }

        items(gastos, key = { gasto -> gasto.id }) { gasto ->
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            gasto.descricao,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            gasto.categoria + " · " + formatarData(gasto.dia),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        formatarReais(gasto.valorCentavos),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun RelatorioDoMes(gastos: List<Gasto>, totalDoMes: Long) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Gastos por categoria",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        if (totalDoMes == 0L) {
            Text("Nenhum gasto neste mês.")
        } else {
            val totalPorCategoria = mutableMapOf<String, Long>()
            for (gasto in gastos) {
                val totalAnterior = totalPorCategoria[gasto.categoria] ?: 0L
                totalPorCategoria[gasto.categoria] = totalAnterior + gasto.valorCentavos
            }
            val categoriasOrdenadas = totalPorCategoria.entries.sortedByDescending { it.value }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val corDoCentro = MaterialTheme.colorScheme.background
                Canvas(modifier = Modifier.size(190.dp)) {
                    var inicio = -90f
                    for ((categoria, valor) in categoriasOrdenadas) {
                        // Um círculo inteiro tem 360 graus. Metade do gasto ocupa 180 graus.
                        val graus = (360.0 * valor / totalDoMes).toFloat()
                        drawArc(
                            color = coresDasCategorias[categoria] ?: Color.Gray,
                            startAngle = inicio,
                            sweepAngle = graus,
                            useCenter = true
                        )
                        inicio += graus
                    }
                    drawCircle(color = corDoCentro, radius = size.minDimension * 0.36f)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Total do mês",
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        formatarReais(totalDoMes),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            for ((categoria, valor) in categoriasOrdenadas) {
                val cor = coresDasCategorias[categoria] ?: Color.Gray
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(12.dp).background(cor, CircleShape))
                    Text(
                        categoria,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        formatarReais(valor),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun mudarMes(anoMes: Int, quantidade: Int): Int {
    val ano = anoMes / 100
    val mes = anoMes % 100
    val calendario = Calendar.getInstance()
    calendario.set(ano, mes - 1, 1)
    calendario.add(Calendar.MONTH, quantidade)
    val novoAno = calendario.get(Calendar.YEAR)
    val novoMes = calendario.get(Calendar.MONTH) + 1
    return novoAno * 100 + novoMes
}

private val meses = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

private fun nomeDoMes(anoMes: Int): String {
    val ano = anoMes / 100
    val mes = anoMes % 100
    return meses[mes - 1] + " " + ano
}

// As duas telas usam as mesmas categorias, o cabeçalho e o formato de data.
internal val coresDasCategorias = mapOf(
    "Alimentação" to Color(0xFF007254),
    "Transporte" to Color(0xFF369D9C),
    "Lazer" to Color(0xFFE8AD3A),
    "Investimentos" to Color(0xFF3980CD),
    "Outros" to Color(0xFF826B92)
)

@Composable
internal fun Cabecalho(titulo: String, onVoltar: () -> Unit, habilitado: Boolean = true) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onVoltar, modifier = Modifier.size(48.dp)) {
            Icon(
                painter = painterResource(R.drawable.arrow_back),
                contentDescription = "Voltar",
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Text(
            text = titulo,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 2,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(48.dp))
    }
}

internal fun formatarData(data: Int): String {
    val dia = (data % 100).toString().padStart(2, '0')
    val mes = (data / 100 % 100).toString().padStart(2, '0')
    val ano = data / 10000
    return "$dia/$mes/$ano"
}
