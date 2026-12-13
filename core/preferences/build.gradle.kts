plugins {
    alias(libs.plugins.luzhora.android.library)
}

android {
    namespace = "es.enylrad.luzhora.core.preferences"
}

dependencies {
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
}
