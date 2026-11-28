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


import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.OutputDirectory
import java.io.File
import kotlin.io.path.createDirectory
import kotlin.io.path.notExists

/**
 * Downloads the `@sicons` SVG packages with bun into the root project's
 * build directory. The installed packages are declared as the task output, so
 * once they are present the task is up to date and no longer requires bun
 * (offline builds, IDEs, and machines without bun keep working).
 *
 * @author Enaium
 */
abstract class SyncXIconsTask : Exec() {

    /** Installed `@sicons` packages. */
    @get:OutputDirectory
    abstract val packagesDir: DirectoryProperty

    override fun exec() {
        val icons = project.rootProject.layout.buildDirectory.get().asFile.toPath().resolve("icons")
        if (icons.notExists()) {
            icons.createDirectory()
        }

        val sicons = icons.resolve("node_modules").resolve("@sicons")
        // Remix Icon ships one SVG per style under icons/<Category>/; flatten it
        // into the layout every generator expects. This is local and idempotent,
        // so it runs even when the packages are already installed.
        syncRemixIcons(icons)
        // The declared output above makes Gradle report UP-TO-DATE for regular
        // builds; this guards the runs where that cached state was invalidated
        // (for example after editing this build logic) so bun is never required
        // once the packages are on disk.
        if (PACKAGES.all { sicons.resolve(it).toFile().isDirectory }) {
            logger.lifecycle("Icon sources already installed in $sicons, nothing to sync.")
            return
        }

        val bun = findBun() ?: throw GradleException(
            "'bun' is required to download the icon sources but was not found on PATH nor in the usual " +
                "install locations. Install bun (https://bun.sh), or populate $sicons manually."
        )

        workingDir = icons.toFile()
        commandLine = (listOf(bun, "add") + PACKAGES.map { "@sicons/$it" } + EXTRA_PACKAGES)
        try {
            super.exec()
        } catch (e: Exception) {
            throw GradleException(
                "Failed to run 'bun' (https://bun.sh) to download the icon sources. " +
                    "Install bun, or provide the packages in $sicons manually.",
                e
            )
        }
    }

    /**
     * Copies `remixicon/icons/<Category>/<name>-line|fill.svg` into
     * `@sicons/remix/<PascalCase>.svg`, the layout the generators read. Names
     * that would start an identifier with a digit are prefixed so the Java and
     * Kotlin generators can emit a valid declaration.
     */
    private fun syncRemixIcons(icons: java.nio.file.Path) {
        val source = icons.resolve("node_modules/remixicon/icons")
        if (source.notExists()) return
        val target = icons.resolve("node_modules/@sicons/remix")
        if (target.notExists()) target.createDirectory()

        val used = HashSet<String>(4096)
        source.toFile().walkTopDown()
            .filter { it.isFile && it.extension == "svg" }
            .sortedBy { it.path }
            .forEach { svg ->
                var name = pascal(svg.nameWithoutExtension)
                if (name.firstOrNull()?.isDigit() == true) name = "Remix" + name
                var unique = name
                var index = 2
                while (!used.add(unique)) {
                    unique = name + index
                    index++
                }
                val file = target.resolve("$unique.svg").toFile()
                if (!file.exists()) file.writeBytes(svg.readBytes())
            }
    }

    /** `arrow-left-up-line` -> `ArrowLeftUpLine`. */
    private fun pascal(value: String): String =
        value.split('-', '_', ' ').filter { it.isNotEmpty() }
            .joinToString("") { part -> part.replaceFirstChar { it.uppercaseChar() } }

    /**
     * Resolves the bun executable. Gradle daemons keep the environment of the client that started them,
     * so a daemon launched without the user's shell PATH cannot see a bun installed in e.g. /opt/homebrew.
     */
    private fun findBun(): String? {
        val pathLookup = System.getenv("PATH").orEmpty()
            .split(File.pathSeparator)
            .filter { it.isNotEmpty() }
            .map { File(it, "bun") }
            .firstOrNull { it.canExecute() }
        if (pathLookup != null) {
            return pathLookup.absolutePath
        }
        val home = System.getProperty("user.home").orEmpty()
        return listOf(
            "/opt/homebrew/bin/bun",
            "/usr/local/bin/bun",
            "$home/.bun/bin/bun",
            "/usr/bin/bun"
        ).firstOrNull { File(it).canExecute() }
    }

    private companion object {
        /** Packages installed by [exec]. */
        val PACKAGES = listOf("fluent", "ionicons4", "ionicons5", "antd", "material", "fa", "tabler", "carbon")

        /** Packages installed next to the `@sicons` scope and rearranged by [syncRemixIcons]. */
        val EXTRA_PACKAGES = listOf("remixicon")
    }
}
