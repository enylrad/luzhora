plugins {
    alias(libs.plugins.luzhora.android.feature)
}

android {
    namespace = "es.enylrad.luzhora.feature.home"
}

dependencies {
    implementation(libs.lottie.compose)
}
