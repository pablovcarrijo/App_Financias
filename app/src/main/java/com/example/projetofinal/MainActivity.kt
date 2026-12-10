package com.example.projetofinal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.projetofinal.ui.cartoes.CartoesViewModel
import com.example.projetofinal.ui.cartoes.TelaCadastrarCartao
import com.example.projetofinal.ui.cartoes.TelaMeusCartoes
import com.example.projetofinal.ui.gastos.GastosViewModel
import com.example.projetofinal.ui.gastos.TelaGastosCartao
import com.example.projetofinal.ui.gastos.TelaNovoGasto
import com.example.projetofinal.ui.gastos.hoje
import com.example.projetofinal.ui.theme.ProjetoFinalTheme
import kotlinx.serialization.Serializable

//serializable salva e restaura as rotas
//data object porque não preciso passar dados para rota
@Serializable
private data object MeusCartoes : NavKey

@Serializable
private data object CadastrarCartao : NavKey

@Serializable
private data class AreaCartao(val id: Long) : NavKey

@Serializable
private data class NovoGasto(val id: Long) : NavKey

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ProjetoFinalTheme() {
                val gastosVM: GastosViewModel = viewModel()

                // Uma única instância, compartilhada pelas duas telas.
                val viewModel: CartoesViewModel = viewModel()
                val estado by viewModel.uiState.collectAsStateWithLifecycle()

                //a primeira tela da pilha é MeusCartoes.
                val backStack = rememberNavBackStack(MeusCartoes)

                val gravacao by gastosVM.gravacao.collectAsStateWithLifecycle()
                var mes by rememberSaveable { mutableIntStateOf(hoje() / 100) }
                LaunchedEffect(gravacao.concluidoDia) {
                    val dia = gravacao.concluidoDia ?: return@LaunchedEffect
                    if (backStack.lastOrNull() is NovoGasto) {
                        mes = dia / 100
                        backStack.removeLastOrNull()
                    }
                    gastosVM.limparMensagem()
                }

                //quando a chave muda volta para MeusCartoes
                LaunchedEffect(estado.cadastroConcluido) {
                    if (estado.cadastroConcluido) {
                        if (backStack.lastOrNull() == CadastrarCartao) {
                            backStack.removeLastOrNull()
                        }

                        //muda cadastrando para falso novamente
                        viewModel.consumirCadastroConcluido()
                    }
                }

                NavDisplay(
                    backStack = backStack,

                    //volta apenas se tiver para onde voltar e
                    //não estiver no processo de salvar
                    onBack = {
                        if (!estado.salvando && !gravacao.salvando && backStack.size > 1) {
                            backStack.removeLastOrNull()
                        }
                    },

                    // Associa cada rota ao Composable correspondente.
                    entryProvider = { rota ->
                        when (rota) {
                            MeusCartoes -> NavEntry(rota) {
                                TelaMeusCartoes(
                                    estado = estado,
                                    onTentarNovamente = viewModel::observarCartoes,
                                    onRemover = viewModel::removerCartao,
                                    onAbrir = { cartao ->
                                        if (backStack.lastOrNull() == MeusCartoes) {
                                            mes = hoje() / 100
                                            backStack.add(AreaCartao(cartao.id))
                                        }
                                    },
                                    onCadastrar = {
                                        if (
                                            estado.podeCadastrar &&
                                            !estado.salvando &&
                                            estado.removendoId == null &&
                                            backStack.lastOrNull() == MeusCartoes
                                        ) {
                                            viewModel.iniciarCadastro()
                                            backStack.add(CadastrarCartao)
                                        }
                                    },
                                    onEditar = { cartao ->
                                        if (
                                            !estado.salvando &&
                                            estado.removendoId == null &&
                                            backStack.lastOrNull() == MeusCartoes
                                        ) {
                                            viewModel.iniciarEdicao(cartao)
                                            backStack.add(CadastrarCartao)
                                        }
                                    }
                                )
                            }

                            CadastrarCartao -> NavEntry(rota) {
                                TelaCadastrarCartao(
                                    estado = estado,
                                    onNomeChange = viewModel::alterarNome,
                                    onBancoChange = viewModel::alterarBanco,
                                    onLimiteChange = viewModel::alterarLimite,
                                    onCadastrar = viewModel::cadastrar,

                                    // Trata a seta de voltar da própria tela.
                                    onVoltar = {
                                        if (
                                            !estado.salvando &&
                                            backStack.lastOrNull() == CadastrarCartao
                                        ) {
                                            backStack.removeLastOrNull()
                                        }
                                    }
                                )
                            }

                            is AreaCartao -> NavEntry(rota) {
                                val cartao = estado.cartoes.find { it.id == rota.id }
                                TelaGastosCartao(
                                    nome = cartao?.nome ?: "Cartão",
                                    cartaoId = rota.id,
                                    mes = mes,
                                    onMes = { mes = it },
                                    viewModel = gastosVM,
                                    onVoltar = { if (backStack.lastOrNull() == rota) backStack.removeLastOrNull() },
                                    onNovo = {
                                        if (cartao != null && backStack.lastOrNull() == rota) {
                                            gastosVM.limparMensagem()
                                            backStack.add(NovoGasto(rota.id))
                                        }
                                    }
                                )
                            }
                            is NovoGasto -> NavEntry(rota) {
                                TelaNovoGasto(
                                    nome = estado.cartoes.find { it.id == rota.id }?.nome
                                        ?: "Cartão",
                                    gravacao = gravacao,
                                    mesInicial = mes,
                                    onVoltar = {
                                        if (!gravacao.salvando && backStack.lastOrNull() == rota) backStack.removeLastOrNull()
                                    },
                                    onSalvar = { valor, descricao, categoria, dia ->
                                        gastosVM.salvar(rota.id, valor, descricao, categoria, dia)
                                    }
                                )
                            }

                            else -> error("Rota desconhecida: $rota")
                        }
                    }
                )

                // Bloqueia o retorno enquanto o cartão ou o gasto está sendo salvo.
                BackHandler(enabled = estado.salvando || gravacao.salvando) {
                    // Aguarda a gravação terminar.
                }
            }
        }
    }
}