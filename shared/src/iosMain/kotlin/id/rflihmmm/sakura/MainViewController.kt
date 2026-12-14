package id.rflihmmm.sakura

import androidx.compose.ui.window.ComposeUIViewController
import id.rflihmmm.sakura.db.DatabaseDriverFactory
import id.rflihmmm.sakura.platform.AppIconController

fun MainViewController() = ComposeUIViewController {
    App(
        driverFactory = DatabaseDriverFactory(),
        appIconController = AppIconController(),
    )
}
