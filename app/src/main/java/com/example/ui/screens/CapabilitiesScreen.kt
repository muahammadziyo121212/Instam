package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.MidnightSurface

private data class CapabilityGroup(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val examples: List<String>
)

@Composable
fun CapabilitiesScreen(
    onRunCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val groups = listOf(
        CapabilityGroup(
            title = "Ovoz va Media boshqaruvi",
            description = "Musiqa va tizim ovozini qo‘lsiz boshqaring",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            examples = listOf("Ovozni ko‘tar", "Ovozni pasaytir", "Ovozni 50 foizga qo‘y", "Musiqani to‘xtat")
        ),
        CapabilityGroup(
            title = "Budilnik, Taymer va Vaqt",
            description = "Soat va eslatma taymerlarini tez o‘rnating",
            icon = Icons.Rounded.Alarm,
            examples = listOf("Soat necha?", "5 daqiqa taymer qo‘y", "Ertalab 7 ga budilnik qo‘y")
        ),
        CapabilityGroup(
            title = "Tizim va Ilovalar",
            description = "Sozlamalar va foydali vositalarni oching",
            icon = Icons.Rounded.Settings,
            examples = listOf("Wi-Fi sozlamalarini och", "Bluetooth sozlamalarini och", "Kalkulyatorni och")
        ),
        CapabilityGroup(
            title = "Qidiruv, Xarita va YouTube",
            description = "Shaxsiy maʼlumotlarsiz tezkor internet amallari",
            icon = Icons.Rounded.Public,
            examples = listOf("Toshkent xaritasi", "YouTube da tabiat videolari", "Sunʼiy intellekt haqida qidir")
        ),
        CapabilityGroup(
            title = "Qurilma holati",
            description = "Quvvat va tizim maʼlumotini bilib oling",
            icon = Icons.Rounded.BatteryChargingFull,
            examples = listOf("Batareya necha foiz?", "Bugun sana necha?")
        )
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "cap_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
            ) {
                Text(
                    text = "JARVIS IMKONIYATLARI",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Istalgan buyruqni bosib darhol sinab ko‘ring",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(items = groups, key = { it.title }) { group ->
            CapabilityGroupCard(
                group = group,
                onRunCommand = onRunCommand,
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item(key = "forbidden_card") {
            BlockedCapabilitiesCard(modifier = Modifier.widthIn(max = 680.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CapabilityGroupCard(
    group: CapabilityGroup,
    onRunCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MidnightSurface),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = group.icon,
                    contentDescription = null,
                    tint = ArcCyan,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                group.examples.forEach { command ->
                    AssistChip(
                        onClick = { onRunCommand(command) },
                        modifier = Modifier.testTag("cap_chip_${command.hashCode()}"),
                        label = { Text(command) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = ElevatedSlate,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.dp, BorderSlate)
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockedCapabilitiesCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = AlertCrimsonBg),
        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideocamOff,
                    contentDescription = null,
                    tint = AlertCrimson
                )
                Text(
                    text = "Doimiy bloklangan amallar",
                    style = MaterialTheme.typography.titleMedium,
                    color = AlertCrimson
                )
            }
            val blockedList = listOf(
                "Kamera, suratga olish, video yozish va chiroq (fonar)",
                "Kontaktlar ro‘yxati va qo‘ng‘iroqlar tarixi",
                "SMS xabarlar, galereya va shaxsiy fayllar",
                "Aniq GPS joylashuv kuzatuvi"
            )
            blockedList.forEach { line ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = AlertCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
