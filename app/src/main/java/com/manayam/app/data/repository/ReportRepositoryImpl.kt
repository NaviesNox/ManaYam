package com.manayam.app.data.repository

import com.manayam.app.core.model.CateringProductionSummary
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.repository.ReportRepository
import com.manayam.app.data.local.ManaYamDatabase
import com.manayam.app.data.mapper.EntityMappers.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ReportRepositoryImpl(
    private val database: ManaYamDatabase
) : ReportRepository {

    private val orderDao = database.orderDao()
    private val channelDao = database.channelDao()
    private val expenseDao = database.expenseDao()
    private val menuDao = database.menuDao()
    private val stockDao = database.stockDao()

    override fun observeFinancialReport(
        startMillis: Long,
        endMillis: Long
    ): Flow<FinancialReportSummary> {
        return combine(
            orderDao.observeOrdersInRange(startMillis, endMillis),
            orderDao.observeActivePreOrders(),
            expenseDao.observeExpenses(fromMillis = startMillis, toMillis = endMillis, category = null),
            channelDao.observeChannels(includeInactive = true),
            combine(
                orderDao.observeAllOrderItems(),
                orderDao.observeAllOrderPayments()
            ) { items, payments -> items to payments }
        ) { rangeOrders, activePreOrders, expenses, channels, (allItems, allPayments) ->
            val channelsById = channels.associateBy { it.id }
            val domainChannelsById = channelsById.mapValues { it.value.toDomain() }
            val itemsByOrder = allItems.groupBy { it.orderId }
            val paymentsByOrder = allPayments.groupBy { it.orderId }

            val rangeDomainOrders = rangeOrders.map { order ->
                order.toDomain(
                    channel = channelsById[order.channelId],
                    items = itemsByOrder[order.id].orEmpty(),
                    payments = paymentsByOrder[order.id].orEmpty()
                )
            }
            val activePreOrderDomains = activePreOrders.map { order ->
                order.toDomain(
                    channel = channelsById[order.channelId],
                    items = itemsByOrder[order.id].orEmpty(),
                    payments = paymentsByOrder[order.id].orEmpty()
                )
            }
            val domainExpenses = expenses.map { it.toDomain() }

            ReportCalculator.computeFinancialReport(
                startMillis = startMillis,
                endMillis = endMillis,
                ordersInRange = rangeDomainOrders,
                activePreOrders = activePreOrderDomains,
                expensesInRange = domainExpenses,
                channelsById = domainChannelsById
            )
        }
    }

    override suspend fun getFinancialReport(
        startMillis: Long,
        endMillis: Long
    ): FinancialReportSummary {
        val rangeOrders = orderDao.getOrdersInRange(startMillis, endMillis)
        val activePreOrders = orderDao.getActivePreOrders()
        val expenses = expenseDao.getExpensesInRange(startMillis, endMillis).map { it.toDomain() }
        val channels = channelDao.getChannels(includeInactive = true)
        val channelsById = channels.associateBy { it.id }
        val domainChannelsById = channelsById.mapValues { it.value.toDomain() }

        val relevantOrderIds = (rangeOrders.map { it.id } + activePreOrders.map { it.id }).distinct()
        val itemsByOrder = if (relevantOrderIds.isEmpty()) {
            emptyMap()
        } else {
            orderDao.getItemsForOrders(relevantOrderIds).groupBy { it.orderId }
        }
        val paymentsByOrder = orderDao.getAllOrderPayments().groupBy { it.orderId }

        val rangeDomainOrders = rangeOrders.map { order ->
            order.toDomain(
                channel = channelsById[order.channelId],
                items = itemsByOrder[order.id].orEmpty(),
                payments = paymentsByOrder[order.id].orEmpty()
            )
        }
        val activePreOrderDomains = activePreOrders.map { order ->
            order.toDomain(
                channel = channelsById[order.channelId],
                items = itemsByOrder[order.id].orEmpty(),
                payments = paymentsByOrder[order.id].orEmpty()
            )
        }

        return ReportCalculator.computeFinancialReport(
            startMillis = startMillis,
            endMillis = endMillis,
            ordersInRange = rangeDomainOrders,
            activePreOrders = activePreOrderDomains,
            expensesInRange = expenses,
            channelsById = domainChannelsById
        )
    }

    override fun observeCateringProductionSummary(
        fromDueMillis: Long,
        toDueMillis: Long
    ): Flow<CateringProductionSummary> {
        return combine(
            orderDao.observeUpcomingPreOrders(
                fromDueMillis = fromDueMillis,
                toDueMillis = toDueMillis,
                includeCompleted = false
            ),
            channelDao.observeChannels(includeInactive = true),
            orderDao.observeAllOrderItems(),
            menuDao.observeAllRecipeLinks(),
            stockDao.observeAllStockItemsRaw()
        ) { preOrders, channels, allItems, allRecipes, allStocks ->
            val channelsById = channels.associateBy { it.id }
            val itemsByOrder = allItems.groupBy { it.orderId }
            val preOrderDomains = preOrders.map { order ->
                order.toDomain(
                    channel = channelsById[order.channelId],
                    items = itemsByOrder[order.id].orEmpty(),
                    payments = emptyList()
                )
            }
            val recipesByMenuId = allRecipes.groupBy { it.menuItemId }
            val stocksById = allStocks.associate { it.id to it.toDomain() }

            ReportCalculator.computeCateringProductionSummary(
                fromDueMillis = fromDueMillis,
                toDueMillis = toDueMillis,
                preOrders = preOrderDomains,
                recipeLinksByMenuId = recipesByMenuId,
                stockItemsById = stocksById
            )
        }
    }

    override suspend fun getCateringProductionSummary(
        fromDueMillis: Long,
        toDueMillis: Long
    ): CateringProductionSummary {
        val preOrders = orderDao.getActivePreOrders().filter { order ->
            val due = order.scheduledDueMillis ?: return@filter false
            due in fromDueMillis..toDueMillis
        }
        val channelsById = channelDao.getChannels(includeInactive = true).associateBy { it.id }
        val itemsByOrder = if (preOrders.isEmpty()) {
            emptyMap()
        } else {
            orderDao.getItemsForOrders(preOrders.map { it.id }).groupBy { it.orderId }
        }
        val preOrderDomains = preOrders.map { order ->
            order.toDomain(
                channel = channelsById[order.channelId],
                items = itemsByOrder[order.id].orEmpty(),
                payments = emptyList()
            )
        }
        val recipesByMenuId = menuDao.getAllRecipeLinks().groupBy { it.menuItemId }
        val stocksById = stockDao.getAllStockItems().associate { it.id to it.toDomain() }

        return ReportCalculator.computeCateringProductionSummary(
            fromDueMillis = fromDueMillis,
            toDueMillis = toDueMillis,
            preOrders = preOrderDomains,
            recipeLinksByMenuId = recipesByMenuId,
            stockItemsById = stocksById
        )
    }
}
