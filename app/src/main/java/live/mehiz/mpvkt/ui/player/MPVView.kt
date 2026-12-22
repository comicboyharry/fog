package live.mehiz.mpvkt.ui.player

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import `is`.xyz.mpv.KeyMapping

@SuppressLint("ViewConstructor")
class MPVView(context: Context, private val service: MediaPlaybackService) :
  SurfaceView(context),
  SurfaceHolder.Callback {

  init {
    // Only request 10-bit surface format when Vulkan + gpu-next can emit HDR swapchain colorspace hints.
    // On OpenGL ES (android), mpv overrides ANativeWindow geometry with the EGLConfig visual format.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && service.isHdrPassthroughSupported) {
      holder.setFormat(PixelFormat.RGBA_1010102)
    }
  }

  val mpv
    get() = service.mpv

  private var lastSurfaceWidth = -1
  private var lastSurfaceHeight = -1
  private var lastAppliedFrameRate = -1f

  fun applyDisplayFrameRate(targetFps: Float) {
    val activeSurface = holder.surface ?: return
    if (!activeSurface.isValid || !targetFps.isFinite() || targetFps <= 0f) return
    if (kotlin.math.abs(targetFps - lastAppliedFrameRate) < 0.01f) return
    lastAppliedFrameRate = targetFps
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        activeSurface.setFrameRate(
          targetFps,
          Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
          Surface.CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS,
        )
      } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R) {
        activeSurface.setFrameRate(
          targetFps,
          Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
        )
      }
    }
  }

  override fun surfaceCreated(holder: SurfaceHolder) {
    lastSurfaceWidth = -1
    lastSurfaceHeight = -1
    lastAppliedFrameRate = -1f
    service.attachSurface(holder.surface)
  }

  override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
    if (width <= 0 || height <= 0) return
    if (width == lastSurfaceWidth && height == lastSurfaceHeight) return
    lastSurfaceWidth = width
    lastSurfaceHeight = height
    service.resizeSurface(width, height)
  }

  override fun surfaceDestroyed(holder: SurfaceHolder) {
    lastSurfaceWidth = -1
    lastSurfaceHeight = -1
    lastAppliedFrameRate = -1f
    service.detachSurface()
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    holder.addCallback(this)
  }

  override fun onDetachedFromWindow() {
    holder.removeCallback(this)
    super.onDetachedFromWindow()
  }

  /**
   * Returns the video aspect ratio. Rotation is taken into account.
   */
  fun getVideoOutAspect(): Double? = service.cachedVideoAspect?.let { aspect ->
    if (aspect < 0.001) {
      0.0
    } else if (service.cachedVideoRotate % 180 == 90) {
      1.0 / aspect
    } else {
      aspect
    }
  }

  @Suppress("ReturnCount")
  fun onKey(event: KeyEvent): Boolean {
    if (event.action == KeyEvent.ACTION_MULTIPLE || KeyEvent.isModifierKey(event.keyCode)) {
      return false
    }

    var mapped = KeyMapping[event.keyCode]
    if (mapped == null) {
      // Fallback to produced glyph
      if (!event.isPrintingKey) {
        if (event.repeatCount == 0) {
          Log.d(TAG, "Unmapped non-printable key ${event.keyCode}")
        }
        return false
      }

      val ch = event.unicodeChar
      if (ch.and(KeyCharacterMap.COMBINING_ACCENT) != 0) {
        return false // dead key
      }
      mapped = ch.toChar().toString()
    }

    if (event.repeatCount > 0) {
      return true // eat event but ignore it, mpv has its own key repeat
    }

    val mod: MutableList<String> = mutableListOf()
    event.isShiftPressed && mod.add("shift")
    event.isCtrlPressed && mod.add("ctrl")
    event.isAltPressed && mod.add("alt")
    event.isMetaPressed && mod.add("meta")

    val action = if (event.action == KeyEvent.ACTION_DOWN) "keydown" else "keyup"
    mod.add(mapped)
    service.playerManager.asyncWriter.submitCommand(action, mod.joinToString("+"))

    return true
  }
}
