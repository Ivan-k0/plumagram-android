/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 28/02/2016 at 13:30
 */
package org.thunderdog.challegram.component.chat;

import android.content.ClipDescription;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.text.Editable;
import android.text.InputFilter;
import android.text.Layout;
import android.text.NoCopySpan;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.StyleSpan;
import android.text.style.URLSpan;
import android.util.TypedValue;
import android.view.ActionMode;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.widget.LinearLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.annotation.StringRes;
import androidx.core.view.inputmethod.InputConnectionCompat;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.popups.CodeLanguageController;
import org.thunderdog.challegram.component.popups.ModernActionedLayout;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ComplexMediaHolder;
import org.thunderdog.challegram.data.ComplexMediaItem;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.InlineResultCommand;
import org.thunderdog.challegram.data.InlineResultEmojiSuggestion;
import org.thunderdog.challegram.data.InlineResultHashtag;
import org.thunderdog.challegram.data.InlineResultMention;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.ThreadInfo;
import org.thunderdog.challegram.emoji.CustomEmojiSurfaceProvider;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.emoji.EmojiFilter;
import org.thunderdog.challegram.emoji.EmojiInfo;
import org.thunderdog.challegram.emoji.EmojiSpan;
import org.thunderdog.challegram.emoji.EmojiUpdater;
import org.thunderdog.challegram.emoji.PreserveCustomEmojiFilter;
import org.thunderdog.challegram.filegen.PhotoGenerationInfo;
import org.thunderdog.challegram.helper.FoundUrls;
import org.thunderdog.challegram.helper.InlineSearchContext;
import org.thunderdog.challegram.helper.editable.EditableHelper;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.navigation.LocaleChanger;
import org.thunderdog.challegram.navigation.RtlCheckListener;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.receiver.RefreshRateLimiter;
import org.thunderdog.challegram.telegram.RightId;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.CharacterStyleFilter;
import org.thunderdog.challegram.util.ExternalEmojiFilter;
import org.thunderdog.challegram.util.FinalNewLineFilter;
import org.thunderdog.challegram.util.TextSelection;
import org.thunderdog.challegram.util.text.CodeLanguageDetector;
import org.thunderdog.challegram.util.text.RippleDrawable;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.util.text.TextEntityMessage;
import org.thunderdog.challegram.util.text.quotes.CodeBlockEditable;
import org.thunderdog.challegram.util.text.quotes.CodeBlockSpan;
import org.thunderdog.challegram.util.text.quotes.QuoteBackground;
import org.thunderdog.challegram.util.text.quotes.QuoteSpan;
import org.thunderdog.challegram.widget.InputWrapperWrapper;
import org.thunderdog.challegram.widget.NoClipEditText;
import org.thunderdog.challegram.widget.PopupLayout;

import java.io.File;
import java.io.InputStream;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.ListAnimator;
import me.vkryl.android.animator.ReplaceAnimator;
import me.vkryl.android.text.CodePointCountFilter;
import me.vkryl.android.util.SingleViewProvider;
import me.vkryl.android.util.ViewProvider;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;
import tgx.td.ChatId;
import tgx.td.Td;

public class InputView extends NoClipEditText implements InlineSearchContext.Callback, InlineResultsWrap.PickListener, RtlCheckListener, FinalNewLineFilter.Callback, CustomEmojiSurfaceProvider, Destroyable {
  // TGx101 (request 2026-11-26 «отправку сообщений по Ctrl+Enter… для андроида с физ. клавой»): Ctrl+Enter sends (or
  // saves an edit), as the send button does; Enter alone stays a new line unless «Send by Enter» is on
  @Override
  public boolean onKeyDown (int keyCode, android.view.KeyEvent event) {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && (keyCode == android.view.KeyEvent.KEYCODE_ENTER || keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER)) {
      // (Azrael 2026-12-14 «проблема осталась… Send немного другое»): which key his keyboard really sends
      org.thunderdog.challegram.Tgx101Diag.mark("input keys: Enter key down — code " + keyCode + ", flags 0x" + Integer.toHexString(event.getFlags()) + ", device " + event.getDeviceId() + ", shift " + event.isShiftPressed() + ", ctrl " + event.isCtrlPressed() + ", send by Enter " + Settings.instance().needSendByEnter() + ", " + tgx101KeyboardName());
    }
    if (keyCode == android.view.KeyEvent.KEYCODE_DEL && deleteBeforeCodeBlock()) {
      return true;
    }
    if ((keyCode == android.view.KeyEvent.KEYCODE_ENTER || keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER)
      && event.isCtrlPressed() && controller != null && getText() != null && getText().toString().trim().length() > 0) {
      if (controller.tgx101SendByKeyboard()) return true;
    }
    // (Azrael via the user 2026-12-09 «Send и Enter разные кнопки… при включённой настройке Enter'ом отступ никак не
    // сделать»): «Send by Enter» is the physical keyboard's Enter (Shift+Enter is a new line); the on-screen Enter key
    // always makes a new line and the on-screen «Send» key always sends
    if ((keyCode == android.view.KeyEvent.KEYCODE_ENTER || keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER)
      && !event.isShiftPressed() && (event.getFlags() & android.view.KeyEvent.FLAG_SOFT_KEYBOARD) == 0
      && event.getDeviceId() != android.view.KeyCharacterMap.VIRTUAL_KEYBOARD
      && Settings.instance().needSendByEnter() && controller != null && !isCaptionEditing()) {
      if (getText() != null && getText().toString().trim().length() > 0) controller.tgx101SendByKeyboard();
      return true;
    }
    if ((keyCode == android.view.KeyEvent.KEYCODE_ENTER || keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER) && event.isShiftPressed()) {
      tgx101ShiftEnter = true; // Shift+Enter: the new line it types stays
      try {
        return super.onKeyDown(keyCode, event);
      } finally {
        tgx101ShiftEnter = false;
      }
    }
    return super.onKeyDown(keyCode, event);
  }

  private boolean tgx101Pasting, tgx101ShiftEnter;

  // TGx101 (user 2026-12-22 19:48:40 on vivo «я открыл поле ввода, и весь чат подпрыгнул»): the system first sent a keyboard
  // animation of no height, the real one 58 ms later. For that gap it took the field for covered by the keyboard and
  // scrolled the whole window up by itself (ViewRootImpl.scrollToRectOrFocus: 1071 px in one frame, then back down). A field
  // that rides the keyboard on its own never needs that: it gives the system nothing to scroll to
  private boolean tgx101RidesKeyboard;

  public void tgx101SetRidesKeyboard () {
    tgx101RidesKeyboard = android.os.Build.VERSION.SDK_INT >= 30; // before Android 11 the window itself resizes
  }

  @Override
  public void getFocusedRect (android.graphics.Rect r) {
    super.getFocusedRect(r);
    if (tgx101RidesKeyboard && isInTouchMode()) r.offsetTo(r.left, -(1 << 20)); // nowhere in the window; arrow keys still get the real place
  }

  @Override
  public boolean requestRectangleOnScreen (android.graphics.Rect rectangle, boolean immediate) {
    return !tgx101RidesKeyboard && super.requestRectangleOnScreen(rectangle, immediate);
  }


  // TGx101: before Android 13, back reaches the focused field before the keyboard: close an open pop-up menu first
  @Override
  public boolean onKeyPreIme (int keyCode, android.view.KeyEvent event) {
    if (keyCode == android.view.KeyEvent.KEYCODE_BACK && android.os.Build.VERSION.SDK_INT < 33) {
      org.thunderdog.challegram.BaseActivity activity = UI.getContext(getContext());
      if (activity != null && activity.isPopupOverChatInput()) {
        if (event.getAction() == android.view.KeyEvent.ACTION_UP) {
          activity.dismissLastOpenWindow(false, true, false, true);
        }
        return true;
      }
    }
    return super.onKeyPreIme(keyCode, event);
  }

  public static final boolean USE_ANDROID_SELECTION_FIX = true;
  private final TextPaint paint;

  private Text placeholderTitle;
  private Text placeholderSubTitle;
  private Drawable placeholderIcon;

  private CharSequence placeholderTitleText;
  private CharSequence placeholderSubtitleText;

  private final BoolAnimator showPlaceholder = new BoolAnimator(0, (a, b, c, d) -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);
  private final BoolAnimator hasSubPlaceholder = new BoolAnimator(0, (a, b, c, d) -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);
  private final ReplaceAnimator<Text> subtitleReplaceAnimator = new ReplaceAnimator<>(a -> invalidate(), AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);

  // TODO: get rid of chat-related logic inside of InputView
  private @Nullable MessagesController controller;

  private String suffix = "", prefix = "", displaySuffix = "";
  private int prefixWidth, suffixWidth;

  private final Tdlib tdlib;
  private final InlineSearchContext inlineContext;

  public interface InputListener {
    boolean canSearchInline (InputView v);
    void onInputChanged (InputView v, String input);
    long provideInlineSearchChatId (InputView v);
    TdApi.Chat provideInlineSearchChat (InputView v);
    long provideInlineSearchChatUserId (InputView v);
    void showInlineResults (InputView v, ArrayList<InlineResult<?>> items, boolean isContent);
    void addInlineResults (InputView v, ArrayList<InlineResult<?>> items);
  }

  private InputListener inputListener;
  private final RefreshRateLimiter refreshRateLimiter;
  private final ViewController<?> boundController;

  public interface SelectionChangeListener {
    void onInputSelectionExistChanged (InputView v, boolean hasSelection);
    void onInputSelectionChanged (InputView v, int start, int end);
  }

  private SelectionChangeListener selectionChangeListener;
  private boolean actionModeVisibility = true;
  private ActionMode currentActionMode;
  // (2026-12-29): the cursor may take the selection's place with Android's selection mode going on (the keyboard's own cursor
  // movement): the bar came back over no selection and stayed
  private @Nullable ActionMode tgx101SelectionMode;
  private final Runnable tgx101EndEmptySelectionMode = () -> {
    ActionMode mode = tgx101SelectionMode;
    if (mode == null || hasSelection() || this.tgx101LinkOpen) return;
    org.thunderdog.challegram.Tgx101Diag.mark("input selection mode without a selection — ended");
    mode.finish();
  };
  private boolean hasSelection;

  public InputView (Context context, Tdlib tdlib, ViewController<?> boundController) {
    super(context);
    this.tdlib = tdlib;
    this.refreshRateLimiter = new RefreshRateLimiter(this, Config.MAX_ANIMATED_EMOJI_REFRESH_RATE);
    this.mediaHolder = new ComplexMediaHolder<>(this);
    this.mediaHolder.setUpdateListener((usages, displayMediaKey) ->
      refreshRateLimiter.invalidate()
    );
    this.inlineContext = new InlineSearchContext(UI.getContext(context), tdlib, this, boundController);
    this.boundController = boundController;
    this.paint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    this.paint.setColor(Theme.textPlaceholderColor());
    this.paint.setTypeface(Fonts.getRobotoRegularStock()); // TGx101: the input field ignores MagiX text weight
    // TGx101 (user 2026-10-13, exteraGram video: «там в поле помещается намного больше символов и сам рост поля при
    // следующем абзаце намного меньше»): like the official app the field is 18 dp whatever the system font scale (on
    // 1.12 it was 20 dp here) — more fits in a line, each new line grows the field less and the chat jumps less
    // (user 2026-10-14: or, if chosen in Settings → Data → «Text in the message field follows the phone font size», sp as before)
    // (user 2026-10-17: that grew it too little — now MagiX → «Text size in the message field»: 18…27 dp)
    final float tgx101Size = org.thunderdog.challegram.unsorted.Settings.instance().tgx101InputTextSize();
    this.paint.setTextSize(Screen.dp(tgx101Size));
    setGravity(Lang.gravity() | Gravity.TOP);
    setTypeface(Fonts.getRobotoRegularStock());
    setTextSize(TypedValue.COMPLEX_UNIT_DIP, tgx101Size);
    final int verticalPadding = Screen.dp(12f);
    if (Lang.rtl()) {
      setPadding(Screen.dp(55f), verticalPadding, Screen.dp(60f), verticalPadding);
    } else {
      setPadding(Screen.dp(60f), verticalPadding, Screen.dp(55f), verticalPadding);
    }
    setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    setInputType(getInputType() | EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES | EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE);
    setSingleLine(false);
    setMaxLines(8);
    // (user 2026-11-04, video 17:53): at its full height the field's text jumped a line in one frame on Enter — TextView glides with a scroller
    // (2026-12-13, frames vs the official app and exteraGram): the same curve and time as the edit's glide, not 250 ms
    setScroller(new android.widget.Scroller(context, TGX101_TEXT_GLIDE_CURVE) {
      @Override
      public void startScroll (int startX, int startY, int dx, int dy) {
        // a Scroller does not follow the system animation speed, the edit's ValueAnimator does: the same time on screen
        float scale = org.thunderdog.challegram.U.getAnimationScale(getContext()); // getDurationScale() is public from Android 13 only
        super.startScroll(startX, startY, dx, dy, Math.max(1, Math.round(TGX101_TEXT_GLIDE_MS * scale)));
      }
    });
    setMinimumHeight(Screen.dp(org.thunderdog.challegram.ui.MessagesController.TGX101_FIELD_HEIGHT)); // TGx101: 45 dp (was 49; user 2026-12-07 «высоту немножечко сместить», the official app is 43)
    setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    Views.clearCursorDrawable(this);
    org.thunderdog.challegram.widget.Tgx101CursorDrawable.apply(this); // the app's one cursor on Android 10+ (user 2026-10-23)
    setMaxCodePointCount(0);
    setEditableFactory(CodeBlockEditable.newFactory(this::resetFontMetricsCache)); // a new text size and back drops the layout
    // TGx101 (user 2026-12-18 «удаляю цифру в жирном или моно и ставлю другую — должна ставиться с тем же оформлением»)
    addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged (CharSequence s, int start, int count, int after) {
        tgx101KeepStyleBefore(s, start, count);
      }

      @Override
      public void onTextChanged (CharSequence s, int start, int before, int count) {
        tgx101KeepStyleAfter(s, start, count);
      }

      @Override
      public void afterTextChanged (Editable s) { }
    });
    addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged (CharSequence s, int start, int count, int after) {
        tgx101RecordEdit(count, after);
      }

      @Override
      public void onTextChanged (CharSequence s, int start, int before, int count) {
        if (!isUpdatingCodeBlocks) {
          if (before == 0 && count == 1 && s.charAt(start) == '\n') {
            newLineAt = start;
          }
          editStart = editStart == -1 ? start : Math.min(editStart, start);
          editEnd = Math.max(editEnd, start + count);
        }
        processTextChange(s, !isSettingText || settingByUserAction);
      }

      @Override
      public void afterTextChanged (Editable s) {
        if (!isSettingText) {
          updateCodeBlocks(false, true);
        }
      }
    });

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      setCustomInsertionActionModeCallback(new ActionMode.Callback() {
        @Override
        public boolean onCreateActionMode (ActionMode actionMode, Menu menu) {
          if (android.os.SystemClock.uptimeMillis() < tgx101NoCursorMenuUntil) {
            org.thunderdog.challegram.Tgx101Diag.mark("input: system insertion menu skipped — the tap only brought the keyboard back");
            return false;
          }
          currentActionMode = actionMode;
          tgx101LogActionMode("insertion");
          actionModeId++;
          return true;
        }

        @Override
        public boolean onPrepareActionMode (ActionMode actionMode, Menu menu) {
          updateMenuVisibility(menu);
          return true;
        }

        @Override
        public boolean onActionItemClicked (ActionMode actionMode, MenuItem menuItem) {
          return false;
        }

        @Override
        public void onDestroyActionMode (ActionMode actionMode) {
          if (currentActionMode == actionMode) {
            currentActionMode = null;
          }
        }
      });
    }

    setCustomSelectionActionModeCallback(new ActionMode.Callback() {
      @Override
      public boolean onCreateActionMode (ActionMode mode, Menu menu) {
        currentActionMode = tgx101SelectionMode = mode;
        tgx101LogActionMode("selection");
        actionModeId++;
        isSelectionModePending = false;
        removeCallbacks(selectionModeTimeout);
        if (!Config.USE_CUSTOM_INPUT_STYLING) {
          return true;
        }

        MenuInflater inflater = mode.getMenuInflater();
        if (inflater == null) {
          return true;
        }
        inflater.inflate(R.menu.text, menu);
        // TGx101: after Paste / Select all — the formatting in the user's order (Settings → Data → «Меню форматирования»), hidden items removed
        try {
          int order = 9;
          for (int entry : org.thunderdog.challegram.ui.Tgx101FormatMenuController.getOrder()) {
            int id = Math.abs(entry);
            MenuItem item = menu.findItem(id);
            if (item == null) continue;
            CharSequence title = item.getTitle();
            android.graphics.drawable.Drawable icon = item.getIcon();
            menu.removeItem(id);
            if (entry == R.id.btn_monospace) { // two words, as in the bar's own list
              menu.add(Menu.NONE, R.id.btn_codeInline, order++, title).setIcon(icon).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
              menu.add(Menu.NONE, R.id.btn_codeBlock, order++, title).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
            } else if (entry > 0) {
              menu.add(Menu.NONE, id, order++, title).setIcon(icon).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
            }
          }
        } catch (Throwable ignored) { }
        try {
          for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            final int overrideResId;
            final TdApi.TextEntityType type;
            final int itemId = item.getItemId();
            if (itemId == R.id.btn_plain) {
              overrideResId = R.string.TextFormatClear;
              type = null;
            } else if (itemId == R.id.btn_bold) {
              overrideResId = R.string.TextFormatBold;
              type = new TdApi.TextEntityTypeBold();
            } else if (itemId == R.id.btn_italic) {
              overrideResId = R.string.TextFormatItalic;
              type = new TdApi.TextEntityTypeItalic();
            } else if (itemId == R.id.btn_spoiler) {
              overrideResId = R.string.TextFormatSpoiler;
              type = new TdApi.TextEntityTypeSpoiler();
            } else if (itemId == R.id.btn_underline) {
              overrideResId = R.string.TextFormatUnderline;
              type = new TdApi.TextEntityTypeUnderline();
            } else if (itemId == R.id.btn_strikethrough) {
              overrideResId = R.string.TextFormatStrikethrough;
              type = new TdApi.TextEntityTypeStrikethrough();
            } else if (itemId == R.id.btn_codeInline) {
              overrideResId = R.string.Tgx101FormatMonoShort; // TGx101: «Моноширинный» didn't fit the selection bar
              type = new TdApi.TextEntityTypeCode();
            } else if (itemId == R.id.btn_codeBlock) {
              overrideResId = R.string.TextFormatCode;
              type = new TdApi.TextEntityTypeCode();
            } else if (itemId == R.id.btn_link) {
              overrideResId = R.string.TextFormatLink;
              type = null;
            } else if (itemId == R.id.btn_quote) {
              overrideResId = R.string.TextFormatQuote;
              type = new TdApi.TextEntityTypeBlockQuote();
            } else {
              if (BuildConfig.DEBUG) {
                Log.i("Menu item: %s %s", UI.getResources().getResourceName(item.getItemId()), item.getTitle());
              }
              continue;
            }
            item.setTitle(type != null ? Lang.wrap(Lang.getString(overrideResId), Lang.entityCreator(type)) : Lang.getString(overrideResId));
          }
        } catch (Throwable ignored) { }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
          menu.removeItem(android.R.id.shareText);
        }
        if (!canClearTextFormat()) {
          menu.removeItem(R.id.btn_plain);
        }
        return true;
      }

      @Override
      public boolean onPrepareActionMode (ActionMode mode, Menu menu) {
        updateMenuVisibility(menu);
        org.thunderdog.challegram.Tgx101Diag.mark("input selection mode prepared " + getSelectionStart() + "-" + getSelectionEnd());
        // TGx101: own fixed-width selection bar instead of the system floating toolbar (Android 6+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && actionModeVisibility && Config.USE_CUSTOM_INPUT_STYLING && tgx101UseOwnEditor()) {
          if (tgx101SelectionBar == null) tgx101SelectionBar = new Tgx101SelectionBar(InputView.this, true, null);
          tgx101SelectionBar.update(menu);
        }
        return true;
      }

      @Override
      public boolean onActionItemClicked (ActionMode mode, MenuItem item) {
        return setSpan(item.getItemId());
      }

      @Override
      public void onDestroyActionMode (ActionMode mode) {
        org.thunderdog.challegram.Tgx101Diag.mark("input selection mode ended at " + getSelectionStart() + "-" + getSelectionEnd() + tgx101By());
        if (currentActionMode == mode) {
          currentActionMode = null;
        }
        if (tgx101SelectionMode == mode) tgx101SelectionMode = null;
        if (tgx101SelectionBar != null) {
          tgx101SelectionBar.onHandleReleased(); // never left invisible
          // TGx101: a style / link / quote changes the text and Android ends its selection mode — the bar stays where it is
          if (hasSelection() && (isFocused() || tgx101LinkOpen) && tgx101UseOwnEditor()) {
            org.thunderdog.challegram.Tgx101Diag.mark("input selection bar kept");
            removeCallbacks(tgx101HandlesBack);
            postDelayed(tgx101HandlesBack, 100); // after whatever ended it has put the selection back
          } else {
            tgx101SelectionBar.dismissSmoothly();
          }
        }
      }
    });
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
        ((BaseActivity) getContext()).updateEmojiSuggestionsPosition(false);
      });
    }

    showPlaceholder.setValue(true, false);
  }

  private void updateMenuVisibility (Menu menu) {
    final int menuSize = menu.size();
    for (int i = 0; i < menuSize; i++) {
      MenuItem item = menu.getItem(i);
      if (item != null) {
        item.setVisible(actionModeVisibility);
      }
    }
  }

  @Override
  public EmojiSpan onCreateNewSpan (CharSequence emojiCode, EmojiInfo info, long customEmojiId) {
    return Emoji.instance().newCustomSpan(emojiCode, info, this, tdlib, customEmojiId);
  }

  @Override
  public void onInvalidateSpan (EmojiSpan span, boolean requiresLayoutUpdate) {
    if (requiresLayoutUpdate) {
      EmojiUpdater.invalidateEmojiSpan(this, span);
    }
    invalidate();
  }

  private final ComplexMediaHolder<EmojiSpan> mediaHolder;

  @Override
  public ComplexReceiver provideComplexReceiverForSpan (EmojiSpan span) {
    return mediaHolder.receiver;
  }

  @Override
  public int getDuplicateMediaItemCount (EmojiSpan span, ComplexMediaItem mediaItem) {
    return mediaHolder.getMediaUsageCount(mediaItem);
  }

  @Override
  public long attachToReceivers (EmojiSpan span, ComplexMediaItem mediaItem) {
    return mediaHolder.attachMediaUsage(mediaItem, span);
  }

  @Override
  public void detachFromReceivers (EmojiSpan span, ComplexMediaItem mediaItem, long mediaKey) {
    mediaHolder.detachMediaUsage(mediaItem, span, mediaKey);
  }

  @Override
  public void performDestroy () {
    super.performDestroy();
    mediaHolder.performDestroy();
  }

  private Tgx101SelectionBar tgx101SelectionBar;
  private long tgx101LastCursorAt;
  private int tgx101LineVotes, tgx101VoteLine = -1;
  private boolean tgx101Holding;
  private int tgx101LastLength = -1;
  boolean tgx101LinkOpen; // the bar's link field has the focus for a moment

  // TGx101: undo («Отменить» in the selection bar) for any change of the text — typing, deleting, pasting, styles,
  // links, quotes: up to 50 steps. Typing is grouped: a pause, or switching between typing and deleting, starts a new step.
  private final java.util.ArrayList<Object[]> tgx101UndoStack = new java.util.ArrayList<>();
  private boolean tgx101Restoring;
  private long tgx101LastEditAt;
  private int tgx101LastEditKind; // 1 typing, 2 deleting, 3 a bar action
  private long tgx101BarActionUntil;

  private void tgx101PushUndo () {
    tgx101UndoStack.add(new Object[] {new android.text.SpannableStringBuilder(getText()), getSelectionStart(), getSelectionEnd()});
    if (tgx101UndoStack.size() > 50) tgx101UndoStack.remove(0);
  }

  private void tgx101RecordEdit (int count, int after) {
    if (tgx101Restoring) return;
    if (isSettingText && !settingByUserAction) {
      tgx101UndoStack.clear(); // a draft loaded, the message sent: a new text, nothing to go back to
      tgx101LastEditKind = 0;
      return;
    }
    long now = android.os.SystemClock.uptimeMillis();
    int kind = after >= count ? 1 : 2;
    boolean bigChange = Math.abs(after - count) > 2; // paste, cut, a replaced word
    boolean barEcho = tgx101LastEditKind == 3 && now - tgx101LastEditAt < 400; // the text change of a bar action, already saved
    if (!barEcho && (bigChange || kind != tgx101LastEditKind || now - tgx101LastEditAt > 1200)) {
      tgx101PushUndo();
    }
    tgx101LastEditAt = now;
    if (!barEcho) tgx101LastEditKind = bigChange ? 0 : kind;
  }

  /** Before a bar action (style, link, quote, clear, cut, paste): one undo step */
  public void tgx101SaveUndo () {
    tgx101PushUndo();
    tgx101LastEditAt = android.os.SystemClock.uptimeMillis();
    tgx101LastEditKind = 3;
  }

  /**
   * Runs a bar action keeping the selection: Android ends its selection mode when the text changes and drops the
   * selection to its end — the same range is selected again and the bar stays where it is.
   */
  public void tgx101RunBarAction (Runnable action) {
    int start = Math.min(getSelectionStart(), getSelectionEnd()), end = Math.max(getSelectionStart(), getSelectionEnd());
    tgx101BarActionUntil = android.os.SystemClock.uptimeMillis() + 600;
    action.run();
    Runnable restore = () -> {
      int length = length();
      if (end > start && getSelectionStart() == getSelectionEnd() && start <= length) {
        tgx101SelectWithHandles(start, Math.min(end, length));
      }
      if (tgx101SelectionBar != null && hasSelection()) {
        tgx101SelectionBar.reposition();
      }
    };
    restore.run();
    post(restore);
  }

  /** Returns false when there is nothing to undo */
  public boolean tgx101Undo () {
    if (tgx101UndoStack.isEmpty()) return false;
    Object[] state = tgx101UndoStack.remove(tgx101UndoStack.size() - 1);
    int keepStart = Math.min(getSelectionStart(), getSelectionEnd()), keepEnd = Math.max(getSelectionStart(), getSelectionEnd());
    tgx101Restoring = true;
    try {
      Editable text = getText();
      text.replace(0, text.length(), (CharSequence) state[0]);
    } finally {
      tgx101Restoring = false;
    }
    tgx101LastEditKind = 0;
    int length = length();
    int start = Math.max(0, Math.min(length, (int) state[1])), end = Math.max(0, Math.min(length, (int) state[2]));
    if (start == end && keepEnd > keepStart && keepStart < length) {
      // the step had no selection (typing): keep the current one, so the bar stays for the next «Undo»
      start = keepStart;
      end = Math.min(keepEnd, length);
    }
    tgx101SelectWithHandles(start, end);
    inlineContext.forceCheck();
    org.thunderdog.challegram.Tgx101Diag.mark("input undo: " + tgx101UndoStack.size() + " steps left");
    return true;
  }

  // (user's video 2026-12-27): another app's window over the chat — a translator, the phone's question, the shade. When it is
  // gone, the keyboard comes back, sets its text anew, and Android drops the selection: the same words are selected again
  // (user 2026-12-29 «куда-то исчезли слова»; journal 10:42:45 and 10:51:05): the shade came over selected words, its
  // notification opened another chat and this field never heard of the return — the place stayed remembered. Minutes later the
  // new text grew as long, those places were selected in it by themselves and the next letter replaced them. Only the same
  // text gets its selection back, and only right after the other window has gone
  private int tgx101AwayStart = -1, tgx101AwayEnd;
  private String tgx101AwayText;
  private long tgx101BackAt;
  private static final long TGX101_BACK_MS = 1500;

  private boolean tgx101JustBack () {
    return tgx101BackAt != 0 && android.os.SystemClock.uptimeMillis() - tgx101BackAt <= TGX101_BACK_MS;
  }

  private final Runnable tgx101AwayOver = () -> {
    tgx101AwayStart = -1;
    if (tgx101SelectionBar != null && !hasSelection()) tgx101SelectionBar.dismissSmoothly();
  };

  /**
   * (user's video 2026-12-28: back from the translator's question the words were selected, the bar stood, and the blue handles were
   * gone): setSelection() alone only paints the words — the handles belong to Android's selection mode, which ends when the text
   * changes. The one public way to start that mode for given words is the one screen readers use
   */
  public void tgx101SelectWithHandles (int start, int end) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && end > start && end <= length() && isFocused() && tgx101UseOwnEditor() && !tgx101KeepsBareSelection()) {
      if (getSelectionStart() == start && getSelectionEnd() == end) {
        if (currentActionMode != null) return;
        // the same words: Android starts nothing unless the selection changes
        tgx101BarActionUntil = Math.max(tgx101BarActionUntil, android.os.SystemClock.uptimeMillis() + 600);
        android.text.Selection.setSelection(getText(), end);
      }
      android.os.Bundle words = new android.os.Bundle();
      words.putInt(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, start);
      words.putInt(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, end);
      if (performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SET_SELECTION, words) && getSelectionStart() == start && getSelectionEnd() == end) return;
    }
    setSelection(start, end);
  }

  // the mode ended and the words stayed selected with the bar over them: the handles come back too
  private long tgx101HandlesBackAt;
  private final Runnable tgx101HandlesBack = this::tgx101BringHandlesBack;

  private void tgx101BringHandlesBack () {
    if (currentActionMode != null || !hasSelection() || !isFocused() || !hasWindowFocus() || tgx101LinkOpen || tgx101InTouch) return;
    if (tgx101SelectionBar == null || !tgx101SelectionBar.isShowing()) return;
    long now = android.os.SystemClock.uptimeMillis();
    if (now - tgx101HandlesBackAt < 1000) return; // whatever ends it again and again wins
    tgx101HandlesBackAt = now;
    org.thunderdog.challegram.Tgx101Diag.mark("input selection: handles brought back");
    tgx101SelectWithHandles(Math.min(getSelectionStart(), getSelectionEnd()), Math.max(getSelectionStart(), getSelectionEnd()));
  }

  /** diagnostics builds: what in the system has done it */
  private static String tgx101By () {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG) return "";
    StringBuilder by = new StringBuilder(" by");
    StackTraceElement[] stack = new Throwable().getStackTrace();
    for (int i = 3; i < Math.min(stack.length, 15); i++) by.append(' ').append(stack[i].getClassName().substring(stack[i].getClassName().lastIndexOf('.') + 1)).append('.').append(stack[i].getMethodName());
    return by.toString();
  }

  private void tgx101RestoreAway () {
    int length = length();
    if (tgx101AwayStart == -1 || hasSelection() || tgx101AwayEnd > length || !isFocused() || !tgx101JustBack()) return;
    if (!android.text.TextUtils.equals(tgx101AwayText, getText())) return;
    tgx101SelectWithHandles(tgx101AwayStart, tgx101AwayEnd);
    org.thunderdog.challegram.Tgx101Diag.mark("input selection restored after another window");
    if (tgx101SelectionBar != null) tgx101SelectionBar.reposition();
  }

  @Override
  public void onWindowFocusChanged (boolean hasWindowFocus) {
    super.onWindowFocusChanged(hasWindowFocus);
    if (tgx101SelectionBar == null || tgx101LinkOpen) return;
    if (!hasWindowFocus) {
      if (!tgx101SelectionBar.isShowing() || !hasSelection()) {
        if (!tgx101JustBack()) tgx101AwayStart = -1; // of another time
        return;
      }
      removeCallbacks(tgx101AwayOver);
      tgx101AwayText = getText().toString();
      tgx101AwayStart = Math.min(getSelectionStart(), getSelectionEnd());
      tgx101AwayEnd = Math.max(getSelectionStart(), getSelectionEnd());
      tgx101SelectionBar.setAway(true);
    } else if (tgx101AwayStart != -1) {
      tgx101BackAt = android.os.SystemClock.uptimeMillis();
      tgx101BarActionUntil = tgx101BackAt + TGX101_BACK_MS;
      tgx101RestoreAway();
      tgx101SelectionBar.setAway(false);
      removeCallbacks(tgx101AwayOver);
      postDelayed(tgx101AwayOver, TGX101_BACK_MS);
    }
  }

  /** TGx101: a message's menu or the chat's search comes over the field: the selection with its bar and handles, windows of their own, would hang over it */
  public void tgx101EndSelection () {
    if (!hasSelection()) return;
    tgx101AwayStart = -1;
    android.text.Selection.setSelection(getText(), Math.max(getSelectionStart(), getSelectionEnd()));
    tgx101DismissSelectionBar();
  }

  /** the formatting panel in the keyboard's place works on the selected words without the bar */
  private boolean tgx101KeepsBareSelection () {
    return inputListener instanceof org.thunderdog.challegram.ui.MessagesController && ((org.thunderdog.challegram.ui.MessagesController) inputListener).tgx101FormattingPanelShown();
  }

  /** TGx101: words left selected without the bar and the handles */
  public void tgx101EndBareSelection () {
    if (hasSelection() && !tgx101LinkOpen && currentActionMode == null && (tgx101SelectionBar == null || !tgx101SelectionBar.isShowing())) tgx101EndSelection();
  }

  /** TGx101: the chat is closing — the selection bar (its own window) goes at once */
  public void tgx101DismissSelectionBar () {
    if (tgx101SelectionBar != null) {
      tgx101SelectionBar.dismiss();
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    tgx101DismissSelectionBar();
    if (quoteHint != null) {
      quoteHint.hideNow();
    }
  }

  @Override
  protected void onFocusChanged (boolean focused, int direction, @androidx.annotation.Nullable android.graphics.Rect previouslyFocusedRect) {
    super.onFocusChanged(focused, direction, previouslyFocusedRect);
    if (!focused) {
      isQuoteTutorialArmed = false;
    }
    if (!focused && !tgx101LinkOpen && tgx101SelectionBar != null && currentActionMode == null) {
      tgx101SelectionBar.dismiss();
    }
  }

  /** TGx101: applies a style, or takes it back when the whole selection already has it */
  public void tgx101ToggleSpan (@IdRes int id) {
    int start = getSelectionStart(), end = getSelectionEnd();
    if (start < 0 || end <= start) return;
    if (id == R.id.btn_codeInline) {
      setCode(start, end, tgx101HasStyle(id) ? CODE_NONE : CODE_INLINE);
      return;
    }
    if (id == R.id.btn_codeBlock) { // a block at once, its language is guessed; a tap on the block's name changes it
      final String language = CodeLanguageDetector.detect(TextUtils.substring(getText(), start, end));
      replaceCode(start, end, tgx101HasStyle(id) ? null : codeBlockType(language != null ? language : ""));
      return;
    }
    if (id == R.id.btn_codeHighlighted) {
      final String detected = CodeLanguageDetector.detect(TextUtils.substring(getText(), start, end));
      showCodeLanguages(detected != null ? detected : "", detected, chosen -> replaceCode(start, end, codeBlockType(chosen)));
      return;
    }
    TdApi.TextEntityType type = org.thunderdog.challegram.ui.Tgx101TextEditor.typeOf(id);
    // (user 2026-12-15 «повторное нажатие не возвращает его в обычное состояние»): a style found anywhere in the selection
    // (its button lit) is taken off the selected words; the others keep theirs. A quote is checked as any quote (the field
    // makes collapsible ones, the old check wanted the plain kind and never matched), monospace as any code
    if (type != null && tgx101HasStyle(id)) {
      removeSpan(type);
      int length = length();
      setSelection(Math.min(start, length), Math.min(end, length));
    } else {
      setSpan(id);
    }
  }

  /** TGx101: the style of this format button is somewhere in the selection — its button is lit */
  public boolean tgx101HasStyle (@IdRes int id) {
    int start = getSelectionStart(), end = getSelectionEnd();
    if (start < 0 || end <= start) return false;
    Editable editable = getText();
    if (editable == null) return false;
    if (id == R.id.btn_codeInline) return getCodeKind(start, end) == CODE_INLINE;
    if (id == R.id.btn_codeBlock) return CodeBlockSpan.findIntersecting(editable, codeBlocks, start, end) != null; // a part of a block too
    if (id == R.id.btn_codeHighlighted) return false; // it opens the languages
    if (id == R.id.btn_link) {
      URLSpan[] links = editable.getSpans(start, end, URLSpan.class);
      if (links != null) for (URLSpan link : links) {
        if (editable.getSpanStart(link) < end && editable.getSpanEnd(link) > start) return true;
      }
      return false;
    }
    TdApi.TextEntityType type = org.thunderdog.challegram.ui.Tgx101TextEditor.typeOf(id);
    if (type == null) return false;
    Object[] spans = editable.getSpans(start, end, Object.class);
    if (spans == null) return false;
    for (Object span : spans) {
      if (span instanceof NoCopySpan || span instanceof EmojiSpan || isComposingSpan(editable, span) || !TD.canConvertToEntityType(span)) continue;
      if (editable.getSpanStart(span) >= end || editable.getSpanEnd(span) <= start) continue; // only touches the selection
      TdApi.TextEntityType[] types = TD.toEntityType(span);
      if (types == null) continue;
      for (TdApi.TextEntityType t : types) {
        if (t.getConstructor() == type.getConstructor() ||
          (Td.isMonospaceTextOrBlock(t) && Td.isMonospaceTextOrBlock(type)) ||
          (TextEntityMessage.isQuote(t) && TextEntityMessage.isQuote(type))) {
          return true;
        }
      }
    }
    return false;
  }

  public boolean setSpan (@IdRes int id) {
    TextSelection selection = getTextSelection();
    if (selection == null || selection.isEmpty()) {
      return false;
    }
    TdApi.TextEntityType type;
    if (id == R.id.btn_plain) {
      clearSpans(selection.start, selection.end);
      return true;
    } else if (id == R.id.btn_quote) {
      type = Config.INPUT_QUOTE_COLLAPSED_BY_DEFAULT ?
        new TdApi.TextEntityTypeExpandableBlockQuote() :
        new TdApi.TextEntityTypeBlockQuote();
    } else if (id == R.id.btn_bold) {
      type = new TdApi.TextEntityTypeBold();
    } else if (id == R.id.btn_italic) {
      type = new TdApi.TextEntityTypeItalic();
    } else if (id == R.id.btn_spoiler) {
      type = new TdApi.TextEntityTypeSpoiler();
    } else if (id == R.id.btn_strikethrough) {
      type = new TdApi.TextEntityTypeStrikethrough();
    } else if (id == R.id.btn_underline) {
      type = new TdApi.TextEntityTypeUnderline();
    } else if (id == R.id.btn_monospace) {
      showCodeOptions(selection.start, selection.end);
      return true;
    } else if (id == R.id.btn_codeInline || id == R.id.btn_codeBlock) {
      tgx101ToggleSpan(id);
      return true;
    } else if (id == R.id.btn_link) {
      URLSpan[] existingSpans = getText().getSpans(selection.start, selection.end, URLSpan.class);
      URLSpan existingSpan = existingSpans != null && existingSpans.length > 0 ? existingSpans[0] : null;
      createTextUrl(existingSpan, selection.start, selection.end);
      return true;
    } else {
      return false;
    }
    setSpan(selection.start, selection.end, type);
    return true;
  }

  public boolean setSpanLink (String link) {
    TextSelection selection = getTextSelection();
    if (selection == null || selection.isEmpty()) {
      return false;
    }

    URLSpan[] existingSpans = getText().getSpans(selection.start, selection.end, URLSpan.class);
    URLSpan existingSpan = existingSpans != null && existingSpans.length > 0 ? existingSpans[0] : null;
    createTextUrl(existingSpan, link, selection.start, selection.end);

    return true;
  }

  public void removeSpan (TdApi.TextEntityType type) {
    TextSelection selection = getTextSelection();
    if (selection != null && !selection.isEmpty()) {
      clearSpans(selection.start, selection.end, type);
    }
  }

  public boolean canClearTextFormat () {
    TextSelection selection = getTextSelection();
    if (selection != null && !selection.isEmpty()) {
      Editable editable = getText();
      Object[] spans = editable.getSpans(selection.start, selection.end, Object.class);
      if (spans != null) {
        for (Object span : spans) {
          if (span instanceof NoCopySpan || span instanceof EmojiSpan || isComposingSpan(editable, span) || !TD.canConvertToEntityType(span)) {
            continue;
          }
          return true;
        }
      }
    }
    return false;
  }

  private void clearSpans (int start, int end) {
    clearSpans(start, end, null);
  }

  private void clearSpans (int start, int end, @Nullable TdApi.TextEntityType typeForRemove) {
    Editable editable = getText();
    Object[] spans = editable.getSpans(start, end, Object.class);
    boolean updated = false;
    boolean updateQuotes = false;
    if (spans != null) {
      for (Object existingSpan : spans) {
        if (existingSpan instanceof NoCopySpan || existingSpan instanceof EmojiSpan || isComposingSpan(editable, existingSpan) || !TD.canConvertToEntityType(existingSpan)) {
          continue;
        }

        if (typeForRemove != null) {
          boolean needContinue = true;
          TdApi.TextEntityType[] textEntityTypes = TD.toEntityType(existingSpan);
          if (textEntityTypes != null) {
            for (TdApi.TextEntityType textEntityType : textEntityTypes) {
              // Removing monospace removes blocks of code too
              if (textEntityType.getConstructor() == typeForRemove.getConstructor() ||
                (Td.isMonospaceTextOrBlock(textEntityType) &&
                  Td.isMonospaceTextOrBlock(typeForRemove)) ||
                (TextEntityMessage.isQuote(textEntityType) &&
                  TextEntityMessage.isQuote(typeForRemove))) {
                needContinue = false;
                break;
              }
            }
          }
          if (needContinue) {
            continue;
          }
        }

        int existingSpanStart = editable.getSpanStart(existingSpan);
        int existingSpanEnd = editable.getSpanEnd(existingSpan);
        boolean reused = false;

        EditableHelper.removeSpan(editable, existingSpan);

        final boolean isQuoteSpan = QuoteSpan.isQuoteSpan(existingSpan);
        int keptBeforeEnd = start;
        int keptAfterStart = end;
        if (CodeBlockSpan.isBlockSpan(existingSpan)) {
          // A block of code keeps whole lines, without the line breaks between them and the rest
          keptBeforeEnd = TextUtils.lastIndexOf(editable, '\n', start - 1);
          final int lineEnd = TextUtils.indexOf(editable, '\n', Math.max(end - 1, start));
          keptAfterStart = lineEnd != -1 ? lineEnd + 1 : editable.length();
        }
        boolean keepSpanBeforeStart = !isQuoteSpan && keptBeforeEnd > existingSpanStart;
        boolean keepSpanAfterEnd = !isQuoteSpan && existingSpanEnd > keptAfterStart;

        final int flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
        if (keepSpanBeforeStart && keepSpanAfterEnd) {
          editable.setSpan(TD.cloneSpan(existingSpan), existingSpanStart, keptBeforeEnd, flags);
          editable.setSpan(TD.cloneSpan(existingSpan), keptAfterStart, existingSpanEnd, flags);
        } else if (keepSpanBeforeStart) {
          editable.setSpan(existingSpan, existingSpanStart, keptBeforeEnd, flags);
          reused = true;
        } else if (keepSpanAfterEnd) {
          editable.setSpan(existingSpan, keptAfterStart, existingSpanEnd, flags);
          reused = true;
        }

        if (existingSpan instanceof Destroyable && !reused) {
          ((Destroyable) existingSpan).performDestroy();
        }
        updated = true;
        updateQuotes |= isQuoteSpan;
      }
    }
    setSelection(start, end);
    if (updated) {
      updateCodeBlocks(true);
      if (updateQuotes) {
        invalidateQuotes(true);
      } else if (!quoteBlocks.isEmpty()) {
        // Other styles may wrap the lines of quotes otherwise
        rebuildQuoteBlocks();
      }
      inlineContext.forceCheck();
      if (spanChangeListener != null) {
        spanChangeListener.onSpansChanged(this);
      }
    }
  }

  private static boolean isComposingSpan (Spanned spanned, Object span) {
    return BitwiseUtils.hasFlag(spanned.getSpanFlags(span), Spanned.SPAN_COMPOSING);
  }

  private boolean setSpanImpl (int start, int end, TdApi.TextEntityType newType) {
    if (end - start <= 0 || !TD.canConvertToSpan(newType)) {
      return false;
    }
    if (!Td.isPre(newType) && !Td.isPreCode(newType)) {
      // A block of code contains no other entities and is in none
      final CodeBlockSpan block =
        CodeBlockSpan.findIntersecting(getText(), codeBlocks, start, end);
      if (block != null) {
        final int blockStart = getText().getSpanStart(block.entitySpan);
        final int blockEnd = getText().getSpanEnd(block.entitySpan);
        final boolean changed = setSpanImpl(start, blockStart, newType);
        return setSpanImpl(blockEnd, end, newType) || changed;
      }
    }
    final boolean isQuoteSpan = TextEntityMessage.isQuote(newType);
    Object newSpan = TD.toSpan(newType);
    Editable editable = getText();
    Object[] existingSpansArray = editable.getSpans(start, end, Object.class);
    List<Object> existingSpans = null;
    if (existingSpansArray != null && existingSpansArray.length > 0) {
      for (Object existingSpan : existingSpansArray) {
        if (existingSpan instanceof NoCopySpan || isComposingSpan(editable, existingSpan) || !TD.canConvertToEntityType(existingSpan)) {
          continue;
        }
        int existingSpanStart = editable.getSpanStart(existingSpan);
        int existingSpanEnd = editable.getSpanEnd(existingSpan);
        TdApi.TextEntityType[] existingTypes = TD.toEntityType(existingSpan);
        if (existingTypes == null || existingTypes.length == 0) {
          continue;
        }
        boolean matchingStyleSpans = false;
        if (newSpan instanceof StyleSpan && existingSpan instanceof StyleSpan) {
          StyleSpan existingStyleSpan = (StyleSpan) existingSpan;
          StyleSpan newStyleSpan = (StyleSpan) newSpan;
          if (newStyleSpan.getStyle() == existingStyleSpan.getStyle()) {
            matchingStyleSpans = true;
          }
        }
        boolean haveExactMatch = matchingStyleSpans;
        if (!haveExactMatch) {
          for (TdApi.TextEntityType existingType : existingTypes) {
            final boolean isBothQuotes = isQuoteSpan && TextEntityMessage.isQuote(existingType);
            if (Td.equalsTo(existingType, newType) || isBothQuotes) {
              haveExactMatch = true;
              break;
            }
          }
        }
        if (haveExactMatch) {
          if (existingTypes.length == 1 || matchingStyleSpans) {
            if (start < existingSpanStart || end > existingSpanEnd) {
              // Medium path: extend existing span indexes if needed
              EditableHelper.removeSpan(editable, existingSpan);
              editable.setSpan(
                existingSpan,
                Math.min(start, existingSpanStart),
                Math.max(end, existingSpanEnd),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
              );
              if (isQuoteSpan) {
                QuoteSpan.normalizeQuotes(editable);
                invalidateQuotes(true);
                resetFontMetricsCache();
              }
              return true;
            }
            // Easy path: do nothing, because entire selection already has the same entity
            return false;
          }
          if (start >= existingSpanStart && end <= existingSpanEnd) {
            // Easy path: do nothing, because entire selection already has the same entity
            return false;
          }
          // Medium path: apply entity only to areas that do not have the exactly matching entity
          boolean changed;
          changed = setSpanImpl(start, existingSpanStart, newType);
          changed = setSpanImpl(existingSpanEnd, end, newType) || changed;
          return changed;
        }
        if (existingSpans == null) {
          existingSpans = new ArrayList<>(existingSpansArray.length);
        }
        existingSpans.add(existingSpan);
      }
    }
    if (existingSpans == null || existingSpans.isEmpty()) {
      // Easy path: just set new span at start .. end
      editable.setSpan(newSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      if (isQuoteSpan) {
        QuoteSpan.normalizeQuotes(editable);
        invalidateQuotes(true);
        resetFontMetricsCache();
      }
      return true;
    }
    boolean canBeNested = Td.canBeNested(newType);
    for (Object existingSpan : existingSpans) {
      int existingSpanStart = editable.getSpanStart(existingSpan);
      int existingSpanEnd = editable.getSpanEnd(existingSpan);
      TdApi.TextEntityType[] existingTypes = TD.toEntityType(existingSpan);
      if (existingTypes == null || existingTypes.length == 0) {
        continue; // Unreachable
      }
      if (existingSpan instanceof EmojiSpan) {
        if (!((EmojiSpan) existingSpan).isCustomEmoji()) {
          throw new IllegalStateException(); // Unreachable
        }
        if (!canBeNested || Td.isTextUrl(newType)) {
          editable.removeSpan(existingSpan);
          if (existingSpan instanceof Destroyable) {
            ((Destroyable) existingSpan).performDestroy();
          }
          parseEmoji(editable, existingSpanStart, existingSpanEnd);
        }
        continue;
      }
      if (QuoteSpan.isQuoteSpan(existingSpan)) {
        continue;
      }
      boolean moveExistingEntity = !canBeNested;
      for (TdApi.TextEntityType existingType : existingTypes) {
        if (!Td.canBeNested(existingType) || (Td.isTextUrl(existingType) && Td.isTextUrl(newType))) {
          moveExistingEntity = true;
        }
      }
      if (moveExistingEntity) {
        if (existingSpanStart < start && existingSpanEnd > end) {
          // Existing entity range covers start .. end fully, so we need it on both edges
          editable.removeSpan(existingSpan);
          editable.setSpan(existingSpan, existingSpanStart, start, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          editable.setSpan(TD.cloneSpan(existingSpan), end, existingSpanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (existingSpanStart < start) {
          // Existing entity starts before start, so we update its position to existingSpanStart .. start
          editable.removeSpan(existingSpan);
          editable.setSpan(existingSpan, existingSpanStart, start, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (existingSpanEnd > end) {
          // Existing entity ends after ens, so we update its position to end .. existingSpanEnd
          editable.removeSpan(existingSpan);
          editable.setSpan(existingSpan, end, existingSpanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else {
          // Existing entity is fully inside start .. end, so we have to remove it
          editable.removeSpan(existingSpan);
          if (existingSpan instanceof Destroyable) {
            ((Destroyable) existingSpan).performDestroy();
          }
        }
      } else if (existingSpan instanceof StyleSpan) {
        // Simplify work for getOutputText() if StyleSpan is located at the edges
        if (existingSpanStart < start && existingSpanEnd < end) {
          editable.removeSpan(existingSpan);
          editable.setSpan(TD.cloneSpan(existingSpan), existingSpanStart, start, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          editable.setSpan(existingSpan, start, existingSpanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (existingSpanEnd > end && existingSpanStart > start) {
          editable.removeSpan(existingSpan);
          editable.setSpan(existingSpan, existingSpanStart, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
          editable.setSpan(TD.cloneSpan(existingSpan), end, existingSpanEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
      }
    }
    editable.setSpan(newSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    if (isQuoteSpan) {
      QuoteSpan.normalizeQuotes(editable);
      invalidateQuotes(true);
      resetFontMetricsCache();
    }
    return true;
  }

  public int getLength () {
    Editable text = getText();
    return text != null ? text.length() : 0;
  }

  private void setSpan (int start, int end, TdApi.TextEntityType newType) {
    if (!TD.canConvertToSpan(newType)) {
      return;
    }
    final int oldLength = getLength();
    isQuoteTutorialArmed = true;
    boolean spansChanged = setSpanImpl(start, end, newType);
    boolean lengthChanged = oldLength != getLength();

    boolean selectionUpdated = false;
    if (lengthChanged && TextEntityMessage.isQuote(newType)) {
      final Editable text = getText();
      if (text != null) {
        final Object[] spans = text.getSpans(start, end, QuoteSpan.class);
        if (spans != null && spans.length == 1) {
          int newStart = text.getSpanStart(spans[0]);
          int newEnd = text.getSpanEnd(spans[0]);
          setSelection(newStart, newEnd);
          selectionUpdated = true;
        }
      }
    }

    if (!selectionUpdated) {
      setSelection(start, end);
    }

    if (spansChanged) {
      updateCodeBlocks(true);
      // A new quote updates them itself
      if (!TextEntityMessage.isQuote(newType) && !quoteBlocks.isEmpty()) {
        rebuildQuoteBlocks();
      }
      inlineContext.forceCheck();
      if (spanChangeListener != null) {
        spanChangeListener.onSpansChanged(this);
      }
    }
  }

  private SpanChangeListener spanChangeListener;

  public void setSpanChangeListener (SpanChangeListener listener) {
    this.spanChangeListener = listener;
  }

  public interface SpanChangeListener {
    void onSpansChanged (InputView view);
  }

  public void createTextUrl (URLSpan existingSpan, int start, int end) {
    if (start < 0 || end < 0 || start > getText().length() || end > getText().length()) {
      return;
    }
    ViewController<?> c = controller;
    if (c == null && inputListener instanceof ViewController<?>) {
      c = (ViewController<?>) inputListener;
    }
    if (c != null) {
      String existingUrl = existingSpan != null ? existingSpan.getURL() : null;
      c.openInputAlert(Lang.getString(R.string.CreateLink), Lang.getString(R.string.URL), R.string.CreateLinkDone, R.string.CreateLinkCancel, existingUrl, (inputView, result) -> {
        if (StringUtils.isEmpty(result)) {
          if (existingSpan != null) {
            getText().removeSpan(existingSpan);
            inlineContext.forceCheck();
          }
          return true;
        } else if (Strings.isValidLink(result)) {
          clearSpans(start, end, new TdApi.TextEntityTypeTextUrl(result)); // todo: remove after fix setSpanImpl
          setSpan(start, end, new TdApi.TextEntityTypeTextUrl(result));
          if (!tgx101KeepsBareSelection()) post(this::tgx101EndBareSelection); // the link's window is over the menu's end: the words were lit again
          return true;
        } else {
          return false;
        }
      }, false);
    }
  }

  private ViewController<?> tgx101FallbackController;

  /** TGx101: the message text window uses this input without a chat controller; links still need one. */
  public void setTgx101FallbackController (ViewController<?> c) {
    this.tgx101FallbackController = c;
  }

  public void createTextUrl (URLSpan existingSpan, String result, int start, int end) {
    if (start < 0 || end < 0 || start > getText().length() || end > getText().length()) {
      return;
    }
    ViewController<?> c = controller;
    if (c == null && inputListener instanceof ViewController<?>) {
      c = (ViewController<?>) inputListener;
    }
    if (c == null) {
      c = tgx101FallbackController;
    }
    if (c != null) {
      if (StringUtils.isEmpty(result)) {
        if (existingSpan != null) {
          getText().removeSpan(existingSpan);
          inlineContext.forceCheck();
        }
      } else if (Strings.isValidLink(result)) {
        clearSpans(start, end, new TdApi.TextEntityTypeTextUrl(result)); // todo: remove after fix setSpanImpl
        setSpan(start, end, new TdApi.TextEntityTypeTextUrl(result));
      }
    }
  }

  public void restartTextChange () {
    CharSequence cs = getText();
    String str = cs.toString();
    TextSelection selection = getTextSelection();
    inlineContext.onTextChanged(cs, str, selection != null && selection.isEmpty() ? selection.start : -1);
  }

  private int tgx101LastSelStart = -1, tgx101LastSelEnd = -1;

  // TGx101 (user 2026-10-06): the media caption keeps the stock editor (the formatting panel in place of the emoji
  // button when text is selected); our selection bar / safety tap are for the chat input only
  private boolean tgx101StockEditor;

  public void setTgx101StockEditor (boolean stock) {
    this.tgx101StockEditor = stock;
  }

  private boolean tgx101UseOwnEditor () {
    return !tgx101StockEditor && org.thunderdog.challegram.unsorted.Settings.instance().useTgx101TextEditor();
  }

  /** Returns true when the event is swallowed by the safety tap */
  /** TGx101 diagnostics (user's video 2026-10-13 11:53: the cursor handle and «Select / Select all» show up by themselves
   *  while switching emoji ↔ keyboard): who opened the system text menu */
  private void tgx101LogActionMode (String kind) {
    StackTraceElement[] st = new Throwable().getStackTrace();
    StringBuilder b = new StringBuilder("input: system " + kind + " menu shown (focus " + hasFocus() + ", window focus " + hasWindowFocus() + ", sel " + getSelectionStart() + "-" + getSelectionEnd() + ", last touch " + (android.os.SystemClock.uptimeMillis() - tgx101LastTouchAt) + " ms ago) by");
    for (int i = 2; i < Math.min(st.length, 14); i++) b.append(' ').append(st[i].getClassName().replaceAll(".*\\.", "")).append('.').append(st[i].getMethodName()).append(':').append(st[i].getLineNumber());
    org.thunderdog.challegram.Tgx101Diag.mark(b.toString());
  }

  private long tgx101LastTouchAt;

  @Override
  protected void onSizeChanged (int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    if (w != oldw && oldw > 0) { // TGx101 diagnostics (video 11:53: «Баб / ба» — the field narrow for a moment)
      org.thunderdog.challegram.Tgx101Diag.mark("input: width " + oldw + " → " + w + " (height " + h + ", padding " + getPaddingLeft() + "/" + getPaddingRight() + ")");
    }
  }

  // TGx101 (user's log 2026-10-13 12:17:30 «фантомные появления ручек и системных выбрать, скопировать»): a tap on the
  // field while the keyboard is away (emoji panel open) only brings the keyboard back — Android took it for a tap on the
  // cursor and showed its handle with «Select / Select all». Like the official app: that tap shows neither
  private long tgx101NoCursorMenuUntil;

  private boolean tgx101ImeVisible () {
    androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat.getRootWindowInsets(this);
    return insets != null && insets.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime());
  }

  private void tgx101HideInsertionHandle () {
    // turning the cursor off and on hides the insertion handle (and its menu) without touching focus or the keyboard
    if (tgx101CursorRests || tgx101CursorQuiet) return; // it is off already
    setCursorVisible(false);
    setCursorVisible(true);
  }

  // TGx101 (user 2026-12-27 «Курсор можем убрать… Попробуем без него»): with no keyboard on screen the blinking cursor made
  // the whole window draw twice a second for as long as the chat was open. It rests until the field is touched or the
  // keyboard comes; a hardware keyboard needs no other sign, so with one it never rests
  private boolean tgx101CursorRests, tgx101CursorQuiet;

  public void tgx101SetCursorRests (boolean rests) {
    if (rests) {
      android.content.res.Configuration config = getResources().getConfiguration();
      rests = config.keyboard == android.content.res.Configuration.KEYBOARD_NOKEYS || config.hardKeyboardHidden != android.content.res.Configuration.HARDKEYBOARDHIDDEN_NO;
    }
    if (tgx101CursorRests != rests) {
      tgx101CursorRests = rests;
      setCursorVisible(!tgx101CursorRests && !tgx101CursorQuiet);
    }
  }

  /** no cursor and no handle while the text of a message is being selected */
  public void tgx101SetCursorQuiet (boolean quiet) {
    if (tgx101CursorQuiet != quiet) {
      tgx101CursorQuiet = quiet;
      setCursorVisible(!tgx101CursorRests && !tgx101CursorQuiet);
    }
  }

  // TGx101 (user's video 2026-10-13 12:33, 7,2 s «ручки прыгают по чату»): switching emoji ↔ keyboard, the layout under the
  // field changes for a frame or two while the field itself stays where it is (the panel is as tall as the keyboard) —
  // the cursor handle and its menu read that frame's position and flashed over the chat, a keyboard height higher. For the
  // switch the field reports the place it really has on screen
  private final int[] tgx101FrozenLocation = new int[2];
  private long tgx101FrozenUntil;

  private final android.graphics.Rect tgx101FrozenVisible = new android.graphics.Rect();
  private final android.graphics.Point tgx101FrozenOffset = new android.graphics.Point();
  private boolean tgx101FrozenVisibleOk;

  public void tgx101FreezeLocation (long durationMs) {
    if (!androidx.core.view.ViewCompat.isAttachedToWindow(this)) return;
    super.getLocationInWindow(tgx101FrozenLocation);
    tgx101FrozenVisibleOk = super.getGlobalVisibleRect(tgx101FrozenVisible, tgx101FrozenOffset);
    tgx101FrozenUntil = android.os.SystemClock.uptimeMillis() + durationMs;
  }

  // (user's video 2026-10-13 13:02: the «Paste / Select» menu still vanished for one frame as the keyboard came back —
  // for that frame the field seemed partly off screen, so the system hid the menu as «out of bounds»)
  @Override
  public boolean getGlobalVisibleRect (android.graphics.Rect r, android.graphics.Point globalOffset) {
    if (android.os.SystemClock.uptimeMillis() < tgx101FrozenUntil) {
      r.set(tgx101FrozenVisible);
      if (globalOffset != null) globalOffset.set(tgx101FrozenOffset.x, tgx101FrozenOffset.y);
      return tgx101FrozenVisibleOk;
    }
    return super.getGlobalVisibleRect(r, globalOffset);
  }

  @Override
  public void getLocationInWindow (int[] outLocation) {
    if (android.os.SystemClock.uptimeMillis() < tgx101FrozenUntil) {
      outLocation[0] = tgx101FrozenLocation[0];
      outLocation[1] = tgx101FrozenLocation[1];
      return;
    }
    super.getLocationInWindow(outLocation);
  }

  // (user 2026-12-27 «логику выделения нужно делать как в эталоне»; the log: with a word selected the first tap of a double tap
  // never reached Android — it was taken here since 2026-10-05, a tap near the selection kept it — so the second word was
  // selected only from the second try): the taps are Android's own, with a selection as well
  private void tgx101WatchTouch (MotionEvent e) {
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
      tgx101SetCursorRests(false); // before the system sees the touch: with no cursor a long press has no «Paste»
    }
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN && !tgx101ImeVisible() && !hasSelection()) {
      tgx101NoCursorMenuUntil = android.os.SystemClock.uptimeMillis() + 700;
    }
    if (e.getActionMasked() == MotionEvent.ACTION_UP && android.os.SystemClock.uptimeMillis() < tgx101NoCursorMenuUntil) {
      post(this::tgx101HideInsertionHandle);
    }
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN || e.getActionMasked() == MotionEvent.ACTION_UP) {
      tgx101LastTouchAt = android.os.SystemClock.uptimeMillis();
      if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("input: touch " + (e.getActionMasked() == MotionEvent.ACTION_DOWN ? "down" : "up") + " at " + Math.round(e.getX()) + "," + Math.round(e.getY()) + " (field " + getWidth() + "x" + getHeight() + ")");
    }
  }

  @Override
  protected void onSelectionChanged (int selStart, int selEnd) {
    super.onSelectionChanged(selStart, selEnd);
    if (selStart == selEnd && tgx101SelectionBar != null && currentActionMode == null && !tgx101LinkOpen && android.os.SystemClock.uptimeMillis() > tgx101BarActionUntil) {
      tgx101SelectionBar.dismissSmoothly(); // the kept bar goes with the selection
    } else if (selStart != selEnd && tgx101SelectionBar != null) {
      tgx101SelectionBar.tgx101RefreshActive(); // the buttons of the styles in the new selection lit
    }
    if (selStart == selEnd && tgx101SelectionMode != null) {
      removeCallbacks(tgx101EndEmptySelectionMode);
      post(tgx101EndEmptySelectionMode); // after whatever changes the text has put the selection back
    }
    if (selStart == selEnd && tgx101AwayStart != -1 && !tgx101InTouch && hasWindowFocus() && tgx101JustBack()) post(this::tgx101RestoreAway);
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && selStart != selEnd && !tgx101InTouch && (selStart != tgx101LastSelStart || selEnd != tgx101LastSelEnd)) {
      StringBuilder by = new StringBuilder();
      StackTraceElement[] stack = new Throwable().getStackTrace();
      for (int i = 1; i < Math.min(stack.length, 14); i++) by.append(' ').append(stack[i].getClassName().substring(stack[i].getClassName().lastIndexOf('.') + 1)).append('.').append(stack[i].getMethodName());
      org.thunderdog.challegram.Tgx101Diag.mark("input selection " + tgx101LastSelStart + "-" + tgx101LastSelEnd + " → " + selStart + "-" + selEnd + " by" + by);
    }
    // TGx101 diagnostics: a selection that collapses to a cursor while handles are dragged (positions only)
    if (tgx101LastSelStart != tgx101LastSelEnd && selStart == selEnd && tgx101LastSelStart >= 0) {
      org.thunderdog.challegram.Tgx101Diag.mark("input selection collapsed " + tgx101LastSelStart + "-" + tgx101LastSelEnd + " → " + selStart + " (len " + length() + ", lines " + getLineCount() + ")");
    }
    if (selStart == selEnd) {
      tgx101LastCursorAt = android.os.SystemClock.uptimeMillis();
      tgx101LastLength = length();
    }
    // TGx101 diagnostics (user 2026-10-07: the cursor handle jumps to the end): every cursor move with its line
    if (selStart == selEnd && tgx101LastSelStart == tgx101LastSelEnd && selStart != tgx101LastSelStart && getLayout() != null) {
      android.text.Layout l = getLayout();
      int line = l.getLineForOffset(Math.min(selStart, length()));
      org.thunderdog.challegram.Tgx101Diag.mark("input cursor " + tgx101LastSelStart + " → " + selStart + " (line " + (line + 1) + "/" + getLineCount() + ", len " + length() + ", line ends at " + l.getLineEnd(line) + ", scroll " + getScrollY() + ", pad " + getExtendedPaddingTop() + ")");
    }
    tgx101LastSelStart = selStart;
    tgx101LastSelEnd = selEnd;
    if (tgx101SelectionBar != null && tgx101SelectionBar.isShowing()) {
      tgx101SelectionBar.onSelectionChanging(); // hidden while a handle is dragged (the magnifier), back above the selection after
    }
    if (selectionChangeListener != null) {
      selectionChangeListener.onInputSelectionChanged(this, selStart, selEnd);
    }
    if (inlineContext != null) {
      inlineContext.onCursorPositionChanged(selStart == selEnd ? selStart : -1);
    }
    boolean newHasSelection = selStart != selEnd;
    if (hasSelection != newHasSelection) {
      hasSelection = newHasSelection;
      if (selectionChangeListener != null) {
        selectionChangeListener.onInputSelectionExistChanged(this, hasSelection);
      }
    }
  }

  public void setSelectionChangeListener (SelectionChangeListener selectionChangeListener) {
    this.selectionChangeListener = selectionChangeListener;
  }

  public void setActionModeVisibility (boolean actionModeVisibility) {
    // TGx101 (user's video 2026-10-13 12:40 «мигание системных»): every emoji ↔ keyboard switch rebuilt the open
    // «Paste / Select» menu — it vanished for a few frames and came back. Only a real change rebuilds it
    if (this.actionModeVisibility == actionModeVisibility) {
      return;
    }
    this.actionModeVisibility = actionModeVisibility;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      setShowSoftInputOnFocus(actionModeVisibility);
    }

    if (currentActionMode != null) {
      currentActionMode.invalidate();
    }
  }

  public void hideSelectionCursors () {
    TextSelection selection = getTextSelection();
    if (selection == null || selection.isEmpty()) return;
    final int start = selection.start;
    final int end = selection.end;

    clearFocus();
    requestFocus();
    setSelection(start, end);
  }

  public boolean canFormatText () {
    TextSelection selection = getTextSelection();
    return selection != null && !selection.isEmpty() && selection.end <= getText().length();
  }

  private boolean allowsAnyGravity;
  private void setAllowsAnyGravity (boolean allows) {
    if (this.allowsAnyGravity != allows) {
      this.allowsAnyGravity = allows;
      setGravity(allows ? Gravity.TOP : Lang.gravity() | Gravity.TOP);
    }
  }

  private void processTextChange (CharSequence s, boolean byUserAction) {
    String str = s.toString();

    if (byUserAction && blockedText == null) {
      setTextChangedSinceChatOpened(true);
    }
    if (byUserAction) {
      isQuoteTutorialArmed = true;
    }

    TextSelection selection = getTextSelection();
    if (controller != null) {
      inlineContext.onTextChanged(s, str, selection != null && selection.isEmpty() ? selection.start : -1);
      controller.onInputTextChange(s, byUserAction);
    } else if (inputListener != null) {
      if (inputListener.canSearchInline(InputView.this)) {
        inlineContext.onTextChanged(s, str, selection != null && selection.isEmpty() ? selection.start : -1);
      }
      inputListener.onInputChanged(InputView.this, str);
    }
    if (!isSettingText && blockedText != null && !blockedText.equals(str)) {
      setInput(blockedText, true, false);
    }

    final boolean hasText = s.length() > 0;
    setAllowsAnyGravity(hasText);
    showPlaceholder.setValue(!hasText, !hasText && needAnimateChanges());
  }

  @Override
  public void checkRtl () {
    if (!allowsAnyGravity) {
      setGravity(Lang.gravity() | Gravity.TOP);
    }
  }

  // ETc

  private int lastPlaceholderRes;
  private Object[] lastPlaceholderArgs;
  private CharSequence rawPlaceholder;
  private float rawPlaceholderWidth;
  private int lastPlaceholderAvailWidth;

  public void setInputPlaceholder (@StringRes int resId, Object... args) {
    String placeholder = Lang.getString(resId, args);
    this.lastPlaceholderRes = resId;
    this.lastPlaceholderArgs = args;
    if (StringUtils.equalsOrBothEmpty(placeholder, this.rawPlaceholder)) {
      return;
    }
    this.rawPlaceholder = placeholder;
    setInputPlaceholder(placeholder, null, 0);
    /*if (controller == null) {
      // setHint(placeholder);
    } else {
      this.rawPlaceholderWidth = U.measureText(rawPlaceholder, getPaint());
      this.lastPlaceholderAvailWidth = 0;
      checkPlaceholderWidth();
    }*/
  }

  public void setInputPlaceholder (CharSequence placeholder, CharSequence placeholderSubtitle, @DrawableRes int iconId) {
    this.placeholderTitleText = placeholder;
    this.placeholderSubtitleText = placeholderSubtitle;
    this.placeholderIcon = iconId != 0 ? Drawables.get(getResources(), iconId) : null;
    if (controller != null) {
      this.lastPlaceholderAvailWidth = 0;
      checkPlaceholderWidth();
    }
    invalidate();
  }

  private boolean needAnimateChanges () {
    return UI.inUiThread() && boundController.getParentOrSelf().needsTempUpdates() && boundController.getParentOrSelf().isFocused();
  }

  public void checkPlaceholderWidth () {
    if ((lastPlaceholderRes != 0 || !StringUtils.isEmpty(placeholderTitleText) || placeholderIcon != null) && controller != null) {
      int availWidth = Math.max(0, getMeasuredWidth() - controller.getHorizontalInputPadding() - getPaddingLeft() - Screen.dp(placeholderIcon != null ? 20 : 0));
      if (this.lastPlaceholderAvailWidth != availWidth) {
        this.lastPlaceholderAvailWidth = availWidth;

        placeholderTitle = !StringUtils.isEmpty(placeholderTitleText) ? new Text.Builder(tdlib, placeholderTitleText, null, availWidth, Paints.robotoStyleProvider(Screen.px(getTextSize())), TextColorSets.PLACEHOLDER, null)
          .singleLine().clipTextArea().build() : null;

        placeholderSubTitle = !StringUtils.isEmpty(placeholderSubtitleText) ? new Text.Builder(tdlib, placeholderSubtitleText, null, availWidth, Paints.robotoStyleProvider(Screen.px(getTextSize()) / 3f * 2f), TextColorSets.PLACEHOLDER, null)
          .singleLine().clipTextArea().build() : null;

        boolean needAnimateChanges = needAnimateChanges();

        subtitleReplaceAnimator.replace(placeholderSubTitle, needAnimateChanges);

        hasSubPlaceholder.setValue(placeholderSubTitle != null, needAnimateChanges);

        if (rawPlaceholderWidth <= availWidth) {
          //setHint(rawPlaceholder);
        } else {
          //setHint(TextUtils.ellipsize(rawPlaceholder, getPaint(), availWidth, TextUtils.TruncateAt.END));
        }
      }
    }
  }

  private boolean needSendByEnter () {
    return Settings.instance().needSendByEnter() && !isSettingText && controller != null && controller.inSimpleSendMode();
  }

  private void sendByEnter () {
    if (controller != null && needSendByEnter()) {
      controller.pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> controller.sendText(true, sendOptions));
    }
  }

  public void setInputListener (InputListener inputListener) {
    this.inputListener = inputListener;
  }

  public Paint getPlaceholderPaint () {
    return paint;
  }

  // Inline results

  public InlineSearchContext getInlineSearchContext () {
    return inlineContext;
  }

  @Override
  public long provideInlineSearchChatId () {
    return controller != null ? controller.getChatId() : inputListener != null && inputListener.canSearchInline(this) ? inputListener.provideInlineSearchChatId(this) : 0;
  }

  private boolean isCaptionEditing () {
    return controller == null || controller.isEditingCaption();
  }

  @Override
  public boolean enableLinkPreview () {
    return !isCaptionEditing() && tdlib.canAddWebPagePreviews(controller.getChat());
  }

  @Override
  public void showLinkPreview (@Nullable FoundUrls foundUrls) {
    if (controller != null) {
      controller.showLinkPreview(foundUrls);
    }
  }

  @Override
  public boolean needsInlineBots () {
    return !isCaptionEditing() && tdlib.canSendMessage(controller.getChat(), RightId.SEND_OTHER_MESSAGES) && !controller.hasAttachedFiles();
  }

  @Override
  public TdApi.Chat provideInlineSearchChat () {
    if (controller != null) {
      return controller.getChat();
    } else if (inputListener != null && inputListener.canSearchInline(this)) {
      return inputListener.provideInlineSearchChat(this);
    }
    return null;
  }

  @Override
  public long provideInlineSearchChatUserId () {
    return controller != null ? controller.getChatUserId() : inputListener != null && inputListener.canSearchInline(this) ? inputListener.provideInlineSearchChatUserId(this) : 0;
  }

  @Override
  public void showInlinePlaceholder (@NonNull String username, @NonNull String placeholder) {
    setSuffix(username.isEmpty() ? username : "@" + username + " ", placeholder);
  }

  @Override
  public void updateInlineMode (boolean isInInlineMode, boolean isInProgress) {
    if (controller != null) {
      controller.getSendButton().setInInlineMode(isInInlineMode, isInProgress);
    }
  }

  @Override
  public void showInlineStickers (ArrayList<TGStickerObj> stickers, String foundByEmoji, boolean isEmoji, boolean isMore) {
    if (controller != null) {
      if (!isEmoji) {
        controller.showStickerSuggestions(stickers, isMore);
      } else {
        controller.showEmojiSuggestions(stickers, foundByEmoji, isMore);
      }
    }
  }

  @Override
  public void showInlineResults (ArrayList<InlineResult<?>> items, boolean isContent) {
    if (inputListener != null && inputListener.canSearchInline(this)) {
      inputListener.showInlineResults(this, items, isContent);
    } else {
      ((BaseActivity) getContext()).showInlineResults(controller, tdlib, items, isContent, inlineContext);
    }
  }

  @Override
  public void addInlineResults (ArrayList<InlineResult<?>> items) {
    if (inputListener != null && inputListener.canSearchInline(this)) {
      inputListener.addInlineResults(this, items);
    } else {
      ((BaseActivity) getContext()).addInlineResults(controller, items, inlineContext);
    }
  }

  @Override
  public boolean isDisplayingItems () {
    return inputListener == null && ((BaseActivity) getContext()).areInlineResultsVisible();
  }

  @Override
  public void hideInlineResults () {
    if (controller != null) {
      controller.onHideEmojiAndStickerSuggestionsFinally();
    }
    if (inputListener != null && inputListener.canSearchInline(this)) {
      inputListener.showInlineResults(this, null, false);
    } else {
      ((BaseActivity) getContext()).showInlineResults(controller, tdlib, null, false, null);
    }
  }

  public void setIsInEditMessageMode (boolean isInEditMessageMode, String futureText) {
    this.inlineContext.setDisallowInlineResults(isInEditMessageMode, getText().toString().equals(futureText));
  }

  public void resetState () {
    inlineContext.setDisallowInlineResults(false, false);
  }

  public void setCommandListProvider (@Nullable InlineSearchContext.CommandListProvider provider) {
    this.inlineContext.setCommandListProvider(provider);
  }

  // Other

  private @Nullable String blockedText;

  public void setInputBlocked (boolean isBlocked) {
    this.blockedText = isBlocked ? getInput() : null;
  }

  public LocaleChanger setController (MessagesController controller) {
    this.controller = controller;
    return new LocaleChanger(this, new LocaleChanger.CustomCallback() {
      @Override
      public void onLocaleChange (int arg1) {
        if (lastPlaceholderRes != 0) {
          setInputPlaceholder(lastPlaceholderRes, lastPlaceholderArgs);
        }
      }

      @Override
      public int provideCurrentStringResource () {
        return lastPlaceholderRes;
      }
    });
  }

  public void onEmojiSelected (String emoji) {
    TextSelection selection = getTextSelection();
    if (selection == null || !isEnabled())
      return;
    int after = selection.start + emoji.length();
    SpannableString s = new SpannableString(emoji);
    s.setSpan(Emoji.instance().newSpan(emoji, null), 0, s.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
    if (selection.isEmpty()) {
      getText().insert(selection.start, s);
    } else {
      getText().replace(selection.start, selection.end, s);
    }
    setSelection(after);
  }

  public void onCustomEmojiSelected (TGStickerObj stickerObj) {
    onCustomEmojiSelected(stickerObj, false);
  }

  public void onCustomEmojiSelected (TdApi.Sticker sticker) {
    onCustomEmojiSelected(sticker, false);
  }

  public void onCustomEmojiSelected (TGStickerObj stickerObj, boolean needReplace) {
    onCustomEmojiSelected(stickerObj.getSticker(), needReplace);
  }

  public void onCustomEmojiSelected (TdApi.Sticker stickerObj, boolean needReplace) {
    TextSelection selection = getTextSelection();
    if (selection == null || !isEnabled())
      return;

    final String emoji = TD.stickerEmoji(stickerObj);
    final Editable editable = getText();
    final EmojiSpan oldEmojiSpan = needReplace ? Emoji.findPrecedingEmojiSpan(editable, selection.start) : null;

    final int start = oldEmojiSpan != null ? editable.getSpanStart(oldEmojiSpan) : selection.start;
    final int end = oldEmojiSpan != null ? editable.getSpanEnd(oldEmojiSpan) : selection.end;

    if (oldEmojiSpan != null) {
      editable.removeSpan(oldEmojiSpan);
      if (oldEmojiSpan instanceof Destroyable) {
        ((Destroyable) oldEmojiSpan).performDestroy();
      }
    }

    if (oldEmojiSpan != null && needReplace && Config.KEEP_ORIGINAL_EMOJI_WHEN_INPUT_CUSTOM_EMOJI) {
      editable.setSpan(Emoji.instance().newCustomSpan(emoji, null, this, tdlib, Td.customEmojiId(stickerObj)), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
      setSelection(start + emoji.length());
      if (inlineContext != null) {
        inlineContext.reset();
      }
      return;
    }

    SpannableString s = new SpannableString(emoji);
    s.setSpan(Emoji.instance().newCustomSpan(emoji, null, this, tdlib,
      Td.customEmojiId(stickerObj)), 0, s.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

    if (needReplace || start != end) {
      editable.replace(start, end, s);
    } else {
      editable.insert(start, s);
    }
    setSelection(start + s.length());
  }

  private boolean textChangedSinceChatOpened;

  public void setChat (TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.DraftMessageContent forceDraft, @Nullable String customInputField, boolean isSilent) {
    textChangedSinceChatOpened = false;
    isQuoteTutorialArmed = false;
    updateMessageHint(chat, messageThread, customInputField, isSilent);
    setDraft(forceDraft != null ? forceDraft : !tdlib.canSendBasicMessage(chat) ? null :
      messageThread != null ? messageThread.getDraftContent() :
      chat.draftMessage != null ? chat.draftMessage.content : null
    );
  }

  public boolean isEmpty () {
    return getInput().trim().isEmpty();
  }

  public boolean textChangedSinceChatOpened () {
    return textChangedSinceChatOpened;
  }

  public void setTextChangedSinceChatOpened (boolean force) {
    if (controller != null && !controller.isEditingMessage() && (!isEmpty() || force)) {
      textChangedSinceChatOpened = true;
    }
  }

  public void updateMessageHint (TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable String customInputField, boolean isSilent) {
    if (chat == null) {
      setInputPlaceholder(R.string.Message);
      return;
    }
    int resource;
    int icon = 0;
    CharSequence subplaceholder = null;
    Object[] args = null;
    TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);

    if (!tdlib.canSendBasicMessage(chat)) {
      resource = R.string.MessageInputTextDisabled;
      icon = R.drawable.baseline_block_18;
    } else if (tdlib.isChannel(chat.id)) {
      resource = isSilent ? R.string.ChannelSilentBroadcast : R.string.ChannelBroadcast;
    } /*else if (tdlib.isMultiChat(chat) && Td.isAnonymous(status)) {
      resource = messageThread != null ? (messageThread.areComments() ? R.string.CommentAnonymously : R.string.MessageReplyAnonymously) :  R.string.MessageAnonymously;
    } else if (chat.messageSenderId != null && !tdlib.isSelfSender(chat.messageSenderId)) {
      resource = messageThread != null ? (messageThread.areComments() ? R.string.CommentAsX : R.string.MessageReplyAsX) : R.string.MessageAsX;
      args = new Object[] { tdlib.senderName(chat.messageSenderId) };
    }*/ else {
      resource = messageThread != null ? (messageThread.areComments() ? R.string.Comment : R.string.MessageReply) : R.string.Message;
    }
    if (!tdlib.isChannel(chat.id) && tdlib.isMultiChat(chat) && Td.isAnonymous(status) && !tdlib.isChannel(chat.messageSenderId)) {
      subplaceholder = Lang.getStringBold(R.string.AnyAsX, Lang.getString(R.string.AnonymousAdmin)); // "as Anonymous Admin";
    } else if (!tdlib.isChannel(chat.id) && chat.messageSenderId != null && !tdlib.isSelfSender(chat.messageSenderId)) {
      subplaceholder = Lang.getStringBold(R.string.AnyAsX, tdlib.senderName(chat.messageSenderId));
    }
    String text;
    if (StringUtils.isEmpty(customInputField)) {
      text = Lang.getString(resource);
    } else {
      text = customInputField;
    }
    setInputPlaceholder(text, subplaceholder, icon);
  }

  public void setDraft (@Nullable TdApi.DraftMessageContent draftContent) {
    CharSequence draft;
    if (draftContent != null) {
      switch (draftContent.getConstructor()) {
        case TdApi.DraftMessageContentText.CONSTRUCTOR: {
          TdApi.DraftMessageContentText textDraft = (TdApi.DraftMessageContentText) draftContent;
          draft = TD.toCharSequence(textDraft.text);
          break;
        }
        case TdApi.DraftMessageContentInputRichMessage.CONSTRUCTOR: {
          TdApi.DraftMessageContentInputRichMessage richMessage = (TdApi.DraftMessageContentInputRichMessage) draftContent;
          // TODO
          draft = "";
          break;
        }
        case TdApi.DraftMessageContentRichMessage.CONSTRUCTOR: {
          TdApi.DraftMessageContentRichMessage richMessage = (TdApi.DraftMessageContentRichMessage) draftContent;
          // TODO
          draft = "";
          break;
        }
        case TdApi.DraftMessageContentVoiceNote.CONSTRUCTOR:
        case TdApi.DraftMessageContentVideoNote.CONSTRUCTOR: {
          draft = "";
          break;
        }
        default: {
          Td.assertDraftMessageContent_f690069b();
          throw Td.unsupported(draftContent);
        }
      }
    } else {
      draft = "";
    }
    String current = getInput().trim();
    controller.setInputVisible(true, current.length() > 0);
    if (!draft.equals(current)) {
      setInput(draft, draft.length() > 0, false);
      controller.updateSendButton(draft.toString(), false);
    }
  }

  // Suffix stuff

  private boolean isSettingText, settingByUserAction;

  public void setInput (CharSequence text, boolean moveCursor, boolean byUserAction) {
    this.isSettingText = true;
    this.settingByUserAction = byUserAction;
    setText(text);
    if (text instanceof Spanned spanned) {
      restoreSpans(spanned);
      if (byUserAction && spanChangeListener != null) {
        spanChangeListener.onSpansChanged(this);
      }
    }
    // After the spans are back, which EmojiFilter cuts
    updateCodeBlocks(true);
    if (moveCursor) {
      setSelection(getLength());
    }
    this.isSettingText = false;
  }

  private void restoreSpans (Spanned text) {
    // EmojiFilter cuts spans that go past an emoji, e.g. a quote, at its end
    final Editable editable = getText();
    if (editable == null || !TextUtils.equals(editable, text)) {
      return;
    }
    boolean restoredQuote = false;
    for (Object span : text.getSpans(0, text.length(), Object.class)) {
      final int start = editable.getSpanStart(span);
      final int end = editable.getSpanEnd(span);
      final int textStart = text.getSpanStart(span);
      final int textEnd = text.getSpanEnd(span);
      if (start != -1 && (start != textStart || end != textEnd)) {
        editable.setSpan(span, textStart, textEnd, text.getSpanFlags(span));
        restoredQuote |= QuoteSpan.isQuoteSpan(span);
      }
    }
    if (restoredQuote) {
      invalidateQuotes(true);
      resetFontMetricsCache();
    }
  }

  public String getInput () {
    String input = getText().toString();
    return suffix.length() == 0 || prefix.length() == 0 ? input : input.endsWith(suffix) ? input.substring(0, input.lastIndexOf(suffix)) : input;
  }

  private void checkPrefix (String text) {
    String actualPrefix = text.substring(0, prefix.length());
    if (!actualPrefix.equals(prefix)) {
      this.prefix = actualPrefix;
      this.prefixWidth = prefix.length() > 0 ? (int) U.measureText(this.prefix, paint) : 0;
      layoutSuffix();
    }
  }

  private void setSuffix (String prefix, String suffix) {
    if (!this.suffix.equals(suffix) || !this.prefix.equals(prefix)) {
      this.suffix = suffix;
      this.prefix = prefix;
      this.prefixWidth = prefix.length() > 0 ? (int) U.measureText(this.prefix, paint) : 0;
      this.suffixWidth = suffix.length() > 0 ? (int) U.measureText(this.suffix, paint) : 0;
      layoutSuffix();
      invalidate();
    }
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    checkPlaceholderWidth();
    layoutSuffix();
  }

  private void layoutSuffix () {
    displaySuffix = suffix;
    if (suffixWidth > 0) {
      int maxWidth = getMeasuredWidth() - prefixWidth - Screen.dp(110f);
      if (suffixWidth > maxWidth) {
        displaySuffix = (String) TextUtils.ellipsize(suffix, paint, maxWidth, TextUtils.TruncateAt.END);
      }
    }
  }

  private void drawEmojiOverlay (Canvas c) {
    Layout layout = getLayout();
    for (EmojiSpan span : mediaHolder.defaultLayerUsages()) {
      span.onOverlayDraw(c, this, layout);
    }
    for (EmojiSpan span : mediaHolder.topLayerUsages()) {
      span.onOverlayDraw(c, this, layout);
    }
  }

  // TGx101 (user 2026-10-13 «буквы внутри поля ввода не должны прыгать, а плавно двигаться, как в exteraGram»): when a
  // new line grows the field, its top glides up — the text now glides with it instead of jumping a line up at once
  // (the new line slides in from the bottom edge, clipped by the field)
  private float tgx101ContentShift;
  private boolean tgx101HintLostLogged;

  public void tgx101SetContentShift (float shift) {
    if (tgx101ContentShift != shift) {
      tgx101ContentShift = shift;
      invalidate();
    }
  }

  @Override
  public void draw (Canvas c) {
    if (tgx101ContentShift != 0f) {
      int saved = c.save();
      c.translate(0, tgx101ContentShift);
      super.draw(c);
      c.restoreToCount(saved);
    } else {
      super.draw(c);
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    if (getScrollY() != 0 && tgx101AllFits()) super.scrollTo(getScrollX(), 0); // (Yandex's keyboard, turned with an empty field) left from a squeezed moment
    final int x = getPaddingLeft() + Screen.dp(placeholderIcon != null ? 20 : 0) + org.thunderdog.challegram.widget.Tgx101CursorDrawable.hintRoom(); // the cursor stands before it
    // TGx101 (user 2026-11-15 «в поле пропало "Сообщение", когда пустое»; back after leaving the chat and coming in
    // again): the hint is switched by the text's changes only — a text emptied some way that tells no one left the
    // field empty with no hint. An empty field always has it
    // (user 2026-12-14 «латки убрать, оставить журнал»): the hint isn't put back here any more — which way empties the field
    // without telling is written down, once a time, with the field's state
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      boolean lost = !showPlaceholder.getValue() && length() == 0;
      if (lost && !tgx101HintLostLogged) {
        org.thunderdog.challegram.Tgx101Diag.mark("input: empty field with no hint (focus " + hasFocus() + ", setting text " + isSettingText + ", blocked " + (blockedText != null) + ", " + getWidth() + "x" + getHeight() + ")");
      }
      tgx101HintLostLogged = lost;
    }
    final float alpha = showPlaceholder.getFloatValue();
    final int offset = (int) (hasSubPlaceholder.getFloatValue() * (getTextSize() / 18 * 8));
    final int baseline = getBaseline();

    if (alpha > 0f) {
      if (placeholderTitle != null) {
        final int titleHeight = placeholderTitle.getHeight();
        final int titleBaseline = (int)(titleHeight * 0.75f);
        final int y = baseline - titleBaseline - offset;
        placeholderTitle.draw(c, x, y, null, alpha);
      }
      for (ListAnimator.Entry<Text> entry : subtitleReplaceAnimator) {
        final int offset2 = (int) ((!entry.isAffectingList() ?
          ((entry.getVisibility() - 1f) * (getTextSize() / 18f * 14f)):
          ((1f - entry.getVisibility()) * (getTextSize() / 18f * 14f))));
        entry.item.draw(c, x, baseline - offset / 2 + offset2, null, Math.min(alpha, entry.getVisibility()));
      }
      if (placeholderIcon != null) {
        Drawables.draw(c, placeholderIcon, getPaddingLeft(), (getMeasuredHeight() - placeholderIcon.getMinimumHeight()) / 2f, PorterDuffPaint.get(ColorId.iconLight) /*Paints.getPorterDuffPaint(ColorId.textPlaceholder)*/);
      }
    }

    invalidateQuotes(false);
    if (!quoteBlocks.isEmpty()) {
      final boolean needSave = !noClippingWorks();
      final int scrollY = getScrollY();
      final int s;
      if (needSave) {
        s = Views.save(c);
        c.clipRect(0, scrollY + getPaddingTop(), getMeasuredWidth(), scrollY + getMeasuredHeight() - getPaddingBottom());
      } else {
        s = -1;
      }
      if (quoteButtonRipple != null) {
        final int saveCount = Views.save(c);
        c.translate(getPaddingLeft(), getPaddingTop());
        quoteButtonRipple.draw(c);
        Views.restore(c, saveCount);
      }
      for (int i = 0; i < quoteBlocks.size(); ++i) {
        quoteBlocks.get(i).draw(c, getPaddingLeft(), getPaddingTop(), getWidth() - getPaddingLeft() - getPaddingRight());
      }
      if (needSave) {
        Views.restore(c, s);
      }
      checkQuoteTutorial();
    }

    final Layout layout = getLayout();
    final Editable editable = getText();
    int codeSaveCount = -1;
    if (!codeBlocks.isEmpty() && layout != null && editable != null) {
      final int left = Math.max(
        getPaddingLeft() - Screen.dp(QuoteBackground.QUOTE_LEFT_PADDING),
        0
      );
      final int right = Math.min(
        getWidth() - getPaddingRight() + Screen.dp(QuoteBackground.CODE_RIGHT_PADDING),
        getWidth()
      );
      final int visibleTop = getScrollY() + getPaddingTop();
      final int visibleBottom = getScrollY() + getHeight() - getPaddingBottom();
      setCodeBlocksVisibleRange(layout, true);
      final int saveCount = Views.save(c);
      c.clipRect(0, visibleTop, getWidth(), visibleBottom);
      for (int i = 0; i < codeBlocks.size(); i++) {
        final CodeBlockSpan block = codeBlocks.get(i);
        block.updateGeometry(layout, editable);
        block.draw(c, left, getPaddingLeft(), getPaddingTop(), right, visibleTop, visibleBottom);
      }
      Views.restore(c, saveCount);
      codeSaveCount = Views.save(c);
      for (int i = 0; i < codeBlocks.size(); i++) {
        codeBlocks.get(i).clipOutHeader(c, layout, left, getPaddingTop(), right);
      }
    }

    super.onDraw(c);
    if (codeSaveCount != -1) {
      Views.restore(c, codeSaveCount);
    }
    drawEmojiOverlay(c);
    if (this.displaySuffix.length() > 0 && this.prefix.length() > 0 && getLineCount() == 1) {
      String text = getText().toString();
      if (text.equalsIgnoreCase(prefix)) {
        checkPrefix(text);
        c.drawText(displaySuffix, x + prefixWidth, getBaseline(), paint);
      }
    }
  }

  // Inline query

  @Override
  public void onCommandPick (InlineResultCommand command, boolean isLongPress) {
    if (controller != null) {
      TdApi.Chat chat = controller.getChat();
      if (isLongPress) {
        String str = (chat != null && ChatId.isUserChat(ChatId.toUserId(chat.id))) || command.getUsername() == null ? command.getCommand() + ' ' : command.getCommand() + '@' + command.getUsername() + ' ';
        setInput(str, true, true);
      } else {
        controller.sendCommand(command);
      }
    }
  }

  @Override
  public void onHashtagPick (InlineResultHashtag hashtag) {
    String resultHashtag = hashtag.data();

    if (resultHashtag == null || !hashtag.hasTarget()) {
      return;
    }

    Editable editable = getText();
    SpannableStringBuilder b = new SpannableStringBuilder(editable);
    CharSequence within = resultHashtag + " ";
    try { editable.replace(hashtag.getTargetStart(), hashtag.getTargetEnd(), within); } catch (Throwable ignored) {  }
    try { setInput(hashtag.replaceInTarget(b, within), false, true); setSelection(hashtag.getTargetStart() + within.length()); } catch (Throwable ignored) { }
  }

  @Override
  public void onEmojiSuggestionPick (InlineResultEmojiSuggestion suggestion) {
    String resultEmoji = suggestion.getEmoji();
    if (resultEmoji == null || !suggestion.hasTarget()) {
      return;
    }

    Editable editable = getText();
    SpannableStringBuilder b = new SpannableStringBuilder(editable);
    CharSequence within = editable.length() == suggestion.getTargetEnd() && suggestion.getTargetStart() == 0 ? resultEmoji : resultEmoji + " ";
    try { editable.replace(suggestion.getTargetStart(), suggestion.getTargetEnd(), within); } catch (Throwable ignored) { }
    try { setInput(suggestion.replaceInTarget(b, within), false, true); setSelection(suggestion.getTargetStart() + within.length()); } catch (Throwable ignored) { }
  }

  @Override
  public void onMentionPick (InlineResultMention mention, @Nullable String usernamelessText) {
    boolean isUsernameless = !StringUtils.isEmpty(usernamelessText) || mention.isUsernameless();
    String resultMention = !StringUtils.isEmpty(usernamelessText) ? usernamelessText : mention.getMention(false);
    if (resultMention == null || mention.getTargetEnd() == -1 || mention.getTargetStart() == -1) {
      return;
    }

    Editable editable = getText();
    SpannableStringBuilder b = new SpannableStringBuilder(editable);
    CharSequence within;

    if (isUsernameless) {
      SpannableStringBuilder span = new SpannableStringBuilder(resultMention + " ");
      span.setSpan(TD.toSpan(new TdApi.TextEntityTypeMentionName(mention.getUser().id)), 0, resultMention.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      within = span;
    } else {
      within = resultMention + " ";
    }

    try { editable.replace(mention.getTargetStart(), Math.min(editable.length(), mention.getTargetEnd()), within); } catch (Throwable ignored) { }
    try { setInput(mention.replaceInTarget(b, within), false, true); setSelection(mention.getTargetStart() + within.length()); } catch (Throwable ignored) { }
  }

  @Override
  public void onInlineQueryResultPick (InlineResult<?> result) {
    if (controller != null) {
      controller.sendInlineQueryResult(result.getQueryId(), result.getId(), true, true, Td.newSendOptions());
    }
  }

  // Media processing

  @Retention(RetentionPolicy.SOURCE)
  @IntDef({
    MediaType.WEBP,
    MediaType.PNG,
    MediaType.GIF,
    MediaType.JPEG
  })
  private @interface MediaType {
    int
      WEBP = 1,
      PNG = 2,
      GIF = 3,
      JPEG = 4;
  }

  // TGx101 (Azrael via the user 2026-12-07 «сообщение не отправляется кнопкой Send на клавиатуре как в обычном тг, только
  // на enter реагирует»): with «Send by Enter» on the keyboard is asked for its «Send» key (a multi-line field asks for none,
  // so the keyboard showed a plain Enter, and a «Send» key sent nothing) — it sends as the send button would
  private boolean tgx101KeyboardSendKey () {
    // (Azrael 2026-12-09 «при выключенной настройке отправить сообщение Send не работает… Send должно работать при
    // редактировании»): the keyboard's «Send» key sends (or saves the edit) whatever «Send by Enter» says
    return controller != null && !isCaptionEditing();
  }

  /** the keyboard in use, for the journal: its package */
  private String tgx101KeyboardName () {
    try {
      String id = android.provider.Settings.Secure.getString(getContext().getContentResolver(), android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
      return "keyboard " + (id != null ? id.substring(0, Math.max(0, id.indexOf('/')) > 0 ? id.indexOf('/') : id.length()) : "?");
    } catch (Throwable t) {
      return "keyboard ?";
    }
  }

  @Override
  public void onEditorAction (int actionCode) {
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      org.thunderdog.challegram.Tgx101Diag.mark("input keys: keyboard action " + actionCode + " (send " + EditorInfo.IME_ACTION_SEND + "), send key handled " + tgx101KeyboardSendKey() + ", text " + (getText() != null ? getText().length() : 0) + ", caption " + isCaptionEditing() + ", send by Enter " + Settings.instance().needSendByEnter() + ", " + tgx101KeyboardName());
    }
    if (actionCode == EditorInfo.IME_ACTION_SEND && tgx101KeyboardSendKey()) {
      if (getText() != null && getText().toString().trim().length() > 0) controller.tgx101SendByKeyboard();
      return;
    }
    super.onEditorAction(actionCode);
  }

  @Override
  protected InputConnection createInputConnection (EditorInfo editorInfo) {
    InputConnection ic = super.createInputConnection(editorInfo);
    // (user 2026-12-14 «как в эталоне», Azrael «при включённой настройке Enter'ом отступ никак не сделать»): the field asks
    // the keyboard for no action, as the official app — asked for «Send», many keyboards put it in place of Enter. The main
    // key stays Enter; a keyboard's own «Send» key still sends (onEditorAction), «Send by Enter» or not
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      org.thunderdog.challegram.Tgx101Diag.mark("input keys: keyboard connected — ime options 0x" + Integer.toHexString(editorInfo.imeOptions) + ", input type 0x" + Integer.toHexString(editorInfo.inputType) + ", send by Enter " + Settings.instance().needSendByEnter() + ", " + tgx101KeyboardName());
      if (ic != null) ic = new android.view.inputmethod.InputConnectionWrapper(ic, true) {
        @Override
        public boolean performEditorAction (int editorAction) {
          org.thunderdog.challegram.Tgx101Diag.mark("input keys: the keyboard asks for action " + editorAction);
          return super.performEditorAction(editorAction);
        }

        @Override
        public boolean sendKeyEvent (android.view.KeyEvent event) {
          if (event.getAction() == android.view.KeyEvent.ACTION_DOWN && (event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER || event.getKeyCode() == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER)) {
            org.thunderdog.challegram.Tgx101Diag.mark("input keys: the keyboard sends Enter as a key, flags 0x" + Integer.toHexString(event.getFlags()) + ", meta 0x" + Integer.toHexString(event.getMetaState()));
          }
          return super.sendKeyEvent(event);
        }

        @Override
        public boolean commitText (CharSequence text, int newCursorPosition) {
          if (text != null && text.length() > 0 && text.charAt(text.length() - 1) == '\n') {
            org.thunderdog.challegram.Tgx101Diag.mark("input keys: the keyboard types a new line (" + text.length() + " chars)");
          }
          return super.commitText(text, newCursorPosition);
        }
      };
    }
    if (isCaptionEditing()) {
      return wrapCodeBlocks(ic);
    }
    String[] mimeTypes = new String[] {
      "image/webp",
      "image/png",
      "image/gif",
      "image/jpeg",
      "image/*"
    };
    InputWrapperWrapper.setContentMimeTypes(editorInfo, mimeTypes);
    if (ic == null)
      return null;
    final InputConnectionCompat.OnCommitContentListener callback =
      (inputContentInfo, flags, bundle) -> {
        if (controller == null)
          return false;

        final long chatId = controller.getChatId();
        final TdApi.Chat chat = tdlib.chat(chatId);
        if (chat == null) {
          return false;
        }

        ClipDescription description = inputContentInfo.getDescription();
        @MediaType int mediaType;
        if (description.hasMimeType("image/webp")) {
          mediaType = MediaType.WEBP;
        } else if (description.hasMimeType("image/png")) {
          mediaType = MediaType.PNG;
        } else if (description.hasMimeType("image/gif")) {
          mediaType = MediaType.GIF;
        } else if (description.hasMimeType("image/jpeg")) {
          mediaType = MediaType.JPEG;
        } else if (description.hasMimeType("image/*")) {
          mediaType = MediaType.JPEG; // TGx101: «image/heic», «image/bmp», a type the keyboard didn't say — a photo
        } else {
          org.thunderdog.challegram.Tgx101Diag.mark("input: pasted content refused — " + description.getMimeTypeCount() + " types, first " + (description.getMimeTypeCount() > 0 ? description.getMimeType(0) : "none"));
          return false;
        }
        Uri uri = Uri.parse(inputContentInfo.getContentUri().toString());
        if (U.isInternalUri(uri)) {
          return false;
        }
        org.thunderdog.challegram.Tgx101Diag.mark("input: keyboard pasted " + description.getMimeType(0) + " (type " + mediaType + ")");

        // read and display inputContentInfo asynchronously
        boolean needPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && (flags &
          InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION) != 0;
        if (needPermission) {
          try {
            inputContentInfo.requestPermission();
          } catch (Throwable t) {
            return false; // return false if failed
          }
        }
        long timestamp = System.currentTimeMillis();
        MessagesController.ReplyInfo replyInfo = controller.obtainReplyTo();
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = controller.getMessageTopicId(replyInfo);
        boolean silent = controller.obtainSilentMode();
        boolean needMenu = controller.areScheduledOnly();

        Background.instance().post(() -> {
          int imageWidth, imageHeight;
          try (InputStream is = UI.getContext().getContentResolver().openInputStream(uri)) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(is, null, opts);
            imageWidth = opts.outWidth;
            imageHeight = opts.outHeight;
          } catch (Throwable t) {
            Log.e("Unable to read image", t);
            return;
          }
          if (imageWidth == 0 || imageHeight == 0) {
            Log.e("Unknown image bounds, aborting");
            return;
          }
          String path = uri.toString();
          boolean isAnimatedGif = true;
          if (mediaType == MediaType.GIF) {
            try (InputStream is = UI.getContext().getContentResolver().openInputStream(uri)) {
              isAnimatedGif = U.isAnimatedGIF(is);
            } catch (Throwable t) {
              Log.e("Unable to read GIF", t);
              isAnimatedGif = false;
            }
          }
          final TdApi.InputMessageContent content;
          final boolean isSecretChat = ChatId.isSecret(chatId);
          // TGx101 (user 2026-12-02 «вставь это изображение в поле ввода» → «предпросмотр»): a photo (not a GIF or a
          // sticker) opens the send preview, as a camera shot, with the field's text as the caption — it no longer goes at once
          boolean tgx101Photo = !(mediaType == MediaType.GIF && isAnimatedGif) && !(mediaType != MediaType.JPEG && (mediaType == MediaType.WEBP || path.contains("sticker") || Math.max(imageWidth, imageHeight) <= 512));
          if (tgx101Photo) {
            tgx101PreviewPasted(uri);
            return;
          }
          if (mediaType == MediaType.GIF && isAnimatedGif) {
            TdApi.InputFileGenerated generated = TD.newGeneratedFile(null, path, 0, timestamp);
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageAnimation(new TdApi.InputAnimation(generated, null, null, 0, imageWidth, imageHeight), null, false, false), isSecretChat);
          } else if ((mediaType != MediaType.JPEG && (mediaType == MediaType.WEBP || path.contains("sticker") || Math.max(imageWidth, imageHeight) <= 512))) {
            TdApi.InputFileGenerated generated = PhotoGenerationInfo.newFile(path, 0, timestamp, true, 512);
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageSticker(new TdApi.InputSticker(generated, null, imageWidth, imageHeight), null), isSecretChat);
          } else {
            TdApi.InputFileGenerated generated = PhotoGenerationInfo.newFile(path, 0, timestamp, false, 0);
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessagePhoto(new TdApi.InputPhoto(generated, null, null, null, imageWidth, imageHeight), null, false, null, false), isSecretChat);
          }

          UI.post(() -> {
            if (controller.showRestriction(this, tdlib.getRestrictionText(chat, content))) {
              return;
            }
            if (needMenu) {
              tdlib.ui().showScheduleOptions(controller, chatId, false,
                (sendOptions, disableMarkdown) -> {
                  TdApi.MessageSendOptions finalSendOptions = Td.newSendOptions(
                    sendOptions,
                    controller.getInputSuggestedPostInfo(replyInfo),
                    silent
                  );
                  tdlib.sendMessage(chatId, topicId, replyTo,
                    finalSendOptions,
                    content,
                    null
                  );
                },
                null, null);
            } else {
              TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
                controller.getInputSuggestedPostInfo(replyInfo),
                silent
              );
              tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, content);
            }
          });
        });
        // read and display inputContentInfo asynchronously.
        // call inputContentInfo.releasePermission() as needed.

        return true;  // return true if succeeded
      };
    return wrapCodeBlocks(InputWrapperWrapper.createWrapper(ic, editorInfo, callback));
  }

  // TGx101 (user 2026-12-18): text erased from inside a bold / mono / … part and typed again at the same place takes that
  // part's look — the spans are exclusive at their edges, so a digit retyped at the end of «**123**» used to come out plain

  private @Nullable List<Object> tgx101StylePending;
  private int tgx101StylePendingAt = -1;

  private static boolean tgx101IsLook (Object span) {
    return span instanceof android.text.style.CharacterStyle
      && !(span instanceof android.text.style.ReplacementSpan)
      && !(span instanceof android.text.style.ClickableSpan)
      && !(span instanceof android.text.style.URLSpan)
      && TD.canConvertToEntityType(span);
  }

  private void tgx101KeepStyleBefore (CharSequence s, int start, int count) {
    if (isSettingText || !(s instanceof Spanned)) { tgx101ForgetStyle(); return; } // another text, another chat
    if (count <= 0) return; // a plain insertion: whatever was recorded by the erase before it stays for onTextChanged
    Spanned sp = (Spanned) s;
    Object[] spans = sp.getSpans(start, start + count, Object.class);
    List<Object> keep = null;
    for (Object span : spans) {
      if (!tgx101IsLook(span)) continue;
      int st = sp.getSpanStart(span), en = sp.getSpanEnd(span);
      if (st <= start && en >= start + count) {
        if (keep == null) keep = new ArrayList<>();
        keep.add(span);
      }
    }
    removeCallbacks(tgx101ForgetGone);
    tgx101StylePending = keep;
    tgx101StylePendingAt = keep != null ? start : -1;
  }

  // (user 2026-12-29 «начинаю писать человеку, и сразу видится как код, хотя я всё убрал»; log 13:25:10: one letter in an empty
  // field came out as a block of code): the look of a part erased whole waited for the next letter for good, into another chat
  // too. It comes back only on the text that replaces the part at once, as a keyboard's correction does
  private final Runnable tgx101ForgetGone = () -> {
    if (tgx101StylePending == null) return;
    for (int i = tgx101StylePending.size() - 1; i >= 0; i--) {
      if (tgx101IsGone(getText(), tgx101StylePending.get(i))) tgx101StylePending.remove(i);
    }
    if (tgx101StylePending.isEmpty()) tgx101ForgetStyle();
  };

  private static boolean tgx101IsGone (Spanned text, Object span) {
    int start = text.getSpanStart(span);
    return start < 0 || start == text.getSpanEnd(span);
  }

  private void tgx101ForgetStyle () {
    tgx101StylePending = null;
    tgx101StylePendingAt = -1;
  }

  private void tgx101KeepStyleAfter (CharSequence s, int start, int count) {
    if (isSettingText || !(s instanceof Spannable)) { tgx101ForgetStyle(); return; }
    if (count <= 0) { // an erase: wait for the text typed in its place
      if (tgx101StylePending != null) {
        removeCallbacks(tgx101ForgetGone);
        postDelayed(tgx101ForgetGone, 150);
      }
      return;
    }
    List<Object> keep = tgx101StylePending;
    int at = tgx101StylePendingAt;
    tgx101StylePending = null;
    tgx101StylePendingAt = -1;
    if (keep == null || at != start) return;
    Spannable sp = (Spannable) s;
    int end = start + count;
    for (Object span : keep) {
      int st = sp.getSpanStart(span), en = sp.getSpanEnd(span);
      if (st < 0 || en < 0) {
        sp.setSpan(span, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); // the whole part was erased: it comes back on the new text
      } else if (en < end || st > start) {
        sp.setSpan(span, Math.min(st, start), Math.max(en, end), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      }
    }
    org.thunderdog.challegram.Tgx101Diag.mark("input: retyped text kept its look (" + keep.size() + " part(s), " + count + " char(s))");
  }

  // TGx101 (user 2026-12-02): an image pasted into the field — from the keyboard or «Paste» — opens the send preview

  private void tgx101PreviewPasted (Uri uri) {
    final MessagesController c = controller;
    if (c == null) return;
    Background.instance().post(() -> {
      File out = null;
      try (InputStream in = UI.getContext().getContentResolver().openInputStream(uri)) {
        if (in == null) throw new java.io.IOException("no stream");
        String type = UI.getContext().getContentResolver().getType(uri);
        String ext = type != null && type.endsWith("png") ? ".png" : type != null && type.endsWith("webp") ? ".webp" : ".jpg";
        File dir = new File(UI.getContext().getCacheDir(), "tgx101_paste");
        if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("no dir");
        out = new File(dir, "paste_" + System.currentTimeMillis() + ext);
        try (java.io.OutputStream os = new java.io.FileOutputStream(out)) {
          byte[] buf = new byte[64 * 1024];
          int n;
          while ((n = in.read(buf)) != -1) os.write(buf, 0, n);
        }
      } catch (Throwable t) {
        org.thunderdog.challegram.Tgx101Diag.mark("input: pasted image unreadable — " + t.getClass().getSimpleName() + ": " + t.getMessage());
        UI.post(() -> UI.showToast(R.string.Tgx101PasteImageFailed, android.widget.Toast.LENGTH_SHORT));
        return;
      }
      // (vivo video 11:52 «картинку в превью не показывает»): a black drawing on a transparent background vanished on the
      // viewer's black; in the chat it is sent as a photo on white anyway — so the preview shows (and sends) it on white
      try {
        android.graphics.Bitmap src = android.graphics.BitmapFactory.decodeFile(out.getPath());
        if (src != null && src.hasAlpha()) {
          android.graphics.Bitmap flat = android.graphics.Bitmap.createBitmap(src.getWidth(), src.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
          android.graphics.Canvas cv = new android.graphics.Canvas(flat);
          cv.drawColor(0xffffffff);
          cv.drawBitmap(src, 0, 0, null);
          File flatFile = new File(out.getParentFile(), "paste_" + System.currentTimeMillis() + "_w.png");
          try (java.io.OutputStream os = new java.io.FileOutputStream(flatFile)) {
            flat.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os);
          }
          org.thunderdog.challegram.Tgx101Diag.mark("input: pasted image is transparent " + src.getWidth() + "×" + src.getHeight() + " — put on white");
          //noinspection ResultOfMethodCallIgnored
          out.delete();
          out = flatFile;
          flat.recycle();
        }
        if (src != null) src.recycle();
      } catch (Throwable t) {
        org.thunderdog.challegram.Tgx101Diag.mark("input: pasted image left as is — " + t.getClass().getSimpleName());
      }
      final File file = out;
      org.thunderdog.challegram.Tgx101Diag.mark("input: pasted image → preview (" + (file.length() / 1024) + " KB)");
      UI.post(() -> {
        if (!c.isDestroyed()) c.tgx101PreviewPastedImage(file);
      });
    });
  }

  /** an image URI in the clipboard, if the clip is a picture (not text) */
  private @Nullable Uri tgx101ClipboardImage () {
    try {
      android.content.ClipboardManager cm = (android.content.ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
      android.content.ClipData clip = cm != null ? cm.getPrimaryClip() : null;
      if (clip == null || clip.getItemCount() == 0) return null;
      android.content.ClipData.Item item = clip.getItemAt(0);
      Uri uri = item.getUri();
      if (uri == null) return null;
      String type = getContext().getContentResolver().getType(uri);
      if (type == null && clip.getDescription() != null && clip.getDescription().getMimeTypeCount() > 0) type = clip.getDescription().getMimeType(0);
      return type != null && type.startsWith("image/") ? uri : null;
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("input: clipboard unreadable — " + t.getClass().getSimpleName());
      return null;
    }
  }

  @Override
  public boolean onTextContextMenuItem (int id) {
    if ((id == android.R.id.paste || id == android.R.id.pasteAsPlainText) && controller != null && !isCaptionEditing()) {
      Uri image = tgx101ClipboardImage();
      if (image != null) {
        org.thunderdog.challegram.Tgx101Diag.mark("input: «Paste» of an image");
        // (user 2026-12-02 screenshot: «Вставить | Буфер обмена» stayed over the preview, on its caption) the field's
        // text menu goes with the paste — taking the focus away closes it
        clearFocus();
        tgx101PreviewPasted(image);
        return true;
      }
    }
    if (id == android.R.id.paste || id == android.R.id.pasteAsPlainText) {
      tgx101Pasting = true;
      try {
        return super.onTextContextMenuItem(id);
      } finally {
        tgx101Pasting = false;
      }
    }
    return super.onTextContextMenuItem(id);
  }

  // Send by enter

  @Override
  public boolean needRemoveFinalNewLine (FinalNewLineFilter filter) {
    // TGx101 (user 2026-12-14 «отправляет, как там»): as the official app, with «Send by Enter» on an Enter typed at the
    // end of the text sends; one in the middle, a paste or Shift+Enter is a new line
    return needSendByEnter() && !tgx101Pasting && !tgx101ShiftEnter;
  }

  @Override
  public void onFinalNewLineBeingRemoved (FinalNewLineFilter filter) {
    post(InputView.this::sendByEnter);
  }

  // == Rework ==

  // IME flags & view options

  public void setMaxCodePointCount (int maxCodePointCount) {
    if (maxCodePointCount > 0) {
      setFilters(new InputFilter[] {
        new PreserveCustomEmojiFilter(),
        new ExternalEmojiFilter(),
        new CodePointCountFilter(maxCodePointCount),
        new EmojiFilter(this),
        newStyleFilter(),
        new FinalNewLineFilter(this)
      });
    } else {
      setFilters(new InputFilter[] {
        new PreserveCustomEmojiFilter(),
        new ExternalEmojiFilter(),
        new EmojiFilter(this),
        newStyleFilter(),
        new FinalNewLineFilter(this)
      });
    }
  }

  private InputFilter newStyleFilter () {
    return new CharacterStyleFilter(true) {
      @Override
      protected boolean shouldRemoveSpan (Spanned spanned, Object span) {
        // A message or a draft keeps its own links, the guard is for pastes
        return super.shouldRemoveSpan(spanned, span) &&
          !(isSettingText && TD.canConvertToEntityType(span));
      }
    };
  }

  public final void setNoPersonalizedLearning (boolean noPersonalizedLearning) {
    final int secrecyFlag;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      secrecyFlag = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING;
    } else {
      secrecyFlag = 0x1000000;
    }
    final int imeOptions = getImeOptions();
    final int newImeOptions = BitwiseUtils.setFlag(imeOptions, secrecyFlag, noPersonalizedLearning);
    if (imeOptions != newImeOptions) {
      setImeOptions(newImeOptions);
    }
  }

  // Android-related workarounds

  // TGx101 (user 2026-10-13 20:30, the magnifier under the selection bar): Android hides its floating toolbar with
  // hide(-1) while the selection is dragged and brings it back with hide(0) after the finger is lifted — so does our bar
  private boolean tgx101InTouch;

  @Override
  public boolean dispatchTouchEvent (MotionEvent event) {
    int action = event.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      tgx101InTouch = true;
      if (tgx101AwayStart != -1 && hasWindowFocus()) { // the field is touched: what is selected is up to the finger again
        tgx101AwayStart = -1;
        tgx101BarActionUntil = 0;
      }
    } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
      tgx101InTouch = false;
    }
    return tgx1838DispatchTouch(event);
  }

  @Override
  public ActionMode startActionMode (ActionMode.Callback callback, int type) {
    ActionMode mode = super.startActionMode(callback, type);
    if (mode == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M || type != ActionMode.TYPE_FLOATING) {
      return mode;
    }
    return new Tgx101HandleWatchingMode(mode);
  }

  @androidx.annotation.RequiresApi(Build.VERSION_CODES.M)
  private final class Tgx101HandleWatchingMode extends ActionMode {
    private final ActionMode mode;

    Tgx101HandleWatchingMode (ActionMode mode) {
      this.mode = mode;
      setType(mode.getType());
    }

    @Override
    public void hide (long duration) {
      mode.hide(duration);
      if (tgx101SelectionBar == null || !tgx101SelectionBar.isShowing()) return;
      if (duration != 0) {
        tgx101SelectionBar.onHandleDragging(); // as the reference, with no conditions: the handles that met in one point left it over the magnifier
      } else {
        tgx101SelectionBar.onHandleReleased();
      }
    }

    @Override public void setTitle (CharSequence title) { mode.setTitle(title); }
    @Override public void setTitle (int resId) { mode.setTitle(resId); }
    @Override public void setSubtitle (CharSequence subtitle) { mode.setSubtitle(subtitle); }
    @Override public void setSubtitle (int resId) { mode.setSubtitle(resId); }
    @Override public void setCustomView (View view) { mode.setCustomView(view); }
    @Override public void invalidate () { mode.invalidate(); }
    @Override public void invalidateContentRect () { mode.invalidateContentRect(); }
    @Override public void finish () { mode.finish(); }
    @Override public Menu getMenu () { return mode.getMenu(); }
    @Override public CharSequence getTitle () { return mode.getTitle(); }
    @Override public CharSequence getSubtitle () { return mode.getSubtitle(); }
    @Override public View getCustomView () { return mode.getCustomView(); }
    @Override public MenuInflater getMenuInflater () { return mode.getMenuInflater(); }
    @Override public void setTitleOptionalHint (boolean titleOptional) { mode.setTitleOptionalHint(titleOptional); }
    @Override public boolean getTitleOptionalHint () { return mode.getTitleOptionalHint(); }
    @Override public boolean isTitleOptional () { return mode.isTitleOptional(); }
    @Override public void setTag (Object tag) { mode.setTag(tag); }
    @Override public Object getTag () { return mode.getTag(); }
    @Override public void onWindowFocusChanged (boolean hasWindowFocus) { mode.onWindowFocusChanged(hasWindowFocus); }
  }

  // (group 2026-11-05 15:15, log 15:15:49 «input cursor 54 → 130» at each lift): scrolling a long text put the cursor where
  // the finger left it and the keyboard took that word. A finger that moved scrolls only: the cursor stays where it was
  private boolean tgx101ScrollGesture;
  private float tgx101ScrollDownX, tgx101ScrollDownY;
  private int tgx101DownSelStart, tgx101DownSelEnd;

  private boolean tgx1838DispatchTouch (MotionEvent event) { // TGX 1838's, called from ours
    // A selection by touch gets its handles and toolbar after the lift, see isCoveredBySelection
    switch (event.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        isFieldTouchDown = true;
        removeCallbacks(selectionModeTimeout);
        break;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        isFieldTouchDown = false;
        isSelectionModePending = hasSelection() && currentActionMode == null;
        if (isSelectionModePending) {
          // At most the timeout of text classification: a scroll may start no action mode
          postDelayed(selectionModeTimeout, 1000);
        }
        if (isQuoteTutorialArmed) {
          invalidate();
        }
        break;
    }
    // Before the listeners of touches of the field, e.g. the one that closes the formatting panel
    if (onQuoteButtonTouchEvent(event) || onCodeHeaderTouchEvent(event)) {
      return true;
    }
    return super.dispatchTouchEvent(event);
  }

  private long tgx101TappedAt;

  /** when the field was last tapped: the keyboard is asked for, but shows only some hundred milliseconds later */
  public long tgx101TappedAt () {
    return tgx101TappedAt;
  }

  @Override
  public boolean onTouchEvent (MotionEvent event) {
    tgx101WatchTouch(event);
    final int action = event.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      tgx101ScrollGesture = false;
      tgx101ScrollDownX = event.getX();
      tgx101ScrollDownY = event.getY();
      tgx101DownSelStart = getSelectionStart();
      tgx101DownSelEnd = getSelectionEnd();
    } else if (action == MotionEvent.ACTION_MOVE && !tgx101ScrollGesture && Math.hypot(event.getX() - tgx101ScrollDownX, event.getY() - tgx101ScrollDownY) > android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
      tgx101ScrollGesture = true;
    }
    boolean result;
    try {
      if (action == MotionEvent.ACTION_UP && tgx101ScrollGesture && (!hasSelection() || (getSelectionStart() == tgx101DownSelStart && getSelectionEnd() == tgx101DownSelEnd))) {
        // (log 2026-11-05 22:38): putting the cursor back made the field scroll back to it — every swipe began at the end again.
        // The lift after a scroll is told as a cancel: the editor never moves the cursor, the place the text was scrolled to stays
        MotionEvent cancel = MotionEvent.obtain(event);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        result = super.onTouchEvent(cancel);
        cancel.recycle();
      } else {
        result = super.onTouchEvent(event);
      }
    } catch (Throwable t) {
      Log.e("System bug", t);
      return false;
    }
    if (action == MotionEvent.ACTION_UP && !tgx101ScrollGesture && isEnabled() && !hasSelection()) {
      tgx101TappedAt = android.os.SystemClock.uptimeMillis();
      invalidate();
    }
    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) tgx101ScrollGesture = false;
    return result;
  }

  // Android bug https://code.google.com/p/android/issues/detail?id=208169R

  private boolean mEnabled;

  private void doBugfix () {
    if (!mEnabled) return;
    try {
      super.setEnabled(false);
    } catch (Throwable t) {
      Log.w(t);
    }
    try {
      super.setEnabled(mEnabled);
    } catch (Throwable t) {
      Log.w(t);
    }
  }

  @Override
  protected void onAttachedToWindow() {
    super.onAttachedToWindow();
    invalidateQuotes(false);
    doBugfix();
  }



  @Override
  @RequiresApi(Build.VERSION_CODES.O)
  public int getAutofillType () {
    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
      return AUTOFILL_TYPE_NONE;
    }
    return super.getAutofillType();
  }

  @Override
  protected void onScrollChanged (int horiz, int vert, int oldHoriz, int oldVert) {
    super.onScrollChanged(horiz, vert, oldHoriz, oldVert);
    updateQuoteHint();
    if (tgx101SelectionBar != null) tgx101SelectionBar.onTextScrolled(); // it stands over the selected words
  }

  // TGx101 (user 2026-12-12 «подъём поля вместе с текстом — по эталону», frames 2026-12-13): while the field grows the
  // text rose as in the official app, but at the full height a new line moved the text a whole line in ONE frame
  // (16.040 → 16.048), the official app slides it over ~0.1 s, as the field grows. TextView's own scroller is skipped
  // when it scrolled < 250 ms ago — every letter on the half-hidden last line does — so an edit's scroll glides here,
  // 180 ms decelerate like the field's growth (MessagesController.tgx101GlideGrowth). A finger's scroll stays at once.
  // frames 2026-12-13: both reference apps move the text -2,-4,-5,-6,-5,-4,-3,-3,-2,-2,-2,-1,-1 px (a soft start, ~0.11 s);
  // a plain 180 ms decelerate gave -8,-7,-5… (a hard start). This curve fits their frames best: ~120 ms on that phone,
  // whose animations run at 0.5× (they and we alike) — 240 ms at the normal speed
  private static final long TGX101_TEXT_GLIDE_MS = 240;
  private static final android.view.animation.Interpolator TGX101_TEXT_GLIDE_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.199f, .0106f, .279f, .91f);
  private android.animation.ValueAnimator tgx101TextGlide;
  private int tgx101TextGlideTo;
  private long tgx101TextChangedAt;

  /** (user 2026-12-25, the phone turned with the keyboard up): squeezed for a moment while the screen was laid out, the field
   *  scrolled its only line half away and stayed so until a letter was typed. All of the text fits — nothing to scroll */
  private boolean tgx101AllFits () {
    final android.text.Layout layout = getLayout();
    return layout != null && getHeight() > 0 && (layout.getLineCount() <= 1 || layout.getHeight() <= getHeight() - getExtendedPaddingTop() - getExtendedPaddingBottom());
  }

  @Override
  public void scrollTo (int x, int y) {
    if (y != 0 && tgx101AllFits()) y = 0;
    if (tgx101TextGlide != null) {
      if (y == tgx101TextGlideTo && x == getScrollX()) {
        return; // already going there
      }
      android.animation.ValueAnimator glide = tgx101TextGlide;
      tgx101TextGlide = null;
      glide.cancel();
    }
    int dy = y - getScrollY();
    if (dy != 0 && x == getScrollX() && !tgx101InTouch && getHeight() > 0 && Math.abs(dy) < getHeight()
      && getLineCount() > getMaxLines() && android.os.SystemClock.uptimeMillis() - tgx101TextChangedAt < 150) {
      final int from = getScrollY();
      final int glideTo = y;
      tgx101TextGlideTo = y;
      android.animation.ValueAnimator glide = android.animation.ValueAnimator.ofFloat(0f, 1f);
      glide.setDuration(TGX101_TEXT_GLIDE_MS);
      glide.setInterpolator(TGX101_TEXT_GLIDE_CURVE);
      glide.addUpdateListener(a -> {
        if (tgx101TextGlide != a) return;
        super.scrollTo(getScrollX(), Math.round(from + (glideTo - from) * (float) a.getAnimatedValue()));
      });
      glide.addListener(new android.animation.AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (android.animation.Animator animation) {
          if (tgx101TextGlide == animation) {
            tgx101TextGlide = null;
          }
        }
      });
      tgx101TextGlide = glide;
      org.thunderdog.challegram.Tgx101Diag.mark("input: text glides " + dy + " px (" + getLineCount() + " lines)");
      glide.start();
      return;
    }
    super.scrollTo(x, y);
  }

  @Override
  protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
    super.onLayout(changed, left, top, right, bottom);
    if (getScrollY() != 0 && tgx101AllFits()) super.scrollTo(getScrollX(), 0);
    invalidateQuotes(false);
  }

  @Override
  protected void onTextChanged (CharSequence text, int start, int lengthBefore, int lengthAfter) {
    if (tgx101CursorRests && tgx101ImeVisible()) tgx101SetCursorRests(false); // a floating keyboard takes no room: it is not reported
    super.onTextChanged(text, start, lengthBefore, lengthAfter);
    tgx101TextChangedAt = android.os.SystemClock.uptimeMillis();
    invalidateQuotes(true);
    invalidate();
  }

  @Override
  public void setEnabled(boolean enabled) {
    this.mEnabled = enabled;
    try {
      super.setEnabled(enabled);
    } catch (Throwable t) {
      Log.w(t);
    }
  }

  @Override
  public void setVisibility (int visibility) {
    super.setVisibility(visibility);
    if (visibility == View.VISIBLE) {
      doBugfix();
    }
  }

  private final int[]
    cords1 = new int[2],
    cords2 = new int[2],
    cords3 = new int[2];

  public void getSymbolUnderCursorPosition (int[] coordinates) {
    TextSelection selection = getTextSelection();
    if (selection == null) {
      coordinates[0] = coordinates[1] = 0;
      return;
    }

    Views.getCharacterCoordinates(this, selection.start, cords1);
    cords2[0] = cords1[0];
    cords2[1] = cords1[1];
    int[] cords2 = this.cords2;

    for (int a = selection.start - 1; a >= 0; a--) {
      Views.getCharacterCoordinates(this, a, cords3);
      if (cords3[1] != cords1[1]) {
        cords2[0] /= 2;
        break;
      }
      if (cords3[0] == cords1[0]) continue;
      cords2 = cords3;
      break;
    }

    coordinates[0] = (cords1[0] + cords2[0]) / 2;
    coordinates[1] = cords1[1];
  }

  private ArrayList<QuoteSpan.Block> quoteBlocks = new ArrayList<>();
  private int lastText2Length;
  private int lastQuotesLayoutWidth;
  private int quoteUpdatesTries;
  private boolean[] quoteUpdateLayout;
  private @Nullable ThemeDelegate forcedTheme;

  public void setForcedTheme (@Nullable ThemeDelegate theme) {
    this.forcedTheme = theme;
    for (CodeBlockSpan block : codeBlocks) {
      block.setColorTheme(theme);
    }
    invalidateQuotes(true);
    invalidate();
  }

  private boolean isOverMedia;

  public void setOverMedia (boolean isOverMedia) {
    // Its quotes are white, readable on any photo
    if (this.isOverMedia == isOverMedia) {
      return;
    }
    this.isOverMedia = isOverMedia;
    invalidateQuotes(true);
    if (!quoteBlocks.isEmpty()) {
      // Text already drawn takes the new color of its spans only with a new layout
      resetFontMetricsCache();
    }
    invalidate();
  }

  public void invalidateQuotes(boolean force) {
    int newTextLength = (getLayout() == null || getLayout().getText() == null) ? 0 : getLayout().getText().length();
    int newLayoutWidth = getLayout() != null ? getLayout().getWidth() : 0;
    if (force || lastText2Length != newTextLength || lastQuotesLayoutWidth != newLayoutWidth) {
      quoteUpdatesTries = 2;
      lastText2Length = newTextLength;
      lastQuotesLayoutWidth = newLayoutWidth;
    }
    if (quoteUpdatesTries > 0) {
      updateQuoteBlocks();
      quoteUpdatesTries--;
    }
  }

  private boolean updateQuoteBlocks () {
    if (quoteUpdateLayout == null) {
      quoteUpdateLayout = new boolean[1];
    }
    quoteUpdateLayout[0] = false;
    quoteBlocks = QuoteSpan.updateQuoteBlocks(getLayout(), quoteBlocks, quoteUpdateLayout);
    // Null while the constructor of TextView sets the text
    final int blockCount = quoteBlocks != null ? quoteBlocks.size() : 0;
    for (int i = 0; i < blockCount; i++) {
      quoteBlocks.get(i).span.setColorTheme(forcedTheme, isOverMedia);
    }
    updateQuoteHint();
    if (quoteUpdateLayout[0]) {
      resetFontMetricsCache();
      return true;
    }
    return false;
  }

  private final ArrayList<CodeBlockSpan> codeBlocks = new ArrayList<>();
  private boolean isUpdatingCodeBlocks;
  private int newLineAt = -1;
  private int editStart = -1, editEnd = -1;
  private final Runnable updateNewCodeBlocks = () -> updateCodeBlocks(true);

  private void updateCodeBlocks (boolean allowNew) {
    updateCodeBlocks(allowNew, false);
  }

  private void updateCodeBlocks (boolean allowNew, boolean isEdit) {
    final Editable text = getText();
    if (isUpdatingCodeBlocks || text == null) {
      return;
    }
    // An edit highlights only the blocks it touches; without blocks, only its insert may make one
    final int changedStart = isEdit ? Math.max(editStart, 0) : 0;
    final int changedEnd = isEdit ? Math.min(editEnd, text.length()) : text.length();
    editStart = editEnd = -1;
    if (isEdit && codeBlocks.isEmpty() &&
      !CodeBlockSpan.hasBlockSpan(text, changedStart, changedEnd)) {
      newLineAt = -1;
      return;
    }
    isUpdatingCodeBlocks = true;
    try {
      final int newLineAt = this.newLineAt;
      this.newLineAt = -1;
      if (newLineAt != -1 && !CodeBlockSpan.leaveOnNewLine(text, codeBlocks, newLineAt) &&
        CodeBlockSpan.leaveBeforeOnNewLine(text, codeBlocks, newLineAt) &&
        getSelectionStart() == newLineAt + 1 && getSelectionEnd() == newLineAt + 1) {
        setSelection(newLineAt);
      }
      if (CodeBlockSpan.updateBlocks(text, codeBlocks, allowNew, changedStart, changedEnd)) {
        removeCallbacks(updateNewCodeBlocks);
        post(updateNewCodeBlocks);
      }
      for (CodeBlockSpan block : codeBlocks) {
        block.setColorTheme(forcedTheme);
      }
      // Colors already found go on at once, not from the next frame
      final Layout layout = getLayout();
      if (layout != null && !codeBlocks.isEmpty()) {
        setCodeBlocksVisibleRange(layout, false);
      }
    } finally {
      isUpdatingCodeBlocks = false;
    }
    invalidate();
  }

  private void setCodeBlocksVisibleRange (Layout layout, boolean isDrawing) {
    final int firstLine = layout.getLineForVertical(getScrollY());
    final int lastLine =
      layout.getLineForVertical(getScrollY() + getHeight() - getPaddingTop() - getPaddingBottom());
    final int lineCount = lastLine - firstLine + 1;
    final int maxLine = layout.getLineCount() - 1;
    final int nearStart = layout.getLineStart(Math.max(firstLine - lineCount / 2, 0));
    final int nearEnd = layout.getLineEnd(Math.min(lastLine + lineCount / 2, maxLine));
    final int aroundStart = layout.getLineStart(Math.max(firstLine - lineCount, 0));
    final int aroundEnd = layout.getLineEnd(Math.min(lastLine + lineCount, maxLine));
    for (int i = 0; i < codeBlocks.size(); i++) {
      codeBlocks.get(i).setVisibleRange(nearStart, nearEnd, aroundStart, aroundEnd, isDrawing);
    }
  }

  private static final int CODE_NONE = 0, CODE_INLINE = 1, CODE_BLOCK = 2, CODE_HIGHLIGHTED = 3;

  private int getCodeKind (int start, int end) {
    final Editable text = getText();
    final CodeBlockSpan block = CodeBlockSpan.findIntersecting(text, codeBlocks, start, end);
    if (block != null) {
      // A part of a block is of none of the kinds, as each of them makes it code of its own
      return findBlockAroundPart(start, end) != null ? CODE_NONE :
        block.getLanguage().isEmpty() ? CODE_BLOCK : CODE_HIGHLIGHTED;
    }
    for (Object span : text.getSpans(start, end, Object.class)) {
      final TdApi.TextEntityType[] types = TD.toEntityType(span);
      if (types != null) {
        for (TdApi.TextEntityType type : types) {
          if (type.getConstructor() == TdApi.TextEntityTypeCode.CONSTRUCTOR) {
            return CODE_INLINE;
          }
        }
      }
    }
    return CODE_NONE;
  }

  private void showCodeOptions (int start, int end) {
    final int kind = getCodeKind(start, end);
    final int[] icons = {
      R.drawable.baseline_code_24,
      R.drawable.baseline_format_text_24,
      R.drawable.baseline_palette_24
    };
    final int[] colors = {
      ViewController.OptionColor.NORMAL,
      ViewController.OptionColor.NORMAL,
      ViewController.OptionColor.NORMAL
    };
    if (kind != CODE_NONE) {
      icons[kind - 1] = R.drawable.baseline_check_24;
      colors[kind - 1] = ViewController.OptionColor.BLUE;
    }
    boundController.showOptions(
      null,
      new int[] {R.id.btn_codeInline, R.id.btn_codeBlock, R.id.btn_codeHighlighted},
      new String[] {
        Lang.getString(R.string.TextFormatCodeInline),
        Lang.getString(R.string.TextFormatCodeBlock),
        Lang.getString(R.string.TextFormatCodeHighlighted)
      },
      colors,
      icons,
      (view, id) -> {
        // The selection of the moment of the tap, as the field stays editable under the options
        final TextSelection selection = getTextSelection();
        if (selection != null && !selection.isEmpty()) {
          final int newKind = id == R.id.btn_codeInline ? CODE_INLINE :
            id == R.id.btn_codeBlock ? CODE_BLOCK : CODE_HIGHLIGHTED;
          final boolean isCurrent = newKind == getCodeKind(selection.start, selection.end);
          setCode(selection.start, selection.end, isCurrent ? CODE_NONE : newKind);
        }
        return true;
      }
    );
  }

  private void setCode (int start, int end, int kind) {
    if (kind == CODE_HIGHLIGHTED) {
      final String code = TextUtils.substring(getText(), start, end);
      final String language = CodeLanguageDetector.detect(code);
      if (language != null) {
        replaceCode(start, end, new TdApi.TextEntityTypePreCode(language));
      } else {
        // The field can't change under the languages, which close the keyboard
        showCodeLanguages("", null, chosen -> replaceCode(start, end, codeBlockType(chosen)));
      }
    } else {
      replaceCode(start, end, kind == CODE_INLINE ? new TdApi.TextEntityTypeCode() :
        kind == CODE_BLOCK ? new TdApi.TextEntityTypePre() : null);
    }
  }

  private void replaceCode (int start, int end, @Nullable TdApi.TextEntityType type) {
    if (end > getLength()) {
      return;
    }
    final CodeBlockSpan block = type != null ? findBlockAroundPart(start, end) : null;
    if (block != null) {
      makeCodeOfPart(block, start, end, type);
      return;
    }
    clearSpans(start, end, new TdApi.TextEntityTypeCode());
    if (type != null) {
      setSpan(start, end, type);
    }
  }

  private static int trimLineBreaksEnd (Spanned text, int start, int end) {
    // A selection of whole lines also takes the line break after them
    while (end > start && text.charAt(end - 1) == '\n') {
      end--;
    }
    return end;
  }

  private static int trimLineBreaksStart (Spanned text, int start, int end) {
    while (start < end && text.charAt(start) == '\n') {
      start++;
    }
    return start;
  }

  @Nullable
  private CodeBlockSpan findBlockAroundPart (int start, int end) {
    final Editable text = getText();
    end = trimLineBreaksEnd(text, start, end);
    start = trimLineBreaksStart(text, start, end);
    final CodeBlockSpan block = CodeBlockSpan.findIntersecting(text, codeBlocks, start, end);
    if (block == null) {
      return null;
    }
    final int blockStart = text.getSpanStart(block.entitySpan);
    final int blockEnd = text.getSpanEnd(block.entitySpan);
    return start >= blockStart && end <= blockEnd && (start > blockStart || end < blockEnd) ?
      block : null;
  }

  private void makeCodeOfPart (
    CodeBlockSpan block,
    int start,
    int end,
    TdApi.TextEntityType type
  ) {
    // The rest of the block keeps its kind, on lines of its own before and after the part
    final Editable text = getText();
    end = trimLineBreaksEnd(text, start, end);
    start = trimLineBreaksStart(text, start, end);
    if (start == end) {
      return;
    }
    final Object span = block.entitySpan;
    final int blockStart = text.getSpanStart(span);
    final boolean breakBefore = start > blockStart && text.charAt(start - 1) != '\n';
    final boolean breakAfter = end < text.getSpanEnd(span) && text.charAt(end) != '\n';
    final int length = text.length();
    isUpdatingCodeBlocks = true;
    try {
      if (breakAfter) {
        text.insert(end, "\n");
      }
      if (breakBefore && text.length() == length + (breakAfter ? 1 : 0)) {
        text.insert(start, "\n");
      }
    } finally {
      isUpdatingCodeBlocks = false;
    }
    final int inserted = text.length() - length;
    if (inserted != (breakBefore ? 1 : 0) + (breakAfter ? 1 : 0)) {
      // A filter refused a line break, e.g. at the limit of a caption, so nothing changes
      if (inserted > 0) {
        text.delete(end, end + inserted);
      }
      return;
    }
    final int partStart = start + (breakBefore ? 1 : 0);
    final int partEnd = end + (breakBefore ? 1 : 0);
    final int blockEnd = text.getSpanEnd(span);
    text.removeSpan(span);
    final int flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
    if (partStart > blockStart) {
      text.setSpan(span, blockStart, partStart - 1, flags);
    }
    if (partEnd < blockEnd) {
      final Object spanAfter = partStart > blockStart ? TD.cloneSpan(span) : span;
      text.setSpan(spanAfter, partEnd + 1, blockEnd, flags);
    }
    setSpan(partStart, partEnd, type);
  }

  private static TdApi.TextEntityType codeBlockType (String language) {
    return language.isEmpty() ?
      new TdApi.TextEntityTypePre() :
      new TdApi.TextEntityTypePreCode(language);
  }

  private void changeCodeLanguage (CodeBlockSpan block) {
    final Editable text = getText();
    final String code = TextUtils.substring(
      text,
      text.getSpanStart(block.entitySpan),
      text.getSpanEnd(block.entitySpan)
    );
    showCodeLanguages(block.getLanguage(), CodeLanguageDetector.detect(code), language -> {
      final int start = getText().getSpanStart(block.entitySpan);
      if (start == -1 || CodeLanguageController.isSameLanguage(language, block.getLanguage())) {
        return;
      }
      // Where it was, not on the code of the block
      final int selectionStart = getSelectionStart();
      final int selectionEnd = getSelectionEnd();
      setSpan(start, getText().getSpanEnd(block.entitySpan), codeBlockType(language));
      setSelection(selectionStart, selectionEnd);
    });
  }

  private void showCodeLanguages (
    String language,
    @Nullable String detectedLanguage,
    CodeLanguageController.Delegate delegate
  ) {
    // Above the popup of the field, e.g. the viewer of media, which may cover the status bar
    boolean overlayStatusBar = false;
    for (ViewParent parent = getParent(); parent != null; parent = parent.getParent()) {
      if (parent instanceof PopupLayout) {
        overlayStatusBar = ((PopupLayout) parent).shouldOverlayStatusBar();
        break;
      }
    }
    ModernActionedLayout.showCodeLanguages(
      boundController,
      overlayStatusBar,
      language,
      detectedLanguage,
      delegate
    );
  }

  private boolean isCodeHeaderTouch;
  private @Nullable CodeBlockSpan pressedCodeBlock;
  private @Nullable MotionEvent codeHeaderDown;
  private final ViewProvider codeHeaderViewProvider = new SingleViewProvider(this) {
    @Override
    public void invalidate (Rect dirty) {
      // The ripple is in coordinates of the text, not of the view
      invalidate();
    }
  };

  @Nullable
  private CodeBlockSpan findCodeHeader (float x, float y) {
    final int left = Math.max(getPaddingLeft() - Screen.dp(QuoteBackground.QUOTE_LEFT_PADDING), 0);
    final int right = Math.min(
      getWidth() - getPaddingRight() + Screen.dp(QuoteBackground.CODE_RIGHT_PADDING),
      getWidth()
    );
    // Where headers are drawn
    if (x < left || x > right || y < getPaddingTop() || y > getHeight() - getPaddingBottom()) {
      return null;
    }
    final float textY = y - getPaddingTop() + getScrollY();
    for (int i = 0; i < codeBlocks.size(); i++) {
      if (codeBlocks.get(i).isHeaderAt(textY)) {
        return codeBlocks.get(i);
      }
    }
    return null;
  }

  private boolean onCodeHeaderTouchEvent (MotionEvent e) {
    final int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      resetCodeHeaderTouch();
      final CodeBlockSpan block = isEnabled() ? findCodeHeader(e.getX(), e.getY()) : null;
      if (block == null) {
        return false;
      }
      isCodeHeaderTouch = true;
      pressedCodeBlock = block;
      codeHeaderDown = MotionEvent.obtain(e);
      block.pressHeader(codeHeaderViewProvider, e.getX() + getScrollX(), e.getY() + getScrollY());
      return true;
    }
    if (!isCodeHeaderTouch) {
      return false;
    }
    switch (action) {
      case MotionEvent.ACTION_POINTER_DOWN: {
        // Another finger ends the press: nothing opens and nothing scrolls until all are lifted
        cancelCodeHeaderPress();
        break;
      }
      case MotionEvent.ACTION_MOVE: {
        if (pressedCodeBlock == null || codeHeaderDown == null) {
          break;
        }
        final float distance = Math.max(
          Math.abs(e.getX() - codeHeaderDown.getX()),
          Math.abs(e.getY() - codeHeaderDown.getY())
        );
        if (distance > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
          // A drag scrolls the field as it would from any other place
          final MotionEvent down = codeHeaderDown;
          codeHeaderDown = null;
          resetCodeHeaderTouch();
          super.dispatchTouchEvent(down);
          down.recycle();
          return false;
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        final CodeBlockSpan block = pressedCodeBlock;
        final long downTime = codeHeaderDown != null ? codeHeaderDown.getEventTime() : 0;
        final boolean isClick = block != null &&
          e.getEventTime() - downTime < ViewConfiguration.getLongPressTimeout() &&
          findCodeHeader(e.getX(), e.getY()) == block;
        if (isClick) {
          pressedCodeBlock = null;
          block.releaseHeader(true);
          ViewUtils.onClick(this);
          changeCodeLanguage(block);
        }
        resetCodeHeaderTouch();
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        resetCodeHeaderTouch();
        break;
      }
    }
    return true;
  }

  private void cancelCodeHeaderPress () {
    if (pressedCodeBlock != null) {
      pressedCodeBlock.releaseHeader(false);
      pressedCodeBlock = null;
    }
  }

  private void resetCodeHeaderTouch () {
    cancelCodeHeaderPress();
    if (codeHeaderDown != null) {
      codeHeaderDown.recycle();
      codeHeaderDown = null;
    }
    isCodeHeaderTouch = false;
  }

  private boolean deleteBeforeCodeBlock () {
    // A block never joins the line before it
    final Editable text = getText();
    final int start = getSelectionStart();
    if (text == null || start != getSelectionEnd() ||
      CodeBlockSpan.findAt(text, codeBlocks, start) == null) {
      return false;
    }
    if (start > 0 && text.charAt(start - 1) == '\n') {
      if (start == 1) {
        text.delete(0, 1);
      } else if (text.charAt(start - 2) == '\n') {
        // The first of the two line breaks, as the empty line may end the block before
        text.delete(start - 2, start - 1);
      } else {
        setSelection(start - 1);
      }
    }
    return true;
  }


  private InputConnection wrapCodeBlocks (@Nullable InputConnection ic) {
    if (ic == null) {
      return null;
    }
    return new InputConnectionWrapper(ic, false) {
      @Override
      public boolean deleteSurroundingText (int beforeLength, int afterLength) {
        return (beforeLength > 0 && afterLength == 0 && deleteBeforeCodeBlock()) ||
          super.deleteSurroundingText(beforeLength, afterLength);
      }

      @Override
      public boolean deleteSurroundingTextInCodePoints (int beforeLength, int afterLength) {
        return (beforeLength > 0 && afterLength == 0 && deleteBeforeCodeBlock()) ||
          super.deleteSurroundingTextInCodePoints(beforeLength, afterLength);
      }
    };
  }

  private void rebuildQuoteBlocks () {
    // Once now, and once more on the layout that new heights of lines of quotes request
    if (updateQuoteBlocks()) {
      quoteUpdatesTries = Math.max(quoteUpdatesTries, 1);
    }
  }

  private @Nullable RippleDrawable quoteButtonRipple;
  private boolean isQuoteButtonTouch;
  private @Nullable QuoteSpan pressedQuote;
  private @Nullable MotionEvent quoteButtonDown;

  private @Nullable QuoteSpan.Block findQuoteButton (float x, float y) {
    for (int i = 0; i < quoteBlocks.size(); i++) {
      final QuoteSpan.Block block = quoteBlocks.get(i);
      if (block.isButtonHit(x, y)) {
        return block;
      }
    }
    return null;
  }

  private boolean onQuoteButtonTouchEvent (MotionEvent e) {
    final int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      resetQuoteButtonTouch();
    } else if (!isQuoteButtonTouch) {
      return false;
    }
    final float x = e.getX() - getPaddingLeft() + getScrollX();
    final float y = e.getY() - getPaddingTop() + getScrollY();
    final QuoteSpan.Block block = findQuoteButton(x, y);
    switch (action) {
      case MotionEvent.ACTION_DOWN: {
        if (block == null || !isEnabled()) {
          return false;
        }
        isQuoteButtonTouch = true;
        pressedQuote = block.span;
        quoteButtonDown = MotionEvent.obtain(e);
        if (quoteButtonRipple == null) {
          quoteButtonRipple = new RippleDrawable();
          quoteButtonRipple.setViewProvider(new SingleViewProvider(this) {
            @Override
            public void invalidate (Rect dirty) {
              // The ripple is in coordinates of the text, not of the view
              invalidate();
            }
          });
        }
        block.setButtonRipple(quoteButtonRipple);
        final Rect bounds = quoteButtonRipple.bounds;
        quoteButtonRipple.press((int) x - bounds.left, (int) y - bounds.top);
        break;
      }
      case MotionEvent.ACTION_POINTER_DOWN: {
        // Another finger ends the press: no switch and no scroll until all are lifted
        if (quoteButtonRipple != null) {
          quoteButtonRipple.performCancelTouch();
        }
        pressedQuote = null;
        break;
      }
      case MotionEvent.ACTION_MOVE: {
        if (pressedQuote == null) {
          break;
        }
        final float distance = Math.max(
          Math.abs(e.getX() - quoteButtonDown.getX()),
          Math.abs(e.getY() - quoteButtonDown.getY())
        );
        if (distance > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
          // A drag scrolls the field as it would from any other place
          final MotionEvent down = quoteButtonDown;
          quoteButtonDown = null;
          resetQuoteButtonTouch();
          super.dispatchTouchEvent(down);
          down.recycle();
          return false;
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (block != null && block.span == pressedQuote) {
          ViewUtils.onClick(this);
          quoteButtonRipple.performClick(this);
          toggleQuote(block.span);
          // Found by the user before the tutorial
          if (Settings.instance().needTutorial(Settings.TUTORIAL_INPUT_QUOTE_BUTTON)) {
            Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_INPUT_QUOTE_BUTTON);
          }
          showQuoteHint(block.span, false);
        }
        resetQuoteButtonTouch();
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        resetQuoteButtonTouch();
        break;
      }
    }
    return true;
  }

  private void resetQuoteButtonTouch () {
    if (quoteButtonRipple != null) {
      quoteButtonRipple.performCancelTouch();
    }
    if (quoteButtonDown != null) {
      quoteButtonDown.recycle();
      quoteButtonDown = null;
    }
    pressedQuote = null;
    isQuoteButtonTouch = false;
  }

  private @Nullable TooltipOverlayView.TooltipInfo quoteHint;
  private @Nullable QuoteSpan quoteHintSpan;

  private void updateQuoteHint () {
    // Follows its chevron, and goes with it or when it's out of sight; not before a new layout
    if (quoteHint == null || !quoteHint.isVisible() || getLayout() == null) {
      return;
    }
    final int blockCount = quoteBlocks != null ? quoteBlocks.size() : 0;
    for (int i = 0; i < blockCount; i++) {
      final QuoteSpan.Block block = quoteBlocks.get(i);
      if (block.span == quoteHintSpan && block.hasButton()) {
        getQuoteButtonRect(block, quoteButtonRect);
        if (getQuoteVisibleRect(quoteVisibleRect) &&
          Rect.intersects(quoteVisibleRect, quoteButtonRect)) {
          quoteHint.reposition();
          return;
        }
        break;
      }
    }
    quoteHint.hide(true);
  }

  private final Rect quoteVisibleRect = new Rect(), quoteButtonRect = new Rect();

  private boolean getQuoteVisibleRect (Rect visible) {
    // In coordinates of the scrolled text, without the paddings
    if (!getLocalVisibleRect(visible)) {
      return false;
    }
    visible.top = Math.max(visible.top, getScrollY() + getPaddingTop());
    visible.bottom = Math.min(visible.bottom, getScrollY() + getHeight() - getPaddingBottom());
    return true;
  }

  private void getQuoteButtonRect (QuoteSpan.Block block, Rect rect) {
    block.getButtonBounds(rect);
    rect.offset(getPaddingLeft(), getPaddingTop());
  }

  private boolean isQuoteTutorialPosted;
  // Set by the user's edits until the field loses focus: a draft alone shows no tutorial
  private boolean isQuoteTutorialArmed;

  private void checkQuoteTutorial () {
    // Once, for the first chevron seen while the user edits
    if (isQuoteTutorialPosted || !isQuoteTutorialArmed ||
      !Settings.instance().needTutorial(Settings.TUTORIAL_INPUT_QUOTE_BUTTON) ||
      findSeenQuoteButton() == null) {
      return;
    }
    // Not while the field draws
    isQuoteTutorialPosted = true;
    post(() -> {
      isQuoteTutorialPosted = false;
      final QuoteSpan quote = findSeenQuoteButton();
      if (quote != null && isQuoteTutorialArmed &&
        Settings.instance().needTutorial(Settings.TUTORIAL_INPUT_QUOTE_BUTTON)) {
        Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_INPUT_QUOTE_BUTTON);
        showQuoteHint(quote, true);
      }
    });
  }

  private @Nullable QuoteSpan findSeenQuoteButton () {
    if (!isEnabled() || !isShown() || !isFocused() || !hasWindowFocus() ||
      !getQuoteVisibleRect(quoteVisibleRect)) {
      return null;
    }
    for (int i = 0; i < quoteBlocks.size(); i++) {
      final QuoteSpan.Block block = quoteBlocks.get(i);
      if (block.hasButton()) {
        getQuoteButtonRect(block, quoteButtonRect);
        if (quoteVisibleRect.contains(quoteButtonRect) &&
          !(hasSelection() && isCoveredBySelection(quoteButtonRect))) {
          return block.span;
        }
      }
    }
    return null;
  }

  private boolean isSelectionHandleSizeKnown;
  private int selectionHandleWidth, selectionHandleHeight;
  private final int[] quoteTutorialLocation = new int[2];
  private final Rect selectionCoverRect = new Rect(), visibleFrame = new Rect();
  // What the visible frame was read for
  private int visibleFrameModeId = -1, visibleFrameViewTop, visibleFrameRootWidth;
  private int visibleFrameRootHeight;
  private int actionModeId;
  private boolean isFieldTouchDown, isSelectionModePending;
  private final Runnable selectionModeTimeout = () -> {
    isSelectionModePending = false;
    if (isQuoteTutorialArmed) {
      invalidate();
    }
  };

  private boolean isCoveredBySelection (Rect button) {
    // Handles and the toolbar exist only with the action mode, which making a quote ends; a
    // selection by touch gets it only after the lift
    final Layout layout = getLayout();
    if (layout == null) {
      return true;
    }
    if (currentActionMode == null) {
      return isFieldTouchDown || isSelectionModePending;
    }
    if (!isSelectionHandleSizeKnown) {
      final TypedArray handles = getContext().obtainStyledAttributes(new int[] {
        android.R.attr.textSelectHandleRight
      });
      final Drawable handle = handles.getDrawable(0);
      handles.recycle();
      final boolean hasSize = handle != null && handle.getIntrinsicWidth() > 0 &&
        handle.getIntrinsicHeight() > 0;
      selectionHandleWidth = hasSize ? handle.getIntrinsicWidth() : Screen.dp(24f);
      selectionHandleHeight = hasSize ? handle.getIntrinsicHeight() : Screen.dp(24f);
      isSelectionHandleSizeKnown = true;
    }
    // Below the lines of both ends, where Editor puts them, on either side of the point
    final Rect rect = selectionCoverRect;
    for (int i = 0; i < 2; i++) {
      final boolean isStart = i == 0;
      final int offset = isStart ? getSelectionStart() : getSelectionEnd();
      final int line = layout.getLineForOffset(offset);
      final boolean isRtlChar = layout.isRtlCharAt(isStart ? offset : Math.max(offset - 1, 0));
      final boolean isRtlParagraph = layout.getParagraphDirection(line) == Layout.DIR_RIGHT_TO_LEFT;
      final float horizontal = isRtlChar == isRtlParagraph ?
        layout.getPrimaryHorizontal(offset) :
        layout.getSecondaryHorizontal(offset);
      final int x = getPaddingLeft() + Math.round(horizontal);
      final int y = getPaddingTop() + layout.getLineBottom(line);
      rect.set(x - selectionHandleWidth, y, x + selectionHandleWidth, y + selectionHandleHeight);
      if (Rect.intersects(rect, button)) {
        return true;
      }
    }
    // The floating toolbar, unless the formatting panel hides its items
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && actionModeVisibility &&
      currentActionMode.getType() == ActionMode.TYPE_FLOATING) {
      getLocationOnScreen(quoteTutorialLocation);
      final int viewTop = quoteTutorialLocation[1];
      final int textTop = viewTop + getPaddingTop() - getScrollY();
      final int start = Math.min(getSelectionStart(), getSelectionEnd());
      final int end = Math.max(getSelectionStart(), getSelectionEnd());
      final int contentBottom = textTop + selectionHandleHeight +
        layout.getLineBottom(layout.getLineForOffset(end));
      int contentTop = textTop + layout.getLineTop(layout.getLineForOffset(start));
      if (contentBottom < viewTop || contentTop > viewTop + getHeight()) {
        // Hidden while the selection is out of the field
        return false;
      }
      // Clamped to the field, as FloatingActionMode does
      contentTop = Math.max(contentTop, viewTop);
      // A binder call before Android 12: again only for a new mode, field place or window size
      final View root = getRootView();
      if (visibleFrameModeId != actionModeId || visibleFrameViewTop != viewTop ||
        visibleFrameRootWidth != root.getWidth() || visibleFrameRootHeight != root.getHeight()) {
        getWindowVisibleDisplayFrame(visibleFrame);
        visibleFrameModeId = actionModeId;
        visibleFrameViewTop = viewTop;
        visibleFrameRootWidth = root.getWidth();
        visibleFrameRootHeight = root.getHeight();
      }
      // With an overflow, as on phones: above the selection if 184dp fit, or 64dp with 120dp below
      // its top; anywhere else it counts as covering
      final int toolbarHeight = Screen.dp(64f);
      final int above = contentTop - visibleFrame.top;
      final boolean isAbove = above >= Screen.dp(184f) ||
        (above >= toolbarHeight && visibleFrame.bottom - contentTop >= Screen.dp(120f));
      if (!isAbove) {
        return true;
      }
      final int buttonTop = textTop + button.top - getPaddingTop();
      final int buttonBottom = textTop + button.bottom - getPaddingTop();
      return buttonBottom > contentTop - toolbarHeight && buttonTop < contentTop;
    }
    return false;
  }

  private void showQuoteHint (QuoteSpan quote, boolean isTutorial) {
    quoteHintSpan = quote;
    final String text = Lang.getString(quote.isExpandable() ?
      (isTutorial ? R.string.InputQuoteCollapsedTutorial : R.string.InputQuoteCollapsedHint) :
      (isTutorial ? R.string.InputQuoteExpandedTutorial : R.string.InputQuoteExpandedHint)
    );
    if (quoteHint != null) {
      quoteHint.hide(true);
    }
    // Hidden with its screen, unless the screen has no focus, as popups, for which it would wait
    final ViewController<?> screen = boundController.getParentOrSelf();
    final TooltipOverlayView tooltips = UI.getContext(getContext()).tooltipManager();
    final TooltipOverlayView.TooltipInfo hint = tooltips
      .builder(this)
      .color(tooltips.overrideColorProvider(forcedTheme))
      .locate((targetView, rect) -> {
        for (int i = 0; i < quoteBlocks.size(); i++) {
          final QuoteSpan.Block block = quoteBlocks.get(i);
          if (block.span == quoteHintSpan) {
            block.getButtonBounds(rect);
            rect.offset(getPaddingLeft() - getScrollX(), getPaddingTop() - getScrollY());
            break;
          }
        }
      })
      .icon(R.drawable.baseline_info_24)
      .controller(screen.isFocused() ? screen : null)
      .show(tdlib, text);
    // The tutorial is longer to read
    quoteHint = isTutorial ? hint.hideDelayed(4, TimeUnit.SECONDS) : hint.hideDelayed();
  }

  private void toggleQuote (QuoteSpan quote) {
    quote.toggleExpandable(this);
    // At the tap: the layout is current, unlike right after a change of the text
    rebuildQuoteBlocks();
    invalidate();
    setTextChangedSinceChatOpened(true);
    if (spanChangeListener != null) {
      spanChangeListener.onSpansChanged(this);
    }
  }

  // really dirty workaround to reset fontmetrics cache (lineheightspan.chooseheight works only when text is inserted into the respected line)
  protected void resetFontMetricsCache() {
    float originalTextSize = getTextSize();
    setTextSize(TypedValue.COMPLEX_UNIT_PX, originalTextSize + 1);
    setTextSize(TypedValue.COMPLEX_UNIT_PX, originalTextSize);
  }
}
