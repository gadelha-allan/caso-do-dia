import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "br.gadelha.casododia"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.gadelha.casododia"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    sourceSets {
        getByName("main") {
            // .db gerados pelo :casegen
            assets.srcDir(rootDir.resolve("casegen/build/assets-gerados"))
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

tasks.named("preBuild") {
    dependsOn(":casegen:gerarCasos")
}

// O Robolectric baixaria o runtime do Android em cada teste, direto do Maven Central, e leva 429.
// Assim o Gradle baixa uma vez (com cache) e os testes rodam offline.
// uma configuração por versão: numa só, o Gradle resolveria o conflito e ficaria só com a mais nova
val robolectricAndroid14: Configuration by configurations.creating { isTransitive = false }
val robolectricAndroid15: Configuration by configurations.creating { isTransitive = false }
val pastaRobolectric = layout.buildDirectory.dir("robolectric-runtime")

val copiarRuntimeRobolectric by tasks.registering(Copy::class) {
    from(robolectricAndroid14, robolectricAndroid15)
    into(pastaRobolectric)
}

tasks.withType<Test>().configureEach {
    dependsOn(copiarRuntimeRobolectric)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", pastaRobolectric.get().asFile.absolutePath)
}

ktlint {
    version.set(libs.versions.ktlint.get())
    android.set(true)
    filter {
        exclude { it.file.path.contains("generated") }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.hilt.compiler)
    ksp(libs.room.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    robolectricAndroid14(libs.robolectric.android14)
    robolectricAndroid15(libs.robolectric.android15)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
