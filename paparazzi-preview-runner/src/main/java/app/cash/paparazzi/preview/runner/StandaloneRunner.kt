package app.cash.paparazzi.preview.runner

import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Environment
import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.SnapshotHandler
import app.cash.paparazzi.TestName
import com.android.ide.common.rendering.api.SessionParams
import io.github.classgraph.ClassGraph
import picocli.CommandLine
import picocli.CommandLine.Command
import picocli.CommandLine.Option
import picocli.CommandLine.Parameters
import java.awt.image.BufferedImage
import java.io.File
import java.util.concurrent.Callable
import javax.imageio.ImageIO

@Command(name = "paparazzi-compose", mixinStandardHelpOptions = true, version = ["1.0"],
         description = ["Generates screenshots from Jetpack Compose source code."])
class StandaloneRunner : Callable<Int> {

    @Parameters(index = "0", description = ["Path to the .kt file. Use '-' for stdin."], defaultValue = "-")
    private lateinit var inputPath: String

    @Option(names = ["-o", "--output-dir"], description = ["The output directory for images."], defaultValue = ".")
    private lateinit var outputDir: String

    @Option(names = ["--project-dir"], description = ["Path to the project directory."])
    private var projectDir: String? = null

    @Option(names = ["--build-dir"], description = ["Path to the build directory."])
    private var buildDir: String? = null

    @Option(names = ["--resources"], description = ["Path to the paparazzi resources JSON."])
    private var resourcesPath: String? = null

    override fun call(): Int {
        val source = readSource()
        if (source.isBlank()) {
            System.err.println("Error: Source code is empty.")
            return 1
        }

        println("Compiling source code...")
        val compiler = DynamicCompiler()
        val result = compiler.compile(source)
        
        if (result.exitCode != com.tschuchort.compiletesting.KotlinCompilation.ExitCode.OK) {
            System.err.println("Error: Compilation failed.")
            return 1
        }

        val classLoader = result.classLoader
        val discoveredComposables = discoverComposables(classLoader)

        if (discoveredComposables.isEmpty()) {
            println("No @Composable functions found.")
            return 0
        }

        println("Found ${discoveredComposables.size} @Composable(s). Rendering...")
        
        setupSystemProperties()

        val renderer = PaparazziComposeRenderer()
        val outputFolder = File(outputDir)
        if (!outputFolder.exists()) outputFolder.mkdirs()

        for ((name, composable) in discoveredComposables) {
            println("Rendering $name...")
            val image = renderer.render(composable)
            val outputFile = File(outputFolder, "$name.png")
            ImageIO.write(image, "PNG", outputFile)
            println("Saved to ${outputFile.absolutePath}")
        }

        return 0
    }

    private fun readSource(): String {
        return if (inputPath == "-") {
            System.`in`.bufferedReader().readText()
        } else {
            File(inputPath).readText()
        }
    }

    private fun discoverComposables(classLoader: ClassLoader): Map<String, @Composable () -> Unit> {
        val composables = mutableMapOf<String, @Composable () -> Unit>()
        
        ClassGraph()
            .enableAllInfo()
            .overrideClassLoaders(classLoader)
            .scan().use { scanResult ->
                scanResult.allClasses.forEach { classInfo ->
                    // Find top-level functions (compiled to FileNameKt)
                    classInfo.methodInfo.forEach { methodInfo ->
                        if (methodInfo.hasAnnotation("androidx.compose.runtime.Composable") && methodInfo.parameterInfo.isEmpty()) {
                            val clazz = classLoader.loadClass(classInfo.name)
                            val method = clazz.getDeclaredMethod(methodInfo.name)
                            
                            composables[methodInfo.name] = {
                                method.invoke(null)
                            }
                        }
                    }
                }
            }
        return composables
    }

    private fun setupSystemProperties() {
        val defaultProjectDir = projectDir ?: System.getProperty("user.dir")
        val defaultBuildDir = buildDir ?: "$defaultProjectDir/build"
        
        System.setProperty("paparazzi.project.dir", defaultProjectDir)
        System.setProperty("paparazzi.build.dir", defaultBuildDir)
        
        resourcesPath?.let { System.setProperty("paparazzi.test.resources", it) } ?: run {
            // Create a minimal resources.json if missing
            val resFile = File(defaultBuildDir, "paparazzi-standalone-resources.json")
            if (!resFile.exists()) {
                resFile.parentFile.mkdirs()
                resFile.writeText("""{
                  "mainPackage": "app.cash.paparazzi",
                  "targetSdkVersion": "36",
                  "resourcePackageNames": ["app.cash.paparazzi"],
                  "projectResourceDirs": [],
                  "moduleResourceDirs": [],
                  "aarExplodedDirs": [],
                  "projectAssetDirs": [],
                  "aarAssetDirs": []
                }""")
            }
            System.setProperty("paparazzi.test.resources", resFile.absolutePath)
        }

        if (System.getProperty("paparazzi.layoutlib.runtime.root") == null) {
            // Fallback for local development if not running via installDist
            System.err.println("Warning: Paparazzi LayoutLib properties not set. Rendering might fail.")
        }
    }

    companion object {
        @JvmStatic
        fun main(args: Array<String>) {
            val exitCode = CommandLine(StandaloneRunner()).execute(*args)
            System.exit(exitCode)
        }
    }
}
