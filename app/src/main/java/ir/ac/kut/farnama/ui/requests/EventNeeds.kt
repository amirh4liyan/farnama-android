package ir.ac.kut.farnama.ui.requests

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.ac.kut.farnama.*
import ir.ac.kut.farnama.domain.*
import java.util.Locale

@Composable
internal fun EventNeedsForm(
    needs: EventNeeds,
    validationAttempt: Int,
    onSelectionChange: (Set<String>) -> Unit,
    onDetailChange: (String, String) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(listOf(needSections.first().title)) }
    val publicityHeader = remember { BringIntoViewRequester() }
    LaunchedEffect(validationAttempt) {
        if (validationAttempt > 0 && !needs.hasPublicity()) {
            if (publicityTitle !in expanded) expanded = expanded + publicityTitle
            withFrameNanos { }
            publicityHeader.bringIntoView()
        }
    }
    val activeFields = remember(needs.selected, expanded) {
        needSections.filter { it.title in expanded }.flatMap { section ->
            section.options.filter { section.keyFor(it) in needs.selected }.flatMap { it.fields }
        }
    }
    val focus = remember { needSections.flatMap { it.options }.flatMap { it.fields }.associateWith { FocusRequester() } }
    needSections.forEach { section ->
        val open = section.title in expanded
        val count = section.options.count { section.keyFor(it) in needs.selected }
        ExpandableCard(
            title = if (section == publicitySection) "$publicityTitle *" else section.title,
            subtitle = if (section == publicitySection) "حداقل یک روش را انتخاب کنید" else "",
            headerModifier = if (section == publicitySection) Modifier.bringIntoViewRequester(publicityHeader) else Modifier,
            expanded = open,
            toggle = { expanded = if (open) expanded - section.title else expanded + section.title },
            action = {
                if (!open && count > 0) {
                    val status = if (section.options.size == 1) "✓" else
                        String.format(Locale.forLanguageTag("fa-IR"), "%d مورد", count)
                    Text(status, style = MaterialTheme.typography.labelLarge)
                }
            }
        ) {
            section.options.forEach { option ->
                val id = section.keyFor(option)
                val checked = id in needs.selected
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(checked, role = Role.Checkbox) { enabled ->
                            val selected = if (enabled) needs.selected + id else needs.selected - id
                            onSelectionChange(selected)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Checkbox(checked, onCheckedChange = null)
                    Text(option.label, Modifier.padding(vertical = 8.dp))
                }
                if (checked || option.showWhenUnchecked) option.fields.forEach { field ->
                    val index = activeFields.indexOf(field)
                    val previous = activeFields.getOrNull(index - 1)
                    val next = if (index >= 0) activeFields.getOrNull(index + 1) else null
                    Entry(
                        enabled = checked,
                        label = field.label,
                        hint = if (field.numeric) "تعداد را وارد کنید" else field.label,
                        value = needs.details[field.label].orEmpty(),
                        update = { input ->
                            val value = if (field.numeric) input.filter { it.isDigit() } else input
                            onDetailChange(field.label, value)
                        },
                        keyboard = if (field.numeric) KeyboardType.Number else KeyboardType.Text,
                        requester = focus.getValue(field),
                        previous = previous?.let { { focus.getValue(it).requestFocus() } },
                        advance = next?.let { { focus.getValue(it).requestFocus() } }
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
internal fun EventNeedsSummary(needs: EventNeeds) {
    Text("امکانات", style = MaterialTheme.typography.titleLarge)
    if (needs.selected.isEmpty()) Text("موردی انتخاب نشده است")
    needSections.forEach { section ->
        val selected = section.options.filter { section.keyFor(it) in needs.selected }
        if (selected.isNotEmpty()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(section.title, style = MaterialTheme.typography.titleMedium)
                Column(
                    Modifier.fillMaxWidth().padding(start = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selected.forEach { option ->
                        if (option.fields.size != 1) Text("• ${option.label}")
                        option.fields.forEach { field ->
                            val value = needs.details[field.label].orEmpty().ifBlank { "وارد نشده" }
                            Text("${field.label}: $value")
                        }
                    }
                }
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
        }
    }
}
