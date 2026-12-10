package com.example.projetofinal.data.local


import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Cartao::class, Gasto::class], version = 3, exportSchema = false)
abstract class CartoesDatabase : RoomDatabase() {
    abstract fun cartaoDao(): CartaoDao
    abstract fun gastoDao(): GastoDao

    companion object {
        //volatile garante que quando uma thread atribuir o banco à variável,
        //outras consigam enxergar essa atualização
        @Volatile private var instancia: CartoesDatabase? = null

        // Executada somente ao atualizar um banco da versão 1 para a 2.
        // Cartões existentes recebem o limite como saldo inicial.
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cartoes ADD COLUMN saldoDisponivelCentavos INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE cartoes SET saldoDisponivelCentavos = limiteCentavos")
            }
        }

        // A versão 3 passa a guardar os gastos de cada cartão.
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS gastos (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    cartaoId INTEGER NOT NULL,
                    descricao TEXT NOT NULL,
                    categoria TEXT NOT NULL,
                    valorCentavos INTEGER NOT NULL,
                    dia INTEGER NOT NULL,
                    FOREIGN KEY(cartaoId) REFERENCES cartoes(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_gastos_cartaoId_dia ON gastos(cartaoId, dia)")
            }
        }

        //caso já houver uma instância utiliza ela, caso não, cria outra
        fun obter(context: Context): CartoesDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                CartoesDatabase::class.java,
                "cartoes.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { instancia = it }
        }
    }
}
