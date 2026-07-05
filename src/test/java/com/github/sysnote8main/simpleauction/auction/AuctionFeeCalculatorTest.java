package com.github.sysnote8main.simpleauction.auction;

import com.github.sysnote8main.simpleauction.config.PluginConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuctionFeeCalculatorTest {

    private PluginConfig config;
    private AuctionFeeCalculator calculator;

    @BeforeEach
    void setUp() {
        config = mock(PluginConfig.class, withSettings().lenient());
        // デフォルト値
        when(config.getListingFee()).thenReturn(0.0);
        when(config.getListingFeePercent()).thenReturn(0.0);
        when(config.getCommission()).thenReturn(0.05);
        when(config.getMinimumCommission()).thenReturn(0.0);
        when(config.getMaximumCommission()).thenReturn(0.0);
        calculator = new AuctionFeeCalculator(config);
    }

    @Test
    void calculateListingFee_zero() {
        assertEquals(0.0, calculator.calculateListingFee(1000), 0.001);
    }

    @Test
    void calculateListingFee_withFixedFee() {
        when(config.getListingFee()).thenReturn(100.0);
        assertEquals(100.0, calculator.calculateListingFee(1000), 0.001);
    }

    @Test
    void calculateListingFee_withPercentFee() {
        when(config.getListingFeePercent()).thenReturn(0.01);
        assertEquals(10.0, calculator.calculateListingFee(1000), 0.001);
    }

    @Test
    void calculateListingFee_withFixedAndPercent() {
        when(config.getListingFee()).thenReturn(50.0);
        when(config.getListingFeePercent()).thenReturn(0.02);
        assertEquals(70.0, calculator.calculateListingFee(1000), 0.001);
    }

    @Test
    void calculateCommission_standard() {
        assertEquals(50.0, calculator.calculateCommission(1000), 0.001);
    }

    @Test
    void calculateCommission_withMinCap() {
        when(config.getMinimumCommission()).thenReturn(100.0);
        assertEquals(100.0, calculator.calculateCommission(500), 0.001);
    }

    @Test
    void calculateCommission_withMaxCap() {
        when(config.getMaximumCommission()).thenReturn(200.0);
        assertEquals(200.0, calculator.calculateCommission(10000), 0.001);
    }

    @Test
    void calculateCommission_withMinAndMaxCap() {
        when(config.getMinimumCommission()).thenReturn(50.0);
        when(config.getMaximumCommission()).thenReturn(200.0);
        assertEquals(100.0, calculator.calculateCommission(2000), 0.001);
    }

    @Test
    void calculateCommission_zero() {
        when(config.getCommission()).thenReturn(0.0);
        assertEquals(0.0, calculator.calculateCommission(1000), 0.001);
    }
}
