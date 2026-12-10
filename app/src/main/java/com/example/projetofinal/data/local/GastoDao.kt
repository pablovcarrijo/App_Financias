package com.example.projetofinal.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class GastoDao {
    @Query("""SELECT * FROM gastos WHERE cartaoId = :cartaoId
        AND dia BETWEEN :inicio AND :fim ORDER BY dia DESC, id DESC""")
    abstract fun observarMes(cartaoId: Long, inicio: Int, fim: Int): Flow<List<Gasto>>

    @Query("""UPDATE cartoes SET saldoDisponivelCentavos = saldoDisponivelCentavos - :valor
        WHERE id = :cartaoId AND saldoDisponivelCentavos >= :valor""")
    protected abstract suspend fun descontar(cartaoId: Long, valor: Long): Int

    @Insert
    protected abstract suspend fun inserir(gasto: Gasto)

    @Transaction
    open suspend fun registrar(gasto: Gasto): Boolean {
        require(gasto.valorCentavos > 0 && gasto.descricao.isNotBlank())
        if (descontar(gasto.cartaoId, gasto.valorCentavos) != 1) return false
        inserir(gasto)
        return true
    }
}
