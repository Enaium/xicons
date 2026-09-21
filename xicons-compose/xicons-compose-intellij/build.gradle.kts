plugins {
    id("compose-gen")
    id("publish")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The IntelliJ gallery is generated per group (see syncIntellijIcons) so
            // that no single module has to compile 20k+ icons. This module
            // re-exports every group, so consumers keep one dependency and one
            // package: cn.enaium.xicons.compose.icons.intellij.
            api(project(":xicons-compose:xicons-compose-intellij-a"))
            api(project(":xicons-compose:xicons-compose-intellij-b"))
            api(project(":xicons-compose:xicons-compose-intellij-c"))
            api(project(":xicons-compose:xicons-compose-intellij-d"))
            api(project(":xicons-compose:xicons-compose-intellij-e"))
            api(project(":xicons-compose:xicons-compose-intellij-f"))
            api(project(":xicons-compose:xicons-compose-intellij-g"))
            api(project(":xicons-compose:xicons-compose-intellij-h"))
            api(project(":xicons-compose:xicons-compose-intellij-i"))
            api(project(":xicons-compose:xicons-compose-intellij-j"))
            api(project(":xicons-compose:xicons-compose-intellij-k"))
            api(project(":xicons-compose:xicons-compose-intellij-l"))
            api(project(":xicons-compose:xicons-compose-intellij-m"))
            api(project(":xicons-compose:xicons-compose-intellij-n"))
            api(project(":xicons-compose:xicons-compose-intellij-o"))
            api(project(":xicons-compose:xicons-compose-intellij-p"))
            api(project(":xicons-compose:xicons-compose-intellij-q"))
            api(project(":xicons-compose:xicons-compose-intellij-r"))
            api(project(":xicons-compose:xicons-compose-intellij-s"))
            api(project(":xicons-compose:xicons-compose-intellij-t"))
            api(project(":xicons-compose:xicons-compose-intellij-u"))
            api(project(":xicons-compose:xicons-compose-intellij-v"))
            api(project(":xicons-compose:xicons-compose-intellij-w"))
            api(project(":xicons-compose:xicons-compose-intellij-x"))
            api(project(":xicons-compose:xicons-compose-intellij-y"))
        }
    }
}
