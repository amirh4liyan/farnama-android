package ir.ac.kut.farnama

import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow

internal fun persianMinutes() = flow {
    val clock = SimpleDateFormat("yyyyMMddHHmm", ULocale("fa_IR@calendar=persian"))
    while (true) {
        emit(clock.format(Date()))
        delay(60_000L - System.currentTimeMillis() % 60_000L)
    }
}
