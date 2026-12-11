package org.thunderdog.challegram.mediaview;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.SystemClock;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.loader.gif.GifActor;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.tool.Paints;

/**
 * TGx101 (user 2026-12-11 «должен быть один плеер везде, он должен везде работать одинаково и по одной и той же логике»):
 * one set of rules for a video shown by itself in a list — a chat's bubble («Блоки», «Журнал», chats) and a feed's post
 * («Газета») — around the media viewer, as the reference keeps one preview and one viewer for every list:
 * <ul>
 *   <li>opening: from the start, or from where it was left in the viewer (Tgx101VideoResume); never from where the
 *   preview played to by itself — opened again, the viewer starts on the frame the preview stands on</li>
 *   <li>closing: the viewer's last frame stands in the preview until its own video is there; a preview that doesn't
 *   play by itself keeps it</li>
 * </ul>
 * Before, the bubble and the feed's post each had their own copy of this.
 */
public final class Tgx101InlineVideo {
  private Tgx101InlineVideo () { }

  /** frameNo of a preview that shows nothing of its own (not playing: autoplay off, not loaded) */
  public static final long NO_FRAME = -2;

  private static final long PLAYING_WAIT_MS = 3000;

  /** What one preview stands on after the viewer closed into it. UI thread */
  public static final class Hold {
    private final String where;
    private @Nullable Bitmap frame;
    private int fileId;
    private long since, startFrameNo, target, lastFrameNo;

    public Hold (String where) {
      this.where = where;
    }

    public void reset () {
      frame = null;
    }

    /**
     * Called on each draw of the preview of video {@code videoFileId}; {@code frameNo} — the time of the frame the preview
     * has of its own, ms, or {@link #NO_FRAME}. Returns the frame to draw over it, or null for its own picture
     */
    public @Nullable Bitmap update (int videoFileId, long frameNo) {
      lastFrameNo = frameNo;
      if (videoFileId == 0) {
        frame = null;
        fileId = 0;
        return null;
      }
      if (videoFileId != fileId) {
        fileId = videoFileId;
        frame = null; // another video here: the old one's frame isn't its picture
      }
      Tgx101VideoResume.markInline(videoFileId);
      // a newer closing's frame replaces the kept one — the viewer may be opened and closed again (user 2026-12-11)
      Bitmap fresh = Tgx101VideoResume.takeBackFrame(videoFileId);
      if (fresh != null) {
        frame = fresh;
        since = SystemClock.uptimeMillis();
        startFrameNo = frameNo;
        target = GifActor.tgx101Position(videoFileId);
        Tgx101Diag.mark(where + ": holds the viewer's frame until its video is there (frame " + frameNo + ")");
      }
      Bitmap hold = frame;
      if (hold == null) return null;
      // (user 2026-11-19 «то обложка мигнёт, то последний кадр не так встанет»): the preview's own copy went on with its old
      // place for a frame or two before it jumped to the viewer's — let go only once it shows the place the viewer left
      boolean arrived = frameNo != startFrameNo && frameNo >= 0
        && !GifActor.tgx101JumpPending(videoFileId)
        && (target <= 0 || Math.abs(frameNo - target) <= 400);
      long held = SystemClock.uptimeMillis() - since;
      // (user 2026-12-11 «картинка остаётся верная, а потом перескакивает на стартовое»): a preview that doesn't play by
      // itself keeps the frame for good; a playing one that didn't get there in 3 s lets it go
      if (hold.isRecycled() || arrived || (held > PLAYING_WAIT_MS && frameNo != NO_FRAME)) {
        Tgx101Diag.mark(where + ": lets the viewer's frame go — " + (arrived ? "its video is at " + frameNo + " ms (left at " + target + ")" : hold.isRecycled() ? "recycled" : "3 s passed, video at " + frameNo + " ms (left at " + target + ")") + " after " + held + " ms");
        frame = null;
        return null;
      }
      return hold;
    }

    /** the frame held for this video now, or null — the viewer opens on it */
    public @Nullable Bitmap heldFrame (int videoFileId) {
      Bitmap b = frame;
      return videoFileId != 0 && videoFileId == fileId && b != null && !b.isRecycled() ? b : null;
    }

    /** the preview should be drawn again soon to see whether its video got there; a still one is redrawn when it starts */
    public boolean needsRedraw () {
      return frame != null && (lastFrameNo != NO_FRAME || SystemClock.uptimeMillis() - since <= PLAYING_WAIT_MS);
    }
  }

  /** draws {@code frame} in the preview's box, cropped as the preview crops its video (or fitted) */
  public static void draw (Canvas c, Bitmap frame, float left, float top, float width, float height, boolean fit) {
    if (width <= 0 || height <= 0) return;
    float scale = fit ? Math.min(width / frame.getWidth(), height / frame.getHeight()) : Math.max(width / frame.getWidth(), height / frame.getHeight());
    float bw = frame.getWidth() * scale, bh = frame.getHeight() * scale;
    RectF dst = new RectF(left + (width - bw) / 2f, top + (height - bh) / 2f, left + (width + bw) / 2f, top + (height + bh) / 2f);
    int save = c.save();
    c.clipRect(left, top, left + width, top + height);
    c.drawBitmap(frame, null, dst, Paints.getBitmapPaint());
    c.restoreToCount(save);
  }

  /**
   * Before the viewer opens {@code item} from a preview: (user 2026-12-11 «первое открытие видео должно открывать его
   * сначала… подсмотри как в эталоне») it starts from the start or where it was left in the viewer, not where the preview
   * played to; opened again, it starts on the frame the preview stands on (user «первый кадр идёт другой, на секунду»)
   */
  public static void prepareOpen (String where, @Nullable MediaItem item, int videoFileId, @Nullable Bitmap heldFrame) {
    if (item == null || !item.isVideo() || videoFileId == 0) return;
    long played = GifActor.tgx101Position(videoFileId);
    long resume = Tgx101VideoResume.resumeAt(item);
    if (heldFrame != null && !heldFrame.isRecycled() && resume > 0) {
      Tgx101VideoResume.startFrame(item, heldFrame);
    }
    if (played > 0 || resume > 0) {
      Tgx101Diag.mark(where + " viewer: the preview played to " + played + " ms — the viewer starts at " + resume + " ms" + (heldFrame != null && resume > 0 ? ", on the preview's kept frame" : ""));
    }
  }
}
