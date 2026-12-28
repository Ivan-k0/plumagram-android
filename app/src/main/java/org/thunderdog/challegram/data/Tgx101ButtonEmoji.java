/*
 * This file is a part of PlumaGram (a Telegram X fork)
 */
package org.thunderdog.challegram.data;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.loader.ImageReader;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * TGx101 (user 2026-12-08 22:33 «не отображаются кастомные эмодзи, в чём суть?»): bots give their keyboard buttons a
 * custom emoji icon (iconCustomEmojiId) and often only «-» or nothing as the text — the icon is the button. They were
 * never drawn, the buttons stood empty. This loads the icon's first frame once (webp, tgs or webm), keeps it in memory and
 * tells the waiting buttons to redraw.
 */
public final class Tgx101ButtonEmoji {
  private Tgx101ButtonEmoji () { }

  private static final int MAX_SIZE = 160;
  // (leaks report 2026-12-27) the icons were kept for good; the ones not drawn for long go, and load again when needed.
  // Not recycled: a button may be drawing one
  private static final int MAX_BYTES = 8 * 1024 * 1024;
  private static final long RETRY_AFTER_MS = 60_000L;
  private static final android.util.LruCache<Long, Bitmap> cache = new android.util.LruCache<Long, Bitmap>(MAX_BYTES) {
    @Override
    protected int sizeOf (Long id, Bitmap bitmap) {
      return bitmap.getByteCount();
    }
  };
  private static final HashMap<Long, Long> failedAt = new HashMap<>(); // tried again in a minute (it was never)
  private static final HashMap<Long, List<Runnable>> waiting = new HashMap<>();
  private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private static final Rect src = new Rect(), dst = new Rect();

  /** The icon when it is loaded; otherwise it starts loading and {@code onLoaded} runs on the UI thread once it is */
  public static @Nullable Bitmap get (Tdlib tdlib, long customEmojiId, @Nullable Runnable onLoaded) {
    if (customEmojiId == 0 || tdlib == null) return null;
    synchronized (cache) {
      Bitmap bitmap = cache.get(customEmojiId);
      if (bitmap != null) return bitmap;
      Long failed = failedAt.get(customEmojiId);
      if (failed != null && android.os.SystemClock.uptimeMillis() - failed < RETRY_AFTER_MS) return null;
      List<Runnable> list = waiting.get(customEmojiId);
      boolean start = list == null;
      if (start) waiting.put(customEmojiId, list = new ArrayList<>());
      if (onLoaded != null) list.add(onLoaded);
      if (!start) return null;
    }
    tdlib.send(new TdApi.GetCustomEmojiStickers(new long[] {customEmojiId}), (result, error) -> {
      TdApi.Sticker sticker = result != null && result.stickers.length > 0 ? result.stickers[0] : null;
      if (sticker == null) {
        finish(customEmojiId, null);
        return;
      }
      final TdApi.File file;
      final int kind; // 0 picture, 1 tgs, 2 webm
      switch (sticker.format.getConstructor()) {
        case TdApi.StickerFormatWebp.CONSTRUCTOR: file = sticker.sticker; kind = 0; break;
        case TdApi.StickerFormatTgs.CONSTRUCTOR: file = sticker.sticker; kind = 1; break;
        default: {
          // a webm's frame comes without its transparency — its still thumbnail, when it is a picture, is better
          TdApi.Thumbnail t = sticker.thumbnail;
          boolean picture = t != null && (t.format.getConstructor() == TdApi.ThumbnailFormatWebp.CONSTRUCTOR || t.format.getConstructor() == TdApi.ThumbnailFormatPng.CONSTRUCTOR);
          file = picture ? t.file : sticker.sticker;
          kind = picture ? 0 : 2;
          break;
        }
      }
      tdlib.send(new TdApi.DownloadFile(file.id, 16, 0, 0, true), (downloaded, error2) -> org.thunderdog.challegram.core.Media.instance().post(() -> {
        Bitmap bitmap = null;
        if (downloaded != null && downloaded.local.isDownloadingCompleted) {
          String path = downloaded.local.path;
          try {
            if (kind == 1) {
              bitmap = ImageReader.decodeLottieFrame(path, MAX_SIZE);
            } else if (kind == 2) {
              bitmap = ImageReader.decodeVideoFrame(path, MAX_SIZE);
            } else {
              BitmapFactory.Options options = new BitmapFactory.Options();
              options.inJustDecodeBounds = true;
              BitmapFactory.decodeFile(path, options);
              int sample = 1;
              while (Math.max(options.outWidth, options.outHeight) / (sample * 2) >= MAX_SIZE) sample *= 2;
              options.inJustDecodeBounds = false;
              options.inSampleSize = sample;
              bitmap = BitmapFactory.decodeFile(path, options);
            }
          } catch (Throwable ignored) { }
        }
        org.thunderdog.challegram.Tgx101Diag.mark("button emoji " + customEmojiId + ": " + (bitmap != null ? bitmap.getWidth() + "×" + bitmap.getHeight() : "not loaded") + ", format " + kind);
        finish(customEmojiId, bitmap);
      }));
    });
    return null;
  }

  private static void finish (long id, @Nullable Bitmap bitmap) {
    final List<Runnable> list;
    synchronized (cache) {
      if (bitmap != null) {
        cache.put(id, bitmap);
        failedAt.remove(id);
      } else {
        failedAt.put(id, android.os.SystemClock.uptimeMillis());
      }
      list = waiting.remove(id);
    }
    if (list != null && !list.isEmpty()) {
      UI.post(() -> {
        for (Runnable r : list) r.run();
      });
    }
  }

  /** Draws the icon centred at (cx, cy), {@code size} px square */
  public static void draw (Canvas c, Bitmap bitmap, int cx, int cy, int size, float alpha) {
    if (bitmap == null || bitmap.isRecycled()) return;
    src.set(0, 0, bitmap.getWidth(), bitmap.getHeight());
    float ratio = Math.min((float) size / bitmap.getWidth(), (float) size / bitmap.getHeight());
    int w = Math.round(bitmap.getWidth() * ratio), h = Math.round(bitmap.getHeight() * ratio);
    dst.set(cx - w / 2, cy - h / 2, cx - w / 2 + w, cy - h / 2 + h);
    paint.setAlpha((int) (255 * alpha));
    c.drawBitmap(bitmap, src, dst, paint);
  }

  /** An invisible label (nothing or zero-width characters): the icon alone is the button */
  public static boolean isPlaceholderText (@Nullable String text) {
    if (text == null) return true;
    String t = text.trim();
    // Only an invisible label leaves the icon alone: «-» and the like are shown next to it, as in the reference («👀 -»)
    return t.isEmpty() || t.replace("\u200B", "").replace("\u200C", "").replace("\u200D", "").replace("\u2060", "").isEmpty();
  }
}
