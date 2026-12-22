plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(11)
}

application {
    mainClass.set("com.example.qaz.desktop.QazDesktopMainKt")
    applicationName = "qaz-gemstone-desktop"
}

dependencies {
    implementation(project(":shared-contracts"))
    testImplementation(libs.junit)
}
