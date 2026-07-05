package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.domain.model.ReturnItem
import com.sysnote8.simpleauction.domain.repository.ReturnItemRepository
import com.sysnote8.simpleauction.infrastructure.persistence.dao.ReturnItemDao
import org.jdbi.v3.core.Jdbi
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JdbiReturnItemRepository
    @Inject
    constructor(
        private val jdbi: Jdbi,
    ) : ReturnItemRepository {
        override fun findUnclaimedByPlayer(playerUuid: UUID): List<ReturnItem> =
            jdbi.withHandle<List<ReturnItem>, Exception> { handle ->
                handle.attach(ReturnItemDao::class.java).findUnclaimedByPlayer(playerUuid)
            }

        override fun insert(returnItem: ReturnItem) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(ReturnItemDao::class.java).insert(returnItem)
            }
        }

        override fun markClaimed(id: Long) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(ReturnItemDao::class.java).markClaimed(id)
            }
        }
    }
