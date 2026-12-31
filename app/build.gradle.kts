import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

ksp {
    // Esquemas de Room versionados en git: base para escribir migraciones.
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Clave de firma: si existe `keystore.properties` en la raíz del proyecto (NO va a Git, ver .gitignore) se firman con ella
// tanto la versión release como la de desarrollo. Así ambas llevan la misma firma y una se puede instalar sobre la otra.
// Sin ese archivo, se usa la clave de depuración de Android Studio. Copia `keystore.properties.example` y rellénalo.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
val hasReleaseKey = keystoreProperties.getProperty("storeFile") != null

android {
    namespace = "com.trama.fynova"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.trama.fynova"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.1"

        testInstrumentationRunner = "com.trama.fynova.SilentTestRunner"
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("fynova") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // Instalación de demostración junto a la real (otro id de aplicación, datos aparte): ./gradlew installDebug -PdemoId
        if (project.hasProperty("demoId")) debug { applicationIdSuffix = ".demo" }
        if (hasReleaseKey) debug { signingConfig = signingConfigs.getByName("fynova") }
        release {
            if (hasReleaseKey) signingConfig = signingConfigs.getByName("fynova")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // Las instalaciones de desarrollo (y las de los tests) conceden los permisos en tiempo de ejecución,
    // para que el aviso de notificaciones del sistema no bloquee las pruebas automáticas.
    installation {
        installOptions += listOf("-g")
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.appcompat) // idioma por aplicación (AppCompatDelegate.setApplicationLocales)
    testImplementation(libs.junit)
    // En los tests de JVM org.json de Android es un esqueleto vacío: se usa la implementación real.
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}