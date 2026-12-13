plugins {
    `kotlin-dsl`
}

group = "es.enylrad.luzhora.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ktlint.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "luzhora.android.application"
            implementationClass = "es.enylrad.luzhora.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "luzhora.android.library"
            implementationClass = "es.enylrad.luzhora.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "luzhora.android.compose"
            implementationClass = "es.enylrad.luzhora.buildlogic.AndroidComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "luzhora.android.feature"
            implementationClass = "es.enylrad.luzhora.buildlogic.AndroidFeatureConventionPlugin"
        }
        register("jvmLibrary") {
            id = "luzhora.jvm.library"
            implementationClass = "es.enylrad.luzhora.buildlogic.JvmLibraryConventionPlugin"
        }
    }
}
