package ru.ytkab0bp.slicebeam.iroh

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "printers")
data class PrinterEntity(
    @PrimaryKey val publicKey: String,
    val name: String
)

@Dao
interface PrinterDao {
    @Query("SELECT * FROM printers")
    suspend fun getAllPrinters(): List<PrinterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrinter(printer: PrinterEntity)

    @Query("DELETE FROM printers WHERE publicKey = :pubKey")
    suspend fun deletePrinter(pubKey: String)
}
