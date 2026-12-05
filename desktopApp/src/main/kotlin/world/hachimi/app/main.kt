package world.hachimi.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.awt.SwingWindow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlin.system.exitProcess
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.skiko.OS
import org.jetbrains.skiko.hostOs
import org.koin.core.context.startKoin
import org.koin.plugin.module.dsl.module
import world.hachimi.app.di.JvmModule
import world.hachimi.app.i18n.AppEnvironment
import world.hachimi.app.logging.Logger
import world.hachimi.app.model.GlobalStore
import world.hachimi.app.model.Settings
import world.hachimi.app.player.DesktopMediaControls
import world.hachimi.app.ui.App
import world.hachimi.app.ui.component.CloseAskDialog
import world.hachimi.app.ui.design.HachimiPalette
import world.hachimi.app.ui.theme.JvmTheme
import world.hachimi.app.ui.theme.LocalWindow
import world.hachimi.app.ui.window.WindowFrame
import java.awt.Desktop
import java.awt.Dimension
import java.io.File


@OptIn(ExperimentalComposeUiApi::class, DelicateCoroutinesApi::class)
fun main() {
    val isTrainingRun = System.getProperty("compose.aot.training-run")?.toBoolean() == true

    System.setProperty("java.net.useSystemProxies", "true")
    // Packaged distributions place the Rust native library in compose.application.resources.dir;
    // expose it on jna.library.path so JNA loads it directly instead of extracting from a JAR.
    System.getProperty("compose.application.resources.dir")?.let { dir ->
        val existing = System.getProperty("jna.library.path")
        val updated = if (existing.isNullOrEmpty()) dir else "$dir${File.pathSeparator}$existing"
        System.setProperty("jna.library.path", updated)
    }

    Logger.d("main", "Starting application")
    val koin = startKoin {
        module<JvmModule>()
    }

    val global = koin.koin.get<GlobalStore>()
    val mediaControls = koin.koin.get<DesktopMediaControls>()

    // On macOS, Cmd+Q, Quit in the Dock menu and logging out don't close the window: AppKit asks the app to quit,
    // and the default handler calls System.exit() right away, so the code after application {} never runs.
    // Start the installer for a put-off update here too, then quit as before.
    if (!isTrainingRun && Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_QUIT_HANDLER)) {
        Desktop.getDesktop().setQuitHandler { _, response ->
            try {
                global.updates.onAppExit()
            } finally {
                response.performQuit()
            }
        }
    }

    // Return here after the last window closes instead of exiting, so the update installer can start
    application(exitProcessOnExit = false) {
        LaunchedEffect(Unit) {
            Logger.d("main", "Composer started")
            global.initialize()
        }
        LaunchedEffect(Unit) {
            // Initialize system media controls off the startup critical path so JNA/native loading
            // does not block window creation.
            withContext(Dispatchers.IO) {
                mediaControls.initialize()
            }
        }
        if (isTrainingRun) {
            LaunchedEffect(Unit) {
                // Allow initial composition, UI rendering, and async startup tasks to warm up classes
                // and JIT profiles before terminating the packaging AOT training run.
                delay(5_000)
                exitApplication()
            }
        }
        LaunchedEffect(Unit) {
            // The update installer runs once the app has quit
            global.updates.exitRequests.collect { exitApplication() }
        }
        val icon = painterResource(ResReexport.icon_vector)
        var showWindow by remember { mutableStateOf(true) }
        var showCloseAskDialog by remember { mutableStateOf(false) }
        var rememberCloseChoice by remember { mutableStateOf(false) }

        val windowState = rememberWindowState(size = DpSize(1200.dp, 800.dp))

        val restoreWindow = remember {
            {
                showWindow = true
                windowState.isMinimized = false
            }
        }
        DisposableEffect(Unit) {
            mediaControls.onRaise = restoreWindow
            onDispose { mediaControls.onRaise = null }
        }

        if (isNativeTraySupported && !isTrainingRun) AppEnvironment(global.settings.locale) {
            AppTray(
                icon = icon,
                player = global.player,
                onShowWindow = restoreWindow,
                onExit = ::exitApplication
            )
        }

        fun minimizeToTray() {
            showWindow = false
            GlobalScope.launch { // May be useless
                delay(1000)
                System.gc()
            }
        }

        fun onCloseRequest() {
            if (isNativeTraySupported) {
                when (global.settings.closeBehavior) {
                    Settings.CloseBehavior.EXIT -> exitApplication()
                    Settings.CloseBehavior.MINIMIZE_TO_TRAY -> minimizeToTray()
                    Settings.CloseBehavior.ASK -> {
                        rememberCloseChoice = false
                        showCloseAskDialog = true
                    }
                }
            } else {
                exitApplication()
            }
        }

        if (showWindow) SwingWindow(
            onCloseRequest = ::onCloseRequest,
            title = if (hostOs == OS.MacOS) "" else BuildKonfig.APP_NAME,
            state = windowState,
            icon = icon,
            init = { window ->
                window.minimumSize = Dimension(360, 700)
                if (hostOs == OS.MacOS) {
                    with(window.rootPane) {
                        putClientProperty("apple.awt.application.appearance", "system")
                        putClientProperty("apple.awt.transparentTitleBar", true)
                        putClientProperty("apple.awt.fullWindowContent", true)
                        putClientProperty("apple.awt.windowTitleVisible", false)
                    }
                }
            }
        ) {
            LaunchedEffect(Unit) {
                Logger.d("main", "Window created")
            }

            CompositionLocalProvider(LocalWindow provides window) {
                val darkMode = global.settings.darkMode ?: isSystemInDarkTheme()
                JvmTheme(darkMode = darkMode) {
                    PlatformWindowFrame(
                        windowState,
                        darkMode,
                        ::onCloseRequest
                    ) {
                        App(global)
                        if (showCloseAskDialog) CloseAskDialog(
                            onCancel = {
                                showCloseAskDialog = false
                            },
                            onMinimizeClick = {
                                if (rememberCloseChoice) {
                                    global.settings.updateCloseBehavior(Settings.CloseBehavior.MINIMIZE_TO_TRAY)
                                }
                                minimizeToTray()
                                showCloseAskDialog = false
                            },
                            onQuitClick = {
                                if (rememberCloseChoice) {
                                    global.settings.updateCloseBehavior(Settings.CloseBehavior.EXIT)
                                }
                                exitApplication()
                            },
                            rememberChoice = rememberCloseChoice,
                            onRememberChoiceChange = { rememberCloseChoice = it }
                        )
                    }
                }
            }
        }
    }

    // Install a downloaded update the user put off, so it lands before the next launch
    if (!isTrainingRun) {
        global.updates.onAppExit()
    }
    exitProcess(0)
}

@Composable
private fun PlatformWindowFrame(
    windowState: WindowState,
    darkMode: Boolean,
    onCloseRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    if (hostOs == OS.Windows) {
        WindowFrame(
            state = windowState,
            initialDarkMode = darkMode,
            backgroundColor = if (darkMode) HachimiPalette.backgroundDark else HachimiPalette.backgroundLight,
            onCloseRequest = onCloseRequest
        ) {
            content()
        }
    } else {
        content()
    }
}
