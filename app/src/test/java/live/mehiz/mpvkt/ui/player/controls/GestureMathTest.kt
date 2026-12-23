package live.mehiz.mpvkt.ui.player.controls

import org.junit.Assert.assertEquals
import org.junit.Test

class GestureMathTest {

  @Test
  fun verticalGestureIntIncreasesWhenDraggingUp() {
    assertEquals(50, calculateNewVerticalGestureValue(50, startingY = 200f, newY = 200f, sensitivity = 0.5f))
    assertEquals(75, calculateNewVerticalGestureValue(50, startingY = 200f, newY = 150f, sensitivity = 0.5f))
    assertEquals(25, calculateNewVerticalGestureValue(50, startingY = 200f, newY = 250f, sensitivity = 0.5f))
    // Truncates toward zero for fractional delta
    assertEquals(50, calculateNewVerticalGestureValue(50, startingY = 200f, newY = 199f, sensitivity = 0.5f))
  }

  @Test
  fun verticalGestureFloatScalesBySensitivity() {
    assertEquals(
      1.0f,
      calculateNewVerticalGestureValue(1.0f, startingY = 100f, newY = 100f, sensitivity = 0.01f),
      1e-5f,
    )
    assertEquals(
      1.5f,
      calculateNewVerticalGestureValue(1.0f, startingY = 100f, newY = 50f, sensitivity = 0.01f),
      1e-5f,
    )
    assertEquals(
      0.25f,
      calculateNewVerticalGestureValue(1.0f, startingY = 100f, newY = 175f, sensitivity = 0.01f),
      1e-5f,
    )
  }

  @Test
  fun horizontalGestureIntIncreasesWhenDraggingRight() {
    assertEquals(30, calculateNewHorizontalGestureValue(30, startingX = 100f, newX = 100f, sensitivity = 0.25f))
    assertEquals(55, calculateNewHorizontalGestureValue(30, startingX = 100f, newX = 200f, sensitivity = 0.25f))
    assertEquals(5, calculateNewHorizontalGestureValue(30, startingX = 100f, newX = 0f, sensitivity = 0.25f))
    assertEquals(30, calculateNewHorizontalGestureValue(30, startingX = 100f, newX = 103f, sensitivity = 0.25f))
  }

  @Test
  fun horizontalGestureFloatScalesBySensitivity() {
    assertEquals(0f, calculateNewHorizontalGestureValue(0f, startingX = 40f, newX = 40f, sensitivity = 0.2f), 1e-5f)
    assertEquals(10f, calculateNewHorizontalGestureValue(0f, startingX = 40f, newX = 90f, sensitivity = 0.2f), 1e-5f)
    assertEquals(-8f, calculateNewHorizontalGestureValue(0f, startingX = 40f, newX = 0f, sensitivity = 0.2f), 1e-5f)
  }
}
