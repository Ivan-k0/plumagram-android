/*
 * This file is a part of PlumaGram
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
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.chat.InputView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;

import java.util.ArrayList;

import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.RunnableData;
import tgx.td.Td;

/**
 * TGx101 «Изменить текст» before a forward (user 2026-12-30, mockup 2А, from Plus): the text or the caption is changed here,
 * the original stays as it was; what goes is a copy, without the author's name.
 */
final class Tgx101ForwardEdit {
  final TdApi.Message original;
  final TdApi.FormattedText text;

  private Tgx101ForwardEdit (TdApi.Message original, TdApi.FormattedText text) {
    this.original = original;
    this.text = text;
  }

  // What can be changed

  private static boolean takesText (TdApi.Message m) {
    switch (m.content.getConstructor()) {
      case TdApi.MessageText.CONSTRUCTOR:
      case TdApi.MessagePhoto.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
      case TdApi.MessageAnimation.CONSTRUCTOR:
      case TdApi.MessageDocument.CONSTRUCTOR:
      case TdApi.MessageAudio.CONSTRUCTOR:
      case TdApi.MessageVoiceNote.CONSTRUCTOR:
        return true;
    }
    return false;
  }

  /** The one message among these whose words can be changed: the only one with words; alone, it may also have none yet */
  static @Nullable TdApi.Message target (@Nullable TdApi.Message[] messages) {
    if (messages == null || !Settings.instance().tgx101Try(Settings.TGX101_TRY_FORWARD_EDIT)) return null;
    TdApi.Message found = null;
    for (TdApi.Message m : messages) {
      if (!TD.canCopyText(m)) continue;
      if (found != null) return null; // several with words: not clear which one
      found = m;
    }
    if (found == null && messages.length == 1) found = messages[0];
    return found != null && takesText(found) ? found : null;
  }

  /** The same messages with the new words, only to be looked at (the bar over the field, the preview) */
  TdApi.Message[] shown (TdApi.Message[] messages) {
    TdApi.Message[] result = messages.clone();
    for (int i = 0; i < result.length; i++) {
      if (!isTarget(result[i])) continue;
      try {
        TdApi.MessageContent content = original.content.getClass().newInstance();
        for (java.lang.reflect.Field f : original.content.getClass().getFields()) {
          if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())) f.set(content, f.get(original.content));
        }
        content.getClass().getField(Td.isText(original.content) ? "text" : "caption").set(content, text);
        TdApi.Message copy = Td.copyOf(original);
        copy.content = content;
        result[i] = copy;
      } catch (Throwable ignored) { } // as it was: the words that go are kept apart
    }
    return result;
  }

  private boolean isTarget (TdApi.Message m) {
    return m.id == original.id && m.chatId == original.chatId;
  }

  // Sending

  /** The messages in their order: the changed one as a copy with the new words, the others beside it as copies too */
  static boolean functions (Tdlib tdlib, long chatId, @Nullable TdApi.MessageTopic topicId, TdApi.Message[] messages, @Nullable Tgx101ForwardEdit edit, boolean noName, boolean noCaptions, TdApi.MessageSendOptions options, ArrayList<TdApi.Function<?>> out) {
    int at = -1;
    if (edit != null) {
      for (int i = 0; i < messages.length; i++) if (edit.isTarget(messages[i])) at = i;
    }
    if (at == -1) return TD.forwardMessages(chatId, topicId, messages, noName, noCaptions, options, out);

    int from = at, to = at + 1;
    final long album = messages[at].mediaAlbumId;
    if (album != 0) { // the album goes on being one
      while (from > 0 && messages[from - 1].mediaAlbumId == album && messages[from - 1].chatId == messages[at].chatId) from--;
      while (to < messages.length && messages[to].mediaAlbumId == album && messages[to].chatId == messages[at].chatId) to++;
    }
    if (from > 0) TD.forwardMessages(chatId, topicId, java.util.Arrays.copyOfRange(messages, 0, from), true, noCaptions, options, out);
    if (Td.isText(edit.original.content)) {
      TdApi.MessageText was = (TdApi.MessageText) edit.original.content;
      out.addAll(TD.sendMessageText(chatId, topicId, null, options, new TdApi.InputMessageText(edit.text, was.linkPreviewOptions, false), tdlib.maxMessageTextLength()));
    } else {
      TdApi.InputMessageContent[] contents = new TdApi.InputMessageContent[to - from];
      for (int i = from; i < to; i++) {
        TdApi.MessageCopyOptions copy = i == at
          ? new TdApi.MessageCopyOptions(true, true, edit.text, Td.showCaptionAboveMedia(edit.original.content))
          : new TdApi.MessageCopyOptions(true, noCaptions, null, false);
        contents[i - from] = new TdApi.InputMessageForwarded(messages[i].chatId, messages[i].id, false, false, 0, copy);
      }
      out.add(contents.length == 1
        ? new TdApi.SendMessage(chatId, topicId, null, options, null, contents[0])
        : new TdApi.SendMessageAlbum(chatId, topicId, null, options, contents));
    }
    if (to < messages.length) TD.forwardMessages(chatId, topicId, java.util.Arrays.copyOfRange(messages, to, messages.length), true, noCaptions, options, out);
    return true;
  }

  // The window

  /** @param done what was made of it; null — as it was */
  static void ask (ViewController<?> c, Tdlib tdlib, TdApi.Message target, @Nullable Tgx101ForwardEdit now, RunnableData<Tgx101ForwardEdit> done) {
    final Context context = c.context();
    final TdApi.FormattedText had = Td.textOrCaption(target.content);
    final TdApi.FormattedText was = had != null ? had : new TdApi.FormattedText("", new TdApi.TextEntity[0]);
    final boolean isText = Td.isText(target.content);
    final InputView[] field = new InputView[1];
    final Tgx101Sheet.Handle[] h = new Tgx101Sheet.Handle[1];
    h[0] = Tgx101Sheet.show(c, () -> {
      if (field[0] != null) field[0].performDestroy();
    }, body -> {
      body.addView(Tgx101Sheet.title(context, Lang.getString(R.string.Tgx101FwdEditText)));

      LinearLayout box = new LinearLayout(context);
      box.setOrientation(LinearLayout.HORIZONTAL);
      box.setBackground(Tgx101SavedHomeController.card(ColorUtils.alphaColor(.07f, Theme.textAccentColor()), 16f));
      if (!isText && (Tgx101SavedKit.minithumb(target) != null || Tgx101SavedKit.thumbFile(target) != null)) {
        ImageView thumb = new ImageView(context);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Screen.dp(52f), Screen.dp(52f));
        tp.setMargins(Screen.dp(10f), Screen.dp(10f), 0, Screen.dp(10f));
        box.addView(thumb, tp);
        Tgx101SavedKit.loadThumb(tdlib, thumb, target, Screen.dp(52f));
      }
      InputView input = new InputView(context, tdlib, c);
      field[0] = input;
      input.setTgx101FallbackController(c);
      input.setBackground(null);
      input.setPadding(Screen.dp(14f), Screen.dp(12f), Screen.dp(14f), Screen.dp(12f));
      input.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f * Tgx101SavedHomeController.scale());
      input.setTextColor(Theme.textAccentColor());
      input.setHintTextColor(Theme.textDecentColor());
      input.setHint(Lang.getString(isText ? R.string.Message : R.string.Tgx101FwdEditCaptionHint));
      input.setHighlightColor(ColorUtils.alphaColor(.25f, Theme.getColor(ColorId.textLink)));
      input.setMinimumHeight(Screen.dp(72f));
      input.setGravity(Gravity.TOP | Lang.gravity());
      input.setMaxLines(Integer.MAX_VALUE);
      input.setMaxHeight(Math.max(Screen.dp(96f), Math.round(Screen.currentActualHeight() * .26f)));
      input.setMaxCodePointCount(isText ? tdlib.maxMessageTextLength() : tdlib.maxCaptionLength());
      input.setInput(TD.toCharSequence(now != null ? now.text : was), true, false);
      box.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      bp.setMargins(Screen.dp(16f), Screen.dp(4f), Screen.dp(16f), 0);
      body.addView(box, bp);

      TextView hint = Tgx101SavedHomeController.text(context, 13f, Theme.textDecentColor(), false);
      hint.setText(Lang.getString(R.string.Tgx101FwdEditHint));
      hint.setGravity(Lang.gravity());
      LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      hp.setMargins(Screen.dp(20f), Screen.dp(8f), Screen.dp(20f), Screen.dp(10f));
      body.addView(hint, hp);

      LinearLayout buttons = new LinearLayout(context);
      buttons.setOrientation(LinearLayout.HORIZONTAL);
      buttons.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
      TextView back = button(context, R.string.Tgx101FwdEditBack, false);
      back.setOnClickListener(v -> {
        Keyboard.hide(input);
        h[0].dismiss();
        done.runWithData(null);
      });
      TextView ok = button(context, R.string.Done, true);
      ok.setOnClickListener(v -> {
        TdApi.FormattedText text = input.getOutputText(false);
        if (isText && Td.isEmpty(Td.trim(text))) return;
        Keyboard.hide(input);
        h[0].dismiss();
        done.runWithData(Td.equalsTo(text, was) ? null : new Tgx101ForwardEdit(target, text));
      });
      buttons.addView(back, half());
      buttons.addView(ok, half());
      body.addView(buttons, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

      if (isText) { // a message can't go empty
        input.addTextChangedListener(new TextWatcher() {
          @Override public void beforeTextChanged (CharSequence s, int start, int count, int after) { }
          @Override public void onTextChanged (CharSequence s, int start, int before, int count) { }
          @Override public void afterTextChanged (Editable s) { ok.setAlpha(s.toString().trim().isEmpty() ? .4f : 1f); }
        });
      }
    });
    org.thunderdog.challegram.Tgx101Diag.mark("forward: the text window opened, " + (isText ? "text" : "caption"));
    if (field[0] != null) {
      final InputView input = field[0];
      input.requestFocus();
      input.postDelayed(() -> {
        if (androidx.core.view.ViewCompat.isAttachedToWindow(input)) Keyboard.show(input);
      }, 280);
    }
  }

  private static LinearLayout.LayoutParams half () {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Screen.dp(46f), 1f);
    p.leftMargin = p.rightMargin = Screen.dp(4f);
    return p;
  }

  private static @NonNull TextView button (Context context, int text, boolean main) {
    TextView b = Tgx101SavedHomeController.text(context, 15f, main ? 0xffffffff : Theme.textAccentColor(), true);
    b.setText(Lang.getString(text));
    b.setGravity(Gravity.CENTER);
    b.setSingleLine(true);
    b.setBackground(Tgx101SavedHomeController.card(main ? Tgx101SavedHomeController.accent() : ColorUtils.alphaColor(.08f, Theme.textAccentColor()), 23f));
    Views.setClickable(b);
    return b;
  }
}
