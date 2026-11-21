package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.model.QuestionCategory
import com.example.model.QuestionDifficulty
import com.example.ui.components.RomanticBackdrop

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateGameScreen(
    defaultName: String,
    defaultAvatarId: Int,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateRoom: (
        hostName: String,
        hostAvatarId: Int,
        categories: List<QuestionCategory>,
        totalRounds: Int,
        difficulty: QuestionDifficulty,
        startingPlayerRole: String,
        hostWantsIntimate: Boolean
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    var hostName by remember(defaultName) { mutableStateOf(defaultName) }
    var selectedCategories by remember {
        mutableStateOf(
            setOf(
                QuestionCategory.KNOW_ME,
                QuestionCategory.OUR_RELATIONSHIP,
                QuestionCategory.ROMANCE
            )
        )
    }
    var roundCount by remember { mutableIntStateOf(10) }
    var isCustomRounds by remember { mutableStateOf(false) }
    var difficulty by remember { mutableStateOf(QuestionDifficulty.ALL) }
    var starterRole by remember { mutableStateOf("HOST") }
    var hostWantsIntimate by remember { mutableStateOf(false) }

    RomanticBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Start a New Game", style = MaterialTheme.typography.headlineSmall) },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("create_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    OutlinedTextField(
                        value = hostName,
                        onValueChange = { if (it.length <= 40) hostName = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("host_name_input"),
                        shape = MaterialTheme.shapes.medium
                    )

                    // Game Categories
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Choose Categories", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Questions are drawn at random without repeats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuestionCategory.standardCategories.forEach { category ->
                                val selected = category in selectedCategories
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedCategories = if (selected && selectedCategories.size > 1) {
                                            selectedCategories - category
                                        } else {
                                            selectedCategories + category
                                        }
                                    },
                                    label = { Text("${category.emoji} ${category.title}") },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    modifier = Modifier.testTag("cat_chip_${category.name}")
                                )
                            }
                        }
                    }

                    // 18+ Intimate Optional Toggle (Disabled by default; requires mutual agreement)
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Intimate Couples (18+)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Disabled by default. Only activates in the waiting room if your partner also agrees.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = hostWantsIntimate,
                                onCheckedChange = { hostWantsIntimate = it },
                                modifier = Modifier.testTag("intimate_opt_in_switch")
                            )
                        }
                    }

                    // Round Selection
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Number of Rounds", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                5 to "5 · Quick",
                                10 to "10 · Short",
                                20 to "20 · Standard",
                                30 to "30 · Long"
                            ).forEach { (count, label) ->
                                FilterChip(
                                    selected = !isCustomRounds && roundCount == count,
                                    onClick = {
                                        isCustomRounds = false
                                        roundCount = count
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("rounds_$count")
                                )
                            }
                            FilterChip(
                                selected = isCustomRounds,
                                onClick = { isCustomRounds = true },
                                label = { Text("Custom") },
                                modifier = Modifier.testTag("rounds_custom")
                            )
                        }
                        if (isCustomRounds) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconButton(
                                    onClick = { if (roundCount > 2) roundCount -= 2 }
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease rounds")
                                }
                                Text(
                                    text = "$roundCount rounds",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                IconButton(
                                    onClick = { if (roundCount < 50) roundCount += 2 }
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase rounds")
                                }
                            }
                        }
                    }

                    // Difficulty
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Question Depth", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuestionDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = difficulty == diff,
                                    onClick = { difficulty = diff },
                                    label = { Text(diff.label) }
                                )
                            }
                        }
                    }

                    // Who Guesses First
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Who Guesses Round 1?", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = starterRole == "HOST",
                                onClick = { starterRole = "HOST" },
                                label = { Text("You Guess First") }
                            )
                            FilterChip(
                                selected = starterRole == "GUEST",
                                onClick = { starterRole = "GUEST" },
                                label = { Text("Partner Guesses First") }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Button(
                        onClick = {
                            val finalCats = if (hostWantsIntimate) {
                                (selectedCategories + QuestionCategory.INTIMATE).toList()
                            } else {
                                selectedCategories.toList()
                            }
                            onCreateRoom(
                                hostName,
                                defaultAvatarId,
                                finalCats,
                                roundCount,
                                difficulty,
                                starterRole,
                                hostWantsIntimate
                            )
                        },
                        enabled = hostName.isNotBlank() && !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("create_room_submit_button"),
                        shape = MaterialTheme.shapes.large
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text("Create Private Room", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinGameScreen(
    prefilledCode: String,
    defaultName: String,
    defaultAvatarId: Int,
    isBusy: Boolean,
    onBack: () -> Unit,
    onJoinRoom: (roomCode: String, guestName: String, guestAvatarId: Int) -> Unit
) {
    BackHandler(onBack = onBack)

    var roomCode by remember(prefilledCode) { mutableStateOf(prefilledCode) }
    var guestName by remember(defaultName) { mutableStateOf(defaultName) }

    RomanticBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("Join Partner's Room", style = MaterialTheme.typography.headlineSmall) },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("join_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Enter your partner's 6-character private room code or open their invitation link.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = guestName,
                                onValueChange = { if (it.length <= 40) guestName = it },
                                label = { Text("Your Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guest_name_input"),
                                shape = MaterialTheme.shapes.medium
                            )

                            OutlinedTextField(
                                value = roomCode,
                                onValueChange = { input ->
                                    val filtered = input.uppercase().filter { it.isLetterOrDigit() }.take(8)
                                    roomCode = filtered
                                },
                                label = { Text("Private Room Code") },
                                placeholder = { Text("e.g. LUV429") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("room_code_input"),
                                shape = MaterialTheme.shapes.medium
                            )

                            Button(
                                onClick = { onJoinRoom(roomCode, guestName, defaultAvatarId) },
                                enabled = roomCode.length >= 4 && guestName.isNotBlank() && !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("join_room_submit_button"),
                                shape = MaterialTheme.shapes.large
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text("Connect to Room", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
