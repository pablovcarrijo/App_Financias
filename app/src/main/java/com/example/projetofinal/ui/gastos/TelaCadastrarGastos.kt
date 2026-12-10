package com.example.projetofinal.ui.gastos

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Calendar
import androidx.compose.ui.graphics.Color

@Composable
internal fun TelaNovoGasto(
    nome: String,
    mesInicial: Int,
    gravacao: GravacaoGasto,
    onVoltar: () -> Unit,
    onSalvar: (String, String, String, Int) -> Unit
) {
    var valor by rememberSaveable { mutableStateOf("") }
    var descricao by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf("") }
    var data by rememberSaveable {
        val dataDeHoje = hoje()
        val mesmoMes = dataDeHoje / 100 == mesInicial
        val dataInicial = if (mesmoMes) dataDeHoje else mesInicial * 100 + 1
        mutableStateOf(dataInicial)
    }

    val podeEditar = !gravacao.salvando && gravacao.concluidoDia == null

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(16.dp)) {
        Cabecalho("Novo gasto", onVoltar, podeEditar)
        Text(
            nome,
            modifier = Modifier.padding(top = 16.dp, bottom = 10.dp),
            color = MaterialTheme.colorScheme.primary
        )

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = valor,
                onValueChange = { valor = it.take(30) },
                label = { Text("Valor") },
                prefix = { Text("R$ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                enabled = podeEditar,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = descricao,
                onValueChange = { descricao = it.take(160) },
                label = { Text("Descrição") },
                singleLine = true,
                enabled = podeEditar,
                modifier = Modifier.fillMaxWidth()
            )

            CampoCategoria(categoria, podeEditar, onEscolher = { categoria = it })
            CampoData(data, podeEditar, onEscolher = { data = it })
        }

        Button(
            onClick = { onSalvar(valor, descricao, categoria, data) },
            enabled = podeEditar,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(if (gravacao.salvando) "Salvando…" else "Salvar gasto")
        }
    }
}

@Composable
private fun CampoCategoria(categoria: String, habilitado: Boolean, onEscolher: (String) -> Unit) {
    var menuAberto by remember { mutableStateOf(false) }

    Text(
        "Categoria",
        color = MaterialTheme.colorScheme.primary
    )
    Box {
        OutlinedButton(
            onClick = { menuAberto = true },
            enabled = habilitado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (categoria.isEmpty()) "Escolha a categoria" else categoria,
                color = MaterialTheme.colorScheme.primary
            )
        }
        DropdownMenu(
            expanded = menuAberto,
            onDismissRequest = { menuAberto = false },
            containerColor = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(12.dp)
        ) {
            for (nome in coresDasCategorias.keys) {
                val selecionada = nome == categoria

                DropdownMenuItem(
                    modifier = Modifier.background(
                        if (selecionada) Color.White.copy(alpha = 0.15f)
                        else Color.Transparent
                    ),
                    text = {
                        Text(nome, color = Color.White)
                    },
                    trailingIcon = {
                        if (selecionada) {
                            Text("✓", color = Color.White)
                        }
                    },
                    onClick = {
                        onEscolher(nome)
                        menuAberto = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CampoData(data: Int, habilitado: Boolean, onEscolher: (Int) -> Unit) {
    val contexto = LocalContext.current
    val ano = data / 10000
    val mes = data / 100 % 100
    val dia = data % 100

    Text(
        "Data",
        color = MaterialTheme.colorScheme.primary
    )
    OutlinedButton(
        onClick = {
            // No calendário do Android, janeiro vale 0. No banco, janeiro vale 1.
            val calendario = DatePickerDialog(
                contexto,
                { _, anoEscolhido, mesEscolhido, diaEscolhido ->
                    val dataEscolhida = anoEscolhido * 10000 + (mesEscolhido + 1) * 100 + diaEscolhido
                    onEscolher(dataEscolhida)
                },
                ano, mes - 1, dia
            )
            calendario.show()
        },
        enabled = habilitado,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(formatarData(data), color = MaterialTheme.colorScheme.primary)
    }
}

// O banco usa números para as datas. Por exemplo, 20261205 representa 05/12/2026.
internal fun hoje(): Int {
    val calendario = Calendar.getInstance()
    val ano = calendario.get(Calendar.YEAR)
    val mes = calendario.get(Calendar.MONTH) + 1
    val dia = calendario.get(Calendar.DAY_OF_MONTH)
    return ano * 10000 + mes * 100 + dia
}
