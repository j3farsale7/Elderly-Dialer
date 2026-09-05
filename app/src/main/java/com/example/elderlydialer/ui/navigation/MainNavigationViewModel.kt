package com.example.elderlydialer.ui.navigation

import androidx.lifecycle.ViewModel
import com.example.elderlydialer.telecom.CallManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MainNavigationViewModel @Inject constructor(
    val callManager: CallManager
) : ViewModel()