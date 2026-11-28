package ai.antigem.A_N.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.A_N.slots.SkillSlot
import ai.antigem.A_N.slots.ToolSlot
import ai.antigem.A_N.ui.theme.NeonPurple
import ai.antigem.A_N.ui.theme.SurfaceElevated
import ai.antigem.A_N.ui.theme.TextPrimary
import ai.antigem.A_N.ui.theme.TextSecondary
import ai.antigem.A_N.ui.viewmodel.MainViewModel
import java.util.UUID

/** Side slots: add tools and skills from the UI, never by editing code. */
@Composable
fun SlotsScreen(viewModel: MainViewModel) {
    val pack by viewModel.slotPack.collectAsState()
    var name by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("open_app") }
    var app by remember { mutableStateOf("") }
    var params by remember { mutableStateOf("") }
    var skillName by remember { mutableStateOf("") }
    var skillTrigger by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenHeader("Side slots", "Add tools and skills without editing code") }

        item {
            AppCard {
                Text("New tool slot", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Action") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = app, onValueChange = { app = it }, label = { Text("App / package") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = params, onValueChange = { params = it }, label = { Text("Parameters") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addSlot(
                                ToolSlot(UUID.randomUUID().toString(), name.trim(), "🧩", action.trim(), app.trim(), params.trim())
                            )
                            name = ""; app = ""; params = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                ) { Text("Add tool slot", color = TextPrimary) }
            }
        }

        items(pack.slots, key = { it.id }) { slot ->
            Surface(color = SurfaceElevated, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("${slot.icon} ${slot.name}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("${slot.action} · ${slot.app} · ${slot.params}", color = TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Button(onClick = { viewModel.runSlot(slot) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)) {
                            Text("Run", color = TextPrimary, fontSize = 12.sp)
                        }
                        Spacer(Modifier.padding(4.dp))
                        OutlinedButton(onClick = { viewModel.removeSlot(slot.id) }) {
                            Text("Delete", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            AppCard {
                Text("New skill", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = skillName, onValueChange = { skillName = it }, label = { Text("Skill name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = skillTrigger, onValueChange = { skillTrigger = it }, label = { Text("Trigger phrase") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    if (skillName.isNotBlank()) {
                        val ids = pack.slots.filter { it.enabled }.map { it.id }
                        viewModel.addSkill(SkillSlot(UUID.randomUUID().toString(), skillName.trim(), skillTrigger.trim(), ids))
                        skillName = ""; skillTrigger = ""
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)) {
                    Text("Add skill using all tool slots", color = TextPrimary)
                }
            }
        }

        items(pack.skills, key = { it.id }) { skill ->
            Surface(color = SurfaceElevated, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("⚡ ${skill.name}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("\"${skill.trigger}\" · ${skill.steps.size} steps", color = TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Button(onClick = { viewModel.runSkill(skill) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)) {
                            Text("Run", color = TextPrimary, fontSize = 12.sp)
                        }
                        Spacer(Modifier.padding(4.dp))
                        OutlinedButton(onClick = { viewModel.removeSkill(skill.id) }) {
                            Text("Delete", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.importSlots(viewModel.exportSlots()) }) {
                    Text("Export ready", color = TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}
