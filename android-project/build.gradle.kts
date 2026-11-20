plugins {
    // 多模块工程的根插件声明：这里只把版本固定到 classpath，具体由各子模块 apply。
    // 之前缺少 android.library / kotlin.jvm 的声明，会导致 :core:data 在解析
    // `com.android.library` 时报 “already on the classpath with an unknown version”。
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
