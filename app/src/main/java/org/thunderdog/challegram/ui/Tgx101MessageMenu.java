/*
 * This file is a part of TGx101, a modification of Telegram X
 * Copyright © 2026 1vank0 (https://github.com/Ivan-k0/plumagram-android)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Outline;
import android.graphics.Point;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import tgx.td.Td;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.popups.MessageSeenController;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.TGReaction;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ReactionsSelectorRecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * TGx101: compact message menu in the style of Telegram for iOS — reactions in a pill, then a
 * card with the read time, the actions in the user's order and "Delete" at the bottom. The card
 * sits in the lower right or left corner, for the hand chosen in MagiX.
 */
public final class Tgx101MessageMenu {
  private Tgx101MessageMenu () { }

  /** Actions the user can reorder, in the default order. Pin and Unpin share one place. */
  public static final int[] ORDERABLE_IDS = {
    R.id.btn_messageReply,
    R.id.btn_messageCopy,
    R.id.btn_tgx101SelectInPlace, // user 2026-10-06: «Select» text in the bubble; can't be hidden
    R.id.btn_messageEdit,
    R.id.btn_messageShare,
    R.id.btn_tgx101SaveFavorite, // user 2026-10-06: «Save» to Saved Messages
    R.id.btn_tgx101QuoteShare, // user 2026-10-20: someone's text as a quote to another chat, with a comment under it
    R.id.btn_messagePin,
    R.id.btn_messageSelectText,
    R.id.btn_chatTranslate,
    R.id.btn_tgx101Summary, // user 2026-10-21: «✨ Short» — Telegram's summary of a long post
    R.id.btn_messageCopyLink,
    R.id.btn_saveFile,
    R.id.btn_messageReport,
    R.id.btn_tgx101FilterSimilar,
    R.id.btn_tgx101EditorWindow,
    R.id.btn_messageViewList,
    R.id.btn_messageReplies,
    R.id.btn_messageShowSource, // «To the original» / «Clear cache» (user's video 22:42): orderable, can go to «More…» / be hidden
    R.id.btn_deleteFile,
    R.id.btn_messageMore, // user 2026-10-06: «More…» is ordered too, by default third from the end: More, Delete, Select
    R.id.btn_messageDelete, // TGx101 (user 2026-10-05): «Delete» is ordered like the rest; «Select» is always last
    R.id.btn_tgx101Mark // (user 2026-12-30) a bookmark; the places are saved by number — new ones go to the end
  };
  public static final int[] ORDERABLE_NAMES = {
    R.string.Reply, R.string.Copy, R.string.Tgx101SelectInPlace, R.string.edit, R.string.Share, R.string.Tgx101SaveFavorite, R.string.Tgx101QuoteShare, R.string.MessagePin,
    R.string.Tgx101MenuSelectText, R.string.Translate, R.string.Tgx101AiShort, R.string.CopyLink, R.string.Save, R.string.MessageReport,
    R.string.Tgx101FilterSimilar, R.string.Tgx101MenuEditorOwn, R.string.Tgx101MenuMessagesFrom,
    R.string.Tgx101MenuThread, R.string.Tgx101MenuToOriginal, R.string.DeleteFromCache, R.string.MoreMessageOptions, R.string.Delete, R.string.Tgx101Mark
  };
  public static final int[] ORDERABLE_ICONS = {
    R.drawable.baseline_reply_24, R.drawable.baseline_content_copy_24, R.drawable.tgx101_select_all_24, R.drawable.baseline_edit_24,
    R.drawable.baseline_forward_24, R.drawable.baseline_bookmark_24, R.drawable.baseline_format_quote_close_24, R.drawable.deproko_baseline_pin_24, R.drawable.baseline_format_quote_close_24,
    R.drawable.baseline_translate_24, R.drawable.baseline_stars_24, R.drawable.baseline_link_24, R.drawable.baseline_file_download_24,
    R.drawable.baseline_report_24, R.drawable.baseline_filter_variant_remove_24, R.drawable.baseline_format_text_24,
    R.drawable.baseline_person_24, R.drawable.outline_forum_24, R.drawable.baseline_forum_24, R.drawable.templarian_baseline_broom_24,
    R.drawable.baseline_more_horiz_24, R.drawable.baseline_delete_24, R.drawable.tgx101_flag_24
  };

  /** (user 2026-11-20, the default menu): reply, copy, share, edit, copy link, to Saved Messages, save, More…, Delete (and
   *  «Select» last); one list for every kind of message — what a message can't do isn't there */
  public static final int[] DEFAULT_SHOWN = {
    R.id.btn_messageReply, R.id.btn_messageCopy, R.id.btn_messageShare, R.id.btn_messageEdit, R.id.btn_messageCopyLink,
    R.id.btn_tgx101SaveFavorite, R.id.btn_saveFile, R.id.btn_messageMore, R.id.btn_messageDelete
  };
  public static final int[] DEFAULT_SHOWN_MEDIA = DEFAULT_SHOWN;
  public static final int[] DEFAULT_SHOWN_VOICE = DEFAULT_SHOWN;

  /** The default order: the menu's items, then «More…»'s — pin, translate, hide similar, the thread, clear cache, report,
   *  to the original, then the rest — and «More…», «Delete» at the end */
  private static final int[] DEFAULT_ORDER = {
    R.id.btn_messageReply, R.id.btn_messageCopy, R.id.btn_messageShare, R.id.btn_messageEdit, R.id.btn_messageCopyLink,
    R.id.btn_tgx101SaveFavorite, R.id.btn_saveFile,
    R.id.btn_messagePin, R.id.btn_chatTranslate, R.id.btn_tgx101FilterSimilar, R.id.btn_messageReplies, R.id.btn_deleteFile,
    R.id.btn_messageReport, R.id.btn_messageShowSource,
    R.id.btn_tgx101SelectInPlace, R.id.btn_messageSelectText, R.id.btn_tgx101QuoteShare, R.id.btn_tgx101EditorWindow,
    R.id.btn_messageViewList, R.id.btn_tgx101Summary, R.id.btn_tgx101Mark,
    R.id.btn_messageMore, R.id.btn_messageDelete
  };

  /** Which menu (and settings) a message uses: text, media / files, or voice / video messages */
  public static int menuProfileOf (TGMessage message) {
    TdApi.MessageContent content = message.getMessage().content;
    int type = content != null ? content.getConstructor() : 0;
    if (type == TdApi.MessageVoiceNote.CONSTRUCTOR || type == TdApi.MessageVideoNote.CONSTRUCTOR) return Settings.TGX101_MENU_VOICE;
    if (message instanceof org.thunderdog.challegram.data.TGMessageMedia || message instanceof org.thunderdog.challegram.data.TGMessageFile
      || message instanceof org.thunderdog.challegram.data.TGMessageVideo) return Settings.TGX101_MENU_MEDIA;
    return Settings.TGX101_MENU_TEXT;
  }

  public static boolean isMediaMessage (TGMessage message) {
    return menuProfileOf(message) != Settings.TGX101_MENU_TEXT;
  }

  /** (user 2026-11-24): «blocks» shows by default what the official app's menu has; the rest, «Report» and «To the
   *  original» start under «More…» */
  public static final int[] DEFAULT_SHOWN_BLOCKS = {
    R.id.btn_messageReply, R.id.btn_messageCopy, R.id.btn_messageCopyLink, R.id.btn_chatTranslate, R.id.btn_messageEdit,
    R.id.btn_messagePin, R.id.btn_messageShare, R.id.btn_saveFile, R.id.btn_tgx101SelectInPlace, R.id.btn_messageMore, R.id.btn_messageDelete
  };

  public static boolean blocksView () {
    return Settings.instance().tgx101MessageMenuBlocks();
  }

  /** the list's limits: 5–10 items as a list; none in «blocks» (its icons take items out of the list) */
  public static int maxMenuItems () {
    return blocksView() ? ORDERABLE_IDS.length + 1 : MAX_MENU_ITEMS;
  }

  public static int minMenuItems () {
    return blocksView() ? 1 : MIN_MENU_ITEMS;
  }

  private static int[] defaultShown () {
    if (blocksView()) return DEFAULT_SHOWN_BLOCKS;
    switch (Settings.instance().getTgx101MenuProfile()) {
      case Settings.TGX101_MENU_MEDIA: return DEFAULT_SHOWN_MEDIA;
      case Settings.TGX101_MENU_VOICE: return DEFAULT_SHOWN_VOICE;
      default: return DEFAULT_SHOWN;
    }
  }

  /** The default order of the current profile: its shown items first, «More…» in their middle (user 2026-11-28 18:45
   *  «оно по умолчанию находится посередине»), «Delete» last, the rest in between */
  private static int[] defaultOrder () {
    ArrayList<Integer> result = new ArrayList<>();
    for (int id : defaultShown()) if (id != R.id.btn_messageMore && id != R.id.btn_messageDelete) result.add(id);
    int shown = result.size();
    for (int id : DEFAULT_ORDER) if (!result.contains(id) && id != R.id.btn_messageMore && id != R.id.btn_messageDelete) result.add(id);
    for (int id : ORDERABLE_IDS) if (!result.contains(id) && id != R.id.btn_messageMore && id != R.id.btn_messageDelete) result.add(id);
    result.add(blocksView() ? result.size() : shown / 2, R.id.btn_messageMore); // «blocks» keeps it at the end
    result.add(R.id.btn_messageDelete);
    int[] out = new int[result.size()];
    for (int i = 0; i < out.length; i++) out[i] = result.get(i);
    return out;
  }

  /** Can't be hidden (they can still be moved, and «Select text» can go under «More…») */
  public static boolean canHide (int id) {
    return id != R.id.btn_tgx101SelectInPlace && id != R.id.btn_messageMore && !isLocked(id);
  }

  /** (user 2026-11-24 «всегда активны: сохранить, ответить», + delete and copy): always in the menu — they can be moved,
   *  not hidden or put under «More…» */
  public static boolean isLocked (int id) {
    int key = orderKey(id);
    return key == R.id.btn_messageReply || key == R.id.btn_saveFile || key == R.id.btn_messageDelete || key == R.id.btn_messageCopy;
  }

  /** user 2026-10-06: the menu keeps 5–9 items (with «Select»), the user decides; the rest under «More…» or hidden.
   *  Only a menu over the limit (an old setup, or the app's own extra items) scrolls. */
  public static final int MIN_MENU_ITEMS = 5, MAX_MENU_ITEMS = 10, // (user 2026-11-20 «пусть будет 10 доступных пунктов»)
     MAX_VISIBLE_ROWS = MAX_MENU_ITEMS;

  /** The «More…» list in effect (the user's, or the default one) */
  public static int[] moreIds () {
    int[] saved = Settings.instance().getTgx101MessageMenuMore();
    if (saved != null) {
      // «Bookmark» came later than the user's own setup: it starts under «More…», till they move it themselves
      int[] order = Settings.instance().getTgx101MessageMenuOrder();
      if (order != null) for (int id : order) if (id == R.id.btn_tgx101Mark) return saved;
      for (int id : saved) if (id == R.id.btn_tgx101Mark) return saved;
      int[] more = java.util.Arrays.copyOf(saved, saved.length + 1);
      more[saved.length] = R.id.btn_tgx101Mark;
      return more;
    }
    ArrayList<Integer> result = new ArrayList<>();
    for (int id : defaultOrder()) {
      boolean shown = false;
      for (int s : defaultShown()) if (s == id) shown = true;
      if (!shown) result.add(id);
    }
    int[] out = new int[result.size()];
    for (int i = 0; i < out.length; i++) out[i] = result.get(i);
    return out;
  }

  private static int orderKey (int id) {
    if (id == R.id.btn_tgx101DownloadSave) return R.id.btn_saveFile; // «Save» before the file is downloaded
    return id == R.id.btn_messageUnpin ? R.id.btn_messagePin : id;
  }

  /** Orderable ids in the user's order */
  public static int[] getOrder () {
    int[] saved = Settings.instance().getTgx101MessageMenuOrder();
    ArrayList<Integer> result = new ArrayList<>();
    if (saved != null) {
      for (int id : saved) {
        for (int known : ORDERABLE_IDS) {
          if (known == id && !result.contains(id)) {
            result.add(id);
          }
        }
      }
    }
    // actions added in later versions go above «Delete» (where the default order has them), not under it
    for (int known : defaultOrder()) {
      if (!result.contains(known)) {
        int deleteAt = result.indexOf(R.id.btn_messageDelete);
        if (deleteAt != -1 && known != R.id.btn_messageDelete) {
          result.add(deleteAt, known);
        } else {
          result.add(known);
        }
      }
    }
    // (user 2026-11-29 «кнопку „Ещё“ перемещать нельзя; она может только исчезнуть, если в „Ещё“ нет ничего»): «More…»
    // always stands in the middle of the menu's own items, whatever order was saved
    result.remove(Integer.valueOf(R.id.btn_messageMore));
    List<Integer> menuPlaces = new ArrayList<>();
    for (int i = 0; i < result.size(); i++) {
      int id = result.get(i);
      if (id == R.id.btn_messageDelete || id == R.id.btn_tgx101SelectInPlace || isHidden(id) || isInMore(id)) continue;
      if (blocksView() && isBlockIcon(id)) continue; // in «blocks» they are icons under the list
      menuPlaces.add(i);
    }
    // an odd count: a row below the middle (user 2026-11-29 «лучше смещать ниже, а не выше»)
    // (user 2026-11-29 21:41) the last of the menu's own rows — the order screen shows it where the menu has it
    int at = menuPlaces.isEmpty() ? result.size() : menuPlaces.get(menuPlaces.size() - 1) + 1;
    result.add(at, R.id.btn_messageMore);
    int[] out = new int[result.size()];
    for (int i = 0; i < out.length; i++) out[i] = result.get(i);
    return out;
  }

  /** Hidden in Settings → MagiX → message menu (Pin hides Unpin too) */
  public static boolean isHidden (int id) {
    if (!canHide(id)) return false;
    int key = orderKey(id);
    for (int hidden : Settings.instance().getTgx101MessageMenuHidden()) {
      if (hidden == key) return true;
    }
    return false;
  }

  /** Moved under «More…» in Settings → MagiX → message menu */
  public static boolean isInMore (int id) {
    if (isLocked(id)) return false;
    int key = orderKey(id);
    for (int more : moreIds()) {
      if (more == key) return true;
    }
    return false;
  }

  // The actions moved under «More…» for the menu being shown, and what the menu itself shows
  private static List<ViewController.OptionItem> pendingMore = new ArrayList<>();
  private static final java.util.HashSet<Integer> shownIds = new java.util.HashSet<>();

  /** For the «More…» list: the user's moved actions of the menu shown last (kept: «More…» can be opened again after «Back») */
  public static List<ViewController.OptionItem> takePendingMore () {
    return Settings.instance().useTgx101MessageMenu() ? new ArrayList<>(pendingMore) : new ArrayList<>();
  }

  public static boolean isShownInMenu (int id) {
    return shownIds.contains(id);
  }

  private static int rank (int[] order, int id) {
    int key = orderKey(id);
    for (int i = 0; i < order.length; i++) {
      if (order[i] == key) return i;
    }
    return order.length; // not orderable: after the ordered ones, in the app's own order
  }

  /** «More…» items arrive (maybe after a server request) with their own handler */
  public interface MoreCallback {
    void onMoreLoaded (List<ViewController.OptionItem> items, OptionDelegate delegate);
  }

  public interface MoreLoader {
    void load (MoreCallback callback);
  }

  private static class Host {
    @Nullable Runnable expandAfterDismiss;
    PopupLayout popup;
    View content;
    boolean dismissing;
    @Nullable MoreLoader moreLoader;
    LinearLayout list; // the card's actions
    android.widget.ScrollView scroll; // the actions scroll when there are more than MAX_VISIBLE_ROWS
    @Nullable View selectRow;
    @Nullable Drawable background; // the blurred screen behind the menu, faded in and out
    @Nullable android.animation.ValueAnimator fadeIn;
    @Nullable Runnable selectInPlace; // «Select» text: the in-bubble selection where the finger first touched
    final List<View> mainRows = new ArrayList<>();
    @Nullable ViewGroup reactions; // the reactions pill: sliding the finger there picks a reaction too (user 2026-10-06)
    // all reactions (user 2026-10-06, variants 1 + 5): ⌄ unfolds a grid of still pictures right under the pill and
    // hides the actions; ⌃ folds it back. In the iOS slide, holding the finger on ⌄ unfolds it too
    @Nullable View card, expandView, iconCard, hoveredIcon; // the one icon of the row coloured under the finger
    @Nullable LinearLayout grid;
    @Nullable ViewGroup gridReactions;
    @Nullable ReactionsPickerController picker; // (user 2026-11-24) the full picker inside the panel
    @Nullable LinearLayout column;
    @Nullable Runnable hoverExpand;
    final List<View> bottomViews = new ArrayList<>(); // «Delete» and its divider: hidden inside «More…»
    boolean moreLoading;
    @Nullable org.thunderdog.challegram.navigation.Tgx101CompactMenu.MoreCover moreCover; // the actions under «More», once asked for
    TextView readDateView;
    View readDateDivider;
    @Nullable LinearLayout cardMain; // the card's main page
    @Nullable View reactorsPage; // who reacted, slid in over the main page
    @Nullable View pill;
    @Nullable GrowPanel panel; // all reactions, grown around the pill
    int pillReactions; // how many whole reactions the pill shows
    boolean animating, pinned;
  }

  /** TGx101 diagnostics: what invisible characters / formatting a message has (counts only, never the text) */
  private static void tgx101LogTextShape (TGMessage message) {
    try {
      org.drinkless.tdlib.TdApi.FormattedText text = tgx.td.Td.textOrCaption(message.getNewestMessage().content);
      if (text == null || text.text == null) return;
      String t = text.text;
      int tabs = 0, cr = 0, lf = 0, nbsp = 0, ls = 0, ps = 0, vt = 0, ff = 0, zw = 0, wide = 0, maxSpaces = 0, run = 0;
      for (int i = 0; i < t.length(); i++) {
        char ch = t.charAt(i);
        if (ch == ' ') { run++; maxSpaces = Math.max(maxSpaces, run); continue; }
        run = 0;
        switch (ch) {
          case '\t': tabs++; break;
          case '\r': cr++; break;
          case '\n': lf++; break;
          case '\u00A0': nbsp++; break;
          case '\u2028': ls++; break;
          case '\u2029': ps++; break;
          case '\u000B': vt++; break;
          case '\u000C': ff++; break;
          case '\u200B': case '\u200C': case '\u200D': case '\uFEFF': zw++; break;
          default:
            if (Character.getType(ch) == Character.SPACE_SEPARATOR) wide++;
        }
      }
      StringBuilder entities = new StringBuilder();
      if (text.entities != null) {
        for (org.drinkless.tdlib.TdApi.TextEntity e : text.entities) {
          String name = e.type.getClass().getSimpleName().replace("TextEntityType", "");
          if (entities.indexOf(name) < 0) entities.append(name).append(' ');
        }
      }
      org.thunderdog.challegram.Tgx101Diag.mark("text shape: len=" + t.length() + " lf=" + lf + " cr=" + cr + " tab=" + tabs + " nbsp=" + nbsp +
        " ls=" + ls + " ps=" + ps + " vt=" + vt + " ff=" + ff + " zw=" + zw + " otherSpaces=" + wide + " maxSpaceRun=" + maxSpaces +
        " entities=[" + entities.toString().trim() + "] type=" + message.getClass().getSimpleName());
    } catch (Throwable ignored) { }
  }

  // TGx101 (user 2026-10-05, «как iOS»): the menu opened by a long press follows the same finger — slide to an item
  // and lift the finger to run it

  private static java.lang.ref.WeakReference<Host> dragHost = new java.lang.ref.WeakReference<>(null);
  public static boolean dragArmed;
  private static View dragRow;
  private static boolean dragMoved;
  private static float dragStartX, dragStartY;

  public static boolean dragActive () {
    return dragArmed && dragHost.get() != null;
  }

  /** The finger of the long press moved / lifted; true — consumed */
  public static boolean drag (float rawX, float rawY, int action) {
    Host host = dragHost.get();
    if (!dragArmed || host == null || host.dismissing) {
      dragArmed = false;
      return false;
    }
    if (dragStartX < 0) dragStartX = rawX;
    if (!dragMoved && Math.hypot(rawX - dragStartX, rawY - dragStartY) > Screen.dp(12f)) dragMoved = true;
    if (host.scroll != null && action == android.view.MotionEvent.ACTION_MOVE) {
      // sliding to the card's top / bottom edge scrolls the actions (user 2026-10-06: «удобный свайп»)
      int[] sl = new int[2];
      host.scroll.getLocationOnScreen(sl);
      int edge = Screen.dp(28f);
      if (rawX >= sl[0] && rawX <= sl[0] + host.scroll.getWidth()) {
        if (rawY < sl[1] + edge && rawY > sl[1] - Screen.dp(40f)) host.scroll.scrollBy(0, -Screen.dp(10f));
        else if (rawY > sl[1] + host.scroll.getHeight() - edge && rawY < sl[1] + host.scroll.getHeight() + Screen.dp(40f)) host.scroll.scrollBy(0, Screen.dp(10f));
      }
    }
    View hit = null;
    for (View row : host.mainRows) {
      if (!row.isShown()) continue; // also skips the actions hidden behind the reactions grid
      int[] loc = new int[2];
      row.getLocationOnScreen(loc);
      if (rawX >= loc[0] && rawX <= loc[0] + row.getWidth() && rawY >= loc[1] && rawY <= loc[1] + row.getHeight()) {
        hit = row;
        break;
      }
    }
    if (hit == null && host.iconCard instanceof ViewGroup && host.iconCard.isShown()) {
      ViewGroup icons = (ViewGroup) host.iconCard;
      for (int i = 0; i < icons.getChildCount(); i++) {
        View child = icons.getChildAt(i);
        int[] loc = new int[2];
        child.getLocationOnScreen(loc);
        if (rawX >= loc[0] && rawX <= loc[0] + child.getWidth() && rawY >= loc[1] && rawY <= loc[1] + child.getHeight()) {
          hit = child;
          break;
        }
      }
    }
    if (hit == null && host.gridReactions != null && host.grid != null && host.grid.getVisibility() == View.VISIBLE) {
      for (int i = 0; i < host.gridReactions.getChildCount(); i++) {
        View child = host.gridReactions.getChildAt(i);
        int[] loc = new int[2];
        child.getLocationOnScreen(loc);
        if (rawX >= loc[0] && rawX <= loc[0] + child.getWidth() && rawY >= loc[1] && rawY <= loc[1] + child.getHeight()) {
          hit = child;
          break;
        }
      }
    }
    // variant 5: the finger rests on ⌄ → the grid unfolds under it, the slide goes on to a reaction there
    boolean onExpand = false;
    if (hit == null && host.expandView != null && (host.grid == null || host.grid.getVisibility() != View.VISIBLE)) {
      int[] loc = new int[2];
      host.expandView.getLocationOnScreen(loc);
      int pad = Screen.dp(8f);
      onExpand = rawX >= loc[0] - pad && rawX <= loc[0] + host.expandView.getWidth() + pad && rawY >= loc[1] - pad && rawY <= loc[1] + host.expandView.getHeight() + pad;
    }
    if (onExpand && host.hoverExpand == null) {
      final Host h = host;
      host.hoverExpand = () -> {
        h.hoverExpand = null;
        if (h.expandView != null && !h.dismissing) h.expandView.performClick();
      };
      host.expandView.postDelayed(host.hoverExpand, 350);
    } else if (!onExpand && host.hoverExpand != null && host.expandView != null) {
      host.expandView.removeCallbacks(host.hoverExpand);
      host.hoverExpand = null;
    }
    if (hit == null && !onExpand && host.reactions != null) {
      // only inside the visible part of the row: a reaction half hidden under ⌄ must not light up (user 2026-10-06 11:26)
      int[] rv = new int[2];
      host.reactions.getLocationOnScreen(rv);
      int visibleRight = rv[0] + host.reactions.getWidth();
      if (host.expandView != null) {
        int[] ex = new int[2];
        host.expandView.getLocationOnScreen(ex);
        visibleRight = Math.min(visibleRight, ex[0] - Screen.dp(8f));
      }
      for (int i = 0; i < host.reactions.getChildCount() && rawX >= rv[0] && rawX <= visibleRight; i++) {
        View child = host.reactions.getChildAt(i);
        int[] loc = new int[2];
        child.getLocationOnScreen(loc);
        if (rawX >= loc[0] && rawX <= loc[0] + child.getWidth() && rawY >= loc[1] - Screen.dp(8f) && rawY <= loc[1] + child.getHeight() + Screen.dp(8f)) {
          hit = child;
          break;
        }
      }
    }
    if (hit != dragRow) {
      hoverIcon(host, hit != null && hit.getParent() == host.iconCard ? hit : null, false); // the slide ticks below
      if (dragRow != null) {
        dragRow.setPressed(false);
      }
      dragRow = hit;
      if (hit != null) {
        if (hit.getParent() != host.iconCard) hit.setPressed(true); // an icon of the row only takes its colour
        org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK);
      }
    }
    magnifyReactions(host.reactions, rawX, rawY, true, action);
    magnifyReactions(host.gridReactions, rawX, rawY, false, action);
    if (action == android.view.MotionEvent.ACTION_UP || action == android.view.MotionEvent.ACTION_CANCEL) {
      dragArmed = false;
      View row = dragRow;
      dragRow = null;
      if (row != null) {
        row.setPressed(false);
        if (dragMoved && action == android.view.MotionEvent.ACTION_UP) {
          org.thunderdog.challegram.Tgx101Diag.mark("menu: item picked by sliding");
          row.performClick();
        }
      }
    }
    return true;
  }

  /** Where the finger touched the message (raw screen Y) — the menu opens next to it (user 2026-10-05, variant 1) */
  public static float lastTouchRawY = -1, lastTouchRawX = -1;
  public static long lastTouchAt;

  private static int tgx101KeyboardHeight (MessagesController c) {
    if (!Settings.instance().useEdgeToEdge()) return 0;
    android.graphics.Rect all = c.context().getRootView().getSystemInsets();
    android.graphics.Rect withoutIme = c.context().getRootView().getSystemInsetsWithoutIme();
    return all != null && withoutIme != null ? Math.max(0, all.bottom - withoutIme.bottom) : 0;
  }

  // (user 2026-12-27 «меню сообщения открывается за 0,2 секунды вместо 0,15»): the menu waits 120 ms for a second tap, not
  // 170 (the user's double taps start 35–105 ms after the first finger left). A slower second tap lands on the menu that has
  // just come: nobody picks a row that soon — it is still the double tap, the menu goes and the action is done
  private static final long LATE_SECOND_TAP = 300;
  private static long lateSince;
  private static float lateX, lateY;
  private static @Nullable Runnable lateAction;

  /** the menu of a single tap is about to open; {@code action} — what the double tap would do */
  public static void tgx101ExpectLateSecondTap (long firstTapAt, Runnable action) {
    lateSince = firstTapAt;
    lateX = lastTouchRawX;
    lateY = lastTouchRawY;
    lateAction = action;
    UI.post(() -> {
      if (lateAction == action) lateAction = null; // holds the message
    }, LATE_SECOND_TAP);
  }

  public static boolean tgx101LateSecondTap (float rawX, float rawY) {
    final Runnable action = lateAction;
    lateAction = null; // only the first touch counts
    long gap = android.os.SystemClock.uptimeMillis() - lateSince;
    if (action == null || gap > LATE_SECOND_TAP || Math.abs(rawX - lateX) > Screen.dp(40f) || Math.abs(rawY - lateY) > Screen.dp(40f)) return false;
    org.thunderdog.challegram.Tgx101Diag.mark("double tap: second finger " + gap + " ms after the first left, over the menu");
    Host host = dragHost.get();
    if (host != null && !host.dismissing) dismiss(host);
    action.run();
    return true;
  }

  private static String ms (long[] t, int from, int to) {
    return String.valueOf((t[to] - t[from]) / 100000 / 10f);
  }

  public static PopupLayout show (MessagesController c, TGMessage message, ViewController.Options options, OptionDelegate delegate,
                                  boolean readDatePending, @Nullable MoreLoader moreLoader, Runnable onExpandReactions, @Nullable Runnable onShowReactors, Runnable onDismissPrepare, Runnable onDismiss) {
    c.tgx101EndFieldSelection();
    Context context = c.context();
    // TGx101 (user 2026-10-29, menu speed): where the ~40 ms of building the menu go — diagnostics builds only
    final long[] tgx101T = org.thunderdog.challegram.BuildConfig.TGX101_DIAG ? new long[6] : null;
    if (tgx101T != null) tgx101T[0] = System.nanoTime();
    tgx101LogTextShape(message);
    Settings.instance().setTgx101MenuProfile(menuProfileOf(message)); // text, media and voice have separate menus
    Host host = new Host();
    host.moreLoader = moreLoader;
    PopupLayout popup = new PopupLayout(context);
    host.popup = popup;
    // «back» with all the reactions open folds them back to the menu first
    popup.setBackListener((fromTop, commit) -> {
      if (host.panel != null) {
        if (commit) foldPanel(host);
        return true;
      }
      // (user 2026-12-08 vivo video «нужно, чтобы было незаметно всегда… где что-то скрывается резко с экрана»): «back»
      // took the window down in one frame — the card and the dim gone at once over the chat; it goes as a tap outside does,
      // the card and the dim melting together (200 ms)
      if (commit) dismiss(host);
      return true;
    });
    dragHost = new java.lang.ref.WeakReference<>(host);
    // TGx101 (user 2026-10-06 12:09, voice message with a transcription): the menu can be opened by another long-press
    // path (text inside the bubble) that didn't arm the slide — arm it whenever the finger is still down in iOS mode
    if (!dragArmed && Settings.instance().tgx101LongPressMenu() && org.thunderdog.challegram.v.MessagesRecyclerView.tgx101FingerDown) {
      dragArmed = true;
      org.thunderdog.challegram.Tgx101Diag.mark("menu: slide armed (finger still down)");
    }
    dragRow = null;
    dragMoved = false;
    dragStartX = -1;
    dragStartY = lastTouchRawY;
    popup.init(true);
    // TGx101 (user 2026-10-08, exteraGram video 10:45 7,5 s): with the keyboard up the menu opens at the finger and covers the
    // keyboard instead of squeezing above it — a window of its own, over the keyboard (test builds)
    boolean tgx101OverKeyboard = true /* all T changes in the release (user 2026-10-08) */ && Settings.instance().tgx101MenuAtFinger() && tgx101KeyboardHeight(c) > 0;
    if (!tgx101OverKeyboard) {
      popup.setNeedRootInsets();
    } else {
      popup.tgx101CoverNavigation();
      popup.tgx101MayMoveIntoActivity(); // to search in all the reactions
      org.thunderdog.challegram.Tgx101Diag.mark("menu: over the keyboard (own window)");
    }
    popup.setOverlayStatusBar(true);

    boolean leftHand = Settings.instance().isTgx101MessageMenuLeftHand();
    // TGx101: the reactions keep their width; the action card is narrower and moved toward the centre,
    // leaving a free strip at the screen edge — a tap there closes the menu (like the official app)
    // The reactions stick out of the card by REACTIONS_OVERHANG on both sides
    int maxCardWidth = Math.min(Screen.dp(268f), Screen.currentWidth() - Screen.dp(24f));
    int cardWidth = Math.max(Math.min(Screen.dp(200f), maxCardWidth), maxCardWidth - Screen.dp(52f));
    // TGx101 (user 2026-11-23, the reference recorded on the phone): the «blocks» view is as wide as the reference's —
    // about 68 % of the screen — so its row of icons has room for the thumb
    final boolean blocks = Settings.instance().tgx101MessageMenuBlocks();
    // (user 2026-11-23 «узкое меню тоже нормально выглядит… можно смело делать узкое, если рисовать окна под кнопки»):
    // the usual width at most; the card then fits its rows (below)
    // The card keeps its width (user 2026-09-30); long items use short names in this menu, see shortName()
    // The reactions pill fits whole reactions and sticks out of the card by ~16–20 dp on each side
    int overhangMin = Screen.dp(REACTIONS_OVERHANG);
    int pillChrome = Screen.dp(18f) + Screen.dp(44f);
    int reactionCount = Math.max(1, (int) Math.ceil((cardWidth + overhangMin * 2 - pillChrome) / (float) Screen.dp(REACTION_ITEM_WIDTH)));
    int pillWidth = pillChrome + reactionCount * Screen.dp(REACTION_ITEM_WIDTH);
    int overhang = (pillWidth - cardWidth) / 2;
    // Free strip at the edge (tap closes the menu): up to 52 dp, never less than the reactions' overhang
    int cardEdgeGap = Math.max(overhang, Math.min(Screen.dp(52f), maxCardWidth - cardWidth + overhang));

    FrameLayout root = new FrameLayout(context) {
      private boolean swallow;

      @Override
      public boolean dispatchTouchEvent (android.view.MotionEvent e) {
        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) swallow = tgx101LateSecondTap(e.getRawX(), e.getRawY());
        return swallow || super.dispatchTouchEvent(e);
      }
    };
    // TGx101 (user 2026-10-06 12:05 «блюр слишком резко»): the blurred background fades in / out with the menu.
    // Over the keyboard (a window of its own) the system blurs what's behind, the keyboard too (user 2026-10-13)
    final boolean systemBlur = tgx101OverKeyboard && Settings.instance().tgx101MenuBlur() && PopupLayout.tgx101SystemBlurAvailable(context);
    popup.tgx101SetSystemBlur(systemBlur);
    final Drawable background = systemBlur ? new android.graphics.drawable.ColorDrawable(0x33000000) : blurredBackground(c); // (the system blur keeps its light tint over the blur)
    popup.tgx101Background = background;
    background.setAlpha(0);
    root.setBackground(background);
    host.background = background;
    android.animation.ValueAnimator fadeIn = android.animation.ValueAnimator.ofInt(0, 255);
    fadeIn.setDuration(ENTER_MS); // (user 2026-12-16 «как в exteraGram»): the dim grows with the card, one curve
    fadeIn.setInterpolator(PopupLayout.TGX101_DIM_CURVE);
    fadeIn.addUpdateListener(a -> {
      background.setAlpha((int) a.getAnimatedValue());
      popup.tgx101SetBlurFactor((int) a.getAnimatedValue() / 255f);
    });
    host.fadeIn = fadeIn;
    fadeIn.start();
    root.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    root.setOnClickListener(v -> {
      if (host.panel != null) foldPanel(host); else dismiss(host); // user 2026-10-18: a tap anywhere folds the reactions back
    });
    // TGx101: a long press on the message itself (under the blurred menu) closes the menu and selects the word under
    // the finger — text selection on the second long press instead of the third
    final float[] down = new float[2];
    root.setOnTouchListener((v, e) -> {
      if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
        down[0] = e.getRawX();
        down[1] = e.getRawY();
      }
      // the long press on the message under the menu opened the selection: the same finger goes on selecting
      return Tgx101MessageTextSelection.followFinger(e, v);
    });
    final float firstX = lastTouchRawX, firstY = lastTouchRawY;
    host.selectInPlace = () -> {
      View messageView = message.findCurrentView();
      if (!(messageView instanceof org.thunderdog.challegram.component.chat.MessageView)) {
        c.tgx101OpenSelectText(message);
        return;
      }
      int[] location = new int[2];
      messageView.getLocationOnScreen(location);
      org.thunderdog.challegram.Tgx101Diag.mark("select: «Select» in the menu");
      c.tgx101OpenSelectText(message, (org.thunderdog.challegram.component.chat.MessageView) messageView, firstX - location[0], firstY - location[1]);
    };
    root.setOnLongClickListener(v -> {
      View messageView = message.findCurrentView();
      if (!(messageView instanceof org.thunderdog.challegram.component.chat.MessageView)) return false;
      int[] location = new int[2];
      messageView.getLocationOnScreen(location);
      float x = down[0] - location[0], y = down[1] - location[1];
      if (x < 0 || y < 0 || x > messageView.getWidth() || y > messageView.getHeight()) return false;
      org.thunderdog.challegram.Tgx101Diag.mark("select: long press on the message under the menu");
      dismiss(host);
      c.tgx101OpenSelectText(message, (org.thunderdog.challegram.component.chat.MessageView) messageView, x, y);
      return true;
    });

    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setGravity(leftHand ? Gravity.LEFT : Gravity.RIGHT);
    int navigationInset = Settings.instance().useEdgeToEdge() ? c.context().getRootView().getSystemInsetsWithoutIme().bottom : 0;
    int keyboardHeight = 0;
    if (Settings.instance().useEdgeToEdge()) {
      android.graphics.Rect all = c.context().getRootView().getSystemInsets();
      android.graphics.Rect withoutIme = c.context().getRootView().getSystemInsetsWithoutIme();
      if (all != null && withoutIme != null) {
        keyboardHeight = Math.max(0, all.bottom - withoutIme.bottom);
      }
    }
    FrameLayout.LayoutParams columnParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
      Gravity.BOTTOM | (leftHand ? Gravity.LEFT : Gravity.RIGHT));
    // user 2026-10-09: 24 dp from the screen's edges (12 looked glued to them on small phones)
    columnParams.setMargins(Screen.dp(12f), Screen.dp(24f), Screen.dp(12f), (keyboardHeight > 0 ? (tgx101OverKeyboard ? Screen.dp(24f) + navigationInset : Screen.dp(24f) + keyboardHeight) : Screen.dp(68f) + navigationInset)); // above the message input or the keyboard (or over it)
    column.setLayoutParams(columnParams);
    if (Settings.instance().tgx101MenuAtFinger() && lastTouchRawY >= 0 && android.os.SystemClock.uptimeMillis() - lastTouchAt < 3000) {
      // variant 1: the menu opens at the finger — its top a little above the touch, kept inside the screen with
      // margins from the top and the bottom edges
      final float touchY = lastTouchRawY;
      // (user 2026-12-24 «наша менюшка тоже сильно низко опускается… не сверху шифта, а снизу шифта»): over the keyboard or
      // the emoji panel its bottom stands no lower than the keyboard's third row of letters ends — about a third of its
      // height. A menu too tall for that goes lower, as far as it needs
      final int panelHeight = tgx101OverKeyboard ? imeHeight(c.context()) : c.tgx101EmojiPanelHeight();
      final int bottomLimit = Math.max(columnParams.bottomMargin, Math.round(panelHeight * .34f));
      column.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
        @Override
        public void onLayoutChange (View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
          v.removeOnLayoutChangeListener(this);
          int[] loc = new int[2];
          root.getLocationOnScreen(loc);
          int screenH = root.getHeight();
          int h = v.getHeight();
          int minTop = Screen.getStatusBarHeight() + Screen.dp(24f);
          int maxTop = screenH - bottomLimit - h;
          int wantTop = (int) (touchY - loc[1]) - Screen.dp(64f);
          int top = Math.max(minTop, Math.min(maxTop, wantTop));
          final float raised = top - v.getTop();
          v.setTranslationY(raised);
          // «More» makes the card taller: it grows upwards, and once there is no room left there, down
          v.addOnLayoutChangeListener((w, l2, t2, r2, b2, ol2, ot2, or2, ob2) -> {
            if (host.panel == null && !host.pinned && !host.dismissing && b2 - t2 != ob2 - ot2) w.setTranslationY(Math.min(Math.max(raised, 0f), Math.max(raised, minTop - t2)));
          });
        }
      });
    }
    column.setOnClickListener(v -> {
      if (host.panel != null) foldPanel(host); else dismiss(host);
    }); // the free strip beside the card closes the menu; the pill and the card consume their own taps
    Tgx101Sheet.tgx101GuardGaps(column); // and the room between them does nothing
    root.addView(column);
    host.content = column;

    if (tgx101T != null) tgx101T[1] = System.nanoTime();
    // Reactions pill
    if (message.canBeReacted() && message.getMessageAvailableReactions() != null && message.getMessageAvailableReactions().length > 0) {
      LinearLayout pill = new LinearLayout(context);
      pill.setOrientation(LinearLayout.HORIZONTAL);
      pill.setGravity(Gravity.CENTER_VERTICAL);
      pill.setBackground(rounded(Theme.getColor(ColorId.filling), Screen.dp(26f)));
      elevate(pill, Screen.dp(26f));
      MessageOptionsPagerController.State state = new MessageOptionsPagerController.State(message, options, (v, reaction, isLongClick) -> onReaction(c, host, message, v, reaction, isLongClick));
      ReactionsSelectorRecyclerView reactions = new ReactionsSelectorRecyclerView(context, state);
      host.reactions = reactions;
      reactions.setNeedDrawBorderGradient(false);
      boolean canExpand = state.needShowReactionsPopupPicker && onExpandReactions != null;
      // Whole reactions only: the one that would be cut under the ⌄ button is left out (still reachable by scrolling or ⌄)
      int reactionsWidth = Screen.dp(18f) + (reactionCount + (canExpand ? 0 : 1)) * Screen.dp(REACTION_ITEM_WIDTH);
      pill.setClickable(true);
      pill.addView(reactions, new LinearLayout.LayoutParams(reactionsWidth, Screen.dp(52f)));
      if (canExpand) {
        ImageView expand = new ImageView(context);
        Drawable arrow = Drawables.get(context.getResources(), R.drawable.baseline_keyboard_arrow_down_24);
        if (arrow != null) {
          arrow = arrow.mutate();
          arrow.setColorFilter(Paints.getColorFilter(Theme.getColor(ColorId.icon)));
          expand.setImageDrawable(arrow);
        }
        expand.setScaleType(ImageView.ScaleType.CENTER);
        expand.setBackground(roundedPart(Theme.getColor(ColorId.background), Screen.dp(16f)));
        host.expandView = expand;
        expand.setOnClickListener(v -> toggleReactionsGrid(context, host, state, onExpandReactions));
        LinearLayout.LayoutParams expandParams = new LinearLayout.LayoutParams(Screen.dp(32f), Screen.dp(32f));
        expandParams.rightMargin = Screen.dp(10f);
        expandParams.leftMargin = Screen.dp(2f);
        pill.addView(expand, expandParams);
      }
      LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(pillWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
      pill.setGravity(Gravity.CENTER);
      pillParams.bottomMargin = Screen.dp(8f);
      if (leftHand) {
        pillParams.leftMargin = cardEdgeGap - overhang;
      } else {
        pillParams.rightMargin = cardEdgeGap - overhang;
      }
      column.addView(pill, pillParams);
      host.pill = pill;
      host.pillReactions = reactionCount;
    }

    if (tgx101T != null) tgx101T[2] = System.nanoTime();
    // Card: its main page (header + actions) and, on «Reactions: N», the page of who reacted sliding in over it
    // (user 2026-10-18, exteraGram: one card, the pages slide sideways, the card's height follows)
    MorphCard card = new MorphCard(context);
    LinearLayout cardMain = new LinearLayout(context);
    cardMain.setOrientation(LinearLayout.VERTICAL);
    card.addView(cardMain, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    host.cardMain = cardMain;
    card.setBackground(rounded(Theme.getColor(ColorId.filling), Screen.dp(16f)));
    elevate(card, Screen.dp(16f));
    card.setClickable(true);
    LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
    if (leftHand) {
      cardParams.leftMargin = cardEdgeGap;
    } else {
      cardParams.rightMargin = cardEdgeGap;
    }
    column.addView(card, cardParams);
    host.card = card;
    host.column = column;

    // Header: read time (filled in later if it arrives after the menu is shown), or the message info
    TextView header = new org.thunderdog.challegram.widget.EmojiTextView(context); // (31.12.2026) the app's own emoji: an old system showed boxes for them
    Settings.tgx101MenuText(header, 13f);
    header.setTypeface(Fonts.getRobotoRegular());
    header.setTextColor(Theme.getColor(ColorId.textLight));
    header.setMaxLines(3);
    header.setEllipsize(TextUtils.TruncateAt.END);
    header.setGravity(Gravity.CENTER_VERTICAL);
    header.setCompoundDrawablePadding(Screen.dp(12f));
    header.setPadding(Screen.dp(16f), Screen.dp(10f), Screen.dp(16f), Screen.dp(10f));
    header.setMinHeight(Screen.dp(40f));
    cardMain.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    View headerDivider = divider(context);
    cardMain.addView(headerDivider);
    host.readDateView = header;
    host.readDateDivider = headerDivider;
    if (options.subtitle != null) {
      setHeader(host, options.subtitle);
    } else if (readDatePending) {
      setHeader(host, new ViewController.OptionItem(0, "…", ViewController.OptionColor.NORMAL, R.drawable.deproko_baseline_check_double_24));
    } else if (!TextUtils.isEmpty(options.info)) {
      header.setText(options.info);
    } else {
      header.setVisibility(View.GONE);
      headerDivider.setVisibility(View.GONE);
    }

    // TGx101 (user 2026-10-18 «как в офф телеге»): reactions already on the message — the reaction (or ♥ when there are
    // several kinds), «Reactions: N», up to three faces of who reacted; a tap opens the list of who reacted with a tab per reaction
    View reacted = reactedRow(context, message, () -> openReactors(c, host, message));
    if (reacted != null) {
      cardMain.addView(reacted, 0, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Settings.tgx101MenuRow(44f)));
      cardMain.addView(divider(context), 1);
    }
    // (group 2026-11-05 14:18 «в группах нужен счётчик просмотров моих сообщений»): how many have seen it, with reactions «1/5 reacted»
    if (message.canGetViewers() && !message.isUnread() && !message.noUnread()) {
      tgx101ShowViewers(c, host, cardMain, reacted, message);
    }

    if (tgx101T != null) tgx101T[3] = System.nanoTime();
    // Actions in the user's order; "Delete" goes to the bottom
    List<ViewController.OptionItem> items = new ArrayList<>();
    List<ViewController.OptionItem> moreItems = new ArrayList<>();
    ViewController.OptionItem deleteItem = null, moreItem = null;
    if (options.items != null) {
      for (ViewController.OptionItem item : options.items) {
        if (item == null || item.id == 0) continue;
        if (blocks && item.id != R.id.btn_messageMore && isBlockIcon(item.id)) {
          items.add(item); // an icon of the row: taken into the row even when its list place is «More…» or hidden
        } else if (item.id == R.id.btn_messageDelete && isHidden(item.id)) {
          // TGx101: «Delete» removed from the menu by the user (still in «More…» of the select mode)
        } else if (item.id == R.id.btn_messageMore) {
          moreItem = item;
        } else if (isHidden(item.id)) {
          // TGx101: actions the user hid in «Message menu»
        } else if (isInMore(item.id)) {
          moreItems.add(item); // TGx101: moved under «More…»
        } else {
          items.add(item);
        }
      }
    }
    final int[] order = getOrder(); // «blocks» has its own (Settings keys end in _blocks)
    ArrayList<ViewController.OptionItem> sorted = new ArrayList<>(items);
    java.util.Collections.sort(sorted, (a, b) -> Integer.compare(rank(order, a.id), rank(order, b.id))); // stable: unknown items keep their order
    java.util.Collections.sort(moreItems, (a, b) -> Integer.compare(rank(order, a.id), rank(order, b.id)));
    pendingMore = moreItems;
    if (!moreItems.isEmpty() && moreItem == null) {
      moreItem = new ViewController.OptionItem(R.id.btn_messageMore, Lang.getString(R.string.MoreMessageOptions), ViewController.OptionColor.NORMAL, R.drawable.baseline_more_horiz_24);
    }
    if (moreItem != null) {
      sorted.add(moreItem);
    }
    // «More…» in its place in the user's order (by default above «Delete»)
    java.util.Collections.sort(sorted, (a, b) -> Integer.compare(rank(order, a.id), rank(order, b.id)));
    // user 2026-10-05 22:42: «Select» always at the very bottom, under a line
    // user 2026-10-06 19:58: in the normal mode a long press already selects — no «Select» in the menu there
    // user 2026-10-06 19:58 «должна быть только на iOS стиле», 2026-10-07: in the iOS mode «Select» is the required last row
    // (a long press opens the menu there, so it's the only way to select messages); the normal mode selects by long press
    boolean addSelect = message.canBeSelected() && !c.inSelectMode() && Settings.instance().tgx101LongPressMenu() && !Settings.instance().tgx101TapSelects(); // a tap selects: no «Select» needed
    // user 2026-10-06 18:20: in the iOS mode «Select» is not in the menu — its bottom place goes to «Delete»
    // (unless the user hid it), otherwise to «More…»
    ViewController.OptionItem bottomItem = null;
    // user 2026-10-06 20:04: «the last button is always set apart by a line, as before, whatever it is»
    {
      for (ViewController.OptionItem item : sorted) {
        if (item.id == R.id.btn_messageDelete) bottomItem = item;
      }
      // «More…» never takes the bottom place: it stays in the middle (user 2026-11-29)
      if (bottomItem != null) sorted.remove(bottomItem);
    }
    // «blocks»: reply, delete, edit and forward leave the list for a row of icons under it (as in the reference)
    final List<ViewController.OptionItem> iconItems = new ArrayList<>();
    if (blocks) {
      // (user 2026-11-23 «замена происходит неверно и смещает кнопки со своих мест, даже "удалить"»): every icon keeps
      // its own place; what this message can't do (edit someone else's message…) leaves its place empty for a moment
      final int[] wanted = blockIconIds();
      final ViewController.OptionItem[] slots = new ViewController.OptionItem[wanted.length];
      for (int slot = 0; slot < wanted.length; slot++) {
        int id = wanted[slot];
        ViewController.OptionItem found = null;
        for (ViewController.OptionItem item : sorted) if (orderKey(item.id) == id) found = item;
        if (found == null && bottomItem != null && bottomItem.id == id) found = bottomItem;
        if (found == null) continue;
        slots[slot] = found;
        if (found == bottomItem) {
          bottomItem = null;
          for (ViewController.OptionItem item : sorted) if (item.id == R.id.btn_messageMore) bottomItem = item;
          if (bottomItem != null) sorted.remove(bottomItem);
        } else {
          sorted.remove(found);
        }
      }
      // … and the empty place is taken, right there, by the first item of the list («More…» never), so the row keeps
      // its length and nothing else moves
      for (int slot = 0; slot < slots.length; slot++) {
        if (slots[slot] != null) continue;
        for (int i = 0; i < sorted.size(); i++) {
          ViewController.OptionItem next = sorted.get(i);
          if (next.id == R.id.btn_messageMore || next.id == R.id.btn_tgx101SelectInPlace) continue;
          slots[slot] = next;
          sorted.remove(i);
          break;
        }
      }
      for (ViewController.OptionItem item : slots) if (item != null) iconItems.add(item);
      org.thunderdog.challegram.Tgx101Diag.mark("menu: icon row " + iconItems.size() + " of " + wanted.length);
    }
    // «More…» in the middle of the rows this message really shows (what it can't do isn't there)
    if (moreItem != null && sorted.remove(moreItem)) {
      int selectInPlace = -1;
      for (int i = 0; i < sorted.size(); i++) if (sorted.get(i).id == R.id.btn_tgx101SelectInPlace) selectInPlace = i;
      int rows = selectInPlace == -1 ? sorted.size() : selectInPlace;
      // (user 2026-11-29 21:41 «„Ещё“… внизу, как раньше: предпоследним; если есть „Выбрать“ — предпредпоследним»): the
      // last of the plain rows, above «Select» and the bottom row under its line
      sorted.add(rows, moreItem);
    }
    shownIds.clear();
    for (ViewController.OptionItem item : iconItems) shownIds.add(item.id);
    if (bottomItem != null) shownIds.add(bottomItem.id);
    for (ViewController.OptionItem item : sorted) shownIds.add(item.id);

    LinearLayout list = new LinearLayout(context);
    list.setOrientation(LinearLayout.VERTICAL);
    host.list = list;
    for (ViewController.OptionItem item : sorted) {
      TextView row = row(context, host, item, delegate, item.id == R.id.btn_messageDelete);
      if (item.id == R.id.btn_messageMore) moreChevron(host, row);
      host.mainRows.add(row);
      list.addView(row);
    }
    if (bottomItem != null) {
      list.addView(divider(context));
      TextView row = row(context, host, bottomItem, delegate, bottomItem.id == R.id.btn_messageDelete);
      if (bottomItem.id == R.id.btn_messageMore) moreChevron(host, row);
      host.mainRows.add(row);
      list.addView(row);
    }
    if (addSelect) {
      list.addView(divider(context));
      View row = row(context, host, new ViewController.OptionItem(R.id.btn_messageSelect, Lang.getString(R.string.Select), ViewController.OptionColor.NORMAL, R.drawable.baseline_playlist_add_check_24), delegate, false);
      host.mainRows.add(row);
      host.selectRow = row; // 2026-10-09: «Select» doesn't count toward the 9 rows
      list.addView(row);
    }
    ScrollView scroll = new ScrollView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
          super.onMeasure(widthMeasureSpec, heightMeasureSpec); // shortened to fit beside the message
          return;
        }
        // user 2026-10-09 (small phone, «Удалить» cut with free room below): no 55 % cap — as tall as the screen allows
        int maxHeight = MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.AT_MOST ? MeasureSpec.getSize(heightMeasureSpec) : Screen.currentHeight();
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST));
        // user 2026-10-06: a light menu — at most MAX_VISIBLE_ROWS rows at once, the rest scroll
        int rows = 0, limit = 0;
        for (int i = 0; i < list.getChildCount() && rows < MAX_VISIBLE_ROWS; i++) {
          View child = list.getChildAt(i);
          limit += child.getMeasuredHeight();
          if (host.mainRows.contains(child) && child != host.selectRow) rows++;
        }
        if (rows == MAX_VISIBLE_ROWS && limit < getMeasuredHeight()) {
          setMeasuredDimension(getMeasuredWidth(), limit + Screen.dp(18f)); // a peek of the next row says «scroll»
        }
      }
    };
    host.scroll = scroll;
    scroll.setVerticalScrollBarEnabled(false);
    scroll.addView(list);
    cardMain.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    {
      // (user 2026-11-23 «у них окна по ширине подстраиваются под кнопки — намного аккуратнее»; «а если шрифт 140 % — пять
      // букв поместится?»): the card is as wide as its longest row needs at the chosen text size — narrower in «blocks»,
      // wider for a big font, up to the screen; only past the screen do the words get smaller
      android.text.TextPaint paint = new android.text.TextPaint();
      paint.setTextSize(Screen.dp(15f * Settings.tgx101UiScale()));
      paint.setTypeface(Settings.instance().tgx101UiBold() ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
      float longest = 0;
      for (ViewController.OptionItem item : sorted) longest = Math.max(longest, paint.measureText(String.valueOf(shortName(item))));
      if (bottomItem != null) longest = Math.max(longest, paint.measureText(String.valueOf(shortName(bottomItem))));
      int need = Math.round(longest) + Screen.dp(16f + 14f + 20f) + Math.round(Screen.dp(21f) * Math.max(1f, Settings.tgx101UiScale())) + Screen.dp(2f); // the icon grows too
      need = Math.max(need, iconItems.size() * Screen.dp(52f));
      // (screenshot 2026-11-23 at a big font: the card ran past the left edge) the column's 12 dp margins and the card's
      // own gap at its side are kept
      // (user 2026-11-23 «почему меню лезет на левый край? по центру или ближе к правому») at most 80 % of the screen
      int widest = Math.min(Screen.currentWidth() - Screen.dp(24f) - cardEdgeGap - Screen.dp(8f), Math.round(Screen.currentWidth() * .8f));
      int fitted = blocks ? Math.max(Screen.dp(180f), Math.min(widest, need)) : Math.max(cardWidth, Math.min(widest, need));
      if (fitted != cardWidth) {
        int diff = cardWidth - fitted;
        cardWidth = fitted;
        cardParams.width = cardWidth;
        card.setLayoutParams(cardParams);
        org.thunderdog.challegram.Tgx101Diag.mark("menu: card fitted to " + cardWidth + " px (" + diff + " narrower)");
        // the reactions stand over the card's middle (user 2026-11-23 «смайлы по середине меню»)
        if (host.pill != null && host.pill.getLayoutParams() instanceof LinearLayout.LayoutParams) {
          LinearLayout.LayoutParams pp = (LinearLayout.LayoutParams) host.pill.getLayoutParams();
          int shift = cardEdgeGap + (cardWidth - pp.width) / 2;
          if (leftHand) pp.leftMargin = Math.max(0, shift); else pp.rightMargin = Math.max(0, shift);
          host.pill.setLayoutParams(pp);
        }
      }
    }
    if (!iconItems.isEmpty()) {
      // the row of icons: a card of its own under the list, as wide, icons only (a hold shows the name)
      LinearLayout iconCard = new IconRow(context, host);
      iconCard.setOrientation(LinearLayout.HORIZONTAL);
      iconCard.setBackground(rounded(Theme.getColor(ColorId.filling), Screen.dp(16f)));
      elevate(iconCard, Screen.dp(16f));
      iconCard.setClickable(true);
      for (ViewController.OptionItem item : iconItems) {
        iconCard.addView(iconButton(context, host, item, delegate), new LinearLayout.LayoutParams(0, Screen.dp(54f), 1f));
      }
      LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
      iconParams.topMargin = Screen.dp(8f);
      if (leftHand) iconParams.leftMargin = cardEdgeGap; else iconParams.rightMargin = cardEdgeGap;
      column.addView(iconCard, iconParams);
      host.iconCard = iconCard;
    }
    // A short scale-in from the corner
    column.setPivotX(leftHand ? 0 : pillWidth + cardEdgeGap - overhang);
    column.setAlpha(0f);
    // (user 2026-12-16 «у них открывается быстрее», video by frames: both menus show ~0.29 s after the finger, but ours stood
    // whole in the first frame — .92 on a decelerating curve — and the screen went dark at once, while exteraGram's grows out
    // of the message for ~0.2 s): the card grows from .8 with the dim, on the reference's emphasized curve
    column.setScaleX(.8f);
    column.setScaleY(.8f);
    column.post(() -> {
      int[] at = new int[2];
      column.getLocationOnScreen(at);
      // grows out of the place the finger was (the message), not out of the card's bottom
      column.setPivotY(Math.max(0f, Math.min(column.getHeight(), firstY - at[1])));
      column.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(ENTER_MS).setInterpolator(ENTER).start();
    });

    popup.setDismissListener(new PopupLayout.DismissListener() {
      @Override
      public void onPopupDismiss (PopupLayout p) {
        if (onDismiss != null) onDismiss.run();
        Runnable expand = host.expandAfterDismiss;
        host.expandAfterDismiss = null;
        if (expand != null) {
          org.thunderdog.challegram.Tgx101Diag.mark("menu: compact menu gone — opening the picker");
          expand.run();
        }
      }

      @Override
      public void onPopupDismissPrepare (PopupLayout p) {
        if (onDismissPrepare != null) onDismissPrepare.run();
      }
    });
    popup.setTag(host);
    if (tgx101T != null) tgx101T[4] = System.nanoTime();
    popup.showNonAnimatedView(root);
    if (tgx101T != null) { tgx101T[5] = System.nanoTime(); org.thunderdog.challegram.Tgx101Diag.mark("menu: built in " + ms(tgx101T, 0, 5) + " ms (background " + ms(tgx101T, 0, 1) + ", reactions " + ms(tgx101T, 1, 2) + ", header " + ms(tgx101T, 2, 3) + ", rows " + ms(tgx101T, 3, 4) + ", window " + ms(tgx101T, 4, 5) + ")"); }
    return popup;
  }

  /** Popups without their own hide animation are closed right away, after a short fade */
  /** «❤️ Reactions: 4  (faces)» — null when the message has no reactions */
  private static void tgx101ShowViewers (MessagesController c, Host host, LinearLayout cardMain, @Nullable View reacted, TGMessage message) {
    final Context context = cardMain.getContext();
    final LinearLayout row;
    final TextView text;
    if (reacted != null) {
      row = null;
      text = (TextView) reacted.getTag();
    } else {
      row = new LinearLayout(context);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setPadding(Screen.dp(16f), 0, Screen.dp(8f), 0);
      android.widget.ImageView eye = new android.widget.ImageView(context);
      eye.setImageResource(R.drawable.baseline_visibility_24);
      eye.setColorFilter(Theme.getColor(ColorId.icon));
      row.addView(eye, new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f)));
      text = new TextView(context);
      Settings.tgx101MenuText(text, 14f); // «11 просмотров» beside three faces fits whole
      text.setTextColor(Theme.getColor(ColorId.text));
      text.setSingleLine(true);
      text.setEllipsize(TextUtils.TruncateAt.END);
      LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      textParams.leftMargin = Screen.dp(10f);
      row.addView(text, textParams);
      // the place is kept from the start, the menu doesn't grow when the answer comes
      cardMain.addView(row, 0, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Settings.tgx101MenuRow(44f)));
      cardMain.addView(divider(context), 1);
    }
    final View faces[] = new View[1];
    final me.vkryl.core.lambda.RunnableData<TdApi.MessageViewers> apply = viewers -> {
      final int count = viewers != null ? viewers.viewers.length : 0;
      if (reacted != null) {
        org.thunderdog.challegram.data.TGReactions reactions = message.getMessageReactions();
        int total = reactions != null ? reactions.getTotalCount() : 0;
        if (count >= total && text != null) {
          Settings.tgx101MenuText(text, 14f);
          text.setText(Lang.getString(R.string.Tgx101ReactedOfSeen, total, count));
        }
        return;
      }
      text.setText(viewers == null ? "—" : count == 0 ? MessageSeenController.getNobodyString(message) : count == 1 ? message.tdlib().senderName(new TdApi.MessageSenderUser(viewers.viewers[0].userId)) : MessageSeenController.getViewString(message, count).toString());
      if (count == 0) return;
      java.util.List<TdApi.MessageSender> senders = new ArrayList<>();
      for (int i = 0; i < Math.min(3, count); i++) senders.add(new TdApi.MessageSenderUser(viewers.viewers[i].userId));
      faces[0] = new Faces(context, message.tdlib(), senders);
      row.addView(faces[0], new LinearLayout.LayoutParams(Screen.dp(22f + 14f * (senders.size() - 1) + 4f), Screen.dp(22f)));
      Views.setClickable(row);
      org.thunderdog.challegram.support.Tgx101PressBubble.set(row);
      row.setOnClickListener(v -> {
        if (host.popup != null) host.popup.hideWindow(true);
        if (count > 1) {
          org.thunderdog.challegram.component.popups.ModernActionedLayout.showMessageSeen(c, message, viewers);
        } else {
          message.tdlib().ui().openPrivateProfile(c, viewers.viewers[0].userId, new org.thunderdog.challegram.telegram.TdlibUi.UrlOpenParameters());
        }
      });
    };
    // (user's video 2026-11-05 19:10): the row was empty for the first frames of the menu, then all came at once; asked for during the wait it's there from the start
    final TdApi.MessageViewers known = message.tgx101Viewers;
    if (known != null) {
      apply.runWithData(known);
    }
    message.tdlib().send(new TdApi.GetMessageViewers(message.getChatId(), message.getId()), (viewers, error) -> {
      if (error != null) {
        org.thunderdog.challegram.Tgx101Diag.mark("menu: viewers error " + error.code);
      }
      if (known != null) return;
      c.runOnUiThreadOptional(() -> {
        apply.runWithData(viewers);
        // came late: appears softly
        text.setAlpha(0f);
        text.animate().alpha(1f).setDuration(160).start();
        if (faces[0] != null) {
          faces[0].setAlpha(0f);
          faces[0].animate().alpha(1f).setDuration(160).start();
        }
      });
    });
  }

  private static @Nullable View reactedRow (Context context, TGMessage message, @Nullable Runnable onClick) {
    org.thunderdog.challegram.data.TGReactions reactions = message.getMessageReactions();
    TdApi.MessageReaction[] list = reactions != null && reactions.getReactions() != null ? reactions.getReactions().reactions : null;
    int total = reactions != null ? reactions.getTotalCount() : 0;
    if (list == null || list.length == 0 || total <= 0) return null;
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(16f), 0, Screen.dp(12f), 0);
    // the sign: the reaction itself when there's one kind and it's a plain emoji, ♥ otherwise
    if (list.length == 1 && list[0].type.getConstructor() == TdApi.ReactionTypeEmoji.CONSTRUCTOR) {
      TextView emoji = new org.thunderdog.challegram.widget.EmojiTextView(context);
      Settings.tgx101MenuText(emoji, 18f);
      emoji.setText(((TdApi.ReactionTypeEmoji) list[0].type).emoji);
      emoji.setGravity(Gravity.CENTER);
      row.addView(emoji, new LinearLayout.LayoutParams(Screen.dp(24f), ViewGroup.LayoutParams.WRAP_CONTENT));
    } else {
      android.widget.ImageView heart = new android.widget.ImageView(context);
      heart.setImageResource(R.drawable.baseline_favorite_24);
      heart.setColorFilter(Theme.getColor(ColorId.icon));
      row.addView(heart, new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f)));
    }
    TextView text = new TextView(context);
    Settings.tgx101MenuText(text, 15f);
    text.setTextColor(Theme.getColor(ColorId.text));
    text.setSingleLine(true);
    text.setEllipsize(TextUtils.TruncateAt.END);
    text.setText(Lang.getString(R.string.Tgx101ReactedCount, total));
    row.setTag(text);
    LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    textParams.leftMargin = Screen.dp(14f);
    row.addView(text, textParams);
    // up to three faces, as in Telegram: the most recent reactors of every reaction, no repeats
    java.util.List<TdApi.MessageSender> senders = new ArrayList<>();
    for (TdApi.MessageReaction reaction : list) {
      if (reaction.recentSenderIds == null) continue;
      for (TdApi.MessageSender sender : reaction.recentSenderIds) {
        boolean seen = false;
        for (TdApi.MessageSender s : senders) if (Td.equalsTo(s, sender)) { seen = true; break; }
        if (!seen && senders.size() < 3) senders.add(sender);
      }
    }
    if (!senders.isEmpty()) {
      row.addView(new Faces(context, message.tdlib(), senders), new LinearLayout.LayoutParams(Screen.dp(22f + 14f * (senders.size() - 1) + 4f), Screen.dp(26f)));
    }
    if (onClick != null && message.canGetAddedReactions()) {
      Views.setClickable(row);
      org.thunderdog.challegram.support.Tgx101PressBubble.set(row);
      row.setOnClickListener(v -> onClick.run());
    }
    return row;
  }

  /** Overlapping round faces with a ring of the card's colour between them */
  private static final class Faces extends View {
    private final java.util.List<org.thunderdog.challegram.loader.AvatarReceiver> receivers = new ArrayList<>();

    private final float sizeDp;

    Faces (Context context, org.thunderdog.challegram.telegram.Tdlib tdlib, java.util.List<TdApi.MessageSender> senders) {
      this(context, tdlib, senders, 22f);
    }

    Faces (Context context, org.thunderdog.challegram.telegram.Tdlib tdlib, java.util.List<TdApi.MessageSender> senders, float sizeDp) {
      super(context);
      this.sizeDp = sizeDp;
      for (TdApi.MessageSender sender : senders) {
        org.thunderdog.challegram.loader.AvatarReceiver r = new org.thunderdog.challegram.loader.AvatarReceiver(this);
        if (sender.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR) {
          r.requestUser(tdlib, ((TdApi.MessageSenderUser) sender).userId, org.thunderdog.challegram.loader.AvatarReceiver.Options.NONE);
        } else {
          r.requestChat(tdlib, ((TdApi.MessageSenderChat) sender).chatId, org.thunderdog.challegram.loader.AvatarReceiver.Options.NONE);
        }
        receivers.add(r);
      }
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      for (org.thunderdog.challegram.loader.AvatarReceiver r : receivers) r.attach();
    }

    @Override
    protected void onDetachedFromWindow () {
      for (org.thunderdog.challegram.loader.AvatarReceiver r : receivers) r.detach();
      super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      int size = Screen.dp(sizeDp), step = Screen.dp(sizeDp * 14f / 22f), ring = Screen.dp(2f);
      int cy = getHeight() / 2;
      android.graphics.Paint ringPaint = org.thunderdog.challegram.tool.Paints.fillingPaint(Theme.getColor(ColorId.filling));
      // the first face on top, as in Telegram: drawn last
      for (int i = receivers.size() - 1; i >= 0; i--) {
        int left = Screen.dp(2f) + step * i;
        c.drawCircle(left + size / 2f, cy, size / 2f + ring, ringPaint);
        org.thunderdog.challegram.loader.AvatarReceiver r = receivers.get(i);
        r.setBounds(left, cy - size / 2, left + size, cy + size / 2);
        if (r.needPlaceholder()) r.drawPlaceholder(c);
        r.draw(c);
      }
    }
  }

  private static void dismiss (Host host) {
    if (host.dismissing) {
      return;
    }
    host.dismissing = true;
    if (host.picker != null) {
      final ReactionsPickerController picker = host.picker;
      host.picker = null;
      picker.tgx101HideKeyboard(); // the search's; else it stays over the chat
      UI.post(picker::destroy, 400); // after the menu's own fade
    }
    final Drawable background = host.background;
    if (background != null) {
      // the blur melts away together with the menu instead of vanishing in one frame
      // (user 2026-11-24 video «как отрабатывает затухание»: the card was gone in 150 ms while the dim, on an accelerating
      // curve, still stood almost full — then the screen lit up at once): the dim and the card go together, one curve
      final android.view.animation.Interpolator out = PopupLayout.TGX101_DIM_CURVE;
      android.animation.ValueAnimator fadeOut = android.animation.ValueAnimator.ofInt(host.fadeIn != null && host.fadeIn.isRunning() ? (int) host.fadeIn.getAnimatedValue() : 255, 0); // closed while still coming: from where it got to
      if (host.fadeIn != null) host.fadeIn.cancel();
      fadeOut.setDuration(PopupLayout.TGX101_MENU_OUT_MS); // (user 2026-12-31): the same in every menu, was 150
      fadeOut.setInterpolator(out);
      fadeOut.addUpdateListener(a -> {
        background.setAlpha((int) a.getAnimatedValue());
        host.popup.tgx101SetBlurFactor((int) a.getAnimatedValue() / 255f);
      });
      fadeOut.addListener(new android.animation.AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (android.animation.Animator animation) {
          host.popup.hideWindow(false);
        }
      });
      if (host.content != null) {
        host.content.animate().cancel();
        host.content.animate().alpha(0f).scaleX(.94f).scaleY(.94f).setDuration(PopupLayout.TGX101_MENU_OUT_MS).setInterpolator(out).start();
      }
      fadeOut.start();
    } else if (host.content != null) {
      host.content.animate().cancel();
      host.content.animate().alpha(0f).setDuration(90).withEndAction(() -> host.popup.hideWindow(false)).start();
    } else {
      host.popup.hideWindow(false);
    }
  }

  /** The read time arrived after the menu was shown */
  public static void setReadDate (@Nullable PopupLayout popup, ViewController.OptionItem item) {
    if (popup != null && !popup.isDestroyed() && popup.getTag() instanceof Host) {
      setHeader((Host) popup.getTag(), item);
    }
  }

  /** The read time can't be shown: replace the "…" placeholder with a short reason, keeping the height */
  public static void setReadDateUnavailable (@Nullable PopupLayout popup, TdApi.MessageReadDate readDate) {
    if (popup == null || popup.isDestroyed() || !(popup.getTag() instanceof Host)) {
      return;
    }
    int text;
    int icon = R.drawable.deproko_baseline_check_double_24;
    switch (readDate.getConstructor()) {
      case TdApi.MessageReadDateUnread.CONSTRUCTOR:
        text = R.string.Tgx101ReadDateUnread;
        icon = R.drawable.deproko_baseline_check_single_24;
        break;
      case TdApi.MessageReadDateTooOld.CONSTRUCTOR:
        text = R.string.Tgx101ReadDateRead;
        break;
      default:
        text = R.string.Tgx101ReadDateHidden;
        break;
    }
    setHeader((Host) popup.getTag(), new ViewController.OptionItem(0, Lang.getString(text), ViewController.OptionColor.NORMAL, icon));
  }

  /**
   * iOS-like frosted background at no running cost: the screen is drawn once into a tiny bitmap,
   * which is then stretched with filtering and dimmed a little.
   */
  /** One horizontal and one vertical box-blur pass over a small bitmap (a couple of ms, once) */
  private static void boxBlur (android.graphics.Bitmap bitmap, int radius) {
    int w = bitmap.getWidth(), h = bitmap.getHeight();
    int[] src = new int[w * h];
    int[] dst = new int[w * h];
    bitmap.getPixels(src, 0, w, 0, 0, w, h);
    for (int pass = 0; pass < 2; pass++) {
      boolean horizontal = pass == 0;
      int lines = horizontal ? h : w, length = horizontal ? w : h;
      for (int line = 0; line < lines; line++) {
        int r = 0, g = 0, b = 0, count = 0;
        for (int i = -radius; i <= radius; i++) {
          int k = Math.max(0, Math.min(length - 1, i));
          int p = src[horizontal ? line * w + k : k * w + line];
          r += (p >> 16) & 0xff; g += (p >> 8) & 0xff; b += p & 0xff; count++;
        }
        for (int i = 0; i < length; i++) {
          dst[horizontal ? line * w + i : i * w + line] = 0xff000000 | ((r / count) << 16) | ((g / count) << 8) | (b / count);
          int outK = Math.max(0, Math.min(length - 1, i - radius));
          int inK = Math.max(0, Math.min(length - 1, i + radius + 1));
          int po = src[horizontal ? line * w + outK : outK * w + line];
          int pi = src[horizontal ? line * w + inK : inK * w + line];
          r += ((pi >> 16) & 0xff) - ((po >> 16) & 0xff);
          g += ((pi >> 8) & 0xff) - ((po >> 8) & 0xff);
          b += (pi & 0xff) - (po & 0xff);
        }
      }
      int[] t = src; src = dst; dst = t;
    }
    bitmap.setPixels(src, 0, w, 0, 0, w, h);
  }

  /** TGx101 (user's videos 11:36 / 11:40: «плавнее, бесшовно, без подпрыгиваний»): while the finger slides over the
   *  reactions they grow smoothly with the distance to the finger, like a dock — no per-item jumps */
  private static void magnifyReactions (@Nullable ViewGroup group, float rawX, float rawY, boolean row, int action) {
    if (group == null || !group.isShown()) return;
    int[] g = new int[2];
    group.getLocationOnScreen(g);
    boolean over = action != android.view.MotionEvent.ACTION_UP && action != android.view.MotionEvent.ACTION_CANCEL
      && rawY >= g[1] - Screen.dp(24f) && rawY <= g[1] + group.getHeight() + Screen.dp(24f)
      && rawX >= g[0] - Screen.dp(12f) && rawX <= g[0] + group.getWidth() + Screen.dp(12f);
    for (int i = 0; i < group.getChildCount(); i++) {
      View child = group.getChildAt(i);
      float scale = 1f;
      if (over) {
        int[] c = new int[2];
        child.getLocationOnScreen(c);
        float cx = c[0] + child.getWidth() / 2f, cy = c[1] + child.getHeight() / 2f;
        float d = row ? Math.abs(rawX - cx) / child.getWidth() : (float) Math.hypot(rawX - cx, rawY - cy) / child.getWidth();
        float k = Math.max(0f, 1f - d / 1.5f); // neighbours grow a little too
        scale = 1f + .28f * k * k * (3f - 2f * k); // smoothstep: no kink, no jump
      }
      child.setPivotX(child.getWidth() / 2f);
      child.setPivotY(child.getHeight() / 2f);
      if (over) {
        child.animate().cancel();
        child.setScaleX(scale);
        child.setScaleY(scale);
      } else if (child.getScaleX() != 1f) {
        child.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
      }
    }
  }

  /**
   * ⌄: all reactions. (user 2026-12-31 «чтобы оно было не на весь экран… выезжало из окна, возвращалось в то же окно», the
   * mock-up's first variant): the pill itself grows into a card that stands where the menu stood — as wide as the pill, down
   * to the menu's bottom edge. The reactions of the pill are the first row and stay under the finger; with Premium a row with
   * the search and the packs comes over them. ⌃, a tap outside, «back» or a swipe down fold it into the same pill
   */
  private static void toggleReactionsGrid (Context context, Host host, MessageOptionsPagerController.State state, Runnable onExpandReactions) {
    if (host.panel != null) {
      foldPanel(host);
      return;
    }
    if (host.column == null || host.card == null || host.pill == null || host.reactions == null || host.expandView == null || host.animating) return;
    ViewGroup root = (ViewGroup) host.column.getParent();
    if (root == null) return;
    final boolean small = Settings.instance().tgx101SmallReactions();
    final int columns = small ? 7 : 8;
    final boolean packs = ReactionsPickerController.tgx101HasStrip(state);
    final boolean search = packs || (state.availableReactions != null && state.availableReactions.length > columns * 3); // a few are seen at once
    final boolean strip = search;

    // where the pill and the menu are, in the root's coordinates
    int[] rootLoc = new int[2], loc = new int[2];
    root.getLocationInWindow(rootLoc);
    host.pill.getLocationInWindow(loc);
    final int pillLeft = loc[0] - rootLoc[0], pillTop = loc[1] - rootLoc[1], pillHeight = host.pill.getHeight();
    View last = host.iconCard != null && host.iconCard.getVisibility() == View.VISIBLE ? host.iconCard : host.card;
    last.getLocationInWindow(loc);
    final int menuBottom = loc[1] - rootLoc[1] + last.getHeight();

    final int pillWidth = host.pill.getWidth();
    final int width = small ? Math.min(root.getWidth() - Screen.dp(16f), Screen.dp(REACTION_ITEM_WIDTH) * columns + Screen.dp(24f)) : root.getWidth() - Screen.dp(20f);
    // the pill's reactions stay where they are, the card is wider on the arrow's side
    final int left = Math.max(Screen.dp(8f), Math.min(root.getWidth() - Screen.dp(8f) - width, Lang.rtl() ? pillLeft + pillWidth - width : pillLeft));
    final int packsHeight = packs ? Screen.dp(PICKER_PACKS) : 0, searchHeight = search ? Screen.dp(PICKER_SEARCH) : 0;
    final int stripHeight = packsHeight + searchHeight, arrowRow = packs ? packsHeight : searchHeight;
    final int cell = small ? Screen.dp(REACTION_ITEM_WIDTH) : (width - Screen.dp(24f)) / columns, side = Math.max(0, (width - cell * columns) / 2);
    final int above = Screen.dp(4f); // over the first row
    // down to the menu's bottom edge; a short menu gives it four rows and a half, a tall one no more than seven and a half
    int body = Math.max(Screen.dp(200f), Math.min(Screen.dp(small ? 330f : 380f), menuBottom - pillTop));
    // half a row looks out at the bottom — «there is more»: the rows are as tall as that takes
    int rows = Math.max(1, Math.round((body - above) / (float) Screen.dp(43f) - .5f));
    final int rowHeight = Math.round((body - above) / (rows + .5f));
    if (!strip && state.availableReactions != null) {
      int all = (int) Math.ceil((state.availableReactions.length + 1) / (float) columns); // + the arrow's place
      if (all <= rows) body = above * 2 + rowHeight * all; // they all fit
    }
    final int full = body + stripHeight;
    final int minTop = Screen.getStatusBarHeight() + Screen.dp(12f);
    final int top = Math.max(minTop, Math.min(pillTop - stripHeight, root.getHeight() - Screen.dp(24f) - full));

    ReactionsPickerController picker = new ReactionsPickerController(context, state.message.tdlib());
    picker.setArguments(state);
    picker.tgx101SetRowHeight(rowHeight);
    picker.tgx101SetSpanCount(columns);
    picker.getValue();
    picker.tgx101SetSpanCount(columns);
    if (!strip) picker.tgx101LeaveCorner();
    picker.prepareToShow();
    host.picker = picker;
    final org.thunderdog.challegram.v.CustomRecyclerView all = picker.getRecyclerView();
    all.setVerticalScrollBarEnabled(false);
    all.setPadding(side, 0, side, Screen.dp(4f));
    all.setClipToPadding(false);
    // the picker keeps room at its top for a full-screen header — none here: that first row is folded away
    all.addItemDecoration(new androidx.recyclerview.widget.RecyclerView.ItemDecoration() {
      @Override
      public void getItemOffsets (@androidx.annotation.NonNull android.graphics.Rect outRect, @androidx.annotation.NonNull View view, @androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView parent, @androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView.State st) {
        if (parent.getChildAdapterPosition(view) == 0 && parent.getAdapter() != null && parent.getAdapter().getItemViewType(0) == org.thunderdog.challegram.component.emoji.MediaStickersAdapter.StickerHolder.TYPE_KEYBOARD_TOP) {
          ViewGroup.LayoutParams lp = view.getLayoutParams();
          outRect.top = -(lp != null && lp.height > 0 ? lp.height : view.getMeasuredHeight()) + Screen.dp(4f);
        }
      }
    });
    // (user 2026-11-24 «клавиатура при поиске должна скрываться, когда начинаю листать найденные смайлы — как в
    // „Поделиться“»): the list taken by the finger (past the touch slop, not at once) lets the keyboard go
    all.addOnScrollListener(new androidx.recyclerview.widget.RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (@androidx.annotation.NonNull androidx.recyclerview.widget.RecyclerView recyclerView, int newState) {
        if (newState != androidx.recyclerview.widget.RecyclerView.SCROLL_STATE_DRAGGING) return;
        View focused = recyclerView.getRootView().findFocus();
        if (focused instanceof android.widget.EditText) {
          org.thunderdog.challegram.tool.Keyboard.hide(focused);
          org.thunderdog.challegram.Tgx101Diag.mark("menu picker: the keyboard goes as the list is dragged");
        }
      }
    });
    host.gridReactions = null; // (the finger's slide from the menu doesn't reach into the picker)
    LinearLayout grid = new LinearLayout(context);
    grid.setOrientation(LinearLayout.VERTICAL);
    LinearLayout stripView = null;
    if (strip) {
      stripView = new LinearLayout(context);
      stripView.setOrientation(LinearLayout.VERTICAL);
      grid.addView(stripView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, stripHeight));
    }
    if (packs) {
      FrameLayout headerWrap = picker.getBottomHeaderViewGroup();
      if (headerWrap.getParent() instanceof ViewGroup) ((ViewGroup) headerWrap.getParent()).removeView(headerWrap);
      FrameLayout row = new FrameLayout(context);
      FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, org.thunderdog.challegram.navigation.HeaderView.getSize(false), Gravity.CENTER_VERTICAL);
      hp.rightMargin = Screen.dp(46f); // the arrow's
      hp.leftMargin = Screen.dp(4f);
      row.addView(headerWrap, hp);
      stripView.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, packsHeight));
    }
    if (search) {
      LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(36f));
      sp.topMargin = packs ? Screen.dp(1f) : (searchHeight - Screen.dp(36f)) / 2;
      sp.leftMargin = Screen.dp(10f);
      sp.rightMargin = Screen.dp(packs ? 10f : 48f); // the arrow stands beside it when there are no packs
      stripView.addView(picker.tgx101SearchField(), sp);
    }
    grid.addView(all, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    host.grid = grid;
    org.thunderdog.challegram.Tgx101Diag.mark("menu: the picker in the menu's place, " + columns + " in a row, " + rows + " rows, packs " + packs + ", search " + search);

    GrowPanel panel = new GrowPanel(context, Screen.dp(26f), Screen.dp(24f));
    panel.setClickable(true); // taps inside don't fold it
    panel.addView(grid, new FrameLayout.LayoutParams(width, full));
    // the arrow is the pill's own: it goes from the pill's corner to the card's, turning over
    ImageView fold = new ImageView(context);
    fold.setImageDrawable(((ImageView) host.expandView).getDrawable());
    fold.setScaleType(ImageView.ScaleType.CENTER);
    fold.setBackground(roundedPart(Theme.getColor(ColorId.background), Screen.dp(16f)));
    fold.setContentDescription(host.expandView.getContentDescription());
    fold.setOnClickListener(v -> foldPanel(host));
    final int arrow = Screen.dp(32f);
    FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(arrow, arrow, Gravity.TOP | Gravity.LEFT);
    final boolean mirrored = Lang.rtl() && !strip;
    fp.leftMargin = strip ? width - Screen.dp(10f) - arrow : mirrored ? side + (cell - arrow) / 2 : width - side - (cell + arrow) / 2;
    fp.topMargin = strip ? (arrowRow - arrow) / 2 : above + (rowHeight - arrow) / 2;
    panel.addView(fold, fp);
    host.expandView.getLocationInWindow(loc);
    panel.arrow = fold;
    panel.arrowX = loc[0] - rootLoc[0] - left - fp.leftMargin;
    panel.arrowY = loc[1] - rootLoc[1] - top - fp.topMargin;

    // the pill's reactions as they are now lie over the first row till the row itself is drawn: no emoji blinks
    host.reactions.getLocationInWindow(loc);
    panel.first = snapshot(host.reactions);
    panel.firstX = loc[0] - rootLoc[0] - left;
    panel.firstY = loc[1] - rootLoc[1] - top;
    panel.firstToX = side - Screen.dp(9f); // the first one's place in the pill is 9 dp in
    panel.firstToY = stripHeight + above + (rowHeight - host.reactions.getHeight()) / 2;
    host.card.getLocationInWindow(loc);
    final int cardLeft = loc[0] - rootLoc[0];
    panel.coversMenu = top + full >= menuBottom - 1 && cardLeft >= left && cardLeft + host.card.getWidth() <= left + width;
    panel.list = all;
    panel.strip = stripView;

    FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, full, Gravity.TOP | Gravity.LEFT);
    params.leftMargin = left;
    params.topMargin = top;
    root.addView(panel, params);
    panel.setFrom(pillLeft - left, pillTop - top, pillLeft - left + pillWidth, pillTop - top + pillHeight);
    panel.swipedDown = () -> foldPanel(host);
    panel.scrollable = all;
    host.panel = panel;
    // the keyboard for the search: the card goes up over it, and is as low as there is room for
    host.popup.setKeyboardChangeListener(new org.thunderdog.challegram.tool.Keyboard.OnStateChangeListener() {
      @Override
      public void onKeyboardStateChanged (boolean isVisible) {
        liftPanel(host, params, top, full, minTop);
      }

      @Override
      public void closeAdditionalKeyboards () { }
    });
    // (vivo, 31.12.2026): opened with the keyboard up, the menu is a window over it, and a tap on the search did nothing
    final android.widget.EditText field = picker.tgx101Field();
    if (field != null) field.setOnTouchListener((v, e) -> {
      if (!host.popup.tgx101IsMovableOverKeyboard()) return false;
      if (e.getAction() == android.view.MotionEvent.ACTION_UP) typeOverKeyboard(host, params, top, full, minTop, field);
      return true;
    });
    animatePanel(host, true, null);
    org.thunderdog.challegram.Tgx101Diag.mark("menu: all reactions unfolded");
  }

  /** The card rises off the keyboard first; then the menu goes on in the activity, under the keyboard, where a field can have it */
  private static void typeOverKeyboard (Host host, FrameLayout.LayoutParams params, int top, int full, int minTop, android.widget.EditText field) {
    final GrowPanel panel = host.panel;
    if (panel == null || host.animating || host.dismissing || panel.typing) return;
    panel.typing = true;
    liftPanel(host, params, top, full, minTop);
    UI.post(() -> {
      panel.typing = false;
      if (host.panel != panel || host.animating || host.dismissing) return;
      host.popup.tgx101MoveIntoActivityForInput();
      UI.post(() -> {
        if (host.panel == panel && !host.dismissing) org.thunderdog.challegram.tool.Keyboard.show(field);
      });
    }, 260);
  }

  private static void liftPanel (Host host, FrameLayout.LayoutParams params, int top, int full, int minTop) {
    final GrowPanel panel = host.panel;
    if (panel == null) return;
    panel.post(() -> { // the window has its new insets by then
      if (host.panel != panel || host.animating || !(panel.getParent() instanceof View)) return;
      android.graphics.Rect all = UI.getContext(panel.getContext()).getRootView().getSystemInsets();
      android.graphics.Rect withoutIme = UI.getContext(panel.getContext()).getRootView().getSystemInsetsWithoutIme();
      int keyboard = Settings.instance().useEdgeToEdge() && all != null && withoutIme != null && all.bottom > withoutIme.bottom ? all.bottom : 0;
      int lowest = ((View) panel.getParent()).getHeight() - keyboard - Screen.dp(8f);
      int lift = Math.max(0, Math.min(top - minTop, top + full - lowest));
      int height = Math.max(Screen.dp(140f), Math.min(full, lowest - (top - lift)));
      if (params.height != height) {
        params.height = height;
        panel.getChildAt(0).getLayoutParams().height = height;
        panel.requestLayout();
      }
      panel.lift = -lift;
      panel.animate().translationY(-lift).setDuration(220).setInterpolator(MORPH).start();
      org.thunderdog.challegram.Tgx101Diag.mark("menu: the picker over the keyboard " + keyboard + ", up by " + lift + ", tall " + height + " of " + full);
    });
  }

  private static final float PICKER_PACKS = 46f, PICKER_SEARCH = 46f; // the rows over the emoji

  private static @Nullable android.graphics.Bitmap snapshot (View view) {
    try {
      android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(view.getWidth(), view.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
      view.draw(new android.graphics.Canvas(bitmap));
      return bitmap;
    } catch (Throwable t) {
      return null; // the row fades in by itself then
    }
  }

  private static void foldPanel (Host host) {
    GrowPanel panel = host.panel;
    if (panel == null || host.animating) return;
    if (host.card != null) host.card.setVisibility(View.VISIBLE);
    if (host.iconCard != null) host.iconCard.setVisibility(View.VISIBLE);
    if (host.picker != null) host.picker.tgx101ClearSearch();
    panel.scrolled = panel.list != null && panel.list.canScrollVertically(-1);
    host.popup.setKeyboardChangeListener(null);
    if (panel.getTranslationY() != 0f) panel.animate().translationY(0f).setDuration(300).setInterpolator(MORPH).start();
    animatePanel(host, false, () -> {
      if (panel.getParent() instanceof ViewGroup) ((ViewGroup) panel.getParent()).removeView(panel);
      host.panel = null;
      host.grid = null;
      host.gridReactions = null;
      if (host.picker != null) {
        host.picker.destroy();
        host.picker = null;
      }
    });
    org.thunderdog.challegram.Tgx101Diag.mark("menu: all reactions folded");
  }

  // an even start (the first curve jumped most of the way in two frames — 0.2.32 recorded on the vivo)
  // (user 2026-12-16 «да, заметнее»: on .05/.7/.1/1 the card was 95 % grown in the first 40 ms — still «there at once»):
  // a gentler curve, the growth seen for ~0.2 s as the reference's
  public static final long ENTER_MS = PopupLayout.TGX101_MENU_IN_MS;
  public static final android.view.animation.Interpolator ENTER = androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f);

  private static final android.view.animation.Interpolator MORPH = androidx.core.view.animation.PathInterpolatorCompat.create(.4f, 0f, .2f, 1f);

  private static void animatePanel (Host host, boolean open, @Nullable Runnable after) {
    GrowPanel panel = host.panel;
    View grid = host.grid;
    if (panel == null || grid == null) return;
    host.animating = true;
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(open ? 0f : 1f, open ? 1f : 0f);
    a.setDuration(open ? 380 : 320);
    a.setInterpolator(MORPH);
    if (host.pill != null) host.pill.setAlpha(0f); // the card is the pill from the first frame to the last
    panel.setFactor(open ? 0f : 1f);
    a.addUpdateListener(anim -> {
      float f = (float) anim.getAnimatedValue();
      panel.setFactor(f);
      // the menu isn't seen through the card: the card covers it, and only then the rest of it goes
      float c = panel.coversMenu ? 1f : 1f - clamp01((f - .6f) / .3f);
      if (host.card != null) host.card.setAlpha(c);
      if (host.iconCard != null) host.iconCard.setAlpha(c);
    });
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        host.animating = false;
        if (!open && host.pill != null) host.pill.setAlpha(1f);
        if (open && host.card != null) host.card.setVisibility(View.INVISIBLE); // its rows don't take taps under the panel
        if (host.iconCard != null) host.iconCard.setVisibility(open ? View.INVISIBLE : View.VISIBLE);
        if (after != null) after.run();
      }
    });
    if (!open) {
      a.start();
      return;
    }
    // the first frame lays out and uploads the whole list: it is drawn as the pill was, and only then the card starts to
    // grow — or the growth's first half was gone in that one frame
    panel.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
      @Override
      public boolean onPreDraw () {
        panel.getViewTreeObserver().removeOnPreDrawListener(this);
        androidx.core.view.ViewCompat.postOnAnimation(panel, () -> androidx.core.view.ViewCompat.postOnAnimation(panel, a::start));
        return true;
      }
    });
  }

  private static float clamp01 (float f) {
    return Math.max(0f, Math.min(1f, f));
  }

  /** A rounded panel whose visible part grows from a strip (the pill) to its whole height; the children are clipped to it */
  private static final class GrowPanel extends FrameLayout {
    private final float fromRadius, toRadius;
    private final android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Paint edge = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF rect = new android.graphics.RectF();
    private final android.graphics.Path clip = new android.graphics.Path();
    private int fromLeft, fromTop, fromRight, fromBottom;
    private float factor;
    // what moves inside while it grows; the offsets are from the places in the open card to those in the pill
    @Nullable View arrow, list, strip;
    float lift; // how far the keyboard has pushed it up
    boolean typing; // rising for the search
    boolean coversMenu; // nothing of the menu looks out from under the open card
    boolean scrolled; // folded from the middle of the list: its rows go before the pill's come
    float arrowX, arrowY;
    @Nullable android.graphics.Bitmap first;
    float firstX, firstY, firstToX, firstToY;
    private final android.graphics.Paint firstPaint = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);

    GrowPanel (Context context, float fromRadius, float toRadius) {
      super(context);
      this.fromRadius = fromRadius;
      this.toRadius = toRadius;
      fill.setColor(Theme.getColor(ColorId.filling));
      edge.setStyle(android.graphics.Paint.Style.STROKE);
      edge.setStrokeWidth(Math.max(1, Screen.dp(.5f)));
      edge.setColor(Theme.getColor(ColorId.separator));
      setWillNotDraw(false);
    }

    void setFrom (int left, int top, int right, int bottom) {
      fromLeft = left;
      fromRight = right;
      fromTop = top;
      fromBottom = bottom;
    }

    void setFactor (float f) {
      factor = f;
      if (arrow != null) {
        arrow.setTranslationX(arrowX * (1f - f));
        arrow.setTranslationY(arrowY * (1f - f));
        arrow.setRotation(180f * f);
      }
      if (list != null) {
        list.setTranslationX((firstX - firstToX) * (1f - f));
        list.setTranslationY((firstY - firstToY) * (1f - f));
      }
      invalidate();
    }

    private void layoutRect () {
      float f = factor;
      rect.set(fromLeft * (1f - f), fromTop * (1f - f), fromRight + (getWidth() - fromRight) * f, fromBottom + (getHeight() - fromBottom) * f);
    }

    /** The rows and the strip come out from under the card's own colour: an alpha of theirs would draw the whole list aside, every frame */
    @Override
    protected boolean drawChild (android.graphics.Canvas c, View child, long time) {
      boolean more = super.drawChild(c, child, time);
      if (child != arrow && factor < 1f && list != null) {
        float rows = scrolled ? clamp01((factor - .75f) / .25f) : clamp01((factor - .1f) / .5f);
        int split = strip != null ? strip.getHeight() : 0;
        cover(c, Math.min(rect.top, split), split, strip != null ? clamp01((factor - .4f) / .5f) : rows);
        cover(c, split, Math.max(rect.bottom, split), rows);
      }
      return more;
    }

    private void cover (android.graphics.Canvas c, float top, float bottom, float shown) {
      if (shown >= 1f || bottom <= top) return;
      coverPaint.setColor(me.vkryl.core.ColorUtils.alphaColor(1f - shown, fill.getColor()));
      c.drawRect(rect.left, top, rect.right, bottom, coverPaint);
    }

    private final android.graphics.Paint coverPaint = new android.graphics.Paint();

    @Override
    protected void dispatchDraw (android.graphics.Canvas c) {
      layoutRect();
      float r = fromRadius + (toRadius - fromRadius) * factor;
      int baseFill = Theme.getColor(ColorId.filling), baseEdge = Theme.getColor(ColorId.separator);
      fill.setColor(baseFill);
      edge.setColor(baseEdge);
      c.drawRoundRect(rect, r, r, fill);
      c.drawRoundRect(rect, r, r, edge);
      clip.reset();
      clip.addRoundRect(rect, r, r, android.graphics.Path.Direction.CW);
      int save = c.save();
      c.clipPath(clip);
      super.dispatchDraw(c);
      if (first != null && factor < 1f) {
        firstPaint.setAlpha(Math.round(255 * (1f - (scrolled ? clamp01((factor - .45f) / .3f) : clamp01((factor - .6f) / .35f)))));
        c.drawBitmap(first, firstToX + (firstX - firstToX) * (1f - factor), firstToY + (firstY - firstToY) * (1f - factor), firstPaint);
      }
      c.restoreToCount(save);
    }

    @Override
    public boolean dispatchTouchEvent (android.view.MotionEvent e) {
      layoutRect();
      if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && !rect.contains(e.getX(), e.getY())) {
        return false; // outside the visible part: a tap there folds it (the root takes it)
      }
      return super.dispatchTouchEvent(e);
    }

    // (user 2026-11-24 «как прятать окно со смайлами? нужно мудрое решение»): a swipe down folds it back to the menu —
    // from anywhere on it while its list is at the top
    @Nullable Runnable swipedDown;
    @Nullable View scrollable;
    private float downX, downY;
    private boolean dragging;

    @Override
    public boolean onInterceptTouchEvent (android.view.MotionEvent e) {
      switch (e.getActionMasked()) {
        case android.view.MotionEvent.ACTION_DOWN:
          downX = e.getX();
          downY = e.getY();
          dragging = false;
          break;
        case android.view.MotionEvent.ACTION_MOVE: {
          float dy = e.getY() - downY, dx = e.getX() - downX;
          int slop = android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop();
          if (swipedDown != null && dy > slop && dy > Math.abs(dx) * 1.5f && (scrollable == null || !scrollable.canScrollVertically(-1))) {
            dragging = true;
            return true;
          }
          break;
        }
      }
      return false;
    }

    @Override
    public boolean onTouchEvent (android.view.MotionEvent e) {
      if (!dragging) return super.onTouchEvent(e);
      float dy = Math.max(0f, e.getY() + getTranslationY() - lift - downY);
      switch (e.getActionMasked()) {
        case android.view.MotionEvent.ACTION_MOVE:
          setTranslationY(lift + dy * .5f); // it follows the finger, held back
          return true;
        case android.view.MotionEvent.ACTION_UP:
        case android.view.MotionEvent.ACTION_CANCEL:
          dragging = false;
          if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP && dy > Screen.dp(56f) && swipedDown != null) {
            swipedDown.run();
          } else {
            animate().translationY(lift).setDuration(180).start();
          }
          return true;
      }
      return true;
    }
  }

  /** The card: while its pages slide, its height goes from one page's to the other's */
  private static final class MorphCard extends FrameLayout {
    private int fromHeight = -1, toHeight;
    private float factor;

    MorphCard (Context context) {
      super(context);
    }

    void morph (int from, int to, float f) {
      fromHeight = from;
      toHeight = to;
      factor = f;
      requestLayout();
    }

    void stopMorph () {
      fromHeight = -1;
      requestLayout();
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      if (fromHeight >= 0) {
        setMeasuredDimension(getMeasuredWidth(), Math.round(fromHeight + (toHeight - fromHeight) * factor));
      }
    }
  }

  /** Keeps the column's top where it is while the card under the pill changes its height (the column is pinned to the bottom) */
  private static void pinTop (Host host) {
    if (host.pinned) return; // once: from then on the column's top stays where the menu opened, whatever the card's height
    host.pinned = true;
    View column = host.column;
    final int topBefore = column.getTop() + Math.round(column.getTranslationY());
    View.OnLayoutChangeListener l = (v, l1, t, r, b, ol, ot, or, ob) -> {
      int translation = topBefore - v.getTop();
      int overflow = v.getBottom() + translation - (((View) v.getParent()).getHeight() - Screen.dp(12f));
      if (overflow > 0) translation -= overflow; // off the bottom: then it moves up
      v.setTranslationY(translation);
    };
    column.addOnLayoutChangeListener(l);
  }

  /** «Reactions: N» → who reacted, in the card itself: the main page goes left, the list comes from the right */
  private static void openReactors (MessagesController c, Host host, TGMessage message) {
    if (host.animating || host.reactorsPage != null || !(host.card instanceof MorphCard) || host.cardMain == null) return;
    host.animating = true;
    org.thunderdog.challegram.telegram.Tdlib tdlib = message.tdlib();
    // the list first (it's quick); what's known already if the server is slow
    final boolean[] shown = {false};
    Runnable[] show = new Runnable[1];
    final TdApi.AddedReaction[][] loaded = {null};
    show[0] = () -> {
      if (shown[0] || host.dismissing) return;
      shown[0] = true;
      slideReactors(c, host, message, loaded[0]);
    };
    tdlib.client().send(new TdApi.GetMessageAddedReactions(message.getChatId(), message.getSmallestId(), null, "", 50), result -> {
      if (result.getConstructor() == TdApi.AddedReactions.CONSTRUCTOR) loaded[0] = ((TdApi.AddedReactions) result).reactions;
      UI.post(show[0]);
    });
    UI.post(show[0], 450);
  }

  private static void slideReactors (MessagesController c, Host host, TGMessage message, @Nullable TdApi.AddedReaction[] list) {
    MorphCard card = (MorphCard) host.card;
    LinearLayout main = host.cardMain;
    if (list == null) list = recentReactions(message);
    View page = reactorsPage(c, host, message, list);
    int width = card.getWidth();
    card.addView(page, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    page.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    host.reactorsPage = page;
    slidePages(host, card.getHeight(), page.getMeasuredHeight(), main, page, true, () -> main.setVisibility(View.GONE));
    org.thunderdog.challegram.Tgx101Diag.mark("menu: who reacted (" + list.length + ")");
  }

  private static void closeReactors (Host host) {
    if (host.animating || host.reactorsPage == null || !(host.card instanceof MorphCard) || host.cardMain == null) return;
    host.animating = true;
    MorphCard card = (MorphCard) host.card;
    LinearLayout main = host.cardMain;
    View page = host.reactorsPage;
    main.setVisibility(View.VISIBLE);
    main.measure(View.MeasureSpec.makeMeasureSpec(card.getWidth(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    slidePages(host, card.getHeight(), main.getMeasuredHeight(), page, main, false, () -> {
      card.removeView(page);
      host.reactorsPage = null;
    });
  }

  /** One page leaves (left when going in, right when going back), the other comes; the card's height follows; the pill fades */
  private static void slidePages (Host host, int fromHeight, int toHeight, View out, View in, boolean forward, Runnable after) {
    MorphCard card = (MorphCard) host.card;
    int width = card.getWidth();
    pinTop(host);
    in.setTranslationX(forward ? width : -width);
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
    a.setDuration(360);
    a.setInterpolator(MORPH);
    a.addUpdateListener(anim -> {
      float f = (float) anim.getAnimatedValue();
      card.morph(fromHeight, toHeight, f);
      out.setTranslationX((forward ? -width : width) * f);
      out.setAlpha(1f - .6f * f);
      in.setTranslationX((forward ? width : -width) * (1f - f));
      in.setAlpha(.4f + .6f * f);
      if (host.pill != null) host.pill.setAlpha(forward ? 1f - clamp01(f / .6f) : clamp01((f - .4f) / .6f));
    });
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        out.setTranslationX(0f);
        out.setAlpha(1f);
        in.setAlpha(1f);
        if (host.pill != null) host.pill.setVisibility(forward ? View.INVISIBLE : View.VISIBLE);
        after.run();
        card.stopMorph();
        host.animating = false;
      }
    });
    if (host.pill != null) host.pill.setVisibility(View.VISIBLE);
    a.start();
  }

  /** Without the server's list: the recent reactors the message itself carries */
  private static TdApi.AddedReaction[] recentReactions (TGMessage message) {
    List<TdApi.AddedReaction> result = new ArrayList<>();
    org.thunderdog.challegram.data.TGReactions reactions = message.getMessageReactions();
    if (reactions != null && reactions.getReactions() != null && reactions.getReactions().reactions != null) {
      for (TdApi.MessageReaction reaction : reactions.getReactions().reactions) {
        if (reaction.recentSenderIds == null) continue;
        for (TdApi.MessageSender sender : reaction.recentSenderIds) {
          result.add(new TdApi.AddedReaction(reaction.type, sender, false, 0));
        }
      }
    }
    return result.toArray(new TdApi.AddedReaction[0]);
  }

  /** «← Back», a row of tabs when there are several kinds, then: face, name, ♡ when, the reaction */
  private static View reactorsPage (MessagesController c, Host host, TGMessage message, TdApi.AddedReaction[] list) {
    Context context = c.context();
    LinearLayout page = new LinearLayout(context);
    page.setOrientation(LinearLayout.VERTICAL);
    LinearLayout back = new LinearLayout(context);
    back.setOrientation(LinearLayout.HORIZONTAL);
    back.setGravity(Gravity.CENTER_VERTICAL);
    back.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
    ImageView arrow = new ImageView(context);
    arrow.setImageResource(R.drawable.baseline_arrow_back_24);
    arrow.setColorFilter(Theme.getColor(ColorId.icon));
    back.addView(arrow, new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f)));
    TextView backText = new TextView(context);
    backText.setText(Lang.getString(R.string.Tgx101Back));
    Settings.tgx101MenuText(backText, 15f);
    backText.setTextColor(Theme.getColor(ColorId.text));
    LinearLayout.LayoutParams backTextParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    backTextParams.leftMargin = Screen.dp(16f);
    back.addView(backText, backTextParams);
    Views.setClickable(back);
    org.thunderdog.challegram.support.Tgx101PressBubble.set(back);
    back.setOnClickListener(v -> closeReactors(host)); // user 2026-10-18: out of the list only by the arrow
    page.addView(back, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Settings.tgx101MenuRow(44f)));
    page.addView(divider(context));

    LinearLayout rows = new LinearLayout(context);
    rows.setOrientation(LinearLayout.VERTICAL);
    // tabs: «All N», then each reaction with its count — as in Telegram, only when there's more than one kind
    java.util.LinkedHashMap<String, Integer> kinds = new java.util.LinkedHashMap<>();
    for (TdApi.AddedReaction r : list) {
      String key = reactionText(r.type);
      kinds.put(key, (kinds.containsKey(key) ? kinds.get(key) : 0) + 1);
    }
    final String[] filter = {null};
    Runnable[] fill = new Runnable[1];
    fill[0] = () -> {
      rows.removeAllViews();
      for (TdApi.AddedReaction r : list) {
        if (filter[0] != null && !filter[0].equals(reactionText(r.type))) continue;
        rows.addView(reactorRow(c, host, message, r));
      }
    };
    if (kinds.size() > 1) {
      android.widget.HorizontalScrollView tabsScroll = new android.widget.HorizontalScrollView(context);
      tabsScroll.setHorizontalScrollBarEnabled(false);
      LinearLayout tabs = new LinearLayout(context);
      tabs.setOrientation(LinearLayout.HORIZONTAL);
      tabs.setPadding(Screen.dp(10f), Screen.dp(8f), Screen.dp(10f), Screen.dp(4f));
      List<TextView> chips = new ArrayList<>();
      List<String> keys = new ArrayList<>();
      keys.add(null);
      keys.addAll(kinds.keySet());
      for (String key : keys) {
        TextView chip = new org.thunderdog.challegram.widget.EmojiTextView(context);
        chip.setText(key == null ? Lang.getString(R.string.Tgx101ReactedAll, list.length) : key + " " + kinds.get(key));
        Settings.tgx101MenuText(chip, 13.5f);
        chip.setTypeface(Fonts.getRobotoMedium());
        chip.setPadding(Screen.dp(12f), Screen.dp(5f), Screen.dp(12f), Screen.dp(5f));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.rightMargin = Screen.dp(6f);
        tabs.addView(chip, cp);
        chips.add(chip);
        Views.setClickable(chip);
        chip.setOnClickListener(v -> {
          filter[0] = key;
          for (int i = 0; i < chips.size(); i++) styleChip(chips.get(i), chips.get(i) == v);
          fill[0].run();
        });
      }
      for (int i = 0; i < chips.size(); i++) styleChip(chips.get(i), i == 0);
      tabsScroll.addView(tabs);
      page.addView(tabsScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    fill[0].run();
    // up to six and a half rows, the rest scroll (a peek says «there's more»)
    ScrollView scroll = new ScrollView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Settings.tgx101MenuRow(52f) * 13 / 2, MeasureSpec.AT_MOST));
      }
    };
    scroll.setVerticalScrollBarEnabled(false);
    scroll.addView(rows);
    page.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    page.setPadding(0, 0, 0, Screen.dp(4f));
    return page;
  }

  private static void styleChip (TextView chip, boolean chosen) {
    int accent = Theme.getColor(ColorId.iconActive);
    chip.setTextColor(chosen ? 0xffffffff : Theme.getColor(ColorId.text));
    chip.setBackground(roundedFill(chosen ? accent : me.vkryl.core.ColorUtils.alphaColor(.12f, accent), Screen.dp(14f)));
  }

  private static GradientDrawable roundedFill (int color, float radius) {
    GradientDrawable drawable = new GradientDrawable();
    drawable.setColor(color);
    drawable.setCornerRadius(radius);
    return drawable;
  }

  private static String reactionText (TdApi.ReactionType type) {
    return type.getConstructor() == TdApi.ReactionTypeEmoji.CONSTRUCTOR ? ((TdApi.ReactionTypeEmoji) type).emoji : "❤";
  }

  private static View reactorRow (MessagesController c, Host host, TGMessage message, TdApi.AddedReaction r) {
    Context context = c.context();
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(12f), 0, Screen.dp(14f), 0);
    List<TdApi.MessageSender> one = new ArrayList<>();
    one.add(r.senderId);
    row.addView(new Faces(context, message.tdlib(), one, 34f), new LinearLayout.LayoutParams(Screen.dp(38f), Screen.dp(38f)));
    LinearLayout texts = new LinearLayout(context);
    texts.setOrientation(LinearLayout.VERTICAL);
    TextView name = new org.thunderdog.challegram.widget.EmojiTextView(context);
    name.setText(message.tdlib().senderName(r.senderId));
    Settings.tgx101MenuText(name, 15f);
    name.setTextColor(Theme.getColor(ColorId.text));
    name.setSingleLine(true);
    name.setEllipsize(TextUtils.TruncateAt.END);
    texts.addView(name);
    if (r.date != 0) {
      TextView when = new TextView(context);
      when.setText("♡ " + Lang.getRelativeTimestamp(r.date, java.util.concurrent.TimeUnit.SECONDS));
      Settings.tgx101MenuText(when, 12.5f);
      when.setTextColor(Theme.getColor(ColorId.textLight));
      when.setSingleLine(true);
      texts.addView(when);
    }
    LinearLayout.LayoutParams textsParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    textsParams.leftMargin = Screen.dp(12f);
    row.addView(texts, textsParams);
    TextView emoji = new org.thunderdog.challegram.widget.EmojiTextView(context);
    emoji.setText(reactionText(r.type));
    Settings.tgx101MenuText(emoji, 19f);
    row.addView(emoji);
    Views.setClickable(row);
    org.thunderdog.challegram.support.Tgx101PressBubble.set(row);
    row.setOnClickListener(v -> {
      dismiss(host);
      message.tdlib().ui().openSenderProfile(c, r.senderId, null);
    });
    row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Settings.tgx101MenuRow(52f)));
    return row;
  }

  /** The plain dim behind the menu — 30 % black, as in the official app */
  public static final int MENU_DIM = 0x4d000000;

  static Drawable blurredBackground (ViewController<?> c) {
    // TGx101 (user 2026-10-12 20:56, variant 3): no blur by default — the same plain dim as the sheets that open from
    // the menu (the blur then turning into a dim was what jarred); with MagiX «Blur» on, both blur
    if (!org.thunderdog.challegram.unsorted.Settings.instance().tgx101MenuBlur()) {
      return new android.graphics.drawable.ColorDrawable(PopupLayout.tgx101Dim()); // the same dim as the windows it opens
    }
    android.graphics.Bitmap bitmap = blurredScreen(c.context(), 0x40000000);
    if (bitmap != null) {
      return new BlurDrawable(bitmap, imeHeight(c.context()), 0x40000000);
    }
    return new android.graphics.drawable.ColorDrawable(0x59000000);
  }

  /** Height of the keyboard on screen now (0 when it's closed) */
  public static int imeHeight (android.app.Activity activity) {
    androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat.getRootWindowInsets(activity.getWindow().getDecorView());
    return insets != null && insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) ? insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.ime()).bottom : 0;
  }

  /** TGx101 (user's video 2026-10-13 11:57 «при появлении подтверждения прыгает весь чат»): a picture of the window can't
   *  have the keyboard in it (it's another window) — laid over everything, the keyboard vanished and the chat seemed to
   *  drop, then came back. The blurred picture covers only the part above the keyboard; over the keyboard, the same dim */
  public static final class BlurDrawable extends Drawable {
    public final android.graphics.Bitmap bitmap;
    public final int imeHeight, dim;
    private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);
    private final android.graphics.Paint dimPaint = new android.graphics.Paint();
    private final android.graphics.Rect src = new android.graphics.Rect(), dst = new android.graphics.Rect();
    private int alpha = 255;

    public BlurDrawable (android.graphics.Bitmap bitmap, int imeHeight, int dim) {
      this.bitmap = bitmap;
      this.imeHeight = imeHeight;
      this.dim = dim;
    }

    public BlurDrawable copy () {
      return new BlurDrawable(bitmap, imeHeight, dim);
    }

    @Override
    public void draw (@androidx.annotation.NonNull android.graphics.Canvas c) {
      android.graphics.Rect b = getBounds();
      int ime = Math.max(0, Math.min(imeHeight, b.height()));
      int top = b.height() - ime;
      src.set(0, 0, bitmap.getWidth(), Math.max(1, Math.round(bitmap.getHeight() * (top / (float) Math.max(1, b.height())))));
      dst.set(b.left, b.top, b.right, b.top + top);
      paint.setAlpha(alpha);
      c.drawBitmap(bitmap, src, dst, paint);
      if (ime > 0) {
        dimPaint.setColor(me.vkryl.core.ColorUtils.alphaColor((android.graphics.Color.alpha(dim) / 255f) * (alpha / 255f), 0xff000000));
        c.drawRect(b.left, b.top + top, b.right, b.bottom, dimPaint);
      }
    }

    @Override
    public void setAlpha (int alpha) {
      this.alpha = alpha;
      invalidateSelf();
    }

    @Override
    public int getAlpha () {
      return alpha;
    }

    @Override
    public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity () {
      return android.graphics.PixelFormat.TRANSLUCENT;
    }
  }

  /** The window as it is now, small and blurred, with a dim over it; null if it can't be taken */
  public static @Nullable android.graphics.Bitmap blurredScreen (android.app.Activity activity, int dim) {
    try {
      View source = activity.getWindow().getDecorView();
      int width = source.getWidth(), height = source.getHeight();
      if (width > 0 && height > 0) {
        final float scale = 1f / 8f;
        final long tgx101At = android.os.SystemClock.uptimeMillis(); // (2026-10-28) its cost, for the OnePlus «reactions jerk» case
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(Math.max(1, (int) (width * scale)), Math.max(1, (int) (height * scale)), android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        canvas.scale(scale, scale);
        source.draw(canvas);
        boxBlur(bitmap, 3);
        boxBlur(bitmap, 3);
        new android.graphics.Canvas(bitmap).drawColor(dim);
        org.thunderdog.challegram.Tgx101Diag.mark("menu blur: picture " + bitmap.getWidth() + "x" + bitmap.getHeight() + " in " + (android.os.SystemClock.uptimeMillis() - tgx101At) + " ms");
        return bitmap;
      }
    } catch (Throwable ignored) { }
    return null;
  }

  private static void setHeader (Host host, ViewController.OptionItem item) {
    TextView header = host.readDateView;
    header.setText(item.name);
    Drawable icon = item.icon != 0 ? Drawables.get(header.getResources(), item.icon) : null;
    if (icon != null) {
      icon = icon.mutate();
      icon.setColorFilter(Paints.getColorFilter(Theme.getColor(ColorId.textLight)));
    }
    if (Lang.rtl()) {
      header.setCompoundDrawablesWithIntrinsicBounds(null, null, icon, null);
    } else {
      header.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
    }
    header.setVisibility(View.VISIBLE);
    host.readDateDivider.setVisibility(View.VISIBLE);
  }

  private static TextView row (Context context, Host host, ViewController.OptionItem item, OptionDelegate delegate, boolean isDelete) {
    TextView row = item.id == R.id.btn_messageMore ? new org.thunderdog.challegram.navigation.Tgx101MoreMorph.Row(context) : new TextView(context);
    row.setId(item.id);
    row.setTypeface(Fonts.getRobotoRegular());
    row.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    row.setSingleLine(true);
    row.setEllipsize(TextUtils.TruncateAt.END);
    row.setGravity(Gravity.CENTER_VERTICAL | (Lang.rtl() ? Gravity.RIGHT : Gravity.LEFT));
    row.setPadding(Screen.dp(16f), 0, Screen.dp(16f), 0);
    row.setCompoundDrawablePadding(Screen.dp(14f));
    // TGx101 (user 2026-10-05): «Delete» — red icon, the word in the normal text colour; «Select» — icon in the brand blue
    int textColorId = isDelete ? ColorId.text : OptionsLayoutColor.text(item);
    // (user 2026-11-23 «у нас сильно белое всё, чуть приглушить», as the reference) the words a little softer than full text
    row.setTextColor(textColorId == ColorId.text ? me.vkryl.core.ColorUtils.alphaColor(.9f, Theme.getColor(ColorId.text)) : Theme.getColor(textColorId));
    row.setText(shortName(item));
    Settings.tgx101StyleRow(row, 15f);
    if (item.icon != 0) {
      Drawable icon = Drawables.get(context.getResources(), outlined(item.icon));
      if (icon != null) {
        icon = icon.mutate();
        // (user 2026-11-23 «значки внизу не должны отличаться по контрасту — сделай везде одинаковые»): every icon of the
        // menu in the text's colour; (user 2026-12-30 «покрась всё-таки корзинку в красный цвет») «Delete» alone is red
        icon.setColorFilter(Paints.getColorFilter(item.id == R.id.btn_messageSelect ? Theme.chatSendButtonColor() : iconColorOf(item.id)));
        int size = Math.round(Screen.dp(21f) * Math.max(1f, Settings.tgx101UiScale())); // grows with the text (user 2026-11-23)
        icon.setBounds(0, 0, size, size);
        if (Lang.rtl()) {
          row.setCompoundDrawables(null, null, icon, null);
        } else {
          row.setCompoundDrawables(icon, null, null, null);
        }
      }
    }
    row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Settings.tgx101MenuRow(44f)));
    Views.setClickable(row);
    org.thunderdog.challegram.support.Tgx101PressBubble.set(row);
    Tgx101FullText.attach(row, null, item.name); // «Цитатой в…»: a hold shows the whole item
    row.setOnClickListener(v -> {
      if (item.id == R.id.btn_tgx101SelectInPlace && host.selectInPlace != null) {
        // close the menu at once, then select: the menu closing later took the selection down with it
        // (user 2026-12-08 «незаметно всегда»): the card and the dim melt away (200 ms) instead of going in one frame; the
        // selection starts once the window is gone — the menu still closing used to take the selection down with it
        if (host.dismissing) return;
        dismiss(host);
        UI.post(host.selectInPlace, 220);
        return;
      }
      if (item.id == R.id.btn_messageMore && host.moreLoader != null) {
        showMore(context, host, (TextView) v); // inside this card: the dimmed screen behind stays as it is
        return;
      }
      // Close right away, then act: "Share" and "Pin" open their own windows, which the closing
      // menu used to take down with it
      if (host.dismissing) return;
      host.dismissing = true;
      // the dim stays: the menu window (its card hidden at once) waits for a sheet opened by the action, which takes the
      // dim over and then closes it; with no sheet it fades out (user 2026-10-12 21:10, 2026-10-13 12:15)
      PopupLayout.tgx101HandOff(host.popup);
      tgx101Act(host, delegate, v);
    });
    return row;
  }

  /** TGx101 (user 2026-11-23 «меньше значков с заливкой — бросается в глаза; значки везде одинаковые по контрасту»):
   *  the menu draws outlined icons in place of the filled ones, all in the text's colour */
  /** The menu's icons: the text's colour, softened (80 %) — between the old grey and full white */
  private static int iconColorOf (int id) {
    return id == R.id.btn_messageDelete ? Theme.getColor(ColorId.iconNegative) : tgx101IconColor();
  }

  static int tgx101IconColor () {
    return me.vkryl.core.ColorUtils.alphaColor(.8f, Theme.getColor(ColorId.text));
  }

  /** TGx101 (user 2026-11-23, mockup «Значки меню», style Б; «переноси везде»): every menu and window of the app draws these
   *  thin outlined icons in place of the filled ones, unless «Контурные значки» is off */
  public static int outlined (int icon) {
    if (!Settings.instance().tgx101MenuOutlinedIcons()) return icon;
    if (icon == R.drawable.baseline_reply_24) return R.drawable.tgx101_o_reply_24;
    if (icon == R.drawable.baseline_delete_24) return R.drawable.tgx101_o_delete_24;
    if (icon == R.drawable.baseline_delete_forever_24) return R.drawable.tgx101_o_delete_24;
    if (icon == R.drawable.baseline_edit_24) return R.drawable.tgx101_o_edit_24;
    if (icon == R.drawable.tgx101_flag_24) return R.drawable.tgx101_o_flag_24;
    if (icon == R.drawable.baseline_bookmark_24) return R.drawable.tgx101_o_bookmark_24;
    if (icon == R.drawable.baseline_forward_24) return R.drawable.tgx101_o_forward_24;
    if (icon == R.drawable.deproko_baseline_pin_24) return R.drawable.tgx101_o_pin_24;
    if (icon == R.drawable.deproko_baseline_pin_undo_24) return R.drawable.tgx101_o_unpin_24;
    if (icon == R.drawable.baseline_music_note_24) return R.drawable.tgx101_o_music_24;
    if (icon == R.drawable.tgx101_storage_tiles_24) return R.drawable.tgx101_o_storage_24; // (user 2026-12-14, the «Chats» hold menu)
    // (user 2026-12-14 «проверяй на безупречность»): the rest of the bottom menu's hold menus
    if (icon == R.drawable.baseline_brightness_2_24) return R.drawable.tgx101_o_moon_24;
    if (icon == R.drawable.baseline_account_circle_24) return R.drawable.tgx101_o_account_circle_24;
    if (icon == R.drawable.baseline_security_24) return R.drawable.tgx101_o_shield_24;
    if (icon == R.drawable.baseline_format_list_bulleted_type_24) return R.drawable.tgx101_o_list_24;
    if (icon == R.drawable.baseline_group_24) return R.drawable.tgx101_o_group_24;
    if (icon == R.drawable.baseline_bullhorn_24) return R.drawable.tgx101_o_megaphone_24;
    if (icon == R.drawable.baseline_sync_24) return R.drawable.tgx101_o_sync_24;
    if (icon == R.drawable.tgx101_gazeta_24) return R.drawable.tgx101_o_gazeta_24;
    if (icon == R.drawable.baseline_file_download_24) return R.drawable.tgx101_o_download_24;
    if (icon == R.drawable.baseline_report_24) return R.drawable.tgx101_o_report_24;
    if (icon == R.drawable.baseline_content_copy_24) return R.drawable.tgx101_o_copy_24;
    if (icon == R.drawable.baseline_link_24) return R.drawable.tgx101_o_link_24;
    if (icon == R.drawable.baseline_translate_24) return R.drawable.tgx101_o_translate_24;
    if (icon == R.drawable.baseline_cancel_24) return R.drawable.tgx101_o_cancel_24;
    if (icon == R.drawable.baseline_close_24) return R.drawable.tgx101_o_close_24;
    if (icon == R.drawable.baseline_warning_24) return R.drawable.tgx101_o_warning_24;
    if (icon == R.drawable.baseline_visibility_24) return R.drawable.tgx101_o_visibility_24;
    if (icon == R.drawable.baseline_eye_off_24) return R.drawable.tgx101_o_eye_off_24;
    if (icon == R.drawable.baseline_check_24) return R.drawable.tgx101_o_check_24;
    if (icon == R.drawable.baseline_check_circle_24) return R.drawable.tgx101_o_check_circle_24;
    if (icon == R.drawable.baseline_remove_circle_24) return R.drawable.tgx101_o_remove_circle_24;
    if (icon == R.drawable.baseline_folder_24) return R.drawable.tgx101_o_folder_24;
    if (icon == R.drawable.baseline_info_24) return R.drawable.tgx101_o_info_24;
    if (icon == R.drawable.baseline_error_24) return R.drawable.tgx101_o_error_24;
    if (icon == R.drawable.baseline_image_24) return R.drawable.tgx101_o_image_24;
    if (icon == R.drawable.baseline_person_add_24) return R.drawable.tgx101_o_person_add_24;
    if (icon == R.drawable.baseline_person_24) return R.drawable.tgx101_o_person_24;
    if (icon == R.drawable.baseline_notifications_24) return R.drawable.tgx101_o_notifications_24;
    if (icon == R.drawable.baseline_notifications_off_24) return R.drawable.tgx101_o_notifications_off_24;
    if (icon == R.drawable.baseline_search_24) return R.drawable.tgx101_o_search_24;
    if (icon == R.drawable.baseline_date_range_24) return R.drawable.tgx101_o_date_range_24;
    if (icon == R.drawable.baseline_archive_24) return R.drawable.tgx101_o_archive_24;
    if (icon == R.drawable.baseline_mic_24) return R.drawable.tgx101_o_mic_24;
    if (icon == R.drawable.baseline_block_24) return R.drawable.tgx101_o_block_24;
    if (icon == R.drawable.baseline_open_in_browser_24) return R.drawable.tgx101_o_open_in_browser_24;
    if (icon == R.drawable.baseline_lock_24) return R.drawable.tgx101_o_lock_24;
    if (icon == R.drawable.baseline_chat_bubble_24) return R.drawable.tgx101_o_chat_24;
    if (icon == R.drawable.baseline_settings_24) return R.drawable.tgx101_o_settings_24;
    if (icon == R.drawable.baseline_insert_drive_file_24) return R.drawable.tgx101_o_file_24;
    if (icon == R.drawable.baseline_camera_alt_24) return R.drawable.tgx101_o_camera_24;
    if (icon == R.drawable.baseline_phone_24) return R.drawable.tgx101_o_phone_24;
    if (icon == R.drawable.baseline_add_24) return R.drawable.tgx101_o_add_24;
    if (icon == R.drawable.baseline_label_24) return R.drawable.tgx101_o_label_24;
    if (icon == R.drawable.baseline_stars_24) return R.drawable.tgx101_o_stars_24;
    if (icon == R.drawable.baseline_forum_24) return R.drawable.tgx101_o_forum_24;
    if (icon == R.drawable.baseline_unsubscribe_24) return R.drawable.tgx101_o_unread_24;
    if (icon == R.drawable.baseline_mark_chat_unread_24) return R.drawable.tgx101_o_unread_24;
    if (icon == R.drawable.baseline_done_all_24) return R.drawable.tgx101_o_done_all_24;
    if (icon == R.drawable.baseline_unarchive_24) return R.drawable.tgx101_o_unarchive_24;
    if (icon == R.drawable.baseline_share_arrow_24) return R.drawable.tgx101_o_forward_24;
    // (user 2026-12-15 «опять вернулась эта убогая иконка… удали её из кода… прежняя иконка для всех»): the thin
    // outlined share icon is gone; outlined or not, share is the viewer's dots-and-lines icon
    if (icon == R.drawable.baseline_share_24) return R.drawable.tgx101_share_links_24;
    // (user 2026-11-27 «все иконки одинакового размера… половина с контурами половина залитая»): the chat ⋮ menu's rest
    if (icon == R.drawable.baseline_call_24) return R.drawable.tgx101_o_phone_24;
    if (icon == R.drawable.baseline_videocam_24) return R.drawable.tgx101_o_videocam_24;
    if (icon == R.drawable.baseline_delete_sweep_24) return R.drawable.tgx101_o_clear_history_24;
    if (icon == R.drawable.baseline_backspace_24) return R.drawable.tgx101_o_erase_24;
    if (icon == R.drawable.baseline_auto_delete_24) return R.drawable.tgx101_o_auto_delete_24;
    if (icon == R.drawable.baseline_exit_to_app_24) return R.drawable.tgx101_o_exit_24;
    if (icon == R.drawable.baseline_logout_24) return R.drawable.tgx101_o_exit_24;
    if (icon == R.drawable.deproko_baseline_attach_26) return R.drawable.tgx101_o_attach_24;
    if (icon == R.drawable.baseline_arrow_back_24) return R.drawable.tgx101_o_arrow_back_24;
    if (icon == R.drawable.baseline_volume_off_24) return R.drawable.tgx101_o_volume_off_24;
    if (icon == R.drawable.baseline_volume_up_24) return R.drawable.tgx101_o_volume_up_24;
    if (icon == R.drawable.baseline_notifications_paused_24) return R.drawable.tgx101_o_notifications_paused_24;
    if (icon == R.drawable.baseline_notifications_active_24) return R.drawable.tgx101_o_notifications_active_24;
    if (icon == R.drawable.baseline_tune_24) return R.drawable.tgx101_o_tune_24;
    if (icon == R.drawable.baseline_help_24) return R.drawable.tgx101_o_help_24;
    // ⋮ and ⋯ stay the solid dots everywhere (user 2026-11-25 «точки верни как было. везде»)
    return icon;
  }

  /** The «blocks» view's row: reply, delete, edit, forward (in this order, those the message has) */
  private static final int[] BLOCK_ICON_IDS = {R.id.btn_messageReply, R.id.btn_messageDelete, R.id.btn_messageEdit, R.id.btn_messageShare};
  public static final int MAX_BLOCK_ICONS = 4, MIN_BLOCK_ICONS = 4; // (user 2026-11-24 «оставь только 4, с пятью слишком широкие»)

  /** (user 2026-11-23 «кнопки в этом меню тоже нужно ставить самим»): the icons chosen in the settings, or the default */
  public static int[] blockIconIds () {
    String saved = Settings.instance().tgx101MessageMenuBlockIcons();
    if (saved == null) return BLOCK_ICON_IDS;
    List<Integer> ids = new ArrayList<>();
    for (String part : saved.split(",")) {
      try {
        int place = Integer.parseInt(part.trim());
        if (place >= 0 && place < ORDERABLE_IDS.length && ids.size() < MAX_BLOCK_ICONS) ids.add(ORDERABLE_IDS[place]);
      } catch (NumberFormatException ignored) { }
    }
    int[] out = new int[ids.size()];
    for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
    return out;
  }

  public static boolean isBlockIcon (int id) {
    int key = orderKey(id);
    for (int x : blockIconIds()) if (x == key) return true;
    return false;
  }

  public static int[] defaultBlockIconIds () {
    return BLOCK_ICON_IDS;
  }

  private static View iconButton (Context context, Host host, ViewController.OptionItem item, OptionDelegate delegate) {
    ImageView button = new ImageView(context);
    button.setId(item.id);
    // the icon grows with the text size chosen (user 2026-11-23 «иконки тоже должны вырастать вместе с текстом»)
    float iconScale = Math.max(1f, Settings.tgx101UiScale());
    button.setScaleType(ImageView.ScaleType.FIT_CENTER);
    int pad = Math.max(0, (Screen.dp(54f) - Math.round(Screen.dp(24f) * iconScale)) / 2);
    button.setPadding(0, pad, 0, pad);
    boolean isDelete = item.id == R.id.btn_messageDelete;
    Drawable icon = item.icon != 0 ? Drawables.get(context.getResources(), outlined(item.icon)) : null;
    if (icon != null) {
      icon = icon.mutate();
      icon.setColorFilter(Paints.getColorFilter(iconColorOf(item.id)));
      button.setImageDrawable(icon);
    }
    button.setContentDescription(item.name);
    Views.setClickable(button);
    // no ripple: the icon under the finger only takes its colour (user 2026-11-24)
    button.setOnLongClickListener(v -> { // a hold says what the icon does
      UI.showToast(item.name != null ? item.name.toString() : "", android.widget.Toast.LENGTH_SHORT);
      return true;
    });
    button.setOnClickListener(v -> runItem(host, delegate, v));
    return button;
  }

  // (user 2026-11-24 «водить по кнопкам нижнего меню, не отрывая палец; кнопки красятся в цвета справа налево: красный,
  // зелёный, синий, фиолетовый»): the button under the finger takes its colour — the icon and a soft round behind it
  private static final int[] ICON_HOVER_COLORS = {0xffe5484d, 0xff30a46c, 0xff3e8ed0, 0xff8e4ec6};

  private static int hoverColorOf (ViewGroup row, View child) {
    int fromRight = row.getChildCount() - 1 - row.indexOfChild(child);
    if (Lang.rtl()) fromRight = row.indexOfChild(child);
    return ICON_HOVER_COLORS[Math.max(0, Math.min(ICON_HOVER_COLORS.length - 1, fromRight))];
  }

  // (user 2026-11-24 «серой подводки под пальцем быть не должно — только перекрашенная иконка, без изменения размера»)
  private static void paintIcon (View icon, boolean on) {
    if (!(icon instanceof ImageView) || !(icon.getParent() instanceof ViewGroup)) return;
    Drawable d = ((ImageView) icon).getDrawable();
    if (d != null) d.setColorFilter(Paints.getColorFilter(on ? hoverColorOf((ViewGroup) icon.getParent(), icon) : iconColorOf(icon.getId())));
    icon.invalidate();
  }

  /** (user video 2026-11-24: icons stayed big and coloured — two trackers each cleared only its own) one coloured icon
   *  per menu, whoever moves the finger */
  static void hoverIcon (Host host, @Nullable View now, boolean tick) {
    View old = host.hoveredIcon;
    if (old == now) return;
    if (old != null) paintIcon(old, false);
    host.hoveredIcon = now;
    if (now != null) {
      paintIcon(now, true);
      if (tick) org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK);
    }
  }

  /** The row of icons: a finger put on it may slide along the buttons and lets go on the one it wants */
  private static final class IconRow extends LinearLayout {
    private final Host host;
    private @Nullable View hovered;
    private final Runnable sayName = () -> {
      if (hovered != null && hovered.getContentDescription() != null) UI.showToast(hovered.getContentDescription().toString(), android.widget.Toast.LENGTH_SHORT);
    };

    IconRow (Context context, Host host) {
      super(context);
      this.host = host;
    }

    @Override
    public boolean onInterceptTouchEvent (android.view.MotionEvent e) {
      return true; // the row handles the finger itself
    }

    private @Nullable View childAt (float x) {
      for (int i = 0; i < getChildCount(); i++) {
        View c = getChildAt(i);
        if (x >= c.getLeft() && x < c.getRight()) return c;
      }
      return null;
    }

    @Override
    public boolean onTouchEvent (android.view.MotionEvent e) {
      if (host.dismissing) return false;
      switch (e.getActionMasked()) {
        case android.view.MotionEvent.ACTION_DOWN:
        case android.view.MotionEvent.ACTION_MOVE: {
          getParent().requestDisallowInterceptTouchEvent(true);
          // off the row by more than its height — nothing is picked
          boolean near = e.getY() > -getHeight() && e.getY() < getHeight() * 2;
          View now = near ? childAt(e.getX()) : null;
          if (now != hovered) {
            hoverIcon(host, now, true);
            hovered = now;
            removeCallbacks(sayName);
            if (now != null) postDelayed(sayName, 600); // resting on a button says what it does
          }
          return true;
        }
        case android.view.MotionEvent.ACTION_UP: {
          removeCallbacks(sayName);
          View picked = hovered;
          hovered = null;
          if (picked != null) {
            org.thunderdog.challegram.Tgx101Diag.mark("menu: icon picked in the row");
            picked.performClick();
          }
          return true;
        }
        case android.view.MotionEvent.ACTION_CANCEL:
          removeCallbacks(sayName);
          hoverIcon(host, null, false);
          hovered = null;
          return true;
      }
      return true;
    }
  }

  /** (user 2026-12-08 «незаметно всегда… где что-то скрывается резко с экрана»): the card melts in 120 ms over the chat
   *  instead of going in one frame; the dim stays for the window the action opens */
  /** The action runs once the card has mostly melted: it holds the main thread ~100 ms (Xiaomi, «Copy» and «Reply»), and
   *  run at once it ate the fade's frames — the card went from full to 3 % in one frame */

  /** The action runs once the card (and, with no window to come, the dim too) has melted: it holds the main thread
   *  ~100 ms (Xiaomi, «Copy», «Reply»), and run at once it ate the frames — the card went in one frame, the dim in two */
  private static void tgx101Act (Host host, OptionDelegate delegate, View v) {
    // (user 2026-12-10 recording «слишком плавно уходит и рывками… посмотри в эталоне»): the waits were real time while the
    // fade follows the phone's animation scale — at 0.5× the card was gone in 75 ms and «Delete?» came 130 ms later onto an
    // empty dim. Now both follow the scale, and a window starts while the card is still melting: they cross as in the reference
    float scale = org.thunderdog.challegram.U.getAnimationScale(v.getContext());
    if (opensNoWindow(v.getId())) {
      PopupLayout.tgx101ReleaseDimAtOnce(); // nothing will take the dim over: it melts with the card
      UI.post(() -> delegate.onOptionItemPressed(v, v.getId()), (long) (TGX101_DIM_FADE * scale));
    } else {
      // (user 2026-12-10 recording «стала ещё хуже»: run 20 ms into the fade, the window's ~50 ms build ate it — the card went
      // in 2 frames) the window is built right away, before the fade starts; the card then melts over it
      // (user 2026-12-31 «ты подобную анимацию, как в трёх точках, используешь везде?» — «всё сразу»): a card that opens takes the
      // place of this one, over the same dim; anything else — as before
      if (host.card instanceof ViewGroup && host.reactorsPage == null && host.panel == null && host.content != null && host.content.getAlpha() == 1f && host.content.getScaleX() == 1f && opensCard(v.getId()))
        org.thunderdog.challegram.widget.Tgx101Morph.offerHeld(host.popup, (ViewGroup) host.card, Screen.dp(16f), Theme.getColor(ColorId.filling), org.thunderdog.challegram.widget.Tgx101Morph.titleOf(v), new MorphStay(host));
      delegate.onOptionItemPressed(v, v.getId());
      if (org.thunderdog.challegram.widget.Tgx101Morph.settle()) return;
      PopupLayout.tgx101ReleaseDim();
    }
    if (host.content != null) tgx101FadeCard(host.content); // after the action: a window it builds holds the thread before the fade's first frame, not in the middle of it
  }

  /** a large window of its own from below, or another screen: the menu's card doesn't turn into it, its picture isn't needed */
  private static boolean opensCard (int id) {
    return id != R.id.btn_messageShare && id != R.id.btn_messageReplies && id != R.id.btn_messageShowInChat && id != R.id.btn_messageShowSource && id != R.id.btn_chatTranslate;
  }

  /** the menu while a card stands in its place: the dim stays, the reactions and the icons go and come back */
  private static final class MorphStay implements org.thunderdog.challegram.widget.Tgx101Morph.Stay {
    private final Host host;

    MorphStay (Host host) {
      this.host = host;
    }

    private void others (float alpha) {
      for (View view : new View[] {host.pill, host.iconCard}) {
        if (view != null) view.animate().alpha(alpha).setDuration(PopupLayout.tgx101RealDuration(view.getContext(), 120)).start();
      }
    }

    @Override
    public void hide () {
      if (host.card != null) host.card.setAlpha(0f);
      others(0f);
    }

    @Override
    public void coming () {
      hoverIcon(host, null, false); // the icon tapped is in its own colour again
      others(1f);
    }

    @Override
    public void back () {
      host.dismissing = false;
      if (host.card != null) host.card.setAlpha(1f);
      others(1f);
    }

    @Override
    public void gone () {
      if (host.content != null) host.content.setVisibility(View.INVISIBLE);
      host.dismissing = false;
      dismiss(host); // only the dim is left of it
    }
  }
  private static final long TGX101_DIM_FADE = 140;

  private static void tgx101FadeCard (View content) {
    content.animate().cancel();
    content.animate().alpha(0f).scaleX(.94f).scaleY(.94f).setDuration(120) // (user 2026-12-10: quick, as in the reference)
      .setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR)
      .withEndAction(() -> content.setVisibility(View.INVISIBLE)).start();
  }

  /** As a row of the list does: the menu's card goes at once, its dim waits for a window the action opens */
  private static void runItem (Host host, OptionDelegate delegate, View v) {
    if (host.dismissing) return;
    host.dismissing = true;
    PopupLayout.tgx101HandOff(host.popup);
    tgx101Act(host, delegate, v);
  }

  /** Actions done in the chat itself: nothing will take the dim over, it goes with the card */
  static boolean opensNoWindow (int id) {
    return id == R.id.btn_messageReply || id == R.id.btn_messageCopy || id == R.id.btn_messageEdit || id == R.id.btn_messageCopyLink
      || id == R.id.btn_tgx101SaveFavorite || id == R.id.btn_saveFile || id == R.id.btn_tgx101DownloadSave || id == R.id.btn_messageSelect
      // (user 2026-12-03 22:28 recording «экран весь потемнел на сек»): «Send now» opens no window — the menu waited 0.4 s
      // for one, its dim stood over the chat coming back and went only at the end; «Resend» is the same
      || id == R.id.btn_messageSendNow || id == R.id.btn_messageResend;
  }

  /**
   * «More»: its actions slide over the rows of the menu and take their place, «Back» in the place of «More» takes them away
   * (user 2026-12-30; on 2026-12-29 they came in between, and the menu was as tall as the screen).
   */
  private static void showMore (Context context, Host host, TextView moreRow) {
    if (host.moreLoading || host.dismissing) return;
    if (host.moreCover != null) {
      host.moreCover.toggle(moreRow);
      return;
    }
    host.moreLoading = true;
    host.moreLoader.load((items, moreDelegate) -> {
      host.moreLoading = false;
      if (host.dismissing || host.popup.isDestroyed() || items.isEmpty() || host.moreCover != null) return;
      final LinearLayout list = host.list;
      final int moreAt = list.indexOfChild(moreRow);
      if (moreAt == -1) return;
      final org.thunderdog.challegram.navigation.Tgx101CompactMenu.MoreCover cover = new org.thunderdog.challegram.navigation.Tgx101CompactMenu.MoreCover(list, 0, moreAt, false, Theme.getColor(ColorId.filling), Theme.isDark(), 16f);
      for (ViewController.OptionItem item : items) {
        if (item.id == R.id.btn_messageMore) continue;
        TextView extra = row(context, host, item, moreDelegate, item.id == R.id.btn_messageDelete);
        cover.add(extra);
      }
      host.moreCover = cover;
      // more of them than the screen holds: «Back» stays in sight
      list.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
        if (host.scroll != null && cover.isGrowing()) host.scroll.scrollTo(0, Math.max(0, b - t - host.scroll.getHeight()));
      });
      org.thunderdog.challegram.Tgx101Diag.mark("menu: «More» — " + cover.count() + " actions");
      cover.toggle(moreRow);
    });
  }

  /** «More» is the chat menu's: dots that flow into «Back», a grey arrow up, where its actions come out */
  private static void moreChevron (Host host, TextView row) {
    if (host.moreLoader != null) org.thunderdog.challegram.navigation.Tgx101CompactMenu.MoreCover.dress(row, true, tgx101IconColor(), null);
  }

  private static final class OptionsLayoutColor {
    static int text (ViewController.OptionItem item) {
      return org.thunderdog.challegram.navigation.OptionsLayout.getOptionColorId(item.textColor);
    }
  }

  static View divider (Context context) {
    View divider = new View(context);
    divider.setBackgroundColor(Theme.getColor(ColorId.separator));
    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f)));
    params.leftMargin = Screen.dp(12f);
    params.rightMargin = Screen.dp(12f);
    divider.setLayoutParams(params);
    return divider;
  }

  /** TGx101: shorter names for the narrow card; the full names stay everywhere else */
  private static CharSequence shortName (ViewController.OptionItem item) {
    if (item.id == R.id.btn_saveFile && item.name != null && item.name.toString().equals(org.thunderdog.challegram.core.Lang.getString(R.string.SaveToGallery))) {
      return org.thunderdog.challegram.core.Lang.getString(R.string.Tgx101MenuToGallery);
    }
    if (item.id == R.id.btn_messageShowSource) {
      return org.thunderdog.challegram.core.Lang.getString(R.string.Tgx101MenuToOriginal);
    }
    return item.name;
  }

  private static final float REACTIONS_OVERHANG = 16f, REACTION_ITEM_WIDTH = 38f; // item: 40dp view with -1dp decoration on each side

  /** a part inside a window (a button, a stripe, a lit row): the hairline; the windows have {@link #rounded} */
  static GradientDrawable roundedPart (int color, float radius) {
    GradientDrawable drawable = rounded(color, radius);
    drawable.setStroke(Math.max(1, Screen.dp(.5f)), Theme.getColor(ColorId.separator));
    return drawable;
  }

  static GradientDrawable rounded (int color, float radius) {
    GradientDrawable drawable = new GradientDrawable();
    drawable.setColor(color);
    drawable.setCornerRadius(radius);
    // A thin edge instead of an elevation shadow: some firmwares (Vivo) draw that shadow with square corners
    drawable.setStroke(Theme.tgx101WindowEdgeWidth(), Theme.tgx101WindowEdge(Theme.isDark()));
    return drawable;
  }

  static void elevate (View view, float radius) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      view.setOutlineProvider(new ViewOutlineProvider() {
        @Override
        public void getOutline (View v, Outline outline) {
          outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
        }
      });
      view.setClipToOutline(true);
    }
  }

  private static void onReaction (MessagesController c, Host host, TGMessage message, View v, TGReaction reaction, boolean isLongClick) {
    int[] position = new int[2];
    v.getLocationOnScreen(position);
    Point start = new Point(position[0] + v.getMeasuredWidth() / 2, position[1] + v.getMeasuredHeight() / 2);
    // (user 2026-11-24 «уберём пока долгое удержание — ненужная функция»): a held reaction is set as a tapped one
    isLongClick = false;
    boolean hasReaction = message.getMessageReactions().hasReaction(reaction.type);
    if (message.getMessageReactions().toggleReaction(reaction.type, isLongClick, true, result -> {
      if (result.getConstructor() == TdApi.Error.CONSTRUCTOR) {
        UI.showToast(org.thunderdog.challegram.data.TGReactions.tgx101RefusalText((TdApi.Error) result), android.widget.Toast.LENGTH_LONG);
      }
    })) {
      if (!hasReaction) {
        message.tgx101ScheduleReactionInPlace(reaction); // no flight from the finger (user 2026-11-24)
      }
    }
    dismiss(host);
  }
}
