# Il codice è open source: niente offuscamento, si riduce solo la dimensione.
-dontobfuscate

# SQLCipher usa JNI: le classi native devono restare com'è.
-keep class net.zetetic.database.** { *; }
-keepclassmembers class net.zetetic.database.** { native <methods>; }
