package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.domain.model.Bid
import com.sysnote8.simpleauction.domain.repository.BidRepository
import com.sysnote8.simpleauction.infrastructure.persistence.dao.BidDao
import org.jdbi.v3.core.Jdbi
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JdbiBidRepository
    @Inject
    constructor(
        private val jdbi: Jdbi,
    ) : BidRepository {
        override fun findByAuction(
            auctionId: UUID,
            limit: Int,
            offset: Int,
        ): List<Bid> =
            jdbi.withHandle<List<Bid>, Exception> { handle ->
                handle.attach(BidDao::class.java).findByAuction(auctionId, limit, offset)
            }

        override fun findActiveAutoBidsByAuction(auctionId: UUID): List<Bid> =
            jdbi.withHandle<List<Bid>, Exception> { handle ->
                handle.attach(BidDao::class.java).findActiveAutoBidsByAuction(auctionId)
            }

        override fun countByAuction(auctionId: UUID): Int =
            jdbi.withHandle<Int, Exception> { handle ->
                handle.attach(BidDao::class.java).countByAuction(auctionId)
            }

        override fun insert(bid: Bid) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(BidDao::class.java).insert(bid)
            }
        }
    }
