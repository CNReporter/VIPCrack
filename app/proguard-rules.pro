# The module does not enable shrinking or obfuscation. Keep this file as the
# place for rules if a custom release pipeline later turns minification on.
-keep class com.fuck.vipcrack.VIPCrackEntry { *; }
-keep class com.fuck.vipcrack.core.compat.** { *; }
-keep interface io.github.libxposed.api.** { *; }
