package es.enylrad.luzhora.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** A feature module: Android library + Compose + shared core modules. Features never depend on :app. */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("luzhora.android.library")
        pluginManager.apply("luzhora.android.compose")
        dependencies {
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:tariff"))
            add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("androidx-lifecycle-viewmodel-savedstate"))
        }
    }
}
