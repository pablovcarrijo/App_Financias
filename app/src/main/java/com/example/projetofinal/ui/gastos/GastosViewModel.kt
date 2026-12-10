package com.example.projetofinal.ui.gastos

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.projetofinal.data.local.CartoesDatabase
import com.example.projetofinal.data.local.Gasto
import com.example.projetofinal.data.repository.GastosRepository
import com.example.projetofinal.util.converterParaCentavos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

// O formulário usa esse estado enquanto o usuário salva um gasto.
data class GravacaoGasto(
    val salvando: Boolean = false,
    val erro: String? = null,
    val concluidoDia: Int? = null
)

// A tela do cartão usa esse estado para mostrar os gastos do mês.
data class ListaGastos(
    val itens: List<Gasto> = emptyList(),
    val carregando: Boolean = true,
    val erro: String? = null
)

class GastosViewModel(app: Application) : AndroidViewModel(app) {
    private val repository: GastosRepository

    private val _gravacao = MutableStateFlow(GravacaoGasto())
    val gravacao = _gravacao.asStateFlow()

    init {
        val banco = CartoesDatabase.obter(app)
        repository = GastosRepository(banco.gastoDao())
    }

    fun observarMes(id: Long, mes: Int): Flow<ListaGastos> {
        val estadosDaLista = flow {
            val consulta = repository.observarMes(id, mes)

            // O Room envia a lista novamente quando os gastos mudam.
            consulta.collect { gastosDoBanco ->
                val estado = ListaGastos(itens = gastosDoBanco, carregando = false)
                emit(estado)
            }
        }

        return estadosDaLista.catch {
            emit(ListaGastos(carregando = false, erro = "Não foi possível carregar os gastos."))
        }
    }

    fun salvar(id: Long, valor: String, descricao: String, categoria: String, dia: Int) {
        // Evita gravar duas vezes se a pessoa tocar em Salvar de novo.
        val estadoAtual = _gravacao.value
        if (estadoAtual.salvando || estadoAtual.concluidoDia != null) {
            return
        }

        val valorEmCentavos = converterParaCentavos(valor)
        if (valorEmCentavos == null) {
            _gravacao.value = GravacaoGasto(erro = "Informe um valor positivo, como 48,90.")
            return
        }

        if (descricao.isBlank()) {
            _gravacao.value = GravacaoGasto(erro = "Informe a descrição do gasto.")
            return
        }

        if (categoria.isBlank()) {
            _gravacao.value = GravacaoGasto(erro = "Escolha uma categoria.")
            return
        }

        val novoGasto = Gasto(
            cartaoId = id,
            descricao = descricao.trim(),
            categoria = categoria,
            valorCentavos = valorEmCentavos,
            dia = dia
        )

        _gravacao.value = GravacaoGasto(salvando = true)
        viewModelScope.launch {
            try {
                val foiSalvo = repository.registrar(novoGasto)

                if (foiSalvo) {
                    _gravacao.value = GravacaoGasto(concluidoDia = dia)
                } else {
                    _gravacao.value = GravacaoGasto(erro = "Saldo insuficiente ou cartão removido.")
                }
            } catch (cancelamento: CancellationException) {
                // Se o ViewModel for encerrado, deixa a tarefa ser cancelada.
                throw cancelamento
            } catch (erro: Exception) {
                _gravacao.value = GravacaoGasto(erro = "Não foi possível salvar o gasto.")
            }
        }
    }

    fun limparMensagem() {
        if (!_gravacao.value.salvando) {
            _gravacao.value = GravacaoGasto()
        }
    }
}
