package com.example.projetofinal.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "gastos",
    foreignKeys = [ForeignKey(
        entity = Cartao::class, parentColumns = ["id"], childColumns = ["cartaoId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["cartaoId", "dia"])]
)
data class Gasto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cartaoId: Long,
    val descricao: String,
    val categoria: String,
    val valorCentavos: Long,
    // Data civil no formato numérico AAAAMMDD, independente do fuso.
    val dia: Int
)
