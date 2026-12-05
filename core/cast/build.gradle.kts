plugins { alias(libs.plugins.android.library) }
android {
    namespace = "io.github.vicariusagent.pollux.cast"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(project(":core:model"))
    implementation(libs.cast.framework)
    implementation(libs.coroutines.core)
}
