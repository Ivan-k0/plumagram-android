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

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.CustomEmojiTextView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-04, a recording of the reference «пиши видео. смотри как в эталоне… чтобы вместе с именем можно было
 * смайл выставить»): one screen to make a collection of «Газета» or change it — a round button for its emoji on top, its name
 * with the letters left, the channels ticked below, «Создать» at the bottom. A collection of a folder has no channels to tick.
 * The argument: the collection's place in the list; -1 — a new one
 */
public class Tgx101GazetaShelfController extends RecyclerViewController<Integer> implements View.OnClickListener {
  private static final int NAME_MAX = 24;

  public Tgx101GazetaShelfController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private @Nullable Tgx101GazetaController feed;

  public Tgx101GazetaShelfController setFeed (@Nullable Tgx101GazetaController feed) {
    this.feed = feed;
    return this;
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101GazetaShelf;
  }

  private boolean isNew () {
    return getArgumentsStrict() < 0;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(isNew() ? R.string.Tgx101GazetaShelfNew : R.string.Tgx101GazetaShelf);
  }

  private SettingsAdapter adapter;
  private final Set<Long> picked = new LinkedHashSet<>();
  private String name = "";
  private long emojiId;
  private String emoji = "";
  private int folderId;

  private @Nullable Tgx101Gazeta.Shelf stored () {
    List<Tgx101Gazeta.Shelf> all = Tgx101Gazeta.shelves(tdlib);
    int at = getArgumentsStrict();
    return at >= 0 && at < all.size() ? all.get(at) : null;
  }

  // ---- the top: the emoji's circle and the name

  private LinearLayout top;
  private FrameLayout emojiCircle;
  private SmileyPlus smileyPlus;
  private CustomEmojiTextView emojiView;
  private EditText nameField;
  private TextView counter;

  private View buildTop (Context context) {
    top = new LinearLayout(context);
    top.setOrientation(LinearLayout.VERTICAL);
    top.setGravity(Gravity.CENTER_HORIZONTAL);
    top.setPadding(0, Screen.dp(20f), 0, Screen.dp(8f));
    top.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    emojiCircle = new FrameLayout(context);
    GradientDrawable circle = new GradientDrawable();
    circle.setShape(GradientDrawable.OVAL);
    circle.setColor(Theme.getColor(ColorId.filling));
    emojiCircle.setBackground(new RippleDrawable(ColorStateList.valueOf(ColorUtils.alphaColor(.12f, Theme.getColor(ColorId.text))), circle, circle));
    smileyPlus = new SmileyPlus(context);
    emojiCircle.addView(smileyPlus, new FrameLayout.LayoutParams(Screen.dp(48f), Screen.dp(48f), Gravity.CENTER));
    emojiView = new CustomEmojiTextView(context, tdlib);
    emojiView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 44f);
    emojiView.setGravity(Gravity.CENTER);
    emojiView.setIncludeFontPadding(false);
    emojiCircle.addView(emojiView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
    emojiCircle.setOnClickListener(v -> pickEmoji());
    emojiCircle.setOnLongClickListener(v -> {
      if (emojiId == 0) return false;
      emojiId = 0; // a hold on a chosen emoji takes it away
      emoji = "";
      bindEmoji();
      saveIfEditing();
      return true;
    });
    top.addView(emojiCircle, new LinearLayout.LayoutParams(Screen.dp(92f), Screen.dp(92f)));

    FrameLayout card = new FrameLayout(context);
    GradientDrawable cardBg = new GradientDrawable();
    cardBg.setCornerRadius(Screen.dp(14f));
    cardBg.setColor(Theme.getColor(ColorId.filling));
    card.setBackground(cardBg);
    nameField = new EditText(context);
    nameField.setBackground(null);
    nameField.setSingleLine(true);
    nameField.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    nameField.setTextColor(Theme.getColor(ColorId.text));
    nameField.setHintTextColor(Theme.getColor(ColorId.textLight));
    nameField.setHint(Lang.getString(R.string.Tgx101GazetaShelfNamePlaceholder));
    org.thunderdog.challegram.tool.Views.setCursorDrawable(nameField, R.drawable.cursor_blue); // (user 2026-12-04 «нет мигающей полоски»)
    nameField.setFilters(new InputFilter[] {new InputFilter.LengthFilter(NAME_MAX)});
    nameField.setPadding(Screen.dp(16f), 0, Screen.dp(44f), 0);
    nameField.setText(name);
    nameField.addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged (CharSequence s, int start, int count, int after) { }

      @Override
      public void onTextChanged (CharSequence s, int start, int before, int count) { }

      @Override
      public void afterTextChanged (Editable s) {
        name = s.toString();
        bindCounter();
        saveIfEditing();
      }
    });
    card.addView(nameField, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(52f)));
    counter = new TextView(context);
    counter.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
    counter.setTextColor(Theme.getColor(ColorId.textLight));
    card.addView(counter, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Gravity.END));
    ((FrameLayout.LayoutParams) counter.getLayoutParams()).rightMargin = Screen.dp(16f);
    LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(52f));
    cardParams.setMargins(Screen.dp(16f), Screen.dp(20f), Screen.dp(16f), 0);
    top.addView(card, cardParams);
    bindEmoji();
    bindCounter();
    return top;
  }

  private void bindCounter () {
    if (counter != null) counter.setText(String.valueOf(NAME_MAX - name.length()));
  }

  private void bindEmoji () {
    if (emojiView == null) return;
    boolean has = emojiId != 0 && !emoji.isEmpty();
    smileyPlus.setVisibility(has ? View.GONE : View.VISIBLE);
    emojiView.setVisibility(has ? View.VISIBLE : View.GONE);
    if (has) {
      emojiView.setText(TD.toCharSequence(new TdApi.FormattedText(emoji, new TdApi.TextEntity[] {
        new TdApi.TextEntity(0, emoji.length(), new TdApi.TextEntityTypeCustomEmoji(emojiId))
      })));
    }
  }

  private void pickEmoji () {
    org.thunderdog.challegram.tool.Keyboard.hide(nameField);
    EmojiStatusSelectorEmojiPage.Wrapper.tgx101ForPick(context(), tdlib, this, (TGStickerObj sticker) -> {
      if (isDestroyed() || sticker.getCustomEmojiId() == 0) return;
      emojiId = sticker.getCustomEmojiId();
      TdApi.Sticker raw = sticker.getSticker();
      emoji = raw != null ? TD.stickerEmoji(raw) : "😀";
      bindEmoji();
      saveIfEditing();
    }).show();
  }

  // ---- the list

  @Override
  protected boolean needRecyclerBottomInset () {
    return false; // the button sits on the inset; the list ends above the button
  }

  private FrameLayout bottomBar;
  private TextView doneButton;

  @Override
  protected View onCreateView (Context context) {
    FrameLayout wrap = (FrameLayout) super.onCreateView(context);
    // (user 2026-12-04 «кнопку сделать в нашем стиле, прямоугольную»): a bar across the whole width, as «Send» in the share
    // sheet; its colour runs under the navigation bar
    bottomBar = new FrameLayout(context);
    bottomBar.setBackgroundColor(Theme.getColor(ColorId.fillingPositive));
    doneButton = new TextView(context);
    doneButton.setGravity(Gravity.CENTER);
    doneButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    doneButton.setTypeface(Fonts.getRobotoMedium());
    doneButton.setTextColor(Theme.getColor(ColorId.fillingPositiveContent));
    doneButton.setText(Lang.getString(isNew() ? R.string.Tgx101GazetaShelfCreate : R.string.Done));
    doneButton.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff), null, new android.graphics.drawable.ColorDrawable(0xffffffff)));
    doneButton.setOnClickListener(v -> commit());
    bottomBar.addView(doneButton, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(BAR_HEIGHT)));
    wrap.addView(bottomBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    applyInsets();
    return wrap;
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    applyInsets();
  }

  private static final float BAR_HEIGHT = 52f;
  private int barLift = -1;

  private void applyInsets () {
    if (bottomBar == null) return;
    boolean ime = extraBottomInset > extraBottomInsetWithoutIme;
    int lift = ime ? extraBottomInset : 0; // over the keyboard; without it, the bar's colour goes under the navigation bar
    ((FrameLayout.LayoutParams) bottomBar.getLayoutParams()).bottomMargin = lift;
    bottomBar.setPadding(0, 0, 0, ime ? 0 : extraBottomInset);
    bottomBar.requestLayout();
    // (user 2026-12-04 «кнопка „Создать“ после нажатия на поле появляется резко»): it rides up and down with the keyboard
    if (barLift >= 0 && barLift != lift && androidx.core.view.ViewCompat.isAttachedToWindow(bottomBar)) {
      bottomBar.animate().cancel();
      bottomBar.setTranslationY(bottomBar.getTranslationY() + lift - barLift);
      bottomBar.animate().translationY(0f).setDuration(220L).setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR).start();
    }
    barLift = lift;
    CustomRecyclerView list = getRecyclerView();
    if (list != null) {
      list.setClipToPadding(false);
      list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(), extraBottomInset + Screen.dp(BAR_HEIGHT + 8f));
    }
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    Tgx101Gazeta.Shelf shelf = stored();
    if (shelf != null) {
      name = shelf.name;
      emojiId = shelf.emojiId;
      emoji = shelf.emoji;
      folderId = shelf.folderId;
      for (long id : shelf.chatIds) picked.add(id);
    }
    adapter = new SettingsAdapter(this) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent) {
        if (emojiView != null) emojiView.performDestroy(); // a holder made anew: the top built anew from what's typed so far
        return new SettingHolder(buildTop(parent.getContext()));
      }
    };
    recyclerView.setAdapter(adapter);
    List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE));
    adapter.setItems(items, false);
    if (folderId != 0) return; // a folder's collection: its channels are the folder's
    Tgx101Gazeta.allChannels(tdlib, true, all -> {
      if (isDestroyed()) return;
      List<ListItem> list = new ArrayList<>();
      list.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, Lang.getString(R.string.Tgx101GazetaShelfChannels)));
      list.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      boolean first = true;
      for (long chatId : all) {
        if (!first) list.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        first = false;
        list.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR, R.id.btn_tgx101GazetaChannel, 0, tdlib.chatTitle(chatId), picked.contains(chatId)).setLongId(chatId).setLongValue(chatId));
      }
      list.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      list.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.Tgx101GazetaShelfHint));
      // added under the top, never the list replaced: the top's row stays the one on screen
      int at = adapter.getItems().size();
      adapter.getItems().addAll(list);
      adapter.notifyItemRangeInserted(at, list.size());
    });
  }

  @Override
  public void onClick (View v) {
    if (v.getId() != R.id.btn_tgx101GazetaChannel) return;
    ListItem item = (ListItem) v.getTag();
    boolean on = adapter.toggleView(v);
    if (on) picked.add(item.getLongId());
    else picked.remove(item.getLongId());
    saveIfEditing();
  }

  private void fill (Tgx101Gazeta.Shelf shelf) {
    shelf.name = name.trim();
    shelf.emojiId = emojiId;
    shelf.emoji = emojiId != 0 ? emoji : "";
    if (shelf.folderId == 0) {
      long[] arr = new long[picked.size()];
      int i = 0;
      for (long id : picked) arr[i++] = id;
      shelf.chatIds = arr;
    }
  }

  /** a collection that exists keeps each change at once: going back loses nothing */
  private void saveIfEditing () {
    if (isNew() || name.trim().isEmpty()) return;
    List<Tgx101Gazeta.Shelf> all = Tgx101Gazeta.shelves(tdlib);
    int at = getArgumentsStrict();
    if (at >= all.size()) return;
    fill(all.get(at));
    Tgx101Gazeta.setShelves(tdlib, all);
    if (feed != null) feed.shelfChanged(Tgx101Gazeta.activeShelf(tdlib) == at);
  }

  private void commit () {
    if (name.trim().isEmpty()) {
      UI.showToast(R.string.Tgx101GazetaShelfNeedName, android.widget.Toast.LENGTH_SHORT);
      nameField.requestFocus();
      org.thunderdog.challegram.tool.Keyboard.show(nameField);
      return;
    }
    if (isNew()) {
      List<Tgx101Gazeta.Shelf> all = Tgx101Gazeta.shelves(tdlib);
      Tgx101Gazeta.Shelf made = new Tgx101Gazeta.Shelf(name.trim(), 0, null);
      made.color = Tgx101Gazeta.nextShelfColor(all);
      fill(made);
      all.add(made);
      Tgx101Gazeta.setShelves(tdlib, all);
      Tgx101Gazeta.setActiveShelf(tdlib, all.size() - 1); // the feed opens on the new collection
      if (feed != null) feed.shelfChanged(true);
    } else {
      saveIfEditing();
    }
    org.thunderdog.challegram.tool.Keyboard.hide(nameField);
    navigateBack();
  }

  @Override
  public void destroy () {
    super.destroy();
    if (emojiView != null) emojiView.performDestroy();
  }

  /** the reference's empty face with a plus at its upper right, drawn with the header icons' 2 dp line */
  @SuppressLint("ViewConstructor")
  private static final class SmileyPlus extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    SmileyPlus (Context context) {
      super(context);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onDraw (Canvas c) {
      float u = getWidth() / 24f;
      paint.setStrokeWidth(Screen.dp(2.5f));
      paint.setColor(ColorUtils.alphaColor(.55f, Theme.getColor(ColorId.text)));
      // the face: a ring broken at its upper right for the plus
      rect.set(2.5f * u, 3.5f * u, 20.5f * u, 21.5f * u);
      c.drawArc(rect, -15f, 300f, false, paint);
      paint.setStyle(Paint.Style.FILL);
      c.drawCircle(8.6f * u, 10.5f * u, 1.3f * u, paint);
      c.drawCircle(14.4f * u, 10.5f * u, 1.3f * u, paint);
      paint.setStyle(Paint.Style.STROKE);
      rect.set(7.2f * u, 10.2f * u, 15.8f * u, 17.6f * u);
      c.drawArc(rect, 25f, 130f, false, paint);
      // the plus
      c.drawLine(20f * u, 1.5f * u, 20f * u, 7.5f * u, paint);
      c.drawLine(17f * u, 4.5f * u, 23f * u, 4.5f * u, paint);
    }
  }
}
