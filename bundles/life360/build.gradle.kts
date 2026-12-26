plugins {
    id("nexfusion.bundle")
}

android {
    namespace = "io.github.a092devs.nexfusion.patches.life360"

    lint {
        abortOnError = false
    }

    defaultConfig {
        applicationId = "io.github.a092devs.nexfusion.patches.life360"
        versionCode = 1
        versionName = "1.0.0"
        resourceConfigurations += listOf("en")
    }

    packaging {
        resources {
            excludes += listOf(
                "META-INF/**",
                "kotlin/**",
                "**.bin",
            )
        }
    }
}

nexfusionBundle {
    entry = "io.github.a092devs.nexfusion.life360.Life360Patches"
    author = "ENI"
    descriptionResource = "bundle_description"
    // 0x4e is taken by the core bundle, 0x51 by the example. Keep bundles loaded into
    // different apps from colliding anyway.
    resourcePackageId = 0x4c
    // Advisory only (BundleManifest.checkCompatibilityWarning) - it never blocks loading.
    // Declare the real manager series so the metadata tells the truth.
    compatibilitySeries = "5.1"
    minManagerVersion = ""
}

dependencies {
    // The patcher API, DexKit, the Kotlin stdlib and the Xposed APIs are provided by the
    // NexFusion module at runtime. Bundles must not ship their own copy.
    compileOnly(libs.nexfusion.patcher)
}
