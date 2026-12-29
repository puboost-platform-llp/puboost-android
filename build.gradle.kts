plugins {
    id("com.android.library") version "8.5.2"
    kotlin("android") version "1.9.25"
    id("maven-publish")
}

group = "com.puboost"
version = "1.0.0"

android {
    namespace = "com.puboost"
    compileSdk = 34

    defaultConfig {
        minSdk = 21
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
        allWarningsAsErrors = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    publishing {
        singleVariant("release") { withSourcesJar() }
    }
}

dependencies {
    implementation("com.segment.analytics.kotlin:android:1.27.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test:core:1.6.1")
}

publishing {
    publications {
        register<MavenPublication>("release") {
            artifactId = "puboost-android"
            afterEvaluate { from(components["release"]) }
            pom {
                name.set("Puboost for Android")
                description.set("Sends your Android app's visits and events to Puboost.")
                url.set("https://www.puboost.com")
                licenses {
                    license {
                        name.set("MIT")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
            }
        }
    }
}
