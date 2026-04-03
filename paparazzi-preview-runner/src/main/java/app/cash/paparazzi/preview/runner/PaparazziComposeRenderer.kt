package app.cash.paparazzi.preview.runner

import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Environment
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import app.cash.paparazzi.TestName
import com.android.ide.common.rendering.api.SessionParams
import java.awt.image.BufferedImage

/**
 * A standalone renderer for Compose snapshots.
 * Does not require a JUnit environment.
 *
 * Example:
 * ```
 * val renderer = PaparazziComposeRenderer()
 * val image = renderer.render { MyComposable() }
 * ImageIO.write(image, "PNG", File("screenshot.png"))
 * ```
 */
public class PaparazziComposeRenderer(
  private val deviceConfig: DeviceConfig = DeviceConfig.NEXUS_5,
  private val theme: String = "android:Theme.Material.NoActionBar.Fullscreen",
  private val renderingMode: SessionParams.RenderingMode = SessionParams.RenderingMode.NORMAL,
  private val environmentProvider: () -> Environment = { Environment.detectEnvironment() }
) {
  public fun render(composable: @Composable () -> Unit): BufferedImage {
    var result: BufferedImage? = null
    val snapshotHandler = object : SnapshotHandler {
      override fun newFrameHandler(snapshot: app.cash.paparazzi.Snapshot, frameCount: Int, fps: Int): SnapshotHandler.FrameHandler {
        return object : SnapshotHandler.FrameHandler {
          override fun handle(image: BufferedImage) {
            result = image
          }
          override fun close() {}
        }
      }
      override fun close() {}
    }

    val paparazzi = Paparazzi(
      environment = environmentProvider(),
      deviceConfig = deviceConfig,
      theme = theme,
      renderingMode = renderingMode,
      snapshotHandler = snapshotHandler
    )

    paparazzi.setup(TestName("app.cash.paparazzi.compose", "ComposeRenderer", "render"))
    try {
      paparazzi.snapshot(composable = composable)
    } finally {
      paparazzi.teardown()
    }
    return result!!
  }
}
