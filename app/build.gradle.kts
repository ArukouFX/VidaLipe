import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// La clave de publicación nunca se sube al repositorio. Ver docs/publicar.md.
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

// Esquema de la base, para probar las migraciones de versiones futuras.
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

android {
    namespace = "io.github.arukoufx.vidalipe"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "io.github.arukoufx.vidalipe"
        minSdk = 26
        targetSdk = 36
        versionCode = 7
        versionName = "0.5.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // El Galaxy A12 usa Android de 32 bits en varias versiones: se incluyen las dos arquitecturas.
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
            // Solo para emuladores de PC: ./gradlew assembleDebug -Pemulador
            if (providers.gradleProperty("emulador").isPresent) abiFilters += "x86_64"
        }
    }

    signingConfigs {
        if (!signing.isEmpty) create("release") {
            storeFile = rootProject.file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        // Igual que release, pero firmada con la clave de pruebas. Sirve para medir fluidez en un teléfono.
        create("prueba") {
            initWith(getByName("release"))
            applicationIdSuffix = ".prueba"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    // APK de uso propio, con un plan y una lista ya cargados. Los archivos nunca se suben. Ver docs/probar.md.
    if (providers.gradleProperty("personal").isPresent) {
        val initial = rootProject.file("datos-privados/inicial")
        require(initial.resolve("plan.txt").exists() || initial.resolve("compras.txt").exists()) { "Falta plan.txt o compras.txt en $initial" }
        sourceSets.getByName("prueba").assets.directories.add(initial.path)
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        abortOnError = true
        warningsAsErrors = false
        error += listOf("MissingTranslation", "HardcodedText")
        // Las versiones se actualizan a propósito, no por un aviso del día.
        disable += listOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable", "OldTargetApi")
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "3g"
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                System.getProperty("robolectric.dependency.repo.url")?.let { url ->
                    it.systemProperty("robolectric.dependency.repo.url", url)
                }
            }
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.tesseract)
    ksp(libs.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.test.core)
    testImplementation(libs.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.test.ext.junit)
    androidTestImplementation(libs.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}
