import java.net.HttpURLConnection
import java.net.URI
import java.util.zip.GZIPInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.calory.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.calory.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        noCompress += "tflite"
    }
    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/DEPENDENCIES",
                "/META-INF/LICENSE*",
                "/META-INF/NOTICE*",
                "/META-INF/*.kotlin_module",
                "/META-INF/versions/9/previous-compilation-data.bin",
                "/META-INF/versions/9/OSGI-INF/MANIFEST.MF",
                "/META-INF/INDEX.LIST",
            )
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // On-device food recognition (LiteRT, formerly TensorFlow Lite; 16 KB page size ready)
    implementation("com.google.ai.edge.litert:litert:1.4.0")

    // Official Anthropic SDK (Claude API) - optional "Claude" engine

    implementation("com.anthropic:anthropic-java:3.18.0")
}

// ---------------------------------------------------------------------------------------------
// On-device food model (Google AIY "food_V1" classifier, Apache 2.0, ~2,000 dishes).
// Downloaded once at build time into src/main/assets so the app works offline with no API key.
// ---------------------------------------------------------------------------------------------
val foodModelFile = layout.projectDirectory.file("src/main/assets/food_model.tflite").asFile
val foodLabelsFile = layout.projectDirectory.file("src/main/assets/food_labels.csv").asFile

val downloadFoodModel by tasks.registering {
    description = "Downloads the on-device food classifier and its labels if they are missing."
    outputs.files(foodModelFile, foodLabelsFile)
    doLast {
        fun fetch(url: String): ByteArray {
            var current = url
            repeat(8) {
                val conn = URI(current).toURL().openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 30_000
                conn.readTimeout = 120_000
                conn.setRequestProperty("User-Agent", "calory-ai-build")
                val code = conn.responseCode
                if (code in 300..399) {
                    current = URI(current).resolve(conn.getHeaderField("Location")).toString()
                    conn.disconnect()
                    return@repeat
                }
                if (code != 200) throw GradleException("HTTP $code from $current")
                return conn.inputStream.use { it.readBytes() }
            }
            throw GradleException("Too many redirects for $url")
        }

        fun isTflite(b: ByteArray) = b.size > 8 && String(b, 4, 4, Charsets.US_ASCII) == "TFL3"

        /** Pulls the first .tflite file out of a .tar.gz archive. */
        fun extractTflite(gz: ByteArray): ByteArray? {
            val tar = GZIPInputStream(gz.inputStream()).use { it.readBytes() }
            var pos = 0
            while (pos + 512 <= tar.size) {
                val name = String(tar, pos, 100, Charsets.US_ASCII).trimEnd('\u0000', ' ')
                if (name.isEmpty()) break
                val sizeStr = String(tar, pos + 124, 12, Charsets.US_ASCII).trim('\u0000', ' ')
                val size = if (sizeStr.isEmpty()) 0 else sizeStr.toLong(8).toInt()
                val start = pos + 512
                if (name.endsWith(".tflite")) return tar.copyOfRange(start, start + size)
                pos = start + ((size + 511) / 512) * 512
            }
            return null
        }

        foodModelFile.parentFile.mkdirs()
        if (!foodModelFile.exists() || !isTflite(foodModelFile.readBytes())) {
            val sources = listOf(
                "https://tfhub.dev/google/lite-model/aiy/vision/classifier/food_V1/1?lite-format=tflite",
                "https://www.kaggle.com/api/v1/models/google/aiy/tfLite/vision-classifier-food-v1/1/download",
            )
            var saved = false
            for (src in sources) {
                try {
                    val bytes = fetch(src)
                    val model = when {
                        isTflite(bytes) -> bytes
                        bytes.size > 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte() -> extractTflite(bytes)
                        else -> null
                    }
                    if (model != null && isTflite(model)) {
                        foodModelFile.writeBytes(model)
                        logger.lifecycle("Food model downloaded from $src (${model.size} bytes)")
                        saved = true
                        break
                    } else {
                        logger.warn("Unexpected content from $src (${bytes.size} bytes)")
                    }
                } catch (e: Exception) {
                    logger.warn("Could not download food model from $src: ${e.message}")
                }
            }
            if (!saved) throw GradleException(
                "Could not download the food model. Download food_V1 (TFLite) from " +
                    "https://www.kaggle.com/models/google/aiy and save it as $foodModelFile"
            )
        }
        if (!foodLabelsFile.exists() || foodLabelsFile.length() < 1000) {
            val csv = fetch("https://www.gstatic.com/aihub/tfhub/labelmaps/aiy_food_V1_labelmap.csv")
            foodLabelsFile.writeBytes(csv)
            logger.lifecycle("Food labels downloaded (${csv.size} bytes)")
        }
    }
}

tasks.named("preBuild") { dependsOn(downloadFoodModel) }
