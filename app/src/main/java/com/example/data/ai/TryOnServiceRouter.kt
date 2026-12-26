package com.example.data.ai

/**
 * Resolves the active [VirtualTryOnEngine] based on [ApiConfigSnapshot].
 * Automatically activates [DemoModeTryOnService] whenever a key-requiring REST provider
 * has no API key configured so the entire app always runs smoothly without crashing.
 */
class TryOnServiceRouter(
    private val firebaseService: VirtualTryOnService,
    private val demoService: DemoModeTryOnService = DemoModeTryOnService()
) {
    fun resolve(config: ApiConfigSnapshot): VirtualTryOnEngine = when {
        config.provider == TryOnProvider.DEMO_MODE -> demoService
        config.provider == TryOnProvider.FIREBASE_AI && config.firebaseAvailable -> firebaseService
        config.provider == TryOnProvider.FIREBASE_AI -> demoService
        config.hasValidRestKey -> AiTryOnApiService(config)
        else -> demoService
    }
}
