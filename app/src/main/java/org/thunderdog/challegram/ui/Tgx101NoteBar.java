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
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
final class Tgx101NoteBar extends LinearLayout {
  interface Host {
    /** the messages are in Saved with their real ids */
    void onSaved (List<TdApi.Message> saved);
  }

  private final ViewController<?> controller;
  private final Tdlib tdlib;
  private final long folderId;
  private final String tag;
  private final Host host;
  private final EditText field;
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
    barBg.setColor(Theme.fillingColor());
    if (docked) {
      GradientDrawable line = new GradientDrawable();
      line.setColor(Theme.separatorColor());
      android.graphics.drawable.LayerDrawable layers = new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[] {line, barBg});
      layers.setLayerInset(1, 0, Math.max(1, Screen.dp(.5f)), 0, 0);
      setBackground(layers);
    } else {
      barBg.setCornerRadius(Screen.dp(18f));
      barBg.setStroke(Math.max(1, Screen.dp(.5f)), Theme.separatorColor());
      setBackground(barBg);
      if (android.os.Build.VERSION.SDK_INT >= 21) setElevation(Screen.dp(4f));
    }
    setPadding(Screen.dp(2f), Screen.dp(2f), Screen.dp(2f), Screen.dp(2f));
    setClickable(true); // taps on the bar don't reach the list under it

    ImageView attach = new ImageView(context);
    attach.setImageResource(R.drawable.deproko_baseline_attach_26);
    attach.setColorFilter(Theme.iconColor());
    attach.setScaleType(ImageView.ScaleType.CENTER);
    attach.setContentDescription(Lang.getString(R.string.Tgx101SavedAttach));
    Views.setClickable(attach);
    org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(attach, Screen.dp(22f), controller);
    attach.setOnClickListener(v -> openAttach());
    addView(attach, new LayoutParams(Screen.dp(44f), Screen.dp(48f)));

    field = new EditText(context);
    field.setHint(Lang.getString(R.string.Tgx101SavedNoteHint));
    field.setHintTextColor(Theme.textDecentColor());
    field.setTextColor(Theme.textAccentColor());
    field.setHighlightColor(Theme.fillingTextSelectionColor());
    field.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
    field.setSingleLine(false);
    field.setMaxLines(6);
    field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    field.setInputType(android.view.inputmethod.EditorInfo.TYPE_CLASS_TEXT | android.view.inputmethod.EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES | android.view.inputmethod.EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE);
    field.setBackground(null);
    field.setPadding(Screen.dp(4f), Screen.dp(12f), Screen.dp(4f), Screen.dp(12f));
    field.setMinHeight(Screen.dp(48f));
    field.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    field.addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged (CharSequence s, int start, int count, int after) { }

      @Override
      public void onTextChanged (CharSequence s, int start, int before, int count) { }

      @Override
      public void afterTextChanged (Editable s) {
        updateSendIcon();
      }
    });
    addView(field, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    send = new ImageView(context);
    send.setImageResource(R.drawable.baseline_mic_24);
    send.setColorFilter(Tgx101SavedHomeController.accent());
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
    org.thunderdog.challegram.tool.Keyboard.hide(field);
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
    String text = field.getText() != null ? field.getText().toString() : "";
    if (text.trim().isEmpty()) return;
    field.setText("");
    showCheck();
    Tgx101SavedActions.sendNote(controller, new TdApi.FormattedText(text, new TdApi.TextEntity[0]), null, this::file);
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
    send.setImageResource(empty ? R.drawable.baseline_mic_24 : R.drawable.baseline_send_24);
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

  private void resetRecordingUi () {
    recording = false;
    if (recordLabel != null) recordLabel.setVisibility(View.GONE);
    field.setVisibility(View.VISIBLE);
    send.setColorFilter(Tgx101SavedHomeController.accent());
    updateSendIcon();
  }
}
