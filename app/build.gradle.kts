import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension
import java.io.File
import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.xilinjia.krdb")
    id("kotlin-parcelize")
    kotlin("plugin.serialization")
}

composeCompiler {
    reportsDestination = layout.buildDirectory.dir("compose_compiler")
//    stabilityConfigurationFile = rootProject.layout.projectDirectory.file("stability_config.conf")
}

kotlin { jvmToolchain(21) }

val metaInfExcludes = listOf("DEPENDENCIES", "LICENSE", "NOTICE", "CHANGES", "README.md", "NOTICE.txt", "LICENSE.txt", "MANIFEST.MF").map { "/META-INF/$it" }

// ---- shiroikuma-kuchusen fork: signing + versioning -------------------------------------------
// Release signing reads a gitignored keystore.properties at the repo root (falling back to the
// upstream releaseStoreFile/... project properties when absent, e.g. on CI).
val keystorePropertiesFile: File = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

// Fork version. Upstream's own literals stay untouched in defaultConfig below; the name is
// "<upstream versionName>+<pin>+<BUILD_NUMBER padded to 3>", where the pin names the upstream commit
// `custom` is rebased on: "<committer date>.<HH-MM>.g<8-char sha>", in UTC. The version code is a
// plain number of ours (FORK_VERSION_CODE), one higher with every build and computed from nothing.
val buildNumber = project.property("BUILD_NUMBER").toString().toInt()
val forkVersionCode = project.property("FORK_VERSION_CODE").toString().toInt()
fun gitOut(vararg args: String): String = providers.exec {
    workingDir = rootDir
    environment("TZ", "UTC")
    commandLine(listOf("git") + args)
    isIgnoreExitValue = true
}.standardOutput.asText.get().trim()
val upstreamPin: String = run {
    val base = gitOut("merge-base", "HEAD", "main")
    if (base.length < 8) ""
    else gitOut("show", "-s", "--date=format-local:%Y-%m-%d.%H-%M", "--format=%cd", base) + ".g" + base.take(8)
}

configure<ApplicationExtension> {
    namespace = "ac.mdiq.podcini"

    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 26
        targetSdk = 37

        versionCode = 178
        versionName = "12.29.3"

        ndkVersion = "30.0.16248370"

        applicationId = project.property("APP_ID").toString()

        val apiKey = project.findProperty("podcastindexApiKey") as? String ?: ""
        val apiSecret = project.findProperty("podcastindexApiSecret") as? String ?: ""
        if (apiKey.isNotEmpty()) {
            buildConfigField("String", "PODCASTINDEX_API_KEY", "\"$apiKey\"")
            buildConfigField("String", "PODCASTINDEX_API_SECRET", "\"$apiSecret\"")
        } else {
            buildConfigField("String", "PODCASTINDEX_API_KEY", "\"QT2RYHSUZ3UC9GDJ5MFY\"")
            buildConfigField("String", "PODCASTINDEX_API_SECRET", "\"Zw2NL74ht5aCtx5zFL$#MY$##qdVCX7x37jq95Sz\"")
        }
    }

    packaging {
        resources {
            excludes.addAll(metaInfExcludes)
            pickFirsts.add("/META-INF/versions/9/OSGI-INF/MANIFEST.MF")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        resValues = true
        compose = true
        aidl = true
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "x86_64")
            isUniversalApk = true
        }
    }

    flavorDimensions += "market"
    productFlavors {
        create("free") {
            dimension = "market"
        }
        create("freeLegacy") {
            dimension = "market"
        }
        create("play") {
            dimension = "market"
        }
        create("playLegacy") {
            dimension = "market"
        }
    }

    sourceSets {
        named("freeLegacy") {
            kotlin.directories.add("src/free/kotlin")
            res.directories.add("src/free/res")
            if (file("src/free/AndroidManifest.xml").exists()) {
                manifest.srcFile("src/free/AndroidManifest.xml")
            }
        }
        named("playLegacy") {
            kotlin.directories.add("src/play/kotlin")
            res.directories.add("src/play/res")
            if (file("src/play/AndroidManifest.xml").exists()) {
                manifest.srcFile("src/play/AndroidManifest.xml")
            }
        }
    }

    val strictLint = project.hasProperty("strictLint")
    lint {
        checkReleaseBuilds = strictLint
        checkDependencies = strictLint
        warningsAsErrors = strictLint
        abortOnError = strictLint
        disable += listOf(
            "UnsafeOptInUsageError",
            "TypographyDashes",
            "TypographyQuotes",
            "ObsoleteLintCustomCheck",
            "RestrictedApi"
        )
    }

    signingConfigs {
        create("releaseConfig") {
            enableV1Signing = true
            enableV2Signing = true
            if (keystorePropertiesFile.exists()) {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            } else {
                storeFile = file(project.findProperty("releaseStoreFile") as? String ?: "keystore")
                storePassword = project.findProperty("releaseStorePassword") as? String ?: "password"
                keyAlias = project.findProperty("releaseKeyAlias") as? String ?:  "alias"
                keyPassword = project.findProperty("releaseKeyPassword") as? String ?:  "password"
            }
        }
    }

    buildTypes {
        getByName("release") {
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            resValue("string", "app_name", "白い熊 空中線")
            resValue("string", "provider_authority", "${project.property("APP_ID")}.provider")
//            vcsInfo.include = false
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs["releaseConfig"]
        }
        getByName("debug") {
            resValue("string", "app_name", "白い熊 空中線 Debug")
            applicationIdSuffix = ".debug"
            resValue("string", "provider_authority", "${project.property("APP_ID")}.debug.provider")
        }
    }

    androidResources {
        generateLocaleConfig = false
    }

    dependenciesInfo {
        // Disables dependency metadata when building APKs.
        includeInApk = false
        // Disables dependency metadata when building Android App Bundles.
        includeInBundle = false
    }
}

// Fork version, laid over upstream's literals (see the top of this file).
val forkVersionName: String = run {
    val config = extensions.getByType<ApplicationExtension>().defaultConfig
    val name = listOf(config.versionName.orEmpty(), upstreamPin, buildNumber.toString().padStart(3, '0'))
        .filter { it.isNotEmpty() }.joinToString("+")
    config.versionName = name
    config.versionCode = forkVersionCode
    name
}

androidComponents {
    val androidExt = extensions.getByType<ApplicationExtension>()
    val appName = "Podcini.A"
    val versionName = androidExt.defaultConfig.versionName ?: "0.0.0"

    onVariants { variant ->
        val variantName = variant.name
        val capitalized = variantName.replaceFirstChar { it.uppercase() }
        val rawFlavor = variant.flavorName ?: ""
        val formattedFlavor = rawFlavor.replace("Legacy", "-legacy")
        if (rawFlavor.endsWith("Legacy")) {
            variant.packaging.jniLibs.useLegacyPackaging.set(true)
            variant.packaging.dex.useLegacyPackaging.set(true)
        }
        val copyTask = tasks.register<Copy>("export${capitalized}Apks") {
            description = "copy apks to export dir"
            from(variant.artifacts.get(SingleArtifact.APK)) {
                include("**/*.apk")
                rename { filename ->
                    filename
                        .replace(Regex("^app"), appName)
                        .replace(rawFlavor, formattedFlavor)
                        .replace(Regex("-(release|debug)"), "")
                        .replace(".apk", "-$versionName.apk")
                }
            }
            into(layout.buildDirectory.dir("exported-apks/$variantName"))
        }
        tasks.matching { it.name == "assemble$capitalized" }.configureEach { finalizedBy(copyTask) }
    }
}

configurations {
    listOf("Implementation", "Api", "CompileOnly", "RuntimeOnly").forEach { configType ->
        named("freeLegacy$configType") { extendsFrom(getByName("free$configType")) }
        named("playLegacy$configType") { extendsFrom(getByName("play$configType")) }
    }
}

// ---- shiroikuma-kuchusen fork build entrypoint ------------------------------------------------
// Build the free release, copy the signed arm64-v8a APK to ~/tmp under our filename, then raise
// BUILD_NUMBER and FORK_VERSION_CODE for the next build. An APK that exists is never overwritten. Values are captured at configuration time (configuration cache).
run {
    val apkOutDir = layout.buildDirectory.dir("outputs/apk/free/release")
    val targetDir = File(System.getProperty("user.home"), "tmp")
    val gradlePropsFile = rootProject.file("gradle.properties")
    val capturedVersionName = forkVersionName
    val capturedVersionCode = forkVersionCode
    val capturedBuildNumber = buildNumber
    val capturedPin = upstreamPin

    tasks.register("buildFork") {
        description = "Build the free release APK, copy the arm64-v8a APK to ~/tmp, and raise the counter and the version code."
        group = "build"
        dependsOn("assembleFreeRelease")
        doLast {
            if (capturedPin.isEmpty()) throw GradleException("No upstream pin: `git merge-base HEAD main` found nothing")
            val outputDir = apkOutDir.get().asFile
            targetDir.mkdirs()
            val apk = outputDir.listFiles { _, name -> name.endsWith(".apk") && name.contains("arm64-v8a") }
                ?.firstOrNull()
                ?: throw GradleException("No arm64-v8a APK found in $outputDir")
            val targetFile = File(targetDir, "shiroikuma-kuchusen_${capturedVersionName}_arm64-v8a.apk")
            if (targetFile.exists()) throw GradleException("$targetFile exists already; a build is never overwritten")
            apk.copyTo(targetFile, overwrite = false)
            println(">>> ${targetFile.absolutePath}")
            println(">>> versionCode $capturedVersionCode")

            // Raise both numbers for the next build.
            gradlePropsFile.writeText(
                gradlePropsFile.readText()
                    .replace("\nBUILD_NUMBER=$capturedBuildNumber\n", "\nBUILD_NUMBER=${capturedBuildNumber + 1}\n")
                    .replace("\nFORK_VERSION_CODE=$capturedVersionCode\n", "\nFORK_VERSION_CODE=${capturedVersionCode + 1}\n")
            )
            println(">>> next: BUILD_NUMBER ${capturedBuildNumber + 1}, FORK_VERSION_CODE ${capturedVersionCode + 1}")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    // 白い熊 空中線: the rounded icons of the redesign; R8 keeps only those in use.
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation-layout")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-text")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-tooling-preview")

    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-navigation3:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.navigation3:navigation3-runtime:1.2.2")
    implementation("androidx.navigation3:navigation3-ui:1.2.2")

    implementation("androidx.annotation:annotation:1.11.0")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("androidx.webkit:webkit:1.18.0")
    implementation("androidx.work:work-runtime:2.12.0")
    implementation("androidx.concurrent:concurrent-futures-ktx:1.3.0")

    implementation("androidx.car.app:app:1.8.0")

    implementation("androidx.glance:glance-appwidget:1.2.0")

    implementation("androidx.media3:media3-datasource-okhttp:1.11.2")
    implementation("androidx.media3:media3-exoplayer:1.11.2")
    implementation("androidx.media3:media3-ui:1.11.2")
    implementation("androidx.media3:media3-ui-compose:1.11.2")
    implementation("androidx.media3:media3-common:1.11.2")
    implementation("androidx.media3:media3-session:1.11.2")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.2")
    implementation("androidx.media3:media3-transformer:1.11.2")
    implementation("androidx.media3:media3-datasource-cronet:1.11.2") {
        exclude(group = "com.google.android.gms", module = "play-services-cronet")
    }

    implementation("org.chromium.net:cronet-embedded:500.1.0")

    implementation("com.google.android.material:material:1.14.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlin:kotlin-reflect:${project.property("kotlin_version")}")
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.9.1")
    implementation("org.jetbrains.kotlinx:atomicfu:0.33.0")
    implementation("org.jetbrains.kotlinx:kotlinx-io-core:0.9.3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    implementation("com.github.XilinJia:PodciniLib:1.2.0")
    implementation("io.github.xilinjia.krdb:library-base:${project.property("krdb_version")}")

    implementation("io.coil-kt.coil3:coil-compose:3.7.0")
    implementation("io.coil-kt.coil3:coil-network-ktor3:3.7.0")

    implementation("io.ktor:ktor-http:3.6.3")
    implementation("io.ktor:ktor-client-core:3.6.3")
    implementation("io.ktor:ktor-client-okhttp:3.6.3")
    implementation("io.ktor:ktor-utils:3.6.3")

    implementation("com.fleeksoft.ksoup:ksoup:0.2.6")
    implementation("com.fleeksoft.ksoup:ksoup-network:0.2.6")

    implementation("io.github.pdvrieze.xmlutil:core:1.0.2.1")
    implementation("io.github.pdvrieze.xmlutil:serialization:1.0.2.1")
    implementation("io.github.pdvrieze.xmlutil:core-android:1.0.2.1")

    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("com.squareup.okio:okio:3.19.0")

    implementation("net.dankito.readability4j:readability4j:1.0.8")

    "freeImplementation"("org.conscrypt:conscrypt-android:2.7.0")

    "playImplementation"("androidx.media3:media3-cast:1.11.1")
    "playImplementation"("androidx.mediarouter:mediarouter:1.8.1")
    "playImplementation"("com.google.android.gms:play-services-base:18.11.0")
    "playImplementation"("com.google.android.gms:play-services-cast-framework:22.3.1")
}

 val copyLicenseTask = tasks.register<Copy>("copyLicense") {
     description = ""
     from("../LICENSE")
     into("src/main/assets/")
     rename { "$it.txt" }
 }


 tasks.named("preBuild") {
     dependsOn(copyLicenseTask)
 }
