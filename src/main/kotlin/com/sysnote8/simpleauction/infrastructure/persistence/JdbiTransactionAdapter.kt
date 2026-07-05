package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.application.port.TransactionPort
import org.jdbi.v3.core.Jdbi
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JdbiTransactionAdapter
    @Inject
    constructor(
        private val jdbi: Jdbi,
    ) : TransactionPort {
        override fun <T> inTransaction(action: () -> T): T = jdbi.inTransaction<T, Exception> { action() }

        override fun inTransaction(action: () -> Unit) {
            jdbi.useTransaction<Exception> { action() }
        }
    }
