package com.pavlovus.gains.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pavlovus.gains.AppContainer
import com.pavlovus.gains.MainActivity
import com.pavlovus.gains.ui.history.ExerciseHistoryScreen
import com.pavlovus.gains.ui.history.HistoryScreen
import com.pavlovus.gains.ui.home.HomeScreen
import com.pavlovus.gains.ui.onboarding.ConsentScreen
import com.pavlovus.gains.ui.onboarding.SetupScreen
import com.pavlovus.gains.ui.plan.PlanEditorScreen
import com.pavlovus.gains.ui.workout.QuestionsScreen
import com.pavlovus.gains.ui.workout.ReadinessScreen
import com.pavlovus.gains.ui.workout.WorkoutScreen

private const val MOTION_MS = 260

object Routes {
    const val CONSENT = "consent"
    const val HOME = "home"
    const val SETUP = "setup"
    const val PLAN = "plan/{planId}"
    const val READINESS = "readiness/{planId}"
    const val WORKOUT = "workout?switch={switch}"
    const val QUESTIONS = "questions/{sessionId}"
    const val HISTORY = "history"
    const val EXERCISE_HISTORY = "history/{exerciseId}"

    fun plan(id: Long) = "plan/$id"
    fun readiness(planId: Long) = "readiness/$planId"
    fun workout(openSwitch: Boolean = false) = "workout?switch=$openSwitch"
    fun questions(sessionId: Long) = "questions/$sessionId"
    fun exerciseHistory(id: String) = "history/$id"
}

@Composable
fun GainsNavHost(container: AppContainer, openRequest: MainActivity.OpenRequest?, onOpenHandled: () -> Unit) {
    val nav = rememberNavController()
    val participant by container.participant.participantId.collectAsState()
    val start = if (participant == null) Routes.CONSENT else Routes.HOME

    // Taps on the lock-screen card or the "workout saved" notification land here.
    LaunchedEffect(openRequest, participant) {
        if (openRequest == null || participant == null) return@LaunchedEffect
        when (openRequest.target) {
            MainActivity.OPEN_WORKOUT -> nav.navigate(Routes.workout()) { launchSingleTop = true }
            MainActivity.OPEN_SWITCH -> nav.navigate(Routes.workout(openSwitch = true)) { launchSingleTop = true }
            MainActivity.OPEN_QUESTIONS -> openRequest.sessionId?.let { nav.navigate(Routes.questions(it)) }
        }
        onOpenHandled()
    }

    NavHost(
        navController = nav,
        startDestination = start,
        // Material shared-axis X: forward slides in from the right, back reverses it. Short and subtle,
        // because the app is used between sets and motion must never hold up the next tap.
        enterTransition = { slideInHorizontally(tween(MOTION_MS)) { it / 5 } + fadeIn(tween(MOTION_MS)) },
        exitTransition = { slideOutHorizontally(tween(MOTION_MS)) { -it / 5 } + fadeOut(tween(MOTION_MS / 2)) },
        popEnterTransition = { slideInHorizontally(tween(MOTION_MS)) { -it / 5 } + fadeIn(tween(MOTION_MS)) },
        popExitTransition = { slideOutHorizontally(tween(MOTION_MS)) { it / 5 } + fadeOut(tween(MOTION_MS / 2)) },
    ) {
        composable(Routes.CONSENT) {
            ConsentScreen(container) {
                nav.navigate(Routes.SETUP) { popUpTo(Routes.CONSENT) { inclusive = true } }
            }
        }
        composable(Routes.SETUP) {
            SetupScreen(onDone = {
                if (!nav.popBackStack()) nav.navigate(Routes.HOME)
            })
        }
        composable(Routes.HOME) {
            HomeScreen(
                container = container,
                onEditPlan = { nav.navigate(Routes.plan(it)) },
                onStartPlan = { nav.navigate(Routes.readiness(it)) },
                onOpenWorkout = { nav.navigate(Routes.workout()) },
                onAnswer = { nav.navigate(Routes.questions(it)) },
                onHistory = { nav.navigate(Routes.HISTORY) },
                onSetup = { nav.navigate(Routes.SETUP) },
            )
        }
        composable(Routes.PLAN, listOf(navArgument("planId") { type = NavType.LongType })) { entry ->
            PlanEditorScreen(container, entry.arguments!!.getLong("planId"), onDone = { nav.popBackStack() })
        }
        composable(Routes.READINESS, listOf(navArgument("planId") { type = NavType.LongType })) { entry ->
            ReadinessScreen(
                container = container,
                planId = entry.arguments!!.getLong("planId"),
                onBack = { nav.popBackStack() },
                onStarted = { nav.navigate(Routes.workout()) { popUpTo(Routes.HOME) } },
            )
        }
        composable(
            Routes.WORKOUT,
            listOf(navArgument("switch") { type = NavType.BoolType; defaultValue = false }),
        ) { entry ->
            WorkoutScreen(
                container = container,
                openSwitch = entry.arguments!!.getBoolean("switch"),
                onBack = { if (!nav.popBackStack()) nav.navigate(Routes.HOME) },
                onEnded = { sessionId ->
                    if (sessionId != null) {
                        nav.navigate(Routes.questions(sessionId)) { popUpTo(Routes.HOME) }
                    } else {
                        nav.popBackStack(Routes.HOME, inclusive = false)
                    }
                },
            )
        }
        composable(Routes.QUESTIONS, listOf(navArgument("sessionId") { type = NavType.LongType })) { entry ->
            QuestionsScreen(container, entry.arguments!!.getLong("sessionId")) {
                nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
            }
        }
        composable(Routes.HISTORY) {
            HistoryScreen(container, onBack = { nav.popBackStack() }, onExercise = { nav.navigate(Routes.exerciseHistory(it)) })
        }
        composable(Routes.EXERCISE_HISTORY) { entry ->
            ExerciseHistoryScreen(container, entry.arguments!!.getString("exerciseId")!!, onBack = { nav.popBackStack() })
        }
    }
}
