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
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.CallSuper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.attach.CustomItemAnimator;
import org.thunderdog.challegram.component.attach.MediaToReplacePickerManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.helper.LinkPreview;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.ListManager;
import org.thunderdog.challegram.telegram.MessageListManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.telegram.TdlibMessageViewer;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.SettingHolder;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;
import tgx.td.MessageId;

public class PinnedMessagesBar extends ViewGroup implements Destroyable, MessageListManager.ChangeListener, View.OnClickListener {
  private CustomRecyclerView recyclerView;
  private SettingsAdapter messagesAdapter;
  private TdlibMessageViewer.Viewport messageViewport;
  private CollapseButton collapseButton;
  private TopBarView showAllButton;

  private boolean animationsDisabled;

  private class CollapseButton extends View {
    public CollapseButton (Context context) {
      super(context);
    }

    @Override
    protected void onDraw (Canvas c) {
      if (tgx101Compact) { // approved mockup «Значок закрепов», 2 with 2а's lines (user 2026-10-19): a bulleted list, lines getting
        // shorter — opens the screen with all pinned messages
        int color = tgx101OnHeader ? Theme.getColor(ColorId.headerIcon) : Theme.iconColor();
        float cx = getPaddingLeft() + (getMeasuredWidth() - getPaddingLeft() - getPaddingRight()) / 2f, cy = getMeasuredHeight() / 2f;
        float u = Screen.dp(22f) / 24f, x0 = cx - 12f * u, y0 = cy - 12f * u; // the mockup's 24-unit grid
        android.graphics.Paint paint = Paints.fillingPaint(color);
        android.graphics.RectF rect = Paints.getRectF();
        // variant А (user 2026-10-19): no bullets — round dots under the header's ⋮ read as a second «more»
        float[] widths = {16f, 12f, 8f};
        for (int i = 0; i < 3; i++) {
          float y = y0 + (7f + 5f * i) * u;
          rect.set(x0 + 4f * u, y - .95f * u, x0 + (4f + widths[i]) * u, y + .95f * u);
          c.drawRoundRect(rect, .95f * u, .95f * u, paint);
        }
        return;
      }
      DrawAlgorithms.drawCollapse(c, getPaddingLeft() + (getMeasuredWidth() - getPaddingLeft() - getPaddingRight()) / 2f, getMeasuredHeight() / 2f, tgx101OnHeader ? Theme.getColor(ColorId.headerIcon) : Theme.iconColor(), isExpanded.getFloatValue(), 1f - canExpand.getFloatValue());
    }
  }

  private int lastKnownViewHeight;

  private final RecyclerView.ItemAnimator itemAnimator = new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  private final boolean reverseLayout;

  // TGx101 (group 2026-11-03 20:59, screenshot: «в поле цитаты тоже действует наш дизайн тонкой полоски»; then «я просил
  // только тонкую линию»): the reply bar over the field has the bubble reply's thin 1.5 dp line instead of the 3 dp one
  private boolean tgx101ThinLine;

  public void tgx101SetThinLine (boolean thin) {
    this.tgx101ThinLine = thin;
    invalidate();
  }

  public PinnedMessagesBar (@NonNull Context context, boolean reverseLayout) {
    super(context);

    this.reverseLayout = reverseLayout;

    showAllButton = new TopBarView(context);
    showAllButton.setAlpha(0f);
    showAllButton.setCanDismiss(true);
    showAllButton.setDismissListener(barView -> {
      if (messageListener != null) {
        messageListener.onDismissRequest(this);
      }
    });
    showAllButton.setItems(new TopBarView.Item(R.id.btn_showPinnedMessage, R.string.ShowPinnedList, v -> {
      if (messageListener != null) {
        messageListener.onShowAllRequest(this);
      }
    }));
    showAllButton.setLayoutParams(new ViewGroup.LayoutParams(LayoutParams.MATCH_PARENT, Screen.dp(36f)));
    addView(showAllButton);

    recyclerView = (CustomRecyclerView) Views.inflate(context, R.layout.recycler_custom, null);
    recyclerView.setItemAnimator(itemAnimator);
    recyclerView.setOverScrollMode(Config.HAS_NICE_OVER_SCROLL_EFFECT ? RecyclerView.OVER_SCROLL_IF_CONTENT_SCROLLS : RecyclerView.OVER_SCROLL_NEVER);
    recyclerView.setVerticalScrollBarEnabled(false);
    Views.setScrollBarPosition(recyclerView);
    recyclerView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, reverseLayout));
    org.thunderdog.challegram.U.tgx101BeforeEachFrame(recyclerView, () -> {
      tgx101ApplyDrum();
      return true;
    });
    recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
      @Override
      public void onDrawOver (@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        if (messagesAdapter.getItems().isEmpty()) {
          setOverScrollDisabled(true);
          return;
        }

        int viewportHeight = getRecyclerHeight();

        int itemHeight = tgx101ItemHeight();
        int scrollItemCount = messageList != null ? messageList.getTotalCount() : messagesAdapter.getItems().size();
        if (scrollItemCount <= 0) {
          setOverScrollDisabled(true);
          return;
        }

        final float alpha = 1f;

        //

        final int defaultFillColor = ColorUtils.alphaColor(alpha, tgx101OnHeader ? Theme.headerTextColor() : Theme.chatVerticalLineColor());
        final int defaultBackgroundColor = ColorUtils.alphaColor(.3f * alpha, defaultFillColor);

        //

        final float visibleItemCount = Math.min(scrollItemCount, (float) viewportHeight / (float) itemHeight);

        //

        float focusPosition = getFocusPosition();
        if (!reverseLayout) {
          focusPosition = scrollItemCount - 1 - focusPosition;
        }

        //

        final int lineX = Screen.dp(10f);
        final float strokeWidth = tgx101ThinLine && !tgx101OnHeader ? Screen.dp(.75f) : Screen.dp(1.5f);
        final int outerSpacing = Screen.dp(6f); // spacing before the first and the last item
        final int minSpacingBetweenItems = Screen.dp(3f);
        final float lineStartX = lineX - strokeWidth;
        final float lineEndX = lineX + strokeWidth;

        final int maxLineHeight = itemHeight - outerSpacing * 2;
        final int minLineHeight = (maxLineHeight - minSpacingBetweenItems * 3) / 4;

        final int lineHeight = Math.min(maxLineHeight, Math.max(minLineHeight, ((viewportHeight - outerSpacing * 2 - minSpacingBetweenItems * (scrollItemCount - 1))) / scrollItemCount));
        final int spacingBetweenItems = scrollItemCount <= 1 ? 0 : MathUtils.fromTo(minSpacingBetweenItems, outerSpacing * 2, (visibleItemCount - 1) / (float) (scrollItemCount - 1));

        final int visibleLineCount = Math.min(scrollItemCount, viewportHeight / lineHeight + 1);

        final float scrollFactor = scrollItemCount == visibleItemCount ? 1f : focusPosition / (scrollItemCount - visibleItemCount);

        final int fromPosition = Math.max(0, (int) (focusPosition - Math.ceil(visibleLineCount * scrollFactor)));
        final int toPosition = Math.min(scrollItemCount, (int) Math.ceil(focusPosition) + visibleLineCount + 1);

        setOverScrollDisabled(fromPosition == 0 && toPosition == scrollItemCount);

        RectF rectF = Paints.getRectF();
        // TGx101 (user 2026-10-18 «полоски закреплённых вылазят за пределы плашки»): in the floating capsule (3 dp in from
        // the bar's top and bottom, rounded) the scrolling lines are cut where the capsule is
        int tgx101Save = -1;
        if (tgx101Transparent) {
          tgx101Save = c.save();
          c.clipRect(0, outerSpacing, parent.getMeasuredWidth(), viewportHeight - outerSpacing);
        }

        float lineScrollY = Math.max(0, lineHeight * scrollItemCount + spacingBetweenItems * (scrollItemCount - 1) + outerSpacing * 2 - viewportHeight);

        float lineBeginY = viewportHeight - outerSpacing + lineScrollY * scrollFactor;

        for (int position = fromPosition; position < toPosition; position++) {
          float lineEndY = lineBeginY - (float) Math.ceil((lineHeight + spacingBetweenItems) * position);
          float lineStartY = lineEndY - lineHeight;

          int dataPosition;
          if (reverseLayout) {
            dataPosition = position;
          } else {
            dataPosition = scrollItemCount - 1 - position;
          }
          Entry entry = null;
          if (messagesAdapter != null && dataPosition >= 0 && dataPosition < messagesAdapter.getItemCount()) {
            entry = (Entry) messagesAdapter.getItems().get(dataPosition).getData();
          }
          final int fillColor, backgroundColor;
          if (entry != null && entry.accentColor != null && !tgx101OnHeader) {
            fillColor = ColorUtils.alphaColor(alpha, entry.accentColor.getVerticalLineColor());
            backgroundColor = ColorUtils.alphaColor(.3f * alpha, fillColor);
          } else {
            fillColor = defaultFillColor;
            backgroundColor = defaultBackgroundColor;
          }

          boolean isFull = focusPosition == position || (position > (int) focusPosition && position < (int) (focusPosition + visibleItemCount));

          rectF.set(lineStartX, lineStartY, lineEndX, lineEndY);
          c.drawRoundRect(rectF, strokeWidth, strokeWidth, Paints.fillingPaint(isFull ? fillColor : backgroundColor));

          if (!isFull) {
            if (position == (int) focusPosition && focusPosition > position) {
              rectF.set(lineStartX, lineStartY, lineEndX, lineEndY + (lineStartY - lineEndY) * (focusPosition - (float) position));
              c.drawRoundRect(rectF, strokeWidth, strokeWidth, Paints.fillingPaint(fillColor));
            } else {
              float remain = focusPosition + visibleItemCount - position;
              if (remain > 0f && remain < 1f) {
                rectF.set(lineStartX, lineEndY + (lineStartY - lineEndY) * remain, lineEndX, lineEndY);
                c.drawRoundRect(rectF, strokeWidth, strokeWidth, Paints.fillingPaint(fillColor));
              }
            }
          }
        }

        if (tgx101Save != -1) c.restoreToCount(tgx101Save);
        if (!tgx101Transparent) { // the floating capsule has its own edge
          c.drawRect(0, parent.getMeasuredHeight() - Screen.separatorSize(), parent.getMeasuredWidth(), parent.getMeasuredHeight(), Paints.fillingPaint(ColorUtils.alphaColor(getExpandFactor() * MathUtils.clamp(focusPosition), Theme.separatorColor())));
        }
      }
    });
    addView(recyclerView);

    collapseButton = new CollapseButton(context);
    collapseButton.setOnClickListener(v -> {
      if (tgx101Compact) { // TGx101: straight to the screen with all pinned messages, as in the official app
        if (messageListener != null) messageListener.onShowAllRequest(this);
        return;
      }
      if (canExpand.getValue() || isExpanded.getValue()) {
        isExpanded.toggleValue(true);
      } else {
        if (messageListener != null) {
          messageListener.onDismissRequest(this);
        }
      }
    });
    collapseButton.setOnLongClickListener(v -> { // TGx101: the old «hide» stays on a long press
      if (!tgx101Compact || messageListener == null) return false;
      messageListener.onDismissRequest(this);
      return true;
    });
    collapseButton.setBackgroundResource(R.drawable.bg_btn_header);
    Views.setClickable(collapseButton);
    addView(collapseButton);

    // before the background: on old Androids (4.2) a background put on a view that draws nothing marks it «draws only its
    // background», and taking that background away (tgx101SetTransparent) then turned onDraw off — the bar had no colour
    // under it and the messages showed through
    setWillNotDraw(false);
    ViewSupport.setThemedBackground(this, ColorId.filling, null);
    ViewSupport.setThemedBackground(recyclerView, ColorId.filling, null);
    setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  private boolean ignoreAlbums;

  public void setIgnoreAlbums (boolean ignoreAlbums) {
    this.ignoreAlbums = ignoreAlbums;
  }

  private boolean noEmptyProgress;

  public void setNoEmptyProgress () {
    this.noEmptyProgress = true;
  }

  public void setCollapseButtonVisible (boolean isVisible) {
    collapseButton.setVisibility(isVisible ? View.VISIBLE : View.GONE);
    updateContentInsets();
  }

  public void setAnimationsDisabled (boolean animationsDisabled) {
    if (this.animationsDisabled != animationsDisabled) {
      this.animationsDisabled = animationsDisabled;
      recyclerView.setItemAnimator(animationsDisabled ? null : itemAnimator);
    }
  }

  public boolean areAnimationsDisabled () {
    return animationsDisabled;
  }

  // TGx101: inside the floating field's reply bar — see-through, the bar under it draws the field's blurred filling
  private boolean tgx101Transparent;

  public void tgx101SetTransparent () {
    tgx101Transparent = true;
    setBackground(null);
    recyclerView.setBackground(null);
  }

  /** what it stands on, for the strip beside the chat on a phone on its side; 0 — a capsule, nothing to go on with */
  public int tgx101SideColor () {
    return tgx101HeaderFill ? Theme.headerColor() : !tgx101Transparent && getBackground() instanceof org.thunderdog.challegram.FillingDrawable ? Theme.fillingColor() : 0;
  }

  // TGx101 (approved mockup «Шапка как одно целое», 1): a row of the header's veil — no background of its own, the header's
  // colours, a thin line under it
  private boolean tgx101OnHeader;
  // one line without the sender's name and the list button that opens all pinned messages (user 2026-10-19 — kept when the
  // see-through header was switched off: the capsule gets them too)
  private boolean tgx101Compact;

  public void tgx101SetCompact () {
    tgx101Compact = true;
  }

  private int tgx101ItemHeight () {
    return tgx101Compact ? Screen.dp(tgx101OnHeader ? MessagePreviewView.TGX101_ONE_LINE_HEIGHT : MessagePreviewView.TGX101_TWO_LINE_HEIGHT) : SettingHolder.measureHeightForType(ListItem.TYPE_MESSAGE_PREVIEW);
  }

  public void tgx101SetOnHeader () {
    tgx101OnHeader = true;
    tgx101Compact = true;
    tgx101SetTransparent();
  }

  // TGx101 (user 2026-11-27 «плашку закрепа красить в цвет шапки, чтобы это было как одно целое, с тоненькой
  // разделительной полосой»): a row of the header — its colour under it, its text colours, a thin line between them
  private boolean tgx101HeaderFill;

  public void tgx101SetHeaderColored () {
    tgx101SetOnHeader();
    tgx101HeaderFill = true;
  }

  // TGx101: in the header's rows the bar slides up out of its own place (0 — in place, 1 — gone) and doesn't take touches
  private float tgx101Slide;

  public void tgx101SetSlide (float slide) {
    if (tgx101Slide == slide) return;
    tgx101Slide = slide;
    setAlpha(1f - slide);
    invalidate();
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent e) {
    return tgx101Slide < .5f && super.dispatchTouchEvent(e);
  }

  @Override
  public void draw (Canvas c) {
    if (tgx101Slide == 0f) {
      super.draw(c);
      return;
    }
    int save = c.save();
    c.clipRect(0, 0, getWidth(), getHeight());
    c.translate(0, -getHeight() * tgx101Slide);
    super.draw(c);
    c.restoreToCount(save);
  }

  @Override
  protected void onDraw (Canvas c) {
    if (tgx101HeaderFill) {
      int h = getRecyclerHeight();
      c.drawRect(0, 0, getMeasuredWidth(), h, Paints.fillingPaint(Theme.headerColor()));
      // the thin line between the header and the bar
      c.drawRect(0, 0, getMeasuredWidth(), Math.max(1, Screen.dp(.5f)), Paints.fillingPaint(ColorUtils.alphaColor(.16f, Theme.headerTextColor())));
    } else if (tgx101OnHeader) {
      int h = getRecyclerHeight();
      c.drawRect(0, h - Math.max(1, Screen.dp(.5f)), getMeasuredWidth(), h, Paints.fillingPaint(ColorUtils.alphaColor(.14f, Theme.headerTextColor())));
    }
    if (tgx101Transparent) return;
    c.drawRect(0, getRecyclerHeight(), getMeasuredWidth(), getMeasuredHeight(), Paints.fillingPaint(Theme.fillingColor()));
  }

  private int getContentInset () {
    return collapseButton.getVisibility() == View.VISIBLE ? Screen.dp(28f) : 0;
  }

  private float getFocusPosition () {
    int viewportHeight = recyclerView.getMeasuredHeight();
    int itemHeight = tgx101ItemHeight();
    int childCount = recyclerView.getChildCount();
    for (int i = 0; i < childCount; i++) {
      View view = recyclerView.getChildAt(i);
      if (view instanceof MessagePreviewView) {
        int adapterPosition = recyclerView.getChildAdapterPosition(view);
        if (adapterPosition != RecyclerView.NO_POSITION) {
          int scrollY;
          if (reverseLayout) {
            scrollY = view.getBottom() - viewportHeight;
          } else {
            scrollY = -view.getTop();
          }
          return adapterPosition + (float) scrollY / (float) itemHeight;
        }
      }
    }
    return 0f;
  }

  private void updateContentInsets () {
    float focusPosition = getFocusPosition();
    final float collapse = 1f - getExpandFactor();
    final int contentInset = getContentInset();
    for (int i = 0; i < recyclerView.getChildCount(); i++) {
      View view = recyclerView.getChildAt(i);
      if (view instanceof MessagePreviewView) {
        int adapterPosition = recyclerView.getChildAdapterPosition(view);
        if (adapterPosition != RecyclerView.NO_POSITION) {
          updateContentInset((MessagePreviewView) view, adapterPosition, focusPosition, contentInset, collapse);
        }
      }
    }
  }

  private boolean overScrollDisabled;

  private void setOverScrollDisabled (boolean isDisabled) {
    if (this.overScrollDisabled != isDisabled) {
      this.overScrollDisabled = isDisabled;
      recyclerView.setOverScrollMode(isDisabled ? RecyclerView.OVER_SCROLL_NEVER : RecyclerView.OVER_SCROLL_IF_CONTENT_SCROLLS);
    }
  }

  @CallSuper
  protected void onViewportChanged () {
    updateContentInsets();
  }

  private final FactorAnimator.Target animationTarget = new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      checkHeight();
      recyclerView.invalidate();
      collapseButton.invalidate();
      showAllButton.setAlpha(getExpandFactor());
    }

    @Override
    public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
      if (id == 1 && finalFactor == 0f) {
        isExpanded.setValue(false, false);
      }
    }
  };
  private final BoolAnimator canExpand = new BoolAnimator(1, animationTarget, AnimatorUtils.DECELERATE_INTERPOLATOR, 120l);
  private final BoolAnimator isExpanded = new BoolAnimator(0, animationTarget, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  private void checkHeight () {
    int newHeight = getTotalHeight();
    if (newHeight != lastKnownViewHeight) {
      lastKnownViewHeight = newHeight;
      requestLayout();
      onViewportChanged();

      float expand = getExpandFactor();
      if (expand == 1f || expand == 0f) {
        updateContentInsets();
      }
    }
  }

  private float getExpandFactor () {
    return isExpanded.getFloatValue() * canExpand.getFloatValue();
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    int newHeight = getTotalHeight();
    super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(newHeight, MeasureSpec.EXACTLY));
    int horizontalPadding = getPaddingLeft() + getPaddingRight();
    if (horizontalPadding != 0) {
      int width = getDefaultSize(getSuggestedMinimumWidth(), widthMeasureSpec) - horizontalPadding;
      widthMeasureSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY);
    }
    recyclerView.measure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(getRecyclerHeight(), MeasureSpec.EXACTLY));
    showAllButton.measure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(Screen.dp(36f), MeasureSpec.EXACTLY));

    collapseButton.measure(MeasureSpec.makeMeasureSpec(Screen.dp(40f), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(MathUtils.fromTo(tgx101ItemHeight(), Screen.dp(36f), getExpandFactor()), MeasureSpec.EXACTLY));
    if (newHeight != lastKnownViewHeight) {
      lastKnownViewHeight = newHeight;
      onViewportChanged();
    }
  }

  @Override
  protected void onLayout (boolean changed, int l, int t, int r, int b) {
    l += getPaddingLeft();
    r -= getPaddingRight();
    showAllButton.layout(l, b - Screen.dp(36f), r, b);
    recyclerView.layout(l, t, r, getRecyclerHeight());
    collapseButton.layout(r - collapseButton.getMeasuredWidth(), b - collapseButton.getMeasuredHeight(), r, b);
  }

  private void updateContentInset (MessagePreviewView view, int position) {
    updateContentInset(view, position, getFocusPosition(), getContentInset(), 1f - getExpandFactor());
  }

  private void updateContentInset (MessagePreviewView view, int position, float focusPosition, int contentInset, float collapse) {
    view.tgx101SetPeekNames(true); // TGx101 «Не подглядывай!»: the names in the pinned messages blurred too
    if (contentInset == 0) {
      view.setContentInset(0);
      return;
    }
    int inset = collapse == 1f ?
      contentInset :
      collapse == 0f ? 0 :
        Math.round((float) contentInset * (1f - MathUtils.clamp(Math.abs((float) position - focusPosition))) * collapse);
    view.setContentInset(inset);
  }

  public void initialize (@NonNull ViewController<?> viewController) {
    messageViewport = viewController.tdlib().messageViewer().createViewport(new TdApi.MessageSourceSearch(), viewController);
    messagesAdapter = new SettingsAdapter(viewController, this, viewController) {
      @Override
      public org.thunderdog.challegram.ui.SettingHolder onCreateViewHolder (@androidx.annotation.NonNull ViewGroup parent, int viewType) {
        org.thunderdog.challegram.ui.SettingHolder holder = super.onCreateViewHolder(parent, viewType);
        if (viewType == ListItem.TYPE_PROGRESS) {
          // TGx101 (2026-12-27): on a slow network the full-size ring was cut by the bar, which is lower than it
          ((org.thunderdog.challegram.widget.ProgressComponentView) holder.itemView).initBig(1f);
        }
        return holder;
      }

      @Nullable
      @Override
      protected View createModifiedView (ViewGroup parent, int viewType, View view) {
        if (viewType == ListItem.TYPE_MESSAGE_PREVIEW && tgx101Compact) {
          // the capsule: the name over the text (mockup «Закреп с именем», А); on the see-through header — one line
          if (tgx101OnHeader) {
            ((MessagePreviewView) view).tgx101SetOneLine(true);
          } else {
            ((MessagePreviewView) view).tgx101SetTwoLine(true);
          }
        }
        if (viewType == ListItem.TYPE_MESSAGE_PREVIEW && tgx101OnHeader) {
          ((MessagePreviewView) view).tgx101SetOnHeader(true);
        }
        if (viewType == ListItem.TYPE_MESSAGE_PREVIEW && messageListener != null) {
          messageListener.onCreateMessagePreview(PinnedMessagesBar.this, (MessagePreviewView) view);
        }
        return null;
      }

      @Override
      protected void setMessagePreview (ListItem item, int position, MessagePreviewView previewView) {
        Entry data = (Entry) item.getData();
        if (data.isLinkPreview()) {
          LinkPreview linkPreview = data.linkPreviewContext.getLinkPreview(data.linkPreviewUrl);
          previewView.setLinkPreview(linkPreview, (v, currentLinkPreview) -> {
            if (messageListener != null && messageListener.onToggleLargeMedia(PinnedMessagesBar.this, v, data.linkPreviewContext, currentLinkPreview)) {
              v.updateShowSmallMedia(true);
            }
          });
        } else if (data.isMessage()) {
          TdApi.Message message = data.message;
          TdApi.InputTextQuote quote = data.quote;
          int options = ignoreAlbums ? MessagePreviewView.Options.IGNORE_ALBUM_REFRESHERS : MessagePreviewView.Options.NONE;
          if (messageList != null) {
            // Pinned messages bar: a tap anywhere acts on the bar, links inside aren't clickable.
            options |= MessagePreviewView.Options.NO_TEXT_CLICKS;
          }
          previewView.tgx101SetTitleChip(tgx101TitleChip);
          previewView.setMessage(message, quote, new TdApi.SearchMessagesFilterPinned(), item.getStringValue(), options, data.localPickedFile);
          if (messageList == null) {
            // override message preview
            MessageId highlightMessageId;
            //noinspection ConstantConditions
            if (data.tdlib.isChannelAutoForward(message) && message.forwardInfo.source != null && message.forwardInfo.source.chatId == contextChatId) {
              highlightMessageId = new MessageId(message.forwardInfo.source);
            } else {
              highlightMessageId = new MessageId(message.chatId, message.id);
            }
            previewView.setPreviewChatId(null, highlightMessageId.getChatId(), null, highlightMessageId, null);
          }
          if (messageListener != null) {
            messageListener.onMessageDisplayed(PinnedMessagesBar.this, previewView, message);
          }
        } else {
          throw new UnsupportedOperationException();
        }
        updateContentInset(previewView, position);
      }

      @Override
      public void onViewAttachedToWindow (SettingHolder holder) {
        super.onViewAttachedToWindow(holder);
        if (holder.itemView instanceof MessagePreviewView) {
          int position = holder.getBindingAdapterPosition();
          updateContentInset((MessagePreviewView) holder.itemView, position);
        }
      }
    };
    if (noEmptyProgress) {
      messagesAdapter.setNoEmptyProgress();
    }
    recyclerView.setAdapter(messagesAdapter);
    recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
        if (manager != null && newState == RecyclerView.SCROLL_STATE_IDLE) {
          int firstVisiblePosition = manager.findFirstVisibleItemPosition();
          if (firstVisiblePosition != RecyclerView.NO_POSITION) {
            View view = manager.findViewByPosition(firstVisiblePosition);
            if (view != null) {
              if (reverseLayout) {
                int offsetY = Math.max(0, view.getBottom() - recyclerView.getMeasuredHeight());
                if (offsetY != 0) {
                  if (offsetY > view.getMeasuredHeight() / 2) {
                    recyclerView.smoothScrollBy(0, offsetY - view.getMeasuredHeight());
                  } else {
                    recyclerView.smoothScrollBy(0, offsetY);
                  }
                }
              } else {
                int offsetY = Math.min(0, view.getTop());
                if (offsetY != 0) {
                  if (-offsetY > view.getMeasuredHeight() / 2) {
                    recyclerView.smoothScrollBy(0, view.getMeasuredHeight() + offsetY);
                  } else {
                    recyclerView.smoothScrollBy(0, offsetY);
                  }
                }
              }
            }
          }
        }
      }

      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
        if (manager != null) {
          int lastVisiblePosition = manager.findLastVisibleItemPosition();
          int firstVisiblePosition = manager.findFirstVisibleItemPosition();
          if (messageList != null && dy != 0) {
            if (lastVisiblePosition != RecyclerView.NO_POSITION && lastVisiblePosition + 15 >= messageList.getCount()) {
              messageList.loadItems(false, null);
            } else if (firstVisiblePosition != RecyclerView.NO_POSITION && firstVisiblePosition - 5 <= 0) {
              messageList.loadItems(true, null);
            }
          }

          int focusIndex = firstVisiblePosition;
          View view = manager.findViewByPosition(firstVisiblePosition);
          if (view != null) {
            if (reverseLayout) {
              int offsetY = Math.max(0, view.getBottom() - recyclerView.getMeasuredHeight());
              if (offsetY > view.getMeasuredHeight() / 2) {
                focusIndex++;
              }
            } else {
              int offsetY = Math.min(0, view.getTop());
              if (-offsetY > view.getMeasuredHeight() / 2) {
                focusIndex++;
              }
            }
          }
          setFocusIndex(focusIndex);
        }
        float expand = getExpandFactor();
        if (expand > 0f && expand < 1f) {
          updateContentInsets();
        }
      }
    });
    viewController.tdlib().ui().attachViewportToRecyclerView(messageViewport, recyclerView);
    viewController.addThemeInvalidateListener(this);
    viewController.addThemeInvalidateListener(recyclerView);
    viewController.addThemeInvalidateListener(collapseButton);
    showAllButton.addThemeListeners(viewController);
  }

  private int focusIndex = RecyclerView.NO_POSITION;

  private void setFocusIndex (int focusIndex) {
    if (this.focusIndex != focusIndex) {
      this.focusIndex = focusIndex;
      ListItem item = messagesAdapter.getItem(focusIndex);
      if (item != null) {
        Entry entry = (Entry) item.getData();
        if (entry.isLinkPreview()) {
          messageListener.onSelectLinkPreviewUrl(this, entry.linkPreviewContext, entry.linkPreviewUrl);
        }
      }
    }
  }

  public interface MessageListener {
    void onMessageClick (PinnedMessagesBar view, TdApi.Message message, @Nullable TdApi.InputTextQuote quote);
    default void onSelectLinkPreviewUrl (PinnedMessagesBar view, MessagesController.MessageInputContext messageContext, String url) { }
    default boolean onToggleLargeMedia (PinnedMessagesBar view, MessagePreviewView previewView, MessagesController.MessageInputContext messageContext, LinkPreview linkPreview) {
      return false;
    }
    default void onDismissRequest (PinnedMessagesBar view) { }
    default void onShowAllRequest (PinnedMessagesBar view) { }
    default void onCreateMessagePreview (PinnedMessagesBar view, MessagePreviewView previewView) { }
    default void onMessageDisplayed (PinnedMessagesBar view, MessagePreviewView previewView, TdApi.Message message) { }
  }

  private MessageListener messageListener;

  public void setMessageListener (MessageListener messageListener) {
    this.messageListener = messageListener;
  }

  @Override
  public void onClick (View v) {
    if (v.getId() == R.id.message) {
      ListItem item = ((ListItem) v.getTag());
      Entry entry = (Entry) item.getData();
      if (messageListener != null) {
        if (entry.isLinkPreview()) {
          messageListener.onSelectLinkPreviewUrl(this, entry.linkPreviewContext, entry.linkPreviewUrl);
        } else if (entry.isMessage()) {
          tgx101LastTap = android.os.SystemClock.uptimeMillis();
          messageListener.onMessageClick(this, entry.message, entry.quote);
          if (messageList != null && !isExpanded.getValue()) {
            // Like the official app: each tap on the collapsed bar jumps to the shown
            // pinned message and then moves the bar on to the next (older) one.
            showNextPinnedMessage(recyclerView.getChildAdapterPosition(v));
          }
        } else {
          // TODO
        }
      }
    }
  }

  private long tgx101LastTap;

  /**
   * TGx101 (user video 2026-10-20 20:01 «закреп возвращается назад с рывками… нужна плавная анимация, лучше как барабан,
   * везде при взаимодействии с закрепом»): one even roll of one row — a far target is first stood next to at once —
   * and the rows turn over the bar's edge like a drum (see {@link #tgx101ApplyDrum()}).
   */
  private void tgx101RollTo (int target) {
    LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
    if (manager == null || target < 0 || target >= messagesAdapter.getItemCount()) return;
    recyclerView.stopScroll();
    int current = manager.findFirstCompletelyVisibleItemPosition();
    if (current == RecyclerView.NO_POSITION) current = manager.findFirstVisibleItemPosition();
    if (current == target) return;
    if (current != RecyclerView.NO_POSITION && Math.abs(target - current) > 1) {
      manager.scrollToPositionWithOffset(target > current ? target - 1 : target + 1, 0);
    }
    final int itemHeight = tgx101ItemHeight();
    androidx.recyclerview.widget.LinearSmoothScroller scroller = new androidx.recyclerview.widget.LinearSmoothScroller(getContext()) {
      @Override
      protected int calculateTimeForScrolling (int dx) {
        // (user 2026-10-24, video: «у нас не идеально» — two blurred, skewed rows at once for a third of a second) quicker
        return Math.max(60, Math.min(300, Math.round(240f * dx / Math.max(1, itemHeight))));
      }

      @Override
      protected int calculateTimeForDeceleration (int dx) {
        return calculateTimeForScrolling(dx); // an even roll that settles, no fast start
      }

      @Override
      protected int getVerticalSnapPreference () {
        return SNAP_TO_START;
      }
    };
    scroller.setTargetPosition(target);
    recyclerView.post(() -> manager.startSmoothScroll(scroller));
  }

  /** the collapsed bar's rows turn over its top and bottom edges as the faces of a drum */
  private void tgx101ApplyDrum () {
    final boolean drum = tgx101Compact && getExpandFactor() == 0f;
    final int height = recyclerView.getHeight();
    final float center = height / 2f;
    for (int i = 0; i < recyclerView.getChildCount(); i++) {
      View view = recyclerView.getChildAt(i);
      if (!drum || view.getHeight() == 0) {
        if (view.getRotationX() != 0f) view.setRotationX(0f);
        if (view.getAlpha() != 1f) view.setAlpha(1f);
        continue;
      }
      float d = ((view.getTop() + view.getBottom()) / 2f - center) / view.getHeight(); // −1 above … 0 shown … 1 below
      d = Math.max(-1f, Math.min(1f, d));
      float rotation = -d * 35f; // half the turn: less of the «italic» smear
      float alpha = Math.max(0f, 1f - Math.abs(d) * 1.7f); // the leaving row is gone by mid-way, the rows hardly overlap
      // (diag 2026-11-14 19:53: an idle chat drew 120 frames a second, «CustomRecyclerView in» the pinned bar ×362 in 3 s):
      // setCameraDistance asks for a new frame every time, changed or not — set from the pre-draw, it fed itself a frame
      // forever (70 % of a core). Only when it really changes, and the pivots likewise
      float camera = view.getHeight() * 24f; // getCameraDistance gives back what setCameraDistance was given
      if (Math.abs(view.getCameraDistance() - camera) > 1f) view.setCameraDistance(camera);
      float px = view.getWidth() / 2f, py = d > 0 ? 0 : view.getHeight(); // turns about the edge it shares with the bar
      if (view.getPivotX() != px) view.setPivotX(px);
      if (view.getPivotY() != py) view.setPivotY(py);
      if (Math.abs(view.getRotationX() - rotation) > .05f) view.setRotationX(rotation);
      if (Math.abs(view.getAlpha() - alpha) > .005f) view.setAlpha(alpha);
    }
  }

  /**
   * TGx101 (user 2026-10-20 15:57): as in the official app, the collapsed row shows the pinned message nearest above
   * where the chat stands — scrolling down the chat brings the newer pinned ones, up the older. Not right after a tap
   * on the row: the tap's jump and «next» go first.
   */
  public void tgx101FollowChat (long messageId) {
    if (messageId == 0 || messageList == null || isExpanded.getValue() || messagesAdapter == null) return;
    if (android.os.SystemClock.uptimeMillis() - tgx101LastTap < 2500) return;
    java.util.List<ListItem> items = messagesAdapter.getItems();
    int target = -1;
    for (int i = 0; i < items.size(); i++) {
      Object data = items.get(i).getData();
      if (data instanceof Entry && ((Entry) data).message != null && ((Entry) data).message.id <= messageId) {
        target = i;
        break;
      }
    }
    if (target == -1) {
      // above every loaded pinned message: the oldest loaded one (more load as the chat scrolls up)
      for (int i = items.size() - 1; i >= 0; i--) {
        if (items.get(i).getData() instanceof Entry) { target = i; break; }
      }
    }
    if (target == -1) return;
    LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
    int current = manager.findFirstCompletelyVisibleItemPosition();
    if (current == RecyclerView.NO_POSITION) current = manager.findFirstVisibleItemPosition();
    if (current == target) return;
    org.thunderdog.challegram.Tgx101Diag.mark("pinned: follows the chat " + current + " → " + target);
    tgx101RollTo(target);
  }

  private void showNextPinnedMessage (int position) {
    if (position == RecyclerView.NO_POSITION) {
      return;
    }
    int nextPosition = position + 1;
    if (nextPosition < messagesAdapter.getItemCount()) {
      tgx101RollTo(nextPosition);
    } else if (messageList.getCount() < messageList.getTotalCount()) {
      messageList.loadItems(false, null);
    } else if (position != 0) {
      // Past the oldest pinned message: start over from the newest one.
      // TGx101 (user 2026-10-20 «при перелистывании закрепа — анимация», «как барабан»): rolls back to the first one
      tgx101RollTo(0);
    }
  }

  private final FactorAnimator countAnimator = new FactorAnimator(2, animationTarget, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  @Override
  public void onTotalCountChanged (ListManager<TdApi.Message> list, int totalCount) {
    if (totalCount != 0 || isExpanded.getFloatValue() == 0f) {
      canExpand.setValue(totalCount > 1, true);
    }
    float toCount = Math.max(0f, Math.min(3f, totalCount - 1));
    if (getExpandFactor() > 0f) {
      countAnimator.animateTo(toCount);
    } else {
      countAnimator.forceFactor(toCount);
    }
  }

  public int getTotalHeight () {
    return getRecyclerHeight() + getBottomBarHeight();
  }

  private int getBottomBarHeight () {
    return (int) (Screen.dp(36f) * getExpandFactor());
  }

  private int getRecyclerHeight () {
    int itemHeight = tgx101ItemHeight();
    return itemHeight + Math.round((float) itemHeight * countAnimator.getFactor() * getExpandFactor());
  }

  public static class Entry implements Destroyable {
    public final Tdlib tdlib;

    public final TdApi.Message message;
    public final @Nullable TdApi.InputTextQuote quote;
    public final TdlibAccentColor accentColor;

    public final MessagesController.MessageInputContext linkPreviewContext;
    public final String linkPreviewUrl;
    public @Nullable MediaToReplacePickerManager.LocalPickedFile localPickedFile;
    private @Nullable String tgx101Title; // ours, in place of the sender's name

    private Entry tgx101WithTitle (@Nullable String title) {
      this.tgx101Title = title;
      return this;
    }

    public Entry (Tdlib tdlib, TdApi.Message message, @Nullable TdApi.InputTextQuote quote) {
      this.tdlib = tdlib;
      this.message = message;
      this.linkPreviewContext = null;
      this.linkPreviewUrl = null;
      this.quote = quote;
      this.accentColor = tdlib.messageAccentColor(message);
    }

    public Entry (Tdlib tdlib, @NonNull MessagesController.MessageInputContext linkPreviewContext, @NonNull String linkPreviewUrl) {
      this.tdlib = tdlib;
      this.linkPreviewContext = linkPreviewContext;
      this.linkPreviewUrl = linkPreviewUrl;
      this.message = null;
      this.accentColor = null;
      this.quote = null;
    }

    public Entry setForceLocalPicledFile (@Nullable MediaToReplacePickerManager.LocalPickedFile localPickedFile) {
      this.localPickedFile = localPickedFile;
      return this;
    }

    public boolean isLinkPreview () {
      return linkPreviewUrl != null;
    }

    public boolean isMessage () {
      return message != null;
    }

    public void subscribeToUpdates () {
      // TODO subscribe to updates
    }

    @Override
    public void performDestroy () {
      // TODO
    }

    @Override
    public boolean equals (@Nullable Object obj) {
      if (this == obj) {
        return true;
      }
      if (!(obj instanceof Entry)) {
        return false;
      }
      Entry b = (Entry) obj;
      if (isMessage() != b.isMessage() || isLinkPreview() != b.isLinkPreview()) {
        return false;
      }
      if (isLinkPreview()) {
        return StringUtils.equalsTo(this.linkPreviewUrl, b.linkPreviewUrl) && (this.linkPreviewContext == b.linkPreviewContext);
      } else if (isMessage()) {
        // (vivo 2026-12-27) a reply to the very message that had just been forwarded kept «Forward message · With name» over the
        // field: only the message's number was looked at. The same goes for another quote of it and another file
        return this.message.chatId == b.message.chatId && this.message.id == b.message.id && StringUtils.equalsOrBothEmpty(this.tgx101Title, b.tgx101Title) &&
          tgx.td.Td.equalsTo(this.quote, b.quote) && this.localPickedFile == b.localPickedFile &&
          // (2026-12-31) the words changed before forwarding: the same message, other text
          (this.tgx101Title == null || StringUtils.equalsOrBothEmpty(TD.getTextFromMessage(this.message), TD.getTextFromMessage(b.message)));
      } else {
        throw new UnsupportedOperationException();
      }
    }
  }

  private long contextChatId;
  private @Nullable List<Entry> staticList;
  private @Nullable MessageListManager messageList;

  public void collapse (boolean animated) {
    this.isExpanded.setValue(false, animated);
  }

  private void clearMessageList () {
    if (this.staticList != null) {
      for (Entry entry : staticList) {
        entry.performDestroy();
      }
      this.staticList = null;
    }
    if (this.messageList != null) {
      this.messageList.removeChangeListener(this);
      this.messageList = null;
    }
    this.focusIndex = RecyclerView.NO_POSITION;
  }

  public void setMessageList (@Nullable MessageListManager messageList) {
    if (this.messageList == messageList)
      return;
    clearMessageList();
    this.messageList = messageList;
    collapse(false);
    canExpand.setValue(messageList != null && messageList.getTotalCount() > 1, false);
    countAnimator.forceFactor(Math.max(0f, Math.min(3f, messageList != null ? messageList.getTotalCount() - 1 : 0)));
    if (messageList != null) {
      messageList.addChangeListener(this);
      List<ListItem> items = new ArrayList<>(messageList.getCount());
      for (TdApi.Message message : messageList) {
        items.add(itemOf(messageList.tdlib(), message));
      }
      messagesAdapter.setItems(items, false);
      messageList.loadInitialChunk(null);
    } else {
      messagesAdapter.setItems(new ListItem[0], false);
    }
  }

  public void setMessage (@Nullable Tdlib tdlib, @Nullable TdApi.Message message) {
    setMessage(tdlib, message, null);
  }

  public void setStaticMessageList (@Nullable List<Entry> entries, int scrollToPosition) {
    if (entries == null || entries.isEmpty()) {
      setMessageList(null);
      return;
    }
    if (this.staticList != null && this.staticList.size() == entries.size()) {
      boolean contentEquals = true;
      for (int i = 0; i < entries.size(); i++) {
        Entry oldEntry = this.staticList.get(i);
        Entry newEntry = entries.get(i);
        // TODO better check
        if (!oldEntry.equals(newEntry)) {
          contentEquals = false;
          break;
        }
      }
      if (contentEquals) {
        if (scrollToPosition != RecyclerView.NO_POSITION) {
          LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
          // TODO smooth?
          manager.scrollToPositionWithOffset(scrollToPosition, 0);
        }
        return;
      }
    }
    clearMessageList();
    staticList = entries;
    collapse(false);
    canExpand.setValue(false, false);
    countAnimator.forceFactor(0);
    List<ListItem> items = new ArrayList<>(entries.size());
    for (Entry entry : entries) {
      entry.subscribeToUpdates();
      items.add(itemOf(entry));
    }
    messagesAdapter.setItems(items, false);
    if (scrollToPosition != RecyclerView.NO_POSITION) {
      LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
      manager.scrollToPositionWithOffset(scrollToPosition, 0);
    }
  }

  public void setMessage (@Nullable Tdlib tdlib, @Nullable TdApi.Message message, @Nullable TdApi.InputTextQuote quote) {
    setMessage(tdlib, message, quote, null);
  }

  public void setMessage (@Nullable Tdlib tdlib, @Nullable TdApi.Message message, @Nullable TdApi.InputTextQuote quote, @Nullable MediaToReplacePickerManager.LocalPickedFile localPickedFile) {
    if (tdlib != null && message != null) {
      setStaticMessageList(Collections.singletonList(new Entry(tdlib, message, quote).setForceLocalPicledFile(localPickedFile)), RecyclerView.NO_POSITION);
    } else {
      setMessageList(null);
    }
  }

  /** Shows a file picked to be sent (not a real message yet): {@code placeholder} only provides the chat. */
  public void setLocalAttachment (@NonNull Tdlib tdlib, @NonNull TdApi.Message placeholder, @NonNull MediaToReplacePickerManager.LocalPickedFile localPickedFile, String title) {
    setStaticMessageList(Collections.singletonList(new Entry(tdlib, placeholder, null).setForceLocalPicledFile(localPickedFile).tgx101WithTitle(title)), RecyclerView.NO_POSITION);
    ListItem item = messagesAdapter.getItem(0);
    if (item != null) {
      item.setStringValue(title);
      messagesAdapter.notifyItemChanged(0);
    }
  }

  /** TGx101 (user 2026-12-16, iPhone's «Переслать сообщение» over the field): a real message under a title of ours */
  private @Nullable String tgx101TitleChip;

  /** TGx101: a small pill after the title (the forward's mode: «С именем» / «Без имени») */
  public void tgx101SetTitleChip (@Nullable String chip) {
    this.tgx101TitleChip = chip;
  }

  public void tgx101SetMessageWithTitle (@NonNull Tdlib tdlib, @NonNull TdApi.Message message, String title) {
    setStaticMessageList(Collections.singletonList(new Entry(tdlib, message, null).tgx101WithTitle(title)), RecyclerView.NO_POSITION);
    ListItem item = messagesAdapter.getItem(0);
    if (item != null) {
      item.setStringValue(title);
      messagesAdapter.notifyItemChanged(0);
    }
  }

  public void setContextChatId (long contextChatId) {
    this.contextChatId = contextChatId;
  }

  private long maxFocusMessageId;

  public void setMaxFocusMessageId (long maxFocusMessageId) {
    if (this.maxFocusMessageId != maxFocusMessageId) {
      this.maxFocusMessageId = maxFocusMessageId;
      // TODO animate focus bar on the left
      // TODO ensure availability of pinned messages
    }
  }

  private static ListItem itemOf (@NonNull Entry entry) {
    return new ListItem(ListItem.TYPE_MESSAGE_PREVIEW, R.id.message).setData(entry);
  }

  private static ListItem itemOf (Tdlib tdlib, TdApi.Message message) {
    return new ListItem(ListItem.TYPE_MESSAGE_PREVIEW, R.id.message).setData(new Entry(tdlib, message, null));
  }

  @Override
  public void performDestroy () {
    setMessageList(null);
    messageViewport.clear();
  }

  public void completeDestroy () {
    messageViewport.performDestroy();
  }

  @Override
  public void onItemsAdded (ListManager<TdApi.Message> list, List<TdApi.Message> items, int startIndex, boolean isInitialChunk) {
    ListItem[] messageList = new ListItem[items.size()];
    int index = 0;
    for (TdApi.Message message : items) {
      messageList[index] = itemOf(list.tdlib(), message);
      index++;
    }
    if (needsClear || messagesAdapter.getItems().isEmpty()) {
      needsClear = false;
      messagesAdapter.setItems(messageList, false);
    } else {
      messagesAdapter.addItems(startIndex, messageList);
    }
  }

  @Override
  public void onItemAdded (ListManager<TdApi.Message> list, TdApi.Message item, int toIndex) {
    if (needsClear || messagesAdapter.getItems().isEmpty()) {
      needsClear = false;
      messagesAdapter.setItems(new ListItem[] {
        itemOf(list.tdlib(), item)
      }, false);
    } else {
      boolean scrollBy = ((LinearLayoutManager) recyclerView.getLayoutManager()).findFirstCompletelyVisibleItemPosition() == 0;
      messagesAdapter.addItem(toIndex, itemOf(list.tdlib(), item));
      if (scrollBy) {
        ((LinearLayoutManager) recyclerView.getLayoutManager()).scrollToPositionWithOffset(0, 0);
      }
    }
  }

  @Override
  public void onItemMoved (ListManager<TdApi.Message> list, TdApi.Message item, int fromIndex, int toIndex) {
    messagesAdapter.moveItem(fromIndex, toIndex);
  }

  private boolean needsClear;

  @Override
  public void onItemRemoved (ListManager<TdApi.Message> list, TdApi.Message removedItem, int fromIndex) {
    if (fromIndex == 0 && messagesAdapter.getItems().size() == 1) {
      needsClear = true;
    } else {
      messagesAdapter.removeItem(fromIndex);
    }
  }

  @Override
  public void onItemChanged (ListManager<TdApi.Message> list, TdApi.Message item, int index, int cause) {
    if (cause == MessageListManager.CAUSE_CONTENT_CHANGED) {
      messagesAdapter.notifyItemChanged(index);
    }
  }
}
