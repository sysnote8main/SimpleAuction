package com.github.sysnote8main.simpleauction.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TimeUtilTest {

    @ParameterizedTest
    @CsvSource({
        "3600000, 1h",
        "900000, 15m",
        "86400000, 1d",
        "0, 0s",
        "-1, 0s"
    })
    void formatDuration(long millis, String expected) {
        assertEquals(expected, TimeUtil.formatDuration(millis));
    }

    @Test
    void formatDuration_combinesUnits() {
        assertEquals("1d 2h 30m", TimeUtil.formatDuration(1 * 86400000L + 2 * 3600000L + 30 * 60000L));
    }

    @ParameterizedTest
    @CsvSource({
        "0, 終了",
        "-1, 終了",
        "3600000, 1h 0m",
        "7200000, 2h 0m",
        "300000, 5m",
        "5000, 残り5秒"
    })
    void formatRemaining(long millis, String expected) {
        assertEquals(expected, TimeUtil.formatRemaining(millis));
    }
}
