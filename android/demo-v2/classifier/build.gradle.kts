import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

dependencies {
    api(project(":tg1"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
}

// Accuracy report: ./gradlew :classifier:evaluate [--args="path/to/recording.csv ..."]
tasks.register<JavaExec>("evaluate") {
    group = "verification"
    description = "Prints the classifier's confusion matrix on simulated wearers, or on CSV recordings."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.talkglove.classifier.eval.EvaluateMain")
    workingDir = rootDir
}

// Streams recorded from the real firmware running on the virtual Nano (simulation/host).
tasks.test {
    systemProperty(
        "talkglove.firmwareSamples",
        projectDir.canonicalFile.resolve("../../../simulation/host/samples").canonicalPath,
    )
}
