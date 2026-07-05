package com.github.sysnote8main.simpleauction.storage.dao;

import com.github.sysnote8main.simpleauction.model.Bid;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;
import org.jdbi.v3.sqlobject.config.RegisterRowMapper;
import org.jdbi.v3.sqlobject.customizer.Bind;
import org.jdbi.v3.sqlobject.customizer.BindBean;
import org.jdbi.v3.sqlobject.statement.SqlQuery;
import org.jdbi.v3.sqlobject.statement.SqlUpdate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * JDBI DAO: bids テーブル操作。
 */
@RegisterRowMapper(BidDao.Mapper.class)
public interface BidDao {

    @SqlUpdate("INSERT INTO bids (auction_id, bidder_uuid, amount, is_auto_bid, max_bid, created_at) " +
        "VALUES (:auctionId, :bidderUuid, :amount, :isAutoBid, :maxBid, :createdAt)")
    void insert(@BindBean Bid bid);

    @SqlQuery("SELECT * FROM bids WHERE auction_id = :auctionId ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    List<Bid> findByAuction(@Bind("auctionId") UUID auctionId, @Bind("limit") int limit, @Bind("offset") int offset);

    @SqlQuery("SELECT * FROM bids WHERE auction_id = :auctionId AND is_auto_bid = 1 AND max_bid IS NOT NULL")
    List<Bid> findActiveAutoBidsByAuction(@Bind("auctionId") UUID auctionId);

    @SqlQuery("SELECT COUNT(*) FROM bids WHERE auction_id = :auctionId")
    int countByAuction(@Bind("auctionId") UUID auctionId);

    class Mapper implements RowMapper<Bid> {
        @Override
        public Bid map(ResultSet rs, StatementContext ctx) throws SQLException {
            return Bid.builder()
                .id(rs.getLong("id"))
                .auctionId(UUID.fromString(rs.getString("auction_id")))
                .bidderUuid(UUID.fromString(rs.getString("bidder_uuid")))
                .amount(rs.getDouble("amount"))
                .isAutoBid(rs.getBoolean("is_auto_bid"))
                .maxBid(rs.getObject("max_bid", Double.class))
                .createdAt(rs.getLong("created_at"))
                .build();
        }
    }
}
