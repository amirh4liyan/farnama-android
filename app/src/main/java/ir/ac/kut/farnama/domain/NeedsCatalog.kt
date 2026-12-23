package ir.ac.kut.farnama.domain

internal data class NeedDetail(val label: String, val numeric: Boolean = false)
internal data class NeedOption(
    val label: String,
    val fields: List<NeedDetail> = emptyList(),
    val showWhenUnchecked: Boolean = false
)
internal data class NeedSection(val title: String, val options: List<NeedOption>)

private fun other(label: String) = NeedOption("سایر", listOf(NeedDetail(label)))
private fun counted(label: String) = NeedOption(label, listOf(NeedDetail("تعداد $label", numeric = true)))

internal const val publicityTitle = "نحوه اطلاع‌رسانی"
internal val needSections = listOf(
    NeedSection(publicityTitle, listOf(
        NeedOption("پوستر"), NeedOption("بنر"), NeedOption("سایت"), NeedOption("پیامک"),
        NeedOption("پیام‌رسان‌های رسمی دانشگاه"),
        other("سایر روش‌های اطلاع‌رسانی")
    )),
    NeedSection("امکانات صوتی تصویری", listOf(
        NeedOption("سیستم صوتی"),
        NeedOption("ویدئو پروژکتور"),
        NeedOption("پرده نمایش"),
        NeedOption("عکاسی"),
        NeedOption("فیلم‌برداری"),
        NeedOption("پخش کلیپ تهیه شده توسط انجمن"),
        NeedOption("پخش کلیپ تهیه شده توسط مدعو"),
        other("سایر امکانات صوتی تصویری")
    )),
    NeedSection("فضاسازی", listOf(
        NeedOption("سن"), NeedOption("اسپیس"), counted("میز"), counted("صندلی"), counted("تریبون"),
        other("سایر موارد فضاسازی")
    )),
    NeedSection("ایاب و ذهاب", listOf(
        NeedOption("سرویس ایاب و ذهاب دانشجویی", listOf(
            NeedDetail("تعداد دانشجویان", numeric = true), NeedDetail("مبدأ"), NeedDetail("مقصد")
        ), showWhenUnchecked = true)
    ))
)

internal fun NeedSection.keyFor(option: NeedOption) = "$title/${option.label}"

internal val publicitySection = needSections.first { it.title == publicityTitle }

internal fun EventNeeds.hasPublicity() = publicitySection.options.any { publicitySection.keyFor(it) in selected }

internal fun EventNeeds.selectedOnly(): EventNeeds {
    val labels = needSections.flatMap { section ->
        section.options.filter { section.keyFor(it) in selected }.flatMap { it.fields }
    }.map { it.label }.toSet()
    return copy(details = details.filterKeys { it in labels })
}
