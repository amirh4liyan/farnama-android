package ir.ac.kut.farnama.domain

internal enum class RequestStage(val number: Int, val title: String) {
    APPLICANT(1, "مرحله ۱ - تکمیل درخواست توسط متقاضی"),
    SECRETARY(2, "مرحله ۲ - تأیید دبیر انجمن"),
    ADVISOR(3, "مرحله ۳ - تأیید استاد مشاور"),
    CULTURAL(4, "مرحله ۴ - نظر معاونت فرهنگی"),
    STUDENT(5, "مرحله ۵ - نظر معاونت دانشجویی")
}

internal data class ReviewDecision(val stage: Int, val approved: Boolean, val note: String)

internal enum class StageStatus(val label: String) {
    CURRENT("مرحله فعلی"), WAITING("در انتظار"), DONE("انجام شد"),
    REJECTED("رد شد"), STOPPED("متوقف")
}

internal class RequestWorkflow(confirmed: Boolean, decisions: List<ReviewDecision>) {
    private val byStage = decisions.associateBy { it.stage }
    val current = if (!confirmed) RequestStage.APPLICANT else
        RequestStage.entries.drop(1).firstOrNull { byStage[it.number]?.approved != true }
    val rejected = current != null && byStage[current.number]?.approved == false

    fun status(stage: RequestStage): StageStatus = when {
        current == null || stage.number < current.number -> StageStatus.DONE
        stage == current -> if (rejected) StageStatus.REJECTED else StageStatus.CURRENT
        rejected -> StageStatus.STOPPED
        else -> StageStatus.WAITING
    }

    fun canRecord(stage: Int) = !rejected && current != RequestStage.APPLICANT && current?.number == stage
}
