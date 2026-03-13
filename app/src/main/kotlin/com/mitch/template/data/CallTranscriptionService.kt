package com.mitch.template.data

import java.io.File

interface CallTranscriptionService {
    suspend fun transcribe(recordingFile: File): String
    suspend fun summarize(transcript: String): String
}

class LocalStubCallTranscriptionService : CallTranscriptionService {
    override suspend fun transcribe(recordingFile: File): String {
        return "Transcription is not configured. Integrate a speech-to-text model/API."
    }

    override suspend fun summarize(transcript: String): String {
        return "Summary is not configured. Integrate an on-device or cloud LLM summarizer."
    }
}
