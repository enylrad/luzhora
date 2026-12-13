plugins {
    alias(libs.plugins.luzhora.android.library)
}

android {
    namespace = "es.enylrad.luzhora.core.notifications"
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.preferences)
    implementation(projects.core.prices)
    implementation(projects.core.tariff)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
