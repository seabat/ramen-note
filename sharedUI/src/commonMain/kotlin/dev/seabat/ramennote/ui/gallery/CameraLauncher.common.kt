package dev.seabat.ramennote.ui.gallery

import androidx.compose.runtime.Composable

/**
 * OS 標準のカメラで撮影するランチャーを作る。
 *
 * 撮影をキャンセルしたときは、どのコールバックも呼ばない。
 *
 * @param onResult 撮影に成功したとき、撮影した画像を受け取る
 * @param onPermissionDenied カメラへのアクセスが許可されていないとき（拒否・制限）に呼ばれる
 * @param onUnavailable カメラ（Android ではカメラアプリ）がなく撮影できないときに呼ばれる
 */
@Composable
expect fun createRememberedCameraLauncher(
    onResult: (SharedImage) -> Unit,
    onPermissionDenied: () -> Unit,
    onUnavailable: () -> Unit
): CameraLauncher

expect class CameraLauncher(
    onLaunch: () -> Unit
) {
    fun launch()
}
