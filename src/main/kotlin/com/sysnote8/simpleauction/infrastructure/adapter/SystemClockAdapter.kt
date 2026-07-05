package com.sysnote8.simpleauction.infrastructure.adapter

import com.sysnote8.simpleauction.application.port.ClockPort
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemClockAdapter
    @Inject
    constructor() : ClockPort {
        override fun currentTimeMillis(): Long = System.currentTimeMillis()
    }
