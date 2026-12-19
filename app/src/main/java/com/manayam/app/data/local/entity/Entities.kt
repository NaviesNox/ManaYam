package com.manayam.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.StockMovementType
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "sales_channels",
    indices = [Index(value = ["code"], unique = true)]
)
data class SalesChannelEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val code: String,
    val name: String,
    val type: ChannelType,
    val defaultCommissionPct: Double = 0.0,
    val colorHex: String = "#C84B11",
    val isActive: Boolean = true,
    val isBuiltIn: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
@Entity(tableName = "menu_categories")
data class MenuCategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val sortOrder: Int = 0,
    val isActive: Boolean = true
)

@Serializable
@Entity(
    tableName = "menu_items",
    foreignKeys = [
        ForeignKey(
            entity = MenuCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["name"])
    ]
)
data class MenuItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val categoryId: Long? = null,
    val sku: String = "",
    val name: String,
    val description: String = "",
    val isPackage: Boolean = false,
    val packageContents: String = "",
    val basePrice: Long,
    val hppCost: Long = 0L,
    val isActive: Boolean = true,
    val updatedAt: Long = 0L
)

@Serializable
@Entity(
    tableName = "menu_channel_prices",
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SalesChannelEntity::class,
            parentColumns = ["id"],
            childColumns = ["channelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["menuItemId", "channelId"], unique = true),
        Index(value = ["channelId"])
    ]
)
data class MenuChannelPriceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val menuItemId: Long,
    val channelId: Long,
    val channelCode: String,
    val price: Long
)

@Serializable
@Entity(
    tableName = "menu_addons",
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["menuItemId"])]
)
data class MenuAddonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val menuItemId: Long,
    val name: String,
    val price: Long,
    val hppCost: Long = 0L,
    val isAvailable: Boolean = true
)

@Serializable
@Entity(
    tableName = "stock_items",
    indices = [Index(value = ["name"])]
)
data class StockItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val unit: String,
    val currentQty: Double = 0.0,
    val minThresholdQty: Double = 0.0,
    val costPerUnit: Long = 0L,
    val isActive: Boolean = true,
    val updatedAt: Long = 0L
)

@Serializable
@Entity(
    tableName = "menu_recipe_links",
    foreignKeys = [
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StockItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["stockItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["menuItemId", "stockItemId"], unique = true),
        Index(value = ["stockItemId"])
    ]
)
data class MenuRecipeLinkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val menuItemId: Long,
    val stockItemId: Long,
    val quantityRequired: Double
)

@Serializable
@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = SalesChannelEntity::class,
            parentColumns = ["id"],
            childColumns = ["channelId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["orderNumber"], unique = true),
        Index(value = ["orderKind"]),
        Index(value = ["channelId"]),
        Index(value = ["fulfillmentStatus"]),
        Index(value = ["paymentStatus"]),
        Index(value = ["orderDateMillis"]),
        Index(value = ["scheduledDueMillis"])
    ]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val orderNumber: String,
    val orderKind: OrderKind,
    val channelId: Long,
    val externalOrderRef: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val orderDateMillis: Long,
    val scheduledDueMillis: Long? = null,
    val grossSubtotal: Long,
    val deliveryFee: Long = 0L,
    val discountAmount: Long = 0L,
    val platformCommissionPct: Double = 0.0,
    val platformFeeAmount: Long = 0L,
    val isNetManualOverride: Boolean = false,
    val netPayoutAmount: Long,
    val totalEstimatedHpp: Long = 0L,
    val paymentStatus: PaymentStatus,
    val paidAmount: Long = 0L,
    val paymentMethod: String = "Tunai",
    val fulfillmentStatus: FulfillmentStatus,
    val stockDeducted: Boolean = false,
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MenuItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuItemId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["orderId"]),
        Index(value = ["menuItemId"])
    ]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val orderId: Long,
    val menuItemId: Long? = null,
    val menuNameSnapshot: String,
    val isPackageSnapshot: Boolean = false,
    val packageContentsSnapshot: String = "",
    val quantity: Int,
    val unitPrice: Long,
    val unitHppSnapshot: Long = 0L,
    val selectedAddonsJson: String = "[]",
    val lineSubtotal: Long,
    val lineHppTotal: Long,
    val notes: String = ""
)

@Serializable
@Entity(
    tableName = "order_payments",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["orderId"]),
        Index(value = ["paidAt"])
    ]
)
data class OrderPaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val orderId: Long,
    val amount: Long,
    val paymentMethod: String = "Tunai",
    val paidAt: Long,
    val notes: String = ""
)

@Serializable
@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = StockItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["stockItemId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["referenceOrderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["stockItemId"]),
        Index(value = ["referenceOrderId"]),
        Index(value = ["referenceExpenseId"]),
        Index(value = ["createdAt"])
    ]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val stockItemId: Long,
    val type: StockMovementType,
    val deltaQty: Double,
    val balanceAfter: Double = 0.0,
    val unitCost: Long = 0L,
    val referenceOrderId: Long? = null,
    val referenceExpenseId: Long? = null,
    val notes: String = "",
    val createdAt: Long = 0L
)

@Serializable
@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = StockItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedStockItemId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["expenseDateMillis"]),
        Index(value = ["category"]),
        Index(value = ["linkedStockItemId"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val category: ExpenseCategory,
    val title: String,
    val amount: Long,
    val expenseDateMillis: Long,
    val paymentMethod: String = "Tunai",
    val vendorName: String = "",
    val notes: String = "",
    val linkedStockItemId: Long? = null,
    val restockQty: Double? = null,
    val createdAt: Long = 0L
)
