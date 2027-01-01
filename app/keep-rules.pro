# Shrinking puts renamed classes into another package. Some of Kotlin's and AndroidX's classes may only be used from
# their own package, and when one of them moved and its parent didn't, the app crashed at the start:
# "IllegalAccessError: Class kotlin.collections.h extended by class jw is inaccessible".
# With this, every class stays in its package. It may still get a shorter name.
-keeppackagenames **
