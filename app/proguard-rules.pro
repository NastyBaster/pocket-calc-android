# Nothing custom yet. Compose and AndroidX ship their own consumer rules.

# The theme and the sound mode are saved in SharedPreferences by their enum name and
# read back by comparing names, so those names are part of the on-disk format. The
# default optimize file already keeps values() and valueOf(); this keeps the names
# themselves and says why, so nobody "optimises" the enum out from under a saved
# preference and resets every user's theme.
-keepclassmembers enum com.nastybaster.pocketcalc.ui.CalcTheme {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    java.lang.String name();
}
-keepclassmembers enum com.nastybaster.pocketcalc.SoundMode {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    java.lang.String name();
}

