package com.github.sysnote8main.simpleauction.storage.dao;

import com.github.sysnote8main.simpleauction.model.ReturnItem;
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
 * JDBI DAO: return_items テーブル操作。
 */
@RegisterRowMapper(ReturnItemDao.Mapper.class)
public interface ReturnItemDao {

    @SqlUpdate("INSERT INTO return_items (player_uuid, item_data, reason, created_at, claimed) " +
        "VALUES (:playerUuid, :itemData, :reason, :createdAt, :claimed)")
    void insert(@BindBean ReturnItem ret);

    @SqlQuery("SELECT * FROM return_items WHERE player_uuid = :playerUuid AND claimed = 0")
    List<ReturnItem> findUnclaimedByPlayer(@Bind("playerUuid") UUID playerUuid);

    @SqlUpdate("UPDATE return_items SET claimed = 1 WHERE id = :id")
    void markClaimed(@Bind("id") long id);

    class Mapper implements RowMapper<ReturnItem> {
        @Override
        public ReturnItem map(ResultSet rs, StatementContext ctx) throws SQLException {
            return ReturnItem.builder()
                .id(rs.getLong("id"))
                .playerUuid(UUID.fromString(rs.getString("player_uuid")))
                .itemData(rs.getString("item_data"))
                .reason(rs.getString("reason"))
                .createdAt(rs.getLong("created_at"))
                .claimed(rs.getBoolean("claimed"))
                .build();
        }
    }
}
