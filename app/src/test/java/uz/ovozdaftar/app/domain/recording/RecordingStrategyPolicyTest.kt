package uz.ovozdaftar.app.domain.recording

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingStrategyPolicyTest {
    @Test
    fun onlyTreatsVoiceCallSourceAsALegacyCandidateThroughApi28() {
        assertEquals(
            listOf(RecordingStrategyPolicy.NATIVE_VOICE_CALL_ID),
            RecordingStrategyPolicy.candidateIds(apiLevel = 28, microphoneFallbackAllowed = false),
        )
        assertEquals(
            emptyList<String>(),
            RecordingStrategyPolicy.candidateIds(apiLevel = 29, microphoneFallbackAllowed = false),
        )
        assertEquals(
            emptyList<String>(),
            RecordingStrategyPolicy.candidateIds(apiLevel = 37, microphoneFallbackAllowed = false),
        )
    }

    @Test
    fun microphoneFallbackRequiresExplicitUserOptInOnEveryApi() {
        assertEquals(
            listOf(RecordingStrategyPolicy.SPEAKER_MIC_ID),
            RecordingStrategyPolicy.candidateIds(apiLevel = 37, microphoneFallbackAllowed = true),
        )
        assertEquals(
            listOf(RecordingStrategyPolicy.NATIVE_VOICE_CALL_ID, RecordingStrategyPolicy.SPEAKER_MIC_ID),
            RecordingStrategyPolicy.candidateIds(apiLevel = 24, microphoneFallbackAllowed = true),
        )
    }
}
