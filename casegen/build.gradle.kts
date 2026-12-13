import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

ktlint {
    version.set(libs.versions.ktlint.get())
}

application {
    mainClass.set("br.gadelha.casododia.casegen.MainKt")
}

dependencies {
    implementation(libs.sqlite.jdbc)
    testImplementation(libs.junit)
}

/** Pasta que o app usa como assets gerados: contém a subpasta casos com um .db por caso. */
val assetsGerados = layout.buildDirectory.dir("assets-gerados")

val gerarCasos by tasks.registering(JavaExec::class) {
    group = "casos"
    description = "Gera os bancos SQLite dos casos e confere que cada solução é única."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set(application.mainClass)
    inputs.files(sourceSets.main.get().runtimeClasspath)
    outputs.dir(assetsGerados)
    doFirst { assetsGerados.get().asFile.deleteRecursively() }
    argumentProviders.add(CommandLineArgumentProvider { listOf(assetsGerados.get().dir("casos").asFile.absolutePath) })
}
