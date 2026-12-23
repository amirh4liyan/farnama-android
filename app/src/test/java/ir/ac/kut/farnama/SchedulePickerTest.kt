package ir.ac.kut.farnama

import ir.ac.kut.farnama.ui.requests.SchedulePicker

import org.junit.Assert.*
import org.junit.Test

class SchedulePickerTest {
    @Test fun guidedFlowFollowsTheFormAndStopsAfterEndTime() {
        val fields = generateSequence(SchedulePicker.StartDate) { it.next(true) }.take(5).toList()
        assertEquals(listOf(SchedulePicker.StartDate, SchedulePicker.StartTime,
            SchedulePicker.EndDate, SchedulePicker.EndTime), fields)
    }

    @Test fun onlyTappingStartDateBeginsTheSequence() {
        assertEquals(listOf(SchedulePicker.StartDate), SchedulePicker.entries.filter { it.startsSequence })
        SchedulePicker.entries.drop(1).forEach { assertNull(it.next(it.startsSequence)) }
    }
}
