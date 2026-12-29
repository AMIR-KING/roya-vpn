@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.carbonvpn.app.ui.platform

import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable

@Composable
actual fun rememberAppSheetState(): SheetState = androidx.compose.material3.rememberBottomSheetState(androidx.compose.material3.SheetValue.Expanded, setOf(androidx.compose.material3.SheetValue.Hidden, androidx.compose.material3.SheetValue.Expanded))
