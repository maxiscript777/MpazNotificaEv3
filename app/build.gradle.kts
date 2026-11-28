import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val archivoKeystore = rootProject.file("keystore.properties")
val propiedadesKeystore = Properties().apply {
    if (archivoKeystore.exists()) archivoKeystore.inputStream().use { load(it) }
}

fun propiedadDeFirma(nombre: String): String? =
    propiedadesKeystore.getProperty(nombre)?.takeIf { it.isNotBlank() }
        ?: (project.findProperty(nombre) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(nombre)?.takeIf { it.isNotBlank() }

val firmaArchivo = propiedadDeFirma("MPAZ_STORE_FILE")
val firmaClaveAlmacen = propiedadDeFirma("MPAZ_STORE_PASSWORD")
val firmaAlias = propiedadDeFirma("MPAZ_KEY_ALIAS")
val firmaClaveAlias = propiedadDeFirma("MPAZ_KEY_PASSWORD")
val firmaCompleta = listOf(firmaArchivo, firmaClaveAlmacen, firmaAlias, firmaClaveAlias).all { it != null }

android {
    namespace = "com.mpaznotifica.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mpaznotifica.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (firmaCompleta) {
            create("release") {
                storeFile = file(firmaArchivo!!)
                storePassword = firmaClaveAlmacen!!
                keyAlias = firmaAlias!!
                keyPassword = firmaClaveAlias!!
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (firmaCompleta) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.kotest.assertions.core)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.reflect)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
