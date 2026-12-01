package com.example.myrecipe.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.util.Calendar
import kotlin.math.sin
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

/**
 * Checks if the given username matches "Elme" or "Elmé" (case-insensitive)
 * and if today is January 7th.
 */
fun isElmeBirthday(username: String?, ignoreDateForTesting: Boolean = false): Boolean {
    if (username.isNullOrBlank()) return false
    val trimmed = username.trim()

    // Normalize string to handle accent marks (e.g. Elmé vs Elme)
    val normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")

    val isNameMatch = trimmed.equals("Elmé", ignoreCase = true) ||
            trimmed.equals("Elmé", ignoreCase = true) ||
            normalized.equals("Elme", ignoreCase = true)

    if (!isNameMatch) return false

    if (ignoreDateForTesting) return true

    val calendar = Calendar.getInstance()
    val isJan7 = calendar.get(Calendar.MONTH) == Calendar.JANUARY &&
            calendar.get(Calendar.DAY_OF_MONTH) == 7

    return isJan7
}

/**
 * Data model for a single floating balloon in the canvas particle system.
 */
private data class BalloonData(
    val id: Int,
    val xFraction: Float,         // 0.0 to 1.0 across screen width
    val speed: Float,             // Pixels per millisecond
    val widthDp: Float,           // Balloon width
    val heightDp: Float,          // Balloon height
    val color: Color,             // Primary balloon color
    val swayAmplitudeDp: Float,   // Horizontal sway amplitude
    val swayFrequency: Float,     // Sway speed frequency
    val phaseOffset: Float,       // Initial phase
    val startDelayMs: Long        // Delay before starting ascent
)

private val BALLOON_COLORS = listOf(
    Color(0xFFFF5277), // Rose Pink
    Color(0xFFFFC107), // Golden Yellow
    Color(0xFF2196F3), // Bright Blue
    Color(0xFF9C27B0), // Soft Purple
    Color(0xFF00BCD4), // Turquoise
    Color(0xFF4CAF50), // Emerald Green
    Color(0xFFFF9800), // Vibrant Orange
    Color(0xFFFF6F61), // Coral
    Color(0xFFE91E63)  // Hot Pink
)

private val BIRTHDAY_MESSAGES = listOf(
    "Today is your special day! 🎈✨\nMay your year be filled with happiness, love, and delicious recipes!",
    "Wishing you a sweet year full of joy, laughter, and culinary magic! 🎂✨",
    "Another year wiser, bolder, and more delicious! 🥳👨‍🍳 May all your kitchen dreams come true!",
    "Cheers to your special day! 🥂✨ May your life be seasoned with love, laughter, and tasty treats!",
    "Happy Birthday! 🎈🎁 May your day be as sweet as cake and as wonderful as your favorite dish!",
    "Celebrating you today! 🎉 May your year ahead be packed with unforgettable flavors and happiness!",
    "Sending big birthday wishes your way! 🍰✨ May your day be sprinkled with joy and extra dessert!"
)

/**
 * Continuous full-screen Canvas overlay rendering flowing, swaying balloons.
 */
@Composable
fun FlowingBalloonsOverlay(
    modifier: Modifier = Modifier,
    balloonCount: Int = 35
) {
    val balloons = remember {
        List(balloonCount) { id ->
            BalloonData(
                id = id,
                xFraction = Random.nextFloat(),
                speed = Random.nextFloat() * 0.35f + 0.25f, // speed range
                widthDp = Random.nextFloat() * 24f + 36f,   // 36dp to 60dp wide
                heightDp = Random.nextFloat() * 30f + 48f,  // 48dp to 78dp high
                color = BALLOON_COLORS[id % BALLOON_COLORS.size],
                swayAmplitudeDp = Random.nextFloat() * 25f + 15f,
                swayFrequency = Random.nextFloat() * 0.002f + 0.001f,
                phaseOffset = Random.nextFloat() * 6.28f,
                startDelayMs = (id * 180L) % 3500L
            )
        }
    }

    var elapsedTimeMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        val startTime = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameTime ->
                elapsedTimeMs = (frameTime - startTime) / 1_000_000L
            }
        }
    }

    val density = LocalDensity.current

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val screenWidthPx = size.width
            val screenHeightPx = size.height

            balloons.forEach { balloon ->
                val activeTime = (elapsedTimeMs - balloon.startDelayMs).coerceAtLeast(0L)
                if (activeTime <= 0L) return@forEach

                val widthPx = with(density) { balloon.widthDp.dp.toPx() }
                val heightPx = with(density) { balloon.heightDp.dp.toPx() }
                val swayAmpPx = with(density) { balloon.swayAmplitudeDp.dp.toPx() }

                // Total path height: screen height plus extra buffer for balloon + string
                val totalDistance = screenHeightPx + heightPx + 150f
                val distanceTraveled = (activeTime * balloon.speed) % totalDistance
                val currentY = (screenHeightPx + heightPx + 50f) - distanceTraveled

                val sway = sin(activeTime * balloon.swayFrequency + balloon.phaseOffset) * swayAmpPx
                val currentX = (balloon.xFraction * screenWidthPx) + sway

                // 1. Draw String
                val stringPath = Path().apply {
                    moveTo(currentX, currentY + heightPx / 2f)
                    cubicTo(
                        currentX + (sway * 0.5f), currentY + heightPx / 2f + 25f,
                        currentX - (sway * 0.5f), currentY + heightPx / 2f + 50f,
                        currentX + (sway * 0.2f), currentY + heightPx / 2f + 80f
                    )
                }
                drawPath(
                    path = stringPath,
                    color = Color.White.copy(alpha = 0.5f),
                    style = Stroke(width = 2f)
                )

                // 2. Draw Knot
                val knotPath = Path().apply {
                    val knotWidth = widthPx * 0.18f
                    val knotHeight = heightPx * 0.12f
                    moveTo(currentX - knotWidth / 2f, currentY + heightPx / 2f)
                    lineTo(currentX + knotWidth / 2f, currentY + heightPx / 2f)
                    lineTo(currentX, currentY + heightPx / 2f + knotHeight)
                    close()
                }
                drawPath(path = knotPath, color = balloon.color)

                // 3. Draw Balloon Main Body
                val bodyTopLeft = Offset(currentX - widthPx / 2f, currentY - heightPx / 2f)
                val bodySize = Size(widthPx, heightPx)

                drawOval(
                    color = balloon.color,
                    topLeft = bodyTopLeft,
                    size = bodySize
                )

                // 4. Draw Shiny 3D Highlight
                val highlightSize = Size(widthPx * 0.28f, heightPx * 0.35f)
                val highlightTopLeft = Offset(
                    currentX - widthPx * 0.32f,
                    currentY - heightPx * 0.35f
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = highlightTopLeft,
                    size = highlightSize
                )
            }
        }
    }
}

/**
 * Full Birthday Easter Egg Experience containing:
 * 1. Flowing background balloons overlay
 * 2. Festive Happy Birthday celebration card/dialog
 *
 * When the user closes the popup / clicks "Thank You! ❤️", the balloon animation continues
 * for 5 seconds before stopping and dismissing automatically.
 */
@Composable
fun BirthdayEasterEggOverlay(
    username: String,
    onDismiss: () -> Unit
) {
    var showDialog by remember { mutableStateOf(true) }
    val randomMessage = remember { BIRTHDAY_MESSAGES.random() }

    // When the dialog popup is closed, run the balloon animation for 5 seconds then dismiss
    LaunchedEffect(showDialog) {
        if (!showDialog) {
            delay(5.seconds)
            onDismiss()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Flowing balloons across entire screen
        FlowingBalloonsOverlay(modifier = Modifier.fillMaxSize())

        if (showDialog) {
            Dialog(
                onDismissRequest = {
                    showDialog = false
                },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .padding(16.dp)
                        .shadow(24.dp, RoundedCornerShape(28.dp)),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Header icon / badge
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFFF5277),
                                            Color(0xFFFFC107),
                                            Color(0xFF9C27B0)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cake,
                                contentDescription = "Birthday Cake",
                                tint = Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val formattedName = if (username.trim().equals("Elmé", ignoreCase = true)) "Elmé" else "Elme"

                        Text(
                            text = "Happy Birthday, $formattedName! 🎉🎂",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = randomMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    showDialog = false
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Default.Celebration, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Thank You! ❤️", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
