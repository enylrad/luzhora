plugins {
    alias(libs.plugins.luzhora.android.feature)
}

android {
    namespace = "es.enylrad.luzhora.feature.home"
}

dependencies {
    implementation(projects.core.preferences)
    implementation(projects.core.prices)

    testImplementation(libs.junit)
}
