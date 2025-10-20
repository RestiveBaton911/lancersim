package com.example.lancersim

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.lancersim.ui.theme.LancerSimTheme
import kotlinx.coroutines.*
import kotlin.math.sqrt
import android.media.SoundPool

class MainActivity : ComponentActivity() {

    private var cameraManager: CameraManager? = null
    private var cameraId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Permiso cámara
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.CAMERA),
                100
            )
        }

        cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        cameraId = cameraManager?.cameraIdList?.get(0)

        setContent {
            LancerSimTheme {
                SierraSim(this, cameraManager, cameraId)
            }
        }
    }
}

@Composable
fun SierraSim(context: Context, cameraManager: CameraManager?, cameraId: String?) {

    var modo by remember { mutableStateOf("idle") } // idle, on, impact
    var intensidad by remember { mutableStateOf(0f) }
    var jobFlash by remember { mutableStateOf<Job?>(null) }

    // SoundPool
    val soundPool = remember { SoundPool.Builder().setMaxStreams(3).build() }
    val cargaId = remember { soundPool.load(context, R.raw.carga, 1) }
    val sierraId = remember { soundPool.load(context, R.raw.iddle, 1) }
    val impactoId = remember { soundPool.load(context, R.raw.impacto, 1) }
    val apagarId = remember { soundPool.load(context, R.raw.apagar, 1) } // si quieres
    var sierraStreamId by remember { mutableStateOf(0) }

    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val acelerometro = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }

    // Función flash
    fun setFlash(on: Boolean) {
        try {
            cameraId?.let { cameraManager?.setTorchMode(it, on) }
        } catch (e: CameraAccessException) {
            e.printStackTrace()
        }
    }

    // Función vibración
    fun vibrar(context: Context, duracion: Long = 3000L) {
        val vibrator = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createOneShot(duracion, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    // Función parpadeo flash
    fun iniciarParpadeo() {
        jobFlash?.cancel()
        jobFlash = CoroutineScope(Dispatchers.Main).launch {
            while (modo == "impact") {
                setFlash(true)
                delay(120)
                setFlash(false)
                delay(120)
            }
        }
    }

    // Listener acelerómetro
    val listener = remember {
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    val ax = it.values[0]
                    val ay = it.values[1]
                    val az = it.values[2]
                    val fuerza = sqrt(ax*ax + ay*ay + az*az) - SensorManager.GRAVITY_EARTH
                    intensidad = fuerza

                    // Movimiento fuerte → impacto
                    if (modo == "on" && fuerza > 15) {
                        modo = "impact"
                        soundPool.play(impactoId, 1f, 1f, 1, 0,1f)
                        setFlash(true)
                        vibrar(context, 3200)
                        iniciarParpadeo()
                        CoroutineScope(Dispatchers.Main).launch {
                            delay(150)
                            setFlash(false)
                            jobFlash?.cancel()
                            modo = "on"
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
    }

    DisposableEffect(Unit) {
        sensorManager.registerListener(listener, acelerometro, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
            jobFlash?.cancel()
            setFlash(false)
            soundPool.release()
        }
    }

    // UI: tocar pantalla para encender/apagar
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures {
                    if (modo == "idle") {
                        // Encender
                        modo = "on"
                        soundPool.play(cargaId, 1f, 1f, 1, 0, 1f)

                        CoroutineScope(Dispatchers.Main).launch {
                            delay(500)
                            sierraStreamId = soundPool.play(sierraId, 1f, 1f, 1, -1, 1f) // loop sierra
                        }

                    } else {
                        // Apagar
                        CoroutineScope(Dispatchers.Main).launch {
                            delay(500)
                            modo = "idle"
                            soundPool.stop(sierraStreamId)
                            setFlash(false)
                            soundPool.play(apagarId, 1f, 1f, 1, 0, 1f) // sonido apagado opcional
                        }

                    }
                }
            }
    ) {
        // Fondo Lancer ajustado sin recortar
        Image(
            painter = painterResource(id = R.drawable.lancer),
            contentDescription = "Fondo Lancer",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    rotationZ = 90f,
                    scaleX = 1.6f,   // aumenta ancho
                    scaleY = 1.6f    // aumenta alto
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Top
        ) {
            Text("Modo: $modo")
            Spacer(modifier = Modifier.height(8.dp))
            Text("Intensidad: %.2f".format(intensidad))
            Spacer(modifier = Modifier.height(16.dp))
            Text("Toca la pantalla para encender/apagar ⚡")
        }
    }
}
