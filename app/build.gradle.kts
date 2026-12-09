plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val nubeNativeRoot = project.findProperty("nubeNativeRoot")?.toString() ?: ""
val nubecitaHostDir = project.findProperty("nubecitaHostDir")?.toString() ?: ""

android {
    namespace = "com.lixmodz.supermarioparty"
    compileSdk = 35

    sourceSets.getByName("main") {\n        // Optional, title-specific ARM64 host built from the pinned Nube-native tree.\n        if (nubecitaHostDir.isNotBlank()) jniLibs.srcDir(nubecitaHostDir)\n    }\n\n    defaultConfig {
        applicationId = "com.lixmodz.supermarioparty"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }

        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++17"
                arguments += "-DNUBE_NATIVE_ROOT=$nubeNativeRoot"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
