package com.bestuzheff.foodcounter.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bestuzheff.foodcounter.data.settings.SettingsRepository
import com.bestuzheff.foodcounter.domain.model.Goals
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    fun finish(goals: Goals, onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.setGoals(goals)
            settingsRepository.completeOnboarding()
            onDone()
        }
    }

    fun skip(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.completeOnboarding()
            onDone()
        }
    }
}
