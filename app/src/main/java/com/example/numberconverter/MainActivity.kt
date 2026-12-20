package com.example.numberconverter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface { ConverterScreen() } } }
    }
}

@Composable
fun ConverterScreen() {
    var type by remember { mutableStateOf(InputType.DECIMAL) }
    var input by remember { mutableStateOf("") }
    val result = remember(type, input) { Converter.convert(type, input) }
    val clipboard = LocalClipboardManager.current

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Number System Converter", style = MaterialTheme.typography.headlineSmall)
        Text("Input type", style = MaterialTheme.typography.labelLarge)

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InputType.values().forEach {
                FilterChip(
                    selected = it == type,
                    onClick = { type = it; input = "" },
                    label = { Text(it.label) }
                )
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Enter ${type.label}") },
            placeholder = { Text(type.hint) },
            isError = result.error != null,
            supportingText = result.error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )

        result.rows.forEach { (label, value) ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        SelectionContainer {
                            Text(value, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    TextButton(onClick = { clipboard.setText(AnnotatedString(value)) }) { Text("Copy") }
                }
            }
        }
    }
}
