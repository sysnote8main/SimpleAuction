package com.github.sysnote8main.simpleauction.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuctionTest {

    private final UUID id = UUID.randomUUID();
    private final UUID sellerUuid = UUID.randomUUID();

    @Test
    void builderSetsAllFields() {
        Auction auction = Auction.builder()
            .id(id)
            .sellerUuid(sellerUuid)
            .itemData("dGVzdA==")
            .amount(2)
            .startPrice(1000.0)
            .buyNowPrice(5000.0)
            .category(AuctionCategory.WEAPON)
            .status(AuctionStatus.ACTIVE)
            .startTime(1000L)
            .endTime(2000L)
            .isExtended(true)
            .createdAt(1000L)
            .updatedAt(1000L)
            .build();

        assertEquals(id, auction.getId());
        assertEquals(sellerUuid, auction.getSellerUuid());
        assertEquals("dGVzdA==", auction.getItemData());
        assertEquals(2, auction.getAmount());
        assertEquals(1000.0, auction.getStartPrice(), 0.001);
        assertTrue(auction.getBuyNowPrice().isPresent());
        assertEquals(5000.0, auction.getBuyNowPrice().get(), 0.001);
        assertEquals(AuctionCategory.WEAPON, auction.getCategory());
        assertEquals(AuctionStatus.ACTIVE, auction.getStatus());
        assertTrue(auction.isExtended());
    }

    @Test
    void getCurrentPrice_returnsStartPrice_whenNoBid() {
        Auction auction = createAuction(1000.0, null, null);
        assertEquals(1000.0, auction.getCurrentPrice(), 0.001);
    }

    @Test
    void getCurrentPrice_returnsCurrentBid_whenBidExists() {
        Auction auction = createAuction(1000.0, 2500.0, UUID.randomUUID());
        assertEquals(2500.0, auction.getCurrentPrice(), 0.001);
    }

    @Test
    void getRemainingTime_returnsPositive() {
        long now = 5000L;
        Auction auction = Auction.builder()
            .id(id)
            .sellerUuid(sellerUuid)
            .itemData("test")
            .startPrice(1000.0)
            .status(AuctionStatus.ACTIVE)
            .startTime(0L)
            .endTime(10000L)
            .createdAt(0L)
            .updatedAt(0L)
            .build();

        assertEquals(5000L, auction.getRemainingTime(now));
    }

    @Test
    void getRemainingTime_returnsZero_whenExpired() {
        long now = 15000L;
        Auction auction = Auction.builder()
            .id(id)
            .sellerUuid(sellerUuid)
            .itemData("test")
            .startPrice(1000.0)
            .status(AuctionStatus.ACTIVE)
            .startTime(0L)
            .endTime(10000L)
            .createdAt(0L)
            .updatedAt(0L)
            .build();

        assertEquals(0L, auction.getRemainingTime(now));
    }

    @Test
    void needsExtension_returnsTrue_whenWithinThreshold() {
        long now = 9500L;
        long threshold = 1000L;
        Auction auction = Auction.builder()
            .id(id)
            .sellerUuid(sellerUuid)
            .itemData("test")
            .startPrice(1000.0)
            .status(AuctionStatus.ACTIVE)
            .startTime(0L)
            .endTime(10000L)
            .createdAt(0L)
            .updatedAt(0L)
            .build();

        assertTrue(auction.needsExtension(threshold, now));
    }

    @Test
    void needsExtension_returnsFalse_whenOutsideThreshold() {
        long now = 5000L;
        long threshold = 1000L;
        Auction auction = Auction.builder()
            .id(id)
            .sellerUuid(sellerUuid)
            .itemData("test")
            .startPrice(1000.0)
            .status(AuctionStatus.ACTIVE)
            .startTime(0L)
            .endTime(10000L)
            .createdAt(0L)
            .updatedAt(0L)
            .build();

        assertFalse(auction.needsExtension(threshold, now));
    }

    @Test
    void isBuyNowAvailable_returnsTrue_whenHasBINandActive() {
        Auction auction = Auction.builder()
            .id(id)
            .sellerUuid(sellerUuid)
            .itemData("test")
            .startPrice(1000.0)
            .buyNowPrice(5000.0)
            .status(AuctionStatus.ACTIVE)
            .startTime(0L)
            .endTime(10000L)
            .createdAt(0L)
            .updatedAt(0L)
            .build();

        assertTrue(auction.isBuyNowAvailable());
    }

    @Test
    void isBuyNowAvailable_returnsFalse_whenCompleted() {
        Auction auction = Auction.builder()
            .id(id)
            .sellerUuid(sellerUuid)
            .itemData("test")
            .startPrice(1000.0)
            .buyNowPrice(5000.0)
            .status(AuctionStatus.COMPLETED)
            .startTime(0L)
            .endTime(10000L)
            .createdAt(0L)
            .updatedAt(0L)
            .build();

        assertFalse(auction.isBuyNowAvailable());
    }

    @Test
    void hasBids_returnsTrue_whenBidderPresent() {
        Auction auction = createAuction(1000.0, 2500.0, UUID.randomUUID());
        assertTrue(auction.hasBids());
    }

    @Test
    void hasBids_returnsFalse_whenNoBidder() {
        Auction auction = createAuction(1000.0, null, null);
        assertFalse(auction.hasBids());
    }

    private Auction createAuction(double startPrice, Double currentBid, UUID bidderUuid) {
        long now = System.currentTimeMillis();
        return Auction.builder()
            .id(UUID.randomUUID())
            .sellerUuid(sellerUuid)
            .itemData("test")
            .startPrice(startPrice)
            .currentBid(currentBid)
            .bidderUuid(bidderUuid)
            .status(AuctionStatus.ACTIVE)
            .startTime(now)
            .endTime(now + 86400000L)
            .createdAt(now)
            .updatedAt(now)
            .build();
    }
}
