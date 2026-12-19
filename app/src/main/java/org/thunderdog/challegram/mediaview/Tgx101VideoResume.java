package org.thunderdog.challegram.mediaview;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.mediaview.data.MediaItem;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * TGx101: remembers where a video was left off in the media viewer, so reopening it
 * continues from there instead of starting over. Kept on disk for the last 90 videos (user 2026-12-11).
 */
public final class Tgx101VideoResume {
  // (user 2026-12-11 «вчера длинное видео сбилось» → «90 последних видео будет достаточно»): the places were kept in
  // memory only — the phone unloads the app in the background dozens of times a day, and every place but the last video's
  // was gone. Now the last 90 are kept on disk, under the file's lasting id (the file's number changes between starts)
  private static final int MAX_ENTRIES = 90;
  private static boolean loaded;

  private static android.content.SharedPreferences placesPrefs () {
    return org.thunderdog.challegram.unsorted.AppContext.get().getSharedPreferences("tgx101_video_places", android.content.Context.MODE_PRIVATE);
  }

  /** under positions' lock */
  private static void loadPlaces () {
    if (loaded) return;
    loaded = true;
    try {
      String all = placesPrefs().getString("places", null);
      if (all == null || all.isEmpty()) return;
      for (String line : all.split("\n")) {
        int tab = line.lastIndexOf('\t');
        if (tab <= 0) continue;
        try {
          positions.put(line.substring(0, tab), Long.parseLong(line.substring(tab + 1)));
        } catch (NumberFormatException ignored) { }
      }
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("video resume: places not read — " + t);
    }
  }

  /** under positions' lock; the map goes oldest first, so the order of use stays */
  private static void storePlaces () {
    StringBuilder b = new StringBuilder();
    for (Map.Entry<String, Long> e : positions.entrySet()) {
      if (b.length() > 0) b.append('\n');
      b.append(e.getKey()).append('\t').append(e.getValue());
    }
    placesPrefs().edit().putString("places", b.toString()).apply();
  }
  private static final long MIN_POSITION_MS = 3000;
  private static final long END_MARGIN_MS = 3000;

  private static final Map<String, Long> positions = new LinkedHashMap<String, Long>(16, .75f, true) {
    @Override
    protected boolean removeEldestEntry (Map.Entry<String, Long> eldest) {
      return size() > MAX_ENTRIES;
    }
  };

  private Tgx101VideoResume () { }

  // TGx101 (user 2026-11-27, mockup «Последнее видео», «делаем птичку»): the last video left unfinished — the bird's
  // «Досмотреть» opens it again from that place. Kept on disk: the phone unloads the app in the background
  public static final class Last {
    public final int account;
    public final long chatId, messageId, positionMs, durationMs;
    Last (int account, long chatId, long messageId, long positionMs, long durationMs) {
      this.account = account; this.chatId = chatId; this.messageId = messageId; this.positionMs = positionMs; this.durationMs = durationMs;
    }
  }

  private static android.content.SharedPreferences lastPrefs () {
    return org.thunderdog.challegram.unsorted.AppContext.get().getSharedPreferences("tgx101_last_video", android.content.Context.MODE_PRIVATE);
  }

  private static void tgx101RememberLast (MediaItem item, long positionMs, long durationMs) {
    long chatId = item.getSourceChatId(), messageId = item.getSourceMessageId();
    if (chatId == 0 || messageId == 0) return;
    android.content.SharedPreferences p = lastPrefs();
    boolean unfinished = positionMs >= MIN_POSITION_MS && (durationMs <= 0 || positionMs <= durationMs - END_MARGIN_MS);
    org.thunderdog.challegram.Tgx101Diag.mark("video resume: " + positionMs / 1000 + "/" + Math.max(0, durationMs) / 1000 + " s — " + (unfinished ? "kept for «Досмотреть»" : "not kept"));
    if (unfinished) {
      p.edit().putInt("account", item.tdlib().id()).putLong("chat", chatId).putLong("message", messageId)
        .putLong("position", positionMs).putLong("duration", durationMs).apply();
    } else if (p.getLong("chat", 0) == chatId && p.getLong("message", 0) == messageId) {
      p.edit().clear().apply(); // watched to the end: nothing left to finish
    }
  }

  @Nullable
  public static Last last () {
    android.content.SharedPreferences p = lastPrefs();
    long chatId = p.getLong("chat", 0), messageId = p.getLong("message", 0);
    if (chatId == 0 || messageId == 0) return null;
    return new Last(p.getInt("account", 0), chatId, messageId, p.getLong("position", 0), p.getLong("duration", 0));
  }

  public static void clearLast () {
    lastPrefs().edit().clear().apply();
    synchronized (Tgx101VideoResume.class) {
      lastFrame = null;
      lastFrameMessage = 0;
    }
    new java.io.File(org.thunderdog.challegram.unsorted.AppContext.get().getCacheDir(), FRAME_FILE).delete();
  }

  // (user 2026-12-19 «превью видео, чтобы было видно на кнопке, когда сворачивается в птичку»): the frame the video was
  // left at, small, kept with «Досмотреть» — the bird's button shows it (in memory, and in a file for after a restart)
  private static final String FRAME_FILE = "tgx101_last_video_frame.jpg";
  private static @Nullable android.graphics.Bitmap lastFrame;
  private static long lastFrameMessage;
  private static boolean lastFrameLoaded;

  /** the frame on screen as the video is left (from the player), for the bird's «Досмотреть» */
  public static void rememberFrame (@Nullable MediaItem item, @Nullable android.graphics.Bitmap frame) {
    if (item == null) return;
    long messageId = item.getSourceMessageId();
    if (messageId == 0) return;
    synchronized (Tgx101VideoResume.class) {
      lastFrame = frame;
      lastFrameMessage = messageId;
      lastFrameLoaded = true;
    }
    // (user 2026-12-19 «кадр пусть будет не тот, на котором остановили, а кадр из превью»): the video's own preview (its
    // cover or thumbnail, as the chat shows it) when it is on the device; the frame left at only without one
    org.thunderdog.challegram.loader.ImageFile preview = item.getPreviewImageFile();
    org.drinkless.tdlib.TdApi.File previewFile = preview != null ? preview.getFile() : null;
    final String previewPath = previewFile != null && previewFile.local != null && previewFile.local.isDownloadingCompleted ? previewFile.local.path : null;
    new Thread(() -> {
      android.graphics.Bitmap toFile = frame;
      if (previewPath != null) {
        try {
          android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
          o.inJustDecodeBounds = true;
          android.graphics.BitmapFactory.decodeFile(previewPath, o);
          int sample = 1;
          while (Math.min(o.outWidth, o.outHeight) / (sample * 2) >= 192) sample *= 2;
          o = new android.graphics.BitmapFactory.Options();
          o.inSampleSize = sample;
          android.graphics.Bitmap decoded = android.graphics.BitmapFactory.decodeFile(previewPath, o);
          if (decoded != null) {
            toFile = decoded;
            synchronized (Tgx101VideoResume.class) {
              if (lastFrameMessage == messageId) lastFrame = decoded;
            }
            org.thunderdog.challegram.Tgx101Diag.mark("video resume: the bird shows the video's preview " + decoded.getWidth() + "x" + decoded.getHeight());
          }
        } catch (Throwable t) {
          org.thunderdog.challegram.Tgx101Diag.mark("video resume: preview not read " + t);
        }
      } else {
        org.thunderdog.challegram.Tgx101Diag.mark("video resume: no preview on the device — the bird shows the frame left at");
      }
      if (toFile == null) return;
      java.io.File f = new java.io.File(org.thunderdog.challegram.unsorted.AppContext.get().getCacheDir(), FRAME_FILE);
      try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
        toFile.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out);
        lastPrefs().edit().putLong("frame_message", messageId).apply();
      } catch (Throwable t) {
        org.thunderdog.challegram.Tgx101Diag.mark("video resume: frame not kept " + t);
      }
    }, "tgx101-last-frame").start();
    if (frame != null) org.thunderdog.challegram.Tgx101Diag.mark("video resume: frame kept " + frame.getWidth() + "x" + frame.getHeight() + " for the bird");
  }

  /** the frame «Досмотреть» shows, null when the last video has none */
  public static @Nullable android.graphics.Bitmap lastFrame () {
    Last last = last();
    if (last == null) return null;
    synchronized (Tgx101VideoResume.class) {
      if (!lastFrameLoaded) {
        lastFrameLoaded = true;
        long message = lastPrefs().getLong("frame_message", 0);
        java.io.File f = new java.io.File(org.thunderdog.challegram.unsorted.AppContext.get().getCacheDir(), FRAME_FILE);
        if (message != 0 && f.exists()) {
          try {
            lastFrame = android.graphics.BitmapFactory.decodeFile(f.getPath());
            lastFrameMessage = message;
          } catch (Throwable ignored) { }
        }
      }
      return lastFrameMessage == last.messageId ? lastFrame : null;
    }
  }

  @Nullable
  private static String key (@Nullable MediaItem item) {
    if (item == null || item.getType() != MediaItem.TYPE_VIDEO || item.isSecret() || item.tdlib() == null) {
      return null;
    }
    org.drinkless.tdlib.TdApi.File file = item.getTargetFile();
    String lasting = file != null && file.remote != null && file.remote.uniqueId != null && !file.remote.uniqueId.isEmpty() ? file.remote.uniqueId : null;
    return item.tdlib().id() + ":" + (lasting != null ? lasting : "f" + item.getFileId());
  }

  /**
   * (user 2026-12-14 «почему у них ничего не прыгает»): a video not on the device — the post's copy can go on from the place
   * the viewer left only once that part is here: it's asked for from a bit before the place (its key frame), as it would
   * be by the copy streaming it
   */
  private static void tgx101FetchPlace (MediaItem item, long positionMs, long durationMs) {
    org.drinkless.tdlib.TdApi.File f = item.getTargetFile();
    if (f == null || positionMs <= 0 || durationMs <= 0 || f.local == null || f.local.isDownloadingCompleted || f.size <= 0) return;
    long fromMs = Math.max(0, positionMs - 3000);
    long offset = Math.max(0, (long) ((double) f.size * fromMs / durationMs));
    if (offset >= f.local.downloadOffset && offset < f.local.downloadOffset + f.local.downloadedPrefixSize) return; // here already
    // (user 2026-12-14 «да, ограничь»): only a piece around the place — ~15 s of the video, 1–8 MB — not the rest of a film
    long limit = Math.max(1L << 20, Math.min(8L << 20, (long) ((double) f.size * 15000 / durationMs)));
    item.tdlib().client().send(new org.drinkless.tdlib.TdApi.DownloadFile(f.id, 32, offset, limit, false), result -> {
      if (result instanceof org.drinkless.tdlib.TdApi.Error) org.thunderdog.challegram.Tgx101Diag.mark("viewer: couldn't ask for file " + f.id + " from " + offset + " B — " + ((org.drinkless.tdlib.TdApi.Error) result).message);
    });
    org.thunderdog.challegram.Tgx101Diag.mark("viewer: asks for file " + f.id + " from " + offset + " B, " + limit + " B (" + fromMs + " ms of " + durationMs + ") — the post goes on from " + positionMs + " ms");
  }

  static void save (@Nullable MediaItem item, long positionMs, long durationMs) {
    String key = key(item);
    if (key == null) {
      return;
    }
    tgx101RememberLast(item, positionMs, durationMs);
    // (user 2026-10-31): back in the feed or the post, the video goes on from where the viewer left it
    if (positionMs > 0) org.thunderdog.challegram.loader.gif.GifActor.tgx101SetPosition(item.getFileId(), positionMs);
    tgx101FetchPlace(item, positionMs, durationMs);
    synchronized (positions) {
      loadPlaces();
      Long before;
      if (positionMs < MIN_POSITION_MS || (durationMs > 0 && positionMs > durationMs - END_MARGIN_MS)) {
        before = positions.remove(key);
        if (before != null) storePlaces();
      } else {
        before = positions.put(key, positionMs);
        if (before == null || before != positionMs) storePlaces();
      }
    }
  }

  // (user 2026-10-30) once: the video opened from where it was playing by itself in the feed
  private static final Map<String, Long> startOnce = new java.util.HashMap<>();

  public static void startAt (@Nullable MediaItem item, long positionMs) {
    String key = key(item);
    if (key == null || positionMs <= 0) return;
    synchronized (startOnce) {
      startOnce.put(key, positionMs);
    }
  }

  // (user video 2026-11-10 11:18 «обложка мелькает в начале и в конце каждый раз»): the picture handed over each way —
  // the feed's frame to the viewer as it opens, the viewer's last frame back to the post as it closes. One of each is
  // enough: only one video opens at a time
  private static @Nullable String startFrameKey;
  private static @Nullable android.graphics.Bitmap startFrame;
  private static int backFrameFileId;
  private static @Nullable android.graphics.Bitmap backFrame;

  public static void startFrame (@Nullable MediaItem item, @Nullable android.graphics.Bitmap frame) {
    String key = key(item);
    synchronized (Tgx101VideoResume.class) {
      startFrameKey = key != null && frame != null ? key : null;
      startFrame = startFrameKey != null ? frame : null;
      startFrameAt = android.os.SystemClock.uptimeMillis();
    }
  }

  private static long startFrameAt;

  /** not used up: the viewer replaces the opened item with its own copy as it loads the chat's media around it, and the
   *  copy asks again — the frame stays for a few seconds, for any item of that video */
  static @Nullable android.graphics.Bitmap takeStartFrame (@Nullable MediaItem item) {
    String key = key(item);
    synchronized (Tgx101VideoResume.class) {
      if (key == null || !key.equals(startFrameKey)) return null;
      if (android.os.SystemClock.uptimeMillis() - startFrameAt > 5000) {
        startFrame = null;
        startFrameKey = null;
        return null;
      }
      return startFrame;
    }
  }

  // (user video 2026-11-10 12:35): the feed's post shows the video's own frame (its thumbnail), the viewer showed the
  // author's cover — every copy of the item the viewer makes as it loads the channel's media did, so the cover came up in
  // the middle of the opening and at the end of the closing. A video opened from the feed uses its own frame everywhere
  private static final java.util.Map<Integer, Long> noCover = new java.util.concurrent.ConcurrentHashMap<>();

  public static void skipCover (int videoFileId) {
    if (noCover.size() > 200) noCover.clear();
    noCover.put(videoFileId, android.os.SystemClock.uptimeMillis());
  }

  /** while the viewer opened from the feed is open (its copies of the item too) — the same video opened later from its
   *  channel keeps its cover, as its bubble there does (user video 2026-11-10 12:52) */
  public static boolean coverSkipped (int videoFileId) {
    return noCover.containsKey(videoFileId);
  }

  public static void clearSkippedCovers () {
    noCover.clear();
  }

  // (user 2026-11-19 «обложка мигнёт», recording 20:50): a post whose video doesn't play by itself shows its cover again —
  // the viewer's frame landed there and the cover came in over it six frames later. Posts tell which videos play in them
  private static final java.util.Map<Integer, Long> inline = new java.util.concurrent.ConcurrentHashMap<>();

  public static void markInline (int videoFileId) {
    if (inline.size() > 300) inline.clear();
    inline.put(videoFileId, android.os.SystemClock.uptimeMillis());
  }

  /** this video was drawn playing by itself in a post during the last minute */
  public static boolean playsInline (int videoFileId) {
    Long at = inline.get(videoFileId);
    return at != null && android.os.SystemClock.uptimeMillis() - at < 60000;
  }

  public static void backFrame (int fileId, @Nullable android.graphics.Bitmap frame) {
    synchronized (Tgx101VideoResume.class) {
      backFrameFileId = frame != null ? fileId : 0;
      backFrame = frame;
    }
  }

  public static @Nullable android.graphics.Bitmap takeBackFrame (int fileId) {
    synchronized (Tgx101VideoResume.class) {
      if (fileId == 0 || fileId != backFrameFileId) return null;
      android.graphics.Bitmap frame = backFrame;
      backFrame = null;
      backFrameFileId = 0;
      return frame;
    }
  }

  static long takeStart (@Nullable MediaItem item) {
    String key = key(item);
    if (key == null) return 0;
    synchronized (startOnce) {
      Long at = startOnce.remove(key);
      return at != null ? at : 0;
    }
  }

  /** where this video was left in the viewer (it'll go on from there), 0 if nowhere or that's turned off */
  public static long resumeAt (@Nullable MediaItem item) {
    return org.thunderdog.challegram.unsorted.Settings.instance().tgx101PlayerResume() ? get(item) : 0;
  }

  static long get (@Nullable MediaItem item) {
    String key = key(item);
    if (key == null) {
      return 0;
    }
    synchronized (positions) {
      loadPlaces();
      Long position = positions.get(key);
      return position != null ? position : 0;
    }
  }
}
