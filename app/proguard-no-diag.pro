# TGx101 (group 2026-12-19 22:07 «даже без логов кажется тяжёлым»): in a build without the journal its 1400+ calls returned
# at once, but each one's text was put together first — in drawing, scrolling and keyboard paths, every frame. Here the
# calls and the text built for them are taken out of the build itself. Only for builds without -Ptgx101Diag=true.
-assumenosideeffects class org.thunderdog.challegram.Tgx101Diag {
  public static void mark(java.lang.String);
  public static void markRateHolders(java.lang.String);
  public static void markLayersOver(android.view.View, int, int, java.lang.String);
  public static void messageMade(long, long, java.lang.String);
  public static void messageRebuilt(long, long, java.lang.String, java.lang.String, long, int, int, int, int);
}
