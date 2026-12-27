import com.android.build.api.dsl.VariantDimension
import java.util.Properties

// Las credenciales del timbre se compilan en BuildConfig, asi que decidir en que
// build types entran es decidir que APK las lleva dentro. Un release publicado no
// puede llevarlas: el repo es publico.
fun VariantDimension.wiboxCredentials(
    account: String,
    password: String,
    clientId: String,
    unlockPassword: String,
    apiToken: String,
) {
    buildConfigField("String", "WIBOX_ACCOUNT", "\"$account\"")
    buildConfigField("String", "WIBOX_PASSWORD", "\"$password\"")
    buildConfigField("String", "WIBOX_CLIENT_ID", "\"$clientId\"")
    buildConfigField("String", "WIBOX_UNLOCK_PASSWORD", "\"$unlockPassword\"")
    buildConfigField("String", "WIBOX_API_TOKEN", "\"$apiToken\"")
}

fun VariantDimension.emptyCredentials() = wiboxCredentials("", "", "", "", "")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Credenciales locales del timbre: nunca en el repo. Se leen de local.properties
// (ignorado por git) o de variables de entorno, y si faltan quedan vacias.
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun localOrEnv(property: String, env: String): String =
    localProps.getProperty(property) ?: System.getenv(env) ?: ""

// Clave de firma de release: fuera del repo, en keystore.properties (ignorado por
// git). Sin ella el build sale sin firmar y Android no lo instala, asi que la
// release solo se configura cuando el fichero existe.
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val hasReleaseKey = keystoreProps.getProperty("storeFile")?.let { file(it).exists() } == true

// Un build privado lleva las credenciales dentro; hay que pedirlo a mano con
// -Pwibox.privateRelease=true y ese APK NO se publica.
val wiboxPrivateRelease = (findProperty("wibox.privateRelease") as String?).toBoolean()

val wiboxAccount = localOrEnv("wibox.account", "WIBOX_ACCOUNT")
val wiboxPassword = localOrEnv("wibox.password", "WIBOX_PASSWORD")
val wiboxClientId = localOrEnv("wibox.clientId", "WIBOX_CLIENT_ID")
val wiboxUnlockPassword = localOrEnv("wibox.unlockPassword", "WIBOX_UNLOCK_PASSWORD")
val wiboxApiToken = localOrEnv("wibox.apiToken", "WIBOX_API_TOKEN")
val wiboxApiPort = localOrEnv("wibox.apiPort", "WIBOX_API_PORT").ifEmpty { "8087" }

fun VariantDimension.localCredentials() = wiboxCredentials(
    account = wiboxAccount,
    password = wiboxPassword,
    clientId = wiboxClientId,
    unlockPassword = wiboxUnlockPassword,
    apiToken = wiboxApiToken,
)

// Un APK con las credenciales dentro no puede llamarse igual que uno publicable.
if (wiboxPrivateRelease) base.archivesName = "wibox-private"

android {
    namespace = "dev.nacho.wibox"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.nacho.wibox"
        minSdk = 26
        targetSdk = 37
        versionCode = 7
        versionName = "0.4.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Las credenciales van vacias por defecto y solo se rellenan en los build
        // types que las necesitan, para que un release no las lleve dentro.
        // El puerto no es un secreto.
        emptyCredentials()
        buildConfigField("int", "WIBOX_API_PORT", wiboxApiPort)
    }

    // AGP mete en el bloque de firma del APK la lista de dependencias cifrada con una
    // clave de Google Play. Solo Play puede leerla y esta app se instala siempre desde
    // el APK de las releases, asi que ahi no pinta nada y ademas impide que nadie pueda
    // reproducir este build.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Las credenciales existen para las sondas locales, que es trabajo de
            // depuracion, asi que viven aqui.
            localCredentials()
        }
        release {
            // Un build privado se nombra distinto a proposito: el aviso por consola
            // se pierde en cuanto Gradle reutiliza la cache de configuracion, el
            // nombre del fichero no.
            if (wiboxPrivateRelease) localCredentials()
            if (hasReleaseKey) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:cloud"))
    implementation(project(":external-api"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.zxing.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit:2.4.21")
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
