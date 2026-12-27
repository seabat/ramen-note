package dev.seabat.ramennote.ui.gallery

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import dev.seabat.ramennote.domain.util.logd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val CAPTURE_DIR_NAME = "camera"

/** 撮影画像を読み込むときの長辺の上限（px）。高解像度のカメラ画像をそのまま読み込むとメモリ不足になりうるため縮小する */
private const val MAX_DECODE_LONG_SIDE = 2048

actual class CameraLauncher actual constructor(
    private val onLaunch: () -> Unit
) {
    actual fun launch() {
        onLaunch()
    }
}

/**
 * カメラアプリ（ACTION_IMAGE_CAPTURE）で撮影する。
 *
 * 撮影はカメラアプリに任せるため、アプリ自身はカメラ権限を持たない（マニフェストで宣言しない）。
 * そのため [onPermissionDenied] は Android では呼ばれない。
 */
@Composable
actual fun createRememberedCameraLauncher(
    onResult: (SharedImage) -> Unit,
    onPermissionDenied: () -> Unit,
    onUnavailable: () -> Unit
): CameraLauncher {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)

    // カメラアプリの表示中にアプリのプロセスが破棄されても、戻ったときに撮影結果のファイルを読めるよう保存可能な状態で持つ
    var capturePath by rememberSaveable { mutableStateOf<String?>(null) }

    val takePictureLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { isSaved ->
            val path = capturePath ?: return@rememberLauncherForActivityResult
            capturePath = null
            val file = File(path)
            scope.launch {
                val bitmap =
                    withContext(Dispatchers.IO) {
                        // キャンセル時（isSaved == false）は読み込まずに一時ファイルを消すだけ
                        val decoded = if (isSaved) decodeCapturedImage(file) else null
                        file.delete()
                        decoded
                    }
                if (bitmap != null) {
                    currentOnResult(SharedImage(bitmap))
                }
            }
        }

    return remember(context, takePictureLauncher) {
        CameraLauncher {
            // 撮影中（カメラアプリの結果待ち）は2回目の起動を無視する（一時ファイルのパスが上書きされ、結果を読めなくなるため）
            if (capturePath != null) return@CameraLauncher
            val file = createCaptureFile(context)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            capturePath = file.absolutePath
            try {
                takePictureLauncher.launch(uri)
            } catch (e: ActivityNotFoundException) {
                logd(message = "カメラアプリが見つかりません: ${e.message}")
                capturePath = null
                file.delete()
                currentOnUnavailable()
            }
        }
    }
}

/** 撮影画像の保存先（キャッシュディレクトリ配下の一時ファイル。FileProvider の cache-path で公開される） */
private fun createCaptureFile(context: Context): File {
    val dir = File(context.cacheDir, CAPTURE_DIR_NAME).apply { mkdirs() }
    return File(dir, "capture_${System.currentTimeMillis()}.jpg")
}

/**
 * 撮影画像を長辺 [MAX_DECODE_LONG_SIDE] px 程度まで縮小して読み込み、EXIF の向きの情報に合わせて回転・反転する
 * （BitmapFactory は EXIF の向きを反映しないため）
 */
private fun decodeCapturedImage(file: File): Bitmap? {
    if (!file.exists() || file.length() == 0L) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options =
            BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight)
            }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        val orientation =
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        applyExifOrientation(bitmap, orientation)
    } catch (e: Exception) {
        logd(message = "撮影画像の読み込みに失敗しました: ${e.message}")
        null
    } catch (e: OutOfMemoryError) {
        logd(message = "撮影画像の読み込み中にメモリが不足しました: ${e.message}")
        null
    }
}

/** 長辺が [MAX_DECODE_LONG_SIDE] 以下になる最小の 2 のべき乗（BitmapFactory は 2 のべき乗に切り下げて扱うため） */
private fun calculateInSampleSize(width: Int, height: Int): Int {
    var sampleSize = 1
    while (maxOf(width, height) / sampleSize > MAX_DECODE_LONG_SIDE) {
        sampleSize *= 2
    }
    return sampleSize
}

/** EXIF の向き（回転・反転を含む8種類）に合わせて画像を変換する。変換が不要なら元の画像を返す */
@Suppress("MagicNumber")
private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(-90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
        else -> return bitmap
    }
    val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (transformed != bitmap) {
        bitmap.recycle()
    }
    return transformed
}
