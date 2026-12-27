package dev.seabat.ramennote.ui.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageOrientation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerEditedImage
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual class CameraLauncher actual constructor(
    private val onLaunch: () -> Unit
) {
    actual fun launch() {
        onLaunch()
    }
}

/**
 * UIImagePickerController のカメラで撮影する。
 *
 * カメラがない（シミュレータ等）ときは [onUnavailable]、カメラへのアクセスが許可されていないときは
 * [onPermissionDenied] を呼ぶ。
 */
@Composable
actual fun createRememberedCameraLauncher(
    onResult: (SharedImage) -> Unit,
    onPermissionDenied: () -> Unit,
    onUnavailable: () -> Unit
): CameraLauncher {
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnPermissionDenied by rememberUpdatedState(onPermissionDenied)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)

    // UIImagePickerController はデリゲートを弱参照で持つため、remember で保持し続ける
    val cameraDelegate =
        remember {
            object :
                NSObject(),
                UIImagePickerControllerDelegateProtocol,
                UINavigationControllerDelegateProtocol {
                override fun imagePickerController(
                    picker: UIImagePickerController,
                    didFinishPickingMediaWithInfo: Map<Any?, *>
                ) {
                    val image =
                        didFinishPickingMediaWithInfo[UIImagePickerControllerEditedImage] as? UIImage
                            ?: didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
                    picker.dismissViewControllerAnimated(true, null)
                    if (image != null) {
                        currentOnResult(SharedImage(image.normalizedOrientation()))
                    }
                }

                override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                    // キャンセル時は閉じるだけ（画面の状態は変えない）
                    picker.dismissViewControllerAnimated(true, null)
                }
            }
        }

    return remember {
        CameraLauncher {
            val cameraSourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
            if (!UIImagePickerController.isSourceTypeAvailable(cameraSourceType)) {
                currentOnUnavailable()
                return@CameraLauncher
            }
            val presentCamera = {
                val imagePicker = UIImagePickerController()
                imagePicker.setSourceType(cameraSourceType)
                // 画像選択と同じく、正方形に切り抜く設定に揃える
                imagePicker.setAllowsEditing(true)
                imagePicker.setDelegate(cameraDelegate)
                UIApplication.sharedApplication.keyWindow?.rootViewController?.presentViewController(
                    imagePicker,
                    true,
                    null
                )
            }
            when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
                AVAuthorizationStatusAuthorized -> presentCamera()
                AVAuthorizationStatusNotDetermined -> {
                    AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { isGranted ->
                        // コールバックは任意のスレッドで呼ばれるため、メインスレッドに戻してから画面を出す
                        dispatch_async(dispatch_get_main_queue()) {
                            if (isGranted) {
                                presentCamera()
                            } else {
                                currentOnPermissionDenied()
                            }
                        }
                    }
                }
                // 拒否（Denied）・制限（Restricted）
                else -> currentOnPermissionDenied()
            }
        }
    }
}

/**
 * 画像の向きの情報（imageOrientation）を反映した向き（.up）の画像に描き直す。
 * SharedImage は JPEG → Skia の変換で表示するため、向きの情報が失われても横倒しにならないようにする。
 */
@OptIn(ExperimentalForeignApi::class)
private fun UIImage.normalizedOrientation(): UIImage {
    if (imageOrientation == UIImageOrientation.UIImageOrientationUp) return this
    val format = UIGraphicsImageRendererFormat.defaultFormat()
    format.scale = scale
    val renderer = UIGraphicsImageRenderer(size = size, format = format)
    val (width, height) = size.useContents { width to height }
    return renderer.imageWithActions { _ ->
        drawInRect(CGRectMake(0.0, 0.0, width, height))
    }
}
