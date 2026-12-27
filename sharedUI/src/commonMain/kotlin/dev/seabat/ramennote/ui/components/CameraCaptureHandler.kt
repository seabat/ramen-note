package dev.seabat.ramennote.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.seabat.ramennote.ui.components.alert.AppAlert
import dev.seabat.ramennote.ui.components.alert.AppTwoButtonAlert
import dev.seabat.ramennote.ui.gallery.SharedImage
import dev.seabat.ramennote.ui.gallery.createRememberedCameraLauncher
import dev.seabat.ramennote.ui.permission.rememberLaunchSettings
import org.jetbrains.compose.resources.stringResource
import ramennote.sharedui.generated.resources.Res
import ramennote.sharedui.generated.resources.camera_dialog_cancel_button
import ramennote.sharedui.generated.resources.camera_dialog_settings_button
import ramennote.sharedui.generated.resources.camera_permission_denied_message
import ramennote.sharedui.generated.resources.camera_unavailable_message

private sealed interface CameraDialogType {
    object Hidden : CameraDialogType

    object PermissionDenied : CameraDialogType

    object Unavailable : CameraDialogType
}

/**
 * カメラで撮影する関数を返す。権限がないとき・カメラが使えないときの案内ダイアログもここで表示する。
 *
 * 返す関数は画面のイベントハンドラ（ボタンの onClick 等）から呼ぶこと（コンポーザブル本体で呼ばない）。
 *
 * @param onImageCaptured 撮影に成功したとき、撮影した画像を受け取る
 */
@Composable
fun rememberCameraCapture(onImageCaptured: (SharedImage) -> Unit): () -> Unit {
    var dialogType by remember { mutableStateOf<CameraDialogType>(CameraDialogType.Hidden) }
    val launchSettings = rememberLaunchSettings()
    val cameraLauncher =
        createRememberedCameraLauncher(
            onResult = onImageCaptured,
            onPermissionDenied = { dialogType = CameraDialogType.PermissionDenied },
            onUnavailable = { dialogType = CameraDialogType.Unavailable }
        )

    when (dialogType) {
        CameraDialogType.Hidden -> {}

        CameraDialogType.PermissionDenied -> {
            AppTwoButtonAlert(
                message = stringResource(Res.string.camera_permission_denied_message),
                confirmButtonText = stringResource(Res.string.camera_dialog_settings_button),
                negativeButtonText = stringResource(Res.string.camera_dialog_cancel_button),
                onConfirm = {
                    dialogType = CameraDialogType.Hidden
                    launchSettings()
                },
                onNegative = {
                    dialogType = CameraDialogType.Hidden
                }
            )
        }

        CameraDialogType.Unavailable -> {
            AppAlert(
                message = stringResource(Res.string.camera_unavailable_message),
                onConfirm = {
                    dialogType = CameraDialogType.Hidden
                }
            )
        }
    }

    return remember(cameraLauncher) { { cameraLauncher.launch() } }
}
