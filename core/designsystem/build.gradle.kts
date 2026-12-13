plugins {
    alias(libs.plugins.luzhora.android.library)
    alias(libs.plugins.luzhora.android.compose)
}

android {
    namespace = "es.enylrad.luzhora.core.designsystem"
}

dependencies {
    implementation(projects.core.tariff)
}
