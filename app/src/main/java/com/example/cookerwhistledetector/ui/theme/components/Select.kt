package com.example.cookerwhistledetector.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

data class SelectOption<T>(val label: String, val value: T) {}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectInput(
    modifier: Modifier = Modifier,
    selectedItem: SelectOption<T>,
    onOptionSelected: (SelectOption<T>) -> Unit,
    options: List<SelectOption<T>>,
    disabled: Boolean = false
) {
    var isExpanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = isExpanded,
        onExpandedChange = { isExpanded = it },
        modifier = modifier
    ) {
        TextField(
            value = selectedItem.label,
            onValueChange = {}, // Read-only, so no-op
            readOnly = true,
            label = { Text("Select Target count") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
            colors = ExposedDropdownMenuDefaults.textFieldColors(
                disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
                disabledTextColor = MaterialTheme.colorScheme.primary
            ),
            enabled = disabled,
            modifier = Modifier
                .background(Color.White)
                .menuAnchor(
                    MenuAnchorType.PrimaryNotEditable,
                    !disabled
                ) // This is important
        )
        ExposedDropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            modifier = Modifier.background(
                MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            options.forEach { selectionOption ->
                DropdownMenuItem(
                    onClick = {
                        onOptionSelected(selectionOption)
                        isExpanded = false
                    },
                    text = { Text(text = selectionOption.label) }
                )
            }
        }
    }

}