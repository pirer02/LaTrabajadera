import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

// Firma de la versión para Google Play. keystore.properties no se sube a git
// (hay un ejemplo en keystore.properties.example). Sin él, la versión de publicación sale sin firmar.
val firma = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

// Anuncios de AdMob. Los de verdad van en monetizacion.properties, que no se sube a git (hay un
// ejemplo en monetizacion.properties.example). Mientras se prueba la app se usan siempre los de
// prueba de Google: pulsar anuncios reales en tu propio teléfono puede hacer que cierren la cuenta.
val monetizacion = Properties().apply {
    rootProject.file("monetizacion.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val admobPruebaApp = "ca-app-pub-3940256099942544~3347511713"
val admobPruebaBanner = "ca-app-pub-3940256099942544/9214589741"
val admobPruebaPantalla = "ca-app-pub-3940256099942544/1033173712"
val admobPruebaNativo = "ca-app-pub-3940256099942544/2247696110"
val admobPruebaVideo = "ca-app-pub-3940256099942544/5224354917"
val admobApp = monetizacion.getProperty("admob.appId", "").trim()
val admobBanner = monetizacion.getProperty("admob.banner", "").trim()
val admobPantalla = monetizacion.getProperty("admob.pantallaCompleta", "").trim()
val admobNativo = monetizacion.getProperty("admob.lista", "").trim()
val admobVideo = monetizacion.getProperty("admob.video", "").trim()
val admobReales = listOf(admobApp, admobBanner, admobPantalla, admobNativo, admobVideo)

// El identificador de la app en Google Play. No puede empezar por com.example, y Firebase tiene que
// conocerlo: hasta que google-services.json no lo traiga, se sigue usando el antiguo para que la app
// compile y se pueda probar como siempre.
val idPublicacion = "com.latrabajadera.app"
val idAntiguo = "com.example.trabajadera"
val firebaseConIdNuevo = file("google-services.json").let { f ->
    f.exists() && f.readText().replace(" ", "").contains("\"package_name\":\"$idPublicacion\"")
}
val publicando = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
if (publicando) {
    require(firebaseConIdNuevo) {
        "Para publicar falta dar de alta $idPublicacion en Firebase y poner su google-services.json en app/ (ver la guía)"
    }
    require(admobReales.all {
                it.startsWith("ca-app-pub-") && !it.startsWith("ca-app-pub-3940256099942544")
            }) {
        "Para publicar faltan los identificadores de AdMob en monetizacion.properties (ver la guía)"
    }
}

android {
    namespace = "com.example.trabajadera"
    compileSdk = 36

    defaultConfig {
        applicationId = if (firebaseConIdNuevo) idPublicacion else idAntiguo
        minSdk = 24 // Android 7.0: lo mínimo que pide la librería de anuncios
        targetSdk = 36
        versionCode = 3
        versionName = "2.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["admobAppId"] = admobPruebaApp
        buildConfigField("String", "ANUNCIO_BANNER", "\"$admobPruebaBanner\"")
        buildConfigField("String", "ANUNCIO_PANTALLA", "\"$admobPruebaPantalla\"")
        buildConfigField("String", "ANUNCIO_NATIVO", "\"$admobPruebaNativo\"")
        buildConfigField("String", "ANUNCIO_VIDEO", "\"$admobPruebaVideo\"")
    }

    signingConfigs {
        if (!firma.getProperty("storeFile").isNullOrBlank()) {
            create("publicacion") {
                storeFile = rootProject.file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("publicacion")
            if (admobReales.all { it.isNotEmpty() }) {
                manifestPlaceholders["admobAppId"] = admobApp
                buildConfigField("String", "ANUNCIO_BANNER", "\"$admobBanner\"")
                buildConfigField("String", "ANUNCIO_PANTALLA", "\"$admobPantalla\"")
                buildConfigField("String", "ANUNCIO_NATIVO", "\"$admobNativo\"")
                buildConfigField("String", "ANUNCIO_VIDEO", "\"$admobVideo\"")
            }
            // Reduce el tamaño y ofusca el código de la versión que se publica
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

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    testOptions {
        animationsDisabled = true
    }

    androidResources {
        // La app solo está en español: no hace falta cargar las demás traducciones de las librerías
        localeFilters += "es"
    }

    bundle {
        // Google Play enviaría solo el idioma de cada teléfono, y el español tiene que llegar a todos
        language {
            enableSplit = false
        }
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.fragment)
    implementation(libs.constraintlayout)
    implementation(libs.coordinatorlayout)
    implementation(libs.recyclerview)
    implementation(libs.splashscreen)
    implementation(libs.biometric)

    // Firebase (el BOM decide las versiones)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)

    // Acceso con Google mediante Credential Manager
    implementation(libs.credentials)
    implementation(libs.credentials.play.services)
    implementation(libs.googleid)

    // Anuncios (AdMob), consentimiento de la UE (UMP) y suscripción Premium (Google Play Billing)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.billing)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
