package com.rajgarg.snapspend.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Home : NavKey

@Serializable
data object AddEdit : NavKey

@Serializable
data object Stats : NavKey

@Serializable
data object Settings : NavKey