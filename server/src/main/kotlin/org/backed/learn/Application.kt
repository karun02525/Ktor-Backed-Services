package org.backed.learn

import io.ktor.http.content.PartData
import io.ktor.http.content.forEachPart
import io.ktor.http.content.streamProvider
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.application.*
import io.ktor.server.http.content.files
import io.ktor.server.http.content.static
import io.ktor.server.http.content.staticRootFolder
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.request.receiveMultipart
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.launch

fun main(){
    embeddedServer(Netty,
        port = 8080,
        host = "0.0.0.0",
        module = Application::module
    ).start(wait = true)
}

fun Application.module() {

    // 1. Start embedded broker first
    val broker = EmbeddedMqttBroker()
    broker.start()


    // 2. Connect Paho client to OUR broker (localhost)
  val mqtt = MqttService(brokerUrl = "tcp://localhost:1883")
  //connect and subscribe on startup
   mqtt.connect()
   mqtt.subscribe("sensors/#") //subscribe to all sensor topics
   mqtt.subscribe("commands/+") //single-level wildcard for commands

   install(ContentNegotiation) {
       json()
   }

    launch {
        for ((topic, payload) in mqtt.messageChannel) {
            println("📨 Received → topic=$topic  payload=$payload")
            //        ↑ this println goes to IntelliJ Run console
        }
    }

    routing {

        //Publish a message via http POST
        post("/mqtt/publish"){
            val req = call.receive<PublishRequest>()
            mqtt.publish(req.topic, req.message, req.qos)
            call.respond(mapOf("status" to "published", "topic" to req.topic))
        }

        //Subscribe to a new topic at runtime
        post("/mqtt/subscribe/{topic}") {
            val topic = call.parameters["topic"] ?: return@post call.respond(mapOf("error" to "Missing topic parameter"))
            mqtt.subscribe(topic)
            call.respond(mapOf("status" to "subscribed", "topic" to topic))
        }

        get("/health"){
            call.respond(mapOf(
                "status" to "ok",
                "broker" to "embedded",
                "port" to "1883"
            ))
        }

        // Image upload endpoint
        post("/upload") {
            val multipart = call.receiveMultipart()
            var fileName = ""

            multipart.forEachPart { part ->
                if (part is PartData.FileItem) {
                    fileName = "${System.currentTimeMillis()}_${part.originalFileName}"
                    val bytes = part.streamProvider().readBytes()
                    // Save to local folder
                    val file = java.io.File("uploads/$fileName")
                    file.parentFile?.mkdirs()
                    file.writeBytes(bytes)
                }
                part.dispose()
            }

            call.respond(mapOf(
                "url" to "http://192.168.0.37:8080/images/$fileName"
            ))
        }

        // Serve uploaded images
        static("/images") {
            staticRootFolder = java.io.File("uploads")
            files(".")
        }
    }

    monitor.subscribe(ApplicationStopped) {
        mqtt.disconnect()
        broker.stop()
    }
}