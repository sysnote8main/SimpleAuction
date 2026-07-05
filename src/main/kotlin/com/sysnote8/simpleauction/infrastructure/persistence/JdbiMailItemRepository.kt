package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.domain.model.MailItem
import com.sysnote8.simpleauction.domain.repository.MailItemRepository
import com.sysnote8.simpleauction.infrastructure.persistence.dao.MailItemDao
import org.jdbi.v3.core.Jdbi
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JdbiMailItemRepository
    @Inject
    constructor(
        private val jdbi: Jdbi,
    ) : MailItemRepository {
        override fun findUnclaimedByPlayer(playerUuid: UUID): List<MailItem> =
            jdbi.withHandle<List<MailItem>, Exception> { handle ->
                handle.attach(MailItemDao::class.java).findUnclaimedByPlayer(playerUuid)
            }

        override fun insert(mail: MailItem) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(MailItemDao::class.java).insert(mail)
            }
        }

        override fun markClaimed(id: Long) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(MailItemDao::class.java).markClaimed(id)
            }
        }
    }
