pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SuperDeviceEcosystem"

include(":app")

// ---- Core modules ----
include(":core:common")
include(":core:designsystem")
include(":core:database")
include(":core:datastore")
include(":core:security")
include(":core:network")

// ---- Feature modules ----
include(":feature:pairing")
include(":feature:dashboard")
include(":feature:clipboard")
include(":feature:filetransfer")
include(":feature:notifications")
include(":feature:screenmirroring")
include(":feature:remotecontrol")
include(":feature:gallery")
include(":feature:fileexplorer")
include(":feature:continuity")
include(":feature:audio")
include(":feature:calling")
include(":feature:sms")
include(":feature:camera")
include(":feature:keyboardmouse")
include(":feature:presence")
include(":feature:automation")
include(":feature:hotspot")
