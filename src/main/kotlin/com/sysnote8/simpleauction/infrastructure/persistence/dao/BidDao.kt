package com.sysnote8.simpleauction.infrastructure.persistence.dao

import com.sysnote8.simpleauction.domain.model.Bid
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import org.jdbi.v3.sqlobject.config.RegisterRowMapper
import org.jdbi.v3.sqlobject.customizer.Bind
import org.jdbi.v3.sqlobject.customizer.BindBean
import org.jdbi.v3.sqlobject.statement.SqlQuery
import org.jdbi.v3.sqlobject.statement.SqlUpdate
import java.sql.ResultSet
import java.util.UUID

/**
 * JDBI DAO: bids テーブル操作
 */
@RegisterRowMapper(BidDao.BidMapper::class)
interface BidDao {
    @SqlUpdate(
        """
        INSERT INTO bids (auction_id, bidder_uuid, amount, is_auto_bid, max_bid, created_at) 
        VALUES (:auctionId, :bidderUuid, :amount, :isAutoBid, :maxBid, :createdAt)
        """,
    )
    fun insert(
        @BindBean bid: Bid,
    )

    @SqlQuery(
        "SELECT * FROM bids WHERE auction_id = :auctionId " +
            "ORDER BY created_at DESC LIMIT :limit OFFSET :offset",
    )
    fun findByAuction(
        @Bind("auctionId") auctionId: UUID,
        @Bind("limit") limit: Int,
        @Bind("offset") offset: Int,
    ): List<Bid>

    @SqlQuery(
        "SELECT * FROM bids WHERE auction_id = :auctionId AND is_auto_bid = 1 AND max_bid IS NOT NULL",
    )
    fun findActiveAutoBidsByAuction(
        @Bind("auctionId") auctionId: UUID,
    ): List<Bid>

    @SqlQuery("SELECT COUNT(*) FROM bids WHERE auction_id = :auctionId")
    fun countByAuction(
        @Bind("auctionId") auctionId: UUID,
    ): Int

    fun insert(
        handle: Handle,
        bid: Bid,
    ) {
        handle.attach(BidDao::class.java).insert(bid)
    }

    class BidMapper : RowMapper<Bid> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ): Bid =
            Bid(
                id = rs.getLong("id"),
                auctionId = UUID.fromString(rs.getString("auction_id")),
                bidderUuid = UUID.fromString(rs.getString("bidder_uuid")),
                amount = rs.getDouble("amount"),
                isAutoBid = rs.getBoolean("is_auto_bid"),
                maxBid = rs.getObject("max_bid")?.let { rs.getDouble("max_bid") },
                createdAt = rs.getLong("created_at"),
            )
    }
}
