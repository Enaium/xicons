/*
 * Copyright (c) 2026 Enaium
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

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.support.uppercaseFirstChar
import utility.extractSvgViewBoxAttributes
import utility.parseViewBox
import utility.flattenCommands
import utility.kotlinBuilder
import utility.stripDefaultSizeSuffix
import utility.svg
import utility.tessellateContours
import java.io.File

/**
 * Generates ImGui icon data: per-library Kotlin files under
 * `cn.enaium.xicons.imgui.icons.<lib>` exposing lazy [Icon] constants, plus a
 * collection object `cn.enaium.xicons.imgui.<Lib>Icons` with per-style
 * `all` lists. Path geometry is flattened to polygons at generation time.
 *
 * @author Enaium
 */
abstract class GenerateImguiTask : DefaultTask() {

    /** Icon sources (SVG files), populated by `syncXIcons`. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val iconsDir: DirectoryProperty

    /** Optional comma-separated library filter (Gradle property `xiconsImguiLibs`). */
    @get:Input
    @get:Optional
    abstract val libsFilter: Property<String>

    /**
     * Whether to skip `@sicons` size variants (`Foo24.svg`). IntelliJ icon
     * names legitimately contain digits such as `20x20`, so they turn this off.
     */
    @get:Input
    abstract val filterSizeVariants: Property<Boolean>

    /** Generated sources root for this project. */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun execute() {
        val icons = iconsDir.get().asFile.toPath()
        val projectLib = project.name.removePrefix("xicons-imgui-")
        val onlyLibs = libsFilter.orNull
            ?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?: listOf(projectLib)

        val generatedRoot = outputDir.get().asFile
        if (generatedRoot.exists()) {
            generatedRoot.deleteRecursively()
        }

        icons.toFile().listFiles()
            .filter { dir -> dir.name in onlyLibs }
            .forEach { dir ->
                val skipSizes = filterSizeVariants.get()
                dir.listFiles()?.filter { file ->
                    file.extension == "svg" && (!skipSizes || SIZE_VARIANTS.none { size ->
                        file.nameWithoutExtension.contains(size)
                    })
                }?.forEach { svgFile ->
                    generateIconFile(dir.name, svgFile, generatedRoot)
                }
            }
        }
    }

/** Values per generated helper method (JVM methods are capped at 64KB of bytecode). */
private const val TRIS_PER_HELPER = 100

/** Loop points per generated helper method. */
private const val LOOP_POINTS_PER_HELPER = 250

private val SIZE_VARIANTS = listOf("12", "16", "20", "28", "32", "48")

/** Upper-case hex literal of a packed ARGB color, e.g. `FF6E6E6E`. */
private fun hex(argb: Int): String = java.lang.String.format("%08X", argb)

private fun generateIconFile(libName: String, svgFile: File, generatedRoot: File) {
        val dataName = svgFile.nameWithoutExtension + "_data"
        val content = svgFile.readText()
        val (vbW, vbH) = parseViewBox(extractSvgViewBoxAttributes(content).firstOrNull())

        val shapes = svg(content)
        val iconDataClass = ClassName("cn.enaium.xicons.imgui", "IconData")
        val builder = kotlinBuilder("cn.enaium.xicons.imgui.icons.$libName", stripDefaultSizeSuffix(svgFile.nameWithoutExtension))
            .indent("    ")

        // Each shape is emitted as its own private function so the bytecode
        // for a single <clinit> stays under the JVM 64KB method limit even
        // for icons with many filled contours.
        // The JVM caps a method at 64KB of bytecode: dense icons have thousands of
        // triangles or loop points, so those literals are split over helpers.
        val pairsType = ClassName("kotlin.collections", "List")
            .parameterizedBy(ClassName("kotlin", "Pair").parameterizedBy(ClassName("kotlin", "Float"), ClassName("kotlin", "Float")))

        val shapeFns = ArrayList<FunSpec>()
        shapes.forEachIndexed { si, shape ->
            val loops = flattenCommands(shape.commands, maxOf(vbW, vbH).toDouble())
            val body = CodeBlock.builder()
            body.add("return IconData.Shape(\n")
            body.indent()
            body.add("fill = %L,\n", shape.fill)
            body.add("stroke = %L,\n", shape.stroke)
            body.add("strokeWidth = %Lf,\n", shape.strokeWidth.toFloat())
            body.add("fillOpacity = %Lf,\n", shape.fillOpacity.toFloat())
            shape.fillColor?.let { body.add("fillColor = 0x%L.toInt(),\n", hex(it)) }
            shape.strokeColor?.let { body.add("strokeColor = 0x%L.toInt(),\n", hex(it)) }
            if (shape.fill) {
                // Pre-tessellate filled contours with the even-odd rule so the
                // runtime only emits triangles (holes, concave outlines and
                // nested contours all work).
                val allPts = loops.flatten()
                if (allPts.isNotEmpty()) {
                    val minX = allPts.minOf { it[0] }; val maxX = allPts.maxOf { it[0] }
                    val minY = allPts.minOf { it[1] }; val maxY = allPts.maxOf { it[1] }
                    val tris = tessellateContours(loops, doubleArrayOf(minX, minY, maxX, maxY), 24, 24)
                    val chunks = tris.chunked(TRIS_PER_HELPER).mapIndexed { k, chunk ->
                        val name = "shape_${si}Triangles$k"
                        val helper = CodeBlock.builder().add("return floatArrayOf(\n").indent()
                        chunk.forEach { t ->
                            helper.add("%Lf, %Lf, %Lf, %Lf, %Lf, %Lf,\n", t[0], t[1], t[2], t[3], t[4], t[5])
                        }
                        helper.unindent().add(")\n")
                        shapeFns.add(
                            FunSpec.builder(name)
                                .returns(FloatArray::class)
                                .addModifiers(KModifier.PRIVATE)
                                .addCode(helper.build())
                                .build()
                        )
                        name
                    }
                    body.add("triangles = floatArrayOf(%L),\n", chunks.joinToString(", ") { "*$it()" })
                } else {
                    body.add("triangles = FloatArray(0),\n")
                }
            }
            // Fill-only shapes carry the whole geometry in [triangles];
            // [loops] are only needed for stroke rendering (and fill shapes
            // that also stroke, e.g. outlined icons).
            val needsLoops = shape.stroke || !shape.fill
            if (needsLoops) {
                body.add("loops = listOf(\n")
                body.indent()
                loops.forEachIndexed { li, loop ->
                    val parts = loop.chunked(LOOP_POINTS_PER_HELPER).mapIndexed { k, points ->
                        val name = "shape_${si}Loop${li}Points$k"
                        val helper = CodeBlock.builder().add("return listOf(\n").indent()
                        points.forEach { p -> helper.add("%Lf to %Lf,\n", p[0].toFloat(), p[1].toFloat()) }
                        helper.unindent().add(")\n")
                        shapeFns.add(
                            FunSpec.builder(name)
                                .returns(pairsType)
                                .addModifiers(KModifier.PRIVATE)
                                .addCode(helper.build())
                                .build()
                        )
                        name
                    }
                    body.add("%L,\n", parts.joinToString(" + ") { "$it()" })
                }
                body.unindent()
                body.add("),\n")
            }
            body.unindent()
            body.add(")")
            val fn = FunSpec.builder("shape_${si}")
                .returns(iconDataClass.nestedClass("Shape"))
                .addCode("return " + body.build().toString())
                .addModifiers(KModifier.PRIVATE)
                .build()
            shapeFns.add(fn)
        }

        val shapeCode = CodeBlock.builder()
        shapeCode.add("IconData(\n")
        shapeCode.indent()
        shapeCode.add("viewBoxWidth = %Lf,\n", vbW.toFloat())
        shapeCode.add("viewBoxHeight = %Lf,\n", vbH.toFloat())
        shapeCode.add("shapes = listOf(\n")
        shapeCode.indent()
        shapes.indices.forEach { si ->
            shapeCode.add("shape_%L(),\n", si)
        }
        shapeCode.unindent()
        shapeCode.add("),\n")
        shapeCode.unindent()
        shapeCode.add(")")

        shapeFns.forEach { fn ->
            builder.addFunction(fn)
        }
        builder.addProperty(
            PropertySpec.builder(dataName, iconDataClass, KModifier.INTERNAL)
                .initializer(shapeCode.build())
                .build()
        )

        val iconClass = ClassName("cn.enaium.xicons.imgui", "Icon")
        val propertyName = stripDefaultSizeSuffix(svgFile.nameWithoutExtension)
        builder.addProperty(
            PropertySpec.builder(propertyName, iconClass, KModifier.PUBLIC)
                .initializer("%T.fromData($dataName)", iconClass)
                .build()
        )

        builder.build().writeTo(generatedRoot)
    }

