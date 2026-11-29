package com.mouthpiece.app.vm

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mouthpiece.app.BuildConfig
import com.mouthpiece.app.ServiceLocator

/**
 * 四个 ViewModel 的工厂（`viewModelFactory { initializer { } }`）。
 *
 * 依赖统一从 [ServiceLocator] 取；`MainViewModel` 额外需要 Application Context
 * （剪贴板 / 分享 Intent）与分享渲染器提供者 —— 后者传 lambda 而不是实例，
 * 保证 `ShareCardRenderer`（构造时创建 14 个 Paint 与 2 个 Typeface）首次分享时才真正创建。
 */
object VmFactory {

    val main: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            MainViewModel(
                repository = ServiceLocator.repository,
                settings = ServiceLocator.settings,
                personas = ServiceLocator.personas,
                history = ServiceLocator.history,
                cardsProvider = { ServiceLocator.cardRenderer },
                intentClassifier = ServiceLocator.intentClassifier,
                appContext = ServiceLocator.context(),
            )
        }
    }

    val history: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            HistoryViewModel(ServiceLocator.history)
        }
    }

    val persona: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            PersonaViewModel(ServiceLocator.personas)
        }
    }

    val settings: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            SettingsViewModel(
                settings = ServiceLocator.settings,
                history = ServiceLocator.history,
                personas = ServiceLocator.personas,
            )
        }
    }

    /**
     * 「检查更新」ViewModel（2026-11-29 新增）。
     * 当前版本号取自 `BuildConfig.VERSION_NAME`（由 build.gradle.kts 的 versionName 生成）。
     */
    val update: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            UpdateViewModel(
                source = ServiceLocator.releaseSource,
                store = ServiceLocator.updateStore,
                settings = ServiceLocator.settings,
                appContext = ServiceLocator.context(),
                currentVersionName = BuildConfig.VERSION_NAME,
            )
        }
    }
}
