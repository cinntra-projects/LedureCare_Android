# Release shrinking (R8). Most libraries ship their own consumer rules; these cover what they do not.

# Keep line numbers for readable crash reports; the mapping file de-obfuscates them in Play Console.
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*,Exceptions
-renamesourcefileattribute SourceFile

# --- kotlinx.serialization: serializers are looked up by name at runtime ---
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.cinntra.ledurecare.**$$serializer { *; }
-keepclassmembers class com.cinntra.ledurecare.** {
    *** Companion;
}
-keepclasseswithmembers class com.cinntra.ledurecare.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Retrofit: service interfaces and their generic return types ---
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keep interface com.cinntra.ledurecare.**.*Api { *; }

# --- The PDF writer lives in package android.print to reach package-private print callbacks ---
-keep class android.print.WebViewPdfWriter { *; }
-keep class android.print.** { *; }

# --- Warnings from optional dependencies that are not on the Android classpath ---
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
