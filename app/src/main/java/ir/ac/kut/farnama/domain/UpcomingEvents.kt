package ir.ac.kut.farnama.domain

// Dates and times are zero-padded. Normalize both Persian and Latin digits before comparing.
private fun String.digitsKey() = mapNotNull { it.digitToIntOrNull() }.joinToString("")

internal fun upcomingEvents(requests: List<EventRequest>, now: String): List<EventRequest> {
    val current = now.digitsKey()
    return requests.mapNotNull { request ->
        if (RequestWorkflow(request.confirmation != null, request.reviews).current != null) return@mapNotNull null
        val date = request.startDate.digitsKey()
        val time = request.startTime.digitsKey()
        if (date.length != 8 || (time.isNotEmpty() && time.length != 4)) return@mapNotNull null
        // Keep events without a published time visible throughout their start day.
        val start = date + time.ifEmpty { "2359" }
        if (start >= current) start to request else null
    }.sortedBy { it.first }.map { it.second }
}
