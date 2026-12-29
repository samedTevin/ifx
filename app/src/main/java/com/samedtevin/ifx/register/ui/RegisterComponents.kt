package com.samedtevin.ifx.register.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.samedtevin.ifx.R
import com.samedtevin.ifx.home.ui.IfxCompactHeaderControls
import com.samedtevin.ifx.home.ui.LocalIfxIsDark
import com.samedtevin.ifx.ui.components.IfxStepRail
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import com.samedtevin.ifx.ui.theme.Inter
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Top bar for the registration flow.
 * Note: Skip option has been completely removed as all registration steps must be completed.
 */
@Composable
fun RegisterTopBar(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_back_arrow),
                contentDescription = "Back",
                tint = if (isDark) Color.White else IfxBlack,
                modifier = Modifier.size(24.dp)
            )
        }

        IfxCompactHeaderControls()
    }
}

/**
 * Progress indicator showing the IFX Step Rail (lime checkmarks on completed steps,
 * pulsing black-with-lime-dot on current step, dashed lines to upcoming steps).
 */
@Composable
fun RegisterProgressBar(
    currentStep: Int,
    categoryName: String,
    modifier: Modifier = Modifier
) {
    IfxStepRail(
        currentStep = currentStep,
        totalSteps = 5,
        categoryName = categoryName,
        modifier = modifier
    )
}

/**
 * Compact, single-line search bar (`46.dp` height) with crisp `1.5.dp` black border,
 * magnifying-glass icon, and instant clear button for Country & Dial Code pickers.
 */
@Composable
fun IfxCompactSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDark) Color(0xFF1A201D) else Color.White)
            .border(1.5.dp, if (isDark) Color(0xFF343B36) else IfxBlack, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Crisp Magnifying Glass Icon
        Canvas(modifier = Modifier.size(16.dp)) {
            val stroke = 1.8.dp.toPx()
            val radius = size.minDimension * 0.34f
            val center = Offset(size.width * 0.42f, size.height * 0.42f)
            drawCircle(
                color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF4B5563),
                radius = radius,
                center = center,
                style = Stroke(width = stroke)
            )
            drawLine(
                color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF4B5563),
                start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
                end = Offset(size.width * 0.90f, size.height * 0.90f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    color = Color(0xFF9CA3AF),
                    maxLines = 1,
                    softWrap = false
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = fg
                ),
                cursorBrush = SolidColor(if (isDark) IfxLime else IfxBlack),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (value.isNotEmpty()) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF282E2A) else Color(0xFFF3F4F6))
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_close),
                    contentDescription = "Clear search",
                    tint = fg,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * Reusable inline red error message component for form validation.
 */
@Composable
fun FormErrorText(
    message: String?,
    modifier: Modifier = Modifier
) {
    if (!message.isNullOrBlank()) {
        Text(
            text = message,
            fontFamily = Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = Color(0xFFDC2626), // Tailwind Red 600
            modifier = modifier.padding(start = 6.dp, top = 4.dp)
        )
    }
}

/**
 * Custom Password strength and progress tracker matching IFX styling.
 */
@Composable
fun PasswordStrengthTracker(
    password: String,
    modifier: Modifier = Modifier
) {
    val lengthOk = password.length >= 8
    val hasLetterAndDigit = password.any { it.isLetter() } && password.any { it.isDigit() }
    val hasSymbol = password.any { !it.isLetterOrDigit() }

    val statusText = when {
        password.isEmpty() -> "Use 8+ characters with a letter, number & symbol."
        !lengthOk -> "Add ${8 - password.length} more characters."
        !hasLetterAndDigit -> "Include both letters and numbers."
        !hasSymbol -> "Good. Add a symbol for maximum security."
        else -> "Great! Very strong password."
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(width = 84.dp, height = 20.dp)) {
            val centerY = size.height / 2

            // 1. Circle with filled dot (Step 1)
            drawCircle(
                color = IfxBlack,
                radius = 6.dp.toPx(),
                center = Offset(8.dp.toPx(), centerY),
                style = Stroke(width = 2.dp.toPx())
            )
            if (lengthOk) {
                drawCircle(
                    color = IfxBlack,
                    radius = 3.dp.toPx(),
                    center = Offset(8.dp.toPx(), centerY)
                )
            }

            // Line 1
            drawLine(
                color = if (lengthOk) IfxBlack else Color(0xFFD1D5DB),
                start = Offset(16.dp.toPx(), centerY),
                end = Offset(36.dp.toPx(), centerY),
                strokeWidth = 2.dp.toPx()
            )

            // 2. Diamond (Step 2)
            val diamondCenter = Offset(44.dp.toPx(), centerY)
            val dSize = 6.dp.toPx()
            val diamondPath = Path().apply {
                moveTo(diamondCenter.x, diamondCenter.y - dSize)
                lineTo(diamondCenter.x + dSize, diamondCenter.y)
                lineTo(diamondCenter.x, diamondCenter.y + dSize)
                lineTo(diamondCenter.x - dSize, diamondCenter.y)
                close()
            }
            drawPath(
                path = diamondPath,
                color = if (hasLetterAndDigit) IfxBlack else Color(0xFFD1D5DB),
                style = Stroke(width = 2.dp.toPx())
            )

            // Line 2
            drawLine(
                color = if (hasLetterAndDigit) IfxBlack else Color(0xFFD1D5DB),
                start = Offset(52.dp.toPx(), centerY),
                end = Offset(72.dp.toPx(), centerY),
                strokeWidth = 2.dp.toPx()
            )

            // 3. X marker (Step 3)
            val xCenter = Offset(80.dp.toPx(), centerY)
            val xOffset = 4.dp.toPx()
            val xColor = if (hasSymbol) IfxBlack else Color(0xFFD1D5DB)
            drawLine(
                color = xColor,
                start = Offset(xCenter.x - xOffset, centerY - xOffset),
                end = Offset(xCenter.x + xOffset, centerY + xOffset),
                strokeWidth = 2.5.dp.toPx()
            )
            drawLine(
                color = xColor,
                start = Offset(xCenter.x - xOffset, centerY + xOffset),
                end = Offset(xCenter.x + xOffset, centerY - xOffset),
                strokeWidth = 2.5.dp.toPx()
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = statusText,
            fontFamily = Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = Color(0xFF4B5563),
            lineHeight = 17.sp
        )
    }
}

/**
 * Selectable tag/pill chip used in Occupation and Routines.
 */
@Composable
fun RegisterSelectChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) IfxLime else if (isDark) Color(0xFF151917) else Color.White)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) IfxBlack else if (isDark) Color(0xFF343B36) else Color(0xFF0B0B0B),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isSelected) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_check),
                    contentDescription = null,
                    tint = IfxBlack,
                    modifier = Modifier
                        .size(14.dp)
                        .padding(end = 4.dp)
                )
            }
            Text(
                text = text,
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (isSelected) IfxBlack else if (isDark) Color.White else IfxBlack
            )
        }
    }
}

/**
 * 3-way segmented control for Automation Experience: "New" | "Some" | "Pro".
 */
@Composable
fun ExperienceToggle(
    selectedExperience: String,
    onExperienceSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf("New", "Some", "Pro")
    val isDark = LocalIfxIsDark.current
    val borderCol = if (isDark) Color(0xFF343B36) else Color(0xFF0B0B0B)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (isDark) Color(0xFF151917) else Color.White)
            .border(1.dp, borderCol, RoundedCornerShape(24.dp))
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = selectedExperience.equals(option, ignoreCase = true)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .background(if (isSelected) IfxLime else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExperienceSelected(option) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSelected) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = null,
                            tint = IfxBlack,
                            modifier = Modifier
                                .size(14.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    Text(
                        text = option,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (isSelected) IfxBlack else if (isDark) Color.White else IfxBlack
                    )
                }
            }
            if (index < options.size - 1) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(46.dp)
                        .background(borderCol)
                )
            }
        }
    }
}

/**
 * Custom checkbox component matching IFX design.
 */
@Composable
fun IfxCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIfxIsDark.current
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (checked) IfxLime else if (isDark) Color(0xFF151917) else Color.White)
            .border(
                width = 1.5.dp,
                color = if (checked) IfxBlack else if (isDark) Color(0xFF424A45) else Color(0xFF0B0B0B),
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                painter = painterResource(id = R.drawable.ic_check),
                contentDescription = "Checked",
                tint = IfxBlack,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * Global repository of all ISO countries and territories in the world.
 */
object WorldCountries {
    val list: List<String> by lazy {
        Locale.getISOCountries()
            .map { code -> Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.ENGLISH) }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
}

/**
 * Searchable full-screen or modal dialog listing all countries and regions worldwide.
 */
@Composable
fun CountryPickerDialog(
    onDismissRequest: () -> Unit,
    onCountrySelected: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCountries = remember(searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            WorldCountries.list
        } else {
            WorldCountries.list.filter { it.contains(query, ignoreCase = true) }
        }
    }

    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    val dialogBg = if (isDark) Color(0xFF141816) else Color.White
    val dialogBorder = if (isDark) Color(0xFF2D3430) else IfxBlack
    val dividerCol = if (isDark) Color(0xFF252B27) else Color(0xFFF3F4F6)

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = dialogBg,
            border = BorderStroke(1.5.dp, dialogBorder),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select country / region",
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = fg,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF202622) else Color(0xFFF3F4F6))
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Close",
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                IfxCompactSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search country"
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredCountries) { country ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCountrySelected(country)
                                    onDismissRequest()
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = country,
                                fontFamily = Inter,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = fg
                            )
                        }
                        HorizontalDivider(color = dividerCol, thickness = 1.dp)
                    }

                    if (filteredCountries.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching countries found",
                                    fontFamily = Inter,
                                    fontSize = 14.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal dialog enabling the user to choose photo source: Camera, Gallery, or Remove Photo.
 */
@Composable
fun PhotoSourceDialog(
    hasCurrentPhoto: Boolean,
    onDismissRequest: () -> Unit,
    onTakePhoto: () -> Unit,
    onChooseGallery: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) Color(0xFF141816) else Color.White,
            border = BorderStroke(1.5.dp, if (isDark) Color(0xFF2D3430) else IfxBlack),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Profile photo",
                    fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = fg
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Choose an option to set your avatar photo.",
                    fontFamily = Inter,
                    fontSize = 13.5.sp,
                    color = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Option 1: Take photo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismissRequest()
                            onTakePhoto()
                        }
                        .padding(vertical = 12.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_camera),
                        contentDescription = "Camera",
                        tint = fg,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Take a photo now",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = fg
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Option 2: Choose from gallery
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismissRequest()
                            onChooseGallery()
                        }
                        .padding(vertical = 12.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gallery),
                        contentDescription = "Gallery",
                        tint = fg,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Choose from gallery",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = fg
                    )
                }

                if (hasCurrentPhoto) {
                    Spacer(modifier = Modifier.height(4.dp))

                    // Option 3: Remove photo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismissRequest()
                                onRemovePhoto()
                            }
                            .padding(vertical = 12.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_x_bullet),
                            contentDescription = "Remove",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Remove photo",
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color(0xFFDC2626)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text(
                            text = "Cancel",
                            fontFamily = Inter,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6B7280),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Utility to save captured bitmap or copy URI safely to the app's internal files directory.
 */
object ImageStorageUtils {
    fun saveBitmap(context: Context, bitmap: Bitmap): String? {
        return try {
            val file = File(context.filesDir, "avatar_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
            outputStream.flush()
            outputStream.close()
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            null
        }
    }

    fun copyUri(context: Context, uri: Uri): String? {
        return try {
            val file = File(context.filesDir, "avatar_${System.currentTimeMillis()}.jpg")
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val output = FileOutputStream(file)
            input.copyTo(output)
            input.close()
            output.close()
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            null
        }
    }
}


/**
 * Model representing a country dial code with its flag emoji.
 */

/**
 * Helper generating native Unicode flag emoji from a 2-letter ISO country code.
 */
fun countryFlag(iso: String): String {
    if (iso.length != 2) return "🌐"
    val first = Character.toChars(0x1F1E6 + (iso[0].uppercaseChar() - 'A'))
    val second = Character.toChars(0x1F1E6 + (iso[1].uppercaseChar() - 'A'))
    return String(first) + String(second)
}

/**
 * Model representing a country dial code with dynamic flag emoji.
 */
data class CountryDialCode(
    val name: String,
    val iso: String,
    val dialCode: String
) {
    val flagEmoji: String
        get() = countryFlag(iso)
}

/**
 * Catalog of dial codes and flag emojis for phone input.
 */

/**
 * Catalog of dial codes and flag emojis for all countries worldwide.
 */
object CountryDialCodes {
    val list: List<CountryDialCode> = listOf(
        CountryDialCode("Afghanistan", "AF", "+93"),        CountryDialCode("Albania", "AL", "+355"),        CountryDialCode("Algeria", "DZ", "+213"),        CountryDialCode("American Samoa", "AS", "+1684"),        CountryDialCode("Andorra", "AD", "+376"),        CountryDialCode("Angola", "AO", "+244"),        CountryDialCode("Anguilla", "AI", "+1264"),        CountryDialCode("Antigua and Barbuda", "AG", "+1268"),        CountryDialCode("Argentina", "AR", "+54"),        CountryDialCode("Armenia", "AM", "+374"),        CountryDialCode("Aruba", "AW", "+297"),        CountryDialCode("Australia", "AU", "+61"),        CountryDialCode("Austria", "AT", "+43"),        CountryDialCode("Azerbaijan", "AZ", "+994"),        CountryDialCode("Bahamas", "BS", "+1242"),        CountryDialCode("Bahrain", "BH", "+973"),        CountryDialCode("Bangladesh", "BD", "+880"),        CountryDialCode("Barbados", "BB", "+1246"),        CountryDialCode("Belarus", "BY", "+375"),        CountryDialCode("Belgium", "BE", "+32"),        CountryDialCode("Belize", "BZ", "+501"),        CountryDialCode("Benin", "BJ", "+229"),        CountryDialCode("Bermuda", "BM", "+1441"),        CountryDialCode("Bhutan", "BT", "+975"),        CountryDialCode("Bolivia", "BO", "+591"),        CountryDialCode("Bosnia and Herzegovina", "BA", "+387"),        CountryDialCode("Botswana", "BW", "+267"),        CountryDialCode("Brazil", "BR", "+55"),        CountryDialCode("British Indian Ocean Territory", "IO", "+246"),        CountryDialCode("British Virgin Islands", "VG", "+1284"),        CountryDialCode("Brunei", "BN", "+673"),        CountryDialCode("Bulgaria", "BG", "+359"),        CountryDialCode("Burkina Faso", "BF", "+226"),        CountryDialCode("Burundi", "BI", "+257"),        CountryDialCode("Cambodia", "KH", "+855"),        CountryDialCode("Cameroon", "CM", "+237"),        CountryDialCode("Canada", "CA", "+1"),        CountryDialCode("Cape Verde", "CV", "+238"),        CountryDialCode("Cayman Islands", "KY", "+1345"),        CountryDialCode("Central African Republic", "CF", "+236"),        CountryDialCode("Chad", "TD", "+235"),        CountryDialCode("Chile", "CL", "+56"),        CountryDialCode("China", "CN", "+86"),        CountryDialCode("Colombia", "CO", "+57"),        CountryDialCode("Comoros", "KM", "+269"),        CountryDialCode("Congo", "CG", "+242"),        CountryDialCode("Congo (DRC)", "CD", "+243"),        CountryDialCode("Cook Islands", "CK", "+682"),        CountryDialCode("Costa Rica", "CR", "+506"),        CountryDialCode("Cote d'Ivoire", "CI", "+225"),        CountryDialCode("Croatia", "HR", "+385"),        CountryDialCode("Cuba", "CU", "+53"),        CountryDialCode("Cyprus", "CY", "+357"),        CountryDialCode("Czech Republic", "CZ", "+420"),        CountryDialCode("Denmark", "DK", "+45"),        CountryDialCode("Djibouti", "DJ", "+253"),        CountryDialCode("Dominica", "DM", "+1767"),        CountryDialCode("Dominican Republic", "DO", "+1809"),        CountryDialCode("Ecuador", "EC", "+593"),        CountryDialCode("Egypt", "EG", "+20"),        CountryDialCode("El Salvador", "SV", "+503"),        CountryDialCode("Equatorial Guinea", "GQ", "+240"),        CountryDialCode("Eritrea", "ER", "+291"),        CountryDialCode("Estonia", "EE", "+372"),        CountryDialCode("Eswatini", "SZ", "+268"),        CountryDialCode("Ethiopia", "ET", "+251"),        CountryDialCode("Fiji", "FJ", "+679"),        CountryDialCode("Finland", "FI", "+358"),        CountryDialCode("France", "FR", "+33"),        CountryDialCode("French Guiana", "GF", "+594"),        CountryDialCode("French Polynesia", "PF", "+689"),        CountryDialCode("Gabon", "GA", "+241"),        CountryDialCode("Gambia", "GM", "+220"),        CountryDialCode("Georgia", "GE", "+995"),        CountryDialCode("Germany", "DE", "+49"),        CountryDialCode("Ghana", "GH", "+233"),        CountryDialCode("Gibraltar", "GI", "+350"),        CountryDialCode("Greece", "GR", "+30"),        CountryDialCode("Greenland", "GL", "+299"),        CountryDialCode("Grenada", "GD", "+1473"),        CountryDialCode("Guadeloupe", "GP", "+590"),        CountryDialCode("Guam", "GU", "+1671"),        CountryDialCode("Guatemala", "GT", "+502"),        CountryDialCode("Guinea", "GN", "+224"),        CountryDialCode("Guinea-Bissau", "GW", "+245"),        CountryDialCode("Guyana", "GY", "+592"),        CountryDialCode("Haiti", "HT", "+509"),        CountryDialCode("Honduras", "HN", "+504"),        CountryDialCode("Hong Kong", "HK", "+852"),        CountryDialCode("Hungary", "HU", "+36"),        CountryDialCode("Iceland", "IS", "+354"),        CountryDialCode("India", "IN", "+91"),        CountryDialCode("Indonesia", "ID", "+62"),        CountryDialCode("Iran", "IR", "+98"),        CountryDialCode("Iraq", "IQ", "+964"),        CountryDialCode("Ireland", "IE", "+353"),        CountryDialCode("Israel", "IL", "+972"),        CountryDialCode("Italy", "IT", "+39"),        CountryDialCode("Jamaica", "JM", "+1876"),        CountryDialCode("Japan", "JP", "+81"),        CountryDialCode("Jordan", "JO", "+962"),        CountryDialCode("Kazakhstan", "KZ", "+7"),        CountryDialCode("Kenya", "KE", "+254"),        CountryDialCode("Kiribati", "KI", "+686"),        CountryDialCode("Kuwait", "KW", "+965"),        CountryDialCode("Kyrgyzstan", "KG", "+996"),        CountryDialCode("Laos", "LA", "+856"),        CountryDialCode("Latvia", "LV", "+371"),        CountryDialCode("Lebanon", "LB", "+961"),        CountryDialCode("Lesotho", "LS", "+266"),        CountryDialCode("Liberia", "LR", "+231"),        CountryDialCode("Libya", "LY", "+218"),        CountryDialCode("Liechtenstein", "LI", "+423"),        CountryDialCode("Lithuania", "LT", "+370"),        CountryDialCode("Luxembourg", "LU", "+352"),        CountryDialCode("Macau", "MO", "+853"),        CountryDialCode("Madagascar", "MG", "+261"),        CountryDialCode("Malawi", "MW", "+265"),        CountryDialCode("Malaysia", "MY", "+60"),        CountryDialCode("Maldives", "MV", "+960"),        CountryDialCode("Mali", "ML", "+223"),        CountryDialCode("Malta", "MT", "+356"),        CountryDialCode("Marshall Islands", "MH", "+692"),        CountryDialCode("Martinique", "MQ", "+596"),        CountryDialCode("Mauritania", "MR", "+222"),        CountryDialCode("Mauritius", "MU", "+230"),        CountryDialCode("Mexico", "MX", "+52"),        CountryDialCode("Micronesia", "FM", "+691"),        CountryDialCode("Moldova", "MD", "+373"),        CountryDialCode("Monaco", "MC", "+377"),        CountryDialCode("Mongolia", "MN", "+976"),        CountryDialCode("Montenegro", "ME", "+382"),        CountryDialCode("Montserrat", "MS", "+1664"),        CountryDialCode("Morocco", "MA", "+212"),        CountryDialCode("Mozambique", "MZ", "+258"),        CountryDialCode("Myanmar", "MM", "+95"),        CountryDialCode("Namibia", "NA", "+264"),        CountryDialCode("Nauru", "NR", "+674"),        CountryDialCode("Nepal", "NP", "+977"),        CountryDialCode("Netherlands", "NL", "+31"),        CountryDialCode("New Caledonia", "NC", "+687"),        CountryDialCode("New Zealand", "NZ", "+64"),        CountryDialCode("Nicaragua", "NI", "+505"),        CountryDialCode("Niger", "NE", "+227"),        CountryDialCode("Nigeria", "NG", "+234"),        CountryDialCode("North Macedonia", "MK", "+389"),        CountryDialCode("Norway", "NO", "+47"),        CountryDialCode("Oman", "OM", "+968"),        CountryDialCode("Pakistan", "PK", "+92"),        CountryDialCode("Palau", "PW", "+680"),        CountryDialCode("Palestine", "PS", "+970"),        CountryDialCode("Panama", "PA", "+507"),        CountryDialCode("Papua New Guinea", "PG", "+675"),        CountryDialCode("Paraguay", "PY", "+595"),        CountryDialCode("Peru", "PE", "+51"),        CountryDialCode("Philippines", "PH", "+63"),        CountryDialCode("Poland", "PL", "+48"),        CountryDialCode("Portugal", "PT", "+351"),        CountryDialCode("Puerto Rico", "PR", "+1787"),        CountryDialCode("Qatar", "QA", "+974"),        CountryDialCode("Reunion", "RE", "+262"),        CountryDialCode("Romania", "RO", "+40"),        CountryDialCode("Russia", "RU", "+7"),        CountryDialCode("Rwanda", "RW", "+250"),        CountryDialCode("Samoa", "WS", "+685"),        CountryDialCode("San Marino", "SM", "+378"),        CountryDialCode("Sao Tome and Principe", "ST", "+239"),        CountryDialCode("Saudi Arabia", "SA", "+966"),        CountryDialCode("Senegal", "SN", "+221"),        CountryDialCode("Serbia", "RS", "+381"),        CountryDialCode("Seychelles", "SC", "+248"),        CountryDialCode("Sierra Leone", "SL", "+232"),        CountryDialCode("Singapore", "SG", "+65"),        CountryDialCode("Slovakia", "SK", "+421"),        CountryDialCode("Slovenia", "SI", "+386"),        CountryDialCode("Solomon Islands", "SB", "+677"),        CountryDialCode("Somalia", "SO", "+252"),        CountryDialCode("South Africa", "ZA", "+27"),        CountryDialCode("South Korea", "KR", "+82"),        CountryDialCode("South Sudan", "SS", "+211"),        CountryDialCode("Spain", "ES", "+34"),        CountryDialCode("Sri Lanka", "LK", "+94"),        CountryDialCode("Sudan", "SD", "+249"),        CountryDialCode("Suriname", "SR", "+597"),        CountryDialCode("Sweden", "SE", "+46"),        CountryDialCode("Switzerland", "CH", "+41"),        CountryDialCode("Syria", "SY", "+963"),        CountryDialCode("Taiwan", "TW", "+886"),        CountryDialCode("Tajikistan", "TJ", "+992"),        CountryDialCode("Tanzania", "TZ", "+255"),        CountryDialCode("Thailand", "TH", "+66"),        CountryDialCode("Timor-Leste", "TL", "+670"),        CountryDialCode("Togo", "TG", "+228"),        CountryDialCode("Tonga", "TO", "+676"),        CountryDialCode("Trinidad and Tobago", "TT", "+1868"),        CountryDialCode("Tunisia", "TN", "+216"),        CountryDialCode("Turkey", "TR", "+90"),        CountryDialCode("Turkmenistan", "TM", "+993"),        CountryDialCode("Turks and Caicos", "TC", "+1649"),        CountryDialCode("Uganda", "UG", "+256"),        CountryDialCode("Ukraine", "UA", "+380"),        CountryDialCode("United Arab Emirates", "AE", "+971"),        CountryDialCode("United Kingdom", "GB", "+44"),        CountryDialCode("United States", "US", "+1"),        CountryDialCode("Uruguay", "UY", "+598"),        CountryDialCode("Uzbekistan", "UZ", "+998"),        CountryDialCode("Vanuatu", "VU", "+678"),        CountryDialCode("Venezuela", "VE", "+58"),        CountryDialCode("Vietnam", "VN", "+84"),        CountryDialCode("Yemen", "YE", "+967"),        CountryDialCode("Zambia", "ZM", "+260"),        CountryDialCode("Zimbabwe", "ZW", "+263")
    )

    fun findByCountryName(name: String): CountryDialCode? {
        val query = name.trim().lowercase()
        return list.firstOrNull { it.name.lowercase() == query }
    }
}

/**
 * Searchable modal dialog enabling user to select country dial code from all 212 countries worldwide.
 */
@Composable
fun PhoneCodePickerDialog(
    onDismissRequest: () -> Unit,
    onCodeSelected: (CountryDialCode) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredList = remember(searchQuery) {
        val query = searchQuery.trim().lowercase()
        if (query.isEmpty()) {
            CountryDialCodes.list
        } else {
            CountryDialCodes.list.filter {
                it.name.lowercase().contains(query) ||
                it.dialCode.contains(query) ||
                it.iso.lowercase().contains(query)
            }
        }
    }

    val isDark = LocalIfxIsDark.current
    val fg = if (isDark) Color.White else IfxBlack
    val subFg = if (isDark) Color(0xFF9CA3AF) else Color(0xFF4B5563)
    val divCol = if (isDark) Color(0xFF252B27) else Color(0xFFF3F4F6)

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) Color(0xFF141816) else Color.White,
            border = BorderStroke(1.5.dp, if (isDark) Color(0xFF2D3430) else IfxBlack),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select country code",
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = fg,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF202622) else Color(0xFFF3F4F6))
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Close",
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                IfxCompactSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search country or +code"
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filteredList) { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onCodeSelected(item)
                                    onDismissRequest()
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = item.flagEmoji, fontSize = 22.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item.name,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.5.sp,
                                    color = fg,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = item.dialCode,
                                    fontFamily = Inter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = subFg
                                )
                            }
                        }
                        HorizontalDivider(color = divCol, thickness = 1.dp)
                    }

                    if (filteredList.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching country code found",
                                    fontFamily = Inter,
                                    fontSize = 14.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** What ifx does with the user's data, as a word to look for and one plain sentence. Keep it in step with what the app really does. */
private val privacyFacts = listOf(
    "Account" to "Your name and email are kept by Firebase, Google's sign-in service. Anything else you enter stays on this phone.",
    "Sparks" to "Your Sparks, notes and run history are saved on this phone.",
    "Gmail" to "Read-only, and only if you turn on an email Spark. An email that matches it goes to Google's Gemini AI, which finds the date.",
    "Calendar" to "ifx reads your events and adds new ones when one of your Sparks needs it.",
    "ifx AI" to "What you type or say goes to Gemini to get an answer, along with the names of your Sparks and your last run. The microphone is on only while you use voice.",
    "Ads" to "None. ifx has no ads and no tracking, and your data is not sold.",
    "Deleting" to "Profile \u2192 Delete account removes your account and everything ifx saved on this phone.",
    "Age" to "You are 16 or older, or a parent or guardian allows you to use ifx."
)

/** The privacy policy on a page of its own. Nothing on it changes while it scrolls, and the answer waits at its end. */
@Composable
fun TermsAndPrivacyDialog(
    onDismissRequest: () -> Unit,
    onAccept: () -> Unit
) {
    val isDark = LocalIfxIsDark.current
    val page = if (isDark) Color(0xFF0C0E0D) else Color.White
    val fg = if (isDark) Color.White else IfxBlack
    val body = if (isDark) Color(0xFFD1D5DB) else Color(0xFF2D333D)
    val quiet = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
    val line = if (isDark) Color(0xFF252B27) else Color(0xFFE5E7EB)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.setDimAmount(0f)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(page)
                .systemBarsPadding()
        ) {
            IconButton(onClick = onDismissRequest, modifier = Modifier.padding(start = 10.dp, top = 6.dp)) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_close),
                    contentDescription = "Close",
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrivacyText("Privacy & ", fg, 34.sp, FontWeight.ExtraBold)
                    PrivacyText(
                        "Trust", IfxBlack, 34.sp, FontWeight.ExtraBold,
                        Modifier.background(IfxLime, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                PrivacyText("Last updated December 2026", quiet, 14.sp, FontWeight.Medium)
                Spacer(modifier = Modifier.height(22.dp))

                privacyFacts.forEach { (word, sentence) ->
                    HorizontalDivider(color = line)
                    Row(modifier = Modifier.padding(vertical = 16.dp)) {
                        PrivacyText(word, fg, 15.sp, FontWeight.Bold, Modifier.width(92.dp))
                        PrivacyText(sentence, body, 15.sp, FontWeight.Normal, Modifier.weight(1f))
                    }
                }
                HorizontalDivider(color = line)

                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        onAccept()
                        onDismissRequest()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IfxLime, contentColor = IfxBlack),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    PrivacyText("I agree", IfxBlack, 16.sp, FontWeight.Bold)
                }
                TextButton(onClick = onDismissRequest, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    PrivacyText("Not now", quiet, 15.sp, FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PrivacyText(text: String, color: Color, size: TextUnit, weight: FontWeight, modifier: Modifier = Modifier) {
    Text(text = text, color = color, fontFamily = Inter, fontWeight = weight, fontSize = size, lineHeight = size * 1.45f, modifier = modifier)
}
