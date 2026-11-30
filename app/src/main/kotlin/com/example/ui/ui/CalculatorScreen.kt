package com.example.ui.ui

import android.content.ClipData
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.data.CalculatorPreferences
import com.example.ui.data.HistoryItem
import com.example.ui.math.AngleMode
import com.example.ui.math.EvalResult
import com.example.ui.math.ExpressionEvaluator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CalculatorApp() {
    val context = LocalContext.current
    val prefs = remember { CalculatorPreferences(context) }
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var isDarkMode by rememberSaveable { mutableStateOf(prefs.loadDarkMode()) }
    var isScientific by rememberSaveable { mutableStateOf(prefs.loadScientificMode()) }
    var isInverse by rememberSaveable { mutableStateOf(false) }
    var angleModeName by rememberSaveable { mutableStateOf(prefs.loadAngleMode().name) }
    val angleMode = remember(angleModeName) { AngleMode.valueOf(angleModeName) }

    var memoryValue by rememberSaveable { mutableDoubleStateOf(prefs.loadMemory()) }
    var history by remember { mutableStateOf(prefs.loadHistory()) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var showCopiedBadge by remember { mutableStateOf(false) }

    var displayInput by rememberSaveable { mutableStateOf("0") }
    var equationDisplay by rememberSaveable { mutableStateOf("") }
    var justEvaluated by rememberSaveable { mutableStateOf(false) }
    var isError by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(showCopiedBadge) {
        if (showCopiedBadge) {
            delay(1300)
            showCopiedBadge = false
        }
    }

    val livePreview by remember {
        derivedStateOf {
            if (isError || justEvaluated) null
            else ExpressionEvaluator.evaluatePreview(displayInput, angleMode)
        }
    }

    val baseColor by animateColorAsState(
        targetValue = if (isDarkMode) Color(0xFF2D3436) else Color(0xFFE0E5EC),
        animationSpec = tween(300),
        label = "baseColor"
    )

    val lShadowColor = if (isDarkMode) Color(0xFF3D4547) else Color(0xFFFFFFFF)
    val dShadowColor = if (isDarkMode) Color(0xFF1A1E1F) else Color(0xFFABB5CC)

    val textColor = if (isDarkMode) Color(0xFFE0E0E0) else Color(0xFF37474F)
    val textGrayColor = if (isDarkMode) Color(0xFFAAAAAA) else Color(0xFF8898AA)

    val acBtnColor = if (isDarkMode) Color(0xFFC62828) else Color(0xFFEF9A9A)
    val percentBtnColor = if (isDarkMode) Color(0xFF1565C0) else Color(0xFF90CAF9)
    val opBtnColor = if (isDarkMode) Color(0xFF512DA8) else Color(0xFFB39DDB)
    val equalsBtnColor = if (isDarkMode) Color(0xFF2E7D32) else Color(0xFFA5D6A7)

    val mainButtonHeight by animateDpAsState(
        targetValue = if (isScientific) 54.dp else 70.dp,
        animationSpec = tween(220),
        label = "buttonHeight"
    )
    val mainButtonRadius by animateDpAsState(
        targetValue = if (isScientific) 27.dp else 35.dp,
        animationSpec = tween(220),
        label = "buttonRadius"
    )
    val rowSpacing by animateDpAsState(
        targetValue = if (isScientific) 10.dp else 15.dp,
        animationSpec = tween(220),
        label = "rowSpacing"
    )

    val clearAll: () -> Unit = {
        displayInput = "0"
        equationDisplay = ""
        justEvaluated = false
        isError = false
    }

    val onAction: (String) -> Unit = { action ->
        when (action) {
            "AC" -> clearAll()

            "⌫" -> {
                if (isError || justEvaluated) {
                    clearAll()
                } else {
                    val matchedFn = ExpressionEvaluator.FUNCTION_TOKENS.firstOrNull {
                        displayInput.endsWith(it)
                    }
                    displayInput = when {
                        matchedFn != null && displayInput.length > matchedFn.length ->
                            displayInput.dropLast(matchedFn.length)
                        matchedFn != null -> "0"
                        displayInput.length > 1 -> displayInput.dropLast(1)
                        else -> "0"
                    }
                }
            }

            "=" -> {
                if (!isError) {
                    when (val res = ExpressionEvaluator.evaluate(displayInput, angleMode)) {
                        is EvalResult.Success -> {
                            val expr = displayInput
                            if (expr != res.formatted) {
                                val updated = listOf(
                                    HistoryItem(
                                        id = System.currentTimeMillis(),
                                        expression = expr,
                                        result = res.formatted,
                                        timestamp = System.currentTimeMillis()
                                    )
                                ) + history
                                history = updated.take(100)
                                prefs.saveHistory(history)
                            }
                            equationDisplay = "$expr ="
                            displayInput = res.formatted
                            justEvaluated = true
                            isError = false
                        }
                        is EvalResult.Error -> {
                            equationDisplay = displayInput
                            displayInput = res.message
                            justEvaluated = false
                            isError = true
                        }
                    }
                }
            }

            "+", "-", "×", "÷", "^" -> {
                if (isError) {
                    if (action == "-") {
                        displayInput = "-"
                        equationDisplay = ""
                        isError = false
                        justEvaluated = false
                    }
                } else {
                    justEvaluated = false
                    equationDisplay = ""
                    val last = displayInput.lastOrNull()
                    when {
                        displayInput == "0" && action == "-" -> {
                            displayInput = "-"
                        }
                        displayInput == "-" -> {
                            if (action == "+") displayInput = "0"
                        }
                        last == '(' && action == "-" -> {
                            displayInput += "-"
                        }
                        last == '(' -> Unit
                        last != null && last in charArrayOf('+', '-', '×', '÷', '^') -> {
                            val prev = displayInput.getOrNull(displayInput.length - 2)
                            if (prev == '(' && last == '-') {
                                Unit
                            } else {
                                displayInput = displayInput.dropLast(1) + action
                            }
                        }
                        last == '.' -> {
                            displayInput += "0$action"
                        }
                        else -> {
                            displayInput += action
                        }
                    }
                }
            }

            "%", "!" -> {
                if (!isError) {
                    justEvaluated = false
                    val last = displayInput.lastOrNull()
                    if (last != null && (last.isDigit() || last in charArrayOf(')', 'π', 'e', '%', '!'))) {
                        displayInput += action
                    }
                }
            }

            "." -> {
                if (isError || justEvaluated) {
                    displayInput = "0."
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else {
                    val last = displayInput.lastOrNull()
                    val segment = trailingNumberSegment(displayInput)
                    when {
                        last == null || last in charArrayOf('+', '-', '×', '÷', '^', '(') -> {
                            displayInput += "0."
                        }
                        last in charArrayOf(')', '%', '!', 'π', 'e') -> {
                            displayInput += "×0."
                        }
                        !segment.contains('.') -> {
                            displayInput += "."
                        }
                    }
                }
            }

            "(" -> {
                if (isError || justEvaluated || displayInput == "0") {
                    displayInput = "("
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else {
                    displayInput += "("
                }
            }

            ")" -> {
                if (!isError) {
                    val openCount = displayInput.count { it == '(' }
                    val closeCount = displayInput.count { it == ')' }
                    val last = displayInput.lastOrNull()
                    if (openCount > closeCount && last != null &&
                        last !in charArrayOf('(', '+', '-', '×', '÷', '^', '.')
                    ) {
                        displayInput += ")"
                    }
                }
            }

            "π", "e" -> {
                if (isError || justEvaluated || displayInput == "0") {
                    displayInput = action
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else {
                    displayInput += action
                }
            }

            "sin", "cos", "tan", "sin⁻¹", "cos⁻¹", "tan⁻¹", "ln", "log", "√" -> {
                val token = "$action("
                if (isError || justEvaluated || displayInput == "0") {
                    displayInput = token
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else {
                    displayInput += token
                }
            }

            "x²" -> {
                if (!isError) {
                    justEvaluated = false
                    val last = displayInput.lastOrNull()
                    if (last != null && (last.isDigit() || last in charArrayOf(')', 'π', 'e', '!'))) {
                        displayInput += "^2"
                    }
                }
            }

            "xʸ" -> {
                if (!isError) {
                    justEvaluated = false
                    val last = displayInput.lastOrNull()
                    if (last != null && (last.isDigit() || last in charArrayOf(')', 'π', 'e', '!', '%'))) {
                        displayInput += "^"
                    }
                }
            }

            "1/x" -> {
                if (isError || displayInput == "0") {
                    displayInput = "1÷("
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else {
                    displayInput = "1÷($displayInput)"
                    justEvaluated = false
                }
            }

            "eˣ" -> {
                val token = "e^("
                if (isError || justEvaluated || displayInput == "0") {
                    displayInput = token
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else {
                    displayInput += token
                }
            }

            "10ˣ" -> {
                val token = "10^("
                if (isError || justEvaluated || displayInput == "0") {
                    displayInput = token
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else {
                    displayInput += token
                }
            }

            "INV" -> isInverse = !isInverse

            "MC" -> {
                memoryValue = 0.0
                prefs.saveMemory(0.0)
            }

            "MR" -> {
                val formattedMem = ExpressionEvaluator.formatNumber(memoryValue)
                if (isError || justEvaluated || displayInput == "0") {
                    displayInput = formattedMem
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else {
                    val last = displayInput.lastOrNull()
                    displayInput += if (last != null && (last.isDigit() || last in charArrayOf('.', ')', 'π', 'e'))) {
                        "×$formattedMem"
                    } else {
                        formattedMem
                    }
                }
            }

            "M+" -> {
                if (!isError) {
                    val res = ExpressionEvaluator.evaluate(displayInput, angleMode)
                    if (res is EvalResult.Success) {
                        memoryValue += res.value
                        prefs.saveMemory(memoryValue)
                    }
                }
            }

            "M-" -> {
                if (!isError) {
                    val res = ExpressionEvaluator.evaluate(displayInput, angleMode)
                    if (res is EvalResult.Success) {
                        memoryValue -= res.value
                        prefs.saveMemory(memoryValue)
                    }
                }
            }

            else -> {
                // Digits "0".."9"
                if (isError || justEvaluated) {
                    displayInput = action
                    equationDisplay = ""
                    justEvaluated = false
                    isError = false
                } else if (displayInput == "0") {
                    displayInput = action
                } else {
                    val segment = trailingNumberSegment(displayInput)
                    displayInput = if (segment == "0") {
                        displayInput.dropLast(1) + action
                    } else {
                        displayInput + action
                    }
                }
            }
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(displayInput) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            // --- DISPLAY SCREEN ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = if (isScientific) 18.dp else 28.dp, top = 8.dp)
                    .background(baseColor, RoundedCornerShape(24.dp))
                    .neumorphic(
                        cornerRadius = 24.dp,
                        blurRadius = 12.dp,
                        offsetX = 6.dp,
                        offsetY = 6.dp,
                        lightShadowColor = lShadowColor,
                        darkShadowColor = dShadowColor,
                        isInset = true
                    )
            ) {
                // Top-Left Subtle Controls (History, SCI, DEG/RAD, Memory badge)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 14.dp, start = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeumorphicMiniPill(
                        isActive = showHistory,
                        activeColor = opBtnColor,
                        baseColor = baseColor,
                        lShadowColor = lShadowColor,
                        dShadowColor = dShadowColor,
                        contentDescriptionText = "Calculation history",
                        onClick = { showHistory = true }
                    ) {
                        HistoryGlyph(color = if (showHistory) Color.White else textColor)
                    }

                    NeumorphicMiniPill(
                        isActive = isScientific,
                        activeColor = opBtnColor,
                        baseColor = baseColor,
                        lShadowColor = lShadowColor,
                        dShadowColor = dShadowColor,
                        contentDescriptionText = "Toggle scientific calculator",
                        onClick = {
                            isScientific = !isScientific
                            prefs.saveScientificMode(isScientific)
                        }
                    ) {
                        Text(
                            text = "SCI",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isScientific) Color.White else textColor
                        )
                    }

                    if (isScientific) {
                        NeumorphicMiniPill(
                            isActive = false,
                            activeColor = percentBtnColor,
                            baseColor = baseColor,
                            lShadowColor = lShadowColor,
                            dShadowColor = dShadowColor,
                            contentDescriptionText = "Toggle degrees or radians",
                            onClick = {
                                val next = if (angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
                                angleModeName = next.name
                                prefs.saveAngleMode(next)
                            }
                        ) {
                            Text(
                                text = angleModeName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = percentBtnColor
                            )
                        }
                    }

                    if (memoryValue != 0.0) {
                        Text(
                            text = "M",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = equalsBtnColor,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                }

                // Top-Right Dark/White Switch (Original Mobinkakei Switch)
                MobinkakeiToggleRow(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 14.dp, end = 14.dp),
                    isDarkMode = isDarkMode,
                    onCheckedChange = {
                        isDarkMode = it
                        prefs.saveDarkMode(it)
                    },
                    baseColor = baseColor,
                    lShadowColor = lShadowColor,
                    dShadowColor = dShadowColor,
                    textColor = textColor
                )

                // Copied feedback pill
                CopiedBadge(
                    visible = showCopiedBadge,
                    textColor = textGrayColor,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp, bottom = 24.dp)
                )

                // Numbers & Live Preview aligned at the bottom-right
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .fillMaxWidth()
                        .padding(bottom = 20.dp, end = 22.dp, start = 22.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    val secondaryText = when {
                        equationDisplay.isNotEmpty() -> equationDisplay
                        livePreview != null -> "= $livePreview"
                        else -> ""
                    }
                    Text(
                        text = secondaryText,
                        fontSize = 18.sp,
                        color = textGrayColor,
                        textAlign = TextAlign.End,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val displayFontSize = when {
                        displayInput.length > 14 -> 30.sp
                        displayInput.length > 10 -> 38.sp
                        else -> 48.sp
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!isError && displayInput.isNotEmpty()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val textToCopy = displayInput
                                    coroutineScope.launch {
                                        clipboard.setClipEntry(
                                            ClipData.newPlainText("Calculator", textToCopy).toClipEntry()
                                        )
                                    }
                                    showCopiedBadge = true
                                }
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Row(modifier = Modifier.horizontalScroll(scrollState)) {
                            Text(
                                text = displayInput,
                                fontSize = displayFontSize,
                                color = if (isError) acBtnColor else textColor,
                                fontWeight = FontWeight.Light,
                                textAlign = TextAlign.End,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // --- EXPANDABLE SCIENTIFIC + MEMORY PANEL ---
            AnimatedVisibility(
                visible = isScientific,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val rowA = listOf("MC", "MR", "M+", "M-", "INV", "1/x")
                    val rowB = listOf("(", ")", if (isInverse) "x²" else "√", "xʸ", "!", "π")
                    val rowC = if (isInverse) {
                        listOf("sin⁻¹", "cos⁻¹", "tan⁻¹", "eˣ", "10ˣ", "e")
                    } else {
                        listOf("sin", "cos", "tan", "ln", "log", "e")
                    }

                    listOf(rowA, rowB, rowC).forEach { items ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items.forEach { sym ->
                                CompactSciButton(
                                    symbol = sym,
                                    modifier = Modifier.weight(1f),
                                    isHighlighted = sym == "INV" && isInverse,
                                    highlightColor = opBtnColor,
                                    backgroundColor = baseColor,
                                    textColor = if (sym in rowA) textGrayColor else textColor,
                                    onClick = onAction,
                                    lShadowColor = lShadowColor,
                                    dShadowColor = dShadowColor
                                )
                            }
                        }
                    }
                }
            }

            // --- MAIN 4x5 KEYPAD GRID (ORIGINAL LAYOUT PRESERVED) ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                val gap = 14.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    CalcButton("AC", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = acBtnColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor, textColorOverride = Color.White, accessibilityLabel = "Clear all")
                    CalcButton("⌫", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = acBtnColor, onClick = onAction, onLongClick = clearAll, lShadowColor = lShadowColor, dShadowColor = dShadowColor, textColorOverride = Color.White, accessibilityLabel = "Backspace")
                    CalcButton("%", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = percentBtnColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor, textColorOverride = Color.White, accessibilityLabel = "Percent")
                    CalcButton("÷", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = opBtnColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor, textColorOverride = Color.White, accessibilityLabel = "Divide")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    CalcButton("7", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("8", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("9", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("×", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = opBtnColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor, textColorOverride = Color.White, accessibilityLabel = "Multiply")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    CalcButton("4", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("5", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("6", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("-", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = opBtnColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor, textColorOverride = Color.White, accessibilityLabel = "Subtract")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    CalcButton("1", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("2", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("3", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor)
                    CalcButton("+", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = opBtnColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor, textColorOverride = Color.White, accessibilityLabel = "Add")
                }
                // Exact alignment: "0" spans 2 columns + 1 gap; "." and "=" match columns 3 & 4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    CalcButton(
                        symbol = "0",
                        modifier = Modifier.weight(1f),
                        height = mainButtonHeight,
                        cornerRadius = mainButtonRadius,
                        backgroundColor = baseColor,
                        textColor = textColor,
                        onClick = onAction,
                        lShadowColor = lShadowColor,
                        dShadowColor = dShadowColor
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        CalcButton(".", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = baseColor, textColor = textColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor, accessibilityLabel = "Decimal point")
                        CalcButton("=", Modifier.weight(1f), mainButtonHeight, cornerRadius = mainButtonRadius, backgroundColor = equalsBtnColor, onClick = onAction, lShadowColor = lShadowColor, dShadowColor = dShadowColor, textColorOverride = Color.White, accessibilityLabel = "Equals")
                    }
                }
            }
        }

        // --- SLIDE-UP HISTORY OVERLAY ---
        HistoryOverlay(
            visible = showHistory,
            history = history,
            baseColor = baseColor,
            lShadowColor = lShadowColor,
            dShadowColor = dShadowColor,
            textColor = textColor,
            textGrayColor = textGrayColor,
            accentDangerColor = acBtnColor,
            accentOpColor = opBtnColor,
            onDismiss = { showHistory = false },
            onSelectResult = { res ->
                displayInput = res
                equationDisplay = ""
                justEvaluated = true
                isError = false
                showHistory = false
            },
            onSelectExpression = { expr ->
                displayInput = expr
                equationDisplay = ""
                justEvaluated = false
                isError = false
                showHistory = false
            },
            onDeleteItem = { id ->
                history = history.filterNot { it.id == id }
                prefs.saveHistory(history)
            },
            onClearAll = {
                history = emptyList()
                prefs.saveHistory(emptyList())
            }
        )
    }
}

@Composable
private fun CopiedBadge(
    visible: Boolean,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Text(
            text = "Copied",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

private fun trailingNumberSegment(expr: String): String {
    var i = expr.length - 1
    while (i >= 0) {
        val c = expr[i]
        if (c.isDigit() || c == '.') {
            i--
        } else {
            break
        }
    }
    return expr.substring(i + 1)
}
