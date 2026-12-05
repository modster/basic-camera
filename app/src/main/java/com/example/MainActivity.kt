package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.OpticCameraViewModel
import com.example.ui.screens.CameraSettingsScreen
import com.example.ui.screens.CameraViewfinderScreen
import com.example.ui.screens.PhotoDetailScreen
import com.example.ui.screens.PhotoGalleryScreen
import com.example.ui.theme.OpticCameraTheme

private const val ROUTE_VIEWFINDER = "viewfinder"
private const val ROUTE_GALLERY = "gallery"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_DETAIL = "detail/{photoIndex}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            OpticCameraTheme {
                OpticCameraApp()
            }
        }
    }
}

@Composable
fun OpticCameraApp(
    viewModel: OpticCameraViewModel = viewModel(),
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_VIEWFINDER,
        enterTransition = { fadeIn(animationSpec = tween(180)) },
        exitTransition = { fadeOut(animationSpec = tween(180)) },
    ) {
        composable(route = ROUTE_VIEWFINDER) {
            CameraViewfinderScreen(
                viewModel = viewModel,
                onOpenGallery = {
                    navController.navigate(ROUTE_GALLERY) {
                        launchSingleTop = true
                    }
                },
                onOpenSettings = {
                    navController.navigate(ROUTE_SETTINGS) {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(
            route = ROUTE_GALLERY,
            enterTransition = {
                slideInHorizontally(initialOffsetX = { -it / 5 }, animationSpec = tween(220)) +
                    fadeIn(animationSpec = tween(180))
            },
            exitTransition = { fadeOut(animationSpec = tween(160)) },
            popExitTransition = {
                slideOutHorizontally(targetOffsetX = { -it / 5 }, animationSpec = tween(200)) +
                    fadeOut(animationSpec = tween(160))
            },
        ) {
            PhotoGalleryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onPhotoClick = { index ->
                    navController.navigate("detail/$index") {
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(
            route = ROUTE_DETAIL,
            arguments = listOf(
                navArgument("photoIndex") { type = NavType.IntType },
            ),
            enterTransition = {
                scaleIn(initialScale = 0.92f, animationSpec = tween(220)) +
                    fadeIn(animationSpec = tween(200))
            },
            popExitTransition = {
                scaleOut(targetScale = 0.92f, animationSpec = tween(180)) +
                    fadeOut(animationSpec = tween(160))
            },
        ) { backStackEntry ->
            val photoIndex = backStackEntry.arguments?.getInt("photoIndex") ?: 0
            PhotoDetailScreen(
                viewModel = viewModel,
                initialIndex = photoIndex,
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = ROUTE_SETTINGS,
            enterTransition = {
                slideInHorizontally(initialOffsetX = { it / 5 }, animationSpec = tween(220)) +
                    fadeIn(animationSpec = tween(180))
            },
            popExitTransition = {
                slideOutHorizontally(targetOffsetX = { it / 5 }, animationSpec = tween(200)) +
                    fadeOut(animationSpec = tween(160))
            },
        ) {
            CameraSettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
