plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("imgui-kmp")
    id("publish")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The IntelliJ gallery is generated per group (see syncIntellijIcons)
            // so that no single module has to compile 20k+ icons. This module
            // re-exports every group, so consumers keep one dependency and one
            // package: cn.enaium.xicons.imgui.icons.intellij.
            api(project(":xicons-imgui:xicons-imgui-intellij-a"))
            api(project(":xicons-imgui:xicons-imgui-intellij-b"))
            api(project(":xicons-imgui:xicons-imgui-intellij-c"))
            api(project(":xicons-imgui:xicons-imgui-intellij-d"))
            api(project(":xicons-imgui:xicons-imgui-intellij-e"))
            api(project(":xicons-imgui:xicons-imgui-intellij-f"))
            api(project(":xicons-imgui:xicons-imgui-intellij-g"))
            api(project(":xicons-imgui:xicons-imgui-intellij-h"))
            api(project(":xicons-imgui:xicons-imgui-intellij-i"))
            api(project(":xicons-imgui:xicons-imgui-intellij-j"))
            api(project(":xicons-imgui:xicons-imgui-intellij-k"))
            api(project(":xicons-imgui:xicons-imgui-intellij-l"))
            api(project(":xicons-imgui:xicons-imgui-intellij-m"))
            api(project(":xicons-imgui:xicons-imgui-intellij-n"))
            api(project(":xicons-imgui:xicons-imgui-intellij-o"))
            api(project(":xicons-imgui:xicons-imgui-intellij-p"))
            api(project(":xicons-imgui:xicons-imgui-intellij-q"))
            api(project(":xicons-imgui:xicons-imgui-intellij-r"))
            api(project(":xicons-imgui:xicons-imgui-intellij-s"))
            api(project(":xicons-imgui:xicons-imgui-intellij-t"))
            api(project(":xicons-imgui:xicons-imgui-intellij-u"))
            api(project(":xicons-imgui:xicons-imgui-intellij-v"))
            api(project(":xicons-imgui:xicons-imgui-intellij-w"))
            api(project(":xicons-imgui:xicons-imgui-intellij-x"))
            api(project(":xicons-imgui:xicons-imgui-intellij-y"))
        }
        jvmMain.dependencies {
            implementation(libs.imgui.kmp)
        }
    }
}
