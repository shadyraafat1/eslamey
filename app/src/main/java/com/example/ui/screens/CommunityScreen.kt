package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DuaRequest
import com.example.data.model.SupportMessage
import com.example.data.model.SupportRoom
import com.example.data.model.UserPersona
import com.example.viewmodel.CommunityViewModel
import com.example.viewmodel.UiState

@Composable
fun CommunityScreen(
    persona: UserPersona,
    communityViewModel: CommunityViewModel,
    modifier: Modifier = Modifier
) {
    val activeRoom = SupportRoom.UNIFIED
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeRoom) {
        communityViewModel.setRoom(activeRoom)
    }

    val messagesState by communityViewModel.supportMessagesState.collectAsStateWithLifecycle()
    val duaState by communityViewModel.duaRequestsState.collectAsStateWithLifecycle()
    val isSubmitting by communityViewModel.isSubmitting.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("الفضفضة الموحدة") },
                icon = { Icon(Icons.Rounded.Forum, contentDescription = "غرفة الفضفضة الموحدة", modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("حائط الدعوات") },
                icon = { Icon(Icons.Rounded.VolunteerActivism, contentDescription = "حائط الدعوات", modifier = Modifier.size(18.dp)) }
            )
        }

        if (selectedTab == 0) {
            AnonymousSupportRoomTab(
                room = activeRoom,
                currentUserId = communityViewModel.currentUserId,
                state = messagesState,
                isSubmitting = isSubmitting,
                onSend = { text, clear -> communityViewModel.sendSupportMessage(SupportRoom.UNIFIED, text, clear) },
                onReport = { communityViewModel.reportSupportMessage(it) },
                onDeleteOwn = { communityViewModel.deleteOwnSupportMessage(it) }
            )
        } else {
            DuaWallTab(
                currentUserId = communityViewModel.currentUserId,
                state = duaState,
                isSubmitting = isSubmitting,
                onPostDua = { text, clear -> communityViewModel.postDuaRequest(text, clear) },
                onTapAmeen = { communityViewModel.tapAmeen(it) },
                onReport = { communityViewModel.reportDua(it) },
                onDeleteOwn = { communityViewModel.deleteOwnDua(it) }
            )
        }
    }
}

@Composable
private fun AnonymousSupportRoomTab(
    room: SupportRoom,
    currentUserId: String,
    state: UiState<List<SupportMessage>>,
    isSubmitting: Boolean,
    onSend: (String, () -> Unit) -> Unit,
    onReport: (SupportMessage) -> Unit,
    onDeleteOwn: (String) -> Unit
) {
    val topicTags = remember { listOf("عام", "فضفضة", "طلب نصيحة", "توبة وثبات", "إنجاز وخير") }
    var selectedTag by remember { mutableStateOf("فضفضة") }
    var inputText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Unified Anonymous Disclaimer Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("support_room_disclaimer")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "هوية مجهولة",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "غرفة واحدة تجمع الجميع بهوية مجهولة تماماً دون إظهار أي اسم أو جنس أو بيانات شخصية. المساحة للدعم المعنوي والكلمة الطيبة فقط وليست للفتاوى الشرعية.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Anonymous Composer with Topic Tag Selector
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(topicTags, key = { it }) { tag ->
                            FilterChip(
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                                label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("support_tag_$tag")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { if (it.length <= 480) inputText = it },
                        label = { Text("اكتب رسالتك بهوية مجهولة...") },
                        placeholder = { Text("شارك ما في قلبك أو اطلب نصيحة أخوية (يُمنع الروابط والألفاظ المسيئة)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_message_input")
                    )
                    Button(
                        onClick = {
                            val composed = if (selectedTag == "عام") {
                                inputText.trim()
                            } else {
                                "[$selectedTag] ${inputText.trim()}"
                            }
                            onSend(composed) { inputText = "" }
                        },
                        enabled = !isSubmitting && inputText.trim().length >= 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("support_message_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("إرسال بهوية مجهولة")
                    }
                }
            }
        }

        when (state) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لا توجد رسائل في ${room.labelAr} بعد. كن أول من يشارك كلمة طيبة أو طلباً للدعم المعنوي.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(state.data, key = { it.id }) { msg ->
                        val isOwner = msg.authorUid == currentUserId
                        val alreadyReported = msg.reportedByUids.contains(currentUserId)
                        val parsedTag = remember(msg.content) {
                            if (msg.content.startsWith("[") && msg.content.contains("] ")) {
                                val end = msg.content.indexOf("] ")
                                msg.content.substring(1, end) to msg.content.substring(end + 2)
                            } else {
                                null to msg.content
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isOwner) "مجهول (رسالتك)" else "شخص مجهول",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        parsedTag.first?.let { badge ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row {
                                        if (isOwner) {
                                            IconButton(
                                                onClick = { onDeleteOwn(msg.id) },
                                                modifier = Modifier.testTag("delete_support_${msg.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف رسالتك",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { onReport(msg) },
                                                enabled = !alreadyReported,
                                                modifier = Modifier.testTag("report_support_${msg.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Flag,
                                                    contentDescription = "إبلاغ عن محتوى غير لائق",
                                                    tint = if (alreadyReported) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = parsedTag.second,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuaWallTab(
    currentUserId: String,
    state: UiState<List<DuaRequest>>,
    isSubmitting: Boolean,
    onPostDua: (String, () -> Unit) -> Unit,
    onTapAmeen: (DuaRequest) -> Unit,
    onReport: (DuaRequest) -> Unit,
    onDeleteOwn: (String) -> Unit
) {
    var duaInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "حائط الدعوات — دعوة بظهر الغيب",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "قال ﷺ: «دَعْوَةُ الْمَرْءِ الْمُسْلِمِ لِأَخِيهِ بِظَهْرِ الْغَيْبِ مُسْتَجَابَةٌ، عِنْدَ رَأْسِهِ مَلَكٌ مُوَكَّلٌ كُلَّمَا دَعَا لِأَخِيهِ بِخَيْرٍ، قَالَ الْمَلَكُ الْمُوَكَّلُ بِهِ: آمِينَ وَلَكَ بِمِثْلٍ» (رواه مسلم).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Anonymous Dua Composer
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = duaInput,
                        onValueChange = { if (it.length <= 400) duaInput = it },
                        label = { Text("اكتب دعوتك سراً ليدعو لك إخوانك...") },
                        placeholder = { Text("مثلاً: ادعوا لي بالثبات وتيسير أموري وشفاء والدتي") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dua_wall_input")
                    )
                    Button(
                        onClick = { onPostDua(duaInput) { duaInput = "" } },
                        enabled = !isSubmitting && duaInput.trim().length >= 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dua_wall_post_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolunteerActivism,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("نشر الدعوة بشكل سري")
                    }
                }
            }
        }

        when (state) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "حائط الدعوات بانتظار أول دعوة صادقة. اكتب دعوتك الآن ليؤمّن عليها إخوانك بظهر الغيب.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(state.data, key = { it.id }) { dua ->
                        val isOwner = dua.authorUid == currentUserId
                        val hasTappedAmeen = dua.ameenByUids.contains(currentUserId)
                        val alreadyReported = dua.reportedByUids.contains(currentUserId)

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isOwner) "دعوتك السرية" else "دعوة من مسلم بظهر الغيب",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (isOwner) {
                                        IconButton(onClick = { onDeleteOwn(dua.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف الدعوة",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { onReport(dua) },
                                            enabled = !alreadyReported
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Flag,
                                                contentDescription = "إبلاغ",
                                                tint = if (alreadyReported) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = dua.content,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                FilledTonalButton(
                                    onClick = { onTapAmeen(dua) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("dua_ameen_button_${dua.id}")
                                ) {
                                    Icon(
                                        imageVector = if (hasTappedAmeen) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (hasTappedAmeen) {
                                            "آمين — دعوت لك (${dua.ameenCount})"
                                        } else {
                                            "آمين - دعوت لك (${dua.ameenCount})"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
