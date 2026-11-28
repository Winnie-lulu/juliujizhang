# 保留 Glance 小组件相关类（反射 / RemoteViews 需要）
-keep class com.sauce.bubbleledger.widget.** { *; }
-keep class androidx.glance.appwidget.** { *; }
-keep class androidx.glance.** { *; }

# 数据模型（Bundle 序列化用不到，但保留可读的类名方便排查）
-keepclassmembers class com.sauce.bubbleledger.data.** { *; }

# Kotlin 协程
-dontwarn kotlinx.coroutines.**
