package com.example.projetofinal.data.repository

import com.example.projetofinal.data.local.Gasto
import com.example.projetofinal.data.local.GastoDao


class GastosRepository(private val dao: GastoDao) {
    fun observarMes(cartaoId: Long, mes: Int) =
        dao.observarMes(cartaoId, mes * 100 + 1, mes * 100 + 31)

    suspend fun registrar(gasto: Gasto): Boolean = dao.registrar(gasto)
}
