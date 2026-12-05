import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
    val targetJvm = org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget(
        ProjectConfig.JVM_TARGET.toString(),
    )

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(targetJvm)
            freeCompilerArgs.add("-Xjdk-release=${ProjectConfig.JVM_TARGET}")
        }
    }

    sourceSets {
        val desktopMain = getByName("desktopMain")
        desktopMain.dependencies {
            implementation(projects.app.shared)
            implementation(projects.domain)
            implementation(projects.data)
            implementation(libs.koin.core)
            implementation(libs.ktor.client.core)
            implementation(compose.desktop.currentOs)
            implementation(libs.jetbrains.components.resources)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

compose.desktop {
    application {
        mainClass = "top.app.market.MainKt"

        buildTypes.release.proguard {
            optimize = false
            version.set("7.9.1")
            configurationFiles.from("proguard-rules-jvm.pro")
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = ProjectConfig.APP_NAME
            packageVersion = resolvePackageVersion()
        }
    }
}

configurations.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("io.github.suqi8.coui.kmp:coui-shader"))
            .using(project(":compat:coui-shader"))
        substitute(module("io.github.suqi8.coui.kmp:coui-shader-desktop"))
            .using(project(":compat:coui-shader"))
    }
}

