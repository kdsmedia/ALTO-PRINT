package com.altomedia.altoprint.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.altomedia.altoprint.ui.components.UpdatePromptHost
import com.altomedia.altoprint.ui.screens.AboutScreen
import com.altomedia.altoprint.ui.screens.CodesScreen
import com.altomedia.altoprint.ui.screens.ContactScreen
import com.altomedia.altoprint.ui.screens.DashboardScreen
import com.altomedia.altoprint.ui.screens.DisclaimerScreen
import com.altomedia.altoprint.ui.screens.DocumentPrintScreen
import com.altomedia.altoprint.ui.screens.FileManagerScreen
import com.altomedia.altoprint.ui.screens.HistoryScreen
import com.altomedia.altoprint.ui.screens.OtaScreen
import com.altomedia.altoprint.ui.screens.PdfBuilderScreen
import com.altomedia.altoprint.ui.screens.PhotoPrintScreen
import com.altomedia.altoprint.ui.screens.PrinterStatusScreen
import com.altomedia.altoprint.ui.screens.PrintPreviewScreen
import com.altomedia.altoprint.ui.screens.PrintSettingsScreen
import com.altomedia.altoprint.ui.screens.PrivacyPolicyScreen
import com.altomedia.altoprint.ui.screens.QueueScreen
import com.altomedia.altoprint.ui.screens.ScanEditorScreen
import com.altomedia.altoprint.ui.screens.ScannerScreen
import com.altomedia.altoprint.ui.screens.SettingsScreen
import com.altomedia.altoprint.ui.screens.UsbScreen

object Routes {
    const val DASHBOARD = "dashboard"
    const val USB = "usb"
    const val STATUS = "status"
    const val PHOTO = "photo"
    const val DOCUMENT = "document"
    const val PDF_PRINT = "pdfprint"
    const val PREVIEW = "preview"
    const val PRINT_SETTINGS = "printsettings"
    const val SCANNER = "scanner"
    const val SCAN_EDITOR = "scaneditor"
    const val PDF_BUILDER = "pdfbuilder"
    const val FILES = "files"
    const val QUEUE = "queue"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val CODES = "codes"
    const val OTA = "ota"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
    const val DISCLAIMER = "disclaimer"
    const val CONTACT = "contact"
}

@Composable
fun AltoprintNavHost() {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()

    NavHost(navController = nav, startDestination = Routes.DASHBOARD) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(onNavigate = { route -> nav.navigate(route) })
        }
        composable(Routes.USB) {
            UsbScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.STATUS) {
            PrinterStatusScreen(
                onBack = { nav.popBackStack() },
                onOpenUsb = { nav.navigate(Routes.USB) }
            )
        }
        composable(Routes.PHOTO) {
            PhotoPrintScreen(
                onBack = { nav.popBackStack() },
                onPreview = { nav.navigate(Routes.PREVIEW) }
            )
        }
        composable(Routes.DOCUMENT) {
            DocumentPrintScreen(
                onBack = { nav.popBackStack() },
                onPreview = { nav.navigate(Routes.PREVIEW) }
            )
        }
        composable(Routes.PDF_PRINT) {
            DocumentPrintScreen(
                onBack = { nav.popBackStack() },
                onPreview = { nav.navigate(Routes.PREVIEW) },
                pdfOnly = true
            )
        }
        composable(Routes.PREVIEW) {
            PrintPreviewScreen(
                onBack = { nav.popBackStack() },
                onNavigate = { route ->
                    if (route == Routes.QUEUE) {
                        nav.navigate(Routes.QUEUE) {
                            popUpTo(Routes.DASHBOARD)
                        }
                    } else {
                        nav.navigate(route)
                    }
                }
            )
        }
        composable(Routes.PRINT_SETTINGS) {
            PrintSettingsScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.SCANNER) {
            ScannerScreen(
                onBack = { nav.popBackStack() },
                onOpenEditor = { nav.navigate(Routes.SCAN_EDITOR) }
            )
        }
        composable(Routes.SCAN_EDITOR) {
            ScanEditorScreen(
                onBack = { nav.popBackStack() },
                onPreview = { nav.navigate(Routes.PREVIEW) }
            )
        }
        composable(Routes.PDF_BUILDER) {
            PdfBuilderScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.FILES) {
            FileManagerScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.QUEUE) {
            QueueScreen(
                onBack = { nav.popBackStack() },
                onHistory = { nav.navigate(Routes.HISTORY) }
            )
        }
        composable(Routes.HISTORY) {
            HistoryScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onNavigate = { route -> nav.navigate(route) }
            )
        }
        composable(Routes.CODES) {
            CodesScreen(
                onBack = { nav.popBackStack() },
                onPreview = { nav.navigate(Routes.PREVIEW) }
            )
        }
        composable(Routes.OTA) {
            OtaScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.ABOUT) {
            AboutScreen(
                onBack = { nav.popBackStack() },
                onNavigate = { route -> nav.navigate(route) }
            )
        }
        composable(Routes.PRIVACY) {
            PrivacyPolicyScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.DISCLAIMER) {
            DisclaimerScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.CONTACT) {
            ContactScreen(onBack = { nav.popBackStack() })
        }
    }
    if (backStackEntry?.destination?.route != Routes.OTA) {
        UpdatePromptHost(onOpenOta = { nav.navigate(Routes.OTA) })
    }
}
