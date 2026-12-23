package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ReplayLeakageGuard
import com.example.core.TimestampUtil
import com.example.data.model.BiasObservation
import com.example.data.model.JournalEntry
import com.example.data.model.ResearchExperiment
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.InfoTeal
import com.example.ui.theme.AmberWarning

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResearchJournalScreen(
    journalEntries: List<JournalEntry>,
    experiments: List<ResearchExperiment>,
    onAddJournal: (JournalEntry) -> Unit,
    onAddExPostAnnotation: (entryId: String, annotation: String, lesson: String, ruleFollowed: Boolean) -> Unit,
    onDeleteJournal: (String) -> Unit,
    onAddExperiment: (ResearchExperiment) -> Unit,
    onDeleteExperiment: (String) -> Unit,
    onOpenQuantLab: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }

    // Journal composer state
    var jSymbol by remember { mutableStateOf("EUR/USD") }
    var jType by remember { mutableStateOf("IDEA") }
    var jThesis by remember { mutableStateOf("") }
    var jEmotion by remember { mutableStateOf("NEUTRAL") }
    var jRuleFollowed by remember { mutableStateOf(true) }
    var showJournalForm by remember { mutableStateOf(false) }

    // Experiment composer state
    var eTitle by remember { mutableStateOf("") }
    var eSymbol by remember { mutableStateOf("EUR/USD") }
    var eHypothesis by remember { mutableStateOf("") }
    var eAssumptions by remember { mutableStateOf("") }
    var eSample by remember { mutableStateOf("") }
    var eWalkForward by remember { mutableStateOf("") }
    var eRiskLimits by remember { mutableStateOf("") }
    var showExpForm by remember { mutableStateOf(false) }

    // Replay guard demo state
    val nowMs = remember { System.currentTimeMillis() }
    val sampleGuard = remember(journalEntries.size) {
        ReplayLeakageGuard.filterExAnteItems(
            cutoffEpochMs = nowMs - 86_400_000L,
            itemTimestampsMs = listOf(nowMs - 172_800_000L, nowMs - 90_000_000L, nowMs - 10_000L)
        )
    }

    // Neutral, non-diagnostic bias telemetry
    val biasObservations = remember(journalEntries) {
        val list = mutableListOf<BiasObservation>()
        val fomoCount = journalEntries.count { it.emotionTag == "FOMO_RISK" }
        if (fomoCount > 0) {
            list.add(BiasObservation("Urgency / FOMO Tag Pattern", fomoCount, "$fomoCount journal entry(s) tagged with urgency/FOMO awareness.", "Did you wait for pre-defined confirmation before documenting the thesis?"))
        }
        val ruleBreaks = journalEntries.count { !it.ruleFollowed }
        if (ruleBreaks > 0) {
            list.add(BiasObservation("Rule Deviation Notes", ruleBreaks, "$ruleBreaks entry(s) recorded as deviating from personal checklist.", "Review which checklist step was skipped and whether fatigue played a role."))
        }
        val replayCount = journalEntries.count { it.entryType == "REPLAY" }
        list.add(BiasObservation("Replay Practice Cadence", replayCount, "$replayCount ex-ante replay record(s) logged with leakage guardrail.", "Separating pre-outcome reasoning from hindsight reduces outcome bias."))
        val postMortemCount = journalEntries.count { it.exPostAnnotation.isNotBlank() }
        list.add(BiasObservation("Post-Outcome Review Completion", postMortemCount, "$postMortemCount of ${journalEntries.size} entries contain separate ex-post annotations.", "Compare original hypothesis assumptions against actual data changes."))
        list
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Journal & Research Lab", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Replay Guardrail, Experiments & Bias Observations", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("journal_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(pad)
        ) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Journal (${journalEntries.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Experiments (${experiments.size})") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Bias Check") })
            }

            when (tab) {
                0 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = BullishGreen, modifier = Modifier.size(18.dp))
                                    Text("Ex-Ante / Ex-Post Replay Guardrail", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("Original thesis text is immutable in Firestore after creation. Later observations are stored separately in ex-post annotations.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(sampleGuard.reason, style = MaterialTheme.typography.labelSmall, color = InfoTeal)
                                OutlinedButton(onClick = { showJournalForm = !showJournalForm }, modifier = Modifier.fillMaxWidth().testTag("journal_toggle_form")) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (showJournalForm) "Close Entry Form" else "New Journal / Replay Entry")
                                }
                            }
                        }
                    }

                    if (showJournalForm) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = jSymbol, onValueChange = { jSymbol = it.uppercase() }, label = { Text("Symbol") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("IDEA", "REPLAY", "POST_MORTEM", "RESEARCH_NOTE").forEach { t ->
                                            FilterChip(selected = jType == t, onClick = { jType = t }, label = { Text(t.replace("_", " ")) })
                                        }
                                    }
                                    OutlinedTextField(value = jThesis, onValueChange = { jThesis = it }, label = { Text("Immutable Ex-Ante Thesis") }, minLines = 3, modifier = Modifier.fillMaxWidth().testTag("journal_thesis_input"))
                                    Text("Context Tag (neutral self-observation):", style = MaterialTheme.typography.labelSmall)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("NEUTRAL", "CONFIDENT", "HESITANT", "FOMO_RISK", "FATIGUED", "DISCIPLINED").forEach { e ->
                                            FilterChip(selected = jEmotion == e, onClick = { jEmotion = e }, label = { Text(e.replace("_", " ")) })
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Followed personal research checklist?", style = MaterialTheme.typography.bodySmall)
                                        Switch(checked = jRuleFollowed, onCheckedChange = { jRuleFollowed = it })
                                    }
                                    Button(
                                        onClick = {
                                            if (jThesis.isNotBlank()) {
                                                onAddJournal(
                                                    JournalEntry(
                                                        symbol = jSymbol.ifBlank { "GLOBAL" },
                                                        entryType = jType,
                                                        thesis = jThesis.trim(),
                                                        exAnteCutoffUtc = TimestampUtil.nowUtc(),
                                                        emotionTag = jEmotion,
                                                        ruleFollowed = jRuleFollowed
                                                    )
                                                )
                                                jThesis = ""
                                                showJournalForm = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("journal_save_button")
                                    ) { Text("Save Immutable Thesis") }
                                }
                            }
                        }
                    }

                    items(journalEntries, key = { it.id }) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            onSaveAnnotation = { ann, lesson, followed ->
                                onAddExPostAnnotation(entry.id, ann, lesson, followed)
                            },
                            onDelete = { onDeleteJournal(entry.id) }
                        )
                    }
                }

                1 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Strategy Specification & Assumption Cards", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("Log hypotheses, sample periods, assumptions, walk-forward notes, and risk limits alongside Quant Lab math.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { showExpForm = !showExpForm }, modifier = Modifier.weight(1f).testTag("exp_toggle_form")) {
                                        Text(if (showExpForm) "Cancel" else "New Experiment")
                                    }
                                    OutlinedButton(onClick = onOpenQuantLab, modifier = Modifier.weight(1f).testTag("exp_open_quant")) {
                                        Text("Open Quant Lab")
                                    }
                                }
                            }
                        }
                    }

                    if (showExpForm) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = eTitle, onValueChange = { eTitle = it }, label = { Text("Experiment Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = eSymbol, onValueChange = { eSymbol = it.uppercase() }, label = { Text("Instrument / Universe") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = eHypothesis, onValueChange = { eHypothesis = it }, label = { Text("Testable Hypothesis") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = eAssumptions, onValueChange = { eAssumptions = it }, label = { Text("Assumptions (fees, slippage, regime)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = eSample, onValueChange = { eSample = it }, label = { Text("Sample / OOS Split Period") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = eWalkForward, onValueChange = { eWalkForward = it }, label = { Text("Walk-Forward / Overfitting Note") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = eRiskLimits, onValueChange = { eRiskLimits = it }, label = { Text("Risk & Drawdown Limits") }, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            if (eTitle.isNotBlank() && eHypothesis.isNotBlank()) {
                                                onAddExperiment(
                                                    ResearchExperiment(
                                                        title = eTitle.trim(),
                                                        symbol = eSymbol.ifBlank { "GLOBAL" },
                                                        hypothesis = eHypothesis.trim(),
                                                        assumptions = eAssumptions.trim(),
                                                        samplePeriod = eSample.trim(),
                                                        walkForwardNote = eWalkForward.trim(),
                                                        status = "HYPOTHESIS",
                                                        riskLimits = eRiskLimits.trim()
                                                    )
                                                )
                                                eTitle = ""; eHypothesis = ""; eAssumptions = ""; eSample = ""; eWalkForward = ""; eRiskLimits = ""
                                                showExpForm = false
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("exp_save_button")
                                    ) { Text("Save Experiment Card") }
                                }
                            }
                        }
                    }

                    items(experiments, key = { it.id }) { exp ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${exp.title} (${exp.symbol})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteExperiment(exp.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete experiment", tint = BearishRed)
                                    }
                                }
                                StatusBadge(exp.status, InfoTeal)
                                Text("Hypothesis: ${exp.hypothesis}", style = MaterialTheme.typography.bodySmall)
                                if (exp.assumptions.isNotBlank()) Text("Assumptions: ${exp.assumptions}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (exp.samplePeriod.isNotBlank()) Text("Sample: ${exp.samplePeriod}", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                if (exp.walkForwardNote.isNotBlank()) Text("Walk-Forward: ${exp.walkForwardNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (exp.riskLimits.isNotBlank()) Text("Risk Limits: ${exp.riskLimits}", style = MaterialTheme.typography.labelSmall, color = BearishRed)
                            }
                        }
                    }
                }

                2 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.Psychology, contentDescription = null, tint = InfoTeal)
                                Text(
                                    "Neutral, non-diagnostic reflective observations derived solely from your own journal tags and checklist flags. This is NOT psychological or medical advice.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(biasObservations, key = { it.patternName }) { obs ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(obs.patternName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusBadge("${obs.occurrences} LOGGED", InfoTeal)
                                }
                                Text(obs.neutralObservation, style = MaterialTheme.typography.bodySmall)
                                Text("Reflect: ${obs.reflectivePrompt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntry,
    onSaveAnnotation: (annotation: String, lesson: String, ruleFollowed: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var editingExPost by remember { mutableStateOf(false) }
    var annotation by remember(entry.exPostAnnotation) { mutableStateOf(entry.exPostAnnotation) }
    var lesson by remember(entry.lessonLearned) { mutableStateOf(entry.lessonLearned) }
    var followed by remember(entry.ruleFollowed) { mutableStateOf(entry.ruleFollowed) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${entry.symbol} • ${entry.entryType}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = BearishRed)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusBadge(entry.emotionTag.replace("_", " "), InfoTeal)
                StatusBadge(if (entry.ruleFollowed) "RULE FOLLOWED" else "RULE DEVIATION", if (entry.ruleFollowed) BullishGreen else AmberWarning)
            }
            Text("Ex-Ante (Immutable • ${entry.exAnteCutoffUtc}):", style = MaterialTheme.typography.labelSmall, color = BullishGreen)
            Text(entry.thesis, style = MaterialTheme.typography.bodySmall)

            if (entry.exPostAnnotation.isNotBlank() && !editingExPost) {
                Text("Ex-Post Annotation (Separate):", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                Text(entry.exPostAnnotation, style = MaterialTheme.typography.bodySmall)
                if (entry.lessonLearned.isNotBlank()) {
                    Text("Lesson: ${entry.lessonLearned}", style = MaterialTheme.typography.labelSmall, color = InfoTeal)
                }
            }

            if (editingExPost) {
                OutlinedTextField(value = annotation, onValueChange = { annotation = it }, label = { Text("Ex-Post Annotation (does NOT alter original thesis)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lesson, onValueChange = { lesson = it }, label = { Text("Lesson Learned") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Checklist followed?", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = followed, onCheckedChange = { followed = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { editingExPost = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSaveAnnotation(annotation, lesson, followed)
                            editingExPost = false
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Note") }
                }
            } else {
                OutlinedButton(onClick = { editingExPost = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (entry.exPostAnnotation.isBlank()) "Add Ex-Post Annotation" else "Update Ex-Post Annotation")
                }
            }
        }
    }
}
