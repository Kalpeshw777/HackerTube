plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

val localProperties = java.util.Properties().apply {
  val file = file("local.properties")
  if (file.exists()) file.inputStream().use { load(it) }
}

fun postHogConfig(name: String): String? =
  (localProperties.getProperty(name)
    ?: (project.findProperty(name) as String?)
    ?: System.getenv(name))
    ?.trim()
    ?.takeIf { it.isNotEmpty() }

android {
  namespace = "org.hackertube.app"
  compileSdk = 36
  defaultConfig {
    applicationId = "org.hackertube.app"
    minSdk = 26
    targetSdk = 36
    versionCode = 3
    versionName = "1.2.0"

    val analyticsUrl = (project.findProperty("HACKERTUBE_ANALYTICS_URL") as String?)
      ?: System.getenv("HACKERTUBE_ANALYTICS_URL")
      ?: ""
    val analyticsKey = (project.findProperty("HACKERTUBE_ANALYTICS_KEY") as String?)
      ?: System.getenv("HACKERTUBE_ANALYTICS_KEY")
      ?: ""
    buildConfigField("String", "ANALYTICS_URL", "\"${analyticsUrl.replace("\"", "\\\"")}\"")
    buildConfigField("String", "ANALYTICS_KEY", "\"${analyticsKey.replace("\"", "\\\"")}\"")

    // PostHog: emit null when unset so unconfigured builds skip SDK setup instead of using an empty token.
    val postHogToken = postHogConfig("POSTHOG_PROJECT_TOKEN")
    val postHogHost = postHogConfig("POSTHOG_HOST") ?: "https://us.i.posthog.com"
    buildConfigField("String", "POSTHOG_PROJECT_TOKEN", if (postHogToken == null) "null" else "\"$postHogToken\"")
    buildConfigField("String", "POSTHOG_HOST", "\"$postHogHost\"")
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      signingConfig = signingConfigs.getByName("debug")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)

  // Networking, JSON, Images
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.okhttp)
  implementation(libs.coil.compose)

  // Analytics
  implementation("com.posthog:posthog-android:4.+")

  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
}
