plugins {
    id("dev.tamboui.demo-project")
}

description = "Demonstrates toolkit mouse routing: left, middle, and right button presses"

demo {
    displayName = "Mouse Demo"
    tags = setOf("mouse", "input", "toolkit")
}

dependencies {
    implementation(projects.tambouiToolkit)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.bundles.testing)
    testImplementation(testFixtures(projects.tambouiCore))
}

application {
    mainClass = "dev.tamboui.demo.MouseDemo"
}
