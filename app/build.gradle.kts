import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

fun normalizarBaseUrl(url: String): String {
    val limpia = url.trim()
    return if (limpia.endsWith("/")) limpia else "$limpia/"
}

val backendUsuariosUrl = normalizarBaseUrl(
    providers.gradleProperty("MULTITIENDA_USUARIOS_URL").orNull
        ?.takeIf { it.isNotBlank() }
        ?: providers.environmentVariable("MULTITIENDA_USUARIOS_URL").orNull
            ?.takeIf { it.isNotBlank() }
        ?: "https://multitienda-usuarios.onrender.com/"
)

val backendProductosUrl = normalizarBaseUrl(
    providers.gradleProperty("MULTITIENDA_PRODUCTOS_URL").orNull
        ?.takeIf { it.isNotBlank() }
        ?: providers.environmentVariable("MULTITIENDA_PRODUCTOS_URL").orNull
            ?.takeIf { it.isNotBlank() }
        ?: "https://multitienda-productos.onrender.com/"
)

val backendMovimientosUrl = normalizarBaseUrl(
    providers.gradleProperty("MULTITIENDA_MOVIMIENTOS_URL").orNull
        ?.takeIf { it.isNotBlank() }
        ?: providers.environmentVariable("MULTITIENDA_MOVIMIENTOS_URL").orNull
            ?.takeIf { it.isNotBlank() }
        ?: "https://multitienda-movimientos.onrender.com/"
)

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

android {
    namespace = "com.example.multitienda"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.multitienda"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "BACKEND_USUARIOS_URL", "\"$backendUsuariosUrl\"")
        buildConfigField("String", "BACKEND_PRODUCTOS_URL", "\"$backendProductosUrl\"")
        buildConfigField("String", "BACKEND_MOVIMIENTOS_URL", "\"$backendMovimientosUrl\"")
    }

    signingConfigs {
        create("release") {
            storeFile = file("keystore/multitienda-release.jks")
            storePassword = project.findProperty("RELEASE_STORE_PASSWORD") as String? ?: "bexai2026"
            keyAlias = project.findProperty("RELEASE_KEY_ALIAS") as String? ?: "multitienda-release"
            keyPassword = project.findProperty("RELEASE_KEY_PASSWORD") as String? ?: "bexai2026"
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            // La optimización experimental de R8 con packageScope provocaba un cierre
            // inmediato del APK release al iniciar, incluso antes del splash. La EFT no
            // exige R8 y el APK sin esta optimización es estable; se deja desactivada.
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }
}

/**
 * Reporte de cobertura enfocado en la lógica evaluada por la rúbrica:
 * ViewModel, Repository, perfiles polimórficos, modelo de formulario y
 * proveedor de moneda. Se excluyen clases generadas y toda la capa UI.
 */
tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/jacocoTestReport/html"))
    }

    val exclusiones = listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*Test*.*",
        "**/*ComposableSingletons*.*"
    )

    val clasesLogica = fileTree(
        "${layout.buildDirectory.get()}/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"
    ) {
        exclude(exclusiones)
        include(
            "com/example/multitienda/viewmodel/**",
            "com/example/multitienda/data/repository/**",
            "com/example/multitienda/data/remote/CurrencyExchangeProvider.class",
            "com/example/multitienda/modelo/Perfil*.class",
            "com/example/multitienda/modelo/ProductoFormModel.class"
        )
    }

    classDirectories.setFrom(clasesLogica)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree("${layout.buildDirectory.get()}/outputs/unit_test_code_coverage/debugUnitTest") {
            include("testDebugUnitTest.exec")
        }
    )
}

/**
 * Hace fallar la build si la lógica evaluada baja del 80% de instrucciones o
 * líneas cubiertas, tal como exige la rúbrica IE 3.2.1.
 */
tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    dependsOn("jacocoTestReport")

    val exclusiones = listOf(
        "**/R.class",
        "**/R$*.class",
        "**/BuildConfig.*",
        "**/Manifest*.*",
        "**/*Test*.*",
        "**/*ComposableSingletons*.*"
    )

    val clasesLogica = fileTree(
        "${layout.buildDirectory.get()}/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"
    ) {
        exclude(exclusiones)
        include(
            "com/example/multitienda/viewmodel/**",
            "com/example/multitienda/data/repository/**",
            "com/example/multitienda/data/remote/CurrencyExchangeProvider.class",
            "com/example/multitienda/modelo/Perfil*.class",
            "com/example/multitienda/modelo/ProductoFormModel.class"
        )
    }

    classDirectories.setFrom(clasesLogica)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree("${layout.buildDirectory.get()}/outputs/unit_test_code_coverage/debugUnitTest") {
            include("testDebugUnitTest.exec")
        }
    )

    violationRules {
        rule {
            limit {
                counter = "INSTRUCTION"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room3.common)
    implementation(libs.androidx.room3.runtime)
    ksp(libs.androidx.room3.compiler)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}