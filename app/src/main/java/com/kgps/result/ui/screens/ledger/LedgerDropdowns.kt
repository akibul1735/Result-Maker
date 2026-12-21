package com.kgps.result.ui.screens.ledger

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * পুনঃব্যবহারযোগ্য Material 3 Dropdown — একাধিক অপশন থেকে সহজে নির্বাচনের জন্য।
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> LedgerSelectDropdown(
    label: String,
    options: List<T>,
    selectedOption: T?,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "নির্বাচন করুন",
    enabled: Boolean = true,
    supportingText: ((T) -> String?)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = selectedOption?.let(optionLabel).orEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = if (label.isNotBlank()) ({ Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }) else null,
            placeholder = { Text(placeholder, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            shape = RoundedCornerShape(12.dp),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                val sub = supportingText?.invoke(opt)
                DropdownMenuItem(
                    text = {
                        if (!sub.isNullOrBlank()) {
                            androidx.compose.foundation.layout.Column {
                                Text(optionLabel(opt), fontSize = 13.5.sp)
                                Text(sub, fontSize = 11.sp, color = com.kgps.result.ui.theme.SlateMuted)
                            }
                        } else {
                            Text(optionLabel(opt), fontSize = 13.5.sp)
                        }
                    },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

/**
 * তালিকা থেকে নির্বাচন অথবা সরাসরি কাস্টম লেখা — উভয়ই সমর্থনকারী Editable Dropdown।
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerEditableDropdown(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "বাছাই করুন বা লিখুন"
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it) },
            singleLine = true,
            label = if (label.isNotBlank()) ({ Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }) else null,
            placeholder = { Text(placeholder, fontSize = 12.5.sp) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(12.dp),
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                .fillMaxWidth()
        )
        val filtered = remember(options, value) {
            val q = value.trim().lowercase()
            if (q.isBlank()) options else options.filter { it.lowercase().contains(q) }.ifEmpty { options }
        }
        if (filtered.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                filtered.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt, fontSize = 13.5.sp) },
                        onClick = {
                            onValueChange(opt)
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                    )
                }
            }
        }
    }
}
