plugins { alias(libs.plugins.android.library) }
android {
    namespace = "io.github.vicariusagent.pollux.remote"
    compileSdk = 37
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(project(":core:model"))
    implementation(libs.coroutines.core)
    testImplementation(libs.junit)
}
