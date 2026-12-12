import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

// Datos de la firma: se leen de keystore.properties para no escribirlos en este archivo
val firma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "cl.duoc.gestionsolicitudes"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.gestionsolicitudes"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "3.0"

        // Ejecuta las pruebas de interfaz de src/androidTest en el emulador
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // URLs base. 10.0.2.2 = "localhost" del computador visto desde el EMULADOR.
        // En un teléfono físico se reemplaza por la IP del PC (ej: http://192.168.1.15:8081/)
        buildConfigField("String", "URL_MS_USUARIOS", "\"http://10.0.2.2:8081/\"")
        buildConfigField("String", "URL_MS_SOLICITUDES", "\"http://10.0.2.2:8082/\"")
        buildConfigField("String", "URL_API_EXTERNA", "\"https://mindicador.cl/\"")
    }

    signingConfigs {
        if (firma.containsKey("storeFile")) {
            create("release") {
                storeFile = rootProject.file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true   // registra qué líneas ejecutan las pruebas unitarias
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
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
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.runtime.livedata)
    debugImplementation(libs.androidx.ui.tooling)

    // Navegación
    implementation(libs.androidx.navigation.compose)

    // Retrofit: microservicios propios + API externa
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)

    // Almacenamiento local
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    // Cámara y QR
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.zxing.core)

    // Imágenes
    implementation(libs.coil.compose)

    // Pruebas unitarias (carpeta src/test)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)

    // Pruebas de interfaz con Compose (carpeta src/androidTest, necesitan el emulador)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.test.manifest)
}

// Cobertura de la LÓGICA (ViewModels, repositorios y validaciones), sin contar las pantallas:
//   ./gradlew coberturaLogica  ->  app/build/reports/jacoco/coberturaLogica/html/index.html
tasks.register<JacocoReport>("coberturaLogica") {
    group = "verification"
    description = "Ejecuta las pruebas unitarias y mide la cobertura de la lógica"
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
            include("**/viewmodel/**", "**/data/repository/**", "**/utils/Validador*")
            exclude("**/AppViewModelFactory*")   // solo arma dependencias de Android
        }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
    )
    reports {
        html.required.set(true)
        csv.required.set(true)
    }
}
