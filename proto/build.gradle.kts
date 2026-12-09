plugins {
    kotlin("jvm")
    id("com.google.protobuf")
    `java-library`
}

// Keep these in step with the versions Spring Boot 4.2.0 manages for the server
val grpcVersion = "1.84.1"
val grpcKotlinVersion = "1.5.0"
val protobufVersion = "4.36.2"
val coroutinesVersion = "1.11.0"

dependencies {
    //java-library and api(...) instead of implementation(...). This module is a library used by server and client.
    //api means "anyone who depends on me also gets these". The server and client need the gRPC and protobuf classes
    // to use the generated code, so they're exposed. implementation would hide them.
    api("io.grpc:grpc-protobuf:$grpcVersion")
    api("io.grpc:grpc-stub:$grpcVersion")
    api("io.grpc:grpc-kotlin-stub:$grpcKotlinVersion")
    api("com.google.protobuf:protobuf-kotlin:$protobufVersion")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:$coroutinesVersion")
    compileOnly("org.apache.tomcat:annotations-api:6.0.53")
}

kotlin {
    jvmToolchain(21)
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:$protobufVersion"
    }
    plugins {
        create("grpc") { artifact = "io.grpc:protoc-gen-grpc-java:$grpcVersion" }
        create("grpckt") { artifact = "io.grpc:protoc-gen-grpc-kotlin:$grpcKotlinVersion:jdk8@jar" }
    }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                create("kotlin")
            }
            task.plugins {
                create("grpc")
                create("grpckt")
            }
        }
    }
}