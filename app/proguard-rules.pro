# Add project specific ProGuard rules here.

# --- AndroidX lifecycle ---------------------------------------------------
# ViewModel subclasses are instantiated REFLECTIVELY by AndroidViewModelFactory
# (Class.getConstructor(Application)). R8 full mode cannot see that call site
# and may strip the constructor -> crash on launch. Keep every constructor.
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# --- AppCompat per-app language -------------------------------------------
# Service declared in the manifest for locale persistence (Android 8-12).
-keep class androidx.appcompat.app.AppLocalesMetadataHolderService { *; }
