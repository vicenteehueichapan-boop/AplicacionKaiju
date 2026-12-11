import java.io.FileInputStream
import java.net.URI
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Guía 13: las credenciales de firma se leen de android/keystore.properties, que Git ignora.
// Si el archivo no existe, el proyecto compila igual y el release sale sin firmar (app-release-unsigned.apk).
val keystoreProps = Properties()
val keystoreFile = rootProject.file("keystore.properties")
if (keystoreFile.exists()) FileInputStream(keystoreFile).use(keystoreProps::load)

val backendUrl = providers.gradleProperty("kaijuBackendUrl")
    .orElse("http://127.0.0.1:3000/api/v1/kaiju/").get()
val backendUri = URI(backendUrl)
val entregaEA3 = providers.gradleProperty("kaijuEntrega").map { it.toBooleanStrict() }.orElse(false)
require(
    backendUri.host != null && backendUri.rawUserInfo == null &&
        backendUri.rawQuery == null && backendUri.rawFragment == null &&
        backendUri.rawPath == "/api/v1/kaiju/" &&
        (backendUri.scheme == "https" ||
            (backendUri.scheme == "http" && backendUri.host == "127.0.0.1"))
) { "kaijuBackendUrl debe usar HTTPS o el loopback del dispositivo y terminar en /api/v1/kaiju/." }

android {
    namespace = "cl.academico.kaiju"
    compileSdk = 36
    defaultConfig {
        applicationId = "cl.academico.kaiju"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "0.3.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "KAIJU_BACKEND_URL", "\"$backendUrl\"")
        manifestPlaceholders["kaijuLabel"] = "Kaiju"
    }
    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        debug {
            enableUnitTestCoverage = true
            applicationIdSuffix = ".debug"
            manifestPlaceholders["kaijuLabel"] = "Kaiju (debug)"
        }
        release {
            if (entregaEA3.get()) {
                applicationIdSuffix = ".ea3"
                manifestPlaceholders["kaijuLabel"] = "Kaiju EA3"
            }
            signingConfig = signingConfigs.getByName("release")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets {
        getByName("test").kotlin.directories.add("src/testFixtures/java")
        getByName("androidTest").kotlin.directories.add("src/testFixtures/java")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
// Esquema versionado de la base de datos: permite revisar y migrar cambios futuros.
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.02.01")
    val room = "2.8.5"
    implementation(bom)
    implementation("androidx.activity:activity-compose:1.12.4")
    // Notificaciones y verificación de permisos (misma versión que ya resolvía activity-compose).
    implementation("androidx.core:core:1.16.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.navigation:navigation-compose:2.9.7")
    // RF-10 / RD-03: productos e historial se guardan en el teléfono.
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")
    // Guía 12: consumo de API REST con Retrofit y conversión de JSON con Gson.
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    // Recurso nativo: lector de códigos de Google Play services, sin permiso de cámara (Guía 11 sección 6).
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation(bom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
