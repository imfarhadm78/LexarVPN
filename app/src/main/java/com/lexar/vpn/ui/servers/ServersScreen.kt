package com.lexar.vpn.ui.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.lexar.vpn.ui.components.GlassCard
import com.lexar.vpn.ui.theme.BackgroundGradientEnd
import com.lexar.vpn.ui.theme.BackgroundGradientStart
import com.lexar.vpn.ui.theme.Primary
import com.lexar.vpn.ui.theme.TextPrimary
import com.lexar.vpn.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServersScreen(
    onNavigateToAddServer: () -> Unit,
    onSelectServer: (String) -> Unit,
    viewModel: ServersViewModel = hiltViewModel()
) {
    val configs by viewModel.configs.collectAsState()
    val sortByPing by viewModel.sortByPing.collectAsState()
    val pings by viewModel.pings.collectAsState()

    val sortedConfigs = if (sortByPing) {
        configs.sortedBy { pings[it.id] ?: Int.MAX_VALUE }
    } else {
        configs
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(BackgroundGradientStart, BackgroundGradientEnd)
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            TopAppBar(
                title = {
                    Text(
                        text = "Servers",
                        color = TextPrimary,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 4.sp
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSortByPing() }) {
                        Icon(
                            imageVector = Icons.Default.Sort,
                            contentDescription = "Sort",
                            tint = if (sortByPing) Primary else TextSecondary
                        )
                    }
                    IconButton(onClick = { viewModel.testAllPings() }) {
                        Text(
                            text = "Ping",
                            color = Primary,
                            fontSize = 12.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )

            // Server List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }

                items(sortedConfigs) { config ->
                    ServerItem(
                        serverName = config.name,
                        ping = pings[config.id],
                        isBuiltIn = config.isBuiltIn,
                        isSelected = false,
                        onClick = { onSelectServer(config.id) },
                        onDelete = if (!config.isBuiltIn) {
                            { viewModel.deleteConfig(config.id) }
                        } else null
                    )
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }

        // Floating Action Button
        FloatingActionButton(
            onClick = onNavigateToAddServer,
            containerColor = Primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Server",
                tint = Color.White
            )
        }
    }
}

@Composable
fun ServerItem(
    serverName: String,
    ping: Int?,
    isBuiltIn: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = serverName,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (isBuiltIn) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Built-in",
                            color = Primary,
                            fontSize = 10.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Primary.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (ping != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$ping ms",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = Color.Red.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}
