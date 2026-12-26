package com.example.studyflow.data

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class LectureAudioRecorder(private val context: Context) {
  private var recorder: MediaRecorder? = null
  private var outputFile: File? = null

  fun start(): File {
    val file = File(context.cacheDir, "lecture-${System.currentTimeMillis()}.m4a")
    val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      MediaRecorder(context)
    } else {
      @Suppress("DEPRECATION")
      MediaRecorder()
    }

    instance.apply {
      setAudioSource(MediaRecorder.AudioSource.MIC)
      setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
      setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
      setAudioEncodingBitRate(64_000)
      setAudioSamplingRate(16_000)
      setOutputFile(file.absolutePath)
      prepare()
      start()
    }

    recorder = instance
    outputFile = file
    return file
  }

  fun stop(): File? {
    return try {
      recorder?.apply {
        stop()
        release()
      }
      outputFile
    } catch (_: Exception) {
      recorder?.release()
      null
    } finally {
      recorder = null
    }
  }

  fun cancel() {
    try {
      recorder?.release()
    } catch (_: Exception) {
      // Ignore cleanup error
    }
    recorder = null
    outputFile?.delete()
    outputFile = null
  }
}
