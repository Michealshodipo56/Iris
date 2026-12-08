plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "com.iris.assistant"
 compileSdk = 35
 defaultConfig { applicationId = "com.iris.assistant"; minSdk = 26; targetSdk = 35; versionCode = System.getenv("IRIS_VERSION_CODE")?.toIntOrNull() ?: 1; versionName = "0.1.0"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
 signingConfigs {
  val path = System.getenv("IRIS_KEYSTORE_PATH")
  if (!path.isNullOrBlank()) {
   getByName("debug") {
    storeFile = file(path)
    storePassword = requireNotNull(System.getenv("IRIS_KEYSTORE_PASSWORD"))
    keyAlias = "iris"
    keyPassword = requireNotNull(System.getenv("IRIS_KEYSTORE_PASSWORD"))
   }
  }
 }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation("ai.picovoice:porcupine-android:4.0.2")
 testImplementation("junit:junit:4.13.2")
 androidTestImplementation("androidx.test:runner:1.6.2")
 androidTestImplementation("androidx.test.ext:junit:1.2.1")
 androidTestImplementation("androidx.test:core:1.6.1")
 androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
