import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.touchlab.skie)
    alias(libs.plugins.skydoves.navgraph)
}

kotlin {
    android {
        namespace = "dev.seabat.ramennote.sharedui"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "sharedUI"
            isStatic = true
            export(projects.sharedLogic)
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.compose.ui.tooling)
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(libs.accompanist.permissions)
            implementation(libs.maps.compose)
        }
        commonMain.dependencies {
            api(projects.sharedLogic)

            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.compose.multiplatform.ui.tooling.preview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.navigation.compose)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.androidx.compose)
            implementation(libs.koin.test)

            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.material.icons.core)

            // Coil for image loading
            implementation(libs.coil)
            implementation(libs.coil.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// Xcode の Release 構成（Archive を含む）でフレームワークを作る前に API キーの有無を確認する
// （詳細は sharedLogic の verifyApiKeys。CONFIGURATION は Xcode のビルドフェーズが渡す環境変数）
if (providers.environmentVariable("CONFIGURATION").orNull == "Release") {
    tasks.matching { it.name == "embedAndSignAppleFrameworkForXcode" }.configureEach {
        dependsOn(":sharedLogic:verifyApiKeys")
    }
}
