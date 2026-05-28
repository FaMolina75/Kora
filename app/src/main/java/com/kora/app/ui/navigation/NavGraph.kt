package com.kora.app.ui.navigation

import androidx.compose.animation.*
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kora.app.ui.screens.auth.LoginScreen
import com.kora.app.ui.screens.auth.RegisterScreen
import com.kora.app.ui.screens.auth.SplashScreen
import com.kora.app.ui.screens.auth.WelcomeScreen
import com.kora.app.ui.screens.home.HomeScreen
import com.kora.app.ui.screens.settings.SettingsScreen
import com.kora.app.ui.screens.settings.ProfileScreen
import com.kora.app.ui.screens.groups.GroupDetailScreen
import com.kora.app.ui.screens.groups.GroupMembersScreen
import com.kora.app.ui.screens.groups.JoinGroupScreen
import com.kora.app.ui.screens.home.NotificationsScreen
import com.kora.app.ui.screens.groups.QrScannerScreen
import com.kora.app.ui.screens.tasks.TasksScreen
import com.kora.app.ui.screens.tasks.TaskDetailMaestroScreen
import com.kora.app.ui.screens.tasks.TaskDetailAlumnoScreen
import com.kora.app.ui.screens.groups.AttendanceScreen
import com.kora.app.ui.screens.groups.AttendanceHistoryScreen
import com.kora.app.ui.screens.groups.AttendanceDetailScreen

@Composable
fun NavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Splash,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() }
    ) {
        composable<Splash> { SplashScreen(navController) }
        composable<Welcome> { WelcomeScreen(navController) }
        composable<Login> { LoginScreen(navController) }
        composable<Register> { RegisterScreen(navController) }
        composable<Home> { HomeScreen(navController) }
        composable<Settings> { SettingsScreen(navController) }
        composable<Profile> { ProfileScreen(navController) }
        composable<JoinGroup> { JoinGroupScreen(navController) }
        composable<Notifications> { NotificationsScreen(navController) }
        composable<QrScanner> { QrScannerScreen(navController) }
        
        composable<GroupDetail> { backStackEntry ->
            val args: GroupDetail = backStackEntry.toRoute()
            GroupDetailScreen(navController, grupoId = args.grupoId, nombreGrupo = args.nombreGrupo)
        }
        
        composable<GroupMembers> { backStackEntry ->
            val args: GroupMembers = backStackEntry.toRoute()
            GroupMembersScreen(navController, grupoId = args.grupoId)
        }

        composable<Tasks> { backStackEntry ->
            val args: Tasks = backStackEntry.toRoute()
            TasksScreen(navController, groupId = args.groupId, groupName = args.groupName)
        }

        composable<TaskDetailMaestro> { backStackEntry ->
            val args: TaskDetailMaestro = backStackEntry.toRoute()
            TaskDetailMaestroScreen(navController, groupId = args.groupId, taskId = args.taskId)
        }

        composable<TaskDetailAlumno> { backStackEntry ->
            val args: TaskDetailAlumno = backStackEntry.toRoute()
            TaskDetailAlumnoScreen(navController, groupId = args.groupId, taskId = args.taskId)
        }

        composable<Attendance> { backStackEntry ->
            val args: Attendance = backStackEntry.toRoute()
            AttendanceScreen(navController, groupId = args.groupId, groupName = args.groupName)
        }

        composable<AttendanceHistory> { backStackEntry ->
            val args: AttendanceHistory = backStackEntry.toRoute()
            AttendanceHistoryScreen(navController, groupId = args.groupId, groupName = args.groupName)
        }

        composable<AttendanceDetail> { backStackEntry ->
            val args: AttendanceDetail = backStackEntry.toRoute()
            AttendanceDetailScreen(navController, groupId = args.groupId, sessionId = args.sessionId, groupName = args.groupName)
        }
    }
}
