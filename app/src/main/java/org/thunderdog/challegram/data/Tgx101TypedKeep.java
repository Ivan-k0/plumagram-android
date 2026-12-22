/*
 * This file is a part of PlumaGram (a mod of Telegram X).
 */
package org.thunderdog.challegram.data;

import androidx.annotation.NonNull;

import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.AppContext;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * The text being typed, kept on the phone in case the app goes down before the chat saves its draft (group 2026-12-22: a
 * long message lost in a crash; an edit is never saved as a draft at all). Written about once a second while typing, off
 * the main thread, gone as soon as the draft is saved or the text is sent. Only what an earlier run of the app left is
 * ever given back. Not used in secret chats.
 */
public final class Tgx101TypedKeep {
  private Tgx101TypedKeep () { }

  public static final class Kept {
    public final long editedMessageId; // 0 = a new message
    public final long savedAt;
    public final String text;

    private Kept (long editedMessageId, long savedAt, String text) {
      this.editedMessageId = editedMessageId;
      this.savedAt = savedAt;
      this.text = text;
    }
  }

  public interface Callback {
    void onKept (@NonNull Kept kept);
  }

  private static final int VERSION = 1;
  private static final long MAX_AGE_MS = 7 * 24 * 60 * 60 * 1000L;
  private static final long LAUNCH = System.currentTimeMillis();

  private static File file (String key) {
    return new File(new File(AppContext.get().getFilesDir(), "tgx101_typed"), key);
  }

  public static void save (String key, long editedMessageId, String text) {
    final long now = System.currentTimeMillis();
    Background.instance().post(() -> {
      File file = file(key), part = new File(file.getPath() + ".part");
      File dir = file.getParentFile();
      if (dir == null || (!dir.isDirectory() && !dir.mkdirs())) return;
      byte[] data = text.getBytes(java.nio.charset.Charset.forName("UTF-8"));
      try (DataOutputStream out = new DataOutputStream(new FileOutputStream(part))) {
        out.writeInt(VERSION);
        out.writeLong(LAUNCH);
        out.writeLong(now);
        out.writeLong(editedMessageId);
        out.writeInt(data.length);
        out.write(data);
      } catch (Throwable t) {
        part.delete();
        return;
      }
      if (!part.renameTo(file)) part.delete();
    });
  }

  public static void forget (String key) {
    Background.instance().post(() -> file(key).delete());
  }

  /** What an earlier run of the app left for this chat; the callback runs on the main thread, only when there is something */
  public static void take (String key, Callback callback) {
    Background.instance().post(() -> {
      File file = file(key);
      if (!file.exists()) return;
      Kept kept = null;
      try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {
        if (in.readInt() == VERSION) {
          if (in.readLong() == LAUNCH) return; // typed in this run: the chat has it itself
          long savedAt = in.readLong(), messageId = in.readLong();
          int length = in.readInt();
          if (length > 0 && length <= file.length()) {
            byte[] data = new byte[length];
            in.readFully(data);
            kept = new Kept(messageId, savedAt, new String(data, java.nio.charset.Charset.forName("UTF-8")));
          }
        }
      } catch (Throwable ignored) { }
      file.delete();
      if (kept == null || Math.abs(System.currentTimeMillis() - kept.savedAt) > MAX_AGE_MS) return;
      final Kept result = kept;
      UI.post(() -> callback.onKept(result));
    });
  }
}
