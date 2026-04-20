package org.backed.learn

import io.moquette.broker.Server
import io.moquette.broker.config.MemoryConfig
import java.util.Properties

class EmbeddedMqttBroker {

    private val broker = Server()

    fun start() {
        val config = Properties().apply {
            setProperty("port", "1883")
            setProperty("host", "0.0.0.0")
            setProperty("allow_anonymous", "true")
            setProperty("persistence_enabled", "false")   // ✅ disable persistence
            setProperty("data_path", System.getProperty("java.io.tmpdir")) // ✅ use temp dir
         //   setProperty("persistent_store", "")  // in-memory, no file needed
        }

        broker.startServer(MemoryConfig(config))
        println("✅ Embedded MQTT Broker started on port 1883")
    }

    fun stop() {
        broker.stopServer()
        println("Embedded MQTT Broker stopped")
    }
}