package com.kora.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable object Splash
@Serializable object Welcome
@Serializable object Login
@Serializable object Register
@Serializable object Home
@Serializable object Settings
@Serializable object Profile
@Serializable object JoinGroup
@Serializable object Notifications
@Serializable object QrScanner
@Serializable data class GroupDetail(val grupoId: String, val nombreGrupo: String)
@Serializable data class GroupMembers(val grupoId: String)
@Serializable data class Tasks(val groupId: String, val groupName: String)
@Serializable data class TaskDetailMaestro(val groupId: String, val taskId: String)
@Serializable data class TaskDetailAlumno(val groupId: String, val taskId: String)
@Serializable data class Attendance(val groupId: String, val groupName: String)
@Serializable data class AttendanceHistory(val groupId: String, val groupName: String)
@Serializable data class AttendanceDetail(val groupId: String, val sessionId: String, val groupName: String)
