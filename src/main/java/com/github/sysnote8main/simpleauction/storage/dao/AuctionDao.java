package com.github.sysnote8main.simpleauction.storage.dao;

import com.github.sysnote8main.simpleauction.model.Auction;
import com.github.sysnote8main.simpleauction.model.AuctionCategory;
import com.github.sysnote8main.simpleauction.model.AuctionStatus;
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
import java.util.Optional;
import java.util.UUID;

/**
 * JDBI DAO: auctions テーブル操作。
 */
@RegisterRowMapper(AuctionDao.Mapper.class)
public interface AuctionDao {

    // ─── Insert ───

    @SqlUpdate("INSERT INTO auctions (id, seller_uuid, item_data, amount, start_price, buy_now_price, " +
        "current_bid, bidder_uuid, category, status, start_time, end_time, is_extended, created_at, updated_at) " +
        "VALUES (:id, :sellerUuid, :itemData, :amount, :startPrice, :buyNowPrice, " +
        ":currentBid, :bidderUuid, :category, :status, :startTime, :endTime, :isExtended, :createdAt, :updatedAt)")
    void insert(@BindBean Auction auction);

    // ─── Update ───

    @SqlUpdate("UPDATE auctions SET current_bid = :amount, bidder_uuid = :bidder, updated_at = :now WHERE id = :id")
    void updateBid(@Bind("id") UUID id, @Bind("amount") double amount,
                   @Bind("bidder") UUID bidder, @Bind("now") long now);

    @SqlUpdate("UPDATE auctions SET status = :status, updated_at = :now WHERE id = :id")
    void updateStatus(@Bind("id") UUID id, @Bind("status") String status, @Bind("now") long now);

    @SqlUpdate("UPDATE auctions SET end_time = :newEndTime, is_extended = 1, updated_at = :now WHERE id = :id")
    void extendAuction(@Bind("id") UUID id, @Bind("newEndTime") long newEndTime, @Bind("now") long now);

    // ─── Select ───

    @SqlQuery("SELECT * FROM auctions WHERE id = :id")
    Optional<Auction> findById(@Bind("id") UUID id);

    @SqlQuery("SELECT * FROM auctions WHERE status = 'ACTIVE' AND end_time > :now ORDER BY end_time ASC LIMIT :limit OFFSET :offset")
    List<Auction> findActive(@Bind("now") long now, @Bind("limit") int limit, @Bind("offset") int offset);

    @SqlQuery("SELECT * FROM auctions WHERE status = 'ACTIVE' AND end_time > :now AND category = :category ORDER BY end_time ASC LIMIT :limit OFFSET :offset")
    List<Auction> findByCategory(@Bind("now") long now, @Bind("category") String category,
                                  @Bind("limit") int limit, @Bind("offset") int offset);

    @SqlQuery("SELECT * FROM auctions WHERE seller_uuid = :seller ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    List<Auction> findBySeller(@Bind("seller") UUID seller, @Bind("limit") int limit, @Bind("offset") int offset);

    @SqlQuery("SELECT * FROM auctions WHERE status = 'ACTIVE' AND end_time <= :now LIMIT :limit")
    List<Auction> findExpiredActive(@Bind("now") long now, @Bind("limit") int limit);

    // ─── Count ───

    @SqlQuery("SELECT COUNT(*) FROM auctions WHERE status = 'ACTIVE' AND end_time > :now")
    int countActive(@Bind("now") long now);

    @SqlQuery("SELECT COUNT(*) FROM auctions WHERE seller_uuid = :seller")
    int countBySeller(@Bind("seller") UUID seller);

    @SqlQuery("SELECT COUNT(*) FROM auctions WHERE status = 'ACTIVE' AND end_time > :now AND category = :category")
    int countActiveByCategory(@Bind("now") long now, @Bind("category") String category);

    // ─── Row Mapper ───

    class Mapper implements RowMapper<Auction> {
        @Override
        public Auction map(ResultSet rs, StatementContext ctx) throws SQLException {
            return Auction.builder()
                .id(UUID.fromString(rs.getString("id")))
                .sellerUuid(UUID.fromString(rs.getString("seller_uuid")))
                .itemData(rs.getString("item_data"))
                .amount(rs.getInt("amount"))
                .startPrice(rs.getDouble("start_price"))
                .buyNowPrice(rs.getObject("buy_now_price", Double.class))
                .currentBid(rs.getObject("current_bid", Double.class))
                .bidderUuid(rs.getString("bidder_uuid") != null
                    ? UUID.fromString(rs.getString("bidder_uuid")) : null)
                .category(AuctionCategory.valueOf(rs.getString("category")))
                .status(AuctionStatus.valueOf(rs.getString("status")))
                .startTime(rs.getLong("start_time"))
                .endTime(rs.getLong("end_time"))
                .isExtended(rs.getBoolean("is_extended"))
                .createdAt(rs.getLong("created_at"))
                .updatedAt(rs.getLong("updated_at"))
                .build();
        }
    }
}
