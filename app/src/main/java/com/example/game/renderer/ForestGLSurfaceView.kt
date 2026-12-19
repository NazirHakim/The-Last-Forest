package com.example.game.renderer

import android.content.Context
import android.graphics.SurfaceTexture
import android.util.Log
import android.view.TextureView
import java.util.concurrent.locks.ReentrantLock
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGL11
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface
import kotlin.concurrent.withLock

/**
 * TextureView-backed OpenGL ES 2.0 host for Compose AndroidView.
 *
 * Unlike SurfaceView (which sits behind the Activity window and depends on
 * SurfaceFlinger hole-punching through windowBackground / Compose layers),
 * TextureView renders into a SurfaceTexture composited directly inside Compose's
 * GPU view hierarchy, eliminating black-screen occlusion on virtualized GPUs and
 * edge-to-edge Compose layouts.
 */
class ForestGLSurfaceView(
    context: Context,
    val renderer: ForestGLRenderer
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var renderThread: GLTextureThread? = null
    private var lastSurfaceTexture: SurfaceTexture? = null
    private var surfaceWidth: Int = 0
    private var surfaceHeight: Int = 0
    private var isPausedState: Boolean = false

    init {
        renderer.attachContext(context.applicationContext)
        isOpaque = true
        surfaceTextureListener = this
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        val st = surfaceTexture
        if (isAvailable && st != null && lastSurfaceTexture == null) {
            lastSurfaceTexture = st
            surfaceWidth = width
            surfaceHeight = height
            startThreadIfReady()
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        lastSurfaceTexture = surface
        surfaceWidth = width
        surfaceHeight = height
        startThreadIfReady()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        surfaceWidth = width
        surfaceHeight = height
        renderThread?.updateSize(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        stopThread()
        lastSurfaceTexture = null
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    fun onPause() {
        isPausedState = true
        renderThread?.setPaused(true)
    }

    fun onResume() {
        isPausedState = false
        val thread = renderThread
        if (thread != null) {
            thread.setPaused(false)
        } else {
            startThreadIfReady()
        }
    }

    private fun startThreadIfReady() {
        val st = lastSurfaceTexture ?: return
        if (renderThread != null) return
        renderThread = GLTextureThread(
            surfaceTexture = st,
            renderer = renderer,
            initialWidth = surfaceWidth,
            initialHeight = surfaceHeight,
            initiallyPaused = isPausedState
        ).also { it.start() }
    }

    private fun stopThread() {
        val thread = renderThread ?: return
        renderThread = null
        thread.requestExitAndWait()
    }

    private class GLTextureThread(
        private val surfaceTexture: SurfaceTexture,
        private val renderer: ForestGLRenderer,
        initialWidth: Int,
        initialHeight: Int,
        initiallyPaused: Boolean
    ) : Thread("LastForestGLThread") {

        private val lock = ReentrantLock()
        private val wake = lock.newCondition()

        private var width = initialWidth
        private var height = initialHeight
        private var sizeDirty = true
        private var paused = initiallyPaused
        private var shouldExit = false

        fun updateSize(w: Int, h: Int) {
            lock.withLock {
                if (width != w || height != h) {
                    width = w
                    height = h
                    sizeDirty = true
                }
                wake.signalAll()
            }
        }

        fun setPaused(pause: Boolean) {
            lock.withLock {
                paused = pause
                wake.signalAll()
            }
        }

        fun requestExitAndWait() {
            lock.withLock {
                shouldExit = true
                wake.signalAll()
            }
            try {
                join(1500L)
            } catch (_: InterruptedException) {
                currentThread().interrupt()
            }
        }

        override fun run() {
            val egl = EGLContext.getEGL() as EGL10
            var display: EGLDisplay = EGL10.EGL_NO_DISPLAY
            var eglContext: EGLContext = EGL10.EGL_NO_CONTEXT
            var eglSurface: EGLSurface = EGL10.EGL_NO_SURFACE

            fun initEgl(): EGLConfig? {
                display = egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
                if (display == EGL10.EGL_NO_DISPLAY) {
                    reportEgl("eglGetDisplay failed", egl.eglGetError())
                    return null
                }
                val version = IntArray(2)
                if (!egl.eglInitialize(display, version)) {
                    reportEgl("eglInitialize failed", egl.eglGetError())
                    return null
                }
                val config = chooseBestConfig(egl, display)
                if (config == null) {
                    reportEgl("No matching ES2 EGLConfig", egl.eglGetError())
                    return null
                }
                val ctxAttribs = intArrayOf(0x3098 /* EGL_CONTEXT_CLIENT_VERSION */, 2, EGL10.EGL_NONE)
                eglContext = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, ctxAttribs)
                if (eglContext == EGL10.EGL_NO_CONTEXT) {
                    reportEgl("eglCreateContext failed", egl.eglGetError())
                    return null
                }
                eglSurface = egl.eglCreateWindowSurface(display, config, surfaceTexture, null)
                if (eglSurface == EGL10.EGL_NO_SURFACE) {
                    reportEgl("eglCreateWindowSurface failed", egl.eglGetError())
                    return null
                }
                if (!egl.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)) {
                    reportEgl("eglMakeCurrent failed", egl.eglGetError())
                    return null
                }
                return config
            }

            fun destroyEgl() {
                if (display != EGL10.EGL_NO_DISPLAY) {
                    egl.eglMakeCurrent(display, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_CONTEXT)
                    if (eglSurface != EGL10.EGL_NO_SURFACE) {
                        egl.eglDestroySurface(display, eglSurface)
                        eglSurface = EGL10.EGL_NO_SURFACE
                    }
                    if (eglContext != EGL10.EGL_NO_CONTEXT) {
                        egl.eglDestroyContext(display, eglContext)
                        eglContext = EGL10.EGL_NO_CONTEXT
                    }
                    egl.eglTerminate(display)
                    display = EGL10.EGL_NO_DISPLAY
                }
            }

            try {
                var activeConfig = initEgl() ?: return
                renderer.onSurfaceCreated(null, activeConfig)

                while (true) {
                    var curW: Int
                    var curH: Int
                    var notifySize: Boolean
                    lock.withLock {
                        while (!shouldExit && (paused || width <= 0 || height <= 0)) {
                            wake.await()
                        }
                        if (shouldExit) return
                        curW = width
                        curH = height
                        notifySize = sizeDirty
                        sizeDirty = false
                    }

                    val frameStartNanos = System.nanoTime()
                    if (notifySize) {
                        renderer.onSurfaceChanged(null, curW, curH)
                    }

                    renderer.onDrawFrame(null)
                    if (!egl.eglSwapBuffers(display, eglSurface)) {
                        val err = egl.eglGetError()
                        if (err == EGL11.EGL_CONTEXT_LOST) {
                            destroyEgl()
                            activeConfig = initEgl() ?: return
                            renderer.onSurfaceCreated(null, activeConfig)
                            lock.withLock { sizeDirty = true }
                        } else {
                            reportEgl("eglSwapBuffers error", err)
                        }
                    }

                    val frameMs = (System.nanoTime() - frameStartNanos) / 1_000_000L
                    if (frameMs in 0L..13L) {
                        try {
                            sleep(14L - frameMs)
                        } catch (_: InterruptedException) {
                            // Allow prompt wake/exit
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.e("ForestGLTextureView", "GL render thread error", t)
                renderer.reportSurfaceDiagnostic("GL thread error: ${t.javaClass.simpleName}: ${t.message}")
            } finally {
                destroyEgl()
            }
        }

        private fun chooseBestConfig(egl: EGL10, display: EGLDisplay): EGLConfig? {
            val candidates = arrayOf(
                intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_ALPHA_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, 24,
                    EGL10.EGL_NONE
                ),
                intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, 24,
                    EGL10.EGL_NONE
                ),
                intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_ALPHA_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, 16,
                    EGL10.EGL_NONE
                ),
                intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_SURFACE_TYPE, EGL10.EGL_WINDOW_BIT,
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, 16,
                    EGL10.EGL_NONE
                ),
                intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_DEPTH_SIZE, 16,
                    EGL10.EGL_NONE
                )
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfig = IntArray(1)
            for (spec in candidates) {
                if (egl.eglChooseConfig(display, spec, configs, 1, numConfig) && numConfig[0] > 0 && configs[0] != null) {
                    return configs[0]
                }
            }
            return null
        }

        private fun reportEgl(prefix: String, code: Int) {
            val msg = "$prefix (0x${code.toString(16)})"
            Log.e("ForestGLTextureView", msg)
            renderer.reportSurfaceDiagnostic(msg)
        }
    }
}
