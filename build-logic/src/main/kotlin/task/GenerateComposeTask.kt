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

package task

import com.squareup.kotlinpoet.*
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectories
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.support.uppercaseFirstChar
import utility.IconsType
import utility.COMMANDS_PER_METHOD
import utility.extractSvgViewBoxAttributes
import utility.kotlinBuilder
import utility.parseViewBox
import utility.stripDefaultSizeSuffix
import utility.svg
import java.io.File

private val SIZE_VARIANTS = listOf("12", "16", "20", "28", "32", "48")

/**
 * @author Enaium
 */
abstract class GenerateComposeTask : DefaultTask() {

    /** Icon sources (SVG files), populated by `syncXIcons`. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val iconsDir: DirectoryProperty

    /** Downloaded IntelliJ icon sources (optional). */
    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val intellijDir: DirectoryProperty

    /** Generated sources roots of the compose subprojects. */
    @get:OutputDirectories
    abstract val outputDirs: ConfigurableFileCollection

    @TaskAction
    fun execute() {
        // Pair each root with whether its file names use `@sicons`-style size
        // suffixes that must be filtered out (IntelliJ names may contain digits).
        val roots = listOfNotNull(
            iconsDir.orNull?.asFile?.takeIf { it.isDirectory }?.let { it to true },
            intellijDir.orNull?.asFile?.takeIf { it.isDirectory }?.let { it to false },
        )
        roots.forEach { (root, filterSizes) ->
          root.listFiles()?.forEach { entry ->
            // `@sicons` packages are flat (<root>/<lib>); the IntelliJ gallery is
            // grouped by the first letter of the set name (<root>/<group>/<lib>),
            // and every group is generated into its own module so that no single
            // module has to compile the whole gallery. The package keeps the
            // library name, so consumers see one `icons.intellij` package.
            val libraries = if (filterSizes) {
                listOf(entry.name to entry)
            } else {
                entry.listFiles().orEmpty().filter { it.isDirectory }.map { it.name to it }
            }

            libraries.forEach { (library, dir) ->
                val moduleSuffix = if (filterSizes) library else "$library-${entry.name}"
                // Group names contain dashes (`intellij-n-1-50`), which are not valid
                // in an identifier, so each part is capitalised and joined. The name
                // is unique per module, so the same package can hold every group.
                val collectionName = moduleSuffix.split('-').joinToString("") { it.uppercaseFirstChar() } + "Icons"
                val iconNames = mutableListOf<String>()
                val sourceDir = project.projectDir.resolve("xicons-compose-$moduleSuffix/build/generated/commonMain/kotlin")
                if (sourceDir.exists()) {
                    sourceDir.deleteRecursively()
                }

                val generatedTypes = mutableSetOf<IconsType>()
                val iconsByType = mutableMapOf<IconsType, MutableList<Pair<String, String>>>()

                dir.listFiles()?.filter { file ->
                    file.extension == "svg" && (!filterSizes || SIZE_VARIANTS.none { size ->
                        file.nameWithoutExtension.contains(size)
                    })
                }?.forEach { svg ->
                    val svgName = stripDefaultSizeSuffix(svg.nameWithoutExtension)
                    iconNames.add(svgName)

                    val type = IconsType.entries.find { svgName.endsWith(it.text) } ?: IconsType.DEFAULT
                    generatedTypes.add(type)

                    val propertyName = svgName.removeSuffix(type.text)
                    iconsByType.getOrPut(type) { mutableListOf() }.add(propertyName to propertyName)

                    generateIconFile(library, collectionName.removeSuffix("Icons"), svg, svgName, sourceDir)
                }

                // The collection object lives in `icons` (one level above the icon
                // package), so its name has to be unique per module: groups of the
                // same library share the `intellij` package but get their own name.
                generateIconsCollection(collectionName, library, sourceDir, generatedTypes, iconsByType)
            }
          }
        }
    }

    private fun generateIconFile(
        library: String,
        collection: String,
        svg: File,
        svgName: String,
        sourceDir: File,
    ) {
        val content = svg.readText()
        val viewBox = extractSvgViewBoxAttributes(content).firstOrNull() ?: "0 0 24 24"

        val iconBuilder = kotlinBuilder("cn.enaium.xicons.compose.icons.$library", svgName)
            .indent("    ")
            .addImport("androidx.compose.ui.graphics", "SolidColor")
            .addImport("androidx.compose.ui.graphics.vector", "ImageVector", "group", "path")
            .addImport("androidx.compose.ui.unit", "dp")
            .addImport("androidx.compose.ui.graphics", "PathFillType")
            .addImport("androidx.compose.ui.graphics", "StrokeCap")
            .addImport("androidx.compose.ui.graphics", "StrokeJoin")

        val type = IconsType.entries.find { iconsType -> svgName.endsWith(iconsType.text) } ?: IconsType.DEFAULT
        val svg = svgName.removeSuffix(type.text)

        val imageVector = ClassName("androidx.compose.ui.graphics.vector", "ImageVector")
        val helpers = ArrayList<FunSpec>()
        iconBuilder.addProperty(
            PropertySpec.builder(svg, imageVector)
                .receiver(
                    ClassName.bestGuess(
                        "cn.enaium.xicons.compose.icons.${collection}Icons."
                                + type.text
                    )
                )
                .addModifiers(KModifier.PUBLIC)
                .getter(
                    FunSpec
                        .getterBuilder()
                        .addCode(buildImageVectorInitializer(svg, content, viewBox, helpers))
                        .build()
                )
                .build()
        )
        iconBuilder.addProperty(
            PropertySpec.builder("_${svg}", imageVector.copy(nullable = true))
                .mutable(true)
                .addModifiers(KModifier.PRIVATE)
                .initializer("null")
                .build()
        )

        helpers.forEach { iconBuilder.addFunction(it) }

        val file = iconBuilder.build()
        file.writeTo(sourceDir)
    }

    private fun buildImageVectorInitializer(
        svgName: String,
        content: String,
        viewBox: String,
        helpers: MutableList<FunSpec>,
    ): CodeBlock {
        val builderType = ClassName("androidx.compose.ui.graphics.vector", "ImageVector", "Builder")
        val (width, height) = parseViewBox(viewBox)

        val needsScaling = width > 24
        val scale = if (needsScaling) 24.0 / width else 1.0
        val translateY = (24.0 - height * scale) / 2.0

        val builder = CodeBlock.builder()
            .add("if (_${svgName} != null) {\n")
            .indent()
            .add("return _${svgName}!!\n")
            .unindent()
            .add("}\n")
            .add("_${svgName} = ImageVector.Builder(\n")
            .indent()
            .add("name = %S,\n", svgName)
            .add("defaultWidth = 24.0.dp,\n")
            .add("defaultHeight = 24.0.dp,\n")
            .add("viewportWidth = 24.0f,\n")
            .add("viewportHeight = 24.0f\n")
            .unindent()
            .add(").apply {\n")
            .indent()

        if (needsScaling) {
            builder.add("group(scaleX = %Lf, scaleY = %Lf, translationY = %Lf) {\n", scale, scale, translateY)
            builder.indent()
        }

        // Explicit SVG colors win; monochrome icons keep black (tintable).
        fun colorExpression(argb: Int?, opacity: Float): String {
            val base = if (argb != null) {
                "androidx.compose.ui.graphics.Color(0x%08XL)".format(0xFFFFFFFFL and argb.toLong())
            } else {
                "androidx.compose.ui.graphics.Color.Black"
            }
            return if (opacity < 1f) "SolidColor($base.copy(alpha = ${opacity}f))" else "SolidColor($base)"
        }
        svg(content, true).forEachIndexed { index, shape ->
            val params = mutableListOf<String>()
            val fillColor = if (shape.fill) colorExpression(shape.fillColor, shape.fillOpacity.toFloat()) else "null"
            params.add("fill = $fillColor")
            params.add("stroke = " + if (shape.stroke) colorExpression(shape.strokeColor, 1f) else "null")
            params.add("strokeLineWidth = ${shape.strokeWidth}f")
            params.add("strokeLineCap = StrokeCap.${(shape.strokeLineCap ?: "butt").replaceFirstChar { it.uppercase() }}")
            params.add("strokeLineJoin = StrokeJoin.${(shape.strokeLineJoin ?: "miter").replaceFirstChar { it.uppercase() }}")
            params.add("pathFillType = " + if (shape.evenOdd) "PathFillType.EvenOdd" else "PathFillType.NonZero")

            // A getter with thousands of path commands exceeds the JVM's 64KB
            // method limit, so every shape is emitted as small private helpers
            // that the getter calls.
            shape.commands.chunked(COMMANDS_PER_METHOD).forEachIndexed { chunk, commands ->
                val helper = FunSpec.builder("${svgName}Shape${index}Part$chunk")
                    .addModifiers(KModifier.PRIVATE)
                    .addParameter("scope", builderType)
                    .addCode(
                        CodeBlock.builder()
                            .add("scope.path(\n")
                            .indent()
                            .also { block ->
                                params.forEachIndexed { i, param ->
                                    block.add("%L", param)
                                    if (i < params.size - 1) block.add(",\n") else block.add("\n")
                                }
                            }
                            .unindent()
                            .add(") {\n")
                            .indent()
                            .also { block -> commands.forEach { block.addStatement(it) } }
                            .unindent()
                            .add("}\n")
                            .build()
                    )
                    .build()
                helpers.add(helper)
                builder.addStatement("${svgName}Shape${index}Part$chunk(this)")
            }
        }

        if (needsScaling) {
            builder.unindent()
            builder.add("}\n")
        }

        builder.unindent()
        builder.add("}.build()\n")
        builder.add("return _${svgName}!!")

        return builder.build()
    }


    private fun generateIconsCollection(
        collectionName: String,
        library: String,
        packageDir: File,
        generatedTypes: Set<IconsType>,
        iconsByType: Map<IconsType, List<Pair<String, String>>>
    ) {
        val collectionBuilder = kotlinBuilder("cn.enaium.xicons.compose.icons", collectionName)
            .addImport("androidx.compose.ui.graphics.vector", "ImageVector")

        val mainObject = TypeSpec.objectBuilder(collectionName)
            .addModifiers(KModifier.PUBLIC)

        // Style grouping objects (Filled/Outlined/...) are kept purely as
        // namespaces for the icon properties; no `all` lists are generated,
        // so unused ImageVectors can be pruned by the compiler/shrinker.
        generatedTypes.forEach { type ->
            val icons = iconsByType[type].orEmpty()
            val subObject = TypeSpec.objectBuilder(type.text)
                .addModifiers(KModifier.PUBLIC)
            icons.forEach { (name, _) ->
                collectionBuilder.addImport("cn.enaium.xicons.compose.icons.$library", name)
            }
            mainObject.addType(subObject.build())
        }

        collectionBuilder.addType(mainObject.build())

        val collectionFile = collectionBuilder.build()

        collectionFile.writeTo(packageDir)
    }
}
