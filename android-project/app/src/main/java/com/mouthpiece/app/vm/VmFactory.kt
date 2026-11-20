package com.mouthpiece.app.vm

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.mouthpiece.app.ServiceLocator

/**
 * 四个 ViewModel 的工厂（`viewModelFactory { initializer { } }`）。
 *
 * 依赖统一从 [ServiceLocator] 取；`MainViewModel` 额外需要 Application Context
 * （剪贴板 / 分享 Intent）。
 */
object VmFactory {

    val main: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            MainViewModel(
                repository = ServiceLocator.repository,
                settings = ServiceLocator.settings,
                personas = ServiceLocator.personas,
                history = ServiceLocator.history,
                cards = ServiceLocator.cardRenderer,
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
}
