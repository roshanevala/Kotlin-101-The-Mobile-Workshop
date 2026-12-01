package workshop.studylab.shared

import io.ktor.client.engine.HttpClientEngineFactory

internal expect fun platformHttpEngine(): HttpClientEngineFactory<*>
