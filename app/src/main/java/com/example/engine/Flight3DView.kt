package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.*
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

@Composable
fun Flight3DViewport(
    snapshot: FlightSnapshot,
    preset: CustomizationPreset,
    settings: GameSettings,
    poseOverride: BirdPose? = null,
    isPhotoMode: Boolean = false,
    photoFilter: PhotoFilter = PhotoFilter.NONE,
    photoZoom: Float = 1f,
    freeCamYawDeg: Float = 28f,
    freeCamPitchDeg: Float = 14f,
    photoLightIntensity: Float = 1.0f,
    onTelemetry: (fps: Int, frameMs: Float) -> Unit = { _, _ -> },
    onFallbackTo2D: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val fallbackFired = remember { AtomicBoolean(false) }

    val safeFallback: (String) -> Unit = remember(onFallbackTo2D) {
        { reason ->
            if (fallbackFired.compareAndSet(false, true)) {
                mainHandler.post { onFallbackTo2D(reason) }
            }
        }
    }
    val safeTelemetry: (Int, Float) -> Unit = remember(onTelemetry) {
        { fps, ms -> mainHandler.post { onTelemetry(fps, ms) } }
    }

    val renderer = remember {
        Flight3DRenderer(
            onTelemetry = safeTelemetry,
            onFallbackTo2D = safeFallback
        )
    }

    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    SideEffect {
        renderer.updateState(
            snapshot = snapshot,
            preset = preset,
            settings = settings,
            pose = poseOverride,
            isPhotoMode = isPhotoMode,
            photoFilter = photoFilter,
            photoZoom = photoZoom,
            freeCamYawDeg = freeCamYawDeg,
            freeCamPitchDeg = freeCamPitchDeg,
            photoLightIntensity = photoLightIntensity
        )
    }

    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { glViewRef?.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { glViewRef?.onPause() }
                Lifecycle.Event.ON_DESTROY -> renderer.requestDispose()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                isFocusable = false
                isFocusableInTouchMode = false
                isClickable = false
                try {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(SafeEglConfigChooser(preferAA = settings.antiAliasing3DEnabled, onFallback = safeFallback))
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewRef = this
                } catch (t: Throwable) {
                    safeFallback(t.message ?: "OpenGL ES 2.0 initialization failed")
                }
            }
        },
        onRelease = { view ->
            runCatching { view.onPause() }
            renderer.requestDispose()
            if (glViewRef === view) glViewRef = null
        }
    )
}

/**
 * Resilient EGLConfigChooser that falls back gracefully across RGBA8888 / RGBA8880 / RGB565
 * without crashing the GLThread on older emulators or low-spec GPUs.
 */
private class SafeEglConfigChooser(
    private val preferAA: Boolean,
    private val onFallback: (String) -> Unit
) : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val candidates = buildList {
            if (preferAA) {
                add(intArrayOf(EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, 2, EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE))
            }
            add(intArrayOf(EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE))
            add(intArrayOf(EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE))
            add(intArrayOf(EGL10.EGL_RED_SIZE, 5, EGL10.EGL_GREEN_SIZE, 6, EGL10.EGL_BLUE_SIZE, 5, EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE))
            add(intArrayOf(EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE))
        }
        val numConfig = IntArray(1)
        val configs = arrayOfNulls<EGLConfig>(1)
        for (spec in candidates) {
            if (egl.eglChooseConfig(display, spec, configs, 1, numConfig) && numConfig[0] > 0) {
                configs[0]?.let { return it }
            }
        }
        onFallback("Device GPU reported no compatible OpenGL ES 2.0 EGLConfig")
        // Attempt an unconstrained fallback query so Android's GLThread doesn't throw before fallback swaps UI.
        egl.eglChooseConfig(display, intArrayOf(EGL10.EGL_NONE), configs, 1, numConfig)
        return configs[0] ?: throw IllegalStateException("No EGLConfig available")
    }
}

private class Flight3DRenderer(
    private val onTelemetry: (Int, Float) -> Unit,
    private val onFallbackTo2D: (String) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile private var currentSnapshot: FlightSnapshot = FlightSnapshot()
    @Volatile private var currentPreset: CustomizationPreset = CustomizationPreset("default", "Default")
    @Volatile private var currentSettings: GameSettings = GameSettings()
    @Volatile private var currentPose: BirdPose? = null
    @Volatile private var photoMode: Boolean = false
    @Volatile private var activePhotoFilter: PhotoFilter = PhotoFilter.NONE
    @Volatile private var activePhotoZoom: Float = 1f
    @Volatile private var activeFreeYaw: Float = 28f
    @Volatile private var activeFreePitch: Float = 14f
    @Volatile private var activeLightBoost: Float = 1f
    @Volatile private var disposeRequested: Boolean = false

    private var program = 0
    private var aPos = 0
    private var aNormal = 0
    private var uMvp = 0
    private var uModel = 0
    private var uInvScale = 0
    private var uColor = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uLightDir = 0
    private var uLightBoost = 0
    private var uFilterTint = 0

    private lateinit var cubeBuf: FloatBuffer
    private var cubeCount = 0
    private lateinit var sphereBuf: FloatBuffer
    private var sphereCount = 0
    private lateinit var cylBuf: FloatBuffer
    private var cylCount = 0
    private lateinit var coneBuf: FloatBuffer
    private var coneCount = 0
    private lateinit var torusBuf: FloatBuffer
    private var torusCount = 0
    private lateinit var wingBuf: FloatBuffer
    private var wingCount = 0

    private var boundMeshTag = -1

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var frameCounter = 0
    private var fpsWindowStartNs = System.nanoTime()
    private var lastFrameStartNs = System.nanoTime()
    private var adaptiveDetailScale = 1.0f

    fun updateState(
        snapshot: FlightSnapshot,
        preset: CustomizationPreset,
        settings: GameSettings,
        pose: BirdPose?,
        isPhotoMode: Boolean,
        photoFilter: PhotoFilter,
        photoZoom: Float,
        freeCamYawDeg: Float,
        freeCamPitchDeg: Float,
        photoLightIntensity: Float
    ) {
        currentSnapshot = snapshot
        currentPreset = preset
        currentSettings = settings
        currentPose = pose
        photoMode = isPhotoMode
        activePhotoFilter = photoFilter
        activePhotoZoom = photoZoom
        activeFreeYaw = freeCamYawDeg
        activeFreePitch = freeCamPitchDeg
        activeLightBoost = photoLightIntensity
    }

    fun requestDispose() {
        disposeRequested = true
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        try {
            disposeRequested = false
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glDepthFunc(GLES20.GL_LEQUAL)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

            Flight3DMeshes.buildUnitCube().also { cubeBuf = it.toFloatBuffer(); cubeCount = it.vertexCount }
            Flight3DMeshes.buildSphere(stacks = 7, slices = 10).also { sphereBuf = it.toFloatBuffer(); sphereCount = it.vertexCount }
            Flight3DMeshes.buildCylinder(segments = 10).also { cylBuf = it.toFloatBuffer(); cylCount = it.vertexCount }
            Flight3DMeshes.buildCone(segments = 10).also { coneBuf = it.toFloatBuffer(); coneCount = it.vertexCount }
            Flight3DMeshes.buildTorus(majorSegs = 16, minorSegs = 8).also { torusBuf = it.toFloatBuffer(); torusCount = it.vertexCount }
            Flight3DMeshes.buildWingBlade().also { wingBuf = it.toFloatBuffer(); wingCount = it.vertexCount }

            program = buildShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER)
            if (program == 0) {
                onFallbackTo2D("OpenGL ES shader compilation failed")
                return
            }

            aPos = GLES20.glGetAttribLocation(program, "aPosition")
            aNormal = GLES20.glGetAttribLocation(program, "aNormal")
            uMvp = GLES20.glGetUniformLocation(program, "uMvpMatrix")
            uModel = GLES20.glGetUniformLocation(program, "uModelMatrix")
            uInvScale = GLES20.glGetUniformLocation(program, "uInvScale")
            uColor = GLES20.glGetUniformLocation(program, "uColor")
            uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
            uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
            uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
            uLightBoost = GLES20.glGetUniformLocation(program, "uLightBoost")
            uFilterTint = GLES20.glGetUniformLocation(program, "uFilterTint")
        } catch (t: Throwable) {
            onFallbackTo2D(t.message ?: "3D surface initialization error")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (disposeRequested && program != 0) {
            GLES20.glDeleteProgram(program)
            program = 0
            return
        }
        if (program == 0) return

        val nowNs = System.nanoTime()
        val frameMs = (nowNs - lastFrameStartNs) / 1_000_000f
        lastFrameStartNs = nowNs
        frameCounter++
        val elapsedWinNs = nowNs - fpsWindowStartNs
        if (elapsedWinNs >= 500_000_000L) {
            val fps = ((frameCounter * 1_000_000_000.0) / elapsedWinNs).roundToInt()
            if (currentSettings.graphics3DQuality == Graphics3DQuality.AUTOMATIC) {
                adaptiveDetailScale = if (fps < 28) 0.55f else 1.0f
            } else {
                adaptiveDetailScale = 1.0f
            }
            onTelemetry(fps, frameMs)
            frameCounter = 0
            fpsWindowStartNs = nowNs
        }

        val snap = currentSnapshot
        val preset = currentPreset
        val settings = currentSettings
        val world = snap.activeWorld

        val (skyR, skyG, skyB) = computeSkyColor(world, snap.activeWeather, snap.skyTimeSec, settings)
        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)
        boundMeshTag = -1

        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        val scale = 0.02f
        val birdWorldX = snap.birdX * scale
        val birdWorldY = (500f - snap.birdY) * scale

        val camPose = Flight3DMeshes.solveCameraPose(
            mode = settings.camera3DMode,
            birdWorldX = birdWorldX,
            birdWorldY = birdWorldY,
            birdAngleDeg = snap.birdAngleDeg,
            birdVy = snap.birdVy,
            dashActive = snap.dashActive,
            skyTimeSec = snap.skyTimeSec,
            distanceMul = settings.camera3DDistance,
            customAngleDeg = settings.camera3DAngleDeg,
            customFov = settings.camera3DFov,
            isPhotoMode = photoMode,
            freeCamYawDeg = activeFreeYaw,
            freeCamPitchDeg = activeFreePitch,
            photoZoom = activePhotoZoom
        )

        Matrix.perspectiveM(projMatrix, 0, camPose.fovDeg, aspect, 0.15f, 150f)
        Matrix.setLookAtM(
            viewMatrix, 0,
            camPose.eyeX, camPose.eyeY, camPose.eyeZ,
            camPose.targetX, camPose.targetY, camPose.targetZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val fogDensity = when {
            snap.activeWeather == WeatherType.FOG -> 0.036f
            settings.depthFog3DEnabled && settings.graphics3DQuality != Graphics3DQuality.LOW -> 0.014f
            else -> 0f
        }
        val lightIntensity = (preset.lightingIntensity * (if (photoMode) activeLightBoost else 1f)).coerceIn(0.35f, 1.8f)

        GLES20.glUniform3f(uFogColor, skyR, skyG, skyB)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform3f(uLightDir, -0.35f, 0.85f, 0.50f)
        GLES20.glUniform1f(uLightBoost, lightIntensity)
        val tint = photoFilterTint(if (photoMode) activePhotoFilter else PhotoFilter.NONE)
        GLES20.glUniform4f(uFilterTint, tint[0], tint[1], tint[2], tint[3])

        // 1. World Corridor Floor & Environment Props (All 15 HoloWorlds)
        renderWorldEnvironment(snap, settings, world, birdWorldX, scale)

        // 2. Obstacles (Multiple 3D Obstacle Designs)
        renderObstacles(snap, preset, world, scale)

        // 3. Collectibles (Coins, Rare Shards, Golden Treasures)
        renderCollectibles(snap, scale)

        // 4. Dimension & Speed Portals
        renderPortals(snap, scale)

        // 5. Boss Arena Sentinel / Colossus / Sovereign
        if (snap.boss.active) {
            renderBoss(snap, scale)
        }

        // 6. Ghost Rival Silhouette
        snap.ghostBirdY?.let { gy ->
            drawMesh(MESH_SPHERE, birdWorldX, (500f - gy) * scale, 1.05f, 0.95f, 0.65f, 0.65f, -snap.ghostBirdAngle, 0f, 0f, 0xFF94A3B8, 0.45f)
        }

        // 7. Player Articulated 3D Bird + Shadows + Accessories + Aura
        renderPlayerBird(snap, preset, settings, birdWorldX, birdWorldY)

        // 8. Flying 3D Companion
        if (preset.companion != CompanionType.NONE) {
            renderCompanion(snap, preset, scale)
        }

        // 9. 3D Particles & Weather Particles
        renderParticlesAndWeather(snap, settings, scale, birdWorldX)

        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
    }

    private fun renderWorldEnvironment(
        snap: FlightSnapshot,
        settings: GameSettings,
        world: HoloWorld,
        birdWorldX: Float,
        scale: Float
    ) {
        val scrollStep = (snap.scrollDistance * scale) % 4f
        val qualityCount = when (settings.graphics3DQuality) {
            Graphics3DQuality.LOW -> 6
            Graphics3DQuality.MEDIUM -> 9
            Graphics3DQuality.HIGH -> 11
            Graphics3DQuality.ULTRA -> 14
            Graphics3DQuality.AUTOMATIC -> (11 * adaptiveDetailScale).roundToInt()
        }

        for (i in -2 until qualityCount) {
            val gx = birdWorldX + (i * 4f) - scrollStep
            // Corridor floor strip
            drawMesh(MESH_CUBE, gx, -10.6f, 0f, 3.85f, 0.28f, 11.0f, 0f, 0f, 0f, world.skyBottomHex, 0.88f)

            val propHeight = 2.6f + ((abs(i * 37 + world.ordinal * 13) % 5) * 1.15f)
            val zFar = -7.8f
            val zNear = 7.8f

            when (world) {
                HoloWorld.CYBER_CITY -> {
                    drawMesh(MESH_CUBE, gx, -10.5f + propHeight * 0.5f, zFar, 1.8f, propHeight * 1.4f, 1.8f, 0f, 0f, 0f, 0xFF141836, 0.92f)
                    drawMesh(MESH_CUBE, gx, -10.5f + propHeight * 1.4f + 0.1f, zFar, 1.9f, 0.22f, 1.9f, 0f, 0f, 0f, world.portalHex, 0.95f)
                    drawMesh(MESH_CUBE, gx, -10.5f + propHeight * 0.45f, zNear, 1.5f, propHeight, 1.5f, 0f, 0f, 0f, world.accentHex, 0.42f)
                }
                HoloWorld.GALAXY, HoloWorld.INFINITE_UNIVERSE -> {
                    if (i % 2 == 0) {
                        val py = -3.5f + ((i * 29) % 9)
                        drawMesh(MESH_SPHERE, gx, py, zFar - 2f, 2.1f, 2.1f, 2.1f, 0f, snap.skyTimeSec * 14f, 0f, world.portalHex, 0.88f)
                        drawMesh(MESH_TORUS, gx, py, zFar - 2f, 3.8f, 3.8f, 0.6f, 65f, snap.skyTimeSec * 20f, 25f, world.accentHex, 0.72f)
                    } else {
                        drawMesh(MESH_SPHERE, gx, 4.5f - (i % 3) * 2f, zNear - 1f, 0.6f, 0.6f, 0.6f, 0f, 0f, 0f, 0xFFFFFFFF, 0.75f)
                    }
                }
                HoloWorld.FLOATING_ISLANDS -> {
                    val iy = -4.2f + (i % 3) * 2.1f
                    drawMesh(MESH_CYLINDER, gx, iy, zFar, 3.2f, 0.65f, 2.6f, 0f, 0f, 0f, 0xFF10B981, 0.92f)
                    drawMesh(MESH_CONE, gx, iy - 1.25f, zFar, 2.6f, 2.0f, 2.2f, 180f, 0f, 0f, 0xFF57534E, 0.9f)
                }
                HoloWorld.HOLOGRAPHIC_TUNNEL, HoloWorld.NEON_UNIVERSE -> {
                    if (i % 2 == 0) {
                        drawMesh(MESH_TORUS, gx, 0f, 0f, 1.6f, 23f, 20f, 0f, 0f, 0f, world.portalHex, 0.36f)
                    }
                    drawMesh(MESH_CUBE, gx, -10.4f, -4.5f, 3.8f, 0.14f, 0.25f, 0f, 0f, 0f, world.accentHex, 0.8f)
                }
                HoloWorld.UNDERWATER -> {
                    drawMesh(MESH_CONE, gx, -10.5f + propHeight * 0.4f, zFar, 1.1f, propHeight, 1.1f, 0f, 0f, 0f, world.portalHex, 0.78f)
                    val bubY = (((snap.skyTimeSec * 2.5f + i * 1.9f) % 16f) - 8f)
                    drawMesh(MESH_SPHERE, gx + 1.2f, bubY, -3.5f, 0.45f, 0.45f, 0.45f, 0f, 0f, 0f, 0xFFE0F2FE, 0.48f)
                }
                HoloWorld.SNOW_KINGDOM -> {
                    drawMesh(MESH_CONE, gx, -10.5f + propHeight * 0.45f, zFar, 2.0f, propHeight * 1.3f, 2.0f, 0f, 0f, 0f, 0xFFE0F2FE, 0.9f)
                    drawMesh(MESH_CONE, gx + 1.5f, -10.5f + 1.4f, zNear - 1.2f, 1.2f, 2.8f, 1.2f, 0f, 0f, 0f, 0xFF0EA5E9, 0.75f)
                }
                HoloWorld.VOLCANO_WORLD -> {
                    drawMesh(MESH_CONE, gx, -10.5f + propHeight * 0.45f, zFar, 2.6f, propHeight * 1.25f, 2.6f, 0f, 0f, 0f, 0xFF3F1D18, 0.95f)
                    drawMesh(MESH_SPHERE, gx, -10.5f + propHeight * 1.05f, zFar, 0.75f, 0.75f, 0.75f, 0f, 0f, 0f, 0xFFFF5722, 0.9f)
                }
                HoloWorld.FANTASY_KINGDOM -> {
                    drawMesh(MESH_CYLINDER, gx, -10.5f + propHeight * 0.5f, zFar, 1.4f, propHeight * 1.2f, 1.4f, 0f, 0f, 0f, 0xFF312E81, 0.92f)
                    drawMesh(MESH_CONE, gx, -10.5f + propHeight * 1.1f + 0.8f, zFar, 1.7f, 1.6f, 1.7f, 0f, 0f, 0f, world.portalHex, 0.95f)
                }
                HoloWorld.DIGITAL_MATRIX -> {
                    drawMesh(MESH_CUBE, gx, -10.5f + propHeight * 0.5f, zFar, 0.9f, propHeight * 1.5f, 0.9f, 0f, 0f, 0f, 0xFF00FF66, 0.52f)
                    drawMesh(MESH_CUBE, gx, 8.5f - (i % 3), zNear - 1f, 0.45f, 2.4f, 0.45f, 0f, 0f, 0f, 0xFF22D3EE, 0.45f)
                }
                HoloWorld.CRYSTAL_WORLD, HoloWorld.DARK_DIMENSION -> {
                    drawMesh(MESH_CONE, gx, -10.5f + propHeight * 0.5f, zFar, 1.4f, propHeight * 1.35f, 1.4f, 14f, 0f, 0f, world.portalHex, 0.76f)
                    drawMesh(MESH_CONE, gx + 0.8f, 9.8f - propHeight * 0.35f, zFar + 1f, 1.1f, propHeight, 1.1f, 180f, 0f, 0f, world.accentHex, 0.72f)
                }
                HoloWorld.DREAM_WORLD, HoloWorld.SUNSET_SKY -> {
                    drawMesh(MESH_SPHERE, gx, -4.5f + (i % 3) * 1.6f, zFar, 2.8f, 1.1f, 1.8f, 0f, 0f, 0f, world.portalHex, 0.58f)
                    drawMesh(MESH_SPHERE, gx + 0.9f, 2.5f + sin(snap.skyTimeSec + i) * 0.5f, zNear - 1.5f, 0.55f, 0.65f, 0.55f, 0f, 0f, 0f, 0xFFFDE68A, 0.8f)
                }
            }
        }
    }

    private fun renderObstacles(snap: FlightSnapshot, preset: CustomizationPreset, world: HoloWorld, scale: Float) {
        val obsDepth = 2.3f * preset.obstacleScale
        snap.obstacles.forEach { obs ->
            val ox = obs.x * scale
            val ow = obs.width * preset.obstacleScale * scale
            val gapTopY = (500f - (obs.currentGapCenterY - obs.gapHeight * 0.5f)) * scale
            val gapBotY = (500f - (obs.currentGapCenterY + obs.gapHeight * 0.5f)) * scale
            val topH = (10.5f - gapTopY).coerceAtLeast(0.15f)
            val botH = (gapBotY - (-10.5f)).coerceAtLeast(0.15f)
            val alpha = obs.sonarAlpha.coerceIn(0.12f, 1f)

            val shaftMesh = when (preset.obstacleDesign) {
                ObstacleDesign.PIXEL_PIPE -> MESH_CYLINDER
                ObstacleDesign.CRYSTAL_SPIRE -> MESH_CONE
                ObstacleDesign.LASER_GATE -> MESH_CYLINDER
                else -> MESH_CUBE
            }

            // Top pillar + lip collar
            drawMesh(
                shaftMesh, ox, gapTopY + topH * 0.5f, 0f,
                ow, topH, obsDepth,
                if (shaftMesh == MESH_CONE) 180f else 0f, 0f, 0f,
                obs.colorHex, alpha
            )
            drawMesh(MESH_CUBE, ox, gapTopY + 0.24f, 0f, ow * 1.18f, 0.42f, obsDepth * 1.14f, 0f, 0f, 0f, world.portalHex, alpha)

            // Bottom pillar + lip collar
            drawMesh(
                shaftMesh, ox, -10.5f + botH * 0.5f, 0f,
                ow, botH, obsDepth,
                0f, 0f, 0f,
                obs.colorHex, alpha
            )
            drawMesh(MESH_CUBE, ox, gapBotY - 0.24f, 0f, ow * 1.18f, 0.42f, obsDepth * 1.14f, 0f, 0f, 0f, world.portalHex, alpha)
        }
    }

    private fun renderCollectibles(snap: FlightSnapshot, scale: Float) {
        snap.activeCoins.forEach { coin ->
            val cx = coin.x * scale
            val cy = (500f - coin.y) * scale
            val spin = snap.skyTimeSec * 145f + coin.id * 35f
            when {
                coin.isTreasure -> {
                    // 3D Golden Treasure Chest + Glowing Gem Core
                    drawMesh(MESH_CUBE, cx, cy - 0.08f, 0f, 0.92f, 0.56f, 0.65f, 0f, spin * 0.6f, 0f, 0xFFB45309, 1f)
                    drawMesh(MESH_CUBE, cx, cy + 0.24f, 0f, 0.96f, 0.22f, 0.68f, 0f, spin * 0.6f, 0f, 0xFFFFD166, 1f)
                    drawMesh(MESH_SPHERE, cx, cy + 0.08f, 0f, 0.36f, 0.36f, 0.36f, 0f, 0f, 0f, 0xFF00E5FF, 0.95f)
                }
                coin.isRare -> {
                    drawMesh(MESH_CONE, cx, cy + 0.25f, 0f, 0.58f, 0.52f, 0.58f, 0f, spin, 0f, 0xFF00E5FF, 1f)
                    drawMesh(MESH_CONE, cx, cy - 0.25f, 0f, 0.58f, 0.52f, 0.58f, 180f, spin, 0f, 0xFF38BDF8, 1f)
                }
                else -> {
                    drawMesh(MESH_TORUS, cx, cy, 0f, 0.34f, 0.68f, 0.68f, 0f, spin, 0f, 0xFFFFB300, 1f)
                    drawMesh(MESH_SPHERE, cx, cy, 0f, 0.34f, 0.34f, 0.22f, 0f, spin, 0f, 0xFFFEF08A, 1f)
                }
            }
        }
    }

    private fun renderPortals(snap: FlightSnapshot, scale: Float) {
        snap.portals.forEach { portal ->
            val px = portal.x * scale
            val py = (500f - portal.y) * scale
            val spinDeg = portal.spinPhase * 57.3f
            drawMesh(MESH_TORUS, px, py, 0f, 0.85f, 2.8f, 2.8f, spinDeg, 0f, 0f, portal.targetWorld.portalHex, 0.94f)
            drawMesh(MESH_TORUS, px, py, 0f, 0.65f, 1.9f, 1.9f, -spinDeg * 1.4f, 0f, 0f, portal.targetWorld.accentHex, 0.86f)
            drawMesh(MESH_SPHERE, px, py, 0f, 0.5f, 1.1f, 1.1f, 0f, 0f, 0f, portal.targetWorld.portalHex, 0.38f)
        }
    }

    private fun renderBoss(snap: FlightSnapshot, scale: Float) {
        val bx = snap.worldWidth * scale - 1.5f
        val by = (500f - snap.boss.y) * scale
        val bCol = if (snap.boss.hitFlash > 0f) 0xFFFFFFFF else when (snap.boss.bossIndex) {
            2 -> 0xFFFF5722
            3 -> 0xFF00E5FF
            else -> 0xFFA855F7
        }
        val rot = snap.skyTimeSec * (65f + snap.boss.phase * 28f)
        drawMesh(MESH_SPHERE, bx, by, 0f, 1.55f, 1.55f, 1.55f, 0f, rot, 0f, bCol, 1f)
        drawMesh(MESH_TORUS, bx, by, 0f, 1.2f, 2.9f, 2.9f, rot, rot * 0.7f, 0f, 0xFFFF3D57, 0.9f)
        drawMesh(MESH_CONE, bx - 1.0f, by + 0.65f, 0f, 0.45f, 0.95f, 0.45f, 0f, 0f, 90f, 0xFFFFB300, 0.95f)
        drawMesh(MESH_CONE, bx - 1.0f, by - 0.65f, 0f, 0.45f, 0.95f, 0.45f, 0f, 0f, 90f, 0xFFFFB300, 0.95f)
    }

    private fun renderPlayerBird(
        snap: FlightSnapshot,
        preset: CustomizationPreset,
        settings: GameSettings,
        birdWorldX: Float,
        birdWorldY: Float
    ) {
        val pitchDeg = -(currentPose?.angleDeg ?: snap.birdAngleDeg)
        val flap = currentPose?.flapPhase ?: snap.wingFlapPhase

        if (settings.shadows3DEnabled && settings.graphics3DQuality.shadows) {
            drawMesh(MESH_CYLINDER, birdWorldX, -10.35f, 0f, 1.0f, 0.04f, 0.85f, 0f, 0f, 0f, 0xFF000000, 0.45f)
        }

        if (settings.camera3DMode == Camera3DMode.FIRST_PERSON_FLIGHT && !photoMode) return

        // Streamlined body sphere + head sphere
        drawMesh(MESH_SPHERE, birdWorldX, birdWorldY, 0f, 1.05f, 0.68f, 0.74f, 0f, 0f, pitchDeg, preset.birdPrimaryHex, 1f)
        drawMesh(MESH_SPHERE, birdWorldX + 0.34f, birdWorldY + 0.14f, 0f, 0.56f, 0.52f, 0.54f, 0f, 0f, pitchDeg, preset.birdPrimaryHex, 1f)

        // Beak cone facing +X
        drawMesh(MESH_CONE, birdWorldX + 0.68f, birdWorldY + 0.08f, 0f, 0.24f, 0.42f, 0.24f, 0f, 0f, -90f + pitchDeg, 0xFFFFB300, 1f)

        // Cyber Visor / Eyes
        val visorCol = if (preset.eyeStyle == EyeStyle.VISOR) 0xFF00E5FF else 0xFF0B0E14
        drawMesh(MESH_CUBE, birdWorldX + 0.48f, birdWorldY + 0.22f, 0f, 0.22f, 0.14f, 0.46f, 0f, 0f, pitchDeg, visorCol, 1f)

        // Hinged Animated 3D Wings (using WingBlade mesh pivoting around body shoulder)
        val wingBeatDeg = sin(flap * PI.toFloat()) * 42f * preset.wingAnimAmplitude.coerceIn(0.4f, 1.6f)
        val wingLen = if (preset.wingStyle == WingStyle.JET_THRUSTER) 0.72f else 0.92f
        drawMesh(MESH_WING, birdWorldX - 0.08f, birdWorldY + 0.05f, 0.28f, 0.85f, 0.7f, wingLen, wingBeatDeg, 0f, pitchDeg, preset.birdAccentHex, 1f)
        drawMesh(MESH_WING, birdWorldX - 0.08f, birdWorldY + 0.05f, -0.28f, 0.85f, 0.7f, -wingLen, -wingBeatDeg, 0f, pitchDeg, preset.birdAccentHex, 1f)

        // Accessories (3D Halo / Crown / Antenna / Scarf)
        when (preset.accessory) {
            AccessoryStyle.HALO -> {
                drawMesh(MESH_TORUS, birdWorldX + 0.24f, birdWorldY + 0.58f, 0f, 0.2f, 0.7f, 0.7f, 0f, 0f, 90f, 0xFF00E5FF, 0.92f)
            }
            AccessoryStyle.CROWN -> {
                drawMesh(MESH_CONE, birdWorldX + 0.28f, birdWorldY + 0.52f, 0f, 0.34f, 0.36f, 0.34f, 0f, 0f, 0f, 0xFFFFB300, 1f)
            }
            AccessoryStyle.ANTENNA -> {
                drawMesh(MESH_CYLINDER, birdWorldX + 0.12f, birdWorldY + 0.52f, 0f, 0.06f, 0.42f, 0.06f, 0f, 0f, 0f, 0xFFFFFFFF, 1f)
                drawMesh(MESH_SPHERE, birdWorldX + 0.12f, birdWorldY + 0.76f, 0f, 0.16f, 0.16f, 0.16f, 0f, 0f, 0f, 0xFFFF3D57, 1f)
            }
            AccessoryStyle.SCARF -> {
                drawMesh(MESH_CUBE, birdWorldX - 0.42f, birdWorldY - 0.05f, 0f, 0.65f, 0.14f, 0.24f, 0f, 0f, 12f, 0xFFFF3D57, 0.95f)
            }
            else -> {}
        }

        // Shield Bubble / Dash / Evolution Stage Aura
        if (snap.shields > 0 || snap.dashActive || snap.evolutionStage >= 2) {
            val auraHex = when {
                snap.dashActive -> 0xFF00E5FF
                snap.shields > 0 -> 0xFF00E676
                else -> 0xFFFFB300
            }
            drawMesh(MESH_SPHERE, birdWorldX, birdWorldY, 0f, 1.48f, 1.24f, 1.24f, 0f, snap.skyTimeSec * 85f, 0f, auraHex, 0.22f)
        }
    }

    private fun renderCompanion(snap: FlightSnapshot, preset: CustomizationPreset, scale: Float) {
        val cx = snap.companionState.x * scale
        val cy = (500f - snap.companionState.y) * scale
        val spin = snap.skyTimeSec * 120f
        when (preset.companion) {
            CompanionType.MINI_ROBOT -> {
                drawMesh(MESH_CUBE, cx, cy, -0.8f, 0.42f, 0.38f, 0.42f, 0f, spin * 0.4f, 0f, preset.companionColorHex, 0.95f)
                drawMesh(MESH_CYLINDER, cx, cy + 0.28f, -0.8f, 0.05f, 0.2f, 0.05f, 0f, 0f, 0f, 0xFFFFFFFF, 1f)
            }
            CompanionType.HOLO_COMPANION -> {
                drawMesh(MESH_TORUS, cx, cy, -0.8f, 0.25f, 0.52f, 0.52f, spin, spin * 0.5f, 0f, preset.companionColorHex, 0.95f)
                drawMesh(MESH_SPHERE, cx, cy, -0.8f, 0.24f, 0.24f, 0.24f, 0f, 0f, 0f, preset.companion.accentHex, 1f)
            }
            CompanionType.SPACE_DRONE -> {
                drawMesh(MESH_SPHERE, cx, cy, -0.8f, 0.54f, 0.24f, 0.45f, 0f, 0f, 0f, preset.companionColorHex, 0.95f)
                drawMesh(MESH_CYLINDER, cx, cy + 0.18f, -0.8f, 0.72f, 0.04f, 0.14f, 0f, spin * 3f, 0f, preset.companion.accentHex, 0.9f)
            }
            else -> {
                drawMesh(MESH_SPHERE, cx, cy, -0.8f, 0.4f, 0.36f, 0.36f, 0f, 0f, 0f, preset.companionColorHex, 0.95f)
                drawMesh(MESH_WING, cx, cy, -0.62f, 0.4f, 0.4f, 0.45f, sin(snap.skyTimeSec * 12f) * 35f, 0f, 0f, preset.companion.accentHex, 0.9f)
            }
        }
    }

    private fun renderParticlesAndWeather(snap: FlightSnapshot, settings: GameSettings, scale: Float, birdWorldX: Float) {
        val maxParticles = (snap.particles.size * settings.graphics3DQuality.particleScale).roundToInt().coerceAtLeast(1)
        snap.particles.take(maxParticles).forEach { p ->
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val s = (p.size * scale).coerceIn(0.08f, 0.36f)
            drawMesh(MESH_SPHERE, p.x * scale, (500f - p.y) * scale, (p.vx * 0.002f), s, s, s, 0f, 0f, 0f, p.colorHex, alpha)
        }

        if (settings.reducedMotion) return
        val t = snap.skyTimeSec
        val wCount = if (settings.graphics3DQuality == Graphics3DQuality.LOW) 8 else 18
        when (snap.activeWeather) {
            WeatherType.RAIN, WeatherType.STORM -> {
                for (i in 0 until wCount) {
                    val rx = birdWorldX - 4f + ((i * 3.1f + t * 4f) % 24f)
                    val ry = 10f - ((t * 18f + i * 2.7f) % 20f)
                    val rz = -4f + (i % 5) * 2f
                    drawMesh(MESH_CUBE, rx, ry, rz, 0.04f, 0.72f, 0.04f, 0f, 0f, -12f, 0xFF7DD3FC, 0.52f)
                }
            }
            WeatherType.SNOW -> {
                for (i in 0 until wCount) {
                    val sx = birdWorldX - 4f + ((i * 2.9f + sin(t + i) * 1.8f + 24f) % 24f)
                    val sy = 10f - ((t * 3.4f + i * 2.1f) % 20f)
                    val rz = -4.5f + (i % 6) * 1.8f
                    drawMesh(MESH_SPHERE, sx, sy, rz, 0.16f, 0.16f, 0.16f, 0f, 0f, 0f, 0xFFFFFFFF, 0.72f)
                }
            }
            else -> {}
        }
    }

    private fun bindMesh(meshId: Int): Int {
        val (buf, count) = when (meshId) {
            MESH_SPHERE -> sphereBuf to sphereCount
            MESH_CYLINDER -> cylBuf to cylCount
            MESH_CONE -> coneBuf to coneCount
            MESH_TORUS -> torusBuf to torusCount
            MESH_WING -> wingBuf to wingCount
            else -> cubeBuf to cubeCount
        }
        if (boundMeshTag != meshId) {
            buf.position(0)
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, buf)
            buf.position(3)
            GLES20.glEnableVertexAttribArray(aNormal)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 24, buf)
            boundMeshTag = meshId
        }
        return count
    }

    private fun drawMesh(
        meshId: Int,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotX: Float,
        rotY: Float,
        rotZ: Float,
        colorHex: Long,
        alpha: Float
    ) {
        val vCount = bindMesh(meshId)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        val r = ((colorHex shr 16) and 0xFF) / 255f
        val g = ((colorHex shr 8) and 0xFF) / 255f
        val b = (colorHex and 0xFF) / 255f

        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(
            uInvScale,
            1f / (if (abs(sx) < 0.01f) 0.01f else abs(sx)),
            1f / (if (abs(sy) < 0.01f) 0.01f else abs(sy)),
            1f / (if (abs(sz) < 0.01f) 0.01f else abs(sz))
        )
        GLES20.glUniform4f(uColor, r, g, b, alpha)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vCount)
    }

    private fun computeSkyColor(
        world: HoloWorld,
        weather: WeatherType,
        skyTimeSec: Float,
        settings: GameSettings
    ): Triple<Float, Float, Float> {
        var r = ((world.skyTopHex shr 16) and 0xFF) / 255f
        var g = ((world.skyTopHex shr 8) and 0xFF) / 255f
        var b = (world.skyTopHex and 0xFF) / 255f

        when (weather) {
            WeatherType.SUNSET -> {
                r = 0.24f; g = 0.09f; b = 0.22f
            }
            WeatherType.DAY_NIGHT_CYCLE -> {
                val c = (sin(skyTimeSec * 0.18f) + 1f) * 0.5f
                r += (0.06f - r) * c * 0.65f
                g += (0.48f - g) * c * 0.65f
                b += (0.78f - b) * c * 0.65f
            }
            WeatherType.STORM -> {
                if (sin(skyTimeSec * 7.3f) > 0.96f && !settings.reducedMotion) {
                    r = (r + 0.35f).coerceAtMost(1f)
                    g = (g + 0.35f).coerceAtMost(1f)
                    b = (b + 0.42f).coerceAtMost(1f)
                }
            }
            else -> {}
        }
        return Triple(r, g, b)
    }

    private fun photoFilterTint(filter: PhotoFilter): FloatArray = when (filter) {
        PhotoFilter.NONE -> floatArrayOf(1f, 1f, 1f, 0f)
        PhotoFilter.CYBER_NOIR -> floatArrayOf(0.05f, 0.25f, 0.45f, 0.24f)
        PhotoFilter.SYNTHWAVE -> floatArrayOf(0.85f, 0.1f, 0.55f, 0.22f)
        PhotoFilter.GOLDEN_HOUR -> floatArrayOf(1.0f, 0.72f, 0.2f, 0.22f)
        PhotoFilter.BLUEPRINT -> floatArrayOf(0.05f, 0.35f, 0.85f, 0.3f)
    }

    private fun buildShaderProgram(vsSource: String, fsSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource)
        if (vs == 0 || fs == 0) {
            if (vs != 0) GLES20.glDeleteShader(vs)
            if (fs != 0) GLES20.glDeleteShader(fs)
            return 0
        }
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            GLES20.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val MESH_CUBE = 0
        private const val MESH_SPHERE = 1
        private const val MESH_CYLINDER = 2
        private const val MESH_CONE = 3
        private const val MESH_TORUS = 4
        private const val MESH_WING = 5

        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform vec3 uInvScale;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            varying vec3 vNormal;
            varying float vDepth;
            void main() {
                gl_Position = uMvpMatrix * aPosition;
                vNormal = normalize(mat3(uModelMatrix) * (aNormal * uInvScale));
                vDepth = max(gl_Position.w, 0.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uLightDir;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uLightBoost;
            uniform vec4 uFilterTint;
            varying vec3 vNormal;
            varying float vDepth;
            void main() {
                vec3 n = normalize(vNormal);
                float diff = max(dot(n, normalize(uLightDir)), 0.0);
                vec3 lit = uColor.rgb * (0.40 + 0.60 * diff) * uLightBoost;
                float fogFactor = exp(-uFogDensity * vDepth);
                vec3 fogged = mix(uFogColor, lit, clamp(fogFactor, 0.22, 1.0));
                vec3 graded = mix(fogged, uFilterTint.rgb, uFilterTint.a);
                gl_FragColor = vec4(clamp(graded, 0.0, 1.0), uColor.a);
            }
        """
    }
}
