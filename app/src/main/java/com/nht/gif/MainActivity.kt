package com.nht.gif

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Menu
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nht.gif.MySettings.INT_FILE_OPEN_WAY_13
import com.nht.gif.MySettings.INT_FILE_OPEN_WAY_DOCUMENT
import com.nht.gif.MySettings.INT_FILE_OPEN_WAY_GALLERY
import com.nht.gif.analytics.AnalyticsEvent
import com.nht.gif.analytics.ImportSource
import com.nht.gif.analytics.MediaType
import com.nht.gif.databinding.ActivityMainBinding
import com.nht.gif.share.ShareRouter
import com.nht.gif.share.SharedDestination
import com.nht.gif.toolbox.FileTools.copyToInputFileDir
import com.nht.gif.toolbox.Toolbox.enableDropFile
import com.nht.gif.toolbox.Toolbox.logRed
import com.nht.gif.toolbox.Toolbox.onClick
import com.nht.gif.toolbox.Toolbox.toast

class MainActivity : BaseActivity() {
  private val binding by lazy { ActivityMainBinding.inflate(layoutInflater) }

  private fun importFileTryCatch(
    @StringRes failureMessage: Int = R.string.import_file_failed_please_try,
    function: () -> Unit,
  ) {
    try {
      function.invoke()
    } catch (e: Exception) {
      logRed("importFileFailed", e)
      e.printStackTrace()
      runOnUiThread { toast(failureMessage) }
    }
  }

  /**
   * Copies the file at this URI into the app's input folder and records the import.
   *
   * @return the path of the copy. Nothing is recorded if the copy throws.
   */
  private fun Uri.importFile(source: ImportSource, type: MediaType): String =
    copyToInputFileDir().also {
      MyApplication.analytics.track(AnalyticsEvent.ImportCompleted(source, type))
    }

  private val arlImportVideoToGifDocument = registerForActivityResult(ActivityResultContracts.GetContent()) {
    it?.let { _ -> importFileTryCatch { VideoToGifActivity.start(this, it.importFile(ImportSource.PICKER, MediaType.VIDEO)) } }
  }
  private val arlImportVideoToGifElse = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
    it?.data?.data?.let { uri -> importFileTryCatch { VideoToGifActivity.start(this, uri.importFile(ImportSource.PICKER, MediaType.VIDEO)) } }
  }


  private val arlImportGifSplitDocument = registerForActivityResult(ActivityResultContracts.GetContent()) {
    it?.let { _ -> importFileTryCatch { GifSplitActivity.start(this, it.importFile(ImportSource.PICKER, MediaType.GIF)) } }
  }
  private val arlImportGifSplit13 = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
    it?.data?.data?.let { uri -> importFileTryCatch { GifSplitActivity.start(this, uri.importFile(ImportSource.PICKER, MediaType.GIF)) } }
  }
  private val arlImportGifToVideoDocument = registerForActivityResult(ActivityResultContracts.GetContent()) {
    it?.let { _ -> importFileTryCatch { GifToVideoActivity.start(this, it.importFile(ImportSource.PICKER, MediaType.GIF)) } }
  }
  private val arlImportGifToVideo13 = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
    it?.data?.data?.let { uri -> importFileTryCatch { GifToVideoActivity.start(this, uri.importFile(ImportSource.PICKER, MediaType.GIF)) } }
  }
  private val arlImportMvimgToGifDocument = registerForActivityResult(GetMotionPhotoContent()) {
    it?.let { _ -> importFileTryCatch { ImportMvimgActivity.start(this, it.importFile(ImportSource.PICKER, MediaType.PHOTO)) } }
  }
  private val arlImportMvimgToGif13 = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
    it?.data?.data?.let { uri -> importFileTryCatch { ImportMvimgActivity.start(this, uri.importFile(ImportSource.PICKER, MediaType.PHOTO)) } }
  }

  override fun onCreateIfEulaAccepted(savedInstanceState: Bundle?) {
    setContentView(binding.root)
    setSupportActionBar(binding.materialToolbar)
    binding.materialToolbar.subtitle = getString(R.string.version_X, BuildConfig.VERSION_NAME)
    binding.mcvVideoToGif.apply {
      onClick { importVideoToGif() }
      enableDropFile(this@MainActivity, "video/*") {
        VideoToGifActivity.start(
          this@MainActivity, it.importFile(ImportSource.DROP, MediaType.VIDEO)
        )
      }
    }
    binding.mcvGifSplit.apply {
      onClick { importForGifSplit() }
      enableDropFile(this@MainActivity, "image/gif") {
        GifSplitActivity.start(
          this@MainActivity, it.importFile(ImportSource.DROP, MediaType.GIF)
        )
      }
    }
    binding.mcvGifToVideo.apply {
      onClick { importForGifToVideo() }
      enableDropFile(this@MainActivity, "image/gif") {
        GifToVideoActivity.start(
          this@MainActivity, it.importFile(ImportSource.DROP, MediaType.GIF)
        )
      }
    }
    binding.mcvMvimgToVideo.apply {
      onClick { importForMvimgToGif() }
      enableDropFile(this@MainActivity, *ShareRouter.MOTION_PHOTO_TYPES.toTypedArray()) {
        ImportMvimgActivity.start(
          this@MainActivity, it.importFile(ImportSource.DROP, MediaType.PHOTO)
        )
      }
    }

    // A recreated screen still carries the original intent, which has already been imported.
    if (savedInstanceState == null) handleIncomingFile(intent)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingFile(intent)
  }

  /**
   * Imports the file that [intent] shares or asks to open, and shows the screen that handles it.
   *
   * Does nothing for an intent without a file, such as a launch from the home screen. A file that
   * cannot be read, or has an unsupported type, shows the import failure message.
   */
  private fun handleIncomingFile(intent: Intent) {
    @Suppress("DEPRECATION")
    val uri: Uri = intent.extras?.getParcelable(Intent.EXTRA_STREAM) ?: intent.data ?: return
    importFileTryCatch(R.string.shared_file_read_failed) {
      // The provider's type is exact, while the sender may declare only a wildcard.
      when (ShareRouter.route(contentResolver.getType(uri) ?: intent.type)) {
        SharedDestination.VIDEO ->
          VideoToGifActivity.start(this, uri.importFile(ImportSource.SHARE, MediaType.VIDEO))
        SharedDestination.GIF -> chooseGifDestination(uri)
        SharedDestination.MOTION_PHOTO ->
          ImportMvimgActivity.start(this, uri.importFile(ImportSource.SHARE, MediaType.PHOTO))
        SharedDestination.UNSUPPORTED -> toast(R.string.shared_file_read_failed)
      }
    }
  }

  /** Asks what to do with the shared GIF at [uri], then imports it for the chosen screen. */
  private fun chooseGifDestination(uri: Uri) {
    val choices = arrayOf(getString(R.string.gif_split), getString(R.string.gif_to_video))
    MaterialAlertDialogBuilder(this)
      .setItems(choices) { _, index ->
        importFileTryCatch(R.string.shared_file_read_failed) {
          val path = uri.importFile(ImportSource.SHARE, MediaType.GIF)
          if (index == 0) GifSplitActivity.start(this, path) else GifToVideoActivity.start(this, path)
        }
      }
      .show()
  }

  private fun importVideoToGif() {
    when (MySettings.fileOpenWay) {
      INT_FILE_OPEN_WAY_DOCUMENT -> arlImportVideoToGifDocument.launch("video/*")
      INT_FILE_OPEN_WAY_GALLERY -> arlImportVideoToGifElse.launch(Intent(
        Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI
      ).apply {
        type = "video/*"
      })

      INT_FILE_OPEN_WAY_13 -> arlImportVideoToGifElse.launch(Intent(MediaStore.ACTION_PICK_IMAGES).apply {
        type = "video/*"
      })
    }
  }

  private fun importForGifSplit(intFileOpenWay: Int = MySettings.fileOpenWay) {
    when (intFileOpenWay) {
      INT_FILE_OPEN_WAY_DOCUMENT -> arlImportGifSplitDocument.launch("image/gif")
      INT_FILE_OPEN_WAY_13 -> arlImportGifSplit13.launch(Intent(MediaStore.ACTION_PICK_IMAGES).apply {
        type = "image/gif"
      })

      else -> importForGifSplit(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) INT_FILE_OPEN_WAY_13 else INT_FILE_OPEN_WAY_DOCUMENT
      )
    }
  }

  private fun importForGifToVideo(intFileOpenWay: Int = MySettings.fileOpenWay) {
    when (intFileOpenWay) {
      INT_FILE_OPEN_WAY_DOCUMENT -> arlImportGifToVideoDocument.launch("image/gif")
      INT_FILE_OPEN_WAY_13 -> arlImportGifToVideo13.launch(Intent(MediaStore.ACTION_PICK_IMAGES).apply {
        type = "image/gif"
      })

      else -> importForGifToVideo(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) INT_FILE_OPEN_WAY_13 else INT_FILE_OPEN_WAY_DOCUMENT
      )
    }
  }

  private fun importForMvimgToGif(intFileOpenWay: Int = MySettings.fileOpenWay) {
    when (intFileOpenWay) {
      INT_FILE_OPEN_WAY_DOCUMENT -> arlImportMvimgToGifDocument.launch("image/*")
      // The system photo picker takes a single type, so it cannot be limited to JPEG and HEIC.
      INT_FILE_OPEN_WAY_13 -> arlImportMvimgToGif13.launch(Intent(MediaStore.ACTION_PICK_IMAGES).apply {
        type = "image/*"
      })

      else -> importForMvimgToGif(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) INT_FILE_OPEN_WAY_13 else INT_FILE_OPEN_WAY_DOCUMENT
      )
    }
  }

  override fun onCreateOptionsMenu(menu: Menu): Boolean {
    menuInflater.inflate(R.menu.toolbar_main, menu)
    return true
  }

  override fun onOptionsItemSelected(item: MenuItem): Boolean {
    when (item.itemId) {
      R.id.menu_item_about -> AboutActivity.start(this)
    }
    return true
  }

  /** [ActivityResultContracts.GetContent] limited to the types that can be Motion Photos. */
  private class GetMotionPhotoContent : ActivityResultContracts.GetContent() {
    override fun createIntent(context: Context, input: String): Intent =
      super.createIntent(context, input)
        .putExtra(Intent.EXTRA_MIME_TYPES, ShareRouter.MOTION_PHOTO_TYPES.toTypedArray())
  }

  companion object {
    fun start(context: Context) {
      context.startActivity(Intent(context, MainActivity::class.java))
    }
  }
}