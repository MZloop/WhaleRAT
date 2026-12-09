package kitty.xd.Ui.Screen

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kitty.xd.Ui.AppFont

enum class BinaryOperator(val symbol: String) {
    ADD("+"),
    SUBTRACT("−"),
    MULTIPLY("×"),
    DIVIDE("÷")
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CalculatorScreen() {
    val haptic = LocalHapticFeedback.current
    val state = remember { CalculatorState() }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {}
    }

    // Outer Background Box (Supports Desktop / Tablet Responsive Centered Container)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.key) {
                        Key.Zero, Key.NumPad0 -> { state.onDigit("0"); true }
                        Key.One, Key.NumPad1 -> { state.onDigit("1"); true }
                        Key.Two, Key.NumPad2 -> { state.onDigit("2"); true }
                        Key.Three, Key.NumPad3 -> { state.onDigit("3"); true }
                        Key.Four, Key.NumPad4 -> { state.onDigit("4"); true }
                        Key.Five, Key.NumPad5 -> { state.onDigit("5"); true }
                        Key.Six, Key.NumPad6 -> { state.onDigit("6"); true }
                        Key.Seven, Key.NumPad7 -> { state.onDigit("7"); true }
                        Key.Eight, Key.NumPad8 -> { state.onDigit("8"); true }
                        Key.Nine, Key.NumPad9 -> { state.onDigit("9"); true }
                        Key.Plus, Key.NumPadAdd -> { state.onOperator(BinaryOperator.ADD); true }
                        Key.Minus, Key.NumPadSubtract -> { state.onOperator(BinaryOperator.SUBTRACT); true }
                        Key.Multiply, Key.NumPadMultiply -> { state.onOperator(BinaryOperator.MULTIPLY); true }
                        Key.Slash, Key.NumPadDivide -> { state.onOperator(BinaryOperator.DIVIDE); true }
                        Key.Equals, Key.Enter, Key.NumPadEnter -> { state.onEquals(); true }
                        Key.Backspace -> { state.onBackspace(); true }
                        Key.Escape -> { state.onClear(); true }
                        Key.Period, Key.Comma, Key.NumPadDot -> { state.onDecimal(); true }
                        else -> false
                    }
                } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            // --- Display Area ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (kotlin.math.abs(dragAmount) > 10) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                state.onBackspace()
                            }
                        }
                    },
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                val text = state.displayValue
                val fontSize = when {
                    text.length > 12 -> 34.sp
                    text.length > 10 -> 44.sp
                    text.length > 8 -> 56.sp
                    text.length > 6 -> 68.sp
                    else -> 80.sp
                }

                Text(
                    text = text,
                    color = Color.White,
                    fontFamily = AppFont,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Light,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp, end = 8.dp)
                )
            }

            // --- Keypad Grid (5 Rows x 4 Columns) ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val orangeColor = Color(0xFFFF9F0A)
                val darkGrayColor = Color(0xFF333333)

                // Row 1: AC, +/-, %, ÷
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CalcButton(
                        modifier = Modifier.weight(1f),
                        backgroundColor = orangeColor,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onClear()
                        }
                    ) {
                        Text(
                            text = "AC",
                            color = Color.White,
                            fontFamily = AppFont,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    CalcButton(
                        modifier = Modifier.weight(1f),
                        backgroundColor = orangeColor,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onToggleSign()
                        }
                    ) {
                        Text(
                            text = "⁺/₋",
                            color = Color.White,
                            fontFamily = AppFont,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    CalcButton(
                        modifier = Modifier.weight(1f),
                        backgroundColor = orangeColor,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onPercent()
                        }
                    ) {
                        Text(
                            text = "%",
                            color = Color.White,
                            fontFamily = AppFont,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    CalcOperatorButton(
                        modifier = Modifier.weight(1f),
                        symbol = "÷",
                        isActive = state.activeOperator == BinaryOperator.DIVIDE && !state.isTypingNewNumber,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onOperator(BinaryOperator.DIVIDE)
                        }
                    )
                }

                // Row 2: 7, 8, 9, ×
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CalcNumberButton("7", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("7")
                    }
                    CalcNumberButton("8", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("8")
                    }
                    CalcNumberButton("9", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("9")
                    }
                    CalcOperatorButton(
                        modifier = Modifier.weight(1f),
                        symbol = "×",
                        isActive = state.activeOperator == BinaryOperator.MULTIPLY && !state.isTypingNewNumber,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onOperator(BinaryOperator.MULTIPLY)
                        }
                    )
                }

                // Row 3: 4, 5, 6, −
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CalcNumberButton("4", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("4")
                    }
                    CalcNumberButton("5", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("5")
                    }
                    CalcNumberButton("6", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("6")
                    }
                    CalcOperatorButton(
                        modifier = Modifier.weight(1f),
                        symbol = "−",
                        isActive = state.activeOperator == BinaryOperator.SUBTRACT && !state.isTypingNewNumber,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onOperator(BinaryOperator.SUBTRACT)
                        }
                    )
                }

                // Row 4: 1, 2, 3, +
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CalcNumberButton("1", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("1")
                    }
                    CalcNumberButton("2", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("2")
                    }
                    CalcNumberButton("3", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDigit("3")
                    }
                    CalcOperatorButton(
                        modifier = Modifier.weight(1f),
                        symbol = "+",
                        isActive = state.activeOperator == BinaryOperator.ADD && !state.isTypingNewNumber,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onOperator(BinaryOperator.ADD)
                        }
                    )
                }

                // Row 5: 0 (wide), ., =
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Wide "0" Button
                    CalcWideZeroButton(
                        modifier = Modifier.weight(2f),
                        backgroundColor = darkGrayColor,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onDigit("0")
                        }
                    )

                    CalcNumberButton(".", darkGrayColor, Modifier.weight(1f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        state.onDecimal()
                    }

                    CalcButton(
                        modifier = Modifier.weight(1f),
                        backgroundColor = orangeColor,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            state.onEquals()
                        }
                    ) {
                        Text(
                            text = "=",
                            color = Color.White,
                            fontFamily = AppFont,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

// --- Number Button (0-9, .) ---
@Composable
private fun CalcNumberButton(
    text: String,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    CalcButton(
        modifier = modifier,
        backgroundColor = backgroundColor,
        onClick = onClick
    ) {
        Text(
            text = text,
            color = Color.White,
            fontFamily = AppFont,
            fontSize = 32.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// --- Operator Button with Smooth Active Inversion ---
@Composable
private fun CalcOperatorButton(
    modifier: Modifier = Modifier,
    symbol: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val orangeColor = Color(0xFFFF9F0A)
    val bgColor by animateColorAsState(
        targetValue = if (isActive) Color.White else orangeColor,
        animationSpec = tween(durationMillis = 120),
        label = "opBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (isActive) orangeColor else Color.White,
        animationSpec = tween(durationMillis = 120),
        label = "opText"
    )

    CalcButton(
        modifier = modifier,
        backgroundColor = bgColor,
        onClick = onClick
    ) {
        Text(
            text = symbol,
            color = textColor,
            fontFamily = AppFont,
            fontSize = 36.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// --- Standard Circular Button ---
@Composable
private fun CalcButton(
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "btnScale"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (isPressed) backgroundColor.copy(alpha = 0.75f) else backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

// --- Wide "0" Capsule Button ---
@Composable
private fun CalcWideZeroButton(
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "wideBtnScale"
    )

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(percent = 50))
            .background(if (isPressed) backgroundColor.copy(alpha = 0.75f) else backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        val buttonHeight = (maxWidth - 14.dp) / 2f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(buttonHeight),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "0",
                color = Color.White,
                fontFamily = AppFont,
                fontSize = 32.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = buttonHeight * 0.4f)
            )
        }
    }
}

// --- Calculator State & High Precision Mathematical Engine ---
private class CalculatorState {
    var displayValue by mutableStateOf("0")
    var accumulatedValue by mutableStateOf<BigDecimal?>(null)
    var activeOperator by mutableStateOf<BinaryOperator?>(null)
    var isTypingNewNumber by mutableStateOf(false)
    var lastOperand by mutableStateOf<BigDecimal?>(null)
    var lastOperator by mutableStateOf<BinaryOperator?>(null)

    fun onDigit(digit: String) {
        if (!isTypingNewNumber || displayValue == "0" || displayValue == "Error") {
            displayValue = digit
            isTypingNewNumber = true
        } else {
            val clean = displayValue.replace(",", "")
            val rawDigits = clean.replace(".", "").replace("-", "")
            if (rawDigits.length < 10) {
                if (clean.contains(".")) {
                    val parts = clean.split(".")
                    val formattedInt = formatIntegerPart(parts[0])
                    displayValue = "$formattedInt.${parts.getOrElse(1) { "" }}$digit"
                } else {
                    val newRaw = clean + digit
                    displayValue = formatIntegerPart(newRaw)
                }
            }
        }
    }

    fun onDecimal() {
        if (!isTypingNewNumber || displayValue == "Error") {
            displayValue = "0."
            isTypingNewNumber = true
        } else if (!displayValue.contains(".")) {
            displayValue += "."
        }
    }

    fun onBackspace() {
        if (displayValue == "Error") {
            onClear()
            return
        }
        val clean = displayValue.replace(",", "")
        if (clean.length <= 1 || (clean.length == 2 && clean.startsWith("-"))) {
            displayValue = "0"
            isTypingNewNumber = false
        } else {
            val trimmed = clean.substring(0, clean.length - 1)
            if (trimmed.endsWith(".")) {
                val intPart = formatIntegerPart(trimmed.dropLast(1))
                displayValue = "$intPart."
            } else if (trimmed.contains(".")) {
                val parts = trimmed.split(".")
                displayValue = "${formatIntegerPart(parts[0])}.${parts.getOrElse(1) { "" }}"
            } else {
                displayValue = formatIntegerPart(trimmed)
            }
        }
    }

    fun onClear() {
        displayValue = "0"
        accumulatedValue = null
        activeOperator = null
        lastOperand = null
        lastOperator = null
        isTypingNewNumber = false
    }

    fun onToggleSign() {
        if (displayValue == "0" || displayValue == "Error") return
        displayValue = if (displayValue.startsWith("-")) {
            displayValue.substring(1)
        } else {
            "-$displayValue"
        }
    }

    fun onPercent() {
        if (displayValue == "Error") return
        try {
            val raw = displayValue.replace(",", "")
            val currentBd = BigDecimal(raw)
            val result = if (accumulatedValue != null && (activeOperator == BinaryOperator.ADD || activeOperator == BinaryOperator.SUBTRACT) && isTypingNewNumber) {
                accumulatedValue!!.multiply(currentBd).divide(BigDecimal("100"), 10, RoundingMode.HALF_UP)
            } else {
                currentBd.divide(BigDecimal("100"), 10, RoundingMode.HALF_UP)
            }
            displayValue = formatResult(result)
            isTypingNewNumber = false
        } catch (e: Exception) {
            displayValue = "Error"
        }
    }

    fun onOperator(op: BinaryOperator) {
        if (displayValue == "Error") return
        try {
            val raw = displayValue.replace(",", "")
            val currentBd = BigDecimal(raw)

            if (accumulatedValue != null && activeOperator != null && isTypingNewNumber) {
                val result = calculate(accumulatedValue!!, currentBd, activeOperator!!)
                if (result == null) {
                    displayValue = "Error"
                    accumulatedValue = null
                    activeOperator = null
                    return
                }
                accumulatedValue = result
                displayValue = formatResult(result)
            } else {
                accumulatedValue = currentBd
            }

            activeOperator = op
            isTypingNewNumber = false
        } catch (e: Exception) {
            displayValue = "Error"
        }
    }

    fun onEquals() {
        if (displayValue == "Error") return
        try {
            val raw = displayValue.replace(",", "")
            val currentBd = BigDecimal(raw)

            if (accumulatedValue != null && activeOperator != null) {
                val op = activeOperator!!
                val result = calculate(accumulatedValue!!, currentBd, op)

                if (result == null) {
                    displayValue = "Error"
                    accumulatedValue = null
                    activeOperator = null
                    return
                }

                displayValue = formatResult(result)
                lastOperator = op
                lastOperand = currentBd
                accumulatedValue = result
                activeOperator = null
                isTypingNewNumber = false
            } else if (lastOperator != null && lastOperand != null) {
                val result = calculate(currentBd, lastOperand!!, lastOperator!!)
                if (result == null) {
                    displayValue = "Error"
                    return
                }
                displayValue = formatResult(result)
                isTypingNewNumber = false
            }
        } catch (e: Exception) {
            displayValue = "Error"
        }
    }

    private fun calculate(num1: BigDecimal, num2: BigDecimal, op: BinaryOperator): BigDecimal? {
        return try {
            when (op) {
                BinaryOperator.ADD -> num1.add(num2)
                BinaryOperator.SUBTRACT -> num1.subtract(num2)
                BinaryOperator.MULTIPLY -> num1.multiply(num2)
                BinaryOperator.DIVIDE -> {
                    if (num2.compareTo(BigDecimal.ZERO) == 0) null
                    else num1.divide(num2, 10, RoundingMode.HALF_UP)
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun formatIntegerPart(raw: String): String {
        val bd = raw.toDoubleOrNull() ?: return raw
        return DecimalFormat("#,##0").format(bd)
    }

    private fun formatResult(bd: BigDecimal): String {
        val stripped = bd.stripTrailingZeros()
        val plain = stripped.toPlainString()

        if (plain.length > 12 || plain.contains("E") || plain.contains("e")) {
            val doubleVal = bd.toDouble()
            if (doubleVal == 0.0) return "0"
            val expFormat = DecimalFormat("0.######E0")
            return expFormat.format(doubleVal).replace("E", "e")
        }

        if (plain.contains(".")) {
            val parts = plain.split(".")
            val intFormatted = formatIntegerPart(parts[0])
            val decPart = parts[1]
            return if (decPart.length > 8) {
                "$intFormatted.${decPart.substring(0, 8)}"
            } else {
                "$intFormatted.$decPart"
            }
        }

        return formatIntegerPart(plain)
    }
}
