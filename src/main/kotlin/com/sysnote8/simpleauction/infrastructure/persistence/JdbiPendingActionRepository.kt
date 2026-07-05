package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.domain.model.PendingAction
import com.sysnote8.simpleauction.domain.repository.PendingActionRepository
import com.sysnote8.simpleauction.infrastructure.persistence.dao.PendingActionDao
import org.jdbi.v3.core.Jdbi
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JdbiPendingActionRepository
    @Inject
    constructor(
        private val jdbi: Jdbi,
    ) : PendingActionRepository {
        override fun findPendingByAuction(auctionId: UUID): List<PendingAction> =
            jdbi.withHandle<List<PendingAction>, Exception> { handle ->
                handle.attach(PendingActionDao::class.java).findPendingByAuction(auctionId)
            }

        override fun findByStatus(status: String): List<PendingAction> =
            jdbi.withHandle<List<PendingAction>, Exception> { handle ->
                handle.attach(PendingActionDao::class.java).findByStatus(status)
            }

        override fun insert(action: PendingAction) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(PendingActionDao::class.java).insert(action)
            }
        }

        override fun updateStatus(
            id: Long,
            status: String,
            completedAt: Long?,
            errorMessage: String?,
        ) {
            jdbi.useHandle<Exception> { handle ->
                handle.attach(PendingActionDao::class.java).updateStatus(id, status, completedAt, errorMessage)
            }
        }
    }
