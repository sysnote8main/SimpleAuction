package com.sysnote8.simpleauction.infrastructure.persistence.dao

import com.sysnote8.simpleauction.domain.model.MailItem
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
 * JDBI DAO: mail_items テーブル操作
 */
@RegisterRowMapper(MailItemDao.MailItemMapper::class)
interface MailItemDao {
    @SqlUpdate(
        """
        INSERT INTO mail_items (player_uuid, item_data, reason, created_at, claimed) 
        VALUES (:playerUuid, :itemData, :reason, :createdAt, :claimed)
        """,
    )
    fun insert(
        @BindBean mail: MailItem,
    )

    @SqlQuery(
        "SELECT * FROM mail_items WHERE player_uuid = :playerUuid AND claimed = 0",
    )
    fun findUnclaimedByPlayer(
        @Bind("playerUuid") playerUuid: UUID,
    ): List<MailItem>

    @SqlUpdate("UPDATE mail_items SET claimed = 1 WHERE id = :id")
    fun markClaimed(
        @Bind("id") id: Long,
    )

    fun insert(
        handle: Handle,
        mail: MailItem,
    ) {
        handle.attach(MailItemDao::class.java).insert(mail)
    }

    class MailItemMapper : RowMapper<MailItem> {
        override fun map(
            rs: ResultSet,
            ctx: StatementContext,
        ): MailItem =
            MailItem(
                id = rs.getLong("id"),
                playerUuid = UUID.fromString(rs.getString("player_uuid")),
                itemData = rs.getString("item_data"),
                reason = rs.getString("reason"),
                createdAt = rs.getLong("created_at"),
                claimed = rs.getBoolean("claimed"),
            )
    }
}
