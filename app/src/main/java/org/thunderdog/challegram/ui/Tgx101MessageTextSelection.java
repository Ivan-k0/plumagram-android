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
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.Tgx101Diag;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.Tgx101SelectionBar;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.TGMessageText;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.widget.PopupLayout;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

import tgx.td.Td;

/**
 * TGx101: text selection right inside a message bubble (double long press), like the official app.
 * The bubble's own text engine draws the highlight; a transparent layer over the chat draws the two handles
 * and takes their drags (with the system magnifier); the bubble bar follows the top handle: Quote, Copy,
 * Select all, Editor (own messages), then Translate and the other "process text" apps. No keyboard.
 * Around the text a swipe scrolls the chat, a still tap anywhere closes at once; Back closes.
 */
public final class Tgx101MessageTextSelection {
  private Tgx101MessageTextSelection () { }

  private static boolean fail (String reason) {
    Tgx101Diag.mark("select: no in-bubble selection — " + reason);
    return false;
  }

  /** Returns false when this message can't be selected in place (then the caller uses the quote window) */
  public static boolean show (MessagesController controller, Tdlib tdlib, MessageView view, TGMessage msg, float touchX, float touchY, Runnable onClose) {
    Text text = msg.tgx101SelectableText(); // text, or a caption under media / files (user 2026-10-06)
    TdApi.Message message = msg.tgx101SelectableMessage();
    TdApi.FormattedText formatted = msg.tgx101SelectableFormatted();
    if (text == null) return fail(msg instanceof TGMessageText ? "link preview above the text" : "no text or caption: " + msg.getClass().getSimpleName());
    if (formatted == null || formatted.text.isEmpty() || text.getText() == null || text.getText().isEmpty()) return fail("no text");
    if (msg.isTranslated()) return fail("translated");
    // the touch is in the view, the bubble is drawn aside for the check marks: without it the word to the right was taken
    int offset = text.tgx101OffsetAt(touchX - msg.tgx101ContentShiftX(), touchY);
    if (offset < 0) return fail("no offset at " + Math.round(touchX) + "," + Math.round(touchY));
    openSessions++;
    new Session(controller, tdlib, msg, text, formatted, message, onClose).start(offset);
    return true;
  }

  /** (user 2026-11-06 «почему снимается выделение?»): while a text is being selected, a sideways swipe belongs to it, not to
   *  selecting messages by a drag — that drag took the swipe and unselected the message */
  private static int openSessions;

  public static boolean isOpen () {
    return openSessions > 0;
  }

  // (user 2026-11-16 «чтобы слово выделялось сразу, как только я начинаю вести палец, а не ждать, пока я выделю слово,
  // и уж потом тянуть ползунок»): the long press that opened the selection keeps going — while that finger is down the
  // selection runs from the word to it, forwards or backwards, as Android's own text does; the handles and the bar
  // come when it's lifted. The view that got the long press hands its touches over here
  private static @Nullable Session following;

  /** true — the touch is the selecting finger's and was taken; {@code view} is the one the touch is in */
  public static boolean followFinger (MotionEvent e, View view) {
    Session session = following;
    if (session == null) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        following = null; // a new touch: the finger was lifted elsewhere
        return false;
      }
      case MotionEvent.ACTION_MOVE: {
        if (view.getParent() != null) view.getParent().requestDisallowInterceptTouchEvent(true);
        session.followTo(e.getRawX(), e.getRawY());
        return true;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        following = null;
        session.followDone();
        return true;
      }
    }
    return true;
  }

  private static final class Session {
    private final MessagesController controller;
    private final Tdlib tdlib;
    private final TGMessage msg;
    private final Text text;
    private final TdApi.FormattedText formatted;
    private final TdApi.Message message;
    private final Runnable onClose;
    private final PopupLayout popup;
    private final Overlay overlay;
    private final Tgx101SelectionBar bar;
    private final @Nullable RecyclerView list;
    private final RecyclerView.OnScrollListener follow;
    private int start, end;
    private boolean closed;

    Session (MessagesController controller, Tdlib tdlib, TGMessage msg, Text text, TdApi.FormattedText formatted, TdApi.Message message, Runnable onClose) {
      this.controller = controller;
      this.tdlib = tdlib;
      this.msg = msg;
      this.text = text;
      this.formatted = formatted;
      this.message = message;
      this.onClose = onClose;
      Context context = controller.context();
      this.popup = new PopupLayout(context);
      popup.setNeedRootInsets();
      this.overlay = new Overlay(context, this);
      overlay.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      this.list = controller.getMessagesView();
      this.bar = new Tgx101SelectionBar(overlay, buildActions(context));
      this.follow = new RecyclerView.OnScrollListener() {
        @Override
        public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
          if (closed || (dx == 0 && dy == 0)) return;
          // (user 2026-11-16): the chat moves — the bar goes away; the selection stays even scrolled off the screen
          bar.hideForScroll();
          overlay.removeCallbacks(barAfterScroll);
          if (recyclerView.getScrollState() == RecyclerView.SCROLL_STATE_IDLE) overlay.postDelayed(barAfterScroll, 150); // moved by the app itself
          overlay.postInvalidateOnAnimation();
        }

        @Override
        public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
          if (closed) return;
          overlay.removeCallbacks(barAfterScroll);
          if (newState == RecyclerView.SCROLL_STATE_IDLE) overlay.postDelayed(barAfterScroll, 150);
          else bar.hideForScroll();
        }
      };
    }

    // the chat stands still: the bar comes back if some of the selection is on the screen (within the chat's list)
    private final Runnable barAfterScroll = this::barAfterScroll;

    private void barAfterScroll () {
      if (closed) return;
      if (overlay.selectionOnScreen()) {
        overlay.updateBar();
        bar.showAfterScroll();
      } else {
        Tgx101Diag.mark("select: the chat stands, the selection off the screen — the bar waits");
      }
    }

    private @Nullable View currentView () {
      View view = msg.findCurrentView();
      return view != null && androidx.core.view.ViewCompat.isAttachedToWindow(view) ? view : null;
    }

    // (user 2026-12-29 «то выделяется, чуть дальше веду — не выделяется, застревает посреди слова»): the handles move as in
    // the official app (its TextSelectionHelper): growing takes whole words, going back is letter by letter, on another line
    // the handle lands on a word's edge
    private boolean snap;
    private float lastX = Float.NaN;

    private static boolean isWordChar (char c) {
      return Character.isLetter(c) || Character.isDigit(c) || c == '_';
    }

    /** the finger's step sideways, left is positive */
    float stepTo (float x) {
      float dx = Float.isNaN(lastX) ? 0f : lastX - x;
      lastX = x;
      return dx;
    }

    void newDrag (float x) {
      snap = false;
      lastX = x;
    }

    /** Where a handle goes when the finger is at {@code offset}; -1 — it stays */
    int snapped (boolean moveStart, int start, int end, int offset, float dx) {
      if (offset == start || offset == end) return -1;
      String s = text.getText();
      int length = s.length();
      int current = moveStart ? start : end;
      int word = offset;
      if (moveStart) {
        while (word > 0 && isWordChar(s.charAt(word - 1))) word--;
      } else {
        while (word < length && isWordChar(s.charAt(word))) word++;
      }
      int offsetLine = text.tgx101LineOfOffset(offset), wordLine = text.tgx101LineOfOffset(word), currentLine = text.tgx101LineOfOffset(current);
      int result;
      if (offsetLine != currentLine && offsetLine == wordLine) {
        snap = true;
        result = word;
      } else if (text.tgx101IsRtlAt(offset) || wordLine != currentLine || offsetLine != wordLine) {
        result = offset;
      } else if (moveStart) {
        int other = offset;
        while (other + 1 < length && isWordChar(s.charAt(other + 1))) other++;
        if (snap) snap = dx >= 0;
        boolean afterLetter = offset - 1 > 0 && isWordChar(s.charAt(offset - 1));
        boolean atLetter = offset < length && isWordChar(s.charAt(offset));
        boolean currentAtLetter = current < length && isWordChar(s.charAt(current));
        boolean currentAtBreak = current >= length || s.charAt(current) == '\n';
        boolean byLetters = currentAtLetter && !snap;
        if (!((offset < current && offset - word < other - offset) || (offset > current && dx < 0) || !atLetter || byLetters || offset == 0 || !afterLetter || currentAtBreak)) return -1;
        if (snap && offset == 1) return -1;
        if (offset < current && atLetter && !byLetters && !currentAtBreak) {
          result = word;
          snap = true;
        } else {
          result = offset;
        }
      } else {
        int other = offset;
        while (other > 0 && isWordChar(s.charAt(other - 1))) other--;
        if (snap) snap = dx <= 0;
        boolean afterLetter = offset - 1 > 0 && isWordChar(s.charAt(offset - 1));
        boolean byLetters = current > 0 && isWordChar(s.charAt(current - 1)) && !snap;
        if (!((offset > current && word - offset <= offset - other) || (offset < current && dx > 0) || !afterLetter || byLetters)) return -1;
        if (offset > current && afterLetter && !byLetters) {
          result = word;
          snap = true;
        } else {
          result = offset;
        }
      }
      return result == start || result == end ? -1 : result; // never an empty selection
    }

    private int anchorStart, anchorEnd;
    private boolean followed, movedSelection;

    void followTo (float rawX, float rawY) {
      if (closed) return;
      View view = currentView();
      if (view == null) return;
      int[] at = new int[2];
      view.getLocationOnScreen(at);
      float vx = rawX - at[0] - msg.tgx101ContentShiftX(), vy = rawY - at[1];
      int offset = text.tgx101OffsetAt(vx, vy);
      if (offset < 0) return;
      float dx = stepTo(rawX);
      int start = anchorStart, end = anchorEnd;
      if (offset >= anchorEnd) {
        end = Math.max(anchorEnd, this.end); overlay.dragging = Overlay.END;
        int to = offset == anchorEnd ? anchorEnd : snapped(false, start, end, offset, dx);
        if (to >= anchorEnd) end = to;
      } else if (offset <= anchorStart) {
        start = Math.min(anchorStart, this.start); overlay.dragging = Overlay.START;
        int to = offset == anchorStart ? anchorStart : snapped(true, start, end, offset, dx);
        if (to >= 0 && to <= anchorStart) start = to;
      } else {
        overlay.dragging = Overlay.END;
        snap = false;
      }
      if (!followed) {
        followed = true;
        Tgx101Diag.mark("select: the long press's finger goes on selecting");
      }
      if (start != this.start || end != this.end) {
        setSelection(start, end);
        movedSelection = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
          org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK);
        }
      }
      // user 2026-11-18 «мигание»: the finger still on the first word didn't change anything — the bar that has just
      // popped up stays, no magnifier; both only once the finger has really moved the selection
      if (!movedSelection) return;
      bar.onSelectionChanging(true);
      overlay.showMagnifier(view, vx + msg.tgx101ContentShiftX());
    }

    void followDone () {
      if (closed) return;
      overlay.dragging = Overlay.NONE;
      overlay.dismissMagnifier();
      overlay.updateBar();
      bar.showNow();
      if (followed) Tgx101Diag.mark("select: finger lifted at " + start + ".." + end);
      overlay.invalidate();
    }

    void start (int offset) {
      int[] word = wordAt(offset);
      anchorStart = word[0];
      anchorEnd = word[1];
      following = this;
      controller.tgx101SetInputQuiet(true);
      msg.tgx101SetWordsSelected(true);
      setSelection(word[0], word[1]);
      if (list != null) list.addOnScrollListener(follow);
      popup.setDismissListener(p -> close("dismissed"));
      popup.showNonAnimatedView(overlay);
      Tgx101Diag.mark("select: in-bubble selection " + start + ".." + end + " of " + text.getText().length());
    }

    // (user 2026-11-16 «нужно чуть более контрастное выделение, у меня тускло»): on the dark theme's outgoing bubble the
    // accent at 35 % barely stood out (87,107,129 → 101,128,152) — in a message it is lighter and stronger: the accent
    // a third of the way to white at 50 %; in a light theme the theme's own colour, a half stronger. The field as it was
    private static int bubbleSelectionColor () {
      if (Theme.isDark()) {
        int accent = Theme.getColor(ColorId.textLink);
        return me.vkryl.core.ColorUtils.alphaColor(.5f, me.vkryl.core.ColorUtils.fromToArgb(accent, 0xffffffff, .33f));
      }
      // (user 2026-11-24 «сделать контрастнее фон выделения», mockup «Выделение текста»): the theme's colour at 28 % —
      // the light theme's own highlight lay almost in the bubble's tone (#c9d9ea on #d7e5f5)
      return me.vkryl.core.ColorUtils.alphaColor(.28f, Theme.getColor(ColorId.textLink));
    }

    void close (String reason) {
      if (closed) return;
      closed = true;
      if (following == this) following = null;
      overlay.removeCallbacks(barAfterScroll);
      overlay.stopEdgeScroll();
      Tgx101Diag.mark("select: closed — " + reason);
      text.tgx101ClearSelection();
      msg.tgx101SetWordsSelected(false);
      View view = currentView();
      if (view != null) view.invalidate();
      overlay.dismissMagnifier();
      bar.dismissSmoothly();
      if (list != null) list.removeOnScrollListener(follow);
      if (!popup.isWindowHidden()) popup.hideWindow(true);
      controller.tgx101SetInputQuiet(false);
      openSessions = Math.max(0, openSessions - 1);
      if (onClose != null) onClose.run();
    }

    void setSelection (int start, int end) {
      if (bar != null) bar.releasePlace();
      int length = text.getText().length();
      this.start = Math.max(0, Math.min(length, Math.min(start, end)));
      this.end = Math.max(0, Math.min(length, Math.max(start, end)));
      text.tgx101SetSelection(this.start, this.end, bubbleSelectionColor());
      View view = currentView();
      if (view != null) view.invalidate();
      overlay.invalidate();
    }

    int[] wordAt (int offset) {
      String s = text.getText();
      int length = s.length();
      if (length == 0) return new int[] {0, 0};
      int o = Math.max(0, Math.min(length - 1, offset));
      // on a space or a line break: the word before it, if any
      if (Character.isWhitespace(s.charAt(o)) && o > 0 && !Character.isWhitespace(s.charAt(o - 1))) o--;
      BreakIterator iterator = BreakIterator.getWordInstance();
      iterator.setText(s);
      int wordEnd = iterator.following(o);
      if (wordEnd == BreakIterator.DONE) wordEnd = length;
      int wordStart = iterator.previous();
      if (wordStart == BreakIterator.DONE) wordStart = 0;
      if (wordEnd <= wordStart || s.substring(wordStart, wordEnd).trim().isEmpty()) {
        wordStart = o;
        wordEnd = Math.min(length, o + Character.charCount(s.codePointAt(o)));
      }
      return new int[] {wordStart, wordEnd};
    }

    String selectedText () {
      return text.getText().substring(start, end);
    }

    /** The selected part with its formatting; plain when the bubble shows a text of its own */
    private CharSequence selectedCopyText () {
      String selected = selectedText();
      int[] range = mapToMessage();
      return formatted.text.substring(range[0], range[1]).equals(selected) ? TD.tgx101ToCopyText(formatted, range[0], range[1]) : selected;
    }

    // Bar actions

    private List<Tgx101SelectionBar.Action> buildActions (Context context) {
      List<Tgx101SelectionBar.Action> actions = new ArrayList<>();
      // (user 2026-11-06 «в ответах цитата не нужна»): a quote is a reply — only where one can be written
      if (controller.canWriteMessages() && msg.canReplyTo()) actions.add(new Tgx101SelectionBar.Action(Tgx101BarOrder.QUOTE, Lang.getString(R.string.Tgx101EditorQuote), () -> {
        if (msg.tgx101SelectableIsTranscription()) {
          String selected = selectedText();
          close("quote");
          SelectTextForQuoteDialog.replyWithTranscriptionPart(controller, msg, selected);
          return;
        }
        int[] range = mapToMessage();
        close("quote");
        SelectTextForQuoteDialog.onReplyRequested(controller, tdlib, msg, formatted, range[0], range[1]);
      }));
      actions.add(new Tgx101SelectionBar.Action(Tgx101BarOrder.COPY, Lang.getString(R.string.Copy), () -> {
        UI.copyText(selectedCopyText(), R.string.CopiedText);
        close("copy");
        // (user 2027-01-01 «когда копируешь, выделение должно сниматься»): the tick goes, as after a quote
        controller.finishSelectMode(-1);
      }));
      actions.add(new Tgx101SelectionBar.Action(Tgx101BarOrder.QUOTE_SHARE, Lang.getString(R.string.Tgx101QuoteShare), () -> {
        // (user 2026-10-20 «скопировать чужой текст, часть или целиком, как цитату») the selected part with its formatting
        int[] range = mapToMessage();
        TdApi.FormattedText part = Td.substring(formatted, range[0], range[1]);
        close("quote share");
        // (user 2026-12-29 «когда цитату отправляем, сообщение уже не должно быть выделено»): the tick goes, as after a forward
        ShareController.tgx101ShareAsQuote(controller, part, () -> controller.finishSelectMode(-1));
      }));
      actions.add(new Tgx101SelectionBar.Action(Tgx101BarOrder.SELECT_ALL, Lang.getString(R.string.Tgx101SelectAllFull), () -> {
        setSelection(0, text.getText().length());
        bar.holdPlace();
        overlay.updateBar();
      }));
      if (!msg.tgx101SelectableIsTranscription() && Tgx101TextEditor.canEdit(message) && msg.canEditText()) {
        actions.add(new Tgx101SelectionBar.Action(Tgx101BarOrder.EDITOR, Lang.getString(R.string.Tgx101EditorMenu), () -> {
          close("editor");
          Tgx101TextEditor.showEdit(controller, tdlib, message);
        }));
      }
      // Translate, Web search and the other apps that take selected text — as in the system toolbar
      try {
        PackageManager pm = context.getPackageManager();
        Intent query = new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain");
        for (ResolveInfo info : pm.queryIntentActivities(query, 0)) {
          if (info.activityInfo == null || context.getPackageName().equals(info.activityInfo.packageName)) continue;
          final String packageName = info.activityInfo.packageName, className = info.activityInfo.name;
          CharSequence label = Tgx101BarApps.label(Tgx101BarApps.keyOf(packageName, className), info.loadLabel(pm), null);
          actions.add(new Tgx101SelectionBar.Action(Tgx101BarApps.keyOf(packageName, className), label.toString(), () -> {
            Intent intent = new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").setClassName(packageName, className);
            intent.putExtra(Intent.EXTRA_PROCESS_TEXT, selectedText());
            intent.putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true);
            try {
              context.startActivity(intent);
            } catch (Throwable t) {
              Tgx101Diag.mark("select: process text failed — " + t.getClass().getSimpleName());
            }
          }));
        }
      } catch (Throwable t) {
        Tgx101Diag.mark("select: no process text apps — " + t.getClass().getSimpleName());
      }
      return actions;
    }

    /** The selection in the message's own text (the bubble may draw a slightly different string) */
    private int[] mapToMessage () {
      String shown = text.getText();
      if (shown.equals(formatted.text)) return new int[] {start, end};
      String selected = selectedText();
      int index = formatted.text.indexOf(selected, Math.max(0, Math.min(start, formatted.text.length()) / 2));
      if (index == -1) index = formatted.text.indexOf(selected);
      if (index == -1) return new int[] {0, formatted.text.length()};
      return new int[] {index, index + selected.length()};
    }
  }

  /** The transparent layer over the chat: the handles, their drags and the gestures around the text */
  private static final class Overlay extends View {
    private static final int NONE = 0, START = 1, END = 2;

    private final Session session;
    private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int slop;
    private final int[] location = new int[2], viewLocation = new int[2];
    // handle tips in this layer's coordinates: x and the line's top / bottom; NaN when not visible
    private float startX = Float.NaN, startTop, startBottom, endX = Float.NaN, endTop, endBottom;

    private int dragging = NONE;
    private float dragDx, dragDy;
    private boolean forwarding, movedAside;
    private float downRawX, downRawY;
    private long downTime;
    private @Nullable Object magnifier;

    Overlay (Context context, Session session) {
      super(context);
      this.session = session;
      this.slop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    private static int radius () {
      return Screen.dp(10f);
    }

    @Override
    protected void onDraw (@NonNull Canvas c) {
      View view = session.currentView();
      startX = endX = Float.NaN;
      if (view == null || !session.text.tgx101HasSelection()) return;
      getLocationOnScreen(location);
      view.getLocationOnScreen(viewLocation);
      // user 2026-10-07 20:29 «ручки не на том месте»: with messages selected the bubble sits 28 dp to the right (checkboxes)
      float ox = viewLocation[0] - location[0] + session.msg.tgx101ContentShiftX(), oy = viewLocation[1] - location[1];
      float[] a = session.text.tgx101LocateOffset(session.start, false);
      float[] b = session.text.tgx101LocateOffset(session.end, true);
      if (a == null || b == null) return;
      startX = a[0] + ox;
      startTop = a[1] + oy;
      startBottom = a[2] + oy;
      endX = b[0] + ox;
      endTop = b[1] + oy;
      endBottom = b[2] + oy;
      // the app's own colour (the header blue); the accent in a dark theme, where the header is grey
      handlePaint.setColor(Theme.isDark() ? Theme.textAccentColor() : Theme.getColor(ColorId.headerBackground));
      int r = radius();
      // the drop shape: a circle hanging below the line with a square corner at the tip
      c.drawCircle(startX - r, startBottom + r, r, handlePaint);
      c.drawRect(startX - r, startBottom, startX, startBottom + r, handlePaint);
      c.drawCircle(endX + r, endBottom + r, r, handlePaint);
      c.drawRect(endX, endBottom, endX + r, endBottom + r, handlePaint);
      if (dragging == NONE) {
        keepBackGestureOff();
        post(this::updateBar);
      }
    }

    boolean selectionOnScreen () {
      View view = session.currentView();
      if (view == null || Float.isNaN(startX)) return false;
      View list = session.list;
      int[] l = new int[2];
      if (list != null) list.getLocationOnScreen(l);
      getLocationOnScreen(location);
      float top = Math.min(startTop, endTop) + location[1], bottom = Math.max(startBottom, endBottom) + location[1];
      int listTop = list != null ? l[1] : location[1], listBottom = list != null ? l[1] + list.getHeight() : location[1] + getHeight();
      return bottom > listTop && top < listBottom;
    }

    void updateBar () {
      if (session.closed || Float.isNaN(startX)) return;
      getLocationOnScreen(location);
      session.bar.showAnchored(Math.round(startX + location[0]), Math.round(startTop + location[1]), Math.round(endBottom + location[1]));
    }

    private int hitHandle (float x, float y) {
      if (Float.isNaN(startX)) return NONE;
      int r = radius();
      float touch = Screen.dp(26f);
      double toStart = Math.hypot(x - (startX - r), y - (startBottom + r));
      double toEnd = Math.hypot(x - (endX + r), y - (endBottom + r));
      if (toStart > touch && toEnd > touch) return NONE;
      return toStart <= toEnd ? START : END;
    }

    @Override
    public boolean onTouchEvent (MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: {
          dragging = hitHandle(e.getX(), e.getY());
          if (dragging != NONE) {
            // the finger holds the handle below the line: track the point in the middle of the line it marks
            float tipX = dragging == START ? startX : endX;
            float lineY = dragging == START ? (startTop + startBottom) / 2f : (endTop + endBottom) / 2f;
            dragDx = tipX - e.getX();
            dragDy = lineY - e.getY();
            session.newDrag(e.getX());
            Tgx101Diag.mark("select: handle " + (dragging == START ? "start" : "end") + " grabbed");
            return true;
          }
          downRawX = e.getRawX();
          downRawY = e.getRawY();
          downTime = e.getDownTime();
          forwarding = movedAside = false;
          return true;
        }
        case MotionEvent.ACTION_MOVE: {
          if (dragging != NONE) {
            dragTo(e.getX() + dragDx, e.getY() + dragDy, session.stepTo(e.getX()));
            edgeScroll(e.getX(), e.getY());
            return true;
          }
          if (!forwarding && Math.hypot(e.getRawX() - downRawX, e.getRawY() - downRawY) > slop) {
            forwarding = movedAside = true;
            forwardToList(downTime, MotionEvent.ACTION_DOWN, downRawX, downRawY);
          }
          if (forwarding) forwardToList(e.getEventTime(), MotionEvent.ACTION_MOVE, e.getRawX(), e.getRawY());
          return true;
        }
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL: {
          boolean up = e.getActionMasked() == MotionEvent.ACTION_UP;
          if (dragging != NONE) {
            dragging = NONE;
            stopEdgeScroll();
            dismissMagnifier();
            updateBar(); // the spot where the bar comes back
            session.bar.showNow(); // right away, not after the drag pause
            Tgx101Diag.mark("select: handle released at " + session.start + ".." + session.end);
            invalidate();
            return true;
          }
          if (forwarding) {
            forwardToList(e.getEventTime(), e.getActionMasked(), e.getRawX(), e.getRawY());
            forwarding = false;
          } else if (up && !movedAside) {
            // (user 2026-11-16 «выделение снимается сразу, как кликаешь ровно, без свайпа, на любое место — в тексте или
            // в выделенном; касание, а не жест — жест по-прежнему двигает»): a still tap anywhere closes at once
            session.close("tap");
          }
          return true;
        }
      }
      return true;
    }

    // As in the official app: a handle held past the chat's top or bottom edge scrolls a long message and goes on selecting
    // At the speed of the messages' selection by a swipe: every frame by its time, faster the further the finger is
    private float edgeDepth, edgeRest;
    private long edgeLast;
    private float edgeX, edgeY;
    private final Runnable edgeScroll = new Runnable() {
      @Override
      public void run () {
        View view = session.currentView();
        if (edgeDepth == 0f || dragging == NONE || session.closed || view == null || session.list == null) {
          edgeDepth = 0f;
          return;
        }
        long now = android.os.SystemClock.uptimeMillis();
        long dt = edgeLast == 0 ? 8 : Math.min(32, now - edgeLast);
        edgeLast = now;
        edgeRest += Math.signum(edgeDepth) * Screen.dpf(.12f + 1.3f * edgeDepth * edgeDepth) * dt;
        int step = (int) edgeRest;
        edgeRest -= step;
        int[] at = new int[2];
        session.list.getLocationOnScreen(at);
        view.getLocationOnScreen(viewLocation);
        // no further than the message's own edge
        if (step > 0) step = Math.max(0, Math.min(step, viewLocation[1] + view.getHeight() - (at[1] + session.list.getHeight() - bottomRoom())));
        else if (step < 0) step = Math.min(0, Math.max(step, viewLocation[1] - (at[1] + session.controller.getTopOffset())));
        if (step != 0) {
          session.controller.getManager().tgx101LeaveEnd();
          session.list.scrollBy(0, step);
          dragTo(edgeX + dragDx, edgeY + dragDy, 0f);
        }
        androidx.core.view.ViewCompat.postOnAnimation(Overlay.this, this);
      }
    };

    /** what the buttons under the chat cover; the list itself keeps the room of the whole field, with a long draft half the screen */
    private int bottomRoom () {
      return Math.min(session.list.getPaddingBottom(), Screen.dp(88f));
    }

    private void edgeScroll (float x, float y) {
      RecyclerView list = session.list;
      if (list == null) return;
      edgeX = x;
      edgeY = y;
      getLocationOnScreen(location);
      int[] at = new int[2];
      list.getLocationOnScreen(at);
      float fingerY = y + location[1], zone = Screen.dp(72f);
      float top = at[1] + session.controller.getTopOffset() + Screen.dp(16f), bottom = at[1] + list.getHeight() - bottomRoom();
      float before = edgeDepth;
      edgeDepth = fingerY > bottom ? Math.min(1f, (fingerY - bottom) / zone) : fingerY < top ? -Math.min(1f, (top - fingerY) / zone) : 0f;
      if (edgeDepth != 0f && before == 0f) {
        edgeRest = 0f;
        edgeLast = 0;
        removeCallbacks(edgeScroll);
        androidx.core.view.ViewCompat.postOnAnimation(this, edgeScroll);
      }
    }

    void stopEdgeScroll () {
      edgeDepth = 0f;
      removeCallbacks(edgeScroll);
    }

    // (user 2026-12-29 «если случайно палец выводишь за поле, всё выделение исчезает»): by the screen's edge the finger on a
    // handle is not Android's «Back», which closed the selection
    private final android.graphics.Rect startSpot = new android.graphics.Rect(), endSpot = new android.graphics.Rect();
    private final java.util.List<android.graphics.Rect> handleSpots = java.util.Arrays.asList(startSpot, endSpot);

    private void keepBackGestureOff () {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
      int r = radius(), touch = Screen.dp(26f);
      int sx = Math.round(startX) - r, sy = Math.round(startBottom) + r, ex = Math.round(endX) + r, ey = Math.round(endBottom) + r;
      if (startSpot.centerX() == sx && startSpot.centerY() == sy && endSpot.centerX() == ex && endSpot.centerY() == ey) return;
      startSpot.set(sx - touch, sy - touch, sx + touch, sy + touch);
      endSpot.set(ex - touch, ey - touch, ex + touch, ey + touch);
      setSystemGestureExclusionRects(handleSpots);
    }

    private void dragTo (float x, float y, float dx) {
      View view = session.currentView();
      if (view == null) return;
      getLocationOnScreen(location);
      view.getLocationOnScreen(viewLocation);
      float vx = x + location[0] - viewLocation[0] - session.msg.tgx101ContentShiftX(), vy = y + location[1] - viewLocation[1];
      int offset = session.text.tgx101OffsetAt(vx, vy);
      if (offset < 0) return;
      int start = session.start, end = session.end;
      offset = session.snapped(dragging == START, start, end, offset, dx);
      if (offset < 0) {
        showMagnifier(view, vx + session.msg.tgx101ContentShiftX()); // the handle stays, the glass goes with the finger
        return;
      }
      if (dragging == START) {
        if (offset > end) {
          // crossed the other handle: they swap
          start = end;
          end = offset;
          dragging = END;
        } else {
          start = offset;
        }
      } else {
        if (offset < start) {
          end = start;
          start = offset;
          dragging = START;
        } else {
          end = offset;
        }
      }
      if (start != session.start || end != session.end) {
        session.setSelection(start, end);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
          org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.TICK);
        }
      }
      session.bar.onSelectionChanging(true); // hidden while dragging (the magnifier), back above the selection after
      showMagnifier(view, vx + session.msg.tgx101ContentShiftX());
    }

    private void showMagnifier (View view, float xInView) {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return;
      try {
        if (magnifier == null) magnifier = new android.widget.Magnifier(view);
        // centred on the line of the dragged handle
        float[] tip = dragging == START ? session.text.tgx101LocateOffset(session.start, false) : session.text.tgx101LocateOffset(session.end, true);
        if (tip == null) return;
        ((android.widget.Magnifier) magnifier).show(xInView, (tip[1] + tip[2]) / 2f);
      } catch (Throwable ignored) { }
    }

    void dismissMagnifier () {
      if (magnifier != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        try { ((android.widget.Magnifier) magnifier).dismiss(); } catch (Throwable ignored) { }
      }
      magnifier = null;
    }

    private void forwardToList (long eventTime, int action, float rawX, float rawY) {
      RecyclerView list = session.list;
      if (list == null) return;
      int[] listLocation = new int[2];
      list.getLocationOnScreen(listLocation);
      MotionEvent event = MotionEvent.obtain(downTime, eventTime, action, rawX - listLocation[0], rawY - listLocation[1], 0);
      list.dispatchTouchEvent(event);
      event.recycle();
    }
  }
}
