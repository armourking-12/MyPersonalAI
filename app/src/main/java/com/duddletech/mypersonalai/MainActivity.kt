package com.duddletech.mypersonalai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.*
import com.duddletech.mypersonalai.ui.theme.MyPersonalAITheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val aiViewModel by viewModels<AiViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MyPersonalAITheme {
                val navController = rememberNavController()
                NavHost(navController, startDestination = "splash") {
                    composable("splash") {
                        SplashScreen {
                            navController.navigate("main") {
                                popUpTo("splash") { inclusive = true }
                            }
                        }
                    }
                    composable("main") { MainAiScreen(aiViewModel) }
                }
            }
        }
    }
}

@Composable
fun MainAiScreen(viewModel: AiViewModel) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) viewModel.startListening()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF020617))) {

        // Background Grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridStep = 40.dp.toPx()
            for (x in 0..size.width.toInt() step gridStep.toInt()) {
                drawLine(Color.White.copy(0.03f), start = androidx.compose.ui.geometry.Offset(x.toFloat(), 0f), end = androidx.compose.ui.geometry.Offset(x.toFloat(), size.height))
            }
            for (y in 0..size.height.toInt() step gridStep.toInt()) {
                drawLine(Color.White.copy(0.03f), start = androidx.compose.ui.geometry.Offset(0f, y.toFloat()), end = androidx.compose.ui.geometry.Offset(size.width, y.toFloat()))
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 60.dp)
        ) {
            Text(
                text = "VISHAL CORE OS v6.0",
                color = Color.White.copy(0.4f),
                letterSpacing = 6.sp,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.weight(0.5f))

            AiSimplifiedOrb(
                isListening = viewModel.isListening,
                isThinking = viewModel.isThinking,
                volume = viewModel.volumeLevel
            ) {
                if (viewModel.isListening || viewModel.isThinking) {
                    viewModel.stopAi()
                } else {
                    val status = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                    if (status == PackageManager.PERMISSION_GRANTED) {
                        viewModel.startListening()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Male / Female Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("VOICE", color = Color.White.copy(0.5f), fontSize = 12.sp, letterSpacing = 2.sp)
                Spacer(Modifier.width(12.dp))
                Surface(
                    onClick = { viewModel.isMaleVoice = !viewModel.isMaleVoice },
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(0.6f),
                    border = BorderStroke(1.dp, Color(0xFF22D3EE).copy(0.4f)),
                    modifier = Modifier.height(42.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            text = if (viewModel.isMaleVoice) "♂️ MALE" else "♀️ FEMALE",
                            color = if (viewModel.isMaleVoice) Color(0xFF22D3EE) else Color(0xFFFF69B4),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            TextButton(onClick = { viewModel.downloadHighQualityVoices() }) {
                Text("Enhance Voice Quality", color = Color(0xFF22D3EE), fontSize = 13.sp)
            }

            Spacer(Modifier.weight(1f))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 320.dp)
                    .border(1.dp, Color(0xFF22D3EE).copy(0.2f), RoundedCornerShape(24.dp)),
                color = Color.Black.copy(0.4f),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(if (viewModel.isListening) Color.Red else Color(0xFF22D3EE), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (viewModel.isListening) "REC_VOICE_STREAM" else "SYSTEM_IDLE",
                            color = if (viewModel.isListening) Color.Red else Color(0xFF22D3EE),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            letterSpacing = 2.sp
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = viewModel.responseText,
                        color = Color.White,
                        fontSize = 17.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Light
                    )
                }
            }
        }
    }
}

// Your original Orb and SplashScreen
@Composable
fun AiSimplifiedOrb(isListening: Boolean, isThinking: Boolean, volume: Float, onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition()

    val thinkingPulse by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse)
    )

    val reactiveScale by animateFloatAsState(
        targetValue = 1f + (volume * 1.8f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )

    val orbColor by animateColorAsState(
        if (isListening) Color(0xFFFF3333) else Color(0xFF22D3EE)
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(280.dp).clickable { onClick() }
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            scaleX = reactiveScale
            scaleY = reactiveScale
        }) {
            drawCircle(
                orbColor,
                radius = size.minDimension / 2.8f,
                alpha = 0.2f,
                style = Stroke(3.dp.toPx())
            )
        }

        Surface(
            shape = CircleShape,
            color = orbColor,
            modifier = Modifier
                .size(110.dp)
                .graphicsLayer {
                    val s = if (isThinking) thinkingPulse else 1f
                    scaleX = s
                    scaleY = s
                }
                .shadow(60.dp, CircleShape, spotColor = orbColor)
        ) {
            Box(Modifier.background(Brush.radialGradient(listOf(Color.White, orbColor))))
        }
    }
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(3000)
        onFinished()
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF020617)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "VISHAL CORE",
                color = Color.White,
                fontSize = 28.sp,
                letterSpacing = 12.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(150.dp).height(2.dp),
                color = Color(0xFF22D3EE),
                trackColor = Color.White.copy(0.1f)
            )
        }
    }
}