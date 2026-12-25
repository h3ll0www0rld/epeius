import java.util.Properties

plugins {
    alias(libs.plugins.android.library)
}

val goApiLevel = 31
val targetNdkVersion = "30.0.16248370"

android {
    namespace = "com.epeius.core"
    ndkVersion = targetNdkVersion
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 31
        consumerProguardFiles("consumer-rules.pro")

        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

val buildGoCore = tasks.register<Exec>("buildGoCore") {
    group = "build"
    description = "Cross-compile Mihomo Go c-shared library (arm64-v8a)"

    val goSrcDir = file("src/main/golang")
    val outDir = file("src/main/jniLibs/arm64-v8a")
    val outSo = File(outDir, "libmihomo.so")
    val outHeader = File(outDir, "libmihomo.h")
    val localPropsFile = rootProject.file("local.properties")

    inputs.files(
        fileTree(goSrcDir) {
            include("*.go", "*.c", "*.h", "go.mod", "go.sum")
            exclude("*_test.go")
        }
    )
    inputs.property("goApiLevel", goApiLevel)
    inputs.property("ndkVersion", targetNdkVersion)
    outputs.file(outSo)

    workingDir = goSrcDir
    executable = "go"

    doFirst {
        outDir.mkdirs()

        val isWindows = System.getProperty("os.name").lowercase().contains("win")
        val goExeName = if (isWindows) "go.exe" else "go"
        val goRoot = System.getenv("GOROOT")
        val resolvedGo = if (!goRoot.isNullOrBlank()) {
            val candidate = File(goRoot, "bin/$goExeName")
            if (candidate.isFile) candidate.absolutePath else "go"
        } else {
            "go"
        }

        fun resolveSdkDir(): File? {
            if (localPropsFile.isFile) {
                val props = Properties()
                localPropsFile.inputStream().use { props.load(it) }
                val propSdk = props.getProperty("sdk.dir")
                if (!propSdk.isNullOrBlank()) {
                    val f = File(propSdk)
                    if (f.isDirectory) return f
                }
            }
            for (envName in listOf("ANDROID_HOME", "ANDROID_SDK_ROOT")) {
                val valDir = System.getenv(envName)
                if (!valDir.isNullOrBlank()) {
                    val f = File(valDir)
                    if (f.isDirectory) return f
                }
            }
            return null
        }

        fun resolveNdkDir(): File {
            for (envName in listOf("ANDROID_NDK_HOME", "ANDROID_NDK_ROOT")) {
                val envDir = System.getenv(envName)
                if (!envDir.isNullOrBlank()) {
                    val f = File(envDir)
                    if (f.isDirectory) return f
                }
            }
            val sdkDir = resolveSdkDir()
            if (sdkDir != null) {
                val exactNdk = File(sdkDir, "ndk/$targetNdkVersion")
                if (exactNdk.isDirectory) return exactNdk
                val ndkRoot = File(sdkDir, "ndk")
                val fallback = ndkRoot.listFiles()
                    ?.filter { it.isDirectory }
                    ?.maxByOrNull { it.name }
                if (fallback != null) return fallback
            }
            throw GradleException(
                "Android NDK not found. Set ANDROID_NDK_HOME/ANDROID_NDK_ROOT or install NDK $targetNdkVersion in your Android SDK."
            )
        }

        val ndkDir = resolveNdkDir()
        val clangName = "aarch64-linux-android$goApiLevel-clang" + if (isWindows) ".cmd" else ""
        val prebuiltDir = File(ndkDir, "toolchains/llvm/prebuilt")
        val clangFile = prebuiltDir.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedBy { it.name }
            ?.map { File(it, "bin/$clangName") }
            ?.firstOrNull { it.isFile }
            ?: throw GradleException(
                "NDK clang compiler '$clangName' not found under ${prebuiltDir.absolutePath}."
            )

        executable = resolvedGo
        args(
            "build",
            "-trimpath",
            "-tags", "with_gvisor,cmfa",
            "-ldflags", "-s -w",
            "-buildmode=c-shared",
            "-o", outSo.absolutePath,
            "."
        )
        environment(
            "GOOS" to "android",
            "GOARCH" to "arm64",
            "CGO_ENABLED" to "1",
            "CC" to clangFile.absolutePath,
            "CGO_LDFLAGS" to "-Wl,-z,max-page-size=16384"
        )
    }

    doLast {
        if (outHeader.exists()) {
            outHeader.delete()
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(buildGoCore)
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)
}
