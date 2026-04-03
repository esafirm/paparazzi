package app.cash.paparazzi.preview.runner

import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.preview.runtime.PaparazziPreviewData
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterValuesProvider

public class PaparazziPreviewRunner(
  private val paparazzi: Paparazzi
) {
  public fun snapshot(preview: PaparazziPreviewData) {
    paparazzi.snapshot(preview.snapshotName) {
      preview.composable()
    }
  }

  public fun snapshotAll(previews: Iterable<PaparazziPreviewData>) {
    previews.forEach { snapshot(it) }
  }

  public abstract class PreviewProvider(
    private val previews: List<PaparazziPreviewData>
  ) : TestParameterValuesProvider() {
    override fun provideValues(context: Context): List<PaparazziPreviewData> = previews
  }
}
