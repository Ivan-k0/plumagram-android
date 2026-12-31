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
 * File created on 28/04/2015 at 18:58
 */
package org.thunderdog.challegram.component.dialogs;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.ViewGroup;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.AvatarPlaceholder;
import org.thunderdog.challegram.data.TGChat;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.receiver.RefreshRateLimiter;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibMessageViewer;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibStatusManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.PropertyId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Icons;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.ChatsController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.EmojiStatusHelper;
import org.thunderdog.challegram.util.text.Counter;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextMedia;
import org.thunderdog.challegram.widget.BaseView;

import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.util.InvalidateContentProvider;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.collection.IntList;
import tgx.td.ChatPosition;

public class ChatView extends BaseView implements org.thunderdog.challegram.Tgx101RedrawWatch.Describable, TdlibSettingsManager.PreferenceChangeListener, InvalidateContentProvider, EmojiStatusHelper.EmojiStatusReceiverInvalidateDelegate, TdlibUi.MessageProvider {
  private static Paint timePaint;
  private static TextPaint titlePaint, titlePaintFake; // counterTextPaint

  public static void reset () {
    if (titlePaint != null)
      titlePaint.setTextSize(Screen.dp(17f));
    if (titlePaintFake != null)
      titlePaintFake.setTextSize(Screen.dp(17f * textScale()));
    if (timePaint != null)
      timePaint.setTextSize(Screen.dp(12f));
  }

  private static void initPaints () {
    titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    titlePaint.setColor(Theme.textAccentColor());
    titlePaint.setTextSize(Screen.dp(17f * textScale()));
    titlePaint.setTypeface(Fonts.getRobotoMedium());
    ThemeManager.addThemeListener(titlePaint, ColorId.text);

    titlePaintFake = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    titlePaintFake.setColor(Theme.textAccentColor());
    titlePaintFake.setTextSize(Screen.dp(17f));
    titlePaintFake.setTypeface(Fonts.getRobotoRegular());
    titlePaintFake.setFakeBoldText(true);
    ThemeManager.addThemeListener(titlePaintFake, ColorId.text);

    timePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    timePaint.setColor(Theme.textDecentColor());
    timePaint.setTextSize(Screen.dp(12f * textScale()));
    timePaint.setTypeface(Fonts.getRobotoRegular());
    ThemeManager.addThemeListener(timePaint, ColorId.textLight);
  }

  // TGx101: bigger chat list text (MagiX → Text). Rows grow, the avatar stays centred.

  public static float textScale () {
    return Settings.instance().getChatListTextScale();
  }

  /** Extra pixels for something that is {@code dp} tall at the stock text size */
  private static int scaled (float dp) {
    return Screen.dp(dp * (textScale() - 1f));
  }

  private static int extraHeight (int chatListMode) {
    return scaled((17f + 16f * (chatListMode == Settings.CHAT_MODE_2LINE ? 1 : 2)) * 1.15f);
  }

  public static void updateTextScale () {
    if (titlePaint != null) {
      titlePaint.setTextSize(Screen.dp(17f * textScale()));
      titlePaintFake.setTextSize(Screen.dp(17f * textScale()));
      timePaint.setTextSize(Screen.dp(12f * textScale()));
    }
  }

  public static TextPaint getTitlePaint (boolean needFake) {
    if (titlePaintFake == null || titlePaint == null) {
      initPaints();
    }
    return needFake ? titlePaintFake : titlePaint;
  }

  public static Paint getTimePaint () {
    if (timePaint == null) {
      synchronized (ChatView.class) {
        if (timePaint == null) {
          initPaints();
        }
      }
    }
    return timePaint;
  }

  private static int getTextOffset () {
    return Screen.dp(12f);
  }

  public static int getAvatarLeft (int chatListMode) {
    return Screen.dp(/*inMultiLineMode ? 6f : */7f);
  }

  public static int getAvatarRadius (int chatListMode) {
    return getAvatarSize(chatListMode) / 2;
  }

  public static int getDefaultAvatarCacheSize () {
    return getAvatarSize(Settings.instance().getChatListMode());
  }

  public static int getCounterRadius () {
    return Screen.dp(11f);
  }

  public static int getLeftPadding (int chatListMode) {
    return chatListMode != Settings.CHAT_MODE_2LINE ? getAvatarLeft(chatListMode) + getAvatarSize(chatListMode) + Screen.dp(11f) : getBaseViewHeight(chatListMode);
  }

  public static int getRightPadding () {
    return getTimePadding();
  }

  public static int getMuteOffset () {
    return Screen.dp(1f);
  }

  public static int getMutePadding () {
    return getMuteOffset();
  }

  public static int getTimePaddingRight () {
    return getTimePadding();
  }

  public static int getTimePaddingLeft () {
    return Screen.dp(7f);
  }

  public Receiver getAvatarReceiver () {
    return avatarReceiver;
  }

  public ComplexReceiver getTextMediaReceiver () {
    return textMediaReceiver;
  }

  private TGChat chat;
  private final AvatarReceiver avatarReceiver;
  private final ComplexReceiver emojiStatusReceiver;
  private final ComplexReceiver textMediaReceiver;
  private final ComplexReceiver reactionsReceiver;

  private final BoolAnimator isSelected = new BoolAnimator(this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);
  private final RefreshRateLimiter refreshRateLimiter;

  public ChatView (Context context, Tdlib tdlib) {
    super(context, tdlib);
    if (titlePaint == null) {
      initPaints();
    }
    this.refreshRateLimiter = new RefreshRateLimiter(this, Config.MAX_ANIMATED_EMOJI_REFRESH_RATE);
    setId(R.id.chat);
    // TGx101 (user 2026-10-22 «во время открытия видно нажатие на чат, пока чат едет — эту область вообще не подсвечивай
    // при одиночных нажатиях»): a chat row has no pressed highlight
    setBackground(null);
    int chatListMode = getChatListMode();
    emojiStatusReceiver = new ComplexReceiver(this)
      .setUpdateListener(refreshRateLimiter);
    reactionsReceiver = new ComplexReceiver(this)
      .setUpdateListener(refreshRateLimiter);
    avatarReceiver = new AvatarReceiver(this)
      .setUpdateListener(refreshRateLimiter.passThroughUpdateListener());
    avatarReceiver.setAvatarRadiusPropertyIds(PropertyId.AVATAR_RADIUS_CHAT_LIST, PropertyId.AVATAR_RADIUS_CHAT_LIST_FORUM);
    avatarReceiver.setBounds(getAvatarLeft(chatListMode), getAvatarTop(chatListMode), getAvatarLeft(chatListMode) + getAvatarSize(chatListMode), getAvatarTop(chatListMode) + getAvatarSize(chatListMode));
    textMediaReceiver = new ComplexReceiver(this)
      .setUpdateListener(refreshRateLimiter);
    setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  public void setIsSelected (boolean isSelected, boolean animated) {
    this.isSelected.setValue(isSelected, animated);
  }

  /** TGx101: a row not seen (its folder page beside the screen, the passcode screen over it) holds its gifs still */
  public void tgx101SetHeld (boolean held) {
    emojiStatusReceiver.tgx101SetHeld(held);
    textMediaReceiver.tgx101SetHeld(held);
    reactionsReceiver.tgx101SetHeld(held);
  }

  public void setAnimationsDisabled (boolean disabled) {
    avatarReceiver.setAnimationDisabled(disabled);
    textMediaReceiver.setAnimationDisabled(disabled);
    emojiStatusReceiver.setAnimationDisabled(disabled);
    reactionsReceiver.setAnimationDisabled(disabled);
  }

  public static int getViewHeight (int chatListMode) {
    return getBaseViewHeight(chatListMode) + extraHeight(chatListMode);
  }

  private static int getBaseViewHeight (int chatListMode) {
    switch (chatListMode) {
      case Settings.CHAT_MODE_3LINE_BIG:
        return Screen.dp(82f);
      case Settings.CHAT_MODE_3LINE:
        return Screen.dp(78f);
      case Settings.CHAT_MODE_2LINE:
      default:
        return Screen.dp(72f);
    }
  }

  public static float getAvatarSizeDp (int chatListMode) {
    switch (chatListMode) {
      case Settings.CHAT_MODE_3LINE_BIG:
        return 60f;
      case Settings.CHAT_MODE_3LINE:
        return 58f;
      case Settings.CHAT_MODE_2LINE:
      default:
        return 52f;
    }
  }

  public static int getAvatarSize (int chatListMode) {
    return Screen.dp(getAvatarSizeDp(chatListMode));
  }

  private static int getAvatarTop (int chatListMode) {
    switch (chatListMode) {
      case Settings.CHAT_MODE_3LINE_BIG:
        return Screen.dp(11f) + extraHeight(chatListMode) / 2;
      case Settings.CHAT_MODE_3LINE:
      case Settings.CHAT_MODE_2LINE:
      default:
        return Screen.dp(10f) + extraHeight(chatListMode) / 2;
    }
  }

  private static int getTimePadding () {
    return Screen.dp(15f);
  }

  private static int getCounterOffset (int chatsListMode) {
    switch (chatsListMode) {
      case Settings.CHAT_MODE_3LINE:
        return Screen.dp(42f);
      case Settings.CHAT_MODE_3LINE_BIG:
        return Screen.dp(44f);
      case Settings.CHAT_MODE_2LINE:
      default:
        return Screen.dp(38f);
    }
  }

  public static int getCounterTop (int chatsListMode) {
    return getCounterOffset(chatsListMode) + scaled(17f * 1.15f) + getCounterRadius();
  }

  public static int getTextTop (int chatListMode) {
    int shift = scaled(17f * 1.15f);
    switch (chatListMode) {
      case Settings.CHAT_MODE_3LINE:
        return Screen.dp(32f) + shift;
      case Settings.CHAT_MODE_3LINE_BIG:
        return Screen.dp(33f) + shift;
      case Settings.CHAT_MODE_2LINE:
      default:
        return Screen.dp(39.5f) + shift;
    }
  }

  private static int getSingleLineOffset (int chatListMode) {
    return Screen.dp(chatListMode == Settings.CHAT_MODE_3LINE ? 2f : 2f);
  }

  public static int getTitleTop (int chatListMode) {
    switch (chatListMode) {
      case Settings.CHAT_MODE_3LINE:
      case Settings.CHAT_MODE_3LINE_BIG:
        return getTextOffset() + Screen.dp(14f) + scaled(15f);
      case Settings.CHAT_MODE_2LINE:
      default:
        return getTextOffset() + Screen.dp(16f) + scaled(15f);
    }
  }

  private static int getClockTop (int chatListMode) {
    switch (chatListMode) {
      case Settings.CHAT_MODE_3LINE:
      case Settings.CHAT_MODE_3LINE_BIG:
        return Screen.dp(15f) + scaled(8f);
      case Settings.CHAT_MODE_2LINE:
      default:
        return Screen.dp(17f) + scaled(8f);
    }
  }

  private static int getMuteTop (int chatListMode) {
    switch (chatListMode) {
      case Settings.CHAT_MODE_3LINE:
      case Settings.CHAT_MODE_3LINE_BIG:
        return Screen.dp(9f) + scaled(8f);
      case Settings.CHAT_MODE_2LINE:
      default:
        return Screen.dp(11f) + scaled(8f);
    }
  }

  public static int getTitleTop2 (int chatListMode) {
    switch (chatListMode) {
      case Settings.CHAT_MODE_3LINE:
      case Settings.CHAT_MODE_3LINE_BIG:
        return Screen.dp(10f);
      case Settings.CHAT_MODE_2LINE:
      default:
        return Screen.dp(12f);
    }
  }

  public static int getAvatarLeftFull (int chatListMode) {
    return getAvatarLeft(chatListMode) + getAvatarRadius(chatListMode);
  }

  public static int getAvatarTopFull (int chatListMode) {
    return getAvatarTop(chatListMode) + getAvatarRadius(chatListMode);
  }

  public void attach () {
    org.thunderdog.challegram.data.Tgx101Peek.register(this);
    avatarReceiver.attach();
    textMediaReceiver.attach();
    emojiStatusReceiver.attach();
    reactionsReceiver.attach();
  }

  public void detach () {
    org.thunderdog.challegram.data.Tgx101Peek.unregister(this);
    tgx101PeekAvatar.release();
    tgx101PeekTitle.release();
    tgx101PeekText.release();
    avatarReceiver.detach();
    textMediaReceiver.detach();
    emojiStatusReceiver.detach();
    reactionsReceiver.detach();
  }

  // TGx101 (4PDA 2026-10-24, Android 4.3 «список чатов рвётся»: icons were loaded from resources inside onDraw for every
  // new row, each row with its own copies — garbage, then 110–130 ms pauses of the old collector): one set for all rows,
  // drawn on the main thread one row at a time
  private static final androidx.collection.SparseArrayCompat<android.graphics.drawable.Drawable> TGX101_ICONS = new androidx.collection.SparseArrayCompat<>();

  @Override
  protected androidx.collection.SparseArrayCompat<android.graphics.drawable.Drawable> tgx101SharedDrawables () {
    return TGX101_ICONS;
  }

  public void setChat (TGChat chat) {
    if (this.chat != chat) {
      if (this.chat != null) {
        this.chat.detachFromView(this);
        if (this.chat.isArchive()) {
          this.tdlib.settings().removeUserPreferenceChangeListener(this);
        }
      }
      this.chat = chat;
      this.isPinnedArchive.setValue(chat != null && chat.isArchive() && !tdlib.settings().needHideArchive(), false);
      if (chat != null) {
        chat.checkLayout(getMeasuredWidth());
        chat.attachToView(this);
        if (chat.isArchive()) {
          this.tdlib.settings().addUserPreferenceChangeListener(this);
        }
      }
      if (chat != null && !chat.tgx101IsStorage() && !chat.tgx101IsStoriesRow()) {
        setPreviewChatId(chat.getChatList(), chat.getChatId(), null);
      } else {
        setPreviewChatId(null, 0, null); // TGx101: the storage row has no chat preview — its hold menu is its own
      }
      if (chat != null && (chat.tgx101IsStorage() || chat.tgx101IsStoriesRow())) {
        setCustomControllerProvider(new CustomControllerProvider() {
          @Override
          public boolean needsForceTouch (BaseView v, float x, float y) {
            return false;
          }

          @Override
          public boolean onSlideOff (BaseView v, float x, float y, @Nullable ViewController<?> openPreview) {
            return false;
          }

          @Override
          public ViewController<?> createForceTouchPreview (BaseView v, float x, float y) {
            return null;
          }
        });
      } else if (chat != null && chat.isArchive()) {
        setCustomControllerProvider(new CustomControllerProvider() {
          @Override
          public boolean needsForceTouch (BaseView v, float x, float y) {
            return Settings.instance().needPreviewChatOnHold();
          }

          @Override
          public boolean onSlideOff (BaseView v, float x, float y, @Nullable ViewController<?> openPreview) {
            return false;
          }

          @Override
          public ViewController<?> createForceTouchPreview (BaseView v, float x, float y) {
            ChatsController c = new ChatsController(getContext(), tdlib);
            c.setArguments(new ChatsController.Arguments(ChatPosition.CHAT_LIST_ARCHIVE).setNeedMessagesSearch(true));
            return c;
          }
        });
      } else {
        setCustomControllerProvider(null);
      }
      if (chat != null) {
        chat.onAttachToView();
      }
    }
    requestContent();
  }

  @Override
  public void invalidateEmojiStatusReceiver (Text text, @Nullable TextMedia specificMedia) {
    requestEmojiStatus();
  }

  private void requestEmojiStatus () {
    EmojiStatusHelper.EmojiStatusDrawable text = chat != null ? chat.getEmojiStatus() : null;
    if (text != null) {
      text.requestMedia(emojiStatusReceiver);
    } else {
      emojiStatusReceiver.clear();
    }
  }

  public ComplexReceiver getReactionsReceiver () {
    return reactionsReceiver;
  }

  public void requestReactionFiles () {
    if (chat != null) {
      chat.requestReactionFiles(reactionsReceiver);
    } else {
      reactionsReceiver.clear();
    }
  }

  private void requestTextContent () {
    Text text = chat != null ? chat.getText() : null;
    if (text != null) {
      text.requestMedia(textMediaReceiver);
    } else {
      textMediaReceiver.clear();
    }
  }

  private void requestContent () {
    requestTextContent();
    requestEmojiStatus();
    requestReactionFiles();
    if (chat != null) {
      AvatarPlaceholder.Metadata avatarPlaceholder = chat.getAvatarPlaceholder();
      if (avatarPlaceholder != null) {
        avatarReceiver.requestPlaceholder(tdlib, avatarPlaceholder, AvatarReceiver.Options.SHOW_ONLINE);
      } else {
        avatarReceiver.requestChat(tdlib, chat.getChatId(), AvatarReceiver.Options.SHOW_ONLINE);
      }
    } else {
      avatarReceiver.clear();
    }
  }

  public boolean needAnimateChanges () {
    ViewController<?> c = ViewController.findAncestor(ChatView.this);
    return c == null || c.getParentOrSelf().getAttachState();
  }

  public void invalidateAvatarReceiver () {
    if (chat != null) {
      avatarReceiver.requestChat(tdlib, chat.getChatId(), AvatarReceiver.Options.SHOW_ONLINE);
    } else {
      avatarReceiver.clear();
    }
    invalidate();
  }

  private boolean needBackground;

  public void setNeedBackground (boolean needBackground) {
    if (this.needBackground != needBackground) {
      this.needBackground = needBackground;
      if (needBackground) {
        setBackgroundColor(org.thunderdog.challegram.theme.Theme.fillingColor()); // no pressed highlight (TGx101)
      } else {
        setBackground(null);
      }
    }
  }

  private boolean isDragging;

  public void setIsDragging (boolean isDragging) {
    if (this.isDragging != isDragging) {
      this.isDragging = isDragging;
      invalidate();
    }
  }

  public boolean isDragging () {
    return isDragging;
  }

  private int getChatListMode () {
    return chat != null ? chat.getListMode() : Settings.instance().getChatListMode();
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    int height = getViewHeight(getChatListMode());
    // (user 2026-11-26 «посмотри как у них компактно»): the flat list is a bit lower, the tags' line short
    if (chat != null && !chat.isArchive() && !chat.tgx101IsStoriesRow() && org.thunderdog.challegram.unsorted.Settings.instance().tgx101ChatListFlat()) height -= Screen.dp(TGX101_FLAT_TRIM); // the archive / stories rows keep theirs (their folding counts on it)
    if (chat != null && !chat.isArchive() && chat.tgx101HasTags()) height += TGChat.tgx101TagsRowHeight(); // the folder tags' line
    super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    layoutReceiver();
    if (chat != null && chat.checkLayout(getMeasuredWidth())) {
      requestContent();
    }
  }

  public boolean canStartDrag (float x, float y) {
    int chatListMode = getChatListMode();
    int threshold = ChatView.getAvatarLeft(chatListMode) * 2 + ChatView.getAvatarSize(chatListMode);
    if (Lang.rtl()) {
      return x >= getMeasuredWidth() - threshold;
    } else {
      return x <= threshold;
    }
  }

  private int avatarLeft = -1, avatarTop, avatarSize;

  private void layoutReceiver () {
    int chatListMode = getChatListMode();
    int size = getAvatarSize(chatListMode);
    int left = getAvatarLeft(chatListMode);
    if (Lang.rtl()) {
      left = getMeasuredWidth() - left - size;
    }
    int top = getAvatarTop(chatListMode);
    if (left != avatarLeft || top != avatarTop || size != avatarSize) {
      avatarLeft = left;
      avatarTop = top;
      avatarSize = size;
      avatarReceiver.setBounds(left, top, left + size, top + size);
    }
  }

  // TGx101: stories as rings on the avatar («rings» mode) — a tap on the avatar opens them, a long press the menu

  private static final android.graphics.Paint tgx101RingPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

  private int tgx101DrawnMarks = -1;

  /** what stands at the avatar now: no ring, a seen one, a new one; and the cake */
  private int tgx101Marks () {
    if (chat == null || chat.isArchive()) return 0;
    TdApi.ChatActiveStories stories = org.thunderdog.challegram.ui.Tgx101Stories.ringStories(tdlib, chat.getChatId());
    int marks = stories == null ? 0 : org.thunderdog.challegram.ui.Tgx101Stories.hasUnread(stories) ? 2 : 1;
    long userId = chat.getChatUserId();
    return userId != 0 && org.thunderdog.challegram.data.Tgx101Birthdays.isToday(tdlib, userId) ? marks | 4 : marks;
  }

  /** Drawn again only when the ring or the cake is not the one on screen. (vivo 2026-12-31): every row was drawn again each
   *  time its folder came to rest, 11–14 ms in one frame, and once more when the stories' list answered */
  public void tgx101CheckMarks () {
    if (tgx101DrawnMarks != tgx101Marks()) invalidate();
  }

  private void tgx101DrawStoryRing (Canvas c) {
    tgx101DrawnMarks = tgx101Marks();
    if (chat == null || chat.isArchive()) return;
    TdApi.ChatActiveStories stories = org.thunderdog.challegram.ui.Tgx101Stories.ringStories(tdlib, chat.getChatId());
    if (stories == null) return;
    boolean unread = org.thunderdog.challegram.ui.Tgx101Stories.hasUnread(stories);
    tgx101RingPaint.setStyle(android.graphics.Paint.Style.STROKE);
    tgx101RingPaint.setStrokeWidth(Screen.dp(unread ? 2.5f : 1.5f));
    tgx101RingPaint.setColor(unread ? 0xff3fa9f5 : 0x80808a94);
    float radius = avatarReceiver.getWidth() / 2f + Screen.dp(3f);
    c.drawCircle(avatarReceiver.centerX(), avatarReceiver.centerY(), radius, tgx101RingPaint);
  }

  /** (user 2026-11-19, mockup «Дни рождения») a cake at the avatar all day; the online dot's place — its ring is green then */
  private void tgx101DrawCake (Canvas c) {
    if (chat == null || chat.isArchive()) return;
    long userId = chat.getChatUserId();
    if (userId == 0 || !org.thunderdog.challegram.data.Tgx101Birthdays.isToday(tdlib, userId)) return;
    int size = Math.round(avatarReceiver.getWidth() * .4f), radius = size / 2;
    int cx = avatarReceiver.getRight() - radius + Screen.dp(3f), cy = avatarReceiver.getBottom() - radius + Screen.dp(3f);
    boolean online = tdlib.cache().isOnline(userId);
    if (online) c.drawCircle(cx, cy, radius + Screen.dp(1.5f), Paints.fillingPaint(Theme.getColor(ColorId.online)));
    c.drawCircle(cx, cy, radius, Paints.fillingPaint(Theme.fillingColor()));
    int cake = Math.round(size * .68f);
    org.thunderdog.challegram.data.Tgx101Birthdays.drawCake(c, cx - cake / 2, cy - cake / 2, cake);
  }

  private boolean tgx101AvatarTouch, tgx101AvatarLongPressed;
  private float tgx101DownX, tgx101DownY;
  private final Runnable tgx101AvatarLongPress = () -> {
    tgx101AvatarLongPressed = true;
    org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK);
    org.thunderdog.challegram.ui.Tgx101Stories.Handler h = org.thunderdog.challegram.ui.Tgx101Stories.handler.get();
    if (h != null && chat != null) h.showStoriesMenu(chat.getChatId());
  };

  @Override
  public boolean onTouchEvent (android.view.MotionEvent e) {
    switch (e.getActionMasked()) {
      case android.view.MotionEvent.ACTION_DOWN: {
        tgx101AvatarTouch = false;
        if (chat != null) chat.tgx101Prewarm(); // TGx101: the chat's messages asked for while the finger is down
        if (chat != null && !chat.isArchive() && org.thunderdog.challegram.ui.Tgx101Stories.ringStories(tdlib, chat.getChatId()) != null) {
          float r = avatarReceiver.getWidth() / 2f + Screen.dp(6f);
          float dx = e.getX() - avatarReceiver.centerX(), dy = e.getY() - avatarReceiver.centerY();
          if (dx * dx + dy * dy <= r * r) {
            tgx101AvatarTouch = true;
            tgx101AvatarLongPressed = false;
            tgx101DownX = e.getX();
            tgx101DownY = e.getY();
            postDelayed(tgx101AvatarLongPress, android.view.ViewConfiguration.getLongPressTimeout());
            return true;
          }
        }
        break;
      }
      case android.view.MotionEvent.ACTION_MOVE: {
        if (tgx101AvatarTouch) {
          if (Math.abs(e.getX() - tgx101DownX) > Screen.getTouchSlop() || Math.abs(e.getY() - tgx101DownY) > Screen.getTouchSlop()) {
            removeCallbacks(tgx101AvatarLongPress);
            tgx101AvatarTouch = false;
          }
          return true;
        }
        break;
      }
      case android.view.MotionEvent.ACTION_UP:
      case android.view.MotionEvent.ACTION_CANCEL: {
        if (tgx101AvatarTouch) {
          removeCallbacks(tgx101AvatarLongPress);
          tgx101AvatarTouch = false;
          if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP && !tgx101AvatarLongPressed) {
            org.thunderdog.challegram.ui.Tgx101Stories.Handler h = org.thunderdog.challegram.ui.Tgx101Stories.handler.get();
            if (h != null && chat != null) h.openStoriesOf(chat.getChatId());
          }
          return true;
        }
        break;
      }
    }
    return super.onTouchEvent(e);
  }

  public TGChat getChat () {
    return chat;
  }

  // TGx101 (diag, 2026-11-15: one chat row redrew 86 times a second for 5 minutes in an idle list): which chat, and what
  // in its row can animate — the journal names the one that never stops
  @Override
  public String tgx101Describe () {
    if (chat == null) return "empty";
    return "chat " + chat.getChatId() + (chat.getEmojiStatus() != null ? ", has an emoji status" : "") + ", drawn " + tgx101Draws + "×" + (tgx101LastCaller != null ? ", asked by " + tgx101LastCaller : "") + tgx101ResetCallers();
  }

  private String tgx101ResetCallers () {
    tgx101Callers.clear();
    tgx101Draws = 0;
    tgx101LastCaller = null;
    return "";
  }

  private final java.util.HashMap<String, int[]> tgx101Callers = new java.util.HashMap<>();
  private String tgx101LastCaller;

  @Override
  public void invalidate () {
    super.invalidate();
    tgx101CountCaller("");
  }

  @Override
  public void invalidate (android.graphics.Rect dirty) {
    super.invalidate(dirty);
    tgx101CountCaller("rect ");
  }

  @Override
  public void invalidate (int l, int t, int r, int b) {
    super.invalidate(l, t, r, b);
    tgx101CountCaller("ltrb ");
  }

  @Override
  public void invalidateDrawable (@androidx.annotation.NonNull android.graphics.drawable.Drawable drawable) {
    super.invalidateDrawable(drawable);
    tgx101CountCaller("drawable ");
  }

  @Override
  public void postInvalidateOnAnimation () {
    super.postInvalidateOnAnimation();
    tgx101CountCaller("onAnimation ");
  }

  private int tgx101Draws;

  private void tgx101CountCaller (String kind) {
    // diag: who asks this row to redraw, counted by caller (two frames of the stack below this one)
    // (journal 2026-12-29, Lenovo S820): up to 150 ms of a closing window went into this counting itself on an old phone
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG && android.os.Build.VERSION.SDK_INT >= 26 && tgx101Callers.size() < 32) {
      StackTraceElement[] st = new Throwable().getStackTrace();
      StringBuilder b = new StringBuilder(kind);
      for (int i = 2; i < Math.min(st.length, 5); i++) {
        if (b.length() > 0) b.append(" < ");
        b.append(st[i].getClassName().replace("org.thunderdog.challegram.", "")).append('.').append(st[i].getMethodName()).append(':').append(st[i].getLineNumber());
      }
      String k = b.toString();
      int[] c = tgx101Callers.get(k);
      if (c == null) tgx101Callers.put(k, c = new int[1]);
      c[0]++;
      StringBuilder all = new StringBuilder();
      for (java.util.Map.Entry<String, int[]> e : tgx101Callers.entrySet()) {
        if (all.length() > 0) all.append(" ; ");
        all.append(e.getValue()[0]).append("× ").append(e.getKey());
      }
      tgx101LastCaller = all.toString();
    }
  }

  public long getChatId () {
    return chat != null ? chat.getChatId() : 0;
  }

  public void invalidateTypingPart (boolean onlyIcon) {
    invalidate(); // TODO invalidate only needed part
  }

  @Override
  public void onPreferenceChanged(Tdlib tdlib, long key, boolean value) {
    if (chat != null && chat.isArchive() && key == TdlibSettingsManager.PREFERENCE_HIDE_ARCHIVE) {
      isPinnedArchive.setValue(!value, true);
    }
  }

  private final BoolAnimator isPinnedArchive = new BoolAnimator(this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  @Override
  public boolean invalidateContent (Object cause) {
    if (this.chat == cause) {
      requestTextContent();
      requestEmojiStatus();
      requestReactionFiles();
      return true;
    }
    return false;
  }

  private final org.thunderdog.challegram.data.Tgx101Peek.Painter tgx101PeekAvatar = new org.thunderdog.challegram.data.Tgx101Peek.Painter();
  private final org.thunderdog.challegram.data.Tgx101Peek.Painter tgx101PeekTitle = new org.thunderdog.challegram.data.Tgx101Peek.Painter();
  private final org.thunderdog.challegram.data.Tgx101Peek.Painter tgx101PeekText = new org.thunderdog.challegram.data.Tgx101Peek.Painter();

  private org.thunderdog.challegram.data.AvatarPlaceholder tgx101Placeholder;
  private long tgx101PlaceholderChatId;
  private int tgx101PlaceholderSize;

  /**
   * TGx101 (user 2026-11-19 «опять пропадают аватарки, этому багу уже 3 месяца», screenshot: a row with nothing at all where
   * the avatar is, and no journal line): the letters were drawn under a photo only when they were asked for along with it —
   * for chats with a photo they mostly aren't, so a photo that didn't come or came in invisible left an empty place. Until
   * the photo is drawn in full the chat's letters lie under it; a whole photo covers them
   */
  private void tgx101LettersUnderPhoto (Canvas c) {
    if (chat == null || avatarReceiver.isEmpty()) return;
    if (!avatarReceiver.tgx101PhotoMissing() && avatarReceiver.tgx101PhotoVisibility() >= 1f) return;
    tgx101PeekPlaceholder().draw(c, avatarReceiver.centerX(), avatarReceiver.centerY(), 1f, avatarReceiver.getWidth() / 2f);
  }

  /** The avatar's stand-in where there is no blur, made once per chat */
  private org.thunderdog.challegram.data.AvatarPlaceholder tgx101PeekPlaceholder () {
    long chatId = chat.getChatId();
    if (chatId == org.thunderdog.challegram.data.TGChat.TGX101_STORAGE_ID) chatId = tdlib.selfChatId(); // not a real chat (crash log 2026-10-25)
    int size = avatarReceiver.getWidth();
    if (tgx101Placeholder == null || tgx101PlaceholderChatId != chatId || tgx101PlaceholderSize != size) {
      tgx101Placeholder = tdlib.chatPlaceholder(chatId, chat.getChat(), true, size / 2f / Screen.density(), this);
      tgx101PlaceholderChatId = chatId;
      tgx101PlaceholderSize = size;
    }
    return tgx101Placeholder;
  }

  // TGx101 (user video 2026-10-29 12:04: a chat row with an empty place for the avatar — no photo, no letters — until the
  // app was restarted), test builds: what the row asked for when it draws nothing there, once per chat
  private long tgx101AvatarReportedChatId, tgx101AvatarWaitChatId;

  private void tgx101CheckAvatar () {
    if (chat == null || tgx101AvatarReportedChatId == chat.getChatId()) return;
    if (avatarReceiver.tgx101PhotoMissing() && tgx101AvatarWaitChatId != chat.getChatId()) {
      // a photo asked for that doesn't come: the letters stand in (AvatarReceiver.draw); the black box says if it lasts
      final long chatId = tgx101AvatarWaitChatId = chat.getChatId();
      postDelayed(() -> {
        if (chat != null && chat.getChatId() == chatId && tgx101AvatarReportedChatId != chatId && avatarReceiver.tgx101PhotoMissing()) {
          tgx101AvatarReportedChatId = chatId;
          org.thunderdog.challegram.Tgx101Diag.mark("chat row: photo of chat " + chatId + " didn't come in 2 s (asked for chat " + avatarReceiver.getRequestedChatId() + ") — letters drawn instead");
        }
      }, 2000);
    }
    // (user 2026-11-16 21:31, group «MacBook МакБук»: the avatar's place empty — not one pixel but the row's own — and
    // nothing in the journal: a photo counted as loaded, drawn invisible) — a loaded photo still near-transparent 2 s on
    if (avatarReceiver.tgx101PhotoVisibility() < .05f && tgx101AvatarWaitChatId != -chat.getChatId()) {
      final long chatId = chat.getChatId();
      tgx101AvatarWaitChatId = -chatId;
      postDelayed(() -> {
        if (chat != null && chat.getChatId() == chatId && tgx101AvatarReportedChatId != chatId && avatarReceiver.tgx101PhotoVisibility() < .05f) {
          tgx101AvatarReportedChatId = chatId;
          org.thunderdog.challegram.Tgx101Diag.mark("chat row: photo of chat " + chatId + " loaded but drawn invisible for 2 s — " + avatarReceiver.tgx101PhotoState());
        }
      }, 2000);
    }
    boolean empty = avatarReceiver.isEmpty();
    if (!empty && (chat.getAvatarPlaceholder() != null || avatarReceiver.getRequestedChatId() == chat.getChatId())) return;
    tgx101AvatarReportedChatId = chat.getChatId();
    org.thunderdog.challegram.Tgx101Diag.mark("chat row: avatar " + (empty ? "not asked for" : "asked for chat " + avatarReceiver.getRequestedChatId()) + " in row of chat " + chat.getChatId() + " (placeholder " + (chat.getAvatarPlaceholder() != null) + ")");
  }

  /** «Не подглядывай!» without blur: a rounded plate where a line of text is, as a hidden spoiler */
  private static void tgx101Plate (Canvas c, int left, int top, int right, int lineHeight) {
    if (right <= left) return;
    float inset = lineHeight * .18f;
    RectF rect = Paints.getRectF();
    rect.set(left, top + inset, right, top + lineHeight - inset);
    float radius = rect.height() / 2f;
    c.drawRoundRect(rect, radius, radius, Paints.fillingPaint(ColorUtils.alphaColor(.4f, Theme.textDecentColor())));
  }

  private void tgx101DrawTextPlates (Canvas c, int chatListMode) {
    int left = getLeftPadding(chatListMode);
    int textTop = getTextTop(chatListMode);
    Text prefix = chat.getPrefix();
    if (prefix != null) {
      tgx101Plate(c, left, textTop, left + prefix.getWidth(), prefix.getLineHeight());
    }
    Text text = chat.getText();
    if (text == null) return;
    if (chatListMode != Settings.CHAT_MODE_2LINE) {
      if (prefix != null) {
        textTop += prefix.getNextLineHeight();
      } else if (text.getLineCount() == 1) {
        textTop += getSingleLineOffset(chatListMode);
      }
    }
    int lineHeight = text.getLineHeight();
    for (int i = 0; i < text.getLineCount(); i++) {
      // the first line from the left edge: the icons and «Who:» before it hide under the same plate
      tgx101Plate(c, left, textTop + lineHeight * i, chat.getTextLeft() + text.getLineWidth(i), lineHeight);
    }
  }

  /** The last message (and «typing…»), drawn apart so «Не подглядывай!» can blur it */
  private void tgx101DrawText (Canvas c, int chatListMode, boolean rtl, int viewWidth) {
    TdlibStatusManager.Helper status = chat.statusHelper();
    TdlibStatusManager.ChatState state = status != null ? status.drawingState() : null;
    float statusVisibility = state != null ? state.visibility() : 0f;
    float textAlpha = 1f - statusVisibility;
    if (textAlpha > 0f) {
      final int dy = (int) (Screen.dp(14f) * statusVisibility);
      final boolean needRestore = dy != 0;
      final int saveCount;
      if (needRestore) {
        saveCount = Views.save(c);
        c.translate(0, dy);
      } else {
        saveCount = -1;
      }

      int textTop = getTextTop(chatListMode);
      Text prefix = chat.getPrefix();
      if (prefix != null) {
        int titleColor = ColorUtils.alphaColor(textAlpha, chat.showDraft() ? Theme.textRedColor() : Theme.textAccentColor());
        prefix.draw(c, getLeftPadding(chatListMode), textTop, null, textAlpha);
      }
      Text text = chat.getText();
      if (text != null) {
        if (chatListMode != Settings.CHAT_MODE_2LINE) {
          if (prefix != null) {
            textTop += prefix.getNextLineHeight();
          } else if (text.getLineCount() == 1) {
            textTop += getSingleLineOffset(chatListMode);
          }
        }
        IntList prefixIcons = chat.getTextIconIds();
        if (prefixIcons != null) {
          int x = chat.getTextLeft();
          for (int i = 0; i < prefixIcons.size(); i++) {
            Paint paint = PorterDuffPaint.get(chat.getTextIconColorId(), textAlpha);
            int iconId = prefixIcons.get(i);
            Drawable d = getSparseDrawable(iconId, ColorId.NONE);
            int y = textTop + text.getLineHeight(false) / 2 - d.getMinimumHeight() / 2;
            if (iconId == R.drawable.baseline_camera_alt_16) {
              y += Screen.dp(.5f);
            }
            Drawables.drawRtl(c, d, x, y, paint, viewWidth, rtl);
            x += Screen.dp(18f); //  + d.getMinimumWidth();

          }
        }

        Text tgx101Inline = chat.tgx101GetInlinePrefix();
        if (tgx101Inline != null) tgx101Inline.draw(c, getLeftPadding(chatListMode), textTop, null, textAlpha);
        text.draw(c, chat.getTextLeft(), textTop, null, textAlpha, textMediaReceiver);
      }

      if (needRestore) {
        Views.restore(c, saveCount);
      }
    }
    if (statusVisibility > 0f) {
      Text text = status.drawingText();
      if (text != null) {
        float top = getTextTop(chatListMode) - Screen.dp(14f) * textAlpha;
        if (chatListMode != Settings.CHAT_MODE_2LINE && text.getLineCount() == 1) {
          top += getSingleLineOffset(chatListMode);
        }
        DrawAlgorithms.drawStatus(c, state, rtl ? viewWidth - getLeftPadding(chatListMode) : getLeftPadding(chatListMode), top + text.getLineHeight() / 2f, ColorUtils.alphaColor(statusVisibility, text.getTextColor()), this, statusVisibility == 1f ? ColorId.textLight : ColorId.NONE);
        int x = getLeftPadding(chatListMode);
        text.draw(c, x, (int) top, null, statusVisibility);
      }
    }

  }

  private Drawable tgx101Pin;
  public static final float TGX101_FLAT_TRIM = 6f;
  private final android.graphics.RectF tgx101TagRect = new android.graphics.RectF();

  /** TGx101: the folder tags at the end of the title line, just before the time */
  private void tgx101DrawTags (Canvas c, int chatListMode, boolean rtl, int viewWidth) {
    String[] tags = chat.tgx101Tags();
    int[] widths = chat.tgx101TagWidths();
    if (tags == null || widths == null) return;
    android.text.TextPaint p = TGChat.tgx101TagPaint();
    int[] colors = chat.tgx101TagColors();
    // under the text, from the left, as on the reference
    float left = getLeftPadding(chatListMode);
    float h = Screen.dp(16f);
    float cy = getMeasuredHeight() - Screen.dp(12f);
    boolean dark = Theme.isDark();
    for (int i = 0; i < tags.length; i++) {
      int color = colors != null && i < colors.length ? colors[i] : Theme.getColor(ColorId.textNeutral);
      float right = left + widths[i];
      float l = rtl ? viewWidth - right : left, r = rtl ? viewWidth - left : right;
      tgx101TagRect.set(l, cy - h / 2f, r, cy + h / 2f);
      c.drawRoundRect(tgx101TagRect, Screen.dp(4f), Screen.dp(4f), Paints.fillingPaint(ColorUtils.alphaColor(dark ? .22f : .16f, color)));
      p.setColor(dark ? ColorUtils.fromToArgb(color, 0xffffffff, .25f) : color);
      c.drawText(tags[i], tgx101TagRect.left + Screen.dp(6f), cy - (p.ascent() + p.descent()) / 2f, p);
      left = right + Screen.dp(4f);
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    tgx101Draws++;
    if (chat == null) {
      return;
    }
    if (org.thunderdog.challegram.Tgx101ScrollWatch.on()) { // TGx101: scroll measure (diagnostics builds)
      long at = System.nanoTime();
      tgx101Draw(c);
      org.thunderdog.challegram.Tgx101ScrollWatch.drawn(System.nanoTime() - at);
    } else {
      tgx101Draw(c);
    }
  }

  private void tgx101Draw (Canvas c) {

    final int chatListMode = getChatListMode();

    boolean rtl = Lang.rtl();
    int viewWidth = getMeasuredWidth();

    if (isDragging) {
      c.drawColor(ColorUtils.alphaColor(.8f, Theme.fillingColor()));
    }

    c.drawText(chat.getTime(), (rtl ? viewWidth - chat.getTimeLeft() - chat.getTimeWidth() : chat.getTimeLeft()), getTitleTop(chatListMode), timePaint);
    if (chat.tgx101ShowPin()) {
      // TGx101 (user 2026-11-26 «привести к эталону»): a small pin just left of the time
      if (tgx101Pin == null) tgx101Pin = Drawables.get(getResources(), R.drawable.deproko_baseline_pin_24);
      if (tgx101Pin != null) {
        int size = Screen.dp(14f);
        float cx = chat.getTimeLeft() - Screen.dp(3f) - size / 2f;
        if (rtl) cx = viewWidth - cx;
        float cy = getTitleTop(chatListMode) - Screen.dp(4.5f);
        tgx101Pin.setBounds((int) (cx - size / 2f), (int) (cy - size / 2f), (int) (cx + size / 2f), (int) (cy + size / 2f));
        tgx101Pin.setColorFilter(Paints.getColorFilter(Theme.getColor(ColorId.iconLight)));
        tgx101Pin.draw(c);
      }
    }
    tgx101DrawTags(c, chatListMode, rtl, viewWidth);

    Text title = chat.getTitle();
    if (title != null) {
      int titleX = getLeftPadding(chatListMode);
      int titleTop = getTitleTop2(chatListMode);
      if (chat.isSecretChat()) {
        Drawable d = Icons.getSecureDrawable();
        Icons.drawBitmapRtl(
          c,
          R.drawable.deproko_baseline_lock_24,
          titleX - Screen.dp(7f),
          titleTop + title.getHeight() / 2 - d.getMinimumHeight() / 2,
          Paints.getGreenPorterDuffPaint(),
          viewWidth,
          rtl
        );
        titleX += Screen.dp(14f);
      }

      final int tx = titleX;
      int peek = org.thunderdog.challegram.data.Tgx101Peek.strengthFor(chat.getChatId(), org.thunderdog.challegram.data.Tgx101Peek.PART_TITLE);
      int spread = Screen.dp(6f);
      if (peek <= 0) {
        title.draw(c, tx, titleTop); // TGx101 (Android 4 GC logs): no lambdas per row per frame when nothing is hidden
      } else {
        tgx101PeekTitle.draw(c, tx - spread, titleTop - spread, tx + title.getWidth() + spread, titleTop + title.getHeight() + spread, peek, cc -> title.draw(cc, tx, titleTop),
          cc -> tgx101Plate(cc, tx, titleTop, tx + title.getWidth(), title.getHeight()));
      }
    }

    EmojiStatusHelper.EmojiStatusDrawable emojiStatus = chat.getEmojiStatus();
    if (emojiStatus != null) {
      emojiStatus.draw(c, chat.getEmojiStatusLeft(), getTitleTop2(chatListMode) + EmojiStatusHelper.tgx101LowerFor((chatListMode == Settings.CHAT_MODE_3LINE ? 16f : 17f) * textScale()), 1f, emojiStatusReceiver);
    }

    if (chat.tgx101Role() != null && title != null) {
      android.text.TextPaint p = TGChat.tgx101TagPaint();
      float l = chat.tgx101RoleLeft(), w = chat.tgx101RoleWidth(), h = Screen.dp(17f);
      if (rtl) l = viewWidth - l - w;
      float cy = getTitleTop2(chatListMode) + title.getHeight() / 2f;
      int color = Theme.getColor(ColorId.textNeutral);
      tgx101TagRect.set(l, cy - h / 2f, l + w, cy + h / 2f);
      c.drawRoundRect(tgx101TagRect, Screen.dp(5f), Screen.dp(5f), Paints.fillingPaint(ColorUtils.alphaColor(Theme.isDark() ? .2f : .13f, color)));
      p.setColor(color);
      c.drawText(chat.tgx101Role(), l + Screen.dp(6f), cy - (p.ascent() + p.descent()) / 2f, p);
    }

    if (chat.showVerify()) {
      Icons.drawBitmapRtl(
        c,
        R.drawable.deproko_baseline_verify_chat_24,
        chat.getVerifyLeft(),
        getMuteTop(chatListMode),
        Paints.getVerifyPaint(),
        viewWidth,
        rtl
      );
    }

    if ((chat.showScam() || chat.showFake()) && chat.getChatMark() != null) {
      int additionalPadding = Screen.dp(4f);

      int chatMarkLeft = chat.getVerifyLeft() + Screen.dp(10f);
      int chatMarkY = getTitleTop2(chatListMode) + Screen.dp(0.5f);

      RectF rct = Paints.getRectF();
      rct.set(chatMarkLeft - additionalPadding, chatMarkY, chatMarkLeft + chat.getChatMark().getWidth() + additionalPadding, chatMarkY + chat.getChatMark().getLineHeight(true));
      c.drawRoundRect(rct, Screen.dp(2f), Screen.dp(2f), Paints.getProgressPaint(Theme.getColor(ColorId.textNegative), Screen.dp(1.5f)));

      chat.getChatMark().draw(c, chatMarkLeft, chatMarkY + Screen.dp(1f));
    }

    if (chat.showMute()) {
      Icons.drawBitmapRtl(
        c,
        R.drawable.deproko_baseline_notifications_off_24,
        chat.getMuteLeft(),
        getMuteTop(chatListMode),
        Paints.getChatsMutePaint(),
        viewWidth,
        rtl
      );
    }

    if (chat.isSending()) {
      int x = chat.getChecksRight() - Screen.dp(10f) - Screen.dp(Icons.CLOCK_SHIFT_X);
      Icons.drawBitmapRtl(
        c,
        R.drawable.deproko_baseline_clock_24,
        x,
        getClockTop(chatListMode) - Screen.dp(Icons.CLOCK_SHIFT_Y),
        Paints.getIconLightPorterDuffPaint(),
        viewWidth,
        rtl
      );
    } else {
      int x = chat.getChecksRight();
      int y = getClockTop(chatListMode);
      if (chat.isOutgoing() && !chat.isSelfChat()) {
        if (chat.showViews()) {
          y -= Screen.dp(.5f);
        } else if (chat.isUnread()) {
          x += Screen.dp(4f);
        }
        if (chat.showViews()) {
          chat.getViewCounter().draw(c, x + Screen.dp(3f), y + Screen.dp(14f) / 2f, Gravity.RIGHT, 1f, this, ColorId.ticksRead);
          x -= chat.getViewCounter().getScaledWidth(Screen.dp(3));
        } else {
          int iconX = x - Screen.dp(Icons.TICKS_SHIFT_X) - Screen.dp(14f);
          boolean unread = chat.isUnread();
          Icons.drawBitmapRtl(
            c,
            unread ?
              R.drawable.deproko_baseline_check_single_24 :
              R.drawable.deproko_baseline_check_double_24,
            iconX,
            y - Screen.dp(Icons.TICKS_SHIFT_Y),
            unread ? Paints.getTicksPaint() : Paints.getTicksReadPaint(),
            viewWidth,
            rtl
          );
          x -= Screen.dp(24 - 8 + 3);
        }
      }
      if (chat.needDrawReactionsPreview()) {
        chat.getReactionsCounterDrawable().draw(c, x - chat.getReactionsWidth(), y + Screen.dp(6f));
      }
    }

    Counter counter = chat.getCounter();
    float counterRight = viewWidth - getRightPadding();
    float counterRadius = getCounterRadius();
    float counterCenterY = getCounterTop(chatListMode);
    counter.draw(c, counterRight - counterRadius, counterCenterY, Gravity.RIGHT, 1f);
    counterRight -= counter.getScaledWidth(getTimePaddingLeft());

    Counter mentionCounter = chat.getMentionCounter();
    mentionCounter.draw(c, counterRight - counterRadius, counterCenterY, Gravity.RIGHT, 1f, this, ColorId.badgeText);
    counterRight -= mentionCounter.getScaledWidth(getTimePaddingLeft());

    Counter reactionCounter = chat.getReactionsCounter();
    reactionCounter.draw(c, counterRight - counterRadius, counterCenterY, Gravity.RIGHT, 1f, this, chat.notificationsEnabled() ? ColorId.badgeText : ColorId.badgeMutedText);
    counterRight -= reactionCounter.getScaledWidth(getTimePaddingLeft());

    int peekText = org.thunderdog.challegram.data.Tgx101Peek.strengthFor(chat.getChatId(), org.thunderdog.challegram.data.Tgx101Peek.PART_TEXT);
    if (peekText <= 0) {
      tgx101DrawText(c, chatListMode, rtl, viewWidth);
    } else {
      tgx101PeekText.draw(c, getLeftPadding(chatListMode) - Screen.dp(8f), getTextTop(chatListMode) - Screen.dp(8f), viewWidth, getMeasuredHeight(), peekText, cc -> tgx101DrawText(cc, chatListMode, rtl, viewWidth),
        cc -> tgx101DrawTextPlates(cc, chatListMode));
    }

    int peekAvatar = org.thunderdog.challegram.data.Tgx101Peek.strengthFor(chat.getChatId(), org.thunderdog.challegram.data.Tgx101Peek.PART_AVATAR);
    avatarReceiver.forceAllowOnline(!isSelected.getValue(), 1f - isSelected.getFloatValue());
    layoutReceiver();
    int spread = Screen.dp(10f);
    if (org.thunderdog.challegram.BuildConfig.TGX101_DIAG) tgx101CheckAvatar(); // the blurred («Не подглядывай!») rows too
    if (peekAvatar <= 0) {
      if (avatarReceiver.needPlaceholder()) {
        avatarReceiver.drawPlaceholder(c);
      } else {
        tgx101LettersUnderPhoto(c);
      }
      avatarReceiver.draw(c);
      tgx101DrawStoryRing(c);
      tgx101DrawCake(c);
    } else
    tgx101PeekAvatar.draw(c, avatarReceiver.getLeft() - spread, avatarReceiver.getTop() - spread, avatarReceiver.getRight() + spread, avatarReceiver.getBottom() + spread, peekAvatar, cc -> {
      if (avatarReceiver.needPlaceholder()) {
        avatarReceiver.drawPlaceholder(cc);
      } else {
        tgx101LettersUnderPhoto(cc);
      }
      avatarReceiver.draw(cc);
      tgx101DrawStoryRing(cc);
      tgx101DrawCake(cc);
    }, cc -> {
      // the chat's letters on its colour, as a chat with no photo (user 2026-10-22 «буквы пусть будут»)
      tgx101PeekPlaceholder().draw(cc, avatarReceiver.centerX(), avatarReceiver.centerY(), 1f, avatarReceiver.getWidth() / 2f);
      tgx101DrawStoryRing(cc);
    });

    DrawAlgorithms.drawIcon(c, avatarReceiver, 315f, chat.getScheduleAnimator().getFloatValue(), Theme.fillingColor(), getSparseDrawable(R.drawable.baseline_watch_later_10, ColorId.badgeMuted), PorterDuffPaint.get(ColorId.badgeMuted, chat.getScheduleAnimator().getFloatValue()));
    DrawAlgorithms.drawSimplestCheckBox(c, avatarReceiver, isSelected.getFloatValue());
  }

  @Override
  public boolean isMediaGroup () {
    return chat != null && chat.isMediaGroup();
  }

  @Override
  public List<TdApi.Message> getVisibleMediaGroup () {
    return chat != null ? chat.getVisibleMediaGroup() : null;
  }

  @Override
  public TdApi.Message getVisibleMessage () {
    return chat != null ? chat.getVisibleMessage() : null;
  }

  @Override
  public int getVisibleMessageFlags () {
    return TdlibMessageViewer.Flags.NO_SENSITIVE_SCREENSHOT_NOTIFICATION | (chat != null && chat.needRefreshInteractionInfo() ? TdlibMessageViewer.Flags.REFRESH_INTERACTION_INFO : 0);
  }
}