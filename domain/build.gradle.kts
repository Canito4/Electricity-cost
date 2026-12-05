// Módulo de dominio: Kotlin/JVM puro. Contiene modelos, casos de uso e interfaces de repositorio.
// No depende de Android, así que sus tests corren en la JVM en segundos.
plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Anotación @Inject estándar (JSR-330) para que Hilt cree los casos de uso sin depender de Android.
    api(libs.javax.inject)
    // Solo para exponer Flow en las interfaces de repositorio.
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
