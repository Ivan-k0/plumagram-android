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
 * File created on 04/12/2016
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.sticker.StickerSmallView;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.InlineResultButton;
import org.thunderdog.challegram.data.InlineResultCommand;
import org.thunderdog.challegram.data.InlineResultEmojiSuggestion;
import org.thunderdog.challegram.data.InlineResultGif;
import org.thunderdog.challegram.data.InlineResultHashtag;
import org.thunderdog.challegram.data.InlineResultMention;
import org.thunderdog.challegram.data.InlineResultPhoto;
import org.thunderdog.challegram.data.InlineResultSticker;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGBotStart;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.TdlibDelegate;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeId;
import org.thunderdog.challegram.theme.ThemeListenerList;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.SimpleMediaViewController;
import org.thunderdog.challegram.util.CancellableResultHandler;
import org.thunderdog.challegram.v.NewFlowLayoutManager;
import org.thunderdog.challegram.widget.BaseView;
import org.thunderdog.challegram.widget.RootFrameLayout;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.ArrayList;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import tgx.td.ChatId;

public class InlineResultsWrap extends FrameLayoutFix implements View.OnClickListener, StickerSmallView.StickerMovementCallback, InlineResultsAdapter.HeightProvider, FactorAnimator.Target, View.OnLongClickListener, TGLegacyManager.EmojiLoadListener, BaseView.CustomControllerProvider, RootFrameLayout.MarginModifier {
  private RecyclerView recyclerView;
  private ShadowView shadowView;
  private GridLayoutManager gridManager;
  private NewFlowLayoutManager flowManager;
  private final InlineResultsAdapter adapter;
  private int layoutMode;
  private float backgroundFactor;

  private static final int LAYOUT_MODE_LINEAR = 0;
  private static final int LAYOUT_MODE_FLOW = 1;
  private static final int LAYOUT_MODE_GRID = 2;

  public interface OffsetProvider {
    int provideOffset (InlineResultsWrap v);
  }

  private OffsetProvider offsetProvider;

  private void setLayoutManagerMode (int layoutMode) {
    int oldLayoutMode = this.layoutMode;
    if (layoutMode != oldLayoutMode) {
      this.layoutMode = layoutMode;
      recyclerView.setLayoutManager(layoutMode == LAYOUT_MODE_GRID ? gridManager : flowManager);
      recyclerView.invalidateItemDecorations();
    }
  }

  public ThemeListenerList getThemeProvider () {
    return themeProvider;
  }

  public void setOffsetProvider (OffsetProvider offsetProvider) {
    this.offsetProvider = offsetProvider;
  }

  private View lickView;
  private final ThemeListenerList themeProvider = new ThemeListenerList();

  public InlineResultsWrap (Context context) {
    super(context);

    setClipChildren(true);
    setClipToPadding(true);
    setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    gridManager = new GridLayoutManager(context, spanCount = calculateSpanCount(Screen.currentWidth(), Screen.currentHeight()));
    gridManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
      @Override
      public int getSpanSize (int position) {
        return position == 0 || currentItems == null || !InlineResult.isGridType(currentItems.get(position - 1).getType()) ? spanCount : 1;
      }
    });

    flowManager = new NewFlowLayoutManager(context, 100) {
      private final Size size = new Size();

      @Override
      protected Size getSizeForItem (int i) {
        InlineResult<?> result = layoutMode == LAYOUT_MODE_FLOW && i != 0 && currentItems != null ? currentItems.get(i - 1) : null;
        if (result != null && InlineResult.isFlowType(result.getType())) {
          size.width = result.getCellWidth();
          size.height = result.getCellHeight();
        } else {
          size.width = size.height = 100;
        }
        return size;
      }
    };
    flowManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
      @Override
      public int getSpanSize (int position) {
        return layoutMode == LAYOUT_MODE_FLOW && position > 0 && currentItems != null && InlineResult.isFlowType(currentItems.get(position - 1).getType()) ? flowManager.getSpanSizeForItem(position) : 100;
        // return layoutMode == LAYOUT_MODE_FLOW && position > 0 && currentItems != null && InlineResult.isFlowType(currentItems.get(position - 1).getType()) ? flowManager.getSpanSizeForItem(position) : 100;
      }
    });
    adapter = new InlineResultsAdapter(context, this, themeProvider);

    recyclerView = new RecyclerView(context) {
      @Override
      protected void onMeasure (int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        startAnimationIfNeeded();
      }

      private boolean ignoreTouch;

      @Override
      public boolean onTouchEvent (MotionEvent e) {
        switch (e.getAction()) {
          case MotionEvent.ACTION_DOWN: {
            LinearLayoutManager shownManager = (LinearLayoutManager) getLayoutManager(); // stickers are shown by the grid's one
            int i = shownManager.findFirstVisibleItemPosition();
            ignoreTouch = false;
            if (i == 0) {
              int top = provideHeight();
              View view = shownManager.findViewByPosition(0);
              if (view != null) {
                top += view.getTop();
              }
              if (e.getY() < top) {
                updatePosition(true);
                if (tgx101IsExpanded()) tgx101SetExpanded(false, true);
                ignoreTouch = true;
                break;
              }
            }
            break;
          }
          case MotionEvent.ACTION_UP:
          case MotionEvent.ACTION_CANCEL: {
            if (ignoreTouch) {
              ignoreTouch = false;
              return false;
            }
            break;
          }
        }
        if (backgroundFactor == 0f) {
          return !ignoreTouch && super.onTouchEvent(e);
        } else {
          return ignoreTouch || super.onTouchEvent(e);
        }
      }

      @Override
      public void draw (Canvas c) {
        int top = detectRecyclerTopEdge();
        int width = getMeasuredWidth();
        // (vivo video 2026-12-19 00:07 «прозрачность то хуже, то не читается»): the shared filling paint was taken before the
        // glass drew — the glass records the chat (white bubbles, photos) with that same shared paint once a frame, so the
        // strip got whatever colour the chat's last drawing left in it: light one frame, dark the next. The strip's own paint
        android.graphics.Paint fill = tgx101FillPaint;
        fill.setColor(adapter.useDarkMode() ? Theme.getColor(ColorId.filling, ThemeId.NIGHT_BLACK) : Theme.fillingColor());
        if (tgx101Panel) {
          if (top >= getMeasuredHeight()) return;
          float r = Math.min(Screen.dp(TGX101_PANEL_RADIUS), (getMeasuredHeight() - top) / 2f);
          tgx101Rect.set(0, top, width, getMeasuredHeight());
          c.drawRoundRect(tgx101Rect, r, r, fill);
          c.save();
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) { // before it a drawn-by-GPU canvas can't clip by a path
            tgx101Path.reset();
            tgx101Path.addRoundRect(tgx101Rect, r, r, android.graphics.Path.Direction.CW);
            c.clipPath(tgx101Path);
          } else {
            c.clipRect(tgx101Rect);
          }
          super.draw(c);
          c.restore();
          float half = Math.max(1, Screen.dp(.5f)) / 2f;
          tgx101Rect.inset(half, half);
          c.drawRoundRect(tgx101Rect, r - half, r - half, Paints.strokeSeparatorPaint(Theme.separatorColor()));
          return;
        }
        if (tgx101CapsuleRadius > 0 && tgx101Alpha != null && !adapter.useDarkMode()) {
          // TGx101 (user 2026-11-26 «на файлах полоска в поле ввода отличается… обычно темнее»): the see-through filling of
          // the field and its reply bar, not a solid one
          fill.setColor(me.vkryl.core.ColorUtils.alphaColor(tgx101Alpha.get(), Theme.fillingColor()));
        }
        if (tgx101CapsuleRadius > 0) {
          int listTop = top;
          top = tgx101DrawnTop(top, getMeasuredHeight());
          // TGx101: the top of the floating input capsule — rounded on top, the input below goes on straight
          float r = Math.min(tgx101CapsuleRadius, (getMeasuredHeight() - top) / 2f);
          tgx101Radii[0] = tgx101Radii[1] = tgx101Radii[2] = tgx101Radii[3] = r;
          tgx101Path.reset();
          tgx101Path.addRoundRect(new android.graphics.RectF(0, top, width, getMeasuredHeight()), tgx101Radii, android.graphics.Path.Direction.CW);
          // (vivo 21:17 «закреп файлов в поле выглядит неправильно»): the field's glass under it — the messages blurred,
          // not seen sharp through the thin filling — and its hairline on the sides and the top, one outline with the field
          if (tgx101Glass != null && !adapter.useDarkMode()) {
            tgx101Rect.set(0, top, width, getMeasuredHeight());
            tgx101Glass.draw(c, this, tgx101Rect, tgx101Path);
          }
          c.save();
          c.clipPath(tgx101Path);
          c.drawPath(tgx101Path, fill);
          if (top != listTop) c.translate(0, top - listTop);
          super.draw(c);
          c.restore();
          if (tgx101Glass != null && !adapter.useDarkMode()) {
            float half = Math.max(1, Screen.dp(.5f)) / 2f;
            float l = half, t = top + half, rgt = width - half, b = getMeasuredHeight();
            float rr = Math.max(0, r - half);
            tgx101Line.reset();
            tgx101Line.moveTo(l, b);
            tgx101Line.lineTo(l, t + rr);
            tgx101Line.arcTo(new android.graphics.RectF(l, t, l + rr * 2, t + rr * 2), 180, 90, false);
            tgx101Line.lineTo(rgt - rr, t);
            tgx101Line.arcTo(new android.graphics.RectF(rgt - rr * 2, t, rgt, t + rr * 2), 270, 90, false);
            tgx101Line.lineTo(rgt, b);
            c.drawPath(tgx101Line, Paints.strokeSeparatorPaint(Theme.separatorColor()));
          }
          c.save();
          c.clipPath(tgx101Path);
          tgx101DrawTab(c, top, width);
          c.restore();
          return;
        }
        c.drawRect(0, top, width, getMeasuredHeight(), fill);

        super.draw(c);
      }
    };
    recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
      @Override
      public void getItemOffsets (Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
        if (layoutMode != LAYOUT_MODE_FLOW) {
          outRect.bottom = outRect.left = outRect.right = outRect.top = 0;
          if (tgx101Panel) {
            int position = parent.getChildAdapterPosition(view);
            if (position >= 1 && position <= spanCount) outRect.top = Screen.dp(TGX101_PANEL_INSET);
          }
          return;
        }
        int i = parent.getChildAdapterPosition(view);
        outRect.right = i == -1 || flowManager.isLastInRow(i) ? 0 : Screen.dp(3f);
        outRect.bottom = i == 0 && currentItems != null && !currentItems.isEmpty() && currentItems.get(0).getType() == InlineResult.TYPE_BUTTON ? 0 : Screen.dp(3f);
      }
    });
    recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
        if (scrollCallback != null) {
          scrollCallback.onScrollStateChanged(recyclerView, newState);
        }
      }

      @Override
      public void onScrolled (RecyclerView recyclerView, int dx, int dy) {
        /*View topView = recyclerView.getLayoutManager().findViewByPosition(0);
        if (topView != null) {
          Log.v("scroll: %d inset: %d %d " +
            "margin: %d, shadow: %d %d " +
              "items: %d root: %d top: %d expected: %d",
            recyclerView.getLayoutManager().getDecoratedTop(topView), topOffset, bottomInset,
            lastBottomMargin, shadowView.getLayoutParams().height, ShadowView.simpleBottomShadowHeight(),
            measureItemsHeight(), rootView != null ? rootView.getMeasuredHeight() : 0, topView.getMeasuredHeight(), provideHeight());
        }*/
        if (scrollCallback != null) {
          scrollCallback.onScrolled(recyclerView, dx, dy);
        }
        checkLoadMore();
        if (lickView != null) {
          lickView.invalidate();
        }
      }
    });
    recyclerView.setOverScrollMode(OVER_SCROLL_NEVER);
    recyclerView.setItemAnimator(null);
    recyclerView.setLayoutManager(flowManager);
    recyclerView.setAdapter(adapter);
    recyclerView.setAlpha(0f);
    recyclerView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    addView(recyclerView);
    themeProvider.addThemeInvalidateListener(recyclerView);

    shadowView = new ShadowView(context);
    shadowView.setAlpha(0f);
    shadowView.setSimpleTopShadow(true);
    shadowView.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, shadowView.getLayoutParams().height, Gravity.BOTTOM));
    addView(shadowView);
    themeProvider.addThemeInvalidateListener(shadowView);

    TGLegacyManager.instance().addEmojiListener(this);
  }

  // (user 2026-12-22, a screenshot of the reference: «меню выбора стикеров аккуратное, в дизайне поля ввода, закруглённое, видно
  // 1,5 стикера, и ты их прокручиваешь»): the stickers for a typed smiley came as a full-width sheet over a dimmed chat. Now a
  // rounded card over the field, five in a row, a row and a half high; scrolled, it grows up to the header, as there
  private static final float TGX101_PANEL_SIDE = 8f, TGX101_PANEL_GAP = 6f, TGX101_PANEL_RADIUS = 18f, TGX101_PANEL_HEIGHT = 126f, TGX101_PANEL_INSET = 4f;
  private boolean tgx101Panel;

  private void tgx101SetPanel (boolean panel) {
    if (tgx101Panel == panel) return;
    tgx101Panel = panel;
    ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) recyclerView.getLayoutParams();
    params.leftMargin = params.rightMargin = panel ? Screen.dp(TGX101_PANEL_SIDE) : 0;
    params.bottomMargin = panel ? Screen.dp(TGX101_PANEL_GAP) : 0;
    params.topMargin = panel ? tgx101PanelTopMargin() : 0;
    recyclerView.setLayoutParams(params);
    shadowView.setVisibility(panel ? View.GONE : View.VISIBLE);
    int width = lastSpanCountWidth, height = lastSpanCountHeight;
    lastSpanCountWidth = lastSpanCountHeight = 0;
    setSpanCount(width != 0 ? width : Screen.currentWidth(), height != 0 ? height : Screen.currentHeight());
  }

  private int tgx101OwnTop () {
    return getLayoutParams() instanceof ViewGroup.MarginLayoutParams ? ((ViewGroup.MarginLayoutParams) getLayoutParams()).topMargin : 0;
  }

  /** the card stops under the header */
  private int tgx101PanelTopMargin () {
    return Math.max(0, HeaderView.getSize(true) + Screen.dp(TGX101_PANEL_GAP) - tgx101OwnTop());
  }

  private int tgx101PanelCell () {
    return (Screen.currentWidth() - Screen.dp(TGX101_PANEL_SIDE) * 2) / Math.max(1, spanCount);
  }

  private int tgx101PanelHeight () {
    return Math.min(measureItemsHeight(), Math.min(Screen.dp(TGX101_PANEL_HEIGHT), Math.round(Screen.currentHeight() * .22f)));
  }

  // TGx101: attached files above the floating input capsule — same side gaps, rounded top, no shadow line
  private int tgx101CapsuleRadius;

  public interface Tgx101Alpha { float get (); }
  private Tgx101Alpha tgx101Alpha;

  /** the field's glass: draws what's under {@code rect} blurred, clipped to {@code clip}; false — none here */
  public interface Tgx101Glass { boolean draw (Canvas c, View view, android.graphics.RectF rect, android.graphics.Path clip); }
  private Tgx101Glass tgx101Glass;
  private final android.graphics.RectF tgx101Rect = new android.graphics.RectF();
  private final android.graphics.Path tgx101Line = new android.graphics.Path();

  public void tgx101SetGlass (Tgx101Glass glass) {
    tgx101Glass = glass;
    recyclerView.invalidate();
  }

  public void tgx101SetCapsuleAlpha (Tgx101Alpha alpha) {
    tgx101Alpha = alpha;
    invalidate();
  }
  private final android.graphics.Path tgx101Path = new android.graphics.Path();
  private final android.graphics.Paint tgx101FillPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  private final float[] tgx101Radii = new float[8];

  public void tgx101SetCapsule (int sideMargin, int radius) {
    tgx101CapsuleRadius = radius;
    ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) recyclerView.getLayoutParams();
    params.leftMargin = params.rightMargin = sideMargin;
    recyclerView.setLayoutParams(params);
    shadowView.setVisibility(View.GONE);
  }

  public boolean areItemsVisible () {
    return itemsVisible;
  }

  public RecyclerView getRecyclerView () {
    return recyclerView;
  }

  public void setUseDarkMode (boolean useDarkMode) {
    adapter.setUseDarkMode(useDarkMode);
  }

  public void addLick (ViewGroup parent) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      lickView = new View(getContext()) {
        @Override
        protected void onDraw (Canvas c) {
          int height = getMeasuredHeight();
          float top = detectRecyclerTopEdge() - lastBottomMargin;
          if (top < height) {
            c.drawRect(0, top, getMeasuredWidth(), height, Paints.fillingPaint(ColorUtils.alphaColor(visibleFactor, Theme.getColor(Config.STATUS_BAR_COLOR_ID))));
          }
        }
      };
      lickView.setBackgroundColor(0xffff0000);
      lickView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, HeaderView.getTopOffset(), Gravity.TOP));
      parent.addView(lickView);
    }
  }

  @Override
  public boolean onLongClick (View v) {
    final InlineResult<?> result = (InlineResult<?>) v.getTag();
    final ViewController<?> c = UI.getContext(getContext()).navigation().getCurrentStackItem();
    if (result != null && c != null) {
      if (result instanceof InlineResultCommand) {
        return c instanceof MessagesController && ((MessagesController) c).canWriteMessages() && ((MessagesController) c).onCommandLongPressed((InlineResultCommand) result);
      } else if (result instanceof InlineResultHashtag) {
        c.showOptions(Lang.getString(R.string.HashtagDeleteHint), new int[]{R.id.btn_delete, R.id.btn_cancel}, new String[]{Lang.getOK(), Lang.getString(R.string.Cancel)}, new int[]{ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL}, new int[]{R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
          if (id == R.id.btn_delete) {
            removeItem(result);
            delegate.tdlib().send(new TdApi.RemoveRecentHashtag(((InlineResultHashtag) result).data().substring(1)), delegate.tdlib().typedOkHandler());
          }
          return true;
        });
        return true;
      } else if (result instanceof InlineResultMention && ((InlineResultMention) result).isInlineBot()) {
        c.showOptions(Lang.getString(R.string.BotDeleteHint), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getOK(), Lang.getString(R.string.Cancel)}, new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
          if (id == R.id.btn_delete) {
            removeItem(result);
            if (c instanceof MessagesController) {
              ((MessagesController) c).removeInlineBot(((InlineResultMention) result).getUserId());
            }
            delegate.tdlib().send(new TdApi.RemoveTopChat(new TdApi.TopChatCategoryInlineBots(), ChatId.fromUserId(((InlineResultMention) result).getUserId())), delegate.tdlib().typedOkHandler());
          }
          return true;
        });
        return true;
      } else if (result instanceof InlineResultMention) {
        if (findListener() == null)
          return false;
        String mentionName = ((InlineResultMention) result).getMention(true);
        c.openInputAlert(Lang.getString(R.string.Mention), Lang.getString(R.string.MentionPlaceholder), R.string.MentionAdd, R.string.Cancel, mentionName, (inputView, resultText) -> {
          if (!StringUtils.isEmpty(resultText)) {
            PickListener listener = findListener();
            if (listener != null) {
              listener.onMentionPick((InlineResultMention) result, resultText);
            }
            return true;
          }
          return false;
        }, false);
        return true;
      }
    }
    return false;
  }

  private PickListener findListener () {
    if (this.listener != null)
      return this.listener;
    ViewController<?> c = UI.getCurrentStackItem(getContext());
    return c instanceof MessagesController ? ((MessagesController) c).getInlineResultListener() : null;
  }

  @Override
  public boolean needsForceTouch (BaseView v, float x, float y) {
    Object tag = v.getTag();
    if (!(tag instanceof InlineResult)) {
      return false;
    }
    InlineResult<?> result = (InlineResult<?>) tag;
    switch (result.getType()) {
      case InlineResult.TYPE_PHOTO:
      case InlineResult.TYPE_GIF:
        return true;
    }
    return false;
  }

  @Override
  public boolean onSlideOff (BaseView v, float x, float y, @Nullable ViewController<?> openPreview) {
    return false;
  }

  @Override
  public ViewController<?> createForceTouchPreview (BaseView v, float x, float y) {
    Object tag = v.getTag();
    if (!(tag instanceof InlineResult<?>)) {
      return null;
    }
    InlineResult<?> result = (InlineResult<?>) tag;
    SimpleMediaViewController.Args args = null;
    switch (result.getType()) {
      case InlineResult.TYPE_PHOTO: {
        InlineResultPhoto photo = (InlineResultPhoto) result;
        args = new SimpleMediaViewController.Args(photo.data().photo, photo.getPreview() != null ? photo.getPreview() : photo.getMiniThumbnail(), photo.getImage());
        break;
      }
      case InlineResult.TYPE_GIF: {
        InlineResultGif gif = (InlineResultGif) result;
        args = new SimpleMediaViewController.Args(gif.data().animation, gif.getGif().getImage());
        break;
      }
    }
    if (args != null) {
      SimpleMediaViewController m = new SimpleMediaViewController(getContext(), result.tdlib());
      m.setArguments(args);
      return m;
    }
    return null;
  }

  @Override
  public boolean onInterceptTouchEvent (MotionEvent ev) {
    return getVisibility() != View.VISIBLE || getAlpha() == 0f || super.onInterceptTouchEvent(ev);
  }

  public int detectRecyclerTopEdge () {
    int top;
    LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
    int i = manager.findFirstVisibleItemPosition();
    if (i == 0) {
      top = 0;
      View view = manager.findViewByPosition(0);
      if (view != null) {
        top = view.getMeasuredHeight();
        top += view.getTop();
      }
    } else {
      top = 0;
    }
    return top;
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    Views.invalidateChildren(recyclerView);
  }

  private void checkLoadMore () {
    if (visibleFactor == 1f) {
      int lastVisiblePosition = ((LinearLayoutManager) recyclerView.getLayoutManager()).findLastVisibleItemPosition();
      if (lastVisiblePosition + 4 >= adapter.getItemCount()) {
        requestLoadMore();
      }
    }
  }

  private void requestLoadMore () {
    if (callback != null) {
      callback.onLoadMoreRequested();
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    final int width = getMeasuredWidth();
    c.drawRect(0, 0, width, getMeasuredHeight(), Paints.fillingPaint(getBackgroundColor()));
  }

  public interface LoadMoreCallback {
    void onLoadMoreRequested ();
  }

  private LoadMoreCallback callback;
  private RecyclerView.OnScrollListener scrollCallback;
  private TdlibDelegate delegate;

  public TdlibDelegate getTdlibDelegate () {
    return delegate;
  }

  public void showItems (@NonNull TdlibDelegate delegate, @Nullable ArrayList<InlineResult<?>> items, boolean needBackground, @Nullable LoadMoreCallback callback, boolean areHidden) {
    showItems(delegate, items, needBackground, callback, null, this, areHidden);
  }

  public void showItems (@NonNull TdlibDelegate delegate, @Nullable ArrayList<InlineResult<?>> items, boolean needBackground, @Nullable LoadMoreCallback callback, @Nullable RecyclerView.OnScrollListener scrollCallback, @Nullable StickerSmallView.StickerMovementCallback stickerMovementCallback, boolean areHidden) {
    this.delegate = delegate;
    this.adapter.setTdlib(delegate.tdlib());
    this.adapter.setStickerMovementCallback(stickerMovementCallback != null ? stickerMovementCallback : this);
    this.scrollCallback = scrollCallback;
    if (items != null && !items.isEmpty()) {
      boolean panel = !adapter.useDarkMode() && tgx101CapsuleRadius == 0 && items.get(0).getType() == InlineResult.TYPE_STICKER;
      tgx101SetPanel(panel);
      setBackgroundFactor(needBackground && !panel ? 1f : 0f, this.visibleFactor != 0f); // the card doesn't dim the chat
      setItems(items);
      this.callback = callback;
    } else {
      this.callback = null;
    }
    setItemsVisible(items != null && !items.isEmpty());
    setHidden(areHidden);
  }

  public void addItems (TdlibDelegate delegate, @Nullable ArrayList<InlineResult<?>> items, @Nullable LoadMoreCallback callback) {
    addItems(delegate, items, callback, null, this);
  }

  public void addItems (TdlibDelegate delegate, @Nullable ArrayList<InlineResult<?>> items, @Nullable LoadMoreCallback callback, @Nullable RecyclerView.OnScrollListener scrollCallback, @Nullable StickerSmallView.StickerMovementCallback stickerMovementCallback) {
    this.adapter.setStickerMovementCallback(stickerMovementCallback != null ? stickerMovementCallback : this);
    this.scrollCallback = scrollCallback;
    if (items != null && !items.isEmpty()) {
      addItems(delegate, items);
    }
  }

  private boolean itemsVisible;
  private int translateY;
  private boolean animationNeeded;
  private float showFactor;

  public float getVisibleFactor () {
    return showFactor * (1f - hideFactor);
  }

  private void startAnimationIfNeeded () {
    if (animationNeeded) {
      animationNeeded = false;
      animateFactor(itemsVisible ? 1f : 0f, true);
    }
  }

  private static final int ANIMATOR_VISIBLE = 0;
  private FactorAnimator visibleAnimator;

  private void updateRecyclerY () {
    float range = MathUtils.clamp(visibleFactor);
    recyclerView.setTranslationY((float) translateY * (1f - visibleFactor));
    shadowView.setAlpha(range);
    int desiredVisibility = range == 0f ? View.INVISIBLE : View.VISIBLE;
    if (recyclerView.getVisibility() != desiredVisibility) {
      recyclerView.setVisibility(desiredVisibility);
    }
  }

  private void updateBackground () {
    float factor = backgroundFactor * visibleFactor;
    setWillNotDraw(factor == 0f);
    if (lickView != null) {
      lickView.invalidate();
    }
    invalidate();
  }

  private void calculateTranslateY () {
    if (tgx101Panel) {
      // hidden wholly behind the field, from where it stands now (it may be scrolled up)
      int height = recyclerView.getMeasuredHeight();
      translateY = (itemsVisible || height == 0 ? tgx101PanelHeight() : height - detectRecyclerTopEdge()) + Screen.dp(TGX101_PANEL_GAP);
      return;
    }
    translateY = Math.min(recyclerView.getMeasuredHeight(), measureItemsHeight() + Screen.dp(7f));
  }

  private void animateFactor (float factor, boolean byLayout) {
    calculateTranslateY();
    updateRecyclerY();
    recyclerView.setAlpha(1f);

    if (visibleAnimator == null) {
      visibleAnimator = new FactorAnimator(ANIMATOR_VISIBLE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 190l, visibleFactor);
    }
    visibleAnimator.animateTo(factor);
  }

  private float hideFactor;
  private float visibleFactor;

  private static final int ANIMATOR_HIDE = 3;

  private BoolAnimator hideAnimator;

  public void setHidden (boolean isHidden) {
    setHidden(isHidden, true);
  }

  public void setHidden (boolean isHidden, boolean animated) {
    if (hideAnimator == null) {
      if (!isHidden) {
        return;
      }
      hideAnimator = new BoolAnimator(ANIMATOR_HIDE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
    }
    calculateTranslateY();
    hideAnimator.setValue(isHidden, animated && showFactor > 0f);
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_VISIBLE: {
        showFactor = factor;
        visibleFactor = getVisibleFactor();
        updateRecyclerY();
        updateBackground();
        break;
      }
      case ANIMATOR_HIDE: {
        hideFactor = factor;
        visibleFactor = getVisibleFactor();
        updateRecyclerY();
        updateBackground();
        break;
      }
      case ANIMATOR_BACKGROUND: {
        setBackgroundFactor(factor);
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_VISIBLE: {
        if (finalFactor == 0f) {
          setItems(null);
        }
        break;
      }
    }
  }

  private void setItemsVisible (boolean visible) {
    if (this.itemsVisible != visible) {
      this.itemsVisible = visible;
      // TGx101 (user 2026-12-01 11:25): the suggestions over the field take the bottom — the bird steps aside, back when they go
      if (getContext() instanceof org.thunderdog.challegram.BaseActivity) {
        org.thunderdog.challegram.navigation.ViewController<?> top = ((org.thunderdog.challegram.BaseActivity) getContext()).navigation() != null ? ((org.thunderdog.challegram.BaseActivity) getContext()).navigation().getCurrentStackItem() : null;
        if (top instanceof org.thunderdog.challegram.ui.MessagesController) {
          org.thunderdog.challegram.tool.UI.post(() -> org.thunderdog.challegram.ui.Tgx101Bird.syncBottom((org.thunderdog.challegram.ui.MessagesController) top));
        }
      }
      if (visible) {
        updatePosition(true);
      }
      if (recyclerView.getMeasuredHeight() == 0) {
        animationNeeded = true;
      } else {
        animateFactor(visible ? 1f : 0f, false);
      }
    }
  }

  private void setBackgroundFactor (float factor) {
    if (this.backgroundFactor != factor) {
      this.backgroundFactor = factor;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        UI.setStatusBarColor(ColorUtils.compositeColor(HeaderView.defaultStatusColor(), getBackgroundColor()));
      }
      if (lickView != null) {
        lickView.invalidate();
      }
      updateBackground();
    }
  }

  private static final int ANIMATOR_BACKGROUND = 1;
  private FactorAnimator backgroundAnimator;

  private void setBackgroundFactor (float factor, boolean animated) {
    if (animated && false) { // not
      if (backgroundAnimator == null) {
        if (this.backgroundFactor == factor) {
          return;
        }
        this.backgroundAnimator = new FactorAnimator(ANIMATOR_BACKGROUND, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 120l, backgroundFactor);
      }
      backgroundAnimator.animateTo(factor);
    } else {
      if (backgroundAnimator != null) {
        backgroundAnimator.forceFactor(factor);
      }
      setBackgroundFactor(factor);
    }
  }

  private int getBackgroundColor () {
    return backgroundFactor == 0f || visibleFactor == 0f ? 0 : ColorUtils.color((int) ((float) 0x99 * backgroundFactor * visibleFactor), 0);
  }

  private int spanCount;
  private int lastSpanCountWidth, lastSpanCountHeight;

  private static int calculateSpanCount (int width, int height) {
    return calculateSpanCount(width, height, 4);
  }

  private static int calculateSpanCount (int width, int height, int inRow) {
    int minSide = Math.min(width, height);
    int minWidth = minSide / inRow;
    return minWidth != 0 ? width / minWidth : 5;
  }

  private void setSpanCount (int width, int height) {
    if (width == 0 || height == 0) {
      return;
    }
    if (lastSpanCountWidth != width || lastSpanCountHeight != height) {
      lastSpanCountWidth = width;
      lastSpanCountHeight = height;
      int newSpanCount = calculateSpanCount(width, height, tgx101Panel ? 5 : 4);
      if (newSpanCount != spanCount) {
        this.spanCount = newSpanCount;
        gridManager.setSpanCount(newSpanCount);
      }
    }
  }

  private ArrayList<InlineResult<?>> currentItems;

  public void removeItem (InlineResult<?> result) {
    if (currentItems == null) {
      return;
    }
    int i = currentItems.indexOf(result);
    if (i == -1) {
      return;
    }
    if (currentItems.size() == 1) {
      setItemsVisible(false);
    } else {
      currentItems.remove(i);
      adapter.removeItemAt(i);
    }
    updateOffset();
    recyclerView.invalidateItemDecorations();
  }

  private void setItems (ArrayList<InlineResult<?>> items) {
    int lastType = items != null && !items.isEmpty() ? items.get(items.size() - 1).getType() : -1;

    if (InlineResult.isFlowType(lastType)) {
      int headerItemCount = 1;
      if (items != null) {
        for (InlineResult<?> item : items) {
          if (InlineResult.isFlowType(item.getType())) {
            break;
          }
          headerItemCount++;
        }
      }
      flowManager.setHeaderItemCount(headerItemCount);
    }

    setLayoutManagerMode(lastType == -1 ? LAYOUT_MODE_LINEAR : InlineResult.isGridType(lastType) ? LAYOUT_MODE_GRID : InlineResult.isFlowType(lastType) ? LAYOUT_MODE_FLOW : LAYOUT_MODE_LINEAR);
    this.currentItems = items;
    if (tgx101ExpandAnimator != null) tgx101ExpandAnimator.cancel();
    tgx101Expanded = tgx101LayoutOpen = false;
    tgx101Expand = 0f;
    this.adapter.setItems(items);
    this.recyclerView.invalidateItemDecorations();
    ((LinearLayoutManager) this.recyclerView.getLayoutManager()).scrollToPositionWithOffset(0, 0);

    if ((items == null || items.isEmpty()) && getParent() != null) {
      if (movedToAnotherViewGroup != null) {
        movedToAnotherViewGroup.removeView(recyclerView);
        movedToAnotherViewGroup.removeView(shadowView);
      } else {
        ((ViewGroup) getParent()).removeView(this);
      }
    }
  }

  public boolean isDisplayingItems () {
    return itemsVisible;
  }

  private ViewGroup movedToAnotherViewGroup;

  public void moveChildren (ViewGroup anotherGroup) {
    movedToAnotherViewGroup = anotherGroup != this ? anotherGroup : null;
    final ViewGroup targetParent = anotherGroup != null ? anotherGroup : this;
    final ViewGroup previousParent = ((ViewGroup) recyclerView.getParent());
    if (targetParent == previousParent) {
      return;
    }
    if (previousParent != null) {
      previousParent.removeView(recyclerView);
      previousParent.removeView(shadowView);
    }
    targetParent.addView(recyclerView);
    targetParent.addView(shadowView);
  }

  private void addItems (TdlibDelegate delegate, ArrayList<InlineResult<?>> items) {
    if (this.delegate == delegate && currentItems != null && items != null && !items.isEmpty()) {
      currentItems.addAll(items);
      adapter.addItems(items);
      this.recyclerView.invalidateItemDecorations();
      if (tgx101Panel) updateOffset(); // one row may have become two
    }
  }

  // Offset stuff

  private int measureItemsHeight () {
    if (currentItems == null || currentItems.isEmpty()) {
      return 0;
    }
    switch (layoutMode) {
      case LAYOUT_MODE_FLOW: {
        int headerHeight = 0;
        int headerItemCount = 0;
        for (InlineResult<?> item : currentItems) {
          if (InlineResult.isFlowType(item.getType())) {
            break;
          }
          headerHeight += item.getHeight();
          headerItemCount++;
        }

        return headerHeight + (flowManager.getRowsCount(Screen.currentWidth()) - headerItemCount) * Screen.dp(118f);
      }
      case LAYOUT_MODE_GRID: {
        int headerHeight = 0;
        int headerItemCount = 0;
        for (InlineResult<?> item : currentItems) {
          if (InlineResult.isGridType(item.getType())) {
            break;
          }
          headerHeight += item.getHeight();
          headerItemCount++;
        }

        if (tgx101Panel) return Screen.dp(TGX101_PANEL_INSET) + (int) Math.ceil((double) currentItems.size() / (double) spanCount) * tgx101PanelCell();
        return headerHeight + (int) Math.ceil((double) (currentItems.size() - headerItemCount) / (double) spanCount) * (Screen.currentWidth() / spanCount);
      }
      case LAYOUT_MODE_LINEAR: {
        int height = 0;
        for (InlineResult<?> item : currentItems) {
          height += item.getHeight();
        }
        return height;
      }
    }
    return 0;
  }

  private int lastHeight;

  private void updateOffset () {
    if (adapter.getItemCount() > 0) {
      adapter.notifyItemChanged(0);
    }
    Views.setBottomMargin(this, bottomInset + lastBottomMargin);
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    if (lastHeight != getMeasuredHeight()) {
      lastHeight = getMeasuredHeight();
      updatePosition(true);
      updateOffset();
    }
    setSpanCount(getMeasuredWidth(), getMeasuredHeight());
  }

  private int lastBottomMargin;

  private void setBottomMargin (int bottomMargin) {
    if (this.lastBottomMargin != bottomMargin) {
      this.lastBottomMargin = bottomMargin;
      updateOffset();
    }
    if (lickView != null) {
      lickView.invalidate();
    }
  }

  public void updatePosition (boolean needTranslate) {
    if (offsetProvider != null) {
      setBottomMargin(offsetProvider.provideOffset(this));
    } else {
      ViewController<?> c = UI.getCurrentStackItem(getContext());
      float tx = 0;
      if (c instanceof MessagesController) {
        setBottomMargin(((MessagesController) c).getInputOffset(false));
        tx -= ((MessagesController) c).getPagerScrollOffsetInPixels();
      } else {
        // setBottomMargin(0);
      }
      NavigationController navigation = UI.getContext(getContext()).navigation();
      if (needTranslate && navigation != null && navigation.isAnimating()) {
        float translate = navigation.getHorizontalTranslate();
        if (c instanceof MessagesController) {
          tx = translate;
        }
      }
      setTranslationX(tx);
    }
  }

  @Override
  public int provideHeight () {
    // height of the offset
    final int totalHeight = rootView != null ? rootView.getMeasuredHeight() - bottomInset - lastBottomMargin : 0;
    if (tgx101Panel) {
      int laid = recyclerView.getMeasuredHeight(); // by the list's own height: the place asked for may already be the next frame's
      if (laid > 0) return Math.max(0, laid - tgx101PanelHeight());
      return Math.max(0, totalHeight - tgx101OwnTop() - tgx101PanelTopMargin() - Screen.dp(TGX101_PANEL_GAP) - tgx101PanelHeight());
    }
    int itemsHeight = tgx101CappedItemsHeight();
    return Math.max(topOffset, totalHeight - Math.min(totalHeight / 2, itemsHeight));
  }

  // (user 2026-12-18 «прокрутка не подходит. нужно другое решение», chose one row that opens): with two files and more
  // the strip shows one row — the first file and a tab «N more ⌃» on its top edge. The tab opens the list over the chat
  // (up to half the screen); the tab again, a touch on the chat or a drag of it folds it back. The chat is lifted by the
  // one row only, open or not
  private boolean tgx101Collapsible, tgx101Expanded, tgx101LayoutOpen;
  private float tgx101Expand;
  private android.animation.ValueAnimator tgx101ExpandAnimator;

  public void tgx101SetCollapsible (boolean collapsible) {
    this.tgx101Collapsible = collapsible;
  }

  private boolean tgx101CanFold () {
    int count = currentItems != null ? currentItems.size() : 0;
    return tgx101Collapsible && count > 1 && layoutMode == LAYOUT_MODE_LINEAR;
  }

  /** the strip shows one row and can't be scrolled: vertical drags on it belong to the chat */
  public boolean tgx101Folded () {
    return tgx101CanFold() && !tgx101LayoutOpen;
  }

  public boolean tgx101IsExpanded () {
    return tgx101CanFold() && tgx101Expanded;
  }

  // (vivo video 2026-12-18 23:52 «открытие бывает без анимации»): the list's own height jumped in one frame there. The list
  // is laid out open at once; the opening is drawn — the strip's top rises from the one row and the rows slide up with it
  public void tgx101SetExpanded (boolean expanded, boolean animated) {
    if (!tgx101CanFold()) expanded = false;
    if (tgx101Expanded == expanded) return;
    tgx101Expanded = expanded;
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) org.thunderdog.challegram.Tgx101Diag.mark("attached files: " + (expanded ? "opened" : "folded") + " (" + (currentItems != null ? currentItems.size() : 0) + " files)");
    if (tgx101ExpandAnimator != null) tgx101ExpandAnimator.cancel();
    if (expanded && !tgx101LayoutOpen) {
      tgx101LayoutOpen = true;
      ((LinearLayoutManager) recyclerView.getLayoutManager()).scrollToPositionWithOffset(0, 0);
      updateOffset();
    }
    if (!animated) {
      tgx101Expand = expanded ? 1f : 0f;
      if (!expanded) tgx101CloseLayout();
      recyclerView.invalidate();
      return;
    }
    tgx101ExpandAnimator = android.animation.ValueAnimator.ofFloat(tgx101Expand, expanded ? 1f : 0f);
    float scale = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O ? android.animation.ValueAnimator.getDurationScale() : 1f; // Android 8+ only
    long duration = expanded ? 340 : 280;
    // the opening is the same at any animation speed of the phone
    tgx101ExpandAnimator.setDuration(scale > 0f && scale < 1f ? (long) (duration / scale) : duration);
    // (user 2026-12-19 «переход топорный», emulator frames: most of the rise in the first 4 frames): an ease in and out,
    // not a jump that then crawls
    tgx101ExpandAnimator.setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.3f, 0f, .15f, 1f)); // works on Android 4 too
    tgx101ExpandAnimator.addUpdateListener(a -> {
      tgx101Expand = (float) a.getAnimatedValue();
      recyclerView.invalidate();
    });
    tgx101ExpandAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
      private boolean cancelled;
      @Override
      public void onAnimationCancel (android.animation.Animator animation) {
        cancelled = true;
      }
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (!cancelled && !tgx101Expanded) tgx101CloseLayout();
      }
    });
    tgx101ExpandAnimator.start();
  }

  private void tgx101CloseLayout () {
    tgx101LayoutOpen = false;
    ((LinearLayoutManager) recyclerView.getLayoutManager()).scrollToPositionWithOffset(0, 0);
    updateOffset();
  }

  private int tgx101TotalHeight () {
    return rootView != null ? rootView.getMeasuredHeight() - bottomInset - lastBottomMargin : 0;
  }

  private int tgx101RowHeight () {
    int count = currentItems != null ? currentItems.size() : 0;
    return count > 0 ? measureItemsHeight() / count : 0;
  }

  private int tgx101OpenHeight () {
    return Math.max(tgx101RowHeight(), Math.min(tgx101TotalHeight() / 2, measureItemsHeight()));
  }

  private int tgx101CappedItemsHeight () {
    if (!tgx101CanFold()) return measureItemsHeight();
    return tgx101LayoutOpen ? tgx101OpenHeight() : tgx101RowHeight();
  }

  /** the strip's height at rest, as provideHeight leaves it over the field: one row when it folds */
  public int tgx101RestHeight () {
    final int totalHeight = tgx101TotalHeight();
    return Math.min(totalHeight / 2, tgx101CanFold() ? tgx101RowHeight() : measureItemsHeight());
  }

  /** where the strip's top is drawn: the list's top, lowered while it opens or folds */
  private int tgx101DrawnTop (int top, int bottom) {
    if (!tgx101CanFold() || !tgx101LayoutOpen) return top;
    int row = tgx101RowHeight();
    float visible = row + (bottom - top - row) * tgx101Expand;
    return Math.max(top, Math.round(bottom - visible));
  }

  private final android.graphics.RectF tgx101TabRect = new android.graphics.RectF();
  private final android.graphics.Path tgx101Chevron = new android.graphics.Path();
  private static final float TGX101_CROSS_ZONE = 56f;

  // (vivo video 2026-12-18 23:52 «кнопка рядом со стрелкой не подходит… раскрытие по всему файлу, но "ещё" указать»): the
  // «N more ⌃» sits in the top row, by its cross, on the size's line — a solid pill, readable over any picture
  private void tgx101DrawTab (Canvas c, int top, int width) {
    if (!tgx101CanFold()) return;
    int count = currentItems.size();
    boolean open = tgx101Expanded;
    String text = open ? Lang.getString(R.string.Tgx101FilesCollapse) : Lang.getString(R.string.Tgx101FilesMore, count - 1);
    android.text.TextPaint paint = Paints.getMediumTextPaint(12f, Theme.getColor(ColorId.textNeutral), false);
    float textWidth = paint.measureText(text);
    float h = Screen.dp(22f), padding = Screen.dp(8f), chevron = Screen.dp(8f), gap = Screen.dp(4f);
    float w = padding + textWidth + gap + chevron + padding;
    float right = width - Screen.dp(TGX101_CROSS_ZONE);
    float cy = top + tgx101RowHeight() * .66f;
    tgx101TabRect.set(right - w, cy - h / 2f, right, cy + h / 2f);
    int fillColor = adapter.useDarkMode() ? Theme.getColor(ColorId.filling, ThemeId.NIGHT_BLACK) : Theme.fillingColor();
    tgx101FillPaint.setColor(fillColor);
    c.drawRoundRect(tgx101TabRect, h / 2f, h / 2f, tgx101FillPaint);
    c.drawRoundRect(tgx101TabRect, h / 2f, h / 2f, Paints.strokeSeparatorPaint(Theme.separatorColor()));
    float tx = tgx101TabRect.left + padding;
    android.graphics.Paint.FontMetrics fm = paint.getFontMetrics();
    c.drawText(text, tx, cy - (fm.ascent + fm.descent) / 2f, paint);
    float cx = tx + textWidth + gap + chevron / 2f;
    float half = chevron / 2f, rise = Screen.dp(2.5f);
    // ⌃ while it opens up, ⌄ while it folds down; turned by the opening
    float k = 1f - 2f * (tgx101LayoutOpen ? tgx101Expand : 0f);
    tgx101Chevron.reset();
    tgx101Chevron.moveTo(cx - half, cy + rise * k);
    tgx101Chevron.lineTo(cx, cy - rise * k);
    tgx101Chevron.lineTo(cx + half, cy + rise * k);
    c.drawPath(tgx101Chevron, Paints.getProgressPaint(Theme.getColor(ColorId.textNeutral), Screen.dp(1.5f)));
  }

  private boolean tgx101RowDown;
  private float tgx101RowX, tgx101RowY;

  /** a tap on a file (not its cross) opens or folds the strip; true for the UP of such a tap — the row must get a CANCEL */
  public boolean tgx101RowTap (MotionEvent e) {
    if (!tgx101CanFold()) {
      tgx101RowDown = false;
      return false;
    }
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        float x = e.getX() - recyclerView.getLeft() - recyclerView.getTranslationX();
        float y = e.getY() - recyclerView.getTop() - recyclerView.getTranslationY();
        int top = tgx101DrawnTop(detectRecyclerTopEdge(), recyclerView.getMeasuredHeight());
        tgx101RowDown = y >= top && y <= recyclerView.getMeasuredHeight() && x < recyclerView.getMeasuredWidth() - Screen.dp(TGX101_CROSS_ZONE);
        tgx101RowX = e.getX();
        tgx101RowY = e.getY();
        return false;
      }
      case MotionEvent.ACTION_MOVE:
        if (tgx101RowDown && Math.hypot(e.getX() - tgx101RowX, e.getY() - tgx101RowY) > Screen.getTouchSlop()) tgx101RowDown = false;
        return false;
      case MotionEvent.ACTION_UP:
        if (tgx101RowDown) {
          tgx101RowDown = false;
          UI.hapticVibrate(this, false);
          tgx101SetExpanded(!tgx101Expanded, true);
          return true;
        }
        return false;
      case MotionEvent.ACTION_CANCEL:
        tgx101RowDown = false;
        return false;
    }
    return false;
  }

  private int topOffset, bottomInset;

  private boolean setInsets (int topOffset, int bottomInset) {
    if (this.topOffset != topOffset || this.bottomInset != bottomInset) {
      this.topOffset = topOffset;
      this.bottomInset = bottomInset;
      return true;
    }
    return false;
  }

  @Override
  public void onApplyMarginInsets (View child, LayoutParams params, Rect legacyInsets, Rect insets, Rect insetsWithoutIme) {
    boolean changed;
    changed = Views.setMargins(params,
      legacyInsets.left,
      legacyInsets.top,
      legacyInsets.right,
      insets.bottom + lastBottomMargin
    );
    changed = setInsets(insets.top, insets.bottom) || changed;
    if (changed) {
      UI.post(this::updateOffset);
    }
  }

  private RootFrameLayout rootView;

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    rootView = Views.findAncestor(this, RootFrameLayout.class, true);
    getViewTreeObserver().addOnPreDrawListener(tgx101Follow);
  }

  // The keyboard, starting to close, tells its final place at once and the field glides there: laid out before the glide
  // began, the card was gone for one frame. Right before each frame it is put over the field as the field is drawn
  private final android.view.ViewTreeObserver.OnPreDrawListener tgx101Follow = () -> {
    tgx101FollowField();
    return true;
  };

  /** Also called by the chat when it moves the field: the system starts the keyboard's motion right before the frame too,
   *  after the listener above — the card had taken its place by the old shift */
  public void tgx101FollowField () {
    float dy = 0;
    if (tgx101Panel && visibleFactor > 0f && getParent() instanceof View && getHeight() > 0) {
      updatePosition(true);
      dy = ((View) getParent()).getHeight() - bottomInset - lastBottomMargin - getBottom();
    }
    if (getTranslationY() != dy) setTranslationY(dy);
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    getViewTreeObserver().removeOnPreDrawListener(tgx101Follow);
    rootView = null;
  }

  public int getMinItemsHeight () {
    return Math.min(measureItemsHeight(), getHeightLimit());
  }

  public static int getHeightLimit () {
    return Screen.smallestActualSide() / 2;
  }

  public ArrayList<InlineResult<?>> getCurrentItems () {
    return currentItems;
  }

  // Switch pm utils

  private CancellableResultHandler switchPmHandler;

  private void switchPm (final InlineResultButton button) {
    if (switchPmHandler != null) {
      switchPmHandler.cancel();
      switchPmHandler = null;
    }

    final ViewController<?> c = UI.getCurrentStackItem(getContext());
    long sourceChatId = 0;
    if (c instanceof MessagesController) {
      if (((MessagesController) c).comparePrivateUserId(button.getUserId())) {
        ((MessagesController) c).onSwitchPm(button);
        return;
      }
      sourceChatId = c.getChatId();
    }

    button.setSourceChatId(sourceChatId);

    switchPmHandler = new CancellableResultHandler() {
      @Override
      public void processResult (final TdApi.Object object) {
        final long chatId = TD.getChatId(object);
        if (chatId != 0) {
          UI.post(() -> {
            if (!isCancelled()) {
              setItems(null);
              delegate.tdlib().ui().openChat(c, chatId, new TdlibUi.ChatOpenParameters().keepStack().shareItem(new TGBotStart(delegate.tdlib().chatUserId(chatId), button.botStartParameter(), false, true)));
            }
          });
        } else {
          switch (object.getConstructor()) {
            case TdApi.Error.CONSTRUCTOR: {
              UI.showError(object);
              break;
            }
          }
        }
      }
    };
    delegate.tdlib().client().send(new TdApi.CreatePrivateChat(button.getUserId(), false), switchPmHandler);
  }

  // Interfaces

  public interface PickListener {
    default void onHashtagPick (InlineResultHashtag result) {}
    default void onMentionPick (InlineResultMention result, @Nullable String usernamelessText) {}
    default void onCommandPick (InlineResultCommand result, boolean isLongPress) {}
    default void onEmojiSuggestionPick (InlineResultEmojiSuggestion result) {}
    default void onInlineQueryResultPick (InlineResult<?> result) {}
  }

  private PickListener listener;

  public void setListener (PickListener listener) {
    this.listener = listener;
  }

  @Override
  public void onClick (View v) {
    int viewId = v.getId();
    if (viewId == R.id.btn_switchPmButton) {
      switchPm((InlineResultButton) v.getTag());
    } else if (viewId == R.id.result) {
      Object tag = v.getTag();
      if (tag != null && tag instanceof InlineResult) {
        InlineResult<?> result = (InlineResult<?>) tag;
        PickListener listener = findListener();
        if (listener == null) {
          return;
        }
        switch (result.getType()) {
          case InlineResult.TYPE_HASHTAG: {
            InlineResultHashtag hashtag = (InlineResultHashtag) result;
            listener.onHashtagPick(hashtag);
            break;
          }
          case InlineResult.TYPE_EMOJI_SUGGESTION: {
            InlineResultEmojiSuggestion suggestion = (InlineResultEmojiSuggestion) result;
            listener.onEmojiSuggestionPick(suggestion);
            break;
          }
          case InlineResult.TYPE_MENTION: {
            InlineResultMention mention = (InlineResultMention) result;
            listener.onMentionPick(mention, mention.isUsernameless() ? mention.getMention(true) : null);
            break;
          }
          case InlineResult.TYPE_COMMAND: {
            listener.onCommandPick((InlineResultCommand) result, false);
            break;
          }
          default: {
            listener.onInlineQueryResultPick(result);
            break;
          }
        }
      }
    }
  }

  private MessagesController findMessagesController () {
    ViewController<?> c = UI.getCurrentStackItem(getContext());
    return c instanceof MessagesController ? (MessagesController) c : null;
  }

  @Override
  public boolean onStickerClick (StickerSmallView view, View clickView, TGStickerObj sticker, boolean isMenuClick, TdApi.MessageSendOptions sendOptions) {
    Object tag = view.getTag();
    if (tag instanceof InlineResult) {
      InlineResult<?> result = (InlineResult<?>) tag;
      MessagesController c = findMessagesController();
      if (c != null) {
        c.sendInlineQueryResult(result.getQueryId(), result.getId(), true, true, sendOptions);
      }
    }
    return false;
  }

  @Override
  public long getStickerOutputChatId () {
    MessagesController c = findMessagesController();
    return c != null ? c.getChatId() : 0;
  }

  @Override
  public boolean canFindChildViewUnder (StickerSmallView view, int recyclerX, int recyclerY) {
    return true;
  }

  @Override
  public void setStickerPressed (StickerSmallView view, TGStickerObj sticker, boolean isPressed) {
    if (currentItems != null) {
      int i = 0;
      for (InlineResult<?> item : currentItems) {
        if (item.getType() == InlineResult.TYPE_STICKER && ((InlineResultSticker) item).getSticker().equals(sticker)) {
          final View childView = gridManager.findViewByPosition(i + 1);
          if (childView instanceof StickerSmallView) {
            ((StickerSmallView) childView).setStickerPressed(isPressed);
          } else {
            adapter.notifyItemChanged(i);
          }
          break;
        }
        i++;
      }
    }
  }

  @Override
  public boolean needsLongDelay (StickerSmallView view) {
    return true;
  }

  @Override
  public void onStickerPreviewOpened (StickerSmallView view, TGStickerObj sticker) {

  }

  @Override
  public void onStickerPreviewClosed (StickerSmallView view, TGStickerObj thisSticker) {

  }

  @Override
  public void onStickerPreviewChanged (StickerSmallView view, TGStickerObj otherOrThisSticker) {

  }

  @Override
  public int getStickersListTop () {
    return (int) getTranslationY();
  }

  @Override
  public int getViewportHeight () {
    MessagesController c = findMessagesController();
    if (c != null) {
      return c.getStickerSuggestionPreviewViewportHeight();
    } else {
      return getMeasuredHeight();
    }
  }
}
