plugins {
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
    val targetJvm = org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget(
        ProjectConfig.JVM_TARGET.toString(),
    )

    android {
        compileSdk { version = release(ProjectConfig.Android.COMPILE_SDK) }
        minSdk = ProjectConfig.Android.MIN_SDK
        namespace = "${ProjectConfig.PACKAGE_NAME}.domain"
        compilerOptions {
            jvmTarget.set(targetJvm)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(targetJvm)
            freeCompilerArgs.add("-Xjdk-release=${ProjectConfig.JVM_TARGET}")
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
        }
        named("desktopTest").dependencies {
            implementation(kotlin("test-junit"))
        }
    }
}
