package com.sysnote8.simpleauction.infrastructure.persistence.dao

import com.sysnote8.simpleauction.domain.model.ReturnItem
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
 * JDBI DAO: return_items テーブル操作
 */
@RegisterRowMapper(ReturnItemDao.ReturnItemMapper::class)
interface ReturnItemDao {
    @SqlUpdate(
        """
        INSERT INTO return_items (player_uuid, item_data, reason, created_at, claimed) 
        VALUES (:playerUuid, :itemData, :reason, :createdAt, :claimed)
        """,
    )
    fun insert(
        @BindBean returnItem: ReturnItem,
    )

    @SqlQuery(
        "SELECT * FROM return_items WHERE player_uuid = :playerUuid AND claimed = 0",
    )
    fun findUnclaimedByPlayer(
        @Bind("playerUuid") playerUuid: UUID,
    ): List<ReturnItem>

    @SqlUpdate("UPDATE return_items SET claimed = 1 WHERE id = :id")
    fun markClaimed(
        @Bind("id") id: Long,
    )

    fun insert(
        handle: Handle,
        returnItem: ReturnItem,
    ) {
        handle.attach(ReturnItemDao::class.java).insert(returnItem)
    }

    class ReturnItemMapper : RowMapper<ReturnItem> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ): ReturnItem =
            ReturnItem(
                id = rs.getLong("id"),
                playerUuid = UUID.fromString(rs.getString("player_uuid")),
                itemData = rs.getString("item_data"),
                reason = rs.getString("reason"),
                createdAt = rs.getLong("created_at"),
                claimed = rs.getBoolean("claimed"),
            )
    }
}
