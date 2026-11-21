package com.example.ben.data.settings

import java.util.concurrent.TimeUnit

/** "Archive Inactive Tabs" choices (SPEC_PART2 §5.2). There is deliberately no "Never". */
enum class ArchiveAfter(val label: String, val millis: Long) {
    TwelveHours("12 hours", TimeUnit.HOURS.toMillis(12)),
    OneDay("1 day", TimeUnit.DAYS.toMillis(1)),
    ThreeDays("3 days", TimeUnit.DAYS.toMillis(3)),
    SevenDays("7 days", TimeUnit.DAYS.toMillis(7)),
    ThirtyDays("30 days", TimeUnit.DAYS.toMillis(30)),
}
