import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Single source of truth for the app version: the top-level VERSION file
// (repo root). versionName is read verbatim ("x.y.z") and versionCode is
// DERIVED deterministically:
//   major*1_000_000 + minor*10_000 + patch*100 + (rcN pour une pré-version, 99 pour une stable)
// Une pré-version -rcN a donc un code STRICTEMENT inférieur à la stable du même numéro (avant, les deux avaient le même
// code : Android ne distinguait plus la RC de la stable). Exemples : 1.3.76-rc1 → 1037601, 1.3.76 → 1037699.
// Tous ces codes sont > 10375 (ancien schéma major*10000 + minor*100 + patch, dernière version publiée : 1.3.75).
// Le numéro de RC vient de -PrcNumber=N, sinon de la variable RC_NUMBER, sinon de l'étiquette GITHUB_REF_NAME
// (« v1.3.76-rc1 ») quand elle correspond à VERSION. Même formule que UpdateVersions.androidVersionCode (testée).
val versionFile = rootProject.file("../VERSION")
val appVersionName: String = versionFile.readText().trim()
val appRcNumber: Int? = run {
    val explicit = (project.findProperty("rcNumber") as String?)?.trim()?.takeIf { it.isNotEmpty() }
        ?: System.getenv("RC_NUMBER")?.trim()?.takeIf { it.isNotEmpty() }
    val fromTag = System.getenv("GITHUB_REF_NAME")?.let { Regex("""^v?(\d+\.\d+\.\d+)-rc(\d+)$""").matchEntire(it.trim()) }
        ?.takeIf { it.groupValues[1] == appVersionName }?.groupValues?.get(2)
    (explicit ?: fromTag)?.toInt()
}
val appVersionCode: Int = run {
    val parts = appVersionName.split(".").map { it.trim().toInt() }
    require(parts.size >= 3) { "VERSION must be x.y.z, got '$appVersionName'" }
    val rc = appRcNumber?.also { require(it in 1..98) { "RC number must be 1..98, got $it" } }
    parts[0] * 1_000_000 + parts[1] * 10_000 + parts[2] * 100 + (rc ?: 99)
}

val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

// Clé de signature des releases (créée le 11/11/2026 sur le Mac de développement, copie dans les secrets GitHub
// ULTRA2_*) : rangée dans ~/.config/ultra-tv/signing (ultra.keystore, ultra.lineage, signing.properties). Présente,
// elle signe aussi les builds debug : un APK construit sur ce poste s'installe par-dessus la version publiée, sans
// désinstaller ni perdre les données. Absente (autre machine, CI sans secrets) : clé debug locale, comme avant.
val sharedSigningDir: File = file(System.getenv("ULTRA_SIGNING_DIR") ?: "${System.getProperty("user.home")}/.config/ultra-tv/signing")
val sharedSigning = Properties().apply {
    File(sharedSigningDir, "signing.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
val sharedKeystore: File? = File(sharedSigningDir, "ultra.keystore")
    .takeIf { it.isFile && !sharedSigning.getProperty("storePassword").isNullOrBlank() && !sharedSigning.getProperty("keyAlias").isNullOrBlank() }

// URL du Worker (configuration cloud + télémétrie). Ce n'est PAS un secret : le
// Worker authentifie chaque appareil par un jeton obtenu à l'appairage. Il n'existe
// donc plus de jeton de télémétrie embarqué dans l'APK. Surcharge au build :
//   -PULTRA_WORKER_URL=https://mon-worker.exemple.workers.dev   ou variable d'environnement.
// Les anciens ULTRA_LOG_URL sont acceptés en repli ; ULTRA_LOG_TOKEN est ignoré.
fun resolveBuildConfigValue(name: String, default: String): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty(name)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: default

val ultraWorkerUrl = resolveBuildConfigValue(
    "ULTRA_WORKER_URL",
    resolveBuildConfigValue("ULTRA_LOG_URL", "https://tv.weedy.dpdns.org"),
)

// Ancienne adresse du Worker (repli) : secret GitHub LEGACY_WORKER_HOST, jamais écrite dans le dépôt. Absente (build local,
// PR d'un fork) : hôte réservé « .invalid », qui ne répond jamais, donc aucun repli.
val legacyWorkerHost = resolveBuildConfigValue("LEGACY_WORKER_HOST", "legacy-worker.invalid").trim().lowercase()
    .also { require(Regex("[a-z0-9.-]+").matches(it)) { "LEGACY_WORKER_HOST doit être un nom d'hôte, sans https://" } }

// Édition : « standard » (app publique) ou « pro » (variante revendeur : -PULTRA_EDITION=pro).
val ultraEdition = resolveBuildConfigValue("ULTRA_EDITION", "standard")

android {
    namespace = "com.ultratv.tv.nativeapp"
    // 37.1 : exigé par Media3 1.11 et Compose 1.13 (BOM 2026.11, version mineure d'API 37.1). targetSdk inchangé : même
    // comportement à l'exécution.
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    // NDK installé par le workflow de publication : il sert à retirer les symboles de débogage des bibliothèques natives.
    ndkVersion = "27.1.12297006"

    defaultConfig {
        // Different applicationId during development so it can be installed
        // alongside the existing Capacitor build (com.ultratv.tv).
        applicationId = "com.ultratv.tv.nativeapp"
        // 25 : Fire OS 6 (Fire TV Stick 2e génération / Stick 4K 1re génération = Android 7.1, 32 bits). Plus bas, ces boîtiers
        // refusent l'APK (« problème lors de l'analyse du package »). java.time / Base64 / java.nio.file passent par le
        // désucrage de la bibliothèque standard (coreLibraryDesugaring) ; le reste est protégé par des tests de version.
        minSdk = 25
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
        vectorDrawables { useSupportLibrary = true }

        // URL par défaut du Worker — voir resolveBuildConfigValue() ci-dessus.
        buildConfigField("String", "WORKER_URL", "\"$ultraWorkerUrl\"")
        // Adresse de repli (ancienne, workers.dev) : utilisée automatiquement si le domaine principal est injoignable.
        buildConfigField("String", "LEGACY_WORKER_HOST", "\"$legacyWorkerHost\"")
        // Édition déclarée au tableau de bord du compte (en-tête X-Ultra-Edition) ; « pro » dans la variante revendeur.
        buildConfigField("String", "EDITION", "\"$ultraEdition\"")
        // Étiquette de publication (« v1.3.73-rc2 ») posée par le workflow de publication (GITHUB_REF_NAME) : distingue une
        // pré-version de la version stable du même numéro pour la mise à jour intégrée (canal Stable / Pré-version). Vide en local.
        buildConfigField("String", "RELEASE_TAG", "\"${System.getenv("GITHUB_REF_NAME")?.takeIf { it.matches(Regex("v[0-9][0-9A-Za-z.-]*")) } ?: ""}\"")
    }

    // Release signing — reads ULTRA_KEYSTORE / ULTRA_KEYSTORE_PASSWORD /
    // ULTRA_KEY_ALIAS / ULTRA_KEY_PASSWORD env vars (with ULTRA_LINEAGE for the
    // rotation lineage). Falls back to the debug keystore when env vars are
    // missing so a fresh checkout still produces an installable APK in CI / dev.
    // See SECURITY.md for the rotation procedure.
    //
    // AGP doesn't expose signingLineage in the DSL, so we hand-roll a
    // post-build task `signRelease` that re-signs the produced APK with
    // apksigner --lineage. The end result is an APK that carries the
    // proof-of-rotation signing block, allowing it to install over the
    // existing debug-key install without "INSTALL_FAILED_UPDATE_INCOMPATIBLE".
    signingConfigs {
        if (sharedKeystore != null) create("shared") {
            storeFile = sharedKeystore
            storePassword = sharedSigning.getProperty("storePassword")
            keyAlias = sharedSigning.getProperty("keyAlias")
            keyPassword = sharedSigning.getProperty("keyPassword")?.takeIf { it.isNotBlank() } ?: sharedSigning.getProperty("storePassword")
        }
        create("release") {
            val ksPath = System.getenv("ULTRA_KEYSTORE")
            if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("ULTRA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ULTRA_KEY_ALIAS")
                keyPassword = System.getenv("ULTRA_KEY_PASSWORD")
                // La rotation de clé (lineage) n'existe qu'en schéma v3 (Android 9 / API 28+), et apksigner refuse v1/v2
                // avec un lineage sans la clé privée du PLUS ANCIEN signataire (la clé de debug d'origine, perdue). Les APK
                // à lineage restent donc v3 seul : Android 7.x les rejette (« problème lors de l'analyse du package »).
                // Pour Android 7.x (Fire OS 6), resignRelease produit en plus un APK « android7 » signé v1+v2 sans lineage.
                enableV1Signing = false
                enableV2Signing = false
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
            if (sharedKeystore != null) signingConfig = signingConfigs.getByName("shared")
        }
        release {
            // R8 full-mode: shrinks resources + obfuscates code. ~18 MB → ~8 MB.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // AGP always signs the release output with the debug keystore.
            // The `resignRelease` Gradle task (further down) then re-signs
            // the produced APK with the proper upload key and embeds the
            // rotation lineage via apksigner. This roundabout works because
            // apksigner can't re-sign an APK that already has v3 signatures
            // from the new key with an added lineage — it needs the old
            // (debug) key as the starting point.
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".debug"
        }
    }

    // LibVLC pèse ~80 Mo toutes architectures confondues : en release on découpe par ABI
    // (Chromecast HD = armeabi-v7a 32 bits, la plupart des box et téléphones = arm64-v8a). Plus de x86 / x86_64 publiés
    // (émulateurs seulement : le build debug, universel, reste disponible pour eux).
    // Le debug reste un APK universel pour l'installation directe.
    splits {
        abi {
            isEnable = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
            reset()
            include("armeabi-v7a", "arm64-v8a")
            // APK universel en plus : c'est lui que cherche la mise à jour intégrée (UltraTV-debug.apk).
            isUniversalApk = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // src/main/kotlin et src/test/kotlin sont des dossiers source par défaut (Kotlin intégré d'AGP 9) : rien à déclarer.
    // Schémas exportés visibles de MigrationTestHelper (Robolectric lit les assets du build debug) ; absents du release.
    sourceSets["debug"].assets.directories.add("$projectDir/schemas")

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }

    // Lint Vital runs during assembleRelease and blocks on any "error" severity
    // issue. We're shipping a hobby APK with no Play track, and the errors it
    // raises are typically about resource configurations that don't affect
    // runtime — flip abortOnError off and only fail the build on actual code
    // issues (caught by the compiler).
    lint {
        abortOnError = false
        checkReleaseBuilds = false
        // Les langues communautaires (pl…) seront partielles : une clé absente retombe sur l'anglais, ce n'est pas une erreur.
        warning += "MissingTranslation"
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "META-INF/DEPENDENCIES",
            "META-INF/LICENSE*",
            "META-INF/NOTICE*",
        )
    }
}

// AGP 9 compile le Kotlin lui-même (Kotlin intégré) : plus de plugin org.jetbrains.kotlin.android,
// et kotlinOptions {} est remplacé par compilerOptions {}.
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        optIn.addAll(
            "androidx.tv.material3.ExperimentalTvMaterial3Api",
            "kotlinx.coroutines.ExperimentalCoroutinesApi",
        )
    }
}

// Export Room schemas so future version bumps can ship verified Migration
// objects (and so the schema history is tracked in VCS under app/schemas).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.compose.tv.foundation)
    implementation(libs.compose.tv.material)
    debugImplementation(libs.compose.ui.tooling)

    implementation("androidx.core:core-splashscreen:1.2.0")
    // Installe le Baseline Profile (src/main/baseline-prof.txt) au premier lancement : compilation AOT des chemins de démarrage.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    // SQLite 3.49 embarqué dans l'APK (même moteur, récent et rapide, sur toutes les box ; une box Android 8-9 tourne
    // sinon avec un SQLite de 2017). Branché sur Room via openHelperFactory : l'API SupportSQLite reste inchangée.
    implementation("com.github.requery:sqlite-android:3.49.0")
    // Télémétrie de fluidité (images saccadées par écran) : voir perf/PerfTelemetry.kt.
    implementation("androidx.metrics:metrics-performance:1.0.0")
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.navigation.compose)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.exoplayer.dash)
    implementation(libs.media3.ui)
    implementation(libs.media3.session)
    implementation(libs.media3.cast)
    implementation(libs.media3.datasource.rtmp)
    implementation(libs.media3.datasource.okhttp)
    implementation("androidx.documentfile:documentfile:1.1.0")
    // QR code du tableau de bord cloud, généré localement (aucun réseau).
    implementation("com.google.zxing:core:3.5.4")
    implementation(libs.mediarouter)
    implementation(libs.play.cast.framework)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.coil.compose)
    // Coil 3 : le réseau est un module à part ; il réutilise le client OkHttp partagé (DNS personnalisé, en-têtes).
    implementation(libs.coil.network.okhttp)
    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)
    implementation(libs.datastore.preferences)
    implementation(libs.work.runtime)
    implementation(libs.tvprovider)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)
    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)
    implementation(libs.room.paging)
    // Deuxième moteur de lecture (MPEG-TS difficiles, AC3/E-AC3/DTS, MKV exotiques) et décodeurs audio logiciels FFmpeg pour Media3.
    implementation(libs.libvlc)
    // Décodeur FFmpeg : version LGPL construite par tools/ffmpeg-lgpl/build.sh (workflow « FFmpeg LGPL ») si elle est
    // présente dans app/libs ; sinon le paquet Jellyfin, publié sous GPL-3.0.
    val ffmpegLgpl = file("libs/media3-decoder-ffmpeg-lgpl.aar")
    if (ffmpegLgpl.exists()) implementation(files(ffmpegLgpl)) else implementation(libs.media3.ffmpeg.decoder)

    implementation(libs.okhttp)
    // DNS personnalisé (Réglages › Lecture › DNS) : DNS-over-HTTPS, Apache-2.0 comme OkHttp.
    implementation(libs.okhttp.dnsoverhttps)
    // VPN WireGuard de l'appli (Réglages › Réseau › VPN) : tunnel limité à Ultra TV.
    implementation(libs.wireguard.tunnel)
    // Partages réseau NAS (SMB 2/3) : smbj, Apache-2.0 (dépendances : Bouncy Castle — licence MIT, SLF4J — MIT, mbassador — MIT, asn-one — Apache-2.0).
    implementation(libs.smbj)

    // Tests — runs on the local JVM with Robolectric for Android types we
    // can't easily strip out (android.util.Base64).
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    // Migrations Room : MigrationTestHelper lit les schémas exportés (app/schemas) exposés comme assets de test.
    testImplementation("androidx.room:room-testing:2.8.5")
    testImplementation("androidx.test.ext:junit:1.1.5")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("org.json:json:20260814")
    // Tests d'UI Compose exécutés sur la JVM via Robolectric (createComposeRule / createAndroidComposeRule).
    testImplementation(platform(libs.compose.bom))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("com.squareup.okhttp3:mockwebserver:5.5.1")
}

// Tas des tests : 2 Go par défaut (à 512 Mo, défaut de Gradle, la suite complète finit en OutOfMemoryError sous JDK 17,
// celui de la CI) ; JVM de test renouvelée tous les 800 tests, filet contre les fuites cumulées de Robolectric.
// Appareil faible simulé pour le banc du guide : `-PtestHeap=192m` (remplace le tas par défaut) et `-PtestCpus=2`
// (cœurs visibles de la JVM).
tasks.withType<Test>().configureEach {
    maxHeapSize = (findProperty("testHeap") as String?) ?: "2g"
    forkEvery = 800
    (findProperty("testCpus") as String?)?.let { jvmArgs("-XX:ActiveProcessorCount=$it") }
}

/**
 * Post-process release APK with apksigner --lineage so it installs in place
 * over the existing debug-signed release. Only runs when the env vars are
 * set; otherwise it's a no-op (CI / dev keep using the debug fallback).
 */
tasks.register("resignRelease") {
    dependsOn("assembleRelease")
    // The doLast block holds script-object references (file(), env lookups)
    // that Gradle's configuration cache can't serialize — opt out explicitly.
    notCompatibleWithConfigurationCache("hand-rolled apksigner exec")
    doLast {
        // CI : variables ULTRA_* ; poste de développement : clé partagée de ~/.config/ultra-tv/signing.
        val ks = System.getenv("ULTRA_KEYSTORE")?.takeIf { it.isNotBlank() } ?: sharedKeystore?.path ?: return@doLast
        val ksPwd = System.getenv("ULTRA_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() } ?: sharedSigning.getProperty("storePassword") ?: return@doLast
        val alias = System.getenv("ULTRA_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: sharedSigning.getProperty("keyAlias") ?: return@doLast
        val keyPwd = System.getenv("ULTRA_KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: sharedSigning.getProperty("keyPassword")?.takeIf { it.isNotBlank() } ?: ksPwd
        val lineage = System.getenv("ULTRA_LINEAGE")?.takeIf { it.isNotBlank() }
            ?: File(sharedSigningDir, "ultra.lineage").takeIf { it.isFile }?.path ?: return@doLast

        // Avec les splits ABI, AGP produit un APK par processeur + l'universel
        // (app-<abi>-release.apk, app-universal-release.apk) : on les re-signe TOUS.
        // Aucun APK trouvé = échec franc, sinon la release part signée avec la clé
        // de debug jetable du runner et la mise à jour échoue (« conflit de package »).
        val apks = file("build/outputs/apk/release").listFiles { f -> f.name.endsWith("-release.apk") }
            ?.sortedBy { it.name }.orEmpty()
        check(apks.isNotEmpty()) { "[resignRelease] aucun APK release dans build/outputs/apk/release" }
        // Locate apksigner — prefer the build-tools that match compileSdk.
        val sdkRoot = System.getenv("ANDROID_HOME")
            ?: System.getenv("ANDROID_SDK_ROOT")
            ?: "${System.getProperty("user.home")}/Library/Android/sdk"
        val buildTools = file("$sdkRoot/build-tools").listFiles()
            ?.sortedByDescending { it.name }
            ?.firstOrNull { File(it, "apksigner").canExecute() }
            ?: error("[resignRelease] apksigner not found under $sdkRoot/build-tools")
        val apksigner = "${buildTools.absolutePath}/apksigner"

        for (apk in apks) {
            val proc = ProcessBuilder(
                apksigner, "sign",
                "--ks", ks,
                "--ks-key-alias", alias,
                "--ks-pass", "pass:$ksPwd",
                "--key-pass", "pass:$keyPwd",
                "--lineage", lineage,
                "--rotation-min-sdk-version", "28",
                "--min-sdk-version", "28",
                "--v1-signing-enabled", "false",
                "--v2-signing-enabled", "false",
                "--v3-signing-enabled", "true",
                "--v4-signing-enabled", "true",
                apk.absolutePath,
            ).inheritIO().start()
            val code = proc.waitFor()
            check(code == 0) { "[resignRelease] apksigner exited with $code on ${apk.name}" }
            println("[resignRelease] APK re-signed with rotation lineage → $apk")
        }

        // Android 7.x / Fire OS 6 (API 25-27) ne lit que les signatures v1/v2 : APK 32 bits à part, signé de la clé actuelle
        // SANS lineage (aucun appareil de cette génération n'a jamais installé une ancienne clé : rien à faire pivoter).
        // Nom hors du motif « *-release.apk » : il n'est ni re-signé avec le lineage ni confondu avec l'APK 32 bits normal.
        // À ne PAS proposer aux Android 9+ déjà équipés (clé de debug d'origine) : l'installation par-dessus échouerait.
        val v7 = apks.firstOrNull { it.name.endsWith("-armeabi-v7a-release.apk") }
        if (v7 != null) {
            val legacy = File(v7.parentFile, "app-armeabi-v7a-android7.apk")
            v7.copyTo(legacy, overwrite = true)
            File(legacy.path + ".idsig").delete()
            val proc = ProcessBuilder(
                apksigner, "sign",
                "--ks", ks,
                "--ks-key-alias", alias,
                "--ks-pass", "pass:$ksPwd",
                "--key-pass", "pass:$keyPwd",
                "--min-sdk-version", "25",
                "--v1-signing-enabled", "true",
                "--v2-signing-enabled", "true",
                "--v3-signing-enabled", "false",
                "--v4-signing-enabled", "false",
                legacy.absolutePath,
            ).inheritIO().start()
            check(proc.waitFor() == 0) { "[resignRelease] apksigner a échoué sur ${legacy.name}" }
            println("[resignRelease] APK Android 7 (v1+v2, sans lineage) → $legacy")
        }
    }
}

// Versions publiées : bibliothèques natives compressées dans l'APK (téléchargement bien plus léger ; Android les
// décompresse à l'installation) et sans x86 / x86_64 (émulateurs seulement) — l'APK universel ne garde que l'ARM.
androidComponents {
    onVariants(selector().withBuildType("release")) { v ->
        v.packaging.jniLibs.useLegacyPackaging.set(true)
        v.packaging.jniLibs.excludes.addAll(listOf("lib/x86/**", "lib/x86_64/**"))
    }
}
