package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.domain.model.Auction
import com.sysnote8.simpleauction.domain.repository.AuctionRepository
import com.sysnote8.simpleauction.domain.valueobject.AuctionCategory
import com.sysnote8.simpleauction.domain.valueobject.AuctionStatus
import com.sysnote8.simpleauction.infrastructure.persistence.dao.AuctionDao
import org.jdbi.v3.core.Jdbi
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JdbiAuctionRepository
    @Inject
    constructor(
        private val jdbi: Jdbi,
    ) : AuctionRepository {
        override fun findById(id: UUID): Auction? =
            jdbi.withHandle<Auction?, Exception> { handle ->
                handle.attach(AuctionDao::class.java).findById(id).orElse(null)
            }

        override fun findActive(
            currentTime: Long,
            limit: Int,
            offset: Int,
        ): List<Auction> =
            jdbi.withHandle<List<Auction>, Exception> { handle ->
                handle.attach(AuctionDao::class.java).findActive(currentTime, limit, offset)
            }

        override fun findExpiredActive(
            currentTime: Long,
            limit: Int,
        ): List<Auction> =
            jdbi.withHandle<List<Auction>, Exception> { handle ->
                handle.attach(AuctionDao::class.java).findExpiredActive(currentTime, limit)
            }

        override fun findBySeller(
            sellerUuid: UUID,
            limit: Int,
            offset: Int,
        ): List<Auction> =
            jdbi.withHandle<List<Auction>, Exception> { handle ->
                handle.attach(AuctionDao::class.java).findBySeller(sellerUuid, limit, offset)
            }

        override fun findByCategory(
            category: AuctionCategory,
            currentTime: Long,
            limit: Int,
            offset: Int,
        ): List<Auction> =
            jdbi.withHandle<List<Auction>, Exception> { handle ->
                handle.attach(AuctionDao::class.java).findByCategory(category.name, currentTime, limit, offset)
            }

        override fun countActiveBySeller(sellerUuid: UUID): Int =
            jdbi.withHandle<Int, Exception> { handle ->
                handle.attach(AuctionDao::class.java).countActiveBySeller(sellerUuid)
            }

        override fun insert(auction: Auction) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(AuctionDao::class.java).insert(auction)
            }
        }

        override fun updateStatus(
            id: UUID,
            status: AuctionStatus,
            updatedAt: Long,
        ) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(AuctionDao::class.java).updateStatus(id, status.name, updatedAt)
            }
        }

        override fun updateBid(
            id: UUID,
            currentBid: Double,
            bidderUuid: UUID,
            updatedAt: Long,
        ) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(AuctionDao::class.java).updateBid(id, currentBid, bidderUuid, updatedAt)
            }
        }

        override fun extendAuction(
            id: UUID,
            newEndTime: Long,
            updatedAt: Long,
        ) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(AuctionDao::class.java).extendAuction(id, newEndTime, updatedAt)
            }
        }
    }
