# R8 rules for ElderlyDialer (release builds).

# kotlinx.serialization: keep generated serializers of our @Serializable classes
# (e.g. SettingsMode stored as JSON in DataStore).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.example.elderlydialer.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.elderlydialer.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.elderlydialer.**$$serializer { *; }

# Enum names are persisted in settings (ThemeMode, SortMode, ...): keep them stable.
-keepclassmembers enum com.example.elderlydialer.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

# libphonenumber loads its metadata files by resource path.
-keep class com.google.i18n.phonenumbers.** { *; }
-dontwarn com.google.i18n.phonenumbers.**
