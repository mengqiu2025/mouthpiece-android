import java.io.File
import java.util.Properties

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.mouthpiece.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mouthpiece.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        versionName = "0.2.0"
    }

    // ---- release 签名骨架 ----
    // 签名配置从下面两个位置读取（先工程根，再仓库根）：
    //   android-project/keystore.properties
    //   ../keystore.properties            ← 仓库根，模板见 ../keystore.properties.example
    // 两个文件都不存在、或字段不全时：不创建 signingConfig，release 照常构建为未签名包
    // （app-release-unsigned.apk），assembleDebug 完全不受影响。
    val keystorePropertiesFile = listOf(
        rootProject.file("keystore.properties"),
        rootProject.file("../keystore.properties"),
    ).firstOrNull { it.isFile }

    val keystoreProperties = Properties().apply {
        keystorePropertiesFile?.inputStream()?.use { load(it) }
    }

    val hasReleaseSigning = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
        .all { !keystoreProperties.getProperty(it).isNullOrBlank() }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                // storeFile 为相对路径时，按 keystore.properties 所在目录解析
                val storeFileValue = keystoreProperties.getProperty("storeFile")
                val resolvedStoreFile = File(storeFileValue)
                storeFile = if (resolvedStoreFile.isAbsolute) {
                    resolvedStoreFile
                } else {
                    keystorePropertiesFile!!.parentFile.resolve(storeFileValue)
                }
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    when {
        hasReleaseSigning ->
            logger.lifecycle("release 签名已配置：${keystorePropertiesFile?.path}")
        keystorePropertiesFile != null ->
            logger.lifecycle("release 签名未配置（keystore.properties 字段不全），release 产物将为未签名包")
        else ->
            logger.lifecycle("release 签名未配置（缺少 keystore.properties），release 产物将为未签名包")
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            // 原 release 包开启了 R8（应用自身类只剩 3 个），此处保持一致
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // 配置了 keystore.properties 才挂签名；否则保持未签名包（见上方「release 签名骨架」）
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // 单元测试源码目录（AGP + Kotlin 插件默认不认 src/test/kotlin，需显式声明）。
    // :app 已有 7 个纯 JVM 单元测试类 / 46 用例（生成编排、历史过滤、页面状态映射、推送、主状态等），
    // 运行：./gradlew :app:testDebugUnitTest
    sourceSets["test"].kotlin.srcDir("src/test/kotlin")

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

/**
 * Compose 编译器性能相关配置。
 *
 * 1. 稳定性配置：`:core:model` 里的数据类在跨模块编译时无法被 Compose 推断为稳定类型，
 *    会被判成 unstable → 相关 Composable 在运行时无法跳过重组（例如 StyleChip / ReplyCard /
 *    HistoryCard / PersonaCard / SettingsScreen）。
 *    `compose-stability.conf` 显式声明它们不可变，属于「编译器无法自动推断」时的官方做法。
 * 2. 分析开关（默认关闭，不影响正常构建）：`./gradlew :app:compileDebugKotlin -PcomposeReports`
 *    产物为 `app/build/compose_reports/`（skippability 报告）与 `app/build/compose_metrics/`（CSV），
 *    用于定位「参数不稳定 → 无谓重组」的 Composable。
 */
composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose-stability.conf"))

    if (providers.gradleProperty("composeReports").isPresent) {
        reportsDestination.set(layout.buildDirectory.dir("compose_reports"))
        metricsDestination.set(layout.buildDirectory.dir("compose_metrics"))
    }
}

dependencies {
    // 已用 Kotlin 重写的数据层（传递带上 :core:domain / :core:model）
    implementation(project(":core:data"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.savedstate)
    implementation(libs.kotlinx.coroutines.android)

    // 每日话术推送
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.profileinstaller)

    // Compose
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.material.icons.extended)

    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.compose.ui.tooling.preview)

    // 单元测试：JUnit 4.13.2 已在 gradle/libs.versions.toml 中（既有依赖，非新增）
    testImplementation(libs.junit)
}
