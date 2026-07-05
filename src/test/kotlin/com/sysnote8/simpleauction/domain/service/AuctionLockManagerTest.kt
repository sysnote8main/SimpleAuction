package com.sysnote8.simpleauction.domain.service

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AuctionLockManagerTest {
    private lateinit var lockManager: AuctionLockManager

    @BeforeEach
    fun setUp() {
        lockManager = AuctionLockManager()
    }

    @Test
    fun `executeWithLock executes action and returns result`() {
        val result =
            lockManager.executeWithLock("test-id") {
                42
            }
        assertEquals(42, result)
    }

    @Test
    fun `executeWithLock increments active lock count during execution`() {
        assertEquals(0, lockManager.getActiveLockCount())

        lockManager.executeWithLock("test-id") {
            assertEquals(1, lockManager.getActiveLockCount())
        }

        assertEquals(0, lockManager.getActiveLockCount())
    }

    @Test
    fun `executeWithLock cleans up lock after execution`() {
        lockManager.executeWithLock("test-id-1") { }
        lockManager.executeWithLock("test-id-2") { }

        assertEquals(0, lockManager.getActiveLockCount())
    }

    @Test
    fun `executeWithLock handles exceptions properly`() {
        try {
            lockManager.executeWithLock("test-id") {
                throw RuntimeException("Test exception")
            }
        } catch (e: RuntimeException) {
            assertEquals("Test exception", e.message)
        }

        assertEquals(0, lockManager.getActiveLockCount())
    }
}
