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

package cn.enaium.xicons.imgui.sample

import cn.enaium.imgui.ImGui
import cn.enaium.imgui.ImVec2
import cn.enaium.xicons.imgui.Icon
import cn.enaium.xicons.imgui.icons.antd.AccountBookFilled
import cn.enaium.xicons.imgui.icons.carbon.Accessibility
import cn.enaium.xicons.imgui.icons.fa.AccessibleIcon
import cn.enaium.xicons.imgui.icons.fluent.AccessTime24Filled
import cn.enaium.xicons.imgui.icons.intellij.ActionsAddFile
import cn.enaium.xicons.imgui.icons.ionicons4.IosAdd
import cn.enaium.xicons.imgui.icons.material.AbcFilled
import cn.enaium.xicons.imgui.icons.remix.AccountBox2Line
import cn.enaium.xicons.imgui.icons.tabler.AlertCircle
import cn.enaium.xicons.imgui.icons.ionicons5.Accessibility as AccessibilityOutline
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Draws one icon of every icon library the imgui module ships, so each code
 * path of the generated data is exercised at least once: even-odd filled
 * contours (antd), plain fills (carbon, fa, fluent, ionicons, material,
 * intellij) and stroke polylines (tabler).
 *
 * @author Enaium
 */
class IconLibraryRenderTest {

    @Test
    fun `one icon of every library draws inside its box`() {
        val icons = listOf(
            "antd" to AccountBookFilled,
            "carbon" to Accessibility,
            "fa" to AccessibleIcon,
            "fluent" to AccessTime24Filled,
            "ionicons4" to IosAdd,
            "ionicons5" to AccessibilityOutline,
            "material" to AbcFilled,
            "tabler" to AlertCircle,
            "remix" to AccountBox2Line,
            "intellij" to ActionsAddFile,
        )

        val context = ImGui.createContext()
        try {
            val io = ImGui.getIO()
            io.displaySize = ImVec2(CANVAS, CANVAS)
            io.fonts.addFontDefault()
            io.fonts.build()
            ImGui.newFrame()
            val drawList = ImGui.getForegroundDrawList()

            for ((library, icon: Icon) in icons) {
                val first = drawList.vtxCurrentIdx
                icon.draw(drawList, ImVec2(ORIGIN, ORIGIN), SIZE)
                val emitted = drawList.vtxCurrentIdx - first
                assertTrue(emitted > 0, "$library emitted no geometry")

                // A stroke straddles its path, so half of the scaled stroke
                // width may leave the box; the feather band adds one pixel on
                // top of that. Fills only bleed the feather.
                val margin = if (library in STROKE_LIBRARIES) SIZE * 0.10f else SIZE * 0.05f

                val vertices = drawList.copyVtx(first, emitted)
                var minX = Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxX = -Float.MAX_VALUE
                var maxY = -Float.MAX_VALUE
                for (i in 0 until emitted) {
                    val x = vertices.positions[i * 2]
                    val y = vertices.positions[i * 2 + 1]
                    assertTrue(
                        x >= ORIGIN - margin && x <= ORIGIN + SIZE + margin,
                        "$library drew outside the box: x=$x",
                    )
                    assertTrue(
                        y >= ORIGIN - margin && y <= ORIGIN + SIZE + margin,
                        "$library drew outside the box: y=$y",
                    )
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }

                // The icon has to use the box it was given, not shrink into it.
                val span = maxOf(maxX - minX, maxY - minY)
                assertTrue(
                    span >= SIZE * 0.5f,
                    "$library only covered ${span / SIZE} of the drawing box",
                )
            }
        } finally {
            ImGui.destroyContext(context)
        }
    }

    private companion object {
        const val CANVAS = 256f
        const val ORIGIN = 64f
        const val SIZE = 64f

        /** Libraries whose icons are drawn with strokes rather than fills. */
        val STROKE_LIBRARIES = setOf("tabler")
    }
}
