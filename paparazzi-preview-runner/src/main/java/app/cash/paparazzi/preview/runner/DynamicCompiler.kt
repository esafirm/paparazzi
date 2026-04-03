package app.cash.paparazzi.preview.runner

import com.tschuchort.compiletesting.KotlinCompilation
import com.tschuchort.compiletesting.SourceFile
import org.jetbrains.kotlin.compiler.plugin.ComponentRegistrar
import java.io.File

/**
 * Handles on-the-fly compilation of Compose source code.
 */
public class DynamicCompiler {
  public fun compile(source: String): KotlinCompilation.Result {
    val kotlinSource = SourceFile.kotlin("DynamicComposable.kt", source)
    
    return KotlinCompilation().apply {
      sources = listOf(kotlinSource)
      inheritClassPath = true
      messageOutputStream = System.out
      
      // Load the Compose Compiler plugin if available on the classpath
      val composePlugin = try {
        val clazz = Class.forName("androidx.compose.compiler.plugins.kotlin.ComposeComponentRegistrar")
        clazz.getDeclaredConstructor().newInstance() as ComponentRegistrar
      } catch (e: Exception) {
        null
      }
      
      if (composePlugin != null) {
        componentRegistrars = listOf(composePlugin)
      }
    }.compile()
  }
}
