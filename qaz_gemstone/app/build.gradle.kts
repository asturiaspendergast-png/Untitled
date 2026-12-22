import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  // alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

val qazVersionPropsFile = rootProject.file("config/qaz-version.properties")
val qazVersionProps = Properties().apply {
  if (qazVersionPropsFile.isFile) {
    qazVersionPropsFile.inputStream().use { load(it) }
  }
}
val canonicalBetaChannel = qazVersionProps.getProperty("beta.channel", "Beta").trim()
val canonicalBetaOrdinal = qazVersionProps.getProperty("beta.releaseOrdinal", "100").trim().toInt()
val canonicalAndroidVersionCode = qazVersionProps.getProperty("android.versionCode", "1").trim().toInt()
val canonicalMinObservedVersionCode = qazVersionProps.getProperty("android.minObservedVersionCode", "1").trim().toInt()
val canonicalMajor = canonicalBetaOrdinal / 100
val canonicalMinor = canonicalBetaOrdinal % 100
val canonicalMinorLabel = if (canonicalMinor == 0) "0" else "%02d".format(canonicalMinor)
val canonicalBetaVersionName = "${canonicalBetaChannel}_Version $canonicalMajor.$canonicalMinorLabel"

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.qazgemstone.kxmpzq"
    minSdk = 26
    targetSdk = 36
    versionCode = 31
    versionName = "31.0"
    val declaredVersionCode = versionCode ?: 0
    check(declaredVersionCode >= canonicalMinObservedVersionCode && declaredVersionCode > 27) {
      "Play Console Version Downgrade Blocked: versionCode ($declaredVersionCode) must be > 27 and >= $canonicalMinObservedVersionCode"
    }

    buildConfigField("String", "BETA_CHANNEL", "\"$canonicalBetaChannel\"")
    buildConfigField("int", "BETA_RELEASE_ORDINAL", "$canonicalBetaOrdinal")
    buildConfigField("String", "CANONICAL_VERSION_NAME", "\"$canonicalBetaVersionName\"")
    buildConfigField("int", "CANONICAL_VERSION_CODE", "$declaredVersionCode")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    val sdkRoot = System.getenv("ANDROID_SDK_ROOT") ?: System.getenv("ANDROID_HOME")
    val hasNdkAndCmake = sdkRoot != null &&
      file("$sdkRoot/ndk").listFiles()?.isNotEmpty() == true &&
      file("$sdkRoot/cmake").listFiles()?.isNotEmpty() == true
    if (hasNdkAndCmake) {
      ndk {
        abiFilters += setOf("arm64-v8a", "armeabi-v7a", "x86_64")
      }
      externalNativeBuild {
        cmake {
          cppFlags += listOf("-std=c++20", "-Wall", "-Wextra")
        }
      }
    }
  }

  val sdkRoot = System.getenv("ANDROID_SDK_ROOT") ?: System.getenv("ANDROID_HOME")
  val hasNdkAndCmake = sdkRoot != null &&
    file("$sdkRoot/ndk").listFiles()?.isNotEmpty() == true &&
    file("$sdkRoot/cmake").listFiles()?.isNotEmpty() == true
  if (hasNdkAndCmake) {
    externalNativeBuild {
      cmake {
        path = file("src/main/cpp/CMakeLists.txt")
      }
    }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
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
    unitTests {
      isIncludeAndroidResources = true
      all {
        it.forkEvery = 6
        // Compose + Robolectric UI tests at phone viewports exceed the default 512m heap.
        it.maxHeapSize = "1536m"
      }
    }
  }
  lint {
    checkReleaseBuilds = false
    abortOnError = false
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

composeCompiler {
  includeComposeMappingFile.set(false)
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(project(":shared-contracts"))
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.documentfile)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
