import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Módulo compartido con la paleta de colores de Uni's Barbers.
// - JVM (bytecode Java 17): lo consumen la APK (Kotlin/Android) y el escritorio (Java Swing).
// - JS: lo consume el sitio web en Kotlin/JS.
plugins {
    kotlin("multiplatform")
}

group = "com.unisbarbers"
version = "1.0.0"

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    js {
        browser {
            testTask { enabled = false } // las pruebas JS corren en Node, sin navegador
        }
        nodejs()
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
}
