package com.example.elderlydialer.ui.screens

import androidx.lifecycle.ViewModel
import com.example.elderlydialer.ui.screens.addedit.AddEditCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MainPagerViewModel @Inject constructor(
    val addEditCoordinator: AddEditCoordinator
) : ViewModel()