plugins {
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
}

val generatedSrcDir = layout.buildDirectory.dir("generated/projectConfig")

kotlin {
    val targetJvm = org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget(
        ProjectConfig.JVM_TARGET.toString(),
    )

    android {
        androidResources.enable = true
        compileSdk {
            version = release(ProjectConfig.Android.COMPILE_SDK) {
                minorApiLevel = ProjectConfig.Android.COMPILE_SDK_MINOR
            }
        }
        minSdk = ProjectConfig.Android.MIN_SDK
        namespace = "${ProjectConfig.PACKAGE_NAME}.app.shared"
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
        val desktopMain = getByName("desktopMain")
        val commonMain = getByName("commonMain") {
            kotlin.srcDir(generatedSrcDir.map { it.dir("kotlin") })
        }
        commonMain.dependencies {
            implementation(projects.domain)
            api(libs.coui.ui)
            implementation(libs.coui.blur)
            implementation(libs.coui.icons)
            implementation(libs.coui.preference)
            implementation(libs.coui.nav)
            implementation(libs.coui.squircle)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime)
            implementation(libs.androidx.navigationevent)
            implementation(libs.jetbrains.components.resources)
            implementation(libs.kotlinx.collections.immutable)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.compose.media.player)
            implementation(libs.ktor.client.core)
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity)
            implementation(libs.androidx.core.ktx)
        }

        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
        }

        getByName("desktopTest").dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "${ProjectConfig.PACKAGE_NAME}.resources"
}

composeCompiler {
    stabilityConfigurationFiles.add(
        rootProject.layout.projectDirectory.file("app/shared/compose_compiler_config.conf")
    )
}

val generateVersionInfo = tasks.register<GenerateVersionInfoTask>("generateVersionInfo") {
    description = "generateVersionInfo"
    appName.set(ProjectConfig.APP_NAME)
    versionName.set(resolveVersionName())
    versionCode.set(resolveVersionCode())
    outputFile.set(generatedSrcDir.map { it.file("kotlin/misc/VersionInfo.kt") })
}

tasks.named("generateComposeResClass").configure {
    dependsOn(generateVersionInfo)
}

configurations.configureEach {
    if (name.startsWith("desktop", ignoreCase = true)) {
        resolutionStrategy.dependencySubstitution {
            substitute(module("io.github.suqi8.coui.kmp:coui-shader"))
                .using(project(":compat:coui-shader"))
            substitute(module("io.github.suqi8.coui.kmp:coui-shader-desktop"))
                .using(project(":compat:coui-shader"))
        }
    }
}

