# Compose and AndroidX ship their own consumer rules.

# Shizuku starts Power mode's shell service by class name, in a process of its own.
-keep class com.aether.launcher.system.ShellService { *; }
-keep class com.aether.launcher.system.IAetherShell { *; }
-keep class com.aether.launcher.system.IAetherShell$* { *; }
