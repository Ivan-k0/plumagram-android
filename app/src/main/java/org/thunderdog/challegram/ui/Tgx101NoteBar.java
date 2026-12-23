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

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;

import java.util.List;

/**
 * TGx101 (user 2026-11-28 19:50 «в папке хранилища нужно поле ввода»; 23:07 «в папке хранилища или при нажатии на хэштег
 * должно также появляться поле ввода, чтобы туда отправить медиа, голосовое или текстовое сообщение, которое автоматом
 * закрепляется за хэштегом или за папкой»): the Saved home screen's note field on a folder's or a tag's screen — a note,
 * a held microphone for a voice note, the clip for media. What is sent goes into Saved and at once into that folder /
 * gets that tag. The capsule (or the docked panel with the classic field) looks as on the home screen.
 */
final class Tgx101NoteBar extends LinearLayout implements org.thunderdog.challegram.widget.EmojiLayout.Listener, org.thunderdog.challegram.component.chat.EmojiToneHelper.Delegate {
  interface Host {
    /** the messages are in Saved with their real ids */
    void onSaved (List<TdApi.Message> saved);
  }

  private final ViewController<?> controller;
  private final Tdlib tdlib;
  private final long folderId;
  private final String tag;
  private final Host host;
  private final org.thunderdog.challegram.component.chat.InputView field;
  private final ImageView emojiButton;
  private org.thunderdog.challegram.widget.KeyboardFrameLayout keyboardFrame;
  private ViewGroup outerView, rootView;
  private boolean emojiShown, emojiWasKeyboard;
  private final ImageView send;
  private final boolean docked;

  private boolean recording, checkShown;
  private float recordDownX;
  private long recordStart;
  private TextView recordLabel;

  Tgx101NoteBar (Context context, ViewController<?> controller, long folderId, String tag, Host host) {
    super(context);
    this.controller = controller;
    this.tdlib = controller.tdlib();
    this.folderId = folderId;
    this.tag = tag;
    this.host = host;
    setOrientation(HORIZONTAL);
    setGravity(Gravity.BOTTOM);
    docked = !org.thunderdog.challegram.unsorted.Settings.instance().useFloatingInput();
    GradientDrawable barBg = new GradientDrawable();
    paints.add(() -> barBg.setColor(Theme.fillingColor()));
    if (docked) {
      GradientDrawable line = new GradientDrawable();
      paints.add(() -> line.setColor(Theme.separatorColor()));
      android.graphics.drawable.LayerDrawable layers = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {line, barBg});
      layers.setLayerInset(1, 0, Math.max(1, Screen.dp(.5f)), 0, 0);
      setBackground(layers);
    } else {
      barBg.setCornerRadius(Screen.dp(18f));
      paints.add(() -> barBg.setStroke(Math.max(1, Screen.dp(.5f)), Theme.separatorColor()));
      setBackground(barBg);
      if (android.os.Build.VERSION.SDK_INT >= 21) setElevation(Screen.dp(4f));
    }
    setPadding(Screen.dp(2f), Screen.dp(2f), Screen.dp(2f), Screen.dp(2f));
    setClickable(true); // taps on the bar don't reach the list under it

    // (user 2026-11-29 «почему скрепка слева? должна быть как у оригинала»): as the home screen's field — the smiley on the
    // left (the chat's emoji, stickers and GIFs), the clip and the microphone on the right
    emojiButton = new ImageView(context);
    emojiButton.setImageResource(R.drawable.deproko_baseline_insert_emoticon_26);
    paints.add(() -> emojiButton.setColorFilter(Theme.iconColor()));
    emojiButton.setScaleType(ImageView.ScaleType.CENTER);
    emojiButton.setContentDescription(Lang.getString(R.string.Tgx101SavedEmoji));
    Views.setClickable(emojiButton);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(emojiButton, Screen.dp(22f), controller);
    emojiButton.setOnClickListener(v -> {
      if (emojiShown) closeEmoji(true);
      else openEmoji();
    });
    addView(emojiButton, new LayoutParams(Screen.dp(44f), Screen.dp(48f)));
    if (org.thunderdog.challegram.unsorted.Settings.instance().tgx101InputEmojiHidden()) emojiButton.setVisibility(GONE);

    field = new org.thunderdog.challegram.component.chat.InputView(context, tdlib, controller);
    field.setInputListener(new org.thunderdog.challegram.component.chat.InputView.InputListener() {
      @Override
      public void onInputChanged (org.thunderdog.challegram.component.chat.InputView v, String input) {
        if (keyboardFrame != null) keyboardFrame.contentView.emojiLayout.onTextChanged(input);
        updateSendIcon();
      }

      @Override
      public boolean canSearchInline (org.thunderdog.challegram.component.chat.InputView v) {
        return false;
      }

      @Override
      public TdApi.Chat provideInlineSearchChat (org.thunderdog.challegram.component.chat.InputView v) {
        return null;
      }

      @Override
      public long provideInlineSearchChatId (org.thunderdog.challegram.component.chat.InputView v) {
        return 0;
      }

      @Override
      public long provideInlineSearchChatUserId (org.thunderdog.challegram.component.chat.InputView v) {
        return 0;
      }

      @Override
      public void showInlineResults (org.thunderdog.challegram.component.chat.InputView v, java.util.ArrayList<org.thunderdog.challegram.data.InlineResult<?>> items, boolean isContent) { }

      @Override
      public void addInlineResults (org.thunderdog.challegram.component.chat.InputView v, java.util.ArrayList<org.thunderdog.challegram.data.InlineResult<?>> items) { }
    });
    field.setOnClickListener(v -> {
      if (emojiShown) closeEmoji(true);
    });
    field.setHint(Lang.getString(R.string.Tgx101SavedNoteHint));
    paints.add(() -> field.setHintTextColor(Theme.textDecentColor()));
    paints.add(() -> field.setTextColor(Theme.textAccentColor()));
    paints.add(() -> field.setHighlightColor(Theme.fillingTextSelectionColor()));
    field.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
    field.setSingleLine(false);
    field.setMaxLines(6);
    field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    field.setInputType(android.view.inputmethod.EditorInfo.TYPE_CLASS_TEXT | android.view.inputmethod.EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES | android.view.inputmethod.EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE);
    field.setBackground(null);
    // without a button on the left (the smiley hidden, the clip not moved there) the text keeps off the field's edge (user 2026-12-07)
    int tgx101Start = org.thunderdog.challegram.unsorted.Settings.instance().tgx101InputEmojiHidden() && !org.thunderdog.challegram.unsorted.Settings.instance().tgx101SwapClipEmoji() ? Screen.dp(14f) : Screen.dp(4f);
    field.setPadding(Lang.rtl() ? Screen.dp(4f) : tgx101Start, Screen.dp(12f), Lang.rtl() ? tgx101Start : Screen.dp(4f), Screen.dp(12f));
    field.setMinHeight(Screen.dp(48f));
    field.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    addView(field, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    ImageView attach = new ImageView(context);
    attach.setImageResource(R.drawable.deproko_baseline_attach_26);
    paints.add(() -> attach.setColorFilter(Theme.iconColor()));
    attach.setScaleType(ImageView.ScaleType.CENTER);
    attach.setContentDescription(Lang.getString(R.string.Tgx101SavedAttach));
    Views.setClickable(attach);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(attach, Screen.dp(22f), controller);
    attach.setOnClickListener(v -> openAttach());
    addView(attach, new LayoutParams(Screen.dp(44f), Screen.dp(48f)));
    if (org.thunderdog.challegram.unsorted.Settings.instance().tgx101SwapClipEmoji()) Tgx101NoteBar.swapChildren(this, emojiButton, attach); // MagiX: the clip on the left
    { // the left one a bit larger than the right ones (user 2026-12-07)
      View left = org.thunderdog.challegram.unsorted.Settings.instance().tgx101SwapClipEmoji() ? attach : emojiButton;
      left.setScaleX(MessagesController.TGX101_LEFT_ICON_SCALE);
      left.setScaleY(MessagesController.TGX101_LEFT_ICON_SCALE);
    }


    send = new ImageView(context);
    send.setImageResource(R.drawable.baseline_mic_24);
    paints.add(() -> { if (!recording) send.setColorFilter(Tgx101SavedHomeController.accent()); });
    send.setScaleType(ImageView.ScaleType.CENTER);
    send.setContentDescription(Lang.getString(R.string.Tgx101SavedNoteSave));
    Views.setClickable(send);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(send, Screen.dp(24f), controller);
    send.setOnTouchListener(this::onVoiceTouch);
    send.setOnClickListener(v -> saveNote());
    addView(send, new LayoutParams(Screen.dp(48f), Screen.dp(48f)));

    // the chats' gap over the gesture bar, none while the keyboard is up (as on the home screen)
    final int basePadBottom = getPaddingBottom();
    addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
      androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat.getRootWindowInsets(v);
      boolean ime = insets != null && insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime());
      int nav = insets != null ? insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars()).bottom : 0;
      int gap = ime ? 0 : org.thunderdog.challegram.unsorted.Settings.instance().tgx101BottomGap(nav);
      if (docked) {
        if (v.getPaddingBottom() != basePadBottom + gap) v.post(() -> v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), basePadBottom + gap));
      } else if (v.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
        ViewGroup.MarginLayoutParams mp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        int want = Screen.dp(8f) + gap;
        if (mp.bottomMargin != want) {
          mp.bottomMargin = want;
          v.post(v::requestLayout);
        }
      }
    });
  }

  FrameLayout.LayoutParams params () {
    FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    if (!docked) p.setMargins(Screen.dp(8f), 0, Screen.dp(8f), Screen.dp(8f));
    return p;
  }

  void hideKeyboard () {
    closeEmoji(false);
    org.thunderdog.challegram.tool.Keyboard.hide(field);
  }

  /** the screen's column (the emoji panel goes under the content, as the keyboard) and its root (tone popups) */
  void setKeyboardHost (ViewGroup outer, ViewGroup root) {
    this.outerView = outer;
    this.rootView = root;
  }

  /** the system keyboard took the panel's place */
  void onKeyboardStateChanged (boolean visible) {
    if (visible && emojiShown) closeEmoji(false);
    if (keyboardFrame != null) keyboardFrame.onKeyboardStateChanged(visible);
  }

  boolean emojiShown () {
    return emojiShown;
  }

  void destroy () {
    field.performDestroy();
  }

  // Emoji panel: the chat's own (as on the home screen)

  private void openEmoji () {
    if (emojiShown || outerView == null) return;
    if (keyboardFrame == null) {
      keyboardFrame = new org.thunderdog.challegram.widget.KeyboardFrameLayout(getContext());
      keyboardFrame.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      keyboardFrame.setParentView(outerView, rootView, rootView);
      keyboardFrame.contentView.emojiLayout.initWithMediasEnabled(controller, true, this, controller, false);
      keyboardFrame.contentView.emojiLayout.setLayoutParams(me.vkryl.android.widget.FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      outerView.addView(keyboardFrame);
    }
    keyboardFrame.setVisible(true);
    emojiWasKeyboard = controller.getKeyboardState();
    emojiShown = true;
    emojiButton.setImageResource(R.drawable.baseline_keyboard_24);
    if (emojiWasKeyboard) keyboardFrame.hideKeyboard(field);
  }

  private void closeEmoji (boolean showKeyboard) {
    if (!emojiShown) return;
    emojiShown = false;
    if (keyboardFrame != null) {
      keyboardFrame.setVisible(false);
      if (showKeyboard) keyboardFrame.showKeyboard(field);
    }
    emojiButton.setImageResource(R.drawable.deproko_baseline_insert_emoticon_26);
  }

  @Override
  public void onEnterEmoji (String emoji) {
    field.onEmojiSelected(emoji);
  }

  @Override
  public void onEnterCustomEmoji (org.thunderdog.challegram.component.sticker.TGStickerObj sticker) {
    field.onCustomEmojiSelected(sticker);
  }

  @Override
  public android.widget.EditText tgx101EmojiField () {
    return field;
  }

  @Override
  public void onDeleteEmoji () {
    if (field.length() > 0) field.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DEL));
  }

  @Override
  public boolean isEmojiInputEmpty () {
    return field.getText().length() == 0;
  }

  @Override
  public boolean onSendSticker (@androidx.annotation.Nullable View view, org.thunderdog.challegram.component.sticker.TGStickerObj sticker, TdApi.MessageSendOptions sendOptions) {
    if (sticker == null || sticker.getSticker() == null) return false;
    Tgx101SavedActions.sendToSaved(controller, new TdApi.InputMessageSticker(new TdApi.InputSticker(new TdApi.InputFileId(sticker.getSticker().sticker.id), null, 0, 0), sticker.getAllEmoji()), null, this::file);
    return true;
  }

  @Override
  public boolean onSendGIF (@androidx.annotation.Nullable View view, TdApi.Animation animation) {
    Tgx101SavedActions.sendToSaved(controller, new TdApi.InputMessageAnimation(new TdApi.InputAnimation(new TdApi.InputFileId(animation.animation.id), null, null, animation.duration, animation.width, animation.height), null, false, false), null, this::file);
    return true;
  }

  @Override
  public long getOutputChatId () {
    return tdlib.selfChatId();
  }

  @Override
  public int[] displayBaseViewWithAnchor (org.thunderdog.challegram.component.chat.EmojiToneHelper context, View anchorView, View viewToDisplay, int viewWidth, int viewHeight, int horizontalMargin, int horizontalOffset, int verticalOffset) {
    return org.thunderdog.challegram.component.chat.EmojiToneHelper.defaultDisplay(context, anchorView, viewToDisplay, viewWidth, viewHeight, horizontalMargin, horizontalOffset, verticalOffset, rootView, outerView, keyboardFrame);
  }

  @Override
  public void removeView (org.thunderdog.challegram.component.chat.EmojiToneHelper context, View displayedView) {
    rootView.removeView(displayedView);
  }

  private String where () {
    return folderId != 0 ? "folder " + folderId : "#" + tag;
  }

  /** what was saved goes where this screen is */
  private void file (List<TdApi.Message> saved) {
    if (saved == null || saved.isEmpty()) return;
    if (folderId != 0) {
      org.thunderdog.challegram.data.Tgx101SavedStore.get(tdlib).putInFolder(folderId, Tgx101SavedKit.idsOf(saved));
    } else if (tag != null) {
      Tgx101SavedActions.tagQuietly(tdlib, saved, tag);
    }
    org.thunderdog.challegram.Tgx101Diag.mark("storage field: " + saved.size() + " saved into " + where());
    host.onSaved(saved);
  }

  private void saveNote () {
    TdApi.FormattedText text = field.getOutputText(true); // with its formatting and custom emoji
    if (text == null || text.text == null || text.text.trim().isEmpty()) return;
    field.setText("");
    showCheck();
    Tgx101SavedActions.sendNote(controller, text, null, this::file);
  }

  /** the media go through the Saved feed's attachment menu (it lives on the chat screen); what is saved there meanwhile
   *  is filed here — until this screen shows again */
  private void openAttach () {
    hideKeyboard();
    org.thunderdog.challegram.data.Tgx101SavedStore.routeTo(tdlib, folderId, folderId != 0 ? null : tag, 10 * 60_000L);
    Tgx101SavedKit.openInFeed(controller, null);
    UI.post(() -> {
      ViewController<?> top = controller.context().navigation().getCurrentStackItem();
      if (top instanceof MessagesController && ((MessagesController) top).getChatId() == tdlib.selfChatId()) {
        ((MessagesController) top).tgx101OpenAttach();
      }
    }, 450);
  }

  private void updateSendIcon () {
    if (recording || checkShown) return;
    boolean empty = field.getText().toString().trim().isEmpty();
    send.setImageResource(empty ? R.drawable.baseline_mic_24 : org.thunderdog.challegram.tool.Drawables.tgx101SendIcon(R.drawable.tgx101_send_field_24));
  }

  private void showCheck () {
    checkShown = true;
    send.setImageResource(R.drawable.baseline_check_24);
    send.animate().cancel();
    send.setScaleX(.8f);
    send.setScaleY(.8f);
    send.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(2.5f)).start();
    UI.hapticVibrate(send, false);
    send.postDelayed(() -> {
      checkShown = false;
      updateSendIcon();
    }, 750);
  }

  // Voice notes: the field empty — the button is a microphone; held, it records; let go, it goes; slid left, thrown away

  @SuppressLint("ClickableViewAccessibility")
  private boolean onVoiceTouch (View v, MotionEvent e) {
    boolean empty = field.getText().toString().trim().isEmpty();
    if (!empty && !recording) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        recordDownX = e.getRawX();
        if (android.os.Build.VERSION.SDK_INT >= 23 && androidx.core.content.ContextCompat.checkSelfPermission(getContext(), android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
          controller.context().requestMicPermissionForCall(null);
          return true;
        }
        startRecording();
        return true;
      case MotionEvent.ACTION_MOVE:
        if (recording && recordDownX - e.getRawX() > Screen.dp(110f)) {
          UI.forceVibrate(v, false);
          stopRecording(false);
        }
        return true;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        if (recording) stopRecording(e.getActionMasked() == MotionEvent.ACTION_UP && System.currentTimeMillis() - recordStart > 700);
        return true;
    }
    return true;
  }

  private void startRecording () {
    recording = true;
    recordStart = System.currentTimeMillis();
    UI.forceVibrate(send, false);
    send.setColorFilter(0xffe5484d);
    if (recordLabel == null) {
      recordLabel = Tgx101SavedHomeController.text(getContext(), 15f, Theme.textAccentColor(), false);
      recordLabel.setGravity(Gravity.CENTER_VERTICAL);
      recordLabel.setPadding(Screen.dp(4f), 0, Screen.dp(4f), 0);
      addView(recordLabel, indexOfChild(field), new LayoutParams(0, Screen.dp(48f), 1f));
    }
    Views.setLayoutHeight(recordLabel, Math.max(Screen.dp(48f), field.getHeight()));
    field.setVisibility(View.GONE);
    recordLabel.setVisibility(View.VISIBLE);
    recordTicker.run();
    org.thunderdog.challegram.helper.Recorder.instance().record(tdlib, false, new org.thunderdog.challegram.helper.Recorder.Listener() {
      @Override
      public void onAmplitude (float amplitude) { }

      @Override
      public void onFail () {
        UI.post(() -> {
          UI.showToast(R.string.Tgx101SavedVoiceFailed, android.widget.Toast.LENGTH_SHORT);
          resetRecordingUi();
        });
      }

      @Override
      public void onSave (Tdlib.Generation generation, int duration, byte[] waveform) {
        UI.post(() -> {
          org.thunderdog.challegram.data.TGRecord record = new org.thunderdog.challegram.data.TGRecord(tdlib, generation, duration, waveform);
          Tgx101SavedActions.sendToSaved(controller, new TdApi.InputMessageVoiceNote(new TdApi.InputVoiceNote(record.toInputFile(), record.getDuration(), record.getWaveform()), null, null), null, Tgx101NoteBar.this::file);
        });
      }
    });
  }

  private final Runnable recordTicker = new Runnable() {
    @Override
    public void run () {
      if (!recording || recordLabel == null) return;
      long sec = (System.currentTimeMillis() - recordStart) / 1000;
      recordLabel.setText("● " + String.format(java.util.Locale.ROOT, "%d:%02d", sec / 60, sec % 60) + "   " + Lang.getString(R.string.Tgx101SavedVoiceCancelHint));
      recordLabel.postDelayed(this, 500);
    }
  };

  private void stopRecording (boolean save) {
    if (!recording) return;
    if (save) org.thunderdog.challegram.helper.Recorder.instance().save(false);
    else org.thunderdog.challegram.helper.Recorder.instance().cancel();
    resetRecordingUi();
  }

  private final Tgx101Paints paints = new Tgx101Paints();

  void repaint () {
    paints.repaint();
  }

  private void resetRecordingUi () {
    recording = false;
    if (recordLabel != null) recordLabel.setVisibility(View.GONE);
    field.setVisibility(View.VISIBLE);
    send.setColorFilter(Tgx101SavedHomeController.accent());
    updateSendIcon();
  }

  /** TGx101 (user 2026-12-07): the paper clip and the smiley change places in a row of a field */
  static void swapChildren (ViewGroup parent, View a, View b) {
    int ia = parent.indexOfChild(a), ib = parent.indexOfChild(b);
    if (ia < 0 || ib < 0 || ia == ib) return;
    ViewGroup.LayoutParams pa = a.getLayoutParams(), pb = b.getLayoutParams();
    if (ia > ib) { int t = ia; ia = ib; ib = t; View tv = a; a = b; b = tv; ViewGroup.LayoutParams tp = pa; pa = pb; pb = tp; }
    parent.removeViewAt(ib);
    parent.removeViewAt(ia);
    parent.addView(b, ia, pb);
    parent.addView(a, ib, pa);
  }
}
