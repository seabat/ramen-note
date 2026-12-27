package dev.seabat.ramennote.ui.permission

import androidx.compose.runtime.Composable

expect class PermissionsLauncher(
    callback: PermissionCallback
) : PermissionHandler {
    @Composable
    override fun askPermission(permission: PermissionType)

    @Composable
    override fun isPermissionGranted(permission: PermissionType): Boolean
}

interface PermissionCallback {
    fun onPermissionStatus(permissionType: PermissionType, status: PermissionStatus)
}

@Composable
expect fun createRememberedPermissionsLauncher(callback: PermissionCallback): PermissionsLauncher

interface PermissionHandler {
    @Composable
    fun askPermission(permission: PermissionType)

    @Composable
    fun isPermissionGranted(permission: PermissionType): Boolean
}

@Composable
expect fun launchSettings()

/**
 * 設定アプリ（このアプリの設定画面）を開く関数を返す。
 * [launchSettings] はコンポーザブルとしてしか呼べないため、イベントハンドラから呼ぶときはこちらを使う。
 */
@Composable
expect fun rememberLaunchSettings(): () -> Unit
