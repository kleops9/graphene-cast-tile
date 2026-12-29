plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

// CastMirror's tests are a plain main() without JUnit, so they run through JavaExec.
tasks.named<Test>("test") { enabled = false }

val coreTest = tasks.register<JavaExec>("coreTest") {
    group = "verification"
    description = "Runs the streaming protocol's tests."
    mainClass.set("app.castmirror.core.TestMainKt")
    classpath = sourceSets["test"].runtimeClasspath
}

tasks.named("check") { dependsOn(coreTest) }
