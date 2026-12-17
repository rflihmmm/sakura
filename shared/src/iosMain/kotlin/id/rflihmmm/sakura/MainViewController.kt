package id.rflihmmm.sakura

import androidx.compose.ui.window.ComposeUIViewController
import id.rflihmmm.sakura.db.DatabaseDriverFactory

fun MainViewController() = ComposeUIViewController {
    App(
        driverFactory = DatabaseDriverFactory(),
    )
}
