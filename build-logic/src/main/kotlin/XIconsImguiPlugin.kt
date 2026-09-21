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

import org.gradle.api.Plugin
import org.gradle.api.Project
import task.GenerateImguiTask
import task.SyncXIconsTask

/**
 * Generates the ImGui icon sources for the project's own library submodule.
 * `generateImgui` writes per-library icon files into
 * `build/generated/commonMain/kotlin` (registered as a source dir by each
 * submodule's build script) and every `compileKotlin` task depends on it.
 *
 * Set `-PxiconsImguiLibs=material,tabler` to restrict generation to a
 * subset of the synced `@sicons` packages.
 *
 * @author Enaium
 */
class XIconsImguiPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        // A single task on the root project owns the downloaded packages, so every module
        // consumes the same output instead of re-declaring it.
        val root = project.rootProject
        val sync = if (root.tasks.names.contains("syncXIcons")) {
            root.tasks.named("syncXIcons")
        } else {
            root.tasks.register("syncXIcons", SyncXIconsTask::class.java) {
                packagesDir.set(root.layout.buildDirectory.dir("icons/node_modules/@sicons"))
            }
        }
        project.tasks.register("generateImgui", GenerateImguiTask::class.java) {
            group = "xicons"
            dependsOn(sync)
            iconsDir.set(project.rootProject.layout.buildDirectory.dir("icons/node_modules/@sicons"))
            outputDir.set(project.layout.buildDirectory.dir("generated/commonMain/kotlin"))
            libsFilter.set(project.providers.gradleProperty("xiconsImguiLibs"))
            filterSizeVariants.set(true)
        }

        // Everything that reads the generated sources depends on the generator:
        // the compilers, and the packaging tasks - sources and javadoc jars ship
        // those sources directly, and the publishing plugin creates them through
        // an internal Jar type, so they are matched by name.
        project.tasks.configureEach {
            if (name.startsWith("compile") || name.endsWith("Jar")) {
                dependsOn("generateImgui")
            }
        }
    }
}
