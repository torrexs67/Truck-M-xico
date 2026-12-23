package com.example.renderer

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@SuppressLint("ViewConstructor")
class InteractiveTruckGLSurfaceView(
    context: Context,
    renderer: GLSurfaceView.Renderer,
    private val onOrbitDelta: (Float, Float) -> Unit,
    private val onZoomScaleFactor: (Float) -> Unit = {},
    private val enableTouchHandlers: Boolean = true
) : GLSurfaceView(context) {

    private var lastX = 0f
    private var lastY = 0f
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    var baseWidth = 0
    var baseHeight = 0

    private var isPinching = false

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val factor = detector.scaleFactor
                if (factor in 0.6f..1.6f && kotlin.math.abs(factor - 1f) > 0.018f) {
                    isPinching = true
                    onZoomScaleFactor(factor)
                    return true
                }
                return false
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                isPinching = false
            }
        }
    )

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 8)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (baseWidth == 0 && w > 0) baseWidth = w
        if (baseHeight == 0 && h > 0) baseHeight = h
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!enableTouchHandlers) return false
        if (event.pointerCount >= 2) {
            scaleDetector.onTouchEvent(event)
        } else {
            isPinching = false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                lastX = event.getX(0)
                lastY = event.getY(0)
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                if (activePointerId == MotionEvent.INVALID_POINTER_ID && idx in 0 until event.pointerCount) {
                    activePointerId = event.getPointerId(idx)
                    lastX = event.getX(idx)
                    lastY = event.getY(idx)
                }
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val idx = event.actionIndex
                if (event.getPointerId(idx) == activePointerId) {
                    val newIdx = if (idx == 0) 1 else 0
                    if (newIdx in 0 until event.pointerCount) {
                        activePointerId = event.getPointerId(newIdx)
                        lastX = event.getX(newIdx)
                        lastY = event.getY(newIdx)
                    } else {
                        activePointerId = MotionEvent.INVALID_POINTER_ID
                    }
                }
                if (event.pointerCount <= 2) isPinching = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isPinching && event.pointerCount >= 2) {
                    val idx = event.findPointerIndex(activePointerId)
                    if (idx >= 0) {
                        lastX = event.getX(idx)
                        lastY = event.getY(idx)
                    }
                    return true
                }
                val idx = event.findPointerIndex(activePointerId)
                if (idx >= 0) {
                    val x = event.getX(idx)
                    val y = event.getY(idx)
                    val dx = x - lastX
                    val dy = y - lastY
                    lastX = x
                    lastY = y
                    onOrbitDelta(dx * 0.28f, -dy * 0.20f)
                } else if (event.pointerCount > 0) {
                    activePointerId = event.getPointerId(0)
                    lastX = event.getX(0)
                    lastY = event.getY(0)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activePointerId = MotionEvent.INVALID_POINTER_ID
                isPinching = false
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

@Composable
fun TruckGLViewport(
    renderer: TruckGLRenderer,
    renderScale: Float,
    onCabLookDelta: (Float, Float) -> Unit,
    onZoomDelta: (Float) -> Unit,
    enableTouchHandlers: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glView = remember(renderer) {
        InteractiveTruckGLSurfaceView(
            context = context,
            renderer = renderer,
            onOrbitDelta = onCabLookDelta,
            onZoomScaleFactor = onZoomDelta,
            enableTouchHandlers = enableTouchHandlers
        )
    }
    var appliedScale by remember { mutableFloatStateOf(-1f) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(glView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            glView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.queueEvent { renderer.releaseGpuResources() }
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        update = { view ->
            if (view.baseWidth > 0 && view.baseHeight > 0 && kotlin.math.abs(appliedScale - renderScale) > 0.02f) {
                appliedScale = renderScale
                val s = renderScale.coerceIn(0.65f, 1.0f)
                val sw = (view.baseWidth * s).toInt().coerceAtLeast(360)
                val sh = (view.baseHeight * s).toInt().coerceAtLeast(240)
                view.holder.setFixedSize(sw, sh)
            }
        },
        modifier = modifier
    )
}

@Composable
fun TruckShowcaseViewport(
    renderer: TruckShowcaseGLRenderer,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glView = remember(renderer) {
        InteractiveTruckGLSurfaceView(
            context = context,
            renderer = renderer,
            onOrbitDelta = { dyaw, dpitch ->
                renderer.autoSpin = false
                renderer.orbitYawDeg = (renderer.orbitYawDeg - dyaw) % 360f
                renderer.orbitPitchDeg = (renderer.orbitPitchDeg - dpitch).coerceIn(4f, 52f)
            },
            onZoomScaleFactor = { factor ->
                renderer.camZoom = (renderer.camZoom / factor).coerceIn(0.40f, 1.85f)
            }
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(glView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            glView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}
