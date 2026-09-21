/*
 * Copyright (c) 2025 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package utility

import com.palantir.javapoet.ClassName
import com.palantir.javapoet.CodeBlock
import com.palantir.javapoet.FieldSpec
import com.palantir.javapoet.MethodSpec
import com.palantir.javapoet.ParameterizedTypeName
import com.palantir.javapoet.TypeSpec
import org.gradle.api.Project
import org.gradle.kotlin.dsl.support.uppercaseFirstChar
import java.io.File
import java.nio.file.Path
import java.util.ArrayList
import javax.lang.model.element.Modifier

/**
 * @author Enaium
 */
fun Project.generateJava(
    extendPath: ClassName,
    pathIcon: ClassName,
    packageName: String,
    scaleStrokeWidth: Boolean,
    jfx: Boolean
) {
    iconSourceRoots().forEach { root ->
      // `@sicons` packages are flat (<root>/<lib>); the IntelliJ gallery is grouped
      // by the first letter of the set name (<root>/<group>/<lib>). Every group of a
      // library generates into the same source set, so the package stays
      // `icons.<lib>` and consumers see one library.
      val libraries = LinkedHashMap<String, MutableList<File>>()
      root.dir.toFile().listFiles()?.forEach { entry ->
          if (root.filterSizeVariants) {
              libraries.getOrPut(entry.name) { ArrayList() }.add(entry)
          } else {
              entry.listFiles().orEmpty().filter { it.isDirectory }.forEach { library ->
                  libraries.getOrPut(library.name) { ArrayList() }.add(library)
              }
          }
      }
      libraries.forEach { (library, dirs) ->
        val sourceDir = project.projectDir.resolve("build/generated/$library/java")
        if (sourceDir.exists()) {
            sourceDir.deleteRecursively()
        }
        dirs.forEach { dir -> dir.listFiles()?.filter { file ->
            file.extension == "svg" && (!root.filterSizeVariants || SIZE_SUFFIXES.none { size ->
                file.nameWithoutExtension.contains(size)
            })
        }?.forEach { svg ->

            val content = svg.readText()
            val (viewBoxWidth, viewBoxHeight) = parseViewBox(extractSvgViewBoxAttributes(content).firstOrNull())
            val scale = if (viewBoxWidth > 24) 24.0 / viewBoxWidth else 1.0
            val translateY = (24.0 - viewBoxHeight * scale) / 2.0
            val shapes = svg(content)

            val listType = ParameterizedTypeName.get(ClassName.get(List::class.java), extendPath)

            val pathsMethod = MethodSpec
                .methodBuilder("paths")
                .addModifiers(Modifier.PUBLIC)
                .returns(listType)

            val pathMethod = MethodSpec
                .methodBuilder("path")
                .addModifiers(Modifier.PUBLIC)
                .returns(extendPath)
                .addStatement("return paths().get(0)")

            val arrayListType = ParameterizedTypeName.get(ClassName.get(ArrayList::class.java), extendPath)
            val block = CodeBlock.builder()
            val commandHelpers = ArrayList<MethodSpec>()
            block.addStatement($$"$T paths = new $T()", listType, arrayListType)
            shapes.forEachIndexed { index, shape ->
                block.addStatement($$"$T path$L = new $T()", extendPath, index, extendPath)
                if (shape.evenOdd) {
                    block.addStatement($$"path$L.evenOdd()", index)
                }
                if (shape.fill && shape.fillOpacity < 1.0) {
                    block.addStatement($$"path$L.setFillOpacity($L)", index, shape.fillOpacity)
                }
                shape.fillColor?.let {
                    block.addStatement($$"path$L.setFillColor($L)", index, colorLiteral(it, jfx))
                }
                shape.strokeColor?.let {
                    block.addStatement($$"path$L.setStrokeColor($L)", index, colorLiteral(it, jfx))
                }
                // The JVM rejects a method with more than 64KB of bytecode, and a
                // single complex icon (thousands of path commands) exceeds it, so
                // the commands of every shape are split into small static helpers.
                shape.commands.chunked(COMMANDS_PER_METHOD).forEachIndexed { chunk, commands ->
                    val helper = MethodSpec.methodBuilder("path${index}Commands$chunk")
                        .addModifiers(Modifier.PRIVATE, Modifier.STATIC)
                        .addParameter(extendPath, "path")
                    commands.forEach { helper.addStatement("path.${it}") }
                    commandHelpers.add(helper.build())
                    block.addStatement($$"path$LCommands$L(path$L)", index, chunk, index)
                }
                if (!shape.fill) {
                    block.addStatement("path${index}.setFillEnabled(false)")
                }
                if (shape.stroke) {
                    val width = if (scaleStrokeWidth) shape.strokeWidth * scale else shape.strokeWidth
                    block.addStatement($$"path$L.setStrokeWidth($L)", index, width)
                    shape.strokeLineCap?.let { block.addStatement($$"path$L.setStrokeLineCap($S)", index, it) }
                    shape.strokeLineJoin?.let { block.addStatement($$"path$L.setStrokeLineJoin($S)", index, it) }
                }
                if (scale != 1.0) {
                    block.addStatement($$"path$L.scale($L, $L)", index, scale, scale)
                }
                if (translateY != 0.0) {
                    block.addStatement($$"path$L.translate(0.0, $L)", index, translateY)
                }
                block.addStatement($$"paths.add(path$L)", index)
            }
            block.addStatement("return paths")

            pathsMethod.addCode(block.build())

            val svgName = stripDefaultSizeSuffix(svg.nameWithoutExtension)
            val typeBuilder = TypeSpec.classBuilder(svgName)
                .addModifiers(Modifier.PUBLIC)
                .superclass(pathIcon)
                .addMethod(pathMethod.build())
                .addMethod(pathsMethod.build())
            commandHelpers.forEach { typeBuilder.addMethod(it) }
            val type = typeBuilder.build()

            val file = javaBuilder("${packageName}.$library", type).build()
            file.writeTo(sourceDir)
        } }

        // No collection/factory classes are generated: each icon is its own
        // standalone class (cn.enaium.xicons.swing.icons.<lib>.<Name>), so
        // unused icons can be pruned by the linker/shrinker. Callers that
        // need to enumerate icons scan the classpath at runtime.
      }
    }
}

private val SIZE_SUFFIXES = listOf("12", "16", "20", "28", "32", "48")

/**
 * Icon library roots. Each entry pairs a directory holding one subdirectory
 * per icon library with whether that library's file names use the `@sicons`
 * size suffixes that must be filtered out.
 */
internal data class IconSourceRoot(val dir: Path, val filterSizeVariants: Boolean)

/** All icon library roots that exist: `@sicons` packages and the downloaded IntelliJ set. */
internal fun Project.iconSourceRoots(): List<IconSourceRoot> {
    val build = rootProject.layout.buildDirectory.get().asFile.toPath()
    return listOfNotNull(
        build.resolve("icons/node_modules/@sicons")
            .takeIf { it.toFile().isDirectory }
            ?.let { IconSourceRoot(it, true) },
        build.resolve("intellij-icons")
            .takeIf { it.toFile().isDirectory }
            ?.let { IconSourceRoot(it, false) },
    )
}

/** Source literal for an explicit ARGB color in the target UI toolkit. */
internal fun colorLiteral(argb: Int, jfx: Boolean): String {
    val rgb = argb and 0xFFFFFF
    return if (jfx) {
        "javafx.scene.paint.Color.web(\"#%06X\")".format(rgb)
    } else {
        "new java.awt.Color(0x%06X)".format(rgb)
    }
}

/** Path commands per generated helper method (JVM methods are capped at 64KB of bytecode). */
internal const val COMMANDS_PER_METHOD = 250

enum class IconsType(val text: String) {
    DEFAULT("Default"),
    REGULAR("Regular"),
    FILLED("Filled"),
    OUTLINED("Outlined"),
    ROUND("Round"),
    SHARP("Sharp"),
    TWOTONE("Twotone")

}
