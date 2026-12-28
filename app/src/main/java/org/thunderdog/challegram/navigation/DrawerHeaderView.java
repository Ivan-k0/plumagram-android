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
 * File created on 09/05/2015 at 12:47
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.FillingDrawable;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.dialogs.ChatView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.AvatarPlaceholder;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.telegram.GlobalAccountListener;
import org.thunderdog.challegram.telegram.GlobalCountersListener;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibBadgeCounter;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.ui.EmojiStatusSelectorEmojiPage;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.EmojiStatusHelper;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;
import org.thunderdog.challegram.widget.ExpanderView;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ScrimUtil;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ClickHelper;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;

public class DrawerHeaderView extends View implements Destroyable, GlobalAccountListener, GlobalCountersListener, FactorAnimator.Target, ClickHelper.Delegate, TGLegacyManager.EmojiLoadListener {
  private static final int DRAWER_ALPHA = 90;

  // private final TextPaint namePaint, phonePaint;
  private DoubleImageReceiver receiver;
  private DoubleImageReceiver receiver2;

  private DrawerController parent;

  private final Drawable gradient;
  private final ExpanderView expanderView;
  private final ClickHelper clickHelper;
  private TdlibAccount currentAccount;

  public DrawerHeaderView (Context context, DrawerController parent) {
    super(context);

    this.parent = parent;

    clickHelper = new ClickHelper(this);
    clickHelper.setNoSound(true);

    gradient = ScrimUtil.makeCubicGradientScrimDrawable(0xff000000, 2, Gravity.BOTTOM, false);
    gradient.setAlpha(DRAWER_ALPHA);

    expanderView = new ExpanderView(this);

    /// setTextColor(Theme.getColor(parent.getHeaderTextColorId()));
    this.receiver = new DoubleImageReceiver(this, 1);
    this.receiver2 = new DoubleImageReceiver(this, 1);
    this.receiver2.setAnimationDisabled(true);
    this.receiver.setRadius(0);
    this.receiver2.setRadius(0);

    TdlibAccount account = TdlibManager.instance().currentAccount();
    TdlibManager.instance().global().addAccountListener(this);
    TdlibManager.instance().global().addCountersListener(this);
    updateCounter();
    setUser(account);

    TGLegacyManager.instance().addEmojiListener(this);

    // TGx101 (user 2026-12-02, recorded next to the reference, variant 3: «у них однозначно лучше выглядит профиль, и отступы,
    // где фото и имя, тоже правильнее»): the header is the drawer itself — no coloured plate; the texts and the buttons
    // take the drawer's colours. ColorId.filling, the list's own colour: ColorId.drawer is a translucent tint meant to be
    // composited under the old coloured plate, alone the chats showed through it (user 2026-12-02 screenshot, dark theme)
    ViewUtils.setBackground(this, TGX101_LIGHT ? new FillingDrawable(ColorId.filling) : new FillingDrawable(ColorId.headerBackground) {
      @Override
      protected int getFillingColor () {
        return ColorUtils.compositeColor(super.getFillingColor(), Theme.getColor(ColorId.drawer));
      }
    });
  }

  public boolean onEmojiStatusClick (View v, EmojiStatusHelper emojiStatusHelper) {
    int[] pos = new int[2];
    getLocationOnScreen(pos);
    EmojiStatusSelectorEmojiPage.Wrapper c = new EmojiStatusSelectorEmojiPage.Wrapper(parent.context, currentAccount.tdlib(), parent, new EmojiStatusSelectorEmojiPage.AnimationsEmojiStatusSetDelegate() {
      @Override
      public void onAnimationStart () {
        emojiStatusHelper.setIgnoreDraw(true);
        // emojiStatusHelper.clear();
        invalidate();
      }

      @Override
      public void onAnimationEnd () {
        emojiStatusHelper.setIgnoreDraw(false);
        invalidate();
      }

      @Override
      public int getDestX () {
        return pos[0] + emojiStatusHelper.getLastDrawX() + Screen.dp(12);
      }

      @Override
      public int getDestY () {
        return pos[1] + emojiStatusHelper.getLastDrawY() + Screen.dp(12);
      }
    });
    c.show();
    return false;
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    invalidate();
  }

  static final boolean TGX101_LIGHT = true;

  private int getTextColor (float factor) {
    if (TGX101_LIGHT) return Theme.getColor(ColorId.text); // drawerText is white, for the old plate: the name vanished on a light theme
    return ColorUtils.fromToArgb(ColorUtils.compositeColor(Theme.headerTextColor(), Theme.getColor(ColorId.drawerText)), Theme.getColor(ColorId.white), factor);
  }

  private long getMediaTextComplexColor (float factor) {
    if (factor == 1f) {
      return Theme.newComplexColor(true, ColorId.white);
    } else {
      return TGX101_LIGHT ? Theme.newComplexColor(true, ColorId.iconActive) : Theme.newComplexColor(false, getTextColor(factor));
    }
  }

  // Clicks


  public ExpanderView getExpanderView () {
    return expanderView;
  }

  // TGx101 (user 2026-11-20 «в боковом меню в профиль можно попасть, нажав на аватарку»): the avatar opens one's profile
  private boolean tgx101OnAvatar (float x, float y) {
    float rad = Screen.dp(TGX101_ROUND ? 36f : 32f);
    int r = (int) rad + Screen.dp(8f);
    float cx = org.thunderdog.challegram.core.Lang.rtl() ? getMeasuredWidth() - contentLeft() - rad : contentLeft() + rad;
    float cy = avatarTop() + rad;
    if (Math.abs(x - cx) <= r && Math.abs(y - cy) <= r) return true;
    // the name and the @username under the avatar, left of the accounts' arrow
    float top = Screen.dp(92f) + HeaderView.getTopOffset(), bottom = Screen.dp(140f) + HeaderView.getTopOffset();
    boolean rtl = org.thunderdog.challegram.core.Lang.rtl();
    return TGX101_ROUND && y >= top && y <= bottom && (rtl ? x > Screen.dp(60f) : x < getMeasuredWidth() - Screen.dp(60f));
  }

  @Override
  public boolean needClickAt (View view, float x, float y) {
    return tgx101OnTheme(x, y) || tgx101OnAvatar(x, y) || y >= getMeasuredHeight() - Screen.dp(54f);
  }

  @Override
  public void onClickAt (View view, float x, float y) {
    org.thunderdog.challegram.Tgx101Diag.mark("drawer header: tap at " + Math.round(x) + "," + Math.round(y) + (tgx101OnTheme(x, y) ? " on the day / night switch" : tgx101OnAvatar(x, y) ? " on the avatar" : ""));
    if (tgx101OnTheme(x, y)) {
      ViewUtils.onClick(this);
      org.thunderdog.challegram.theme.ThemeManager.instance().toggleNightMode();
      invalidate();
      return;
    }
    if (tgx101OnAvatar(x, y) && (TGX101_ROUND || y < getMeasuredHeight() - Screen.dp(54f))) {
      ViewUtils.onClick(this);
      org.thunderdog.challegram.BaseActivity context = org.thunderdog.challegram.tool.UI.getContext(getContext());
      org.thunderdog.challegram.telegram.Tdlib tdlib = context.currentTdlib();
      long me = tdlib.myUserId();
      if (me != 0) {
        parent.close(0f, () -> {
          ViewController<?> current = context.navigation().getCurrentStackItem();
          if (current != null) tdlib.ui().openPrivateProfile(current, me, null);
        });
      }
      return;
    }
    if (y >= getMeasuredHeight() - Screen.dp(54f)) {
      ViewUtils.onClick(this);
      parent.setShowAccounts(expanderView.toggleExpanded());
    }
  }

  private EmojiStatusHelper findActiveEmojiStatusHelper () {
    return displayInfoFuture != null ? displayInfoFuture.emojiStatusHelper : displayInfo != null ? displayInfo.emojiStatusHelper : null;
  }

  @Override
  public boolean onTouchEvent (MotionEvent event) {
    EmojiStatusHelper emojiStatus = findActiveEmojiStatusHelper();
    return (emojiStatus != null && emojiStatus.onTouchEvent(this, event)) || clickHelper.onTouchEvent(this, event);
  }

  // Other

  @Override
  public void performDestroy () {
    TdlibManager.instance().global().removeAccountListener(this);
    TdlibManager.instance().global().removeCountersListener(this);
    TGLegacyManager.instance().removeEmojiListener(this);
    if (displayInfoFuture != null) {
      displayInfoFuture.performDestroy();
      displayInfoFuture = null;
    }
    if (displayInfo != null) {
      displayInfo.performDestroy();
      displayInfo = null;
    }
  }

  @Override
  public void onTotalUnreadCounterChanged (@NonNull TdApi.ChatList chatList, boolean isReset) {
    updateCounter();
  }

  public void updateCounter () {
    TdlibBadgeCounter counter = TdlibManager.instance().getTotalUnreadBadgeCounter(TdlibManager.instance().currentAccount().id);
    expanderView.setUnreadCount(counter.getCount(), counter.isMuted(), parent.getShowFactor() > 0f);
  }

  @Override
  public void onAccountProfileChanged (TdlibAccount account, TdApi.User profile, boolean isCurrent, boolean isLoaded) {
    if (displayInfo != null && displayInfo.compareTo(account, false)) {
      setUser(account);
    }
  }

  @Override
  public void onAccountProfilePhotoChanged (TdlibAccount account, boolean big, boolean isCurrent) {
    if (displayInfo != null && displayInfo.compareTo(account, false)) {
      setUser(account);
    }
  }

  @Override
  public void onAccountProfileEmojiStatusChanged (TdlibAccount account, boolean isCurrent) {
    if (displayInfo != null && displayInfo.compareTo(account, false)) {
      setUser(account);
    }
  }

  @Override
  public void onAccountSwitched (TdlibAccount newAccount, TdApi.User profile, int reason, TdlibAccount oldAccount) {
    setUser(newAccount);
    updateCounter();
  }

  private static int contentLeft () {
    return Screen.dp(16f);
  }

  private static int avatarTop () {
    return Screen.dp(17f) + HeaderView.getTopOffset();
  }

  private static int lettersTop () {
    return Screen.dp(57f) + HeaderView.getTopOffset();
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    int bottom = getMeasuredHeight();
    int top = bottom - Screen.dp(72f);
    int right = getMeasuredWidth();
    Rect rect = gradient.getBounds();
    if (rect.top != top || rect.bottom != bottom || rect.right != right) {
      gradient.setBounds(0, top, right, bottom);
    }
  }

  private DisplayInfo displayInfo;

  private static class DisplayInfo implements TextColorSet, Destroyable {
    private final DrawerHeaderView context;
    private final TdlibAccount account;

    private final long userId;
    private final String name, phone;
    private ImageFile avatar, avatarFull;
    private final AvatarPlaceholder avatarPlaceholder;
    private final EmojiStatusHelper emojiStatusHelper;

    @Override
    public void performDestroy () {
      if (emojiStatusHelper != null) {
        emojiStatusHelper.performDestroy();
      }
    }

    private void setAvatar () {
      ImageFile imageFile = account.getAvatarFile(false);
      if (imageFile != null) {
        avatar = ImageFile.copyOf(imageFile);
        avatar.setSize(ChatView.getDefaultAvatarCacheSize());
        avatar.setScaleType(ImageFile.CENTER_CROP);

        ImageFile bigFile = account.getAvatarFile(true);
        bigFile = ImageFile.copyOf(bigFile != null ? bigFile : imageFile);
        avatarFull = bigFile;
        avatarFull.setScaleType(ImageFile.CENTER_CROP);
        int drawerWidth = context.parent.getWidth();
        if (drawerWidth < 512) {
          avatarFull.setSize(drawerWidth);
        }
      } else {
        avatar = avatarFull = null;
      }
    }

    public DisplayInfo (DrawerHeaderView context, TdlibAccount account, @Nullable EmojiStatusHelper statusHelper) {
      this.context = context;
      this.account = account;

      this.emojiStatusHelper = statusHelper;
      if (statusHelper != null) {
        statusHelper.updateEmoji(account, this, R.drawable.baseline_premium_star_16, 16);
      }

      userId = account.getKnownUserId();
      if (account.hasUserInfo()) {
        name = account.getName();
        TdApi.Usernames usernames = account.getUsernames();
        if (TGX101_ROUND && usernames != null && usernames.activeUsernames != null && usernames.activeUsernames.length > 0) {
          phone = "@" + usernames.activeUsernames[0]; // (mockup «Шапка бокового меню» А): the @username under the name
        } else if (Settings.instance().needHidePhoneNumber()) {
          phone = ""; // TGx101 (like moeGramX): MagiX → hide the phone number — nothing under the name
        } else {
          phone = Strings.formatPhone(account.getPhoneNumber());
        }
      } else {
        name = Lang.getString(R.string.LoadingUser);
        phone = Lang.getString(R.string.LoadingPhone);
      }
      avatarPlaceholder = new AvatarPlaceholder(32f, account.getAvatarPlaceholderMetadata(), null);
      setAvatar();
    }

    private int trimmedWidth;
    private Text trimmedName, trimmedPhone;

    public void trim (int width) {
      int availWidth = width - contentLeft() * 3 - Screen.dp(24);
      if (account.getUser() != null && account.getUser().isPremium) {
        availWidth -= Screen.dp(48);
      }
      if (availWidth <= 0) {
        return;
      }
      if (trimmedWidth == availWidth) {
        return;
      }
      this.trimmedWidth = availWidth;
      this.trimmedName = new Text.Builder(name, availWidth, Paints.robotoStyleProvider(TGX101_LIGHT ? 16 : 15), this).singleLine().allBold().build();
      this.trimmedPhone = TGX101_LIGHT
        ? new Text.Builder(phone, availWidth, Paints.robotoStyleProvider(14), () -> Theme.getColor(ColorId.textLight)).singleLine().build() // the @username in grey, as the reference
        : new Text.Builder(phone, availWidth, Paints.robotoStyleProvider(13), this).singleLine().allBold().build();
    }

    private static final int FLAG_EQUAL_NUMBERS = 1;
    private static final int FLAG_EQUAL_NAMES = 1 << 1;
    private static final int FLAG_EQUAL_STATUSES = 1 << 2;
    private int equalFlags;

    public void calculateDiff (DisplayInfo info) {
      int flags = 0;
      if (StringUtils.equalsOrBothEmpty(info.phone, this.phone))
        flags |= FLAG_EQUAL_NUMBERS;
      if (StringUtils.equalsOrBothEmpty(info.name, this.name))
        flags |= FLAG_EQUAL_NAMES;
      if (info.account.isPremium() && this.account.isPremium() && info.account.getEmojiStatusCustomEmojiId() == this.account.getEmojiStatusCustomEmojiId())
        flags |= FLAG_EQUAL_STATUSES;
      equalFlags = flags;
    }

    public boolean compareTo (TdlibAccount account, boolean checkUserId) {
      return account.isSameAs(this.account) && (!checkUserId || userId == account.getKnownUserId());
    }

    public static final int DRAW_MODE_REGULAR = 0;
    public static final int DRAW_MODE_IMAGES = 1;
    public static final int DRAW_MODE_TEXTS = 2;

    public void draw (DrawerHeaderView view, Canvas c, DoubleImageReceiver receiver, int viewWidth, int viewHeight, float factor, float avatarFactor, float avatarAlphaFactor, int drawMode, boolean rtl, int equalFlags, boolean drawEqual) {
      if (TGX101_ROUND) avatarFactor = 0f; // the photo stays a round avatar, it never fills the header
      int contentLeft = contentLeft();
      final int startRadius = Screen.dp(TGX101_ROUND ? 36f : 32f);
      final int startCx = rtl ? viewWidth - contentLeft - startRadius : view.getPaddingLeft() + contentLeft + startRadius; // on its side: beside the camera, over the name as before
      final int startCy = avatarTop() + startRadius;

      int targetCx = viewWidth / 2;
      int targetCy = viewHeight / 2;
      int targetRadius = viewWidth / 2 + viewWidth % 2;

      int radius = startRadius + (int) ((float) (targetRadius - startRadius) * avatarFactor);
      int cx = startCx + (int) ((float) (targetCx - startCx) * avatarFactor);
      int cy = startCy + (int) ((float) (targetCy - startCy) * avatarFactor);

      if (drawMode == DRAW_MODE_IMAGES || drawMode == DRAW_MODE_REGULAR) {
        final int cornerRadius = (int) ((float) startRadius * (1f - avatarFactor) * (TGX101_ROUND ? 1f : Theme.avatarRadiusDefault()));
        final int avatarAlpha = (int) (255f * avatarAlphaFactor);

        int left = cx - radius;
        int top = cy - radius;
        int right = cx + radius;
        int bottom = cy + radius;

        if (avatar == null) {
          if (avatarPlaceholder != null) {
            if (radius == cornerRadius) {
              avatarPlaceholder.draw(c, cx, cy, avatarAlphaFactor, radius);
            } else {
              RectF rectF = Paints.getRectF();
              rectF.set(left, top, right, bottom);
              c.drawRoundRect(rectF, cornerRadius, cornerRadius, Paints.fillingPaint(ColorUtils.alphaColor(avatarAlphaFactor, avatarPlaceholder.metadata.accentColor.getPrimaryColor())));
              avatarPlaceholder.draw(c, cx, cy, avatarAlphaFactor, radius, false);
            }
          }
        } else {
          if (avatarAlphaFactor > 0f) {
            receiver.setPaintAlpha(avatarAlphaFactor);
            receiver.setBounds(left, top, right, bottom);
            receiver.setRadius(cornerRadius);
            receiver.draw(c);
            receiver.restorePaintAlpha();
          } else {
            receiver.setRadius(0);
          }
          if (drawMode != DRAW_MODE_IMAGES) {
            if (avatarFactor != 1f) {
              c.save();
              c.clipRect(left, top, right, bottom);
            }
            int alpha = (int) ((float) DRAWER_ALPHA * avatarFactor);
            Drawables.setAlpha(context.gradient, alpha);
            context.gradient.draw(c);
            if (avatarFactor != 1f) {
              c.restore();
            }
          }
        }
      }
      int leftPadding = view.getPaddingLeft();
      if (drawMode == DRAW_MODE_TEXTS || drawMode == DRAW_MODE_REGULAR) {
        this.lastAvatarFactor = avatarFactor;
        if (trimmedName != null) {
          trimmedName.draw(c, contentLeft + leftPadding, contentLeft + leftPadding + trimmedName.getWidth(), 0,  Screen.dp(97f) + HeaderView.getTopOffset(), null, (equalFlags & FLAG_EQUAL_NAMES) != 0 ? (drawEqual ? 1f : 0f) : factor);
        }
        if (trimmedPhone != null) {
          trimmedPhone.draw(c, contentLeft + leftPadding, contentLeft + leftPadding + trimmedPhone.getWidth(), 0, Screen.dp(119f) + HeaderView.getTopOffset(), null, (equalFlags & FLAG_EQUAL_NUMBERS) != 0 ? (drawEqual ? 1f : 0f) : factor);
        }
        if (emojiStatusHelper != null) {
          if (TGX101_ROUND) {
            int nameEnd = contentLeft + leftPadding + (trimmedName != null ? trimmedName.getWidth() : 0);
            emojiStatusHelper.draw(c, nameEnd + Screen.dp(5f), Screen.dp(97f) + HeaderView.getTopOffset(), (equalFlags & FLAG_EQUAL_STATUSES) != 0 ? (drawEqual ? 1f : 0f) : factor);
          } else {
            emojiStatusHelper.draw(c, rtl ? Screen.dp(16 + 24 * 2) : viewWidth - Screen.dp(88), viewHeight - Screen.dp(18 + 24), (equalFlags & FLAG_EQUAL_STATUSES) != 0 ? (drawEqual ? 1f : 0f) : factor);
          }
        }
        /*c.drawText(trimmedName != null ? trimmedName : name.text, rtl ? (viewWidth - contentLeft - (trimmedName != null ? trimmedNameWidth : nameWidth)) : contentLeft, nameTop, context.namePaint(name.needFakeBold, avatarFactor, (equalFlags & FLAG_EQUAL_NAMES) != 0 ? (drawEqual ? 1f : 0f) : factor));
        c.drawText(trimmedPhone != null ? trimmedPhone : phone, rtl ? (viewWidth - contentLeft - (trimmedPhone != null ? trimmedPhoneWidth : phoneWidth)) : contentLeft, phoneTop, context.phonePaint(avatarFactor, (equalFlags & FLAG_EQUAL_NUMBERS) != 0 ? (drawEqual ? 1f : 0f) : factor));*/
      }
    }

    private float lastAvatarFactor;

    @Override
    public int defaultTextColor () {
      return context.getTextColor(lastAvatarFactor);
    }

    @Override
    public long mediaTextComplexColor () {
      return context.getMediaTextComplexColor(lastAvatarFactor);
    }
  }

  private DisplayInfo displayInfoFuture;
  private float futureFactor;

  private static final long SWITCH_DURATION = 240l;
  public static final long SWITCH_CLOSE_DURATION = 290l;

  private FactorAnimator animator;

  public synchronized void setUser (final TdlibAccount account) {
    boolean animate = parent.getShowFactor() > 0f && this.displayInfo != null /*&& !displayInfo.compareTo(account, true)*/;

    EmojiStatusHelper emojiStatusHelper;
    if (account.isPremium()) {
      emojiStatusHelper = new EmojiStatusHelper(parent.tdlib, this, null);
      emojiStatusHelper.setClickListener(v ->
        onEmojiStatusClick(v, emojiStatusHelper)
      );
      emojiStatusHelper.setSharedUsageId("account_" + account.id);
    } else {
      emojiStatusHelper = null;
    }

    DisplayInfo info = new DisplayInfo(this, account, emojiStatusHelper);
    info.trim(getMeasuredWidth() - getPaddingLeft() - getPaddingRight());

    currentAccount = account;

    if (account.isPremium()) {

    } else {
      // Cleared in onFactorChangeFinished
    }

    if (this.animator != null) {
      this.animator.cancel();
      applyFuture();
    }

    if (animate) {
      this.displayInfoFuture = info;
      this.displayInfoFuture.calculateDiff(this.displayInfo);
      receiver2.requestFile(info.avatar, info.avatarFull);

      animator = new FactorAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, SWITCH_DURATION);
      animator.animateTo(1f);
    } else {
      DisplayInfo oldDisplayInfo = this.displayInfo;
      this.displayInfo = info;
      receiver.requestFile(info.avatar, info.avatarFull);
      invalidate();
      if (oldDisplayInfo != null) {
        oldDisplayInfo.performDestroy();
      }
    }
  }

  @Override
  protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
    super.onLayout(changed, left, top, right, bottom);
    if (displayInfo != null) {
      displayInfo.trim(getMeasuredWidth() - getPaddingLeft() - getPaddingRight());
    }
  }

  @Override
  public void setPadding (int left, int top, int right, int bottom) {
    boolean changed = getPaddingLeft() != left || getPaddingRight() != right;
    super.setPadding(left, top, right, bottom);
    if (changed && displayInfo != null) {
      displayInfo.trim(getMeasuredWidth() - getPaddingLeft() - getPaddingRight());
    }
  }

  public void onAppear () {
    EmojiStatusHelper helper = findActiveEmojiStatusHelper();
    if (helper != null) {
      helper.onAppear();
    }
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    receiver.attach();
    EmojiStatusHelper helper = findActiveEmojiStatusHelper();
    if (helper != null) {
      helper.attach();
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    receiver.detach();
    EmojiStatusHelper helper = findActiveEmojiStatusHelper();
    if (helper != null) {
      helper.detach();
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    if (futureFactor != factor) {
      futureFactor = factor;
      invalidate();
    }
  }

  private void applyFuture () {
    DisplayInfo oldDisplayInfo = displayInfo;
    displayInfo = displayInfoFuture;
    displayInfoFuture = null;
    DoubleImageReceiver temp = receiver2;
    receiver2 = receiver;
    receiver = temp;
    receiver2.requestFile(null, null);
    if (oldDisplayInfo != null) {
      oldDisplayInfo.performDestroy();
    }
    futureFactor = 0f;
    animator = null;
    invalidate();
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    if (finalFactor == 1f) {
      applyFuture();
    }
  }

  @Override
  public void onDraw (Canvas c) {
    boolean rtl = Lang.rtl();

    /* float darkFactor = Theme.getDarkFactor();
    if (darkFactor > 0f) {
      c.drawColor(U.alphaColor(darkFactor, 0x40000000));
    }*/

    final int viewWidth = getMeasuredWidth();
    final int viewHeight = getMeasuredHeight();
    // int textColor = getTextColor();
    float avatarFactor;
    if (displayInfoFuture == null || displayInfo == null) {
      if (displayInfo != null) {
        avatarFactor = displayInfo.avatar != null ? 1f : 0f;
        displayInfo.draw(this, c, receiver, viewWidth, viewHeight, 1f, avatarFactor, 1f, DisplayInfo.DRAW_MODE_REGULAR, rtl, 0, true);
      } else {
        avatarFactor = 0f;
      }
    } else {
      boolean avatarChanged = (displayInfo.avatar == null) != (displayInfoFuture.avatar == null);
      boolean allowGradient = TGX101_ROUND || avatarChanged || displayInfo.avatar == null;

      int drawMode = DisplayInfo.DRAW_MODE_REGULAR;
      if (!allowGradient) {
        displayInfo.draw(this, c, receiver, viewWidth, viewHeight, 1f - futureFactor, 1f, 1f, DisplayInfo.DRAW_MODE_IMAGES, rtl, 0, true);
        displayInfoFuture.draw(this, c, receiver2, viewWidth, viewHeight, futureFactor, 1f, futureFactor, DisplayInfo.DRAW_MODE_IMAGES, rtl, 0, true);
        drawMode = DisplayInfo.DRAW_MODE_TEXTS;
        gradient.setAlpha(DRAWER_ALPHA);
        gradient.draw(c);
      }

      avatarFactor = displayInfo.avatar != null ? (avatarChanged ? 1f - futureFactor : 1f) : (avatarChanged ? futureFactor : 0f);
      displayInfo.draw(this, c, receiver, viewWidth, viewHeight, 1f - futureFactor, avatarFactor, 1f, drawMode, rtl, displayInfoFuture.equalFlags, false);

      avatarFactor = displayInfoFuture.avatar != null ? (avatarChanged ? futureFactor : 1f) : (avatarChanged ? 1f - futureFactor : 0f);
      displayInfoFuture.draw(this, c, receiver2, viewWidth, viewHeight, futureFactor, avatarFactor, futureFactor, drawMode, rtl, displayInfoFuture.equalFlags, true);
    }

    if (TGX101_ROUND) avatarFactor = 0f;
    expanderView.draw(c, rtl ? Screen.dp(54f) / 2 : viewWidth - Screen.dp(54f) / 2, viewHeight - Screen.dp(54f) / 2, getTextColor(avatarFactor));
    if (TGX101_ROUND) tgx101DrawThemeButton(c, viewWidth, getTextColor(0f));
  }

  // TGx101 (user 2026-11-20, mockup «Шапка бокового меню» А): a round avatar top left, the name with its emoji and the
  // @username under it, a round day / night switch top right; the avatar and the name open one's profile
  static final boolean TGX101_ROUND = true;

  private float tgx101ThemeCx () {
    return org.thunderdog.challegram.core.Lang.rtl() ? Screen.dp(16f + 20f) : getMeasuredWidth() - Screen.dp(16f + 20f);
  }

  private float tgx101ThemeCy () {
    return avatarTop() + Screen.dp(20f);
  }

  private boolean tgx101OnTheme (float x, float y) {
    return TGX101_ROUND && Math.abs(x - tgx101ThemeCx()) <= Screen.dp(28f) && Math.abs(y - tgx101ThemeCy()) <= Screen.dp(28f);
  }

  private void tgx101DrawThemeButton (Canvas c, int viewWidth, int color) {
    float cx = tgx101ThemeCx(), cy = tgx101ThemeCy();
    c.drawCircle(cx, cy, Screen.dp(20f), Paints.fillingPaint(ColorUtils.alphaColor(.12f, color)));
    android.graphics.drawable.Drawable icon = Drawables.get(getResources(), Theme.isDark() ? R.drawable.baseline_brightness_5_24 : R.drawable.baseline_brightness_2_24);
    Drawables.draw(c, icon, cx - icon.getMinimumWidth() / 2f, cy - icon.getMinimumHeight() / 2f, Paints.getPorterDuffPaint(color));
  }
}
