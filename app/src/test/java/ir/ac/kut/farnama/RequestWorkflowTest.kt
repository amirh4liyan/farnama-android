package ir.ac.kut.farnama

import ir.ac.kut.farnama.domain.*

import org.junit.Assert.*
import org.junit.Test

class RequestWorkflowTest {
    @Test fun applicantMustConfirmFirst() {
        val workflow = RequestWorkflow(false, emptyList())
        assertEquals(RequestStage.APPLICANT, workflow.current)
        assertFalse((1..5).any { workflow.canRecord(it) })
    }

    @Test fun onlyNextStageMayAct() {
        val decisions = mutableListOf<ReviewDecision>()
        for (stage in 2..5) {
            val workflow = RequestWorkflow(true, decisions)
            assertEquals(listOf(stage), (1..5).filter { workflow.canRecord(it) })
            decisions += ReviewDecision(stage, true, "")
        }
        val finished = RequestWorkflow(true, decisions)
        assertNull(finished.current)
        assertTrue(RequestStage.entries.all { finished.status(it) == StageStatus.DONE })
        assertFalse((1..5).any { finished.canRecord(it) })
    }

    @Test fun rejectionStopsLaterStages() {
        val workflow = RequestWorkflow(true, listOf(
            ReviewDecision(2, true, ""), ReviewDecision(3, false, "رد")
        ))
        assertEquals(StageStatus.REJECTED, workflow.status(RequestStage.ADVISOR))
        assertEquals(StageStatus.STOPPED, workflow.status(RequestStage.CULTURAL))
        assertFalse((1..5).any { workflow.canRecord(it) })
    }
}
