# 小海豹桌宠 ProGuard 规则

# Keep 悬浮窗服务
-keep class com.chenmu.pet.PetFloatingService { *; }
-keep class com.chenmu.pet.SealPetView { *; }

# Kotlin
-dontwarn kotlin.**
-keep class kotlin.Metadata { *; }