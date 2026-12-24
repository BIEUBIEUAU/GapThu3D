package com.example.claw3d.gl

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.claw3d.game.ClawEngineEvent
import com.example.claw3d.game.ClawPhysicsEngine

/**
 * Hardware-accelerated GLSurfaceView supporting gentle touch-drag orbit camera inspection
 * around the 3D Claw Machine cabinet while preserving the GL context across pauses.
 */
@SuppressLint("ViewConstructor")
class ClawGLView(
    context: Context,
    engine: ClawPhysicsEngine,
    onEvents: (List<ClawEngineEvent>) -> Unit,
) : GLSurfaceView(context) {

    val renderer: ClawGLRenderer

    private var lastTouchX = 0f
    private var lastTouchY = 0f

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        renderer = ClawGLRenderer(engine = engine, onEvents = onEvents)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                lastTouchX = event.x
                lastTouchY = event.y
                renderer.orbitBy(dxDeg = -dx * 0.16f, dyDeg = dy * 0.13f)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
