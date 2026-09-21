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

import proguard.Configuration
import proguard.ConfigurationParser
import proguard.ProGuard
import java.io.File
import java.util.jar.JarFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Verifies the packaging promise of the generated icon libraries: an
 * application that references a single icon must not carry the other icons of
 * that library, because every icon is generated as its own independent class
 * and nothing ever references it from a shared registry.
 *
 * The check runs a real shrinker (ProGuard) over [AntdOnlyApp] and inspects the
 * packaged output instead of trusting the source layout.
 *
 * @author Enaium
 */
class IconPruningTest {

    @Test
    fun `a packaged app keeps the icon it uses and drops the rest`() {
        val classpath = System.getProperty("java.class.path")
            .orEmpty()
            .split(File.pathSeparator)
            .filter { it.isNotEmpty() }
            .map(::File)

        val appClasses = classpath.firstOrNull { File(it, ENTRY_CLASS).isFile }
        assertNotNull(appClasses, "test classes with $ENTRY_CLASS are not on the classpath")

        val antd = classpath.firstOrNull { it.name.contains("xicons-imgui-antd") }
        assertNotNull(antd, "the antd icon library is not on the classpath")

        val libraries = classpath.filter { entry ->
            entry != appClasses && entry != antd && (
                entry.name.contains("kotlin-stdlib") ||
                    entry.name.contains("imgui-kmp") ||
                    entry.name.contains("xicons-imgui-core")
                )
        }

        val output = File.createTempFile("xicons-pruned", ".jar")
        // ProGuard skips the run when the output exists and looks newer than the
        // inputs, so it has to be absent before shrinking.
        output.delete()
        val configFile = File.createTempFile("xicons-proguard", ".pro")
        try {
            configFile.writeText(
                """
                -injars ${appClasses.path}
                -injars ${antd.path}
                -outjars ${output.path}
                -libraryjars ${libraries.joinToString(File.pathSeparator) { it.path }}
                -dontoptimize
                -dontobfuscate
                -dontpreverify
                -dontwarn
                -keep class cn.enaium.xicons.imgui.sample.AntdOnlyApp { *; }
                """.trimIndent(),
            )

            val configuration = Configuration()
            val parser = ConfigurationParser(configFile, System.getProperties())
            try {
                parser.parse(configuration)
            } finally {
                parser.close()
            }
            ProGuard(configuration).execute()

            val packaged = JarFile(output).use { jar ->
                jar.entries().asSequence().map { it.name }.toList()
            }

            assertNotNull(
                packaged.firstOrNull { it == USED_ICON },
                "the used icon was pruned from the package",
            )
            assertNull(
                packaged.firstOrNull { it == UNUSED_ICON },
                "an icon the application never references survived packaging",
            )
            assertEquals(
                1,
                packaged.count { it.startsWith("cn/enaium/xicons/imgui/icons/") && it.endsWith(".class") },
                "packaging kept more than the single referenced icon",
            )
        } finally {
            configFile.delete()
            output.delete()
        }
    }

    private companion object {
        const val ENTRY_CLASS = "cn/enaium/xicons/imgui/sample/AntdOnlyApp.class"
        const val USED_ICON = "cn/enaium/xicons/imgui/icons/antd/AccountBookFilledKt.class"
        const val UNUSED_ICON = "cn/enaium/xicons/imgui/icons/antd/AccountBookOutlinedKt.class"
    }
}
