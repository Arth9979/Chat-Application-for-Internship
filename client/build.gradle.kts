plugins {
    kotlin("jvm")
    application
}

dependencies {
    implementation(project(":proto"))
    runtimeOnly("io.grpc:grpc-netty-shaded:1.84.1")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass = "com.example.chat.client.ChatClientKt"
    applicationName = "chat-client"
}