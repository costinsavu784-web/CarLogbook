package com.carlogbook.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.carlogbook.app.R

/**
 * A drop-down list you can type into to narrow it down. Shows [selected] when closed; typing
 * filters the options by their label and detail, ignoring case. [optionKey] identifies options
 * so the shown text resets when the selection changes from outside.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SearchableDropdown(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionDetail: (T) -> String = { "" },
    enabled: Boolean = true,
    placeholder: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(selected?.let(optionLabel) ?: "") }
    // Picking a new brand clears the model below it: show the new state, not old typing.
    LaunchedEffect(selected) { query = selected?.let(optionLabel) ?: "" }

    val showingSelection = selected != null && query == optionLabel(selected)
    val filtered = if (showingSelection || query.isBlank()) options else options.filter {
        optionLabel(it).contains(query.trim(), ignoreCase = true) ||
            optionDetail(it).contains(query.trim(), ignoreCase = true)
    }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                expanded = true
            },
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            singleLine = true,
            enabled = enabled,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = {
                expanded = false
                // Leaving the list without picking puts the current choice back.
                query = selected?.let(optionLabel) ?: ""
            }
        ) {
            if (filtered.isEmpty()) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.search_no_match), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = {},
                    enabled = false
                )
            }
            filtered.forEach { option ->
                val detail = optionDetail(option)
                DropdownMenuItem(
                    text = {
                        if (detail.isEmpty()) {
                            Text(optionLabel(option))
                        } else {
                            androidx.compose.foundation.layout.Column {
                                Text(optionLabel(option))
                                Text(
                                    detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        query = optionLabel(option)
                        onSelect(option)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
