plugins {
    id("dev.tamboui.java-library")
}

description = "miniterm backend for TamboUI TUI library"

dependencies {
    api(projects.tambouiCore)
    implementation(libs.miniterm)
}
