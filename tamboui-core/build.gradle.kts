plugins {
    id("dev.tamboui.java-library")
    `java-test-fixtures`
}

description = "Core types and abstractions for TamboUI TUI library"

tasks.named<org.gradle.jvm.tasks.Jar>("jar") {
    manifest {
        attributes("Main-Class" to "dev.tamboui.Main")
    }
}

dependencies {
    testFixturesApi(libs.assertj.core)

    compileOnly(libs.jfr.polyfill)
}

val vteTestClass = "**/VteRenderingTest.class"
tasks.test {
    exclude(vteTestClass)
}
val testVte by tasks.registering(Test::class) {
    description = "Tests rendering with VTE cursor widths."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    include(vteTestClass)
    environment("VTE_VERSION", "8401")
    environment.remove("TMUX")
    environment.remove("STY")
}
tasks.check {
    dependsOn(testVte)
}
