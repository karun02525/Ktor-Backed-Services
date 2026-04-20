package org.backed.learn

import kotlinx.serialization.Serializable

@Serializable
data class PublishRequest(
    val topic: String,
    val message: String,
    val qos: Int = 1,
)