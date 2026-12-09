package uz.ovozdaftar.app.domain.recording

/** Platform-only strategy policy kept separate so API boundaries remain testable without a device. */
object RecordingStrategyPolicy {
    const val NATIVE_VOICE_CALL_ID = "native_voice_call"
    const val SPEAKER_MIC_ID = "speaker_mic"
    const val LAST_LEGACY_API = 28

    fun candidateIds(apiLevel: Int, microphoneFallbackAllowed: Boolean): List<String> = buildList {
        if (apiLevel <= LAST_LEGACY_API) add(NATIVE_VOICE_CALL_ID)
        if (microphoneFallbackAllowed) add(SPEAKER_MIC_ID)
    }
}
