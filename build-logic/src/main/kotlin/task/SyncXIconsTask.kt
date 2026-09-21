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
        commandLine = (listOf(bun, "add") + PACKAGES.map { "@sicons/$it" })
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
    }
}
