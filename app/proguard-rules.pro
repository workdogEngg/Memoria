# Preserve line numbers and filenames for readable crash traces
-keepattributes SourceFile,LineNumberTable
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,Signature,InnerClasses,EnclosingMethod

# Preserve Kotlin metadata for Moshi KotlinJsonAdapterFactory reflection
-keep class kotlin.Metadata { *; }

# Keep Room entities/models and CardTransferManager JSON transfer DTOs
-keep class com.example.data.model.** { *; }
-keep class com.example.util.** { *; }

# Keep custom AppWidget provider & FileProvider entry points
-keep class com.example.widget.** { *; }
