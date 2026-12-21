package com.example.ui.components

import androidx.activity.OnBackPressedCallback
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.data.model.CategoryItem
import com.example.data.model.TransactionType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.BreakIterator
import java.util.Locale

// Exact Paisa Midnight Slate + Liquid Glass Tokens
private val GlassSheetBase = Color(0xFF131923)
private val GlassRecessedBg = Color(0xFF0E141F)
private val GlassInnerBg = Color(0xFF1B2432)
private val GlassSkyAccent = Color(0xFF38BDF8)
private val GlassActionBlue = Color(0xFF0284C7)
private val GlassSubtleBorder = Color.White.copy(alpha = 0.14f)
private val GlassMutedText = Color(0xFF94A3B8)
private val SheetTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

private val CategoryPaletteHex: List<Long> = listOf(
    0xFFFACC15L, // Warm Yellow
    0xFF8B5CF6L, // Violet
    0xFFF472B6L, // Pink
    0xFF34D399L, // Mint
    0xFF60A5FAL, // Sky Blue
    0xFFFB923CL, // Orange
    0xFF86EFACL, // Soft Green
    0xFFE7D3B0L, // Sand
    0xFFFF4D5EL, // Coral Red
    0xFF818CF8L  // Periwinkle
)

private val PresetCategoryEmojis: List<String> = listOf(
    "🍜", "☕", "🛒", "🚕", "⛽", "🏠", "🧾",
    "📱", "🎬", "🎁", "🧥", "💄", "🧘", "💊",
    "📚", "✈️", "🐶", "👶", "💰", "🏅"
)

private enum class CategorySheetMode {
    CHOOSE,
    CREATE
}

/**
 * Extracts the last user-perceived grapheme cluster so compound emojis (skin tones, ZWJ sequences) work cleanly.
 */
private fun extractLastGrapheme(input: String): String? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return null
    val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
    iterator.setText(trimmed)
    var start = iterator.first()
    var end = iterator.next()
    var last: String? = null
    while (end != BreakIterator.DONE) {
        val part = trimmed.substring(start, end).trim()
        if (part.isNotEmpty()) last = part
        start = end
        end = iterator.next()
    }
    return last
}

/**
 * Shared Apple-style Liquid Glass background & top specular rim for Paisa bottom sheets.
 */
@Composable
fun Modifier.paisaLiquidGlassSheetSurface(): Modifier {
    val baseBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1D2738).copy(alpha = 0.96f),
                Color(0xFF131923).copy(alpha = 0.98f),
                Color(0xFF0E131C)
            )
        )
    }
    val rimBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f),
                GlassSkyAccent.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.06f),
                Color.Transparent
            )
        )
    }
    return this
        .clip(SheetTopShape)
        .background(baseBrush, SheetTopShape)
        .border(BorderStroke(1.1.dp, rimBrush), SheetTopShape)
        .drawWithCache {
            val w = size.width
            val h = size.height
            val topGlow = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.12f),
                    0.45f to GlassSkyAccent.copy(alpha = 0.07f),
                    1.0f to Color.Transparent
                ),
                center = Offset(w * 0.5f, 0f),
                radius = (w * 0.65f).coerceAtLeast(1f)
            )
            val topCrescent = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.03f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = (h * 0.14f).coerceAtLeast(1f)
            )
            onDrawBehind {
                drawCircle(brush = topGlow, radius = (w * 0.65f).coerceAtLeast(1f), center = Offset(w * 0.5f, 0f))
                drawRect(brush = topCrescent, size = Size(w, (h * 0.14f).coerceAtLeast(1f)))
            }
        }
}

/**
 * Shared Apple-style Liquid Glass background & specular rim for floating dialog cards
 * (New Entry, New Person Record, etc.).
 */
@Composable
fun Modifier.paisaLiquidGlassCardSurface(
    cornerRadius: Int = 26
): Modifier {
    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius.dp) }
    val baseBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1D2738).copy(alpha = 0.96f),
                Color(0xFF131923).copy(alpha = 0.98f),
                Color(0xFF0E131C)
            )
        )
    }
    val rimBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f),
                GlassSkyAccent.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.16f)
            )
        )
    }
    return this
        .shadow(
            elevation = 12.dp,
            shape = cardShape,
            ambientColor = Color.Black.copy(alpha = 0.65f),
            spotColor = Color.Black.copy(alpha = 0.72f)
        )
        .clip(cardShape)
        .background(baseBrush, cardShape)
        .border(BorderStroke(1.1.dp, rimBrush), cardShape)
        .drawWithCache {
            val w = size.width
            val h = size.height
            val topGlow = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.12f),
                    0.45f to GlassSkyAccent.copy(alpha = 0.07f),
                    1.0f to Color.Transparent
                ),
                center = Offset(w * 0.5f, 0f),
                radius = (w * 0.65f).coerceAtLeast(1f)
            )
            val topCrescent = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.03f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = (h * 0.14f).coerceAtLeast(1f)
            )
            onDrawBehind {
                drawCircle(brush = topGlow, radius = (w * 0.65f).coerceAtLeast(1f), center = Offset(w * 0.5f, 0f))
                drawRect(brush = topCrescent, size = Size(w, (h * 0.14f).coerceAtLeast(1f)))
            }
        }
}

@Composable
internal fun LiquidGlassCircleIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tintColor: Color? = null,
    visualSize: Int = 36,
    iconContent: @Composable () -> Unit
) {
    val accent = tintColor ?: Color(0xFFD6EAFF)
    val isTinted = tintColor != null
    val coreBrush = remember(tintColor) {
        if (isTinted) {
            Brush.verticalGradient(
                colors = listOf(
                    accent.copy(alpha = 0.34f).compositeOver(Color(0xFF1A2535)),
                    accent.copy(alpha = 0.18f).compositeOver(Color(0xFF0E1520)),
                    accent.copy(alpha = 0.28f).compositeOver(Color(0xFF131D2B))
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF232E3F).copy(alpha = 0.90f),
                    Color(0xFF111722).copy(alpha = 0.94f),
                    Color(0xFF1A2332).copy(alpha = 0.90f)
                )
            )
        }
    }
    val rimBrush = remember(tintColor) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isTinted) 0.62f else 0.38f),
                accent.copy(alpha = if (isTinted) 0.42f else 0.18f),
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.30f)
            )
        )
    }

    IconButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(visualSize.dp)
                .shadow(
                    elevation = if (isTinted) 8.dp else 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = if (isTinted) accent.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.65f)
                )
                .clip(CircleShape)
                .background(coreBrush, CircleShape)
                .border(BorderStroke(1.dp, rimBrush), CircleShape)
        ) {
            iconContent()
        }
    }
}

@Composable
private fun LiquidGlassCategoryTile(
    color: Color,
    isSelected: Boolean,
    sizeDp: Int = 58,
    cornerDp: Int = 16,
    content: @Composable () -> Unit
) {
    val shape = remember(cornerDp) { RoundedCornerShape(cornerDp.dp) }
    val fillBrush = remember(color, isSelected) {
        Brush.verticalGradient(
            colors = listOf(
                color.copy(alpha = if (isSelected) 0.40f else 0.24f).compositeOver(Color(0xFF182230)),
                color.copy(alpha = if (isSelected) 0.24f else 0.14f).compositeOver(Color(0xFF0E141F)),
                color.copy(alpha = if (isSelected) 0.32f else 0.18f).compositeOver(Color(0xFF131B28))
            )
        )
    }
    val rimBrush = remember(color, isSelected) {
        if (isSelected) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    GlassSkyAccent.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.62f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.22f),
                    color.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.08f)
                )
            )
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .then(
                if (isSelected) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = color.copy(alpha = 0.50f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fillBrush, shape)
            .border(BorderStroke(if (isSelected) 1.6.dp else 1.dp, rimBrush), shape)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cr = cornerDp.dp.toPx()
                val sheen = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isSelected) 0.28f else 0.14f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.42f
                )
                onDrawBehind {
                    drawRoundRect(
                        brush = sheen,
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = Size((w - 2.dp.toPx()).coerceAtLeast(0f), h * 0.42f),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                }
            }
    ) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryPickerSheet(
    categories: List<CategoryItem>,
    customCategoryNames: Set<String>,
    selectedCategory: String,
    transactionType: TransactionType,
    onSelectCategory: (String) -> Unit,
    onAddCategory: (name: String, type: TransactionType, emoji: String, colorHex: Long) -> Boolean,
    onDeleteCustomCategory: (name: String, type: TransactionType) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var mode by remember { mutableStateOf(CategorySheetMode.CHOOSE) }
    var searchQuery by remember { mutableStateOf("") }
    var categoryToDelete by remember { mutableStateOf<String?>(null) }

    // Create category form state
    var newName by remember { mutableStateOf("") }
    var selectedColorHex by remember { mutableLongStateOf(CategoryPaletteHex[1]) }
    var selectedEmoji by remember { mutableStateOf(PresetCategoryEmojis.first()) }
    var isUsingCustomEmoji by remember { mutableStateOf(false) }
    var hiddenEmojiField by remember { mutableStateOf(TextFieldValue("")) }
    var createError by remember { mutableStateOf<String?>(null) }
    val emojiFocusRequester = remember { FocusRequester() }

    val customLower = remember(customCategoryNames) {
        customCategoryNames.map { it.trim().lowercase(Locale.ROOT) }.toSet()
    }

    val filteredCategories = remember(categories, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) categories
        else categories.filter { it.name.contains(q, ignoreCase = true) }
    }

    if (categoryToDelete != null) {
        val target = categoryToDelete!!
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            containerColor = GlassSheetBase,
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            title = {
                Text(
                    text = "Delete category?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Remove \"$target\" from your categories list? Existing entries using it will stay saved.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDeleteCustomCategory(target, transactionType)
                        categoryToDelete = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFFF6B81), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancel", color = GlassMutedText)
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val coroutineScope = rememberCoroutineScope()
        val currentMode by rememberUpdatedState(mode)
        val currentOnDismiss by rememberUpdatedState(onDismiss)

        // Intercept Back gesture inside the floating card's own Dialog window:
        // 1. If soft keyboard is open -> dismiss ONLY the keyboard & clear focus.
        // 2. If inside New Category -> return to Choose Category (do NOT throw back to New Entry).
        // 3. Otherwise -> close Category Picker back to New Entry.
        DisposableEffect(dialogView) {
            val backDispatcher = dialogView.findViewTreeOnBackPressedDispatcherOwner()?.onBackPressedDispatcher
            val callback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val rootInsets = ViewCompat.getRootWindowInsets(dialogView)
                    val isKeyboardOpen = rootInsets?.isVisible(WindowInsetsCompat.Type.ime()) == true ||
                        (rootInsets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0) > 0
                    if (isKeyboardOpen) {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    } else if (currentMode == CategorySheetMode.CREATE) {
                        createError = null
                        mode = CategorySheetMode.CHOOSE
                    } else {
                        currentOnDismiss()
                    }
                }
            }
            backDispatcher?.addCallback(callback)
            onDispose {
                callback.remove()
            }
        }

        Box(
            modifier = Modifier
                .imePadding()
                .padding(vertical = 16.dp)
                .fillMaxWidth(0.92f)
                .height(580.dp)
                .paisaLiquidGlassCardSurface(cornerRadius = 26)
                .testTag("category_picker_sheet")
        ) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    val forward = targetState == CategorySheetMode.CREATE
                    (fadeIn(tween(190, easing = androidx.compose.animation.core.FastOutSlowInEasing)) +
                        androidx.compose.animation.slideInHorizontally(
                            tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                        ) { width -> if (forward) (width * 0.14f).toInt() else -(width * 0.10f).toInt() } +
                        scaleIn(
                            initialScale = 0.985f,
                            animationSpec = tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                        )) togetherWith
                        (fadeOut(tween(130, easing = androidx.compose.animation.core.FastOutSlowInEasing)) +
                            androidx.compose.animation.slideOutHorizontally(
                                tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                            ) { width -> if (forward) -(width * 0.08f).toInt() else (width * 0.14f).toInt() } +
                            scaleOut(
                                targetScale = 0.99f,
                                animationSpec = tween(150, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                            ))
                },
                label = "category_sheet_mode",
                modifier = Modifier.fillMaxSize()
            ) { activeMode ->
                when (activeMode) {
                    CategorySheetMode.CHOOSE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Choose category",
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                LiquidGlassCircleIconButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        onDismiss()
                                    },
                                    contentDescription = "Close",
                                    modifier = Modifier.testTag("close_category_picker_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Liquid Glass Search bar + circular "+" button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "Find a category",
                                            color = GlassMutedText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Search categories",
                                            tint = GlassMutedText,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Default.Clear,
                                                    contentDescription = "Clear search",
                                                    tint = GlassMutedText,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(50),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = GlassRecessedBg.copy(alpha = 0.88f),
                                        unfocusedContainerColor = GlassRecessedBg.copy(alpha = 0.72f),
                                        focusedBorderColor = GlassSkyAccent,
                                        unfocusedBorderColor = GlassSubtleBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        cursorColor = GlassSkyAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("category_search_input")
                                )

                                LiquidGlassCircleIconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        newName = searchQuery.trim().take(28)
                                        createError = null
                                        isUsingCustomEmoji = false
                                        hiddenEmojiField = TextFieldValue("")
                                        mode = CategorySheetMode.CREATE
                                    },
                                    contentDescription = "Add custom category",
                                    tintColor = GlassSkyAccent,
                                    visualSize = 46,
                                    modifier = Modifier.testTag("open_new_category_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add custom category",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // 4-column Liquid Glass category grid
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                if (filteredCategories.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "No matching categories",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Tap + to create \"${searchQuery.trim()}\"",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GlassMutedText
                                        )
                                    }
                                } else {
                                    filteredCategories.chunked(4).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowItems.forEach { cat ->
                                                val isSelected = selectedCategory.equals(cat.name, ignoreCase = true)
                                                val isCustom = cat.name.trim().lowercase(Locale.ROOT) in customLower
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .combinedClickable(
                                                            onClick = {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                keyboardController?.hide()
                                                                focusManager.clearFocus()
                                                                onSelectCategory(cat.name)
                                                                onDismiss()
                                                            },
                                                            onLongClick = if (isCustom) {
                                                                {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    categoryToDelete = cat.name
                                                                }
                                                            } else null
                                                        )
                                                        .padding(vertical = 2.dp, horizontal = 2.dp)
                                                        .testTag("picker_cat_${cat.name.replace(" ", "_").lowercase(Locale.ROOT)}")
                                                ) {
                                                    LiquidGlassCategoryTile(
                                                        color = cat.color,
                                                        isSelected = isSelected,
                                                        sizeDp = 58,
                                                        cornerDp = 16
                                                    ) {
                                                        if (!cat.emoji.isNullOrBlank()) {
                                                            Text(
                                                                text = cat.emoji,
                                                                fontSize = 26.sp
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = cat.icon,
                                                                contentDescription = cat.name,
                                                                tint = cat.color,
                                                                modifier = Modifier.size(26.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = cat.name,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 11.sp,
                                                            lineHeight = 13.5.sp
                                                        ),
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            repeat(4 - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            if (customCategoryNames.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Long-press a custom category to delete",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }

                    CategorySheetMode.CREATE -> {
                        val selectedColor = remember(selectedColorHex) { Color(selectedColorHex) }
                        val isDuplicate = remember(newName, categories) {
                            val trimmed = newName.trim()
                            trimmed.isNotEmpty() && categories.any { it.name.equals(trimmed, ignoreCase = true) }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            // Hidden 1dp input exclusively to summon the native Android emoji keyboard on tap
                            BasicTextField(
                                value = hiddenEmojiField,
                                onValueChange = { incoming ->
                                    val picked = extractLastGrapheme(incoming.text)
                                    if (picked != null) {
                                        selectedEmoji = picked
                                        isUsingCustomEmoji = true
                                        hiddenEmojiField = TextFieldValue(
                                            text = picked,
                                            selection = TextRange(picked.length)
                                        )
                                    } else {
                                        hiddenEmojiField = incoming
                                    }
                                },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
                                cursorBrush = SolidColor(Color.Transparent),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                    }
                                ),
                                modifier = Modifier
                                    .size(1.dp)
                                    .alpha(0f)
                                    .focusRequester(emojiFocusRequester)
                                    .testTag("hidden_keyboard_emoji_input")
                            )

                            // Header: New category | Back | X
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "New category",
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                keyboardController?.hide()
                                                focusManager.clearFocus()
                                                createError = null
                                                mode = CategorySheetMode.CHOOSE
                                            }
                                            .padding(horizontal = 4.dp)
                                            .testTag("new_category_back_btn")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(GlassInnerBg.copy(alpha = 0.72f), RoundedCornerShape(50))
                                                .border(1.dp, GlassSubtleBorder, RoundedCornerShape(50))
                                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = "Back",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFE2E8F0)
                                            )
                                        }
                                    }
                                    LiquidGlassCircleIconButton(
                                        onClick = {
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                            onDismiss()
                                        },
                                        contentDescription = "Close",
                                        modifier = Modifier.testTag("close_new_category_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {

                            Spacer(modifier = Modifier.height(14.dp))

                            // Liquid Glass Preview Tile + Category Name Input
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LiquidGlassCategoryTile(
                                    color = selectedColor,
                                    isSelected = true,
                                    sizeDp = 56,
                                    cornerDp = 16
                                ) {
                                    Text(
                                        text = selectedEmoji,
                                        fontSize = 27.sp
                                    )
                                }

                                OutlinedTextField(
                                    value = newName,
                                    onValueChange = {
                                        if (it.length <= 28) {
                                            newName = it
                                            createError = null
                                        }
                                    },
                                    placeholder = {
                                        Text(
                                            text = "Category name",
                                            color = GlassMutedText,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                        }
                                    ),
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = GlassRecessedBg.copy(alpha = 0.88f),
                                        unfocusedContainerColor = GlassRecessedBg.copy(alpha = 0.72f),
                                        focusedBorderColor = GlassSkyAccent,
                                        unfocusedBorderColor = GlassSubtleBorder,
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        cursorColor = GlassSkyAccent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("new_category_name_input")
                                )
                            }

                            if (createError != null || isDuplicate) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = createError ?: "A category with this name already exists",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFF8A80)
                                )
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            // Colour Swatches
                            Text(
                                text = "Colour",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = GlassMutedText
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CategoryPaletteHex.forEach { hex ->
                                    val swatchColor = Color(hex)
                                    val isColorSelected = selectedColorHex == hex
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedColorHex = hex
                                            }
                                            .testTag("cat_color_${hex.toString(16)}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .then(
                                                    if (isColorSelected) {
                                                        Modifier
                                                            .shadow(6.dp, CircleShape, spotColor = swatchColor)
                                                            .border(2.5.dp, Color.White, CircleShape)
                                                    } else {
                                                        Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                                    }
                                                )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Emoji Icon Grid (20 presets + dashed button opening native keyboard directly)
                            Text(
                                text = "Icon",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = GlassMutedText
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            val allSlots = remember { PresetCategoryEmojis + listOf<String?>(null) }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allSlots.chunked(7).forEach { rowSlots ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        rowSlots.forEach { emoji ->
                                            if (emoji != null) {
                                                val isEmojiSelected = selectedEmoji == emoji && !isUsingCustomEmoji
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(
                                                            if (isEmojiSelected) {
                                                                Color.White.copy(alpha = 0.14f)
                                                            } else {
                                                                Color.Transparent
                                                            }
                                                        )
                                                        .border(
                                                            width = if (isEmojiSelected) 1.dp else 0.dp,
                                                            color = if (isEmojiSelected) {
                                                                Color.White.copy(alpha = 0.42f)
                                                            } else {
                                                                Color.Transparent
                                                            },
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            keyboardController?.hide()
                                                            focusManager.clearFocus()
                                                            selectedEmoji = emoji
                                                            isUsingCustomEmoji = false
                                                        }
                                                ) {
                                                    Text(text = emoji, fontSize = 24.sp)
                                                }
                                            } else {
                                                // Dashed smiley button: directly opens the device keyboard for emoji entry
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(
                                                            if (isUsingCustomEmoji) {
                                                                GlassSkyAccent.copy(alpha = 0.16f)
                                                            } else {
                                                                Color.Transparent
                                                            }
                                                        )
                                                        .drawBehind {
                                                            val stroke = Stroke(
                                                                width = 1.4.dp.toPx(),
                                                                pathEffect = PathEffect.dashPathEffect(
                                                                    floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                                                                    0f
                                                                )
                                                            )
                                                            drawRoundRect(
                                                                color = if (isUsingCustomEmoji) {
                                                                    GlassSkyAccent.copy(alpha = 0.90f)
                                                                } else {
                                                                    Color.White.copy(alpha = 0.30f)
                                                                },
                                                                cornerRadius = CornerRadius(14.dp.toPx()),
                                                                style = stroke
                                                            )
                                                        }
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            hiddenEmojiField = TextFieldValue(
                                                                text = "",
                                                                selection = TextRange(0)
                                                            )
                                                            coroutineScope.launch {
                                                                delay(40)
                                                                emojiFocusRequester.requestFocus()
                                                                keyboardController?.show()
                                                            }
                                                        }
                                                        .testTag("custom_emoji_keyboard_btn")
                                                ) {
                                                    if (isUsingCustomEmoji) {
                                                        Text(text = selectedEmoji, fontSize = 23.sp)
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Default.SentimentSatisfiedAlt,
                                                            contentDescription = "Open keyboard to pick emoji",
                                                            tint = GlassMutedText,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        repeat(7 - rowSlots.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            } // End scrollable create form

                            Spacer(modifier = Modifier.height(16.dp))

                            // Fixed Paisa Action Blue button (does NOT change color with swatch!)
                            val canSave = newName.trim().isNotEmpty() && !isDuplicate
                            FrostedGlassButton(
                                onClick = {
                                    val cleanName = newName.trim()
                                    if (cleanName.isNotEmpty()) {
                                        val saved = onAddCategory(cleanName, transactionType, selectedEmoji, selectedColorHex)
                                        if (saved) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                            onSelectCategory(cleanName)
                                            onDismiss()
                                        } else {
                                            createError = "Category already exists"
                                        }
                                    }
                                },
                                enabled = canSave,
                                accentColor = GlassActionBlue,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("confirm_add_category_btn")
                            ) {
                                Text(
                                    text = "Add category",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (canSave) Color.White else Color.White.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
