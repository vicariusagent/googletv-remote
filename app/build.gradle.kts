plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}
android {
    namespace = "io.github.vicariusagent.pollux"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig {
        applicationId = "io.github.vicariusagent.pollux"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:remote"))
    implementation(project(":core:cast"))
    implementation(project(":core:designsystem"))
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.compose.preview)
    implementation(libs.lifecycle.compose)
    implementation(libs.coroutines.android)
    implementation(libs.cast.framework)
    debugImplementation(libs.compose.tooling)
}
