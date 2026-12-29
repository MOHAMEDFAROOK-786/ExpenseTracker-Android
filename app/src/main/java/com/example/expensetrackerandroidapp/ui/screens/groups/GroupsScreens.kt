package com.example.expensetrackerandroidapp.ui.screens.groups

import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetrackerandroidapp.data.ExpenseGroup
import com.example.expensetrackerandroidapp.data.GroupRepository
import com.example.expensetrackerandroidapp.data.remote.ApiErrorHandler
import com.example.expensetrackerandroidapp.data.remote.MemberSuggestionResponse
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import com.example.expensetrackerandroidapp.data.remote.GroupInvitationResponse
import androidx.compose.material3.pulltorefresh.PullToRefreshBox

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(
    onBack: () -> Unit,
    onOpenGroup: (String) -> Unit,
    initialSelectedTab: Int = 0
) {
    val groups by GroupRepository.groups.collectAsState()

    var showCreate by remember { mutableStateOf(false) }
    var selectedTab by remember(initialSelectedTab) {
        mutableIntStateOf(initialSelectedTab)
    }

    var receivedInvitations by remember {
        mutableStateOf(emptyList<GroupInvitationResponse>())
    }

    var sentInvitations by remember {
        mutableStateOf(emptyList<GroupInvitationResponse>())
    }

    val scope = rememberCoroutineScope()

    var isCreating by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf("") }
    var groupsLoadError by remember { mutableStateOf("") }

    var invitationError by remember { mutableStateOf("") }
    var isLoadingInvitations by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var workingInvitationId by remember { mutableStateOf<Long?>(null) }

    // Load received and sent invitations from the backend.
    suspend fun loadInvitations() {
        isLoadingInvitations = true
        invitationError = ""

        val receivedResult =
            GroupRepository.getMyInvitationsOnServer()

        val sentResult =
            GroupRepository.getSentInvitationsOnServer()

        receivedResult.onSuccess {
            receivedInvitations = it
        }.onFailure {
            invitationError = ApiErrorHandler.getErrorMessage(it)
        }

        sentResult.onSuccess {
            sentInvitations = it
        }.onFailure {
            invitationError = ApiErrorHandler.getErrorMessage(it)
        }

        isLoadingInvitations = false
    }
    val refreshGroups: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true

            scope.launch {
                try {
                    val result = GroupRepository.refresh()

                    result.onSuccess {
                        groupsLoadError = ""
                    }.onFailure {
                        groupsLoadError =
                            ApiErrorHandler.getErrorMessage(it)
                    }

                    loadInvitations()

                } finally {
                    isRefreshing = false
                }
            }
        }
    }

    // Load groups and invitations when the screen opens.
    LaunchedEffect(Unit) {
        val result = GroupRepository.refresh()

        result.onSuccess {
            groupsLoadError = ""
        }.onFailure {
            groupsLoadError = ApiErrorHandler.getErrorMessage(it)
        }

        loadInvitations()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Groups", fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showCreate = true }
                ) {
                    Text("+", fontSize = 22.sp)
                }
            }
        }
    ) { padding ->

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = refreshGroups,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {

            Text(
                "Share household, trip and everyday expenses.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (groupsLoadError.isNotBlank()) {
                Spacer(Modifier.height(8.dp))

                Text(
                    groupsLoadError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(14.dp))

            PrimaryTabRow(selectedTabIndex = selectedTab) {

                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("My groups") }
                )

                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        scope.launch {
                            loadInvitations()
                        }
                    },
                    text = {
                        val pendingCount =
                            receivedInvitations.count {
                                it.status.equals("PENDING", ignoreCase = true)
                            }

                        Text(
                            if (pendingCount > 0) {
                                "Invitations ($pendingCount)"
                            } else {
                                "Invitations"
                            }
                        )
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            if (selectedTab == 0) {

                if (groups.isEmpty()) {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("👥", fontSize = 46.sp)

                            Spacer(Modifier.height(10.dp))

                            Text(
                                "No groups yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "Create a group and add registered users by name, email or phone number.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(12.dp))

                            Button(onClick = { showCreate = true }) {
                                Text("Create your first group")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items = groups, key = { it.id }) { group ->
                            GroupCard(group) {
                                onOpenGroup(group.id)
                            }
                        }
                    }
                }

            } else {

                if (isLoadingInvitations) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (invitationError.isNotBlank()) {
                    Text(
                        invitationError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Spacer(Modifier.height(8.dp))
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    // Invitations received by this user.
                    item {
                        Text(
                            "Received invitations",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (receivedInvitations.isEmpty()) {
                        item {
                            Text(
                                "No received invitations.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    items(
                        receivedInvitations,
                        key = { "received-${it.id}" }
                    ) { invite ->

                        Card(Modifier.fillMaxWidth()) {
                            Column(
                                Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {

                                Text(
                                    invite.groupName,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "Invited by ${invite.invitedByName}",
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    AssistChip(
                                        onClick = {},
                                        label = {
                                            Text(invite.status)
                                        }
                                    )

                                    Spacer(Modifier.weight(1f))

                                    if (
                                        invite.status.equals(
                                            "PENDING",
                                            ignoreCase = true
                                        )
                                    ) {

                                        TextButton(
                                            enabled = workingInvitationId == null,
                                            onClick = {
                                                scope.launch {
                                                    workingInvitationId = invite.id
                                                    invitationError = ""

                                                    val result =
                                                        GroupRepository.declineInvitationOnServer(
                                                            invite.id
                                                        )

                                                    result.onSuccess {
                                                        loadInvitations()
                                                    }.onFailure {
                                                        invitationError =
                                                            ApiErrorHandler.getErrorMessage(it)
                                                    }

                                                    workingInvitationId = null
                                                }
                                            }
                                        ) {
                                            Text("Decline")
                                        }

                                        Button(
                                            enabled = workingInvitationId == null,
                                            onClick = {
                                                scope.launch {
                                                    workingInvitationId = invite.id
                                                    invitationError = ""

                                                    val result =
                                                        GroupRepository.acceptInvitationOnServer(
                                                            invite.id
                                                        )

                                                    result.onSuccess {
                                                        GroupRepository.refresh()
                                                        loadInvitations()
                                                    }.onFailure {
                                                        invitationError =
                                                            ApiErrorHandler.getErrorMessage(it)
                                                    }

                                                    workingInvitationId = null
                                                }
                                            }
                                        ) {
                                            Text(
                                                if (workingInvitationId == invite.id) {
                                                    "Please wait..."
                                                } else {
                                                    "Accept"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Invitations sent by this user.
                    item {
                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Sent invitations",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (sentInvitations.isEmpty()) {
                        item {
                            Text(
                                "No sent invitations.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    items(
                        sentInvitations,
                        key = { "sent-${it.id}" }
                    ) { invite ->

                        Card(Modifier.fillMaxWidth()) {
                            Column(
                                Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {

                                Text(
                                    invite.groupName,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "Invited member: ${invite.invitedUserName}",
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                AssistChip(
                                    onClick = {},
                                    label = {
                                        Text(invite.status)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showCreate) {
        CreateGroupDialog(
            isCreating = isCreating,
            serverError = createError,
            onDismiss = {
                if (!isCreating) {
                    showCreate = false
                    createError = ""
                }
            }
        ) { name, description, identifiers ->

            scope.launch {
                isCreating = true
                createError = ""

                val result = GroupRepository.create(
                    name,
                    description,
                    identifiers
                )

                result.onSuccess {
                    showCreate = false
                    selectedTab = 0

                    // Refresh invitations created with this group.
                    loadInvitations()

                }.onFailure {
                    createError = ApiErrorHandler.getErrorMessage(it)
                }

                isCreating = false
            }
        }
    }
}


@Composable
private fun GroupCard(group: ExpenseGroup, onClick: () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    "👥",
                    fontSize = 20.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    group.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "${group.members.size + 1} people",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                "›",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


private fun normalizeIndianPhone(raw: String): String? {
    val digits = raw.trim()
        .replace(" ", "")
        .replace("-", "")
        .removePrefix("+")

    val local = when {
        ((digits.startsWith("91")) && (digits.length == 12)) -> digits.drop(2)
        digits.length == 10 -> digits
        else -> return null
    }

    return if (local.all(Char::isDigit)) {
        "+91$local"
    } else {
        null
    }
}

private fun normalizeMemberIdentifier(raw: String): String? {
    val value = raw.trim()

    if (value.contains("@")) {
        val email = value.lowercase()

        return if (
            android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()
        ) {
            email
        } else {
            null
        }
    }

    return normalizeIndianPhone(value)
}


@Composable
private fun CreateGroupDialog(
    isCreating: Boolean,
    serverError: String,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var memberText by remember { mutableStateOf("") }

    var selectedUsers by remember {
        mutableStateOf(emptyList<MemberSuggestionResponse>())
    }

    var manualMembers by remember {
        mutableStateOf(emptyList<String>())
    }

    var suggestions by remember {
        mutableStateOf(emptyList<MemberSuggestionResponse>())
    }

    var isSearching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    // Search registered users while typing.
    LaunchedEffect(memberText) {
        val query = memberText.trim()

        suggestions = emptyList()
        isSearching = false

        if (query.length >= 2) {
            delay(300.milliseconds)

            isSearching = true

            val result = GroupRepository.searchUsersForGroupCreation(query)

            result.onSuccess { users ->
                suggestions = users.filter { user ->
                    selectedUsers.none { it.userId == user.userId }
                }
            }.onFailure {
                suggestions = emptyList()
            }

            isSearching = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create group") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = ""
                    },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Text(
                    "Add group members",
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = memberText,
                    onValueChange = {
                        memberText = it
                        error = ""
                    },
                    label = { Text("Name, email or phone number") },
                    placeholder = { Text("Start typing to search users") },
                    supportingText = {
                        Text("Search registered users or enter an email/mobile manually.")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isSearching) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Registered user suggestions.
                if (suggestions.isNotEmpty()) {
                    Text(
                        "Registered users",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            suggestions.forEachIndexed { index, user ->
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            user.fullName,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    supportingContent = {
                                        Column {
                                            Text(user.email)

                                            user.phoneNumber
                                                ?.takeIf { it.isNotBlank() }
                                                ?.let { phone ->
                                                    Text(phone)
                                                }
                                        }
                                    },
                                    trailingContent = {
                                        Text(
                                            "Add",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    modifier = Modifier.clickable {
                                        if (
                                            selectedUsers.none {
                                                it.userId == user.userId
                                            }
                                        ) {
                                            selectedUsers =
                                                selectedUsers + user
                                        }

                                        memberText = ""
                                        suggestions = emptyList()
                                        error = ""
                                    }
                                )

                                if (index != suggestions.lastIndex) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                } else if (
                    memberText.trim().length >= 2 &&
                    !isSearching
                ) {
                    Text(
                        "No matching registered users found. You can enter an email or phone number manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Manual email or phone fallback.
                if (memberText.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val normalized =
                                normalizeMemberIdentifier(memberText)

                            when {
                                normalized == null -> {
                                    error =
                                        "Enter a valid email or 10-digit Indian mobile number."
                                }

                                normalized in manualMembers ||
                                        selectedUsers.any {
                                            it.email.equals(
                                                normalized,
                                                ignoreCase = true
                                            )
                                        } -> {
                                    error = "This member is already added."
                                }

                                else -> {
                                    manualMembers =
                                        manualMembers + normalized

                                    memberText = ""
                                    suggestions = emptyList()
                                    error = ""
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSearching
                    ) {
                        Text("Add email / phone manually")
                    }
                }

                // Selected registered users.
                if (selectedUsers.isNotEmpty()) {
                    HorizontalDivider()

                    Text(
                        "Selected registered members (${selectedUsers.size})",
                        fontWeight = FontWeight.SemiBold
                    )

                    selectedUsers.forEach { user ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    user.fullName,
                                    fontWeight = FontWeight.Medium
                                )

                                Text(
                                    user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            TextButton(
                                onClick = {
                                    selectedUsers =
                                        selectedUsers.filterNot {
                                            it.userId == user.userId
                                        }
                                }
                            ) {
                                Text(
                                    "Remove",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Manually entered members.
                if (manualMembers.isNotEmpty()) {
                    HorizontalDivider()

                    Text(
                        "Manual members (${manualMembers.size})",
                        fontWeight = FontWeight.SemiBold
                    )

                    manualMembers.forEach { member ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                member,
                                modifier = Modifier.weight(1f)
                            )

                            TextButton(
                                onClick = {
                                    manualMembers =
                                        manualMembers - member
                                }
                            ) {
                                Text(
                                    "Remove",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                if (error.isNotBlank()) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (serverError.isNotBlank()) {
                    Text(
                        serverError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val identifiers =
                        (
                                selectedUsers.map { it.email } +
                                        manualMembers
                                ).distinctBy { it.lowercase() }

                    when {
                        isCreating -> Unit

                        name.isBlank() -> {
                            error = "Enter a group name."
                        }

                        memberText.isNotBlank() -> {
                            error =
                                "Select a suggestion, add the email/phone manually, or clear the search field."
                        }

                        else -> {
                            onCreate(
                                name.trim(),
                                description.trim(),
                                identifiers
                            )
                        }
                    }
                },
                enabled = !isCreating && !isSearching
            ) {
                Text(
                    if (isCreating) "Creating..." else "Create group"
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isCreating,
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}




@Composable
private fun AddGroupMemberDialog(
    groupId: String,
    existingMembers: List<String>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var memberText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    var suggestions by remember {
        mutableStateOf(emptyList<MemberSuggestionResponse>())
    }
    var isSearching by remember { mutableStateOf(value = false) }

    // Search registered users while the user types.
    LaunchedEffect(groupId, memberText) {
        val query = memberText.trim()

        suggestions = emptyList()
        isSearching = false

        if (query.length >= 2) {
            delay(300.milliseconds)

            isSearching = true

            val result = GroupRepository.searchMembersOnServer(
                groupId = groupId,
                query = query
            )

            result.onSuccess { users ->
                suggestions = users
            }.onFailure {
                suggestions = emptyList()
            }

            isSearching = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add member") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = memberText,
                    onValueChange = {
                        memberText = it
                        error = ""
                    },
                    label = { Text("Name, email or phone number") },
                    placeholder = { Text("Start typing to search") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Search for a registered user and select a suggestion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isSearching) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (suggestions.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            suggestions.forEach { user ->
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            user.fullName,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    supportingContent = {
                                        Text("Registered user")
                                    },
                                    modifier = Modifier.clickable {
                                        if (!isSearching) {
                                            onAdd(user.email)
                                        }
                                    }
                                )

                                if (user != suggestions.last()) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                } else if (
                    (memberText.trim().length >= 2) &&
                    !isSearching
                ) {
                    Text(
                        "No matching registered users found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (error.isNotBlank()) {
                    Text(
                        error,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (
                        val normalized =
                            normalizeMemberIdentifier(memberText)
                    ) {
                        null -> error =
                            "Select a registered user or enter a valid email or 10-digit Indian mobile number."

                        in existingMembers -> error =
                            "This member is already in the group."

                        else -> onAdd(normalized)
                    }
                },
                enabled = !isSearching
            ) {
                Text("Add member")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailsScreen(
    groupId: String,
    onBack: () -> Unit,
    onOpenExpenses: () -> Unit
) {
    val groups by GroupRepository.groups.collectAsState()
    val group = groups.firstOrNull { it.id == groupId }

    val scope = rememberCoroutineScope()

    var showDelete by remember { mutableStateOf(value = false) }
    var showAddMember by remember { mutableStateOf(value = false) }
    var showRemoveMember by remember { mutableStateOf<String?>(null) }

    var isWorking by remember { mutableStateOf(value = false) }
    var actionError by remember { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }

    val refreshGroupDetails: () -> Unit = {
        if (!isRefreshing) {
            isRefreshing = true

            scope.launch {
                try {
                    val result = GroupRepository.refresh()

                    result.onFailure { error ->
                        actionError = ApiErrorHandler.getErrorMessage(error)
                    }

                    result.onSuccess {
                        actionError = ""
                    }
                } finally {
                    isRefreshing = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Group details") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back") }
                }
            )
        }
    ) { padding ->
        if (group == null) {
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("This group no longer exists")
            }
        } else {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = refreshGroupDetails,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                Text(
                    group.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                if (group.description.isNotBlank()) {
                    Text(
                        group.description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Transparent
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF02153A),
                                        Color(0xFF054BFD),
                                        Color(0xFF02153A)
                                    )
                                ),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Text(
                            "GROUP OVERVIEW",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )

                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${group.members.size + 1} people",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "You are the group admin",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    }
                }

                Button(
                    onClick = onOpenExpenses,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Blue,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        "View group expenses / Split bill",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Manage members",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = {
                            actionError = ""
                            showAddMember = true
                        },
                        enabled = !isWorking
                    ) {
                        Text("+ Add member")
                    }
                }

                // Current logged-in user
                group.currentUserDetails?.let { currentUser ->

                    ListItem(
                        headlineContent = {
                            Text(
                                currentUser.fullName.ifBlank { "You" },
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        supportingContent = {
                            Text(
                                currentUser.role,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        leadingContent = {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    currentUser.fullName
                                        .ifBlank { "Y" }
                                        .take(1)
                                        .uppercase(),
                                    Modifier.padding(12.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        trailingContent = {
                            TextButton(
                                onClick = {
                                },
                            ) {
                                Text(
                                    "You",
                                    color = Color(0xFF2FBB35),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                }

                // Other group members
                group.members.forEach { member ->

                    val memberInfo = group.memberDetails.firstOrNull {
                        it.label == member
                    }

                    val displayName =
                        memberInfo?.fullName?.takeIf { it.isNotBlank() } ?: member

                    ListItem(
                        headlineContent = {
                            Text(
                                displayName,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        supportingContent = {
                            Text(
                                memberInfo?.role ?: "Member",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        leadingContent = {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    displayName.take(1).uppercase(),
                                    Modifier.padding(12.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        trailingContent = {
                            TextButton(
                                onClick = {
                                    actionError = ""
                                    showRemoveMember = member
                                },
                                enabled = !isWorking
                            ) {
                                Text(
                                    "Remove",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    )
                }

                if (actionError.isNotBlank()) {
                    Text(
                        actionError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (isWorking) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        actionError = ""
                        showDelete = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isWorking,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete group")
                }
            }
        }
        }
    }

    // Add member through the backend.
    if (showAddMember && (group != null)) {
        AddGroupMemberDialog(
            groupId = groupId,
            existingMembers = group.members,
            onDismiss = {
                if (!isWorking) {
                    showAddMember = false
                }
            }
        ) { identifier ->
            scope.launch {
                isWorking = true
                actionError = ""

                val result = GroupRepository.addMemberOnServer(
                    groupId,
                    identifier
                )

                result.onSuccess {
                    showAddMember = false
                }.onFailure { error ->
                    actionError = ApiErrorHandler.getErrorMessage(error)
                }

                isWorking = false
            }
        }
    }

    // Remove member through the backend using the member's user ID.
    val memberToRemove = showRemoveMember

    if ((memberToRemove != null) && (group != null)) {
        AlertDialog(
            onDismissRequest = {
                if (!isWorking) {
                    showRemoveMember = null
                }
            },
            title = { Text("Remove member?") },
            text = {
                Text(
                    "Remove $memberToRemove from this group? Existing expense history will remain."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isWorking,
                    onClick = {
                        val userId = GroupRepository.getMemberUserId(
                            groupId,
                            memberToRemove
                        )

                        if (userId == null) {
                            actionError = "Unable to find this member's user ID."
                            showRemoveMember = null
                        } else {
                            scope.launch {
                                isWorking = true
                                actionError = ""

                                val result =
                                    GroupRepository.removeMemberOnServer(
                                        groupId,
                                        userId
                                    )

                                result.onSuccess {
                                    showRemoveMember = null
                                }.onFailure { error ->
                                    actionError = ApiErrorHandler.getErrorMessage(error)
                                }

                                isWorking = false
                            }
                        }
                    }
                ) {
                    Text(
                        "Remove",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isWorking,
                    onClick = { showRemoveMember = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete group through the backend.
    if ((showDelete) && (group != null)) {
        AlertDialog(
            onDismissRequest = {
                if (!isWorking) {
                    showDelete = false
                }
            },
            title = {
                Text("Delete ${group.name}?")
            },
            text = {
                Text(
                    "This permanently deletes the group and its group expense records from the server."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isWorking,
                    onClick = {
                        scope.launch {
                            isWorking = true
                            actionError = ""

                            val result =
                                GroupRepository.deleteOnServer(groupId)

                            result.onSuccess {
                                showDelete = false
                                onBack()
                            }.onFailure { error ->
                                actionError = ApiErrorHandler.getErrorMessage(error)
                                showDelete = false
                            }

                            isWorking = false
                        }
                    }
                ) {
                    Text(
                        "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isWorking,
                    onClick = { showDelete = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
