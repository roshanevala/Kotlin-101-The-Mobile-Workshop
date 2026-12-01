package workshop.studylab.shared

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.android.Android

internal actual fun platformHttpEngine(): HttpClientEngineFactory<*> = Android
