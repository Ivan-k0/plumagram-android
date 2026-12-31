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
 * File created on 31/05/2023
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.attach.CustomItemAnimator;
import org.thunderdog.challegram.component.emoji.MediaStickersAdapter;
import org.thunderdog.challegram.component.sticker.StickerSmallView;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGReaction;
import org.thunderdog.challegram.data.TGStickerSetInfo;
import org.thunderdog.challegram.loader.gif.GifFile;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.StickersListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.StickerSetsDataProvider;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.EmojiLayout;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.emoji.EmojiLayoutRecyclerController;
import org.thunderdog.challegram.widget.emoji.header.EmojiCategoriesRecyclerView;
import org.thunderdog.challegram.widget.emoji.header.EmojiHeaderView;
import org.thunderdog.challegram.widget.emoji.section.EmojiSection;
import org.thunderdog.challegram.widget.emoji.section.EmojiSectionView;
import org.thunderdog.challegram.widget.emoji.section.StickerSectionView;

import java.util.ArrayList;
import java.util.Arrays;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.StringUtils;

public class ReactionsPickerController extends ViewController<MessageOptionsPagerController.State>
  implements StickersListener, EmojiLayoutRecyclerController.Callback,
  StickerSmallView.StickerMovementCallback, FactorAnimator.Target {

  private MessageOptionsPagerController.State state;
  private EmojiLayoutRecyclerController reactionsController;
  private CustomRecyclerView recyclerView;
  private MediaStickersAdapter adapter;

  public ReactionsPickerController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public boolean supportsBottomInset () {
    return true;
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    Views.applyBottomInset(recyclerView, extraBottomInsetWithoutIme);
    Views.setLayoutHeight(bottomHeaderViewGroup, HeaderView.getSize(false) + extraBottomInsetWithoutIme);
    if (bottomHeaderView != null) {
      bottomHeaderView.setBackgroundHeight(HeaderView.getSize(false) + extraBottomInsetWithoutIme);
    }
  }

  @Override
  protected View onCreateView (Context context) {
    ArrayList<EmojiSection> emojiSections = new ArrayList<>(3);
    if (state.needShowCustomEmojiInsidePicker && tgx101RowHeight == 0) { // in the card the search is a field of its own
      emojiSections.add(new EmojiSection(this, -14, R.drawable.baseline_search_24, R.drawable.baseline_search_24)/*.setFactor(1f, false)*/.setMakeFirstTransparent().setOffsetHalf(false));
    }
    emojiSections.add(new EmojiSection(this, 0, R.drawable.baseline_favorite_24, R.drawable.baseline_favorite_24)/*.setFactor(1f, false)*/.setMakeFirstTransparent());
    if (state.hasNonSelectedCustomReactions && state.isPremium) {
      emojiSections.add(new EmojiSection(this, 1, R.drawable.baseline_access_time_24, R.drawable.baseline_watch_later_24)/*.setFactor(1f, false)*/.setMakeFirstTransparent());
    }
    bottomHeaderCell = new EmojiHeaderView(context, this, this, emojiSections, null, false);
    bottomHeaderCell.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, HeaderView.getSize(false)));
    bottomHeaderCell.setIsPremium(true, false);
    bottomHeaderCell.setSectionsOnLongClickListener(this::onEmojiHeaderLongClick);
    bottomHeaderCell.setSectionsOnClickListener(this::onStickerSectionClick);

    recyclerView = onCreateRecyclerView();
    Views.applyBottomInset(recyclerView, extraBottomInsetWithoutIme);
    recyclerView.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> reactionsController.invalidateStickerObjModifiers());
    recyclerView.setItemAnimator(null);
    recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {}

      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        if (!reactionsController.isNeedIgnoreScroll() && !isIgnoreMovement) {
          setCurrentStickerSectionByPosition(EmojiLayout.STICKERS_INSTALLED_CONTROLLER_ID, reactionsController.getStickerSetSection(tgx101RowHeight != 0 ? 0 : HeaderView.getSize(true) + EmojiLayout.getHeaderPadding()), true, true);
        }
      }
    });

    genTopHeader();
    genBottomHeader();
    buildCells();
    loadStickers();
    return recyclerView;
  }

  public static final float RECYCLER_VIEW_LEFT_RIGHT_PADDING = 9.5f;
  private static final float DEFAULT_STICKER_PADDING_DP = 5.5f;

  public CustomRecyclerView onCreateRecyclerView () {
    reactionsController = new EmojiLayoutRecyclerController(context, tdlib, R.id.controller_emojiLayoutReactions);
    reactionsController.setStickerObjModifier(this::modifyStickerObj);
    adapter = new MediaStickersAdapter(this, this, false, this) {
      @Override
      public void onBindViewHolder (StickerHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        int type = getItemViewType(position);
        if (type == StickerHolder.TYPE_STICKER) {
          TGStickerObj stickerObj = getSticker(position);
          ((StickerSmallView) holder.itemView).setPadding(Screen.dp(stickerObj != null && stickerObj.isEmojiReaction() ? 0: DEFAULT_STICKER_PADDING_DP));
          ((StickerSmallView) holder.itemView).setChosen(stickerObj != null && state.chosenReactions != null && stickerObj.getReactionType() != null && state.chosenReactions.contains(TD.makeReactionKey(stickerObj.getReactionType())));
        }

        holder.itemView.setVisibility(position <= reactionsController.getSpanCount() || isFullyVisible ? View.VISIBLE: View.INVISIBLE);
      }
    };


    adapter.setLayoutParams(new MediaStickersAdapter.LayoutParams(
      (int) (HeaderView.getSize(true) + MessageOptionsPagerController.getPickerTopPadding()),
      Screen.dp(RECYCLER_VIEW_LEFT_RIGHT_PADDING),
      Screen.dp(8f),
      Screen.dp(21 - 9.5f),
      getItemHeight()
    ));
    adapter.setRepaintingColorId(ColorId.text);

    reactionsController.setArguments(this);
    reactionsController.setAdapter(adapter);
    reactionsController.setItemWidth(9, 38);

    CustomRecyclerView recyclerView = (CustomRecyclerView) reactionsController.getValue();
    recyclerView.setPadding(Screen.dp(RECYCLER_VIEW_LEFT_RIGHT_PADDING), 0, Screen.dp(RECYCLER_VIEW_LEFT_RIGHT_PADDING), 0);
    return recyclerView;
  }

  public int measureItemsHeight () {
    return reactionsController.getItemsHeight(false);
  }

  public int getItemWidth () {
    return (recyclerView.getMeasuredWidth() - recyclerView.getPaddingLeft() - recyclerView.getPaddingRight()) / reactionsController.getSpanCount();
  }

  public int getItemHeight () {
    return tgx101RowHeight != 0 ? tgx101RowHeight : tgx101SpanCount != 0 ? Screen.dp(48) : Screen.dp(45);
  }

  private int tgx101RowHeight;

  /** TGx101 (user 2026-12-31, the card in the menu's place): how tall a row is. Before the view is made */
  public void tgx101SetRowHeight (int height) {
    tgx101RowHeight = height;
  }

  /** The packs over the emoji: with Premium only, nobody else can put their emoji */
  public static boolean tgx101HasStrip (MessageOptionsPagerController.State state) {
    return state.needShowCustomEmojiInsidePicker;
  }

  /** The last place of the first row stays free: the arrow that folds the card is there */
  public void tgx101LeaveCorner () {
    reactionsController.tgx101SetWideAt(reactionsController.getSpanCount() - 1); // position 0 is the room at the top
  }

  // TGx101 (user 2026-11-24 «смайлы мелковатые, 8 в ряд достаточно»): the picker inside the message menu's panel
  private int tgx101SpanCount;

  public void tgx101SetSpanCount (int spanCount) {
    tgx101SpanCount = spanCount;
    if (reactionsController != null) reactionsController.setSpanCount(spanCount);
  }

  public float getTopHeaderVisibility () {
    return topHeaderVisibility.getFloatValue();
  }

  public CustomRecyclerView getRecyclerView () {
    return recyclerView;
  }

  private void buildCells () {
    ArrayList<TGStickerSetInfo> emojiPacks = new ArrayList<>();
    ArrayList<MediaStickersAdapter.StickerItem> emojiItems = new ArrayList<>();
    ArrayList<MediaStickersAdapter.StickerItem> emojiItemsCustom = new ArrayList<>();

    TdApi.AvailableReaction[] reactions = state.availableReactions;
    if (reactions != null) {
      emojiItems.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_KEYBOARD_TOP));

      TGStickerSetInfo pack = TGStickerSetInfo.fromEmojiSection(tdlib, 0, -1, reactions.length);
      pack.setStartIndex(emojiItems.size());
      pack.setIsRecent();
      emojiItems.ensureCapacity(reactions.length);
      emojiPacks.add(pack);

      for (TdApi.AvailableReaction reaction: reactions) {
        final boolean isClassicEmojiReaction = reaction.type.getConstructor() == TdApi.ReactionTypeEmoji.CONSTRUCTOR;
        TGReaction reactionObj = tdlib.getReaction(reaction.type);
        TGStickerObj stickerObj = reactionObj != null ? reactionObj.newCenterAnimationSicker(): null;
        if (stickerObj != null) {
          stickerObj.setPreviewOptimizationMode(GifFile.OptimizationMode.EMOJI_PREVIEW);
          if (isClassicEmojiReaction) {
            if (stickerObj.getPreviewAnimation() != null) {
              stickerObj.getPreviewAnimation().setRepeatCount(3); // TGx101 (user 2026-12-10 «проигрываются всего один раз, а должны 3»)
            }
          }
        } else {
          Log.i("WTF_DEBUG", "Can't load sticker");
        }
        if (isClassicEmojiReaction || state.chosenReactions.contains(TD.makeReactionKey(reaction.type)) || !state.isPremium) {
          emojiItems.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_STICKER, stickerObj));
        } else {
          emojiItemsCustom.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_STICKER, stickerObj));
        }
      }
    }

    if (!emojiItemsCustom.isEmpty()) {
      TGStickerSetInfo pack = TGStickerSetInfo.fromEmojiSection(tdlib, 1, R.string.Recent, emojiItemsCustom.size());
      pack.setStartIndex(emojiItems.size());
      pack.setIsDefaultEmoji();

      emojiPacks.get(0).setSize(reactions.length - emojiItemsCustom.size());

      emojiPacks.add(pack);
      emojiItems.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_HEADER, pack));
      emojiItems.addAll(emojiItemsCustom);
    }

    emojiItems.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_EMPTY));

    reactionsController.setStickers(emojiPacks, emojiItems);
  }

  private void onStickerSectionClick (View v) {
    /*if (scrollState != androidx.viewpager.widget.ViewPager.SCROLL_STATE_IDLE) {
      return;
    }*/

    final int viewId = v.getId();
    if (viewId == R.id.btn_stickerSet) {
      TGStickerSetInfo info = ((StickerSectionView) v).getStickerSet();
      if (info != null) {
        tgx101ClearSearch(); // a pack tapped over what was found: the whole list comes back first
        int index = reactionsController.indexOfStickerSet(info);
        if (tgx101RowHeight != 0) reactionsController.tgx101GlideToItem(index); else
        reactionsController.scrollToStickerSet(index, HeaderView.getSize(true), false, true);
      }
    } else if (viewId == R.id.btn_section) {
      EmojiSection section = ((EmojiSectionView) v).getSection();
      if (section.index == -14) {
        bottomHeaderView.openSearchMode(true, false);
        return;
      }
      tgx101ClearSearch();
      if (section.index >= 0 && section.index < reactionsController.stickerSets.size()) {
        final int item = section.index == 0 ? 0 : reactionsController.stickerSets.get(section.index).getStartIndex();
        if (tgx101RowHeight != 0) reactionsController.tgx101GlideToItem(item); else
        reactionsController.scrollToStickerSet(item, HeaderView.getSize(true), false, true);
      }
    }
  }

  public void scrollToDefaultPosition (int offset) {
    reactionsController.scrollToStickerSet(0, offset, -offset, false, true);
  }

  /* * */

  public void prepareToShow () {
    if (recyclerView.getItemAnimator() == null) {
      recyclerView.setItemAnimator(new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 180L));
    }
    setIsFullyVisible(true);
  }

  private boolean loadingStickers;

  private void loadStickers () {
    if (loadingStickers || !state.needShowCustomEmojiInsidePicker) {
      return;
    }

    loadingStickers = true;
    tdlib.client().send(new TdApi.GetInstalledStickerSets(new TdApi.StickerTypeCustomEmoji()), stickerSetsHandler());
  }

  private Client.ResultHandler stickerSetsHandler () {
    return object -> {
      switch (object.getConstructor()) {
        case TdApi.StickerSets.CONSTRUCTOR: {
          TdApi.StickerSetInfo[] rawStickerSets = ((TdApi.StickerSets) object).sets;

          final ArrayList<TGStickerSetInfo> stickerSets = new ArrayList<>(rawStickerSets.length);
          final ArrayList<MediaStickersAdapter.StickerItem> items = new ArrayList<>();

          if (rawStickerSets.length > 0) {
            int startIndex = this.adapter.getItemCount();

            for (TdApi.StickerSetInfo rawInfo : rawStickerSets) {
              TGStickerSetInfo info = new TGStickerSetInfo(tdlib, rawInfo);
              if (info.getSize() == 0) {
                continue;
              }
              stickerSets.add(info);
              info.setStartIndex(startIndex);
              items.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_HEADER, info));
              for (int i = 0; i < rawInfo.size; i++) {
                TGStickerObj sticker = new TGStickerObj(tdlib, i < rawInfo.covers.length ? rawInfo.covers[i] : null, null, rawInfo.stickerType);
                sticker.setStickerSetId(rawInfo.id, null);
                sticker.setDataProvider(stickerSetsDataProvider());
                items.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_STICKER, sticker));
              }
              startIndex += rawInfo.size + 1;
            }
          }

          runOnUiThreadOptional(() -> {
            /*if (getArguments() != null) {
              getArguments().setEmojiPacks(stickerSets);
            }*/
            setStickers(stickerSets, items);
          });

          break;
        }
        case TdApi.Error.CONSTRUCTOR: {
          UI.showError(object);
          break;
        }
      }
    };
  }

  private void setStickers (ArrayList<TGStickerSetInfo> stickerSets, ArrayList<MediaStickersAdapter.StickerItem> items) {
    this.reactionsController.addStickers(stickerSets, items);
    this.loadingStickers = false;
    if (stickerSetsDataProvider != null) {
      this.stickerSetsDataProvider.clear();
    }
    bottomHeaderCell.setStickerSets(stickerSets);
    recyclerView.invalidateItemDecorations();
  }

  /* * */

  @Override
  public int getId () {
    return R.id.controller_reactionsPicker;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.ReactionsPickerHeader);
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    return fakeControllerForBottomHeader != null && fakeControllerForBottomHeader.performOnBackPressed(fromTop, commit) || super.performOnBackPressed(fromTop, commit);
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_CLOSE;
  }

  @Override
  protected boolean allowMenuReuse () {
    return false;
  }

  @Override
  protected int getHeaderTextColorId () {
    return ColorId.text;
  }

  @Override
  protected int getHeaderColorId () {
    return ColorId.filling;
  }

  @Override
  protected int getHeaderIconColorId () {
    return ColorId.icon;
  }

  @Override
  public boolean needsTempUpdates () {
    return true;
  }

  @Override
  public void setArguments (MessageOptionsPagerController.State args) {
    this.state = args;
    super.setArguments(args);
  }

  @Override
  public void destroy () {
    super.destroy();
    reactionsController.destroy();
    if (bottomHeaderView != null) {
      bottomHeaderView.performDestroy(); // its controller is a stand-in nobody destroys: the header stayed in static lists with the whole menu
    }
  }

  @Override
  public boolean onStickerClick (StickerSmallView view, View clickView, TGStickerObj sticker, boolean isMenuClick, TdApi.MessageSendOptions sendOptions) {
    TdApi.ReactionType reactionType = sticker.isCustomEmoji() ?
      new TdApi.ReactionTypeCustomEmoji(sticker.getCustomEmojiId()): sticker.getReactionType();

    TGReaction reaction = tdlib.getReaction(reactionType);
    if (reaction == null && sticker.isCustomEmoji() && sticker.getSticker() != null) {
      reaction = new TGReaction(tdlib, sticker.getSticker());
    }

    if (reaction != null) {
      getArgumentsStrict().onReactionClickListener.onReactionClick(clickView, reaction, false);
      return true;
    }
    return false;
  }

  @Override
  public boolean onStickerLongClick (StickerSmallView view, TGStickerObj sticker) {
    TdApi.ReactionType reactionType = sticker.isCustomEmoji() ?
      new TdApi.ReactionTypeCustomEmoji(sticker.getCustomEmojiId()): sticker.getReactionType();

    TGReaction reaction = tdlib.getReaction(reactionType);
    if (reaction == null && sticker.isCustomEmoji() && sticker.getSticker() != null) {
      reaction = new TGReaction(tdlib, sticker.getSticker());
    }

    if (reaction != null) {
      getArgumentsStrict().onReactionClickListener.onReactionClick(view, reaction, true);
    }

    return true;
  }

  @Override
  public long getStickerOutputChatId () {
    return 0;
  }

  @Override
  public void setStickerPressed (StickerSmallView view, TGStickerObj sticker, boolean isPressed) {

  }

  @Override
  public boolean canFindChildViewUnder (StickerSmallView view, int recyclerX, int recyclerY) {
    return false;
  }

  @Override
  public boolean needsLongDelay (StickerSmallView view) {
    return false;
  }

  @Override
  public int getStickersListTop () {
    return 0;
  }

  @Override
  public int getViewportHeight () {
    return 0;
  }



  /* Emoji Layout Callbacks */

  private boolean isIgnoreMovement;

  public boolean isIgnoreMovement () {
    return isIgnoreMovement;
  }

  @Override
  public void setIgnoreMovement (boolean silent) {
    isIgnoreMovement = silent;
  }

  @Override
  public void resetScrollState (boolean silent) {

  }

  @Override
  public void moveHeader (int totalDy) {

  }

  @Override
  public void setHasNewHots (int controllerId, boolean hasHots) {

  }

  @Override
  public boolean onStickerClick (int controllerId, StickerSmallView view, View clickView, TGStickerSetInfo stickerSet, TGStickerObj sticker, boolean isMenuClick, TdApi.MessageSendOptions sendOptions) {
    return false;
  }

  @Override
  public boolean canFindChildViewUnder (int controllerId, StickerSmallView view, int recyclerX, int recyclerY) {
    return true;
  }

  @Override
  public Context getContext () {
    return context;
  }

  @Override
  public boolean isUseDarkMode () {
    return false;
  }

  @Override
  public long findOutputChatId () {
    return 0;
  }

  @Override
  public void onSectionInteracted (int mediaType, boolean interactionFinished) {

  }

  @Override
  public void onSectionInteractedScroll (int mediaType, boolean moved) {

  }

  @Override
  public void setCurrentStickerSectionByPosition (int controllerId, int i, boolean isStickerSection, boolean animated) {
    bottomHeaderCell.setCurrentStickerSectionByPosition(i + (state.needShowCustomEmojiInsidePicker && tgx101RowHeight == 0 ? 1: 0), animated);
  }

  @Override
  public void onAddStickerSection (int controllerId, int section, TGStickerSetInfo info) {
    bottomHeaderCell.addStickerSection(section, info);
  }

  @Override
  public void onMoveStickerSection (int controllerId, int fromSection, int toSection) {
    bottomHeaderCell.moveStickerSection(fromSection, toSection);
  }

  @Override
  public void onRemoveStickerSection (int controllerId, int section) {
    bottomHeaderCell.removeStickerSection(section + (tgx101RowHeight == 0 ? 1 : 0));
  }

  @Override
  public boolean isAnimatedEmojiOnly () {
    return false;
  }

  @Override
  public float getHeaderHideFactor () {
    return 0;
  }

  @Override
  public void hideSoftwareKeyboard () {
    if (fakeControllerForBottomHeader != null) {
      fakeControllerForBottomHeader.hideSoftwareKeyboard();
    }
    super.hideSoftwareKeyboard();
  }


  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (headerView != null) {
      headerView.resetColors(this, null);
    }
    if (bottomHeaderView != null) {
      bottomHeaderView.resetColors(this, null);
    }
  }



  /* Data provider */

  private StickerSetsDataProvider stickerSetsDataProvider;

  private StickerSetsDataProvider stickerSetsDataProvider() {
    if (stickerSetsDataProvider != null) {
      return stickerSetsDataProvider;
    }

    return stickerSetsDataProvider = new StickerSetsDataProvider(tdlib) {
      @Override
      protected boolean needIgnoreRequests (long stickerSetId, TGStickerObj stickerObj) {
        return reactionsController.isIgnoreRequests(stickerSetId);
      }

      @Override
      protected int getLoadingFlags (long stickerSetId, TGStickerObj stickerObj) {
        return FLAG_REGULAR;
      }

      @Override
      protected void applyStickerSet (TdApi.StickerSet stickerSet, int flags) {
        if (BitwiseUtils.hasFlag(flags, FLAG_REGULAR)) {
          reactionsController.applyStickerSet(stickerSet, this, false);
        }
      }
    };
  }


  /* Visibility control */

  private boolean isFullyVisible = false;

  public void setIsFullyVisible (boolean isFullyVisible) {
    if (this.isFullyVisible == isFullyVisible) {
      return;
    }

    this.isFullyVisible = isFullyVisible;

    int itemsCount = adapter.getItemCount();
    int start = reactionsController.getSpanCount() + 1;
    if (itemsCount > start) {
      adapter.notifyItemRangeChanged(start, itemsCount - start);
    }
  }



  /* Top Header */

  private LinearLayout topHeaderViewGroup;

  public HeaderView getTopHeaderView () {
    return headerView;
  }

  public ViewGroup getTopHeaderViewGroup () {
    return topHeaderViewGroup;
  }

  private boolean topHeaderVisibilityValue;

  public void setTopHeaderVisibility (boolean isVisible) {
    if (topHeaderVisibilityValue == isVisible) {
      return;
    }
    topHeaderVisibilityValue = isVisible;
    UI.post(() -> {
      topHeaderViewGroup.setVisibility(View.VISIBLE);
      topHeaderVisibility.setValue(isVisible, true);
    });
  }



  private void genTopHeader () {
    headerView = new HeaderView(context) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        super.onTouchEvent(e);
        return true;
      }
    };
    headerView.initWithSingleController(this, false);
    headerView.setBackgroundHeight(Screen.dp(56));
    headerView.getBackButton().setIsReverse(true);
    addThemeInvalidateListener(headerView);

    View lickView = new View(context) {
      @Override
      protected void dispatchDraw (Canvas canvas) {
        canvas.drawRect(0, 0, getMeasuredWidth(), getMeasuredHeight(),
          Paints.fillingPaint(ColorUtils.compositeColors(Theme.getColor(ColorId.statusBar), Theme.getColor(ColorId.headerLightBackground))));
      }
    };
    lickView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, HeaderView.getTopOffset()));
    addThemeInvalidateListener(lickView);

    topHeaderViewGroup = new LinearLayout(context);
    topHeaderViewGroup.setOrientation(LinearLayout.VERTICAL);
    topHeaderViewGroup.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, HeaderView.getSize(true) + ShadowView.simpleBottomShadowHeight()));
    topHeaderViewGroup.addView(lickView);
    topHeaderViewGroup.addView(headerView);
    topHeaderViewGroup.setVisibility(View.GONE);
    topHeaderViewGroup.setAlpha(0f);
  }



  /* Bottom Header */

  private FrameLayout bottomHeaderViewGroup;
  private FakeControllerForBottomHeader fakeControllerForBottomHeader;
  private HeaderView bottomHeaderView;
  private EmojiHeaderView bottomHeaderCell;
  private EmojiCategoriesRecyclerView emojiTypesRecyclerView;
  private boolean ignoreSearchInputUpdates;

  public HeaderView getBottomHeaderView () {
    return bottomHeaderView;
  }

  public FrameLayout getBottomHeaderViewGroup () {
    return bottomHeaderViewGroup;
  }

  protected void onBottomHeaderEnterSearchMode () {

  }

  protected void onBottomHeaderLeaveSearchMode () {

  }

  public void closeBottomHeaderSearchMode (boolean animated) {
    bottomHeaderView.closeSearchMode(animated, null);
  }

  private void genBottomHeader () {
    fakeControllerForBottomHeader = new FakeControllerForBottomHeader(context, tdlib) {
      @Override
      public View getCustomHeaderCell () {
        return bottomHeaderCell;
      }

      @Override
      protected void onEnterSearchMode () {
        super.onEnterSearchMode();

        emojiTypesRecyclerView.reset();
        emojiTypesRecyclerView.scrollToPosition(0);
        emojiTypesRecyclerView.setVisibility(View.VISIBLE);
        emojiTypesRecyclerView.setAlpha(bottomHeaderSearchModeVisibility.getFloatValue());
        bottomHeaderSearchModeVisibility.setValue(true, true);
        searchEmojiImpl(null, false);
        onBottomHeaderEnterSearchMode();
      }

      @Override
      protected void onSearchInputChanged (String query) {
        super.onSearchInputChanged(query);
        if (!ignoreSearchInputUpdates) {
          emojiTypesRecyclerView.reset();
          searchEmojiImpl(query, false);
        }
      }

      @Override
      protected void onLeaveSearchMode () {
        super.onLeaveSearchMode();
        bottomHeaderSearchModeVisibility.setValue(false, true);
        searchEmojiImpl(null, false);
      }

      @Override
      protected void onAfterLeaveSearchMode () {
        super.onAfterLeaveSearchMode();
        onBottomHeaderLeaveSearchMode();
      }
    };

    bottomHeaderView = new HeaderView(context) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        super.onTouchEvent(e);
        return true;
      }
    };
    bottomHeaderView.initWithSingleController(fakeControllerForBottomHeader, false);
    bottomHeaderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.BOTTOM));
    bottomHeaderView.setBackgroundHeight(HeaderView.getSize(false) + extraBottomInsetWithoutIme);
    fakeControllerForBottomHeader.attachHeaderViewWithoutNavigation(bottomHeaderView);

    emojiTypesRecyclerView = new EmojiCategoriesRecyclerView(context);
    emojiTypesRecyclerView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT | Gravity.BOTTOM, Screen.dp(56), 0, 0, 0));
    emojiTypesRecyclerView.setAlpha(0);
    emojiTypesRecyclerView.setVisibility(View.GONE);
    emojiTypesRecyclerView.init(this, this::searchEmojiSection);
    emojiTypesRecyclerView.setMinimalLeftPadding(((int) U.measureText(Lang.getString(R.string.Search), Paints.getRegularTextPaint(16))) + Screen.dp(68 - 56));

    bottomHeaderViewGroup = new FrameLayout(context);
    bottomHeaderViewGroup.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, HeaderView.getSize(false) + extraBottomInsetWithoutIme, Gravity.BOTTOM));
    bottomHeaderViewGroup.addView(bottomHeaderView);
    bottomHeaderViewGroup.addView(emojiTypesRecyclerView);
  }

  private String lastEmojiSearchRequest;

  // TGx101 (user 2026-12-31 «ты сделал поиск смайлов как в эталоне? Поле, папки и сам поиск»): in the message menu's card the
  // search is a field under the packs, with the kinds of emoji in it. It finds the plain reactions too (the full window's looked
  // through the packs only), so it is there without Premium as well
  private @Nullable android.widget.EditText tgx101Field;

  public View tgx101SearchField () {
    FrameLayout row = new FrameLayout(context);
    android.graphics.drawable.GradientDrawable back = new android.graphics.drawable.GradientDrawable();
    back.setColor(Theme.getColor(ColorId.background));
    back.setCornerRadius(Screen.dp(18f));
    row.setBackgroundDrawable(back);

    android.widget.ImageView icon = new android.widget.ImageView(context);
    icon.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
    icon.setImageResource(R.drawable.baseline_search_24);
    icon.setColorFilter(Theme.getColor(ColorId.icon));
    row.addView(icon, FrameLayoutFix.newParams(Screen.dp(20f), Screen.dp(20f), Gravity.LEFT | Gravity.CENTER_VERTICAL, Screen.dp(10f), 0, 0, 0));

    final android.widget.EditText field = new android.widget.EditText(context);
    field.setBackgroundDrawable(null);
    field.setPadding(0, 0, 0, 0);
    field.setSingleLine(true);
    field.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
    field.setTypeface(org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
    field.setTextColor(Theme.textAccentColor());
    field.setHintTextColor(Theme.getColor(ColorId.textPlaceholder));
    field.setHint(Lang.getString(R.string.Search));
    field.setGravity(Gravity.CENTER_VERTICAL | (Lang.rtl() ? Gravity.RIGHT : Gravity.LEFT));
    field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH | android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    row.addView(field, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT, Screen.dp(36f), 0, Screen.dp(36f), 0));
    tgx101Field = field;

    final EmojiCategoriesRecyclerView kinds = emojiTypesRecyclerView;
    bottomHeaderViewGroup.removeView(kinds);
    kinds.tgx101InField(ColorId.background);
    kinds.setMinimalLeftPadding((int) U.measureText(Lang.getString(R.string.Search), Paints.getRegularTextPaint(15)) + Screen.dp(4f));
    kinds.setAlpha(1f);
    kinds.setVisibility(View.VISIBLE);
    row.addView(kinds, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT, Screen.dp(36f), 0, Screen.dp(10f), 0));

    final android.widget.ImageView clear = new android.widget.ImageView(context);
    clear.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    clear.setImageResource(R.drawable.baseline_close_18);
    clear.setColorFilter(Theme.getColor(ColorId.icon));
    clear.setContentDescription(Lang.getString(R.string.Clear));
    clear.setVisibility(View.GONE);
    clear.setOnClickListener(v -> field.setText(""));
    row.addView(clear, FrameLayoutFix.newParams(Screen.dp(36f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));

    field.addTextChangedListener(new android.text.TextWatcher() {
      @Override public void beforeTextChanged (CharSequence s, int start, int count, int after) { }
      @Override public void onTextChanged (CharSequence s, int start, int before, int count) { }

      @Override
      public void afterTextChanged (android.text.Editable s) {
        final boolean typed = s.length() > 0;
        kinds.setVisibility(typed ? View.GONE : View.VISIBLE);
        clear.setVisibility(typed ? View.VISIBLE : View.GONE);
        if (ignoreSearchInputUpdates) return;
        kinds.reset();
        tgx101Search(s.toString().trim(), false);
      }
    });
    return row;
  }

  /** What was looked for goes, and the keyboard with it */
  public void tgx101ClearSearch () {
    if (tgx101Field == null) return;
    org.thunderdog.challegram.tool.Keyboard.hide(tgx101Field);
    tgx101Field.clearFocus();
    ignoreSearchInputUpdates = true;
    tgx101Field.setText("");
    ignoreSearchInputUpdates = false;
    emojiTypesRecyclerView.reset();
    tgx101Search(null, false);
  }

  public @Nullable android.widget.EditText tgx101Field () {
    return tgx101Field;
  }

  public void tgx101HideKeyboard () {
    if (tgx101Field != null && tgx101Field.isFocused()) org.thunderdog.challegram.tool.Keyboard.hide(tgx101Field);
  }

  private static String tgx101Plain (String emoji) {
    return emoji.replace("\uFE0F", "");
  }

  private void tgx101Search (@Nullable final String request, boolean isEmojiString) {
    if (StringUtils.equalsOrBothEmpty(lastEmojiSearchRequest, request)) return;
    if (StringUtils.isEmpty(lastEmojiSearchRequest)) {
      emojiPacksSaved = new ArrayList<>(reactionsController.stickerSets);
      emojiItemsSaved = new ArrayList<>(adapter.getItems());
    }
    lastEmojiSearchRequest = request;
    if (StringUtils.isEmpty(request)) {
      reactionsController.clearAllItems();
      reactionsController.setStickers(emojiPacksSaved, emojiItemsSaved);
      emojiPacksSaved = null;
      emojiItemsSaved = null;
      recyclerView.scrollToPosition(0);
      return;
    }
    // what is shown stays till there is something found: no empty list between two letters
    if (isEmojiString) {
      tgx101Found(request, true, request.split(" "));
    } else {
      tdlib.send(new TdApi.SearchEmojis(request, U.getInputLanguages()), (found, error) -> {
        final java.util.ArrayList<String> emoji = new java.util.ArrayList<>();
        emoji.add(request); // an emoji itself can be typed
        if (found != null) for (TdApi.EmojiKeyword keyword : found.emojiKeywords) emoji.add(keyword.emoji);
        runOnUiThreadOptional(() -> tgx101Found(request, false, emoji.toArray(new String[0])));
      });
    }
  }

  private void tgx101Found (String request, boolean isEmojiString, String[] emoji) {
    if (!StringUtils.equalsOrBothEmpty(lastEmojiSearchRequest, request) || emojiItemsSaved == null) return;
    final java.util.HashSet<String> wanted = new java.util.HashSet<>();
    for (String e : emoji) wanted.add(tgx101Plain(e));
    final ArrayList<MediaStickersAdapter.StickerItem> plain = new ArrayList<>();
    for (MediaStickersAdapter.StickerItem item : emojiItemsSaved) {
      if (item.viewType != MediaStickersAdapter.StickerHolder.TYPE_STICKER || item.sticker == null || !item.sticker.isEmojiReaction()) continue;
      if (wanted.contains(tgx101Plain(((TdApi.ReactionTypeEmoji) item.sticker.getReactionType()).emoji))) plain.add(item);
    }
    if (!state.needShowCustomEmojiInsidePicker) {
      tgx101ShowFound(plain);
      return;
    }
    if (!plain.isEmpty()) tgx101ShowFound(plain);
    tdlib.ui().getEmojiStickers(new TdApi.StickerTypeCustomEmoji(), request, !isEmojiString, 2000, findOutputChatId()).getStickers((context, installed, recommended, b) -> {
      if (!StringUtils.equalsOrBothEmpty(lastEmojiSearchRequest, request) || emojiItemsSaved == null) return;
      final ArrayList<MediaStickersAdapter.StickerItem> items = new ArrayList<>(plain);
      for (int k = 0; k < 2; k++) {
        final TdApi.Sticker[] stickers = k == 0 ? installed : recommended;
        if (stickers == null) continue;
        for (TdApi.Sticker value : stickers) {
          TGStickerObj sticker = new TGStickerObj(tdlib, value, null, value.fullType);
          sticker.setReactionType(new TdApi.ReactionTypeCustomEmoji(value.id));
          items.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_STICKER, sticker));
        }
      }
      tgx101ShowFound(items);
    }, 0);
  }

  private void tgx101ShowFound (ArrayList<MediaStickersAdapter.StickerItem> found) {
    if (found.isEmpty()) {
      reactionsController.clearAllItems(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_TGX101_NOTHING_FOUND));
      return;
    }
    final ArrayList<MediaStickersAdapter.StickerItem> items = new ArrayList<>(1 + found.size());
    final ArrayList<TGStickerSetInfo> packs = new ArrayList<>(1);
    items.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_KEYBOARD_TOP));
    TGStickerSetInfo pack = TGStickerSetInfo.fromEmojiSection(tdlib, -1, -1, found.size());
    pack.setStartIndex(1);
    pack.setIsRecent();
    packs.add(pack);
    items.addAll(found);
    reactionsController.clearAllItems();
    reactionsController.setStickers(packs, items);
    recyclerView.scrollToPosition(0);
  }

  private void searchEmojiSection (String request) {
    if (tgx101Field != null) {
      tgx101Search(request, true);
      return;
    }
    ignoreSearchInputUpdates = true;
    fakeControllerForBottomHeader.clearSearchInput();
    ignoreSearchInputUpdates = false;

    searchEmojiImpl(request, true);
  }



  /*  */

  private boolean onEmojiHeaderLongClick (View v) {
    int viewId = v.getId();

    if (v instanceof StickerSectionView) {
      StickerSectionView sectionView = (StickerSectionView) v;
      TGStickerSetInfo info = sectionView.getStickerSet();
      removeStickerSet(info);
      return true;
    } else if (viewId == R.id.btn_section) {
      EmojiSection section = ((EmojiSectionView) v).getSection();
      if (section.index == 1) {
        showOptions(null, new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {
          Lang.getString(R.string.ClearRecentReactionsAction),
          Lang.getString(R.string.Cancel)
        }, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_auto_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
          if (id == R.id.btn_done) {
            TGStickerSetInfo info = reactionsController.getStickerSetBySectionIndex(1);
            if (info != null) {
              reactionsController.removeStickerSet(info);
            }
            tdlib.send(new TdApi.ClearRecentReactions(), tdlib.typedOkHandler());
          }
          return true;
        });
        return true;
      }
    }
    return false;
  }

  private void removeStickerSet (final TGStickerSetInfo info) {
    showOptions(null, new int[] {R.id.btn_copyLink, R.id.btn_archive, R.id.more_btn_delete}, new String[] {Lang.getString(R.string.CopyLink), Lang.getString(R.string.ArchivePack), Lang.getString(R.string.DeletePack)}, new int[] {OptionColor.NORMAL, OptionColor.NORMAL, OptionColor.RED}, new int[] {R.drawable.baseline_link_24, R.drawable.baseline_archive_24, R.drawable.baseline_delete_24}, (itemView, id) -> {
      if (id == R.id.more_btn_delete) {
        showOptions(Lang.getStringBold(R.string.RemoveEmojiSet, info.getTitle()), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getString(R.string.RemoveStickerSetAction), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (resultItemView, resultId) -> {
          if (resultId == R.id.btn_delete) {
            reactionsController.removeStickerSet(info);
            tdlib().client().send(new TdApi.ChangeStickerSet(info.getId(), false, false), tdlib().okHandler());
          }
          return true;
        });
      } else if (id == R.id.btn_archive) {
        showOptions(Lang.getStringBold(R.string.ArchiveEmojiSet, info.getTitle()), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getString(R.string.ArchiveStickerSetAction), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_archive_24, R.drawable.baseline_cancel_24}, (resultItemView, resultId) -> {
          if (resultId == R.id.btn_delete) {
            reactionsController.removeStickerSet(info);
            tdlib().client().send(new TdApi.ChangeStickerSet(info.getId(), false, true), tdlib().okHandler());
          }
          return true;
        });
      } else if (id == R.id.btn_copyLink) {
        TdApi.StickerSetInfo stickerSetInfo = info.getInfo();
        if (stickerSetInfo != null) {
          String url = tdlib().tMeStickerSetUrl(stickerSetInfo);
          UI.copyText(url, R.string.CopiedLink);
        }
      }
      return true;
    });
  }



  /* Search */

  private TdlibUi.EmojiStickers lastEmojiStickers;

  private ArrayList<TGStickerSetInfo> emojiPacksSaved;
  private ArrayList<MediaStickersAdapter.StickerItem> emojiItemsSaved;

  private void searchEmojiImpl (final String request, boolean isEmojiString) {
    if (StringUtils.equalsOrBothEmpty(lastEmojiSearchRequest, request)) {
      return;
    }

    if (StringUtils.isEmpty(lastEmojiSearchRequest) && !StringUtils.isEmpty(request)) {
      emojiPacksSaved = new ArrayList<>(reactionsController.stickerSets);
      emojiItemsSaved = new ArrayList<>(adapter.getItems());
    }

    lastEmojiSearchRequest = request;

    reactionsController.clearAllItems(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_PROGRESS));

    if (!StringUtils.isEmpty(request)) {
      if (lastEmojiStickers == null || !StringUtils.equalsOrBothEmpty(lastEmojiStickers.query, request)) {
        lastEmojiStickers = tdlib.ui().getEmojiStickers(new TdApi.StickerTypeCustomEmoji(), request, !isEmojiString, 2000, findOutputChatId());
      }
      lastEmojiStickers.getStickers((context, installedStickers, recommendedStickers, b) -> {
        if (StringUtils.equalsOrBothEmpty(lastEmojiSearchRequest, context.query)) {
          final ArrayList<TdApi.Sticker> stickers = new ArrayList<>(Arrays.asList(installedStickers));
          if (recommendedStickers != null) {
            stickers.addAll(Arrays.asList(recommendedStickers));
          }

          final ArrayList<MediaStickersAdapter.StickerItem> items = new ArrayList<>(1 + stickers.size());
          final ArrayList<TGStickerSetInfo> packs = new ArrayList<>(1);

          items.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_KEYBOARD_TOP));

          TGStickerSetInfo pack = TGStickerSetInfo.fromEmojiSection(tdlib, -1, -1, stickers.size());
          pack.setStartIndex(items.size());
          pack.setIsRecent();
          packs.add(pack);

          for (TdApi.Sticker value : stickers) {
            TGStickerObj sticker = new TGStickerObj(tdlib, value, null, value.fullType);
            sticker.setReactionType(new TdApi.ReactionTypeCustomEmoji(value.id));
            items.add(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_STICKER, sticker));
          }

          if (stickers.size() == 0) {
            reactionsController.clearAllItems(new MediaStickersAdapter.StickerItem(MediaStickersAdapter.StickerHolder.TYPE_NO_EMOJISETS));
          } else {
            reactionsController.clearAllItems();
            reactionsController.setStickers(packs, items);
          }
        }
      }, 0);
    } else {
      reactionsController.clearAllItems();
      reactionsController.setStickers(emojiPacksSaved, emojiItemsSaved);
      emojiPacksSaved = null;
      emojiItemsSaved = null;
    }
  }

  public TGStickerObj modifyStickerObj (TGStickerObj sticker) {
    sticker.setDisplayScale(1f);
    sticker.setPreviewOptimizationMode(GifFile.OptimizationMode.EMOJI_PREVIEW);
    return sticker;
  }


  /* * */

  private static class FakeControllerForBottomHeader extends ViewController<Void> {
    public FakeControllerForBottomHeader (@NonNull Context context, Tdlib tdlib) {
      super(context, tdlib);
    }

    @Override
    protected int getHeaderColorId () {
      return ColorId.filling;
    }

    @Override
    protected boolean useGraySearchHeader () {
      return true;
    }

    @Override
    protected View onCreateView (Context context) {
      return null;
    }

    @Override
    public int getId () {
      return 0;
    }

    @Override
    public boolean performOnBackPressed (boolean fromTop, boolean commit) {
      if (inSearchMode()) {
        if (commit) {
          closeSearchMode(null);
        }
        return true;
      }
      return super.performOnBackPressed(fromTop, commit);
    }
  }



  /* Animations */

  private static final int BOTTOM_HEADER_IN_SEARCH_MODE = 0;
  private static final int TOP_HEADER_IS_VISIBILITY = 1;

  private final BoolAnimator bottomHeaderSearchModeVisibility = new BoolAnimator(BOTTOM_HEADER_IN_SEARCH_MODE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 220L, false);
  private final BoolAnimator topHeaderVisibility = new BoolAnimator(TOP_HEADER_IS_VISIBILITY, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 220L, false);

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    if (id == BOTTOM_HEADER_IN_SEARCH_MODE) {
      emojiTypesRecyclerView.setAlpha(factor);
    } else if (id == TOP_HEADER_IS_VISIBILITY) {
      topHeaderViewGroup.setTranslationY(-HeaderView.getSize(true) * (1f - factor));
      topHeaderViewGroup.setAlpha(factor);
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    if (id == BOTTOM_HEADER_IN_SEARCH_MODE) {
      if (finalFactor == 0) {
        emojiTypesRecyclerView.setVisibility(View.GONE);
      }
    } else if (id == TOP_HEADER_IS_VISIBILITY) {
      if (finalFactor == 0) {
        topHeaderViewGroup.setVisibility(View.GONE);
      }
    }
  }
}
