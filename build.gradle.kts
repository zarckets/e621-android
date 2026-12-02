plugins {
    // AGP 9.4 supplies Kotlin itself (built-in Kotlin): there is no
    // org.jetbrains.kotlin.android plugin to apply any more. This is the same
    // toolchain the working Earbuddy project uses on this machine.
    id("com.android.application") version "9.4.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.20" apply false
    id("com.google.dagger.hilt.android") version "2.60.1" apply false
    id("com.google.devtools.ksp") version "2.3.12" apply false
}
