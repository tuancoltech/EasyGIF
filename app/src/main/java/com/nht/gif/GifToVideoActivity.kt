package com.nht.gif

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.nht.gif.MyApplication.Companion.appContext
import com.nht.gif.MyConstants.EXTRA_GIF_PATH
import com.nht.gif.MyConstants.FFMPEG_COMMAND_PREFIX_FOR_ALL_AN
import com.nht.gif.analytics.AnalyticsEvent
import com.nht.gif.analytics.ExportFormat
import com.nht.gif.review.MmkvReviewStore
import com.nht.gif.toolbox.FileTools
import com.nht.gif.toolbox.FileTools.createNewFile
import com.nht.gif.toolbox.MediaTools.getVideoDurationMsByFFmpeg
import com.nht.gif.toolbox.Toolbox.constraintBy
import com.nht.gif.toolbox.Toolbox.getExtra
import com.nht.gif.toolbox.Toolbox.keepScreenOn
import com.nht.gif.toolbox.Toolbox.logRed
import com.nht.gif.toolbox.Toolbox.toast
import com.nht.gif.ui.VideoToGifProgressScreen
import com.nht.gif.ui.theme.EasyGifTheme
import kotlin.concurrent.thread
import kotlin.math.roundToInt

class GifToVideoActivity : BaseActivity() {
  private val inputGifPath by lazy { intent.getExtra<String>(EXTRA_GIF_PATH) }
  private var taskThread: Thread? = null
  private var taskQuitOrFailed = false
  private val convertingTitle by lazy { mutableStateOf(getString(R.string.converting_to_video_0_percent)) }
  private val convertingProgress by lazy { mutableStateOf<Int?>(0) }

  override fun onCreateIfEulaAccepted(savedInstanceState: Bundle?) {
    setFinishOnTouchOutside(false)
    onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
      override fun handleOnBackPressed() {
        quitOrFailed(getString(R.string.cancelled))
      }
    })
    setContent {
      EasyGifTheme {
        VideoToGifProgressScreen(
          title = convertingTitle.value,
          progress = convertingProgress.value,
          onClose = { quitOrFailed(getString(R.string.cancelled)) },
        )
      }
    }
    MyApplication.analytics.track(AnalyticsEvent.ExportStarted(ExportFormat.MP4))
    taskThread = thread { performTranscode() }
  }

  private fun performTranscode() {
    keepScreenOn(true)
    val duration = getVideoDurationMsByFFmpeg(inputGifPath)
    if (duration == null) {
      MyApplication.analytics.track(AnalyticsEvent.ExportFailed(ExportFormat.MP4))
      quitOrFailed(getString(R.string.unable_to_load_gif))
      return
    }

    val videoUri = createNewFile(FileTools.FileName(inputGifPath).nameWithoutExtension, "mp4")
    val command =
      "$FFMPEG_COMMAND_PREFIX_FOR_ALL_AN -i \"$inputGifPath\" " + "-c:v libx264 -crf 23 -preset veryslow -pix_fmt yuv420p " + "-vf pad=\"width=ceil(iw/2)*2:height=ceil(ih/2)*2\" -movflags +faststart " + // reference: https://stackoverflow.com/a/53024964
        FFmpegKitConfig.getSafParameterForWrite(appContext, videoUri)!!
    logRed("command", command)
    FFmpegKit.executeAsync(command, {
      when {
        it.returnCode.isValueSuccess && !taskQuitOrFailed -> {
          MyApplication.analytics.track(AnalyticsEvent.ExportSucceeded(ExportFormat.MP4))
          MmkvReviewStore.successCount++
          FileSavedActivity.start(this, videoUri)
          finish()
        }

        it.returnCode.isValueError -> {
          MyApplication.analytics.track(AnalyticsEvent.ExportFailed(ExportFormat.MP4))
          runOnUiThread { toast(R.string.gif_to_video_conversion_failed) }
          finish()
        }
      }
    }, {
      logRed("logcallback", it.message.toString())
    }, {
      val progress = (it.time * 100 / duration).roundToInt().constraintBy(0..99)
      runOnUiThread {
        convertingTitle.value = getString(R.string.converting_to_video_d_percent, progress)
        convertingProgress.value = progress
      }
    })
  }

  private fun quitOrFailed(toastText: String?) {
    runOnUiThread {
      taskQuitOrFailed = true
      toastText?.let { toast(it) }
      FFmpegKit.cancel()
      FFmpegKitConfig.clearSessions()
      taskThread?.interrupt()
      finish()
    }
  }

  override fun onDestroy() {
    keepScreenOn(false)
    super.onDestroy()
  }

  companion object {
    fun start(context: Context, gifPath: String) =
      context.startActivity(Intent(context, GifToVideoActivity::class.java).apply {
        putExtra(EXTRA_GIF_PATH, gifPath)
      })
  }
}