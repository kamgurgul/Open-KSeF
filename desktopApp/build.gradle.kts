import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm()

    sourceSets {
        jvmMain.dependencies {
            implementation(projects.shared)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.kgurgul.openksef.MainKt"
        // Skiko and the bundled SQLite driver load native libraries (restricted since JDK 24)
        jvmArgs += "--enable-native-access=ALL-UNNAMED"

        buildTypes.release.proguard {
            isEnabled.set(false)
        }

        // Ships an AOT cache (JEP 514) recorded during a training run of the packaged app; the app
        // quits itself in the training run. Requires packaging with JDK 25+ - the package is built
        // with the Gradle daemon JVM (gradle/gradle-daemon-jvm.properties).
        buildTypes.release.aot {
            mode = AotMode.AotPrebuild
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "OpenKSeF"
            packageVersion = providers.gradleProperty("releaseVersion").getOrElse("1.0.0")

            macOS {
                bundleID = "com.kgurgul.openksef"
                iconFile.set(project.file("icons/icon.icns"))

                val withNotarization = project.findProperty("macOsNotarization")
                    .toString()
                    .toBoolean()
                signing {
                    sign.set(withNotarization)
                    identity.set("Kamil Gurgul")
                }
            }
            windows { iconFile.set(project.file("icons/icon.ico")) }
            linux { iconFile.set(project.file("icons/icon.png")) }
        }
    }
}
