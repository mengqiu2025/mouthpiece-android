package com.mouthpiece.app.domain.recommend

import com.mouthpiece.app.domain.intent.Intent
import com.mouthpiece.app.model.CommunicationGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalRecommenderTest {

    @Test
    fun `按对方意图给出建议目的`() {
        assertEquals(CommunicationGoal.ADVANCE, GoalRecommender.suggest(Intent.REQUEST))
        assertEquals(CommunicationGoal.EXPLAIN, GoalRecommender.suggest(Intent.QUESTION))
        assertEquals(CommunicationGoal.EASE, GoalRecommender.suggest(Intent.BLAME))
        assertEquals(CommunicationGoal.EASE, GoalRecommender.suggest(Intent.APOLOGY))
        assertNull(GoalRecommender.suggest(Intent.CHAT))
    }
}
