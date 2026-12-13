plugins {
    alias(libs.plugins.luzhora.android.feature)
}

android {
    namespace = "es.enylrad.luzhora.feature.history"
}

dependencies {
    implementation(projects.core.preferences)
    implementation(projects.core.prices)
}
