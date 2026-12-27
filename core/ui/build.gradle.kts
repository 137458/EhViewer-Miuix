plugins {
    alias(libs.plugins.ehviewer.multiplatform.library.compose)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.common)
                api(libs.compose.material3)
                api(libs.compose.material.icons.core)
                api(libs.compose.material3.adaptive)
                api(libs.androidx.lifecycle.compose)
                api(libs.androidx.lifecycle.viewmodel.compose)
                api(libs.miuix.ui)
                implementation(libs.miuix.preference)
                api(libs.miuix.icons.symbol)
                api(libs.miuix.blur)
                implementation(libs.miuix.material)
                implementation(libs.miuix.glass)
                implementation(libs.compose.ui.backhandler)
                implementation(libs.compose.ui.tooling.preview)
            }
        }
        commonTest {
            dependencies {
                implementation(kotlin("test"))
            }
        }

        androidMain {
            dependencies {
                api(project.dependencies.platform(libs.compose.bom))
                api(libs.compose.foundation)
                implementation(libs.androidx.activity.compose)
            }
        }
    }
}
