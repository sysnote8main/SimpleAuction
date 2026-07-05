package com.sysnote8.simpleauction.infrastructure.persistence.dao

import com.sysnote8.simpleauction.domain.model.PendingAction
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
 * JDBI DAO: pending_actions テーブル操作
 */
@RegisterRowMapper(PendingActionDao.PendingActionMapper::class)
interface PendingActionDao {
    @SqlUpdate(
        """
        INSERT INTO pending_actions (auction_id, action_type, player_uuid, amount, status, created_at) 
        VALUES (:auctionId, :actionType, :playerUuid, :amount, :status, :createdAt)
        """,
    )
    fun insert(
        @BindBean action: PendingAction,
    )

    @SqlQuery(
        "SELECT * FROM pending_actions WHERE auction_id = :auctionId AND status = 'PENDING'",
    )
    fun findPendingByAuction(
        @Bind("auctionId") auctionId: UUID,
    ): List<PendingAction>

    @SqlQuery("SELECT * FROM pending_actions WHERE status = :status")
    fun findByStatus(
        @Bind("status") status: String,
    ): List<PendingAction>

    @SqlUpdate(
        """
        UPDATE pending_actions SET status = :status, completed_at = :completedAt, 
        error_message = :errorMessage WHERE id = :id
        """,
    )
    fun updateStatus(
        @Bind("id") id: Long,
        @Bind("status") status: String,
        @Bind("completedAt") completedAt: Long?,
        @Bind("errorMessage") errorMessage: String?,
    )

    fun insert(
        handle: Handle,
        action: PendingAction,
    ) {
        handle.attach(PendingActionDao::class.java).insert(action)
    }

    class PendingActionMapper : RowMapper<PendingAction> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ): PendingAction =
            PendingAction(
                id = rs.getLong("id"),
                auctionId = UUID.fromString(rs.getString("auction_id")),
                actionType = PendingAction.ActionType.valueOf(rs.getString("action_type")),
                playerUuid = UUID.fromString(rs.getString("player_uuid")),
                amount = rs.getDouble("amount"),
                status = rs.getString("status"),
                createdAt = rs.getLong("created_at"),
                completedAt = rs.getObject("completed_at")?.let { rs.getLong("completed_at") },
                errorMessage = rs.getString("error_message"),
            )
    }
}
