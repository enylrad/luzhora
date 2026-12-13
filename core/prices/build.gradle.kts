plugins {
    alias(libs.plugins.luzhora.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "es.enylrad.luzhora.core.prices"
}

dependencies {
    implementation(projects.core.preferences)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
}
