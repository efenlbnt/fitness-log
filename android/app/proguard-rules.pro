# App-specific R8 rules for the release build.
#
# Intentionally empty: every library that needs rules ships them as consumer rules, verified in
# build/outputs/mapping/release/configuration.txt (Room: RoomDatabase subclasses; Hilt and hilt-work: entry points,
# @HiltWorker workers; WorkManager: worker constructors; Navigation and kotlinx.serialization: @Serializable route
# classes, their serializers and INSTANCE fields; Health Connect: its protobuf classes). The AboutLibraries
# raw/aboutlibraries resource survives resource shrinking because the code references R.raw.aboutlibraries directly.
# Add a rule here only for reflection the app itself does, with a comment why.
