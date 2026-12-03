package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.TvUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TvAccent
import com.example.ui.theme.TvBg
import com.example.ui.theme.TvBlue
import com.example.ui.theme.TvBorder
import com.example.ui.theme.TvCard
import com.example.ui.theme.TvLiveRed
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@Composable
fun PlaylistsScreen(
    state: TvUiState,
    onImportUrl: (url: String, name: String) -> Unit,
    onImportText: (rawText: String) -> Unit,
    onImportFileUri: (android.net.Uri, String) -> Unit,
    onLoadBrazilPreset: () -> Unit,
    onLoadPortuguesePreset: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var streamUrl by remember { mutableStateOf("") }
    var channelName by remember { mutableStateOf("") }
    var rawText by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFileUri(uri, "Lista Local M3U")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1-Tap Public Lists
        item {
            SectionCard(title = "Listas Abertas (1 Toque)") {
                Text(
                    text = "Carregue canais abertos públicos instantaneamente:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PresetButtonCard(
                        title = stringResource(R.string.preset_brasil_title),
                        subtitle = stringResource(R.string.preset_brasil_subtitle),
                        accent = TvAccent,
                        enabled = !state.isImporting,
                        onClick = onLoadBrazilPreset,
                        modifier = Modifier.weight(1f).testTag("preset_brazil_card")
                    )
                    PresetButtonCard(
                        title = stringResource(R.string.preset_portuguese_title),
                        subtitle = stringResource(R.string.preset_portuguese_subtitle),
                        accent = TvBlue,
                        enabled = !state.isImporting,
                        onClick = onLoadPortuguesePreset,
                        modifier = Modifier.weight(1f).testTag("preset_portuguese_card")
                    )
                }
            }
        }

        // Import URL
        item {
            SectionCard(title = stringResource(R.string.action_import_url)) {
                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it },
                    label = { Text("Link .m3u / .m3u8 ou stream direto") },
                    placeholder = { Text("https://exemplo.com/lista.m3u8") },
                    singleLine = true,
                    colors = tvTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_url_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = channelName,
                    onValueChange = { channelName = it },
                    label = { Text("Nome do canal ou lista (opcional)") },
                    placeholder = { Text("Ex: TV Aberta HD") },
                    singleLine = true,
                    colors = tvTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_name_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onImportUrl(streamUrl, channelName)
                        streamUrl = ""
                        channelName = ""
                    },
                    enabled = streamUrl.isNotBlank() && !state.isImporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TvAccent,
                        contentColor = Color(0xFF021A0E)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("import_url_submit")
                ) {
                    if (state.isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF021A0E)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Importando…", fontWeight = FontWeight.ExtraBold)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Baixar e Importar", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Local File Picker (Zero-permission SAF)
        item {
            SectionCard(title = stringResource(R.string.action_import_file)) {
                OutlinedButton(
                    onClick = {
                        filePickerLauncher.launch(arrayOf("*/*"))
                    },
                    enabled = !state.isImporting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("import_local_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = TvAccent
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Escolher arquivo .m3u / .m3u8 do aparelho", color = TvTextPrimary)
                }
            }
        }

        // Paste #EXTM3U text
        item {
            SectionCard(title = stringResource(R.string.action_import_text)) {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Cole #EXTM3U ou links http/https") },
                    placeholder = { Text("#EXTM3U\n#EXTINF:-1,Meu Canal\nhttps://servidor.com/live.m3u8") },
                    minLines = 3,
                    maxLines = 6,
                    colors = tvTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_raw_text_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        onImportText(rawText)
                        rawText = ""
                    },
                    enabled = rawText.isNotBlank() && !state.isImporting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("import_raw_text_submit")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = TvBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Processar Texto #EXTM3U", color = TvTextPrimary)
                }
            }
        }

        // Diagnostics & Clear
        item {
            SectionCard(title = "Diagnóstico & Gerenciamento (${state.channels.size} canais)") {
                if (state.diagnosticSummary != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TvBg,
                        border = BorderStroke(1.dp, TvBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = state.diagnosticSummary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = TvAccent,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRunDiagnostics,
                        enabled = state.channels.isNotEmpty() && !state.isDiagnosing,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("run_diagnostics_button")
                    ) {
                        if (state.isDiagnosing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = TvAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MedicalServices,
                                contentDescription = null,
                                tint = TvAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_test_signals), color = TvTextPrimary)
                    }

                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        enabled = state.channels.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("clear_channels_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = TvLiveRed,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_clear_all), color = TvLiveRed)
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = TvSurface,
            titleContentColor = TvTextPrimary,
            textContentColor = TvTextSecondary,
            title = { Text("Limpar todos os canais?") },
            text = { Text("Isso removerá os ${state.channels.size} canais importados do armazenamento local.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    }
                ) {
                    Text("Limpar", color = TvLiveRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancelar", color = TvTextPrimary)
                }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TvSurface,
        border = BorderStroke(1.dp, TvBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TvTextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun PresetButtonCard(
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TvCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TvTextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun tvTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = TvAccent,
    unfocusedBorderColor = TvBorder,
    focusedTextColor = TvTextPrimary,
    unfocusedTextColor = TvTextPrimary,
    focusedLabelColor = TvAccent,
    unfocusedLabelColor = TvTextSecondary,
    cursorColor = TvAccent
)
