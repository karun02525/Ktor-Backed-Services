package org.backed.learn

import kotlinx.coroutines.channels.Channel
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallback
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

class MqttService(
    private val brokerUrl: String = "tcp://localhost:1883",
    private val clientId: String = "ktor-client-${System.currentTimeMillis()}"
) {

    private val persistence = MemoryPersistence()
    private val client = MqttClient(brokerUrl, clientId, persistence)

    //Channel to stream incoming messages as coroutine flow
    val messageChannel = Channel<Pair<String, String>>(Channel.UNLIMITED)


    //connect
    fun connect(){
        val options = MqttConnectOptions().apply {
            isCleanSession = true
            connectionTimeout = 10
            keepAliveInterval = 60
        }

        client.setCallback(object : MqttCallback {

            override fun connectionLost(cause: Throwable?) {
                println("Mqtt connection lost ${cause?.message}")
            }

            override fun messageArrived(topic: String, message: MqttMessage) {
               val payload = String(message.payload)
               println("Received on [$topic]: $payload")
               messageChannel.trySend(topic to payload)
            }

            override fun deliveryComplete(token: IMqttDeliveryToken?) {
                println("Message delivery: ${token?.messageId}")
            }
        })

      client.connect(options)
      println("Connected to MQTT broker: $brokerUrl")
    }

    //Publish
    fun publish(topic: String, payload: String, qos:Int = 1,retained: Boolean = false){

        val message = MqttMessage(payload.toByteArray()).apply {
            this.qos = qos
            isRetained = retained
        }
        client.publish(topic, message)
    }

    fun subscribe(topic: String, qos: Int = 1){
         client.subscribe(topic, qos)
        println("Subscribed to topic: $topic")
    }

    fun disconnect(){
        client.disconnect()
        messageChannel.close()
        println("Disconnected from MQTT broker")
    }


}