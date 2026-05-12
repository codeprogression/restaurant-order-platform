plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.shadow)
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.dropwizard.core)
    implementation(libs.dropwizard.jdbi3)
    implementation(libs.flyway.core)
    implementation(libs.flyway.postgres)
    implementation(libs.postgresql)
    implementation(libs.pulsar.client)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.jdbi.core)
    implementation(libs.jdbi.kotlin)
    implementation(libs.jdbi.sqlobject)
    implementation(libs.jdbi.kotlin.sqlobject)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.dropwizard.testing)
    testImplementation(libs.testcontainers.core)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.testcontainers.pulsar)
    testImplementation(libs.testcontainers.junit)

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

application {
    mainClass = "com.codeprogression.rop.RestaurantOrderPlatformAppKt"
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

tasks.register<JavaExec>("generateOrders") {
    description = "Publish sample order events to local Pulsar for smoke testing"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.codeprogression.rop.scripts.GenerateOrdersKt")
}

tasks.shadowJar {
    mergeServiceFiles()
    archiveBaseName.set("restaurant-order-platform")
    archiveClassifier.set("")
    archiveVersion.set("")
    manifest {
        attributes("Main-Class" to "com.codeprogression.rop.RestaurantOrderPlatformAppKt")
    }
}
