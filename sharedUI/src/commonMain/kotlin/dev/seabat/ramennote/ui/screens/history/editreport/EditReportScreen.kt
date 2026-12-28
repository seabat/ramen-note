package dev.seabat.ramennote.ui.screens.history.editreport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.skydoves.navgraph.annotations.NavDestination
import com.github.skydoves.navgraph.annotations.NavPreview
import dev.seabat.ramennote.domain.model.RunStatus
import dev.seabat.ramennote.ui.components.AppBar
import dev.seabat.ramennote.ui.components.AppProgressBar
import dev.seabat.ramennote.ui.components.PhotoSelectionHandler
import dev.seabat.ramennote.ui.components.alert.AppAlert
import dev.seabat.ramennote.ui.components.alert.AppTwoButtonAlert
import dev.seabat.ramennote.ui.components.button.MaxWidthButton
import dev.seabat.ramennote.ui.components.rememberCameraCapture
import dev.seabat.ramennote.ui.gallery.SharedImage
import dev.seabat.ramennote.ui.navigation.Screen
import dev.seabat.ramennote.ui.screens.componens.DateSelectItem
import dev.seabat.ramennote.ui.screens.componens.RamenField
import dev.seabat.ramennote.ui.screens.componens.ReportStarRatingItem
import dev.seabat.ramennote.ui.screens.componens.ShopDetailItem
import dev.seabat.ramennote.ui.screens.componens.ShopInputField
import dev.seabat.ramennote.ui.theme.RamenNoteTheme
import dev.seabat.ramennote.ui.util.LocalDateSaver
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ramennote.sharedui.generated.resources.Res
import ramennote.sharedui.generated.resources.editreport_delete_button
import ramennote.sharedui.generated.resources.editreport_edit_button
import ramennote.sharedui.generated.resources.report_delete_confirm
import ramennote.sharedui.generated.resources.report_header
import ramennote.sharedui.generated.resources.report_impressions
import ramennote.sharedui.generated.resources.report_shop_name
import kotlin.time.Instant

private sealed interface ErrorDialogType {
    object Hidden : ErrorDialogType

    data class DeleteConfirm(
        val reportId: Int
    ) : ErrorDialogType
}

@NavDestination(route = Screen.EditReport::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditReportScreen(
    reportId: Int,
    onBackClick: () -> Unit,
    viewModel: EditReportViewModelContract = koinViewModel<EditReportViewModel>()
) {
    val fullReport by viewModel.fullReport.collectAsState()

    // 入力欄はアクティビティの作り直し（カメラ表示中の構成変更・プロセス破棄）でも残るよう rememberSaveable で持つ。
    // レポートの値での初期化は、下の LaunchedEffect で一度だけ行う（作り直し後に入力済みの値を上書きしないため）
    var menuName by rememberSaveable { mutableStateOf(fullReport.menuName) }
    // 画像は大きいため保存しない（撮影画像はカメラランチャー側で復元される）
    var image by remember { mutableStateOf<SharedImage?>(null) }
    var reportedDate by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(fullReport.date) }
    var star by rememberSaveable { mutableStateOf(fullReport.star) }
    var impression by rememberSaveable { mutableStateOf(fullReport.impression) }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    val editedStatus by viewModel.editedStatus.collectAsState()
    val deletedStatus by viewModel.deletedStatus.collectAsState()

    var permissionEnabled by remember { mutableStateOf(false) }
    var errorDialogType by remember { mutableStateOf<ErrorDialogType>(ErrorDialogType.Hidden) }

    PhotoSelectionHandler(
        onImageSelected = { image = it },
        permissionEnabled = permissionEnabled,
        onPermissionEnabledChange = { permissionEnabled = it }
    )
    val launchCamera = rememberCameraCapture { image = it }

    LaunchedEffect(Unit) {
        viewModel.loadReport(reportId)
    }

    // fullReport が読み込まれたときに入力欄をレポートの値で初期化する。
    // 初期化済みのレポート ID を rememberSaveable で持ち、作り直し後に入力済みの値を上書きしない
    var lastInitializedReportId by rememberSaveable { mutableStateOf(0) }
    // 画像は保存しないため、初期化済みかどうかを作り直しで消える remember で別に持つ
    // （作り直し後に、保存済みの写真で画像を初期化し直すため）
    var lastImageInitializedReportId by remember { mutableStateOf(0) }
    LaunchedEffect(fullReport.id) {
        if (fullReport.id == 0) return@LaunchedEffect
        if (fullReport.id != lastInitializedReportId) {
            menuName = fullReport.menuName
            reportedDate = fullReport.date
            star = fullReport.star
            impression = fullReport.impression
            lastInitializedReportId = fullReport.id
        }
        // image が設定済みなら初期化しない（作り直し後の再表示で、レポートの読み込みより先に撮影結果が届いた場合に上書きしないため）
        if (fullReport.id != lastImageInitializedReportId && image == null) {
            image = fullReport.imageBytes?.let { imageBytes ->
                SharedImage(imageBytes)
            } ?: SharedImage()
            lastImageInitializedReportId = fullReport.id
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            AppBar(
                title = stringResource(Res.string.report_header),
                onBackClick = onBackClick
            )

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
            ) {
                // 店名
                ShopDetailItem(
                    label = stringResource(Res.string.report_shop_name),
                    value = fullReport.shopName
                )

                // 日付選択
                DateSelectItem(reportedDate) {
                    showDatePicker = true
                }

                // 評価
                ReportStarRatingItem(
                    star = star,
                    onValueChange = { star = it }
                )

                Spacer(modifier = Modifier.height(24.dp))

                RamenField(
                    menuName = menuName,
                    sharedImage = image,
                    enablePermission = { permissionEnabled = true },
                    onMenuValueChange = { menuName = it },
                    onCameraClick = launchCamera
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 感想
                ShopInputField(
                    label = stringResource(Res.string.report_impressions),
                    value = impression,
                    singleLine = false,
                    onValueChange = { impression = it }
                )

                Spacer(modifier = Modifier.weight(1f))

                BottomButtons(
                    onEditButtonClick = {
                        viewModel.editReport(
                            menuName = menuName,
                            reportedDate = reportedDate,
                            impression = impression,
                            shopId = fullReport.shopId,
                            image = image,
                            star = star
                        )
                    },
                    onDeleteButtonClick = {
                        errorDialogType = ErrorDialogType.DeleteConfirm(fullReport.id)
                    }
                )
            }
        }
        if (showDatePicker) {
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val millis = datePickerState.selectedDateMillis
                            if (millis != null) {
                                val date =
                                    Instant
                                        .fromEpochMilliseconds(millis)
                                        .toLocalDateTime(TimeZone.currentSystemDefault())
                                        .date
                                reportedDate = date
                            }
                            showDatePicker = false
                        }
                    ) { Text("OK") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }
        EditedStatus(
            status = editedStatus,
            onCompleted = {
                viewModel.setReportedStatusToIdle()
                onBackClick()
            },
            onErrorClosed = {
                viewModel.setReportedStatusToIdle()
            }
        )
        DeletedStatus(
            status = deletedStatus,
            onCompleted = {
                onBackClick()
                viewModel.setDeletedStatusToIdle()
            },
            onErrorClosed = {
                viewModel.setDeletedStatusToIdle()
            }
        )

        // エラーダイアログ
        when (val shouldShow = errorDialogType) {
            is ErrorDialogType.DeleteConfirm -> {
                AppTwoButtonAlert(
                    message = stringResource(Res.string.report_delete_confirm),
                    onConfirm = {
                        viewModel.deleteReport(shouldShow.reportId)
                        errorDialogType = ErrorDialogType.Hidden
                    },
                    onNegative = {
                        errorDialogType = ErrorDialogType.Hidden
                    }
                )
            }
            is ErrorDialogType.Hidden -> {
                // 何も表示しない
            }
        }
    }
}

@Composable
fun EditedStatus(
    status: RunStatus<Int>,
    onCompleted: () -> Unit,
    onErrorClosed: () -> Unit
) {
    when (status) {
        is RunStatus.Success -> {
            onCompleted()
        }
        is RunStatus.Error -> {
            AppAlert(
                message = "${status.message}",
                onConfirm = { onErrorClosed() }
            )
        }
        is RunStatus.Loading -> {
            AppProgressBar()
        }
        is RunStatus.Idle -> { /* Do nothing */ }
    }
}

@Composable
fun DeletedStatus(
    status: RunStatus<String>,
    onCompleted: () -> Unit,
    onErrorClosed: () -> Unit
) {
    when (status) {
        is RunStatus.Success -> {
            onCompleted()
        }
        is RunStatus.Error -> {
            AppAlert(
                message = "${status.message}",
                onConfirm = { onErrorClosed() }
            )
        }
        is RunStatus.Loading -> {
            AppProgressBar()
        }
        is RunStatus.Idle -> { /* Do nothing */ }
    }
}

@Composable
fun BottomButtons(
    onEditButtonClick: () -> Unit,
    onDeleteButtonClick: () -> Unit
) {
    Column {
        MaxWidthButton(text = stringResource(Res.string.editreport_edit_button)) {
            onEditButtonClick()
        }
        MaxWidthButton(text = stringResource(Res.string.editreport_delete_button)) {
            onDeleteButtonClick()
        }
    }
}

@NavPreview(route = Screen.EditReport::class, primary = true)
@Preview
@Composable
fun EditReportScreenPreview() {
    RamenNoteTheme {
        EditReportScreen(
            reportId = 1,
            onBackClick = { },
            viewModel = MockEditReportViewModel()
        )
    }
}
