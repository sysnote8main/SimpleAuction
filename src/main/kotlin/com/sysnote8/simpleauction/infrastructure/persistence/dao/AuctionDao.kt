package com.sysnote8.simpleauction.infrastructure.persistence.dao

import com.sysnote8.simpleauction.domain.model.Auction
import com.sysnote8.simpleauction.domain.valueobject.AuctionCategory
import com.sysnote8.simpleauction.domain.valueobject.AuctionStatus
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import org.jdbi.v3.sqlobject.config.RegisterRowMapper
import org.jdbi.v3.sqlobject.customizer.Bind
import org.jdbi.v3.sqlobject.customizer.BindBean
import org.jdbi.v3.sqlobject.statement.SqlQuery
import org.jdbi.v3.sqlobject.statement.SqlUpdate
import java.sql.ResultSet
import java.util.Optional
import java.util.UUID

/**
 * JDBI DAO: auctions テーブル操作
 */
@RegisterRowMapper(AuctionDao.AuctionMapper::class)
interface AuctionDao {
    @SqlUpdate(
        """
        INSERT INTO auctions (id, seller_uuid, item_data, amount, start_price, buy_now_price, 
        current_bid, bidder_uuid, category, status, start_time, end_time, is_extended, created_at, updated_at) 
        VALUES (:id, :sellerUuid, :itemData, :amount, :startPrice, :buyNowPrice, 
        :currentBid, :bidderUuid, :category, :status, :startTime, :endTime, :isExtended, :createdAt, :updatedAt)
        """,
    )
    fun insert(
        @BindBean auction: Auction,
    )

    @SqlUpdate("UPDATE auctions SET status = :status, updated_at = :updatedAt WHERE id = :id")
    fun updateStatus(
        @Bind("id") id: UUID,
        @Bind("status") status: String,
        @Bind("updatedAt") updatedAt: Long,
    )

    @SqlUpdate(
        "UPDATE auctions SET current_bid = :currentBid, bidder_uuid = :bidderUuid, updated_at = :updatedAt WHERE id = :id",
    )
    fun updateBid(
        @Bind("id") id: UUID,
        @Bind("currentBid") currentBid: Double,
        @Bind("bidderUuid") bidderUuid: UUID,
        @Bind("updatedAt") updatedAt: Long,
    )

    @SqlUpdate("UPDATE auctions SET end_time = :endTime, updated_at = :updatedAt WHERE id = :id")
    fun extendAuction(
        @Bind("id") id: UUID,
        @Bind("endTime") endTime: Long,
        @Bind("updatedAt") updatedAt: Long,
    )

    @SqlQuery("SELECT * FROM auctions WHERE id = :id")
    fun findById(
        @Bind("id") id: UUID,
    ): Optional<Auction>

    @SqlQuery(
        "SELECT * FROM auctions WHERE status = 'ACTIVE' AND end_time > :currentTime " +
            "ORDER BY end_time ASC LIMIT :limit OFFSET :offset",
    )
    fun findActive(
        @Bind("currentTime") currentTime: Long,
        @Bind("limit") limit: Int,
        @Bind("offset") offset: Int,
    ): List<Auction>

    @SqlQuery(
        "SELECT * FROM auctions WHERE status = 'ACTIVE' AND end_time <= :currentTime " +
            "ORDER BY end_time ASC LIMIT :limit",
    )
    fun findExpiredActive(
        @Bind("currentTime") currentTime: Long,
        @Bind("limit") limit: Int,
    ): List<Auction>

    @SqlQuery(
        "SELECT * FROM auctions WHERE seller_uuid = :sellerUuid " +
            "ORDER BY created_at DESC LIMIT :limit OFFSET :offset",
    )
    fun findBySeller(
        @Bind("sellerUuid") sellerUuid: UUID,
        @Bind("limit") limit: Int,
        @Bind("offset") offset: Int,
    ): List<Auction>

    @SqlQuery(
        "SELECT * FROM auctions WHERE category = :category AND status = 'ACTIVE' AND end_time > :currentTime " +
            "ORDER BY end_time ASC LIMIT :limit OFFSET :offset",
    )
    fun findByCategory(
        @Bind("category") category: String,
        @Bind("currentTime") currentTime: Long,
        @Bind("limit") limit: Int,
        @Bind("offset") offset: Int,
    ): List<Auction>

    @SqlQuery("SELECT COUNT(*) FROM auctions WHERE seller_uuid = :sellerUuid AND status = 'ACTIVE'")
    fun countActiveBySeller(
        @Bind("sellerUuid") sellerUuid: UUID,
    ): Int

    // Handle-attached versions for transactional use
    fun insert(
        handle: Handle,
        auction: Auction,
    ) {
        handle.attach(AuctionDao::class.java).insert(auction)
    }

    fun updateStatus(
        handle: Handle,
        id: UUID,
        status: String,
        updatedAt: Long,
    ) {
        handle.attach(AuctionDao::class.java).updateStatus(id, status, updatedAt)
    }

    fun updateBid(
        handle: Handle,
        id: UUID,
        currentBid: Double,
        bidderUuid: UUID,
        updatedAt: Long,
    ) {
        handle.attach(AuctionDao::class.java).updateBid(id, currentBid, bidderUuid, updatedAt)
    }

    fun extendAuction(
        handle: Handle,
        id: UUID,
        endTime: Long,
        updatedAt: Long,
    ) {
        handle.attach(AuctionDao::class.java).extendAuction(id, endTime, updatedAt)
    }

    class AuctionMapper : RowMapper<Auction> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ): Auction =
            Auction(
                id = UUID.fromString(rs.getString("id")),
                sellerUuid = UUID.fromString(rs.getString("seller_uuid")),
                itemData = rs.getString("item_data"),
                amount = rs.getInt("amount"),
                startPrice = rs.getDouble("start_price"),
                buyNowPrice = rs.getObject("buy_now_price")?.let { rs.getDouble("buy_now_price") },
                currentBid = rs.getObject("current_bid")?.let { rs.getDouble("current_bid") },
                bidderUuid = rs.getString("bidder_uuid")?.let { UUID.fromString(it) },
                category = AuctionCategory.valueOf(rs.getString("category")),
                status = AuctionStatus.valueOf(rs.getString("status")),
                startTime = rs.getLong("start_time"),
                endTime = rs.getLong("end_time"),
                isExtended = rs.getBoolean("is_extended"),
                createdAt = rs.getLong("created_at"),
                updatedAt = rs.getLong("updated_at"),
            )
    }
}
