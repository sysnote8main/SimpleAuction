package com.sysnote8.simpleauction.domain.model

import com.sysnote8.simpleauction.domain.valueobject.AuctionCategory
import com.sysnote8.simpleauction.domain.valueobject.AuctionStatus
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuctionTest {
    @Test
    fun `getCurrentPrice returns currentBid when present`() {
        val auction = createAuction(currentBid = 150.0)
        assertEquals(150.0, auction.getCurrentPrice())
    }

    @Test
    fun `getCurrentPrice returns startPrice when no bids`() {
        val auction = createAuction(startPrice = 100.0, currentBid = null)
        assertEquals(100.0, auction.getCurrentPrice())
    }

    @Test
    fun `getRemainingTime returns 0 when ended`() {
        val now = System.currentTimeMillis()
        val auction = createAuction(endTime = now - 1000)
        assertEquals(0L, auction.getRemainingTime(now))
    }

    @Test
    fun `getRemainingTime returns positive when active`() {
        val now = System.currentTimeMillis()
        val auction = createAuction(endTime = now + 5000)
        assertEquals(5000L, auction.getRemainingTime(now))
    }

    @Test
    fun `needsExtension returns true when near end`() {
        val now = System.currentTimeMillis()
        val auction = createAuction(endTime = now + 5000, status = AuctionStatus.ACTIVE)
        assertTrue(auction.needsExtension(10000L, now))
    }

    @Test
    fun `needsExtension returns false when not active`() {
        val now = System.currentTimeMillis()
        val auction = createAuction(endTime = now + 5000, status = AuctionStatus.COMPLETED)
        assertFalse(auction.needsExtension(10000L, now))
    }

    @Test
    fun `isBuyNowAvailable returns true when buyNowPrice set and active`() {
        val auction = createAuction(buyNowPrice = 500.0, status = AuctionStatus.ACTIVE)
        assertTrue(auction.isBuyNowAvailable())
    }

    @Test
    fun `isBuyNowAvailable returns false when no buyNowPrice`() {
        val auction = createAuction(buyNowPrice = null, status = AuctionStatus.ACTIVE)
        assertFalse(auction.isBuyNowAvailable())
    }

    @Test
    fun `hasBids returns true when bidder exists`() {
        val auction = createAuction(bidderUuid = UUID.randomUUID())
        assertTrue(auction.hasBids())
    }

    @Test
    fun `hasBids returns false when no bidder`() {
        val auction = createAuction(bidderUuid = null)
        assertFalse(auction.hasBids())
    }

    private fun createAuction(
        startPrice: Double = 100.0,
        buyNowPrice: Double? = null,
        currentBid: Double? = null,
        bidderUuid: UUID? = null,
        category: AuctionCategory = AuctionCategory.OTHER,
        status: AuctionStatus = AuctionStatus.ACTIVE,
        endTime: Long = System.currentTimeMillis() + 3600000,
    ): Auction {
        val now = System.currentTimeMillis()
        return Auction(
            id = UUID.randomUUID(),
            sellerUuid = UUID.randomUUID(),
            itemData = "test-item",
            amount = 1,
            startPrice = startPrice,
            buyNowPrice = buyNowPrice,
            currentBid = currentBid,
            bidderUuid = bidderUuid,
            category = category,
            status = status,
            startTime = now,
            endTime = endTime,
            isExtended = false,
            createdAt = now,
            updatedAt = now,
        )
    }
}
