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
 * File created on 01/09/2015 at 00:51
 */
package org.thunderdog.challegram.mediaview;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.Interpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.media3.common.PlaybackException;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.MediaCollectorDelegate;
import org.thunderdog.challegram.component.attach.CustomItemAnimator;
import org.thunderdog.challegram.component.attach.MediaLayout;
import org.thunderdog.challegram.component.attach.MediaToReplacePickerManager;
import org.thunderdog.challegram.component.chat.EmojiToneHelper;
import org.thunderdog.challegram.component.chat.InlineResultsWrap;
import org.thunderdog.challegram.component.chat.InputView;
import org.thunderdog.challegram.component.preview.FlingDetector;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.core.Media;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.TGMessageMedia;
import org.thunderdog.challegram.data.TGMessageText;
import org.thunderdog.challegram.data.TGWebPage;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.loader.ImageCache;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageFilteredFile;
import org.thunderdog.challegram.loader.ImageGalleryFile;
import org.thunderdog.challegram.loader.ImageLoader;
import org.thunderdog.challegram.loader.ImageReader;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.ImageStrictCache;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.loader.Watcher;
import org.thunderdog.challegram.loader.WatcherReference;
import org.thunderdog.challegram.mediaview.crop.CropAreaView;
import org.thunderdog.challegram.mediaview.crop.CropLayout;
import org.thunderdog.challegram.mediaview.crop.CropState;
import org.thunderdog.challegram.mediaview.crop.CropTargetView;
import org.thunderdog.challegram.mediaview.data.FiltersState;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.mediaview.data.MediaStack;
import org.thunderdog.challegram.mediaview.gl.EGLEditorView;
import org.thunderdog.challegram.mediaview.paint.PaintMode;
import org.thunderdog.challegram.mediaview.paint.PaintState;
import org.thunderdog.challegram.mediaview.paint.SimpleDrawing;
import org.thunderdog.challegram.mediaview.paint.widget.ColorDirectionView;
import org.thunderdog.challegram.mediaview.paint.widget.ColorPickerView;
import org.thunderdog.challegram.mediaview.paint.widget.ColorPreviewView;
import org.thunderdog.challegram.mediaview.paint.widget.ColorToneView;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.HeaderButton;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.NavigationStack;
import org.thunderdog.challegram.navigation.RtlCheckListener;
import org.thunderdog.challegram.navigation.StopwatchHeaderButton;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.CallManager;
import org.thunderdog.challegram.telegram.DateChangeListener;
import org.thunderdog.challegram.telegram.MessageListener;
import org.thunderdog.challegram.telegram.RightId;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.theme.ThemeId;
import org.thunderdog.challegram.theme.ThemeSet;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.SetSenderController;
import org.thunderdog.challegram.ui.ShareController;
import org.thunderdog.challegram.ui.TextController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.util.HapticMenuHelper;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.text.BlockSwitches;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.v.MaxHeightScrollView;
import org.thunderdog.challegram.widget.AttachDelegate;
import org.thunderdog.challegram.widget.CheckView;
import org.thunderdog.challegram.widget.CustomTextView;
import org.thunderdog.challegram.widget.EmojiLayout;
import org.thunderdog.challegram.widget.FileProgressComponent;
import org.thunderdog.challegram.widget.FillingSpace;
import org.thunderdog.challegram.widget.KeyboardFrameLayout;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.RootFrameLayout;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.TextFormattingLayout;
import org.thunderdog.challegram.widget.VideoTimelineView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ScrimUtil;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ClickHelper;
import me.vkryl.android.util.InvalidateContentProvider;
import me.vkryl.android.widget.FrameLayoutFix;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.Destroyable;
import me.vkryl.core.lambda.Future;
import me.vkryl.core.lambda.RunnableData;
import tgx.player.SoftwareVideo;
import tgx.player.SoftwareVideos;
import tgx.player.VideoDecoderOption;
import tgx.player.VideoFailure;
import tgx.player.VideoFailureReason;
import tgx.td.ChatId;
import tgx.td.MessageId;
import tgx.td.Td;
import tgx.td.TdConstants;

public class MediaViewController extends ViewController<MediaViewController.Args> implements
  PopupLayout.AnimatedPopupProvider, FactorAnimator.Target, View.OnClickListener,
  MediaStackCallback, MediaFiltersAdapter.Callback, Watcher, RotationControlView.Callback, MediaView.ClickListener,
  EmojiLayout.Listener, InputView.InputListener, InlineResultsWrap.OffsetProvider,
  MediaCellView.Callback, SliderView.Listener, TGLegacyManager.EmojiLoadListener, Menu, MoreDelegate,
  PopupLayout.TouchSectionProvider, FlingDetector.Callback, CallManager.CurrentCallListener,
  ColorPreviewView.BrushChangeListener, PaintState.UndoStateListener, MediaView.FactorChangeListener,
  EmojiToneHelper.Delegate, MessageListener, InputView.SelectionChangeListener, PopupLayout.ShowListener,
  RootFrameLayout.InsetsChangeListener, DateChangeListener, org.thunderdog.challegram.ui.Tgx101SystemPip.Host {

  // TGx101 (user video 2026-10-21 17:00 «плавности не хватает», vs the official app): 260 ms, was 180 (90 at 0.5× animations)
  private static final long REVEAL_ANIMATION_DURATION = /*BuildConfig.DEBUG ? 1800l :*/ 260;
  // (user 2026-11-19 «как в эталоне», recordings 20:30 side by side): the other client's video grows out of its post in
  // about half our time (~60 ms of movement at the phone's 0.5 animation scale against our 130) — the same curve, 200 ms
  // (user 2026-11-27 «как будто мигает весь экран по контуру», recorded next to the reference: the dark backdrop round the
  // growing photo came and went at the edges in ~80 ms here, ~145 ms there) 200 → 360
  // (user 2026-12-22 «меняй все, чтобы добиться эталонного открытия и закрытия», the same photo recorded in both, 120 fps,
  // place of the photo in every frame): there it flies 200 ms both ways, speeding up and slowing down evenly, and the
  // backdrop goes with it, no faster and no slower 360 → 200
  private static final long REVEAL_OPEN_ANIMATION_DURATION = /*BuildConfig.DEBUG ? 1800l :*/ 200l;
  // (user 2026-11-03, recording 120 fps next to another client: «скорость открытия и плавность по кадрам») the soft start
  // (.25, .1) stood still for the first 3–4 frames while the backdrop already darkened, then hurried — slow-fast-slow
  // and a dark frame before the light photo. Now it starts at ~1.7× the average speed (the other client's measured first
  // steps), still without the old leap of the plain deceleration (2×, user 2026-10-22 «рывки вначале»), and lands softly
  // (user 2026-12-22, see above) once more the reference's own curve
  private static final android.view.animation.Interpolator TGX101_REVEAL_CURVE = AnimatorUtils.ACCELERATE_DECELERATE_INTERPOLATOR;

  public static final int MODE_MESSAGES = 0; // opened from chat
  public static final int MODE_PROFILE = 1; // opened from profile or chat (in case of groups and channels)
  public static final int MODE_CHAT_PROFILE = 2;
  public static final int MODE_GALLERY = 3; // opened from gallery, need photo editor and stuff
  public static final int MODE_SECRET = 4; // just single photo, no animations and etc
  public static final int MODE_SIMPLE = 5;

  private boolean useEdgeToEdge () {
    return Settings.instance().useEdgeToEdge();
  }

  public MediaViewController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private boolean reverseMode;

  public int getMode () {
    return this.mode;
  }

  public static class Args {
    public final ViewController<?> parentController;
    public final int mode;
    public MediaViewDelegate delegate;
    public final MediaSelectDelegate selectDelegate;
    public final MediaSendDelegate sendDelegate;
    public final MediaStack stack;
    public String caption;
    private boolean noLoadMore;
    private String customSubtitle;

    private boolean forceThumbs, forceOpenIn;
    /** TGx101 (user 2026-11-30 «мини-карточки не нужны только в галерее профиля»): opened from the profile's «Media» */
    public boolean tgx101NoThumbs;
    /** TGx101: the photos and videos of posts made of blocks are here too, as in the list it was opened from */
    public boolean tgx101Blocks;

    private String copyLink;

    private boolean reverseMode;

    private long receiverChatId;
    private @Nullable TdApi.MessageTopic topicId;

    private boolean areOnlyScheduled;

    public Args (ViewController<?> parentController, int mode, MediaViewDelegate delegate, MediaSelectDelegate selectDelegate, MediaSendDelegate sendDelegate, MediaStack stack) {
      this.parentController = parentController;
      this.mode = mode;
      this.delegate = delegate;
      this.selectDelegate = selectDelegate;
      this.sendDelegate = sendDelegate;
      this.stack = stack;
    }

    public Args (ViewController<?> parentController, int mode, MediaStack stack) {
      this(parentController, mode, null, null, null, stack);
    }

    public Args setOnlyScheduled (boolean onlyScheduled) {
      this.areOnlyScheduled = onlyScheduled;
      return this;
    }

    private @AvatarPickerMode int avatarPickerMode;

    public Args setCustomSubtitle (String subtitle) {
      this.customSubtitle = subtitle;
      return this;
    }

    public Args setAvatarPickerMode (@AvatarPickerMode int avatarPickerMode) {
      if (mode != MODE_GALLERY) {
        throw new IllegalStateException();
      }
      this.avatarPickerMode = avatarPickerMode;
      setSendButtonIcon(MediaViewController.getResId(avatarPickerMode, 0,
        R.drawable.dot_baseline_profile_accept_24,
        R.drawable.dot_baseline_group_accept_24,
        R.drawable.dot_baseline_channel_accept_24,
        R.drawable.dot_baseline_bot_accept_24
      ));

      final int textRes = getResId(avatarPickerMode, 0,
        R.string.ProfilePhoto, R.string.GroupPhoto, R.string.ChannelPhoto, R.string.BotPhoto);
      setReceiverRow(getResId(avatarPickerMode, 0,
        R.drawable.dot_baseline_account_circle_18,
        R.drawable.dot_baseline_group_circle_18,
        R.drawable.dot_baseline_channel_circle_18,
        R.drawable.dot_baseline_bot_circle_18),
        textRes != 0 ? Lang.getString(textRes) : null
      );

      return this;
    }

    /** TGx101: a stack set up outside (the «Газета» feed) that loads the chat's other media like a chat does */
    public Args tgx101SetReverseMode (boolean reverseMode) {
      this.reverseMode = reverseMode;
      return this;
    }

    public Args setForceThumbs (boolean forceThumbs) {
      this.forceThumbs = forceThumbs;
      return this;
    }

    public Args setForceOpenIn (boolean forceOpenIn) {
      this.forceOpenIn = forceOpenIn;
      return this;
    }

    public Args setReceiverChatId (long chatId) {
      this.receiverChatId = chatId;
      return this;
    }

    public Args setTopicId (TdApi.MessageTopic topicId) {
      this.topicId = topicId;
      return this;
    }

    public @Nullable TdApi.SearchMessagesFilter filter;

    public void setFilter (@Nullable TdApi.SearchMessagesFilter filter) {
      this.filter = filter;
    }

    public static Args fromGallery (ViewController<?> context, MediaViewDelegate delegate, MediaSelectDelegate selectDelegate, MediaSendDelegate sendDelegate, MediaStack galleryStack, boolean areOnlyScheduled) {
      return new Args(context, MODE_GALLERY, delegate, selectDelegate, sendDelegate, galleryStack).setOnlyScheduled(areOnlyScheduled);
    }

    /* * */

    private @DrawableRes int sendButtonIcon;

    public Args setSendButtonIcon (@DrawableRes int icon) {
      this.sendButtonIcon = icon;
      return this;
    }

    private @DrawableRes int receiverRowIcon;
    private CharSequence receiverRowText;

    public Args setReceiverRow (@DrawableRes int receiverRowIcon, CharSequence receiverRowText) {
      this.receiverRowIcon = receiverRowIcon;
      this.receiverRowText = receiverRowText;
      return this;
    }

    /* * */

    private int flags;
    public static final int FLAG_DISALLOW_MULTI_SELECTION_MEDIA = 1;
    public static final int FLAG_DISALLOW_SET_DESTRUCTION_TIMER = 1 << 1;
    public static final int FLAG_DELETE_FILE_ON_EXIT = 1 << 2;
    public static final int FLAG_DISALLOW_SEND_BUTTON_HAPTIC_MENU = 1 << 3;
    /** TGx101 (user 2026-12-02 «фото вставилось, но текст не вводится сразу»): the caption takes the keyboard at once */
    public static final int FLAG_TGX101_FOCUS_CAPTION = 1 << 4;

    public Args setFlag (int flag) {
      this.flags = BitwiseUtils.setFlag(flags, flag, true);
      return this;
    }

    public Args setFlag (int flag, boolean value) {
      this.flags = BitwiseUtils.setFlag(flags, flag, value);
      return this;
    }

    public boolean hasFlag (int flag) {
      return BitwiseUtils.hasFlag(flags, flag);
    }
  }

  // Controller-related

  @Override
  public int getId () {
    return R.id.controller_mediaView;
  }

  // Stack-related stuff

  private int mode;
  private @Nullable MediaViewDelegate delegate;
  private @Nullable MediaSelectDelegate selectDelegate;
  private @Nullable MediaSendDelegate sendDelegate;
  private MediaStack stack;
  private @Nullable TdApi.SearchMessagesFilter filter;
  private @Nullable TdApi.MessageTopic topicId;

  @Override
  public void setArguments (Args args) {
    super.setArguments(args);
    this.mode = args.mode;
    this.delegate = args.delegate;
    this.selectDelegate = args.selectDelegate;
    this.sendDelegate = args.sendDelegate;
    this.stack = args.stack;
    this.reverseMode = args.reverseMode;
    this.filter = args.filter;
    this.topicId = args.topicId;
  }

  public MediaViewThumbLocation getCurrentTargetLocation () {
    // TGx101 (user 2026-10-23 «анимация сворачивания — кошмар»): a video sent as a file has no picture of its size to fly
    // back into — its bubble is a small round icon; a screen-wide black box flew over the chat. It fades out instead
    MediaItem current = stack != null ? stack.getCurrent() : null;
    if (current != null && current.getSourceDocument() != null && current.isVideo()) {
      return null;
    }
    return delegate != null && !UI.isNavigationAnimating() ? delegate.getTargetLocation(stack.getCurrentIndex(), stack.getCurrent()) : null;
  }

  // Appear animation

  private static final int ANIMATION_TYPE_FADE = 0;
  private static final int ANIMATION_TYPE_REVEAL = 1;
  private static final int ANIMATION_TYPE_SLIDEOFF = 2;
  private static final int ANIMATION_TYPE_PIP_CLOSE = 3;
  private static final int ANIMATION_TYPE_SECRET_CLOSE = 4;
  private static final int ANIMATION_TYPE_CAMERA = 5;

  private static final int ANIMATOR_REVEAL = 0;
  private FactorAnimator revealAnimator;
  private int revealAnimationType;
  private static final Interpolator OVERSHOOT_INTERPOLATOR = new OvershootInterpolator(.97f);
  private static final Interpolator OVERSHOOT_INTERPOLATOR_2 = new OvershootInterpolator(.82f);

  private MediaViewThumbLocation currentThumb;

  private boolean isFromCamera;

  public boolean isFromCamera () {
    return isFromCamera;
  }

  private boolean isInstant;

  public void forceCameraAnimationType (boolean isInstant) {
    this.isInstant = isInstant;
    this.forceAnimationType = ANIMATION_TYPE_CAMERA;
    this.isFromCamera = true;
  }

  @Override
  public void prepareShowAnimation () {
    if (!Settings.instance().tgx101PlayerKeepSpeed() && Settings.instance().tgx101PlayerSpeed() != 1f) {
      Settings.instance().setTgx101PlayerSpeed(1f); // TGx101: «don't keep the speed» — each viewer starts at 1×
      if (videoSliderView != null) videoSliderView.setTgx101Speed(1f);
    }
    revealAnimator = new FactorAnimator(ANIMATOR_REVEAL, this, AnimatorUtils.DECELERATE_INTERPOLATOR, REVEAL_ANIMATION_DURATION);
    setLowProfile(true);
    onAppear();

    MediaViewThumbLocation location = getCurrentTargetLocation();

    if (location != null && !isInstant) {
      currentThumb = location;
      setAnimatorType(ANIMATION_TYPE_REVEAL, true);
      mediaView.setTarget(location, 0f);
      // TGx101 (user videos 2026-10-24 23:50 / 25.10 09:25 «подложка перед запуском видео»): the viewer waits up to 134 ms
      // for the video's preview before it starts to grow, and the post's place went empty (white with ▶) meanwhile —
      // it's emptied with the flight's first frame now
      tgx101HideOnReveal = true;

      switch (mode) {
        case MODE_GALLERY: {
          setEditComponentsAlpha(0f);
          break;
        }
      }
    } else {
      currentThumb = null;
      if (isFromCamera || isInstant) {
        setAnimatorType(ANIMATION_TYPE_CAMERA, true);
      } else {
        setAnimatorType(ANIMATION_TYPE_FADE, true);
        mediaView.setAlpha(0f);
      }
    }

    initHeaderStyle();
  }

  private void setEditComponentsAlpha (float alpha) {
    editWrap.setAlpha(alpha);
    overlayView.setAlpha(alpha * otherFactor);
    if (othersView != null) {
      othersView.setAlpha(alpha * otherFactor);
    }
    switch (currentSection) {
      case SECTION_CAPTION: {
        setBottomAlpha(alpha);
        setCheckAlpha(alpha * getAllowedCheckAlpha());
        setCounterAlpha(alpha * getAllowedCounterAlpha());
        break;
      }
      case SECTION_FILTERS: {
        filtersView.setAlpha(alpha);
        break;
      }
      case SECTION_QUALITY: {
        qualityControlWrap.setAlpha(alpha);
        break;
      }
    }
    updateBottomSpaceAlpha();
  }

  private boolean hasCaption () {
    if (captionView != null) {
      if (captionView instanceof TextView) {
        return ((TextView) captionView).getText().length() > 0;
      }
      if (captionView instanceof CustomTextView) {
        return !StringUtils.isEmpty(((CustomTextView) captionView).getText());
      }
    }
    return false;
  }

  private @Nullable View tgx101BottomShade;

  private void setBottomAlpha (float alpha) {
    float visibility = alpha * headerVisible.getFloatValue() * (1f - pipFactor);
    if (tgx101BottomShade != null) tgx101BottomShade.setAlpha(visibility);
    if (hasCaption() || mode == MODE_GALLERY) {
      captionWrapView.setAlpha(visibility);
    }
    if (videoSliderView != null) {
      videoSliderView.setAlpha(visibility);
    }
    if (thumbsRecyclerView != null) {
      thumbsRecyclerView.setAlpha(visibility);
    }
    updateBottomSpaceAlpha();
  }

  private void updateMainItemsAlpha () {
    setCheckAlpha(getAllowedCheckAlpha());
    setCounterAlpha(getAllowedCounterAlpha());
  }

  // Caption

  @Override
  public long provideInlineSearchChatId (InputView v) {
    return getArgumentsStrict().receiverChatId;
  }

  @Override
  public TdApi.Chat provideInlineSearchChat (InputView v) {
    long chatId = getArgumentsStrict().receiverChatId;
    if (chatId != 0) {
      return tdlib.chat(chatId);
    }
    return null;
  }

  @Override
  public long provideInlineSearchChatUserId (InputView v) {
    TdApi.Chat chat = tdlib.chat(provideInlineSearchChatId(v));
    return chat != null ? TD.getUserId(chat) : 0;
  }

  private InlineResultsWrap inlineResultsView;

  @Override
  public int provideOffset (InlineResultsWrap v) {
    final int offset = keyboardFrameLayout != null && emojiShown ? Math.max(0, keyboardFrameLayout.getMeasuredHeight() - bottomInnerMargin) : 0;
    return (captionWrapView.getMeasuredHeight()) + offset;
  }

  @Override
  public void showInlineResults (InputView v, ArrayList<InlineResult<?>> results, boolean isContent) {
    if (inlineResultsView == null) {
      if (results == null || results.isEmpty()) {
        return;
      }

      inlineResultsView = new InlineResultsWrap(context());
      inlineResultsView.setListener((InlineResultsWrap.PickListener) captionView);
      inlineResultsView.setAlpha(inCaptionFactor);
      inlineResultsView.setOffsetProvider(this);
      inlineResultsView.setUseDarkMode(true);
    }

    if (results != null && !results.isEmpty()) {
      for (InlineResult<?> result : results) {
        result.setForceDarkMode(true);
      }
      if (inlineResultsView.getParent() == null) {
        popupView.addView(inlineResultsView);
        // FIXME inlineResultsView.addLick(popupView);
      }
    }

    inlineResultsView.showItems(this, results, isContent, ((InputView) captionView).getInlineSearchContext(), false);
  }

  @Override
  public void addInlineResults (InputView v, ArrayList<InlineResult<?>> items) {
    inlineResultsView.addItems(this, items, null);
  }

  @Override
  public boolean canSearchInline (InputView v) {
    return true;
  }

  @Override
  public void onInputChanged (InputView v, String input) {
    if (emojiLayout != null) {
      emojiLayout.onTextChanged(input);
    }
  }

  private float inCaptionFactor;

  private void setInCaptionFactor (float factor) {
    if (this.inCaptionFactor != factor) {
      this.inCaptionFactor = factor;
      updateMainItemsAlpha();
      if (inlineResultsView != null) {
        inlineResultsView.setAlpha(factor);
      }
      captionEmojiButton.setTranslationX(-captionEmojiButton.getMeasuredWidth() * (1f - factor));
      captionEmojiButton.setAlpha(factor);
      captionDoneButton.setAlpha(factor);
      captionView.setTranslationX(-(Screen.dp(55f) - Screen.dp(14f)) * (1f - factor));
      // TGx101 (user 2026-11-01 «поле сливается с фоном, сделай задний фон более приглушённым»): while a caption is
      // written, the picture behind dims so the dark field stands out on a dark photo or video
      if (mode == MODE_GALLERY) {
        if (tgx101CaptionDim == null) tgx101CaptionDim = new android.graphics.drawable.ColorDrawable(0xff000000);
        tgx101CaptionDim.setAlpha(Math.round(255 * .5f * MathUtils.clamp(factor)));
        if (mediaView.getForeground() != tgx101CaptionDim) mediaView.setForeground(tgx101CaptionDim);
        mediaView.invalidate();
      }
    }
  }

  private android.graphics.drawable.ColorDrawable tgx101CaptionDim;

  private void onCaptionDone () {
    closeCaption();
  }

  private boolean inCaption;
  private FactorAnimator inCaptionAnimator;
  private static final int ANIMATOR_ID_CAPTION = 17;

  public boolean isInCaption () {
    return inCaption;
  }

  @Override
  public void onClick (MediaView mediaView, float x, float y) {
    // TGx101 (user 2026-10-09, video 00:27): before sending, typing a caption — a tap on the photo or on its selection
    // circle keeps the keyboard (it closed and the caption had to be reopened); «Done» / back still close it
    if (mode == MODE_GALLERY && inCaption) {
      return;
    }
    closeCaption();
  }

  private void closeCaption () {
    if (inCaption) {
      if (emojiShown) {
        forceCloseEmojiKeyboard();
      } else {
        Keyboard.hide(captionView);
      }
    }
  }

  private KeyboardFrameLayout keyboardFrameLayout;
  private EmojiLayout emojiLayout;
  private TextFormattingLayout textFormattingLayout;

  private boolean emojiShown, emojiState;

  private void processEmojiClick () {
    if (emojiShown) {
      setInCaption(emojiState || getKeyboardState());
      closeEmojiKeyboard();
    } else {
      openEmojiKeyboard();
      setInCaption();
    }
  }

  public boolean isEmojiVisible () {
    return emojiShown;
  }

  @Override
  public void onEnterEmoji (String emoji) {
    ((InputView) captionView).onEmojiSelected(emoji);
  }

  @Override
  public void onEnterCustomEmoji (TGStickerObj sticker) {
    ((InputView) captionView).onCustomEmojiSelected(sticker);
  }

  @Override
  public long getOutputChatId () {
    return selectDelegate != null ? selectDelegate.getOutputChatId() : 0;
  }

  @Override
  public boolean isEmojiInputEmpty () {
    return StringUtils.isEmpty(((TextView) captionView).getText());
  }

  @Override
  public android.widget.EditText tgx101EmojiField () {
    return captionView instanceof android.widget.EditText ? (android.widget.EditText) captionView : null;
  }

  @Override
  public void onDeleteEmoji () {
    if (((TextView) captionView).getText().length() > 0) {
      captionView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
    }
  }

  @Override
  public void onSearchRequested (EmojiLayout layout, boolean areStickers) { }


  private float getKeyboardOffset () {
    return keyboardFrameLayout != null ? keyboardFrameLayout.getLayoutTranslationOffset() : 0f;
  }

  private void onKeyboardLayoutTranslation (float translationY) {
    checkBottomWrapY();
  }


  private void openEmojiKeyboard () {
    if (!emojiShown) {
      if (keyboardFrameLayout == null) {
        keyboardFrameLayout = new KeyboardFrameLayout(context()) {
          @Override
          protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            if (inlineResultsView != null) {
              inlineResultsView.updatePosition(true);
            }
            checkCaptionButtonsY();
          }
        };
        keyboardFrameLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        keyboardFrameLayout.setParentView(bottomWrap, contentView, popupView);
        keyboardFrameLayout.setUpdateTranslationListener(this::onKeyboardLayoutTranslation);
        keyboardFrameLayout.useHideByDetachView();
        keyboardFrameLayout.setExtraBottomInset(systemInsets.bottom, systemInsets.bottom);

        textFormattingLayout = keyboardFrameLayout.contentView.textFormattingLayout;
        textFormattingLayout.init(this, inputView, new TextFormattingLayout.Delegate() {
          @Override
          public void onWantsCloseTextFormattingKeyboard () {
            closeTextFormattingKeyboard();
          }

          @Override
          public void onWantsOpenTextFormattingKeyboard () {
            openEmojiKeyboard();
          }

          @Override
          public boolean allowTranslation () {
            return !ChatId.isSecret(getOutputChatId()) &&
              !ChatId.isSecret(getArgumentsStrict().receiverChatId);
          }
        });

        emojiLayout = keyboardFrameLayout.contentView.emojiLayout;
        emojiLayout.initWithMediasEnabled(this, false, this, this, false); // FIXME shall we use dark mode?
        emojiLayout.setAllowPremiumFeatures(tdlib.isSelfChat(getOutputChatId()));
        emojiLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        bottomWrap.addView(keyboardFrameLayout);
      }
      keyboardFrameLayout.setVisible(true);
      emojiState = getKeyboardState();

      setEmojiShown(true);
      if (emojiState) {
        captionEmojiButton.setImageResource(R.drawable.baseline_keyboard_24);
        keyboardFrameLayout.hideKeyboard((EditText) captionView);
      } else {
        captionEmojiButton.setImageResource(R.drawable.baseline_direction_arrow_down_24);
      }
    }
  }

  private void removeEmojiView () {
    if (keyboardFrameLayout != null) {
      keyboardFrameLayout.setVisible(false);
    }
  }

  private void forceCloseEmojiKeyboard () {
    if (emojiShown) {
      removeEmojiView();
      setEmojiShown(false);
      captionEmojiButton.setImageResource(getTargetIcon());
      setInCaption();
    }
  }

  private void closeEmojiKeyboard () {
    closeEmojiKeyboard(false);
  }

  private void closeEmojiKeyboard (boolean byKeyboardOpen) {
    if (emojiShown) {
      if (keyboardFrameLayout != null) {
        removeEmojiView();
        if (emojiState && !byKeyboardOpen) {
          keyboardFrameLayout.showKeyboard((EditText) captionView);
        }
      }
      setEmojiShown(false);
      captionEmojiButton.setImageResource(getTargetIcon());
    }
  }

  // Emoji tones

  @Override
  public int[] displayBaseViewWithAnchor (EmojiToneHelper context, View anchorView, View viewToDisplay, int viewWidth, int viewHeight, int horizontalMargin, int horizontalOffset, int verticalOffset) {
    return EmojiToneHelper.defaultDisplay(context, anchorView, viewToDisplay, viewWidth, viewHeight, horizontalMargin, horizontalOffset, verticalOffset, contentView, bottomWrap, keyboardFrameLayout);
  }

  @Override
  public void removeView (EmojiToneHelper context, View displayedView) {
    contentView.removeView(displayedView);
  }

  // Other

  private void checkCaptionButtonsY () {
    float offset = keyboardFrameLayout != null && keyboardFrameLayout.getVisibility() == View.VISIBLE && keyboardFrameLayout.getParent() != null ? keyboardFrameLayout.getMeasuredHeight() : 0;
    // TGx101 (user's photo 2026-10-12 13:59 «сделай отступ между клавиатурой и полем ввода»): the capsule's bottom
    // edge went under the keyboard, so its text and smiley looked set too high — it now floats 8 dp above it
    if (offset > 0 || getKeyboardState()) offset += Screen.dp(8f);
    // TGx101 (user's screenshot 2026-10-12 19:04 «стрелка и смайл не на месте»): the 52 dp buttons sat on the capsule's
    // bottom while a one-line capsule is taller — they go to the middle of the (last) line
    // both the capsule and the 52 dp buttons stand 6 dp above the bottom: the buttons go up to the middle of one line
    float lift = 0f;
    if (captionView instanceof android.widget.TextView) {
      int oneLine = ((android.widget.TextView) captionView).getLineHeight() + captionView.getPaddingTop() + captionView.getPaddingBottom();
      lift = Math.max(0f, oneLine / 2f - Screen.dp(26f));
    }
    captionEmojiButton.setTranslationY(-offset - lift);
    captionDoneButton.setTranslationY(-offset - lift);
    captionWrapView.setTranslationY(-offset);
    if (inlineResultsView != null) {
      inlineResultsView.updatePosition(true);
    }
    /*FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) captionWrapView.getLayoutParams();
    if (params.bottomMargin != offset) {
      params.bottomMargin = offset;
      captionWrapView.setLayoutParams(params);
    }*/
  }

  private void setInCaption () {
    setInCaption(getKeyboardState() || emojiShown);
  }

  private int getBottomWrapMargin () {
    return (inCaption || mode != MODE_GALLERY ? 0 : Screen.dp(56f)) + (emojiShown ? 0 : controlsMargin);
  }

  private void setInCaption (boolean inCaption) {
    inCaption = inCaption && currentSection == SECTION_CAPTION;
    if (this.inCaption != inCaption) {
      this.inCaption = inCaption;

      if (!inCaption && !StringUtils.isEmptyOrBlank(((TextView) captionView).getText())) {
        selectMediaIfItsNot();
      }

      updateCaptionLayout();
      captionEmojiButton.setEnabled(inCaption);
      captionDoneButton.setEnabled(inCaption);
      mediaView.setDisableTouch(inCaption);
      mediaView.setButStillNeedClick(inCaption ? this : null);

      updateBottomWrapMargin();
      editWrap.setVisibility(inCaption ? View.GONE : View.VISIBLE);
      updateSliderAlpha();
      updateBottomSpaceAlpha();
      if (this.inCaptionAnimator == null) {
        this.inCaptionAnimator = new FactorAnimator(ANIMATOR_ID_CAPTION, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.inCaptionFactor);
      }
      inCaptionAnimator.animateTo(inCaption ? 1f : 0f);

      if (!inCaption) {
        UI.post(() -> {
          if (!isDestroyed() && !MediaViewController.this.inCaption) {
            setLowProfile(true);
          }
        }, 100);
      }
    }
  }

  private void applyInCaption (boolean inCaption) {
    // TODO apply margins, reset translations
  }

  private float getAllowedCheckAlpha () {
    return (1f - otherFactor) * (1f - mainSectionDisappearFactor) * (1f - inCaptionFactor) * (1f - getCameraFactor()) * (selectDelegate != null ? 1f : 0f);
  }

  private float getCameraFactor () {
    return isCurrentCamera() ? 1f : 0f;
  }

  private float getAllowedCounterAlpha () {
    return Math.max(0f, Math.min(1f, counterFactor)) * (1f - otherFactor) * (1f - mainSectionDisappearFactor) * (1f - inCaptionFactor) * (1f - getCameraFactor());
  }

  private void showCurrentCell () {
    // TGx101 (user 2026-11-16 21:51: a chat photo drawn on and sent on to another chat — the original stayed an empty
    // plate): the edit mode puts its own arguments in, the chat's delegate with them; a viewer closed from the edit mode
    // (the share picker's send, the send button) told that one, and the chat never showed its photo again
    MediaViewDelegate target = forceEditModeOld_arguments != null && forceEditModeOld_arguments.delegate != null ? forceEditModeOld_arguments.delegate : delegate;
    if (hiddenCell != null && target != null) {
      target.setMediaItemVisible(hiddenCellIndex, hiddenCell, true);
    }
    hiddenCell = null;
  }

  private int hiddenCellIndex;
  private MediaItem hiddenCell;

  private boolean tgx101HideOnReveal;

  private void hideCurrentCell () {
    tgx101HideOnReveal = false;
    MediaItem currentItem = stack.getCurrent();
    if (hiddenCell == null || hiddenCell != currentItem) {
      if (hiddenCell != null && delegate != null) {
        delegate.setMediaItemVisible(hiddenCellIndex, hiddenCell, true);
      }
      hiddenCell = currentItem;
      hiddenCellIndex = stack.getCurrentIndex();
      if (delegate != null) {
        delegate.setMediaItemVisible(hiddenCellIndex, hiddenCell, false);
      }
    }
  }

  private void setAnimatorType (int type, boolean isOpen) {
    mediaView.setDisableAnimations(isOpen);
    this.revealAnimationType = type;
    switch (revealAnimationType) {
      case ANIMATION_TYPE_FADE: {
        revealAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
        revealAnimator.setDuration(mode != MODE_SECRET && !animationAlreadyDone ? 180l : 0l);
        break;
      }
      case ANIMATION_TYPE_CAMERA:
        revealAnimator.setInterpolator(AnimatorUtils.LINEAR_INTERPOLATOR);
        revealAnimator.setDuration(0);
        break;
      case ANIMATION_TYPE_SECRET_CLOSE: {
        revealAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
        revealAnimator.setDuration(220l);
        break;
      }
      case ANIMATION_TYPE_PIP_CLOSE: {
        revealAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
        revealAnimator.setDuration(190l);
        break;
      }
      case ANIMATION_TYPE_REVEAL: {
        if ((mode == MODE_GALLERY || isOpen) && !isFromCamera) {
          //revealAnimator.setInterpolator(isOpen ? OVERSHOOT_INTERPOLATOR : OVERSHOOT_INTERPOLATOR_2);
          //revealAnimator.setDuration(280l);
          // (user 2026-10-22 «открытие медиа с рывками вначале»): the plain deceleration starts at twice the average speed —
          // the photo leapt in the first frames; a soft start and a long soft stop
          revealAnimator.setInterpolator(TGX101_REVEAL_CURVE);
          revealAnimator.setDuration(REVEAL_OPEN_ANIMATION_DURATION);
        } else {
          revealAnimator.setInterpolator(mode == MODE_MESSAGES || mode == MODE_SIMPLE ? TGX101_REVEAL_CURVE : AnimatorUtils.DECELERATE_INTERPOLATOR);
          revealAnimator.setDuration(REVEAL_ANIMATION_DURATION);
        }
        break;
      }
      case ANIMATION_TYPE_SLIDEOFF: {
        // TODO
        break;
      }
    }
  }

  @Override
  public void launchShowAnimation (PopupLayout popup) {
    if (revealAnimationType == ANIMATION_TYPE_REVEAL) {
      mediaView.setPendingOpenAnimator(revealAnimator);
    } else {
      revealAnimator.animateTo(1f);
    }
  }

  private void setLowProfile (boolean isLowProfile) {
    if (isLowProfile && TGX101_KEEP_STATUS_BAR && mode != MODE_SECRET && !tgx101LandscapeWindow()) {
      // (user 2026-11-27 «батарейка подсвечивается тусклым светом, слева какая-то точка… верни как было»): with the status
      // bar kept over the viewer, the dimmed «low profile» icons showed (and stayed) — the bar stays as it is
      isLowProfile = false;
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      if (isLowProfile) {
        if (mode == MODE_SECRET && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && Config.CUTOUT_ENABLED) {
          context().setWindowDecorSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LOW_PROFILE, true);
        } else {
          context().setWindowDecorSystemUiVisibility(View.SYSTEM_UI_FLAG_LOW_PROFILE, true);
        }
      } else {
        context().setWindowDecorSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE, true);
      }
    }
  }

  private boolean tgx101OverKb; // the viewer opens over the keyboard (see PopupLayout#tgx101SetOverKeyboard)

  // (user 2026-11-27 «как появляется строка состояния при скрытии превью — мигает; сделай плавно, как в эталоне»): there
  // the icons fade with the header — Android 11+ hides the status bar with its own fade when asked through the insets
  // controller; the window's fullscreen flag cut it in one frame
  private boolean tgx101StatusBarHidden;

  // (user 2026-11-28 recording: the header jumped 19 px up in the first frame of going away and rode up after it) the
  // status bar going takes the header's top inset away and HeaderView moves its buttons and title up at once; while the
  // status bar is hidden for the viewer the header keeps the offset it had (HeaderView#tgx101SetOffsetFrozen)
  private void tgx101SetStatusBarShown (boolean shown) {
    if (tgx101StatusBarHidden == !shown) return;
    if (headerView != null) headerView.tgx101SetOffsetFrozen(!shown);
    tgx101StatusBarHidden = !shown;
    android.view.Window window = context().getWindow();
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && window != null) {
      android.view.WindowInsetsController controller = window.getInsetsController();
      if (controller != null) {
        if (shown) {
          controller.show(android.view.WindowInsets.Type.statusBars());
        } else {
          controller.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
          controller.hide(android.view.WindowInsets.Type.statusBars());
        }
        return;
      }
    }
    if (shown) {
      context().removeFullScreenView(this, true);
    } else {
      context().addFullScreenView(this, true);
    }
  }
  private static final boolean TGX101_KEEP_STATUS_BAR = true;

  /** The header and the caption opening / closing with the photo: 1 − (1 − f / 0.6)², done at 60 % */
  private static float tgx101RevealCurve (float factor) {
    float x = 1f - MathUtils.clamp(factor / .6f);
    return 1f - x * x;
  }

  /** (user 2026-12-03 15:20 recording «как фотография возвращается в превью по жесту назад»): closing, the header, the
   *  buttons and the caption stood at 75 % with 70 % of the flight gone and went with the backdrop in the last frames — the
   *  photo seemed to pop into its post. Closing, they are gone over the first ~60 % of the flight, on a smooth curve */
  private float tgx101RevealAlpha (float factor) {
    if (revealAnimator != null && revealAnimator.getToFactor() == 0f && factor < 1f) {
      float t = MathUtils.clamp((factor - .4f) / .6f);
      return t * t * (3f - 2f * t);
    }
    return tgx101RevealCurve(factor);
  }

  private void setFullScreen (boolean isFullscreen) {
    if (!isFullscreen) tgx101SetStatusBarShown(true);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      if (mode != MODE_GALLERY && Config.CUTOUT_ENABLED) {
        if (isFullscreen && (mode == MODE_MESSAGES || mode == MODE_SIMPLE) && !tgx101OverKb) {
          ViewController<?> c = context.navigation().getCurrentStackItem();
          if (c != null) {
            c.hideSoftwareKeyboard();
          }
        }
        if (isFullscreen && TGX101_KEEP_STATUS_BAR && mode != MODE_SECRET && !tgx101LandscapeWindow()) {
          // TGx101 (user 2026-11-27, recorded next to the reference «эталон получше выглядит, и строка не исчезает»): the
          // clock and icons stay over the viewer, as there — the window doesn't go fullscreen in portrait
          return;
        }
        if (isFullscreen) {
          context().addFullScreenView(this, true);
        } else {
          context().removeFullScreenView(this, true);
        }
      }
    }
  }

  @Override
  public boolean onKeyboardStateChanged (boolean visible) {
    if (mode == MODE_GALLERY) {
      if (visible && !getKeyboardState()) {
        closeEmojiKeyboard(true);
      }
      boolean res = super.onKeyboardStateChanged(visible);
      if (keyboardFrameLayout != null) {
        keyboardFrameLayout.onKeyboardStateChanged(visible);
      }
      setInCaption(visible || emojiShown);
      mediaView.layoutCells();
      if (captionWrapView != null) checkCaptionButtonsY();
      return res;
    }
    return super.onKeyboardStateChanged(visible);
  }

  private int forceAnimationType = -1;

  @Override
  public boolean launchHideAnimation (PopupLayout popup, FactorAnimator ignored) {
    tgx101VideoRate.stop();
    tgx101FullscreenDeferred = false;
    if (mediaView != null) mediaView.getBaseCell().tgx101HideButtonForClose();
    if (tgx101LandscapeWindow() || mode == MODE_MESSAGES || mode == MODE_SIMPLE) {
      // the status bar comes back while the viewer still covers the chat, not after it is gone (in portrait too —
      // user 2026-10-12: it flashed in once the photo had already landed in its post)
      setFullScreen(false);
    }
    MediaViewThumbLocation location;

    if (forceAnimationType != -1) {
      location = null;
    } else {
      location = getCurrentTargetLocation();
    }

    if (mode != MODE_SECRET || forceAnimationType == -1) {
      setLowProfile(false);
    }

    revealAnimator.cancel();
    currentThumb = null;

    /*if (revealAnimator.getFactor() == 0f) {
      popup.onCustomHideAnimationComplete();
      return true;
    }*/

    currentThumb = location;
    int animationType = forceAnimationType != -1 ? forceAnimationType : location != null ? ANIMATION_TYPE_REVEAL : ANIMATION_TYPE_FADE;
    // TGx101 diag (user video 2026-10-26 23:29 / 27.10 14:39: a wide photo lands below its place, a frame uncropped)
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) {
      MediaItem closing = stack != null ? stack.getCurrent() : null;
      org.thunderdog.challegram.Tgx101Diag.mark("viewer close: type " + animationType + " forced " + forceAnimationType
        + (location != null ? " to " + location.left + "," + location.top + "–" + location.right + "," + location.bottom + " clip " + location.clipTop + "/" + location.clipBottom : " to nothing")
        + (closing != null ? " image " + closing.getWidth() + "×" + closing.getHeight() : "") + " view " + mediaView.getMeasuredWidth() + "×" + mediaView.getMeasuredHeight());
    }

    // (group 2026-11-03 22:31: a microlag on leaving the photo viewer the log didn't show — the viewer has its own window)
    org.thunderdog.challegram.Tgx101Diag.watchMainFrames("viewer close", 700);

    if (animationType != ANIMATION_TYPE_PIP_CLOSE) {
      mediaView.setTarget(location, 1f);
    }

    if (Build.VERSION.SDK_INT > Build.VERSION_CODES.LOLLIPOP && revealAnimationType != ANIMATION_TYPE_PIP_CLOSE && !Config.DISABLE_VIEWER_ELEVATION) {
      mediaView.setTranslationZ(0);
      mediaView.invalidateOutline();
    }

    switch (animationType) {
      case ANIMATION_TYPE_REVEAL: {
        mediaView.getBaseCell().getDetector().preparePositionReset();
        hideCurrentCell();
        setAnimatorType(ANIMATION_TYPE_REVEAL, false);
        break;
      }
      case ANIMATION_TYPE_FADE:
      case ANIMATION_TYPE_SECRET_CLOSE: {
        // (user 2026-12-10 15:31 «вышел из видео, верхний пузырь появился внезапно, мигнул»; journal: a video sent as a
        // file closes «to nothing» — a fade): its post, hidden while the viewer was open, came back only when the fade had
        // ended — it popped in. Under a fade it is seen at once, the viewer melting away over it
        if (animationType == ANIMATION_TYPE_FADE) showCurrentCell();
        setAnimatorType(animationType, false);
        mediaView.setAlpha(1f);
        break;
      }
      case ANIMATION_TYPE_PIP_CLOSE: {
        setAnimatorType(ANIMATION_TYPE_PIP_CLOSE, false);
        break;
      }
    }

    if (animationType == ANIMATION_TYPE_SECRET_CLOSE) {
      revealAnimator.setStartDelay(revealAnimator.getFactor() == 0f ? 0l : 70l);
    } else if (revealAnimationType != ANIMATION_TYPE_PIP_CLOSE) {
      // TGx101: after a swipe the photo is already moving under the finger — it goes into its post at once, no pause.
      // (user video 2026-10-20 13:01 «по жесту назад медиа сворачивается с пролагами», checked on the phone 20:42): by
      // «back» too — the 100 ms stand-still and the 180 ms flight (half that at the phone's 0.5 animation scale) looked
      // like a jump into the post
      revealAnimator.setStartDelay(0);
    }
    if (animationType == ANIMATION_TYPE_REVEAL) {
      revealAnimator.setDuration(tgx101SlideReveal ? TGX101_SLIDE_REVEAL_DURATION : TGX101_BACK_REVEAL_DURATION);
      if (tgx101SlideReveal && tgx101FlyFromSlide) {
        // TGx101 (user 2026-11-19 «полностью переделать… как в эталоне», «со скоростью пальца»): one move from where the
        // finger let go straight into the post — the offset now rides on the reveal's own curve (no second animator, no
        // arc), and that curve starts at the finger's speed toward the post and comes to rest in it
        long duration = TGX101_SLIDE_REVEAL_DURATION;
        float scale = Math.max(.01f, U.getAnimationScale(context()));
        float along = tgx101FlySpeedToward(location); // px per ms
        float distance = Math.abs(tgx101FlyDistance(location));
        float slope = distance > 0f ? along * duration * scale / distance : 0f;
        if (slope > 3f) {
          duration = Math.max(140, Math.round(3f * distance / along / scale));
          slope = Math.min(3f, along * duration * scale / distance);
        }
        slope = MathUtils.clamp(slope, 0f, 3f);
        revealAnimator.setInterpolator(new Tgx101GlideCurve(slope));
        revealAnimator.setDuration(duration);
        // (user 2026-11-19 «да, давай так»): pulled down with its post above, the picture went from rest the other way —
        // now it goes on down a little at the finger's speed, slows and turns into the post, all on the same flight
        float fingerY = tgx101FingerSpeedY();
        float toward = tgx101FlyDistance(location);
        tgx101InertiaV = fingerY * toward < 0f ? fingerY : 0f;
        tgx101InertiaT = duration * scale;
        if (tgx101InertiaV != 0f && tgx101InertiaT > 0f) {
          // no further than 80 dp past where it was let go — a hard flick would throw it half a screen away first
          float maxV = Screen.dp(80f) * 27f / 4f / tgx101InertiaT;
          tgx101InertiaV = Math.max(-maxV, Math.min(maxV, tgx101InertiaV));
        }
        tgx101InertiaStart = android.os.SystemClock.uptimeMillis();
        if (tgx101InertiaV != 0f) {
          org.thunderdog.challegram.Tgx101Diag.mark("media viewer: goes on " + Math.round(tgx101InertiaV * 1000f) + " px/s away first, up to " + Math.round(tgx101InertiaV * tgx101InertiaT * 4f / 27f) + " px, then into the post");
        }
        org.thunderdog.challegram.Tgx101Diag.mark("media viewer: flies into the post " + Math.round(distance) + " px, finger " + Math.round(along * 1000f) + " px/s toward it, " + duration + " ms, start slope " + slope);
      }
    }
    tgx101SlideReveal = false;
    revealAnimator.animateTo(0f);

    return true;
  }

  private float fadeFactor;

  private void setFadeFactor (float factor) {
    if (this.fadeFactor != factor) {
      this.fadeFactor = factor;
      mediaView.setAlpha(Math.max(0f, Math.min(1f, factor)));
    }
  }

  private Path path = new Path();

  // TGx101 (user 2026-11-03 «почему открытие медиа сопровождается затемнением экрана?», recordings of the same photo
  // here and in another client): the backdrop grew as a dark circle out of the photo, so the chat around darkened in
  // a spreading patch before the picture came; the whole screen now fades evenly together with the picture's flight
  private static final boolean TGX101_EVEN_BACKDROP = true;

  private void layoutPath () {
    if (TGX101_EVEN_BACKDROP) {
      tgx101TopCover = 1f;
      return;
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && path != null && currentThumb != null && commonFactor > 0f && commonFactor < 1f) {

      // v1
      float factor = Math.max(0f, Math.min(1f, commonFactor));

      int fromX = currentThumb.centerX();
      // int fromY = currentThumb.centerY();

      int width = contentView.getMeasuredWidth();
      int height = contentView.getMeasuredHeight();
      /*int targetX = width / 2;
      int targetY = height / 2;*/

      Receiver receiver = mediaView.getBaseReceiver();

      /*int imageWidth = receiver.getRight() - receiver.getLeft();
      int imageHeight = receiver.getBottom() - receiver.getTop();*/

      float startRadius = Math.min(currentThumb.width(), currentThumb.height()) / 2; //(float) Math.sqrt(imageWidth * imageWidth + imageHeight * imageHeight) * .5f;
      float radius = (float) Math.sqrt(width * width + height * height) * .5f;

      /*float centerX = fromX + (float) (targetX - fromX) * factor;
      float centerY = fromY + (float) (targetY - fromY) * factor;*/
      float targetRadius = startRadius + (radius - startRadius) * factor;


      RectF rectF = Paints.getRectF();
      rectF.set(receiver.centerX() - targetRadius, receiver.centerY() - targetRadius, receiver.centerX() + targetRadius, receiver.centerY() + targetRadius);

      path.reset();
      path.addRoundRect(rectF, targetRadius, targetRadius, Path.Direction.CCW);

      // how far the circle has covered the top edge: both top corners inside it (the header sits there)
      float cx = receiver.centerX(), cy = receiver.centerY();
      float toCorner = (float) Math.sqrt(Math.max(cx * cx, (width - cx) * (width - cx)) + cy * cy);
      tgx101TopCover = MathUtils.clamp((targetRadius - toCorner) / Screen.dp(56f) + 1f);
    } else {
      tgx101TopCover = 1f;
    }
  }

  // TGx101 (user 2026-11-02 «полоса вверху»; video: the header's grey band stood over the still light «Газета» for 2–3
  // frames while the dimming grew as a circle from the photo): the header comes in only as the circle reaches the top —
  // the way the official app's header fades in with its backdrop
  private float tgx101TopCover = 1f;

  private float commonFactor;

  private boolean tgx101WasRevealed;

  private void updatePhotoRevealFactor () {
    float factor = commonFactor * (1f - pipFactor);
    context.setPhotoRevealFactor(factor);
    if (popupView != null) popupView.tgx101SetEdgeShade(factor);
    if (factor > 0f) {
      tgx101WasRevealed = true;
    } else if (tgx101WasRevealed) {
      context.tgx101SetPhotoNavDark(false); // closed (or gone to picture-in-picture)
    }
  }

  private void setCommonFactor (float factor) {
    if (this.commonFactor != factor) {
      if (Float.isNaN(factor))
        throw new IllegalArgumentException();
      this.commonFactor = factor;
      updatePhotoRevealFactor();
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && path != null && currentThumb != null && commonFactor > 0f && commonFactor < 1f) {
        layoutPath();
      }
      contentView.setWillNotDraw(factor == 0f);
      contentView.invalidate();
      checkThumbsItemAnimator();
    }
  }

  // (group 2026-11-01 «когда увеличиваешь фото двойным нажатием, «состояние» — описание и количество медиа — должно
  // пропадать»): zoomed in — the header and caption go away; back to normal size — they come back, if they went for the zoom
  private boolean tgx101HiddenByZoom;
  private static final boolean TGX101_HIDE_ON_ZOOM = false;
  private final Runnable tgx101ZoomWatch = new Runnable() {
    @Override
    public void run () {
      if (isDestroyed() || mediaView == null) return;
      // (user 2026-11-27 22:55 «при увеличении фото превью не должно скрываться»): as the reference — the header and the
      // caption stay; only a tap hides them
      boolean zoomed = TGX101_HIDE_ON_ZOOM && mediaView.isZoomed();
      if (zoomed && !tgx101HiddenByZoom && headerVisible.getValue()) {
        tgx101HiddenByZoom = true;
        toggleHeaderVisibility();
      } else if (!zoomed && tgx101HiddenByZoom) {
        tgx101HiddenByZoom = false;
        if (!headerVisible.getValue()) toggleHeaderVisibility();
      }
      UI.post(this, 150);
    }
  };

  public void onMediaZoomStart () {
    if (mode == MODE_GALLERY && currentSection == SECTION_PAINT && paintView != null) {
      paintView.getContentWrap().cancelDrawingByZoom();
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_REVEAL: {
        switch (revealAnimationType) {
          case ANIMATION_TYPE_FADE: {
            setFadeFactor(factor);
            break;
          }
          case ANIMATION_TYPE_SECRET_CLOSE: {
            if (secretView != null) {
              secretView.setAlpha(factor);
            }
            // mediaView.forceZoom(.75f + .25f * factor);
            mediaView.setAlpha(factor);
            break;
          }
          case ANIMATION_TYPE_REVEAL: {
            if (tgx101HideOnReveal && factor > 0f) {
              tgx101HideOnReveal = false;
              hideCurrentCell();
            }
            mediaView.getBaseCell().getDetector().setPositionFactor(fraction);
            if (tgx101FlyFromSlide) {
              // the finger's offset shrinks with the same factor as the picture: full + offset → post on one straight line
              mediaView.setTranslationX(tgx101FlyFromX * factor);
              float extra = 0f;
              if (tgx101InertiaV != 0f && tgx101InertiaT > 0f) {
                // speed v at the start, back to 0 offset (and rest) at the end: v·T·s·(1−s)²
                float s = MathUtils.clamp((android.os.SystemClock.uptimeMillis() - tgx101InertiaStart) / tgx101InertiaT);
                if (factor <= 0f) s = 1f;
                extra = tgx101InertiaV * tgx101InertiaT * s * (1f - s) * (1f - s);
              }
              mediaView.setTranslationY(tgx101FlyFromY * factor + extra);
            }
            mediaView.setRevealFactor(factor);
            break;
          }
          case ANIMATION_TYPE_PIP_CLOSE: {
            setPipDismissFactor(factor);
            break;
          }
          case ANIMATION_TYPE_SLIDEOFF: {
            // TODO
            break;
          }
        }
        // TGx101: after a swipe the dimming fades on from where the swipe left it; opening, the backdrop goes with the picture
        setCommonFactor(factor * tgx101RevealAlphaScale);
        setHeaderAlpha(MathUtils.clamp(factor));
        if (mode == MODE_MESSAGES || mode == MODE_SIMPLE) {
          // (user 2026-11-27, recorded next to the reference «шапка мигает, нет плавности»: the header came in only once the
          // photo had flown up, so the photo's light parts flashed where the header is — 113 → 69 → 94 → 39 in brightness;
          // there it fades in from the first frames, in place, and the photo flies under it: 200 → 101 → 71 → 83) in over
          // the first third of the opening, out over the last third of the close; the status bar no longer goes away
          // (user 2026-11-28, recorded next to the reference «смотри, как появляются все пункты превью»: there the top and the
          // bottom come in together, half way at a fifth of the opening and all but done at half of it; ours: the top at
          // a seventh, the caption only at 40 %) one curve for both — ease-out over the first 60 %
          tgx101HeaderRevealAlpha = TGX101_KEEP_STATUS_BAR && !tgx101LandscapeWindow() ? tgx101RevealAlpha(factor)
            : MathUtils.clamp((factor - .75f) / .25f) * (factor >= 1f ? 1f : tgx101TopCover); // gone in the first quarter — before the photo
          updateHeaderAlpha();
        }
        switch (mode) {
          case MODE_GALLERY: {
            float alpha = Math.max(0f, Math.min(1f, factor));
            setEditComponentsAlpha(alpha);
            break;
          }
          case MODE_MESSAGES:
          case MODE_SIMPLE: {
            // (user 2026-11-27, recorded next to the reference «при открытии снизу что-то мигает»): the caption's dark plate
            // stood over the chat from the first frames — it comes in over the last third, once the photo is there, and
            // goes in the first third of the close
            // (user 2026-11-27 «само появление описания снизу очень резкое, сделай по уму»): the last third at 0.5× was
            // ~60 ms — from a third of the way on, on a smooth curve (slow in, slow out), done with the photo
            // (user 2026-11-28, the reference recorded beside ours): the caption comes with the header, on the same curve
            tgx101BottomReveal = tgx101RevealAlpha(factor);
            setBottomAlpha(tgx101BottomReveal);
            if (tgx101Bar != null && !inForceEditMode()) updateCaptionAlpha();
            break;
          }
        }
        break;
      }
      case ANIMATOR_EDIT_MODE_VISIBILITY: {
        setHeaderAlpha(revealAnimator != null ? revealAnimator.getFactor(): 1f);
        // (user 2026-11-29 «выход из редактора должен быть плавным — как будто окно снизу и не уходило никуда»): the
        // bottom (buttons, caption) came back in one frame while the header faded in — now it fades with the header
        if (forceEditModeOld_bottomWrap == null && bottomWrap != null && !tgx101BottomBack) bottomWrap.setAlpha(1f - factor);
        if (factor == 0f) tgx101BottomBack = false;
        break;
      }
      case ANIMATOR_COUNTER: {
        setCounterFactor(factor);
        break;
      }
      case ANIMATOR_OTHER: {
        setOtherFactor(factor);
        break;
      }
      case ANIMATOR_SECTION: {
        setSectionChangeFactor(factor, fraction);
        break;
      }
      case ANIMATOR_VIDEO: {
        setVideoFactor(factor);
        break;
      }
      case ANIMATOR_CAPTION: {
        setCaptionFactor(factor);
        break;
      }
      case ANIMATOR_HEADER: {
        setHeaderVisibilityFactor(factor);
        break;
      }
      case ANIMATOR_PIP: {
        setPipFactor(factor, fraction);
        break;
      }
      case ANIMATOR_PIP_UP: {
        setPipUpFactor(factor);
        break;
      }
      case ANIMATOR_PIP_CONTROLS: {
        setPipControlsFactor(factor);
        break;
      }
      case ANIMATOR_PIP_POSITION: {
        setPipPositionFactor(factor);
        break;
      }
      case ANIMATOR_PIP_HIDE: {
        setPipHideFactor(factor);
        break;
      }
      case ANIMATOR_PRIVACY: {
        mediaView.getBaseReceiver().setAlpha(1f - factor);
        break;
      }
      case ANIMATOR_SLIDE: {
        setSlideFactor(factor);
        break;
      }
      case ANIMATOR_ID_CAPTION: {
        setInCaptionFactor(factor);
        break;
      }
      case ANIMATOR_CROP: {
        setCropFactor(factor);
        break;
      }
      case ANIMATOR_IMAGE_ROTATE: {
        setImageRotateFactor(factor);
        break;
      }
      case ANIMATOR_IMAGE_FLIP_HORIZONTALLY:
      case ANIMATOR_IMAGE_FLIP_VERTICALLY: {
        setImageMirrorFactors();
        break;
      }
      case ANIMATOR_PAINT_HIDE: {
        setHidePaint(factor);
        break;
      }
      case ANIMATOR_THUMBS: {
        setThumbsFactor(factor);
        break;
      }
      case ANIMATOR_THUMBS_SCROLL: {
        setThumbsScrollFactor(factor);
        break;
      }
      case ANIMATOR_THUMBS_AUTO_SCROLLER: {
        setAutoThumbScrollFactor(factor);
        break;
      }
    }
  }

  @Override
  public void onPopupCompletelyShown (PopupLayout popup) {
    if (inProfilePhotoEditMode()) {
      UI.post(() -> openCrop(true));
    }
    tgx101FocusCaptionIfAsked();
  }

  // (user 2026-12-02 «фото вставилось, но текст не вводится сразу»): a pasted image's preview opened with the keyboard still
  // on the chat's field under it — the letters went nowhere. Its caption takes the focus and the keyboard
  private void tgx101FocusCaptionIfAsked () {
    Args args = getArgumentsStrict();
    if (args == null || (args.flags & Args.FLAG_TGX101_FOCUS_CAPTION) == 0) return;
    if (captionView instanceof EditText && keyboardFrameLayout != null && !isDestroyed()) {
      captionView.requestFocus();
      keyboardFrameLayout.showKeyboard((EditText) captionView);
      org.thunderdog.challegram.Tgx101Diag.mark("viewer: caption takes the keyboard (pasted image)");
    }
  }

  private void onAppear () {
    // Nothing to do?
  }

  private void onHide () {
    context().removeHideNavigationView(this); // TGx101: the header hidden by a tap left the app without a status bar
  }

  private static final boolean SET_FULLSCREEN_ON_OPEN = true;

  private boolean tgx101FullscreenDeferred;

  private boolean tgx101LandscapeWindow () {
    return context.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_REVEAL: {
        if (finalFactor == 0f) {
          showCurrentCell();
          if (popupView.tgx101IsOverKeyboard()) {
            // (user's video 2026-11-09 19:57: one white frame in the photo's place after each close) — its own window went
            // away before the chat drew the photo back; the window waits two frames for the chat
            final PopupLayout closing = popupView;
            closing.postOnAnimation(() -> closing.postOnAnimation(closing::onCustomHideAnimationComplete));
          } else {
            popupView.onCustomHideAnimationComplete();
          }
          setFullScreen(false);
          if (mode == MODE_SECRET && revealAnimationType == ANIMATION_TYPE_SECRET_CLOSE) {
            setLowProfile(false);
          }
          onHide();
        } else if (finalFactor == 1f) {
          if (tgx101FullscreenDeferred) {
            tgx101FullscreenDeferred = false;
            setFullScreen(true);
          }
          context().getRootView().forceHideKeyboard();
          popupView.onCustomShowComplete();
          mediaView.setDisableAnimations(false);
          if (!SET_FULLSCREEN_ON_OPEN) {
            setFullScreen(true);
          }
          mediaView.autoplayIfNeeded(false);
          final MediaItem openedItem = stack.getCurrent();
          UI.post(() -> openedItem.viewContent(false), 20);
          if (canSendAsFile() != SEND_MODE_NONE && Settings.instance().needTutorial(Settings.TUTORIAL_SEND_AS_FILE)) {
            Settings.instance().markTutorialAsShown(Settings.TUTORIAL_SEND_AS_FILE);
            context().tooltipManager().builder(sendButton).color(context().tooltipManager().overrideColorProvider(getForcedTheme())).locate((targetView, outRect) -> {
              outRect.top += Screen.dp(8f);
              outRect.bottom -= Screen.dp(8f);
              outRect.left -= Screen.dp(4f);
              outRect.right -= Screen.dp(4f);
            }).controller(this).show(tdlib, R.string.HoldToSendAsFile).hideDelayed();
          }
        }
        break;
      }
      case ANIMATOR_OTHER: {
        if (finalFactor == 0f) {
          otherAdapter.setImages(null);
        }
        break;
      }
      case ANIMATOR_SECTION: {
        if (finalFactor == 1f) {
          applySection();
        }
        break;
      }
      case ANIMATOR_CAPTION: {
        if (finalFactor == 0f) {
          setCaption("", null);
        }
        break;
      }
      case ANIMATOR_PIP: {
        applyPipMode();
        break;
      }
      case ANIMATOR_PIP_POSITION: {
        applyPipPosition();
        break;
      }
      case ANIMATOR_PRIVACY: {
        /*forceAnimationType = ANIMATION_TYPE_SECRET_CLOSE;
        ((PopupLayout) getWrap()).hideWindow(true);*/
        break;
      }
      case ANIMATOR_SLIDE: {
        if (finalFactor == 1f && (toSlideY != 0f || toSlideX != 0f)) {
          applySlide();
        }
        break;
      }
      case ANIMATOR_ID_CAPTION: {
        applyInCaption(finalFactor == 1f);
        break;
      }
      case ANIMATOR_CROP: {
        applyCropMode(finalFactor == 1f);
        break;
      }
      case ANIMATOR_IMAGE_ROTATE: {
        if (finalFactor == 1f) {
          applyImageRotation();
        }
        break;
      }
      case ANIMATOR_IMAGE_FLIP_HORIZONTALLY:
      case ANIMATOR_IMAGE_FLIP_VERTICALLY: {
        applyImageMirror();
        break;
      }
      case ANIMATOR_THUMBS: {
        if (finalFactor == 0f) {
          clearThumbsView();
        }
        break;
      }
    }
  }

  // TGx101: caption — timestamps seek the video, lines «12:34 Title» become chapters; a long caption starts collapsed

  private static final String TGX101_SEEK_PREFIX = "tgx101seek:";
  private @Nullable long[] tgx101ChapterStarts;
  private @Nullable String[] tgx101ChapterTitles;
  private boolean tgx101CaptionExpanded;

  private void tgx101SetCaptionWithChapters (MediaItem item) {
    TdApi.FormattedText caption = item.getCaption();
    java.util.ArrayList<Long> starts = new java.util.ArrayList<>();
    java.util.ArrayList<String> titles = new java.util.ArrayList<>();
    TdApi.TextEntity[] entities = caption.entities != null ? caption.entities.clone() : new TdApi.TextEntity[0];
    boolean hasTimestamps = false;
    for (int i = 0; i < entities.length; i++) {
      TdApi.TextEntity entity = entities[i];
      if (entity.type.getConstructor() != TdApi.TextEntityTypeMediaTimestamp.CONSTRUCTOR) continue;
      int seconds = ((TdApi.TextEntityTypeMediaTimestamp) entity.type).mediaTimestamp;
      entities[i] = new TdApi.TextEntity(entity.offset, entity.length, new TdApi.TextEntityTypeTextUrl(TGX101_SEEK_PREFIX + seconds));
      hasTimestamps = true;
      // a chapter: the timestamp opens its line and some text follows
      String text = caption.text;
      int lineStart = text.lastIndexOf('\n', Math.max(0, entity.offset - 1)) + 1;
      if (entity.offset > 0 && lineStart > entity.offset) lineStart = 0;
      if (!text.substring(lineStart, entity.offset).trim().replaceAll("[•·\\-–—*▪►>)(\\[\\]]", "").isEmpty()) continue;
      int lineEnd = text.indexOf('\n', entity.offset + entity.length);
      if (lineEnd == -1) lineEnd = text.length();
      String title = text.substring(entity.offset + entity.length, lineEnd).replaceFirst("^[\\s\\-–—:|•·.)]+", "").trim();
      if (title.isEmpty()) continue;
      starts.add(seconds * 1000L);
      titles.add(title);
    }
    TdApi.FormattedText shown = hasTimestamps ? new TdApi.FormattedText(caption.text, entities) : caption;
    CustomTextView view = (CustomTextView) captionView;
    view.setText(shown.text, hasTimestamps ? TextEntity.valueOf(tdlib, shown, null) : item.getCaptionEntities(), false);
    view.setTgx101UrlInterceptor(url -> {
      if (!url.startsWith(TGX101_SEEK_PREFIX)) return false;
      try {
        long ms = Long.parseLong(url.substring(TGX101_SEEK_PREFIX.length())) * 1000L;
        tgx101SeekTo(ms);
      } catch (NumberFormatException ignored) { }
      return true;
    });
    if (starts.size() >= 2 && item.isVideo()) {
      // sorted by time (a list of chapters is usually written in order already)
      Integer[] order = new Integer[starts.size()];
      for (int i = 0; i < order.length; i++) order[i] = i;
      java.util.Arrays.sort(order, (a, b) -> Long.compare(starts.get(a), starts.get(b)));
      tgx101ChapterStarts = new long[order.length];
      tgx101ChapterTitles = new String[order.length];
      for (int i = 0; i < order.length; i++) {
        tgx101ChapterStarts[i] = starts.get(order[i]);
        tgx101ChapterTitles[i] = titles.get(order[i]);
      }
    } else {
      tgx101ChapterStarts = null;
      tgx101ChapterTitles = null;
    }
    if (videoSliderView != null) {
      videoSliderView.setTgx101Chapters(tgx101ChapterStarts, tgx101ChapterTitles, v -> tgx101OpenSettingsPage(PAGE_CHAPTERS));
    }
    tgx101StopCaption();
    tgx101LastInRow = tgx101CaptionInRow();
    captionView.post(this::tgx101ApplyCaptionHeight);
  }

  private void tgx101SeekTo (long ms) {
    org.thunderdog.challegram.Tgx101Diag.mark("player: seek to " + (ms / 1000) + " s from the caption");
    MediaCellView cell = mediaView.getBaseCell();
    if (cell != null && stack.getCurrent().isVideo()) {
      cell.tgx101SeekTo(ms);
    }
  }

  private int tgx101CaptionCollapsedHeight () {
    // (user 2026-11-25 «пусть изначально помещается 3-4 строки, а не 2»): upright three lines and half of the fourth under
    // the fading edge — it shows there is more; on its side two, the video needs the room
    boolean landscape = Screen.currentWidth() > Screen.currentHeight();
    int line = Text.getLineHeight(TGMessage.getTextStyleProvider(), true);
    if (tgx101Bar != null && !landscape) {
      // П4: three and a half lines of the column, the last at the buttons' height
      return line * 3 + line / 2 + Screen.dp(14f);
    }
    return (landscape ? line * 2 : line * 3 + line / 2) + Screen.dp(16f);
  }

  private int tgx101CaptionExpandedHeight () {
    // between the buttons the same text takes more lines: with ten, the last one of a caption just that long stayed grey
    int lines = Text.getLineHeight(TGMessage.getTextStyleProvider(), true) * (tgx101CaptionInRow() ? 15 : 10) + Screen.dp(14f);
    return Math.min(lines, (int) (Screen.currentHeight() * .45f)); // in landscape it used to cover the whole video
  }

  private boolean tgx101CaptionCollapsible () {
    if (tgx101CaptionMoving || tgx101CaptionExpanded) return captionView instanceof CustomTextView; // caught on its way it is still the long one
    return captionView instanceof CustomTextView && captionView.getMeasuredWidth() > 0 &&
      ((CustomTextView) captionView).getCurrentHeight(captionView.getMeasuredWidth()) > tgx101CaptionCollapsedHeight() + Screen.dp(8f);
  }

  /** The caption's own shade starts this much above its text (iPhone-style bottom only) */
  private int tgx101CaptionPadTop () {
    // (user 2026-11-29 «слишком большой градиент — от границы текста до конца градиента много места»)
    return tgx101Bar != null ? Screen.dp(TGX101_SHADE_SOFT) : 0;
  }

  /** Under the caption: the chapter's title and, with the iPhone-style bottom, the buttons */
  private int tgx101CaptionPadBottom () {
    // П2 (user 2026-11-29): the text comes down between the buttons — only a sliver under it
    // (user 2026-12-03 14:39 recording, «делай»: the last line stood on the buttons' row and over the player): the text ends
    // over the buttons' row — the strip of thumbs stands in that row too
    return tgx101ChapterGap() + (tgx101Bar != null ? tgx101CaptionFloor() : 0);
  }

  /** how high over the bottom block's bottom the caption's text ends: over the round buttons and the strip in their row */
  private int tgx101CaptionFloor () {
    if (tgx101CaptionInRow()) {
      // a short one: its middle on the buttons' middle; a longer one goes up from the buttons' bottom
      if (tgx101CaptionCollapsible()) return Screen.dp(22f);
      int text = captionView.getMeasuredWidth() > 0 ? ((CustomTextView) captionView).getCurrentHeight(captionView.getMeasuredWidth()) : Screen.dp(50f);
      return Math.max(Screen.dp(8f), Tgx101ViewerBar.buttonsMiddle() - text / 2);
    }
    return Tgx101ViewerBar.topReach() + Screen.dp(6f);
  }

  /** (user 2026-12-30, the mockup «Подпись под фото», «хорошая, делай»): a photo with nothing else in the buttons' row — its
   *  caption stands in that row, between «share» and the gull; an album's strip and a video's player keep it above them */
  private boolean tgx101CaptionInRow () {
    if (tgx101Bar == null || !(captionView instanceof CustomTextView) || videoFactor > 0f || inForceEditMode()) return false;
    if (thumbsFactor > 0f || (thumbsAnimator != null && thumbsAnimator.getValue())) return false;
    MediaItem item = tgx101BottomItem();
    return item != null && !item.isVideo();
  }

  private boolean tgx101LastInRow;

  private void tgx101CheckCaptionRow () {
    boolean inRow = tgx101CaptionInRow();
    if (inRow == tgx101LastInRow || captionView == null) return;
    tgx101LastInRow = inRow;
    tgx101StopCaption();
    tgx101ApplyCaptionHeight();
  }

  /** a video's player stands this much higher with no strip under it: its capsule's middle on the buttons' middle (it stood
   *  20 dp under them, user 2026-12-03 «когда миниатюр нет, то плеер слишком низко») */
  private float tgx101PlayerRaise () {
    if (tgx101Bar == null) return 0f;
    // (user 2026-12-15, our and the reference's screenshots on their side: «плеер высоковато… приземлять к полу»): the
    // player is lifted to the round buttons' middle, but over a video they are hidden — on its side it only stood 15 dp
    // too high; it sits on its usual place there
    if (Screen.currentWidth() > Screen.currentHeight()) return 0f;
    float strip = thumbsRecyclerView != null ? MathUtils.clamp(thumbsFactor) : 0f;
    return Math.max(0, Tgx101ViewerBar.buttonsMiddle() - Screen.dp(28f)) * (1f - strip);
  }

  /** Space under the caption for the current chapter's title above the bar (they overlapped, user 2026-10-03) */
  private int tgx101ChapterGap () {
    return tgx101ChapterStarts != null ? Screen.dp(34f) : 0;
  }

  private void tgx101ApplyCaptionHeight () {
    if (!(captionWrapView instanceof MaxHeightScrollView)) return;
    if (tgx101CaptionMoving) return; // the finger or the animation has it; it is applied when that ends
    tgx101ApplyWrap(); // first: how wide it is decides how high it is
    MaxHeightScrollView scroll = (MaxHeightScrollView) captionWrapView;
    int gap = tgx101CaptionPadBottom(), top = tgx101CaptionPadTop();
    // (2026-11-29) this kept only the chapters' gap — the iPhone-style bottom's shade room and its stand over the buttons went
    if (scroll.getPaddingBottom() != gap || scroll.getPaddingTop() != top) scroll.setPadding(0, top, 0, gap);
    boolean collapsed = !tgx101CaptionExpanded && tgx101CaptionCollapsible();
    // folded, the text stops above the buttons under its fading edge; open, it scrolls on under them
    // the П4 column passes between the buttons, it never needs to run on under them: the window clips it, open or folded
    scroll.setClipToPadding(true);
    scroll.setMaxHeight((collapsed ? tgx101CaptionCollapsedHeight() : tgx101CaptionExpandedHeight()) + gap + top);
    scroll.setVerticalFadingEdgeEnabled(collapsed || tgx101Bar != null); // open, it fades where it scrolls on, both ends
    scroll.setFadingEdgeLength(Text.getLineHeight(TGMessage.getTextStyleProvider(), true));
    if (collapsed) scroll.scrollTo(0, 0);
  }

  private static final float TGX101_SHADE_SOFT = 18f; // the caption's shade fades in over this much above its text
  // the caption's window ends this far over the screen's bottom — the buttons' own bottom (user 2026-11-29 video: the last
  // line showed under the gesture bar, at the very edge)
  private static final float TGX101_WRAP_UNDER = 22f; // with the buttons, lifted 10 dp (tester 2026-11-30)

  /**
   * П2 (user 2026-11-29 «давай посмотрим как будет выглядеть П2», board «Меню пальцем и подпись между кнопками»): folded
   * or short, the caption's lowest lines stand between «share» and «⋮», narrowed to the gap; above the buttons they take the
   * full width. Open, the text is full width and scrolls on under the buttons, with room at its end to come up over them.
   */
  private void tgx101ApplyWrap () {
    if (tgx101Bar == null || !(captionView instanceof CustomTextView) || !(captionWrapView instanceof ViewGroup)) return;
    CustomTextView text = (CustomTextView) captionView;
    View inner = ((ViewGroup) captionWrapView).getChildAt(0);
    if (inner != null && inner.getPaddingBottom() != 0) inner.setPadding(0, 0, 0, 0);
    // П4, folded and open alike (user 2026-11-29 «давай всё-таки выезд текста как П4 весь — чтобы текст был отцентрован и
    // выезжал равномерно без расхождений»): a centred column between «share» and «⋮»; opening only lets more of it show
    // (user 2026-12-03 «делай»): the text stands over the buttons, the full width, still centred
    // (user 2026-12-30): in the buttons' row — between them, folded and open alike. It was laid out anew for the full width on
    // opening, the one text going out and the other coming in: «там всё мигает и поднимается непонятно»
    text.tgx101SetColumn(tgx101CaptionInRow() ? Tgx101ViewerBar.sideReach() + Screen.dp(8f) - text.getPaddingLeft() : 0);
  }

  private long tgx101CaptionReadAt;
  private int tgx101CaptionReadTop = Integer.MAX_VALUE; // on the screen: the top of the text as it was read

  private void tgx101MarkCaptionRead () {
    long now = android.os.SystemClock.uptimeMillis();
    int top = Integer.MAX_VALUE;
    if (captionWrapView != null && captionWrapView.isShown()) {
      int[] at = new int[2];
      captionWrapView.getLocationOnScreen(at);
      top = at[1] + captionWrapView.getPaddingTop();
    }
    // within one spell of reading the area only grows (it was open, then folded)
    tgx101CaptionReadTop = now - tgx101CaptionReadAt < 2500 ? Math.min(tgx101CaptionReadTop, top) : top;
    tgx101CaptionReadAt = now;
  }

  // The caption's opening: 0 — folded, 1 — open. (user 2026-12-30 «когда вытягиваешь, всё плавненько исчезает, плавненько
  // появляется… если я аккуратно поднимаю текст — по степени того, как я его поднимаю, кнопки будут затухать»): one number
  // moves it all — the text's height, the buttons, the photo's dimming; the finger sets it, or the animation after a tap
  private float tgx101CaptionOpen;
  private boolean tgx101CaptionMoving, tgx101CaptionMoveInRow;
  private int tgx101CaptionFrom, tgx101CaptionTo;
  private @Nullable android.animation.ValueAnimator tgx101CaptionAnimator;

  private static float tgx101Soft (float x) {
    x = MathUtils.clamp(x);
    return x * x * (3f - 2f * x);
  }

  /** a new caption, a turned screen: folded at once, nothing left of the move */
  private void tgx101StopCaption () {
    android.animation.ValueAnimator animator = tgx101CaptionAnimator;
    tgx101CaptionAnimator = null;
    if (animator != null) animator.cancel();
    tgx101CaptionMoving = false;
    tgx101CaptionExpanded = false;
    tgx101CaptionMoveInRow = false;
    if (tgx101CaptionOpen != 0f) {
      tgx101CaptionOpen = 0f;
      tgx101UpdateBar();
    }
  }

  private void tgx101BeginCaptionMove () {
    tgx101MarkCaptionRead(); // where the text stood before it folds or opens
    if (tgx101CaptionAnimator != null) {
      android.animation.ValueAnimator animator = tgx101CaptionAnimator;
      tgx101CaptionAnimator = null;
      animator.cancel();
    }
    if (tgx101CaptionMoving) return; // caught on its way
    CustomTextView text = (CustomTextView) captionView;
    MaxHeightScrollView scroll = (MaxHeightScrollView) captionWrapView;
    int width = text.getMeasuredWidth();
    if (!tgx101CaptionExpanded) {
      tgx101CaptionMoveInRow = tgx101CaptionInRow();
      if (tgx101CaptionMoveInRow && tgx101Bar.isOpen()) tgx101Bar.setOpen(false);
    }
    int pads = tgx101CaptionPadBottom() + tgx101CaptionPadTop();
    tgx101CaptionFrom = tgx101CaptionCollapsedHeight() + pads;
    tgx101CaptionMoving = true;
    tgx101CaptionTo = Math.max(tgx101CaptionFrom, Math.min(text.getCurrentHeight(width), tgx101CaptionExpandedHeight()) + pads);
    scroll.setVerticalFadingEdgeEnabled(true);
    tgx101SetCaptionOpen(tgx101CaptionOpen);
  }

  private void tgx101SetCaptionOpen (float open) {
    tgx101CaptionOpen = open = MathUtils.clamp(open);
    MaxHeightScrollView scroll = (MaxHeightScrollView) captionWrapView;
    scroll.setMaxHeight(Math.round(tgx101CaptionFrom + (tgx101CaptionTo - tgx101CaptionFrom) * open));
    scroll.invalidate();
    tgx101UpdateBar();
    if (tgx101UnifiedShade != null) tgx101UnifiedShade.invalidate();
  }

  /** how far the finger has to go for the whole way */
  private float tgx101CaptionWay () {
    return Math.max(Screen.dp(96f), tgx101CaptionTo - tgx101CaptionFrom);
  }

  private void tgx101SettleCaption (boolean open, boolean fromFinger) {
    tgx101CaptionExpanded = open;
    org.thunderdog.challegram.Tgx101Diag.mark("player: caption " + (open ? "expanded" : "collapsed") + (fromFinger ? " by the finger" : ""));
    float to = open ? 1f : 0f, left = Math.abs(to - tgx101CaptionOpen);
    if (left < .001f) {
      tgx101EndCaptionMove();
      return;
    }
    android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(tgx101CaptionOpen, to);
    // (user 2026-11-25, the reference: «как плавно открывается описание») ~0.4 s on a soft curve — it went in 3–5 frames
    // (200 ms halved by the phone's animation scale)
    float ms = fromFinger ? MathUtils.clamp(left) * 200f + 140f : 380f;
    animator.setDuration((long) (ms / Math.max(.1f, U.getAnimationScale(context()))));
    // (user 2026-12-02 23:11 recording «прыжок текста, опять»): after a tap a soft start and a soft stop; let go by the
    // finger it is moving already — it only slows down
    animator.setInterpolator(fromFinger ? androidx.core.view.animation.PathInterpolatorCompat.create(.1f, .4f, .2f, 1f) : androidx.core.view.animation.PathInterpolatorCompat.create(.4f, 0f, .2f, 1f));
    animator.addUpdateListener(a -> {
      if (tgx101CaptionAnimator == a) tgx101SetCaptionOpen((float) a.getAnimatedValue());
    });
    animator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (tgx101CaptionAnimator != animation) return; // stopped or caught
        tgx101CaptionAnimator = null;
        tgx101EndCaptionMove();
      }
    });
    tgx101CaptionAnimator = animator;
    if (!open) ((MaxHeightScrollView) captionWrapView).smoothScrollTo(0, 0);
    animator.start();
  }

  private void tgx101EndCaptionMove () {
    tgx101SetCaptionOpen(tgx101CaptionExpanded ? 1f : 0f);
    tgx101CaptionMoving = false;
    tgx101ApplyCaptionHeight();
  }

  private void tgx101ToggleCaption () {
    if (!tgx101CaptionCollapsible() || !(captionWrapView instanceof MaxHeightScrollView)) return;
    boolean open = !tgx101CaptionExpanded;
    tgx101BeginCaptionMove();
    tgx101SettleCaption(open, false);
  }

  private void setCaption (String text, TextEntity[] entities) {
    if (captionView instanceof TextView) {
      ((TextView) captionView).setText(text);
    } else if (captionView instanceof CustomTextView) {
      ((CustomTextView) captionView).setText(text, entities, false);
    }
  }

  private void updateCaption (boolean animated) {
    MediaItem item = tgx101BottomItem();
    tgx101CaptionShownFor = item;
    switch (mode) {
      case MODE_GALLERY: {
        ignoreCaptionUpdate = true;
        TdApi.FormattedText caption = item.getCaption();
        if (caption != null) {
          ((InputView) captionView).setInput(TD.toCharSequence(caption), true, false);
        } else {
          ((InputView) captionView).setInput("", true, false);
        }
        ignoreCaptionUpdate = false;
        break;
      }
      case MODE_MESSAGES:
      case MODE_SIMPLE: {
        if (tgx101Bar != null) tgx101Bar.refreshActions(); // what this item allows (reply, delete…)
        boolean isVisible = item.getCaption() != null;
        if (isVisible) {
          TdApi.Message message = item.getMessage();
          ((CustomTextView) captionView).setCanCopyContent(message == null || message.canBeSaved);
          tgx101SetCaptionWithChapters(item);
          if (!animated && !this.isCaptionVisible) {
            this.isCaptionVisible = true;
            this.captionFactor = 1f;
          }
        }
        setCaptionVisible(isVisible, animated);
        break;
      }
    }
  }

  private boolean isCaptionVisible;
  private float captionFactor;
  private FactorAnimator captionAnimator;
  private static final int ANIMATOR_CAPTION = 6;

  private void setCaptionVisible (boolean isVisible, boolean animated) {
    if (this.isCaptionVisible != isVisible) {
      this.isCaptionVisible = isVisible;
      if (animated) {
        animateCaptionFactor(isVisible ? 1f : 0f);
      } else {
        forceCaptionFactor(isVisible ? 1f : 0f);
      }
    }
  }

  private static final long BOTTOM_ANIMATION_DURATION = 150l;
  private static final android.view.animation.Interpolator TGX101_HEADER_SHOW_CURVE = androidx.core.view.animation.PathInterpolatorCompat.create(.25f, .1f, .35f, 1f);

  private void animateCaptionFactor (float toFactor) {
    if (captionAnimator == null) {
      captionAnimator = new FactorAnimator(ANIMATOR_CAPTION, this, AnimatorUtils.DECELERATE_INTERPOLATOR, BOTTOM_ANIMATION_DURATION, captionFactor);
    }
    captionAnimator.animateTo(toFactor);
  }

  private void forceCaptionFactor (float factor) {
    if (captionAnimator != null) {
      captionAnimator.forceFactor(factor);
    }
    setCaptionFactor(factor);
  }

  private void setCaptionFactor (float factor) {
    if (this.captionFactor != factor) {
      this.captionFactor = factor;
      if (tgx101Bar != null && !inForceEditMode()) updateCaptionAlpha(); else captionWrapView.setAlpha(factor * headerVisible.getFloatValue());
      if (tgx101Scrim != null) tgx101Scrim.setAlpha(captionWrapView.getAlpha());
      updateBottomSpaceAlpha();
      tgx101UpdateStripShade();
    }
  }

  private void toggleMute () {
    if (Config.MUTE_VIDEO_AVAILABLE) {
      boolean isMuted = stack.getCurrent().toggleMute();
      paintOrMuteButton.setActive(isMuted, true);
      mediaView.getBaseCell().updateMute();
      updateQualityInfo();
    } else {
      UI.showApiLevelWarning(Build.VERSION_CODES.JELLY_BEAN_MR2);
    }
  }

  private void updateVideoState (boolean animated) {
    MediaItem item = tgx101BottomItem();
    setVideoVisible(item.isVideo(), Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE || item.isLoaded(), item.getVideoDuration(true, TimeUnit.MILLISECONDS), TimeUnit.MILLISECONDS, animated);
    if (mode == MODE_GALLERY) {
      boolean isVideo = item.isVideo();
      if (isVideo) {
        adjustOrTextButton.setIcon(R.drawable.baseline_settings_24, animated, false);
        if (!Config.MODERN_VIDEO_TRANSCODING_ENABLED) {
          cropOrStickerButton.setIcon(R.drawable.baseline_rotate_90_degrees_ccw_24, animated, false);
        }
        paintOrMuteButton.setIcon(R.drawable.baseline_volume_up_24, animated, item.needMute());
      } else {
        adjustOrTextButton.setIcon(R.drawable.baseline_tune_24, animated, false);
        if (!Config.MODERN_VIDEO_TRANSCODING_ENABLED) {
          cropOrStickerButton.setIcon(R.drawable.baseline_crop_rotate_24, animated, false);
        }
        paintOrMuteButton.setIcon(R.drawable.baseline_brush_24, animated, false);
      }
      // paintButton.setVisibility(isVideo ? View.GONE : View.VISIBLE);
      // setHidePaint(isVideo, animated);
    }
  }

  private static final int ANIMATOR_PAINT_HIDE = 20;
  private boolean hidePaint;
  private BoolAnimator hideAnimator;

  private void setHidePaint (boolean hidePaint, boolean animated) {
    if (this.hidePaint != hidePaint) {
      this.hidePaint = hidePaint;
      if (hideAnimator == null) {
        hideAnimator = new BoolAnimator(ANIMATOR_PAINT_HIDE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 290l);
      } else {
        hideAnimator.setDuration(hidePaint ? 290 : 380);
      }
      hideAnimator.setValue(hidePaint, animated);
    }
  }

  private void setHidePaint (float factor) {
    paintOrMuteButton.setAlpha(1f - factor);
    float scale = .6f + .4f * (1f - factor);
    paintOrMuteButton.setScaleX(scale);
    paintOrMuteButton.setScaleY(scale);
    int width = Views.getParamsWidth(paintOrMuteButton);
    boolean found = false;
    for (int i = 0; i < editButtons.getChildCount(); i++) {
      View view = editButtons.getChildAt(i);
      if (view == paintOrMuteButton) {
        found = true;
      } else if (found) {
        view.setTranslationX(-width / 2 * factor);
      } else {
        view.setTranslationX(width / 2 * factor);
      }
    }
  }

  // Current photo changed

  @Override
  public void onMediaChanged (int index, int estimatedTotalSize, MediaItem currentItem, boolean itemCountChanged) {
    context().checkDisallowScreenshots();
    if (popupView != null && popupView.getParent() != null) tgx101ApplyOrientation(); // a photo and a video each have their own
    switch (mode) {
      case MODE_GALLERY: {
        checkView.setChecked(selectDelegate != null && selectDelegate.isMediaItemSelected(index, currentItem));
        updateIconStates(true);
        updateVideoState(true);
        updateCaption(true);

        // TODO set styles

        break;
      }
      case MODE_MESSAGES:
      case MODE_SIMPLE: {
        // the swipe already put the bottom on this item at the page's middle (tgx101FadeCaptionWithPage)
        boolean shown = tgx101PeekItem == currentItem && tgx101CaptionShownFor == currentItem;
        tgx101PeekItem = null;
        tgx101InMediaChange = true;
        if (!itemCountChanged) {
          updateVideoState(true);
          // TGx101 (user 2026-10-04): paging to a video plays it (it stayed paused)
          if (currentItem != null && currentItem.isVideo() && !currentItem.isGifType() && mediaView != null) {
            mediaView.post(() -> {
              if (!isDestroyed() && stack.getCurrent() == currentItem) mediaView.autoplayIfNeeded(false);
            });
          }
        }
        // (user 2026-12-02 22:37 recording «текст опять прыгает»: leaving a captioned photo the caption hung 1–2 frames over the next,
        // coming to one it popped in once the photo stood): paged by the finger, the items change places at the page's middle where
        // the caption is faded out by the swipe itself (tgx101FadeCaptionWithPage) — it changes there at once, its own 150 ms fade
        // only fought the swipe's
        if (!shown) updateCaption(mediaView == null || mediaView.getFactor() == 0f);
        tgx101UpdateTuck(true);
        tgx101InMediaChange = false;
        updateCaptionAlpha();

        updateHeaderButtons();
        onMediaStackChanged(itemCountChanged);
        if (delegate != null && currentItem != null && !itemCountChanged) {
          delegate.tgx101OnMediaFocused(index, currentItem);
        }

        loadMoreIfNeeded();

        break;
      }
      case MODE_PROFILE:
      case MODE_CHAT_PROFILE: {
        onMediaStackChanged(itemCountChanged);
        loadMoreIfNeeded();
        break;
      }
    }
  }

  // Controller-related stuff

  @Override
  protected int getHeaderColorId () {
    return ColorId.transparentEditor;
  }

  @Override
  protected int getHeaderTextColorId () {
    return ColorId.white;
  }

  @Override
  protected int getHeaderIconColorId () {
    return ColorId.white;
  }

  @Override
  protected int getMenuId () {
    MediaItem current = stack.getCurrent();
    if (current != null && current.isViewOnce()) {
      return 0;
    }
    return R.id.menu_photo;
  }

  @Override
  protected int getBackButtonResource () {
    return R.drawable.bg_btn_header_light;
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  private boolean canGoPip () {
    MediaItem current = stack.getCurrent();
    return (mode == MODE_MESSAGES || mode == MODE_SIMPLE) &&
      current != null && current.isVideo() && !current.isGifType();
  }

  private boolean canEdit () {
    MediaItem current = stack.getCurrent();
    return (mode == MODE_MESSAGES || mode == MODE_SIMPLE) && current != null && !current.isVideo() && !current.isGifType() && (current.canBeShared() && current.canBeSaved() && !tdlib.hasRestriction(current.getSourceChatId(), RightId.SEND_PHOTOS));
  }

  private boolean canShare () {
    return false;
  }

  // TGx101 (user 2026-11-29, «Клод TGX» 10:41–10:45 + mockup claude.ai/artifact/GhmwAAugmosqjxRzqLEqPU boards 5–7): the
  // iPhone-style bottom of a chat's photo — «Share» left, «⋮» right opening a drop (Reply, Save, Edit, Delete), the caption
  // with no band on a soft shade above them (as the iPhone's). On by default with gesture navigation (MagiX switches it);
  // videos keep their own controls — the bar goes while a video is shown

  private @Nullable Tgx101ViewerBar tgx101Bar;
  private float tgx101BottomReveal = 1f;
  private @Nullable Tgx101UnifiedShade tgx101UnifiedShade;

  /**
   * (user 2026-12-03 «подложка должна быть единая везде, единый блюр… не должно быть только если нет описания и нет
   * миниатюр»; recordings 13:38–13:49): one shade the full width from above the caption (or the player, or the strip) down to
   * the screen's edge. Its top glides to a new place (a caption of other height, paging) instead of jumping, and it does not
   * fade with the caption's text when pages change
   */
  static final class Tgx101UnifiedShade extends View {
    private final MediaViewController owner;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final android.graphics.Matrix matrix = new android.graphics.Matrix();
    private final android.graphics.LinearGradient gradient;
    private final int soft;
    private float top = Float.NaN, offset, lastTarget = Float.NaN;
    private int lastKey;
    private long lastFrame;
    private final android.view.ViewTreeObserver.OnPreDrawListener listener = () -> { place(); return true; };

    Tgx101UnifiedShade (Context context, MediaViewController owner) {
      super(context);
      this.owner = owner;
      this.soft = Screen.dp(TGX101_SHADE_SOFT) + Screen.dp(14f);
      gradient = new android.graphics.LinearGradient(0, 0, 0, soft, tgx101EasedRamp(0xb4), tgx101RampStops(), android.graphics.Shader.TileMode.CLAMP);
      paint.setShader(gradient);
      setAlpha(0f);
      setWillNotDraw(false);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        // the photo stands 2 dp up (updateMediaView) and hid the shade under it; the bottom block is at 3 dp
        setElevation(Screen.dp(2.5f));
        setOutlineProvider(null);
      }
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      getViewTreeObserver().addOnPreDrawListener(listener);
    }

    @Override
    protected void onDetachedFromWindow () {
      getViewTreeObserver().removeOnPreDrawListener(listener);
      super.onDetachedFromWindow();
    }

    private void place () {
      float[] out = owner.tgx101ShadeTarget(this);
      float alpha = out[0], target = out[1];
      int key = (int) out[2];
      long now = android.os.SystemClock.uptimeMillis();
      long dt = lastFrame == 0 ? 16 : Math.min(64, now - lastFrame);
      lastFrame = now;
      if (alpha <= 0f || Float.isNaN(target)) {
        if (getAlpha() != 0f) setAlpha(0f);
        lastTarget = Float.NaN;
        offset = 0f;
        return;
      }
      if (!Float.isNaN(lastTarget) && key != lastKey && getAlpha() > 0f) {
        offset += lastTarget - target; // a new caption or another part: the top stays where it was and glides on
      }
      lastKey = key;
      lastTarget = target;
      offset *= (float) Math.exp(-dt / 60.0);
      if (Math.abs(offset) < .5f) offset = 0f;
      float y = target + offset;
      if (getAlpha() != alpha) setAlpha(alpha);
      if (Float.isNaN(top) || Math.abs(y - top) >= .5f) {
        top = y;
        invalidate();
      }
    }

    @Override
    protected void onDraw (Canvas c) {
      if (Float.isNaN(top)) return;
      matrix.setTranslate(0, top);
      gradient.setLocalMatrix(matrix);
      c.drawRect(0, top, getWidth(), getHeight(), paint);
    }
  }

  /** (2026-12-03 recordings: a second caption in a rounded plate over the video's) what stands at the bottom, to the journal */
  private void tgx101DumpBottom () {
    if (contentView == null) return;
    StringBuilder b = new StringBuilder("viewer bottom:");
    tgx101DumpChildren(b, contentView, 0);
    if (tgx101UnifiedShade != null) b.append(" | shade a ").append(tgx101UnifiedShade.getAlpha()).append(" top ").append(tgx101UnifiedShade.top).append(" h ").append(tgx101UnifiedShade.getHeight()).append(" z ").append(Build.VERSION.SDK_INT >= 21 ? tgx101UnifiedShade.getZ() : 0f).append(" media z ").append(Build.VERSION.SDK_INT >= 21 && mediaView != null ? mediaView.getZ() : 0f);
    org.thunderdog.challegram.Tgx101Diag.mark(b.toString());
  }

  private static void tgx101DumpChildren (StringBuilder b, ViewGroup group, int depth) {
    for (int i = 0; i < group.getChildCount(); i++) {
      View v = group.getChildAt(i);
      if (v.getVisibility() != View.VISIBLE || v.getAlpha() <= 0f || v.getHeight() == 0) continue;
      int[] at = new int[2];
      v.getLocationOnScreen(at);
      if (at[1] + v.getHeight() < Screen.currentHeight() / 2) continue; // the bottom half only
      b.append("\n  ").append(depth == 0 ? "" : depth == 1 ? "  " : depth == 2 ? "    " : "      ").append(v.getClass().getSimpleName()).append(' ').append(at[1]).append('+').append(v.getHeight())
        .append(" a ").append(String.format(java.util.Locale.US, "%.2f", v.getAlpha())).append(" ty ").append((int) v.getTranslationY());
      if (Build.VERSION.SDK_INT >= 21) b.append(" z ").append(v.getZ());
      if (v instanceof android.widget.TextView) b.append(" «").append(((android.widget.TextView) v).getText().toString().replace('\n', ' '), 0, Math.min(30, ((android.widget.TextView) v).getText().length())).append('»');
      if (v.getBackground() != null) b.append(" bg ").append(v.getBackground().getClass().getSimpleName());
      if (v instanceof ViewGroup && depth < 4) tgx101DumpChildren(b, (ViewGroup) v, depth + 1);
    }
  }

  private boolean tgx101PageSwiping;
  private float tgx101ShadeHeldPresence, tgx101ShadeHeldTop = Float.NaN;
  private long tgx101ShadeHeldAt;

  /** {alpha, top in the shade's own coordinates, a key that changes when the parts or the caption's height change} */
  float[] tgx101ShadeTarget (View shade) {
    float presenceCaption = hasCaption() && captionWrapView != null ? MathUtils.clamp(captionFactor) : 0f;
    float presenceThumbs = thumbsRecyclerView != null && thumbsAnimator != null ? MathUtils.clamp(thumbsFactor * (1f - tgx101Tuck)) : 0f;
    float presence = Math.max(presenceCaption, presenceThumbs);
    // (user 2026-12-03 21:12 recording «подложка не остаётся, а появляется заново»): from a photo with a caption back to an
    // album the caption goes at the swipe's middle, but the album's strip comes only once the swipe is over (the items are
    // swapped at its end) — for the rest of the swipe there was nothing under the shade and it went out and came back.
    // While a swipe runs, and while an incoming strip rises, the shade keeps what it had; past that it fades out softly
    long now = android.os.SystemClock.uptimeMillis();
    boolean stripRising = thumbsAnimator != null && thumbsAnimator.getValue() && thumbsFactor < 1f && tgx101ShadeHeldPresence > 0f;
    boolean holding = false;
    if (presence < tgx101ShadeHeldPresence) {
      if (tgx101PageSwiping || stripRising) {
        presence = tgx101ShadeHeldPresence;
        holding = true;
      } else {
        long dt = tgx101ShadeHeldAt == 0 ? 16 : Math.min(64, now - tgx101ShadeHeldAt);
        float decayed = tgx101ShadeHeldPresence * (float) Math.exp(-dt / 70.0);
        if (decayed > .02f && !Float.isNaN(tgx101ShadeHeldTop)) {
          presence = Math.max(presence, decayed);
          holding = presenceCaption == 0f && presenceThumbs == 0f;
        }
      }
    }
    tgx101ShadeHeldPresence = presence;
    tgx101ShadeHeldAt = now;
    float bottomAlpha = bottomWrap != null ? bottomWrap.getAlpha() : 1f;
    float alpha = presence * MathUtils.clamp(headerVisible.getFloatValue() * (1f - pipFactor)) * tgx101BottomReveal * tgx101HeaderDragAlpha * bottomAlpha * (inForceEditMode() ? 0f : 1f);
    if (alpha <= 0f) return new float[] {0f, Float.NaN, 0};
    int[] base = new int[2], at = new int[2];
    shade.getLocationInWindow(base);
    float top = Float.MAX_VALUE;
    int soft = Screen.dp(TGX101_SHADE_SOFT) + Screen.dp(14f);
    int key = 0;
    if (presenceCaption > 0f) {
      captionWrapView.getLocationInWindow(at);
      top = Math.min(top, at[1] - base[1] + captionWrapView.getPaddingTop() - Screen.dp(TGX101_SHADE_SOFT));
      key += tgx101CaptionMoving ? 1 : captionWrapView.getHeight(); // while it moves the shade goes with it, not after it
    }
    if (presenceThumbs > 0f) {
      thumbsRecyclerView.getLocationInWindow(at);
      top = Math.min(top, at[1] - base[1] + Screen.dp(THUMBS_PADDING) - soft);
      key += 1 << 20;
    }
    if (videoSliderView != null && videoFactor > 0f && videoSliderView.getAlpha() > 0f) {
      videoSliderView.getLocationInWindow(at);
      top = Math.min(top, at[1] - base[1] + videoSliderView.getHeight() - Screen.dp(56f) - soft);
      key += 1 << 22;
    }
    if (top == Float.MAX_VALUE || (holding && presenceCaption == 0f && presenceThumbs == 0f)) {
      if (!holding || Float.isNaN(tgx101ShadeHeldTop)) return new float[] {0f, Float.NaN, 0};
      return new float[] {alpha, tgx101ShadeHeldTop, -1}; // nothing to measure meanwhile: it stays where it stood
    }
    tgx101ShadeHeldTop = Math.max(0f, top);
    return new float[] {alpha, Math.max(0f, top), key};
  }
  private @Nullable View tgx101Scrim, tgx101TopScrim;

  private boolean tgx101UseBar () {
    return mode == MODE_MESSAGES && Settings.instance().tgx101ViewerBar();
  }

  private void tgx101BuildBar (Context context, View captionScroll) {
    if (!tgx101UseBar()) return;
    org.thunderdog.challegram.Tgx101Diag.mark("viewer bar: on");
    // the caption's own background is the shade (it fades and moves with the caption), its bottom padding stands it above
    // the buttons, and its text scrolls on under them (as the iPhone's)
    // (user 2026-11-29 «там текст с подложкой всю дорогу идёт»): the shade is soft only over its top padding, under the
    // text itself it is a steady dark — the text read badly over light photos where the gradient was still thin
    // (user 2026-12-03 «подложка должна быть единая везде»): no shade of its own — one shade under caption, player and strip
    captionScroll.setBackground(null);
    tgx101UnifiedShade = new Tgx101UnifiedShade(context, this);
    contentView.addView(tgx101UnifiedShade, indexAfterMediaView(), FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    captionScroll.setVerticalScrollBarEnabled(false); // (user 2026-11-29 «полоса прокрутки в тексте превью не нужна»)
    captionScroll.setPadding(0, Screen.dp(TGX101_SHADE_SOFT), 0, tgx101CaptionFloor());
    if (captionScroll instanceof ViewGroup) ((ViewGroup) captionScroll).setClipToPadding(false);
    if (captionScroll instanceof MaxHeightScrollView) ((MaxHeightScrollView) captionScroll).setMaxHeight(Text.getLineHeight(TGMessage.getTextStyleProvider(), true) * 10 + Screen.dp(14f) + Screen.dp(TGX101_SHADE_SOFT) + tgx101CaptionFloor());
    tgx101Bar = new Tgx101ViewerBar(context, new Tgx101ViewerBar.Callback() {
      @Override
      public void onBarAction (int action) {
        tgx101OnBarAction(action);
      }

      @Override
      public boolean barCanDo (int action) {
        return tgx101BarCanDo(action);
      }
    });
    bottomWrap.addView(tgx101Bar, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    bottomWrap.setClipChildren(false);
    tgx101Bar.refreshActions();
    tgx101ApplyStripLayout(); // an album's strip is made before the buttons it stands between
    tgx101UpdateBar();
  }

  private static final int TGX101_RAMP_STEPS = 16;

  /** black from clear to {@code alpha} along smoothstep — its slope is nil at both ends, so no seam shows */
  static int[] tgx101EasedRamp (int alpha) {
    int[] colors = new int[TGX101_RAMP_STEPS + 1];
    for (int i = 0; i <= TGX101_RAMP_STEPS; i++) {
      float t = (float) i / TGX101_RAMP_STEPS;
      float e = t * t * (3f - 2f * t);
      colors[i] = Math.round(alpha * e) << 24;
    }
    return colors;
  }

  static float[] tgx101RampStops () {
    float[] stops = new float[TGX101_RAMP_STEPS + 1];
    for (int i = 0; i <= TGX101_RAMP_STEPS; i++) stops[i] = (float) i / TGX101_RAMP_STEPS;
    return stops;
  }

  private static final float TGX101_HEADER_FADE = 20f;

  /** The header's shade: flat {@code alpha} black down to {@code fade} px above its bottom, then eased to clear */
  private static final class Tgx101HeaderShade extends android.graphics.drawable.Drawable {
    private final int alpha, fade;
    private final Paint flat = new Paint(Paint.ANTI_ALIAS_FLAG), ramp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private android.graphics.LinearGradient gradient;
    private int gradientTop = Integer.MIN_VALUE, gradientAlpha = -1;
    private static final int SIDE_ALPHA = 0x99;

    Tgx101HeaderShade (int alpha, int fade) {
      this.alpha = alpha;
      this.fade = fade;
    }

    @Override
    public void draw (@NonNull Canvas c) {
      android.graphics.Rect b = getBounds();
      // (user 2026-12-15, screenshots on their side: «шапка… реально жирная сверху») on its side the flat 80 % black band
      // (status bar and header, ~80 dp of a 400 dp high screen) weighed on the video; there it is only a soft fade from a
      // lighter top, as the reference's
      boolean side = Screen.currentWidth() > Screen.currentHeight();
      int split = side ? b.top : Math.max(b.top, b.bottom - fade);
      int a = side ? SIDE_ALPHA : alpha;
      flat.setColor(a << 24);
      if (split > b.top) c.drawRect(b.left, b.top, b.right, split, flat);
      if (gradient == null || gradientTop != split || gradientAlpha != a) {
        gradientTop = split;
        gradientAlpha = a;
        int[] down = tgx101EasedRamp(a);
        for (int i = 0, j = down.length - 1; i < j; i++, j--) { int t = down[i]; down[i] = down[j]; down[j] = t; }
        gradient = new android.graphics.LinearGradient(0, split, 0, b.bottom, down, tgx101RampStops(), android.graphics.Shader.TileMode.CLAMP);
      }
      ramp.setShader(gradient);
      c.drawRect(b.left, split, b.right, b.bottom, ramp);
    }

    @Override public void setAlpha (int a) { flat.setAlpha(a); ramp.setAlpha(a); }
    @Override public void setColorFilter (@Nullable android.graphics.ColorFilter filter) { }
    @Override public int getOpacity () { return android.graphics.PixelFormat.TRANSLUCENT; }
  }

  /** The caption's shade: fades in over {@code soft} px at the top, then a steady dark down to the bottom */
  private static final class Tgx101CaptionShade extends android.graphics.drawable.Drawable {
    private final int soft;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private android.graphics.LinearGradient gradient;
    private int gradientTop = Integer.MIN_VALUE;

    Tgx101CaptionShade (int soft) {
      this.soft = soft;
    }

    @Override
    public void draw (@NonNull Canvas c) {
      android.graphics.Rect b = getBounds();
      if (gradient == null || gradientTop != b.top) {
        gradientTop = b.top;
        // (user 2026-11-29 «градиент нужно делать плавнее — сильно видны полосы раздела»): an eased ramp (no kink where it
        // meets the steady dark) in many stops, dithered
        gradient = new android.graphics.LinearGradient(0, b.top, 0, b.top + soft, tgx101EasedRamp(0xb4), tgx101RampStops(), android.graphics.Shader.TileMode.CLAMP);
      }
      paint.setShader(gradient);
      c.drawRect(b, paint);
    }

    @Override public void setAlpha (int alpha) { paint.setAlpha(alpha); }
    @Override public void setColorFilter (@Nullable android.graphics.ColorFilter filter) { paint.setColorFilter(filter); }
    @Override public int getOpacity () { return android.graphics.PixelFormat.TRANSLUCENT; }
  }

  /** how far the caption goes up over the bar (none over a video, which has its own controls there) */
  private float tgx101BarLift () {
    // the caption's bottom padding holds it over the bar; over a video (its own controls there) the padding is taken back
    return tgx101Bar != null ? -(tgx101CaptionFloor() - tgx101PlayerRaise()) * videoFactor : 0f;
  }

  private void tgx101UpdateScrimHeight () {
    if (tgx101Scrim == null || captionWrapView == null) return;
    int want = captionWrapView.getMeasuredHeight() + Math.round(tgx101BarLift() + Screen.dp(56f) * videoFactor) + Screen.dp(96f);
    ViewGroup.LayoutParams p = tgx101Scrim.getLayoutParams();
    if (p.height != want) {
      p.height = want;
      tgx101Scrim.setLayoutParams(p);
    }
  }

  private void tgx101UpdateBar () {
    if (tgx101Bar == null) return;
    float alpha = MathUtils.clamp(headerVisible.getFloatValue() * (1f - pipFactor) * (1f - videoFactor)) * tgx101HeaderRevealAlpha * tgx101HeaderDragAlpha * tgx101PageBottomFade;
    if (tgx101CaptionMoveInRow) alpha *= 1f - tgx101Soft(tgx101CaptionOpen / .6f); // the text takes their place
    tgx101Bar.setAlpha(alpha);
    int visibility = alpha > .02f ? View.VISIBLE : View.INVISIBLE;
    if (tgx101Bar.getVisibility() != visibility) {
      if (visibility != View.VISIBLE) tgx101Bar.setOpen(false);
      tgx101Bar.setVisibility(visibility);
    }
    tgx101UpdateScrimHeight();
    if (tgx101TopScrim != null && !tgx101TopLogged && tgx101TopScrim.getHeight() > 0) {
      tgx101TopLogged = true;
      int[] at = new int[2];
      tgx101TopScrim.getLocationOnScreen(at);
      org.thunderdog.challegram.Tgx101Diag.mark("viewer bar: top shade " + tgx101TopScrim.getWidth() + "×" + tgx101TopScrim.getHeight() + " at " + at[1] + ", alpha " + tgx101TopScrim.getAlpha() + ", index " + contentView.indexOfChild(tgx101TopScrim) + " of " + contentView.getChildCount() + ", header at " + contentView.indexOfChild(headerView) + ", visible " + tgx101TopScrim.isShown());
    }
  }

  private boolean tgx101TopLogged;

  private boolean tgx101BarCanDo (int action) {
    MediaItem item = stack != null ? stack.getCurrent() : null;
    if (item == null) return false;
    TdApi.Message message = item.getMessage();
    switch (action) {
      case Tgx101ViewerBar.ACTION_SHARE:
        return item.canBeSaved() && item.canBeShared();
      case Tgx101ViewerBar.ACTION_SAVE:
        return item.canBeSaved();
      case Tgx101ViewerBar.ACTION_EDIT:
        return canEdit();
      case Tgx101ViewerBar.ACTION_REPLY: {
        if (message == null) return false;
        TdApi.Chat chat = tdlib.chat(message.chatId);
        return chat != null && tdlib.canSendBasicMessage(chat);
      }
      case Tgx101ViewerBar.ACTION_DELETE: {
        if (message == null) return false;
        TdApi.MessageProperties p = tdlib.getMessagePropertiesSync(message);
        return p.canBeDeletedOnlyForSelf || p.canBeDeletedForAllUsers;
      }
    }
    return false;
  }

  private void tgx101OnBarAction (int action) {
    MediaItem item = stack.getCurrent();
    TdApi.Message message = item != null ? item.getMessage() : null;
    switch (action) {
      case Tgx101ViewerBar.ACTION_SHARE: {
        // (user 2026-11-29 «после поделиться, если я отменю — должно возвращать в превью фото, а не в чат»): the picker
        // opens over the viewer, which stays; only a send closes it
        if (message == null) {
          onMoreItemPressed(R.id.btn_share);
          break;
        }
        ShareController c = new ShareController(context, tdlib);
        if (Td.isText(message.content)) {
          TdApi.LinkPreview linkPreview = ((TdApi.MessageText) message.content).linkPreview;
          c.setArguments(new ShareController.Args(item, linkPreview.displayUrl, linkPreview.displayUrl).setAfter(this::forceClose));
        } else {
          c.setArguments(new ShareController.Args(message).setAfter(this::forceClose));
        }
        org.thunderdog.challegram.Tgx101Diag.mark("viewer bar: share over the viewer");
        c.show(true);
        break;
      }
      case Tgx101ViewerBar.ACTION_SAVE:
        onMoreItemPressed(R.id.btn_saveToGallery);
        break;
      case Tgx101ViewerBar.ACTION_EDIT:
        openForceEditMode();
        break;
      case Tgx101ViewerBar.ACTION_DELETE:
        if (message != null) tdlib.ui().showDeleteOptions(this, message);
        break;
      case Tgx101ViewerBar.ACTION_REPLY: {
        if (message == null) break;
        ViewController<?> c = context.navigation().getCurrentStackItem();
        TdApi.MessageProperties props = tdlib.getMessagePropertiesSync(message);
        forceAnimationType = ANIMATION_TYPE_FADE;
        close();
        if (c instanceof MessagesController && ((MessagesController) c).compareChat(item.getSourceChatId(), topicId)) {
          MessagesController chat = (MessagesController) c;
          UI.post(() -> chat.showReply(new tgx.td.data.MessageWithProperties(message, props), null, 0, null, true, true), 220);
        } else {
          tdlib.ui().openMessage(this, item.getSourceChatId(), new MessageId(item.getSourceChatId(), item.getSourceMessageId()), null);
        }
        break;
      }
    }
  }

  private boolean canViewMasks () {
    return false;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (Config.MASKS_TEXTS_AVAILABLE) {
      HeaderButton masksButton = header.genButton(R.id.menu_btn_masks, R.drawable.deproko_baseline_masks_24, ColorId.white, null, Screen.dp(49f), header);
      masksButton.setBackgroundResource(R.drawable.bg_btn_header_light);
      masksButton.setVisibility(canViewMasks() ? View.VISIBLE : View.GONE);
      menu.addView(masksButton);
    }

    HeaderButton pipButton = header.genButton(R.id.menu_btn_pictureInPicture, R.drawable.deproko_baseline_outinline_24, ColorId.white, null, Screen.dp(49f), header);
    pipButton.setBackgroundResource(R.drawable.bg_btn_header_light);
    pipButton.setVisibility(canGoPip() ? View.VISIBLE : View.GONE);
    menu.addView(pipButton);

    // TGx101 (user 2026-10-27 «качество видео — третья иконка вверху справа»): «HD» — the stream's quality
    HeaderButton qualityButton = header.genButton(R.id.menu_btn_tgx101Quality, R.drawable.tgx101_hd_24, ColorId.white, null, Screen.dp(49f), header);
    qualityButton.setBackgroundResource(R.drawable.bg_btn_header_light);
    qualityButton.setVisibility(tgx101CanChooseQuality() ? View.VISIBLE : View.GONE);
    menu.addView(qualityButton);

    HeaderButton shareButton = header.addForwardButton(menu, null, ColorId.white);
    shareButton.setBackgroundResource(R.drawable.bg_btn_header_light);
    shareButton.setVisibility(canShare() ? View.VISIBLE : View.GONE);

    HeaderButton editButton = header.addEditButton(menu, null, ColorId.white);
    editButton.setImageResource(R.drawable.baseline_brush_24);
    editButton.setBackgroundResource(R.drawable.bg_btn_header_light);
    // (user 2026-11-29 «убери кнопку редактора у нас вверху в шапке»): with the iPhone-style bottom «edit» lives in «⋮»
    editButton.setVisibility(canEdit() && !tgx101UseBar() ? View.VISIBLE : View.GONE);

    HeaderButton moreButton = header.addMoreButton(menu, null, ColorId.white);
    // (user 2026-11-29 night «три точки вверху превью вернём вертикально»): the header's «⋮» stands again
    moreButton.setBackgroundResource(R.drawable.bg_btn_header_light);
  }

  private void openMoreMenu () {
    IntList ids = new IntList(4);
    StringList strings = new StringList(4);

    MediaItem item = stack.getCurrent();

    TdApi.Chat chat = tdlib.chat(item.getSourceChatId());
    TdApi.Message message = item.getMessage();

    // TGx101 (user 2026-11-20 «через три точки в плеере нужно добавить chromecast, как и меню видеоплеера»)
    org.thunderdog.challegram.player.Tgx101Cast.Source tgx101CastSource = mediaView != null && mode != MODE_SECRET ? mediaView.getBaseCell().tgx101CastSource() : null;
    if (tgx101CastSource != null && org.thunderdog.challegram.player.Tgx101Cast.isAvailable()) {
      ids.append(R.id.btn_tgx101Cast);
      strings.append(org.thunderdog.challegram.player.Tgx101Cast.menuTitle(tgx101CastSource));
      org.thunderdog.challegram.player.Tgx101Cast.prewarm();
    }

    if (message != null && tdlib.canEditMedia(message, tdlib.getMessagePropertiesSync(message), true)) {
      ids.append(R.id.btn_replace);
      strings.append(item.isVideo() ? R.string.ReplaceVideo : R.string.ReplaceImage);
    }

    if (item.isLoaded() && item.canBeSaved()) {
      if ((item.isVideo() && !item.isGifType()) || (getArgumentsStrict().forceOpenIn)) {
        ids.append(R.id.btn_open);
        strings.append(R.string.OpenInExternalApp);
      }
      ids.append(R.id.btn_saveToGallery);
      strings.append(R.string.SaveToGallery);
    }

    // TGx101 (user 2026-11-29, as the reference's «⋮»): the photo itself to the clipboard, and a web search for it
    if (tgx101PhotoFile(item) != null && mode != MODE_SECRET) {
      ids.append(R.id.btn_tgx101CopyPhoto);
      strings.append(R.string.Tgx101CopyPhoto);
      ids.append(R.id.btn_tgx101ImageSearch);
      strings.append(R.string.Tgx101ImageSearch);
    }

    // (user 2026-11-29 «поделиться в трёх точках дублирует кнопку слева снизу — удали»): with the iPhone-style bottom it is there
    if (mode != MODE_SECRET && mode != MODE_GALLERY && item.canBeSaved() && item.canBeShared() && tgx101Bar == null) {
      ids.append(R.id.btn_share);
      strings.append(R.string.Share);
    }

    if (item.isGifType() && item.canBeSaved()) {
      ids.append(R.id.btn_saveGif);
      strings.append(R.string.SaveGif);
    }

    if (!StringUtils.isEmpty(getArgumentsStrict().copyLink) || (chat != null && tdlib.canCopyPostLink(item.getMessage()))) {
      ids.append(R.id.btn_copyLink);
      strings.append(R.string.CopyLink);
    }

    if (item.getSourceChatId() != 0 && item.getSourceMessageId() != 0 && mode == MODE_MESSAGES) {
      ids.append(R.id.btn_showInChat);
      strings.append(R.string.ShowInChat);
    }

    if (getVideoDecoderCell() != null) {
      ids.append(R.id.btn_videoDecoder);
      strings.append(R.string.VideoDecoder);
    }

    if (item.canBeReported() && (item.getMessage() != null || stack.getCurrentIndex() == 0)) {
      ids.append(R.id.btn_messageReport);
      strings.append(R.string.Report);
    }

    boolean isSelfProfile = mode == MODE_PROFILE && tdlib.isSelfSender(item.getSourceSender());
    boolean canDelete = isSelfProfile;
    if (!canDelete && mode == MODE_CHAT_PROFILE) {
      canDelete = chat != null && tdlib.canChangeInfo(chat);
    }
    if (isSelfProfile && stack.getCurrentIndex() != 0) {
      ids.append(R.id.btn_setProfilePhoto);
      strings.append(R.string.SetAsCurrent);
    }
    if (canDelete) {
      ids.append(R.id.btn_deleteProfilePhoto);
      strings.append(R.string.Delete);
    }

    if (!ids.isEmpty()) {
      tgx101MenuIds = ids.get().clone();
      tgx101MenuTitles = strings.get().clone();
      showMore(ids.get(), strings.get(), 0, canRunFullscreen());
    }
  }

  private int[] tgx101MenuIds;
  private String[] tgx101MenuTitles;

  /** TGx101 (user 2026-11-29 video «найти в интернете мигает»: the menu closed, a narrow second one opened and «Другое
   *  приложение…» ran along as a ticker): the services take the menu's rows in place, «Back» returns them */
  public boolean tgx101MenuPage (int id, org.thunderdog.challegram.navigation.HeaderView header) {
    if (id == R.id.btn_tgx101ImageSearch) {
      // (user 2026-12-09 «А без удержания»): the choice with «Remember» in its own window, not a page of the menu
      if (true) return false;
      java.util.List<Integer> ids = new java.util.ArrayList<>();
      java.util.List<String> titles = new java.util.ArrayList<>();
      if (Tgx101ImageSearch.googlePackage(context) != null) { ids.add(R.id.btn_tgx101SearchGoogle); titles.add("Google Lens"); }
      if (Tgx101ImageSearch.has(context, Tgx101ImageSearch.BING)) { ids.add(R.id.btn_tgx101SearchBing); titles.add("Bing"); }
      ids.add(R.id.btn_tgx101SearchOther); titles.add(Lang.getString(R.string.Tgx101ImageSearchOther));
      ids.add(R.id.btn_tgx101ChatMoreBack); titles.add(Lang.getString(R.string.Tgx101MenuBack));
      int[] outIds = new int[ids.size()];
      for (int i = 0; i < outIds.length; i++) outIds[i] = ids.get(i);
      header.tgx101MorphMore(new Object[] {outIds, titles.toArray(new String[0]), new int[outIds.length]});
      return true;
    }
    if (id == R.id.btn_tgx101ChatMoreBack && tgx101MenuIds != null) {
      header.tgx101MorphMore(new Object[] {tgx101MenuIds, tgx101MenuTitles, new int[tgx101MenuIds.length]});
      return true;
    }
    return false;
  }

  /** the photo's file on the phone, loaded; null for a video, a GIF or a photo still loading */
  @Nullable
  private File tgx101PhotoFile (@Nullable MediaItem item) {
    if (item == null || item.isVideo() || item.isGifType() || !item.isLoaded() || !item.canBeSaved()) return null;
    org.thunderdog.challegram.loader.ImageFile image = item.getTargetImage();
    String path = image != null ? image.getFilePath() : null;
    if (StringUtils.isEmpty(path)) return null;
    File file = new File(path);
    return file.exists() ? file : null;
  }

  private void tgx101ShowSearchEngines () {
    File file = tgx101PhotoFile(stack.getCurrent());
    if (file == null) return;
    String remembered = org.thunderdog.challegram.ui.Tgx101OpenWith.rememberedChoice(org.thunderdog.challegram.ui.Tgx101OpenWith.KIND_IMAGE_SEARCH);
    if (remembered != null) {
      Tgx101ImageSearch.search(context, file, org.thunderdog.challegram.ui.Tgx101OpenWith.OTHER.equals(remembered) ? null : remembered);
      return;
    }
    if (Tgx101ImageSearch.googlePackage(context) == null && !Tgx101ImageSearch.has(context, Tgx101ImageSearch.BING)) {
      Tgx101ImageSearch.search(context, file, null); // nothing to choose from: straight to the apps
      return;
    }
    org.thunderdog.challegram.ui.Tgx101OpenWith.pick(this, org.thunderdog.challegram.ui.Tgx101OpenWith.KIND_IMAGE_SEARCH, Lang.getString(R.string.Tgx101ImageSearch), false, pkg -> {
      if (pkg != null) Tgx101ImageSearch.search(context, file, org.thunderdog.challegram.ui.Tgx101OpenWith.OTHER.equals(pkg) ? null : pkg);
    });
    if (true) return;
    IntList ids = new IntList(3);
    StringList strings = new StringList(3);
    if (Tgx101ImageSearch.googlePackage(context) != null) {
      ids.append(R.id.btn_tgx101SearchGoogle);
      strings.append("Google Lens");
    }
    if (Tgx101ImageSearch.has(context, Tgx101ImageSearch.BING)) {
      ids.append(R.id.btn_tgx101SearchBing);
      strings.append("Bing");
    }
    ids.append(R.id.btn_tgx101SearchOther);
    strings.append(R.string.Tgx101ImageSearchOther);
    showMore(ids.get(), strings.get(), 0, canRunFullscreen());
  }

  private boolean tgx101CanChooseQuality () {
    MediaItem item = stack != null ? stack.getCurrent() : null;
    return item != null && item.isVideo() && (mode == MODE_MESSAGES || mode == MODE_SIMPLE) && item.tgx101Qualities().length > 1;
  }

  private void tgx101ChooseQuality () {
    MediaItem item = stack != null ? stack.getCurrent() : null;
    if (item == null) return;
    int[] qualities = item.tgx101Qualities();
    int current = Settings.instance().tgx101VideoQuality();
    boolean currentShown = false;
    for (int q : qualities) if (q == current) currentShown = true;
    int[] ids = new int[qualities.length + 1];
    String[] names = new String[qualities.length + 1];
    ids[0] = 1;
    names[0] = Lang.getString(R.string.Tgx101QualityAuto) + (current == 0 || !currentShown ? "  ✓" : "");
    for (int i = 0; i < qualities.length; i++) {
      ids[i + 1] = 1000 + qualities[i];
      names[i + 1] = qualities[i] + "p" + (qualities[i] == current ? "  ✓" : "");
    }
    showOptions(Lang.getString(R.string.Tgx101Quality), ids, names, null, null, (itemView, id) -> {
      int quality = id >= 1000 ? id - 1000 : 0;
      Settings.instance().setTgx101VideoQuality(quality);
      org.thunderdog.challegram.Tgx101Diag.mark("player: quality " + (quality == 0 ? "auto" : quality + "p"));
      mediaView.tgx101ApplyQuality();
      return true;
    });
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_tgx101Quality) {
      tgx101ChooseQuality();
    } else if (id == R.id.menu_btn_pictureInPicture) {
      enterPictureInPicture();
    } else if (id == R.id.menu_btn_forward) {
      // ...
    } else if (id == R.id.menu_btn_edit) {
      openForceEditMode();
    } else if (id == R.id.menu_btn_more) {
      openMoreMenu();
    } else if (id == R.id.menu_btn_masks) {
    }
  }
  
  private @Nullable MediaCellView getVideoDecoderCell () {
    MediaItem item = stack.getCurrent();
    MediaCellView cell = mediaView.findCellForItem(item);
    return item.isVideo() && !item.isGifType() && cell != null &&
      cell.getVideoDecoderName() != null && cell.getVideoDecoders().size() > 1 ? cell : null;
  }

  private static String getVideoDecoderTitle (VideoDecoderOption decoder) {
    return Lang.getString(decoder.getTitleRes(), decoder.name);
  }

  private void showVideoDecoders () {
    MediaCellView cell = getVideoDecoderCell();
    if (cell == null) {
      return;
    }
    List<VideoDecoderOption> decoders = cell.getVideoDecoders();
    String currentName = cell.getVideoDecoderName();
    int count = decoders.size();
    int[] ids = new int[count];
    String[] titles = new String[count];
    int[] colors = new int[count];
    int[] icons = new int[count];
    for (int i = 0; i < count; i++) {
      VideoDecoderOption decoder = decoders.get(i);
      boolean isCurrent = decoder.name.equals(currentName);
      ids[i] = R.id.btn_videoDecoder;
      titles[i] = getVideoDecoderTitle(decoder);
      colors[i] = isCurrent ? OptionColor.BLUE : OptionColor.NORMAL;
      icons[i] = isCurrent ? R.drawable.baseline_check_24 : R.drawable.baseline_swap_horiz_24;
    }
    showOptions(null, ids, titles, colors, icons, new OptionDelegate() {
      @Override
      public Object getTagForItem (int position) {
        return decoders.get(position);
      }

      @Override
      public boolean onOptionItemPressed (View optionItemView, int id) {
        VideoDecoderOption decoder = (VideoDecoderOption) optionItemView.getTag();
        if (getVideoDecoderCell() == cell && !decoder.name.equals(cell.getVideoDecoderName())) {
          cell.chooseVideoDecoder(decoder);
        }
        return true;
      }
    }, getForcedTheme());
  }

  private ThemeDelegate getForcedTheme () { // TODO actually move this to ViewController?
    return ThemeSet.getBuiltinTheme(ThemeId.NIGHT_BLACK);
  }

  @Override
  public boolean shouldDisallowScreenshots () {
    MediaItem item = stack.getCurrent();
    return mode == MODE_SECRET || !item.canBeSaved() || ChatId.isSecret(item.getSourceChatId()) ||
      super.shouldDisallowScreenshots();
  }

  @Override
  public void onMoreItemPressed (int id) {
    MediaItem item = stack.getCurrent();
    if (id == R.id.btn_tgx101Cast) {
      org.thunderdog.challegram.player.Tgx101Cast.Source source = mediaView != null ? mediaView.getBaseCell().tgx101CastSource() : null;
      if (source != null) {
        org.thunderdog.challegram.player.Tgx101Cast.onMenuItem(this, source);
      }
    } else if (id == R.id.btn_saveToGallery) {
      TdApi.File file = item.getTargetFile();
      tdlib.files().isFileLoadedAndExists(file, isLoadedAndExists -> {
        if (isLoadedAndExists) {
          runOnUiThreadOptional(() -> {
            U.copyToGallery(context, file.local.path, item.isAnimatedAvatar() || item.isGifType() ? U.TYPE_GIF : item.isVideo() ? U.TYPE_VIDEO : U.TYPE_PHOTO);
          });
        }
      });
    } else if (id == R.id.btn_videoDecoder) {
      showVideoDecoders();
    } else if (id == R.id.btn_saveGif) {
      TdApi.File file = item.getTargetFile();
      if (file != null) {
        tdlib.ui().saveGif(file.id);
      }
    } else if (id == R.id.btn_messageReport) {
      TdApi.Message message = item.getMessage();
      if (message != null) {
        TdlibUi.reportChat(this, item.getSourceChatId(), new TdApi.Message[] {message}, getForcedTheme(), null, true);
      } else {
        final long chatId = Td.getSenderId(item.getSourceSender());
        final RunnableData<TdApi.PhotoSize> act = (photoSize) -> {
          if (photoSize != null) {
            tdlib.ui().post(() ->
              TdlibUi.reportChatPhoto(this, chatId, photoSize.photo.id, null, getForcedTheme())
            );
          }
        };
        switch (ChatId.getType(chatId)) {
          case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
            tdlib.cache().basicGroupFull(ChatId.toBasicGroupId(chatId), groupFull -> {
              if (groupFull != null && groupFull.photo != null) {
                act.runWithData(Td.findBiggest(groupFull.photo.sizes));
              }
            });
            break;
          }
          case TdApi.ChatTypePrivate.CONSTRUCTOR:
          case TdApi.ChatTypeSecret.CONSTRUCTOR: {
            final long userId = tdlib.chatUserId(chatId);
            tdlib.cache().userFull(userId, userFull -> {
              if (userFull != null && userFull.photo != null) {
                act.runWithData(Td.findBiggest(userFull.photo.sizes));
              }
            });
            break;
          }
          case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
            tdlib.cache().supergroupFull(ChatId.toSupergroupId(chatId), supergroupFull -> {
              if (supergroupFull != null && supergroupFull.photo != null) {
                act.runWithData(Td.findBiggest(supergroupFull.photo.sizes));
              }
            });
            break;
          }
        }
      }
    } else if (id == R.id.btn_copyLink) {
      if (!StringUtils.isEmpty(getArgumentsStrict().copyLink)) {
        UI.copyText(getArgumentsStrict().copyLink, R.string.CopiedLink);
      } else if (item.getSourceChatId() != 0) {
        if (tdlib.canCopyPostLink(item.getMessage())) {
          tdlib.getMessageLink(item.getMessage(), false, Td.messageThreadId(topicId) != 0, link -> UI.copyText(link.url, link.isPublic ? R.string.CopiedLink : R.string.CopiedLinkPrivate));
        }
      }
    } else if (id == R.id.btn_tgx101CopyPhoto) {
      File file = tgx101PhotoFile(item);
      if (file != null) Tgx101ImageSearch.copy(context, file);
    } else if (id == R.id.btn_tgx101ImageSearch) {
      tgx101ShowSearchEngines();
    } else if (id == R.id.btn_tgx101SearchGoogle || id == R.id.btn_tgx101SearchBing || id == R.id.btn_tgx101SearchOther) {
      File file = tgx101PhotoFile(item);
      if (file != null) {
        Tgx101ImageSearch.search(context, file, id == R.id.btn_tgx101SearchGoogle ? Tgx101ImageSearch.googlePackage(context) : id == R.id.btn_tgx101SearchBing ? Tgx101ImageSearch.BING : null);
      }
    } else if (id == R.id.btn_open) {
      if (item.getSourceVideo() != null) {
        TdApi.Video video = item.getSourceVideo();
        U.openFile(this, video);
      } else if (item.getSourceDocument() != null) {
        TdApi.Document document = item.getSourceDocument();
        U.openFile(this, document.fileName, new File(document.document.local.path), document.mimeType, 0);
      }
    } else if (id == R.id.btn_replace) {
      if (mediaPickerManager == null) {
        mediaPickerManager = new MediaToReplacePickerManager(this);
      }

      stopFullScreenTemporarily(true);
      mediaPickerManager.openMediaView(file -> Media.instance().post(() -> {
        if (!file.imageGalleryFile.hasCaption()) {
          file.imageGalleryFile.setCaption(item.getCaption());
        }
        TdApi.InputMessageContent content = TD.toContent(tdlib, file.imageGalleryFile, false, false, item.showCaptionAboveMedia(), item.hasSpoiler(), ChatId.isSecret(item.getSourceChatId()));
        UI.post(() -> {
          tdlib.editMessageMedia(item.getSourceChatId(), item.getSourceMessageId(), content, new MediaToReplacePickerManager.LocalPickedFile(file.imageGalleryFile, null));
          forceClose();

          ViewController<?> c = context.navigation().getCurrentStackItem();
          if (c instanceof MessagesController) {
            ((MessagesController) c).highlightMessage(new MessageId(item.getSourceChatId(), item.getSourceMessageId()));
          }
        });
      }), item.getSourceChatId(), () -> stopFullScreenTemporarily(false), true, null, (1 << RightId.SEND_PHOTOS) | (1 << RightId.SEND_VIDEOS), false);
    } else if (id == R.id.btn_share) {
      ShareController c;
      if (item.getMessage() != null) {
        c = new ShareController(context, tdlib);
        if (Td.isText(item.getMessage().content)) {
          TdApi.LinkPreview linkPreview = ((TdApi.MessageText) item.getMessage().content).linkPreview;
          c.setArguments(new ShareController.Args(item, linkPreview.displayUrl, linkPreview.displayUrl));
        } else {
          c.setArguments(new ShareController.Args(item.getMessage()));
        }
      } else if (item.getShareFile() != null) {
        c = new ShareController(context, tdlib);
        CharSequence caption = null, exportCaption = null;
        switch (mode) {
          case MODE_PROFILE: {
            long userId = Td.getSenderUserId(stack.getCurrent().getSourceSender());
            String userName = tdlib.cache().userName(userId);
            if (!StringUtils.isEmpty(userName)) {
              exportCaption = Lang.getString(R.string.ShareTextProfile, userName);
            }
            String username = tdlib.cache().userUsername(userId);
            if (!StringUtils.isEmpty(username)) {
              exportCaption = Lang.getString(R.string.format_ShareTextSignature, exportCaption, tdlib.tMeUrl(username));
            }
            break;
          }
          case MODE_CHAT_PROFILE: {
            long chatId = stack.getCurrent().getSourceChatId();
            String chatTitle = tdlib.chatTitle(chatId);
            if (!StringUtils.isEmpty(chatTitle)) {
              if (tdlib.isChannel(chatId)) {
                exportCaption = Lang.getString(R.string.ShareTextChannel, chatTitle);
              } else {
                exportCaption = Lang.getString(R.string.ShareTextChat, chatTitle);
              }
              String username = tdlib.chatUsername(chatId);
              if (!StringUtils.isEmpty(username)) {
                exportCaption = Lang.getString(R.string.format_ShareTextSignature, exportCaption, tdlib.tMeUrl(username));
              }
            }
            break;
          }
          case MODE_SIMPLE: {
            caption = exportCaption = Td.isEmpty(item.getCaption()) ? null : TD.toCharSequence(item.getCaption());
            break;
          }
        }
        c.setArguments(new ShareController.Args(item, caption, exportCaption));
      } else {
        return;
      }

      c.show();

      forceAnimationType = ANIMATION_TYPE_FADE;
      close();
    } else if (id == R.id.btn_showInChat) {
      forceAnimationType = ANIMATION_TYPE_FADE;

      ViewController<?> c = context.navigation().getCurrentStackItem();
      if (c instanceof MessagesController && ((MessagesController) c).compareChat(item.getSourceChatId(), topicId)) {
        ((MessagesController) c).highlightMessage(new MessageId(item.getSourceChatId(), item.getSourceMessageId()));
      } else {
        tdlib.ui().openMessage(this, item.getSourceChatId(), new MessageId(item.getSourceChatId(), item.getSourceMessageId()), null);
      }

      close();
    } else if (id == R.id.btn_setProfilePhoto) {
      final long photoId = item.getPhotoId();
      tdlib.send(new TdApi.SetProfilePhoto(new TdApi.InputChatPhotoPrevious(photoId), false), tdlib.typedOkHandler());
      close();
    } else if (id == R.id.btn_deleteProfilePhoto) {
      if (mode == MODE_PROFILE) {
        tdlib.send(new TdApi.DeleteProfilePhoto(item.getPhotoId()), tdlib.typedOkHandler());
      } else if (mode == MODE_CHAT_PROFILE) {
        tdlib.send(new TdApi.SetChatPhoto(item.getSourceChatId(), null), tdlib.typedOkHandler());
      }
      forceAnimationType = ANIMATION_TYPE_FADE;
      close();
    }
  }

  private MediaToReplacePickerManager mediaPickerManager;

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  private int measureButtonsPadding () {
    int width = Screen.dp(49f);
    if (canShare()) {
      width += Screen.dp(49f);
    }
    if (canEdit()) {
      width += Screen.dp(49f);
    }
    if (canGoPip()) {
      width += Screen.dp(49f);
    }
    if (tgx101CanChooseQuality()) {
      width += Screen.dp(49f); // the title gets shorter for «HD»
    }
    if (canViewMasks()) {
      width += Screen.dp(49f);
    }
    return width;
  }

  private void updateHeaderButtons () {
    if (headerView != null) {
      headerView.updateButton(R.id.menu_photo, R.id.menu_btn_masks, canViewMasks() ? View.VISIBLE : View.GONE, 0);
      headerView.updateButton(R.id.menu_photo, R.id.menu_btn_pictureInPicture, canGoPip() ? View.VISIBLE : View.GONE, 0);
      headerView.updateButton(R.id.menu_photo, R.id.menu_btn_tgx101Quality, tgx101CanChooseQuality() ? View.VISIBLE : View.GONE, 0);
      headerView.updateButton(R.id.menu_photo, R.id.menu_btn_forward, canShare() ? View.VISIBLE : View.GONE, 0);
      headerView.updateButton(R.id.menu_photo, R.id.menu_btn_edit, canEdit() && !tgx101UseBar() ? View.VISIBLE : View.GONE, 0);
      updateTitleMargins();
    }
  }

  private void updateTitleMargins () {
    if (headerCell != null) {
      int rightMargin = measureButtonsPadding();
      int leftMargin = Screen.dp(68f);
      if (Views.setMargins((FrameLayout.LayoutParams) headerCell.getLayoutParams(), Lang.rtl() ? rightMargin : leftMargin, headerView.getEffectiveTopOffset(), Lang.rtl() ? leftMargin : rightMargin, 0)) {
        Views.updateLayoutParams(headerCell);
      }
    }
  }

  public boolean tgx101HeaderShown () {
    return headerVisible == null || headerVisible.getValue();
  }

  private boolean toggleHeaderVisibility () {
    if (headerView != null && needHeader()) {
      // (user 2026-11-27 «меня волнует появление — делай как у эталона», frame by frame: there the header and the status bar
      // come in together over ~120 ms, near even steps; here the header was in by ~70 ms and the status bar's icons only
      // then began) coming back it takes as long as the status bar's own fade, on a soft curve; going away as before
      // (user 2026-11-28 «в 4-й раз — уход шапки с пролагами, текст снизу исчезает рывком»; recording: going away the
      // header and the caption lost a third of their light in the first frame — 150 ms decelerating — while the status bar
      // faded over ~14 frames) going away now as coming back: 240 ms, the same soft curve, header and caption together
      headerVisible.setDuration(org.thunderdog.challegram.widget.PopupLayout.tgx101RealDuration(context(), 200L)); // 0.2 s at 0.5× animations too
      headerVisible.setInterpolator(TGX101_HEADER_SHOW_CURVE);
      boolean isVisible = headerVisible.toggleValue(true);
      if (isVisible) {
        context().removeHideNavigationView(this);
      } else {
        context().addHideNavigationView(this);
      }
      // (user 2026-12-07 15:04 «при просмотре видео не исчезает строка состояния»; log: a video opened upright and turned
      // sideways — the window never went fullscreen and the sideways look was left out here) — sideways too
      org.thunderdog.challegram.Tgx101Diag.mark("viewer: controls " + (isVisible ? "shown" : "hidden") + ", status bar with them" + (tgx101LandscapeWindow() ? " (landscape)" : ""));
      if (TGX101_KEEP_STATUS_BAR && mode != MODE_SECRET && Config.CUTOUT_ENABLED && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        // (user 2026-11-27 «строка состояния должна оставаться только во время превью; когда превью нет — и строки нет»):
        // the status bar is there with the header and the caption, and goes with them on a tap — whole, not dimmed
        tgx101SetStatusBarShown(isVisible);
      }
      return true;
    }
    return false;
  }

  private static final int ANIMATOR_HEADER = 7;
  private final BoolAnimator headerVisible = new BoolAnimator(ANIMATOR_HEADER, this, AnimatorUtils.DECELERATE_INTERPOLATOR, BOTTOM_ANIMATION_DURATION, true);

  // TGx101 (user 2026-12-02 09:34 «прыгает текст», the video frame by frame: paging, the next photo came with the old caption and the
  // text was swapped in one frame at the page's middle): the caption fades out as the page goes to its middle — where the items
  // change places — and the next one's fades in over the rest of the swipe. Not when both have the same text (an album's caption)
  private float tgx101PageCaptionFade = 1f, tgx101PageBottomFade = 1f;
  // (user 2026-12-03 14:55 recording «как мигает текст… 10-й раз»): MediaView swaps the items only at the END of the page's
  // flight (applyPreview at ±1), not at its middle — the old caption faded out to the middle, came back to full over the second
  // half and was swapped for the new one in a single frame at the end, the player's row jumping in with it. Past the middle the
  // bottom (caption, player) now stands on the incoming item already; the swap at the end changes nothing there
  private @Nullable MediaItem tgx101PeekItem, tgx101CaptionShownFor;
  private boolean tgx101InMediaChange;

  /** the item the bottom shows: past the swipe's middle, the incoming one */
  private MediaItem tgx101BottomItem () {
    return tgx101PeekItem != null ? tgx101PeekItem : stack.getCurrent();
  }

  private void tgx101FadeCaptionWithPage (float factor) {
    tgx101PageSwiping = factor != 0f && factor != 1f && factor != -1f;
    if (tgx101InMediaChange) return; // the stack is being swapped under the old factor — the bottom is settled by onMediaChanged
    float fade = 1f, bottomFade = 1f;
    boolean kindsDiffer = false;
    MediaItem peek = null;
    if ((mode == MODE_MESSAGES || mode == MODE_SIMPLE) && factor != 0f && stack != null) {
      MediaItem current = stack.getCurrent();
      MediaItem other = factor > 0f ? (stack.hasNext() ? stack.getNext() : null) : (stack.hasPrevious() ? stack.getPrevious() : null);
      if (current != null && other != null) {
        if (Math.abs(factor) >= .5f) peek = other;
        float halfway = Math.abs(1f - 2f * Math.min(1f, Math.abs(factor)));
        // (user 2026-12-03 15:1x recording «как двигается плашка плеера»): video ↔ photo the player went in one frame at
        // the middle, the caption leapt 150 px down to its place and the buttons popped in — the whole bottom now fades out
        // to the middle, is rearranged there unseen and fades in as the other one
        kindsDiffer = tgx101Bar != null && current.isVideo() != other.isVideo();
        if (kindsDiffer) bottomFade = halfway;
        if (kindsDiffer || !tgx101SameCaption(current.getCaption(), other.getCaption())) fade = halfway;
      }
    }
    if (peek != tgx101PeekItem) {
      tgx101PeekItem = peek;
      updateVideoState(!kindsDiffer); // video ↔ photo: rearranged at once, the bottom being faded out there
      // (user 2026-12-05 recording 09:53): the album's strip went away only once the page stood, and the player, shown by then,
      // dropped 48 dp — it now goes here too, unseen (it comes when the page stands: its items are filled from the current one)
      if (mode == MODE_MESSAGES && thumbsAnimator != null) {
        if (peek != null && thumbsAnimator.getValue() && !needThumbPreviews()) setNeedThumbs(false);
        else if (peek == null) checkNeedThumbs(); // the swipe went back: the current item's strip as it was
      }
      updateCaption(false); // at the middle it is faded out to nothing — the text is changed unseen
    }
    if (tgx101PageBottomFade != bottomFade) {
      tgx101PageBottomFade = bottomFade;
      updateSliderAlpha();
      tgx101UpdateBar();
      updateThumbsAlpha();
    }
    if (tgx101PageCaptionFade != fade) {
      tgx101PageCaptionFade = fade;
      updateCaptionAlpha();
    }
  }

  private static boolean tgx101SameCaption (TdApi.FormattedText a, TdApi.FormattedText b) {
    String ta = a != null && a.text != null ? a.text : "", tb = b != null && b.text != null ? b.text : "";
    return ta.equals(tb);
  }

  private void updateCaptionAlpha () {
    if (captionWrapView != null) {
      float alpha = captionFactor * headerVisible.getFloatValue() * (1f - pipFactor) * tgx101PageCaptionFade * (tgx101Bar != null && !inForceEditMode() ? tgx101BottomReveal : 1f);
      captionWrapView.setAlpha(alpha);
      if (tgx101Scrim != null) tgx101Scrim.setAlpha(alpha);
    }
  }

  private void updateBottomWrapMargin () {
    int newMargin = getBottomWrapMargin();
    Views.setBottomMargin(bottomWrap, newMargin);
  }

  private void updateBottomSpaceAlpha () {
    if (bottomSpace != null) {
      float alpha;
      if (mode == MODE_GALLERY) {
        alpha = editWrap != null ? editWrap.getAlpha() : 0f;
      } else if (tgx101Bar != null) {
        alpha = 0f; // the one shade runs down to the screen's edge
      } else {
        float captionWrapAlpha = Views.isValid(captionWrapView) ? captionWrapView.getAlpha() : 0f;
        float sliderAlpha = Views.isValid(videoSliderView) ? videoSliderView.getAlpha() * videoSliderView.getInnerAlpha() : 0f;
        float thumbsAlpha = Views.isValid(thumbsRecyclerView) ? thumbsRecyclerView.getAlpha() : 0f;
        alpha = Math.max(captionWrapAlpha, Math.max(thumbsAlpha, sliderAlpha));
      }
      bottomSpace.setAlpha(alpha);
    }
  }

  private void updateSliderAlpha () {
    if (videoSliderView != null) {
      float alpha = headerVisible.getFloatValue() * (1f - pipFactor) * (inCaption ? 0f : 1f) * tgx101PageBottomFade;
      videoSliderView.setAlpha(alpha);
    }
    tgx101UpdateCenterPlay();
  }

  private View tgx101CenterPlay;
  private boolean tgx101CenterRevealed;
  private float tgx101CenterLoggedHeader = -1f;

  // (user's video 2026-11-09 00:05): opening a video showed ▶ for ~90 ms before the player said «playing» and it turned ⏸
  private static final long TGX101_ASSUME_PLAYING_MS = 800;
  private MediaItem tgx101SeenItem, tgx101StateItem;
  private long tgx101SeenAt;

  private boolean tgx101ShowsPause () {
    if (isPlayingVideo) return true;
    MediaItem item = stack != null ? stack.getCurrent() : null;
    return item != null && item == tgx101SeenItem && item != tgx101StateItem && android.os.SystemClock.uptimeMillis() - tgx101SeenAt < TGX101_ASSUME_PLAYING_MS;
  }

  private void tgx101UpdateCenterPlay () {
    if (tgx101CenterPlay == null) return;
    MediaItem item = stack != null ? stack.getCurrent() : null;
    boolean video = mode == MODE_MESSAGES && item != null && item.isVideo() && !item.isGifType() && videoSliderView != null && !tgx101Locked();
    // fades with the header while the viewer opens / closes or is dragged away — it was left floating in the middle
    // after a close (user 2026-11-01 «фантомная кнопка плей при сворачивании»)
    float alpha = video ? MathUtils.clamp(headerVisible.getFloatValue() * (1f - pipFactor) * tgx101HeaderRevealAlpha * tgx101HeaderDragAlpha) * (inCaption ? 0f : 1f) : 0f;
    float hv = headerVisible.getFloatValue();
    // TGx101 (user 2026-11-21, as the reference: «при первом открытии видео кнопки плэй быть не должно»): a video opens and
    // plays with no ▶ in the middle — the first tap hides the caption and the bar, the next one brings them back with the
    // button. A paused or finished video shows it as before
    if (item != tgx101SeenItem) tgx101CenterRevealed = false;
    if (hv == 0f) tgx101CenterRevealed = true;
    if (!tgx101CenterRevealed && tgx101ShowsPause()) alpha = 0f;
    if (tgx101SysPip) alpha = 0f; // the system's small window shows the video alone
    boolean shown = alpha > 0f;
    if ((hv == 1f || hv == 0f) && hv != tgx101CenterLoggedHeader) {
      tgx101CenterLoggedHeader = hv;
      org.thunderdog.challegram.Tgx101Diag.mark("player: centre button check — header " + hv + ", mode " + mode + ", item " + (item == null ? "none" : (item.isVideo() ? "video" : "not video") + (item.isGifType() ? " gif" : "")) + ", slider " + (videoSliderView != null) + ", locked " + tgx101Locked() + ", pip " + pipFactor + ", caption " + inCaption + " → alpha " + alpha);
    }
    if (shown != (tgx101CenterPlay.getVisibility() == View.VISIBLE)) {
      org.thunderdog.challegram.Tgx101Diag.mark("player: centre button " + (shown ? "shown" : "hidden") + " (mode " + mode + ", video " + (item != null && item.isVideo()) + ", slider " + (videoSliderView != null) + ", header " + headerVisible.getFloatValue() + ", size " + tgx101CenterPlay.getWidth() + ", parent " + (tgx101CenterPlay.getParent() != null) + ")");
    }
    if (item != tgx101SeenItem) { // a video just opened: it starts by itself — ⏸ until the player tells (or 0.8 s)
      tgx101SeenItem = item;
      tgx101SeenAt = android.os.SystemClock.uptimeMillis();
      tgx101CenterPlay.postInvalidateDelayed(TGX101_ASSUME_PLAYING_MS + 20);
    }
    tgx101CenterPlay.setAlpha(alpha);
    tgx101CenterPlay.setVisibility(shown ? View.VISIBLE : View.GONE);
    if (shown) tgx101CenterPlay.bringToFront();
    tgx101CenterPlay.invalidate();
  }

  private float headerAlpha;

  private void setHeaderAlphaImpl (float alpha) {
    if (this.headerAlpha != alpha) {
      this.headerAlpha = alpha;
      updateThumbsAlpha();
      updateBottomSpaceAlpha();
    }
  }

  private void updateThumbsAlpha () {
    if (thumbsRecyclerView != null) {
      // (user 2026-12-03 15:1x recording, a mixed album): video ↔ photo the strip moves from the buttons' row to under the
      // player at the swipe's middle — it fades out and in with the rest of the bottom, so the move isn't seen
      thumbsRecyclerView.setAlpha(headerAlpha * headerVisible.getFloatValue() * (1f - pipFactor) * tgx101PageBottomFade);
      updateBottomSpaceAlpha();
    }
  }

  // TGx101 (user 2026-10-12 «желе верхнего текста и кнопок при сворачивании»): the viewer's header used to stay whole
  // until the window was gone — over the chat's own header and sliding down as the status bar came back. It now fades
  // out in the first half of the shrink into the post (and in during the opening)
  private float tgx101HeaderRevealAlpha = 1f, tgx101HeaderDragAlpha = 1f;
  private float tgx101PaintShown, tgx101CropShown; // the editor's sections, for the top shade

  private void updateHeaderAlpha () {
    float alpha = MathUtils.clamp(headerVisible.getFloatValue() * (1f - pipFactor)) * tgx101HeaderRevealAlpha * tgx101HeaderDragAlpha;
    if (headerView != null) {
      headerView.setAlpha(alpha);
    }
    // (user 2026-12-04 screenshot «кнопки смотри вверху. стрелка и вернуть все»): the shade is raised 3 dp — over the editor's
    // own top buttons it lay as an 80 % dark veil and «↶» / «Clear all» showed at a fifth of their white; it goes in the editor
    if (tgx101TopScrim != null) tgx101TopScrim.setAlpha(alpha * (1f - Math.max(tgx101PaintShown, tgx101CropShown)));
    tgx101UpdateBar();
    tgx101UpdateCenterPlay();
    /*if (bottomPaddingView != null) {
      bottomPaddingView.setAlpha(alpha);
    }*/
  }

  // (user 2026-12-31 «сравни с эталоном, как появляется у них шапка… у нас текст просто появляется, исчезает»; the official app
  // filmed at 5× slower: while they fade, the header goes 24 dp up and everything at the bottom 24 dp down): the same here
  private static final float TGX101_BARS_SHIFT = 24f;
  private float tgx101HeaderY;

  private float tgx101BarsShift () {
    return Screen.dp(TGX101_BARS_SHIFT) * (1f - MathUtils.clamp(headerVisible.getFloatValue()));
  }

  private void tgx101SetHeaderY (float y) {
    tgx101HeaderY = y;
    headerView.setTranslationY(y - tgx101BarsShift());
  }

  private void setHeaderVisibilityFactor (float factor) {
    if (headerView != null) tgx101SetHeaderY(tgx101HeaderY);
    checkBottomWrapY();
    updateHeaderAlpha();
    updateCaptionAlpha();
    updateSliderAlpha();
    updateThumbsAlpha();
    updateBottomSpaceAlpha();
  }

  private void onMediaStackChanged (boolean itemCountChanged) {
    switch (mode) {
      case MODE_MESSAGES:
      case MODE_SIMPLE: {
        String currentIndex = Strings.buildCounter(stack.getEstimatedIndex() + 1);
        String totalIndex = Strings.buildCounter(stack.getEstimatedSize());
        if (getArgumentsStrict().noLoadMore && stack.getEstimatedSize() == 1) {
          TdApi.SponsoredMessage sponsoredMessage = stack.getCurrent().getSourceSponsoredMessage();
          if (sponsoredMessage != null) {
            headerCell.setTitle(sponsoredMessage.isRecommended ? R.string.MediaRecommendation : R.string.MediaAd);
          } else if (stack.getCurrent().isVideo()) {
            headerCell.setTitle(R.string.Video);
          } else if (stack.getCurrent().isGif()) {
            headerCell.setTitle(R.string.Gif);
          } else {
            headerCell.setTitle(R.string.Photo);
          }
        } else if (tgx101NameHeader()) {
          // TGx101 (user 2026-11-25, the reference recorded: «отображение названия и кол-ва файлов… у нас кол-во мигает каждый раз
          // при открытии»): the author's name on top, the date under it, «N из M» on its own small line under the header — and
          // only once the real total is known (it showed the loaded «31 из 33» for a frame, then «18 831 из 18 833»)
          String author = getAuthorText(stack.getCurrent());
          headerCell.setTitle(author != null ? author : Lang.getString(R.string.XofY, currentIndex, totalIndex));
          tgx101UpdateCounter(Lang.getString(R.string.XofY, currentIndex, totalIndex));
        } else {
          headerCell.setTitle(Lang.getString(R.string.XofY, currentIndex, totalIndex));
        }
        headerCell.setSubtitle(genSubtitle());
        break;
      }
      case MODE_PROFILE:
      case MODE_CHAT_PROFILE: {
        headerCell.setSubtitle(genSubtitle());
        break;
      }
    }
    if (!itemCountChanged) {
      checkNeedThumbs();
    }
  }

  /** the name-and-date header with the count under it: a chat's media opened from a message */
  private boolean tgx101NameHeader () {
    return mode == MODE_MESSAGES && getArgumentsStrict() != null && StringUtils.isEmpty(getArgumentsStrict().customSubtitle);
  }

  private android.widget.TextView tgx101Counter;
  private boolean tgx101CounterShown;
  private float tgx101CounterFade;
  private boolean tgx101CounterRetired;

  private void tgx101UpdateCounter (String text) {
    if (tgx101Counter == null) return;
    boolean known = (loadedInitialChunk || getArgumentsStrict().noLoadMore) && stack.getEstimatedSize() > 1;
    tgx101Counter.setText(text);
    if (known && !tgx101CounterShown) {
      tgx101CounterShown = true;
      android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofFloat(0f, 1f);
      fade.setDuration((long) (180 / Math.max(.1f, U.getAnimationScale(context()))));
      fade.addUpdateListener(a -> {
        tgx101CounterFade = (float) a.getAnimatedValue();
        if (tgx101Counter != null) tgx101Counter.invalidate();
      });
      fade.start();
    } else if (!known && tgx101CounterShown) {
      tgx101CounterShown = false;
      tgx101CounterFade = 0f;
    }
  }

  private String getXofY () {
    String currentIndex = Strings.buildCounter(stack.getEstimatedIndex() + 1);
    String totalIndex = Strings.buildCounter(stack.getEstimatedSize());
    return Lang.getString(R.string.XofY, currentIndex, totalIndex);
  }

  private void initHeaderStyle () {
    if (headerView != null) {
      if (revealAnimationType == ANIMATION_TYPE_REVEAL) {
        tgx101SetHeaderY(-tgx101HeaderHeight());
        if (mode == MODE_MESSAGES || mode == MODE_SIMPLE) {
          // TGx101 (user 2026-11-02 «полоса вверху»: a 4 dp strip of the 80 % dark header stood over the chat for ~0.3 s
          // before the opening began — moved up by its size, a status bar's offset short of its real height): unseen
          // until the reveal brings it in
          tgx101HeaderRevealAlpha = 0f;
          // (user 2026-12-03 recording 13:38:40): the caption came in whole a frame before the photo began to open — its
          // alpha took the caption factor set at once, not the opening's curve
          tgx101BottomReveal = 0f;
          updateHeaderAlpha();
        }
      } else {
        headerView.setAlpha(0f);
      }
      setHeaderAlphaImpl(0f);
    }
  }

  /** The header's own height when laid out — its size counts the status bar's offset as it was, which can be short of it */
  private int tgx101HeaderHeight () {
    return headerView != null ? Math.max(headerView.getSize(), headerView.getMeasuredHeight()) : 0;
  }

  private void setHeaderAlpha (float alpha) {
    setHeaderAlphaImpl(alpha);
    switch (revealAnimationType) {
      case ANIMATION_TYPE_REVEAL: {
        if (headerView != null) {
          // (user 2026-11-27): in place, as the reference — it only fades (see tgx101HeaderRevealAlpha)
          boolean inPlace = TGX101_KEEP_STATUS_BAR && !tgx101LandscapeWindow() && (mode == MODE_MESSAGES || mode == MODE_SIMPLE);
          tgx101SetHeaderY(inPlace ? 0f : -tgx101HeaderHeight() * Math.max(1f - alpha, getForceEditModeVisibility()));
        }
        break;
      }
      case ANIMATION_TYPE_FADE: {
        if (headerView != null) {
          headerView.setAlpha(Math.min(alpha, getForceEditModeVisibility()));
        }
        break;
      }
    }
  }

  private String getAuthorText (MediaItem item) {
    if (item.getSourceSender() != null) {
      return tdlib.senderName(item.getSourceSender());
    } else if (item.getSourceChatId() != 0) {
      TdApi.Chat chat = tdlib.chat(item.getSourceChatId());
      if (chat != null) {
        return tdlib.chatTitle(chat);
      }
    }
    return null;
  }

  @Override
  public void onTimeFormatChanged () {
    if (headerCell != null) {
      headerCell.setSubtitle(genSubtitle());
    }
  }

  private CharSequence genSubtitle () {
    String customSubtitle = getArgumentsStrict().customSubtitle;
    if (!StringUtils.isEmpty(customSubtitle)) {
      return customSubtitle;
    }
    MediaItem item = stack.getCurrent();
    String time = item.getSourceDate() != 0 ? Lang.getMessageTimestamp(item.getSourceDate(), TimeUnit.SECONDS) : null;
    switch (mode) {
      case MODE_MESSAGES: {
        TdApi.Message message = item.getMessage();
        if (message != null && Td.isText(message.content)) {
          TdApi.MessageText messageText = (TdApi.MessageText) message.content;
          if (messageText.linkPreview != null) {
            String author = messageText.linkPreview.author;
            if (!StringUtils.isEmpty(author)) {
              return author;
            }
            return messageText.linkPreview.displayUrl;
          }
        }
        String authorText = getAuthorText(item);
        if (authorText != null && tgx101NameHeader() && !(getArgumentsStrict().noLoadMore && stack.getEstimatedSize() == 1)) {
          return time != null ? time : ""; // the name is the title now
        }
        if (authorText != null) {
          SpannableStringBuilder b = new SpannableStringBuilder(authorText);
          b.setSpan(Lang.newBoldSpan(Text.needFakeBold(authorText)), 0, authorText.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
          if (time != null) {
            b.append(' ');
            b.append(time);
          }
          return b;
        } else {
          return time != null ? time : "";
        }
      }
      case MODE_SIMPLE: {
        return StringUtils.trim(getArgumentsStrict().caption);
      }
      case MODE_PROFILE:
      case MODE_CHAT_PROFILE: {
        if (time != null) {
          return stack.getEstimatedSize() != 1 ? Lang.getString(R.string.format_mediaIndexAndTime, getXofY(), time) : time;
        }
        int resId;
        if (getArgumentsStrict().avatarPickerMode != AvatarPickerMode.NONE) {
          resId = getResId(getArgumentsStrict().avatarPickerMode,
            R.string.ProfilePhoto,
            R.string.ProfilePhoto,
            R.string.GroupPhoto,
            R.string.ChannelPhoto,
            R.string.BotPhoto
          );
        } else if (mode == MODE_CHAT_PROFILE) {
          resId = (tdlib.isChannel(stack.getCurrent().getSourceChatId()) ? R.string.ChannelPhoto : R.string.GroupPhoto);
        } else {
          resId = R.string.ProfilePhoto;
        }
        String content = Lang.getString(resId);
        if (stack.getEstimatedSize() != 1) {
          return getXofY();
        } else {
          return content;
        }
      }
    }
    return "";
  }

  // Load more stuff

  private boolean loadedInitialChunk;
  private boolean isLoading;

  private static final int LOAD_THRESHOLD = 4;
  private static final int LOAD_COUNT = 40;
  private static final int LOAD_COUNT_PROFILE = 100;

  private void processRequestedEndReached () {
    // TODO load newer messages when possible
  }

  private void loadMoreIfNeeded () {
    loadMoreIfNeeded(false, false);
  }

  private TdApi.SearchMessagesFilter searchFilter () {
    return this.filter != null ? this.filter : mode == MODE_CHAT_PROFILE ? new TdApi.SearchMessagesFilterChatPhoto() : new TdApi.SearchMessagesFilterPhotoAndVideo();
  }

  private Client.ResultHandler foundChatMessagesHandler (long chatId, TdApi.MessageTopic topicId, long fromMessageId, int loadCount) {
    return result -> {
      switch (result.getConstructor()) {
        case TdApi.FoundChatMessages.CONSTRUCTOR: {
          TdApi.FoundChatMessages foundChatMessages = (TdApi.FoundChatMessages) result;
          final Runnable add = () -> runOnUiThreadOptional(() ->
            addItems(chatId, topicId, fromMessageId, loadCount, foundChatMessages)
          );
          if (getArgumentsStrict().tgx101Blocks) {
            org.thunderdog.challegram.data.Tgx101RichMessage.complete(tdlib, foundChatMessages.messages, add);
          } else {
            add.run();
          }
          break;
        }
        case TdApi.Error.CONSTRUCTOR: {
          UI.showError(result);
          break;
        }
      }
    };
  }

  private void loadMoreIfNeeded (boolean edgeReached, boolean isEnd) {
    if (isLoading || getArgumentsStrict().noLoadMore) {
      return;
    }
    switch (mode) {
      case MODE_MESSAGES: {
        long chatId = stack.getCurrent().getSourceChatId();
        if (chatId == 0 || getArgumentsStrict().areOnlyScheduled) {
          return;
        }
        if (!loadedInitialChunk || (reverseMode ? (edgeReached && isEnd) || stack.getCurrentIndex() >= stack.getCurrentSize() - LOAD_THRESHOLD : (edgeReached && !isEnd) || stack.getCurrentIndex() <= LOAD_THRESHOLD)) {
          isLoading = true;
          MediaItem item = reverseMode ? stack.lastAvalable() : stack.firstAvailable();
          long initialFromMessageId = item.getSourceMessageId();
          TdApi.SearchChatMessages searchFunction = new TdApi.SearchChatMessages(
            chatId, topicId, null, null,
            initialFromMessageId, 0,
            LOAD_COUNT, searchFilter()
          );
          tdlib.client().send(searchFunction, foundChatMessagesHandler(chatId, topicId, initialFromMessageId, LOAD_COUNT));
        }
        break;
      }
      case MODE_CHAT_PROFILE: {
        long chatId = stack.getCurrent().getSourceChatId();
        if (!loadedInitialChunk || (edgeReached && isEnd) || stack.getCurrentIndex() <= stack.getCurrentSize() - LOAD_THRESHOLD) {
          isLoading = true;
          MediaItem item = stack.lastAvalable();
          long initialFromMessageId = item.getSourceMessageId();
          TdApi.SearchChatMessages searchFunction = new TdApi.SearchChatMessages(
            chatId, topicId, null, null,
            initialFromMessageId, 0,
            LOAD_COUNT_PROFILE, searchFilter()
          );
          tdlib.client().send(searchFunction, foundChatMessagesHandler(chatId, topicId, initialFromMessageId, LOAD_COUNT_PROFILE));
        }
        break;
      }
      case MODE_PROFILE: {
        long userId = Td.getSenderUserId(stack.getCurrent().getSourceSender());
        if (!loadedInitialChunk || (edgeReached && isEnd) || stack.getCurrentIndex() <= stack.getCurrentSize() - LOAD_THRESHOLD) {
          isLoading = true;
          TdApi.GetUserProfilePhotos searchFunction = new TdApi.GetUserProfilePhotos(
            userId,
            loadedInitialChunk ? stack.getCurrentSize() : 0,
            LOAD_COUNT_PROFILE
          );
          tdlib.client().send(searchFunction, result -> {
            switch (result.getConstructor()) {
              case TdApi.ChatPhotos.CONSTRUCTOR: {
                runOnUiThreadOptional(() ->
                  addItems((TdApi.ChatPhotos) result)
                );
                break;
              }
              case TdApi.Error.CONSTRUCTOR: {
                UI.showError(result);
                break;
              }
            }
          });
        }
        break;
      }
    }
  }

  private void addItems (TdApi.ChatPhotos photos) {
    if (photos.photos.length == 0) {
      return;
    }

    int skipCount = 0;
    long sourceUserId = Td.getSenderUserId(stack.getCurrent().getSourceSender());

    if (!loadedInitialChunk) {
      loadedInitialChunk = true;
      // TGx101: opened on a photo further in the list (swiped to in the profile header) — the ones before it go in front
      int at = -1;
      for (int i = 0; i < photos.photos.length && stack.getCurrentSize() == 1; i++) {
        if (photos.photos[i].id == stack.get(0).getPhotoId()) {
          at = i;
          break;
        }
      }
      if (at > 0) {
        stack.setEstimatedSize(at, photos.totalCount - at - 1);
        stack.get(0).setChatPhoto(photos.photos[at]);
        ArrayList<MediaItem> before = new ArrayList<>(at);
        for (int i = 0; i < at; i++) {
          before.add(new MediaItem(context(), tdlib, sourceUserId, 0, photos.photos[i]));
        }
        stack.insertItems(before, true);
        addMoreThumbItems(before, true);
        skipCount = at + 1;
      } else {
        stack.setEstimatedSize(0, photos.totalCount - stack.getCurrentSize());
        if (photos.photos.length > 0 && photos.photos[0].id == stack.get(0).getPhotoId()) {
          stack.get(0).setChatPhoto(photos.photos[0]);
          skipCount = 1;
        }
      }
    }

    ArrayList<MediaItem> items = new ArrayList<>(photos.photos.length);
    for (TdApi.ChatPhoto photo : photos.photos) {
      if (skipCount > 0) {
        skipCount--;
        continue;
      }
      items.add(new MediaItem(context(), tdlib, sourceUserId, 0, photo));
    }

    if (!items.isEmpty()) {
      stack.insertItems(items, false);
      addMoreThumbItems(items, false);
    } else {
      headerCell.setSubtitle(genSubtitle());
    }
    isLoading = false;
  }

  private long subscribedToChatId;

  private void subscribeToChatId (long chatId) {
    if (this.subscribedToChatId != chatId) {
      if (this.subscribedToChatId != 0) {
        tdlib.listeners().unsubscribeFromMessageUpdates(this.subscribedToChatId, this);
      }
      this.subscribedToChatId = chatId;
      if (chatId != 0) {
        tdlib.listeners().subscribeToMessageUpdates(chatId, this);
      }
    }
  }

  private void addItems (long chatId, TdApi.MessageTopic topicId, long fromMessageId, int loadCount, TdApi.FoundChatMessages messages) {
    if (inForceEditMode()) {
      isLoading = false;
      return;
    }
    long messagesChatId = TD.getChatId(messages.messages);
    if (messagesChatId == 0) {
      messagesChatId = chatId;
    }
    List<TdApi.Message> list = new ArrayList<>(messages.messages.length);
    for (TdApi.Message message : messages.messages) {
      if (!Td.isSecret(message.content)) {
        list.add(message);
      }
    }
    int addedCount = addItemsImpl(list, messages.totalCount);
    if (messagesChatId != 0) {
      subscribeToChatId(messagesChatId);
    }
    if (messages.nextFromMessageId == 0 || (addedCount == 0 && messages.nextFromMessageId == fromMessageId)) {
      stack.onEndReached(reverseMode);
      getArgumentsStrict().noLoadMore = true;
    } else if (addedCount == 0) {
      TdApi.SearchChatMessages retryFunction = new TdApi.SearchChatMessages(
        chatId, topicId, null, null,
        messages.nextFromMessageId, 0,
        loadCount, searchFilter()
      );
      tdlib.client().send(retryFunction, foundChatMessagesHandler(chatId, topicId, messages.nextFromMessageId, loadCount));
      return;
    }
    isLoading = false;
  }

  private int addItemsImpl (List<TdApi.Message> messages, final int totalCount) {
    if (messages.isEmpty()) {
      processRequestedEndReached();
      return 0;
    }

    int skipCount = 0;
    if (!loadedInitialChunk) {
      loadedInitialChunk = true;

      switch (mode) {
        case MODE_MESSAGES: {
          if (reverseMode) {
            stack.setEstimatedSize(0, Math.max(0, totalCount - stack.getCurrentSize())); // a post made of blocks counts as one, but has many
          } else {
            stack.setEstimatedSize(Math.max(0, totalCount - stack.getCurrentSize()), 0);
          }
          break;
        }
        case MODE_CHAT_PROFILE:
        case MODE_PROFILE: {
          stack.setEstimatedSize(0, totalCount - stack.getCurrentSize());
          if (stack.firstAvailable().getSourceMessageId() == 0) {
            skipCount = 1;
            stack.firstAvailable().setSourceMessageId(messages.get(0).chatId, messages.get(0).id);
            stack.firstAvailable().setSourceDate(messages.get(0).date);
          }
          break;
        }
      }
    }

    ArrayList<MediaItem> items = new ArrayList<>(messages.size());
    for (TdApi.Message msg : messages) {
      if (skipCount != 0) {
        skipCount--;
        continue;
      }
      if (Td.isSecret(msg.content)) // skip self-destructing images
        continue;

      List<MediaItem> parsed;
      if (getArgumentsStrict().tgx101Blocks) {
        parsed = MediaItem.tgx101ValuesOf(context(), tdlib, msg, searchFilter());
      } else {
        MediaItem single = MediaItem.valueOf(context(), tdlib, msg);
        parsed = single != null ? java.util.Collections.singletonList(single) : java.util.Collections.emptyList();
      }
      for (MediaItem item : parsed) {
        if (reverseMode) {
          if (mode == MODE_MESSAGES) {
            items.add(item);
          } else {
            items.add(0, item);
          }
        } else {
          if (mode == MODE_MESSAGES) {
            items.add(0, item);
          } else {
            items.add(item);
          }
        }
      }
    }
    boolean onTop = mode == MODE_MESSAGES && !reverseMode;
    stack.insertItems(items, onTop);
    addMoreThumbItems(items, onTop);

    return items.size();
  }

  private void deleteMedia (int index, MediaItem deletedMedia) {
    mediaView.replaceMedia(deletedMedia, null);
    stack.deleteItemAt(index);
    if (thumbsAnimator != null && thumbsAnimator.getValue()) {
      if (!needThumbPreviews()) {
        checkNeedThumbs();
      } else {
        thumbsAdapter.items.deleteItem(index, deletedMedia);
        onFactorChanged(mediaView, slideFactor);
      }
    }
  }

  private void replaceMedia (int index, MediaItem oldMedia, MediaItem newMedia) {
    mediaView.replaceMedia(oldMedia, newMedia);
    stack.setItemAt(index, newMedia);
    if (thumbsAnimator != null && thumbsAnimator.getValue()) {
      thumbsAdapter.items.replaceItem(index, oldMedia, newMedia);
      onFactorChanged(mediaView, slideFactor);
    }
  }

  @Override
  public void onMessageContentChanged (long chatId, long messageId, TdApi.MessageContent newContent) {
    runOnUiThreadOptional(() -> {
      int index = stack.indexOfMessage(chatId, messageId);
      if (index != -1) {
        MediaItem oldItem = stack.get(index);
        TdApi.Message message = oldItem.getMessage();
        message.content = newContent;
        if (org.thunderdog.challegram.data.Tgx101RichMessage.isRichMessage(message)) return; // edited: what is open stays, the list shows the rest
        MediaItem newItem = MediaItem.valueOf(context(), tdlib, message);
        if (newItem != null) {
          replaceMedia(index, oldItem, newItem);
          if (headerCell != null) {
            headerCell.setSubtitle(genSubtitle());
          }
        } else if (stack.getCurrentIndex() == index) {
          // if (message.selfDestructType == null || message.selfDestructType.getConstructor() != TdApi.MessageSelfDestructTypeImmediately.CONSTRUCTOR) {
            forceClose();
          // }
        } else {
          deleteMedia(index, oldItem);
        }
      }
    });
  }

  @Override
  public void onMessagesDeleted (long chatId, long[] messageIds) {
    runOnUiThreadOptional(() -> {
      List<MediaItem> items = stack.getAll();
      final MediaItem current = stack.getCurrent();
      for (int index = items.size() - 1; index >= 0; index--) {
        MediaItem item = items.get(index);
        if (item.getSourceChatId() == chatId && item.getSourceMessageId() != 0 && ArrayUtils.indexOf(messageIds, item.getSourceMessageId()) != -1) {
          if (item == current) {
            forceClose();
          } else if (current == null || current.getSourceMessageId() != item.getSourceMessageId()) { // the rest of the post being closed stays

            deleteMedia(index, item);
          }
        }
      }
    });
  }

  // TGx101 (user 2026-12-06, a review: «видео продолжит играть в маленьком окне поверх других приложений после
  // сворачивания»): Android's own small window — see ui/Tgx101SystemPip

  private boolean tgx101SysPip, tgx101SysPipFromMini;
  private final java.util.ArrayList<View> tgx101SysPipHidden = new java.util.ArrayList<>();

  @Override
  public boolean tgx101SysPipWanted () {
    if (isDestroyed() || popupView == null || popupView.isWindowHidden() || mediaView == null || tgx101Locked()) return false;
    if (mode != MODE_MESSAGES && mode != MODE_SIMPLE) return false;
    MediaItem item = stack != null ? stack.getCurrent() : null;
    return isPlayingVideo && item != null && item.isVideo() && !item.isGifType();
  }

  @Override
  public int[] tgx101SysPipSize () {
    MediaItem item = stack != null ? stack.getCurrent() : null;
    if (item == null || item.getWidth() <= 0 || item.getHeight() <= 0) return null;
    return new int[] {item.getWidth(), item.getHeight()};
  }

  @Override
  public boolean tgx101SysPipPlaying () {
    return isPlayingVideo;
  }

  @Override
  public void tgx101SysPipPlayPause () {
    if (mediaView != null) mediaView.tgx101PlayPause();
  }

  @Override
  public boolean tgx101SysPipMuted () {
    return tgx101PipSilenced;
  }

  @Override
  public void tgx101SysPipToggleMute () {
    tgx101SetPipSilenced(!tgx101PipSilenced);
  }

  @Override
  public void tgx101SysPipChanged (boolean inPip) {
    if (tgx101SysPip == inPip || contentView == null) return;
    tgx101SysPip = inPip;
    if (inPip) {
      tgx101SysPipFromMini = inPictureInPicture;
      if (inPictureInPicture) {
        setInPictureInPicture(false); // the in-app window grows to the whole (now small) screen
      }
      // only the video: the header, the bar, the buttons go
      tgx101SysPipHidden.clear();
      for (int i = 0; i < contentView.getChildCount(); i++) {
        View child = contentView.getChildAt(i);
        if (child != mediaView && child.getVisibility() == View.VISIBLE) {
          child.setVisibility(View.INVISIBLE);
          tgx101SysPipHidden.add(child);
        }
      }
      org.thunderdog.challegram.Tgx101Diag.mark("pip: viewer shows the video alone (" + tgx101SysPipHidden.size() + " hidden" + (tgx101SysPipFromMini ? ", was the in-app window" : "") + ")");
    } else {
      for (View v : tgx101SysPipHidden) {
        if (v.getVisibility() == View.INVISIBLE) v.setVisibility(View.VISIBLE);
      }
      tgx101SysPipHidden.clear();
      tgx101UpdateCenterPlay();
      org.thunderdog.challegram.Tgx101Diag.mark("pip: viewer controls back" + (tgx101SysPipFromMini ? ", to the in-app window" : ""));
      if (tgx101SysPipFromMini) {
        tgx101SysPipFromMini = false;
        if (!isDestroyed() && mediaView.isStill()) setInPictureInPicture(true);
      }
    }
  }

  @Override
  public void tgx101SysPipClosed () {
    if (isPlayingVideo && mediaView != null) mediaView.tgx101PlayPause();
    if (mediaView != null) mediaView.onMediaActivityPause(); // as any trip to the background
  }

  private boolean tgx101SysPipSoundOnly;

  @Override
  public void tgx101SysPipSoundOnly () {
    tgx101SysPipSoundOnly = true;
    org.thunderdog.challegram.service.Tgx101VideoSoundService.start(context, tgx101SoundPlayer);
  }

  /** (user 2026-12-10 «как обычный плеер в шторке»): the shade player of the sound-only video */
  private final org.thunderdog.challegram.service.Tgx101VideoSoundService.Player tgx101SoundPlayer = new org.thunderdog.challegram.service.Tgx101VideoSoundService.Player() {
    @Override
    public boolean tgx101SoundPlaying () {
      return isPlayingVideo;
    }

    @Override
    public void tgx101SoundPlayPause () {
      if (mediaView != null && !isDestroyed()) mediaView.tgx101PlayPause();
    }

    @Override
    public void tgx101SoundStop () {
      if (isPlayingVideo && mediaView != null && !isDestroyed()) mediaView.tgx101PlayPause();
    }

    @Override
    public String tgx101SoundTitle () {
      MediaItem item = stack != null ? stack.getCurrent() : null;
      TdApi.Document doc = item != null ? item.getSourceDocument() : null;
      if (doc != null && doc.fileName != null && !doc.fileName.isEmpty()) return doc.fileName;
      TdApi.Message msg = item != null ? item.getMessage() : null;
      if (msg != null && msg.content instanceof TdApi.MessageVideo && ((TdApi.MessageVideo) msg.content).video.fileName != null) {
        String name = ((TdApi.MessageVideo) msg.content).video.fileName;
        if (!name.isEmpty()) return name;
      }
      return null;
    }
  };

  @Override
  public boolean tgx101SysPipKeepsSound () {
    return tgx101SysPipSoundOnly;
  }

  /** back in the app after the headphones */
  private void tgx101SoundOnlyOnReturn () {
    if (!tgx101SysPipSoundOnly) return;
    tgx101SysPipSoundOnly = false;
    org.thunderdog.challegram.service.Tgx101VideoSoundService.stop(context);
    // (user 2026-12-10 «окошко исчезает, но аудиодорожка продолжает работать, как будто оно просто свернуто»): back in
    // the app the viewer is as it was when the window went
  }

  @Override
  public void tgx101SysPipFailed () {
    if (mediaView != null) mediaView.onMediaActivityPause();
  }

  // Picture-in-picture stuff

  private void enterPictureInPicture () {
    if (mediaView.isStill()) {
      setInPictureInPicture(true);
    }
  }

  @Override
  public void hideSoftwareKeyboard () {
    super.hideSoftwareKeyboard();
    if (mode == MODE_GALLERY) {
      closeCaption();
    }
  }

  private void backFromPictureInPicture () {
    tgx101SetPipSilenced(false); // the full screen has no button of its own for it: the sound comes back
    ViewController<?> c = context.navigation().getCurrentStackItem();
    if (c != null) {
      c.hideSoftwareKeyboard();
    }
    if (mediaView.isStill()) {
      setInPictureInPicture(false);
    }
  }

  private float pipStartScale;

  private void closePictureInPicture () {
    pipStartScale = mediaView.getScaleX();
    forceAnimationType = ANIMATION_TYPE_PIP_CLOSE;
    popupView.hideWindow(true);
  }

  private void setPipDismissFactor (float x) {
    float origScale = (.6f + .4f * x);
    float scale = pipStartScale * origScale;
    mediaView.setScaleX(scale);
    mediaView.setScaleY(scale);
    mediaView.setAlpha(x);
    pipControlsWrap.setScaleX(origScale);
    pipControlsWrap.setScaleY(origScale);
    pipControlsWrap.setAlpha(x);
  }

  private boolean inPictureInPicture;
  private FactorAnimator pipAnimator;
  private float pipFactor;

  private static final int ANIMATOR_PIP = 8;

  private MediaItem pipItem;

  private float pipXFactor, pipYFactor;

  private void setInPictureInPicture (boolean in) {
    if (this.inPictureInPicture != in) {
      this.inPictureInPicture = in;

      /*if (in && pipFactor == 0f) {
        pipXFactor = 1f;
        pipYFactor = -1f;
      }*/

      mediaView.getBaseCell().getDetector().preparePositionReset();
      pipItem = stack.getCurrent();

      if (in) {
        // remember in onFactorChangeFinished
        context().pretendYouDontKnowThisWindow(popupView);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
          mediaView.invalidateOutline();
        }
      } else {
        setDifferentStuffVisible(true);
      }

      if (pipAnimator == null) {
        pipAnimator = new FactorAnimator(ANIMATOR_PIP, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 198, pipFactor);
      }

      pipAnimator.animateTo(in ? 1f : 0f);
    }
  }

  private boolean getPipSize (int[] out) {
    int viewWidth = mediaView.getMeasuredWidth();
    int viewHeight = mediaView.getMeasuredHeight();

    if (viewHeight == 0 || viewWidth == 0 || pipItem == null) {
      return false;
    }

    int mediaWidth = pipItem.getWidth();
    int mediaHeight = pipItem.getHeight();

    float viewRatio = Math.min((float) viewWidth / (float) mediaWidth, (float) viewHeight / (float) mediaHeight);
    mediaWidth *= viewRatio;
    mediaHeight *= viewRatio;

    out[0] = mediaWidth;
    out[1] = mediaHeight;

    return true;
  }

  private boolean isPlayingVideo;

  private void updatePipState (boolean isPlaying) {
    if (pipPlayPauseButton != null) {
      pipPlayPauseButton.setIsPlaying(isPlaying, pipFactor > 0f && pipPlayPauseButton.getAlpha() > 0f);
    }
  }

  private int pipWidth, pipHeight;
  private float pipX, pipY;

  private void updatePipLayout (int viewWidth, int viewHeight, boolean byLayout, boolean allowControlsHide) {
    /*int viewWidth = mediaView.getMeasuredWidth();
    int viewHeight = mediaView.getMeasuredHeight();*/

    if (viewHeight == 0 || viewWidth == 0 || pipItem == null) {
      return;
    }

    int mediaWidth = pipItem.getWidth();
    int mediaHeight = pipItem.getHeight();

    float viewRatio = Math.min((float) viewWidth / (float) mediaWidth, (float) viewHeight / (float) mediaHeight);
    mediaWidth *= viewRatio;
    mediaHeight *= viewRatio;

    // mediaView styles

    int pipSize = Screen.dp(tgx101PipSizeDp());
    float pipScale = Math.min((float) pipSize / (float) mediaWidth, (float) pipSize / (float) mediaHeight);

    // scale
    float scale = pipScale + (1f - pipScale) * (1f - pipFactor);
    mediaView.setScaleX(scale);
    mediaView.setScaleY(scale);
    /*pipControlsWrap.setScaleX(scale);
    pipControlsWrap.setScaleY(scale);*/

    // translate
    int currentWidth = (int) ((float) mediaWidth * pipScale);
    int currentHeight = (int) ((float) mediaHeight * pipScale);

    pipWidth = currentWidth;
    pipHeight = currentHeight;

    int offsetX = Screen.dp(10f) / 2;
    int offsetTopY = (HeaderView.getSize(true) + Screen.dp(11f)) / 2;
    int offsetBottomY = (Screen.dp(49f) + Screen.dp(11f)) - offsetTopY;

    int fullX = viewWidth / 2 - currentWidth / 2 - offsetX;
    int fullY = viewHeight / 2 - currentHeight / 2 - offsetTopY;

    float pipXFactor = this.pipXFactor < -1f ? -1f : this.pipXFactor > 1f ? 1f : this.pipXFactor;
    float x = ((offsetX * -pipXFactor) + (fullX * pipXFactor) + pipAddX) * pipFactor;
    float y = (((pipYFactor < 0f ? offsetTopY : offsetBottomY) * -pipYFactor) + (fullY * pipYFactor) + pipAddY) * pipFactor;

    if (Math.abs(this.pipXFactor) == 2f) {
      // (user 2026-11-27 «прячется за экран, как ютуб на iOS — остаётся тонкая прозрачная полоска»): 14 dp of it, was 24
      x = this.pipXFactor == -2f ? x - currentWidth - offsetX + Screen.dp(TGX101_PIP_PEEK) : x + currentWidth + offsetX - Screen.dp(TGX101_PIP_PEEK);
    }

    if (allowControlsHide) {
      float bound = currentWidth / 6;
      float leftX = calculatePipPosition(offsetX, fullX, pipFactor, -1f);
      float rightX = calculatePipPosition(offsetX, fullX, pipFactor, 1f);

      boolean hiddenLeft = x + currentWidth / 2 < leftX + bound;
      setPipHidden(pipFactor == 1f && (hiddenLeft || x + currentWidth / 2 > rightX + currentWidth - bound), hiddenLeft);
    }

    pipX = x;
    pipY = y;

    mediaView.setTranslationX(x);
    mediaView.setTranslationY(y);

    float addY = ((mediaHeight * scale) - currentHeight) / 2;

    pipControlsWrap.setTranslationX(viewWidth / 2 + x - currentWidth / 2);
    pipControlsWrap.setTranslationY(viewHeight / 2 + y - currentHeight / 2 + addY);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      boolean clip = pipFactor > 0f && !Config.DISABLE_VIEWER_ELEVATION;
      if (mediaView.getClipToOutline() != clip) mediaView.setClipToOutline(clip);
      mediaView.invalidateOutline();
      pipControlsWrap.invalidateOutline();
    }

    // inline controls check

    pipControlsWrap.setAlpha(pipFactor);
    int visibility = pipFactor == 0f ? View.GONE : View.VISIBLE;
    if (pipControlsWrap.getVisibility() != visibility) {
      pipControlsWrap.setVisibility(visibility);
    }

    FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) pipControlsWrap.getLayoutParams();
    // TGx101 (user 2026-12-06 22:11–22:14 vivo screenshots «после смены размера видео — тёмные полосы по всему периметру»):
    // set during a layout pass, the new size stayed in the params with no new layout — the controls' layer kept its old,
    // smaller size, and its shadow lay as a dark frame over the video. Now a layer of another size is always laid out again
    // (only a shown layer: a hidden one has no size, asking again would loop layouts)
    boolean sizeDiffers = pipControlsWrap.getVisibility() == View.VISIBLE && androidx.core.view.ViewCompat.isLaidOut(pipControlsWrap) && (pipControlsWrap.getWidth() != currentWidth || pipControlsWrap.getHeight() != currentHeight);
    if (params.width != currentWidth || params.height != currentHeight || sizeDiffers) {
      params.width = currentWidth;
      params.height = currentHeight;
      if (!byLayout) {
        pipControlsWrap.setLayoutParams(params);
      } else if (sizeDiffers) {
        pipControlsWrap.post(pipControlsWrap::requestLayout);
      }
    }
  }

  private void setPipFactor (float factor, float fraction) {
    if (this.pipFactor != factor) {
      if (Float.isNaN(factor))
        throw new IllegalArgumentException();

      this.pipFactor = factor;
      tgx101VideoRate.stir();

      updatePipLayout(mediaView.getMeasuredWidth(), mediaView.getMeasuredHeight(), false, false);

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
        mediaView.setTranslationZ(factor * (float) Screen.dp(1f));
      }

      pipItem.setComponentsAlpha(1f - factor);

      if (mediaView.getBaseCell().getDetector().setPositionFactor(fraction)) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
          mediaView.invalidateOutline();
        }
      }
      mediaView.setDisableTouch(factor != 0f);

      contentView.invalidate();
      updateHeaderAlpha();
      updateCaptionAlpha();
      updateSliderAlpha();
      updateThumbsAlpha();
      updateBottomSpaceAlpha();

      updatePhotoRevealFactor();
    }
  }

  private void setDifferentStuffVisible (boolean isVisible) {
    if (headerView != null) {
      headerView.setVisibility(isVisible ? View.VISIBLE : View.GONE);
    }
    if (bottomWrap != null) {
      bottomWrap.setVisibility(isVisible ? View.VISIBLE : View.GONE);
    }
  }

  private void applyPipMode () {
    if (pipFactor == 0f) {
      context().letsRememberAboutThisWindow(popupView);
      setFullScreen(true);
      setLowProfile(true);
      pipItem = null;
      MediaCellView cell = mediaView.findCellForItem(stack.getCurrent());
      if (cell != null) {
        cell.checkSoftwareVideo();
      }
    } else if (pipFactor == 1f) {
      setFullScreen(false);
      setLowProfile(false);
      setDifferentStuffVisible(false);
    }
  }

  // PiP touch stuff

  private boolean listenCatchPip;
  private boolean isPipUp;

  private void setPipUp (boolean isUp, float velocityX, float velocityY) {
    if (isPipUp != isUp) {
      this.isPipUp = isUp;
      if (isUp) {
        preparePipMovement();
      } else {
        normalizePipPosition(velocityX, velocityY, true);
      }
      animatePipUpFactor(isUp);
    }
  }

  private static final int ANIMATOR_PIP_UP = 9;
  private FactorAnimator pipUpAnimator;

  private void animatePipUpFactor (boolean isUp) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      if (pipUpAnimator == null) {
        pipUpAnimator = new FactorAnimator(ANIMATOR_PIP_UP, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
      }
      pipUpAnimator.animateTo(isUp ? 1f : 0f);
    }
  }

  private void setPipUpFactor (float factor) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
      mediaView.setTranslationZ(Screen.dp(1f) + (float) Screen.dp(2f) * factor);
    }
  }

  private boolean pipHidden;
  private FactorAnimator pipHideAnimator;
  private static final int ANIMATOR_PIP_HIDE = 12;

  private void setPipHidden (boolean isHidden, boolean isLeft) {
    if (this.pipHidden != isHidden) {
      this.pipHidden = isHidden;
      org.thunderdog.challegram.Tgx101Diag.mark("pip: " + (isHidden ? "hides at the " + (isLeft ? "left" : "right") + " edge" : "out of hiding") + " at " + tgx101PipWhere());
      if (pipHideAnimator == null) {
        pipHideAnimator = new FactorAnimator(ANIMATOR_PIP_HIDE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
      }
      if (isHidden) {
        pipOverlayView.setIsLeft(isLeft);
      }
      pipHideAnimator.animateTo(isHidden ? 1f : 0f);
    }
  }

  private float pipHideFactor;

  private void setPipHideFactor (float factor) {
    if (this.pipHideFactor != factor) {
      this.pipHideFactor = factor;
      updatePipControlsAlpha();
      pipOverlayView.setAlpha(factor);
      mediaView.setAlpha(1f - .45f * factor); // the strip left at the edge is see-through

    }
  }

  private float pipStartX;
  private float pipStartY;

  /** (user 2026-11-28 «прыгает и скачет», journal: «slide done … JUMPED» at every let-go) resetting the last slide ran its
   *  end once more — the window went back to the last let-go place for a frame and slid from there. The last slide is
   *  first pointed at where the window is now, so its reset moves nothing */
  private void tgx101DisarmPipSlide () {
    if (pipPositionAnimator == null) return;
    fromPipAddX = toPipAddX = pipAddX;
    fromPipAddY = toPipAddY = pipAddY;
    toPipXFactor = pipXFactor;
    toPipYFactor = pipYFactor;
    pipPositionAnimator.forceFactor(0f);
  }

  private void preparePipMovement () {
    tgx101DisarmPipSlide(); // a drag caught during a slide: from where it is
    pipStartX = pipAddX;
    pipStartY = pipAddY;
    tgx101PipLogAt = 0;
    org.thunderdog.challegram.Tgx101Diag.mark("pip: drag starts at " + tgx101PipWhere() + (pipPositionAnimator != null && pipPositionAnimator.isAnimating() ? " (a slide was running)" : ""));
  }

  private float pipAddX, pipAddY;

  private static float calculatePipPosition (int offset, int full, float pipFactor, float position) {
    return ((offset * -position) + (full * position)) * pipFactor;
  }

  private FactorAnimator pipPositionAnimator;
  private float fromPipAddX, fromPipAddY, toPipAddX, toPipAddY;
  private float toPipXFactor, toPipYFactor;

  /** TGx101 (user 2026-12-10 «кнопка, которая убирает мини-окно, но аудио продолжается… наушники, слева снизу»): the window
   *  slides behind the nearer side as if thrown there — the sound goes on, the strip at the edge brings it back */
  private void tgx101PipAudioOnly () {
    if (pipFactor != 1f || mediaView == null || pipHidden) return;
    int offsetX = Screen.dp(10f) / 2;
    int fullX = mediaView.getMeasuredWidth() / 2 - pipWidth / 2 - offsetX;
    float leftX = calculatePipPosition(offsetX, fullX, pipFactor, -1f);
    float rightX = calculatePipPosition(offsetX, fullX, pipFactor, 1f);
    boolean left = Math.abs(pipX - leftX) < Math.abs(pipX - rightX);
    float targetX = left ? leftX - pipWidth - offsetX + Screen.dp(24f) : rightX + pipWidth + offsetX - Screen.dp(24f);
    setPipHidden(true, left);
    if (pipPositionAnimator == null) {
      pipPositionAnimator = new FactorAnimator(ANIMATOR_PIP_POSITION, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180);
    } else {
      tgx101DisarmPipSlide();
    }
    pipPositionAnimator.setDuration(240);
    fromPipAddX = pipAddX;
    fromPipAddY = pipAddY;
    toPipAddX = targetX - (pipX - pipAddX);
    toPipAddY = pipAddY;
    toPipXFactor = left ? -2f : 2f;
    toPipYFactor = pipYFactor;
    tgx101PipFreeDrop = false;
    org.thunderdog.challegram.Tgx101Diag.mark("pip: audio only — hides at the " + (left ? "left" : "right") + " edge");
    pipPositionAnimator.animateTo(1f);
  }

  private void dropPip (float velocityX, float velocityY) {
    setPipUp(false, velocityX, velocityY);
  }

  private void normalizePipPosition (float velocityX, float velocityY, boolean allowHide) {
    int offsetX = Screen.dp(10f) / 2;
    int offsetTopY = (HeaderView.getSize(true) + Screen.dp(11f)) / 2;
    int offsetBottomY = (Screen.dp(49f) + Screen.dp(11f)) - offsetTopY;

    int viewWidth = mediaView.getMeasuredWidth();
    int viewHeight = mediaView.getMeasuredHeight();

    int fullX = viewWidth / 2 - pipWidth / 2 - offsetX;
    int fullY = viewHeight / 2 - pipHeight / 2 - offsetTopY;

    float leftX = calculatePipPosition(offsetX, fullX, pipFactor, -1f);
    float rightX = calculatePipPosition(offsetX, fullX, pipFactor, 1f);

    float topY = calculatePipPosition(offsetTopY, fullY, pipFactor, -1f);
    float bottomY = calculatePipPosition(offsetBottomY, fullY, pipFactor, 1f);

    float currentX = pipX + pipWidth / 2;
    float currentY = pipY + pipHeight / 2;

    float targetX, targetY;
    float targetXFactor, targetYFactor;
    float bound = pipWidth / 6;

    boolean shouldBeHidden = allowHide && (currentX < leftX + bound || currentX > rightX + pipWidth - bound);
    boolean hideLeft = shouldBeHidden && currentX < leftX + bound;
    float hiddenLeftX = leftX - pipWidth - offsetX + Screen.dp(24f);
    float hiddenRightX = rightX + pipWidth + offsetX - Screen.dp(24f);

    double degrees = velocityX != 0 || velocityY != 0 ? Math.toDegrees(Math.atan2(velocityY, velocityX)) : 0;
    double absDegrees = Math.abs(degrees);
    boolean allowVelocityY = true;

    // TGx101 (user 2026-11-28 «окно не должно быть привязано к углам, водить можно везде; если резко смахнуть и сразу
    // отпустить — прилипает к углу, куда вёл палец, плавно»): let go — it stays where it is (inside the screen); only a
    // fling takes it to the corner it was thrown at, starting at the finger's own speed
    final float tgx101Speed = (float) Math.hypot(velocityX, velocityY);
    final boolean tgx101Fling = tgx101Speed > Screen.dp(TGX101_PIP_FLING_DP);
    if (tgx101Fling && Math.abs(velocityX) > Screen.dp(150f) && (absDegrees < 65 || absDegrees > 115)) {
      if (absDegrees > 115 && pipX <= leftX) {
        targetX = hiddenLeftX;
        targetXFactor = -2f;
        allowVelocityY = false;
      } else if (absDegrees < 65 && pipX >= rightX) {
        targetX = hiddenRightX;
        targetXFactor = 2f;
        allowVelocityY = false;
      } else if (shouldBeHidden && absDegrees > 115 && !hideLeft) {
        targetX = rightX;
        targetXFactor = 1f;
        allowVelocityY = false;
      } else if (shouldBeHidden && absDegrees < 65 && hideLeft) {
        targetX = leftX;
        targetXFactor = -1f;
        allowVelocityY = false;
      } else {
        targetX = absDegrees > 115 ? leftX : rightX;
        targetXFactor = targetX == leftX ? -1f : 1f;
      }
    } else if (tgx101Fling) {
      // thrown up or down: the side it is nearer to
      targetX = shouldBeHidden ? (hideLeft ? hiddenLeftX : hiddenRightX) : Math.abs(leftX + pipWidth / 2 - currentX) < Math.abs(rightX + pipWidth / 2 - currentX) ? leftX : rightX;
      targetXFactor = shouldBeHidden ? (hideLeft ? -2f : 2f) : targetX == leftX ? -1f : 1f;
    } else {
      // let go: (user 2026-11-28 «он лезет на центр, а не липнет к краям») sideways to the nearer edge, the height kept
      // where it was let go; past the edge — hidden there as before
      targetX = shouldBeHidden ? (hideLeft ? hiddenLeftX : hiddenRightX) : Math.abs(leftX + pipWidth / 2 - currentX) < Math.abs(rightX + pipWidth / 2 - currentX) ? leftX : rightX;
      // (2026-11-28, recording: the window reached the place, jumped to the edge and slid there again) the free place stays
      // an offset from the corner it belongs to — no corner factors worked out from it
      targetXFactor = shouldBeHidden ? (hideLeft ? -2f : 2f) : targetX == leftX ? -1f : 1f;
    }

    setPipHidden(Math.abs(targetXFactor) == 2f, targetXFactor == -2f);

    if (tgx101Fling && allowVelocityY && Math.abs(velocityY) > Screen.dp(150f) && (absDegrees >= 25 && absDegrees <= 155)) {
      targetY = degrees > 0 ? bottomY : topY;
      targetYFactor = targetY == topY ? -1f : 1f;
    } else if (tgx101Fling) {
      targetY = Math.abs(topY + pipHeight / 2 - currentY) < Math.abs(bottomY + pipHeight / 2 - currentY) ? topY : bottomY;
      targetYFactor = targetY == topY ? -1f : 1f;
    } else {
      targetY = Math.max(topY, Math.min(bottomY, pipY));
      targetYFactor = this.pipYFactor;
    }

    if (pipPositionAnimator == null) {
      pipPositionAnimator = new FactorAnimator(ANIMATOR_PIP_POSITION, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180);
    } else {
      tgx101DisarmPipSlide();
    }
    // a throw starts at the finger's speed (a decelerating curve starts at twice the mean: time = 2 × way / speed)
    float tgx101Way = (float) Math.hypot(targetX - pipX, targetY - pipY);
    pipPositionAnimator.setDuration(tgx101Fling && tgx101Speed > 0 ? (long) Math.max(200, Math.min(450, 2000f * tgx101Way / tgx101Speed)) : 180);

    fromPipAddX = pipAddX;
    fromPipAddY = pipAddY;

    toPipAddX = targetX - (pipX - pipAddX);
    toPipAddY = targetY - (pipY - pipAddY);

    toPipXFactor = targetXFactor;
    toPipYFactor = targetYFactor;
    tgx101PipFreeDrop = !tgx101Fling && Math.abs(targetXFactor) != 2f && targetXFactor == this.pipXFactor && targetYFactor == this.pipYFactor;

    org.thunderdog.challegram.Tgx101Diag.mark("pip: let go at " + tgx101PipWhere() + ", speed " + Math.round(tgx101Speed / Screen.dp(1f)) + " dp/s (" + Math.round(velocityX / Screen.dp(1f)) + "," + Math.round(velocityY / Screen.dp(1f)) + ")"
      + (tgx101Fling ? " — a throw" : " — stays") + (shouldBeHidden ? ", past the edge" : "") + " → x " + Math.round(targetX) + " y " + Math.round(targetY)
      + " [" + targetXFactor + "," + targetYFactor + " +" + Math.round(toPipAddX) + "," + Math.round(toPipAddY) + "] in " + pipPositionAnimator.getDuration() + " ms; bounds x " + Math.round(leftX) + "…" + Math.round(rightX) + " y " + Math.round(topY) + "…" + Math.round(bottomY));
    pipPositionAnimator.animateTo(1f);
  }

  private boolean tgx101PipFreeDrop;
  private long tgx101PipLogAt;

  /** for the journal: the window's place (from the screen's middle), its corner factors and offset */
  private String tgx101PipWhere () {
    return "x " + Math.round(pipX) + " y " + Math.round(pipY) + " [" + pipXFactor + "," + pipYFactor + " +" + Math.round(pipAddX) + "," + Math.round(pipAddY) + "] " + pipWidth + "×" + pipHeight;
  }

  private void applyPipPosition () {
    // the free place: on an axis whose corner stays the same, the offset stays as the animation left it (it is the place
    // itself); a new corner — the offset goes, the corner's own place is the target
    tgx101PipFreeDrop = false;
    pipAddX = toPipXFactor == pipXFactor ? toPipAddX : 0;
    pipAddY = toPipYFactor == pipYFactor ? toPipAddY : 0;
    pipXFactor = toPipXFactor;
    pipYFactor = toPipYFactor;
    savePipFactors();
    float beforeX = pipX, beforeY = pipY;
    updatePipLayout(mediaView.getMeasuredWidth(), mediaView.getMeasuredHeight(), false, false);
    org.thunderdog.challegram.Tgx101Diag.mark("pip: slide done at " + tgx101PipWhere() + (Math.abs(beforeX - pipX) > 2 || Math.abs(beforeY - pipY) > 2 ? " — JUMPED from x " + Math.round(beforeX) + " y " + Math.round(beforeY) : ""));
  }

  private void restorePipFactors () {
    long position = Settings.instance().getPipPosition();
    pipXFactor = BitwiseUtils.splitLongToFirstInt(position);
    pipYFactor = BitwiseUtils.splitLongToSecondInt(position);
  }

  private void savePipFactors () {
    Settings.instance().setPipPosition(pipXFactor, pipYFactor);
  }

  private static final int ANIMATOR_PIP_POSITION = 11;

  private void setPipPositionFactor (float factor) {
    pipAddX = fromPipAddX + (toPipAddX - fromPipAddX) * factor;
    pipAddY = fromPipAddY + (toPipAddY - fromPipAddY) * factor;
    updatePipLayout(mediaView.getMeasuredWidth(), mediaView.getMeasuredHeight(), false, false);
  }

  private void movePip (float dx, float dy, int viewWidth, int viewHeight) {
    pipAddX = pipStartX + dx;
    pipAddY = pipStartY + dy;
    updatePipLayout(viewWidth, viewHeight, false, true);
    long now = android.os.SystemClock.uptimeMillis();
    if (now - tgx101PipLogAt > 120) { // (user 2026-11-28 «оно прыгает и скачет»): the drag, a few times a second
      tgx101PipLogAt = now;
      org.thunderdog.challegram.Tgx101Diag.mark("pip: drag " + Math.round(dx) + "," + Math.round(dy) + " → " + tgx101PipWhere() + (pipHidden ? " hidden" : ""));
    }
  }

  private boolean pipControlsVisible = true;
  private float pipControlsFactor = 1f;

  private void togglePipControlsVisibility () {
    if (Math.abs(pipXFactor) == 2f) {
      normalizePipPosition(0f, 0f, false);
    } else {
      setPipControlsVisible(!pipControlsVisible, true);
    }
  }

  private void setPipControlsVisible (boolean visible, boolean animated) {
    if (this.pipControlsVisible != visible) {
      this.pipControlsVisible = visible;
      if (animated) {
        animatePipControlsFactor(visible ? 1f : 0f);
      } else {
        forcePipControlsFactor(visible ? 1f : 0f);
      }
    }
  }

  private static final int ANIMATOR_PIP_CONTROLS = 10;
  private FactorAnimator pipControlsAnimator;

  private void animatePipControlsFactor (float toFactor) {
    if (pipControlsAnimator == null) {
      pipControlsAnimator = new FactorAnimator(ANIMATOR_PIP_CONTROLS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, pipControlsFactor);
    }
    pipControlsAnimator.animateTo(toFactor);
  }

  private void forcePipControlsFactor (float toFactor) {
    if (pipControlsAnimator != null) {
      pipControlsAnimator.forceFactor(toFactor);
    }
    setPipControlsFactor(toFactor);
  }

  private void setPipControlsFactor (float factor) {
    if (this.pipControlsFactor != factor) {
      this.pipControlsFactor = factor;
      updatePipControlsAlpha();
    }
  }

  private void updatePipControlsAlpha () {
    float alpha = pipControlsFactor * (1f - pipHideFactor);
    pipOpenButton.setAlpha(alpha);
    pipCloseButton.setAlpha(alpha);
    if (tgx101PipMuteButton != null) {
      tgx101PipMuteButton.setAlpha(alpha);
      tgx101PipMuteButton.setEnabled(alpha == 1f);
    }
    pipPlayPauseButton.setAlpha(alpha);
    pipBackgroundView.setAlpha(alpha * .7f);

    pipOpenButton.setEnabled(alpha == 1f);
    pipCloseButton.setEnabled(alpha == 1f);
    pipPlayPauseButton.setEnabled(alpha == 1f);
  }

  // View-related stuff

  private static class SecretTimerView extends View implements TGMessage.HotListener {
    private TGMessageMedia secretPhoto;
    private String text;
    private int textWidth;

    private Paint timerPaint;

    public SecretTimerView (Context context) {
      super(context);

      timerPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
      timerPaint.setTypeface(Fonts.getRobotoMedium());
      timerPaint.setTextSize(Screen.dp(19f));
      timerPaint.setColor(0xffffffff);
    }

    public void setSecretPhoto (TGMessageMedia photo) {
      if (!photo.isOutgoing()) {
        secretPhoto = photo;
        setText(photo.getHotTimerText());
        photo.setHotListener(this);
      }
    }

    @Override
    public void onHotInvalidate (boolean secondsChanged) {
      if (secretPhoto != null) {
        if (secondsChanged) {
          setText(secretPhoto.getHotTimerText());
        }
        invalidate();
      }
    }

    private void setText (String text) {
      if (this.text == null || !this.text.equals(text)) {
        this.text = text;
        this.textWidth = (int) U.measureText(text, timerPaint);
      }
    }

    public void destroy () {
      if (secretPhoto != null) {
        secretPhoto.setHotListener(null);
      }
    }

    @Override
    protected void onDraw (Canvas c) {
      if (secretPhoto == null) {
        return;
      }
      int offset = Screen.dp(18f);
      int radius = Screen.dp(10f);
      int centerX = offset + radius;
      int centerY = offset + radius;

      RectF rectF = Paints.getRectF();

      int offset2 = Screen.dp(16f);
      int padding = Screen.dp(4f);
      /*rectF.set(offset - padding, offset - padding, offset + radius + radius + offset2 + textWidth + padding, offset + radius + radius + padding);
      int radius2 = (int) (rectF.height() / 2);
      c.drawRoundRect(rectF, radius2, radius2, Paints.fillingPaint(0x4c000000));*/

      rectF.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
      c.drawArc(rectF, -90f, -360f * secretPhoto.getHotExpiresFactor(), true, Paints.fillingPaint(0xffffffff));
      c.drawText(text, offset + radius + radius + offset2, Screen.dp(35.5f), timerPaint);
    }
  }

  // TGx101 (user 2026-11-27 «дать возможность окну менять размер, подумай 3–5 вариантов»): five sizes by the long side
  private static final float[] TGX101_PIP_SIZES = {140f, 180f, 220f, 280f, 340f};
  private static final float TGX101_PIP_PEEK = 14f;
  private long tgx101PipTapAt;
  private float tgx101PipSizeAnimDp = -1f; // while the size changes

  private float tgx101PipSizeDp () {
    if (tgx101PipSizeAnimDp > 0f) return tgx101PipSizeAnimDp;
    int i = Math.max(0, Math.min(TGX101_PIP_SIZES.length - 1, Settings.instance().tgx101PipSize()));
    return TGX101_PIP_SIZES[i];
  }

  private void tgx101NextPipSize () {
    final float from = tgx101PipSizeDp();
    int i = (Math.max(0, Math.min(TGX101_PIP_SIZES.length - 1, Settings.instance().tgx101PipSize())) + 1) % TGX101_PIP_SIZES.length;
    Settings.instance().setTgx101PipSize(i);
    final float to = TGX101_PIP_SIZES[i];
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
    a.setDuration(220);
    a.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    a.addUpdateListener(an -> {
      tgx101PipSizeAnimDp = from + (to - from) * (float) an.getAnimatedValue();
      updatePipLayout(mediaView.getMeasuredWidth(), mediaView.getMeasuredHeight(), false, false);
    });
    a.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        tgx101PipSizeAnimDp = -1f;
        updatePipLayout(mediaView.getMeasuredWidth(), mediaView.getMeasuredHeight(), false, false);
      }
    });
    a.start();
    org.thunderdog.challegram.Tgx101Diag.mark("pip: size " + Math.round(from) + " → " + Math.round(to) + " dp");
  }

  private static class PipOverlayView extends View {
    private Drawable backIcon;

    public PipOverlayView (Context context) {
      super(context);
      backIcon = Drawables.get(getResources(), R.drawable.baseline_keyboard_arrow_left_24);
    }

    private boolean isLeft;

    public void setIsLeft (boolean isLeft) {
      if (this.isLeft != isLeft) {
        this.isLeft = isLeft;
        invalidate();
      }
    }

    @Override
    protected void onDraw (Canvas c) {
      // (user 2026-11-27): a small white grip in the middle of the thin strip left at the edge, instead of an arrow
      float peek = Screen.dp(TGX101_PIP_PEEK);
      float cx = isLeft ? getMeasuredWidth() - peek / 2f : peek / 2f;
      float h = Math.min(Screen.dp(34f), getMeasuredHeight() * .4f);
      float w = Screen.dp(3f);
      android.graphics.RectF r = Paints.getRectF();
      r.set(cx - w / 2f, getMeasuredHeight() / 2f - h / 2f, cx + w / 2f, getMeasuredHeight() / 2f + h / 2f);
      c.drawRoundRect(r, w / 2f, w / 2f, Paints.fillingPaint(0xe6ffffff));
    }
  }

  private FrameLayoutFix contentView;
  private android.widget.TextView tgx101SubtitleView;
  private MediaView mediaView;
  private FillingSpace bottomSpace;
  private FrameLayoutFix pipControlsWrap;
  private EditButton pipOpenButton, pipCloseButton, tgx101PipMuteButton;
  private boolean tgx101PipSilenced;
  private static final float TGX101_PIP_RADIUS = 14f;
  // dp/s: slower than that the window stays where it is let go (journal 2026-11-28: the user's flicks measured 389–486,
  // plain drags let go at 0–300 — 900 was never reached, «оно не липнет к краям»)
  private static final float TGX101_PIP_FLING_DP = 380f;

  private void tgx101SetPipSilenced (boolean silenced) {
    if (tgx101PipSilenced == silenced) return;
    tgx101PipSilenced = silenced;
    if (mediaView != null && mediaView.getBaseCell() != null) mediaView.getBaseCell().tgx101SetSilenced(silenced);
    if (tgx101PipMuteButton != null) tgx101PipMuteButton.setIcon(silenced ? R.drawable.tgx101_o_volume_off_24 : R.drawable.tgx101_o_volume_up_24, true, false);
  }
  private View pipBackgroundView;
  private PlayPauseButton pipPlayPauseButton;
  private PipOverlayView pipOverlayView;

  private EditButton backButton, sendButton;
  private FrameLayoutFix editWrap;
  private LinearLayout editButtons;
  private EditButton cropOrStickerButton;
  private EditButton paintOrMuteButton;
  private EditButton mirrorButton;
  private EditButton adjustOrTextButton;
  private StopwatchHeaderButton stopwatchButton;

  private FrameLayoutFix bottomWrap;
  private ViewGroup captionWrapView;
  private View captionView;
  private InputView inputView;
  private ImageView captionEmojiButton, captionDoneButton;
  private @Nullable VideoControlView videoSliderView;

  private SecretTimerView secretView;

  private CheckView checkView;
  private CounterView counterView;
  private View overlayView;

  private LinearLayout receiverView;

  private DoubleHeaderView headerCell;
  private HeaderView headerView;

  private RecyclerView filtersView;
  private MediaFiltersAdapter filtersAdapter;
  private FrameLayoutFix qualityControlWrap;
  private SliderView qualitySlider;
  private TextView qualityInfo;

  private FrameLayoutFix cropControlsWrap;
  private EditButton proportionButton;
  private EditButton rotateButton;
  private RotationControlView rotationControlView;

  private FrameLayoutFix paintControlsWrap;
  private ColorPickerView colorPickerView;
  private ColorToneView colorToneView;
  private ShadowView colorToneShadow;
  private ImageView undoButton;
  private EditButton paintTypeButton;
  private org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView tgx101PaintTools;
  private org.thunderdog.challegram.mediaview.paint.widget.Tgx101StrengthView tgx101Strength;
  private org.thunderdog.challegram.mediaview.paint.widget.Tgx101SizeWedgeView tgx101SizeWedge;
  // TGx101: each tool keeps its own thickness while the editor is open (-1: not set yet — the default)
  private final float[] tgx101ToolSizes = {-1f, -1f, -1f, -1f, -1f, -1f, -1f, -1f};
  private boolean tgx101ApplyingToolSize;

  private void tgx101RestoreToolSize (int tool) {
    if (colorPreviewView == null) return;
    float size = tgx101ToolSizes[tool];
    if (size < 0f) {
      size = tool == org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView.TOOL_MARKER || tool == org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView.TOOL_ERASER || tool == org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView.TOOL_MOSAIC ? .5f : .25f;
    }
    tgx101ApplyingToolSize = true;
    colorPreviewView.setRadiusFactor(size);
    tgx101ApplyingToolSize = false;
    if (tgx101SizeWedge != null) tgx101SizeWedge.setFactor(size);
  }
  private ColorPreviewView colorPreviewView;

  private static final float COUNTER_SCALE = .7f;

  private static final int ANIMATOR_COUNTER = 1;

  private float counterFactor;

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (tgx101GuideView != null) {
      if (commit) tgx101CloseGuide(); // TGx101: Back closes the gestures guide first
      return true;
    }
    if (tgx101SpeedPopup != null) {
      if (commit) tgx101CloseSpeedPopup();
      return true;
    }
    if (tgx101SettingsView != null) {
      if (commit) {
        if (tgx101SettingsPage != PAGE_MAIN) {
          tgx101SettingsPage = tgx101ParentPage(tgx101SettingsPage); // TGx101: Back on a list returns to the one it came from
          tgx101RefreshSettings();
        } else {
          tgx101CloseSettings(); // TGx101: Back closes the player settings panel
        }
      }
      return true;
    }
    if (tgx101Locked()) {
      org.thunderdog.challegram.Tgx101Diag.mark("player: Back blocked by the lock");
      return true; // TGx101: the child lock — Back doesn't close the video either
    }
    if (inSlideMode || (slideAnimator != null && slideAnimator.isAnimating())) {
      return true;
    }
    if (showOtherMedias) {
      if (commit) {
        setShowOtherMedias(false);
      }
      return true;
    }
    if (currentSection != SECTION_CAPTION) {
      if (commit) {
        goBackToCaption(true);
      }
      return true;
    }
    if (inCaption && !emojiShown && getKeyboardState()) {
      // (2026-12-22, seen on Android 13): Back with the caption's keyboard up closed the whole photo with what was typed —
      // the window's own Back comes before the keyboard's there. The keyboard goes first, as in the official app
      if (commit) closeCaption();
      return true;
    }
    if (emojiShown) {
      if (commit) {
        forceCloseEmojiKeyboard();
      }
      return true;
    }
    if (mediaView.isZoomed()) {
      if (commit) {
        mediaView.normalizeZoom();
      }
      return true;
    }
    if (inForceEditMode()) {
      if (commit) {
        closeForceEditMode();
      }
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  private void setCounterFactor (float counterFactor) {
    if (this.counterFactor != counterFactor) {
      this.counterFactor = counterFactor;
      setCounterAlpha(getAllowedCounterAlpha());
      final float scale = COUNTER_SCALE + (1f - COUNTER_SCALE) * counterFactor;
      counterView.setScaleX(scale);
      counterView.setScaleY(scale);
    }
  }

  private FactorAnimator counterAnimator;

  private void animateCounterFactor (float factor) {
    if (this.counterAnimator == null) {
      counterAnimator = new FactorAnimator(ANIMATOR_COUNTER, this, new OvershootInterpolator(3.8f), 260l, counterFactor);
    }
    counterAnimator.animateTo(factor);
  }

  private void forceCounterFactor (float factor) {
    if (counterAnimator != null) {
      counterAnimator.forceFactor(factor);
    }
    this.counterFactor = -1f;
    setCounterFactor(factor);
  }

  private boolean videoVisible;

  private boolean needTrim () {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2 && mode == MODE_GALLERY;
  }

  private void setVideoVisible (boolean isVisible, boolean isLoaded, long duration, TimeUnit unit, boolean animated) {
    if (videoSliderView != null) {
      MediaCellView cellView = mediaView != null ? mediaView.findCellForItem(stack.getCurrent()) : null;
      if (this.videoVisible != isVisible) {
        this.videoVisible = isVisible;
        if (isVisible) {
          long timeNow, timeTotal;
          if (isLoaded && cellView != null) {
            timeNow = cellView.getTimeNow();
            timeTotal = cellView.getTimeTotal();
          } else {
            timeNow = timeTotal = -1;
          }
          if (timeNow == -1 | timeTotal == -1) {
            videoSliderView.resetDuration(unit.toMillis(duration), 0, isLoaded, animated && videoFactor != 0f);
          } else {
            videoSliderView.resetDuration(timeTotal, timeNow, isLoaded, animated && videoFactor != 0f);
          }
          MediaItem item = tgx101BottomItem(); // past the swipe's middle, the incoming item (it showed a photo's «no play button»)
          videoSliderView.setFile(item.getSourceGalleryFile());
          tgx101UpdateNav();
          videoSliderView.setShowPlayPause(item.isVideoOrGif(), animated && videoFactor != 0f);
          videoSliderView.setIsPlaying(false, true);
          videoSliderView.setSlideEnabled(item.canSeekVideo());
          if (item.isVideoOrGif() && commonFactor < 1f) {
            videoSliderView.setIsPlaying(true, animated && videoFactor != 0f);
            updatePipState(true);
          }
        }
        // TGx101 (user 2026-12-05 «при переходе на видео она съезжает сверху вниз… была сразу на своём месте»): paging in a
        // chat's media, the bottom takes the video's or the photo's layout at once — the player's bar no longer rides in
        if (animated && mode != MODE_MESSAGES) {
          animateVideoFactor(isVisible ? 1f : 0f);
        } else {
          forceVideoFactor(isVisible ? 1f : 0f);
          org.thunderdog.challegram.Tgx101Diag.mark("player: bottom set at once for " + (isVisible ? "a video" : "a photo"));
        }
      } else if (isVisible) {
        long timeNow, timeTotal;
        if (isLoaded && cellView != null) {
          timeNow = cellView.getTimeNow();
          timeTotal = cellView.getTimeTotal();
        } else {
          timeNow = timeTotal = -1;
        }
        if (timeNow == -1 || timeTotal == -1) {
          videoSliderView.resetDuration(unit.toMillis(duration), 0, isLoaded, animated);
        } else {
          videoSliderView.resetDuration(timeTotal, timeNow, isLoaded, animated);
        }
        MediaItem item = tgx101BottomItem();
        videoSliderView.updateSecondarySeek(TD.getFileOffsetProgress(item.getTargetFile()), TD.getFilePrefixProgress(item.getTargetFile()));
        videoSliderView.setFile(item.getSourceGalleryFile());
        tgx101UpdateNav();
        videoSliderView.setShowPlayPause(item.isVideoOrGif(), animated);
        videoSliderView.setIsPlaying(false, true);
        videoSliderView.setSlideEnabled(item.canSeekVideo());
        if (item.isVideoOrGif() && (commonFactor < 1f || item.isAutoplay())) {
          videoSliderView.setIsPlaying(true, animated);
          updatePipState(true);
        }
      }
    }
  }

  @Override
  public void onPlayStarted (MediaItem item, boolean isPlaying) {
    if (videoSliderView != null && stack.getCurrent() == item) {
      videoSliderView.setIsPlaying(isPlaying, true);
      updatePipState(isPlaying);
      videoSliderView.setShowPlayPause(true, true);
    }
  }

  private float videoFactor;
  private FactorAnimator videoAnimator;
  private static final int ANIMATOR_VIDEO = 5;

  private boolean needVideoMargin;
  // TGx101 (user 2026-10-30: «подними область, часто срабатывает ложный свайп домой»): a photo's caption stands this high over the screen's bottom
  // (user 2026-11-27 «почему у нас описание не прижато к низу фото?», next to the reference): down to the bottom again
  private static final float TGX101_CAPTION_LIFT = 0f;

  private void updateCaptionLayout () {
    boolean needMargin = videoFactor == 1f && !inCaption;
    if (this.needVideoMargin != needMargin) {
      this.needVideoMargin = needMargin;
      float y = (needMargin ? 0 : (float) -Screen.dp(56f) * videoFactor * (inCaption ? 0f : 1f)) + (tgx101Bar != null ? 0f : thumbsFactor * Screen.dp(THUMBS_PADDING)) - tgx101BarLift();
      captionWrapView.setTranslationY(y);
      // TGx101: off the «home» swipe's edge — a caption being read. The field of a caption being written (sending a video,
      // user photo 2026-11-01 21:18 «поле ввода опять куда-то уехало») went up by the lift while its smiley and ✓ stayed
      // at the bottom: there it keeps its own 6 dp, with the buttons
      Views.setBottomMargin(captionWrapView, needVideoMargin ? Screen.dp(56f) : mode == MODE_GALLERY ? Screen.dp(6f) : Screen.dp(TGX101_CAPTION_LIFT));
    }
  }

  private void checkBottomComponentOffsets () {
    // (user 2026-12-03 screenshot on 0.3.435 «плеер немножко обрезан снизу»): over the strip the player went 9 dp down out of
    // the bottom block, whose edge cut its capsule's round bottom off — with the iPhone-style bottom it stays whole over the strip
    float thumbOffset = tgx101Bar != null ? 0f : thumbsFactor * Screen.dp(THUMBS_PADDING);
    if (captionWrapView != null) {
      updateCaptionLayout();
      if (!needVideoMargin) {
        float y = (float) -Screen.dp(56f) * videoFactor + thumbOffset - tgx101BarLift();
        captionWrapView.setTranslationY(y);
      } else if (tgx101Bar != null) {
        // the player's raise follows the strip coming and going — the caption over it with it
        captionWrapView.setTranslationY(-tgx101BarLift());
      }
    }
    if (videoSliderView != null) {
      videoSliderView.setTranslationY((float) Screen.dp(56f) * (1f - videoFactor) + thumbOffset - tgx101PlayerRaise() * videoFactor); // a photo's hidden player stays all under the edge (user 2026-12-03 «фантомная полоса»)
    }
  }

  private void setVideoFactor (float factor) {
    if (this.videoFactor != factor) {
      this.videoFactor = factor;
      tgx101ApplyStripLayout();
      checkBottomWrapY();
      checkBottomComponentOffsets();
      tgx101UpdateBar();
      if (videoSliderView != null) {
        videoSliderView.setInnerAlpha(factor);
        updateBottomSpaceAlpha();
      }
    }
  }

  private void forceVideoFactor (float factor) {
    if (videoAnimator != null) {
      videoAnimator.forceFactor(factor);
    }
    setVideoFactor(factor);
  }

  @Override
  public boolean onDisplayError (
    @NonNull PlaybackException error,
    @Nullable MediaItem item,
    boolean needsConnection
  ) {
    org.thunderdog.challegram.Tgx101Diag.mark("player: error shown " + error.getErrorCodeName() + (item != null && item.isGifType() ? " (gif)" : ""));
    String info = VideoPlayerView.getErrorText(context, error, item, needsConnection);
    return showOptions(
      info,
      new int[] {R.id.btn_view, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.ViewVideoError), Lang.getString(R.string.Cancel)},
      new int[] {OptionColor.RED, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_bug_report_24, R.drawable.baseline_cancel_24},
      (itemView, id) -> {
        if (id == R.id.btn_view) {
          String decoders = SoftwareVideos.describeFailedVideoDecoders(context, error);
          showVideoLog(
            Log.toPreviewString(error) +
            "\n\n" +
            (decoders != null ? decoders + "\n\n" : "") +
            U.getUsefulMetadata(tdlib) +
            "\n\n" +
            Log.toString(error, true)
          );
        }
        return true;
      },
      getForcedTheme()
    ) != null;
  }

  private boolean canShowVideoAlert (MediaItem item, @Nullable MediaCellView cell) {
    // The viewer of self-destructing media closes once the finger is lifted
    return stack.getCurrent() == item && cell != null && !inPictureInPicture &&
      mode != MODE_SECRET && (popupView == null || !popupView.isWindowHidden());
  }

  @Override
  public boolean onVideoFailure (MediaItem item, VideoFailure failure) {
    MediaCellView cell = mediaView.findCellForItem(item);
    // A decoder fails while the video plays, e.g. under another popup, and is reported again then
    boolean isCovered = failure.decoderName != null && popupView != null &&
      context.getCurrentPopupWindow() != popupView;
    if (!canShowVideoAlert(item, cell) || isCovered) {
      return false;
    }
    if (failure.reason == VideoFailureReason.NO_OUTPUT &&
      failure.error instanceof PlaybackException) {
      return onDisplayError((PlaybackException) failure.error, item, false);
    }
    String info;
    int decoderRes = R.string.VideoDecoderCurrent;
    switch (failure.reason) {
      case DROPS_FRAMES:
        info = Lang.getString(R.string.VideoDecoderDropsFrames);
        break;
      case NO_FRAMES:
        info = Lang.getString(R.string.VideoDecoderNoFrames);
        break;
      case CHOSEN_FAILED:
        info = Lang.getString(R.string.VideoDecoderChosenFailed);
        decoderRes = R.string.VideoDecoderFailed;
        break;
      case NEEDS_CONNECTION:
        info = Lang.getString(R.string.VideoPlaybackNeedsConnection);
        break;
      default:
        info = Lang.getString(R.string.VideoNoDecoder, failure.getFormatName());
        break;
    }
    String decoder = failure.decoder != null ?
      getVideoDecoderTitle(failure.decoder) : failure.decoderName;
    if (decoder != null) {
      info += "\n\n" + Lang.getString(decoderRes, decoder);
    }
    return showVideoAlert(
      item,
      cell,
      info,
      failure.otherDecoders,
      failure::describe,
      failure.error,
      false
    );
  }

  private static final String TGX101_NO_SOFTWARE_VIDEO_ALERT = "tgx101_no_software_video_alert";

  private boolean showVideoAlert (
    MediaItem item,
    MediaCellView cell,
    String info,
    List<VideoDecoderOption> decoders,
    Future<String> details,
    @Nullable Throwable error,
    boolean canMute
  ) {
    int decoderCount = decoders.size();
    IntList ids = new IntList(decoderCount + 3);
    IntList colors = new IntList(decoderCount + 3);
    IntList icons = new IntList(decoderCount + 3);
    StringList titles = new StringList(decoderCount + 3);
    for (VideoDecoderOption decoder : decoders) {
      ids.append(R.id.btn_videoDecoder);
      titles.append(getVideoDecoderTitle(decoder));
      colors.append(OptionColor.NORMAL);
      icons.append(R.drawable.baseline_swap_horiz_24);
    }
    ids.append(R.id.btn_play);
    titles.append(R.string.SoftwareVideoContinue);
    colors.append(OptionColor.NORMAL);
    icons.append(R.drawable.baseline_play_circle_filled_24_white);
    if (canMute) {
      ids.append(R.id.btn_tgx101NoVideoAlert);
      titles.append(R.string.Tgx101DontShowAgain);
      colors.append(OptionColor.NORMAL);
      icons.append(R.drawable.baseline_notifications_off_24);
    }
    ids.append(R.id.btn_view);
    titles.append(R.string.SoftwareVideoDetails);
    colors.append(OptionColor.RED);
    icons.append(R.drawable.baseline_bug_report_24);
    ids.append(R.id.btn_cancel);
    titles.append(R.string.Cancel);
    colors.append(OptionColor.NORMAL);
    icons.append(R.drawable.baseline_cancel_24);
    PopupLayout popupLayout = showOptions(
      info, ids.get(), titles.get(), colors.get(), icons.get(), new OptionDelegate() {
        @Override
        public Object getTagForItem (int position) {
          return position < decoderCount ? decoders.get(position) : null;
        }

        @Override
        public boolean onOptionItemPressed (View optionItemView, int id) {
          if (id == R.id.btn_view) {
            showVideoLog(
              details.getValue() +
              "\n\n" +
              U.getUsefulMetadata(tdlib) +
              (error != null ? "\n\n" + Log.toString(error, true) : "")
            );
          } else if (id == R.id.btn_play || id == R.id.btn_videoDecoder || id == R.id.btn_tgx101NoVideoAlert) {
            if (id == R.id.btn_tgx101NoVideoAlert) Settings.instance().putBoolean(TGX101_NO_SOFTWARE_VIDEO_ALERT, true);
            if (stack.getCurrent() == item && mediaView.findCellForItem(item) == cell) {
              if (id == R.id.btn_videoDecoder) {
                cell.chooseVideoDecoder((VideoDecoderOption) optionItemView.getTag());
              }
              cell.setVideoPlaying(true);
            }
          }
          return true;
        }
      },
      getForcedTheme()
    );
    if (popupLayout == null) {
      return false;
    }
    cell.setVideoPlaying(false);
    return true;
  }

  private void showVideoLog (String log) {
    forceClose();
    TextController c = new TextController(context, tdlib);
    String title = Lang.getString(R.string.VideoErrorLog);
    c.setArguments(TextController.Arguments.fromRawText(title, log, "text/plain"));
    context.navigation().navigateTo(c);
  }

  @Override
  public boolean onSoftwareVideo (MediaItem item, SoftwareVideo softwareVideo) {
    MediaCellView cell = mediaView.findCellForItem(item);
    if (!canShowVideoAlert(item, cell)) {
      return false;
    }
    // (group 2027-01-02 «данную ошибку показать один раз, а то каждое видео так»; «в менюшку… больше не показывать»)
    if (Settings.instance().getBoolean(TGX101_NO_SOFTWARE_VIDEO_ALERT, false)) {
      return true;
    }
    String info;
    switch (softwareVideo.reason) {
      case START_FAILED:
        info = Lang.getString(R.string.SoftwareVideoStartFailed);
        break;
      case DECODING_FAILED:
        info = Lang.getString(R.string.SoftwareVideoDecodingFailed);
        break;
      default:
        info = Lang.getString(R.string.SoftwareVideoUnsupported, softwareVideo.getFormatName());
        break;
    }
    return showVideoAlert(
      item,
      cell,
      info,
      Collections.emptyList(),
      softwareVideo::describe,
      softwareVideo.error,
      true
    );
  }

  @Override
  public void onCanSeekChanged (MediaItem item, boolean canSeek) {
    if (stack.getCurrent() == item && videoSliderView != null) {
      videoSliderView.setSlideEnabled(canSeek);
    }
  }

  @Override
  public void onSeekProgress (MediaItem item, long nowMs, long durationMs, float progress) {
    if (stack.getCurrent() == item && videoSliderView != null) {
      videoSliderView.updateSeek(nowMs, durationMs, progress);
    }
  }

  @Override
  public void onSeekSecondaryProgress (MediaItem item, float offset, float progress) {
    if (stack.getCurrent() == item && videoSliderView != null) {
      videoSliderView.updateSecondarySeek(offset, progress);
    }
  }

  // TGx101 player: speed (remembered) and the child lock

  private static final float[] TGX101_SPEEDS = {.5f, .75f, 1f, 1.25f, 1.5f, 2f};

  private void tgx101ChooseSpeed () {
    int[] ids = new int[TGX101_SPEEDS.length];
    String[] names = new String[TGX101_SPEEDS.length];
    float current = Settings.instance().tgx101PlayerSpeed();
    for (int i = 0; i < ids.length; i++) {
      ids[i] = i + 1;
      float speed = TGX101_SPEEDS[i];
      names[i] = (speed == (int) speed ? Integer.toString((int) speed) : Float.toString(speed)) + "×" + (speed == current ? "  ✓" : "");
    }
    showOptions(Lang.getString(R.string.Tgx101PlayerSpeed), ids, names, null, null, (itemView, id) -> {
      float speed = TGX101_SPEEDS[id - 1];
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: speed " + speed + "×");
      Settings.instance().setTgx101PlayerSpeed(speed);
      mediaView.tgx101SetSpeed(speed);
      tgx101SpeedItem = stack.getCurrent(); // the speed belongs to this video: the next one starts at 1× unless it is kept
      if (videoSliderView != null) videoSliderView.setTgx101Speed(speed);
      tgx101RefreshSettings();
      return true;
    }, getForcedTheme());
  }

  private @Nullable View tgx101LockView;

  private boolean tgx101Locked () {
    return tgx101LockView != null;
  }

  private void tgx101SetLocked (boolean locked) {
    if (locked == tgx101Locked()) return;
    org.thunderdog.challegram.Tgx101Diag.mark("player: child lock " + (locked ? "on" : "off"));
    if (videoSliderView != null) videoSliderView.setTgx101Locked(locked, true);
    if (locked) {
      tgx101LockView = Tgx101PlayerLock.create(context, new Tgx101PlayerLock.Delegate() {
        @Override
        public boolean getLockCenter (int[] outRawXY) {
          return videoSliderView != null && headerVisible.getValue() && videoSliderView.tgx101GetLockCenter(outRawXY);
        }

        @Override
        public boolean getPauseCenter (int[] outRawXY) {
          return videoSliderView != null && headerVisible.getValue() && videoSliderView.tgx101GetPauseCenter(outRawXY);
        }

        @Override
        public void onPlayPause () {
          mediaView.tgx101PlayPause();
        }

        @Override
        public void onUnlock () {
          tgx101SetLocked(false);
        }

        @Override
        public void onTap () {
          org.thunderdog.challegram.Tgx101Diag.mark("player: tap while locked → controls");
          if (!headerVisible.getValue()) toggleHeaderVisibility();
          tgx101ScheduleLockedHide();
        }
      });
      contentView.addView(tgx101LockView);
      tgx101SetSystemBarsLocked(true);
      tgx101ScheduleLockedHide();
    } else {
      contentView.removeCallbacks(tgx101HideLockedControls);
      contentView.removeView(tgx101LockView);
      tgx101LockView = null;
      tgx101SetSystemBarsLocked(false);
      if (!headerVisible.getValue()) toggleHeaderVisibility();
    }
  }

  // The controls hide by themselves 3.2 s after the last touch — while a video plays, and always under the lock.
  // The count starts when the finger is lifted: a held lock (its 2 s ring) never loses its controls.
  private final Runnable tgx101HideLockedControls = () -> {
    if (isDestroyed() || this.popupView == null || !this.popupView.isBoundWindowShowing()) return; // the viewer is closed already
    if (headerVisible.getValue() && tgx101CanAutoHide() && !tgx101GuideOpen()) {
      org.thunderdog.challegram.Tgx101Diag.mark("player: controls hidden after 3.2 s");
      toggleHeaderVisibility();
    }
  };

  private boolean tgx101GuideOpen () {
    return tgx101GuideView != null;
  }

  private boolean tgx101CanAutoHide () {
    if (mode != MODE_MESSAGES) return false;
    MediaItem item = stack != null ? stack.getCurrent() : null;
    return tgx101Locked() || (isPlayingVideo && item != null && item.isVideo() && !item.isGifType());
  }

  private void tgx101ScheduleLockedHide () {
    contentView.removeCallbacks(tgx101HideLockedControls);
    contentView.postDelayed(tgx101HideLockedControls, 3200); // (user 2026-11-01) 3.5 s; (2026-11-13 «сделай время меньше на 0.3») 3.2 s
  }

  private void tgx101TouchActivity (MotionEvent e) {
    if (contentView == null || mode != MODE_MESSAGES) return;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        contentView.removeCallbacks(tgx101HideLockedControls); // a finger is down: nothing hides
        break;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        tgx101ScheduleLockedHide();
        break;
    }
  }

  /**
   * The «home» swipe still works under the lock, but protected: the system bars are hidden, the first swipe from the
   * edge only shows them, the second one goes home.
   */
  /** The system bars are hidden under the lock only in landscape (user's choice); in portrait they stay as usual */
  private void tgx101SetSystemBarsLocked (boolean locked) {
    boolean landscape = context.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    context.setTgx101ImmersiveLock(locked && landscape);
  }

  /** The screen turned while locked: hide / show the system bars for the new orientation */
  public void tgx101OnOrientationChanged () {
    if (tgx101Locked()) tgx101SetSystemBarsLocked(true);
    // the caption collapses again after a turn (in landscape it covered the whole video, user 2026-10-03)
    tgx101StopCaption();
    if (captionView != null) captionView.post(this::tgx101ApplyCaptionHeight);
  }


  private void tgx101UpdateNav () {
    if (videoSliderView != null && mediaView != null && mode == MODE_MESSAGES) {
      videoSliderView.setTgx101Nav(mediaView.hasPrevious(), mediaView.hasNext(), v -> {
        org.thunderdog.challegram.Tgx101Diag.mark("player: ‹ previous");
        mediaView.tgx101Page(false);
      }, v -> {
        org.thunderdog.challegram.Tgx101Diag.mark("player: › next");
        mediaView.tgx101Page(true);
      });
    }
  }

  // Sleep timer: the video pauses after the chosen time (for this viewer only)

  private long tgx101SleepAt;
  private final Runnable tgx101SleepAction = () -> {
    tgx101SleepAt = 0;
    org.thunderdog.challegram.Tgx101Diag.mark("player: sleep timer — paused");
    mediaView.pauseIfPlaying();
  };

  private void tgx101ChooseSleepTimer () {
    final int[] minutes = {0, 15, 30, 45, 60};
    int[] ids = {1, 2, 3, 4, 5};
    String[] names = new String[minutes.length];
    for (int i = 0; i < minutes.length; i++) {
      names[i] = minutes[i] == 0 ? Lang.getString(R.string.Tgx101Off) : Lang.getString(R.string.Tgx101Minutes, minutes[i]);
    }
    showOptions(Lang.getString(R.string.Tgx101PlayerSleep), ids, names, null, null, (itemView, id) -> {
      int value = minutes[id - 1];
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: sleep timer " + value + " min");
      contentView.removeCallbacks(tgx101SleepAction);
      if (value == 0) {
        tgx101SleepAt = 0;
      } else {
        tgx101SleepAt = android.os.SystemClock.uptimeMillis() + value * 60000L;
        contentView.postDelayed(tgx101SleepAction, value * 60000L);
      }
      tgx101RefreshSettings();
      return true;
    }, getForcedTheme());
  }

  /** Each player gesture on / off in one window with check boxes (no menu reopening on every tap); saved by «Done» */
  private void tgx101ChooseGestures () {
    Settings settings = Settings.instance();
    final int[] ids = {R.id.btn_tgx101GestureSeek, R.id.btn_tgx101GestureBrightness, R.id.btn_tgx101GestureVolume, R.id.btn_tgx101GestureSpeed, R.id.btn_tgx101GestureDoubleTapZoom};
    final int[] gestures = {Settings.GESTURE_SEEK, Settings.GESTURE_BRIGHTNESS, Settings.GESTURE_VOLUME, Settings.GESTURE_SPEED, Settings.GESTURE_DOUBLE_TAP_ZOOM};
    final int[] names = {R.string.Tgx101GestureSeek, R.string.Tgx101GestureBrightness, R.string.Tgx101GestureVolume, R.string.Tgx101GestureSpeed, R.string.Tgx101GestureDoubleTapZoom};
    ListItem[] items = new ListItem[ids.length];
    for (int i = 0; i < ids.length; i++) {
      items[i] = new ListItem(ListItem.TYPE_CHECKBOX_OPTION, ids[i], 0, names[i], settings.tgx101PlayerGesture(gestures[i]));
    }
    showSettings(new SettingsWrapBuilder(R.id.btn_tgx101PlayerGestures)
      .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, R.string.Tgx101PlayerGesturesHint))
      .setRawItems(items)
      .setSaveStr(R.string.Done)
      .setIntDelegate((id, result) -> {
        for (int i = 0; i < ids.length; i++) {
          boolean on = result.get(ids[i]) != 0;
          settings.setTgx101PlayerGesture(gestures[i], on);
        }
        tgx101RefreshSettings();
        org.thunderdog.challegram.Tgx101Diag.mark("player settings: gestures seek " + settings.tgx101PlayerGesture(Settings.GESTURE_SEEK) + " brightness " + settings.tgx101PlayerGesture(Settings.GESTURE_BRIGHTNESS) + " volume " + settings.tgx101PlayerGesture(Settings.GESTURE_VOLUME) + " 2× " + settings.tgx101PlayerGesture(Settings.GESTURE_SPEED));
      }));
  }

  private void tgx101ChooseSeekStep () {
    final int[] steps = {5, 10, 15, 30};
    int current = Settings.instance().tgx101PlayerSeekStep();
    int[] ids = {1, 2, 3, 4};
    String[] names = new String[steps.length];
    for (int i = 0; i < steps.length; i++) {
      names[i] = Lang.getString(R.string.Tgx101Seconds, steps[i]) + (steps[i] == current ? "  ✓" : "");
    }
    showOptions(Lang.getString(R.string.Tgx101PlayerSeekStep), ids, names, null, null, (itemView, id) -> {
      Settings.instance().setTgx101PlayerSeekStep(steps[id - 1]);
      tgx101RefreshSettings();
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: seek step " + steps[id - 1] + " s");
      return true;
    }, getForcedTheme());
  }

  private @Nullable View tgx101GuideView;

  private void tgx101ShowGuide () {
    if (tgx101GuideView != null) return;
    tgx101GuideView = Tgx101PlayerGuide.show(context, this::tgx101CloseGuide);
    contentView.addView(tgx101GuideView);
  }

  private boolean tgx101CloseGuide () {
    if (tgx101GuideView == null) return false;
    contentView.removeView(tgx101GuideView);
    tgx101GuideView = null;
    return true;
  }

  // Player settings (variant A): a panel on the right over the whole height in landscape, from the bottom in portrait;
  // a title with ✕, rows with values (a tap opens the list) and switches (toggle in place). Back or a tap aside closes.

  private @Nullable View tgx101SettingsView;

  // TGx101: the speed chip opens a short list of speeds right above it (not the whole settings panel, user 2026-10-03)
  private @Nullable View tgx101SpeedPopup;

  private void tgx101ShowSpeedPopup (View anchor) {
    if (tgx101SpeedPopup != null) {
      tgx101CloseSpeedPopup();
      return;
    }
    org.thunderdog.challegram.Tgx101Diag.mark("player: speed list opened");
    android.widget.FrameLayout wrap = new android.widget.FrameLayout(context);
    wrap.setOnClickListener(v -> tgx101CloseSpeedPopup());
    androidx.core.view.ViewCompat.setTranslationZ(wrap, Screen.dp(30f));
    LinearLayout list = new LinearLayout(context);
    list.setOrientation(LinearLayout.VERTICAL);
    list.setClickable(true);
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(0xf0161c22);
    bg.setCornerRadius(Screen.dp(16f));
    list.setBackground(bg);
    list.setPadding(0, Screen.dp(6f), 0, Screen.dp(6f));
    float current = Settings.instance().tgx101PlayerSpeed();
    for (int i = TGX101_SPEEDS.length - 1; i >= 0; i--) { // fastest on top, like a scale
      float speed = TGX101_SPEEDS[i];
      android.widget.TextView row = new android.widget.TextView(context);
      row.setText((speed == (int) speed ? Integer.toString((int) speed) : Float.toString(speed)) + "×");
      row.setGravity(Gravity.CENTER);
      row.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
      row.setTypeface(speed == current ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
      row.setTextColor(speed == current ? 0xff5fb3ff : 0xffffffff);
      org.thunderdog.challegram.support.RippleSupport.setTransparentWhiteSelector(row);
      row.setOnClickListener(v -> {
        org.thunderdog.challegram.Tgx101Diag.mark("player: speed " + speed + "×");
        Settings.instance().setTgx101PlayerSpeed(speed);
        mediaView.tgx101SetSpeed(speed);
        tgx101SpeedItem = stack.getCurrent(); // the speed belongs to this video: the next one starts at 1× unless it is kept
        if (videoSliderView != null) videoSliderView.setTgx101Speed(speed);
        tgx101CloseSpeedPopup();
      });
      list.addView(row, new LinearLayout.LayoutParams(Screen.dp(84f), Screen.dp(42f)));
    }
    int[] anchorPos = new int[2], contentPos = new int[2];
    anchor.getLocationInWindow(anchorPos);
    contentView.getLocationInWindow(contentPos);
    int width = Screen.dp(84f);
    android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.LEFT | Gravity.BOTTOM);
    int left = anchorPos[0] - contentPos[0] + anchor.getWidth() / 2 - width / 2;
    params.leftMargin = Math.max(Screen.dp(8f), Math.min(left, contentView.getWidth() - width - Screen.dp(8f)));
    params.bottomMargin = contentView.getHeight() - (anchorPos[1] - contentPos[1]) + Screen.dp(4f);
    wrap.addView(list, params);
    // a light pop from the chip
    list.setAlpha(0f);
    list.setScaleX(.9f);
    list.setScaleY(.9f);
    list.post(() -> {
      list.setPivotX(list.getWidth() / 2f);
      list.setPivotY(list.getHeight());
      list.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(140).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
    });
    tgx101SpeedPopup = wrap;
    contentView.addView(wrap);
  }

  private void tgx101CloseSpeedPopup () {
    View popup = tgx101SpeedPopup;
    if (popup == null) return;
    tgx101SpeedPopup = null;
    View list = ((ViewGroup) popup).getChildAt(0);
    popup.setClickable(false);
    list.animate().cancel();
    list.animate().alpha(0f).scaleX(.9f).scaleY(.9f).setDuration(110).withEndAction(() -> contentView.removeView(popup)).start();
  }
  private @Nullable LinearLayout tgx101SettingsRows;
  private @Nullable android.widget.TextView tgx101SettingsTitle;
  private @Nullable View tgx101SettingsBack;
  private @Nullable View tgx101SettingsClose;
  private static final int PAGE_MAIN = 0, PAGE_SPEED = 1, PAGE_GESTURES = 2, PAGE_STEP = 3, PAGE_SLEEP = 4, PAGE_ORIENTATION = 5, PAGE_CHAPTERS = 6,
    PAGE_PLAYBACK = 7, PAGE_CONTROL = 8, PAGE_PICTURE = 9, PAGE_SUBTITLES = 10;

  /** TGx101 (user 2026-11-27 22:16 «слишком большая простыня — раскидать по мини-пунктам… с кнопкой «Назад»; тап рядом
   *  возвращает предыдущее меню»): where Back (the arrow, the system Back, a tap beside the panel) goes from a page */
  private static int tgx101ParentPage (int page) {
    switch (page) {
      case PAGE_GESTURES: case PAGE_STEP: return PAGE_CONTROL;
      case PAGE_ORIENTATION: return PAGE_PICTURE;
      default: return PAGE_MAIN;
    }
  }

  private static int tgx101PageDepth (int page) {
    return page == PAGE_MAIN ? 0 : tgx101ParentPage(page) == PAGE_MAIN ? 1 : 2;
  }
  private int tgx101SettingsPage = PAGE_MAIN;

  /** The panel shows a list on its own page instead of a separate full-screen menu */
  private static final int TGX101_PICK_SUBTITLES = 0x5ab7;

  /** An .srt / .vtt / .ass file from the phone, merged with the playing video */
  private void tgx101PickSubtitles () {
    android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
    intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);
    intent.setType("*/*");
    context().putActivityResultHandler(TGX101_PICK_SUBTITLES, (requestCode, resultCode, data) -> {
      if (resultCode != android.app.Activity.RESULT_OK || data == null || data.getData() == null) return;
      android.net.Uri uri = data.getData();
      String name = uri.getLastPathSegment();
      try (android.database.Cursor cursor = context().getContentResolver().query(uri, new String[] {android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
        if (cursor != null && cursor.moveToFirst()) name = cursor.getString(0);
      } catch (Throwable ignored) { }
      if (!mediaView.tgx101LoadSubtitles(uri, name)) {
        UI.showToast(R.string.Tgx101SubtitlesFailed, android.widget.Toast.LENGTH_SHORT);
      }
    });
    try {
      context().startActivityForResult(intent, TGX101_PICK_SUBTITLES);
    } catch (Throwable t) {
      UI.showToast(R.string.Tgx101SubtitlesFailed, android.widget.Toast.LENGTH_SHORT);
    }
  }

  private void tgx101OpenSettingsPage (int page) {
    if (tgx101SettingsView == null) {
      tgx101ShowPlayerSettings();
    }
    tgx101SettingsPage = page;
    tgx101RefreshSettings();
  }

  /** the panel swiped down: it goes on down from where the finger left it */
  private void tgx101SwipeAwaySettings (View panel) {
    if (tgx101SettingsView == null) return;
    View closing = tgx101SettingsView;
    closing.setClickable(false);
    org.thunderdog.challegram.Tgx101Diag.mark("player: settings swiped away");
    closing.animate().alpha(0f).setDuration(180).start();
    panel.animate().translationY(panel.getHeight()).setDuration(200).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR)
      .withEndAction(() -> contentView.removeView(closing)).start();
    tgx101SettingsView = null;
    tgx101SettingsRows = null;
    tgx101SettingsPage = PAGE_MAIN;
  }

  private boolean tgx101CloseSettings () {
    if (tgx101SettingsView == null) return false;
    // TGx101: a light slide out (user 2026-10-03: windows of the player open and close smoothly)
    View closing = tgx101SettingsView;
    closing.setClickable(false);
    View panel = ((ViewGroup) closing).getChildAt(0);
    boolean landscape = context.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    closing.animate().alpha(0f).setDuration(150).start();
    panel.animate().translationX(landscape ? Screen.dp(36f) : 0).translationY(landscape ? 0 : Screen.dp(36f)).setDuration(150)
      .setInterpolator(AnimatorUtils.ACCELERATE_INTERPOLATOR).withEndAction(() -> contentView.removeView(closing)).start();
    tgx101SettingsView = null;
    tgx101SettingsRows = null;
    tgx101SettingsPage = PAGE_MAIN;
    return true;
  }

  private void tgx101RefreshSettings () {
    if (tgx101SettingsRows == null) return;
    String[] titles = {Lang.getString(R.string.Tgx101PlayerSettings), Lang.getString(R.string.Tgx101PlayerSpeed), Lang.getString(R.string.Tgx101PlayerGestures), Lang.getString(R.string.Tgx101PlayerSeekStep), Lang.getString(R.string.Tgx101PlayerSleep), Lang.getString(R.string.Tgx101Orientation), Lang.getString(R.string.Tgx101PlayerChapters),
      Lang.getString(R.string.Tgx101PlayerPagePlayback), Lang.getString(R.string.Tgx101PlayerPageControl), Lang.getString(R.string.Tgx101PlayerPagePicture), Lang.getString(R.string.Tgx101Subtitles)};
    if (tgx101SettingsTitle != null) tgx101SettingsTitle.setText(titles[tgx101SettingsPage]);
    if (tgx101SettingsBack != null) tgx101SettingsBack.setVisibility(tgx101SettingsPage == PAGE_MAIN ? View.GONE : View.VISIBLE);
    // (user 2026-12-08 22:42 «в этих меню крестика быть не должно»): an inner page has only ← — the ✕ is on the first page
    if (tgx101SettingsClose != null) tgx101SettingsClose.setVisibility(tgx101SettingsPage == PAGE_MAIN ? View.VISIBLE : View.GONE);
    if (tgx101SettingsPage == PAGE_MAIN) {
      tgx101FillSettingsRows(tgx101SettingsRows);
    } else if (tgx101SettingsPage >= PAGE_PLAYBACK) {
      tgx101FillSettingsGroup(tgx101SettingsRows, tgx101SettingsPage);
    } else {
      tgx101FillSettingsPage(tgx101SettingsRows, tgx101SettingsPage);
    }
    // a page change fades in (the rows used to be swapped in a single frame); a switch flipped on the same page doesn't —
    // the whole list blinked out and back at every tap (user video 2026-10-29 16:48 «смотри, как мигает меню плеера»)
    if (tgx101ShownSettingsPage != tgx101SettingsPage || tgx101ShownSettingsRows != tgx101SettingsRows) {
      // a page deeper comes in from the right, a page back from the left — a short slide with the fade
      int from = tgx101ShownSettingsRows == tgx101SettingsRows && tgx101ShownSettingsPage >= 0
        ? Integer.signum(tgx101PageDepth(tgx101SettingsPage) - tgx101PageDepth(tgx101ShownSettingsPage)) : 0;
      tgx101SettingsRows.animate().cancel();
      tgx101SettingsRows.setAlpha(0f);
      tgx101SettingsRows.setTranslationX(Screen.dp(28f) * from * (Lang.rtl() ? -1 : 1));
      tgx101SettingsRows.animate().alpha(1f).translationX(0f).setDuration(200).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
    }
    tgx101ShownSettingsPage = tgx101SettingsPage;
    tgx101ShownSettingsRows = tgx101SettingsRows;
  }

  private int tgx101ShownSettingsPage = -1;
  private @Nullable LinearLayout tgx101ShownSettingsRows;

  private void tgx101FillSettingsPage (LinearLayout rows, int page) {
    rows.removeAllViews();
    Settings settings = Settings.instance();
    switch (page) {
      case PAGE_CHAPTERS: {
        long[] chapterStarts = tgx101ChapterStarts;
        String[] chapterTitles = tgx101ChapterTitles;
        if (chapterStarts == null || chapterTitles == null) break;
        MediaCellView cell = mediaView.getBaseCell();
        long now = cell != null ? cell.tgx101TimeNow() : 0;
        int current = 0;
        for (int i = 0; i < chapterStarts.length; i++) if (chapterStarts[i] <= now) current = i;
        for (int i = 0; i < chapterStarts.length; i++) {
          final long start = chapterStarts[i];
          tgx101ChoiceRow(rows, Strings.buildDuration(start / 1000) + "   " + chapterTitles[i], i == current, () -> {
            tgx101SeekTo(start);
            tgx101CloseSettings();
          });
        }
        break;
      }
      case PAGE_SPEED: {
        float current = settings.tgx101PlayerSpeed();
        for (float speed : TGX101_SPEEDS) {
          String name = (speed == (int) speed ? Integer.toString((int) speed) : Float.toString(speed)) + "×";
          tgx101ChoiceRow(rows, name, speed == current, () -> {
            org.thunderdog.challegram.Tgx101Diag.mark("player settings: speed " + speed + "×");
            settings.setTgx101PlayerSpeed(speed);
            mediaView.tgx101SetSpeed(speed);
            tgx101SpeedItem = stack.getCurrent(); // the speed belongs to this video: the next one starts at 1× unless it is kept
            if (videoSliderView != null) videoSliderView.setTgx101Speed(speed);
            tgx101SettingsPage = tgx101ParentPage(tgx101SettingsPage);
            tgx101RefreshSettings();
          });
        }
        break;
      }
      case PAGE_GESTURES: {
        final int[] gestures = {Settings.GESTURE_SEEK, Settings.GESTURE_BRIGHTNESS, Settings.GESTURE_VOLUME, Settings.GESTURE_SPEED, Settings.GESTURE_DOUBLE_TAP_ZOOM};
        final int[] names = {R.string.Tgx101GestureSeek, R.string.Tgx101GestureBrightness, R.string.Tgx101GestureVolume, R.string.Tgx101GestureSpeed, R.string.Tgx101GestureDoubleTapZoom};
        final int[] icons = {R.drawable.baseline_swap_horiz_24, R.drawable.baseline_brightness_5_24, R.drawable.baseline_volume_up_24, R.drawable.baseline_fast_forward_24, R.drawable.baseline_zoom_in_24};
        for (int i = 0; i < gestures.length; i++) {
          final int gesture = gestures[i];
          tgx101SettingsRow(rows, icons[i], Lang.getString(names[i]), null, settings.tgx101PlayerGesture(gesture) ? 1 : 0, () -> {
            settings.setTgx101PlayerGesture(gesture, !settings.tgx101PlayerGesture(gesture));
            org.thunderdog.challegram.Tgx101Diag.mark("player settings: gesture " + gesture + " " + settings.tgx101PlayerGesture(gesture));
            tgx101RefreshSettings();
          });
        }
        break;
      }
      case PAGE_STEP: {
        int current = settings.tgx101PlayerSeekStep();
        for (int step : new int[] {5, 10, 15, 30}) {
          tgx101ChoiceRow(rows, Lang.getString(R.string.Tgx101Seconds, step), step == current, () -> {
            settings.setTgx101PlayerSeekStep(step);
            org.thunderdog.challegram.Tgx101Diag.mark("player settings: seek step " + step + " s");
            tgx101SettingsPage = tgx101ParentPage(tgx101SettingsPage);
            tgx101RefreshSettings();
          });
        }
        break;
      }
      case PAGE_SLEEP: {
        long left = tgx101SleepAt > 0 ? (tgx101SleepAt - android.os.SystemClock.uptimeMillis()) / 60000 : -1;
        for (int minutes : new int[] {0, 15, 30, 45, 60}) {
          tgx101ChoiceRow(rows, minutes == 0 ? Lang.getString(R.string.Tgx101Off) : Lang.getString(R.string.Tgx101Minutes, minutes), minutes == 0 ? tgx101SleepAt == 0 : false, () -> {
            org.thunderdog.challegram.Tgx101Diag.mark("player settings: sleep timer " + minutes + " min");
            contentView.removeCallbacks(tgx101SleepAction);
            if (minutes == 0) {
              tgx101SleepAt = 0;
            } else {
              tgx101SleepAt = android.os.SystemClock.uptimeMillis() + minutes * 60000L;
              contentView.postDelayed(tgx101SleepAction, minutes * 60000L);
            }
            tgx101SettingsPage = tgx101ParentPage(tgx101SettingsPage);
            tgx101RefreshSettings();
          });
        }
        break;
      }
      case PAGE_ORIENTATION: {
        final boolean photo = tgx101CurrentIsPhoto();
        int current = photo ? settings.tgx101PhotoOrientation() : settings.tgx101PlayerOrientation();
        int[] modes = {Settings.PLAYER_ORIENTATION_SYSTEM, Settings.PLAYER_ORIENTATION_AUTO, Settings.PLAYER_ORIENTATION_PORTRAIT};
        int[] names = {R.string.Tgx101OrientationSystem, R.string.Tgx101OrientationAuto, R.string.Tgx101OrientationPortrait};
        for (int i = 0; i < modes.length; i++) {
          final int mode = modes[i];
          tgx101ChoiceRow(rows, Lang.getString(names[i]), mode == current, () -> {
            if (photo) settings.setTgx101PhotoOrientation(mode);
            else settings.setTgx101PlayerOrientation(mode);
            org.thunderdog.challegram.Tgx101Diag.mark("player settings: orientation " + mode);
            tgx101ApplyOrientation();
            tgx101SettingsPage = tgx101ParentPage(tgx101SettingsPage);
            tgx101RefreshSettings();
          });
        }
        break;
      }
    }
  }

  private void tgx101ChoiceRow (LinearLayout rows, String name, boolean selected, Runnable onClick) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(18f), 0, Screen.dp(18f), 0);
    android.graphics.drawable.StateListDrawable pressed = new android.graphics.drawable.StateListDrawable();
    pressed.addState(new int[] {android.R.attr.state_pressed}, new android.graphics.drawable.ColorDrawable(0x1affffff));
    row.setBackground(pressed);
    row.setOnClickListener(v -> onClick.run());
    android.widget.TextView text = new android.widget.TextView(context);
    text.setText(name);
    text.setTextColor(selected ? 0xff8fb3d9 : 0xffffffff);
    text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
    row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    if (selected) {
      android.widget.TextView check = new android.widget.TextView(context);
      check.setText("✓");
      check.setTextColor(0xff8fb3d9);
      check.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 17f);
      row.addView(check);
    }
    rows.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(46f)));
  }

  private void tgx101ShowPlayerSettings () {
    org.thunderdog.challegram.Tgx101Diag.mark("player: settings opened");
    if (tgx101SettingsView != null) return;
    boolean landscape = context.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    android.widget.FrameLayout wrap = new android.widget.FrameLayout(context);
    wrap.setBackgroundColor(0x59000000);
    wrap.setOnClickListener(v -> { // a tap beside the panel: one page back, or closed from the first one
      if (tgx101SettingsPage != PAGE_MAIN) {
        tgx101SettingsPage = tgx101ParentPage(tgx101SettingsPage);
        tgx101RefreshSettings();
      } else {
        tgx101CloseSettings();
      }
    });
    androidx.core.view.ViewCompat.setTranslationZ(wrap, Screen.dp(30f));

    // TGx101 (user 2026-11-13 «настройки плеера должны смахиваться свайпом сверху вниз»): in portrait the panel follows a
    // finger moving down (from its header, or from its list when the list is at its top) and goes past a quarter of its height
    // or on a quick flick; otherwise it springs back
    final android.widget.ScrollView[] scrollRef = new android.widget.ScrollView[1];
    LinearLayout panel = new LinearLayout(context) {
      private float downX, downY, lastY;
      private long lastT;
      private float velocity;
      private boolean dragging;
      private final int slop = android.view.ViewConfiguration.get(context).getScaledTouchSlop();

      private boolean canDrag () {
        return !landscape && (scrollRef[0] == null || !scrollRef[0].canScrollVertically(-1));
      }

      @Override
      public boolean onInterceptTouchEvent (android.view.MotionEvent e) {
        switch (e.getActionMasked()) {
          case android.view.MotionEvent.ACTION_DOWN:
            downX = e.getRawX();
            downY = lastY = e.getRawY();
            lastT = e.getEventTime();
            velocity = 0;
            dragging = false;
            sideways = false;
            velocityX = 0;
            break;
          case android.view.MotionEvent.ACTION_MOVE: {
            float dy = e.getRawY() - downY, dx = e.getRawX() - downX;
            if (!dragging && dy > slop && dy > Math.abs(dx) * 1.5f && canDrag()) {
              dragging = true;
              downY = e.getRawY();
              return true;
            }
            // (user 2026-11-28 «свайп назад по менюшке возвращает назад, вплоть до выхода из меню в само видео»): a swipe
            // towards the back side — the page follows the finger, past a quarter it goes one page back (closed from the first)
            float back = Lang.rtl() ? -dx : dx;
            if (!dragging && !sideways && back > slop && back > Math.abs(dy) * 1.5f) {
              sideways = true;
              downX = e.getRawX();
              lastX = downX;
              lastT = e.getEventTime();
              return true;
            }
            break;
          }
        }
        return false;
      }

      private boolean sideways;
      private float lastX, velocityX;

      private boolean onSideways (android.view.MotionEvent e) {
        View rowsView = tgx101SettingsRows;
        switch (e.getActionMasked()) {
          case android.view.MotionEvent.ACTION_MOVE: {
            float x = e.getRawX();
            long dt = Math.max(1, e.getEventTime() - lastT);
            velocityX = (x - lastX) / dt * 1000f * (Lang.rtl() ? -1 : 1);
            lastX = x;
            lastT = e.getEventTime();
            float d = Math.max(0f, (x - downX) * (Lang.rtl() ? -1 : 1));
            boolean closes = tgx101SettingsPage == PAGE_MAIN;
            View moving = closes ? this : rowsView;
            if (moving != null) {
              moving.setTranslationX(d * (Lang.rtl() ? -1 : 1));
              if (!closes) moving.setAlpha(1f - Math.min(.7f, d / Math.max(1f, getWidth())));
            }
            if (closes) {
              View wrapView = (View) getParent();
              if (wrapView != null) wrapView.setAlpha(1f - Math.min(.6f, d / Math.max(1f, getWidth()) * .8f));
            }
            return true;
          }
          case android.view.MotionEvent.ACTION_UP:
          case android.view.MotionEvent.ACTION_CANCEL: {
            sideways = false;
            boolean closes = tgx101SettingsPage == PAGE_MAIN;
            View moving = closes ? this : rowsView;
            float d = moving != null ? Math.abs(moving.getTranslationX()) : 0f;
            boolean go = e.getActionMasked() == android.view.MotionEvent.ACTION_UP && (d > getWidth() * .25f || velocityX > Screen.dp(700f));
            if (go && closes) {
              org.thunderdog.challegram.Tgx101Diag.mark("player: settings swiped away sideways");
              tgx101CloseSettings();
            } else if (go) {
              if (moving != null) { moving.setTranslationX(0f); moving.setAlpha(1f); }
              tgx101SettingsPage = tgx101ParentPage(tgx101SettingsPage);
              tgx101RefreshSettings();
            } else if (moving != null) {
              moving.animate().translationX(0f).alpha(1f).setDuration(180).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
              View wrapView = (View) getParent();
              if (closes && wrapView != null) wrapView.animate().alpha(1f).setDuration(180).start();
            }
            return true;
          }
        }
        return true;
      }

      @Override
      public boolean onTouchEvent (android.view.MotionEvent e) {
        if (sideways) return onSideways(e);
        switch (e.getActionMasked()) {
          case android.view.MotionEvent.ACTION_DOWN:
            downX = e.getRawX();
            downY = lastY = e.getRawY();
            lastT = e.getEventTime();
            velocity = 0;
            dragging = canDrag();
            sideways = false;
            return true;
          case android.view.MotionEvent.ACTION_MOVE: {
            if (!dragging) return true;
            float y = e.getRawY();
            long dt = Math.max(1, e.getEventTime() - lastT);
            velocity = (y - lastY) / dt * 1000f;
            lastY = y;
            lastT = e.getEventTime();
            float dy = Math.max(0f, y - downY);
            setTranslationY(dy);
            View wrapView = (View) getParent();
            if (wrapView != null) wrapView.setAlpha(1f - Math.min(.6f, dy / Math.max(1f, getHeight()) * .8f));
            return true;
          }
          case android.view.MotionEvent.ACTION_UP:
          case android.view.MotionEvent.ACTION_CANCEL: {
            if (!dragging) return true;
            dragging = false;
            float dy = getTranslationY();
            if (dy > getHeight() * .25f || velocity > Screen.dp(900f)) {
              tgx101SwipeAwaySettings(this);
            } else {
              animate().translationY(0).setDuration(180).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
              View wrapView = (View) getParent();
              if (wrapView != null) wrapView.animate().alpha(1f).setDuration(180).start();
            }
            return true;
          }
        }
        return super.onTouchEvent(e);
      }
    };
    panel.setOrientation(LinearLayout.VERTICAL);
    panel.setClickable(true);
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(0xf5161c22);
    float r = Screen.dp(20f);
    bg.setCornerRadii(landscape ? new float[] {r, r, 0, 0, 0, 0, r, r} : new float[] {r, r, r, r, 0, 0, 0, 0});
    panel.setBackground(bg);
    // TGx101 (4PDA 23.10 «в книжной ориентации плеер выходит за рабочее пространство», с кнопками навигации): the panel
    // keeps clear of the navigation bar — under it at the bottom, beside it in landscape
    int tgx101NavBottom = 0, tgx101NavRight = 0;
    androidx.core.view.WindowInsetsCompat tgx101Insets = androidx.core.view.ViewCompat.getRootWindowInsets(contentView);
    if (tgx101Insets != null) {
      androidx.core.graphics.Insets nav = tgx101Insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars());
      tgx101NavBottom = nav.bottom;
      tgx101NavRight = nav.right;
    }
    panel.setPadding(0, Screen.dp(6f), landscape ? tgx101NavRight : 0, Screen.dp(landscape ? 6f : 16f) + tgx101NavBottom);

    LinearLayout header = new LinearLayout(context);
    header.setOrientation(LinearLayout.HORIZONTAL);
    header.setGravity(Gravity.CENTER_VERTICAL);
    header.setPadding(Screen.dp(12f), Screen.dp(6f), Screen.dp(12f), Screen.dp(6f));
    // (user 2026-12-08 «крестик перемести на правую сторону, слова — на место старого места крестика»): the title from
    // the left edge, the back arrow and the ✕ at the right end
    android.widget.ImageView close = new android.widget.ImageView(context);
    close.setImageResource(R.drawable.baseline_close_24);
    close.setColorFilter(0xffffffff);
    close.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    android.graphics.drawable.GradientDrawable closeBg = new android.graphics.drawable.GradientDrawable();
    closeBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
    closeBg.setColor(0x1fffffff);
    close.setBackground(closeBg);
    close.setContentDescription(Lang.getString(R.string.Cancel));
    close.setOnClickListener(v -> tgx101CloseSettings());
    android.widget.TextView title = new android.widget.TextView(context);
    title.setPadding(0, 0, 0, 0);
    tgx101SettingsTitle = title;
    title.setText(Lang.getString(R.string.Tgx101PlayerSettings));
    title.setTextColor(0xffffffff);
    title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
    title.setTypeface(Fonts.getRobotoMedium());
    header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    android.widget.ImageView back = new android.widget.ImageView(context);
    back.setImageResource(R.drawable.baseline_arrow_back_24);
    back.setRotation(0f); // (user 2026-11-28 «стрелку и крестик поменяй местами»): the ✕ on the left, the arrow on the right
    back.setColorFilter(0xffffffff);
    back.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    back.setOnClickListener(v -> {
      tgx101SettingsPage = tgx101ParentPage(tgx101SettingsPage);
      tgx101RefreshSettings();
    });
    back.setVisibility(View.GONE);
    header.addView(back, new LinearLayout.LayoutParams(Screen.dp(40f), Screen.dp(40f)));
    tgx101SettingsBack = back;
    header.addView(close, new LinearLayout.LayoutParams(Screen.dp(34f), Screen.dp(34f)));
    tgx101SettingsClose = close;
    panel.addView(header);

    android.widget.ScrollView scroll = new android.widget.ScrollView(context);
    scrollRef[0] = scroll;
    LinearLayout rows = new LinearLayout(context);
    rows.setOrientation(LinearLayout.VERTICAL);
    scroll.addView(rows);
    panel.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, landscape ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT, landscape ? 1f : 0f));
    tgx101SettingsRows = rows;
    tgx101RefreshSettings();

    android.widget.FrameLayout.LayoutParams params;
    if (landscape) {
      params = new android.widget.FrameLayout.LayoutParams(Math.min(Screen.dp(360f), (int) (Screen.currentWidth() * .48f)), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT);
    } else {
      params = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    }
    wrap.addView(panel, params);
    tgx101SettingsView = wrap;
    contentView.addView(wrap);
    // TGx101: a light slide in from the edge the panel sits at
    wrap.setAlpha(0f);
    panel.setTranslationX(landscape ? Screen.dp(36f) : 0);
    panel.setTranslationY(landscape ? 0 : Screen.dp(36f));
    wrap.animate().alpha(1f).setDuration(160).start();
    panel.animate().translationX(0).translationY(0).setDuration(200).setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR).start();
  }

  private void tgx101FillSettingsRows (LinearLayout rows) {
    rows.removeAllViews();
    Settings settings = Settings.instance();
    float speed = settings.tgx101PlayerSpeed();
    String speedText = (speed == (int) speed ? Integer.toString((int) speed) : Float.toString(speed)) + "×";
    int gesturesOn = 0;
    for (int g : new int[] {Settings.GESTURE_SEEK, Settings.GESTURE_BRIGHTNESS, Settings.GESTURE_VOLUME, Settings.GESTURE_SPEED, Settings.GESTURE_DOUBLE_TAP_ZOOM}) {
      if (settings.tgx101PlayerGesture(g)) gesturesOn++;
    }
    String off = Lang.getString(R.string.Tgx101Off);
    tgx101SettingsRow(rows, R.drawable.baseline_fast_forward_24, Lang.getString(R.string.Tgx101PlayerSpeed), speedText, -1, () -> tgx101OpenSettingsPage(PAGE_SPEED));
    // (user 2026-11-27 22:16 «слишком большая простыня»): the rest in four pages of their own
    tgx101SettingsRow(rows, R.drawable.baseline_repeat_24, Lang.getString(R.string.Tgx101PlayerPagePlayback), "", -1, () -> tgx101OpenSettingsPage(PAGE_PLAYBACK));
    tgx101SettingsRow(rows, R.drawable.baseline_gesture_24, Lang.getString(R.string.Tgx101PlayerPageControl), "", -1, () -> tgx101OpenSettingsPage(PAGE_CONTROL));
    tgx101SettingsRow(rows, R.drawable.baseline_image_24, Lang.getString(R.string.Tgx101PlayerPagePicture), "", -1, () -> tgx101OpenSettingsPage(PAGE_PICTURE));
    tgx101SettingsRow(rows, R.drawable.baseline_file_caption_24, Lang.getString(R.string.Tgx101Subtitles), Lang.getString(settings.tgx101Subtitles() ? R.string.Tgx101On : R.string.Tgx101Off), -1, () -> tgx101OpenSettingsPage(PAGE_SUBTITLES));
    tgx101SettingsRow(rows, R.drawable.baseline_timer_16, Lang.getString(R.string.Tgx101PlayerSleep), tgx101SleepAt > 0 ? Lang.getString(R.string.Tgx101Minutes, (int) Math.max(1, (tgx101SleepAt - android.os.SystemClock.uptimeMillis() + 59999) / 60000)) : off, -1, () -> tgx101OpenSettingsPage(PAGE_SLEEP));
    // (user 2026-12-07 15:57 «в меню видео нет "Ответить"… "Поделиться" и "Ответить" вниз и выделить»): a video's bottom row is
    // the player — its «share» and «reply» stand at the menu's foot as two tinted buttons, apart from the settings above
    boolean canShare = mode != MODE_SECRET && tgx101BarCanDo(Tgx101ViewerBar.ACTION_SHARE);
    boolean canReply = mode == MODE_MESSAGES && tgx101BarCanDo(Tgx101ViewerBar.ACTION_REPLY);
    if (canShare || canReply) {
      View line = new View(context);
      line.setBackgroundColor(0x1fffffff);
      LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f)));
      lineParams.topMargin = Screen.dp(4f);
      rows.addView(line, lineParams);
      LinearLayout actions = new LinearLayout(context);
      actions.setOrientation(LinearLayout.HORIZONTAL);
      actions.setPadding(Screen.dp(10f), Screen.dp(8f), Screen.dp(10f), Screen.dp(6f));
      if (canShare) tgx101SettingsAction(actions, R.drawable.tgx101_share_links_24, Lang.getString(R.string.Share), Tgx101ViewerBar.ACTION_SHARE);
      if (canReply) tgx101SettingsAction(actions, R.drawable.baseline_reply_24, Lang.getString(R.string.Reply), Tgx101ViewerBar.ACTION_REPLY);
      rows.addView(actions, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
  }

  private void tgx101SettingsAction (LinearLayout actions, int icon, String name, int action) {
    LinearLayout b = new LinearLayout(context);
    b.setOrientation(LinearLayout.HORIZONTAL);
    b.setGravity(Gravity.CENTER);
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setColor(0x405b87b0);
    bg.setCornerRadius(Screen.dp(12f));
    android.graphics.drawable.GradientDrawable down = new android.graphics.drawable.GradientDrawable();
    down.setColor(0x665b87b0);
    down.setCornerRadius(Screen.dp(12f));
    android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
    states.addState(new int[] {android.R.attr.state_pressed}, down);
    states.addState(new int[0], bg);
    b.setBackground(states);
    b.setOnClickListener(v -> {
      tgx101CloseSettings();
      org.thunderdog.challegram.Tgx101Diag.mark("player menu: " + (action == Tgx101ViewerBar.ACTION_REPLY ? "reply" : "share"));
      tgx101OnBarAction(action);
    });
    android.widget.ImageView iconView = new android.widget.ImageView(context);
    iconView.setImageResource(icon);
    iconView.setColorFilter(0xffa9c9ec);
    iconView.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    b.addView(iconView, new LinearLayout.LayoutParams(Screen.dp(22f), Screen.dp(22f)));
    android.widget.TextView text = new android.widget.TextView(context);
    text.setText(name);
    text.setTextColor(0xffd6e6f7);
    text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
    text.setSingleLine(true);
    LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    tp.leftMargin = Screen.dp(8f);
    b.addView(text, tp);
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, Screen.dp(44f), 1f);
    bp.leftMargin = bp.rightMargin = Screen.dp(4f);
    actions.addView(b, bp);
  }

  /** TGx101: the pages the main list was split into */
  private void tgx101FillSettingsGroup (LinearLayout rows, int page) {
    rows.removeAllViews();
    Settings settings = Settings.instance();
    float speed = settings.tgx101PlayerSpeed();
    String speedText = (speed == (int) speed ? Integer.toString((int) speed) : Float.toString(speed)) + "×";
    int gesturesOn = 0;
    for (int g : new int[] {Settings.GESTURE_SEEK, Settings.GESTURE_BRIGHTNESS, Settings.GESTURE_VOLUME, Settings.GESTURE_SPEED, Settings.GESTURE_DOUBLE_TAP_ZOOM}) {
      if (settings.tgx101PlayerGesture(g)) gesturesOn++;
    }
    String off = Lang.getString(R.string.Tgx101Off);
    switch (page) {
      case PAGE_PLAYBACK: {
    tgx101SettingsRow(rows, R.drawable.baseline_repeat_24, Lang.getString(R.string.Tgx101PlayerLoop), null, settings.tgx101PlayerLoop() ? 1 : 0, () -> {
      settings.setTgx101PlayerLoop(!settings.tgx101PlayerLoop());
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: repeat " + settings.tgx101PlayerLoop());
      mediaView.tgx101ApplyLooping();
      tgx101RefreshSettings();
    });
    tgx101SettingsRow(rows, R.drawable.baseline_history_24, Lang.getString(R.string.Tgx101PlayerResume), null, settings.tgx101PlayerResume() ? 1 : 0, () -> {
      settings.setTgx101PlayerResume(!settings.tgx101PlayerResume());
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: resume " + settings.tgx101PlayerResume());
      tgx101RefreshSettings();
    });
    tgx101SettingsRow(rows, R.drawable.baseline_music_note_24, Lang.getString(R.string.Tgx101PlayerPauseMusic), null, settings.tgx101PlayerPauseMusic() ? 1 : 0, () -> {
      settings.setTgx101PlayerPauseMusic(!settings.tgx101PlayerPauseMusic());
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: pause music " + settings.tgx101PlayerPauseMusic());
      tgx101RefreshSettings();
    });
    tgx101SettingsRow(rows, R.drawable.baseline_history_24, Lang.getString(R.string.Tgx101PlayerKeepSpeed), null, settings.tgx101PlayerKeepSpeed() ? 1 : 0, () -> {
      settings.setTgx101PlayerKeepSpeed(!settings.tgx101PlayerKeepSpeed());
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: keep speed " + settings.tgx101PlayerKeepSpeed());
      tgx101RefreshSettings();
    });
    tgx101SettingsRow(rows, R.drawable.baseline_music_note_24, Lang.getString(R.string.Tgx101PlayerBackground), null, settings.tgx101PlayerBackground() ? 1 : 0, () -> {
      settings.setTgx101PlayerBackground(!settings.tgx101PlayerBackground());
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: in the background " + settings.tgx101PlayerBackground());
      tgx101RefreshSettings();
    });
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) { // (user 2026-12-06): Android 8+ has the system's video window
      tgx101SettingsRow(rows, R.drawable.deproko_baseline_outinline_24, Lang.getString(R.string.Tgx101VideoPip), null, settings.tgx101VideoPip() ? 1 : 0, () -> {
        settings.setTgx101VideoPip(!settings.tgx101VideoPip());
        org.thunderdog.challegram.Tgx101Diag.mark("player settings: video over other apps " + settings.tgx101VideoPip());
        org.thunderdog.challegram.ui.Tgx101SystemPip.onPlayingChanged(context);
        tgx101RefreshSettings();
      });
    }
        break;
      }
      case PAGE_CONTROL: {
    tgx101SettingsRow(rows, R.drawable.baseline_gesture_24, Lang.getString(R.string.Tgx101PlayerGestures), gesturesOn + " / 4", -1, () -> tgx101OpenSettingsPage(PAGE_GESTURES));
    tgx101SettingsRow(rows, R.drawable.baseline_school_24, Lang.getString(R.string.Tgx101PlayerGuide), "", -1, () -> {
      tgx101CloseSettings();
      org.thunderdog.challegram.Tgx101Diag.mark("player: guide opened");
      tgx101ShowGuide();
    });
    tgx101SettingsRow(rows, R.drawable.baseline_replay_24, Lang.getString(R.string.Tgx101PlayerSeekStep), Lang.getString(R.string.Tgx101Seconds, settings.tgx101PlayerSeekStep()), -1, () -> tgx101OpenSettingsPage(PAGE_STEP));
        break;
      }
      case PAGE_PICTURE: {
    final int ambient = settings.tgx101PlayerAmbient();
    tgx101SettingsRow(rows, R.drawable.dot_baseline_flip_horizontal_24, Lang.getString(R.string.Tgx101PlayerMirror),
      Lang.getString(ambient == Settings.AMBIENT_GLOW ? R.string.Tgx101PlayerAmbientGlow : ambient == Settings.AMBIENT_MIRROR ? R.string.Tgx101PlayerAmbientMirror : R.string.Off), -1, () -> {
      // a tap goes glow → mirror → off → glow
      int next = ambient == Settings.AMBIENT_GLOW ? Settings.AMBIENT_MIRROR : ambient == Settings.AMBIENT_MIRROR ? Settings.AMBIENT_OFF : Settings.AMBIENT_GLOW;
      settings.setTgx101PlayerAmbient(next);
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: around the video " + (next == Settings.AMBIENT_GLOW ? "glow" : next == Settings.AMBIENT_MIRROR ? "mirror" : "off"));
      mediaView.tgx101ApplyAmbient();
      tgx101RefreshSettings();
    });
    if (ambient != Settings.AMBIENT_OFF) {
      tgx101SettingsRow(rows, R.drawable.baseline_screen_rotation_24, Lang.getString(R.string.Tgx101PlayerAmbientPortrait), null, settings.tgx101PlayerAmbientPortrait() ? 1 : 0, () -> {
        settings.setTgx101PlayerAmbientPortrait(!settings.tgx101PlayerAmbientPortrait());
        org.thunderdog.challegram.Tgx101Diag.mark("player settings: around the video when upright " + settings.tgx101PlayerAmbientPortrait());
        mediaView.tgx101ApplyAmbient();
        tgx101RefreshSettings();
      });
    }
    final int tgx101Orient = tgx101CurrentIsPhoto() ? settings.tgx101PhotoOrientation() : settings.tgx101PlayerOrientation();
    tgx101SettingsRow(rows, R.drawable.baseline_screen_rotation_24, Lang.getString(R.string.Tgx101Orientation), Lang.getString(tgx101Orient == Settings.PLAYER_ORIENTATION_AUTO ? R.string.Tgx101OrientationAutoShort : tgx101Orient == Settings.PLAYER_ORIENTATION_PORTRAIT ? R.string.Tgx101OrientationPortraitShort : R.string.Tgx101OrientationSystemShort), -1, () -> tgx101OpenSettingsPage(PAGE_ORIENTATION));
        break;
      }
      case PAGE_SUBTITLES: {
    tgx101SettingsRow(rows, R.drawable.baseline_file_caption_24, Lang.getString(R.string.Tgx101Subtitles), null, settings.tgx101Subtitles() ? 1 : 0, () -> {
      settings.setTgx101Subtitles(!settings.tgx101Subtitles());
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: subtitles " + settings.tgx101Subtitles());
      mediaView.tgx101ApplySubtitles();
      tgx101RefreshSettings();
    });
    tgx101SettingsRow(rows, R.drawable.baseline_insert_drive_file_24, Lang.getString(R.string.Tgx101SubtitlesFile), "", -1, this::tgx101PickSubtitles);
        break;
      }
    }
  }

  /** One row: icon, title, and either a value with › (switchState -1) or a switch (0 / 1) */
  private void tgx101SettingsRow (LinearLayout rows, int icon, String name, @Nullable String value, int switchState, Runnable onClick) {
    LinearLayout row = new LinearLayout(context);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(18f), 0, Screen.dp(16f), 0);
    android.graphics.drawable.StateListDrawable pressed = new android.graphics.drawable.StateListDrawable();
    pressed.addState(new int[] {android.R.attr.state_pressed}, new android.graphics.drawable.ColorDrawable(0x1affffff));
    row.setBackground(pressed);
    row.setOnClickListener(v -> onClick.run());
    android.widget.ImageView iconView = new android.widget.ImageView(context);
    iconView.setImageResource(icon);
    iconView.setColorFilter(0xb3ffffff);
    iconView.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    row.addView(iconView, new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f)));
    android.widget.TextView text = new android.widget.TextView(context);
    text.setText(name);
    text.setTextColor(0xffffffff);
    text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
    text.setSingleLine(true);
    LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    textParams.leftMargin = Screen.dp(16f);
    row.addView(text, textParams);
    if (switchState >= 0) {
      View toggle = new View(context) {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF rect = new android.graphics.RectF();

        @Override
        protected void onDraw (android.graphics.Canvas c) {
          float h = getHeight(), w = getWidth();
          paint.setColor(switchState == 1 ? 0xff5b87b0 : 0xff4a5560);
          rect.set(0, 0, w, h);
          c.drawRoundRect(rect, h / 2f, h / 2f, paint);
          paint.setColor(0xffffffff);
          float knob = h / 2f - Screen.dp(2f);
          c.drawCircle(switchState == 1 ? w - h / 2f : h / 2f, h / 2f, knob, paint);
        }
      };
      row.addView(toggle, new LinearLayout.LayoutParams(Screen.dp(36f), Screen.dp(20f)));
    } else {
      android.widget.TextView valueView = new android.widget.TextView(context);
      valueView.setText((value != null ? value : "") + "  ›");
      valueView.setTextColor(0xff8fb3d9);
      valueView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
      row.addView(valueView);
    }
    rows.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f)));
  }


  private @Nullable MediaItem tgx101SpeedItem;

  // TGx101 (user 2026-12-28): the screen's rate follows a video that plays over the whole screen, untouched
  private final Tgx101VideoRate tgx101VideoRate = new Tgx101VideoRate(context, () ->
    pipFactor == 0f && !tgx101SysPip && !tgx101SysPipSoundOnly && mediaView != null ? mediaView.getBaseCell().tgx101ShownFrameRate() : 0f);

  @Override
  public void onPlayPause (MediaItem item, boolean isPlaying) {
    if (stack.getCurrent() != item) {
      return;
    }
    tgx101VideoRate.stir();
    org.thunderdog.challegram.Tgx101Diag.mark("player: " + (isPlaying ? "playing" : "paused"));
    if (isPlaying && mode == MODE_MESSAGES && contentView != null) {
      tgx101ScheduleLockedHide();
    }
    if (isPlaying && mode == MODE_MESSAGES) {
      // (user 2026-10-28 10:30): with «Remember speed» off, the next video swiped to starts at 1× too, not only a new viewer
      if (item != tgx101SpeedItem) {
        // (user video 2026-10-29 09:09 «скорость не сбрасывается»): the speed set on a video left paused never counted —
        // that video never played, so the next one took its speed; the speed now belongs to the video it was set on
        if (tgx101SpeedItem != null && !Settings.instance().tgx101PlayerKeepSpeed() && Settings.instance().tgx101PlayerSpeed() != 1f) {
          Settings.instance().setTgx101PlayerSpeed(1f);
          if (videoSliderView != null) videoSliderView.setTgx101Speed(1f);
          org.thunderdog.challegram.Tgx101Diag.mark("player: next video, speed back to 1×");
        }
        tgx101SpeedItem = item;
      }
      mediaView.tgx101SetSpeed(Settings.instance().tgx101PlayerSpeed()); // TGx101: the remembered speed
      // (user 2026-10-29 13:55 «скорость внизу показывает последнюю, хотя играет 1×»): the chip was made before the viewer
      // put the speed back to 1× and kept the old number — it shows what plays now
      if (videoSliderView != null) videoSliderView.setTgx101Speed(Settings.instance().tgx101PlayerSpeed());
    }
    if (videoSliderView != null) {
      videoSliderView.setIsPlaying(isPlaying, videoFactor > 0f);
    }
    isPlayingVideo = isPlaying;
    if (isPlaying) org.thunderdog.challegram.ui.Tgx101SystemPip.setHost(context, this); // TGx101: the system's video window
    else org.thunderdog.challegram.ui.Tgx101SystemPip.onPlayingChanged(context);
    if (tgx101SysPipSoundOnly) org.thunderdog.challegram.service.Tgx101VideoSoundService.update(context);
    if (isPlaying) tgx101StateItem = stack != null ? stack.getCurrent() : null; // it plays: no more guessing (a pause in the first 0.8 s waits that out)
    // (user 2026-11-01) paused: the controls and the middle play button stay on screen until a tap elsewhere
    if (!isPlaying && !tgx101SysPip && mode == MODE_MESSAGES && !headerVisible.getValue() && !tgx101Locked() && item != null && item.isVideo() && !item.isGifType() && !isDestroyed()
      && popupView != null && !popupView.isWindowHidden()) { // not the pause of the closing viewer
      toggleHeaderVisibility();
    }
    tgx101UpdateCenterPlay(); // its icon follows
    switch (mode) {
      case MODE_MESSAGES:
      case MODE_SIMPLE: {
        updatePipState(isPlaying);
        if (!isPlaying) {
          setPipControlsVisible(true, true);
        }
        break;
      }
    }
  }

  public void pauseVideoIfPlaying () {
    if (isPlayingVideo) {
      stack.getCurrent().performClick(pipPlayPauseButton);
    }
  }

  private void animateVideoFactor (float toFactor) {
    if (videoAnimator == null) {
      videoAnimator = new FactorAnimator(ANIMATOR_VIDEO, this, AnimatorUtils.DECELERATE_INTERPOLATOR, BOTTOM_ANIMATION_DURATION, videoFactor);
    }
    videoAnimator.animateTo(toFactor);
  }

  private PopupLayout popupView;
  private boolean ignoreCaptionUpdate;

  private boolean canRunFullscreen () {
    if (useEdgeToEdge()) {
      return true;
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && Config.CUTOUT_ENABLED && mode == MODE_MESSAGES) {
      return true;
    }
    return mode == MODE_SECRET && Build.VERSION.SDK_INT < Build.VERSION_CODES.O && Config.CUTOUT_ENABLED; // mode != MODE_GALLERY && mode != MODE_MESSAGES; // mode == MODE_PROFILE || mode == MODE_CHAT_PROFILE;
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    if (captionView != null) {
      captionView.invalidate();
    }
  }

  private boolean needHeader () {
    return mode == MODE_MESSAGES || mode == MODE_SIMPLE || mode == MODE_CHAT_PROFILE || mode == MODE_PROFILE;
  }

  private FlingDetector flingDetector;

  @Override
  public boolean onFling (float velocityX, float velocityY) {
    if (isPipUp) {
      dropPip(velocityX, velocityY);
      return true;
    }
    if (inSlideMode) {
      // TGx101: a moderate swipe closes the viewer, not any tiny flick — down or (user 2026-10-19) up, the same way
      boolean up = lastSlideY < 0f;
      float along = up ? -velocityY : velocityY, distance = Math.abs(lastSlideY);
      boolean apply =
        (along >= Screen.dp(TGX101_CLOSE_FLING_DP) && distance >= Screen.dp(TGX101_CLOSE_FLING_MIN_DISTANCE_DP) && Math.abs(velocityY) > Math.abs(velocityX)) ||
        (distance >= Screen.dp(TGX101_CLOSE_DISTANCE_DP) && along >= 0f);
      org.thunderdog.challegram.Tgx101Diag.mark("media viewer: slide let go by a fling — " + Math.round(lastSlideY / Screen.dp(1f)) + " dp, speed " + Math.round(velocityY / Screen.dp(1f)) + "/" + Math.round(velocityX / Screen.dp(1f)) + " dp/s → " + (apply ? "closes" : "back"));
      tgx101FlingSpeedY = velocityY / 1000f;
      tgx101FlingAt = android.os.SystemClock.uptimeMillis();
      dropSlideMode(apply ? 0f : velocityX, velocityY, apply);
    }
    return false;
  }

  // (user 2026-11-09 19:24 «тяжело свайпается видео вниз»: swipes of 256 and 317 dp in 0.15 s left it open) — lighter
  private static final float TGX101_CLOSE_FLING_DP = 600f;
  private static final float TGX101_CLOSE_FLING_MIN_DISTANCE_DP = 48f;
  private static final float TGX101_CLOSE_DISTANCE_DP = 110f;

  private boolean canCloseBySlide () {
    // TGx101 (log 2026-11-13 12:24: the settings panel's swipe down closed the viewer's slide instead): the open player
    // settings take the swipe themselves
    if (tgx101SettingsView != null) return false;
    return mode != MODE_SECRET && (mode != MODE_GALLERY || currentSection == SECTION_CAPTION) && !mediaView.isZoomed() && !inCaption;
  }

  private boolean listenCloseBySlide;
  private boolean inSlideMode;

  private MediaItem slideItem;

  private void setInSlideMode (float x, float y) {
    slideItem = stack.getCurrent();
    inSlideMode = true;
    tgx101SlideSpeedY = 0f;
    tgx101SlideSpeedAt = 0;
    tgx101FlingAt = 0;
    org.thunderdog.challegram.Tgx101Diag.mark("media viewer: slide starts at " + Math.round(x / Screen.dp(1f)) + "," + Math.round(y / Screen.dp(1f)) + " dp");
    if (tgx101LandscapeWindow() && !tgx101FullscreenDeferred) {
      // TGx101 (user's Vivo recording 2026-10-04): in landscape the chat behind showed without the status bar while
      // the photo was pulled down, then jumped once it closed — bring the status bar back as the pull starts
      tgx101SlideLeftFullscreen = true;
      setFullScreen(false);
    }
  }

  private boolean tgx101SlideLeftFullscreen;

  private int measureBottomWrapHeight () {
    int height = (int) ((float) Screen.dp(56f) * videoFactor);
    if (captionFactor == 1f && captionWrapView != null) {
      height += captionWrapView.getMeasuredHeight();
    }
    if (useEdgeToEdge()) {
      height += bottomInnerMargin;
    }
    return height;
  }

  private float lastSlideX, lastSlideY, lastSlideSourceX;
  private float dismissFactor;
  private float tgx101SlideDim;

  private void setSlideDismissFactor (float factor) {
    if (this.dismissFactor != factor) {
      this.dismissFactor = factor;
      if (mode != MODE_MESSAGES && mode != MODE_SIMPLE) setCommonFactor(1f - dismissFactor);
      // (user recording 2026-10-29 23:03 «"чужое" фото резко появляется после смахивания и исчезает»): in «Газета» a
      // picture with no place in the feed to go back to stayed solid over the feed while pulled, then dropped to half in
      // one frame — it now pales with the pull, together with the dimming
      if (factor == 0f) tgx101NoPlaceChecked = false;
      if (tgx101PalesWithPull()) mediaView.setAlpha(1f - .7f * factor);

      if (headerView != null) {
        if (mode == MODE_MESSAGES || mode == MODE_SIMPLE) {
          // TGx101 (user 2026-10-12 «желе вверху во время свайпа; в exteraGram шапка прячется чуть быстрее фото»):
          // the header melts away with the pull instead of riding up under the status bar
          float dragAlpha = MathUtils.clamp(1f - dismissFactor * 2.5f);
          // (recording 2026-11-27: let go after a pull, the header came back — 98 → 63 in brightness — as the flight into
          // the post set the slide back) once flying, it only goes on fading from where the finger left it
          tgx101HeaderDragAlpha = tgx101FlyFromSlide ? Math.min(tgx101HeaderDragAlpha, dragAlpha) : dragAlpha;
          tgx101SetHeaderY(-headerView.getSize() * .25f * dismissFactor);
          updateHeaderAlpha();
        } else {
          tgx101SetHeaderY(-headerView.getSize() * Math.max(dismissFactor, getForceEditModeVisibility()));
        }
      }

      if (mode == MODE_GALLERY) {
        setEditComponentsAlpha(1f - dismissFactor);
      } else {
        checkBottomWrapY();
      }
    }
  }

  private boolean tgx101NoPlaceChecked, tgx101NoPlace;

  private boolean tgx101PalesWithPull () {
    if (!(delegate instanceof org.thunderdog.challegram.ui.Tgx101GazetaController) || (mode != MODE_MESSAGES && mode != MODE_SIMPLE)) return false;
    if (!tgx101NoPlaceChecked) {
      tgx101NoPlaceChecked = true;
      tgx101NoPlace = getCurrentTargetLocation() == null;
    }
    return tgx101NoPlace;
  }

  // TGx101 (user 2026-12-02 «да, делай В», mockup claude.ai/artifact/VYhwQoRPzw19aBJtdUpLa3): on a video the strip of thumbs is
  // tucked under the player, 8 dp of the cards showing; a swipe up over the player or a tap on the edge brings it out, a swipe down
  // over it puts it back. Photos keep it out
  private static final boolean TGX101_TUCK_THUMBS = false;
  private float tgx101Tuck;
  private boolean tgx101ThumbsOpened;
  private android.animation.ValueAnimator tgx101TuckAnimator;

  /** 1 — the strip stands between «share» and the gull (a photo with the iPhone-style bottom), 0 — under the controls (a video) */
  private float tgx101StripInRow () {
    return tgx101Bar != null ? MathUtils.clamp(1f - videoFactor) : 0f;
  }

  private int tgx101LastStripRoom = -1;

  /** the strip between the buttons with the caption's own shade under it; the caption's text down to its top */
  private void tgx101ApplyStripLayout () {
    tgx101CheckCaptionRow();
    if (thumbsRecyclerView == null || tgx101Bar == null) return;
    int side = Math.round((Tgx101ViewerBar.sideReach() + Screen.dp(6f)) * tgx101StripInRow());
    ViewGroup.LayoutParams lp = thumbsRecyclerView.getLayoutParams();
    if (lp instanceof ViewGroup.MarginLayoutParams && (((ViewGroup.MarginLayoutParams) lp).leftMargin != side || ((ViewGroup.MarginLayoutParams) lp).rightMargin != side)) {
      ((ViewGroup.MarginLayoutParams) lp).leftMargin = side;
      ((ViewGroup.MarginLayoutParams) lp).rightMargin = side;
      thumbsRecyclerView.setLayoutParams(lp);
    }
    int room = tgx101CaptionStripRoom();
    if (room != tgx101LastStripRoom) {
      tgx101LastStripRoom = room;
      tgx101ApplyCaptionHeight();
      tgx101UpdateScrimHeight();
    }
    tgx101UpdateStripShade();
  }

  private Tgx101CaptionShade tgx101StripShade;

  /** with no caption the strip has the same soft shade under it; with one, the caption's shade runs down under it — one */
  private void tgx101UpdateStripShade () {
    if (thumbsRecyclerView == null || tgx101Bar == null) return;
    // (user 2026-12-03 «подложка под миниатюрами какая-то обрезанная»): the strip has no plate of its own — the one shade
    // (tgx101UnifiedShade) runs the full width under it
    if (thumbsRecyclerView.getBackground() != null) {
      thumbsRecyclerView.setBackground(null);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) thumbsRecyclerView.setOutlineProvider(null);
    }
  }

  /** how much higher the caption's text ends over a photo whose strip is out: it comes down to the strip's top */
  private int tgx101CaptionStripRoom () {
    if (tgx101Bar == null || thumbsRecyclerView == null) return 0;
    int thumbsDistance = Screen.dp(THUMBS_PADDING) * 2 + Screen.dp(THUMBS_HEIGHT);
    int stripTop = Tgx101ViewerBar.buttonsMiddle() + thumbsDistance / 2 - Screen.dp(THUMBS_PADDING) + Screen.dp(4f);
    return Math.round(Math.max(0, stripTop - Screen.dp(TGX101_WRAP_UNDER)) * thumbsFactor * tgx101StripInRow());
  }

  private int tgx101ThumbsPeek () {
    return Screen.dp(THUMBS_PADDING) + Screen.dp(8f);
  }

  boolean tgx101ThumbsTucked () {
    return tgx101Tuck > 0f && thumbsAnimator != null && thumbsAnimator.getValue();
  }

  private boolean tgx101WantsTuck () {
    // (user 2026-12-02 23:1x «нет, не вариант В. миниатюры не прячутся вообще»): off — the strip is never tucked
    if (!TGX101_TUCK_THUMBS || tgx101Bar == null || tgx101ThumbsOpened || (mode != MODE_MESSAGES && mode != MODE_SIMPLE) || stack == null) return false;
    MediaItem current = stack.getCurrent();
    return current != null && current.isVideo() && !current.isGifType();
  }

  private void tgx101UpdateTuck (boolean animated) {
    final float to = tgx101WantsTuck() ? 1f : 0f;
    if (tgx101TuckAnimator != null) tgx101TuckAnimator.cancel();
    if (tgx101Tuck == to) return;
    if (!animated) {
      tgx101Tuck = to;
      checkBottomWrapY();
      return;
    }
    tgx101TuckAnimator = android.animation.ValueAnimator.ofFloat(tgx101Tuck, to);
    tgx101TuckAnimator.setDuration(220);
    tgx101TuckAnimator.setInterpolator(androidx.core.view.animation.PathInterpolatorCompat.create(.2f, 0f, 0f, 1f));
    tgx101TuckAnimator.addUpdateListener(a -> {
      tgx101Tuck = (Float) a.getAnimatedValue();
      checkBottomWrapY();
    });
    tgx101TuckAnimator.start();
  }

  void tgx101SetThumbsOpen (boolean open) {
    if (tgx101ThumbsOpened == open) return;
    tgx101ThumbsOpened = open;
    org.thunderdog.challegram.Tgx101Diag.mark("viewer: thumbs strip " + (open ? "pulled out" : "tucked under the player"));
    tgx101UpdateTuck(true);
  }

  /** a vertical swipe over the player: up brings the tucked strip out, down puts it back (a video's) */
  private void tgx101WatchPlayerSwipe (View slider) {
    slider.setOnTouchListener(new View.OnTouchListener() {
      private float downX, downY;
      private boolean done;

      @Override
      public boolean onTouch (View v, MotionEvent e) {
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            downX = e.getX();
            downY = e.getY();
            done = false;
            break;
          case MotionEvent.ACTION_MOVE: {
            if (done || thumbsAnimator == null || !thumbsAnimator.getValue()) break;
            float dx = e.getX() - downX, dy = e.getY() - downY;
            if (Math.abs(dy) < Screen.dp(24f) || Math.abs(dx) > Math.abs(dy) * .6f) break;
            MediaItem current = stack != null ? stack.getCurrent() : null;
            if (current == null || !current.isVideo() || current.isGifType()) break;
            done = true;
            tgx101SetThumbsOpen(dy < 0);
            MotionEvent cancel = MotionEvent.obtain(e);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            v.onTouchEvent(cancel); // the slider lets go: no seek from this stroke
            cancel.recycle();
            return true;
          }
        }
        return done;
      }
    });
  }

  private void checkBottomWrapY () {
    int thumbsDistance = (Screen.dp(THUMBS_PADDING) * 2 + Screen.dp(THUMBS_HEIGHT)) * (inForceEditMode() ? 0 : 1);
    float offsetDistance = (float) measureBottomWrapHeight() * dismissFactor - getKeyboardOffset();
    float maxY = 0;
    if (bottomWrap != null) {
      // (user 2026-11-30 «если снизу есть мини-карточки, кнопкам отступ не нужен — пусть прилегают ближе к ним»): over the
      // strip the buttons drop their lift off the gesture bar
      int tuck = tgx101Bar != null ? Screen.dp(18f) : 0;
      // TGx101 (user 2026-12-02, mockup «В»): a video's strip waits under the player with its top edge showing — the player keeps the
      // height it has with no strip; a swipe up over the player brings the strip out
      float tuckedLift = Math.max(0, tgx101ThumbsPeek() - tuck);
      // (user 2026-12-03 recording 13:47 «плеер обрезается снизу»): a video's player stood 18 dp down into the strip and the
      // strip, drawn over it, cut its bottom off — it now stands right over the strip
      float lift = (float) thumbsDistance * (1f - tgx101Tuck) + tuckedLift * tgx101Tuck;
      // (user 2026-12-02 «кнопки поделиться и стрелка у фото всегда внизу, а миникарты расположи между ними»; recording 23:11:
      // paging from a photo to an album the buttons and the caption rode 35 px up and back): over a photo nothing is lifted —
      // the strip stands in the buttons' own row; a video's player still goes over the strip
      lift *= 1f - tgx101StripInRow();
      float y = offsetDistance - (thumbsFactor * lift) * (1f - dismissFactor) + tgx101BarsShift();
      bottomWrap.setTranslationY(y);
      maxY = Math.max(0, y);
    }
    if (thumbsRecyclerView != null) {
      float shownFactor = Math.min(thumbsFactor, 1f - dismissFactor);
      float dy = (float) thumbsDistance * (1f - shownFactor) + (float) (thumbsDistance - tgx101ThumbsPeek()) * tgx101Tuck * shownFactor;
      // in the buttons' row: the strip's middle on the buttons' middle
      dy -= (Tgx101ViewerBar.buttonsMiddle() - thumbsDistance / 2f) * tgx101StripInRow() * shownFactor;
      float y = offsetDistance + dy + tgx101BarsShift();
      thumbsRecyclerView.setTranslationY(y);
      maxY = Math.max(0, y);
    }
    if (bottomSpace != null) {
      bottomSpace.setTranslationY(maxY);
    }
  }

  // the picture's speed under the finger a moment ago, px per ms (+ = down), for the flight into the post
  private float tgx101SlideSpeedY;
  private long tgx101SlideSpeedAt;

  private void tgx101TrackSlideSpeed (float y) {
    long now = android.os.SystemClock.uptimeMillis();
    if (tgx101SlideSpeedAt != 0 && now > tgx101SlideSpeedAt && now - tgx101SlideSpeedAt < 100) {
      float v = (y - lastSlideY) / (float) (now - tgx101SlideSpeedAt);
      tgx101SlideSpeedY = tgx101SlideSpeedY == 0f ? v : tgx101SlideSpeedY * .4f + v * .6f;
    } else if (now != tgx101SlideSpeedAt) {
      tgx101SlideSpeedY = 0f;
    }
    tgx101SlideSpeedAt = now;
  }

  private void setSlide (float x, float y, float sourceX, boolean noRotation, boolean byTouch) {
    if (byTouch) tgx101TrackSlideSpeed(y);
    lastSlideX = x;
    lastSlideY = y;
    lastSlideSourceX = sourceX;

    float dismissFactor = Math.abs(Math.min(1f, y / (float) Screen.dp(125f)));
    if (Float.isNaN(dismissFactor)) // TODO: find out why it could become NaN
      dismissFactor = 0f;
    if (noRotation || dismissFactor > this.dismissFactor || byTouch) {
      setSlideDismissFactor(dismissFactor);
      if (mode == MODE_MESSAGES || mode == MODE_SIMPLE) {
        // TGx101 (user 2026-11-01 «фото так плохо сворачивает, блимает сильно»): the dark backdrop was gone after 125dp
        // of pull — a quick flick cleared it in a few frames and the chat flashed in under the photo. It now pales over a
        // long pull and never all the way, the rest dissolving with the flight into the post
        // (user 2026-11-19 «как в эталоне»): half of the dimming goes over a quarter of the screen's width of pull and
        // stays there, the other half dissolves with the flight into the post
        float quarter = Math.max(1f, mediaView.getMeasuredWidth() / 4f);
        float dim = .5f * MathUtils.clamp(Math.abs(y) / quarter);
        if (Float.isNaN(dim)) dim = 0f;
        tgx101SlideDim = dim;
        setCommonFactor(1f - dim);
      }
    }

    mediaView.setTranslationX(x);
    mediaView.setTranslationY(y);

    if (noRotation) {
      return;
    }

    if (sourceX == 0f || y == 0f) {
      mediaView.setRotation(0f);
    } else {
      mediaView.setRotation(calculateRotationForXY(x, y, sourceX));
    }
  }

  private float calculateRotationForXY (float x, float y, float sourceX) {
    int viewWidth = mediaView.getMeasuredWidth();
    int viewHeight = mediaView.getMeasuredHeight();

    int mediaWidth = slideItem.getWidth();
    int mediaHeight = slideItem.getHeight();

    float viewRatio = Math.min((float) viewWidth / (float) mediaWidth, (float) viewHeight / (float) mediaHeight);
    mediaWidth *= viewRatio;
    mediaHeight *= viewRatio;

    sourceX -= viewWidth / 2;
    sourceX *= -1;

    float rotation = -35f * (y / (viewHeight * .5f)) * (Math.min(1f, Math.max(-1f, x / (mediaWidth * .2f))) * Math.signum(sourceX));

    return (sourceX / ((float) viewWidth * .5f)) * rotation;
  }

  private float fromSlideX, fromSlideY, fromSlideRotation, fromSlideSourceX;
  private float toSlideX, toSlideY, toSlideRotation;
  private FactorAnimator slideAnimator;
  private static final int ANIMATOR_SLIDE = 15;

  private void dropSlideMode (float velocityX, float velocityY, boolean apply) {
    if (apply && inForceEditMode()) {
      // TGx101 (user 2026-11-09 «превью фото исчезает, когда свайпаю из экрана отправки»): the send screen shows a copy of
      // the photo, not the message's — it had nowhere to fly and faded away; the message's photo comes back first and
      // flies into its place
      inSlideMode = false;
      closeForceEditMode();
      close();
      return;
    }
    inSlideMode = false;
    if (tgx101SlideLeftFullscreen) {
      tgx101SlideLeftFullscreen = false;
      if (!apply) setFullScreen(true); // the photo springs back: fullscreen again
    }

    fromSlideX = lastSlideX;
    fromSlideY = lastSlideY;
    fromSlideRotation = mediaView.getRotation();
    fromSlideSourceX = lastSlideSourceX;

    if (fromSlideX == 0f && fromSlideY == 0f) {
      return;
    }

    if (slideAnimator == null) {
      slideAnimator = new FactorAnimator(ANIMATOR_SLIDE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 280l);
    } else {
      slideAnimator.forceFactor(0f);
    }

    // TGx101 (user video 2026-10-24 15:32): a zoomed photo pulled down flew off and was cut in one frame — first it
    // zooms back out where the finger left it, then it goes into its post as an unzoomed one does
    if (apply && !tgx101UnzoomedForClose && mediaView.isZoomed() && (mode == MODE_MESSAGES || mode == MODE_SIMPLE) && getCurrentTargetLocation() != null) {
      tgx101UnzoomedForClose = true;
      mediaView.normalizeZoom();
      final float vx = velocityX, vy = velocityY;
      mediaView.postDelayed(() -> {
        if (!isDestroyed()) dropSlideMode(vx, vy, true);
        tgx101UnzoomedForClose = false;
      }, Math.round(MediaCellView.ZOOM_DURATION * U.getAnimationScale(context())) + 16);
      org.thunderdog.challegram.Tgx101Diag.mark("media viewer: zoomed swipe — zooms out, then into the post");
      return;
    }

    if (apply && tgx101RevealFromSlide()) {
      return;
    }

    if (apply) {
      double direction = Math.atan2(velocityY, velocityX);

      float viewWidth = mediaView.getMeasuredWidth();
      float viewHeight = mediaView.getMeasuredHeight();

      int mediaWidth = slideItem.getWidth();
      int mediaHeight = slideItem.getHeight();

      float viewRatio = Math.min(viewWidth / (float) mediaWidth, viewHeight / (float) mediaHeight);
      mediaWidth *= viewRatio;
      mediaHeight *= viewRatio;

      double cos = Math.cos(direction);
      double sin = Math.sin(direction);

      toSlideX = (float) (viewWidth * cos);
      toSlideY = (float) (viewHeight * sin);
      toSlideRotation = fromSlideRotation * 1.5f;// calculateRotationForXY(toSlideX, toSlideY, fromSlideSourceX);

      float neededWidth = (float) (Math.abs(viewWidth * Math.sin(toSlideRotation)) + Math.abs(viewHeight * Math.cos(toSlideRotation)));
      float neededHeight = (float) (Math.abs(viewWidth * Math.cos(toSlideRotation)) + Math.abs(viewHeight * Math.sin(toSlideRotation)));

      toSlideX += Math.abs(viewWidth - neededWidth) * Math.signum(toSlideX);
      toSlideY += Math.abs(viewHeight - neededHeight) * Math.signum(toSlideY);

    } else {
      toSlideX = toSlideY = toSlideRotation = 0f;
    }

    slideAnimator.animateTo(1f);
  }

  // TGx101 (user 2026-10-12, «анимация как в exteraGram», frame-by-frame 00:33): a swipe down no longer throws the photo off
  // the screen and fades — when its post (cell) is on screen, the photo goes from where the finger let it go straight
  // into it: the drag offset and tilt ease out while the usual reveal shrinks it into the thumbnail, and the dimming
  // keeps fading from the level the swipe left it at
  private float tgx101RevealAlphaScale = 1f;
  private boolean tgx101SlideReveal;
  // exteraGram's glide frame by frame (user's recording 01:07): no pause, one smooth move a bit longer than a tap-close,
  // the drag offset and the shrink on the same curve so the photo doesn't sit still and then jump into the post
  private static final long TGX101_SLIDE_REVEAL_DURATION = 200; // 2026-11-19: 220 → 200, as the other client's (recording 20:30) // 260 → 220, 280 → 240 (user 2026-11-03: closing ~40 ms longer than the other client's)
  private static final long TGX101_BACK_REVEAL_DURATION = 200; // 2026-11-19: 240 → 200 — its «back» lands in ~30–60 ms at 0.5×

  private boolean tgx101UnzoomedForClose;

  private boolean tgx101RevealFromSlide () {
    if (mode != MODE_MESSAGES && mode != MODE_SIMPLE) return false;
    mediaView.getBaseCell().tgx101HideButtonForClose();
    // a zoomed photo pulled down (MagiX «swipe down closes zoom»): the shrink into the post never finished on a zoomed
    // cell and the viewer hung on screen (user 2026-10-12) — it flies off and fades as before
    if (mediaView.isZoomed()) return false;
    MediaViewThumbLocation target = getCurrentTargetLocation();
    MediaItem tgx101Item = stack.getCurrent();
    org.thunderdog.challegram.Tgx101Diag.mark("media viewer: closing " + (tgx101Item == null ? "nothing" : (tgx101Item.isVideo() ? "video" : "type " + tgx101Item.getType())
      + (tgx101Item.getSourceDocument() != null ? " file " + tgx101Item.getSourceDocument().mimeType + (tgx101Item.getSourceDocument().thumbnail != null ? " with thumbnail" : "") : ""))
      + (target == null ? ", fades" : ", into the post"));
    if (target == null && delegate instanceof org.thunderdog.challegram.ui.Tgx101GazetaController && contentView != null) {
      // (user 2026-10-29 «в газете — пусть просто растворяется аккуратно, без этих съездов вниз»): with no place to go
      // back to, the viewer doesn't fly on off the screen — it dissolves where the finger let it go
      final float fromAlpha = contentView.getAlpha(), fromPictureAlpha = mediaView.getAlpha();
      android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofFloat(1f, 0f);
      fade.setDuration(240);
      fade.setInterpolator(new android.view.animation.LinearInterpolator()); // no drop in the first frame
      fade.addUpdateListener(a -> {
        float f = (float) a.getAnimatedValue();
        contentView.setAlpha(fromAlpha * f);
        mediaView.setAlpha(fromPictureAlpha * f);
        float scale = .97f + .03f * f;
        mediaView.setScaleX(scale);
        mediaView.setScaleY(scale);
      });
      fade.addListener(new android.animation.AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (android.animation.Animator animation) {
          if (!isDestroyed()) applySlide();
        }
      });
      fade.start();
      org.thunderdog.challegram.Tgx101Diag.mark("media viewer: gazeta — dissolves in place");
      return true;
    }
    if (target == null) return false;
    tgx101RevealAlphaScale = MathUtils.clamp(1f - tgx101SlideDim);
    // the offset rides on the reveal (see onFactorChanged): one curve for the move and the shrink
    tgx101FlyFromX = mediaView.getTranslationX();
    tgx101FlyFromY = mediaView.getTranslationY();
    tgx101FlyFromSlide = true;
    mediaView.setRotation(0f);
    lastSlideX = lastSlideY = 0f;
    tgx101SlideReveal = true;
    org.thunderdog.challegram.Tgx101Diag.mark("media viewer: swipe closes into the post (dim " + tgx101RevealAlphaScale + ", animator scale " + (android.os.Build.VERSION.SDK_INT >= 17 ? android.provider.Settings.Global.getFloat(context().getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) : 1f) + ")");
    close();
    return true;
  }

  private float tgx101FlyFromX, tgx101FlyFromY;
  private boolean tgx101FlyFromSlide;
  private float tgx101FlingSpeedY; // px per ms, from the fling detector
  private long tgx101FlingAt;

  private float tgx101FingerY; // where the finger was on the screen during the slide, px

  /** How far the point under the finger goes to its place in the post, along y, px (+ = down). (2026-11-19 log 20:50: the
   *  picture's centre hardly moves for a wide video — its post lies about the screen's middle — the speed matched to it
   *  came out 3× and the flight was cut to 140 ms; the point the finger holds is what the eye follows) */
  private float tgx101FlyDistance (MediaViewThumbLocation target) {
    if (target == null || slideItem == null) return 0f;
    float viewW = mediaView.getMeasuredWidth(), viewH = mediaView.getMeasuredHeight();
    int mw = slideItem.getWidth(), mh = slideItem.getHeight();
    if (viewW <= 0 || viewH <= 0 || mw <= 0 || mh <= 0) return 0f;
    float fit = Math.min(viewW / mw, viewH / mh);
    float h = mh * fit;
    float top = (viewH - h) / 2f + tgx101FlyFromY;
    float r = MathUtils.clamp((tgx101FingerY - top) / h);
    float toY = target.top + r * (target.bottom - target.top);
    return toY - tgx101FingerY;
  }

  /** The finger's speed toward its place in the post as it let go, px per ms (0 when it went away from it or had stopped) */
  private float tgx101InertiaV, tgx101InertiaT; // px per ms, ms (real)
  private long tgx101InertiaStart;

  /** The finger's vertical speed as it let go, px per ms (+ = down); 0 when it had stopped */
  private float tgx101FingerSpeedY () {
    long now = android.os.SystemClock.uptimeMillis();
    float vy;
    if (tgx101FlingAt != 0 && now - tgx101FlingAt < 100) {
      vy = tgx101FlingSpeedY;
    } else if (tgx101SlideSpeedAt != 0 && now - tgx101SlideSpeedAt < 80) {
      vy = tgx101SlideSpeedY;
    } else {
      vy = 0f;
    }
    return Float.isNaN(vy) ? 0f : vy;
  }

  private float tgx101FlySpeedToward (MediaViewThumbLocation target) {
    if (target == null) return 0f;
    float vy = tgx101FingerSpeedY();
    float dy = tgx101FlyDistance(target);
    if (dy == 0f || Float.isNaN(vy)) return 0f;
    return Math.max(0f, vy * Math.signum(dy));
  }

  /** Starts at the given speed (slope at 0, in distance per duration) and comes to rest at 1 with no jolt */
  private static final class Tgx101GlideCurve implements Interpolator {
    private final float m0;
    Tgx101GlideCurve (float m0) { this.m0 = m0; }
    @Override
    public float getInterpolation (float s) {
      if (s <= 0f) return 0f;
      if (s >= 1f) return 1f;
      float r = 1f - s;
      return m0 * s * r * r + s * s * (3f - 2f * s); // cubic Hermite: speed m0 at the start, 0 at the end
    }
  }

  private void setSlideFactor (float factor) {
    float x = fromSlideX + (toSlideX - fromSlideX) * factor;
    float y = fromSlideY + (toSlideY - fromSlideY) * factor;
    boolean noRotation = toSlideRotation != -1;
    setSlide(x, y, fromSlideSourceX, noRotation, false);

    if (noRotation) {
      mediaView.setRotation(fromSlideRotation + (toSlideRotation - fromSlideRotation) * factor);
    }
  }

  private boolean animationAlreadyDone;

  private void applySlide () {
    forceAnimationType = ANIMATION_TYPE_FADE;
    animationAlreadyDone = true;
    close();
  }

  // Thumb previews

  private float thumbsFactor;
  private BoolAnimator thumbsAnimator;
  private static final int ANIMATOR_THUMBS = 21;
  private ThumbRecyclerView thumbsRecyclerView;
  private CustomItemAnimator thumbItemAnimator;
  private ThumbAdapter thumbsAdapter;
  private LinearLayoutManager thumbsLayoutManager;

  private static final float THUMBS_PADDING = 9f;
  // (user 2026-12-03, the iPhone's viewer beside ours «миниатюры довольно маленькие, аккуратные… текст не так высоко… кнопки
  // меньше»): with the bar the strip is ~30 dp high and its thumbs ~15 dp wide (there ~30 × 16 pt) — set per viewer when its
  // strip is made (tgx101SizeThumbs), the old layout keeps 43 / 22
  private static float THUMBS_HEIGHT = 43f;
  private static final float THUMBS_SPACING_BETWEEN = 1f;
  private static final float THUMBS_SPACING_ADD = 5f;
  private static float THUMBS_WIDTH_SMALL = 22f;
  private static final float THUMBS_WIDTH_BIG = 26f;
  private static float THUMBS_WIDTH_MAX = THUMBS_HEIGHT * 2f;

  private void tgx101SizeThumbs () {
    boolean small = tgx101UseBar();
    THUMBS_HEIGHT = small ? 30f : 43f;
    THUMBS_WIDTH_SMALL = small ? 15f : 22f;
    THUMBS_WIDTH_MAX = THUMBS_HEIGHT * 2f;
  }

  // PADDING: 10dp
  // HEIGHT: 36dp
  // SPACING: 1dp
  // SPACING_ADD: 5dp

  // __
  // DECORATION_BETWEEN: 1dp
  // DECORATION_SIDE = recyclerWidth / 2 - cellWidth / 2

  private void setThumbsFactor (float factor) {
    if (this.thumbsFactor != factor) {
      this.thumbsFactor = factor;
      tgx101ApplyStripLayout();
      checkBottomComponentOffsets();
      checkBottomWrapY();
      checkThumbsItemAnimator();
      updateThumbsAlpha();
      updateBottomSpaceAlpha();
    }
  }

  private void checkNeedThumbs () {
    setNeedThumbs(needThumbPreviews());
  }

  private void setNeedThumbs (boolean needThumbs) {
    boolean prevNeedThumbs = thumbsAnimator != null && thumbsAnimator.getValue();
    if (prevNeedThumbs != needThumbs) {
      if (thumbsAnimator == null) {
        thumbsAnimator = new BoolAnimator(ANIMATOR_THUMBS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, BOTTOM_ANIMATION_DURATION);
      }
      if (needThumbs) {
        initThumbsRecyclerView();
        fillThumbItems();
        tgx101UpdateTuck(false); // a video opens with its strip already tucked
      }
      // (user 2026-12-05 recording 09:47 «прыгает ещё»): paging from a photo to a video the strip went away in the bottom's
      // animation and took the player 48 dp down with it — in a chat's media it comes and goes at once, as the bottom does
      boolean paging = mode == MODE_MESSAGES && commonFactor >= 1f;
      thumbsAnimator.setValue(needThumbs, commonFactor > 0f && !paging);
      tgx101CheckCaptionRow();
      if (paging) org.thunderdog.challegram.Tgx101Diag.mark("viewer: thumbs strip " + (needThumbs ? "shown" : "hidden") + " at once");
    } else if (needThumbs && mode == MODE_MESSAGES && !getArgumentsStrict().forceThumbs && thumbsAdapter.items.getMediaGroupId() != stack.getCurrent().getMessage().mediaAlbumId) {
      fillThumbItems();
    }
  }

  private void addMoreThumbItems (ArrayList<MediaItem> items, boolean onLeftSide) {
    if (items == null || items.isEmpty()) {
      return;
    }
    if (thumbsAnimator == null || !thumbsAnimator.getValue()) {
      checkNeedThumbs();
    } else {
      thumbsAdapter.items.addItems(items, onLeftSide, mode == MODE_MESSAGES && !getArgumentsStrict().forceThumbs);
    }
  }

  private boolean needThumbPreviews () {
    if (stack.getCurrentSize() <= 1) {
      return false;
    }
    // (user 2026-11-30, screenshot «если снизу есть мини-карточки — пусть они будут всё-таки»): the strip of thumbs is back
    // with the iPhone-style bottom too — but not in the profile's gallery
    if (getArgumentsStrict().tgx101NoThumbs && !getArgumentsStrict().forceThumbs) {
      return false;
    }
    if (mode == MODE_PROFILE || mode == MODE_CHAT_PROFILE || getArgumentsStrict().forceThumbs) {
      return true;
    }
    if (mode == MODE_MESSAGES) {
      // TGx101: past the swipe's middle, the incoming item's album decides (the strip is set there with the rest of the bottom)
      MediaItem current = tgx101BottomItem();
      int at = current != stack.getCurrent() ? stack.getAll().indexOf(current) : -1;
      MediaItem prev = at >= 0 ? stack.get(at - 1) : stack.getPrevious();
      MediaItem next = at >= 0 ? stack.get(at + 1) : stack.getNext();

      TdApi.Message currentMessage = current.getMessage();
      TdApi.Message prevMessage = prev != null ? prev.getMessage() : null;
      TdApi.Message nextMessage = next != null ? next.getMessage() : null;

      return currentMessage != null && currentMessage.mediaAlbumId != 0 && ((prevMessage != null && prevMessage.mediaAlbumId == currentMessage.mediaAlbumId) || (nextMessage != null && nextMessage.mediaAlbumId == currentMessage.mediaAlbumId));
    }
    return false;
  }

  private void fillThumbItems () {
    if (stack.getCurrentSize() <= 1) {
      throw new IllegalStateException();
    }
    int focusItemIndex = -1;
    MediaItem focusItem = stack.getCurrent();
    int indexInStack = -1;

    ArrayList<MediaItem> items = null;

    if (mode == MODE_PROFILE || mode == MODE_CHAT_PROFILE || getArgumentsStrict().forceThumbs) {
      items = new ArrayList<>(stack.getCurrentSize());
      items.addAll(stack.getAll());
      focusItemIndex = stack.getCurrentIndex();
      indexInStack = 0;
    } else if (mode == MODE_MESSAGES) {
      items = new ArrayList<>(TdConstants.MAX_MESSAGE_GROUP_SIZE);
      MediaItem currentItem = stack.getCurrent();
      long mediaGroupId = currentItem.getMessage().mediaAlbumId;
      if (mediaGroupId == 0) {
        throw new IllegalStateException();
      }
      int index = stack.getCurrentIndex();
      while (index - 1 >= 0) {
        MediaItem item = stack.get(index - 1);
        if (item.getMessage().mediaAlbumId != mediaGroupId) {
          break;
        }
        index--;
      }
      indexInStack = index;
      int stackSize = stack.getCurrentSize();
      while (index < stackSize) {
        MediaItem item = stack.get(index);
        if (item.getMessage().mediaAlbumId != mediaGroupId) {
          break;
        }
        if (item == focusItem) {
          focusItemIndex = items.size();
        }
        items.add(item);
        index++;
      }
    } else {
      throw new IllegalStateException();
    }

    if (indexInStack == -1) {
      throw new IllegalArgumentException();
    }

    if (items == null || items.isEmpty()) {
      throw new IllegalArgumentException();
    }

    if (focusItemIndex == -1) {
      throw new IllegalArgumentException();
    }

    ThumbItems thumbItems = new ThumbItems(thumbsAdapter, items, indexInStack);
    thumbItems.setFocusItem(focusItem, focusItemIndex, 1f);
    thumbsAdapter.setItems(thumbItems);
    ensureThumbsPosition(false, false);
  }

  private void clearThumbsView () {
    if (thumbsAdapter != null) {
      thumbsAdapter.setItems(null);
      thumbsRecyclerView.setItemAnimator(null);
    }
  }

  private void checkThumbsItemAnimator () {
    if (thumbsRecyclerView != null) {
      RecyclerView.ItemAnimator desiredItemAnimator = commonFactor == 1f && thumbsFactor > 0f ? thumbItemAnimator : null;
      if (thumbsRecyclerView.getItemAnimator() != desiredItemAnimator) {
        thumbsRecyclerView.setItemAnimator(desiredItemAnimator);
      }
    }
  }

  private static class ThumbItemDecoration extends RecyclerView.ItemDecoration {
    private final ThumbAdapter context;

    public ThumbItemDecoration (ThumbAdapter context) {
      this.context = context;
    }

    @Override
    public void getItemOffsets (Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
      ThumbView thumbView = ThumbViewHolder.getThumbView(view);
      MediaItem item = thumbView.getItem();
      ThumbItems items = thumbView.getItems();
      int parentWidth = parent.getMeasuredWidth();
      int itemWidth = context.controller.calculateThumbWidth();
      int distance = parentWidth / 2 - itemWidth / 2;
      if (items == null || item == null) {
        int adapterPosition = parent.getChildAdapterPosition(view);
        if (adapterPosition != RecyclerView.NO_POSITION) {
          int itemCount = parent.getAdapter().getItemCount();
          if (Lang.rtl()) {
            outRect.left = adapterPosition == itemCount - 1 ? distance : 0;
            outRect.right = adapterPosition == 0 ? distance : 0;
          } else {
            outRect.left = adapterPosition == 0 ? distance : 0;
            outRect.right = adapterPosition == itemCount - 1 ? distance : 0;
          }
        }
        return;
      }
      if (Lang.rtl()) {
        outRect.left = items.getLast() == item ? distance : 0;
        outRect.right = items.getFirst() == item ? distance : 0;
      } else {
        outRect.left = items.getFirst() == item ? distance : 0;
        outRect.right = items.getLast() == item ? distance : 0;
      }
    }

    @Override
    public void onDraw (Canvas c, RecyclerView parent, RecyclerView.State state) {
      final int childCount = parent.getChildCount();
      for (int i = 0; i < childCount; i++) {
        View view = parent.getChildAt(i);
        if (view == null) {
          continue;
        }
        ThumbView thumbView = ThumbViewHolder.getThumbView(view);
        ThumbItems thumbItems = thumbView.getItems();
        MediaItem thumbItem = thumbView.getItem();
        float expandAllowance = 1f - context.controller.thumbsScrollFactor;
        if (thumbItems != null && thumbItem != null) {
          float x = thumbView.getLeft() + thumbView.getMeasuredWidth() / 2f;
          int position = parent.getChildAdapterPosition(view);
          if (position == RecyclerView.NO_POSITION) {
            Integer tag = (Integer) view.getTag();
            if (tag != null) {
              position = tag;
            } else {
              position = thumbItems.indexOf(thumbItem);
              view.setTag(position);
            }
          } else {
            view.setTag(null);
          }
          if (position != RecyclerView.NO_POSITION) {
            float dx = thumbItems.getTranslationX(thumbItem, position, expandAllowance);
            if (Lang.rtl()) {
              x -= dx;
            } else {
              x += dx;
            }
          }
          thumbView.drawImage(c, (int) x, Screen.dp(THUMBS_PADDING), view.getAlpha(), expandAllowance);
        }
      }
    }
  }

  private static final int ANIMATOR_THUMBS_SCROLL = 22;
  private BoolAnimator thumbsScrollAnimator;
  private boolean applyingThumbScrollFix;
  private float thumbScrollFixStartValue;
  private int thumbScrollFixDistance, thumbScrollFixDone;

  private boolean areThumbsScrolling () {
    return thumbsScrollAnimator != null && thumbsScrollAnimator.getValue();
  }

  private boolean isAutoScrolling () {
    return autoThumbScroller != null && autoThumbScroller.isAnimating();
  }

  private void setThumbsScrolling (boolean isScrolling) {
    boolean prevIsScrolling = thumbsScrollAnimator != null && thumbsScrollAnimator.getValue();
    isScrolling = isScrolling && !isAutoScrolling();
    if (prevIsScrolling != isScrolling) {
      if (thumbsScrollAnimator == null) {
        thumbsScrollAnimator = new BoolAnimator(ANIMATOR_THUMBS_SCROLL, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 140l);
      }
      applyingThumbScrollFix = false;
      if (!isScrolling) {
        thumbRequestTime = 0;
        float startValue = thumbsScrollAnimator.getFloatValue();
        ensureThumbsPosition(true, true);
        if (startValue == 0f || desiredThumbScrollByX == 0) {
          ensureThumbsPosition(true, false);
        } else if (desiredThumbScrollByX != 0) {
          applyingThumbScrollFix = true;
          thumbScrollFixStartValue = startValue;
          thumbScrollFixDistance = desiredThumbScrollByX;
          thumbScrollFixDone = 0;
        }
      } else {
        cancelAutoThumbScroller();
        thumbsRecyclerView.cancelClick();
      }
      thumbsScrollAnimator.setValue(isScrolling, true);
    }
  }

  private boolean dropAutoThumbScroll () {
    return false;
    /*float factor = autoThumbScroller.getFactor();
    if (factor <= .5f) {
      factor
    }

    if (isAutoScrolling()) {

      controller.cancelAutoThumbScroller();
      controller.setThumbsScrolling(true);
    }*/
  }

  private long thumbRequestTime;
  private float getThumbStrength () {
    if (thumbRequestTime == 0) {
      return 1f;
    }
    long now = SystemClock.uptimeMillis();
    long ms = now - thumbRequestTime;
    if (ms > 100l) {
      return 1f;
    }
    return Math.max(0f, (float) ms / 200f);
  }

  private void detectThumbPosition () {
    ensureThumbsPosition(true, true);
    if (totalThumbScrollX == -1 || thumbsAdapter.items == null) {
      return;
    }
    int thumbsWidth = calculateThumbWidth();
    int index = Math.round((float) (totalThumbScrollX) / (float) thumbsWidth);
    if (fastShowMediaItem(thumbsAdapter.items.get(index), thumbsAdapter.items, index, false)) {
      thumbRequestTime = SystemClock.uptimeMillis();
    }
  }

  private boolean thumbsScrolled;

  private float thumbsScrollFactor;

  private void setThumbsScrollFactor (float factor) {
    if (this.thumbsScrollFactor != factor) {
      this.thumbsScrollFactor = factor;
      if (applyingThumbScrollFix) {
        float fixFactor = (thumbScrollFixStartValue - factor) / thumbScrollFixStartValue;
        int distance = (int) (fixFactor * (float) thumbScrollFixDistance);
        int distanceDiff = distance - thumbScrollFixDone;
        if (distanceDiff != 0) {
          thumbScrollFixDone = distance;
          thumbsRecyclerView.scrollBy(distanceDiff, 0);
        }
      }
      thumbsRecyclerView.invalidate();
    }
  }

  private void initThumbsRecyclerView () {
    if (thumbsRecyclerView != null) {
      return;
    }

    thumbItemAnimator = new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 140l);

    thumbsAdapter = new ThumbAdapter(context(), this);

    thumbsLayoutManager = new LinearLayoutManager(context(), LinearLayoutManager.HORIZONTAL, Lang.rtl());

    tgx101SizeThumbs();
    thumbsRecyclerView = new ThumbRecyclerView(context());
    thumbsRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      private boolean thumbsScrolling;

      @Override
      public void onScrollStateChanged (RecyclerView recyclerView, int newState) {
        boolean isScrolling = newState != RecyclerView.SCROLL_STATE_IDLE;
        if (!isScrolling) {
          thumbsScrolled = false;
          if (thumbsScrolling) {
            contentView.requestDisallowInterceptTouchEvent(false);
          }
        }
        thumbsScrolling = isScrolling;
        setThumbsScrolling(thumbsScrolling && thumbsScrolled);
      }

      @Override
      public void onScrolled (RecyclerView recyclerView, int dx, int dy) {
        if (!thumbsScrolled) {
          thumbsScrolled = Math.abs(dx) > 1 && thumbsScrolling;
          setThumbsScrolling(thumbsScrolling && thumbsScrolled);
        }
        if (dx != 0 && thumbsScrolling) {
          detectThumbPosition();
        }
      }
    });
    thumbsRecyclerView.setOverScrollMode(View.OVER_SCROLL_NEVER);
    thumbsRecyclerView.setController(this);
    thumbsRecyclerView.addItemDecoration(new ThumbItemDecoration(thumbsAdapter));
    thumbsRecyclerView.setItemAnimator(null);
    // (user 2026-12-03 15:32 recording «внизу появляется белая полоса под миниатюрами»): with the bar the strip has no
    // plate of its own from the start — tgx101UpdateStripShade took it off only later, so the strip's dark band stood over
    // the one shade and the photo under the gesture bar read as a light stripe beneath it
    if (!tgx101UseBar()) {
      thumbsRecyclerView.setBackgroundColor(Theme.getColor(ColorId.transparentEditor));
    }
    thumbsRecyclerView.setLayoutManager(thumbsLayoutManager);
    thumbsRecyclerView.setAdapter(thumbsAdapter);

    thumbsRecyclerView.setAlpha(0f);
    thumbsRecyclerView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    Views.setBottomMargin(thumbsRecyclerView, controlsMargin);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
      thumbsRecyclerView.setElevation(Screen.dp(3f));
      if (tgx101UseBar()) thumbsRecyclerView.setOutlineProvider(null); // no plate, no shadow of one
    }

    checkBottomWrapY();
    contentView.addView(thumbsRecyclerView);
    tgx101ApplyStripLayout(); // its factor may have run before: the strip lay the whole width, its cards under «share»
  }

  private int savedThumbsPosition = -1, savedThumbsOffset;

  private void saveThumbsPosition () {
    savedThumbsPosition = thumbsLayoutManager.findFirstVisibleItemPosition();
    View savedThumbView = thumbsLayoutManager.findViewByPosition(savedThumbsPosition);
    savedThumbsOffset = savedThumbView != null ? thumbsLayoutManager.getDecoratedLeft(savedThumbView) : 0;
  }

  private void restoreThumbsPosition (int shift) {
    if (savedThumbsPosition != -1) {
      savedThumbsPosition += shift;
      if (thumbsRecyclerView.getMeasuredWidth() > 0) {
        if (areThumbsScrolling()) {
          thumbsLayoutManager.scrollToPositionWithOffset(savedThumbsPosition, savedThumbsOffset);
        } else {
          ensureThumbsPosition(false, false);
        }
      }
    }
  }

  private int calculateThumbWidth () {
    return Screen.dp((mode == MediaViewController.MODE_PROFILE || mode == MediaViewController.MODE_CHAT_PROFILE) ? THUMBS_WIDTH_BIG : THUMBS_WIDTH_SMALL) + Screen.dp(THUMBS_SPACING_BETWEEN);
  }

  // Called when recyclerView width has been changed
  private void resetThumbsPositionByLayout () {
    if (thumbsRecyclerView == null || thumbsAnimator == null || !thumbsAnimator.getValue()) {
      return;
    }
    cancelAutoThumbScroller();
    thumbsRecyclerView.invalidateItemDecorations();
    ensureThumbsPosition(false, false);
  }

  private FactorAnimator autoThumbScroller;
  private int autoScrollDistance, autoScrollDistanceLast;
  private ThumbItems autoScrollItems;
  private float autoScrollStartValue;
  private static final int ANIMATOR_THUMBS_AUTO_SCROLLER = 23;

  private void cancelAutoThumbScroller () {
    if (autoThumbScroller != null) {
      autoThumbScroller.forceFactor(0f);
      autoScrollItems = null;
    }
  }

  private void setAutoThumbScrollFactor (float factor) {
    int distance = (int) ((float) autoScrollDistance * factor);
    int distanceDiff = distance - autoScrollDistanceLast;
    if (distance != 0) {
      autoScrollDistanceLast = distance;
      thumbsRecyclerView.scrollBy(distanceDiff * (Lang.rtl() ? -1 : 1), 0);
    }
    float expandFactor = autoScrollStartValue + (1f - autoScrollStartValue) * factor;
    if (autoScrollItems.expandFactor != expandFactor) {
      autoScrollItems.expandFactor = expandFactor;
      thumbsRecyclerView.invalidate();
    }
  }

  // Called when thumbnail was clicked
  private boolean fastShowMediaItem (MediaItem item, ThumbItems items, int index, boolean animatePosition) {
    if (item == null || items == null) {
      return false;
    }
    if (index == -1) {
      return false;
    }
    if (mediaView == null || mediaView.isMovingItem() || inForceEditMode()) {
      return false;
    }
    /*TODO?
    if (animatePosition && items.expandFactor != 1f && items.expandFactor != 0f) {
      return false;
    }*/
    boolean changed = items.getFocusItemPosition() != index;
    if (changed && animatePosition) {
      items.swapFocusWithSecondary();
      items.setFocusItem(item, index, items.expandFactor);
    } else {
      if (items.setExpandingItems(index, -1, items.expandFactor)) {
        thumbsRecyclerView.invalidate();
      }
    }
    if (changed) {
      mediaView.getBaseCell().setMedia(item, true, Screen.dp(THUMBS_HEIGHT) + Screen.dp(THUMBS_PADDING) * 2, animatePosition ? 1.0f : getThumbStrength());
      stack.forceIndex(items.indexInStack + index);
    }
    if (animatePosition) {
      float expandFactor = items.expandFactor;
      items.expandFactor = 1f;
      ensureThumbsPosition(true, true);
      items.expandFactor = expandFactor;
      cancelAutoThumbScroller();
      thumbsRecyclerView.stopScroll();
      if (desiredThumbScrollByX == 0) {
        ensureThumbsPosition(true, false);
        thumbsRecyclerView.invalidate();
      } else {
        autoScrollItems = items;
        autoScrollStartValue = items.expandFactor;
        autoScrollDistance = desiredThumbScrollByX;
        autoScrollDistanceLast = 0;
        if (autoThumbScroller == null) {
          autoThumbScroller = new FactorAnimator(ANIMATOR_THUMBS_AUTO_SCROLLER, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
        }
        autoThumbScroller.animateTo(1f);
      }
    }
    return changed;
  }

  private int totalThumbScrollX, desiredThumbScrollX;
  private int desiredThumbScrollByX;

  private void ensureThumbsPosition (boolean scrollBy, boolean onlyMeasure) {
    if (thumbsRecyclerView.getMeasuredWidth() > 0 && thumbsAdapter.items != null) {
      ensureThumbsPosition(scrollBy, onlyMeasure, thumbsAdapter.items.getFocusItemPosition());
    }
  }

  private void ensureThumbsPosition (boolean scrollBy, boolean onlyMeasure, int desiredPosition) {
    int firstVisiblePosition = thumbsLayoutManager.findFirstVisibleItemPosition();
    View firstVisibleView = firstVisiblePosition != RecyclerView.NO_POSITION ? thumbsLayoutManager.findViewByPosition(firstVisiblePosition) : null;
    int firstVisibleOffset = firstVisibleView != null ? Lang.rtl() ? thumbsRecyclerView.getMeasuredWidth() - thumbsLayoutManager.getDecoratedRight(firstVisibleView) : thumbsLayoutManager.getDecoratedLeft(firstVisibleView) : 0;

    final int thumbWidth = calculateThumbWidth();
    int halfParentWidth = thumbsRecyclerView.getMeasuredWidth() / 2;
    int offsetX = halfParentWidth - thumbWidth / 2;

    int totalScrollX;
    if (firstVisiblePosition != RecyclerView.NO_POSITION && firstVisibleView != null) {
      totalScrollX = -firstVisibleOffset + thumbWidth * firstVisiblePosition;
      if (firstVisiblePosition > 0) {
        totalScrollX += offsetX;
      }
      if (totalScrollX < 0) {
        totalScrollX = 0;
      }
    } else {
      totalScrollX = -1;
    }
    int desiredScrollX = -1;

    if (desiredPosition != -1) {
      int desiredOffset = desiredPosition != 0 ? offsetX : 0;
      int secondaryPosition = thumbsAdapter.items.getSecondaryItemPosition();
      if (secondaryPosition != -1) {
        float expandFactor = thumbsAdapter.items.getExpandFactor();
        if (secondaryPosition < desiredPosition) {
          desiredOffset += (int) ((float) (thumbWidth * (desiredPosition - secondaryPosition)) * (1f - expandFactor));
        } else if (secondaryPosition > desiredPosition) {
          desiredOffset -= (int) ((float) (thumbWidth * (secondaryPosition - desiredPosition)) * (1f - expandFactor));
        }
        // TODO skip items, if (desiredOffset / thumbsWidth) != 0
      }
      if (scrollBy && totalScrollX != -1) {
        desiredScrollX = desiredPosition * thumbWidth - desiredOffset;
        if (desiredPosition != 0) {
          desiredScrollX += offsetX;
        }
        if (desiredScrollX != totalScrollX && !onlyMeasure) {
          thumbsRecyclerView.scrollBy((desiredScrollX - totalScrollX) * (Lang.rtl() ? -1 : 1), 0);
        } else {
          desiredThumbScrollByX = desiredScrollX - totalScrollX;
        }
      } else {
        if (!onlyMeasure) {
          thumbsLayoutManager.scrollToPositionWithOffset(desiredPosition, desiredOffset);
        } else {
          desiredThumbScrollByX = 0;
        }
      }
    }

    if (onlyMeasure) {
      totalThumbScrollX = totalScrollX;
      desiredThumbScrollX = desiredScrollX;
    }
  }

  private float slideFactor;

  @Override
  public void onFactorChanged (MediaView view, float factor) {
    tgx101FadeCaptionWithPage(factor);
    if (thumbsAnimator == null || !thumbsAnimator.getValue() || thumbsAdapter.items == null) {
      return;
    }

    this.slideFactor = factor;

    int focusItemIndex = stack.getCurrentIndex();

    int secondaryItemIndex = -1;
    float expandFactor = 1f;
    if (factor < 0f && focusItemIndex > 0) {
      secondaryItemIndex = thumbsAdapter.items.stackIndexToLocalIndex(focusItemIndex - 1);
      expandFactor = 1f + factor;
    } else if (factor > 0f && focusItemIndex + 1 < stack.getCurrentSize()) {
      secondaryItemIndex = thumbsAdapter.items.stackIndexToLocalIndex(focusItemIndex + 1);
      expandFactor = 1f - factor;
    }
    if (secondaryItemIndex == -1) {
      expandFactor = 1f;
    }
    focusItemIndex = thumbsAdapter.items.stackIndexToLocalIndex(focusItemIndex);
    if (focusItemIndex == -1) {
      return;
    }

    if (thumbsAdapter.items.setExpandingItems(focusItemIndex, secondaryItemIndex, expandFactor)) {
      ensureThumbsPosition(true, false);
      thumbsRecyclerView.invalidate();
    }
  }

  private static class ThumbRecyclerView extends RecyclerView implements Runnable, ClickHelper.Delegate {
    private final ClickHelper clickHelper;

    public ThumbRecyclerView (Context context) {
      super(context);
      this.clickHelper = new ClickHelper(this);
      this.clickHelper.setNoSound(true);
    }

    private boolean cancelClick;

    private MediaViewController controller;

    public void setController (MediaViewController controller) {
      this.controller = controller;
    }

    private int lastWidth;

    @Override
    protected void onMeasure (int widthSpec, int heightSpec) {
      super.onMeasure(widthSpec, heightSpec);
      int newWidth = getMeasuredWidth();
      if (lastWidth != newWidth) {
        lastWidth = newWidth;
        post(this);
      }
    }

    public void cancelClick () {
      cancelClick = true;
    }

    @Override
    public void run () {
      controller.resetThumbsPositionByLayout();
    }

    private boolean allowTouch () {
      return controller != null && (!controller.mediaView.isMovingItem() && controller.thumbsFactor == 1f) && Views.isValid(this);
    }

    private float tgx101DownY;

    @Override
    public boolean onTouchEvent (MotionEvent e) {
      if (controller != null && controller.tgx101ThumbsTucked()) {
        // the strip tucked under the player: a tap or a pull on its edge brings it out, not a jump to a card
        if (e.getActionMasked() == MotionEvent.ACTION_UP) controller.tgx101SetThumbsOpen(true);
        return true;
      }
      if (controller != null && controller.tgx101ThumbsOpened && e.getActionMasked() == MotionEvent.ACTION_DOWN) {
        tgx101DownY = e.getY();
      } else if (controller != null && controller.tgx101ThumbsOpened && e.getActionMasked() == MotionEvent.ACTION_MOVE && e.getY() - tgx101DownY > Screen.dp(28f)) {
        MediaItem current = controller.stack != null ? controller.stack.getCurrent() : null;
        if (current != null && current.isVideo() && !current.isGifType()) {
          controller.tgx101SetThumbsOpen(false); // pulled down: back under the player
          cancelClick();
          return true;
        }
      }
      if (e.getAction() != MotionEvent.ACTION_DOWN || allowTouch()) {
        boolean down = e.getAction() == MotionEvent.ACTION_DOWN;
        if (down && controller.isAutoScrolling()) {
          if (!controller.dropAutoThumbScroll()) {
            return false;
          }
        }
        boolean res = super.onTouchEvent(e);
        if (down || !(cancelClick = cancelClick || controller.areThumbsScrolling())) {
          cancelClick = false;
          res = clickHelper.onTouchEvent(this, e) || res;
        }
        return res;
      }
      return false;
    }

    @Override
    public boolean onInterceptTouchEvent (MotionEvent e) {
      if (controller != null && controller.tgx101ThumbsTucked()) return true;
      return super.onInterceptTouchEvent(e) || (e.getAction() == MotionEvent.ACTION_DOWN && !allowTouch());
    }

    // Click

    @Override
    public boolean needClickAt (View view, float x, float y) {
      return true;
    }

    @Override
    public void onClickAt (View view, float x, float y) {
      if (controller.areThumbsScrolling() || y < 0 || y > getMeasuredHeight() || controller.thumbsScrolled || controller.isAutoScrolling()) {
        return;
      }
      final int childCount = getChildCount();
      for (int i = 0; i < childCount; i++) {
        View child = getChildAt(i);
        if (child == null) {
          continue;
        }
        ThumbView thumbView = ThumbViewHolder.getThumbView(child);
        MediaItem item = thumbView.getItem();
        ThumbItems items = thumbView.getItems();
        if (items != null && thumbView.getPreviewReceiver().isInsideReceiver(x, y)) {
          if (controller.fastShowMediaItem(item, items, items.indexOf(item), true)) {
            ViewUtils.onClick(this);
            return;
          }
        }
      }
    }
  }

  private static class ThumbView extends View implements AttachDelegate, MediaItem.ThumbExpandChangeListener, Destroyable, InvalidateContentProvider {
    private final DoubleImageReceiver preview;
    private final AvatarReceiver avatarReceiver;

    private ThumbItems items;
    private MediaItem item;

    private Receiver getPreviewReceiver () {
      return item != null && item.isAvatar() ? avatarReceiver : this.preview;
    }

    public ThumbView (Context context, RecyclerView drawTarget) {
      super(context);
      preview = new DoubleImageReceiver(drawTarget, 0);
      avatarReceiver = new AvatarReceiver(drawTarget);
      avatarReceiver.setFullScreen(true, false);
      avatarReceiver.setScaleMode(AvatarReceiver.ScaleMode.CENTER_CROP);
    }

    @Override
    public void performDestroy () {
      preview.destroy();
      avatarReceiver.destroy();
    }

    @Override
    public void onThumbExpandFactorChanged (MediaItem item) {
      if (getParent() != null) {
        ((ViewGroup) getParent()).invalidate();
      }
    }

    private boolean isAttached = true;

    @Override
    public void attach () {
      preview.attach();
      avatarReceiver.attach();
      isAttached = true;
      if (item != null) {
        item.attachToThumbView(this);
      }
    }

    @Override
    public void detach () {
      preview.detach();
      avatarReceiver.detach();
      isAttached = false;
      if (item != null) {
        item.detachFromThumbView(this);
      }
    }

    @Override
    public boolean invalidateContent (Object cause) {
      if (this.item != null && this.item.getPreviewImageFile() == null && (Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE || this.item.isLoaded())) {
        if (this.item.isAvatar()) {
          this.item.requestAvatar(this.avatarReceiver, false);
          preview.clear();
        } else {
          this.preview.getImageReceiver().requestFile(item.getThumbImageFile(Screen.dp(THUMBS_HEIGHT) + Screen.dp(THUMBS_PADDING) * 2, false));
          avatarReceiver.clear();
        }
        return true;
      }
      return false;
    }

    public MediaItem getItem () {
      return item;
    }

    public ThumbItems getItems () {
      return items;
    }

    public void setItem (MediaItem item, ThumbItems items) {
      if (this.item != item) {
        if (this.item != null && isAttached) {
          this.item.detachFromThumbView(this);
        }
        this.item = item;
        this.items = items;
        if (item.isAvatar()) {
          item.requestAvatar(avatarReceiver, false);
          preview.clear();
        } else {
          preview.requestFile(item.getThumbImageMiniThumb(), item.getThumbImageFile(Screen.dp(THUMBS_HEIGHT) + Screen.dp(THUMBS_PADDING) * 2, false));
          avatarReceiver.clear();
        }
        // preview.requestFile(item != null ? item.getThumbImageFile(Screen.dp(THUMBS_HEIGHT) + Screen.dp(THUMBS_PADDING) * 2, false) : null);
        layoutImage();
        if (isAttached) {
          item.attachToThumbView(this);
        }
        invalidate();
      } else if (this.items != items) {
        this.items = items;
        invalidate();
      }
    }

    private int thumbStartWidth, thumbEndWidth, thumbHeight;

    private boolean layoutImage () {
      int totalPaddingHorizontal = Screen.dp(THUMBS_SPACING_BETWEEN);
      int paddingVertical = Screen.dp(THUMBS_PADDING);
      int width = getMeasuredWidth();
      int height = getMeasuredHeight();

      if (width == 0 || height == 0) {
        return false;
      }

      int thumbHeight = (height - paddingVertical * 2);

      int startWidth = (width - totalPaddingHorizontal);
      int endWidth = ThumbItems.getEndWidth(item, startWidth, thumbHeight);

      if (this.thumbStartWidth != startWidth || this.thumbEndWidth != endWidth || this.thumbHeight != thumbHeight) {
        this.thumbStartWidth = startWidth;
        this.thumbEndWidth = endWidth;
        this.thumbHeight = thumbHeight;
        return true;
      }
      return false;
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      layoutImage();
    }

    public void drawImage (Canvas c, int centerX, int startY, float alpha, float expandAllowance) {
      layoutImage();

      if (thumbStartWidth == 0 || thumbHeight == 0) {
        return;
      }

      float expandFactor = items != null ? items.getExpandFactor(item) * expandAllowance : 0f;
      int thumbWidth = thumbStartWidth + (int) ((float) (thumbEndWidth - thumbStartWidth) * expandFactor);

      Receiver preview = getPreviewReceiver();
      if (alpha != 1f) {
        preview.setPaintAlpha(alpha);
      }
      int startX = centerX - thumbWidth / 2;
      // TGx101 (user 2026-12-03 «активная миниатюра должна немножечко быть увеличена, чтобы было понятно, на какой
      // фотографии ты находишься»): the current one stands 3 dp taller at each end (inside the strip's 9 dp padding)
      int grow = Math.round(Screen.dp(3f) * expandFactor);
      preview.setBounds(startX - grow, startY - grow, startX + thumbWidth + grow, startY + thumbHeight + grow); // within the 5 dp the current one has aside
      if (preview.needPlaceholder()) {
        preview.drawPlaceholderRounded(c, 0, 0x10ffffff);
      }
      preview.draw(c);

      if (alpha != 1f) {
        preview.restorePaintAlpha();
      }
    }
  }

  private static class ThumbViewHolder extends RecyclerView.ViewHolder {
    public ThumbViewHolder (View itemView) {
      super(itemView);
    }

    public static ThumbViewHolder create (Context context, MediaViewController controller) {
      ThumbView thumbView = new ThumbView(context, controller.thumbsRecyclerView);
      thumbView.setLayoutParams(new RecyclerView.LayoutParams(controller.calculateThumbWidth(), Screen.dp(THUMBS_PADDING) * 2 + Screen.dp(THUMBS_HEIGHT)));
      return new ThumbViewHolder(thumbView);
      /*thumbView.setLayoutParams(FrameLayout.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      FrameLayout wrapView = new FrameLayout(context);
      wrapView.setLayoutParams(new RecyclerView.LayoutParams(controller.calculateThumbWidth(), ViewGroup.LayoutParams.MATCH_PARENT));
      wrapView.addView(thumbView);
      return new ThumbViewHolder(wrapView);*/
    }

    private static ThumbView getThumbView (View v) {
      return (ThumbView) v; // v instanceof ThumbView ? (ThumbView) v : (ThumbView) ((ViewGroup) v).getChildAt(0);
    }
  }

  private static class ThumbItems {
    private final ThumbAdapter adapter;
    private final ArrayList<MediaItem> items;
    private int indexInStack;

    public ThumbItems (ThumbAdapter adapter, ArrayList<MediaItem> items, int indexInStack) {
      this.adapter = adapter;
      this.items = items;
      this.indexInStack = indexInStack;
    }

    public int stackIndexToLocalIndex (int stackIndex) {
      return items == null || stackIndex < indexInStack || stackIndex >= indexInStack + items.size() ? -1 : stackIndex - indexInStack;
    }

    public int getIndexInStack () {
      return indexInStack;
    }

    public long getMediaGroupId () {
      return items.get(0).getMessage().mediaAlbumId;
    }

    public int indexOf (MediaItem item) {
      return items.indexOf(item);
    }

    public int size () {
      return items != null ? items.size() : 0;
    }

    public MediaItem get (int i) {
      return items != null && i >= 0 && i < items.size() ? items.get(i) : null;
    }

    public MediaItem getFirst () {
      return get(0);
    }

    public MediaItem getLast () {
      return items != null && !items.isEmpty() ? items.get(items.size() - 1) : null;
    }

    public void deleteItem (int indexInStack, MediaItem item) {
      if (this.indexInStack > indexInStack) {
        this.indexInStack--;
      }
      int index = indexOf(item);
      if (index != -1) {
        items.remove(index);
        adapter.notifyItemRemoved(index);
        adapter.controller.thumbsRecyclerView.invalidateItemDecorations();
      }
    }

    public void replaceItem (int indexInStack, MediaItem oldItem, MediaItem newItem) {
      if (secondaryItem == oldItem) {
        secondaryItem = newItem;
      }
      if (focusItem == oldItem) {
        focusItem = newItem;
      }
      int index = indexOf(oldItem);
      if (index != -1) {
        items.set(index, newItem);
        adapter.notifyItemChanged(index);
        adapter.controller.thumbsRecyclerView.invalidateItemDecorations();
      }
    }

    public void addItems (ArrayList<MediaItem> items, boolean onTop, boolean checkMediaGroupId) {
      final int totalAddedCount = items.size();
      if (checkMediaGroupId) {
        ArrayList<MediaItem> addItems = null;

        long mediaGroupId = this.items.get(0).getMessage().mediaAlbumId;
        int estimatedSize = Math.max(1, TdConstants.MAX_MESSAGE_GROUP_SIZE - this.items.size());
        if (onTop) {
          final int size = items.size();
          for (int i = size - 1; i >= 0; i--) {
            MediaItem item = items.get(i);
            if (item.getMessage().mediaAlbumId != mediaGroupId) {
              break;
            }
            if (addItems == null) {
              addItems = new ArrayList<>(estimatedSize);
            }
            addItems.add(item);
          }
        } else {
          for (MediaItem item : items) {
            if (item.getMessage().mediaAlbumId != mediaGroupId) {
              break;
            }
            if (addItems == null) {
              addItems = new ArrayList<>(estimatedSize);
            }
            addItems.add(item);
          }
        }

        if (addItems == null) {
          if (onTop) {
            indexInStack += totalAddedCount;
          }
          return;
        }

        items = addItems;
      }

      int addedItemCount = items.size();
      if (onTop) {
        indexInStack += (totalAddedCount - addedItemCount);
      }

      int insertIndex;
      int changedIndex;
      if (onTop) {
        insertIndex = 0;
        changedIndex = items.size();
        this.items.addAll(0, items);
      } else {
        insertIndex = this.items.size();
        changedIndex = insertIndex - 1;
        this.items.addAll(items);
      }

      if (adapter.items == this) {
        if (onTop) {
          shiftPositions(addedItemCount);
        }
        adapter.controller.saveThumbsPosition();
        adapter.notifyItemRangeInserted(insertIndex, addedItemCount);
        adapter.notifyItemChanged(insertIndex);
        adapter.controller.thumbsRecyclerView.invalidateItemDecorations();
        adapter.controller.restoreThumbsPosition(onTop ? addedItemCount : 0);
      }
    }

    private MediaItem focusItem;
    private int focusItemPosition = -1;

    private MediaItem secondaryItem;
    private int secondaryItemPosition = -1;

    private void shiftPositions (int shift) {
      if (focusItemPosition != -1) {
        focusItemPosition += shift;
      }
      if (secondaryItemPosition != -1) {
        secondaryItemPosition += shift;
      }
    }

    public boolean setExpandingItems (int focusItemPosition, int secondaryItemPosition, float expandFactor) {
      if (this.focusItemPosition != focusItemPosition || this.secondaryItemPosition != secondaryItemPosition || this.expandFactor != expandFactor) {
        this.focusItemPosition = focusItemPosition;
        this.focusItem = get(focusItemPosition);
        this.secondaryItemPosition = secondaryItemPosition;
        this.secondaryItem = get(secondaryItemPosition);
        this.expandFactor = expandFactor;
        return true;
      }
      return false;
    }

    public int getFocusItemPosition () {
      return focusItemPosition;
    }

    public int getSecondaryItemPosition () {
      return secondaryItemPosition;
    }

    public float getExpandFactor () {
      return expandFactor;
    }

    public void setFocusItem (MediaItem item, int position, float expandFactor) {
      this.focusItem = item;
      this.focusItemPosition = position;
      this.expandFactor = expandFactor;
    }

    public void setSecondaryItem (MediaItem item, int position) {
      this.secondaryItem = item;
      this.secondaryItemPosition = position;
    }

    public static int getEndWidth (MediaItem item, int startWidth, int thumbHeight) {
      int endWidth = 0;
      if (item != null) {
        int sourceWidth = item.getWidth();
        int sourceHeight = item.getHeight();
        float scale = sourceHeight != 0 ? (float) thumbHeight / (float) sourceHeight : 1f;
        endWidth = (int) ((float) sourceWidth * scale);
      }
      return Math.min(Math.max(startWidth, endWidth), Screen.dp(THUMBS_WIDTH_MAX));
    }

    private float expandFactor;

    public void swapFocusWithSecondary () {
      int tempPosition = secondaryItemPosition;
      MediaItem tempItem = secondaryItem;

      secondaryItemPosition = focusItemPosition;
      secondaryItem = focusItem;

      focusItemPosition = tempPosition;
      focusItem = tempItem;

      expandFactor = 1f - expandFactor;
    }

    public float getExpandFactor (MediaItem item) {
      return item == null ? 0f : item == focusItem ? expandFactor : item == secondaryItem ? 1f - expandFactor : 0f;
    }

    public float getTranslationX (MediaItem item, int position, float expandAllowance) {
      float x = 0;
      float add = Screen.dp(THUMBS_SPACING_ADD);
      float expandFactor = this.expandFactor * expandAllowance;
      int thumbHeight = Screen.dp(THUMBS_HEIGHT);
      int startWidth = adapter.controller.calculateThumbWidth();
      if (focusItem != null && focusItem != item && expandFactor > 0f) {
        int endWidth = getEndWidth(focusItem, startWidth, thumbHeight);
        x += (add + (endWidth - startWidth) / 2) * expandFactor * (position < focusItemPosition ? -1f : 1f);
      }
      if (secondaryItem != null && secondaryItem != item && expandFactor < 1f) {
        int endWidth = getEndWidth(secondaryItem, startWidth, thumbHeight);
        x += (add + (endWidth - startWidth) / 2) * (1f - expandFactor) * (position < secondaryItemPosition ? -1f : 1f);
      }
      return x;
    }
  }

  private static class ThumbAdapter extends RecyclerView.Adapter<ThumbViewHolder> {
    private final Context context;
    private final MediaViewController controller;

    private ThumbItems items;

    public ThumbAdapter (Context context, MediaViewController controller) {
      this.context = context;
      this.controller = controller;
    }

    public void setItems (ThumbItems items) {
      if (this.items == null) {
        this.items = items;
        if (items != null) {
          notifyItemRangeInserted(0, items.size());
        }
      } else if (items == null) {
        int oldItemCount = this.items.size();
        this.items = null;
        if (oldItemCount > 0) {
          notifyItemRangeRemoved(0, oldItemCount);
        }
      } else if (this.items.size() == items.size()) {
        this.items = items;
        notifyItemRangeChanged(0, items.size());
      } else {
        int oldItemCount = this.items.size();
        this.items = null;
        notifyItemRangeRemoved(0, oldItemCount);
        this.items = items;
        notifyItemRangeInserted(0, items.size());
      }
    }

    @Override
    public ThumbViewHolder onCreateViewHolder (ViewGroup viewGroup, int i) {
      return ThumbViewHolder.create(context, controller);
    }

    @Override
    public int getItemCount () {
      return items != null ? items.size() : 0;
    }

    @Override
    public void onBindViewHolder (ThumbViewHolder holder, int index) {
      ThumbView thumbView = ThumbViewHolder.getThumbView(holder.itemView);
      if (items != null) {
        MediaItem item = items.get(index);
        thumbView.setItem(item, items);
        int threshold = Math.max(LOAD_THRESHOLD, controller.thumbsRecyclerView.getChildCount());
        if (index >= items.size() - threshold) {
          controller.loadMoreIfNeeded(true, true);
        } else if (index - threshold <= 0) {
          controller.loadMoreIfNeeded(true, false);
        }
      } else {
        thumbView.setItem(null, null);
      }
    }

    @Override
    public void onViewAttachedToWindow (ThumbViewHolder holder) {
      Views.attach(ThumbViewHolder.getThumbView(holder.itemView));
    }

    @Override
    public void onViewDetachedFromWindow (ThumbViewHolder holder) {
      Views.detach(ThumbViewHolder.getThumbView(holder.itemView));
    }
  }

  // CreateView

  @Override
  protected View onCreateView (Context context) {
    androidx.core.os.TraceCompat.beginSection("v: start"); // TGx101: the steps of making the viewer, as trace sections (a tap on a photo, perfetto 23:39)
    context().closeOtherPips();
    // decided before going fullscreen: that took the keyboard away before the viewer was even made (journal 19:49:45)
    tgx101OverKb = (mode == MODE_MESSAGES || mode == MODE_SIMPLE) && context().isKeyboardVisible() && canRunFullscreen();

    if (SET_FULLSCREEN_ON_OPEN) {
      if (tgx101LandscapeWindow()) {
        // TGx101 (user 2026-10-04): in landscape the status bar going away relays the chat (it jumped up and
        // stretched before the photo even started to grow) — go fullscreen once the viewer covers it
        tgx101FullscreenDeferred = true;
      } else {
        setFullScreen(true);
      }
    }

    tgx101Lap("v: pip, popup");
    restorePipFactors();

    popupView = new PopupLayout(context);
    popupView.setOverlayStatusBar(true);
    popupView.setShowListener(this);
    if (mode == MODE_SECRET) {
      popupView.setIgnoreHorizontal();
    }
    if (mode == MODE_GALLERY) {
      popupView.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    if (isFromCamera) {
      popupView.setIgnoreSystemNavigationBar(true);
    }
    popupView.setTouchProvider(this);
    popupView.setActivityListener(new BaseActivity.ActivityListener() {
      @Override
      public void onActivityPause () {
        tgx101VideoRate.stop();
        if (org.thunderdog.challegram.ui.Tgx101SystemPip.isOn(context()) || tgx101SysPipSoundOnly) {
          // TGx101 (user 2026-12-06): the app goes into the system's small window — the video plays on there
          org.thunderdog.challegram.Tgx101Diag.mark("pip: app paused for the system window — the video keeps playing");
        } else {
          mediaView.onMediaActivityPause();
        }
        MediaItem item = stack.getCurrent();
        if (item != null && item.isViewOnce()) {
          item.viewContent(true);
        }
      }

      @Override
      public void onActivityResume () {
        mediaView.onMediaActivityResume();
        tgx101VideoRate.stir();
        tgx101SoundOnlyOnReturn();
      }

      @Override
      public void onActivityDestroy () { }

      @Override
      public void onActivityPermissionResult (int code, boolean granted) { }
    });
    if (!canRunFullscreen()) {
      popupView.setNeedRootInsets();
      popupView.setHideKeyboard();
      popupView.init(false);
    } else if (tgx101OverKb) {
      // TGx101: the keyboard is up — the viewer opens in its own window above it (see PopupLayout#tgx101SetOverKeyboard)
      popupView.tgx101SetOverKeyboard();
      popupView.tgx101CoverNavigation();
      popupView.setNeedFullScreen(true);
      popupView.init(true);
      popupView.setIgnoreAllInsets(true);
    } else {
      popupView.setNeedRootInsets();
      popupView.init(true);
      popupView.setIgnoreAllInsets(true);
    }
    popupView.setBoundController(this);

    flingDetector = new FlingDetector(context, this);
    contentView = new FrameLayoutFix(context) {
      private int lastWidth, lastHeight;

      @Override
      protected void onAttachedToWindow () {
        super.onAttachedToWindow();
        setRootView(Views.findAncestor(this, RootFrameLayout.class, false));
      }

      @Override
      protected void onDetachedFromWindow () {
        super.onDetachedFromWindow();
        setRootView(null);
      }

      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        updatePipLayout(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec), true, true);
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (mode == MODE_GALLERY) {
          int newWidth = getMeasuredWidth();
          int newHeight = getMeasuredHeight();
          if (lastWidth == 0 || lastHeight == 0) {
            lastWidth = newWidth;
            lastHeight = newHeight;
          } else if (lastWidth != newWidth || lastHeight != newHeight) {
            lastWidth = newWidth;
            lastHeight = newHeight;
            resetMediaPaddings(currentSection);
          }
        }
      }

      // TGx101 (user 2026-10-04): a zoomed photo pans as usual; once its top edge is on screen the same drag down
      // turns into pull-to-close (the photo follows the finger, the chat shows through, short pulls spring back)
      private boolean tgx101ZoomTracking, tgx101ZoomPull, tgx101ZoomStartedAtTop, tgx101ZoomPast;
      private android.widget.TextView tgx101PullHint;

      private void tgx101ShowPullHint (boolean show) {
        if (show && tgx101PullHint == null) {
          tgx101PullHint = new android.widget.TextView(getContext());
          tgx101PullHint.setText(Lang.getString(R.string.Tgx101ReleaseToClose));
          tgx101PullHint.setTextColor(0xffffffff);
          tgx101PullHint.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14f);
          tgx101PullHint.setPadding(Screen.dp(14f), Screen.dp(7f), Screen.dp(14f), Screen.dp(7f));
          android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
          bg.setColor(0xcc161c22);
          bg.setCornerRadius(Screen.dp(18f));
          tgx101PullHint.setBackground(bg);
          FrameLayoutFix.LayoutParams lp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
          lp.topMargin = Screen.dp(96f);
          tgx101PullHint.setAlpha(0f);
          addView(tgx101PullHint, lp);
        }
        if (tgx101PullHint != null) tgx101PullHint.animate().alpha(show ? 1f : 0f).setDuration(120).start();
      }
      private float tgx101ZoomTopY = Float.NaN, tgx101ZoomTopX;

      @Override
      public boolean dispatchTouchEvent (MotionEvent e) {
        tgx101TouchActivity(e); // TGx101: the controls hide 4 s after the last touch
        tgx101VideoRate.stir();
        if (tgx101ZoomPull) {
          int action = e.getActionMasked();
          if (action == MotionEvent.ACTION_MOVE) {
            // В2: light resistance (85 % of the finger); the close point is 12 % of the screen, so a drag
            // started below the middle still reaches it (user 2026-10-04: 28 % was out of reach there)
            float raw = Math.max(0f, e.getY() - slideStartY);
            setSlide(0f, raw * .85f, slideStartX, true, true);
            // a wide photo leaves little room above and below it — its warning comes sooner (user 2026-10-04)
            boolean wide = slideItem != null && slideItem.getWidth() > slideItem.getHeight();
            boolean past = lastSlideY >= getMeasuredHeight() * (wide ? .07f : .12f);
            if (past != tgx101ZoomPast) {
              tgx101ZoomPast = past;
              if (past) org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK);
              tgx101ShowPullHint(past);
            }
            return true;
          }
          if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            // only past the close point (vibration + hint): a flick does not close (user 2026-10-04: «нет страховки»)
            boolean apply = action == MotionEvent.ACTION_UP && tgx101ZoomPast;
            org.thunderdog.challegram.Tgx101Diag.mark("viewer: zoomed pull released at " + Math.round(lastSlideY) + " px → " + (apply ? "closed" : "back"));
            tgx101ZoomPull = false;
            tgx101ZoomPast = false;
            tgx101ShowPullHint(false);
            dropSlideMode(0f, apply ? 1f : 0f, apply);
            return true;
          }
          return true;
        }
        switch (e.getActionMasked()) {
          case MotionEvent.ACTION_DOWN: {
            // safety (user 2026-10-04): only a drag that STARTS with the top edge already on screen pulls to close;
            // a drag that pans the photo up to its edge just stops there
            MediaCellView downCell = mediaView.getBaseCell();
            tgx101ZoomStartedAtTop = downCell != null && downCell.tgx101ZoomedAtTop();
          }
            tgx101ZoomTracking = Settings.instance().tgx101ZoomPullClose() && mode != MODE_SECRET && (mode != MODE_GALLERY || currentSection == SECTION_CAPTION) && !inCaption && pipFactor == 0f && mediaView.isZoomed() && !tgx101Locked();
            tgx101ZoomTopY = Float.NaN;
            break;
          case MotionEvent.ACTION_POINTER_DOWN:
            tgx101ZoomTracking = false;
            break;
          case MotionEvent.ACTION_MOVE: {
            if (!tgx101ZoomTracking || e.getPointerCount() != 1) break;
            MediaCellView cell = mediaView.getBaseCell();
            if (cell != null && tgx101ZoomStartedAtTop && cell.tgx101ZoomedAtTop()) {
              if (Float.isNaN(tgx101ZoomTopY) || e.getY() < tgx101ZoomTopY) {
                tgx101ZoomTopY = e.getY();
                tgx101ZoomTopX = e.getX();
              } else if (Math.abs(e.getX() - tgx101ZoomTopX) > Screen.getTouchSlop() && Math.abs(e.getX() - tgx101ZoomTopX) >= e.getY() - tgx101ZoomTopY) {
                // a sideways pan with some downward drift: not a pull, stop watching this drag
                tgx101ZoomTracking = false;
              } else if (e.getY() - tgx101ZoomTopY > Screen.getTouchSlop() * 2 && e.getY() - tgx101ZoomTopY > Math.abs(e.getX() - tgx101ZoomTopX) * 2) {
                org.thunderdog.challegram.Tgx101Diag.mark("viewer: zoomed photo pulled down to close");
                MotionEvent cancel = MotionEvent.obtain(e);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                slideStartX = e.getX();
                slideStartY = tgx101ZoomTopY;
                setInSlideMode(e.getX(), tgx101ZoomTopY);
                tgx101ZoomPull = true;
                tgx101ZoomTracking = false;
                onTouchEvent(e);
                return true;
              }
            } else {
              tgx101ZoomTopY = Float.NaN;
            }
            break;
          }
        }
        return super.dispatchTouchEvent(e);
      }

      private float startX, startY, diffX, diffY;
      private float slideStartY;
      private float slideStartX;

      private boolean disallowIntercept;

      @Override
      public void requestDisallowInterceptTouchEvent (boolean disallowIntercept) {
        super.requestDisallowInterceptTouchEvent(disallowIntercept);
        this.disallowIntercept = disallowIntercept;
      }

      @Override
      public boolean onInterceptTouchEvent (MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN && disallowIntercept) {
          // TGx101 (user 2026-11-13 «не могу свернуть видео после смены свечения», log 13:08–13:09: every swipe «passed on»,
          // no slide): Android drops a child's «don't intercept» at each new touch without calling this method — our copy
          // stayed set after the player settings' list was scrolled, and no swipe closed the viewer again
          disallowIntercept = false;
          org.thunderdog.challegram.Tgx101Diag.mark("media viewer: a stale «don't intercept» dropped at the touch");
        }
        if (tgx101Locked()) {
          return false; // TGx101: the child lock layer takes every touch, no swipe closes the video
        }
        if (slideAnimator != null && slideAnimator.isAnimating()) {
          return true;
        }
        if (mode == MODE_SECRET || inCaption || (disallowIntercept && e.getAction() != MotionEvent.ACTION_DOWN)) {
          return super.onInterceptTouchEvent(e);
        }
        switch (e.getAction()) {
          case MotionEvent.ACTION_DOWN: {
            startX = e.getX();
            startY = e.getY();
            // TGx101 (user 2026-11-27 22:19 «перетаскивание окна не задевает ни одну кнопку»): the window is dragged from
            // anywhere on it, over its buttons too — a button gets only a tap; once the finger moves, the drag takes it
            listenCatchPip = false;
            if (pipFactor == 1f && pipControlsWrap != null && pipControlsWrap.getVisibility() == View.VISIBLE && (pipPositionAnimator == null || !pipPositionAnimator.isAnimating())) {
              float lx = e.getX() - pipControlsWrap.getX(), ly = e.getY() - pipControlsWrap.getY();
              listenCatchPip = lx >= 0 && ly >= 0 && lx < pipControlsWrap.getWidth() && ly < pipControlsWrap.getHeight();
            }
            listenCloseBySlide = canCloseBySlide() && pipFactor == 0f && !mediaView.isZoomed() && mediaView.isBaseVisible();
            // TGx101: a swipe that starts at the top edge is pulling the notification shade, not the photo
            if (e.getRawY() < Screen.getStatusBarHeight() + Screen.dp(32f)) {
              listenCloseBySlide = false;
            }
            // TGx101: with the player gestures on, a vertical swipe on a video is brightness / volume, not closing
            if (mediaView.tgx101GesturesActive(e.getX())) {
              listenCloseBySlide = false;
            }
            // TGx101: «Swipe down closes» switched off in the player settings
            if (mediaView.tgx101IsVideo() && !Settings.instance().tgx101PlayerSwipeClose()) {
              listenCloseBySlide = false;
            }
            // (user 2026-11-29 «ложные свайпы вниз не ушли — всё равно задеваю, когда свайпаю текст»; seen on the phone: a
            // stroke down folded the caption, it shrank, and the next stroke in the same place landed on the photo and
            // closed it) — a while after reading, where the text just was, a stroke is still the reader's
            if (tgx101Bar != null && android.os.SystemClock.uptimeMillis() - tgx101CaptionReadAt < 2500 && e.getRawY() >= tgx101CaptionReadTop) {
              listenCloseBySlide = false;
              tgx101CaptionReadAt = android.os.SystemClock.uptimeMillis(); // still reading — strokes in a row keep it so
              org.thunderdog.challegram.Tgx101Diag.mark("media viewer: no close — the caption was read here a moment ago");
            }
            break;
          }
          case MotionEvent.ACTION_MOVE: {
            if (listenCloseBySlide) {
              float x = e.getX();
              float y = e.getY();
              // TGx101 (user 2026-10-19 «выходить из просмотра не только свайпом сверху вниз, но и снизу вверх»): either way
              if (Math.abs(y - startY) >= Screen.getTouchSlopBig() && Math.abs(startX - x) < Screen.getTouchSlop() * 1.65f) {
                mediaView.dropPreview(MediaView.DIRECTION_AUTO, 0f);
                listenCloseBySlide = false;
                slideStartX = x;
                slideStartY = y;
                setInSlideMode(x, y);
                return true;
              } else if (Math.abs(startX - x) >= Screen.getTouchSlopY()) {
                listenCloseBySlide = false;
                break;
              }
            } else if (inSlideMode) {
              return true;
            } else if (listenCatchPip) {
              float x = e.getX();
              float y = e.getY();
              if (Math.max(Math.abs(startX - x), Math.abs(startY - y)) > Screen.getTouchSlopBig()) {
                listenCatchPip = false;
                diffX = startX - x;
                diffY = startY - y;
                startX = x;
                startY = y;
                setPipUp(true, 0f, 0f);
                return true;
              }
            } else if (isPipUp) {
              return true;
            }
            break;
          }
        }
        flingDetector.onTouchEvent(e);
        return super.onInterceptTouchEvent(e);
      }

      @Override
      public boolean onTouchEvent (MotionEvent e) {
        if (slideAnimator != null && slideAnimator.isAnimating()) {
          return true;
        }
        if (mode == MODE_SECRET) {
          return true;
        }
        flingDetector.onTouchEvent(e);
        switch (e.getAction()) {
          case MotionEvent.ACTION_MOVE: {
            if (isPipUp) {
              float x = e.getX();
              float y = e.getY();
              movePip(x - startX, y - startY, mediaView.getMeasuredWidth(), mediaView.getMeasuredHeight());
              return true;
            }
            if (inSlideMode) {
              float x = e.getX();
              float y = e.getY();
              // TGx101 (user 2026-11-19 «как в эталоне»): the picture follows the finger only up and down — no sideways
              // drift, no tilt
              tgx101FingerY = y;
              setSlide(0f, y - slideStartY, slideStartX, false, true); // up or down
              return true;
            }
            break;
          }
          case MotionEvent.ACTION_CANCEL:
          case MotionEvent.ACTION_UP: {
            if (isPipUp) {
              setPipUp(false, 0f, 0f);
              return true;
            }
            if (inSlideMode) {
              boolean apply = e.getAction() == MotionEvent.ACTION_UP && Math.abs(lastSlideY) >= Screen.dp(TGX101_CLOSE_DISTANCE_DP);
              org.thunderdog.challegram.Tgx101Diag.mark("media viewer: slide let go " + (e.getAction() == MotionEvent.ACTION_UP ? "" : "(cancelled) ") + "at " + Math.round(lastSlideY / Screen.dp(1f)) + " dp → " + (apply ? "closes" : "back"));
              dropSlideMode(0f, apply ? (lastSlideY < 0f ? -1f : 1f) : 0f, apply);
            }
            break;
          }
        }
        return super.onTouchEvent(e);
      }

      @Override
      protected void onDraw (Canvas c) {
        if (commonFactor == 0f) {
          return;
        }
        float alpha = Math.max(0f, Math.min(1f, commonFactor));

        final boolean saved = !TGX101_EVEN_BACKDROP && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT && path != null && !inSlideMode && lastSlideX == 0f && lastSlideY == 0f && currentThumb != null && commonFactor > 0f && commonFactor < 1f && !currentThumb.noBounce();
        final int saveCount = saved ? ViewSupport.clipPath(c, path) : Integer.MIN_VALUE;

        if (currentThumb != null && commonFactor < 1f && !inSlideMode && lastSlideX == 0f && lastSlideY == 0f) {
          currentThumb.drawPlaceholder(c);
        }

        alpha *= (1f - pipFactor);

        if (alpha > 0f) {
          int color = (int) (255f * alpha) << 24;
          c.drawColor(color);
        }

        if (saved) {
          ViewSupport.restoreClipPath(c, saveCount);
        }
      }
    };
    // (trace 2026-10-22): the whole viewer was one full-screen layer drawn again every frame of the flight (2–4 ms of the
    // GPU, a frame lost every ~40 ms); on a 90 Hz+ screen it is drawn as it is, like the navigation's slides
    if (Config.HARDWARE_MEDIA_VIEWER && org.thunderdog.challegram.tool.Screen.refreshRate() < 85f) {
      Views.setLayerType(contentView, View.LAYER_TYPE_HARDWARE);
    }
    contentView.setWillNotDraw(false);
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    tgx101Lap("v: media view");
    mediaView = new MediaView(context);
    mediaView.setFactorChangeListener(this);
    mediaView.prepare(mode != MODE_SECRET);
    tgx101Lap("v: update media");
    updateMediaView();
    mediaView.setCellCallback(this);
    mediaView.setBoundController(this);
    if (TGX101_HIDE_ON_ZOOM) UI.post(tgx101ZoomWatch, 300);
    mediaView.initWithStack(stack);
    stack.setCallback(this);
    mediaView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.addView(mediaView);
    // TGx101 (user 2026-11-01): a dark half-transparent play / pause button in the middle while the controls are shown
    tgx101CenterPlay = new View(context) {
      private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
      private final android.graphics.Path path = new android.graphics.Path();
      private final android.graphics.RectF bar = new android.graphics.RectF();
      @Override
      protected void onDraw (android.graphics.Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy);
        paint.setColor(0x80000000);
        c.drawCircle(cx, cy, r, paint);
        paint.setColor(0xffffffff);
        if (tgx101ShowsPause()) {
          float w = r * .16f, h = r * .44f, gap = r * .14f;
          bar.set(cx - gap - w, cy - h, cx - gap, cy + h); // RectF form: the float one is Android 5+ only
          c.drawRoundRect(bar, w / 3f, w / 3f, paint);
          bar.set(cx + gap, cy - h, cx + gap + w, cy + h);
          c.drawRoundRect(bar, w / 3f, w / 3f, paint);
        } else {
          float h = r * .46f;
          path.reset();
          path.moveTo(cx - h * .62f, cy - h);
          path.lineTo(cx + h * .95f, cy);
          path.lineTo(cx - h * .62f, cy + h);
          path.close();
          c.drawPath(path, paint);
        }
      }
    };
    tgx101CenterPlay.setOnClickListener(v -> {
      org.thunderdog.challegram.Tgx101Diag.mark("player: centre button → " + (isPlayingVideo ? "pause" : "play"));
      mediaView.tgx101PlayPause();
      tgx101ScheduleLockedHide();
    });
    tgx101CenterPlay.setAlpha(0f);
    tgx101CenterPlay.setVisibility(View.GONE);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      tgx101CenterPlay.setTranslationZ(Screen.dp(12f)); // the playing video's layer is lifted (pip elevation) — above it
    }
    contentView.addView(tgx101CenterPlay, FrameLayoutFix.newParams(Screen.dp(72f), Screen.dp(72f), Gravity.CENTER));
    // TGx101: the subtitle line, over the picture near the bottom
    tgx101SubtitleView = new android.widget.TextView(context);
    tgx101SubtitleView.setTextColor(0xffffffff);
    tgx101SubtitleView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 17f);
    tgx101SubtitleView.setGravity(Gravity.CENTER);
    tgx101SubtitleView.setShadowLayer(Screen.dp(3f), 0, Screen.dp(1f), 0xff000000);
    tgx101SubtitleView.setPadding(Screen.dp(10f), Screen.dp(3f), Screen.dp(10f), Screen.dp(3f));
    android.graphics.drawable.GradientDrawable subBg = new android.graphics.drawable.GradientDrawable();
    subBg.setColor(0x88000000);
    subBg.setCornerRadius(Screen.dp(6f));
    tgx101SubtitleView.setBackground(subBg);
    tgx101SubtitleView.setVisibility(View.GONE);
    FrameLayoutFix.LayoutParams subParams = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    subParams.bottomMargin = Screen.dp(170f); // above the caption and the player bar
    subParams.leftMargin = subParams.rightMargin = Screen.dp(16f);
    contentView.addView(tgx101SubtitleView, subParams);
    VideoPlayerView.tgx101CueSink = text -> {
      if (tgx101SubtitleView == null) return;
      tgx101SubtitleView.setText(text);
      tgx101SubtitleView.setVisibility(text != null ? View.VISIBLE : View.GONE);
      if (text != null) {
        tgx101SubtitleView.bringToFront(); // above the caption and the player bar
        org.thunderdog.challegram.Tgx101Diag.mark("player: subtitle shown");
      }
    };

    if (needHeader()) {
      tgx101Lap("v: header");
      headerCell = new DoubleHeaderView(context);
      headerCell.setThemedTextColor(this);
      headerCell.initWithMargin(measureButtonsPadding(), true);
      if (mode == MODE_PROFILE) {
        MediaItem item = stack.getCurrent();
        headerCell.setTitle(tdlib.senderName(item.getSourceSender()));
      } else if (mode == MODE_CHAT_PROFILE) {
        MediaItem item = stack.getCurrent();
        TdApi.Chat chat = tdlib.chat(item.getSourceChatId());
        headerCell.setTitle(chat != null ? tdlib.chatTitle(chat) : "Chat#" + item.getSourceChatId());
      }
      onMediaStackChanged(false);

      tgx101Lap("v: header");
      headerView = new HeaderView(context);
      final boolean tgx101SoftHeader = mode == MODE_MESSAGES || mode == MODE_SIMPLE;
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && (mode == MODE_MESSAGES || mode == MODE_SIMPLE) && !Config.DISABLE_VIEWER_ELEVATION) {
        headerView.setElevation(Screen.dp(3f)); // keeps the header above the photo
        if (tgx101SoftHeader) headerView.setOutlineProvider(null); // …without the shadow of a dark bar
      }
      attachHeaderViewWithoutNavigation(headerView);
      headerView.initWithSingleController(this, useEdgeToEdge() || ((SET_FULLSCREEN_ON_OPEN || canRunFullscreen()) && !Config.CUTOUT_ENABLED));
      headerView.getFilling().setShadowAlpha(0f);
      if (tgx101SoftHeader) {
        // TGx101 (user 2026-10-12: «превью у медиа вверху не чёрным, а прозрачным — сворачивание будет лучше выглядеть»):
        // no dark bar with a shadow over the top of the photo — a soft gradient only for the title and buttons to read on
        // user 2026-10-13 23:57 «прозрачный фон не подходит — кисточка и цифры не читаются»: a real dark plate (80 %),
        // still see-through enough for the collapse
        headerView.setBackgroundColor(0xcc000000);
        if (tgx101UseBar()) {
          // (user 2026-11-29 «шапку сделаем с такой же подложкой (тенью), как и текст»): with the iPhone-style bottom the header
          // has no plate either — the same soft shade as under the caption, from the top down past the header's edge
          headerView.setBackground(null);
          tgx101TopScrim = new View(context);
          // (user 2026-11-29 «затемни чуть больше — я бы вообще сделал без градиента, с таким затемнением, как у шапки без
          // блюра, но с плавным переходом внизу»): the old plate's 80 % flat down to the header's edge, then an eased fade
          tgx101TopScrim.setBackground(new Tgx101HeaderShade(0xcc, Screen.dp(TGX101_HEADER_FADE)));
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
            tgx101TopScrim.setElevation(Screen.dp(3f));
            tgx101TopScrim.setOutlineProvider(null);
          }
          contentView.addView(tgx101TopScrim, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, HeaderView.getSize(true) + Screen.dp(TGX101_HEADER_FADE), Gravity.TOP));
          headerView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            // (user 2026-11-29 «затемнение в шапке выходит далеко — должно заканчиваться через 13 пикселей после текста»)
            int want = (b - t) + Screen.dp(TGX101_HEADER_FADE);
            if (r - l != or - ol) {
              // turned on its side or back: the player's place and the header's shade differ there (2026-12-15)
              checkBottomComponentOffsets();
              tgx101TopScrim.invalidate();
            }
            ViewGroup.LayoutParams p = tgx101TopScrim.getLayoutParams();
            if (p.height != want) {
              p.height = want;
              tgx101TopScrim.setLayoutParams(p);
            }
          });
        }
      }
      int leftMargin = Screen.dp(68f);
      int rightMargin = measureButtonsPadding();
      Views.setMargins((FrameLayout.LayoutParams) headerCell.getLayoutParams(), Lang.rtl() ? rightMargin : leftMargin, headerView.getEffectiveTopOffset(), Lang.rtl() ? leftMargin : rightMargin, 0);
      if (tgx101NameHeader()) {
        // «N из M» under the header, as the reference: it moves and fades with the header (a child drawn past its edge)
        tgx101Counter = new android.widget.TextView(context);
        tgx101Counter.setTextColor(0xffffffff);
        tgx101Counter.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15f);
        // (user 2026-11-25, the reference's screenshot «обрати внимание на фон цифр»): a dark see-through pill under the words
        android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
        pill.setColor(0x8c2a2a2a);
        pill.setCornerRadius(Screen.dp(16f));
        tgx101Counter.setBackground(pill);
        tgx101Counter.setPadding(Screen.dp(12f), Screen.dp(4f), Screen.dp(12f), Screen.dp(5f));
        tgx101Counter.setAlpha(0f);
        onMediaStackChanged(false);
      }
      contentView.addView(headerView);
      if (tgx101Counter != null) {
        // (user 2026-11-25 «где кол-во медиа?»): inside the header it was clipped by the header's own edge — now a sibling
        // right under it that follows the header's place and fade every frame
        contentView.addView(tgx101Counter, FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) tgx101Counter.setElevation(Screen.dp(3f));
        final View header = headerView;
        org.thunderdog.challegram.U.tgx101BeforeEachFrame(tgx101Counter, () -> {
          if (tgx101Counter == null) return true;
          float y = header.getTop() + header.getTranslationY() + header.getHeight() + Screen.dp(8f);
          if (tgx101Counter.getTranslationY() != y) tgx101Counter.setTranslationY(y);
          // (user 2026-11-25, as the reference: «количество показывается в первый раз; скрыл превью нажатием — повторно цифры уже
          // не появляются»): once the header has gone with a tap, the count stays away
          if (tgx101CounterShown && tgx101CounterFade >= 1f && header.getAlpha() < .05f) tgx101CounterRetired = true;
          float a = tgx101CounterRetired ? 0f : header.getAlpha() * (tgx101CounterShown ? tgx101CounterFade : 0f);
          // (user 2026-11-30 «зачем там кол-во файлов вообще в редакторе? счётчик не нужен и залаган»): not in the editor
          if (inForceEditMode() || currentSection != SECTION_CAPTION) a = 0f;
          if (tgx101Counter.getAlpha() != a) tgx101Counter.setAlpha(a);
          return true;
        });
      }
    }

    switch (mode) {
      case MODE_GALLERY: {
        createViewGalleryMode(context, false);
        break;
      }
      case MODE_SIMPLE:
      case MODE_MESSAGES: {
        FrameLayoutFix.LayoutParams fp;

        pipControlsWrap = new FrameLayoutFix(context) {
          private float startX, startY;

          @Override
          public boolean onTouchEvent (MotionEvent e) {
            switch (e.getAction()) {
              case MotionEvent.ACTION_DOWN: {
                if (pipFactor == 1f && (pipPositionAnimator == null || !pipPositionAnimator.isAnimating())) {
                  listenCatchPip = true;
                  startX = e.getX();
                  startY = e.getY();
                  return true;
                }
                break;
              }
              case MotionEvent.ACTION_CANCEL: {
                if (listenCatchPip) {
                  listenCatchPip = false;
                  return true;
                }
                break;
              }
              case MotionEvent.ACTION_UP: {
                if (listenCatchPip) {
                  if (Math.max(Math.abs(startX - e.getX()), Math.abs(startY - e.getY())) < Screen.getTouchSlop()) {
                    // (user 2026-11-27): two taps change the window's size, one shows / hides its buttons as before
                    long now = android.os.SystemClock.uptimeMillis();
                    if (!pipHidden && now - tgx101PipTapAt < 300) {
                      tgx101PipTapAt = 0;
                      togglePipControlsVisibility(); // the first tap's toggle undone
                      tgx101NextPipSize();
                    } else {
                      tgx101PipTapAt = now;
                      togglePipControlsVisibility();
                    }
                  }
                  listenCatchPip = false;
                  return true;
                }
                break;
              }
            }
            return super.onTouchEvent(e);
          }
        };
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
          pipControlsWrap.setTranslationZ(Screen.dp(10f));
        }
        pipControlsWrap.setAlpha(0f);
        pipControlsWrap.setVisibility(View.GONE);
        pipControlsWrap.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        pipBackgroundView = new View(context);
        pipBackgroundView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (Screen.dp(45f) * 1.2f), Gravity.BOTTOM));
        pipBackgroundView.setAlpha(.7f);
        ViewUtils.setBackground(pipBackgroundView, ScrimUtil.makeCubicGradientScrimDrawable(0xff000000, 2, Gravity.BOTTOM, false));
        pipControlsWrap.addView(pipBackgroundView);

        fp = FrameLayoutFix.newParams(Screen.dp(45f), Screen.dp(45f), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        fp.rightMargin = Screen.dp(45f);
        pipOpenButton = new EditButton(context);
        pipOpenButton.setOnClickListener(this);
        pipOpenButton.setId(R.id.btn_inlineOpen);
        pipOpenButton.setIcon(R.drawable.deproko_baseline_outinline_24, false, false);
        pipOpenButton.setLayoutParams(fp);
        pipControlsWrap.addView(pipOpenButton);

        fp = FrameLayoutFix.newParams(Screen.dp(45f), Screen.dp(45f), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        pipPlayPauseButton = new PlayPauseButton(context);
        pipPlayPauseButton.setIsPlaying(isPlayingVideo, false);
        pipPlayPauseButton.setOnClickListener(this);
        pipPlayPauseButton.setId(R.id.btn_inlinePlayPause);
        pipPlayPauseButton.setLayoutParams(fp);
        pipControlsWrap.addView(pipPlayPauseButton);

        fp = FrameLayoutFix.newParams(Screen.dp(45f), Screen.dp(45f), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        fp.leftMargin = Screen.dp(45f);
        pipCloseButton = new EditButton(context);
        pipCloseButton.setOnClickListener(this);
        pipCloseButton.setId(R.id.btn_inlineClose);
        pipCloseButton.setIcon(R.drawable.baseline_close_24, false, false);
        pipCloseButton.setLayoutParams(fp);
        pipControlsWrap.addView(pipCloseButton);

        // TGx101 (user 2026-11-27 22:19, 2026-11-28 «пока обойдёмся только кнопкой без звука справа вверху»)
        fp = FrameLayoutFix.newParams(Screen.dp(40f), Screen.dp(40f), Gravity.TOP | Gravity.RIGHT);
        tgx101PipMuteButton = new EditButton(context);
        tgx101PipMuteButton.setOnClickListener(this);
        tgx101PipMuteButton.setId(R.id.btn_tgx101PipMute);
        tgx101PipMuteButton.setIcon(R.drawable.tgx101_o_volume_up_24, false, false);
        tgx101PipMuteButton.setLayoutParams(fp);
        pipControlsWrap.addView(tgx101PipMuteButton);

        // (user 2026-12-10 «внутри приложения эти наушники не нужны, убери их из мини-окна»): the headphones live in the
        // system's picture-in-picture window only (Tgx101SystemPip)

        // (user 2026-11-27 22:15 «мини-окно современнее, со скруглёнными краями»): the window's controls round too
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
          pipControlsWrap.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline (View view, android.graphics.Outline outline) {
              outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), Screen.dp(TGX101_PIP_RADIUS));
              // (user 2026-12-06 22:11 vivo screenshot «после смены размера видео появляются полосы внутри… по всему периметру»):
              // the controls' layer is see-through and raised 10 dp — its own shadow showed through it over the video as
              // light bands along the edges. The outline only rounds the corners now and casts no shadow (the video's has one)
              outline.setAlpha(0f);
            }
          });
          pipControlsWrap.setClipToOutline(true);
        }

        tgx101Lap("v: pip overlay");
        pipOverlayView = new PipOverlayView(context);
        pipOverlayView.setAlpha(0f);
        pipOverlayView.setBackgroundColor(0x77000000);
        pipOverlayView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pipControlsWrap.addView(pipOverlayView);

        contentView.addView(pipControlsWrap);

        fp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.BOTTOM);
        fp.bottomMargin = getBottomWrapMargin();

        bottomWrap = new FrameLayoutFix(context);
        bottomWrap.setLayoutParams(fp);
        checkBottomWrapY();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
          bottomWrap.setElevation(Screen.dp(3f));
        }

        tgx101Lap("v: caption");
        CustomTextView captionView = new CustomTextView(context, tdlib) {
          private float downX, downY;
          private boolean tapping;

          @Override
          public boolean onTouchEvent (MotionEvent event) {
            boolean handled = Views.onTouchEvent(this, event) && super.onTouchEvent(event);
            // TGx101: a tap outside links expands / collapses a long caption
            switch (event.getActionMasked()) {
              case MotionEvent.ACTION_DOWN:
                // (user 2026-12-10 «тапаю снизу — сразу открывается превью с текстом на пол-экрана; оно всегда свёрнутое,
                // раскрываю его сам»): a tap on the hidden caption only brings the controls back, it never unfolds the text
                if (headerVisible != null && !headerVisible.getValue()) return false;
                tapping = !handled && tgx101CaptionCollapsible();
                downX = event.getX();
                downY = event.getY();
                break;
              case MotionEvent.ACTION_MOVE:
                if (tapping && Math.hypot(event.getX() - downX, event.getY() - downY) > Screen.getTouchSlop()) tapping = false;
                break;
              case MotionEvent.ACTION_UP:
                if (tapping) {
                  tapping = false;
                  tgx101ToggleCaption();
                  return true;
                }
                break;
              case MotionEvent.ACTION_CANCEL:
                tapping = false;
                break;
            }
            return handled || tapping;
          }
        };
        captionView.setPadding(Screen.dp(14f), Screen.dp(14f), Screen.dp(14f), Screen.dp(14f));
        captionView.setTextColorId(ColorId.white, true);
        captionView.setTextSize(Screen.dp(16f));
        captionView.setTextStyleProvider(TGMessage.getTextStyleProvider());
        captionView.setLinkColorId(ColorId.caption_textLink, ColorId.caption_textLinkPressHighlight);
        captionView.setForcedTheme(getForcedTheme());
        captionView.setId(R.id.input);
        captionView.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        this.captionView = captionView;
        // TGx101 (user 2026-10-30 18:02): the caption opened unfolded — its fold was checked before it had a width
        captionView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
          // (user 2026-10-31 «почему раскрыто»): and when its height changes — swiping in an album from a photo without a
          // caption to one with a long caption kept the width, so the fold wasn't checked again and it stood open
          if ((r - l != or - ol || b - t != ob - ot) && !tgx101CaptionExpanded) v.post(this::tgx101ApplyCaptionHeight);
        });


        LinearLayout captionWrap = new LinearLayout(context);
        captionWrap.setOrientation(LinearLayout.VERTICAL);
        captionWrap.addView(captionView);
        captionWrap.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        MaxHeightScrollView scrollView = new MaxHeightScrollView(context) {
          private float swipeX, swipeY;
          private boolean swipeChecked, swipeTaken;
          private boolean swipeHolds; // the finger is the caption's from the touch down
          private boolean swipeHeld; // a stroke down kept from the viewer — at the finger's up it is no tap on the text

          // iPhone-style bottom, caption open: the text runs on under the buttons (no clip at the bottom padding) but not
          // up into the shade's soft top — there it fades out
          // (lint for Android 4, 2026-11-30) getClipToPadding() is API 21 — the caption keeps the value itself
          private boolean tgx101Clip = true;

          @Override
          public void setClipToPadding (boolean clip) {
            tgx101Clip = clip;
            super.setClipToPadding(clip);
          }

          private float dragY, dragOpen;
          private @Nullable android.view.VelocityTracker dragVelocity;

          private void trackDrag (MotionEvent ev) {
            if (dragVelocity == null) return;
            MotionEvent onScreen = MotionEvent.obtain(ev); // the caption itself moves under the finger
            onScreen.setLocation(ev.getRawX(), ev.getRawY());
            dragVelocity.addMovement(onScreen);
            onScreen.recycle();
          }

          private void endDrag (MotionEvent ev) {
            if (dragVelocity == null) return;
            dragVelocity.computeCurrentVelocity(1000);
            float speed = -dragVelocity.getYVelocity();
            dragVelocity.recycle();
            dragVelocity = null;
            if (!tgx101CaptionMoving) return; // the caption was changed meanwhile
            boolean open = Math.abs(speed) > Screen.dp(300f) ? speed > 0f : tgx101CaptionOpen > .4f;
            tgx101SettleCaption(open, true);
          }

          @Override
          protected void dispatchDraw (Canvas c) {
            if (tgx101Bar != null && !tgx101Clip) {
              int save = c.save();
              c.clipRect(0, getScrollY() + getPaddingTop(), getWidth(), getScrollY() + getHeight());
              super.dispatchDraw(c);
              c.restoreToCount(save);
            } else {
              super.dispatchDraw(c);
            }
          }

          @Override
          protected void onScrollChanged (int l, int t, int oldl, int oldt) {
            super.onScrollChanged(l, t, oldl, oldt);
            tgx101MarkCaptionRead();
          }

          @Override
          protected float getBottomFadingEdgeStrength () {
            if (tgx101Bar != null && !tgx101Clip) return 0f;
            float strength = super.getBottomFadingEdgeStrength();
            return tgx101CaptionMoving && tgx101CaptionMoveInRow ? Math.max(strength, 1f - tgx101CaptionOpen) : strength;
          }

          @Override
          public boolean onInterceptTouchEvent (MotionEvent ev) {
            return tgx101CaptionExpanded || !tgx101CaptionCollapsible() ? super.onInterceptTouchEvent(ev) : false; // TGx101: collapsed — a tap expands it
          }

          // TGx101 (user 2026-10-30 18:02): a swipe up over a long caption opens it, a swipe down (at its top) folds it;
          // the swipe stays with the caption — the photo under it does not move or close
          @Override
          public boolean dispatchTouchEvent (MotionEvent ev) {
            // (crash from people, PlumaGram Т 0.3.255 on a POCO, 2026-11-27: «invalid pointerIndex -1» in ScrollView on
            // POINTER_UP) once the caption took the swipe its scroll got a CANCEL and forgot the finger — a second finger's
            // up still reached it. Every other event of a taken swipe stays here
            int masked = ev.getActionMasked();
            if (swipeTaken && masked == MotionEvent.ACTION_POINTER_UP) endDrag(ev); // which finger is left is anyone's guess
            if (swipeTaken && masked == MotionEvent.ACTION_MOVE && dragVelocity != null) {
              trackDrag(ev);
              if (tgx101CaptionMoving) tgx101SetCaptionOpen(dragOpen + (dragY - ev.getRawY()) / tgx101CaptionWay());
            }
            if (swipeTaken && masked != MotionEvent.ACTION_UP && masked != MotionEvent.ACTION_CANCEL && masked != MotionEvent.ACTION_DOWN) return true;
            switch (ev.getActionMasked()) {
              case MotionEvent.ACTION_DOWN:
                swipeX = ev.getX();
                swipeY = ev.getY();
                swipeChecked = swipeTaken = swipeHeld = false;
                // (user 2026-11-29 «много ложных свайпов смахивания, когда вожу по тексту, особенно быстрых»): the viewer
                // looked at the first move before the caption asked it to keep off — a quick stroke went to the photo.
                // The caption holds the finger from the touch down and lets go only when it decides the swipe is the viewer's
                // (2026-12-30, in the classic look a stroke up over a long caption took the photo away instead of opening it)
                swipeHolds = tgx101Bar != null || tgx101CaptionCollapsible();
                if (swipeHolds && getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                break;
              case MotionEvent.ACTION_MOVE: {
                if (swipeTaken) return true;
                if (swipeChecked || (!tgx101CaptionCollapsible() && tgx101Bar == null)) break;
                float dx = ev.getX() - swipeX, dy = ev.getY() - swipeY;
                if (Math.abs(dy) < Screen.getTouchSlop() || Math.abs(dy) < Math.abs(dx)) {
                  if (Math.abs(dx) >= Screen.getTouchSlop()) {
                    swipeChecked = true; // sideways — the album's own swipe
                    if (swipeHolds && getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                  }
                  break;
                }
                // (user 2026-10-31 «если там есть описание то свайп не работает»): a swipe down over a folded caption is
                // the viewer's — it closes; (user 2026-11-25 «свайп сильно чувствительный — провожу по описанию, а у меня
                // сворачивает фото»): only a real one — the caption holds the finger for the first 64 dp down, a short slide
                // while reading leaves the photo where it is
                if (dy > 0 && !tgx101CaptionExpanded) {
                  // (user 2026-11-29 «много ложных свайпов смахивания, когда вожу по тексту»): read, folded it by a stroke
                  // down — and the next stroke down closed the photo. Just after reading (a scroll or a fold of the
                  // caption) a stroke over the text never closes, later as before (64 dp held first)
                  boolean justRead = tgx101Bar != null && android.os.SystemClock.uptimeMillis() - tgx101CaptionReadAt < 2500;
                  // (user 2026-11-29, again «ложные свайпы вниз не ушли — всё равно задеваю, когда свайпаю текст»): with the
                  // iPhone-style bottom a stroke that starts on the caption never takes the photo along — the photo closes
                  // by its own swipe, above the caption
                  if (tgx101Bar != null || justRead || dy < Screen.dp(64f)) {
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    swipeHeld = true;
                    return true;
                  }
                  swipeChecked = true;
                  if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                  break;
                }
                swipeChecked = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                if ((dy < 0 && !tgx101CaptionExpanded) || (dy > 0 && tgx101CaptionExpanded && getScrollY() == 0)) {
                  swipeTaken = true;
                  // from here the caption goes with the finger, and past it to the nearer end once it is up
                  tgx101BeginCaptionMove();
                  dragY = ev.getRawY();
                  dragOpen = tgx101CaptionOpen;
                  if (dragVelocity != null) dragVelocity.recycle();
                  dragVelocity = android.view.VelocityTracker.obtain();
                  trackDrag(ev);
                  MotionEvent cancel = MotionEvent.obtain(ev);
                  cancel.setAction(MotionEvent.ACTION_CANCEL);
                  super.dispatchTouchEvent(cancel);
                  cancel.recycle();
                  return true;
                }
                break;
              }
              case MotionEvent.ACTION_UP:
              case MotionEvent.ACTION_CANCEL:
                // (user 2026-10-31 «после раскрытия свайп не реагирует»): the viewer keeps «don't intercept» until told
                // otherwise — once the finger is up the caption gives the swipes back
                if ((swipeChecked || swipeHolds) && getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                if (swipeTaken) {
                  trackDrag(ev);
                  endDrag(ev);
                  swipeTaken = false;
                  return true;
                }
                if (swipeHeld) {
                  // (2026-11-29, tested on the phone) the text saw only the down and the up of a quick stroke and took it
                  // for a tap — a stroke down over a folded caption opened it
                  swipeHeld = false;
                  MotionEvent cancel = MotionEvent.obtain(ev);
                  cancel.setAction(MotionEvent.ACTION_CANCEL);
                  super.dispatchTouchEvent(cancel);
                  cancel.recycle();
                  return true;
                }
                break;
            }
            return super.dispatchTouchEvent(ev);
          }
        };
        scrollView.setMaxHeight(Text.getLineHeight(TGMessage.getTextStyleProvider(), true) * 10 + Screen.dp(14f));
        scrollView.addView(captionWrap);
        scrollView.setVerticalScrollBarEnabled(false); // it flashed by the screen's edge at every fold; the fading edge tells there is more
        captionView.setCodeBlockWrapping(BlockSwitches.CODE_WRAPPING_DISABLED);
        captionView.setCollapsedQuoteLineCount(Config.VIEWER_EXPANDABLE_QUOTE_COLLAPSED_LINE_COUNT);
        captionView.setBlockSwitches(true, scrollView);
        scrollView.setAlpha(0f);
        scrollView.setBackgroundColor(Theme.getColor(ColorId.transparentEditor));
        FrameLayout.LayoutParams captionParams = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        captionParams.bottomMargin = Screen.dp(TGX101_CAPTION_LIFT);
        scrollView.setLayoutParams(captionParams);
        this.captionWrapView = scrollView;

        bottomWrap.addView(this.captionWrapView);

        tgx101Lap("v: video slider");
        videoSliderView = new VideoControlView(context);
        tgx101WatchPlayerSwipe(videoSliderView);
        videoSliderView.setOnPlayPauseClick(v -> {
          FileProgressComponent c = stack.getCurrent().getFileProgress();
          if (c != null) {
            c.performClick(v);
          }
        });
        videoSliderView.setSliderListener(this);
        tgx101Lap("v: slider capsule");
        videoSliderView.tgx101EnableCapsule(this::tgx101ShowSpeedPopup, v -> tgx101SetLocked(!tgx101Locked()), v -> tgx101ShowPlayerSettings());
        tgx101Lap("v: rotate button");
        tgx101AddRotateButton();
        tgx101Lap("v: slider setup");
        videoSliderView.tgx101OnConfigurationChanged = this::tgx101OnOrientationChanged;
        videoSliderView.setTgx101Speed(Settings.instance().tgx101PlayerSpeed());
        videoSliderView.setInnerAlpha(0f);
        videoSliderView.setAlpha(0f);
        videoSliderView.setTranslationY(Screen.dp(56f));
        videoSliderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        videoSliderView.setSlideEnabled(stack.getCurrent().canSeekVideo());
        bottomWrap.addView(videoSliderView);
        tgx101Lap("v: viewer bar");
        tgx101BuildBar(context, scrollView);

        contentView.addView(bottomWrap);

        break;
      }
      case MODE_SECRET: {
        if (!stack.getCurrent().isSecretOutgoing()) {
          secretView = new SecretTimerView(context);
          secretView.setSecretPhoto(stack.getCurrent().getSecretPhoto());
          secretView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Size.getHeaderPortraitSize(), Gravity.TOP));
          contentView.addView(secretView);
        }
        break;
      }
    }

    tgx101Lap("v: bottom");
    bottomSpace = new FillingSpace(context);
    bottomSpace.setThemedBackground(ColorId.transparentEditor, this);
    bottomSpace.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.BOTTOM));
    bottomSpace.setAlpha(0f);
    bottomSpace.setLayoutHeight(bottomInnerMargin, false);
    bottomSpace.setVisibility(bottomInnerMargin > 0 ? View.VISIBLE : View.GONE);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
      bottomSpace.setElevation(Screen.dp(3f));
    }
    contentView.addView(bottomSpace);

    tgx101Lap("v: video state, caption text");
    updateVideoState(false);
    updateCaption(false);

    tgx101Lap("v: load more, listeners");
    loadMoreIfNeeded();

    TGLegacyManager.instance().addEmojiListener(this);
    tdlib.context().dateManager().addListener(this);
    tdlib.context().calls().addCurrentCallListener(this);
    if (stack.getCurrent().getSourceChatId() != 0) {
      subscribeToChatId(stack.getCurrent().getSourceChatId());
    }

    androidx.core.os.TraceCompat.endSection();
    return contentView;
  }

  private static void tgx101Lap (String name) {
    androidx.core.os.TraceCompat.endSection();
    androidx.core.os.TraceCompat.beginSection(name);
  }

  private static int getResId (@AvatarPickerMode int mode,
                               int defaultResId,
                               int profileResId, int groupResId, int channelResId, int botResId) {
    switch (mode) {
      case AvatarPickerMode.PROFILE:
        return profileResId;
      case AvatarPickerMode.CHANNEL:
        return channelResId;
      case AvatarPickerMode.GROUP:
        return groupResId;
      case AvatarPickerMode.BOT:
        return botResId;
    }
    return defaultResId;
  }

  private boolean inProfilePhotoEditMode () {
    return getArgumentsStrict().avatarPickerMode != AvatarPickerMode.NONE;
  }

  private boolean inSingleMediaMode () {
    return hasFlag(Args.FLAG_DISALLOW_MULTI_SELECTION_MEDIA) || inProfilePhotoEditMode();
  }

  private boolean hasFlag (int flag) {
    return getArgumentsStrict().hasFlag(flag);
  }

  private int controlsMargin;

  private void setControlsMargin (int margin) {
    if (this.controlsMargin != margin) {
      this.controlsMargin = margin;
      Views.setBottomMargin(thumbsRecyclerView, margin);
      Views.setBottomMargin(editWrap, margin);
      updateBottomWrapMargin();
      bottomSpace.setLayoutHeight(margin, false);
      bottomSpace.setVisibility(margin > 0 && !emojiShown ? View.VISIBLE : View.GONE);
    }
  }

  // (2027-01-02, the check of every window with the phone's three buttons): in landscape they stand at the side, and the
  // rotate button and both «⋮» lay under them. The picture stays full-screen, only the controls move in
  private android.widget.ImageView tgx101RotateButton;

  private void tgx101KeepClearOfSideBar () {
    if (contentView == null) return;
    androidx.core.view.WindowInsetsCompat insets = androidx.core.view.ViewCompat.getRootWindowInsets(contentView);
    if (insets == null) return;
    androidx.core.graphics.Insets nav = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars());
    if (headerView != null && (headerView.getPaddingLeft() != nav.left || headerView.getPaddingRight() != nav.right)) {
      headerView.setPadding(nav.left, headerView.getPaddingTop(), nav.right, headerView.getPaddingBottom());
    }
    if (bottomWrap != null && (bottomWrap.getPaddingLeft() != nav.left || bottomWrap.getPaddingRight() != nav.right)) {
      bottomWrap.setPadding(nav.left, bottomWrap.getPaddingTop(), nav.right, bottomWrap.getPaddingBottom());
      bottomWrap.setClipToPadding(false);
      if (captionWrapView instanceof MaxHeightScrollView && captionWrapView.getParent() == bottomWrap) {
        // the dark strip under the caption goes to the screen's edges, its words don't
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) captionWrapView.getLayoutParams();
        params.leftMargin = -nav.left;
        params.rightMargin = -nav.right;
        captionWrapView.setLayoutParams(params);
        captionWrapView.setPadding(nav.left, captionWrapView.getPaddingTop(), nav.right, captionWrapView.getPaddingBottom());
      }
    }
    if (tgx101RotateButton != null) Views.setRightMargin(tgx101RotateButton, Screen.dp(14f) + nav.right);
  }

  private int bottomInnerMargin;

  public int getBottomInnerMargin () {
    return bottomInnerMargin;
  }

  private int topOffset;

  private void setTopOffset (int topOffset) {
    if (this.topOffset != topOffset) {
      this.topOffset = topOffset;
      Views.setPaddingTop(othersView, topOffset);
      if (receiverView != null) {
        FrameLayout.LayoutParams fp = (FrameLayout.LayoutParams) receiverView.getLayoutParams();
        if (topOffset > 0) {
          fp.leftMargin = Screen.dp(8f);
          fp.topMargin = topOffset + Screen.dp(4f);
        } else {
          fp.leftMargin = Screen.dp(12f);
          fp.topMargin = Screen.dp(4f);
        }
        receiverView.setLayoutParams(fp);
      }

      Views.setTopMargin(checkView, Screen.dp(20f) - Screen.dp(9f) + topOffset / 2);
      Views.setTopMargin(counterView, Screen.dp(26f) + topOffset / 2);
    }
  }

  private RootFrameLayout rootView;

  private void setRootView (RootFrameLayout rootView) {
    if (this.rootView != rootView) {
      if (this.rootView != null) {
        this.rootView.removeInsetsChangeListener(this);
      }
      this.rootView = rootView;
      if (rootView != null) {
        rootView.addInsetsChangeListener(this);
        setTopOffset(rootView.getSystemInsets().top);
      }
    }
  }

  @Override
  public void onInsetsChanged (RootFrameLayout viewGroup, Rect effectiveInsets, Rect effectiveInsetsWithoutIme, Rect systemInsets, Rect systemInsetsWithoutIme, boolean isUpdate) {
    setTopOffset(systemInsets.top);
  }

  @Override
  public void dispatchSystemInsets (View parentView, ViewGroup.MarginLayoutParams originalParams, Rect legacyInsets, Rect insets, Rect insetsWithoutIme, Rect systemInsets, Rect systemInsetsWithoutIme, boolean fitsSystemWindows) {
    super.dispatchSystemInsets(parentView, originalParams, legacyInsets, insets, insetsWithoutIme, systemInsets, systemInsetsWithoutIme, fitsSystemWindows);
    tgx101KeepClearOfSideBar();
    int bottomInset = insets.bottom;
    boolean changed = this.bottomInnerMargin != bottomInset;
    this.bottomInnerMargin = bottomInset;
    if (useEdgeToEdge() || (mode == MODE_GALLERY && isFromCamera)) {
      int controlsMargin = useEdgeToEdge() || bottomInset <= Screen.getNavigationBarHeight() ? bottomInset : 0;
      setControlsMargin(controlsMargin);
      int bottomOffset = getSectionBottomOffset(SECTION_CROP);
      Views.setBottomMargin(cropTargetView, bottomOffset);
      if (cropAreaView != null) {
        cropAreaView.setOffsetBottom(bottomOffset);
      }
      checkBottomWrapY();
      if (keyboardFrameLayout != null) {
        keyboardFrameLayout.setExtraBottomInset(insets.bottom, insetsWithoutIme.bottom);
      }
    }
    if (mediaView != null) {
      if (changed) {
        int offsetBottom = getSectionBottomOffset(currentSection);
        mediaView.setNavigationalOffsets(0, 0, offsetBottom);
      }
      mediaView.layoutCells();
    }
  }

  @Override
  public void destroy () {
    tgx101VideoRate.close();
    if (tgx101SysPipSoundOnly) {
      tgx101SysPipSoundOnly = false;
      org.thunderdog.challegram.service.Tgx101VideoSoundService.stop(context);
    }
    org.thunderdog.challegram.ui.Tgx101SystemPip.clearHost(context, this); // TGx101: no video for the system window any more
    Tgx101VideoResume.clearSkippedCovers(); // a video opened from the feed keeps its cover again in its channel
    context.tgx101SetPhotoNavDark(false);
    super.destroy();
    VideoPlayerView.tgx101CueSink = null;
    if (tgx101Locked()) {
      // TGx101: closed under the child lock — the immersive system bars lock is the activity's, give it back
      contentView.removeCallbacks(tgx101HideLockedControls);
      tgx101LockView = null;
      context.setTgx101ImmersiveLock(false);
    }
    tgx101RotatedManually = false;
    tgx101AppliedOrientation = Integer.MIN_VALUE;
    if (tgx101OrientationSet) {
      context.setOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED); // TGx101: the app's own orientation back
      tgx101OrientationSet = false;
    }
    MediaItem current = stack.getCurrent();
    if (current != null && current.isViewOnce()) {
      current.viewContent(true);
    }
    if (!isMediaSent && getArguments() != null && hasFlag(Args.FLAG_DELETE_FILE_ON_EXIT) && stack != null) {
      for (int i = 0; i < stack.getCurrentSize(); i++) {
        MediaItem item = stack.get(i);
        if (item.getSourceGalleryFile().isFromCamera()) {
          item.deleteFiles();
        }
      }
    }
    if (thumbsRecyclerView != null) {
      Views.destroyRecyclerView(thumbsRecyclerView);
    }
    TGLegacyManager.instance().removeEmojiListener(this);
    tdlib.context().dateManager().removeListener(this);
    if (mediaView != null) {
      mediaView.destroy();
    }
    if (secretView != null) {
      secretView.destroy();
    }
    tdlib.context().calls().removeCurrentCallListener(this);
    context.removeFullScreenView(this, true);
    context.removeHideNavigationView(this);
    if (captionView instanceof Destroyable) {
      ((Destroyable) captionView).performDestroy();
    }
    if (forceEditModeOld_captionView instanceof Destroyable) {
      ((Destroyable) forceEditModeOld_captionView).performDestroy();
    }
    if (sendButton != null) {
      sendButton.destroySlowModeCounterController();
    }
    subscribeToChatId(0);
  }

  @Override
  public void onCurrentCallChanged (Tdlib tdlib, @Nullable TdApi.Call call) {
    if (call != null && !call.isOutgoing && !TD.isActive(call) && !TD.isFinished(call)) {
      minimizeOrClose();
    }
  }

  @Override
  public void onSetStateChanged (SliderView view, boolean isSetting) {
    if (isSetting) {
      mediaView.pauseIfPlaying();
    } else {
      mediaView.resumeIfNeeded(view.getValue());
    }
  }

  @Override
  public void onValueChanged (SliderView view, float factor) {
    // TODO? mediaView.setSeekProgress(factor);
  }

  @Override
  public boolean allowSliderChanges (SliderView view) {
    return stack.getCurrent().isVideo() && (Config.VIDEO_CLOUD_PLAYBACK_AVAILABLE || stack.getCurrent().isLoaded());
  }

  private int getSelectedMediaCount () {
    return selectDelegate != null ? selectDelegate.getSelectedMediaCount() : 0;
  }

  private boolean isCurrentItemSelected () {
    return selectDelegate != null && selectDelegate.isMediaItemSelected(stack.getCurrentIndex(), stack.getCurrent());
  }

  public TdApi.File getCurrentFile () {
    return stack.getCurrent().getTargetFile();
  }

  // Clicks

  private boolean showOtherMedias;

  private FactorAnimator otherAnimator;
  private float otherFactor;
  private static final int ANIMATOR_OTHER = 2;
  private void animateOtherFactor (float toFactor) {
    if (otherAnimator == null) {
      otherAnimator = new FactorAnimator(ANIMATOR_OTHER, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, otherFactor);
    }
    otherAnimator.animateTo(toFactor);
  }

  private MediaOtherRecyclerView othersView;
  private MediaOtherAdapter otherAdapter;

  private void setOtherFactor (float factor) {
    if (this.otherFactor != factor) {
      this.otherFactor = factor;
      final float alpha = Math.max(0f, Math.min(1f, factor));
      overlayView.setAlpha(alpha);
      othersView.setAlpha(alpha);
      setCheckAlpha(1f - alpha);
      setCounterAlpha((1f - alpha) * Math.max(0f, Math.min(1f, counterFactor)));
    }
  }

  private void setCounterAlpha (float alpha) {
    counterView.setAlpha(alpha);
    counterView.setEnabled(alpha == 1f);
  }

  private void setCheckAlpha (float alpha) {
    checkView.setAlpha(alpha);
    checkView.setEnabled(alpha == 1f);
    if (receiverView != null) {
      receiverView.setAlpha(alpha);
    }
  }

  public boolean isFullyShown () {
    return commonFactor == 1f;
  }

  /** its black stands over the whole window and nothing of the screen below shows through (BaseRootLayout.tgx101Covered) */
  public boolean tgx101CoversAll () {
    return commonFactor == 1f && pipFactor == 0f && !inSlideMode && lastSlideX == 0f && lastSlideY == 0f && !isDestroyed()
      && contentView != null && contentView.getVisibility() == View.VISIBLE && contentView.getAlpha() == 1f
      && contentView.getTranslationX() == 0f && contentView.getTranslationY() == 0f && contentView.getScaleX() == 1f && contentView.getScaleY() == 1f;
  }

  private void setSelectedImages (@Nullable ArrayList<ImageFile> images) {
    if (othersView == null) {
      otherAdapter = new MediaOtherAdapter(context(), this);
      otherAdapter.setImages(images);

      FrameLayoutFix.LayoutParams params;

      params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(112f) + topOffset, Gravity.TOP);

      othersView = new MediaOtherRecyclerView(context());
      othersView.setPadding(Screen.dp(2f), topOffset, Screen.dp(2f), 0);
      othersView.setLayoutManager(new LinearLayoutManager(context(), LinearLayoutManager.HORIZONTAL, true));
      othersView.setHasFixedSize(true);
      othersView.setItemAnimator(new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 180l));
      othersView.setClipToPadding(false);
      othersView.setBackgroundColor(Theme.getColor(ColorId.transparentEditor));
      othersView.setOverScrollMode(View.OVER_SCROLL_NEVER);
      othersView.addItemDecoration(new RecyclerView.ItemDecoration() {
        @Override
        public void getItemOffsets (Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
          int position = parent.getChildAdapterPosition(view);
          outRect.set(position == otherAdapter.getItemCount() - 1 ? Screen.dp(4f) : 0, Screen.dp(6f), Screen.dp(4f), Screen.dp(6f));
        }
      });
      othersView.setAlpha(0f);
      othersView.setAdapter(otherAdapter);
      othersView.setLayoutParams(params);
      contentView.addView(othersView);
    } else {
      otherAdapter.setImages(images);
    }
  }

  private void setShowOtherMedias (boolean showOtherMedias) {
    if (this.showOtherMedias != showOtherMedias) {
      this.showOtherMedias = showOtherMedias;
      if (showOtherMedias && selectDelegate != null) {
        ArrayList<ImageFile> selectedFiles = selectDelegate.getSelectedMediaItems(true);
        setSelectedImages(selectedFiles);
        if (selectedFiles == null || selectedFiles.isEmpty()) {
          return;
        }
      }
      animateOtherFactor(showOtherMedias ? 1f : 0f);
    }
  }

  private void clearFilters (MediaItem item, int index) {
    if (item != null && item.getFiltersState() != null && !item.getFiltersState().isEmpty()) {
      FiltersState state = item.getFiltersState();
      item.setFiltersState(null);
      tdlib.filegen().removeFilteredBitmap(ImageFilteredFile.getPath(state));
    }
  }

  private void unselectImage (ImageFile imageFile) {
    int i = stack.indexOfImageFile(imageFile);
    if (i != -1) {
      if (i == stack.getCurrentIndex()) {
        checkView.setChecked(false);
      }
      if (selectDelegate != null) {
        MediaItem item = stack.get(i);
        clearFilters(item, i);
        selectDelegate.setMediaItemSelected(i, item, false);
        int selectedCount = selectDelegate.getSelectedMediaCount();

        if (selectedCount == 0) {
          forceCounterFactor(0f);
        } else {
          counterView.setCounter(selectedCount);
        }
      }

      otherAdapter.removeImage(imageFile);
      if (otherAdapter.getItemCount() == 0) {
        setShowOtherMedias(false);
      }
    }
  }

  // Section change

  public static final int SECTION_CAPTION = 0; // default
  public static final int SECTION_FILTERS = 1;
  public static final int SECTION_CROP = 2;
  public static final int SECTION_PAINT = 3;
  public static final int SECTION_QUALITY = 4;

  private static final float CROP_PADDING_HORIZONTAL = 22f;

  private int currentSection, fromSection;

  private int getHorizontalOffsets (int section) {
    int futureOffset = 0;

    switch (section) {
      case SECTION_CROP: {
        futureOffset = Screen.dp(CROP_PADDING_HORIZONTAL);
        break;
      }
    }

    ImageGalleryFile file = stack.getCurrent().getSourceGalleryFile();
    int origWidth = file.getWidthCropRotated();
    int origHeight = file.getHeightCropRotated();

    int actualWidth = mediaView.getActualImageWidth();
    int actualHeight = mediaView.getActualImageHeight();

    float scale = Math.min((float) actualWidth / (float) origWidth, (float) actualHeight / (float) origHeight);
    int nowWidth = (int) ((float) origWidth * scale);
    // int nowHeight = (int) ((float) origHeight * scale);

    int futureActualWidth = mediaView.getMeasuredWidth() - futureOffset - futureOffset;
    int futureActualHeight = mediaView.getMeasuredHeight() - getSectionBottomOffset(section) - getSectionTopOffset(section);

    scale = Math.min((float) futureActualWidth / (float) origWidth, (float) futureActualHeight / (float) origHeight);
    int futureWidth = (int) ((float) origWidth * scale);
    // int futureHeight = (int) ((float) origHeight * scale);

    return futureOffset + Math.max(0, ((nowWidth - futureWidth) / 2) - futureOffset);
  }

  private int getSectionBottomOffset (int section) {
    if (mode != MODE_GALLERY) {
      return 0;
    }
    int add = useEdgeToEdge() || isFromCamera ? this.bottomInnerMargin : 0;
    switch (section) {
      case SECTION_CAPTION: {
        return 0; // Screen.dp(56f);
      }
      case SECTION_QUALITY: {
        return getSectionHeight(section) + Screen.dp(12f) + add;
      }
      case SECTION_FILTERS: {
        return Screen.dp(220f) + add;
      }
      case SECTION_PAINT: {
        // TGx101 (approved mockup «Редактор фото целиком», 1 — as in the official app; user 2026-10-17 / 2026-10-19 «низ
        // фото срезан нашим редактором»): the photo stands whole above the tools capsule and the colour strip
        return Screen.dp(168f) + add;
      }
      case SECTION_CROP: {
        return Screen.dp(160f) + add;
      }
    }
    return 0;
  }

  private static int getSectionTopOffset (int section) {
    switch (section) {
      case SECTION_CROP: {
        return Screen.getStatusBarHeight() * 2;
      }
      case SECTION_PAINT: {
        return Screen.getStatusBarHeight() + Screen.dp(48f); // under the «↶ · Clear all» row (mockup 1)
      }
    }
    return 0;
  }

  public static int getSectionHeight (int section) {
    switch (section) {
      /*case SECTION_CAPTION: {
        return captionView.getMeasuredHeight();
      }*/
      case SECTION_FILTERS: {
        return Screen.dp(164f);
      }
      case SECTION_CROP: {
        return Screen.dp(56f + CROP_PADDING_TOP);
      }
      case SECTION_PAINT: {
        return Screen.dp(64f); // TODO check
      }
      case SECTION_QUALITY: {
        return Screen.dp(72f) + Screen.dp(24f);
      }
    }
    return 0;
  }

  private int fromTopOffset, toTopOffset, fromBottomOffset, toBottomOffset, fromHorOffset, toHorOffset;
  private FactorAnimator sectionChangeAnimator;
  private static final int ANIMATOR_SECTION = 4;

  private EGLEditorView editorView;

  private ImageGalleryFile currentSourceFile;
  private Bitmap sourceBitmap;

  private void clearSourceBitmapReference () {
    if (currentSourceFile != null) {
      if (sourceBitmap != null) {
        ImageCache.instance().removeReference(currentTargetImageFile, sourceBitmap);
      }
      sourceBitmap = null;
      currentSourceFile = null;
    }
  }

  private void setSourceBitmap (ImageFile targetFile, ImageGalleryFile file, Bitmap bitmap) {
    clearSourceBitmapReference();
    this.currentSourceFile = file;
    this.currentTargetImageFile = targetFile;
    this.sourceBitmap = bitmap;
    if (!TEST_LOAD_ORIGINAL && file != null && bitmap != null) {
      ImageCache.instance().addReference(targetFile, bitmap);
    }
  }

  private ImageFile currentTargetImageFile;
  private FiltersState currentFiltersState;
  private ImageReceiver currentTargetReceiver;
  private int currentBitmapWidth, currentBitmapHeight;

  private Bitmap prepareBitmapForEditing () {
    if (!(mediaView.getBaseReceiver() instanceof ImageReceiver)) {
      return null;
    }

    currentTargetReceiver = (ImageReceiver) mediaView.getBaseReceiver();
    Bitmap bitmap = currentTargetReceiver.getCurrentBitmap();
    if (bitmap == null || bitmap.isRecycled()) {
      return null;
    }

    currentBitmapWidth = bitmap.getWidth();
    currentBitmapHeight = bitmap.getHeight();

    return bitmap;
  }

  private boolean prepareFilters () {
    Bitmap bitmap = prepareBitmapForEditing();
    if (bitmap == null) {
      return false;
    }

    currentFiltersState = getFilterState(true);
    oldFiltersState = new FiltersState(currentFiltersState);

    ImageGalleryFile galleryFile = stack.getCurrent().getSourceGalleryFile();

    if (currentSourceFile != galleryFile) {
      cancelSourceLoad();

      ImageFile targetFile = stack.getCurrent().getTargetImageFile(false);
      setSourceBitmap(targetFile, galleryFile, !TEST_LOAD_ORIGINAL && currentTargetReceiver.getCurrentFile() == targetFile ? bitmap : null);
      // image will load when filters will show completely in applyFiltersView() if sourceBitmap is not available now
    }

    return true;
  }

  private WatcherReference reference;

  private void cancelSourceLoad () {
    ImageLoader.instance().removeWatcher(reference);
  }

  private void loadSourceAsync (ImageFile sourceFile) {
    if (TEST_LOAD_ORIGINAL) {
      ImageReader.instance().post(() -> {
        String path = sourceFile.getFilePath();
        // BitmapFactory.Options opts = new BitmapFactory.Options();
        // opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bitmap = BitmapFactory.decodeFile(path);// ImageReader.decodeFile(path, opts);
        setEditBitmap(sourceFile, bitmap);
      });
    } else {
      if (reference == null) {
        reference = new WatcherReference(this);
      }
      ImageLoader.instance().requestFile(sourceFile, reference);
    }
  }

  private void applyFilteredBitmap (ImageFile targetFile, Bitmap bitmap) {
    currentTargetReceiver.setBundle(targetFile, bitmap, true);
  }

  private void setEditBitmap (ImageFile file, Bitmap bitmap) {
    UI.post(() -> {
      if (currentTargetImageFile == file) {
        setSourceBitmap(currentTargetImageFile, currentSourceFile, bitmap);
        editorView.reset(currentSourceFile, sourceBitmap.getWidth(), sourceBitmap.getHeight(), sourceBitmap, currentFiltersState, currentSourceFile.getPaintState());
        editorView.setEditorVisible(true);
      }
    });
  }

  @Override
  public void imageLoaded (final ImageFile file, boolean successful, final Bitmap bitmap) {
    if (successful) {
      setEditBitmap(file, bitmap);
    }
  }

  @Override
  public void imageProgress (ImageFile file, float progress) { }

  private boolean initSection (int section) {
    switch (section) {
      case SECTION_FILTERS: {
        return isCurrentReady() && prepareFilters();
      }
      case SECTION_CROP: {
        return isCurrentReady() && prepareCrop();
      }
      case SECTION_PAINT: {
        return isCurrentReady() && preparePaint();
      }
      case SECTION_QUALITY: {
        return isCurrentReady() && prepareQuality();
      }
    }
    return true;
  }

  private int indexAfterMediaView () {
    return contentView.indexOfChild(mediaView) + 1;
  }

  private static final boolean TEST_LOAD_ORIGINAL = false; // BuildConfig.DEBUG;

  private void showEditorView () {
    if (editorView == null) {
      editorView = new EGLEditorView(context());
      editorView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
    }

    if (sourceBitmap != null) {
      editorView.reset(currentSourceFile, sourceBitmap.getWidth(), sourceBitmap.getHeight(), sourceBitmap, currentFiltersState, currentSourceFile.getPaintState());
    } else {
      editorView.setSizes(currentBitmapWidth, currentBitmapHeight, currentSourceFile.getVisualRotationWithCropRotation(), currentSourceFile.getCropState());
    }

    mediaView.getBaseCell().addView(editorView);
    if (sourceBitmap != null) {
      editorView.setEditorVisible(true);
    } else {
      loadSourceAsync(currentTargetImageFile);
    }
  }

  private void hideEditorView () {
    cancelSourceLoad();
    editorView.setEditorVisible(false);
    editorView.pause();
    editorView.setScaleX(1f);
    editorView.setScaleY(1f);
  }

  private void hideQualityView () {

  }

  @Override
  public boolean shouldTouchOutside (float x, float y) {
    return pipFactor != 0f;
  }

  public void onMediaItemClick (MediaView mediaView, float x, float y) {
    if (inPictureInPicture) {
      setInPictureInPicture(false);
      ViewUtils.onClick(contentView);
      return;
    }
    if (mode == MODE_GALLERY && currentSection != SECTION_CAPTION) {
      return;
    }
    boolean clicked = stack.getCurrent().onClick(mediaView, x, y) || toggleHeaderVisibility();
    if (!clicked && mode == MODE_GALLERY) {
      clicked = toggleCheck();
    }
    if (clicked) {
      ViewUtils.onClick(mediaView);
    }
  }

  private FiltersState oldFiltersState;
  private boolean hasEditedFilters;

  private void resetEditorState () {
    oldFiltersState = null;
  }

  private boolean hasEditorChanges () {
    return hasEditedFilters && !oldFiltersState.compare(currentFiltersState);
  }

  @Override
  public boolean canApplyChanges () {
    return !isUIBlocked;
  }

  @Override
  public void onRequestRender (int changedKey) {
    hasEditedFilters = true;
    if (editorView != null) {
      editorView.requestRenderByChange(changedKey == FiltersState.KEY_BLUR_TYPE);
    }
  }

  private static final float CROP_PADDING_TOP = 16f;

  private void prepareSectionToShow (int section) {
    switch (section) {
      case SECTION_FILTERS: {
        if (filtersView == null) {
          LinearLayoutManager manager = new LinearLayoutManager(context(), RecyclerView.VERTICAL, false);
          filtersAdapter = new MediaFiltersAdapter(context(), manager);
          filtersAdapter.setFilterState(currentFiltersState);
          filtersAdapter.setCallback(this);

          filtersView = new MediaFiltersRecyclerView(context());
          filtersView.setItemAnimator(null);
          filtersView.setOverScrollMode(View.OVER_SCROLL_NEVER);
          filtersView.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets (Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
              int position = parent.getChildAdapterPosition(view);
              outRect.set(0, position == 0 ? Screen.dp(16f) : 0, 0, 0); // position == filtersAdapter.getItemCount() - 1 ? Screen.dp(16f) : 0);
            }
          });
          filtersView.setLayoutManager(manager);
          filtersView.setAdapter(filtersAdapter);
          filtersView.setBackgroundColor(Theme.getColor(ColorId.transparentEditor));
          filtersView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, getSectionHeight(SECTION_FILTERS), Gravity.BOTTOM));
          filtersView.setTranslationY(getSectionHeight(SECTION_FILTERS));
          filtersView.setAlpha(0f);
        } else {
          ((LinearLayoutManager) filtersView.getLayoutManager()).scrollToPositionWithOffset(0, 0);
          filtersAdapter.setFilterState(currentFiltersState);
        }
        bottomWrap.addView(filtersView);

        break;
      }
      case SECTION_QUALITY: {
        if (qualityControlWrap == null) {
          int totalHeight = getSectionHeight(SECTION_QUALITY);
          int sliderHeight = Screen.dp(56f);
          int hintHeight = Screen.dp(16f);
          int infoHeight = Screen.dp(18f);

          qualityControlWrap = new FrameLayoutFix(context());
          qualityControlWrap.setBackgroundColor(Theme.getColor(ColorId.transparentEditor));
          qualityControlWrap.setAlpha(0f);
          qualityControlWrap.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, totalHeight, Gravity.BOTTOM));

          qualitySlider = new SliderView(context());
          qualitySlider.setListener(new SliderView.Listener() {
            int targetIndex = -1;

            @Override
            public void onSetStateChanged (SliderView view, boolean isSetting) {
              if (!isSetting) {
                float value = (float) targetIndex * (1f / (float) (videoLimits.size() - 1));
                qualitySlider.animateValue(value);
              }
            }

            @Override
            public void onValueChanged (SliderView view, float factor) {
              int newIndex = Math.round(factor * (videoLimits.size() - 1));
              if (targetIndex != newIndex) {
                targetIndex = newIndex;
                currentVideoLimit = videoLimits.get(targetIndex);
                if (targetIndex == videoLimits.size() - 1 && (prevVideoLimit.size.isUnlimited() || (!currentVideoLimit.size.isUnlimited() && currentVideoLimit.size.majorSize < prevVideoLimit.size.majorSize))) {
                  currentVideoLimit = new Settings.VideoLimit(prevVideoLimit);
                }
                updateQualityInfo();
              }
            }

            @Override
            public boolean allowSliderChanges (SliderView view) {
              return true;
            }
          });
          qualitySlider.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, sliderHeight, Gravity.BOTTOM, 0, 0, 0, infoHeight));
          qualitySlider.setAnchorMode(SliderView.ANCHOR_MODE_START);
          qualitySlider.setAddPaddingLeft(Screen.dp(18f));
          qualitySlider.setAddPaddingRight(Screen.dp(18f));
          qualitySlider.setColorId(ColorId.white, false);
          qualityControlWrap.addView(qualitySlider);

          TextView textView = Views.newTextView(context(), 14f, Theme.getColor(ColorId.white), Gravity.LEFT, Views.TEXT_FLAG_SINGLE_LINE);
          textView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, Screen.dp(15f), Screen.dp(10f), Screen.dp(15f), 0));
          textView.setText(Lang.getString(R.string.QualityWorse));
          qualityControlWrap.addView(textView);
          textView = Views.newTextView(context(), 14f, Theme.getColor(ColorId.white), Gravity.RIGHT, Views.TEXT_FLAG_SINGLE_LINE);
          textView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.TOP, Screen.dp(15f), Screen.dp(10f), Screen.dp(15f), 0));
          textView.setText(Lang.getString(R.string.QualityBetter));
          qualityControlWrap.addView(textView);

          qualityInfo = Views.newTextView(context(), 15f, Theme.getColor(ColorId.white), Gravity.CENTER, Views.TEXT_FLAG_SINGLE_LINE);
          qualityInfo.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM, 0, 0, 0, Screen.dp(8f)));
          qualityControlWrap.addView(qualityInfo);
        }
        bottomWrap.addView(qualityControlWrap);
        updateQualitySlider();
        break;
      }
      case SECTION_CROP: {
        if (cropControlsWrap == null) {
          final boolean inProfilePhotoEditMode = inProfilePhotoEditMode();
          FrameLayoutFix.LayoutParams params;

          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, getSectionHeight(SECTION_CROP), Gravity.BOTTOM);

          cropControlsWrap = new FrameLayoutFix(context());
          cropControlsWrap.setPadding(0, Screen.dp(CROP_PADDING_TOP), 0, 0);
          cropControlsWrap.setBackgroundColor(Theme.getColor(ColorId.transparentEditor));
          cropControlsWrap.setLayoutParams(params);
          cropControlsWrap.setAlpha(0f);

          rotateButton = new EditButton(context());
          rotateButton.setId(R.id.btn_rotate);
          rotateButton.setOnClickListener(this);
          rotateButton.setIcon(R.drawable.baseline_rotate_90_degrees_ccw_24, false, false);
          rotateButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
          cropControlsWrap.addView(rotateButton);

          proportionButton = new EditButton(context());
          proportionButton.setId(R.id.btn_proportion);
          proportionButton.setOnClickListener(this);
          proportionButton.setIcon(R.drawable.baseline_image_aspect_ratio_24, false, false);
          proportionButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
          if (!inProfilePhotoEditMode) {
            cropControlsWrap.addView(proportionButton);
          }

          mirrorButton = new EditButton(context());
          mirrorButton.setId(R.id.btn_mirrorHorizontal);
          mirrorButton.setOnClickListener(this);
          mirrorButton.setIcon(R.drawable.dot_baseline_flip_horizontal_24, false, false);
          mirrorButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT, inProfilePhotoEditMode ? 0 : Screen.dp(56), 0, 0, 0));
          cropControlsWrap.addView(mirrorButton);

          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
          params.leftMargin = Screen.dp(inProfilePhotoEditMode ? 56f : (56f * 2));
          params.rightMargin = Screen.dp(56f);

          rotationControlView = new RotationControlView(context());
          rotationControlView.setCallback(this);
          rotationControlView.setLayoutParams(params);
          cropControlsWrap.addView(rotationControlView);

          prepareCropLayout();
        }

        cropLayout.setAlpha(0f);
        prepareCropState();

        bottomWrap.addView(cropControlsWrap);
        contentView.addView(cropLayout, indexAfterMediaView());


        break;
      }
      case SECTION_PAINT: {
        if (paintControlsWrap == null) {
          FrameLayoutFix.LayoutParams params;

          // FIXME use less height
          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.BOTTOM);

          paintControlsWrap = new FrameLayoutFix(context());
          paintControlsWrap.setAlpha(0f);
          paintControlsWrap.setLayoutParams(params);

          int margin = Screen.dp(56f);
          int padding = Screen.dp(18f);

          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(12f) + padding * 2, Gravity.BOTTOM);
          View backgroundView = new View(context());
          backgroundView.setBackgroundColor(Theme.getColor(ColorId.transparentEditor));
          backgroundView.setLayoutParams(params);
          paintControlsWrap.addView(backgroundView);

          // TGx101 (user 2026-10-13, editor mockup variant Б): the tools row over the colour strip — five brushes, a shape
          // (hold to pick which), an eraser
          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(46f), Gravity.BOTTOM); // icons only (mockup 1)
          params.bottomMargin = Screen.dp(12f) + padding * 2 + Screen.dp(4f);
          params.leftMargin = params.rightMargin = Screen.dp(8f);
          tgx101PaintTools = new org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView(context(), new String[] {
            Lang.getString(R.string.Tgx101PaintPen), Lang.getString(R.string.Tgx101PaintMarker), Lang.getString(R.string.Tgx101PaintPencil),
            Lang.getString(R.string.Tgx101PaintNeon), Lang.getString(R.string.Tgx101PaintArrow), Lang.getString(R.string.Tgx101PaintShape),
            Lang.getString(R.string.Tgx101PaintMosaic), Lang.getString(R.string.Tgx101PaintEraser)
          });
          tgx101PaintTools.setLayoutParams(params);
          android.graphics.drawable.GradientDrawable toolsBg = new android.graphics.drawable.GradientDrawable();
          toolsBg.setColor(0xe628303a); // one capsule, as in the official editor (mockup 1)
          toolsBg.setCornerRadius(Screen.dp(26f));
          tgx101PaintTools.setBackground(toolsBg);
          tgx101PaintTools.setListener(new org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView.Listener() {
            @Override
            public void onToolSelected (int tool, int paintMode, int brushStyle) {
              if (paintView != null) paintView.getContentWrap().deselectShape();
              PaintMode.brushStyle = brushStyle;
              setPaintType(paintMode, true);
              tgx101RestoreToolSize(tool);
              if (tgx101Strength != null) {
                tgx101Strength.setVisibility(tool == org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView.TOOL_MOSAIC ? View.VISIBLE : View.GONE);
              }
            }

            @Override
            public void onShapePickerRequested (View anchor) {
              showOptions(Lang.getString(R.string.Tgx101PaintShape), new int[] {R.id.paint_mode_rect, R.id.btn_tgx101PaintEllipse, R.id.btn_tgx101PaintLine, R.id.paint_mode_arrow, R.id.btn_tgx101PaintFill},
                new String[] {Lang.getString(R.string.PaintModeRect), Lang.getString(R.string.Tgx101PaintEllipse), Lang.getString(R.string.Tgx101PaintLine), Lang.getString(R.string.PaintModeArrow), Lang.getString(PaintMode.shapeFill ? R.string.Tgx101PaintFillOff : R.string.Tgx101PaintFillOn)},
                null, new int[] {R.drawable.baseline_crop_square_24, R.drawable.tgx101_baseline_oval_24, R.drawable.tgx101_baseline_line_24, R.drawable.baseline_arrow_upward_24, R.drawable.baseline_format_color_fill_24}, (itemView, id) -> {
                  if (id == R.id.btn_tgx101PaintFill) {
                    // TGx101: rectangles and ovals filled with the colour — the next ones and the one picked now
                    PaintMode.shapeFill = !PaintMode.shapeFill;
                    org.thunderdog.challegram.mediaview.paint.SimpleDrawing picked = paintView != null ? paintView.getContentWrap().getSelectedShape() : null;
                    if (picked != null) {
                      picked.setFilled(PaintMode.shapeFill);
                      currentPaintState.notifySimpleDrawingChanged();
                    }
                    return true;
                  }
                  int mode;
                  if (id == R.id.btn_tgx101PaintEllipse) mode = PaintMode.ELLIPSE;
                  else if (id == R.id.btn_tgx101PaintLine) mode = PaintMode.LINE;
                  else if (id == R.id.paint_mode_arrow) mode = PaintMode.ARROW;
                  else mode = PaintMode.RECTANGLE;
                  tgx101PaintTools.setShapeMode(mode);
                  return true;
                }, getForcedTheme());
            }
          });
          paintControlsWrap.addView(tgx101PaintTools);

          // the pixel blur strength, over the tools row while «Blur» is picked
          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(36f), Gravity.BOTTOM);
          params.bottomMargin = Screen.dp(12f) + padding * 2 + Screen.dp(4f) + Screen.dp(56f);
          params.leftMargin = params.rightMargin = Screen.dp(8f);
          tgx101Strength = new org.thunderdog.challegram.mediaview.paint.widget.Tgx101StrengthView(context(), Lang.getString(R.string.Tgx101PaintStrength));
          tgx101Strength.setLayoutParams(params);
          tgx101Strength.setStrength(PaintMode.mosaicStrength);
          tgx101Strength.setListener(strength -> PaintMode.mosaicStrength = strength);
          tgx101Strength.setVisibility(View.GONE);
          paintControlsWrap.addView(tgx101Strength);

          // TGx101 (mockup variant Б): the thickness wedge on the left edge, each tool remembers its own
          params = FrameLayoutFix.newParams(Screen.dp(120f), Screen.dp(280f), Gravity.LEFT | Gravity.CENTER_VERTICAL);
          params.bottomMargin = Screen.dp(56f);
          tgx101SizeWedge = new org.thunderdog.challegram.mediaview.paint.widget.Tgx101SizeWedgeView(context());
          tgx101SizeWedge.setLayoutParams(params);
          tgx101SizeWedge.setListener(factor -> {
            if (colorPreviewView != null) colorPreviewView.setRadiusFactor(factor);
          });
          paintControlsWrap.addView(tgx101SizeWedge);

          // TGx101 (mockup 1, as in the official editor): «↶» at the top left, «Clear all» at the top right — the bottom
          // keeps only the tools capsule and the colour strip, so the photo above them is seen whole
          params = FrameLayoutFix.newParams(Screen.dp(56f), Screen.dp(48f), Gravity.LEFT | Gravity.TOP);
          params.topMargin = Screen.getStatusBarHeight();
          undoButton = new ImageView(context());
          undoButton.setId(R.id.paint_undo);
          undoButton.setOnClickListener(this);
          undoButton.setOnLongClickListener(v -> {
            if (paintView != null && !paintView.getContentWrap().isBusy()) {
              showOptions(null, new int[]{R.id.paint_clear, R.id.btn_cancel}, new String[]{Lang.getString(R.string.ClearDrawing), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
                if (id == R.id.paint_clear) {
                  undoAllPaintActions();
                }
                return true;
              }, getForcedTheme());
              return true;
            }
            return false;
          });
          undoButton.setScaleType(ImageView.ScaleType.CENTER);
          undoButton.setImageResource(R.drawable.baseline_undo_24);
          undoButton.setColorFilter(0xffffffff);
          Views.setClickable(undoButton);
          // (user 2026-11-30 «кнопки наверху тусклые»): white on a light photo was hardly seen — a dark glass under them
          undoButton.setBackground(tgx101PaintTopPill());
          undoButton.setLayoutParams(params);
          paintControlsWrap.addView(undoButton);

          TextView clearAll = new TextView(context());
          clearAll.setText(Lang.getString(R.string.Tgx101PaintClearAll));
          clearAll.setTextColor(0xffffffff);
          clearAll.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16f);
          clearAll.setTypeface(Fonts.getRobotoMedium()); // (user 2026-12-04 «кнопки смотри вверху»): the thin text read dim
          clearAll.setGravity(Gravity.CENTER);
          clearAll.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
          Views.setClickable(clearAll);
          clearAll.setBackground(tgx101PaintTopPill());
          clearAll.setOnClickListener(v -> {
            if (paintView != null && !paintView.getContentWrap().isBusy() && currentPaintState != null && !currentPaintState.isEmpty()) {
              showOptions(null, new int[]{R.id.paint_clear, R.id.btn_cancel}, new String[]{Lang.getString(R.string.ClearDrawing), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
                if (id == R.id.paint_clear) undoAllPaintActions();
                return true;
              }, getForcedTheme());
            }
          });
          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(48f), Gravity.RIGHT | Gravity.TOP);
          params.topMargin = Screen.getStatusBarHeight();
          clearAll.setLayoutParams(params);
          paintControlsWrap.addView(clearAll);

          params = FrameLayoutFix.newParams(Screen.dp(56f), Screen.dp(48f), Gravity.RIGHT | Gravity.BOTTOM);
          paintTypeButton = new EditButton(context());
          paintTypeButton.setId(R.id.btn_paintType);
          paintTypeButton.setUseFastAnimations();
          paintTypeButton.setOnClickListener(this);
          paintTypeButton.setIcon(getIconForPaintType(PaintMode.PATH), false, false);
          paintTypeButton.setLayoutParams(params);
          paintControlsWrap.addView(paintTypeButton);

          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(12f) + padding * 2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
          params.leftMargin = params.rightMargin = margin - padding;
          colorPickerView = new ColorPickerView(context());
          colorPickerView.setToneEventListener(new ColorPickerView.ToneEventListener() {
            @Override
            public void onLongTapStateChanged (ColorPickerView v, boolean inLongTap) {
              showDefaultBrushHint();
            }

            @Override
            public void onTonePicking (ColorPickerView v, boolean pickingTone) {
              if (pickingTone) {
                Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_BRUSH_COLOR_TONE);
              }
            }
          });
          colorPickerView.setPadding(padding, padding, padding, padding);
          colorPickerView.setLayoutParams(params);
          paintControlsWrap.addView(colorPickerView);

          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(220f), Gravity.BOTTOM);
          params.bottomMargin = Screen.dp(12f) + padding * 2;

          colorToneView = new ColorToneView(context());
          colorToneView.setAlpha(0f);
          colorToneView.setLayoutParams(params);
          paintControlsWrap.addView(colorToneView);

          colorToneShadow = new ShadowView(context());
          colorToneShadow.setSimpleTopShadow(true);
          colorToneShadow.setAlpha(0f);
          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, colorToneShadow.getLayoutParams().height, Gravity.BOTTOM);
          params.bottomMargin = Screen.dp(220f) + Screen.dp(12f) + padding * 2;
          colorToneShadow.setLayoutParams(params);
          paintControlsWrap.addView(colorToneShadow);

          int addY = Screen.dp(78f);
          params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(220f) + padding + addY, Gravity.BOTTOM);
          params.bottomMargin = Screen.dp(12f) + padding;

          ColorDirectionView colorDirectionView = new ColorDirectionView(context());
          colorDirectionView.setPadding(0, addY, 0, 0);
          colorDirectionView.setLayoutParams(params);
          paintControlsWrap.addView(colorDirectionView);

          params = FrameLayoutFix.newParams(Screen.dp(48f), Screen.dp(48f), Gravity.LEFT | Gravity.BOTTOM);
          params.leftMargin = margin - Screen.dp(48f) / 2;
          params.bottomMargin = (Screen.dp(12f) + padding * 2) / 2 - Screen.dp(48f) / 2;
          colorPreviewView = new ColorPreviewView(context());
          colorPreviewView.setColorChangeListener((v, color) -> {
            showDefaultBrushHint();
          });
          colorPreviewView.setPositionChangeListener(() -> {
            if (this.brushToneHint != null) {
              this.brushToneHint.reposition();
            }
          });
          colorPreviewView.setBrushChangeListener(this);
          colorPreviewView.setTone(colorToneView);
          colorPreviewView.setDirection(colorDirectionView);
          colorPreviewView.setLayoutParams(params);
          paintControlsWrap.addView(colorPreviewView);

          colorToneView.setPreview(colorPreviewView);
          colorPickerView.setPreview(colorPreviewView);
          colorPickerView.setTone(colorToneView, colorToneShadow);
          colorPickerView.setDirection(colorDirectionView);
        }

        if (tgx101PaintTools != null) { // TGx101: the tool picked in the row stays picked
          PaintMode.brushStyle = org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView.styleOf(tgx101PaintTools.getSelected());
          setPaintType(tgx101PaintTools.modeOf(tgx101PaintTools.getSelected()), false);
          tgx101Strength.setVisibility(tgx101PaintTools.getSelected() == org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView.TOOL_MOSAIC ? View.VISIBLE : View.GONE);
        } else {
          setPaintType(PaintMode.restore(), false);
        }
        checkCanUndo();
        tgx101ApplyingToolSize = true; // the reset is not the user's choice of thickness
        colorPreviewView.reset(true);
        tgx101ApplyingToolSize = false;
        if (tgx101PaintTools != null) {
          tgx101RestoreToolSize(tgx101PaintTools.getSelected());
        }

        bottomWrap.addView(paintControlsWrap);

        break;
      }
      case SECTION_CAPTION: {
        // bottomWrap.addView(captionView);
        break;
      }
    }
    if (section != SECTION_CAPTION) {
      MediaItem item = stack.getCurrent();
      if (item != null && item.isVideo()) {
        MediaCellView cellView = mediaView.findCellForItem(item);
        if (cellView != null) {
          cellView.stopPlaying();
        }
      }
    }
  }

  private FiltersState getFilterState (boolean createIfEmpty) {
    MediaItem item = stack.getCurrent();
    FiltersState state = item.getFiltersState();
    if (state == null && createIfEmpty) {
      state = new FiltersState();
    }
    return state;
  }

  // Crop

  private boolean inCrop;

  private CropLayout cropLayout;
  private CropAreaView cropAreaView;
  private CropTargetView cropTargetView;

  private static final int ANIMATOR_CROP = 18;

  private final BoolAnimator cropAnimator = new BoolAnimator(ANIMATOR_CROP, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 140l);

  private int sectionAfterCrop = -1;
  private boolean sectionAfterCropReady;

  private void onCloseCrop () {
    if (sectionAfterCrop != -1) {
      if (resettingCrop) {
        onCropResetComplete();
      }
      sectionAfterCropReady = true;
      changeSectionImpl(sectionAfterCrop);
      sectionAfterCrop = -1;
    }
  }

  private boolean closeCropAsync (int futureSection) {
    if (sectionAfterCropReady) {
      sectionAfterCropReady = false;
      return false;
    }
    if (sectionAfterCrop != -1) {
      return true;
    }
    sectionAfterCrop = futureSection;
    if (!resettingCrop) {
      setInCrop(false);
    }
    return true;
  }

  private static final long CROP_IN_DURATION = 198;
  private static final long CROP_OUT_DURATION = 160l;

  private void setInCrop (boolean inCrop) {
    if (this.inCrop != inCrop) {
      this.inCrop = inCrop;
      if (!inCrop) {
        prepareSectionToHide(SECTION_CROP);
        mediaView.setVisibility(View.VISIBLE);
      } else if (inProfilePhotoEditMode()) {
        setCropProportion(1, 1, false);
      }
      cropAnimator.setDuration(inCrop ? (currentCropState.isEmpty() ? CROP_OUT_DURATION : CROP_IN_DURATION) : 120l);
      cropAnimator.setValue(inCrop, true);
    }
  }

  private void setCropFactor (float factor) {
    cropLayout.setAlpha(factor);
  }

  private void applyCropMode (boolean inCrop) {
    if (inCrop) {
      mediaView.setVisibility(View.INVISIBLE);
    } else {
      onCloseCrop();
    }
  }

  @Override
  public boolean allowPreciseRotation (RotationControlView view) {
    if ((sectionChangeAnimator == null || !sectionChangeAnimator.isAnimating()) && inCrop && (cropAreaView.canRotate())) {
      MediaItem item = stack.getCurrent();
      if (item.isVideoOrGif()) {
        context().tooltipManager().builder(view).icon(R.drawable.baseline_warning_24)
          .show(tdlib, R.string.MediaFeatureUnavailable)
          .hideDelayed();
        return false;
      }
      return true;
    }
    return false;
  }

  private static final int ANIMATOR_IMAGE_ROTATE = 19;
  private float imageRotateFactor;
  private FactorAnimator imageRotateAnimator;

  private void setImageRotateFactor (float factor) {
    if (this.imageRotateFactor != factor) {
      this.imageRotateFactor = factor;
      float rotation = (float) rotatingByDegrees * factor;

      float scaleX, scaleY;

      if (U.isRotated(rotatingByDegrees)) {
        int fromWidth = cropTargetView.getMeasuredWidth();
        int fromHeight = cropTargetView.getMeasuredHeight();

        FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) cropTargetView.getLayoutParams();

        int targetWidth = cropTargetView.getTargetHeight();
        int targetHeight = cropTargetView.getTargetWidth();

        int availWidth = cropLayout.getMeasuredWidth() - params.leftMargin - params.rightMargin;
        int availHeight = cropLayout.getMeasuredHeight() - params.topMargin - params.bottomMargin;

        float ratio = Math.min((float) availWidth / (float) targetWidth, (float) availHeight / (float) targetHeight);

        int toWidth = (int) ((float) targetWidth * ratio);
        int toHeight = (int) ((float) targetHeight * ratio);

        int width = fromWidth + (int) ((float) (toHeight - fromWidth) * factor);
        int height = fromHeight + (int) ((float) (toWidth - fromHeight) * factor);

        scaleX = (float) width / (float) fromWidth;
        scaleY = (float) height / (float) fromHeight;
      } else {
        scaleX = 1f;
        scaleY = 1f;
      }

      cropTargetView.setBaseRotation(rotation);
      cropTargetView.setBaseScale(scaleX, scaleY);

      cropAreaView.setRotation(rotation);
      cropAreaView.setScaleX(scaleX);
      cropAreaView.setScaleY(scaleY);
    }
  }

  private int rotatingByDegrees;

  private void applyImageRotation () {
    if (rotatingByDegrees == 0) {
      return;
    }

    cropTargetView.setBaseRotation(0);
    cropTargetView.setBaseScale(1f, 1f);
    cropTargetView.rotateTargetBy(rotatingByDegrees);

    cropAreaView.setRotation(0);
    cropAreaView.setScaleX(1f);
    cropAreaView.setScaleY(1f);
    cropAreaView.rotateValues(rotatingByDegrees);

    resetMediaPaddings(SECTION_CROP);

    rotatingByDegrees = 0;
  }

  private void cancelImageRotation () {
    if (imageRotateAnimator != null) {
      imageRotateAnimator.cancel();
    }
    imageRotateFactor = 0f;
  }

  private void cropRotateByDegrees (int degrees) {
    if (imageRotateAnimator == null) {
      imageRotateAnimator = new FactorAnimator(ANIMATOR_IMAGE_ROTATE, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
    } else if (!imageRotateAnimator.isAnimating()) {
      imageRotateAnimator.forceFactor(0f);
      imageRotateFactor = 0f;
    } else {
      return;
    }
    if (degrees != 0) {
      int newPostRotate = currentCropState.rotateBy(degrees);
      this.rotatingByDegrees = degrees;
      imageRotateAnimator.animateTo(1f);
    }
  }

  @Override
  public void onPreciseActiveStateChanged (boolean isActive) {
    cropAreaView.setMode(isActive ? CropAreaView.MODE_PRECISE : CropAreaView.MODE_NONE, false);
  }

  @Override
  public void onPreciseActiveFactorChanged (float activeFactor) {
    cropAreaView.forceActiveFactor(activeFactor);
  }

  @Override
  public void onPreciseRotationChanged (float newValue) {
    currentCropState.setDegreesAroundCenter(newValue);
    cropTargetView.setDegreesAroundCenter(newValue);
  }

  /**/

  private static final int ANIMATOR_IMAGE_FLIP_HORIZONTALLY = 192;
  private static final int ANIMATOR_IMAGE_FLIP_VERTICALLY = 193;
  private final BoolAnimator imageFlipAnimatorHorizontally = new BoolAnimator(ANIMATOR_IMAGE_FLIP_HORIZONTALLY, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 250L);
  private final BoolAnimator imageFlipAnimatorVertically = new BoolAnimator(ANIMATOR_IMAGE_FLIP_VERTICALLY, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 250L);

  private boolean imageMirrorAnimate (int mirrorFlag, boolean needMirror, boolean animated) {
    if (mirrorFlag == 0) {
      return false;
    }
    int oldFlags = currentCropState.getFlags();
    int newFlags = BitwiseUtils.setFlag(oldFlags, mirrorFlag, needMirror);
    if (oldFlags == newFlags) {
      return false;
    }

    final BoolAnimator animator = mirrorFlag == CropState.Flags.MIRROR_HORIZONTALLY ?
      imageFlipAnimatorHorizontally : imageFlipAnimatorVertically;

    if (!animator.isAnimating()) {
      animator.setValue(!needMirror, false);
    } else {
      return false;
    }
    currentCropState.setFlags(newFlags);
    animator.setValue(needMirror, animated);
    return true;
  }

  private void setImageMirrorFactors () {
    cropTargetView.setMirrorFactors(imageFlipAnimatorHorizontally.getFloatValue(), imageFlipAnimatorVertically.getFloatValue());
  }

  private void applyImageMirror () {
    cropTargetView.setMirrorFactors(currentCropState.hasFlag(CropState.Flags.MIRROR_HORIZONTALLY) ? 1 : 0, currentCropState.hasFlag(CropState.Flags.MIRROR_VERTICALLY) ? 1 : 0);
  }

  private void cancelImageMirrorAnimations () {
    imageFlipAnimatorHorizontally.cancel();
    imageFlipAnimatorVertically.cancel();
  }

  /**/

  private CropState currentCropState;
  private CropState oldCropState;

  private Bitmap cropBitmap;
  private int cropRotation;

  private CropState obtainCropState (boolean createIfEmpty) {
    MediaItem item = stack.getCurrent();
    CropState cropState = item.getCropState();
    if (cropState == null && createIfEmpty) {
      cropState = new CropState();
    }
    return cropState;
  }

  private void prepareCropLayout () {
    if (cropLayout == null) {
      cropLayout = new CropLayout(context());
      cropLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

      FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
      params.topMargin = getSectionTopOffset(SECTION_CROP);
      params.bottomMargin = getSectionBottomOffset(SECTION_CROP);
      params.leftMargin = params.rightMargin = Screen.dp(CROP_PADDING_HORIZONTAL);

      cropTargetView = new CropTargetView(context());
      cropTargetView.setLayoutParams(params);
      cropLayout.addView(cropTargetView);

      cropAreaView = new CropAreaView(context());
      cropAreaView.setProfilePhotoMode(inProfilePhotoEditMode());
      cropAreaView.setRectChangeListener((left, top, right, bottom) -> {
        if (inCrop) {
          currentCropState.setRect(left, top, right, bottom);
        }
      });
      cropAreaView.setNormalizeListener(new CropAreaView.NormalizeListener() {
        @Override
        public void onCropNormalization (float factor) {
          setCropResetFactor(factor);
        }

        @Override
        public void onCropNormalizationComplete () {
          onCropResetComplete();
        }
      });
      cropAreaView.setRotateModeChangeListener(rotateInternally -> cropTargetView.setRotateInternally(rotateInternally));
      cropAreaView.setOffsets(params.leftMargin, params.topMargin, params.rightMargin, params.bottomMargin);
      cropAreaView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      cropLayout.addView(cropAreaView);
    }
  }

  private void prepareCropState () {
    proportionButton.setActive(false, false);
    int cropRotation = MathUtils.modulo(this.cropRotation + (oldCropState != null ? oldCropState.getRotateBy() : 0), 360);
    cropTargetView.resetState(cropBitmap, cropRotation, currentCropState.getDegreesAroundCenter(), currentPaintState);
    cropTargetView.setMirrorFactors(currentCropState.hasFlag(CropState.Flags.MIRROR_HORIZONTALLY) ? 1f : 0f, currentCropState.hasFlag(CropState.Flags.MIRROR_VERTICALLY) ? 1f : 0f);
    mirrorButton.setActive(currentCropState.needMirror(), false);
    rotationControlView.reset(currentCropState.getDegreesAroundCenter(), false);
    cropAreaView.resetProportion();
    cropAreaView.resetState(U.getWidth(cropBitmap, cropRotation), U.getHeight(cropBitmap, cropRotation), currentCropState.getLeft(), currentCropState.getTop(), currentCropState.getRight(), currentCropState.getBottom(), false);
  }

  private boolean prepareCrop () {
    if (!Config.CROP_ENABLED) {
      return false;
    }
    MediaItem item = stack.getCurrent();
    ImageReceiver receiver = mediaView.getBaseCell().getImageReceiver();
    if ((!Config.MODERN_VIDEO_TRANSCODING_ENABLED && item.isVideoOrGif()) || receiver == null) {
      UI.showToast(R.string.MediaFeatureUnavailable, Toast.LENGTH_SHORT);
      return false;
    }

    cropBitmap = receiver.getCurrentBitmap();
    if (cropBitmap == null || cropBitmap.isRecycled()) {
      return false;
    }
    if (item.isVideoOrGif()) {
      cropRotation = 0;
    } else {
      cropRotation = item.getSourceGalleryFile().getRotation();
    }
    currentCropState = obtainCropState(true);
    currentPaintState = obtainPaintState(false);
    oldCropState = new CropState(currentCropState);
    return true;
  }

  private boolean hasCropChanges () {
    return !oldCropState.equalsTo(currentCropState);
  }

  private void resetCropState () {
    oldCropState = null;
  }

  private void setCropProportion (int big, int small, boolean animated) {
    cropAreaView.setFixedProportion(big, small, animated);
    proportionButton.setActive(big != 0 && small != 0, animated);
  }

  public int getMirrorHorizontallyFlag () {
    MediaItem item = stack != null ? stack.getCurrent() : null;
    if (item == null) {
      return 0;
    }
    if (item.isVideoOrGif()) {
      return U.isRotated(item.getCropRotateBy()) ? CropState.Flags.MIRROR_VERTICALLY : CropState.Flags.MIRROR_HORIZONTALLY;
    } else {
      return item.isRotated() ? CropState.Flags.MIRROR_VERTICALLY : CropState.Flags.MIRROR_HORIZONTALLY;
    }
  }

  private void setMirrorHorizontally (boolean newValue) {
    if (imageMirrorAnimate(getMirrorHorizontallyFlag(), newValue, true)) {
      mirrorButton.setActive(newValue, true);
    }
  }

  private float cropStartDegrees, cropEndDegrees;
  private boolean resetCropDegrees;

  private boolean resettingCrop;
  private boolean closeCropAfterReset;

  private void resetCrop (boolean zero) {
    if (resettingCrop) { // Awaiting previous animation to complete
      return;
    }

    cancelImageRotation();
    cancelImageMirrorAnimations();

    cropStartDegrees = currentCropState.getDegreesAroundCenter();
    cropEndDegrees = zero || oldCropState == null ? 0 : oldCropState.getDegreesAroundCenter();
    resetCropDegrees = (cropEndDegrees - cropStartDegrees) != 0f;

    rotatingByDegrees = (zero || oldCropState == null ? 0 : oldCropState.getRotateBy()) - currentCropState.getRotateBy();
    if (rotatingByDegrees < -180) {
      rotatingByDegrees = 360 + rotatingByDegrees;
    }
    currentCropState.rotateBy(rotatingByDegrees);
    proportionButton.setActive(false, true);
    resettingCrop = resetCropDegrees || rotatingByDegrees != 0;
    closeCropAfterReset = !zero;
    setMirrorHorizontally(!zero && oldCropState != null && oldCropState.hasFlag(getMirrorHorizontallyFlag()));
    if (zero || oldCropState == null || oldCropState.isEmpty()) {
      if (cropAreaView.resetArea(resettingCrop, !zero)) {
        resettingCrop = true;
      }
    } else {
      if (cropAreaView.animateArea(oldCropState.getLeft(), oldCropState.getTop(), oldCropState.getRight(), oldCropState.getBottom(), true, true)) {
        resettingCrop = true;
      }
    }
    closeCropAfterReset = closeCropAfterReset && resettingCrop;
  }

  private void setCropResetFactor (float factor) {
    if (resetCropDegrees) {
      rotationControlView.reset(cropStartDegrees + (cropEndDegrees - cropStartDegrees) * factor, true);
    }
    if (rotatingByDegrees != 0) {
      setImageRotateFactor(factor);
    }
  }

  private void onCropResetComplete () {
    resetCropDegrees = false;
    resettingCrop = false;
    applyImageRotation();
    if (closeCropAfterReset) {
      closeCropAfterReset = false;
      setInCrop(false);
    }
  }

  // Video rotation

  private FactorAnimator rotateAnimator;
  private static final int ANIMATOR_ROTATION = 18;

  private void rotateBy90Degrees () {
    if (!mediaView.isBaseVisible() || !mediaView.isStill()) {
      return;
    }

    MediaItem item = stack.getCurrent();
    if (item == null) {
      return;
    }

    if (Config.MODERN_VIDEO_TRANSCODING_ENABLED || !item.isVideoOrGif()) {
      cropRotateByDegrees(-90);
      return;
    }

    if (!Config.USE_VIDEO_COMPRESSION) {
      UI.showApiLevelWarning(Build.VERSION_CODES.JELLY_BEAN_MR2);
      return;
    }

    if (rotateAnimator == null) {
      rotateAnimator = new FactorAnimator(ANIMATOR_ROTATION, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
    } else if (rotateAnimator.isAnimating()) {
      // Wait until previous video rotation will be applied
      return;
    }

    MediaCellView cellView = mediaView.getBaseCell();
    item.postRotateBy90Degrees();
    cellView.checkPostRotation(true);
    if (currentSection == SECTION_QUALITY) {
      updateQualityInfo();
    }
  }

  // Paint

  private boolean hasPaintChanges () {
    return !oldPaintState.compare(currentPaintState);
  }

  private MediaItem paintingItem;
  private int paintingWidth, paintingHeight;

  private boolean preparePaint () {
    MediaItem item = stack.getCurrent();
    ImageReceiver receiver = mediaView.getBaseCell().getImageReceiver();
    if (item.isVideoOrGif() || receiver == null) {
      UI.showToast(R.string.MediaFeatureUnavailable, Toast.LENGTH_SHORT);
      return false;
    }

    Bitmap bitmap = prepareBitmapForEditing();
    if (bitmap == null) {
      return false;
    }

    currentPaintState = obtainPaintState(true);
    currentPaintState.addUndoStateListener(this);
    oldPaintState = new PaintState(currentPaintState);

    currentCropState = obtainCropState(false);

    paintingItem = stack.getCurrent();
    paintingWidth = bitmap.getWidth();
    paintingHeight = bitmap.getHeight();

    return true;
  }

  private PaintState currentPaintState;
  private PaintState oldPaintState;

  private PaintState obtainPaintState (boolean createIfEmpty) {
    MediaItem item = stack.getCurrent();
    PaintState paintState = item.getPaintState();
    if (paintState == null && createIfEmpty) {
      paintState = new PaintState();
    }
    return paintState;
  }

  private float paintSectionFactor;

  private void setPaintSectionFactor (float factor) {
    if (Config.MASKS_TEXTS_AVAILABLE && this.paintSectionFactor != factor) {
      this.paintSectionFactor = factor;
      cropOrStickerButton.setSecondFactor(factor);
      adjustOrTextButton.setSecondFactor(factor);
      if (stopwatchButton != null) {
        float alpha = 1f - factor;
        stopwatchButton.setAlpha(alpha);
        float scale = .6f + .4f * alpha;
        stopwatchButton.setScaleX(scale);
        stopwatchButton.setScaleY(scale);
        editButtons.setTranslationX(Views.getParamsWidth(stopwatchButton) / 2 * factor);
      }
    }
  }

  private EGLEditorView paintView;

  private void showPaintEditor () {
    if (paintView == null) {
      paintView = new EGLEditorView(context());
      paintView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
      applyPaintingMode(paintType);
    }

    paintView.getContentWrap().setBrushParameters(colorPreviewView.getBrushColor(), colorPreviewView.getBrushRadius(getBrushScale()));

    paintView.reset(paintingItem.getSourceGalleryFile(), paintingWidth, paintingHeight, null, null, currentPaintState);
    // TGx101: the pixel blur takes its squares from the photo on screen (the paint editor gets no bitmap of its own)
    if (mediaView.getBaseReceiver() instanceof ImageReceiver) {
      Bitmap shown = ((ImageReceiver) mediaView.getBaseReceiver()).getCurrentBitmap();
      paintView.setMosaicSource(shown != null && !shown.isRecycled() ? shown : null);
    }
    boolean changed = paintingItem.setPaintState(null, false);

    mediaView.getBaseCell().addView(paintView);
    paintView.setEditorVisible(true);

    paintView.getContentWrap().setDrawingListener((v, mode) -> {
      showDefaultBrushHint();
    });

    if (changed) {
      mediaView.getBaseReceiver().invalidate();
    }

    showDefaultBrushHint();
  }

  public void showDefaultBrushHint () {
    if (paintView != null && paintView.isEditorVisible() && !paintView.getContentWrap().hasEffectiveDrawing()) {
      CharSequence text;
      int textFlags = 0;
      if (colorPickerView.isInLongTap()) {
        float hue = colorPreviewView.getHue();
        float[] hsv = colorPreviewView.getHsv();
        int color = colorPreviewView.getBrushColor();
        text =
          Strings.getColorRepresentation(Settings.COLOR_FORMAT_HEX, hue, hsv[1], hsv[2], color, true) + "\n" +
          Strings.getColorRepresentation(Settings.COLOR_FORMAT_RGB, hue, hsv[1], hsv[2], color, true) + "\n" +
          Strings.getColorRepresentation(Settings.COLOR_FORMAT_HSL, hue, hsv[1], hsv[2], color, true) + "\n" +
          Lang.getStringBold(R.string.BrushSize, U.formatFloat(colorPreviewView.getBrushRadius(1f), false));
        textFlags = Text.FLAG_ALIGN_CENTER;
      } else { // TGx101 (user 2026-10-13 23:57 «убери эти подсказки»): no «Hold for black, white…» hint at all
        text = null;
      }
      if (!StringUtils.isEmpty(text)) {
        if (brushToneHint != null) {
          if (!text.equals(brushToneHint.getContentText())) {
            brushToneHint.reset(context().tooltipManager().newContent(tdlib, text, textFlags), 0);
          }
          brushToneHint.show();
        } else {
          // TGx101: the hint goes above the tools row (it sat right on it)
          brushToneHint = context().tooltipManager().builder(colorPreviewView).preventHideOnTouch(true).color(context().tooltipManager().overrideColorProvider(getForcedTheme()))
            .locate((targetView, outRect) -> { if (tgx101PaintTools != null) outRect.top -= Screen.dp(56f); })
            .show(context().tooltipManager().newContent(tdlib, text, textFlags));
        }
        return;
      }
    }
    if (brushToneHint != null) {
      brushToneHint.hideNow();
    }
  }

  private TooltipOverlayView.TooltipInfo brushToneHint;

  private void hidePaintEditor () {
    if (paintView != null) {
      paintView.setEditorVisible(false);
    }
    if (paintingItem != null && paintingItem.setPaintState(paintingItem.getPaintState(), false)) {
      if (mediaView != null) {
        mediaView.getBaseReceiver().invalidate();
      }
    }
    if (paintView != null) {
      paintView.pause();
      paintView.setScaleX(1f);
      paintView.setScaleY(1f);
    }
    showDefaultBrushHint();
  }

  private static int getIconForPaintType (int type) {
    switch (type) {
      case PaintMode.PATH:
        return R.drawable.baseline_adjust_24;
      case PaintMode.FREE_MOVEMENT:
        return R.drawable.baseline_zoom_out_map_24;
      case PaintMode.ARROW:
      case PaintMode.RECTANGLE:
      case PaintMode.ELLIPSE:
      case PaintMode.LINE:
        return R.drawable.baseline_adjust_24; // drawing — the button switches to «move / zoom»
    }
    return R.drawable.baseline_bubble_chart_24;
  }

  private int paintType;

  private void setPaintType (int mode, boolean changeByUser) {
    if (this.paintType != mode) {
      this.paintType = mode;
      if (changeByUser) {
        PaintMode.save(mode);
      }
      paintTypeButton.setIcon(getIconForPaintType(mode), changeByUser, false);
      applyPaintingMode(mode);
    }
  }

  private void showPaintTypes () {
    // TODO design

    boolean canErase = currentPaintState != null && !currentPaintState.isEmpty();

    IntList ids = new IntList(5);
    IntList icons = new IntList(5);
    StringList strings = new StringList(5);

    ids.append(R.id.paint_mode_path);
    icons.append(R.drawable.baseline_adjust_24);
    strings.append(R.string.PaintModeDoodle);

    ids.append(R.id.paint_mode_arrow);
    icons.append(R.drawable.baseline_arrow_upward_24);
    strings.append(R.string.PaintModeArrow);

    ids.append(R.id.paint_mode_rect);
    icons.append(R.drawable.baseline_crop_3_2_24);
    strings.append(R.string.PaintModeRect);

    if (currentPaintState != null && currentPaintState.isEmpty()) {
      ids.append(R.id.paint_mode_fill);
      icons.append(R.drawable.baseline_format_color_fill_24);
      strings.append(R.string.PaintModeFill);
    }

    /*ids.append(R.id.paint_mode_zoom);
    icons.append(R.drawable.ic_zoom_out_map_black_24dp);
    strings.append(R.string.PaintModeZoomArea);*/

    /*if (canErase) {
      ids.append(R.id.paint_clear);
      icons.append(R.drawable.ic_delete_white);
      strings.append("Clear all");
    }*/

    showOptions(null, ids.get(), strings.get(), null, icons.get(), (itemView, id) -> {
      final int paintMode;
      if (id == R.id.paint_mode_path) {
        paintMode = PaintMode.PATH;
      } else if (id == R.id.paint_mode_arrow) {
        paintMode = PaintMode.ARROW;
      } else if (id == R.id.paint_mode_rect) {
        paintMode = PaintMode.RECTANGLE;
      } else if (id == R.id.paint_mode_zoom) {
        paintMode = PaintMode.FREE_MOVEMENT;
      } else if (id == R.id.paint_mode_fill) {
        int color = colorPickerView.getPreview().getBrushColor();
        SimpleDrawing drawing = new SimpleDrawing(SimpleDrawing.TYPE_FILLING);
        drawing.setBrushParameters(color, 0);
        currentPaintState.addSimpleDrawing(drawing);
        currentPaintState.trackSimpleDrawingAction(drawing);
        return true;
        /*case R.id.paint_clear: {
          undoAllPaintActions();
          return true;
        }*/
      } else {
        return true;
      }
      setPaintType(paintMode, true);
      return true;
    }, getForcedTheme());
  }

  /** the editor's top buttons: a dark glass pill, a ripple over it */
  private static android.graphics.drawable.Drawable tgx101PaintTopPill () {
    android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
    pill.setColor(0x73000000);
    pill.setCornerRadius(Screen.dp(20f));
    android.graphics.drawable.InsetDrawable inset = new android.graphics.drawable.InsetDrawable(pill, Screen.dp(4f), Screen.dp(4f), Screen.dp(4f), Screen.dp(4f));
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff), inset, inset);
    }
    return inset;
  }

  private void checkCanUndo () {
    setCanUndo(currentPaintState != null && !currentPaintState.isEmpty());
  }

  private boolean canUndo = true;

  private void setCanUndo (boolean canUndo) {
    if (this.canUndo != canUndo) {
      this.canUndo = canUndo;
      undoButton.setAlpha(canUndo ? 1f : .85f); // (user 2026-11-30, 2026-12-04 «кнопки смотри вверху») nothing to undo: hardly paler — it read as grey at 60 %
      undoButton.setEnabled(canUndo);
    }
  }

  public boolean allowMediaViewGestures (boolean isTouchDown) {
    if (thumbsScrollAnimator == null || !thumbsScrollAnimator.getValue()) {
      return true;
    }
    if (isTouchDown) {
      thumbsRecyclerView.stopScroll();
      setThumbsScrolling(false);
      return false;
    }
    return false;
  }

  public boolean allowMovingZoomedView () {
    return mode != MODE_GALLERY || currentSection != SECTION_PAINT || paintType == PaintMode.FREE_MOVEMENT;
  }

  // Painting process

  private float getBrushScale () {
    return 1f; // currentCropState != null ? (float) Math.min(currentCropState.getRegionWidth(), currentCropState.getRegionHeight()) : 1f;
  }

  @Override
  public void onBrushChanged (ColorPreviewView v) {
    if (tgx101PaintTools != null) tgx101PaintTools.setBrushColor(v.getBrushColor());
    if (tgx101SizeWedge != null) {
      float radius = v.getBrushRadius(1f);
      // (user 2026-11-25 «смотри на ползунок», recording: the knob jumped ~60 px back and forth while dragged) the thickness'
      // own 0…1, not «(radius − 4) / 16» — that was the old 4…20 range; since the thinnest is 1.5 it put the knob elsewhere
      // after every step and the finger's next move put it back
      tgx101SizeWedge.setFactor(v.getRadiusFactor()); // also when the size is set by dragging the colour up
      tgx101SizeWedge.setPreview(Screen.dp(radius), v.getBrushColor());
      if (!tgx101ApplyingToolSize && tgx101PaintTools != null) {
        tgx101ToolSizes[tgx101PaintTools.getSelected()] = v.getRadiusFactor();
      }
    }
    if (paintView != null) {
      paintView.getContentWrap().setBrushParameters(v.getBrushColor(), v.getBrushRadius(getBrushScale()));
      org.thunderdog.challegram.mediaview.paint.SimpleDrawing shape = paintView.getContentWrap().getSelectedShape();
      if (shape != null && !tgx101ApplyingToolSize) {
        shape.setBrushParameters(v.getBrushColor(), v.getBrushRadius(getBrushScale())); // the picked shape takes the new colour / thickness
        currentPaintState.notifySimpleDrawingChanged();
      }
    }
  }

  private boolean undoAllPaintActions () {
    if (paintView != null && !paintView.getContentWrap().isBusy()) {
      paintView.getContentWrap().deselectShape();
      currentPaintState.undoAllActions();
      return true;
    }
    return false;
  }

  private void undoLastPaintAction () {
    if (paintView != null && !paintView.getContentWrap().isBusy()) {
      paintView.getContentWrap().deselectShape();
      currentPaintState.undoLastAction();
    }
  }

  private void applyPaintingMode (int mode) {
    if (paintView != null) {
      paintView.setPaintingMode(mode);
    }
  }

  @Override
  public void onUndoAvailableStateChanged (PaintState state, boolean isAvailable, int totalActionsCount) {
    setCanUndo(isAvailable);
  }

  // etc

  private void hideSection (int section) {
    switch (section) {
      case SECTION_CAPTION: {
        // bottomWrap.removeView(captionView);
        break;
      }
      case SECTION_FILTERS: {
        resetEditorState();
        bottomWrap.removeViewInLayout(filtersView);
        mediaView.getBaseCell().removeView(editorView);
        break;
      }
      case SECTION_QUALITY: {
        resetVideoLimit();
        bottomWrap.removeViewInLayout(qualityControlWrap);
        break;
      }
      case SECTION_CROP: {
        resetCropState();
        bottomWrap.removeView(cropControlsWrap);
        contentView.removeView(cropLayout);
        break;
      }
      case SECTION_PAINT: {
        if (currentPaintState != null) {
          currentPaintState.removeUndoStateListener(this);
        }
        bottomWrap.removeView(paintControlsWrap);
        mediaView.getBaseCell().removeView(paintView);
        break;
      }
    }
  }

  private void applySection () {
    setLowProfile(true);
    hideSection(fromSection);

    switch (currentSection) {
      case SECTION_CAPTION: {
        mediaView.setDisallowMove(false);
        break;
      }
      case SECTION_FILTERS: {
        showEditorView();
        break;
      }
      case SECTION_CROP: {
        setInCrop(true);
        break;
      }
      case SECTION_PAINT: {
        showPaintEditor();
        break;
      }
    }
  }

  private boolean scheduleSectionChange (int fromSection, int toSection) {
    switch (fromSection) {
      case SECTION_CROP: {
        return closeCropAsync(toSection);
      }
    }
    return false;
  }

  private void prepareSectionToHide (int section) {
    switch (section) {
      case SECTION_CAPTION: {
        mediaView.setDisallowMove(true);
        break;
      }
      case SECTION_FILTERS: {
        hideEditorView();
        break;
      }
      case SECTION_QUALITY: {
        hideQualityView();
        break;
      }
      case SECTION_CROP: {
        // resetMediaPaddings(section);
        break;
      }
      case SECTION_PAINT: {
        hidePaintEditor();
        break;
      }
    }
  }

  private void resetMediaPaddings (int section) {
    mediaView.setOffsets(getHorizontalOffsets(section), 0, getSectionTopOffset(section), 0, getSectionBottomOffset(section));
  }

  private static final int MODE_BACK_PRESS = 0;
  private static final int MODE_OK = 1;
  private static final int MODE_CANCEL = 2;

  private void showYesNo () {
    showOptions(Lang.getString(R.string.DiscardCurrentChanges), new int[]{R.id.btn_discard, R.id.btn_cancel}, new String[]{Lang.getString(R.string.Discard), Lang.getString(R.string.Cancel)}, new int[]{OptionColor.RED, OptionColor.NORMAL}, new int[]{R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
      if (id == R.id.btn_discard) {
        // TGx101 (user's video 2026-11-09 21:00: drew, «back», «Сбросить» — the send screen came up anyway): discarded and
        // nothing applied before — straight back to the photo, the send screen closed at once
        boolean plain = inForceEditMode() && !tgx101HasEdits();
        tgx101InstantLeave = plain && forceEditModeOld_bottomWrap != null;
        changeSection(SECTION_CAPTION, MODE_CANCEL, plain);
        tgx101InstantLeave = false;
        if (inForceEditMode()) org.thunderdog.challegram.Tgx101Diag.mark("viewer editor: discarded — " + tgx101EditsSaid());
        if (plain) tgx101LeavePlainEdit();
      }
      return true;
    }, getForcedTheme());
  }

  private boolean hasChanges () {
    switch (currentSection) {
      case SECTION_FILTERS: {
        return hasEditorChanges();
      }
      case SECTION_CROP: {
        return hasCropChanges();
      }
      case SECTION_PAINT: {
        return hasPaintChanges();
      }
      case SECTION_QUALITY: {
        return hasQualityChanges();
      }
    }
    return false;
  }

  private boolean isUIBlocked;

  public void setUIBlocked (boolean blocked) {
    this.isUIBlocked = blocked;
  }

  private boolean saveSectionData (int section) {
    switch (currentSection) {
      case SECTION_FILTERS: {
        if (currentFiltersState.isEmpty()) {
          ImageFilteredFile file = stack.getCurrent().getFilteredFile();
          if (file != null) {
            tdlib.filegen().removeFilteredBitmap(file.getFilePath());
          }
          stack.getCurrent().setFiltersState(null);
          applyFilteredBitmap(currentTargetImageFile, sourceBitmap);
        } else {
          selectMediaIfItsNot();
          setUIBlocked(true);
          applyFiltersAsync(section);
          return true;
        }
        break;
      }
      case SECTION_CROP: {
        if (!currentCropState.isEmpty()) {
          selectMediaIfItsNot();
        }
        MediaItem item = stack.getCurrent();
        item.setCropState(currentCropState);

        MediaCellView cellView = mediaView != null ? mediaView.findCellForItem(item) : null;
        if (cellView != null) {
          cellView.checkCrop();
          mediaView.requestLayout();
        }

        break;
      }
      case SECTION_PAINT: {
        if (!currentPaintState.isEmpty()) {
          selectMediaIfItsNot();
        }
        if (stack.getCurrent().setPaintState(currentPaintState, true)) {
          mediaView.getBaseReceiver().invalidate();
        }
        break;
      }
      case SECTION_QUALITY: {
        Settings.instance().setPreferredVideoLimit(currentVideoLimit);
        break;
      }
    }
    return false;
  }

  private void resetChangedData () {
    switch (currentSection) {
      case SECTION_FILTERS: {
        if (oldFiltersState != null && hasEditedFilters) {
          currentFiltersState.reset(oldFiltersState);
        }
        break;
      }
      case SECTION_QUALITY: {
        currentVideoLimit = new Settings.VideoLimit(prevVideoLimit);
        break;
      }
      case SECTION_CROP: {
        if (oldCropState != null && !oldCropState.isEmpty()) {
          if (!oldCropState.equalsTo(currentCropState)) {
            resetCrop(false);
          }
          stack.getCurrent().setCropState(oldCropState);
        } else {
          if (currentCropState.hasRotations()) {
            resetCrop(false);
          }
          stack.getCurrent().setCropState(null);
        }
        break;
      }
      case SECTION_PAINT: {
        boolean changed;
        if (oldPaintState != null && !oldPaintState.isEmpty()) {
          changed = stack.getCurrent().setPaintState(oldPaintState, true);
        } else {
          changed = stack.getCurrent().setPaintState(null, true);
        }
        if (changed) {
          mediaView.getBaseReceiver().invalidate();
        }
        break;
      }
    }
  }

  private boolean isCurrentReady () {
    MediaItem item = stack.getCurrent();
    return item != null && (item.getSourceGalleryFile() == null || item.getSourceGalleryFile().isReady());
  }

  private boolean isCurrentCamera () {
    return isFromCamera;
    /*MediaItem item = stack.getCurrent();
    return item != null && item.getSourceGalleryFile() != null && item.getSourceGalleryFile().isFromCamera();*/
  }

  private boolean allowDataChanges () {
    return (sectionChangeAnimator == null || !sectionChangeAnimator.isAnimating()) && !isUIBlocked && isCurrentReady();
  }

  private void changeSection (int section, int mode) {
    changeSection(section, mode, false);
  }

  private void changeSection (int section, int mode, boolean useFastAnimation) {
    if (currentSection == section || !allowDataChanges()) {
      return;
    }

    boolean hasChanges = hasChanges();
    boolean applyChanges;

    switch (mode) {
      case MODE_BACK_PRESS: {
        if (hasChanges) {
          showYesNo();
          return;
        }
        applyChanges = false;
        break;
      }
      case MODE_OK: {
        applyChanges = true;
        break;
      }
      case MODE_CANCEL: {
        applyChanges = false;
        break;
      }
      default: {
        return;
      }
    }

    if (hasChanges) {
      if (applyChanges) {
        if (saveSectionData(section)) {
          return;
        }
      } else {
        resetChangedData();
      }
    }

    changeSectionImpl(section, useFastAnimation);
  }

  private void applyFiltersAsync (final int futureSection) {
    editorView.getBitmapAsync(bitmap -> {
      setUIBlocked(false);
      if (bitmap != null) {
        ImageFilteredFile filteredFile = stack.getCurrent().setFiltersState(currentFiltersState);
        tdlib.filegen().saveFilteredBitmap(filteredFile, bitmap);
        applyFilteredBitmap(filteredFile, bitmap);
        changeSectionImpl(futureSection);
      } else {
        UI.showToast("Error while saving changes, sorry", Toast.LENGTH_SHORT);
      }
    });
  }

  private void changeSectionImpl (int section) {
    changeSectionImpl(section, false);
  }

  private void changeSectionImpl (int section, boolean useFastAnimation) {
    // (user 2026-11-29 video «покажу выход из редактора»: the photo shrank onto black for a frame, then jumped back) — the
    // editor left without a change, in the iPhone-style viewer, goes at once: the viewer is simply there again
    changeSectionImpl(section, tgx101InstantLeave ? 0L : useFastAnimation ? 220L : 380L);
  }

  private boolean tgx101InstantLeave;

  private void changeSectionImpl (int section, long duration) {
    if (scheduleSectionChange(currentSection, section)) {
      return;
    }
    if (!initSection(section)) {
      return;
    }

    fromSection = currentSection;
    fromTopOffset = getSectionTopOffset(fromSection);
    fromBottomOffset = getSectionBottomOffset(fromSection);
    fromHorOffset = /*fromSection == SECTION_CROP ? getHorizontalOffsets(fromSection) :*/ mediaView.getPaddingHorizontal(); // getHorizontalOffsets(fromSection);

    mediaView.getBaseCell().getDetector().preparePositionReset();

    if (fromSection == SECTION_PAINT && paintView != null) {
      paintView.getContentWrap().deselectShape(); // TGx101: no shape dots outside the brush
    }
    prepareSectionToHide(fromSection);
    prepareSectionToShow(section);

    fillIcons(section);

    currentSection = section;
    toTopOffset = getSectionTopOffset(currentSection);
    toBottomOffset = getSectionBottomOffset(currentSection);
    toHorOffset = getHorizontalOffsets(currentSection);

    updateIconStates(true);

    if (sectionChangeAnimator == null) {
      sectionChangeAnimator = new FactorAnimator(ANIMATOR_SECTION, this, AnimatorUtils.LINEAR_INTERPOLATOR, duration);
    } else {
      sectionChangeAnimator.forceFactor(0f);
      sectionChangeAnimator.setDuration(duration);
    }

    if (duration > 0) {
      sectionChangeAnimator.animateTo(1f);
    } else {
      sectionChangeAnimator.forceFactor(1f);
    }
  }

  private int prevActiveButtonId;

  private void fillIcons (int section) {
    fillIcons(section, true);
  }

  private void fillIcons (int section, boolean animated) {
    int activeButtonId = 0;
    boolean isSticker = false;
    switch (section) {
      case SECTION_FILTERS:
      case SECTION_QUALITY: {
        activeButtonId = R.id.btn_adjust;
        break;
      }
      case SECTION_CROP: {
        activeButtonId = R.id.btn_crop;
        break;
      }
      case SECTION_PAINT: {
        activeButtonId = R.id.btn_paint;
        isSticker = true;
        break;
      }
      case SECTION_CAPTION: {
        break;
      }
    }

    if (isSticker) {
      // adjustOrTextButton.setIcon(R.drawable.ic_addtext, true, false);
      // cropOrStickerButton.setIcon(R.drawable.ic_addsticker, true, false);
    } else {
      if (stack.getCurrent().isVideo()) {
        adjustOrTextButton.setIcon(R.drawable.baseline_settings_24, animated, section == SECTION_QUALITY);
        if (!Config.MODERN_VIDEO_TRANSCODING_ENABLED) {
          cropOrStickerButton.setIcon(R.drawable.baseline_rotate_90_degrees_ccw_24, animated, false);
        }
      } else {
        adjustOrTextButton.setIcon(R.drawable.baseline_tune_24, animated, section == SECTION_FILTERS);
        if (!Config.MODERN_VIDEO_TRANSCODING_ENABLED) {
          cropOrStickerButton.setIcon(R.drawable.baseline_crop_rotate_24, animated, section == SECTION_CROP);
        }
      }
    }

    if (prevActiveButtonId != 0 && activeButtonId != prevActiveButtonId) {
      setButtonActive(prevActiveButtonId, false, animated);
    }

    prevActiveButtonId = activeButtonId;

    if (activeButtonId != 0) {
      backButton.setIcon(R.drawable.baseline_close_24, animated, false);
      sendButton.setIcon(R.drawable.baseline_check_24, animated, false);
      sendButton.setSlowModeVisibility(false, animated);
    } else {
      backButton.setIcon(R.drawable.baseline_arrow_back_24, animated, false);
      setDefaultSendButtonIcon(animated);
    }
  }

  private void setDefaultSendButtonIcon (boolean animated) {
    final int forced = getArgumentsStrict().sendButtonIcon;
    sendButton.setIcon(forced != 0 ? forced : R.drawable.deproko_baseline_send_24, animated, false);
    sendButton.setSlowModeVisibility(true, animated);
  }

  private boolean hasAppliedFilters () {
    FiltersState state = stack.getCurrent().getFiltersState();
    return state != null && !state.isEmpty();
  }

  private boolean hasAppliedCrop () {
    CropState cropState = stack.getCurrent().getCropState();
    return cropState != null && !cropState.isEmpty();
  }

  private boolean hasAppliedPaints () {
    PaintState paintState = stack.getCurrent().getPaintState();
    return paintState != null && !paintState.isEmpty();
  }

  private void updateIconStates (boolean animated) {
    boolean allowEditState = !Config.MASKS_TEXTS_AVAILABLE || currentSection != SECTION_PAINT;
    adjustOrTextButton.setEdited(allowEditState && hasAppliedFilters(), animated);
    cropOrStickerButton.setEdited(allowEditState && hasAppliedCrop(), animated);
    paintOrMuteButton.setEdited(hasAppliedPaints(), animated);
    if (stopwatchButton != null) {
      TdApi.MessageSelfDestructType selfDestructType = stack.getCurrent().getSelfDestructType();
      String value;
      if (selfDestructType != null) {
        switch (selfDestructType.getConstructor()) {
          case TdApi.MessageSelfDestructTypeImmediately.CONSTRUCTOR:
            value = TdlibUi.getDuration(0, TimeUnit.SECONDS, false); // FIXME
            break;
          case TdApi.MessageSelfDestructTypeTimer.CONSTRUCTOR:
            value = TdlibUi.getDuration(((TdApi.MessageSelfDestructTypeTimer) selfDestructType).selfDestructTime, TimeUnit.SECONDS, false);
            break;
          default:
            Td.assertMessageSelfDestructType_58882d8c();
            throw Td.unsupported(selfDestructType);
        }
      } else {
        value = null;
      }
      if (animated) {
        stopwatchButton.setValue(value, false);
      } else {
        stopwatchButton.forceValue(value, true);
      }
    }
  }

  private void setButtonActive (int id, boolean isActive) {
    setButtonActive(id, isActive, true);
  }

  private void setButtonActive (int id, boolean isActive, boolean animated) {
    if (id == R.id.btn_crop) {
      cropOrStickerButton.setActive(isActive, animated);
    } else if (id == R.id.btn_paint) {
      paintOrMuteButton.setActive(isActive, animated);
    } else if (id == R.id.btn_adjust) {
      adjustOrTextButton.setActive(isActive, animated);
    }
  }

  private int currentActiveButton;

  private void setSectionChangeFactor (float factor, float fraction) {
    float sectionFromFactor = factor >= .5f ? 0f : 1f - AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation(factor / .5f);
    float sectionToFactor = factor < .5f ? 0f : AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation((factor - .5f) / .5f);

    if (factor >= .5f && currentActiveButton != prevActiveButtonId) {
      if (prevActiveButtonId != 0) {
        setButtonActive(prevActiveButtonId, true);
      }
      currentActiveButton = prevActiveButtonId;
    }

    setSectionFactor(fromSection, sectionFromFactor);
    setSectionFactor(currentSection, sectionToFactor);

    if (fromSection == SECTION_CAPTION || currentSection == SECTION_CAPTION) {
      if (fromSection == SECTION_PAINT) {
        setPaintSectionFactor(sectionFromFactor);
      } else if (currentSection == SECTION_PAINT) {
        setPaintSectionFactor(sectionToFactor);
      }
    } else {
      float rangeFactor = factor <= .25f ? 0f : (factor - .25f) / .75f;
      if (fromSection == SECTION_PAINT) {
        setPaintSectionFactor(1f - AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation(rangeFactor));
      } else if (currentSection == SECTION_PAINT) {
        setPaintSectionFactor(AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation(rangeFactor));
      }
    }

    mediaView.getBaseCell().getDetector().setPositionFactor(fraction);

    int currentHorOffset;
    if (toHorOffset > fromHorOffset) {
      currentHorOffset = fromHorOffset + (int) ((float) (toHorOffset - fromHorOffset) * sectionToFactor);
    } else if (toHorOffset < fromHorOffset) {
      currentHorOffset = fromHorOffset + (int) ((float) (toHorOffset - fromHorOffset) * (1f - sectionFromFactor));
    } else {
      currentHorOffset = fromHorOffset;
    }

    int currentBottomOffset;
    if (toBottomOffset > fromBottomOffset) {
      currentBottomOffset = fromBottomOffset + (int) ((float) (toBottomOffset - fromBottomOffset) * sectionToFactor);
    } else if (toBottomOffset < fromBottomOffset) {
      currentBottomOffset = fromBottomOffset + (int) ((float) (toBottomOffset - fromBottomOffset) * (1f - sectionFromFactor));
    } else {
      currentBottomOffset = fromBottomOffset;
    }

    int currentTopOffset;
    if (toTopOffset > fromTopOffset) {
      currentTopOffset = fromTopOffset + (int) ((float) (toTopOffset - fromTopOffset) * sectionToFactor);
    } else if (toTopOffset < fromTopOffset) {
      currentTopOffset = fromTopOffset + (int) ((float) (toTopOffset - fromTopOffset) * (1f - sectionFromFactor));
    } else {
      currentTopOffset = fromTopOffset;
    }

    mediaView.setOffsets(currentHorOffset, 0, currentTopOffset, 0, currentBottomOffset);
  }

  private float mainSectionDisappearFactor;

  private void setSectionFactor (int section, float factor) {
    switch (section) {
      case SECTION_CAPTION: {
        mainSectionDisappearFactor = 1f - factor;
        updateMainItemsAlpha();

        captionWrapView.setAlpha(factor);
        if (videoSliderView != null) {
          videoSliderView.setAlpha(factor);
        }
        updateBottomSpaceAlpha();

        // setTranslationY(captionView.getMeasuredHeight() * (1f - factor));
        break;
      }
      case SECTION_FILTERS: {
        filtersView.setAlpha(MathUtils.clamp(factor));
        filtersView.setTranslationY(getSectionHeight(SECTION_FILTERS) * (1f - factor));
        break;
      }
      case SECTION_QUALITY: {
        qualityControlWrap.setAlpha(MathUtils.clamp(factor));
        qualityControlWrap.setTranslationY(getSectionHeight(SECTION_QUALITY) * (1f - factor));
        break;
      }
      case SECTION_CROP: {
        cropControlsWrap.setAlpha(factor);
        tgx101CropShown = MathUtils.clamp(factor);
        updateHeaderAlpha();
        mediaView.getBaseCell().getImageReceiver().setCropApplyFactor(1f - factor);
        break;
      }
      case SECTION_PAINT: {
        paintControlsWrap.setAlpha(factor);
        tgx101PaintShown = MathUtils.clamp(factor);
        updateHeaderAlpha();
        break;
      }
    }
  }

  // Quality stuff

  private Settings.VideoLimit prevVideoLimit;
  private Settings.VideoLimit currentVideoLimit;
  private List<Settings.VideoLimit> videoLimits;

  private void resetVideoLimit () {
    prevVideoLimit = null;
  }

  private boolean hasQualityChanges () {
    return !currentVideoLimit.equals(prevVideoLimit);
  }

  private void updateQualityInfo () {
    if (qualityInfo == null)
      return;

    ImageGalleryFile file = stack.getCurrent().getSourceGalleryFile();
    int width = file.getWidth();
    int height = file.getHeight();
    final int inputFrameRate = file.getVideoFrameRate();
    final long inputBitrate = file.getVideoBitrate();
    final double accurateWidth = file.getVideoWidth();
    final double accurateHeight = file.getVideoHeight();
    final long videoDurationMs = file.getVideoDuration(true, TimeUnit.MILLISECONDS);
    final double duration = (double) videoDurationMs / 1000.0;
    if (accurateWidth != 0 && accurateHeight != 0) {
      if (width > height) {
        width = (int) Math.max(accurateWidth, accurateHeight);
        height = (int) Math.min(accurateWidth, accurateHeight);
      } else {
        width = (int) Math.min(accurateWidth, accurateHeight);
        height = (int) Math.max(accurateWidth, accurateHeight);
      }
    }

    final int outputFrameRate = currentVideoLimit.getOutputFrameRate(inputFrameRate);

    // File size = bitrate * number of minutes * .0075.
    // Bitrate = file size / (number of minutes * .0075).
    // Number of minutes = file size / (bitrate * .0075).

    Settings.VideoSize scaled = currentVideoLimit.getOutputSize(width, height);
    if (scaled == null) {
      scaled = new Settings.VideoSize(Math.max(width, height), Math.min(width, height));
    }

    final long outputBitrate = currentVideoLimit.getOutputBitrate(scaled, outputFrameRate, inputBitrate);
    long outputFileSize = 0;
    outputFileSize += (outputBitrate * duration) / 8;
    if (!file.shouldMuteVideo()) {
      outputFileSize += (62000 * duration) / 8;
    }

    StringBuilder b = new StringBuilder();
    b.append(Strings.buildSize(outputFileSize, true));
    b.append(" • ");
    b.append(width > height ? scaled.majorSize + "x" + scaled.minorSize : scaled.minorSize + "x" + scaled.majorSize);
    b.append(" • ");
    b.append(outputFrameRate).append(" FPS");
    b.append(" • ").append((outputBitrate + (file.shouldMuteVideo() ? 0 : 6200)) / 1000).append(" kbps");
    qualityInfo.setText(b.toString());
  }

  private void updateQualitySlider () {
    if (qualitySlider == null)
      return;

    if (this.videoLimits != null) {
      this.videoLimits.clear();
    } else {
      this.videoLimits = new ArrayList<>();
    }

    ImageGalleryFile file = stack.getCurrent().getSourceGalleryFile();
    int width = file.getWidth();
    int height = file.getHeight();
    final double accurateWidth = file.getVideoWidth();
    final double accurateHeight = file.getVideoHeight();
    if (accurateWidth != 0 && accurateHeight != 0) {
      if (width > height) {
        width = (int) Math.max(accurateWidth, accurateHeight);
        height = (int) Math.min(accurateWidth, accurateHeight);
      } else {
        width = (int) Math.min(accurateWidth, accurateHeight);
        height = (int) Math.max(accurateWidth, accurateHeight);
      }
    }

    int currentValue = -1;
    int minDiff = -1;
    for (Settings.VideoLimit videoLimit : Settings.instance().videoLimits()) {
      Settings.VideoSize scaled = videoLimit.getOutputSize(width, height);
      if (scaled == null) {
        break;
      }
      int diff = Math.abs(currentVideoLimit.size.majorSize - scaled.majorSize);
      if (currentValue == -1 || diff < minDiff) {
        currentValue = videoLimits.size();
        minDiff = diff;
      }
      videoLimits.add(videoLimit);
    }
    if (currentVideoLimit.size.isUnlimited()) {
      currentValue = videoLimits.size() - 1;
    }
    qualitySlider.setValueCount(videoLimits.size());
    qualitySlider.setValue((float) currentValue / (float) (videoLimits.size() - 1));
    qualitySlider.setSlideEnabled(videoLimits.size() > 1, false);

    updateQualityInfo();
  }

  private void openQuality () {
    if (currentSection != SECTION_QUALITY) {
      if (!Config.USE_VIDEO_COMPRESSION) {
        UI.showApiLevelWarning(Build.VERSION_CODES.JELLY_BEAN_MR2);
        return;
      }
      changeSection(SECTION_QUALITY, MODE_OK);
    }
  }

  private boolean prepareQuality () {
    this.prevVideoLimit = Settings.instance().getPreferredVideoLimit();
    this.currentVideoLimit = new Settings.VideoLimit(prevVideoLimit);
    return true;
  }

  // Filters stuff

  private void openFilters () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
      if (currentSection != SECTION_FILTERS) {
        changeSection(SECTION_FILTERS, MODE_OK);
      }
    } else {
      UI.showToast("Sorry, this feature is available only on Android 4.0+", Toast.LENGTH_SHORT);
    }
  }

  private void openPaintCanvas () {
    if (stack.getCurrent().isVideo()) {
      return;
    }
    if (currentSection != SECTION_PAINT) {
      changeSection(SECTION_PAINT, MODE_OK);
    }
  }

  private void openCrop () {
    openCrop(false);
  }

  private void openCrop (boolean useFastAnimation) {
    if (Config.CROP_ENABLED) {
      if (currentSection != SECTION_CROP) {
        changeSection(SECTION_CROP, MODE_OK, useFastAnimation);
      }
    } else {
      // UI.showToast(R.string.FeatureDisabled, Toast.LENGTH_SHORT);
    }
  }

  private void goBackToCaption (boolean byBackPress) {
    if (currentSection != SECTION_CAPTION) {
      final boolean tgx101Plain = inForceEditMode() && !tgx101HasEdits();
      // TGx101 (user 2026-11-09 «зачем там окно с полем ввода», then «на мгновение появляется»): the pencil on a chat's
      // photo opens «edit and send»; left without a change, its send screen came up for 0.2 s and went — it's closed right
      // away, the section changing fast
      tgx101InstantLeave = tgx101Plain && forceEditModeOld_bottomWrap != null; // (user 2026-11-29 «на старом дизайне закрытие редактора плохо проходит») both looks
      changeSection(SECTION_CAPTION, byBackPress || currentSection == SECTION_PAINT ? MODE_BACK_PRESS : MODE_CANCEL, tgx101Plain);
      tgx101InstantLeave = false;
      if (inForceEditMode()) {
        org.thunderdog.challegram.Tgx101Diag.mark("viewer editor: left " + (byBackPress ? "by back" : "by cancel") + " — " + tgx101EditsSaid());
      }
      if (tgx101Plain) tgx101LeavePlainEdit();
    }
  }

  /** the send screen after an editor left without a change: hidden at once, closed once the sections have settled —
   *  closed in the middle of the change, the next pencil tap found its views still attached and crashed (0.2.896, 21:05:05) */
  private boolean tgx101BottomBack; // the bottom already fades back on its own (tgx101LeavePlainEdit)

  private void tgx101LeavePlainEdit () {
    if (!inForceEditMode()) return;
    // all of the send screen: its bottom bar, caption and send button (21:10:44: the send arrow still showed)
    final java.util.ArrayList<View> hidden = new java.util.ArrayList<>();
    if (forceEditMode_views != null) hidden.addAll(forceEditMode_views);
    if (bottomWrap != null) hidden.add(bottomWrap);
    if (captionWrapView != null) hidden.add(captionWrapView);
    if (sendButton != null) hidden.add(sendButton);
    final java.util.ArrayList<Integer> was = new java.util.ArrayList<>();
    for (View v : hidden) { was.add(v.getVisibility()); v.setVisibility(View.INVISIBLE); } // not alpha: the section animators set it every frame
    // (user 2026-11-29 «выход из редактора должен быть плавным — как будто окно снизу и не уходило никуда»): the viewer's
    // own bottom (buttons, caption) fades back at once instead of after the wait below
    if (forceEditModeOld_bottomWrap != null) {
      View back = forceEditModeOld_bottomWrap;
      back.animate().cancel();
      back.setAlpha(0f);
      back.setVisibility(View.VISIBLE);
      back.animate().alpha(1f).setDuration((long) (200 / Math.max(.1f, U.getAnimationScale(context())))).start();
      tgx101BottomBack = true;
    }
    UI.post(() -> {
      if (!isDestroyed() && inForceEditMode() && currentSection == SECTION_CAPTION && !tgx101HasEdits()) {
        closeForceEditMode();
      } else if (tgx101BottomBack && inForceEditMode() && forceEditModeOld_bottomWrap != null) {
        forceEditModeOld_bottomWrap.animate().cancel(); // stayed in the editor after all
        forceEditModeOld_bottomWrap.setVisibility(View.GONE);
        tgx101BottomBack = false;
      }
      for (int i = 0; i < hidden.size(); i++) { // back for whoever uses them next
        View v = hidden.get(i);
        if (v.getVisibility() == View.INVISIBLE) v.setVisibility(was.get(i));
      }
    }, 60); // the section changes at once now (tgx101InstantLeave) — nothing to wait for
  }

  private String tgx101EditsSaid () {
    MediaItem item = stack != null ? stack.getCurrent() : null;
    if (item == null) return "no item";
    org.thunderdog.challegram.mediaview.data.FiltersState f = item.getFiltersState();
    org.thunderdog.challegram.mediaview.crop.CropState c = item.getCropState();
    PaintState p = item.getPaintState();
    return "crop " + (c == null ? "none" : c.isEmpty() ? "empty" : "SET (rotate " + c.getRotateBy() + ", degrees " + c.getDegreesAroundCenter() + ", region " + !c.isRegionEmpty() + ")")
      + ", paint " + (p == null ? "none" : p.isEmpty() ? "empty" : "SET") + ", filters " + (f == null ? "none" : f.isEmpty() ? "empty" : "SET");
  }

  private boolean tgx101HasEdits () {
    MediaItem item = stack != null ? stack.getCurrent() : null;
    if (item == null) return false;
    org.thunderdog.challegram.mediaview.data.FiltersState filters = item.getFiltersState();
    return hasAppliedCrop() || hasAppliedPaints() || (filters != null && !filters.isEmpty());
  }

  // etc

  private void selectMediaIfItsNot () {
    if (selectDelegate == null) {
      return;
    }
    if (!checkView.isChecked()) {
      setMediaSelected(checkView.toggleChecked(), false);
    }
  }

  private void setMediaSelected (boolean isSelected, boolean animated) {
    if (selectDelegate == null) {
      return;
    }
    final int index = stack.getCurrentIndex();
    final MediaItem item = stack.getCurrent();
    if (!isSelected) {
      clearFilters(item, index);
    }
    selectDelegate.setMediaItemSelected(index, item, isSelected);
    int selectedCount = selectDelegate.getSelectedMediaCount();

    if (isSelected && selectedCount == 1) {
      if (animated) {
        animateCounterFactor(1f);
      } else {
        forceCounterFactor(1f);
      }
    } else if (selectedCount == 0 && !isSelected) {
      if (animated) {
        animateCounterFactor(0f);
      } else {
        forceCounterFactor(0f);
      }
    } else {
      counterView.setCounter(selectedCount);
    }
  }

  private void openMasks () {
    // TODO
  }

  private void addText () {
    // TODO
  }

  private boolean toggleCheck () {
    if (selectDelegate != null) {
      setMediaSelected(checkView.toggleChecked(), true);
      return true;
    }
    return false;
  }

  private static final int[][] PROPORTION_MODES = {
    {1, 1, R.id.btn_proportion_square, R.drawable.baseline_crop_square_24}, // Square
    {3, 2, R.id.btn_proportion_3_2, R.drawable.baseline_crop_5_4_24}, // 3:2
    {4, 3, R.id.btn_proportion_4_3, R.drawable.baseline_crop_3_2_24}, // 4:3
    // {7, 5, R.id.btn_proportion_16_10, R.drawable.ic_crop_7_5_black_24dp}, // 16:10
    {16, 9, R.id.btn_proportion_16_9, R.drawable.baseline_crop_16_9_24}, // 16:9

    // 5.0f / 3.0f, // 5:3
    // 5.0f / 4.0f, // 5:4
    // 7.0f / 5.0f, // 7:5
  };

  @Override
  public void onClick (View v) {
    if (isUIBlocked) {
      return;
    }

    final int viewId = v.getId();
    if (viewId == R.id.menu_btn_stopwatch) {
      showTTLOptions();
    } else if (viewId == R.id.btn_inlineOpen) {
      backFromPictureInPicture();
    } else if (viewId == R.id.btn_caption_done) {
      onCaptionDone();
    } else if (viewId == R.id.btn_caption_emoji) {
      processEmojiClick();
    } else if (viewId == R.id.btn_inlineClose) {
      closePictureInPicture();
    } else if (viewId == R.id.btn_tgx101PipAudioOnly) {
      tgx101PipAudioOnly();
    } else if (viewId == R.id.btn_tgx101PipMute) {
      tgx101SetPipSilenced(!tgx101PipSilenced);
    } else if (viewId == R.id.btn_inlinePlayPause) {
      stack.getCurrent().performClick(v);
    } else if (viewId == R.id.btn_check) {
      toggleCheck();
    } else if (viewId == R.id.btn_counter) {
      if (selectDelegate != null && (!selectDelegate.isMediaItemSelected(stack.getCurrentIndex(), stack.getCurrent()) || selectDelegate.getSelectedMediaCount() > 1)) {
        setShowOtherMedias(true);
      }
    } else if (viewId == R.id.btn_removePhoto) {
      ImageFile imageFile = ((MediaOtherView) v.getParent()).getImage();
      unselectImage(imageFile);
    } else if (viewId == R.id.btn_back) {
      if (currentSection != SECTION_CAPTION) {
        goBackToCaption(false);
      } else if (inForceEditMode()) {
        closeForceEditMode();
      } else {
        close();
      }
    } else if (viewId == R.id.btn_send) {
      if (currentSection != SECTION_CAPTION) {
        changeSection(SECTION_CAPTION, MODE_OK);
      } else if (inputView != null && !tdlib.isSelfChat(getOutputChatId()) && !tdlib.hasPremium() && inputView.hasOnlyPremiumFeatures()) {
        context().tooltipManager().builder(sendButton).show(tdlib, Strings.buildMarkdown(this, Lang.getString(R.string.MessageContainsPremiumFeatures), null)).hideDelayed();
      } else if (needShowCropSectionInsteadSend()) {
        changeSection(SECTION_CROP, MODE_OK);
      } else {
        send(v, Td.newSendOptions(), false, false);
      }
    } else if (viewId == R.id.btn_crop) {
      if (!Config.MASKS_TEXTS_AVAILABLE || currentSection != SECTION_PAINT) {
        if (Config.MODERN_VIDEO_TRANSCODING_ENABLED || !stack.getCurrent().isVideoOrGif()) {
          openCrop();
        } else {
          rotateBy90Degrees();
        }
      } else {
        openMasks();
      }
    } else if (viewId == R.id.btn_rotate) {
      rotateBy90Degrees();
    } else if (viewId == R.id.btn_mirrorHorizontal) {
      setMirrorHorizontally(!currentCropState.hasFlag(getMirrorHorizontallyFlag()));
    } else if (viewId == R.id.btn_proportion) {
      if (allowDataChanges() && currentSection == SECTION_CROP && !inProfilePhotoEditMode()) {
        IntList ids = new IntList(PROPORTION_MODES.length + 2);
        StringList strings = new StringList(PROPORTION_MODES.length + 2);
        IntList icons = new IntList(PROPORTION_MODES.length + 2);
        IntList colors = new IntList(PROPORTION_MODES.length + 2);

        MediaItem item = stack.getCurrent();

        final int width = item.getWidth();
        final int height = item.getHeight();
        // final boolean flipSides = Utils.isVertical(width, height, currentCropState.getRotateBy());

        float proportion = 0f;

        if (proportionButton.isActive()) {
          proportion = cropAreaView.getFixedProportion();

          icons.append(R.drawable.baseline_crop_free_24);
          ids.append(R.id.btn_proportion_free);
          strings.append(R.string.CropFree);
          colors.append(OptionColor.NORMAL);
        }

        float originalProportion = cropAreaView.getOriginalProportion();
        int[] proportionExists = null;
        for (int[] proportionMode : PROPORTION_MODES) {
          if ((float) proportionMode[0] / (float) proportionMode[1] == originalProportion) {
            proportionExists = proportionMode;
            break;
          }
        }
        if (originalProportion != 0f) {
          icons.append(R.drawable.baseline_crop_original_24);
          ids.append(R.id.btn_proportion_original);
          if (proportionExists != null) {
            if (proportionExists[2] == R.id.btn_proportion_square) {
              strings.append(Lang.getString(R.string.CropOriginal) + " (" + Lang.getString(R.string.CropSquare) + ")");
            } else {
              strings.append(Lang.getString(R.string.CropOriginal) + " (" + proportionExists[0] + ":" + proportionExists[1] + ")");
            }
          } else {
            strings.append(R.string.CropOriginal);
          }
          colors.append(originalProportion == proportion ? OptionColor.BLUE : OptionColor.NORMAL);
        }

        if ((float) width / (float) height != 1f) {
          // TODO ids.append(R.id.btn_proportion_flipSides);
        }

        for (int[] proportionMode : PROPORTION_MODES) {
          int id = proportionMode[2];
          int verb1 = proportionMode[0];
          int verb2 = proportionMode[1];
          int verb3 = proportionMode[3];
          if (proportionExists != null && (float) verb1 / (float) verb2 == originalProportion) {
            continue;
          }
          ids.append(id);
          if (id == R.id.btn_proportion_square) {
            strings.append(R.string.CropSquare);
          } else {
            strings.append(verb1 + ":" + verb2);
          }
          icons.append(verb3);
          colors.append((float) verb1 / (float) verb2 == proportion ? OptionColor.BLUE : OptionColor.NORMAL);
        }

        if (!currentCropState.isEmpty()) {
          colors.append(OptionColor.RED);
          ids.append(R.id.btn_crop_reset);
          strings.append(R.string.Reset);
          icons.append(R.drawable.baseline_cancel_24);
        }

        showOptions(null, ids.get(), strings.get(), colors.get(), icons.get(), (itemView, id) -> {
          if (id == R.id.btn_crop_reset) {
            resetCrop(true);
          } else if (id == R.id.btn_proportion_free) {
            setCropProportion(0, 0, true);
          } else if (id == R.id.btn_proportion_original) {
            int targetWidth = cropAreaView.getTargetWidth();
            int targetHeight = cropAreaView.getTargetHeight();
            setCropProportion(Math.max(targetWidth, targetHeight), Math.min(targetWidth, targetHeight), true);
          } else {
            int[] mode = null;
            for (int[] proportionMode : PROPORTION_MODES) {
              if (proportionMode[2] == id) {
                mode = proportionMode;
                break;
              }
            }
            if (mode != null) {
              setCropProportion(mode[0], mode[1], true);
            }
          }
          return true;
        }, getForcedTheme());
      }
    } else if (viewId == R.id.btn_adjust) {
      if (!Config.MASKS_TEXTS_AVAILABLE || currentSection != SECTION_PAINT) {
        MediaItem item = stack.getCurrent();
        switch (item.getType()) {
          case MediaItem.TYPE_GALLERY_PHOTO: {
            openFilters();
            break;
          }
          case MediaItem.TYPE_GALLERY_VIDEO: {
            openQuality();
            break;
          }
          case MediaItem.TYPE_GALLERY_GIF: {
            // TODO ?
            break;
          }
        }
      } else {
        addText();
      }
    } else if (viewId == R.id.btn_paint) {
      switch (stack.getCurrent().getType()) {
        case MediaItem.TYPE_GALLERY_PHOTO: {
          openPaintCanvas();
          break;
        }
        case MediaItem.TYPE_GALLERY_VIDEO: {
          toggleMute();
          break;
        }
      }
    } else if (viewId == R.id.btn_paintType) {
      // TGx101: every way of drawing is in the tools row now — this button moves / zooms the photo, and back
      if (paintType == PaintMode.FREE_MOVEMENT) {
        PaintMode.brushStyle = org.thunderdog.challegram.mediaview.paint.widget.Tgx101PaintToolsView.styleOf(tgx101PaintTools.getSelected());
        setPaintType(tgx101PaintTools.modeOf(tgx101PaintTools.getSelected()), true);
      } else {
        setPaintType(PaintMode.FREE_MOVEMENT, true);
      }
    } else if (viewId == R.id.paint_undo) {
      undoLastPaintAction();
    }
  }

  private boolean needShowCropSectionInsteadSend () {
    if (!inProfilePhotoEditMode()) {
      return false;
    }

    if (cropAreaView == null) {
      return true;
    }

    final CropState cropState = obtainCropState(true);

    double targetWidth = (cropAreaView.getTargetWidth() * (cropState.getRight() - cropState.getLeft()));
    double targetHeight = (cropAreaView.getTargetHeight() * (cropState.getBottom() - cropState.getTop()));
    double proportion = Math.max(targetWidth, targetHeight) / Math.min(targetWidth, targetHeight);

    return Math.abs(proportion - 1d) > 0.02d;
  }

  // TTL

  private void showTTLOptions () {
    final MediaItem item = stack.getCurrent();
    tdlib.ui().showTTLPicker(context(), item.getSelfDestructType(), !ChatId.isSecret(item.getSourceChatId()), true, true, item.isVideo() ? R.string.MessageLifetimeVideo : R.string.MessageLifetimePhoto, result -> {
      if (stack.getCurrent() == item) {
        TdApi.MessageSelfDestructType selfDestructType;
        String textRepresentation;
        if (result.isOff()) {
          selfDestructType = null;
          textRepresentation = null;
        } else if (result.isImmediate()) {
          selfDestructType = new TdApi.MessageSelfDestructTypeImmediately();
          textRepresentation = TdlibUi.getDuration(0, TimeUnit.SECONDS, false); // FIXME
        } else {
          int newTTL = result.getTtlTime();
          textRepresentation = TdlibUi.getDuration(newTTL, TimeUnit.SECONDS, false);
          selfDestructType = new TdApi.MessageSelfDestructTypeTimer(newTTL);
        }
        item.setSelfDestructType(selfDestructType);
        stopwatchButton.setValue(textRepresentation);
        if (selfDestructType != null) {
          selectMediaIfItsNot();
        }
      }
    });
  }

  // Etc

  public void open () {
    androidx.core.os.TraceCompat.beginSection("tgx101 viewer navDark");
    context.tgx101SetPhotoNavDark(true); // once, before the flight (BaseActivity#tgx101SetPhotoNavDark)
    androidx.core.os.TraceCompat.endSection();
    androidx.core.os.TraceCompat.beginSection("tgx101 viewer views");
    getValue();
    androidx.core.os.TraceCompat.endSection();
    androidx.core.os.TraceCompat.beginSection("tgx101 viewer show");
    popupView.showAnimatedPopupView(contentView, this);
    androidx.core.os.TraceCompat.endSection();
    androidx.core.os.TraceCompat.beginSection("tgx101 viewer orientation");
    tgx101ApplyOrientation();
    androidx.core.os.TraceCompat.endSection();
  }

  // TGx101: the viewer's own screen orientation (player settings) and the manual rotation

  private boolean tgx101OrientationSet;

  /** (user 2026-12-12 «ориентация фото, ориентация видео»): what is shown now is a photo (its own orientation setting) */
  private boolean tgx101CurrentIsPhoto () {
    MediaItem item = stack != null ? stack.getCurrent() : null;
    return item != null && !item.isVideo() && !item.isGif();
  }

  private boolean tgx101RotatedManually;
  private int tgx101AppliedOrientation = Integer.MIN_VALUE;

  private void tgx101ApplyOrientation () {
    if (mode != MODE_MESSAGES && mode != MODE_SIMPLE) return;
    if (tgx101RotatedManually) return; // the rotate button holds until the viewer closes
    boolean photo = tgx101CurrentIsPhoto();
    int setting = photo ? Settings.instance().tgx101PhotoOrientation() : Settings.instance().tgx101PlayerOrientation();
    int orientation;
    switch (setting) {
      case Settings.PLAYER_ORIENTATION_AUTO:
        orientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR; // turns with the phone even with the system rotation locked
        break;
      case Settings.PLAYER_ORIENTATION_PORTRAIT:
        orientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
        break;
      default:
        if (tgx101OrientationSet) {
          context.setOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
          tgx101OrientationSet = false;
        }
        tgx101AppliedOrientation = Integer.MIN_VALUE;
        return;
    }
    if (tgx101OrientationSet && tgx101AppliedOrientation == orientation) return;
    org.thunderdog.challegram.Tgx101Diag.mark("viewer orientation: " + (photo ? "photo" : "video") + " → " + setting);
    context.setOrientation(orientation);
    tgx101AppliedOrientation = orientation;
    tgx101OrientationSet = true;
  }

  /** Variant B: a round button on the right above the capsule; the icon turns counter-clockwise in portrait,
   * clockwise in landscape, then the screen follows; blocked by the lock */
  private void tgx101AddRotateButton () {
    android.widget.ImageView button = new android.widget.ImageView(context);
    button.setImageResource(R.drawable.baseline_screen_rotation_24);
    button.setColorFilter(0xffffffff);
    button.setScaleType(android.widget.ImageView.ScaleType.CENTER);
    android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
    circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
    circle.setColor(0xc0141a20);
    button.setBackground(circle);
    button.setContentDescription(Lang.getString(R.string.Tgx101Rotate));
    androidx.core.view.ViewCompat.setTranslationZ(button, Screen.dp(4f));
    button.setVisibility(View.INVISIBLE);
    button.setOnClickListener(v -> {
      if (tgx101Locked() || !v.isEnabled()) return;
      boolean landscape = context.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
      v.animate().rotation(landscape ? 90f : -90f).setDuration(220).withEndAction(() -> {
        v.setRotation(0f);
        tgx101RotateManually();
      }).start();
    });
    FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(Screen.dp(42f), Screen.dp(42f), Gravity.TOP | Gravity.RIGHT);
    params.rightMargin = Screen.dp(14f);
    contentView.addView(button, params);
    tgx101RotateButton = button;
    videoSliderView.tgx101SetCompanion(button);
  }

  /** The rotate button: portrait ⇄ landscape, whatever the setting, until the viewer closes */
  public void tgx101RotateManually () {
    boolean landscape = context.getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    org.thunderdog.challegram.Tgx101Diag.mark("player: rotate → " + (landscape ? "portrait" : "landscape"));
    context.setOrientation(landscape ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
    tgx101OrientationSet = true;
    tgx101RotatedManually = true;
  }

  private void tgx101ChooseOrientation () {
    int current = Settings.instance().tgx101PlayerOrientation();
    int[] ids = {Settings.PLAYER_ORIENTATION_SYSTEM + 1, Settings.PLAYER_ORIENTATION_AUTO + 1, Settings.PLAYER_ORIENTATION_PORTRAIT + 1};
    int[] names = {R.string.Tgx101OrientationSystem, R.string.Tgx101OrientationAuto, R.string.Tgx101OrientationPortrait};
    String[] titles = new String[ids.length];
    for (int i = 0; i < ids.length; i++) {
      titles[i] = Lang.getString(names[i]) + (ids[i] - 1 == current ? "  ✓" : "");
    }
    showOptions(Lang.getString(R.string.Tgx101OrientationHint), ids, titles, null, null, (itemView, id) -> {
      Settings.instance().setTgx101PlayerOrientation(id - 1);
      org.thunderdog.challegram.Tgx101Diag.mark("player settings: orientation " + (id - 1));
      tgx101ApplyOrientation();
      tgx101RefreshSettings();
      return true;
    }, getForcedTheme());
  }

  public void minimizeOrClose () {
    if (inPictureInPicture) {
      return;
    }
    pauseVideoIfPlaying();
    if (canGoPip()) {
      enterPictureInPicture();
      return;
    }
    close();
  }

  public void close () {
    if (inPictureInPicture) {
      closePictureInPicture();
    } else if (forceAnimationType != -1 || !performOnBackPressed(false, true)) {
      popupView.hideWindow(true);
    }
  }

  public void forceClose () {
    if (forceAnimationType == -1) {
      forceAnimationType = ANIMATION_TYPE_FADE;
    }
    if (inPictureInPicture) {
      closePictureInPicture();
    } else {
      popupView.hideWindow(true);
    }
  }

  private static final int ANIMATOR_PRIVACY = 14;

  public void closeByDelete () {
    FactorAnimator animator = new FactorAnimator(ANIMATOR_PRIVACY, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
    animator.animateTo(1f);
    forceAnimationType = ANIMATION_TYPE_SECRET_CLOSE;
    popupView.hideWindow(true);
  }

  private boolean isMediaSent;

  public boolean isMediaSent () {
    return isMediaSent;
  }

  private @Nullable org.thunderdog.challegram.ui.Tgx101PaidPost tgx101PaidPost;

  /** TGx101: whether this send carries at least one photo (the «HD quality» tick only changes photos) */
  private boolean tgx101SendsPhoto () {
    ArrayList<ImageFile> files = selectDelegate != null ? selectDelegate.getSelectedMediaItems(false) : null;
    if (files == null || files.isEmpty()) {
      MediaItem current = stack.getCurrent();
      ImageFile file = current != null ? current.getSourceGalleryFile() : null;
      return !(file instanceof ImageGalleryFile) || !((ImageGalleryFile) file).isVideo();
    }
    for (ImageFile file : files) {
      if (!(file instanceof ImageGalleryFile) || !((ImageGalleryFile) file).isVideo()) return true;
    }
    return false;
  }

  private boolean canDisableMarkdown () {
    if (selectDelegate == null)
      return false;
    ArrayList<ImageFile> imageFiles = selectDelegate.getSelectedMediaItems(false);
    if (imageFiles != null) {
      for (ImageFile file : imageFiles) {
        if (file instanceof ImageGalleryFile && ((ImageGalleryFile) file).canDisableMarkdown())
          return true;
      }
      return false;
    }
    ImageGalleryFile file = stack.getCurrent().getSourceGalleryFile();
    if (file.canDisableMarkdown())
      return true;
    return selectDelegate.canDisableMarkdown();
  }

  private static final int SEND_MODE_NONE = 0;
  private static final int SEND_MODE_FILES = 1;
  private static final int SEND_MODE_VIDEOS = 2;

  private int canSendAsFile () {
    if (selectDelegate == null)
      return SEND_MODE_NONE;
    ArrayList<ImageFile> imageFiles = selectDelegate.getSelectedMediaItems(false);
    if (imageFiles != null) {
      for (ImageFile file : imageFiles) {
        if (!(file instanceof ImageGalleryFile) || !((ImageGalleryFile) file).canSendAsFile())
          return SEND_MODE_NONE;
      }
      if (!imageFiles.isEmpty()) {
        for (ImageFile file : imageFiles) {
          if (!(file instanceof ImageGalleryFile && ((ImageGalleryFile) file).isVideo()))
            return SEND_MODE_FILES;
        }
        return SEND_MODE_VIDEOS;
      }
    } else {
      ImageGalleryFile file = stack.getCurrent().getSourceGalleryFile();
      if (file.canSendAsFile()) {
        return file.isVideo() ? SEND_MODE_VIDEOS : SEND_MODE_FILES;
      }
    }
    return SEND_MODE_NONE;
  }

  public void send (View view, TdApi.MessageSendOptions initialSendOptions, boolean disableMarkdown, boolean asFiles) {
    try {
      tgx101Send(view, initialSendOptions, disableMarkdown, asFiles);
    } finally {
      org.thunderdog.challegram.filegen.PhotoGenerationInfo.tgx101HdOverride = null; // the choice is for this send only
    }
  }

  private void tgx101Send (View view, TdApi.MessageSendOptions initialSendOptions, boolean disableMarkdown, boolean asFiles) {
    if (sendDelegate == null) {
      return;
    }

    if (initialSendOptions.schedulingState == null && showSlowModeRestriction(sendButton)) {
      return;
    }

    if (initialSendOptions.schedulingState == null && getArgumentsStrict().areOnlyScheduled) {
      tdlib.ui().showScheduleOptions(this, getOutputChatId(), false, (modifiedSendOptions, disableMarkdown1) -> {
        send(view, modifiedSendOptions, disableMarkdown, asFiles);
      }, initialSendOptions, getForcedTheme());
      return;
    }

    ArrayList<ImageFile> imageFiles = selectDelegate != null ? selectDelegate.getSelectedMediaItems(true) : null;

    if (imageFiles == null) {
      imageFiles = new ArrayList<>();
      imageFiles.add(stack.getCurrent().getSourceGalleryFile());
    } else if (imageFiles.isEmpty()) {
      imageFiles.add(stack.getCurrent().getSourceGalleryFile());
    }

    if (tgx101PaidPost != null && !tgx101PaidPost.putOn(imageFiles)) return;
    if (sendDelegate.sendSelectedItems(view, imageFiles, initialSendOptions, disableMarkdown, asFiles, sendDelegate.showCaptionAboveMedia(), sendDelegate.isHideMediaEnabled())) {
      forceAnimationType = ANIMATION_TYPE_FADE;
      isMediaSent = true;
      setUIBlocked(true);
      popupView.hideWindow(true);
    }
  }

  private boolean isProfileStack () {
    return mode == MODE_PROFILE || mode == MODE_CHAT_PROFILE;
  }

  // Opening and collecting photos

  public static void openFromMedia (ViewController<?> context, MediaItem item, @Nullable TdApi.SearchMessagesFilter filter, boolean forceOpenIn) {
    MediaStack stack = null;

    if (context.isStackLocked()) {
      return;
    }
    if (filter == null && item.isGifType()) {
      filter = new TdApi.SearchMessagesFilterAnimation();
    }
    if (context instanceof MediaCollectorDelegate) {
      stack = ((MediaCollectorDelegate) context).collectMedias(item.getSourceMessageId(), false, filter);
      if (stack != null && org.thunderdog.challegram.data.Tgx101RichMessage.isRichMessage(item.getMessage())) stack.tgx101SetCurrent(item);
    }

    if (stack == null) {
      stack = new MediaStack(context.context(), context.tdlib());
      stack.set(MediaItem.copyOf(item));
    }

    Args args = new Args(context, MODE_MESSAGES, stack);
    args.reverseMode = stack.getReverseModeHint(true);
    args.forceThumbs = stack.getForceThumbsHint(true);
    args.forceOpenIn = forceOpenIn || (filter != null && Td.isDocumentFilter(filter));
    args.filter = filter;
    if (context instanceof MediaCollectorDelegate) {
      ((MediaCollectorDelegate) context).modifyMediaArguments(item, args);
    }

    openWithArgs(context, args);
  }

  private static MediaViewController openWithArgs (ViewController<?> context, Args args) {
    // TGx101 (perfetto 2026-12-03 23:36: a tap on a photo held the main thread 17–35 ms before the viewer's first frame):
    // the steps, as trace sections (perfetto with -a com.plumagram.app)
    androidx.core.os.TraceCompat.beginSection("tgx101 viewer new");
    MediaViewController controller = new MediaViewController(context.context(), context.tdlib());
    androidx.core.os.TraceCompat.endSection();
    androidx.core.os.TraceCompat.beginSection("tgx101 viewer args");
    controller.setArguments(args);
    androidx.core.os.TraceCompat.endSection();
    androidx.core.os.TraceCompat.beginSection("tgx101 viewer open");
    try {
      controller.open();
    } finally {
      androidx.core.os.TraceCompat.endSection();
    }
    return controller;
  }

  public static void openFromProfile (ViewController<?> context, TdApi.User user, MediaCollectorDelegate delegate) {
    openFromProfile(context, user, delegate, null);
  }

  /** TGx101 (user 2026-12-14 «листаешь фото в профиле, нажимаешь — открывается первое»): opens on {@code startPhoto},
   * the one swiped to in the header; the first chunk loaded then goes around it (see addItems) */
  public static void openFromProfile (ViewController<?> context, TdApi.User user, MediaCollectorDelegate delegate, @Nullable TdApi.ChatPhoto startPhoto) {
    if (context.isStackLocked()) {
      return;
    }

    if (user.profilePhoto == null) {
      return;
    }

    MediaStack stack;

    stack = new MediaStack(context.context(), context.tdlib());
    if (startPhoto != null) {
      stack.set(new MediaItem(context.context(), context.tdlib(), user.id, 0, startPhoto));
    } else {
      stack.set(new MediaItem(context.context(), context.tdlib(), user.id, user.profilePhoto));
    }

    Args args = new Args(context, MODE_PROFILE, stack);
    if (delegate != null) {
      delegate.modifyMediaArguments(user, args);
    }

    openWithArgs(context, args);
  }

  public static void openFromChat (ViewController<?> context, TdApi.Chat chat, MediaCollectorDelegate delegate) {
    if (ChatId.isUserChat(chat.id)) {
      openFromProfile(context, context.tdlib().chatUser(chat.id), delegate);
      return;
    }

    if (context.isStackLocked()) {
      return;
    }

    MediaItem item;
    TdApi.ChatPhoto chatPhotoFull = context.tdlib().chatPhoto(chat.id);
    if (chatPhotoFull != null) {
      item = new MediaItem(context.context(), context.tdlib(), chat.id, 0, chatPhotoFull);
    } else {
      TdApi.ChatPhotoInfo chatPhotoInfo = chat.photo;
      if (chatPhotoInfo != null) {
        item = new MediaItem(context.context(), context.tdlib(), chat.id, chatPhotoInfo);
      } else {
        return;
      }
    }

    MediaStack stack = new MediaStack(context.context(), context.tdlib());
    stack.set(item);

    Args args = new Args(context, MODE_CHAT_PROFILE, stack);
    if (delegate != null) {
      delegate.modifyMediaArguments(chat, args);
    }

    openWithArgs(context, args);
  }

  public static void openWithStack (ViewController<?> context, MediaStack stack, String caption, MediaCollectorDelegate delegate, boolean forceThumbs) {
    if (context.isStackLocked()) {
      return;
    }

    Args args = new Args(context, MODE_SIMPLE, stack);
    args.caption = caption;
    args.forceThumbs = forceThumbs;
    if (delegate != null) {
      delegate.modifyMediaArguments(stack, args);
    }

    openWithArgs(context, args);
  }

  public static void openFromMessage (TGMessage message, MediaItem item) {
    ViewController<?> context = message.controller();
    if (context.isStackLocked()) {
      return;
    }

    item.setSourceMessage(message);

    MediaStack stack;

    stack = new MediaStack(context.context(), context.tdlib());
    stack.set(item);

    Args args = new Args(context, MODE_CHAT_PROFILE, stack);
    args.reverseMode = true;
    if (context instanceof MediaCollectorDelegate) {
      ((MediaCollectorDelegate) context).modifyMediaArguments(message, args);
    }
    args.noLoadMore = message.isEventLog() || message.isSponsoredMessage();
    args.areOnlyScheduled = message.isScheduled();

    openWithArgs(context, args);
  }

  public static void openFromMessage (TGMessageText msg) {
    ViewController<?> context = msg.controller();
    if (context.isStackLocked()) {
      return;
    }

    TGWebPage parsedWebPage = msg.getParsedLinkPreview();
    if (parsedWebPage == null) {
      return;
    }
    TdApi.LinkPreview linkPreview = parsedWebPage.getLinkPreview();
    MediaStack stack;

    stack = new MediaStack(context.context(), context.tdlib());

    List<MediaItem> items = parsedWebPage.getInstantItems();
    if (items != null) {
      List<TdApi.File> files = new ArrayList<>();
      for (MediaItem item : items) {
        files.add(item.getTargetFile());
      }
      msg.tdlib().files().syncFiles(files, 500L);
      stack.set(parsedWebPage.getInstantPosition(), items);
    } else {
      MediaItem item = MediaItem.valueOf(context.context(), context.tdlib(), msg.getMessage());
      if (item == null) {
        return;
      }
      stack.set(item);
    }

    Args args = new Args(context, MODE_MESSAGES, stack);
    args.noLoadMore = true;
    args.copyLink = linkPreview.url;
    args.forceThumbs = true;
    args.areOnlyScheduled = msg.isScheduled();
    if (context instanceof MediaCollectorDelegate) {
      ((MediaCollectorDelegate) context).modifyMediaArguments(msg, args);
    }
    args.setTopicId(msg.messagesController().getMessageTopicId());

    openWithArgs(context, args);
  }

  public static MediaViewController openSecret (TGMessageMedia photo) {
    ViewController<?> context = photo.controller();
    MediaItem item = MediaItem.valueOf(context.context(), context.tdlib(), photo.getMessage());
    if (item == null) {
      return null;
    }
    MediaStack stack = new MediaStack(context.context(), context.tdlib());
    stack.set(item);
    item.setSecretPhoto(photo);
    Args args = new Args(context, MODE_SECRET, stack);
    return openWithArgs(context, args);
  }

  public static void openFromMessage (TGMessageMedia messageContainer, long messageId) {
    ViewController<?> context = messageContainer.controller();
    TdApi.Message msg = messageContainer.getMessage(messageId);
    MediaItem item = MediaItem.valueOf(messageContainer, messageId);
    if (item == null) {
      return;
    }
    // (user 2026-10-30 → 2026-12-11 «первое открытие видео должно открывать его сначала… как в эталоне», «везде одинаковый
    // принцип»): the common opening rules of a video shown by itself in a list (Tgx101InlineVideo)
    if (msg != null && msg.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR && item.isVideo()) {
      // (user video 2026-12-14 10:44, journal: «the preview played to 14833 ms — the viewer starts at 14270 ms», no frame
      // handed): the bubble had let the viewer's frame go and played its own video, so the viewer opened on the post's cover
      // (another picture) for 0.4 s. The frame the bubble plays now goes along instead
      android.graphics.Bitmap held = messageContainer.tgx101HeldFrame(messageId);
      boolean playing = false;
      if (held == null) {
        held = messageContainer.tgx101PlayingFrame(messageId);
        playing = held != null;
      }
      Tgx101InlineVideo.prepareOpen("chat", item, ((TdApi.MessageVideo) msg.content).video.video.id, held, playing);
    }

    boolean allowLoadMore = !messageContainer.isSponsoredMessage() && !item.isSecret() && !item.isViewOnce();
    TdApi.SearchMessagesFilter filter = null;
    if (allowLoadMore) {
      //noinspection SwitchIntDef
      switch (msg.content.getConstructor()) {
        case TdApi.MessagePhoto.CONSTRUCTOR: {
          filter = new TdApi.SearchMessagesFilterPhotoAndVideo();
          break;
        }
        case TdApi.MessageChatChangePhoto.CONSTRUCTOR: {
          filter = new TdApi.SearchMessagesFilterChatPhoto();
          break;
        }
        case TdApi.MessageVideo.CONSTRUCTOR: {
          if (Build.VERSION.SDK_INT < Build.VERSION_CODES.ICE_CREAM_SANDWICH) {
            TdApi.Video video = ((TdApi.MessageVideo) msg.content).video;
            UI.openFile(messageContainer.controller(), null, new File(video.video.local.path), "video/mp4", TD.getViewCount(msg.interactionInfo));
          }
          filter = new TdApi.SearchMessagesFilterPhotoAndVideo();
          break;
        }
        case TdApi.MessageAnimation.CONSTRUCTOR: {
          filter = new TdApi.SearchMessagesFilterAnimation();
          break;
        }
        case TdApi.MessageText.CONSTRUCTOR: {
          filter = new TdApi.SearchMessagesFilterUrl();
          break;
        }
        case TdApi.MessageDocument.CONSTRUCTOR: {
          filter = new TdApi.SearchMessagesFilterDocument();
          break;
        }
      }
    }

    MediaStack stack = null;

    if (context.isStackLocked()) {
      return;
    }
    if (allowLoadMore && context instanceof MediaCollectorDelegate) {
      androidx.core.os.TraceCompat.beginSection("tgx101 viewer collect");
      stack = ((MediaCollectorDelegate) context).collectMedias(msg.id, messageContainer.isSponsoredMessage(), filter);
      androidx.core.os.TraceCompat.endSection();
    }

    if (stack == null) {
      stack = new MediaStack(context.context(), context.tdlib());
      stack.set(item);
    }

    Args args = new Args(context, MODE_MESSAGES, stack);
    args.noLoadMore = !allowLoadMore || messageContainer.isEventLog() || messageContainer.isSponsoredMessage();
    if (context instanceof MediaCollectorDelegate) {
      ((MediaCollectorDelegate) context).modifyMediaArguments(msg, args);
    }
    args.setFilter(filter);
    args.setTopicId(messageContainer.messagesController().getMessageTopicId());
    args.areOnlyScheduled = TD.isScheduled(msg);

    if (messageContainer.isSponsoredMessage()) {
      args.setCustomSubtitle(messageContainer.getSponsoredMessage().title);
    }

    openWithArgs(context, args);
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    updateTitleMargins();
    if (captionView instanceof RtlCheckListener) {
      ((RtlCheckListener) captionView).checkRtl();
    }
    if (thumbsLayoutManager != null)
      thumbsLayoutManager.setReverseLayout(Lang.rtl());
    if (thumbsRecyclerView != null) {
      thumbsRecyclerView.invalidateItemDecorations();
      ensureThumbsPosition(false, false);
    }
  }

  private void openSetSenderPopup (TdApi.Chat chat) {
    if (chat == null) return;

    tdlib().send(new TdApi.GetChatAvailableMessageSenders(chat.id), (result, error) -> {
      UI.post(() -> {
        if (result != null) {
          final SetSenderController c = new SetSenderController(context, tdlib());
          c.setArguments(new SetSenderController.Args(chat, result.senders, chat.messageSenderId));
          c.setShowOverEverything(true);
          c.setDelegate((s) -> setNewMessageSender(chat, s));
          c.show();
        }
      });
    });
  }

  private void setNewMessageSender (TdApi.Chat chat, TdApi.ChatMessageSender sender) {
    tdlib().send(new TdApi.SetChatMessageSender(chat.id, sender.sender), tdlib.typedOkHandler());
  }

  private void setEmojiShown (boolean emojiShown) {
    if (this.emojiShown != emojiShown) {
      this.emojiShown = emojiShown;
      setTextFormattingLayoutVisible(textInputHasSelection);
      if (inputView != null) {
        inputView.setActionModeVisibility(!textInputHasSelection || !emojiShown);
      }
      if (inlineResultsView != null) {
        inlineResultsView.updatePosition(false);
      }
      updateBottomWrapMargin();
      if (bottomSpace != null) {
        bottomSpace.setVisibility(bottomInnerMargin > 0 && !emojiShown ? View.VISIBLE : View.GONE);
      }
    }
  }

  /**/

  private boolean textInputHasSelection;
  private boolean textFormattingVisible;

  @Override
  public void onInputSelectionChanged (InputView v, int start, int end) {
    if (textFormattingLayout != null) {
      textFormattingLayout.onInputViewSelectionChanged(start, end);
    }
  }

  @Override
  public void onInputSelectionExistChanged (InputView v, boolean hasSelection) {
    // TGx101 (user 2026-10-06, photo 09:09): the caption keeps the stock formatting panel in place of the emoji button
    textInputHasSelection = hasSelection;
    if (!emojiShown) {
      captionEmojiButton.setImageResource(getTargetIcon());
    }
  }

  private void setTextFormattingLayoutVisible (boolean visible) {
    textFormattingVisible = keyboardFrameLayout != null && keyboardFrameLayout.contentView.setTextFormattingLayoutVisible(visible);
  }

  private void closeTextFormattingKeyboard () {
    if (textFormattingVisible && emojiShown) {
      closeEmojiKeyboard();
    }
  }

  public @DrawableRes int getTargetIcon () {
    return (textInputHasSelection || (textFormattingVisible && emojiShown)) ? R.drawable.baseline_format_text_24 : R.drawable.deproko_baseline_insert_emoticon_26;
  }

  public boolean showSlowModeRestriction (View v) {
    if (selectDelegate == null) {
      return false;
    }

    CharSequence restriction = tdlib().getSlowModeRestrictionText(selectDelegate.getOutputChatId());
    if (restriction != null) {
      context().tooltipManager().builder(v).show(tdlib, restriction).hideDelayed();
      return true;
    }

    return false;
  }

  private Args forceEditModeOld_arguments;
  private FrameLayoutFix forceEditModeOld_bottomWrap;
  private View forceEditModeOld_captionView;
  private ViewGroup forceEditModeOld_captionWrapView;
  private List<View> forceEditMode_views;

  private boolean inForceEditMode () {
    return forceEditModeOld_arguments != null;
  }

  private int forceEditRequestId, closedForceEditRequestId;

  private boolean canOpenForceEditMode (MediaItem requestedItem, int requestId) {
    return !inForceEditMode() && !isDestroyed() && !popupView.isWindowHidden() &&
      requestId > closedForceEditRequestId && stack.getCurrent() == requestedItem;
  }

  private void openForceEditMode () {
    final MediaItem requestedItem = stack.getCurrent();
    final int requestId = ++forceEditRequestId;
    MediaItem current = requestedItem;
    ImageFile imageFile = current.getTargetImage();
    String path = imageFile != null ? imageFile.getFilePath() : null;
    if (path == null || path.isEmpty()) {
      tgx101EditNotReady(current);
      return;
    }
    U.toGalleryFile(new File(path), false, imageGalleryFile -> {
      if (imageGalleryFile == null) {
        // TGx101 (user 2026-10-19 «подвисание»): the full photo isn't on the phone yet — the brush did nothing at all
        tgx101EditNotReady(current);
        return;
      }
      if (!canOpenForceEditMode(requestedItem, requestId)) {
        ImageStrictCache.instance().forget(imageGalleryFile);
        return;
      }

      final MediaItem mediaItem = new MediaItem(context, tdlib, imageGalleryFile);
      final MediaStack mediaStack = new MediaStack(context, tdlib);
      mediaStack.set(mediaItem);

      openForceEditModeImpl(mediaStack);
    });
  }

  /** the photo is still loading: say so and fetch it, the brush works once it's here */
  private void tgx101EditNotReady (MediaItem item) {
    UI.showToast(R.string.Tgx101EditWaitDownload, android.widget.Toast.LENGTH_SHORT);
    try {
      TdApi.File file = item != null ? item.getTargetFile() : null;
      if (file != null) tdlib.files().downloadFile(file);
    } catch (Throwable ignored) { }
  }

  private void stopFullScreenTemporarily (boolean stop) {
    if (useEdgeToEdge()) {
      return;
    }
    if (stop) {
      popupView.setIgnoreBottom(false);
      popupView.setIgnoreAllInsets(false);
      // setLowProfile(false);
      setFullScreen(false);
    } else {
      boolean b = canRunFullscreen();
      popupView.setIgnoreBottom(b);
      popupView.setIgnoreAllInsets(b);
      // setLowProfile(true);
      setFullScreen(true);
    }
  }

  private void openForceEditModeImpl (MediaStack mediaStack) {
    forceEditModeOld_arguments = getArgumentsStrict();
    forceEditModeOld_bottomWrap = bottomWrap;
    forceEditModeOld_captionView = captionView;
    forceEditModeOld_captionWrapView = captionWrapView;

    stopFullScreenTemporarily(true);

    final long chatId = context.navigation().getCurrentStackItem().getChatId();
    final boolean hasRestriction = tdlib.hasRestriction(chatId, RightId.SEND_PHOTOS);

    replaceArguments(MediaViewController.Args.fromGallery(this, null,
      new MediaSelectDelegate() {
        @Override
        public boolean isMediaItemSelected (int index, MediaItem item) {
          return false;
        }

        @Override
        public void setMediaItemSelected (int index, MediaItem item, boolean isSelected) {

        }

        @Override
        public int getSelectedMediaCount () {
          return 0;
        }

        @Override
        public long getOutputChatId () {
          MessagesController m = findOutputController();
          return m != null ? m.getOutputChatId() : 0;
        }

        @Override
        public boolean canDisableMarkdown () {
          return false;
        }

        @Override
        public ArrayList<ImageFile> getSelectedMediaItems (boolean copy) {
          return null;
        }
      },
      new MediaSpoilerSendDelegate() {
        @Override
        public boolean sendSelectedItems (View view, ArrayList<ImageFile> images, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
          ImageGalleryFile galleryFile = (ImageGalleryFile) images.get(0);
          return onSendMedia(galleryFile, options, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
        }

        @Override
        public void onHideMediaStateChanged (boolean hideMedia) {
          super.onHideMediaStateChanged(hideMedia);
          mediaStack.getCurrent().setHasSpoiler(hideMedia);
        }

        private boolean onSendMedia (ImageGalleryFile file, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
          MessagesController m = findOutputController();
          if (m != null) {
            final MediaItem oldItem = forceEditModeOld_arguments != null && forceEditModeOld_arguments.stack != null ?
              forceEditModeOld_arguments.stack.getCurrent() : null;
            final boolean canShare = oldItem != null && oldItem.canBeSaved() && oldItem.canBeShared();

            if (hasRestriction) {
              if (canShare) {
                openShareControllerForItem(new MediaItem(context, tdlib, file));
              } else {
                m.showRestriction(sendButton, Lang.getString(tdlib.isChannel(chatId) ?
                  R.string.RestrictSavingChannelInfo: R.string.RestrictSavingGroupInfo));
              }
              return false;
            }

            final @RightId int rightId;
            if (file.isVideo()) {
              rightId = RightId.SEND_VIDEOS;
            } else {
              rightId = asFiles ? RightId.SEND_DOCS : RightId.SEND_PHOTOS;
            }
            if (m.showSlowModeRestriction(sendButton, options)) {
              return false;
            }

            context.forceCloseCamera();
            CharSequence restriction = tdlib.getDefaultRestrictionText(m.getChat(), rightId);
            if (restriction != null) {
              if (canShare) {
                openShareControllerForItem(new MediaItem(context, tdlib, file));
                UI.showToast(restriction, Toast.LENGTH_LONG);
              } else {
                m.showRestriction(sendButton, restriction);
              }
              return false;
            }
            return m.sendPhotosAndVideosCompressed(new ImageGalleryFile[] {file}, false, options, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
          }
          return false;
        }
      }, mediaStack, false
    ).setReceiverChatId(chatId).setSendButtonIcon(hasRestriction ? R.drawable.baseline_forward_24 : 0));

    if (thumbsRecyclerView != null) {
      thumbsRecyclerView.setVisibility(View.GONE);
    }
    bottomWrap.setVisibility(View.GONE);

    updateMediaView();
    forceEditMode_views = createViewGalleryMode(context, true);

    stack.notifyMediaChanged(true);
    setForceEditModeVisibility(true);

    final View captionWrapViewFinal = captionWrapView;

    fillIcons(SECTION_PAINT, false);
    captionWrapViewFinal.setVisibility(View.INVISIBLE);
    UI.post(() -> captionWrapViewFinal.setVisibility(View.VISIBLE), 300);
    changeSectionImpl(SECTION_PAINT, false);
  }

  private void closeForceEditMode () {
    closedForceEditRequestId = forceEditRequestId;
    if (sectionChangeAnimator != null && sectionChangeAnimator.isAnimating()) {
      sectionChangeAnimator.forceFactor(1f);
    }
    for (View v : forceEditMode_views) {
      contentView.removeView(v);
    }
    if (captionView instanceof Destroyable) {
      ((Destroyable) captionView).performDestroy();
    }
    if (sendButton != null) {
      sendButton.destroySlowModeCounterController();
    }

    replaceArguments(forceEditModeOld_arguments);
    captionView = forceEditModeOld_captionView;
    captionWrapView = forceEditModeOld_captionWrapView;
    bottomWrap = forceEditModeOld_bottomWrap;
    if (!tgx101BottomBack) bottomWrap.setAlpha(0f); // fades in with the header (ANIMATOR_EDIT_MODE_VISIBILITY)
    bottomWrap.setVisibility(View.VISIBLE);

    if (thumbsRecyclerView != null) {
      thumbsRecyclerView.setVisibility(View.VISIBLE);
    }

    updateMediaView();

    stack.notifyMediaChanged(true);
    setForceEditModeVisibility(false);

    forceEditModeOld_captionView = null;
    forceEditModeOld_captionWrapView = null;
    forceEditModeOld_bottomWrap = null;
    forceEditModeOld_arguments = null;
    forceEditMode_views = null;

    stopFullScreenTemporarily(false);
  }

  private void replaceArguments (Args args) {
    stack.setCallback(null);
    setArguments(args);
    mediaView.initWithStack(stack);
    stack.setCallback(this);
  }

  /* * */

  private static final int ANIMATOR_EDIT_MODE_VISIBILITY = 242;
  private BoolAnimator animatorEditModeVisibility;

  private void setForceEditModeVisibility (boolean visible) {
    if (animatorEditModeVisibility == null) {
      animatorEditModeVisibility = new BoolAnimator(ANIMATOR_EDIT_MODE_VISIBILITY, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180L, !visible);
    }
    animatorEditModeVisibility.setValue(visible, true);
  }

  private float getForceEditModeVisibility () {
    return animatorEditModeVisibility != null ? animatorEditModeVisibility.getFloatValue() : 0;
  }

  /* * */

  private void updateMediaView () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && !Config.DISABLE_VIEWER_ELEVATION) {
      if (mode == MODE_MESSAGES || mode == MODE_SIMPLE) {
        mediaView.setElevation(Screen.dp(2f));
        mediaView.setOutlineProvider(new android.view.ViewOutlineProvider() {
          private final int[] size = new int[2];

          @Override
          @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
          public void getOutline (View view, android.graphics.Outline outline) {
            if (getPipSize(size)) {
              // size[0] /= view.getScaleX();
              // size[1] /= view.getScaleY();

              int width = view.getMeasuredWidth();
              int height = view.getMeasuredHeight();

              int left = width / 2 - size[0] / 2;
              int right = width / 2 + size[0] / 2;
              int top = height / 2 - size[1] / 2;
              int bottom = height / 2 + size[1] / 2;
              // (user 2026-11-27 22:15): round corners as the window — the radius in the view's own (unscaled) units
              float r = Screen.dp(TGX101_PIP_RADIUS) * pipFactor / Math.max(.01f, view.getScaleX());
              outline.setRoundRect(left, top, right, bottom, r);
            } else {
              outline.setEmpty();
            }
          }
        });
      } else {
        mediaView.setElevation(0);
        mediaView.setOutlineProvider(null);
      }
    }

    mediaView.setDisableDoubleTapZoom(mode == MODE_GALLERY);
  }

  private List<View> createViewGalleryMode (Context context, boolean hideCheckViews) {
    final boolean inProfilePhotoEditMode = inProfilePhotoEditMode();
    final ArrayList<View> attachedViews = new ArrayList<>(7);
    final Args args = getArgumentsStrict();

    TdApi.Chat chat = args.receiverChatId != 0 ? tdlib.chat(args.receiverChatId) : null;

    mediaView.setOffsets(0, 0, 0, 0, 0); // Screen.dp(56f)
    editWrap = new FrameLayoutFix(context);
    // TGx101 (user 11.10 21:47): the tool bar was see-through over a see-through photo or the keyboard and its icons
    // got lost — a dense dark bar with a hairline on top
    editWrap.setBackground(new android.graphics.drawable.Drawable() {
      @Override
      public void draw (@NonNull Canvas c) {
        android.graphics.Rect b = getBounds();
        c.drawRect(b, Paints.fillingPaint(0xf0121619));
        c.drawRect(b.left, b.top, b.right, b.top + Math.max(1, Screen.dp(.5f)), Paints.fillingPaint(0x26ffffff));
      }

      @Override
      public void setAlpha (int alpha) { }

      @Override
      public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

      @Override
      public int getOpacity () {
        return android.graphics.PixelFormat.TRANSLUCENT;
      }
    });
    editWrap.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f), Gravity.BOTTOM));
    Views.setBottomMargin(editWrap, controlsMargin);

    backButton = new EditButton(context);
    backButton.setId(R.id.btn_back);
    backButton.setIcon(R.drawable.baseline_arrow_back_24, false, false);
    backButton.setOnClickListener(this);
    backButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
    editWrap.addView(backButton);

    sendButton = new EditButton(context);
    sendButton.setId(R.id.btn_send);
    setDefaultSendButtonIcon(false);
    sendButton.setOnClickListener(this);
    sendButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
    sendButton.setBackgroundResource(R.drawable.bg_btn_header_light);
    if (selectDelegate != null) {
      sendButton.getSlowModeCounterController(tdlib).setCurrentChat(selectDelegate.getOutputChatId());
    }
    editWrap.addView(sendButton);

    if (chat != null && !hasFlag(Args.FLAG_DISALLOW_SEND_BUTTON_HAPTIC_MENU)) {
      tdlib.ui().createSimpleHapticMenu(this, chat.id, () -> currentActiveButton == 0, this::canDisableMarkdown, () -> true, hapticItems -> {
        if (sendDelegate != null && sendDelegate.allowHideMedia()) {
          hapticItems.add(0,
            new HapticMenuHelper.MenuItem(R.id.btn_spoiler, Lang.getString(R.string.HideMedia), R.drawable.deproko_baseline_whatshot_24)
              .setIsCheckbox(true, sendDelegate.isHideMediaEnabled())
              .setOnClickListener(new HapticMenuHelper.OnItemClickListener() {
                private TooltipOverlayView.TooltipInfo hotTooltipInfo;

                @Override
                public boolean onHapticMenuItemClick (View view, View parentView, HapticMenuHelper.MenuItem item) {
                  if (view.getId() == R.id.btn_spoiler) {
                    if (item.isCheckboxSelected) {
                      hotTooltipInfo = context().tooltipManager().builder(view)
                        .icon(R.drawable.baseline_whatshot_24)
                        .color(context().tooltipManager().overrideColorProvider(getForcedTheme()))
                        .locate((targetView, outRect) -> {
                          int centerX = outRect.left + Screen.dp(29f);
                          int centerY = outRect.centerY();
                          int radius = Screen.dp(11f);
                          outRect.left = centerX - radius;
                          outRect.right = centerX + radius;
                          outRect.top = centerY - radius;
                          outRect.bottom = centerY + radius;
                        })
                        .show(tdlib, R.string.MediaSpoilerHint)
                        .hideDelayed();
                    } else {
                      if (hotTooltipInfo != null) {
                        hotTooltipInfo.hideNow();
                        hotTooltipInfo = null;
                      }
                    }
                    sendDelegate.onHideMediaStateChanged(item.isCheckboxSelected);
                    return true;
                  }
                  return false;
                }
              })
          );
        }
        if (sendDelegate != null && !inForceEditMode() && tgx101PaidPost != null && tgx101PaidPost.allowed()) {
          hapticItems.add(0, new HapticMenuHelper.MenuItem(R.id.btn_tgx101PaidPost, Lang.getString(R.string.Tgx101PaidPostMake), R.drawable.baseline_star_24)
            .setOnClickListener((view, parentView, item) -> {
              if (view.getId() == R.id.btn_tgx101PaidPost) tgx101PaidPost.choose();
              return true;
            }));
        }
        if (sendDelegate != null && !inForceEditMode() && tgx101SendsPhoto()) {
          // TGx101 (user 2026-10-04): photo quality for this send, right on the preview — only when a photo goes
          // (user 2026-11-13 «зачем выбор качества HD при отправке видео?»: it changes nothing for a video)
          Boolean hdOverride = org.thunderdog.challegram.filegen.PhotoGenerationInfo.tgx101HdOverride;
          hapticItems.add(0,
            new HapticMenuHelper.MenuItem(R.id.btn_tgx101SendHd, Lang.getString(R.string.Tgx101SendHd), R.drawable.baseline_image_24)
              .setIsCheckbox(true, hdOverride != null ? hdOverride : org.thunderdog.challegram.filegen.PhotoGenerationInfo.tgx101HdDefault())
              .setOnClickListener((view, parentView, item) -> {
                if (view.getId() == R.id.btn_tgx101SendHd) {
                  org.thunderdog.challegram.filegen.PhotoGenerationInfo.tgx101HdOverride = item.isCheckboxSelected;
                  org.thunderdog.challegram.Tgx101Diag.mark("send media: HD " + item.isCheckboxSelected);
                  return true;
                }
                return false;
              })
          );
          // TGx101 (user 2026-10-04): caption above or below the media, as in the official clients
          hapticItems.add(0,
            new HapticMenuHelper.MenuItem(R.id.btn_tgx101CaptionAbove, Lang.getString(R.string.Tgx101CaptionAbove), R.drawable.baseline_file_caption_24)
              .setIsCheckbox(true, sendDelegate.showCaptionAboveMedia())
              .setOnClickListener((view, parentView, item) -> {
                if (view.getId() == R.id.btn_tgx101CaptionAbove) {
                  sendDelegate.onShowCaptionAboveMediaStateChanged(item.isCheckboxSelected);
                  // the gallery sends each item with its own flag — set it on every item in the viewer
                  for (int i = 0; i < stack.getCurrentSize(); i++) {
                    MediaItem mediaItem = stack.get(i);
                    if (mediaItem != null) mediaItem.setShowCaptionAboveMedia(item.isCheckboxSelected);
                  }
                  org.thunderdog.challegram.Tgx101Diag.mark("send media: caption above " + item.isCheckboxSelected);
                  return true;
                }
                return false;
              })
          );
        }
        if (inForceEditMode()) {
          final MediaItem oldItem = forceEditModeOld_arguments != null && forceEditModeOld_arguments.stack != null ?
            forceEditModeOld_arguments.stack.getCurrent() : null;
          final boolean canShare = oldItem != null && oldItem.canBeSaved() && oldItem.canBeShared();
          if (canShare) {
            hapticItems.add(1, new HapticMenuHelper.MenuItem(R.id.btn_share, Lang.getString(R.string.MediaHapticForward), R.drawable.baseline_forward_24).setOnClickListener((view, parentView, item) -> {
              if (view.getId() == R.id.btn_share) {
                openShareControllerForCurrentItem();
              }
              return true;
            }));
          }
        }
        int sendAsFile = canSendAsFile();
        if (sendAsFile != SEND_MODE_NONE) {
          boolean onlyVideos = sendAsFile == SEND_MODE_VIDEOS;
          int count = selectDelegate != null ? selectDelegate.getSelectedMediaCount() : 1;
          hapticItems.add(new HapticMenuHelper.MenuItem(R.id.btn_sendAsFile, count <= 1 ? Lang.getString(onlyVideos ? R.string.SendOriginal : R.string.SendAsFile) : Lang.plural(onlyVideos ? R.string.SendXOriginals : R.string.SendAsXFiles, count), R.drawable.baseline_insert_drive_file_24).setOnClickListener((view, parentView, item) -> {
            if (view.getId() == R.id.btn_sendAsFile) {
              send(sendButton, Td.newSendOptions(), false, true);
            }
            return true;
          }).bindTutorialFlag(Settings.TUTORIAL_SEND_AS_FILE));
        }
        if (chat != null && chat.messageSenderId != null) {
          hapticItems.add(0, MediaLayout.createHapticSenderItem(tdlib, chat).setOnClickListener((view, parentView, item) -> {
            openSetSenderPopup(chat);
            return true;
          }));
        }
      }, (sendOptions, disableMarkdown) -> {
        send(sendButton, sendOptions, disableMarkdown, false);
      }, getForcedTheme()).attachToView(sendButton);
    }

    editButtons = new LinearLayout(context);
    editButtons.setOrientation(LinearLayout.HORIZONTAL);
    editButtons.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER_HORIZONTAL));

    cropOrStickerButton = new EditButton(context);
    cropOrStickerButton.setOnClickListener(this);
    cropOrStickerButton.setId(R.id.btn_crop);
    // cropOrStickerButton.setSecondIcon(R.drawable.deproko_baseline_insert_sticker_24);
    cropOrStickerButton.setIcon(R.drawable.baseline_crop_rotate_24, false, false);
    cropOrStickerButton.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT));
    editButtons.addView(cropOrStickerButton);

    LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT);
    params.leftMargin = Screen.dp(8f);
    params.rightMargin = Screen.dp(8f);

    paintOrMuteButton = new EditButton(context);
    paintOrMuteButton.setOnClickListener(this);
    paintOrMuteButton.setId(R.id.btn_paint);
    paintOrMuteButton.setIcon(R.drawable.baseline_brush_24, false, false);
    paintOrMuteButton.setLayoutParams(params);
    editButtons.addView(paintOrMuteButton);

    adjustOrTextButton = new EditButton(context);
    adjustOrTextButton.setId(R.id.btn_adjust);
    adjustOrTextButton.setOnClickListener(this);
    adjustOrTextButton.setSecondIcon(R.drawable.deproko_baseline_text_add_24);
    adjustOrTextButton.setIcon(R.drawable.baseline_tune_24, false, false);
    adjustOrTextButton.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT));
    editButtons.addView(adjustOrTextButton);

    if (chat != null && chat.type.getConstructor() == TdApi.ChatTypePrivate.CONSTRUCTOR && !tdlib.isBotChat(chat) && !hasFlag(Args.FLAG_DISALLOW_SET_DESTRUCTION_TIMER)) {
      stopwatchButton = new StopwatchHeaderButton(context);
      stopwatchButton.setBackgroundResource(R.drawable.bg_btn_header_light);
      stopwatchButton.forceValue(null, true);
      stopwatchButton.setId(R.id.menu_btn_stopwatch);
      stopwatchButton.setOnClickListener(this);
      stopwatchButton.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT));
      editButtons.addView(stopwatchButton);
    }

    /*if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      editWrap.setOutlineProvider(new android.view.ViewOutlineProvider() {
        @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
        @Override
        public void getOutline (View view, android.graphics.Outline outline) {
          int centerX = view.getMeasuredWidth() / 2;
          int centerY = view.getMeasuredHeight() / 2;
          int radius = Screen.dp(16f);
          outline.setRoundRect(centerX - radius, centerY - radius, centerX + radius, centerY + radius, radius);
        }
      });
    }*/

    editWrap.addView(editButtons);

    updateIconStates(false);

    // TGx101 (user 2026-11-01, variant 1 of «как выделить поле ввода»): the caption field, the video's timeline and the
    // buttons stand on a shade rising from the bottom — a dark field on a dark video ran into the picture. The picture
    // above stays as it is
    if (mode == MODE_GALLERY) {
      tgx101BottomShade = new View(context);
      tgx101BottomShade.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP,
        new int[] {0x99000000, 0x80000000, 0x40000000, 0x00000000}));
      tgx101BottomShade.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(280f), Gravity.BOTTOM));
      contentView.addView(tgx101BottomShade);
    }
    contentView.addView(editWrap);
    attachedViews.add(editWrap);
    if (sendDelegate != null && chat != null && !hasFlag(Args.FLAG_DISALLOW_SEND_BUTTON_HAPTIC_MENU)) {
      tgx101PaidPost = new org.thunderdog.challegram.ui.Tgx101PaidPost(this, contentView, sendButton, editWrap, chat.id, () -> {
        ArrayList<ImageFile> files = selectDelegate != null ? selectDelegate.getSelectedMediaItems(false) : null;
        if (files != null && !files.isEmpty()) return files;
        files = new ArrayList<>();
        MediaItem current = stack.getCurrent();
        if (current != null && current.getSourceGalleryFile() != null) files.add(current.getSourceGalleryFile());
        return files;
      }, () -> {
        MediaItem current = stack.getCurrent();
        return current != null && prevActiveButtonId == 0 ? mediaView : null;
      });
    }

    // Bottom wrap

    FrameLayoutFix.LayoutParams fp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.BOTTOM);
    fp.bottomMargin = getBottomWrapMargin();

    bottomWrap = new FrameLayoutFix(context);
    bottomWrap.setLayoutParams(fp);
    checkBottomWrapY();

    InputView captionView = new InputView(context, tdlib, this) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (inlineResultsView != null) {
          inlineResultsView.updatePosition(true);
        }
      }

      private boolean isDown;

      @Override
      public boolean onTouchEvent (MotionEvent event) {
        boolean res = Views.onTouchEvent(this, event) && super.onTouchEvent(event);
        switch (event.getAction()) {
          case MotionEvent.ACTION_DOWN:
            isDown = true;
            break;
          case MotionEvent.ACTION_CANCEL:
          case MotionEvent.ACTION_UP:
            isDown = false;
            break;
        }
        if (textFormattingLayout != null) {
          textFormattingLayout.onInputViewTouchEvent(event);
        }
        return res;
      }

      @Override
      protected void onScrollChanged (int horiz, int vert, int oldHoriz, int oldVert) {
        super.onScrollChanged(horiz, vert, oldHoriz, oldVert);
        contentView.requestDisallowInterceptTouchEvent(isDown);
      }
    };
    captionView.tgx101SetRidesKeyboard();
    captionView.setTgx101StockEditor(true); // TGx101: the stock editor in the caption, not ours
    if (chat != null) {
      captionView.setNoPersonalizedLearning(Settings.instance().needsIncognitoMode(chat));
    }
    captionView.setHighlightColor(ColorUtils.alphaColor(0.2f, Theme.fillingTextSelectionColor()));
    captionView.setHighlightColor(getForcedTheme().getColor(ColorId.textSelectionHighlight));
    captionView.setForcedTheme(getForcedTheme());
    captionView.setOverMedia(true);
    // addThemeHighlightColorListener(captionView, ColorId.textSelectionHighlight);
    captionView.setMaxCodePointCount(tdlib.maxCaptionLength());
    captionView.setIgnoreCustomStuff(false);
    captionView.getInlineSearchContext().setIsCaption(true);
    captionView.setInputListener(this);
    captionView.setBackgroundColor(0);
    captionView.addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged (CharSequence s, int start, int count, int after) {

      }

      @Override
      public void onTextChanged (CharSequence s, int start, int before, int count) {
        if (ignoreCaptionUpdate) {
          ignoreCaptionUpdate = false;
        } else {
          stack.getCurrent().setCaption(captionView.getOutputText(false));
        }
      }

      @Override
      public void afterTextChanged (Editable s) {

      }
    });
    captionView.setSpanChangeListener(v -> {
      if (!ignoreCaptionUpdate) {
        stack.getCurrent().setCaption(v.getOutputText(false));
      }
      if (textFormattingLayout != null) {
        textFormattingLayout.onInputViewSpansChanged();
      }
    });
    captionView.setHint(Lang.getString(R.string.AddCaption));
    captionView.setMaxLines(4);
    captionView.setId(R.id.input);
    // TGx101 (user 2026-10-27, screenshots 16:58 «смайл и название не отцентрованы»): letters sit below the line box's
    // middle — the text goes 2 dp up, level with the emoji button; dark in both themes, not see-through (user 27.10)
    captionView.setPadding(Screen.dp(55f), Screen.dp(13f), Screen.dp(55f), Screen.dp(16f));
    captionView.setTranslationX(-(Screen.dp(55f) - Screen.dp(14f)));
    captionView.setHintTextColor(0xbaffffff);
    captionView.setTextColor(0xffffffff);
    captionView.setTypeface(Fonts.getRobotoRegular());
    captionView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    captionView.setInputType(captionView.getInputType() | EditorInfo.TYPE_TEXT_FLAG_CAP_SENTENCES | EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE);
    captionView.setSelectionChangeListener(this);
    this.captionView = captionView;
    this.inputView = captionView;

    captionDoneButton = new ImageView(context);
    captionDoneButton.setId(R.id.btn_caption_done);
    captionDoneButton.setOnClickListener(this);
    captionDoneButton.setScaleType(ImageView.ScaleType.CENTER);
    captionDoneButton.setImageResource(R.drawable.baseline_check_24);
    captionDoneButton.setColorFilter(0xffffffff);
    // TGx101 (user 11.10, screenshot 21:47): the ✓ got lost on the glass capsule — a filled bubble under it with the
    // corner of the new buttons and the field (14 dp on 40 dp)
    android.graphics.drawable.GradientDrawable doneBubble = new android.graphics.drawable.GradientDrawable();
    doneBubble.setColor(0xff2f6aa3); // TGx101 (user 2026-10-12 «покрась фон стрелки в фирменный тёмный синий»)
    doneBubble.setCornerRadius(Screen.dp(14f));
    captionDoneButton.setBackground(new android.graphics.drawable.InsetDrawable(doneBubble, (Screen.dp(55f) - Screen.dp(40f)) / 2, (Screen.dp(52f) - Screen.dp(40f)) / 2, (Screen.dp(55f) - Screen.dp(40f)) / 2, (Screen.dp(52f) - Screen.dp(40f)) / 2));
    captionDoneButton.setAlpha(0f);
    captionDoneButton.setEnabled(false);
    FrameLayoutFix.LayoutParams doneParams = FrameLayoutFix.newParams(Screen.dp(55f), Screen.dp(52f), Gravity.RIGHT | Gravity.BOTTOM);
    doneParams.rightMargin = Screen.dp(8f);
    doneParams.bottomMargin = Screen.dp(6f);
    captionDoneButton.setLayoutParams(doneParams);

    captionEmojiButton = new ImageView(context());
    captionEmojiButton.setId(R.id.btn_caption_emoji);
    captionEmojiButton.setOnClickListener(this);
    captionEmojiButton.setScaleType(ImageView.ScaleType.CENTER);
    captionEmojiButton.setImageResource(R.drawable.deproko_baseline_insert_emoticon_26);
    captionEmojiButton.setColorFilter(0xffffffff);
    captionEmojiButton.setAlpha(0f);
    captionEmojiButton.setEnabled(false);
    FrameLayoutFix.LayoutParams emojiParams = FrameLayoutFix.newParams(Screen.dp(55f), Screen.dp(52f), Gravity.LEFT | Gravity.BOTTOM);
    emojiParams.leftMargin = Screen.dp(8f);
    emojiParams.bottomMargin = Screen.dp(6f);
    captionEmojiButton.setLayoutParams(emojiParams);

    LinearLayout captionWrapView = new LinearLayout(context) {
      @Override
      public boolean onInterceptTouchEvent (MotionEvent ev) {
        return getVisibility() != View.VISIBLE || getAlpha() != 1f;
      }

      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        checkCaptionButtonsY();
      }

      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        checkCaptionButtonsY();
      }

      @Override
      public boolean onTouchEvent (MotionEvent event) {
        return getVisibility() == View.VISIBLE && getAlpha() == 1f && super.onTouchEvent(event);
      }
    };
    captionWrapView.setOrientation(LinearLayout.VERTICAL);
    // TGx101 (user 2026-10-04, variant 3): the caption field is a dark glass capsule — readable on any photo,
    // grows upwards with the text (a full-width translucent strip merged with bright photos)
    android.graphics.drawable.GradientDrawable capsule = new android.graphics.drawable.GradientDrawable();
    capsule.setColor(0xff1c242c); // TGx101 (user 2026-10-27): dark in both themes, not see-through, no edge
    capsule.setCornerRadius(Screen.dp(24f));
    captionWrapView.setBackground(capsule);
    captionWrapView.addView(captionView);
    FrameLayoutFix.LayoutParams capsuleParams = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    capsuleParams.leftMargin = capsuleParams.rightMargin = Screen.dp(8f);
    capsuleParams.bottomMargin = Screen.dp(6f);
    captionWrapView.setLayoutParams(capsuleParams);
    this.captionWrapView = captionWrapView;

    if (!inProfilePhotoEditMode) {
      bottomWrap.addView(captionWrapView);
      bottomWrap.addView(captionDoneButton);
      bottomWrap.addView(captionEmojiButton);
    }

    videoSliderView = new VideoControlView(context);
    videoSliderView.setSliderListener(this);
    tgx101WatchPlayerSwipe(videoSliderView);
    videoSliderView.setOnPlayPauseClick(v -> {
      FileProgressComponent c = stack.getCurrent().getFileProgress();
      if (c != null) {
        c.performClick(v);
      }
    });
    videoSliderView.setInnerAlpha(0f);
    videoSliderView.setTranslationY(Screen.dp(56f));
    videoSliderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    videoSliderView.setSlideEnabled(stack.getCurrent().canSeekVideo());
    bottomWrap.addView(videoSliderView);
    if (needTrim()) {
      videoSliderView.addTrim(new VideoTimelineView.TimelineDelegate() {
        @Override
        public boolean canTrimTimeline (VideoTimelineView v) {
          return true; // TODO check if video is rendered
        }

        @Override
        public void onVideoLoaded (VideoTimelineView v, double totalDuration, double width, double height, int frameRate, long bitrate) {
          stack.getCurrent().getSourceGalleryFile().setVideoInformation((long) (totalDuration * 1_000_000.0), width, height, frameRate, bitrate);
        }

        private boolean needResume;

        @Override
        public void onTrimStartEnd (VideoTimelineView v, boolean isStarted) {
          if (isStarted) {
            if (needResume = isPlayingVideo) {
              pauseVideoIfPlaying();
            }
          } else if (needResume) {
            stack.getCurrent().performClick(pipPlayPauseButton);
          }
        }

        @Override
        public void onSeekTo (VideoTimelineView v, float progress) {
          mediaView.setSeekProgress(progress);
        }

        @Override
        public void onTimelineTrimChanged (VideoTimelineView v, double totalDuration, double startTimeSeconds, double endTimeSeconds) {
          MediaItem item = stack.getCurrent();
          boolean changed;
          if (startTimeSeconds == 0 && endTimeSeconds == totalDuration) {
            changed = item.getSourceGalleryFile().setTrim(-1, -1, (long) (totalDuration * 1_000_000.0));
          } else {
            changed = item.getSourceGalleryFile().setTrim((long) (startTimeSeconds * 1_000_000.0), endTimeSeconds >= totalDuration ? -1 : (long) (endTimeSeconds * 1_000_000.0), (long) (totalDuration * 1_000_000.0));
          }
          if (changed) {
            boolean needFrameUpdate = item.checkTrim();
            MediaCellView cellView = mediaView != null ? mediaView.findCellForItem(stack.getCurrent()) : null;
            if (cellView != null) {
              cellView.checkTrim(needFrameUpdate);
              long timeNow = cellView.getTimeNow();
              long timeTotal = cellView.getTimeTotal();
              if (timeNow == -1 || timeTotal == -1) {
                timeNow = 0;
                timeTotal = (long) ((endTimeSeconds - startTimeSeconds) * 1000.0);
              }
              videoSliderView.resetDuration(timeTotal, timeNow, true, true);
            } else {
              item.invalidateContent(item);
            }
          }
        }
      }, getForcedTheme());
    }

    contentView.addView(bottomWrap);
    attachedViews.add(bottomWrap);

    // Image overlay

    overlayView = new View(context) {
      @Override
      public boolean onTouchEvent (MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN && showOtherMedias) {
          setShowOtherMedias(false);
          return true;
        }
        return false;
      }
    };
    overlayView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    overlayView.setBackgroundColor(0xa0000000);
    overlayView.setAlpha(0f);
    contentView.addView(overlayView);
    attachedViews.add(overlayView);

    // Checks

    int innerPadding = Screen.dp(9f);
    int size = Screen.dp(20f) * 2 + Screen.dp(1f) * 2 + innerPadding * 2;
    fp = FrameLayoutFix.newParams(size, size, Gravity.TOP | Gravity.RIGHT);
    fp.rightMargin = Screen.dp(20f) - innerPadding;
    fp.topMargin = Screen.dp(20f) - innerPadding + topOffset / 2;

    checkView = new CheckView(context);
    checkView.setId(R.id.btn_check);
    checkView.initWithMode(CheckView.MODE_GALLERY);
    checkView.setPadding(innerPadding, innerPadding, 0, 0);
    checkView.setLayoutParams(fp);
    checkView.setOnClickListener(this);
    checkView.forceSetChecked(isCurrentItemSelected());

    fp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(30f), Gravity.RIGHT);
    fp.rightMargin = Screen.dp(78f);
    fp.topMargin = Screen.dp(26f) + topOffset / 2;

    counterView = new CounterView(context);
    counterView.setId(R.id.btn_counter);
    counterView.setOnClickListener(this);
    counterView.setLayoutParams(fp);

    int count = getSelectedMediaCount();
    counterView.initCounter(Math.max(count, 1), false);
    forceCounterFactor(count == 0 ? 0f : 1f);

    if (!inProfilePhotoEditMode && !hideCheckViews && !inSingleMediaMode()) {
      contentView.addView(checkView);
      contentView.addView(counterView);
      attachedViews.add(checkView);
      attachedViews.add(counterView);
    }

    receiverView = buildReceiverRowView(chat);
    if (receiverView != null) {
      contentView.addView(receiverView);
      attachedViews.add(receiverView);
    }
    return attachedViews;
  }

  private void openShareControllerForCurrentItem () {
    openShareControllerForItem(stack.getCurrent());
  }

  private void openShareControllerForItem (MediaItem item2) {
    ShareController c = new ShareController(context, tdlib);
    CharSequence caption = Td.isEmpty(item2.getCaption()) ? null : TD.toCharSequence(item2.getCaption());
    c.setArguments(new ShareController.Args(item2, caption, caption).setAfter(this::forceClose));
    c.show(true);
  }

  @Nullable
  private LinearLayout buildReceiverRowView (TdApi.Chat chat) {
    final Args args = getArgumentsStrict();

    final boolean needReceiverRow = (chat != null || args.receiverRowIcon != 0 || !StringUtils.isEmpty(args.receiverRowText));
    if (!needReceiverRow) {
      return null;
    }

    final @DrawableRes int icon = args.receiverRowIcon != 0 ? args.receiverRowIcon : R.drawable.baseline_arrow_upward_18;
    final CharSequence text = StringUtils.isEmpty(args.receiverRowText) ? (chat != null ? tdlib.chatTitle(chat) : null) : args.receiverRowText;

    FrameLayoutFix.LayoutParams fp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.getStatusBarHeight());
    if (topOffset > 0) {
      fp.leftMargin = Screen.dp(8f);
      fp.topMargin = topOffset + Screen.dp(4f);
    } else {
      fp.leftMargin = Screen.dp(12f);
      fp.topMargin = Screen.dp(4f);
    }

    LinearLayout receiverView = new LinearLayout(context);
    receiverView.setOrientation(LinearLayout.HORIZONTAL);
    receiverView.setAlpha(0f);
    receiverView.setLayoutParams(fp);

    LinearLayout.LayoutParams lp;

    lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(17f));

    ImageView imageView = new ImageView(context);
    imageView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
    imageView.setImageResource(icon);
    imageView.setColorFilter(0xffffffff);
    imageView.setAlpha((float) 0xaa / (float) 0xff);
    imageView.setLayoutParams(lp);
    receiverView.addView(imageView);

    lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.leftMargin = Screen.dp(6f);

    if (!StringUtils.isEmpty(text)) {
      TextView textView = new NoScrollTextView(context);
      textView.setTextColor(0xaaffffff);
      textView.setSingleLine(true);
      textView.setEllipsize(TextUtils.TruncateAt.END);
      textView.setTypeface(Fonts.getRobotoMedium());
      textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
      textView.setText(text);
      textView.setLayoutParams(lp);
      receiverView.addView(textView);
    }

    return receiverView;
  }

  /* * */

  private MessagesController findOutputController () {
    final NavigationStack nstack = context.navigation().getStack();
    final int s = nstack.size();

    for (int a = s - 1; a >= 0; a--) {
      ViewController<?> c = nstack.get(a);
      if (c instanceof MessagesController) {
        return (MessagesController) c;
      }
    }

    return null;
  }
}
