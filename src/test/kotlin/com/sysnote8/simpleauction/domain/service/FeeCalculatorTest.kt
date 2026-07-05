package com.sysnote8.simpleauction.domain.service

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FeeCalculatorTest {
    private lateinit var feeCalculator: FeeCalculator

    @BeforeEach
    fun setUp() {
        feeCalculator =
            FeeCalculator(
                listingFee = 10.0,
                listingFeePercent = 0.05,
                commission = 0.10,
                minimumCommission = 5.0,
                maximumCommission = 1000.0,
            )
    }

    @Test
    fun `calculateListingFee returns fixed plus percentage`() {
        val fee = feeCalculator.calculateListingFee(1000.0)
        // 10 + (1000 * 0.05) = 10 + 50 = 60
        assertEquals(60.0, fee)
    }

    @Test
    fun `calculateListingFee with zero start price`() {
        val fee = feeCalculator.calculateListingFee(0.0)
        // 10 + (0 * 0.05) = 10
        assertEquals(10.0, fee)
    }

    @Test
    fun `calculateCommission applies percentage`() {
        val commission = feeCalculator.calculateCommission(500.0)
        // 500 * 0.10 = 50
        assertEquals(50.0, commission)
    }

    @Test
    fun `calculateCommission applies minimum`() {
        val commission = feeCalculator.calculateCommission(10.0)
        // 10 * 0.10 = 1, but minimum is 5
        assertEquals(5.0, commission)
    }

    @Test
    fun `calculateCommission applies maximum`() {
        val commission = feeCalculator.calculateCommission(50000.0)
        // 50000 * 0.10 = 5000, but maximum is 1000
        assertEquals(1000.0, commission)
    }

    @Test
    fun `calculateCommission with zero maximum means no cap`() {
        val noMaxCalculator =
            FeeCalculator(
                listingFee = 0.0,
                listingFeePercent = 0.0,
                commission = 0.10,
                minimumCommission = 0.0,
                maximumCommission = 0.0,
            )
        val commission = noMaxCalculator.calculateCommission(10000.0)
        // 10000 * 0.10 = 1000, no maximum
        assertEquals(1000.0, commission)
    }
}
