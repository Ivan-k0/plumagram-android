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
 * File created on 16/01/2023
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.StringUtils;
import tgx.td.Td;

public class ChatFolderIconSelector {

  private final Context context;
  private final Delegate delegate;
  private final View popupView;
  private final GridLayoutManager layoutManager;
  private final @Nullable String selectedIconName;

  private PopupLayout popupLayout;
  private static final float PACKS_HEIGHT = 52f;

  private final int bottomInset;

  public ChatFolderIconSelector (ViewController<?> owner, @Nullable String selectedIconName, boolean isDefault, Delegate delegate) {
    this.context = owner.context();
    this.delegate = delegate;
    this.selectedIconName = selectedIconName;

    List<ListItem> items = new ArrayList<>(TD.ICON_NAMES.length);
    for (String iconName : TD.ICON_NAMES) {
      items.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE, 0, TD.iconByName(iconName, 0), 0).setStringValue(iconName));
    }
    SettingsAdapter popupAdapter = new SettingsAdapter(owner, null, owner) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent) {
        ImageView imageView = new ImageView(parent.getContext()) {
          @Override
          protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
            int size = MeasureSpec.getSize(widthMeasureSpec);
            setMeasuredDimension(size, size);
          }

          @Override
          protected void onDraw (Canvas canvas) {
            ListItem item = (ListItem) getTag();
            String iconName = item.getStringValue();
            if (isSelectedIcon(iconName)) {
              canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, Screen.dp(24f), Paints.fillingPaint(Theme.fillingColor()));
            }
            super.onDraw(canvas);
          }
        };
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        Views.setClickable(imageView);
        imageView.setOnClickListener(v -> {
          ListItem item = (ListItem) imageView.getTag();
          String iconName = item.getStringValue();
          TdApi.ChatFolderIcon icon = !StringUtils.isEmpty(iconName) ? new TdApi.ChatFolderIcon(iconName) : null;
          delegate.onIconClick(icon);
          hide(/* animated */ true);
        });
        RippleSupport.setTransparentSelector(imageView);
        return new SettingHolder(imageView);
      }

      @Override
      protected void setCustom (ListItem item, SettingHolder holder, int position) {
        ImageView imageView = (ImageView) holder.itemView;
        int iconResource = item.getIconResource();
        if (iconResource != 0) {
          imageView.setImageDrawable(Drawables.get(imageView.getResources(), iconResource));
          String iconName = item.getStringValue();
          boolean isSelected = !isDefault && isSelectedIcon(iconName);
          int iconColorId = isSelected ? ColorId.iconActive : ColorId.icon;
          imageView.setColorFilter(Theme.getColor(iconColorId));
          owner.removeThemeListenerByTarget(imageView);
          owner.addThemeFilterListener(imageView, iconColorId);
        } else {
          imageView.setImageDrawable(null);
        }
      }
    };

    layoutManager = new GridLayoutManager(context, computeSpanCount(Screen.currentWidth()));
    popupAdapter.setItems(items, false);
    RecyclerView recyclerView = new RecyclerView(context);
    recyclerView.setLayoutManager(layoutManager);
    recyclerView.setAdapter(popupAdapter);
    // (group 2027-01-02 «опять навигация ведра загораживает интерфейс»): the last rows stood under the navigation bar
    bottomInset = owner.context().getRootView().getSystemInsetsWithoutIme().bottom;
    recyclerView.setPadding(0, 0, 0, bottomInset);
    recyclerView.setClipToPadding(false);
    ViewSupport.setThemedBackground(recyclerView, ColorId.background);

    ShadowView shadowView = new ShadowView(context);
    shadowView.setSimpleTopShadow(true);
    owner.addThemeInvalidateListener(shadowView);

    // TGx101 (user 2026-12-04 «где выбор иконок… плашечку, где мы будем добавлять разные айкон-паки… пузырёк вверху с
    // названием»): the packs as chips above the icons; a tap redraws the grid and every folder tab at once
    android.widget.LinearLayout packs = new android.widget.LinearLayout(context);
    packs.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    packs.setGravity(Gravity.CENTER_VERTICAL);
    packs.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
    ViewSupport.setThemedBackground(packs, ColorId.background);
    // (user 2026-12-07 «убрать только тонкий»): the thin pack is gone — the standard and the bold ones stay
    final int[] packIds = {org.thunderdog.challegram.unsorted.Settings.TGX101_FOLDER_ICONS_STANDARD, org.thunderdog.challegram.unsorted.Settings.TGX101_FOLDER_ICONS_BOLD};
    final String[] packNames = {org.thunderdog.challegram.core.Lang.getString(org.thunderdog.challegram.R.string.Tgx101IconPackStandard), org.thunderdog.challegram.core.Lang.getString(org.thunderdog.challegram.R.string.Tgx101IconPackBold)};
    final android.widget.TextView[] chips = new android.widget.TextView[packIds.length];
    final Runnable paintChips = () -> {
      int current = org.thunderdog.challegram.unsorted.Settings.instance().tgx101FolderIconPack();
      for (int i = 0; i < chips.length; i++) {
        boolean on = packIds[i] == current;
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(Screen.dp(16f));
        int accent = Theme.getColor(ColorId.iconActive);
        bg.setColor(on ? me.vkryl.core.ColorUtils.alphaColor(.16f, accent) : Theme.fillingColor());
        chips[i].setBackground(bg);
        chips[i].setTextColor(on ? accent : Theme.getColor(ColorId.text));
      }
    };
    for (int i = 0; i < packIds.length; i++) {
      final int pack = packIds[i];
      android.widget.TextView chip = new android.widget.TextView(context);
      chip.setText(packNames[i]);
      chip.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
      chip.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoMedium());
      chip.setGravity(Gravity.CENTER);
      chip.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
      chip.setOnClickListener(v -> {
        if (org.thunderdog.challegram.unsorted.Settings.instance().tgx101FolderIconPack() == pack) return;
        org.thunderdog.challegram.unsorted.Settings.instance().setTgx101FolderIconPack(pack);
        for (ListItem item : items) {
          item.setIconRes(TD.iconByName(item.getStringValue(), 0));
        }
        popupAdapter.notifyItemRangeChanged(0, items.size());
        paintChips.run();
        owner.tdlib().settings().tgx101NotifyMainChanged();
      });
      chips[i] = chip;
      android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(32f));
      lp.rightMargin = Screen.dp(8f);
      packs.addView(chip, lp);
    }
    paintChips.run();

    FrameLayoutFix popupView = new FrameLayoutFix(context);
    popupView.addView(shadowView, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(7f), Gravity.TOP));
    popupView.addView(packs, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(PACKS_HEIGHT), Gravity.TOP, 0, Screen.dp(7f), 0, 0));
    popupView.addView(recyclerView, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP, 0, Screen.dp(7f + PACKS_HEIGHT), 0, 0));
    popupView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    this.popupView = popupView;
  }

  public void show () {
    int itemCount = layoutManager.getItemCount();
    int spanCount = layoutManager.getSpanCount();
    int rowCount = (itemCount + spanCount - 1) / spanCount;
    int popupHeight = rowCount * (Screen.currentWidth() / spanCount) + Screen.dp(7f + PACKS_HEIGHT) + bottomInset;

    popupLayout = new PopupLayout(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        int popupWidth = getDefaultSize(Screen.currentWidth(), widthMeasureSpec);
        layoutManager.setSpanCount(computeSpanCount(popupWidth));
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      }
    };
    popupLayout.init(true);
    popupLayout.setShowListener(popup -> delegate.onShow());
    popupLayout.setDismissListener(popup -> delegate.onDismiss());
    popupLayout.setHideKeyboard();
    popupLayout.setNeedRootInsets();
    popupLayout.showSimplePopupView(popupView, popupHeight);
  }

  public void hide (boolean animated) {
    if (popupLayout != null) {
      popupLayout.hideWindow(animated);
      popupLayout = null;
    }
  }

  private int computeSpanCount (int width) {
    int itemSize = Screen.dp(56f);
    return Math.max(width / itemSize, 3);
  }

  private boolean isSelectedIcon (@Nullable String iconName) {
    return isSameIcon(selectedIconName, iconName);
  }

  private static boolean isSameIcon (@Nullable String a, @Nullable String b) {
    return StringUtils.equalsOrBothEmpty(a, b) || (isFolderIcon(a) && isFolderIcon(b));
  }

  private static boolean isFolderIcon (@Nullable String iconName) {
    return StringUtils.isEmpty(iconName) || "Custom".equals(iconName);
  }

  public interface Delegate {
    void onIconClick (@Nullable TdApi.ChatFolderIcon icon);

    default void onShow () {}

    default void onDismiss () {}
  }

  public static ChatFolderIconSelector show (ViewController<?> owner, TdApi.ChatFolder chatFolder, Delegate delegate) {
    TdApi.ChatFolderIcon icon = chatFolder.icon;
    boolean isDefault = false;
    if (Td.isEmpty(icon)) {
      icon = owner.tdlib().chatFolderIcon(chatFolder);
      isDefault = true;
    }
    return show(owner, icon, isDefault, delegate);
  }

  public static ChatFolderIconSelector show (ViewController<?> owner, @Nullable TdApi.ChatFolderIcon selectedIcon, boolean isDefault, Delegate delegate) {
    String iconName = selectedIcon != null && !StringUtils.isEmpty(selectedIcon.name) ? selectedIcon.name : null;
    ChatFolderIconSelector selector = new ChatFolderIconSelector(owner, iconName, isDefault || StringUtils.isEmpty(iconName), delegate);
    selector.show();
    return selector;
  }
}
