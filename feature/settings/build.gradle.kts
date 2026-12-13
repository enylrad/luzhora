plugins {
    alias(libs.plugins.luzhora.android.feature)
}

android {
    namespace = "es.enylrad.luzhora.feature.settings"
}

dependencies {
    implementation(projects.core.preferences)
}
