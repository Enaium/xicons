plugins {
    `kotlin-dsl`
}

repositories {
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    implementation(libs.javapoet)
    implementation(libs.kotlinpoet)
    implementation(libs.gson)
}

gradlePlugin {
    plugins {
        create("xicons-swing") {
            id = "xicons-swing"
            implementationClass = "XIconsSwingPlugin"
        }
        create("xicons-jfx") {
            id = "xicons-jfx"
            implementationClass = "XIconsJfxPlugin"
        }
        create("xicons-compose") {
            id = "xicons-compose"
            implementationClass = "XIconsComposePlugin"
        }
        create("xicons-imgui") {
            id = "xicons-imgui"
            implementationClass = "XIconsImguiPlugin"
        }
        create("xicons-intellij") {
            id = "xicons-intellij"
            implementationClass = "XIconsIntellijPlugin"
        }
    }
}