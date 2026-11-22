package com.mouthpiece.app.ui.routes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mouthpiece.app.ui.screens.PersonaScreen
import com.mouthpiece.app.vm.PersonaViewModel

/**
 * 「对象」Tab 的路由层。
 *
 * 职责：只订阅说话对象档案列表，把保存/删除回调转发给 [PersonaViewModel]。
 * 表单输入等本地编辑状态仍由 [PersonaScreen] 自己 remember，不进 ViewModel。
 *
 * 依赖方向：ui/routes → ui/screens + vm。
 */
@Composable
fun PersonaRoute(personaViewModel: PersonaViewModel) {
    val personas by personaViewModel.items.collectAsStateWithLifecycle()

    PersonaScreen(
        personas = personas,
        onSave = personaViewModel::save,
        onDelete = personaViewModel::delete,
    )
}
