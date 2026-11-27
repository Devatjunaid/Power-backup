// AGP 9 has Kotlin built in: the org.jetbrains.kotlin.android plugin must NOT be applied any more.
// The Compose compiler plugin version also sets the Kotlin version used by the build.
plugins {
    id("com.android.application") version "9.4.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.20" apply false
    id("com.google.devtools.ksp") version "2.3.6" apply false
}
