plugins {
    id("com.android.library")
}

android {
    namespace = "tr.hizli.tv"
    compileSdk = 36

    defaultConfig {
        minSdk = 23
        buildConfigField("String", "TV_URL", "\"https://onureroz.com/indirmeler/turk/index.m3u\"")
        buildConfigField("String", "FILM_URL", "\"\"")
        buildConfigField("String", "RADIO_URL", "\"https://all.api.radio-browser.info/m3u/stations/search?countrycode=TR&order=votes&reverse=true&hidebroken=true&limit=150\"")
        buildConfigField("int", "VERSION_CODE", "14")
        buildConfigField("String", "VERSION_NAME", "\"1.1.3\"")
        buildConfigField("String", "UPDATE_REPO", "\"\"")
        buildConfigField("boolean", "NAVI", "false")
        buildConfigField("String", "YT_CHANNEL", "\"\"")
        consumerProguardFiles("consumer-rules.pro")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(files("../app/libs/aauto.aar"))
    implementation("androidx.car.app:app:1.8.0-rc01")
    implementation("androidx.work:work-runtime:2.9.1")
    implementation("androidx.core:core:1.13.1")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-datasource-rtmp:1.4.1")
}
