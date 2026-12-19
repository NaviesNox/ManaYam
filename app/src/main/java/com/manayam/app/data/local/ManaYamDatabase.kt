package com.manayam.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.manayam.app.data.local.dao.ChannelDao
import com.manayam.app.data.local.dao.ExpenseDao
import com.manayam.app.data.local.dao.MenuDao
import com.manayam.app.data.local.dao.OrderDao
import com.manayam.app.data.local.dao.StockDao
import com.manayam.app.data.local.entity.ExpenseEntity
import com.manayam.app.data.local.entity.ManaYamTypeConverters
import com.manayam.app.data.local.entity.MenuAddonEntity
import com.manayam.app.data.local.entity.MenuCategoryEntity
import com.manayam.app.data.local.entity.MenuChannelPriceEntity
import com.manayam.app.data.local.entity.MenuItemEntity
import com.manayam.app.data.local.entity.MenuRecipeLinkEntity
import com.manayam.app.data.local.entity.OrderEntity
import com.manayam.app.data.local.entity.OrderItemEntity
import com.manayam.app.data.local.entity.OrderPaymentEntity
import com.manayam.app.data.local.entity.SalesChannelEntity
import com.manayam.app.data.local.entity.StockItemEntity
import com.manayam.app.data.local.entity.StockMovementEntity

@Database(
    entities = [
        SalesChannelEntity::class,
        MenuCategoryEntity::class,
        MenuItemEntity::class,
        MenuChannelPriceEntity::class,
        MenuAddonEntity::class,
        StockItemEntity::class,
        MenuRecipeLinkEntity::class,
        StockMovementEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        OrderPaymentEntity::class,
        ExpenseEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(ManaYamTypeConverters::class)
abstract class ManaYamDatabase : RoomDatabase() {

    abstract fun channelDao(): ChannelDao
    abstract fun menuDao(): MenuDao
    abstract fun stockDao(): StockDao
    abstract fun orderDao(): OrderDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        const val DATABASE_NAME: String = "manayam.db"

        @Volatile
        private var INSTANCE: ManaYamDatabase? = null

        fun getInstance(context: Context): ManaYamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ManaYamDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            SeedData.seedOnDatabaseCreate(db)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
