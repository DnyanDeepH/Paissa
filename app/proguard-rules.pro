# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Preserve Room database, entities, DAOs, and generated implementations
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Preserve manifest-registered Activities, Home Screen Widget Provider, and BroadcastReceivers
-keep class com.example.MainActivity { *; }
-keep class com.example.widget.** { *; }
-keep class com.example.reminder.** { *; }

# Preserve ViewModel and Factory classes created via ViewModelProvider
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class com.example.ui.viewmodel.PaisaViewModelFactory { *; }

# Preserve BiometricPrompt callbacks and FragmentActivity compatibility
-keep class androidx.biometric.** { *; }

