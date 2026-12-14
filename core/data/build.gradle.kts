plugins {
    alias(libs.plugins.ehviewer.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    jvm("desktop")

    sourceSets {
        commonMain {
            dependencies {
                api(projects.core.common)
                api(libs.androidx.datastore)
                api(libs.androidx.room.paging)
                implementation(libs.ktor.client.core)
                implementation(libs.serialization.json)
            }
        }
        androidMain {
            dependencies {
                implementation(project.dependencies.platform(libs.okhttp.bom))
                implementation(libs.ktor.client.okhttp)
            }
        }
        commonTest {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.serialization.cbor)
            }
        }
    }
}

dependencies {
    add("desktopMainImplementation", project.dependencies.platform(libs.okhttp.bom))
    add("desktopMainImplementation", libs.androidx.sqlite.bundled.jvm)
    add("desktopMainImplementation", libs.ktor.client.okhttp)
    // DPAPI 绑定：桌面 Cookie 落盘加密（锁 5.6.0 与本地缓存一致）
    add("desktopMainImplementation", libs.jna)
    add("desktopMainImplementation", libs.jna.platform)
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspDesktop", libs.androidx.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

tasks.named<Test>("desktopTest") {
    // 切换到真实 JNI 库或重新构建 DLL 后，不能复用无原生库时的测试结果。
    val dll = providers.environmentVariable("EHVIEWER_RUST_DLL").orNull
    inputs.property("rustDllConfigured", !dll.isNullOrBlank())
    if (!dll.isNullOrBlank()) {
        inputs.file(dll).withPropertyName("rustDll")
    }
}
