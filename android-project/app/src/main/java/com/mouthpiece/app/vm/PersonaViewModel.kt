package com.mouthpiece.app.vm

import androidx.lifecycle.ViewModel
import com.mouthpiece.app.data.storage.PersonaStore
import com.mouthpiece.app.model.Persona
import kotlinx.coroutines.flow.StateFlow

/** 「对象」（说话对象档案）页状态：直接透传 [PersonaStore.personas]。 */
class PersonaViewModel(private val personas: PersonaStore) : ViewModel() {

    val items: StateFlow<List<Persona>> = personas.personas

    fun save(persona: Persona) {
        personas.upsert(persona)
    }

    fun delete(id: String) {
        personas.delete(id)
    }
}
