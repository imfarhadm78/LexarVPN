package com.lexar.vpn.ui.addserver

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexar.vpn.data.model.VpnEngine
import com.lexar.vpn.ui.components.GlassCard
import com.lexar.vpn.ui.theme.Primary
import com.lexar.vpn.ui.theme.TextPrimary
import com.lexar.vpn.ui.theme.TextSecondary
import java.io.BufferedReader
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualImportScreen(
    viewModel: AddServerViewModel
) {
    val serverName by viewModel.serverName.collectAsState()
    val selectedEngine by viewModel.selectedEngine.collectAsState()
    val configText by viewModel.configText.collectAsState()
    val importResult by viewModel.importResult.collectAsState()

    val context = LocalContext.current

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.use { inputStream ->
                val reader = BufferedReader(InputStreamReader(inputStream))
                val content = reader.readText()
                viewModel.updateConfigText(content)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Server Name
        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = serverName,
                onValueChange = { viewModel.updateServerName(it) },
                label = { Text("Server Name", color = TextSecondary) },
                placeholder = { Text("e.g., My VPN Server", color = TextSecondary.copy(alpha = 0.5f)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Engine Selection
        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            var expanded by remember { mutableStateOf(false) }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
                modifier = Modifier.padding(8.dp)
            ) {
                OutlinedTextField(
                    value = if (selectedEngine == VpnEngine.WIREGUARD) "WireGuard" else "AmneziaWG",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Engine", color = TextSecondary) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("WireGuard") },
                        onClick = {
                            viewModel.updateSelectedEngine(VpnEngine.WIREGUARD)
                            expanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("AmneziaWG") },
                        onClick = {
                            viewModel.updateSelectedEngine(VpnEngine.AMNEZIAWG)
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Config Text Input
        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = configText,
                onValueChange = { viewModel.updateConfigText(it) },
                label = { Text("Config Content", color = TextSecondary) },
                placeholder = { Text("Paste WireGuard/AmneziaWG config here", color = TextSecondary.copy(alpha = 0.5f)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Import from File Button
        TextButton(
            onClick = { filePickerLauncher.launch("*/*") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Import from File",
                color = Primary,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Import Button
        TextButton(
            onClick = { viewModel.importConfig() },
            modifier = Modifier.fillMaxWidth(),
            enabled = importResult !is ImportResult.Loading
        ) {
            Text(
                text = when (importResult) {
                    is ImportResult.Loading -> "Importing…"
                    else -> "Import Config"
                },
                color = if (importResult is ImportResult.Loading) TextSecondary else Primary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        // Error Message
        if (importResult is ImportResult.Error) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = (importResult as ImportResult.Error).message,
                color = Color.Red,
                fontSize = 14.sp
            )
        }
    }
}
