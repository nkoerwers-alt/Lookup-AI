# Fenn release rules.
# Compose, Kotlin and AndroidX ship their own consumer rules, so this file
# only keeps the JSON model code that the admin screen reads by name.

-keepattributes Signature
-keepattributes *Annotation*

-keepclassmembers class com.lookupai.** {
    <fields>;
}
