package app.cash.paparazzi.preview.runner

import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.preview.runtime.PaparazziPreviewData
import com.google.testing.junit.testparameterinjector.TestParameter
import com.google.testing.junit.testparameterinjector.TestParameterInjector
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A base class for running Paparazzi tests on Composable previews.
 *
 * Subclasses should provide a [TestParameter.TestParameterValuesProvider] that returns
 * the generated `paparazziPreviews` list.
 *
 * Example:
 * ```
 * @RunWith(TestParameterInjector::class)
 * class MyPreviewsTest : PaparazziPreviewTest() {
 *   object PreviewProvider : PaparazziPreviewRunner.PreviewProvider(paparazziPreviews)
 *
 *   @Test
 *   override fun snapshot(@TestParameter(valuesProvider = PreviewProvider::class) preview: PaparazziPreviewData) {
 *     super.snapshot(preview)
 *   }
 * }
 * ```
 */
@RunWith(TestParameterInjector::class)
public abstract class PaparazziPreviewTest {
  @get:Rule
  public val paparazzi: Paparazzi = Paparazzi()

  @Test
  public open fun snapshot(@TestParameter preview: PaparazziPreviewData) {
    paparazzi.snapshot(preview.snapshotName) {
      preview.composable()
    }
  }
}
