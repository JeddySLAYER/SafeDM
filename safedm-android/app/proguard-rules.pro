# Règles R8 de l'application. Les modules publient les leurs via consumer-rules.pro.

# Guava (tiré par CameraX/ML Kit) référence une annotation de compilation absente à l'exécution.
-dontwarn com.google.j2objc.annotations.RetainedWith


# Les routes de navigation retrouvent ces énumérations par leur nom complet : renommées, l'app plante à l'ouverture.
-keep enum com.safedm.core.model.** { *; }
