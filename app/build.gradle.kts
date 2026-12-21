plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.apiai.client"
    compileSdk = 36
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.apiai.client"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            versionNameSuffix = "-internal"
        }
        create("profile") {
            initWith(getByName("debug"))
            isDebuggable = false
            applicationIdSuffix = ".profile"
            versionNameSuffix = "-profile-internal"
        }
    }

    sourceSets["androidTest"].assets.srcDir("$projectDir/schemas")
    sourceSets["test"].resources.srcDir("$projectDir/schemas")
    sourceSets["profile"].java.srcDir("src/debug/java")
    sourceSets["profile"].res.srcDir("src/debug/res")
    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            it.maxHeapSize = "1024m"
            providers.gradleProperty("apiaiVisualEvidenceDir").orNull?.let { directory ->
                it.systemProperty("apiai.visualEvidenceDir", directory)
            }
            it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
    implementation(libs.datastore)
    implementation(libs.lifecycle.compose)
    implementation(libs.viewmodel.compose)
    androidTestImplementation(libs.room.testing)
    testImplementation(libs.robolectric)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.icons)
    implementation(libs.commonmark)
    implementation(libs.tables)
    testImplementation(libs.compose.test)
    testImplementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.test)
    androidTestImplementation(libs.android.runner)
}
