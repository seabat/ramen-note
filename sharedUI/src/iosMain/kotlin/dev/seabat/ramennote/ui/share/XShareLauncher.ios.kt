package dev.seabat.ramennote.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.seabat.ramennote.ui.gallery.SharedImage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.popoverPresentationController

actual class XShareLauncher {
    @OptIn(ExperimentalForeignApi::class)
    actual fun shareToX(text: String, image: SharedImage?) {
        val viewController = UIApplication.sharedApplication.keyWindow?.rootViewController
        if (viewController == null) {
            println("[RamenNote]: XShareLauncher: viewController is null")
            return
        }

        val items = mutableListOf<Any>()

        // テキストを追加
        items.add(text)

        // 画像がある場合はUIImageを追加
        if (image != null) {
            val imageBytes = image.toByteArray()
            if (imageBytes != null) {
                // ByteArrayからUIImageを作成
                val nsData =
                    imageBytes.usePinned { pinned ->
                        NSData.dataWithBytes(pinned.addressOf(0), imageBytes.size.toULong())
                    }
                val uiImage = UIImage.imageWithData(nsData)
                if (uiImage != null) {
                    items.add(uiImage)
                }
            }
        }

        // UIActivityViewControllerを作成して表示
        val activityViewController =
            UIActivityViewController(
                activityItems = items.toList(),
                applicationActivities = null
            )

        // iPad ではポップオーバーで表示されるため、起点となる sourceView がないと例外でアプリが終了する。
        // sourceRect は既定値（CGRectNull）のままにし、画面の回転やサイズ変更に追従させる。
        // 起点が画面全体で矢印の指す先がないため、矢印は表示しない。iPhone ではこの設定は使われない
        activityViewController.popoverPresentationController?.apply {
            sourceView = viewController.view
            permittedArrowDirections = 0uL
        }

        viewController.presentViewController(
            viewControllerToPresent = activityViewController,
            animated = true,
            completion = null
        )
    }
}

@Composable
actual fun createRememberedXShareLauncher(): XShareLauncher = remember { XShareLauncher() }
