// Configuración de módulos y repositorios del proyecto WattCoste.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "WattCoste"

// :domain -> lógica de negocio pura en Kotlin (sin Android), con todos los cálculos.
include(":domain")

// :data -> persistencia (Room, DataStore) y red (Retrofit) que implementan los repositorios del dominio.
include(":data")

// :app -> interfaz Jetpack Compose, ViewModels y configuración de Hilt.
include(":app")
