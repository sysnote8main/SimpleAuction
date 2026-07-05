package com.github.sysnote8main.simpleauction.storage.dao;

import com.github.sysnote8main.simpleauction.model.PendingAction;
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
 * JDBI DAO: pending_actions テーブル操作。
 */
@RegisterRowMapper(PendingActionDao.Mapper.class)
public interface PendingActionDao {

    @SqlUpdate("INSERT INTO pending_actions (auction_id, action_type, player_uuid, amount, status, created_at) " +
        "VALUES (:auctionId, :actionType, :playerUuid, :amount, :status, :createdAt)")
    void insert(@BindBean PendingAction action);

    @SqlQuery("SELECT * FROM pending_actions WHERE auction_id = :auctionId AND status = 'PENDING'")
    List<PendingAction> findPendingByAuction(@Bind("auctionId") UUID auctionId);

    @SqlQuery("SELECT * FROM pending_actions WHERE status = :status")
    List<PendingAction> findByStatus(@Bind("status") String status);

    @SqlUpdate("UPDATE pending_actions SET status = :status, completed_at = :completedAt, error_message = :errorMessage WHERE id = :id")
    void updateStatus(@Bind("id") long id, @Bind("status") String status,
                      @Bind("completedAt") Long completedAt,
                      @Bind("errorMessage") String errorMessage);

    class Mapper implements RowMapper<PendingAction> {
        @Override
        public PendingAction map(ResultSet rs, StatementContext ctx) throws SQLException {
            return PendingAction.builder()
                .id(rs.getLong("id"))
                .auctionId(UUID.fromString(rs.getString("auction_id")))
                .actionType(PendingAction.ActionType.valueOf(rs.getString("action_type")))
                .playerUuid(UUID.fromString(rs.getString("player_uuid")))
                .amount(rs.getDouble("amount"))
                .status(rs.getString("status"))
                .createdAt(rs.getLong("created_at"))
                .completedAt(rs.getObject("completed_at", Long.class))
                .errorMessage(rs.getString("error_message"))
                .build();
        }
    }
}
