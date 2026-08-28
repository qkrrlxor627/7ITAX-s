import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.ssafy.seveniTax"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ssafy.seveniTax"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    jvmToolchain(21)
}

// ---------------------------------------------------------------------------
// Firebase 설정 주입
//
// google-services 플러그인은 app/google-services.json 파일을 직접 파싱하므로
// API 키를 환경변수로 바로 넘길 수 없다. 대신 빌드 직전에 템플릿
// (google-services.json.template) + 환경변수로 해당 파일을 생성한다.
// 따라서 google-services.json 은 저장소에 커밋되지 않는다(.gitignore).
//
// 필요한 값 (환경변수 또는 FE/local.properties):
//   FIREBASE_API_KEY, FIREBASE_PROJECT_NUMBER, FIREBASE_PROJECT_ID,
//   FIREBASE_APP_ID, FIREBASE_STORAGE_BUCKET
// ---------------------------------------------------------------------------
fun firebaseProp(key: String): String {
    System.getenv(key)?.takeIf { it.isNotBlank() }?.let { return it }

    val localProperties = rootProject.file("local.properties")
    if (localProperties.exists()) {
        val props = Properties()
        localProperties.inputStream().use { props.load(it) }
        props.getProperty(key)?.takeIf { it.isNotBlank() }?.let { return it }
    }

    throw GradleException(
        "$key 가 설정되지 않았습니다. 환경변수로 넘기거나 FE/local.properties 에 추가하세요."
    )
}

val generateGoogleServicesJson by tasks.registering {
    val template = file("google-services.json.template")
    val output = file("google-services.json")

    inputs.file(template)
    outputs.file(output)
    outputs.upToDateWhen { false } // 환경변수가 바뀌면 항상 다시 생성

    doLast {
        output.writeText(
            template.readText()
                .replace("__FIREBASE_PROJECT_NUMBER__", firebaseProp("FIREBASE_PROJECT_NUMBER"))
                .replace("__FIREBASE_PROJECT_ID__", firebaseProp("FIREBASE_PROJECT_ID"))
                .replace("__FIREBASE_STORAGE_BUCKET__", firebaseProp("FIREBASE_STORAGE_BUCKET"))
                .replace("__FIREBASE_APP_ID__", firebaseProp("FIREBASE_APP_ID"))
                .replace("__FIREBASE_API_KEY__", firebaseProp("FIREBASE_API_KEY"))
        )
        logger.lifecycle("google-services.json 생성 완료: ${output.path}")
    }
}

tasks.named("preBuild") { dependsOn(generateGoogleServicesJson) }

// google-services 플러그인 태스크보다 반드시 먼저 실행되도록 명시적으로 연결
tasks.matching { it.name.matches(Regex("process.*GoogleServices")) }.configureEach {
    dependsOn(generateGoogleServicesJson)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Lifecycle + ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Retrofit + OkHttp
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    // WebView
    implementation(libs.androidx.webkit)

    // 보안 저장소
    implementation(libs.androidx.security.crypto)

    // 생체인증
    implementation(libs.androidx.biometric)

    // Gson
    implementation(libs.gson)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // Chart (Vico)
    implementation(libs.vico.compose.m3)

    // Image Loading (Coil)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil.svg)

    // CameraX
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    // ML Kit Barcode Scanning
    implementation(libs.mlkit.barcode.scanning)

    // ZXing (바코드 생성)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
