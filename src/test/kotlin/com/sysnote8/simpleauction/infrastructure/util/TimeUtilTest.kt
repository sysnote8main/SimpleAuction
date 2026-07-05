package com.sysnote8.simpleauction.infrastructure.util

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimeUtilTest {
    @Test
    fun `formatRemainingTime returns 終了 when zero or negative`() {
        assertEquals("終了", TimeUtil.formatRemainingTime(0))
        assertEquals("終了", TimeUtil.formatRemainingTime(-1000))
    }

    @Test
    fun `formatRemainingTime formats seconds correctly`() {
        assertEquals("45s", TimeUtil.formatRemainingTime(45000))
    }

    @Test
    fun `formatRemainingTime formats minutes and seconds`() {
        assertEquals("5m 30s", TimeUtil.formatRemainingTime(330000))
    }

    @Test
    fun `formatRemainingTime formats hours and minutes`() {
        assertEquals("2h 30m", TimeUtil.formatRemainingTime(9000000))
    }

    @Test
    fun `formatRemainingTimeShort returns まもなく when zero or negative`() {
        assertEquals("終了", TimeUtil.formatRemainingTimeShort(0))
    }

    @Test
    fun `formatRemainingTimeShort formats minutes`() {
        assertEquals("5分", TimeUtil.formatRemainingTimeShort(300000))
    }

    @Test
    fun `formatRemainingTimeShort formats hours and minutes`() {
        assertEquals("2時間30分", TimeUtil.formatRemainingTimeShort(9000000))
    }

    @Test
    fun `formatElapsedTime formats seconds`() {
        assertEquals("30秒前", TimeUtil.formatElapsedTime(30000))
    }

    @Test
    fun `formatElapsedTime formats minutes`() {
        assertEquals("5分前", TimeUtil.formatElapsedTime(300000))
    }

    @Test
    fun `formatElapsedTime formats hours and minutes`() {
        assertEquals("2時間30分前", TimeUtil.formatElapsedTime(9000000))
    }
}
