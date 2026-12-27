package com.example.di

import android.content.Context
import com.example.data.local.DevStudioDatabase
import com.example.data.local.SettingsRepository
import com.example.data.remote.GeminiClient
import com.example.data.remote.GitHubClient
import com.example.data.repository.ProjectRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: DevStudioDatabase by lazy {
        DevStudioDatabase.getInstance(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }

    val geminiClient: GeminiClient by lazy {
        GeminiClient()
    }

    val githubClient: GitHubClient by lazy {
        GitHubClient()
    }

    val projectRepository: ProjectRepository by lazy {
        ProjectRepository(
            dao = database.devStudioDao(),
            settingsRepository = settingsRepository,
            geminiClient = geminiClient,
            githubClient = githubClient
        )
    }
}
