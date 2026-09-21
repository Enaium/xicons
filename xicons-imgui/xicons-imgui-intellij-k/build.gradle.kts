import task.GenerateImguiTask

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("imgui-kmp")
    id("xicons-imgui")
    id("publish")
}

kotlin {
    sourceSets {
        commonMain {
            kotlin.srcDir("build/generated/commonMain/kotlin")
            dependencies {
                implementation(project(":xicons-imgui:xicons-imgui-core"))
                implementation(libs.imgui.kmp)
            }
        }
        jvmMain.dependencies {
            implementation(libs.imgui.kmp)
        }
    }
}

// Icons of the "k" group of the downloaded IntelliJ gallery (see
// syncIntellijIcons). Every group keeps the library directory name, so all of
// them generate into the same `cn.enaium.xicons.imgui.icons.intellij` package
// while no module has to compile the whole gallery.
tasks.named("generateImgui", GenerateImguiTask::class.java) {
    dependsOn(rootProject.tasks.named("syncIntellijIcons"))
    iconsDir.set(rootProject.layout.buildDirectory.dir("intellij-icons/k"))
    libsFilter.set("intellij")
    filterSizeVariants.set(false)
}
