package id.rflihmmm.sakura.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.vicart.compose.material.symbols.MaterialSymbol
import dev.vicart.compose.material.symbols.MaterialSymbols
import id.rflihmmm.sakura.data.ArchivedCategoryEntry
import id.rflihmmm.sakura.data.CategoryColorToken
import id.rflihmmm.sakura.data.CategoryGroup
import id.rflihmmm.sakura.data.CategoryItem
import id.rflihmmm.sakura.data.CategoryMutationResult
import id.rflihmmm.sakura.data.CategoryType
import id.rflihmmm.sakura.data.CategoryValidationError
import id.rflihmmm.sakura.data.buildArchivedEntries
import id.rflihmmm.sakura.data.buildCategoryGroups
import id.rflihmmm.sakura.i18n.SakuraStrings
import id.rflihmmm.sakura.i18n.sakuraStrings
import id.rflihmmm.sakura.ui.components.CategoryIconBadge
import id.rflihmmm.sakura.ui.components.IconColorPickerGrid
import id.rflihmmm.sakura.ui.components.SakuraPillBadge
import id.rflihmmm.sakura.ui.components.SakuraSectionLabel
import id.rflihmmm.sakura.ui.components.SakuraSegmentedControl
import id.rflihmmm.sakura.ui.components.SakuraSubPageTopBar
import id.rflihmmm.sakura.ui.components.resolveCategoryColors
import kotlinx.coroutines.launch

private sealed interface CategoryEditorState {
    data class CreateParent(val type: CategoryType) : CategoryEditorState
    data class CreateSub(val parent: CategoryItem) : CategoryEditorState
    data class Edit(val category: CategoryItem, val subCount: Int) : CategoryEditorState
}

@Composable
fun CategoriesScreen(
    categories: List<CategoryItem>,
    onBackClick: () -> Unit,
    onCreateCategory: (
        name: String,
        type: CategoryType,
        iconKey: String,
        colorToken: CategoryColorToken,
        parentId: Long?,
    ) -> CategoryMutationResult,
    onUpdateCategory: (
        id: Long,
        name: String,
        iconKey: String,
        colorToken: CategoryColorToken,
    ) -> CategoryMutationResult,
    onArchiveCategory: (id: Long) -> CategoryMutationResult,
    onRestoreCategory: (id: Long) -> CategoryMutationResult,
    modifier: Modifier = Modifier,
) {
    val strings = sakuraStrings()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedType by remember { mutableStateOf(CategoryType.EXPENSE) }
    var showArchived by remember { mutableStateOf(false) }
    var editorState by remember { mutableStateOf<CategoryEditorState?>(null) }

    val activeGroups = remember(categories, selectedType) {
        buildCategoryGroups(categories, selectedType, includeArchived = false)
    }
    val archivedEntries = remember(categories, selectedType) {
        buildArchivedEntries(categories, selectedType)
    }

    // Multiple expand allowed; default first category with sub-categories expanded
    var expandedParentIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var initializedTypes by remember { mutableStateOf<Set<CategoryType>>(emptySet()) }

    LaunchedEffect(selectedType, activeGroups) {
        if (selectedType !in initializedTypes && activeGroups.isNotEmpty()) {
            val firstWithSubs = activeGroups.firstOrNull { it.subCategories.isNotEmpty() }?.parent?.id
            if (firstWithSubs != null) {
                expandedParentIds = expandedParentIds + firstWithSubs
            }
            initializedTypes = initializedTypes + selectedType
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SakuraSubPageTopBar(
                title = strings.categoriesTitle,
                onBackClick = onBackClick,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editorState = CategoryEditorState.CreateParent(selectedType) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = {
                    MaterialSymbol.Filled.Rounded(
                        icon = MaterialSymbols.ADD,
                        weight = FontWeight.Bold,
                        size = 20.dp,
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                },
                text = {
                    Text(
                        text = strings.categoriesAddButton,
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "type_segment") {
                SakuraSegmentedControl(
                    options = listOf(CategoryType.EXPENSE, CategoryType.INCOME),
                    selectedOption = selectedType,
                    onSelectOption = { selectedType = it },
                    optionLabel = { type ->
                        when (type) {
                            CategoryType.EXPENSE -> strings.categoriesTypeExpense
                            CategoryType.INCOME -> strings.categoriesTypeIncome
                        }
                    },
                )
            }

            item(key = "archived_toggle") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val label = if (archivedEntries.isNotEmpty()) {
                        "${strings.categoriesShowArchived} (${archivedEntries.size})"
                    } else {
                        strings.categoriesShowArchived
                    }
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = !showArchived },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            if (activeGroups.isEmpty()) {
                item(key = "empty_active") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.categoriesEmptyState,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(activeGroups, key = { "parent_${it.parent.id}" }) { group ->
                    val isExpanded = group.parent.id in expandedParentIds
                    CategoryGroupCard(
                        group = group,
                        isExpanded = isExpanded,
                        strings = strings,
                        onToggleExpand = {
                            expandedParentIds = if (isExpanded) {
                                expandedParentIds - group.parent.id
                            } else {
                                expandedParentIds + group.parent.id
                            }
                        },
                        onEditParent = {
                            editorState = CategoryEditorState.Edit(
                                category = group.parent,
                                subCount = group.subCategories.size,
                            )
                        },
                        onAddSubCategory = {
                            expandedParentIds = expandedParentIds + group.parent.id
                            editorState = CategoryEditorState.CreateSub(parent = group.parent)
                        },
                        onEditSubCategory = { sub ->
                            editorState = CategoryEditorState.Edit(
                                category = sub,
                                subCount = 0,
                            )
                        },
                    )
                }
            }

            if (showArchived && archivedEntries.isNotEmpty()) {
                item(key = "archived_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    SakuraSectionLabel(title = strings.categoriesArchivedSection)
                }

                items(archivedEntries, key = { "archived_${it.category.id}" }) { entry ->
                    ArchivedCategoryRow(
                        entry = entry,
                        strings = strings,
                        onRestore = {
                            when (val res = onRestoreCategory(entry.category.id)) {
                                is CategoryMutationResult.Success -> Unit
                                is CategoryMutationResult.ValidationError -> {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(res.reason.toLocalizedMessage(strings))
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    val currentEditor = editorState
    if (currentEditor != null) {
        CategoryEditorSheet(
            state = currentEditor,
            strings = strings,
            onDismiss = { editorState = null },
            onSave = { name, iconKey, colorToken ->
                val result = when (currentEditor) {
                    is CategoryEditorState.CreateParent -> onCreateCategory(
                        name,
                        currentEditor.type,
                        iconKey,
                        colorToken,
                        null,
                    )
                    is CategoryEditorState.CreateSub -> onCreateCategory(
                        name,
                        currentEditor.parent.type,
                        iconKey,
                        colorToken,
                        currentEditor.parent.id,
                    )
                    is CategoryEditorState.Edit -> onUpdateCategory(
                        currentEditor.category.id,
                        name,
                        iconKey,
                        colorToken,
                    )
                }
                when (result) {
                    is CategoryMutationResult.Success -> {
                        editorState = null
                        null
                    }
                    is CategoryMutationResult.ValidationError -> result.reason.toLocalizedMessage(strings)
                }
            },
            onArchive = { categoryId ->
                when (val result = onArchiveCategory(categoryId)) {
                    is CategoryMutationResult.Success -> {
                        editorState = null
                        null
                    }
                    is CategoryMutationResult.ValidationError -> result.reason.toLocalizedMessage(strings)
                }
            },
        )
    }
}

@Composable
private fun CategoryGroupCard(
    group: CategoryGroup,
    isExpanded: Boolean,
    strings: SakuraStrings,
    onToggleExpand: () -> Unit,
    onEditParent: () -> Unit,
    onAddSubCategory: () -> Unit,
    onEditSubCategory: (CategoryItem) -> Unit,
) {
    val parent = group.parent
    val subCount = group.subCategories.size

    Surface(
        color = if (isExpanded) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryIconBadge(
                    iconKey = parent.iconKey,
                    colorToken = parent.colorToken,
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = parent.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.categoriesSubCount(subCount),
                        fontSize = 12.sp,
                        color = if (isExpanded) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (isExpanded) {
                    IconButton(
                        onClick = onEditParent,
                        modifier = Modifier.size(34.dp),
                    ) {
                        MaterialSymbol.Outlined.Rounded(
                            icon = MaterialSymbols.EDIT_SQUARE,
                            size = 18.dp,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    MaterialSymbol.Filled.Rounded(
                        icon = MaterialSymbols.KEYBOARD_ARROW_UP,
                        size = 20.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (subCount == 0) {
                    SakuraPillBadge(
                        text = strings.categoriesAddSubShort,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = onAddSubCategory,
                    )
                } else {
                    MaterialSymbol.Filled.Rounded(
                        icon = MaterialSymbols.KEYBOARD_ARROW_DOWN,
                        size = 20.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (group.subCategories.isNotEmpty()) {
                        group.subCategories.forEach { sub ->
                            val subColors = resolveCategoryColors(sub.colorToken)
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onEditSubCategory(sub) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(subColors.accentColor),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = sub.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = { onEditSubCategory(sub) },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        MaterialSymbol.Outlined.Rounded(
                                            icon = MaterialSymbols.EDIT_SQUARE,
                                            size = 17.dp,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        SakuraPillBadge(
                            text = strings.categoriesAddSubLong,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            onClick = onAddSubCategory,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedCategoryRow(
    entry: ArchivedCategoryEntry,
    strings: SakuraStrings,
    onRestore: () -> Unit,
) {
    val item = entry.category
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIconBadge(
                iconKey = item.iconKey,
                colorToken = item.colorToken,
                modifier = Modifier.alpha(0.65f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.parentName != null) {
                    Text(
                        text = strings.categoriesParentPrefix(entry.parentName),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            SakuraPillBadge(
                text = strings.categoriesRestore,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = onRestore,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryEditorSheet(
    state: CategoryEditorState,
    strings: SakuraStrings,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, colorToken: CategoryColorToken) -> String?,
    onArchive: (id: Long) -> String?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialName = when (state) {
        is CategoryEditorState.Edit -> state.category.name
        else -> ""
    }
    val initialIcon = when (state) {
        is CategoryEditorState.CreateParent -> if (state.type == CategoryType.EXPENSE) "shopping_bag" else "payments"
        is CategoryEditorState.CreateSub -> state.parent.iconKey
        is CategoryEditorState.Edit -> state.category.iconKey
    }
    val initialColor = when (state) {
        is CategoryEditorState.CreateParent -> if (state.type == CategoryType.EXPENSE) CategoryColorToken.PRIMARY else CategoryColorToken.TERTIARY
        is CategoryEditorState.CreateSub -> state.parent.colorToken
        is CategoryEditorState.Edit -> state.category.colorToken
    }

    var nameInput by remember(state) { mutableStateOf(initialName) }
    var selectedIcon by remember(state) { mutableStateOf(initialIcon) }
    var selectedColor by remember(state) { mutableStateOf(initialColor) }
    var errorMessage by remember(state) { mutableStateOf<String?>(null) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

    val sheetTitle = when (state) {
        is CategoryEditorState.CreateParent -> strings.categoriesNewTitle
        is CategoryEditorState.CreateSub -> strings.categoriesNewSubTitle(state.parent.name)
        is CategoryEditorState.Edit -> if (state.category.parentId == null) {
            strings.categoriesEditTitle
        } else {
            strings.categoriesEditSubTitle
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryIconBadge(
                    iconKey = selectedIcon,
                    colorToken = selectedColor,
                    size = 44.dp,
                    iconSize = 22.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = sheetTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    errorMessage = null
                },
                label = { Text(strings.categoriesNameLabel) },
                placeholder = { Text(strings.categoriesNamePlaceholder) },
                singleLine = true,
                isError = errorMessage != null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            IconColorPickerGrid(
                selectedIconKey = selectedIcon,
                onSelectIcon = { selectedIcon = it },
                selectedColorToken = selectedColor,
                onSelectColor = { selectedColor = it },
                colorLabel = strings.categoriesColorLabel,
                iconLabel = strings.categoriesIconLabel,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state is CategoryEditorState.Edit) {
                    TextButton(
                        onClick = { showArchiveConfirm = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(
                            text = strings.categoriesArchive,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                TextButton(onClick = onDismiss) {
                    Text(strings.actionCancel)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        errorMessage = onSave(nameInput, selectedIcon, selectedColor)
                    },
                    shape = CircleShape,
                ) {
                    Text(
                        text = strings.actionSave,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (showArchiveConfirm && state is CategoryEditorState.Edit) {
        val target = state.category
        AlertDialog(
            onDismissRequest = { showArchiveConfirm = false },
            title = { Text(strings.categoriesArchiveConfirmTitle, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = if (target.parentId == null) {
                        strings.categoriesArchiveParentConfirmBody(target.name, state.subCount)
                    } else {
                        strings.categoriesArchiveSubConfirmBody(target.name)
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showArchiveConfirm = false
                        val err = onArchive(target.id)
                        if (err != null) {
                            errorMessage = err
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(strings.categoriesArchive, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirm = false }) {
                    Text(strings.actionCancel)
                }
            },
        )
    }
}

private fun CategoryValidationError.toLocalizedMessage(strings: SakuraStrings): String {
    return when (this) {
        CategoryValidationError.EMPTY_NAME -> strings.categoriesErrorEmptyName
        CategoryValidationError.DUPLICATE_NAME -> strings.categoriesErrorDuplicateName
        CategoryValidationError.LAST_ACTIVE_PARENT -> strings.categoriesErrorLastActiveParent
        CategoryValidationError.PARENT_NOT_FOUND,
        CategoryValidationError.PARENT_ARCHIVED,
        CategoryValidationError.CATEGORY_NOT_FOUND,
        CategoryValidationError.DATABASE_UNAVAILABLE,
        -> strings.categoriesErrorDuplicateName
    }
}
