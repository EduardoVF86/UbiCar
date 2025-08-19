package com.eduvf.ubicar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
// si se usa MIGRATION_4_5
// import androidx.room.migration.Migration
// import androidx.sqlite.db.SupportSQLiteDatabase
// importar VehiclePhotoEntity y VehiclePhotoDao si están en otro subpaquete
// import com.eduvf.ubicar.data.local.photo.VehiclePhotoEntity
// import com.eduvf.ubicar.data.local.photo.VehiclePhotoDao

@Database(
    entities = [
        VehicleEntity::class,
        NotificationEntity::class,
        VehiclePhotoEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun vehicleDao(): VehicleDao
    abstract fun notificationDao(): NotificationDao
    abstract fun vehiclePhotoDao(): VehiclePhotoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Definición de MIGRATION_4_5 comentada
        // para cuando quiera implementarla, pero NO lo añado a .addMigrations() ahora
        // para que .fallbackToDestructiveMigration() actúe.
        /*
        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    // SQL para crear la tabla vehicle_photos
                )
                db.execSQL(
                    // SQL para crear el índice en vehicle_photos
                )
            }
        }
        */

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ubicar_database"
                )
                    // Para forzar la migración destructiva para este salto de versión,
                    // asegúrarse de que NO haya una migración explícita para el salto (ej. 4 a 5)
                    // en .addMigrations(). Si no hay una migración para el salto de versión actual
                    // Y .fallbackToDestructiveMigration() está presente, entonces se usará la destructiva.
                    // Si tengo otras migraciones para saltos de versión anteriores (ej. 1->2, 2->3),
                    // puedo mantenerlas con .addMigrations(MIGRATION_1_2, MIGRATION_2_3).
                    // .addMigrations(MIGRATION_X_Y) // Solo si tengo migraciones para saltos anteriores que quiero mantener
                    .fallbackToDestructiveMigration() // Esto se encargará del salto de 4 a 5 si no hay MIGRATION_4_5 en addMigrations()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}