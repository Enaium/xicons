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

import com.palantir.javapoet.ClassName
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import utility.generateJava

/**
 * @author Enaium
 */
abstract class GenerateSwingTask : DefaultTask() {

    /** Icon sources (SVG files), populated by `syncXIcons`. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val iconsDir: DirectoryProperty

    /** Generated sources root for this project. */
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty


    companion object {
        val EXTEND_PATH_CLASSNAME: ClassName = ClassName.get("cn.enaium.xicons.swing.utility", "ExtendPath")
        val PATH_ICON_CLASSNAME: ClassName = ClassName.get("cn.enaium.xicons.swing.utility", "PathIcon")
    }

    @TaskAction
    fun execute() {
        project.generateJava(EXTEND_PATH_CLASSNAME, PATH_ICON_CLASSNAME, "cn.enaium.xicons.swing.icons", true, false)
    }
}