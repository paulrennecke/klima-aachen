import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "de.paulrennecke.klimaaachen"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "de.paulrennecke.klimaaachen"
        minSdk = 26
        targetSdk = 36
        versionCode = 16
        versionName = "1.3.3-mannheim.1"
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "ENABLE_IN_APP_UPDATER", "true")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "ENABLE_IN_APP_UPDATER", "false")
        }
        create("mannheim") {
            dimension = "distribution"
            applicationIdSuffix = ".mannheim"
            buildConfigField("boolean", "ENABLE_IN_APP_UPDATER", "false")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

base {
    archivesName.set("klima-aachen")
}

abstract class CopyChangelogAssetTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val changelogFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copyChangelog() {
        val outDir = outputDir.get().asFile
        outDir.mkdirs()
        val src = changelogFile.get().asFile
        if (src.exists()) {
            src.copyTo(File(outDir, "CHANGELOG.md"), overwrite = true)
        }
    }
}

val copyChangelogAssetTask = tasks.register<CopyChangelogAssetTask>("copyChangelogAsset") {
    changelogFile.set(rootProject.layout.projectDirectory.file("CHANGELOG.md"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(
            copyChangelogAssetTask,
            CopyChangelogAssetTask::outputDir
        )
    }
}

// Produce stable artifact filenames for GitHub Releases (klima-aachen.apk) and Google Play (klima-aachen-play.aab)
tasks.matching { it.name == "assembleGithubRelease" }.configureEach {
    doLast {
        val releaseDir = layout.buildDirectory.dir("outputs/apk/github/release").get().asFile
        val builtApk = File(releaseDir, "klima-aachen-github-release.apk")
        val stableApk = File(releaseDir, "klima-aachen.apk")
        if (builtApk.exists()) {
            builtApk.copyTo(stableApk, overwrite = true)
            val legacyDir = layout.buildDirectory.dir("outputs/apk/release").get().asFile
            legacyDir.mkdirs()
            builtApk.copyTo(File(legacyDir, "klima-aachen.apk"), overwrite = true)
        }
    }
}

tasks.matching { it.name == "bundlePlayRelease" }.configureEach {
    doLast {
        val bundleDir = layout.buildDirectory.dir("outputs/bundle/playRelease").get().asFile
        val builtAab = File(bundleDir, "klima-aachen-play-release.aab")
        val stableAab = File(bundleDir, "klima-aachen-play.aab")
        if (builtAab.exists()) {
            builtAab.copyTo(stableAab, overwrite = true)
        }
    }
}

dependencies {
    implementation("androidx.glance:glance-appwidget:1.2.0")
    implementation("androidx.glance:glance-material3:1.2.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("androidx.activity:activity-ktx:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.fragment:fragment:1.8.5")
    
    // Play Services Location (much more reliable GPS)
    implementation("com.google.android.gms:play-services-location:21.0.1")
    
    // Compose
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    
    // Map (osmdroid)
    implementation("org.osmdroid:osmdroid-android:6.1.20")
}
