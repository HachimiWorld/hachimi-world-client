-dontwarn **
-keepattributes *

# Keep every class and member EXCEPT Material Icons Extended,
# so only unused icon classes in androidx.compose.material.icons.** are removed.
-keep class !androidx.compose.material.icons.** { *; }
