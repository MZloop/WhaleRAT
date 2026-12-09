package kitty.xd.Utils

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.ScreenshotResult
import android.accessibilityservice.AccessibilityService.TakeScreenshotCallback
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.media.*
import android.os.Build
import android.util.Log
import android.view.Display
import android.view.Surface
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class ScreenRecorder(private val service: AccessibilityService) {

    @Volatile
    private var isRecording = false

    // Video components
    private var videoCodec: MediaCodec? = null
    private var inputSurface: Surface? = null
    private var videoTrackIndex = -1
    private var outWidth = 480
    private var outHeight = 854
    private var executor: ExecutorService? = null
    private var scheduler: ScheduledExecutorService? = null
    private var recordingFuture: ScheduledFuture<*>? = null
    private var timeoutFuture: ScheduledFuture<*>? = null

    // Audio components
    private var audioCodec: MediaCodec? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrackIndex = -1
    private var audioThread: Thread? = null

    // Muxer
    private var mediaMuxer: MediaMuxer? = null
    @Volatile
    private var muxerStarted = false
    private val muxerLock = Object()

    // Buffered samples before muxer starts
    private class SampleData(val buffer: ByteBuffer, val info: MediaCodec.BufferInfo)
    private val pendingVideoSamples = mutableListOf<SampleData>()
    private val pendingAudioSamples = mutableListOf<SampleData>()

    private var outputFile: File? = null
    private var startTimeMs = 0L
    // Increased FPS for smoother recording
    private val fps = 30  // Increased from 10 to 30
    private val frameIntervalMs = 1000L / fps
    private var maxDurationMs = 0L
    private var onCompleteCallback: ((File?) -> Unit)? = null

    // Performance optimization: use a dedicated thread for frame processing
    private var frameProcessingThread: Thread? = null
    private val frameQueue = ArrayBlockingQueue<Bitmap>(5)
    @Volatile
    private var frameProcessingActive = false

    fun isRecording(): Boolean = isRecording

    @SuppressLint("MissingPermission")
    fun startRecording(
            outputFile: File,
            durationSec: Long = 0,
            targetWidth: Int = 480,
            onComplete: ((File?) -> Unit)? = null
    ): Boolean {
        if (Build.VERSION.SDK_INT < 30) {
            Log.e("ScreenRecorder", "Silent screen recording requires Android 11+ (API 30)")
            return false
        }

        if (isRecording) {
            Log.w("ScreenRecorder", "Already recording")
            return false
        }

        this.outputFile = outputFile
        this.maxDurationMs = durationSec * 1000L
        this.onCompleteCallback = onComplete
        this.startTimeMs = System.currentTimeMillis()
        this.muxerStarted = false
        this.videoTrackIndex = -1
        this.audioTrackIndex = -1
        this.pendingVideoSamples.clear()
        this.pendingAudioSamples.clear()
        this.executor = Executors.newSingleThreadExecutor()
        this.scheduler = Executors.newSingleThreadScheduledExecutor()

        try {
            val displayMetrics = service.resources.displayMetrics
            val screenWidth = displayMetrics.widthPixels
            val screenHeight = displayMetrics.heightPixels

            this.outWidth = targetWidth
            var calculatedHeight = ((targetWidth.toFloat() * screenHeight) / screenWidth).toInt()
            if (calculatedHeight % 2 != 0) calculatedHeight += 1
            this.outHeight = calculatedHeight

            videoCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)

            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outWidth, outHeight)
            videoFormat.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            // Increased bitrate for better quality at higher FPS
            videoFormat.setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)  // Increased from 2_000_000
            videoFormat.setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            videoFormat.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            // Add profile and level for better compatibility
            videoFormat.setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfo.CodecProfileLevel.AVCProfileHigh)

            // Performance optimization: use hardware acceleration if available
            try {
                videoFormat.setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR)
            } catch (e: Exception) {
                Log.w("ScreenRecorder", "Could not set bitrate mode: ${e.message}")
            }

            videoCodec?.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = videoCodec?.createInputSurface()
            videoCodec?.start()

            setupAudio(sampleRate = 44100)

            mediaMuxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            // Start frame processing thread
            startFrameProcessingThread()

            isRecording = true

            startAudioThread()

            recordingFuture = scheduler?.scheduleWithFixedDelay({
                if (!isRecording) return@scheduleWithFixedDelay

                val elapsed = System.currentTimeMillis() - startTimeMs
                if (maxDurationMs > 0 && elapsed >= maxDurationMs) {
                    Log.i("ScreenRecorder", "Max recording duration reached (${maxDurationMs}ms)")
                    stopRecording()
                    return@scheduleWithFixedDelay
                }

                captureAndEncodeFrame()
            }, 0, frameIntervalMs, TimeUnit.MILLISECONDS)

            if (maxDurationMs > 0) {
                timeoutFuture = scheduler?.schedule({
                    if (isRecording) {
                        Log.i("ScreenRecorder", "Timer limit reached (${maxDurationMs}ms). Stopping recording...")
                        stopRecording()
                    }
                }, maxDurationMs, TimeUnit.MILLISECONDS)
            }

            Log.i("ScreenRecorder", "Screen & Audio recording started -> ${outputFile.name} (${outWidth}x${outHeight}, fps=${fps}, duration=${durationSec}s)")
            return true
        } catch (e: Exception) {
            Log.e("ScreenRecorder", "Failed to start screen recorder: ${e.message}", e)
            cleanup()
            return false
        }
    }

    private fun startFrameProcessingThread() {
        frameProcessingActive = true
        frameProcessingThread = Thread {
            while (frameProcessingActive) {
                try {
                    val bitmap = frameQueue.poll(100, TimeUnit.MILLISECONDS)
                    if (bitmap != null && isRecording) {
                        encodeBitmapToSurface(bitmap)
                    }
                } catch (e: InterruptedException) {
                    frameProcessingActive = false
                }
            }
        }.apply { start() }
    }

    @SuppressLint("MissingPermission")
    private fun setupAudio(sampleRate: Int) {
        try {
            val audioFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1)
            audioFormat.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            audioFormat.setInteger(MediaFormat.KEY_BIT_RATE, 128000)  // Increased from 64000 for better audio quality
            audioFormat.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)

            audioCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            audioCodec?.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            audioCodec?.start()

            val minBufferSize = AudioRecord.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
            )

            val bufferSize = Math.max(minBufferSize, 8192)

            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(
                        MediaRecorder.AudioSource.REMOTE_SUBMIX,
                        sampleRate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufferSize
                )
            } catch (e: Exception) {
                Log.w("ScreenRecorder", "REMOTE_SUBMIX audio source failed: ${e.message}")
            }

            if (recorder != null && recorder.state == AudioRecord.STATE_INITIALIZED) {
                audioRecord = recorder
                audioRecord?.startRecording()
                Log.i("ScreenRecorder", "Internal device audio (REMOTE_SUBMIX) capture started successfully")
            } else {
                Log.w("ScreenRecorder", "Internal device audio (REMOTE_SUBMIX) failed to initialize. Recording video only.")
                audioRecord = null
            }
        } catch (e: Exception) {
            Log.e("ScreenRecorder", "Audio setup failed: ${e.message}")
            audioRecord = null
        }
    }

    private fun startAudioThread() {
        val recorder = audioRecord ?: return
        val codec = audioCodec ?: return

        audioThread = thread(start = true, name = "ScreenRecAudio") {
            val buffer = ByteArray(4096)
            while (isRecording) {
                val readBytes = try {
                    recorder.read(buffer, 0, buffer.size)
                } catch (e: Exception) {
                    -1
                }
                if (readBytes > 0) {
                    val inputBufferIndex = try { codec.dequeueInputBuffer(10_000L) } catch (e: Exception) { -1 }
                    if (inputBufferIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputBufferIndex)
                        if (inputBuffer != null) {
                            inputBuffer.clear()
                            val bytesToWrite = Math.min(readBytes, inputBuffer.capacity())
                            inputBuffer.put(buffer, 0, bytesToWrite)
                            val ptsUs = (System.currentTimeMillis() - startTimeMs) * 1000L
                            codec.queueInputBuffer(inputBufferIndex, 0, bytesToWrite, ptsUs, 0)
                        }
                    }
                    drainAudioEncoder(false)
                } else if (readBytes < 0) {
                    break
                }
            }
            try {
                val inputBufferIndex = codec.dequeueInputBuffer(10_000L)
                if (inputBufferIndex >= 0) {
                    val ptsUs = (System.currentTimeMillis() - startTimeMs) * 1000L
                    codec.queueInputBuffer(inputBufferIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                }
                drainAudioEncoder(true)
            } catch (e: Exception) {}
        }
    }

    private fun captureAndEncodeFrame() {
        if (Build.VERSION.SDK_INT < 30 || !isRecording) return

        try {
            service.takeScreenshot(Display.DEFAULT_DISPLAY, service.mainExecutor, object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    if (!isRecording) return
                    executor?.execute {
                        try {
                            val hardwareBuffer = screenshot.hardwareBuffer
                            val hardwareBitmap = Bitmap.wrapHardwareBuffer(hardwareBuffer, screenshot.colorSpace)

                            if (hardwareBitmap != null) {
                                val softwareBitmap = hardwareBitmap.copy(Bitmap.Config.ARGB_8888, false)
                                hardwareBuffer.close()

                                if (softwareBitmap != null) {
                                    val scaledBitmap = Bitmap.createScaledBitmap(softwareBitmap, outWidth, outHeight, true)
                                    encodeBitmapToSurface(scaledBitmap)
                                    if (scaledBitmap !== softwareBitmap) scaledBitmap.recycle()
                                    softwareBitmap.recycle()
                                }
                                hardwareBitmap.recycle()
                            } else {
                                hardwareBuffer.close()
                            }
                        } catch (e: Exception) {
                            Log.e("ScreenRecorder", "Frame processing error: ${e.message}")
                        }
                    }
                }

                override fun onFailure(errorCode: Int) {
                    Log.w("ScreenRecorder", "Screenshot capture failed with code: $errorCode")
                }
            })
        } catch (e: Exception) {
            Log.e("ScreenRecorder", "takeScreenshot exception: ${e.message}")
        }
    }

    private fun encodeBitmapToSurface(bitmap: Bitmap) {
        val surface = inputSurface ?: return
        try {
            val canvas = surface.lockCanvas(null)
            if (canvas != null) {
                canvas.drawBitmap(bitmap, 0f, 0f, null)
                surface.unlockCanvasAndPost(canvas)
            }
            drainVideoEncoder(false)
        } catch (e: Exception) {
            Log.e("ScreenRecorder", "encodeBitmapToSurface error: ${e.message}")
        }
    }

    private fun checkStartMuxerLocked() {
        if (muxerStarted) return
        val muxer = mediaMuxer ?: return
        val canStart = videoTrackIndex >= 0 && (audioTrackIndex >= 0 || audioRecord == null || audioCodec == null)
        if (canStart) {
            try {
                muxer.start()
                muxerStarted = true
                Log.i("ScreenRecorder", "MediaMuxer started successfully!")

                for (sample in pendingVideoSamples) {
                    muxer.writeSampleData(videoTrackIndex, sample.buffer, sample.info)
                }
                pendingVideoSamples.clear()

                if (audioTrackIndex >= 0) {
                    for (sample in pendingAudioSamples) {
                        muxer.writeSampleData(audioTrackIndex, sample.buffer, sample.info)
                    }
                }
                pendingAudioSamples.clear()
            } catch (e: Exception) {
                Log.e("ScreenRecorder", "Failed to start MediaMuxer: ${e.message}")
            }
        }
    }

    private fun cloneBuffer(source: ByteBuffer): ByteBuffer {
        val copy = ByteBuffer.allocateDirect(source.remaining())
        val originalPos = source.position()
        copy.put(source)
        source.position(originalPos)
        copy.flip()
        return copy
    }

    private fun cloneInfo(source: MediaCodec.BufferInfo): MediaCodec.BufferInfo {
        return MediaCodec.BufferInfo().apply {
            set(source.offset, source.size, source.presentationTimeUs, source.flags)
        }
    }

    private fun drainVideoEncoder(endOfStream: Boolean) {
        val codec = videoCodec ?: return

        if (endOfStream) {
            try {
                videoCodec?.signalEndOfInputStream()
            } catch (e: Exception) {}
        }

        val bufferInfo = MediaCodec.BufferInfo()
        val timeoutUs = 10_000L

        while (true) {
            val outputBufferIndex = try { codec.dequeueOutputBuffer(bufferInfo, timeoutUs) } catch (e: Exception) { -1 }
            if (outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) break
            } else if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                synchronized(muxerLock) {
                    val muxer = mediaMuxer ?: return
                    val newFormat = codec.outputFormat
                    videoTrackIndex = muxer.addTrack(newFormat)
                    checkStartMuxerLocked()
                }
            } else if (outputBufferIndex >= 0) {
                val encodedData = codec.getOutputBuffer(outputBufferIndex)
                if (encodedData != null) {
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        bufferInfo.size = 0
                    }

                    if (bufferInfo.size != 0) {
                        synchronized(muxerLock) {
                            if (muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                mediaMuxer?.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                            } else {
                                pendingVideoSamples.add(SampleData(cloneBuffer(encodedData), cloneInfo(bufferInfo)))
                                checkStartMuxerLocked()
                            }
                        }
                    }

                    codec.releaseOutputBuffer(outputBufferIndex, false)

                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    private fun drainAudioEncoder(endOfStream: Boolean) {
        val codec = audioCodec ?: return
        val bufferInfo = MediaCodec.BufferInfo()
        val timeoutUs = 10_000L

        while (true) {
            val outputBufferIndex = try { codec.dequeueOutputBuffer(bufferInfo, timeoutUs) } catch (e: Exception) { -1 }
            if (outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) break
            } else if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                synchronized(muxerLock) {
                    val muxer = mediaMuxer ?: return
                    val newFormat = codec.outputFormat
                    audioTrackIndex = muxer.addTrack(newFormat)
                    checkStartMuxerLocked()
                }
            } else if (outputBufferIndex >= 0) {
                val encodedData = codec.getOutputBuffer(outputBufferIndex)
                if (encodedData != null) {
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        bufferInfo.size = 0
                    }

                    if (bufferInfo.size != 0) {
                        synchronized(muxerLock) {
                            if (muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                mediaMuxer?.writeSampleData(audioTrackIndex, encodedData, bufferInfo)
                            } else {
                                pendingAudioSamples.add(SampleData(cloneBuffer(encodedData), cloneInfo(bufferInfo)))
                                checkStartMuxerLocked()
                            }
                        }
                    }

                    codec.releaseOutputBuffer(outputBufferIndex, false)

                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    fun stopRecording(): File? {
        if (!isRecording) return outputFile

        Log.i("ScreenRecorder", "Stopping screen & audio recording...")
        isRecording = false
        recordingFuture?.cancel(false)
        recordingFuture = null
        timeoutFuture?.cancel(false)
        timeoutFuture = null
        try {
            scheduler?.shutdownNow()
        } catch (e: Exception) {}
        scheduler = null

        // 1. Stop AudioRecord FIRST to unblock audioThread
        try {
            audioRecord?.stop()
        } catch (e: Exception) {
            Log.e("ScreenRecorder", "audioRecord.stop error: ${e.message}")
        }

        // 2. Wait for audio thread to finish
        try {
            audioThread?.join(1500)
        } catch (e: Exception) {}

        // 3. Drain remaining frames
        try {
            drainVideoEncoder(true)
            drainAudioEncoder(true)
        } catch (e: Exception) {
            Log.e("ScreenRecorder", "Drain on stop failed: ${e.message}")
        }

        // 4. Force start muxer if it didn't start yet, so buffered video samples are flushed
        synchronized(muxerLock) {
            if (!muxerStarted && videoTrackIndex >= 0) {
                audioTrackIndex = -1 // Force single track
                audioCodec = null
                audioRecord = null
                checkStartMuxerLocked()
            }
        }

        val file = outputFile
        val callback = onCompleteCallback
        cleanup()

        Log.i("ScreenRecorder", "Screen & Audio recording finished -> ${file?.absolutePath} (size: ${file?.length() ?: 0} bytes)")
        callback?.invoke(file)
        return file
    }

    private fun cleanup() {
        isRecording = false
        recordingFuture?.cancel(false)
        recordingFuture = null
        timeoutFuture?.cancel(false)
        timeoutFuture = null
        try {
            scheduler?.shutdownNow()
        } catch (e: Exception) {}
        scheduler = null

        try {
            inputSurface?.release()
        } catch (e: Exception) {}
        inputSurface = null

        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {}
        audioRecord = null

        try {
            videoCodec?.stop()
            videoCodec?.release()
        } catch (e: Exception) {}
        videoCodec = null

        try {
            audioCodec?.stop()
            audioCodec?.release()
        } catch (e: Exception) {}
        audioCodec = null

        try {
            synchronized(muxerLock) {
                if (muxerStarted) {
                    mediaMuxer?.stop()
                }
            }
            mediaMuxer?.release()
        } catch (e: Exception) {
            Log.e("ScreenRecorder", "MediaMuxer release error: ${e.message}")
        }
        mediaMuxer = null
        muxerStarted = false
        pendingVideoSamples.clear()
        pendingAudioSamples.clear()
    }
}
