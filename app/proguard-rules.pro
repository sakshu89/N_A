# A_N ProGuard rules
-keep class ai.antigem.A_N.** { *; }
-keep class ai.antigem.A_N.model.** { *; }
-keep class ai.antigem.A_N.brain.** { *; }
-keep class ai.antigem.A_N.tool.** { *; }
-keep class ai.antigem.A_N.memory.** { *; }
-keep class ai.antigem.A_N.skill.** { *; }
-keep class ai.antigem.A_N.security.** { *; }
-keep class ai.antigem.A_N.automation.** { *; }
-keep class ai.antigem.A_N.provider.** { *; }

# Compose
-keep class androidx.compose.** { *; }
-keep class androidx.compose.material3.** { *; }

# Keep coroutines
-keep class kotlinx.coroutines.** { *; }