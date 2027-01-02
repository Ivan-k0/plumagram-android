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

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.unsorted.Size;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.widget.AvatarView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import tgx.td.Td;
import tgx.td.MessageId;

/**
 * TGx101 «Газета» (user 2026-10-27, mockup approved): the channels' posts as full-width cards — avatar and channel on
 * top left, the photo as is or a thumbnail on the right, reactions bottom left, views and time bottom right. Oldest
 * at the top, it opens on the first unread post; a post that came into view is read in its channel too. A tap — the
 * post's menu.
 */
public class Tgx101GazetaController extends ViewController<Void> implements Menu, org.thunderdog.challegram.mediaview.MediaViewDelegate {
  public Tgx101GazetaController (Context context, Tdlib tdlib) {
    super(context, tdlib);
    // entering the feed: back on «Авто» if it is kept — before the header is painted (user 2026-11-24 screen: the header
    // took the ☀ look of the last visit, pale icons over the dark feed)
    Tgx101Gazeta.resetSessionProfile();
  }

  @Override
  public int getId () {
    return R.id.controller_tgx101Gazeta;
  }

  @Override
  public CharSequence getName () {
    return tgx101Title();
  }

  @Override
  protected int getMenuId () {
    return R.id.menu_tgx101Gazeta;
  }

  @Override
  protected int getSelectMenuId () {
    return R.id.menu_tgx101GazetaSelect;
  }

  @Override
  protected boolean allowMenuReuse () {
    return false; // TGx101: the header buttons are this screen's own (kept in fields, clicks to this instance) — a reopened screen would get the closed one's
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_tgx101GazetaSelect) {
      header.addButton(menu, R.id.menu_btn_copy, R.drawable.baseline_content_copy_24, getSelectHeaderIconColorId(), this, Screen.dp(52f)).tgx101SetForcedColor(Tgx101Gazeta.palette()[2]);
      header.addButton(menu, R.id.menu_btn_forward, R.drawable.baseline_forward_24, getSelectHeaderIconColorId(), this, Screen.dp(52f)).tgx101SetForcedColor(Tgx101Gazeta.palette()[2]);
      return;
    }
    if (id == R.id.menu_tgx101Gazeta) {
      // (user 2026-10-28 «убери стрелку вообще»): no arrow in the header
      autoButton = header.addButton(menu, R.id.menu_btn_tgx101GazetaAuto, autoIcon(autoScroll), 49f, this, getHeaderIconColorId());
      translateButton = header.addButton(menu, R.id.menu_btn_tgx101GazetaTranslate, translateFeed ? R.drawable.baseline_translate_24 : R.drawable.baseline_translate_off_24, 49f, this, getHeaderIconColorId());
      translateButton.setOnLongClickListener(v -> {
        tgx101ChooseTranslateLanguage(); // hold: the language the feed is translated into
        return true;
      });
      // ☀/☾ — the light or the dark look of the feed (user 2026-10-27: switched here, not in the settings)
      profileButton = header.addButton(menu, R.id.menu_btn_tgx101GazetaProfile, profileIcon(), 49f, this, getHeaderIconColorId());
      settingsButton = header.addButton(menu, R.id.menu_btn_settings, R.drawable.baseline_settings_24, 49f, this, getHeaderIconColorId());
      tintHeaderButtons();
    }
  }

  private @Nullable org.thunderdog.challegram.navigation.HeaderButton profileButton, settingsButton, translateButton;

  // (user 2026-10-29 11:20 «кнопка вверху — перевод всей ленты»; the post menu keeps no such item): the whole feed in the
  // reading language — each post asked for as it comes on screen, kept with the post; the button again shows the originals
  private boolean translateFeed;

  // (user 2026-10-29 «где человеку настроить перевод?»): the feed's own language — chosen by holding the button; until
  // then the one last chosen when translating a message, else the app's language
  private static final String KEY_TGX101_TRANSLATE_TO = "tgx101_gazeta_translate_to";

  private static String tgx101TranslateTo () {
    String own = org.thunderdog.challegram.unsorted.Settings.instance().pmc().getString(KEY_TGX101_TRANSLATE_TO, null);
    return own != null && !own.isEmpty() ? own : Lang.getDefaultLanguageToTranslateV2(null);
  }

  private void tgx101ChooseTranslateLanguage () {
    TranslationControllerV2.LanguageSelectorPopup popup = new TranslationControllerV2.LanguageSelectorPopup(context, this, lang -> {
      org.thunderdog.challegram.unsorted.Settings.instance().pmc().putString(KEY_TGX101_TRANSLATE_TO, lang);
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta: translate to " + lang);
      if (!translateFeed) {
        setTranslateFeed(true);
      } else {
        adapter.notifyDataSetChanged(); // posts kept in another language are asked for again
      }
    }, tgx101TranslateTo(), null);
    popup.languageRecyclerWrap.setTranslationX(Math.max(0, Screen.currentWidth() - Screen.dp(TranslationControllerV2.LanguageSelectorPopup.WIDTH + 16)));
    popup.languageRecyclerWrap.setTranslationY(HeaderView.getTopOffset() + Size.getHeaderPortraitSize());
    popup.show();
  }

  private void setTranslateFeed (boolean on) {
    translateFeed = on;
    org.thunderdog.challegram.Tgx101Diag.mark("gazeta: translate the feed " + (on ? "on → " + tgx101TranslateTo() : "off"));
    if (translateButton != null) translateButton.setImageResource(on ? R.drawable.baseline_translate_24 : R.drawable.baseline_translate_off_24);
    tintHeaderButtons();
    adapter.notifyDataSetChanged();
  }

  /** The text to show for this post: its translation when the feed is translated and it has come, else the original */
  private TdApi.FormattedText tgx101TextFor (Tgx101Gazeta.Post post, TdApi.FormattedText text) {
    // (group 2026-11-02, messages 1924–1926): the channel's own «Subscribe» line is hidden here as in the channel
    final TdApi.FormattedText original = org.thunderdog.challegram.data.Tgx101Text.displayText(tdlib, post.chatId, text);
    if (!translateFeed || original == null || Td.isEmpty(original)) return original;
    String to = tgx101TranslateTo();
    if (post.translated != null && to.equals(post.translatedTo)) return post.translated;
    if (!post.translating) {
      post.translating = true;
      // a post already in that language, or in one of «Do not translate», stays as it is — nothing is asked for
      org.thunderdog.challegram.util.LanguageDetector.detectLanguage(context, original.text, lang -> runOnUiThreadOptional(() -> {
        if (lang != null && (lang.equals(to) || org.thunderdog.challegram.unsorted.Settings.instance().isNotTranslatableLanguage(lang))) {
          post.translating = false;
          post.translated = original;
          post.translatedTo = to;
          return;
        }
        tgx101RequestTranslation(post, original, to);
      }), error -> runOnUiThreadOptional(() -> tgx101RequestTranslation(post, original, to)));
    }
    return original;
  }

  private void tgx101RequestTranslation (Tgx101Gazeta.Post post, TdApi.FormattedText original, String to) {
    tdlib.send(new TdApi.TranslateText(original, to, tgx.td.TdConstants.TEXT_FORMAT_NEUTRAL), (result, error) -> runOnUiThreadOptional(() -> {
      post.translating = false;
      if (result != null) {
        post.translated = result;
        post.translatedTo = to;
        int i = posts.indexOf(post);
        if (i != -1 && translateFeed) adapter.notifyItemChanged(i);
      } else if (error != null) {
        org.thunderdog.challegram.Tgx101Diag.mark("gazeta: translation failed — " + error.message);
      }
    }));
  }

  // (user 2026-10-28): the header in the feed's own colours
  @Override
  protected int tgx101HeaderColor () {
    return Tgx101Gazeta.palette()[1];
  }

  @Override
  protected int tgx101HeaderTextColor () {
    return Tgx101Gazeta.palette()[2];
  }

  @Override
  protected int getHeaderIconColor () {
    return Tgx101Gazeta.palette()[2];
  }

  // (user 2026-10-28 «строка состояния стала такой после открытия фото»): the status bar is see-through over the feed's
  // paper; its icons followed the theme (white) or the viewer's black and were lost on a light look. Set by the feed's
  // own background when shown and after the viewer, back to the theme's when it's left
  private void tgx101MatchStatusIcons () {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M || !isFocused()) return;
    UI.setLightSystemBars(context().getWindow(), !Theme.isDark(), tgx101LightStatusBar(), 0, false);
  }

  /** The window asks too, as the viewer gives the status bar back — the icons fade in right instead of turning dark later */
  @Override
  public @androidx.annotation.NonNull Boolean tgx101LightStatusBar () {
    int bg = Tgx101Gazeta.palette()[0];
    float lum = (0.299f * android.graphics.Color.red(bg) + 0.587f * android.graphics.Color.green(bg) + 0.114f * android.graphics.Color.blue(bg)) / 255f;
    return lum > .6f;
  }

  // (user 2026-11-24 «шапка газеты по-прежнему тусклая», reproduced: leave, come back — the header showed the buttons of
  // the last visit, coloured for its look, while this feed's fields pointed at none): take this header's own buttons
  private void tgx101FindHeaderButtons () {
    if (profileButton != null && profileButton.getWindowToken() != null) return; // attached (isAttachedToWindow is API 19)
    if (context().navigation() == null || context().navigation().getHeaderView() == null) return;
    View found = context().navigation().getHeaderView().findViewById(R.id.menu_btn_tgx101GazetaProfile);
    if (!(found instanceof org.thunderdog.challegram.navigation.HeaderButton) || !(found.getParent() instanceof ViewGroup)) return;
    ViewGroup menu = (ViewGroup) found.getParent();
    profileButton = (org.thunderdog.challegram.navigation.HeaderButton) found;
    View v = menu.findViewById(R.id.menu_btn_tgx101GazetaAuto);
    if (v instanceof org.thunderdog.challegram.navigation.HeaderButton) autoButton = (org.thunderdog.challegram.navigation.HeaderButton) v;
    v = menu.findViewById(R.id.menu_btn_tgx101GazetaTranslate);
    if (v instanceof org.thunderdog.challegram.navigation.HeaderButton) translateButton = (org.thunderdog.challegram.navigation.HeaderButton) v;
    v = menu.findViewById(R.id.menu_btn_settings);
    if (v instanceof org.thunderdog.challegram.navigation.HeaderButton) settingsButton = (org.thunderdog.challegram.navigation.HeaderButton) v;
    // the buttons show this feed's state, not the last one's
    if (autoButton != null) autoButton.setImageResource(autoIcon(autoScroll));
    if (translateButton != null) translateButton.setImageResource(translateFeed ? R.drawable.baseline_translate_24 : R.drawable.baseline_translate_off_24);
  }

  private void tintHeaderButtons () {
    tgx101FindHeaderButtons();
    if (profileButton != null) profileButton.setImageResource(profileIcon());
    tintArrow();
    int color = Tgx101Gazeta.palette()[2];
    if (profileButton != null) profileButton.tgx101SetForcedColor(color);
    if (autoButton != null) autoButton.tgx101SetForcedColor(color);
    if (settingsButton != null) settingsButton.tgx101SetForcedColor(color);
    if (translateButton != null) translateButton.tgx101SetForcedColor(color);
  }

  private void repaintHeader () {
    tintHeaderButtons();
    if (context().navigation() != null && context().navigation().getHeaderView() != null && isFocused()) {
      context().navigation().getHeaderView().resetColors(this, null);
    }
  }

  /** (user 2026-12-23): the app's theme changed over the open feed, whose look follows it («Auto»): the header went light with
   *  its icons lost on it, the posts stayed dark. The same as the ☀/☾ button does; under another screen — when it's back */
  @Override
  public void onThemeColorsChanged (boolean areTemp, org.thunderdog.challegram.theme.ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (areTemp || root == null) return;
    UI.post(() -> { // after the header has taken the theme
      if (isDestroyed() || !isFocused()) return;
      applyPalette();
      repaintHeader();
      tgx101MatchStatusIcons();
      String look = Tgx101Gazeta.lookSignature();
      if (!look.equals(shownLook)) adapter.notifyDataSetChanged();
      shownLook = look;
    });
  }

  // (user 2026-10-28 «шапка скрывается при прокрутке»; video 01:50 «дёргание текста» — the feed moving with the header
  // jerked): the feed lies under the header and never moves for it — only the header slides away over the posts going
  // up and back with them coming down, settling fully shown or hidden when the finger lets go
  private int headerHide;
  private FrameLayout inner;
  private @Nullable android.animation.ValueAnimator headerAnimator;

  private void setHeaderHide (int value) {
    int max = Size.getHeaderPortraitSize();
    value = Math.max(0, Math.min(max, value));
    if (value == headerHide) return;
    headerHide = value;
    applyHeaderHide();
    if (value >= max) tgx101MarkHiddenHeader();
  }

  private void settleHeader () {
    int max = Size.getHeaderPortraitSize();
    LinearLayoutManager manager = list != null ? (LinearLayoutManager) list.getLayoutManager() : null;
    boolean atTop = manager != null && !list.canScrollVertically(-1);
    int target = atTop || headerHide < max / 2 ? 0 : max;
    if (target == headerHide) return;
    if (headerAnimator != null) headerAnimator.cancel();
    headerAnimator = android.animation.ValueAnimator.ofInt(headerHide, target);
    headerAnimator.setDuration(180);
    headerAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
    headerAnimator.addUpdateListener(a -> setHeaderHide((int) a.getAnimatedValue()));
    headerAnimator.start();
  }

  // (group 2026-11-04, OnePlus 10): the header's background stays when the header is hidden; what lies there, three times a visit
  private int tgx101HiddenHeaderMarks;

  private void tgx101MarkHiddenHeader () {
    if (!org.thunderdog.challegram.BuildConfig.TGX101_DIAG || tgx101HiddenHeaderMarks >= 3 || list == null) return;
    tgx101HiddenHeaderMarks++;
    list.postDelayed(() -> {
      if (isDestroyed() || !isFocused() || headerHide < Size.getHeaderPortraitSize()) return;
      org.thunderdog.challegram.navigation.HeaderView header = context().navigation() != null ? context().navigation().getHeaderView() : null;
      if (header == null) return;
      int top = HeaderView.getTopOffset();
      org.thunderdog.challegram.Tgx101Diag.markLayersOver(header.getRootView(), top, top + Size.getHeaderPortraitSize(),
        "gazeta hidden header, feed " + Integer.toHexString(Tgx101Gazeta.palette()[0]) + " header " + Integer.toHexString(Tgx101Gazeta.palette()[1]) + ", status bar " + top);
    }, 300);
  }

  // (user 2026-10-30 «белая подложка», recordings 09:16 and 09:47: a light strip 10 dp tall stayed under the status bar
  // when the header slid away — the header's drop shadow; sliding the header further up bared the status bar instead).
  // The feed's header has no shadow: it lies over posts of its own colour
  @Override
  public boolean tgx101HeaderShadowHidden () {
    return true;
  }

  private void applyHeaderHide () {
    int max = Size.getHeaderPortraitSize();
    org.thunderdog.challegram.navigation.HeaderView header = context().navigation() != null ? context().navigation().getHeaderView() : null;
    if (header != null && (isFocused() || headerHide == 0)) {
      header.setTranslationY(-headerHide);
      float alpha = 1f - headerHide / (float) max;
      for (int i = 0; i < header.getChildCount(); i++) header.getChildAt(i).setAlpha(alpha);
      if (header.getFilling() != null) header.getFilling().tgx101SetBarCollapse(headerHide / (float) max);
    }
    invalidateShelfDots();
  }

  private static final boolean TGX101_ROOT_UNDER_HEADER = android.os.Build.VERSION.SDK_INT >= 35;

  /** the feed reaches up under the header only while it's on screen; the window's layout is left as it was */
  private void setUnderHeader (boolean under) {
    if (root != null && root.getParent() instanceof ViewGroup) {
      ViewGroup parent = (ViewGroup) root.getParent();
      parent.setClipToPadding(!under);
      parent.setClipChildren(!under);
      // (OnePlus 10, Android 16, 2026-11-05: the hanging layer was cut at the root's top whatever the flags said, the window's
      // colour showed where the header had been): there the root itself goes up under the header, its layer doesn't hang
      if (TGX101_ROOT_UNDER_HEADER && root.getLayoutParams() instanceof ViewGroup.MarginLayoutParams && inner != null) {
        ViewGroup.MarginLayoutParams rootParams = (ViewGroup.MarginLayoutParams) root.getLayoutParams();
        int wanted = under ? -Size.getHeaderPortraitSize() : 0;
        if (rootParams.topMargin != wanted) {
          rootParams.topMargin = wanted;
          root.setLayoutParams(rootParams);
          ((ViewGroup.MarginLayoutParams) inner.getLayoutParams()).topMargin = under ? 0 : -Size.getHeaderPortraitSize();
          inner.requestLayout();
        }
      }
    }
  }

  private static int profileIcon () {
    return Tgx101Gazeta.profile() == Tgx101Gazeta.PROFILE_DARK ? R.drawable.tgx101_sun_24 : R.drawable.baseline_brightness_2_24;
  }

  private void applyPalette () {
    if (root != null) root.setBackgroundColor(Tgx101Gazeta.palette()[0]);
    // (user 2026-10-30 «белая подложка в газете не ушла», screen 10:01: a light band 61 px tall under the status bar): the
    // layer under the header reaches 224 px above the root and had no colour of its own — the gaps between posts there
    // showed the app theme's light background
    if (inner != null) inner.setBackgroundColor(Tgx101Gazeta.palette()[0]);
    if (empty != null) empty.setTextColor(Tgx101Gazeta.palette()[3]);
    buildShelves();
  }

  // ---- selection (user's п.9: «удержание — режим выделения, как при удержании поста в канале»)

  private final java.util.LinkedHashSet<Tgx101Gazeta.Post> selected = new java.util.LinkedHashSet<>();

  private boolean selecting () {
    return inSelectMode();
  }

  private void toggleSelected (Tgx101Gazeta.Post post) {
    if (!selected.remove(post)) selected.add(post);
    int i = posts.indexOf(post);
    if (i != -1) adapter.notifyItemChanged(i);
    if (selected.isEmpty()) {
      closeSelectMode();
    } else if (!selecting()) {
      setAutoScroll(false);
      if (headerAnimator != null) headerAnimator.cancel();
      setHeaderHide(0);
      openSelectMode(selected.size());
    } else {
      setSelectedCount(selected.size());
    }
  }

  @Override
  public void onLeaveSelectMode () {
    super.onLeaveSelectMode();
    if (selected.isEmpty()) return;
    selected.clear();
    adapter.notifyDataSetChanged();
  }

  private List<TdApi.Message> selectedMessages () {
    List<Tgx101Gazeta.Post> ordered = new ArrayList<>(posts);
    ordered.retainAll(selected);
    List<TdApi.Message> out = new ArrayList<>();
    for (Tgx101Gazeta.Post p : ordered) out.addAll(p.messages);
    return out;
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_copy) {
      android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(); // keeps the formatting
      List<Tgx101Gazeta.Post> ordered = new ArrayList<>(posts);
      ordered.retainAll(selected);
      for (Tgx101Gazeta.Post p : ordered) {
        TdApi.FormattedText t = Td.textOrCaption(p.main().content);
        if (t == null || Td.isEmpty(t)) continue;
        if (b.length() > 0) b.append("\n\n");
        TdApi.Chat source = tdlib.chat(p.chatId);
        b.append(source != null ? tdlib.tgx101RealTitle(source, true, false) : tdlib.chatTitle(p.chatId)).append(":\n").append(TD.toCopyText(t));
      }
      if (b.length() > 0) UI.copyText(b, R.string.CopiedText);
      closeSelectMode();
      return;
    }
    if (id == R.id.menu_btn_forward) {
      List<TdApi.Message> messages = selectedMessages();
      // (log 03:02: the share sheet opened and closed 70 ms later — leaving the select mode took it down): the select
      // mode goes first, the sheet opens after it
      closeSelectMode();
      if (!messages.isEmpty()) {
        UI.post(() -> {
          if (isDestroyed()) return;
          ShareController c = new ShareController(context, tdlib);
          c.setArguments(new ShareController.Args(messages.toArray(new TdApi.Message[0])));
          c.show();
        }, 220);
      }
      return;
    }
    if (id == R.id.menu_btn_tgx101GazetaTranslate) {
      setTranslateFeed(!translateFeed);
    } else if (id == R.id.menu_btn_tgx101GazetaAuto) {
      setAutoScroll(!autoScroll);
    } else if (id == R.id.menu_btn_tgx101GazetaProfile) {
      // ☀/☾: one tap, as before (user 2026-11-24 «в шапке ничего не меняется»); «Авто» is in «Вид „Газеты“»
      Tgx101Gazeta.switchProfile(Tgx101Gazeta.profile() == Tgx101Gazeta.PROFILE_DARK ? Tgx101Gazeta.PROFILE_LIGHT : Tgx101Gazeta.PROFILE_DARK);
      if (profileButton != null) profileButton.setImageResource(profileIcon());
      applyPalette();
      repaintHeader();
      adapter.notifyDataSetChanged();
    } else if (id == R.id.menu_btn_settings) {
      needReload = true;
      navigateTo(new Tgx101GazetaSettingsController(context, tdlib).setFeed(this));
    }
  }

  private final List<Tgx101Gazeta.Post> posts = new ArrayList<>();

  // a new post of a channel in the feed comes in at the bottom (an album's next part joins its card); the feed
  // follows it only when it was at the very end
  private final Tgx101Gazeta.NewPostListener newPosts = this::onNewPost;

  private void onNewPost (TdApi.Message message) {
    if (isDestroyed() || !loaded) return;
    if (org.thunderdog.challegram.data.Tgx101MessageFilters.match(tdlib, message, tdlib.chat(message.chatId)) != null) return;
    if (Tgx101Gazeta.hiddenTopic(tdlib, message) != null) return;
    boolean atEnd = list != null && !list.canScrollVertically(1);
    Tgx101Gazeta.Post last = posts.isEmpty() ? null : posts.get(posts.size() - 1);
    if (last != null && message.mediaAlbumId != 0 && last.chatId == message.chatId && last.first().mediaAlbumId == message.mediaAlbumId) {
      last.messages.add(message);
      adapter.notifyItemChanged(posts.size() - 1);
    } else {
      Tgx101Gazeta.Post post = Tgx101Gazeta.newPost(message);
      posts.add(post);
      adapter.notifyItemInserted(posts.size() - 1);
      // a channel's run: one header; its thread comes once it's three posts long
      for (int i = posts.size() - 2; i >= 0 && i >= posts.size() - 4; i--) adapter.notifyItemChanged(i);
    }
    empty.setVisibility(View.GONE);
    if (atEnd && list != null) list.post(() -> list.smoothScrollToPosition(posts.size() - 1));
    // (user 2026-10-30 «на стрелке нужно отображать кол-во непрочитанных»): a post that came while reading lower in the
    // feed is counted on the arrow at once — it was counted only at the next scroll
    else if (list != null) list.post(this::updateArrow);
  }
  private RecyclerView list;
  private TextView empty;
  private final Adapter adapter = new Adapter();
  private boolean loaded;
  private FrameLayout root;

  @Override
  protected View onCreateView (Context context) {
    root = new FrameLayout(context);
    root.setClipChildren(false);
    inner = new FrameLayout(context) {
      // (user 2026-12-04 «если происходит свайп, то никакие другие действия с постом не происходят»): the swipe is watched
      // here, before any post sees the touch — a post's own parts can't keep it from the feed; once it's a swipe the post
      // gets a cancel: no unfolding, no menu, no selection
      @Override
      public boolean dispatchTouchEvent (android.view.MotionEvent e) {
        int r = feedSwipe(e);
        if (r == SWIPE_TAKE) {
          android.view.MotionEvent cancel = android.view.MotionEvent.obtain(e);
          cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);
          super.dispatchTouchEvent(cancel);
          cancel.recycle();
          return true;
        }
        if (r == SWIPE_CONSUME) return true;
        return super.dispatchTouchEvent(e);
      }
    };
    inner.setBackgroundColor(Tgx101Gazeta.palette()[0]); // it reaches up under the header, past the root's own colour
    FrameLayout.LayoutParams innerParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    innerParams.topMargin = -Size.getHeaderPortraitSize(); // under the header: it slides away over the posts
    root.addView(inner, innerParams);
    list = new org.thunderdog.challegram.v.CustomRecyclerView(context);
    list.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
    list.setItemAnimator(null);
    list.setAdapter(adapter);
    list.setClipToPadding(false);
    list.setPadding(0, Screen.dp(4f) + Size.getHeaderPortraitSize() + shelvesHeight(), 0, Screen.dp(4f) + MainController.tgx101CapsuleSpace());
    list.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
      @Override
      public boolean onInterceptTouchEvent (@NonNull RecyclerView rv, @NonNull android.view.MotionEvent e) {
        if (autoScroll) {
          if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) tapPausedAuto = autoMoving();
          autoPausedUntil = android.os.SystemClock.uptimeMillis() + 3000;
        }
        return false;
      }
    });
    list.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        markVisibleRead();
        if (dy != 0) {
          // (user 2026-10-29 «стрелка исчезает плавно, когда свайпаешь вниз»): back up the feed it goes, down it comes back
          arrowScrollDy = (dy > 0) == (arrowScrollDy > 0) ? arrowScrollDy + dy : dy;
          if (Math.abs(arrowScrollDy) > Screen.dp(12f)) arrowGoingDown = arrowScrollDy > 0;
        }
        updateArrow();
        if (loaded && isFocused() && (headerAnimator == null || !headerAnimator.isRunning())) setHeaderHide(headerHide + dy);
        rememberPlace();
      }

      @Override
      public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
        if (newState == RecyclerView.SCROLL_STATE_IDLE && isFocused()) settleHeader();
        if (newState == RecyclerView.SCROLL_STATE_IDLE && waitingPortion != null) applyPortion(waitingPortion, false, waitingChats);
        if (newState == RecyclerView.SCROLL_STATE_DRAGGING) arrowWentToUnread = false; // the finger: the arrow starts over
      }
    });
    inner.addView(list, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    shelfPeek = new ShelfPeek(context);
    shelfPeek.setVisibility(View.GONE);
    inner.addView(shelfPeek, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    exitPull = new ExitPull(context);
    inner.addView(exitPull, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    shelfDots = new ShelfDots(context);
    shelfDots.setAlpha(0f);
    inner.addView(shelfDots, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    buildShelves();
    list.addItemDecoration(new UnreadMark());
    tgx101AddArrow(context);
    empty = new TextView(context);
    empty.setGravity(Gravity.CENTER);
    empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    empty.setTextColor(Theme.getColor(ColorId.textLight));
    empty.setPadding(Screen.dp(32f), 0, Screen.dp(32f), 0);
    empty.setText(Lang.getString(R.string.Tgx101GazetaLoading));
    inner.addView(empty, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    applyPalette();
    Tgx101Gazeta.addNewPostListener(tdlib, newPosts);
    load();
    return root;
  }

  private boolean needReload;
  private @Nullable String shownLook;

  @Override
  public void onFocus () {
    super.onFocus();
    tgx101KeepScreen(Tgx101Gazeta.keepScreenOn()); // (user 2026-11-20 «не гасить экран»): while the feed is in front
    tgx101MatchStatusIcons();
    tgx101HiddenHeaderMarks = 0;
    setUnderHeader(true);
    repaintHeader();
    applyPalette();
    // (user 2026-10-28 «при возврате с канала медиа задрожало»): the cards are drawn again only when the look did change
    String look = Tgx101Gazeta.lookSignature();
    if (shownLook != null && !shownLook.equals(look)) adapter.notifyDataSetChanged();
    shownLook = look;
    if (needShelfReload) {
      needShelfReload = false;
      needReload = false;
      buildShelves();
      reloadAll();
    } else if (needReload) {
      needReload = false;
      prunePortion = true; // what the settings left out goes, the post in view stays
      load();
    }
  }

  @Override
  public void destroy () {
    // no reset of the ☀/☾ switch here: an old copy of the feed destroyed after a new one had painted its header turned the
    // feed back to «Авто» under a header still in the other look (user 2026-11-24 «шапка по-прежнему тусклая»)
    tgx101KeepScreen(false);
    Tgx101Gazeta.removeNewPostListener(newPosts);
    headerHide = 0;
    applyHeaderHide();
    super.destroy();
  }

  private boolean tgx101KeptScreen;

  private void tgx101KeepScreen (boolean keep) {
    if (tgx101KeptScreen == keep) return;
    tgx101KeptScreen = keep;
    android.view.Window window = context().getWindow();
    if (window == null) return;
    if (keep) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  }

  @Override
  public void onBlur () {
    tgx101KeepScreen(false);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) UI.setLightSystemBars(context().getWindow(), !Theme.isDark(), Theme.needLightStatusBar(), 0, false); // the theme's icons again
    setAutoScroll(false);
    // the header is the whole window's: it is back in place before another screen takes it
    if (headerAnimator != null) headerAnimator.cancel();
    headerHide = 0;
    applyHeaderHide();
    setUnderHeader(false);
    super.onBlur();
    // (video 01:50 «логика возврата в газету»): back from a channel or comments the feed stays where it was; it is
    // gathered again only after its settings, where the channels may have changed
  }

  private int loadGeneration;

  private void load () {
    final int generation = ++loadGeneration;
    Tgx101Gazeta.loadChannels(tdlib, allIds -> {
      if (isDestroyed() || generation != loadGeneration) return;
      int at = Tgx101Gazeta.activeShelf(tdlib);
      if (at < 0) {
        Tgx101Gazeta.forgetShelf(tdlib);
        loadFrom(allIds, generation);
      } else {
        Tgx101Gazeta.shelfChannels(tdlib, Tgx101Gazeta.shelves(tdlib).get(at), ids -> {
          if (!isDestroyed() && generation == loadGeneration) loadFrom(ids, generation);
        });
      }
    });
  }

  private void loadFrom (long[] chatIds, int generation) {
    {
      Tgx101Gazeta.loadFeed(tdlib, chatIds, (feed, firstUnread, complete) -> {
        if (isDestroyed() || generation != loadGeneration) return;
        if (!loaded && feed.isEmpty() && !complete) return; // nothing at hand yet: «Loading» stays
        if (loaded) {
          applyPortion(feed, complete, chatIds);
          return;
        }
        loaded = true;
        rememberedIndex = -1;
        posts.clear();
        posts.addAll(feed);
        unreadAnchor = firstUnread >= 0 && firstUnread < posts.size() ? posts.get(firstUnread) : null; // stays where it was
        adapter.notifyDataSetChanged();
        empty.setVisibility(posts.isEmpty() && complete ? View.VISIBLE : View.GONE);
        empty.setText(Lang.getString(chatIds.length == 0 ? R.string.Tgx101GazetaNoChannels : R.string.Tgx101GazetaEmpty));
        org.thunderdog.challegram.Tgx101Diag.mark("gazeta: " + chatIds.length + " channels, " + posts.size() + " posts, first unread " + firstUnread + (complete ? "" : ", more coming"));
        LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
        if (manager != null && !posts.isEmpty()) {
          // the first unread post; with none — the post the feed was left on; else the newest
          // (user 2026-10-28 09:50 «вернулся — туда, где остался»): the place it was left first; the first unread a
          // tap on the arrow in the header away
          int at = placeIndex();
          int offset = Screen.dp(4f) + Size.getHeaderPortraitSize() + shelvesHeight();
          long[] kept = savedPlace(placeKey());
          if (at != -1 && kept != null && kept.length == 3) offset = (int) kept[2]; // where it was stopped, to the pixel
          if (at == -1) at = firstUnread;
          if (at == -1) at = posts.size() - 1;
          manager.scrollToPositionWithOffset(at, offset);
        }
        list.post(() -> {
          markVisibleRead();
          updateArrow();
        });
        if (complete) {
          completeAlbums();
          readChannelsWithNothingToShow(chatIds);
        }
      });
    }
  }

  // What the network brought joins the feed by date; the post under the finger stays where it is. Waits for the list to
  // stand still and for a selection to end
  private @Nullable List<Tgx101Gazeta.Post> waitingPortion;
  private boolean waitingComplete;
  private long[] waitingChats;
  private boolean prunePortion;

  private void applyPortion (List<Tgx101Gazeta.Post> feed, boolean complete, long[] chatIds) {
    waitingPortion = feed;
    waitingComplete |= complete;
    waitingChats = chatIds;
    if (list != null && list.getScrollState() != RecyclerView.SCROLL_STATE_IDLE || selecting()) return;
    final boolean finished = waitingComplete;
    waitingPortion = null;
    waitingComplete = false;
    java.util.LinkedHashMap<String, Tgx101Gazeta.Post> merged = new java.util.LinkedHashMap<>();
    for (Tgx101Gazeta.Post post : posts) merged.put(postKey(post), post);
    for (Tgx101Gazeta.Post post : feed) {
      Tgx101Gazeta.Post had = merged.get(postKey(post));
      if (had == null) {
        merged.put(postKey(post), post);
      } else {
        if (post.unread) had.unread = true;
        for (TdApi.Message m : post.messages) {
          boolean have = false;
          for (TdApi.Message h : had.messages) if (h.id == m.id) have = true;
          if (!have) had.messages.add(m);
        }
        java.util.Collections.sort(had.messages, (x, y) -> Long.compare(x.id, y.id));
      }
    }
    if (finished && prunePortion) {
      prunePortion = false;
      java.util.Set<String> kept = new java.util.HashSet<>();
      for (Tgx101Gazeta.Post post : feed) kept.add(postKey(post));
      merged.keySet().retainAll(kept);
    }
    LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
    int firstVisible = manager != null ? manager.findFirstVisibleItemPosition() : RecyclerView.NO_POSITION;
    View firstView = manager != null && firstVisible != RecyclerView.NO_POSITION ? manager.findViewByPosition(firstVisible) : null;
    Tgx101Gazeta.Post anchor = firstView != null && firstVisible < posts.size() ? posts.get(firstVisible) : null;
    // (user 2026-12-05 «центруется не на том месте»): the place by the post's top with its gap above, as it is put back —
    // by its view's top alone each portion moved the feed down by that gap
    int anchorTop = firstView != null ? manager.getDecoratedTop(firstView) - ((RecyclerView.LayoutParams) firstView.getLayoutParams()).topMargin - list.getPaddingTop() : 0;
    int before = posts.size();
    ArrayList<Tgx101Gazeta.Post> was = new ArrayList<>(posts);
    posts.clear();
    posts.addAll(merged.values());
    java.util.Collections.sort(posts, (x, y) -> {
      TdApi.Message a = x.first(), b = y.first();
      return a.date != b.date ? Integer.compare(a.date, b.date) : Long.compare(a.id, b.id);
    });
    rememberedIndex = -1;
    if (unreadAnchor == null || !posts.contains(unreadAnchor)) unreadAnchor = null;
    for (Tgx101Gazeta.Post post : posts) {
      if (post.unread) {
        unreadAnchor = post; // an older unread one may have just come
        break;
      }
    }
    // always: returning from the settings their looks may have changed the cards. (user 2026-12-05 video «видео
    // воспроизводится повторно»): the same posts in the same order — each card bound again where it stands, its video going
    // on; the whole list anew handed the cards round and every video on screen started again
    if (was.equals(posts)) {
      adapter.notifyItemRangeChanged(0, posts.size());
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta: portion, " + before + " posts, the same — cards kept");
      updateArrow();
      if (finished) {
        completeAlbums();
        readChannelsWithNothingToShow(chatIds);
      }
      return;
    }
    adapter.notifyDataSetChanged();
    if (anchor != null && manager != null) {
      int at = posts.indexOf(anchor);
      // (user 2026-11-05 «возвращение из настроек … на то же место»): its own post left out by a filter: the next one by time
      for (int i = 0; at == -1 && i < posts.size(); i++) {
        if (posts.get(i).first().date >= anchor.first().date) at = i;
      }
      if (at == -1 && !posts.isEmpty()) at = posts.size() - 1;
      if (at != -1) manager.scrollToPositionWithOffset(at, anchorTop);
    }
    empty.setVisibility(posts.isEmpty() && finished ? View.VISIBLE : View.GONE);
    org.thunderdog.challegram.Tgx101Diag.mark("gazeta: portion, " + before + " → " + posts.size() + " posts" + (finished ? ", all here" : ""));
    updateArrow();
    if (finished) {
      if (posts.isEmpty()) empty.setText(Lang.getString(chatIds.length == 0 ? R.string.Tgx101GazetaNoChannels : R.string.Tgx101GazetaEmpty));
      completeAlbums();
      readChannelsWithNothingToShow(chatIds);
    }
  }

  private static String postKey (Tgx101Gazeta.Post post) {
    TdApi.Message first = post.first();
    return post.chatId + ":" + (first.mediaAlbumId != 0 ? "a" + first.mediaAlbumId : String.valueOf(first.id));
  }

  /**
   * (user's screenshots 02:36: a channel's album of two videos with its text — in the feed only a thumbnail, no text, no
   * reactions): the feed takes a channel's posts by count, so an album at the edge came in cut — its caption and its
   * reactions sat on the part left out. Each album asks for its neighbours and takes in its missing parts
   */
  private void completeAlbums () {
    for (Tgx101Gazeta.Post post : new ArrayList<>(posts)) {
      TdApi.Message first = post.first();
      if (first.mediaAlbumId == 0) continue;
      long albumId = first.mediaAlbumId;
      long newest = post.messages.get(post.messages.size() - 1).id;
      tdlib.send(new TdApi.GetChatHistory(post.chatId, newest, -9, 19, false), (history, error) -> {
        if (history == null) return;
        UI.post(() -> {
          if (isDestroyed()) return;
          // compared here, where the post's messages are changed: two answers for one album would add its parts twice
          List<TdApi.Message> more = new ArrayList<>();
          for (TdApi.Message m : history.messages) {
            if (m == null || m.mediaAlbumId != albumId) continue;
            boolean have = false;
            for (TdApi.Message h : post.messages) if (h.id == m.id) have = true;
            if (!have) more.add(m);
          }
          if (more.isEmpty()) return;
          post.messages.addAll(more);
          java.util.Collections.sort(post.messages, (a, b) -> Long.compare(a.id, b.id));
          int i = posts.indexOf(post);
          if (i != -1) adapter.notifyItemChanged(i);
        });
      });
    }
  }

  // ---- (user 2026-12-04 «уберём пузыри и добавим названия во всплывающее меню, где слово „Газета“»): no collections — the
  // title alone; with the first one an arrow after «Газета» in the title's colour (not the autoscroll's double one); a tap
  // on the title drops a menu: «Все», the collections with a thin stripe of each one's colour on the right (a hold carries
  // one to another place; a hold let go in place — change or delete), «+» at the bottom. A collection open — the arrow in
  // its colour

  private @Nullable Boolean hasShelves;

  /** nothing under the header any more: the feed starts right under it */
  private int shelvesHeight () {
    return 0;
  }

  private int shelvesShift () {
    return 0;
  }

  private void buildShelves () {
    List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
    hasShelves = !shelves.isEmpty();
    if (list != null) {
      int top = Screen.dp(4f) + Size.getHeaderPortraitSize();
      if (list.getPaddingTop() != top) list.setPadding(list.getPaddingLeft(), top, list.getPaddingRight(), list.getPaddingBottom());
    }
    if (context().navigation() != null && context().navigation().getHeaderView() != null) {
      context().navigation().getHeaderView().updateTextTitle(getId(), getName());
    }
    invalidateShelfDots();
  }

  private CharSequence tgx101Title () {
    String base = Lang.getString(R.string.Tgx101Gazeta);
    List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
    if (shelves.isEmpty()) return base;
    int active = Tgx101Gazeta.activeShelf(tdlib);
    int color = active >= 0 && active < shelves.size() ? shelves.get(active).color : 0;
    android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(base).append(" ▾");
    b.setSpan(new ArrowSpan(color), b.length() - 1, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    b.setSpan(new android.text.style.ClickableSpan() {
      @Override
      public void onClick (@NonNull View widget) {
        openShelvesMenu(widget);
      }

      @Override
      public void updateDrawState (@NonNull android.text.TextPaint ds) {
        // the title's own colour, no underline
      }
    }, 0, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    return b;
  }

  /** a single thin chevron, in the title's colour or the open collection's */
  private static final class ArrowSpan extends android.text.style.ReplacementSpan {
    private final int color;
    private final android.graphics.Paint stroke = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Path path = new android.graphics.Path();

    ArrowSpan (int color) {
      this.color = color;
      stroke.setStyle(android.graphics.Paint.Style.STROKE);
      stroke.setStrokeCap(android.graphics.Paint.Cap.ROUND);
      stroke.setStrokeJoin(android.graphics.Paint.Join.ROUND);
    }

    @Override
    public int getSize (@NonNull android.graphics.Paint paint, CharSequence text, int start, int end, @Nullable android.graphics.Paint.FontMetricsInt fm) {
      if (fm != null) paint.getFontMetricsInt(fm);
      return Screen.dp(16f);
    }

    @Override
    public void draw (@NonNull android.graphics.Canvas c, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull android.graphics.Paint paint) {
      stroke.setColor(color != 0 ? color : paint.getColor());
      stroke.setStrokeWidth(Screen.dp(2f));
      float cx = x + Screen.dp(8f);
      float cy = y + (paint.ascent() + paint.descent()) / 2f + Screen.dp(1f); // the letters' middle
      float w = Screen.dp(5f), h = Screen.dp(2.75f);
      path.reset();
      path.moveTo(cx - w, cy - h);
      path.lineTo(cx, cy + h);
      path.lineTo(cx + w, cy - h);
      c.drawPath(path, stroke);
    }
  }

  private @Nullable android.widget.PopupWindow shelvesMenu;

  private void openShelvesMenu (View anchor) {
    if (shelvesMenu != null && shelvesMenu.isShowing()) return;
    final int[] pal = Tgx101Gazeta.palette();
    final Context ctx = context();
    final List<Tgx101Gazeta.Shelf> order = Tgx101Gazeta.shelves(tdlib);
    final int activeAt = Tgx101Gazeta.activeShelf(tdlib);
    final Tgx101Gazeta.Shelf activeShelf = activeAt >= 0 && activeAt < order.size() ? order.get(activeAt) : null;

    FrameLayout root = new FrameLayout(ctx);
    android.widget.PopupWindow popup = new android.widget.PopupWindow(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, true);
    shelvesMenu = popup;
    popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    popup.setClippingEnabled(false);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) popup.setAttachedInDecor(false);
    root.setOnClickListener(v -> {
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta menu: tapped outside");
      popup.dismiss();
    });

    // (user 2026-12-04 «цвет должен отличаться от фона, по подобию меню „три точки“; шрифт увеличь, оформи интереснее»):
    // its own shade between the header's and the letters', a caption, bigger rows, the open one lit in its colour
    LinearLayout card = new LinearLayout(ctx);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(Tgx101MessageMenu.rounded(menuColor(), Screen.dp(18f)));
    Tgx101MessageMenu.elevate(card, Screen.dp(18f));
    card.setClickable(true);
    card.setPadding(Screen.dp(6f), Screen.dp(4f), Screen.dp(6f), Screen.dp(6f));
    TextView caption = new TextView(ctx);
    caption.setText(Lang.getString(R.string.Tgx101GazetaShelves).toUpperCase());
    caption.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
    caption.setTypeface(Fonts.getRobotoMedium());
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) caption.setLetterSpacing(.06f);
    caption.setTextColor(pal[3]);
    caption.setPadding(Screen.dp(12f), Screen.dp(10f), Screen.dp(12f), Screen.dp(6f));
    card.addView(caption);

    card.addView(shelfRow(ctx, Lang.getString(R.string.Tgx101GazetaShelfAll), 0, activeAt == -1, v -> {
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta menu: «Все», open " + Tgx101Gazeta.activeShelf(tdlib));
      popup.dismiss();
      if (Tgx101Gazeta.activeShelf(tdlib) != -1) slideToShelf(-1, false);
    }));

    final RecyclerView rows = new RecyclerView(ctx);
    rows.setLayoutManager(new LinearLayoutManager(ctx, RecyclerView.VERTICAL, false));
    rows.setOverScrollMode(View.OVER_SCROLL_NEVER);
    androidx.recyclerview.widget.DefaultItemAnimator glide = new androidx.recyclerview.widget.DefaultItemAnimator();
    glide.setMoveDuration(180L);
    rows.setItemAnimator(glide);
    final RecyclerView.Adapter<RecyclerView.ViewHolder> rowsAdapter = new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
      @NonNull
      @Override
      public RecyclerView.ViewHolder onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
        LinearLayout row = shelfRow(ctx, "", 0, false, null);
        row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(50f)));
        return new RecyclerView.ViewHolder(row) { };
      }

      @Override
      public void onBindViewHolder (@NonNull RecyclerView.ViewHolder holder, int position) {
        Tgx101Gazeta.Shelf shelf = order.get(position);
        bindShelfRow((LinearLayout) holder.itemView, shelf.title(), shelf.color, shelf == activeShelf);
        holder.itemView.setOnClickListener(v -> {
          int at = holder.getBindingAdapterPosition();
          // (user 2026-12-05 «переход по папкам из всплывающего меню не работает»): the row, the collection it found
          List<Tgx101Gazeta.Shelf> now = Tgx101Gazeta.shelves(tdlib);
          int index = at >= 0 && at < order.size() ? now.indexOf(findSame(now, order.get(at))) : -1;
          if (index < 0 && at >= 0 && at < now.size()) index = at; // not found by its fields: by its place, as the menu shows them
          org.thunderdog.challegram.Tgx101Diag.mark("gazeta menu: row " + at + " → collection " + index + " of " + now.size() + ", open " + Tgx101Gazeta.activeShelf(tdlib) + ", loaded " + loaded);
          if (at < 0) return;
          popup.dismiss();
          if (index >= 0) slideToShelf(index, index > Tgx101Gazeta.activeShelf(tdlib));
        });
      }

      @Override
      public int getItemCount () {
        return order.size();
      }
    };
    rows.setAdapter(rowsAdapter);
    new androidx.recyclerview.widget.ItemTouchHelper(new androidx.recyclerview.widget.ItemTouchHelper.Callback() {
      private boolean moved;
      private int startedAt = -1;

      @Override
      public int getMovementFlags (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
        return makeMovementFlags(androidx.recyclerview.widget.ItemTouchHelper.UP | androidx.recyclerview.widget.ItemTouchHelper.DOWN, 0);
      }

      @Override
      public boolean onMove (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder from, @NonNull RecyclerView.ViewHolder to) {
        int a = from.getBindingAdapterPosition(), b = to.getBindingAdapterPosition();
        if (a < 0 || b < 0) return false;
        order.add(b, order.remove(a));
        rowsAdapter.notifyItemMoved(a, b);
        moved = true;
        return true;
      }

      @Override
      public void onSelectedChanged (@Nullable RecyclerView.ViewHolder holder, int state) {
        super.onSelectedChanged(holder, state);
        if (state == androidx.recyclerview.widget.ItemTouchHelper.ACTION_STATE_DRAG && holder != null) {
          moved = false;
          startedAt = holder.getBindingAdapterPosition();
          holder.itemView.animate().scaleX(1.04f).scaleY(1.04f).setDuration(120).start();
          holder.itemView.setBackground(Tgx101MessageMenu.roundedPart(me.vkryl.core.ColorUtils.fromToArgb(menuColor(), pal[2], .1f), Screen.dp(12f)));
          Tgx101MessageMenu.elevate(holder.itemView, Screen.dp(12f));
          UI.forceVibrate(holder.itemView, false);
        }
      }

      @Override
      public void clearView (@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
        super.clearView(rv, holder);
        holder.itemView.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
        androidx.core.view.ViewCompat.setElevation(holder.itemView, 0f);
        // (user 2026-12-05 video «баг с контуром»): the clip the drag gave the row stayed and cut its edge at the corners
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
          holder.itemView.setClipToOutline(false);
          holder.itemView.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        }
        rowsAdapter.notifyItemChanged(holder.getBindingAdapterPosition());
        if (moved) {
          moved = false;
          // the new order kept; the collection open stays open, wherever it went
          Tgx101Gazeta.setShelves(tdlib, order);
          Tgx101Gazeta.setActiveShelf(tdlib, activeShelf != null ? order.indexOf(activeShelf) : -1);
          org.thunderdog.challegram.Tgx101Diag.mark("gazeta: collections reordered, " + order.size());
        } else if (startedAt >= 0) {
          // held and let go in place: change or delete it
          int at = Tgx101Gazeta.shelves(tdlib).indexOf(findSame(Tgx101Gazeta.shelves(tdlib), order.get(startedAt)));
          popup.dismiss();
          if (at >= 0) shelfMenu(at);
        }
        startedAt = -1;
      }

      @Override
      public void onSwiped (@NonNull RecyclerView.ViewHolder holder, int direction) { }

      @Override
      public boolean isLongPressDragEnabled () {
        return true;
      }
    }).attachToRecyclerView(rows);
    card.addView(rows, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    View divider = Tgx101MessageMenu.divider(ctx);
    divider.setBackgroundColor(me.vkryl.core.ColorUtils.alphaColor(.12f, pal[2]));
    card.addView(divider);
    LinearLayout plus = shelfRow(ctx, Lang.getString(R.string.Tgx101GazetaShelfNew), 0, false, v -> {
      popup.dismiss();
      addShelf(this);
    });
    TextView plusText = (TextView) plus.getChildAt(0);
    plusText.setTextColor(pal[4]);
    android.graphics.drawable.Drawable plusIcon = org.thunderdog.challegram.tool.Drawables.get(ctx.getResources(), R.drawable.baseline_add_24);
    if (plusIcon != null) {
      plusIcon = plusIcon.mutate();
      plusIcon.setColorFilter(org.thunderdog.challegram.tool.Paints.getColorFilter(pal[4]));
      plusIcon.setBounds(0, 0, Screen.dp(22f), Screen.dp(22f));
      plusText.setCompoundDrawables(plusIcon, null, null, null);
      plusText.setCompoundDrawablePadding(Screen.dp(10f));
    }
    ((LinearLayout.LayoutParams) divider.getLayoutParams()).setMargins(Screen.dp(12f), Screen.dp(4f), Screen.dp(12f), Screen.dp(4f));
    card.addView(plus);

    int[] loc = new int[2];
    anchor.getLocationOnScreen(loc);
    FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(Math.min(Screen.dp(270f), Screen.currentWidth() - Screen.dp(24f)), ViewGroup.LayoutParams.WRAP_CONTENT);
    cardParams.leftMargin = Math.max(Screen.dp(8f), loc[0] - Screen.dp(8f));
    cardParams.topMargin = loc[1] + anchor.getHeight() + Screen.dp(8f);
    root.addView(card, cardParams);
    // (user 2026-12-05 video «почему окно свернулось во время перетаскивания»): the menu stands at the screen's left edge —
    // a finger dragging a row there was taken for the system's back gesture, which closed it; no back gesture over it
    if (android.os.Build.VERSION.SDK_INT >= 29) {
      card.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
        v.setSystemGestureExclusionRects(java.util.Collections.singletonList(new android.graphics.Rect(0, 0, r - l, b - t))));
    }

    card.setAlpha(0f);
    card.setScaleX(.92f);
    card.setScaleY(.92f);
    card.setPivotX(0f);
    card.setPivotY(0f);
    card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    popup.setOnDismissListener(() -> {
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta menu: closed");
      if (shelvesMenu == popup) shelvesMenu = null;
      buildShelves(); // the order or the names may have changed
    });
    popup.showAtLocation(list, Gravity.NO_GRAVITY, 0, 0);
  }

  /** the same collection in a list read again (the objects are new each read) */
  private static @Nullable Tgx101Gazeta.Shelf findSame (List<Tgx101Gazeta.Shelf> in, Tgx101Gazeta.Shelf shelf) {
    for (Tgx101Gazeta.Shelf s : in) if (s.color == shelf.color && s.name.equals(shelf.name) && s.folderId == shelf.folderId) return s;
    return null;
  }

  /** the menu's own shade: off the header's colour toward the letters', as the app's «⋮» menu stands off its screen */
  private static int menuColor () {
    int[] pal = Tgx101Gazeta.palette();
    return me.vkryl.core.ColorUtils.fromToArgb(pal[1], pal[2], .07f);
  }

  private LinearLayout shelfRow (Context ctx, CharSequence title, int color, boolean on, @Nullable View.OnClickListener click) {
    LinearLayout row = new LinearLayout(ctx);
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
    TextView text = new TextView(ctx);
    text.setSingleLine(true);
    text.setEllipsize(TextUtils.TruncateAt.END);
    text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
    text.setIncludeFontPadding(false);
    row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    View stripe = new View(ctx);
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Screen.dp(3f), Screen.dp(22f));
    sp.leftMargin = Screen.dp(12f);
    row.addView(stripe, sp);
    bindShelfRow(row, title, color, on);
    if (click != null) {
      row.setOnClickListener(click);
      row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(50f)));
    }
    return row;
  }

  private void bindShelfRow (LinearLayout row, CharSequence title, int color, boolean on) {
    int[] pal = Tgx101Gazeta.palette();
    TextView text = (TextView) row.getChildAt(0);
    text.setText(title);
    text.setTypeface(on ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
    text.setTextColor(on && color != 0 ? color : pal[2]);
    View stripe = row.getChildAt(1);
    stripe.setVisibility(color != 0 ? View.VISIBLE : View.GONE);
    if (color != 0) stripe.setBackground(Tgx101MessageMenu.roundedPart(color, Screen.dp(1.5f)));
    // the open one: a soft pill of its colour (the letters' for «Все»); a press ripples inside the pill's shape
    int lit = me.vkryl.core.ColorUtils.alphaColor(.14f, color != 0 ? color : pal[2]);
    android.graphics.drawable.Drawable shape = Tgx101MessageMenu.roundedPart(on ? lit : 0, Screen.dp(12f));
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      row.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(me.vkryl.core.ColorUtils.alphaColor(.12f, pal[2])), shape, Tgx101MessageMenu.roundedPart(0xffffffff, Screen.dp(12f))));
    } else {
      row.setBackground(shape); // Android 4: no ripple
    }
  }

  /** a collection was made or changed on its own screen: the title anew, the feed gathered again if it's the one open */
  void shelfChanged (boolean reload) {
    buildShelves();
    if (reload) {
      needShelfReload = true;
      shelfStates.clear(); // a collection's channels changed: its kept feed is not it any more
      shelfShots.clear();
    }
  }

  // ---- (user 2026-12-04 «переход между подборками можно осуществлять по свайпам в газете», the reference does so): a
  // sideways swipe on the feed — to the left the next collection, to the right the one before; from «Все» to the right the
  // feed closes as before. Watched beside the list's own scroll, never taking the touch from it

  private float swipeX, swipeY, swipeDownX;
  private boolean swipeLive, swipeTaken;
  /** the finger went further than a tap allows since it touched the feed: the cards ignore the click */
  private boolean fingerMoved;
  private android.view.VelocityTracker swipeVelocity;

  private static final int SWIPE_PASS = 0, SWIPE_CONSUME = 1, SWIPE_TAKE = 2;

  private int feedSwipe (android.view.MotionEvent e) {
    if (list == null) return SWIPE_PASS;
    invalidateShelfDots();
    switch (e.getActionMasked()) {
      case android.view.MotionEvent.ACTION_DOWN:
        swipeX = swipeDownX = e.getX();
        swipeY = e.getY();
        swipeTaken = false;
        fingerMoved = false;
        swipeLive = hasShelves != null && hasShelves && list.getTranslationX() == 0f && (stripAnimator == null || !stripAnimator.isRunning());
        if (swipeVelocity != null) swipeVelocity.clear();
        else swipeVelocity = android.view.VelocityTracker.obtain();
        swipeVelocity.addMovement(e);
        return SWIPE_PASS;
      case android.view.MotionEvent.ACTION_MOVE: {
        if (swipeVelocity != null) swipeVelocity.addMovement(e);
        float dx = e.getX() - swipeX, dy = e.getY() - swipeY;
        if (Math.hypot(e.getX() - swipeDownX, dy) > Screen.dp(10f)) fingerMoved = true;
        if (!swipeTaken) {
          if (!swipeLive) return SWIPE_PASS;
          if (Math.abs(dy) > Screen.dp(12f) && Math.abs(dy) > Math.abs(dx) * 1.2f) {
            swipeLive = false; // it's a scroll
            return SWIPE_PASS;
          }
          if (Math.abs(dx) > Screen.dp(10f) && Math.abs(dx) > Math.abs(dy) * 1.2f) {
            swipeTaken = true;
            swipeX = e.getX(); // the feed starts moving from here, no jump
            list.animate().cancel();
            slidingIn = false;
            list.stopScroll();
            // (user 2026-12-04 «желе на тексте при свайпах»): the feed moves as one drawn picture and stays opaque
            list.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            list.setAlpha(1f);
            flashShelfDots();
            return SWIPE_TAKE;
          }
          return SWIPE_PASS;
        }
        int active = Tgx101Gazeta.activeShelf(tdlib);
        int next = dx < 0 ? active + 1 : active - 1;
        boolean can = next >= -1 && next < Tgx101Gazeta.shelves(tdlib).size();
        if (can) {
          list.setScaleX(1f);
          list.setTranslationX(dx);
          showPeek(next, dx);
          flashShelfDots(); // the finger still on it: the dots stay
        } else if (active == -1 && dx > 0) {
          list.setScaleX(1f);
          list.setTranslationX(exitResist(dx)); // from «Все» out to the chats: the pull with its catch (ExitPull)
          showPeek(Integer.MIN_VALUE, 0f);
          if (exitPull != null) exitPull.setPull(list.getTranslationX(), true);
        } else {
          if (exitPull != null) exitPull.setPull(0f, false);
          showPeek(Integer.MIN_VALUE, 0f);
          // (user 2026-12-04 «упираюсь в конец списка… пружинит, как в списке чатов у края»): the feed stretches at the edge
          list.setTranslationX(0f);
          list.setPivotX(dx < 0 ? list.getWidth() : 0);
          list.setScaleX(1f + Math.min(.06f, Math.abs(dx) / list.getWidth() * .15f));
        }
        return SWIPE_CONSUME;
      }
      case android.view.MotionEvent.ACTION_UP:
      case android.view.MotionEvent.ACTION_CANCEL: {
        boolean taken = swipeTaken;
        swipeTaken = false;
        swipeLive = false;
        if (!taken) return SWIPE_PASS;
        float total = e.getX() - swipeDownX, vx = 0;
        if (swipeVelocity != null) {
          swipeVelocity.addMovement(e);
          swipeVelocity.computeCurrentVelocity(1000);
          vx = swipeVelocity.getXVelocity();
        }
        int count = Tgx101Gazeta.shelves(tdlib).size(), active = Tgx101Gazeta.activeShelf(tdlib);
        // (user 2026-12-04 video: from «Все» it took several tries): a fifth of the screen or a quick flick is enough
        boolean far = Math.abs(total) > list.getWidth() * .2f || (Math.abs(vx) > Screen.dp(350f) && Math.signum(vx) == Math.signum(total) && Math.abs(total) > Screen.dp(20f));
        int next = total < 0 ? active + 1 : active - 1;
        boolean up = e.getActionMasked() == android.view.MotionEvent.ACTION_UP;
        if (up && far && next >= -1 && next < count) {
          slideToShelf(next, total < 0);
        } else if (up && active == -1 && total > 0 && exitPull != null && exitPull.ready) {
          // (user 2026-12-14 «выход из газеты свайпом нужна другая защита… с вибрацией и грамотной протяжкой»): only let go
          // past the line, held there till the tick — a flick or a short pull no longer leaves
          org.thunderdog.challegram.Tgx101Diag.mark("gazeta: pulled past the line from «Все» and let go — out to the chats");
          exitPull.setPull(0f, false);
          list.setLayerType(View.LAYER_TYPE_NONE, null);
          navigateBack();
        } else {
          if (exitPull != null) {
            if (active == -1 && total > Screen.dp(EXIT_LINE_DP)) org.thunderdog.challegram.Tgx101Diag.mark("gazeta: exit pull let go " + (exitPull.over ? "before the tick" : "short of the line") + " — stays");
            exitPull.release();
          }
          slideBack();
        }
        return SWIPE_CONSUME;
      }
    }
    return swipeTaken ? SWIPE_CONSUME : SWIPE_PASS;
  }

  // ---- (user 2026-12-14 «выход из газеты свайпом нужна другая защита, по типу как у нас уже есть везде по системе, с вибрацией и
  // грамотной протяжкой»): the exit from «Все» works as the pull to search (Tgx101PullSearch) — the feed follows the finger
  // ever more stiffly, a circle with the arrow comes out from the left edge and its ring fills; past the line the finger stays
  // 0.15 s (the ring closes, the circle turns blue, one tick) and the feed closes only when let go there

  // (user 2026-12-14 «область смахивания сделай меньше, для выхода из газеты далеко нужно тянуть палец»): the line ~72 dp of the
  // finger's way with the 10 dp before the swipe is taken (was 178) — the feed keeps up with the finger up to it, stiff only beyond
  private static final float EXIT_LINE_DP = 56f;
  private static final long EXIT_HOLD_MS = 150;
  private @Nullable ExitPull exitPull;

  /** where the feed stands for the finger's way: half of it up to the line, then ever less */
  private static float exitResist (float dx) {
    float line = Screen.dp(EXIT_LINE_DP);
    final float k = .9f;
    if (dx <= line / k) return dx * k;
    float beyond = dx - line / k;
    return line + beyond * .25f / (1f + beyond / Screen.dp(240f));
  }

  private final class ExitPull extends View {
    float pull;
    boolean over, ready, live;
    long overAt;
    private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF arc = new android.graphics.RectF();
    private @Nullable android.graphics.drawable.Drawable icon;
    private @Nullable android.animation.ValueAnimator back;
    private final Runnable arm = () -> {
      if (live && over) {
        ready = true;
        org.thunderdog.challegram.tool.Tgx101Haptics.play(org.thunderdog.challegram.tool.Tgx101Haptics.CLICK);
        invalidate();
      }
    };

    ExitPull (Context context) {
      super(context);
      setWillNotDraw(false);
    }

    void setPull (float tx, boolean finger) {
      if (back != null) back.cancel();
      live = finger;
      pull = Math.max(0f, tx);
      boolean nowOver = finger && pull >= Screen.dp(EXIT_LINE_DP);
      if (nowOver != over) {
        over = nowOver;
        overAt = android.os.SystemClock.uptimeMillis();
        removeCallbacks(arm);
        if (nowOver) postDelayed(arm, EXIT_HOLD_MS);
        else ready = false;
      }
      if (!finger) ready = false;
      invalidate();
    }

    /** let go short of it: the circle goes back in with the feed */
    void release () {
      removeCallbacks(arm);
      live = over = ready = false;
      if (pull <= 0f) return;
      back = android.animation.ValueAnimator.ofFloat(pull, 0f);
      back.setDuration(220L);
      back.setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR);
      back.addUpdateListener(a -> {
        pull = (float) a.getAnimatedValue();
        invalidate();
      });
      back.start();
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      if (pull <= 0f) return;
      float line = Screen.dp(EXIT_LINE_DP);
      float progress = Math.min(.85f, pull / line * .85f);
      if (over && !ready) {
        progress = .85f + .15f * Math.min(1f, (android.os.SystemClock.uptimeMillis() - overAt) / (float) EXIT_HOLD_MS);
        postInvalidateOnAnimation();
      } else if (ready) {
        progress = 1f;
      }
      float radius = Screen.dp(20f);
      // in the middle of the strip the feed left open, coming out from behind the edge
      float cx = Math.min(pull, line * 1.3f) / 2f;
      float cy = getHeight() / 2f;
      float alpha = Math.min(1f, pull / Screen.dp(24f));
      boolean isReady = ready && live;
      int accent = Theme.getColor(ColorId.fillingPositive);
      int filling = Theme.getColor(ColorId.filling);
      paint.setStyle(android.graphics.Paint.Style.FILL);
      paint.setColor(me.vkryl.core.ColorUtils.alphaColor(.18f * alpha, 0xff000000));
      c.drawCircle(cx, cy + Screen.dp(1.5f), radius + Screen.dp(1f), paint);
      paint.setColor(me.vkryl.core.ColorUtils.alphaColor(alpha, isReady ? accent : filling));
      c.drawCircle(cx, cy, radius, paint);
      if (!isReady) {
        float ring = radius - Screen.dp(4f);
        paint.setStyle(android.graphics.Paint.Style.STROKE);
        paint.setStrokeWidth(Screen.dp(2.5f));
        paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        paint.setColor(me.vkryl.core.ColorUtils.alphaColor(alpha * .25f, accent));
        c.drawCircle(cx, cy, ring, paint);
        paint.setColor(me.vkryl.core.ColorUtils.alphaColor(alpha, accent));
        arc.set(cx - ring, cy - ring, cx + ring, cy + ring);
        c.drawArc(arc, -90f, 360f * progress, false, paint);
      }
      if (icon == null) {
        icon = org.thunderdog.challegram.tool.Drawables.get(getResources(), R.drawable.baseline_arrow_back_24);
        if (icon != null) icon = icon.mutate();
      }
      if (icon != null) {
        int size = Screen.dp(isReady ? 22f : 18f);
        icon.setColorFilter(org.thunderdog.challegram.tool.Paints.getColorFilter(isReady ? 0xffffffff : accent));
        icon.setAlpha((int) (255 * alpha));
        icon.setBounds((int) (cx - size / 2f), (int) (cy - size / 2f), (int) (cx + size / 2f), (int) (cy + size / 2f));
        icon.draw(c);
      }
    }
  }

  /** the feed goes on from where the finger left it, the other collection comes in from the far side */
  // ---- (user 2026-12-05 «переходы между папками — бесшовно, как свайпы между чатами»): the next collection comes in
  // beside the feed, moving with it as one strip — its picture as it was left (taken when leaving it, half the size), or,
  // never opened yet, its name in its colour over grey cards; let go, the strip glides on and the live feed takes the
  // picture's place where it stands, so no seam shows
  private final java.util.HashMap<String, Bitmap> shelfShots = new java.util.HashMap<>();
  private @Nullable ShelfPeek shelfPeek;
  private int peekAt = Integer.MIN_VALUE;
  private @Nullable android.animation.ValueAnimator stripAnimator;

  private void takeShelfShot () {
    if (list == null || list.getWidth() <= 0 || list.getHeight() <= 0 || !loaded || posts.isEmpty()) return;
    try {
      int w = list.getWidth() / 2, h = list.getHeight() / 2;
      Bitmap shot = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
      android.graphics.Canvas c = new android.graphics.Canvas(shot);
      c.drawColor(Tgx101Gazeta.palette()[0]);
      c.scale(.5f, .5f);
      list.draw(c);
      Bitmap old = shelfShots.put(placeKey(), shot);
      if (old != null && old != shot && shelfPeek != null && shelfPeek.shot != old) old.recycle();
    } catch (Throwable t) {
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta: no picture of the collection — " + t.getClass().getSimpleName());
    }
  }

  private final class ShelfPeek extends View {
    @Nullable Bitmap shot;
    int shelf;
    private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);
    private final android.text.TextPaint text = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF rect = new android.graphics.RectF();
    private final android.graphics.Rect dst = new android.graphics.Rect();

    ShelfPeek (Context context) {
      super(context);
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      int[] pal = Tgx101Gazeta.palette();
      c.drawColor(pal[0]);
      if (shot != null && !shot.isRecycled()) {
        dst.set(0, 0, getWidth(), getHeight());
        c.drawBitmap(shot, null, dst, paint);
        return;
      }
      // never opened: its name in its colour, grey cards under it
      List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
      String name = shelf >= 0 && shelf < shelves.size() ? shelves.get(shelf).name : Lang.getString(R.string.Tgx101GazetaShelfAll);
      int color = shelf >= 0 && shelf < shelves.size() ? shelves.get(shelf).color : pal[2];
      float top = HeaderView.getTopOffset() + Size.getHeaderPortraitSize() + Screen.dp(24f);
      text.setTypeface(Fonts.getRobotoMedium());
      text.setTextSize(Screen.dp(22f));
      text.setColor(color);
      c.drawText(name, Screen.dp(20f), top + Screen.dp(22f), text);
      paint.setColor(pal[1]);
      float y = top + Screen.dp(44f);
      for (int i = 0; i < 4 && y < getHeight(); i++) {
        rect.set(0, y, getWidth(), y + Screen.dp(i % 2 == 0 ? 150f : 110f));
        c.drawRect(rect, paint);
        y = rect.bottom + Screen.dp(Tgx101Gazeta.channelGap());
      }
    }
  }

  /** the collection beside the feed while it moves: `at`, or none (Integer.MIN_VALUE) */
  private void showPeek (int at, float listTx) {
    if (shelfPeek == null || list == null) return;
    if (at == Integer.MIN_VALUE) {
      if (shelfPeek.getVisibility() != View.GONE) shelfPeek.setVisibility(View.GONE);
      peekAt = Integer.MIN_VALUE;
      return;
    }
    if (peekAt != at) {
      peekAt = at;
      shelfPeek.shelf = at;
      shelfPeek.shot = shelfShots.get(placeKeyFor(at));
      shelfPeek.invalidate();
    }
    if (shelfPeek.getVisibility() != View.VISIBLE) shelfPeek.setVisibility(View.VISIBLE);
    if (shelfPeek.getAlpha() != 1f) {
      shelfPeek.animate().cancel();
      shelfPeek.setAlpha(1f);
    }
    float w = list.getWidth();
    shelfPeek.setTranslationX(listTx + (listTx < 0 ? w : -w));
  }

  /** glides the strip from where the finger left it to the collection `at` (toLeft: it comes in from the right) */
  private void slideToShelf (int at, boolean toLeft) {
    if (list == null) return;
    final float w = list.getWidth();
    list.animate().cancel();
    if (stripAnimator != null) stripAnimator.cancel();
    slidingIn = false;
    if (list.getLayerType() != View.LAYER_TYPE_HARDWARE) list.setLayerType(View.LAYER_TYPE_HARDWARE, null);
    list.setScaleX(1f);
    list.setAlpha(1f);
    float from = list.getTranslationX();
    if (from == 0f || (from < 0) != toLeft) from = toLeft ? -.001f : .001f; // from the menu: from where it stands
    final float target = toLeft ? -w : w;
    showPeek(at, from);
    flashShelfDots();
    stripAnimator = android.animation.ValueAnimator.ofFloat(from, target);
    stripAnimator.setDuration((long) (120 + 180 * Math.abs(target - from) / Math.max(1f, w)));
    stripAnimator.setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR);
    stripAnimator.addUpdateListener(a -> {
      float tx = (float) a.getAnimatedValue();
      list.setTranslationX(tx);
      showPeek(at, tx);
      invalidateShelfDots();
    });
    stripAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
      boolean cancelled;

      @Override
      public void onAnimationCancel (android.animation.Animator animation) {
        cancelled = true;
      }

      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (cancelled) return;
        // the peek, now where the feed was, covers it while the live feed takes the collection's place under it
        if (shelfPeek != null) shelfPeek.setTranslationX(0f);
        switchShelf(at);
        list.setTranslationX(0f);
        list.setLayerType(View.LAYER_TYPE_NONE, null);
        invalidateShelfDots();
        flashShelfDots(); // 2 s from where it stopped
        // (user 2026-12-05 video «видео мигает обложкой вначале»): the picture — its videos on the frame they were left on —
        // stays over the live feed while the videos decode on from there and the pictures load past their blurred
        // previews, then fades away
        list.postDelayed(() -> {
          if (shelfPeek == null || peekAt != at || list.getTranslationX() != 0f) return;
          shelfPeek.animate().alpha(0f).setDuration(150L).withEndAction(() -> {
            showPeek(Integer.MIN_VALUE, 0f);
            shelfPeek.setAlpha(1f);
          }).start();
        }, 180L);
      }
    });
    stripAnimator.start();
  }

  /** the strip back where it was: the swipe didn't go far enough */
  private void slideBack () {
    if (list == null) return;
    if (stripAnimator != null) stripAnimator.cancel();
    final int at = peekAt;
    stripAnimator = android.animation.ValueAnimator.ofFloat(list.getTranslationX(), 0f);
    stripAnimator.setDuration(220L);
    stripAnimator.setInterpolator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR);
    stripAnimator.addUpdateListener(a -> {
      float tx = (float) a.getAnimatedValue();
      list.setTranslationX(tx);
      if (at != Integer.MIN_VALUE && tx != 0f) showPeek(at, tx);
      invalidateShelfDots();
    });
    list.animate().scaleX(1f).setDuration(220L).start();
    stripAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        showPeek(Integer.MIN_VALUE, 0f);
        list.setLayerType(View.LAYER_TYPE_NONE, null);
      }
    });
    stripAnimator.start();
  }

  @Override
  public boolean canSlideBackFrom (org.thunderdog.challegram.navigation.NavigationController navigationController, float x, float y) {
    // a swipe to the right goes to the collection before; from «Все» it closes the feed only pulled far (the feed's own swipe)
    if (hasShelves != null && hasShelves) return false;
    return super.canSlideBackFrom(navigationController, x, y);
  }

  /** a collection's feed as it was left: its posts and the place to the pixel (user 2026-12-05 video: back in «Все» the
   * feed was gathered anew — it came in empty, its posts fell in from the top, the videos started over, the place was the
   * top post's, not where it was stopped) */
  private static final class ShelfState {
    final ArrayList<Tgx101Gazeta.Post> posts;
    final int index, offset;
    final @Nullable Tgx101Gazeta.Post anchor;

    ShelfState (List<Tgx101Gazeta.Post> posts, int index, int offset, @Nullable Tgx101Gazeta.Post anchor) {
      this.posts = new ArrayList<>(posts);
      this.index = index;
      this.offset = offset;
      this.anchor = anchor;
    }
  }

  private final java.util.HashMap<String, ShelfState> shelfStates = new java.util.HashMap<>();

  /** the first post on screen and how far its top is from the list's: [index, offset], or null */
  private @Nullable int[] exactPlace () {
    LinearLayoutManager manager = list != null ? (LinearLayoutManager) list.getLayoutManager() : null;
    if (manager == null || !loaded || posts.isEmpty()) return null;
    int first = manager.findFirstVisibleItemPosition();
    View v = first != RecyclerView.NO_POSITION ? manager.findViewByPosition(first) : null;
    if (v == null || first >= posts.size()) return null;
    RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) v.getLayoutParams();
    return new int[] {first, manager.getDecoratedTop(v) - lp.topMargin - list.getPaddingTop()};
  }

  /** another shelf: its own feed — as it was left if it was seen this time, else gathered anew where it was left */
  private void switchShelf (int at) {
    if (Tgx101Gazeta.activeShelf(tdlib) == at && loaded) return;
    takeShelfShot(); // the picture the strip shows coming back here
    int[] place = exactPlace();
    if (place != null) {
      Tgx101Gazeta.Post top = posts.get(place[0]);
      shelfStates.put(placeKey(), new ShelfState(posts, place[0], place[1], unreadAnchor));
      savePlace(placeKey(), new long[] {top.chatId, top.first().id, place[1]}, 0);
    }
    Tgx101Gazeta.setActiveShelf(tdlib, at);
    org.thunderdog.challegram.Tgx101Diag.mark("gazeta: shelf " + at);
    buildShelves();
    ShelfState kept = shelfStates.get(placeKey());
    if (kept != null && !kept.posts.isEmpty()) {
      restoreShelf(kept);
    } else {
      reloadAll();
    }
  }

  private void restoreShelf (ShelfState kept) {
    loaded = true;
    waitingPortion = null;
    waitingComplete = false;
    rememberedIndex = -1;
    posts.clear();
    posts.addAll(kept.posts);
    unreadAnchor = kept.anchor;
    adapter.notifyDataSetChanged();
    if (empty != null) empty.setVisibility(View.GONE);
    LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
    if (manager != null) manager.scrollToPositionWithOffset(Math.min(kept.index, posts.size() - 1), kept.offset);
    org.thunderdog.challegram.Tgx101Diag.mark("gazeta: collection kept, " + posts.size() + " posts, at " + kept.index + " " + kept.offset + " px");
    list.post(() -> {
      markVisibleRead();
      updateArrow();
    });
    load(); // what came since joins by date, the place stays
  }

  private void reloadAll () {
    loaded = false;
    waitingPortion = null;
    waitingComplete = false;
    unreadAnchor = null;
    rememberedIndex = -1;
    posts.clear();
    adapter.notifyDataSetChanged();
    if (empty != null) {
      empty.setText(Lang.getString(R.string.Tgx101GazetaLoading));
      empty.setVisibility(View.VISIBLE);
    }
    updateArrow();
    load();
  }

  void addShelf (org.thunderdog.challegram.navigation.ViewController<?> host) {
    host.showOptions(Lang.getString(R.string.Tgx101GazetaShelfNew), new int[] {R.id.btn_tgx101GazetaChannel, R.id.btn_folder},
      new String[] {Lang.getString(R.string.Tgx101GazetaShelfPick), Lang.getString(R.string.Tgx101GazetaShelfFromFolder)}, null,
      new int[] {R.drawable.baseline_playlist_add_check_24, R.drawable.baseline_folder_24}, (v, id) -> {
        if (id == R.id.btn_folder) {
          chooseFolder(host);
        } else {
          Tgx101GazetaShelfController c = new Tgx101GazetaShelfController(context(), tdlib).setFeed(this);
          c.setArguments(-1);
          host.navigateTo(c);
        }
        return true;
      });
  }

  private boolean needShelfReload;

  private void chooseFolder (org.thunderdog.challegram.navigation.ViewController<?> host) {
    TdApi.ChatFolderInfo[] folders = tdlib.chatFolders();
    if (folders == null || folders.length == 0) {
      UI.showToast(R.string.Tgx101GazetaShelfNoFolders, android.widget.Toast.LENGTH_SHORT);
      return;
    }
    int[] ids = new int[folders.length], icons = new int[folders.length];
    String[] names = new String[folders.length];
    for (int i = 0; i < folders.length; i++) {
      ids[i] = i + 1;
      names[i] = TD.toCharSequence(folders[i].name).toString();
      icons[i] = TD.findFolderIcon(folders[i].icon, R.drawable.baseline_folder_24);
    }
    host.showOptions(Lang.getString(R.string.Tgx101GazetaShelfFromFolder), ids, names, null, icons, (v, id) -> {
      TdApi.ChatFolderInfo folder = folders[id - 1];
      List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
      Tgx101Gazeta.Shelf made = new Tgx101Gazeta.Shelf(names[id - 1], folder.id, null);
      made.color = Tgx101Gazeta.nextShelfColor(shelves);
      shelves.add(made);
      Tgx101Gazeta.setShelves(tdlib, shelves);
      switchShelf(shelves.size() - 1);
      return true;
    });
  }

  private void shelfMenu (int at) {
    List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
    if (at < 0 || at >= shelves.size()) return;
    Tgx101Gazeta.Shelf shelf = shelves.get(at);
    List<Integer> ids = new ArrayList<>();
    List<String> names = new ArrayList<>();
    List<Integer> icons = new ArrayList<>();
    List<Integer> colors = new ArrayList<>();
    ids.add(R.id.btn_edit); names.add(Lang.getString(R.string.Tgx101GazetaShelfEdit)); icons.add(R.drawable.baseline_edit_24); colors.add(OptionColor.NORMAL);
    ids.add(R.id.btn_delete); names.add(Lang.getString(R.string.Delete)); icons.add(R.drawable.baseline_delete_24); colors.add(OptionColor.RED);
    int[] idArr = new int[ids.size()], iconArr = new int[ids.size()], colorArr = new int[ids.size()];
    for (int i = 0; i < idArr.length; i++) { idArr[i] = ids.get(i); iconArr[i] = icons.get(i); colorArr[i] = colors.get(i); }
    showOptions(shelf.title(), idArr, names.toArray(new String[0]), colorArr, iconArr, (v, id) -> {
      if (id == R.id.btn_edit) {
        Tgx101GazetaShelfController c = new Tgx101GazetaShelfController(context(), tdlib).setFeed(this);
        c.setArguments(at);
        navigateTo(c);
      } else if (id == R.id.btn_delete) {
        List<Tgx101Gazeta.Shelf> now = Tgx101Gazeta.shelves(tdlib);
        if (at >= now.size()) return true;
        int active = Tgx101Gazeta.activeShelf(tdlib);
        now.remove(at);
        Tgx101Gazeta.setShelves(tdlib, now);
        if (active == at) {
          switchShelf(-1);
        } else {
          if (active > at) Tgx101Gazeta.setActiveShelf(tdlib, active - 1);
          buildShelves();
        }
      }
      return true;
    });
  }

  private String placeKey () {
    return placeKeyFor(Tgx101Gazeta.activeShelf(tdlib));
  }

  private String placeKeyFor (int shelf) {
    List<Tgx101Gazeta.Shelf> all = Tgx101Gazeta.shelves(tdlib);
    // by the collection's colour, not its place: moving it in the menu keeps where it was read to
    return "tgx101_gazeta_at_" + tdlib.id() + (shelf >= 0 && shelf < all.size() ? "_c" + Integer.toHexString(all.get(shelf).color) : "");
  }

  private int rememberedIndex = -1;

  /** the post at the top of the feed, kept for the next opening */
  private void rememberPlace () {
    LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
    if (manager == null || !loaded) return;
    int first = manager.findFirstCompletelyVisibleItemPosition();
    if (first == RecyclerView.NO_POSITION) first = manager.findFirstVisibleItemPosition();
    if (first < 0 || first >= posts.size() || first == rememberedIndex) return;
    rememberedIndex = first; // written once per post, not on every scrolled pixel
    Tgx101Gazeta.Post post = posts.get(first);
    savePlace(placeKey(), new long[] {post.chatId, post.first().id}, 600);
  }

  // (journal of a Lenovo S820, Android 4.2, 2026-12-22: the feed stood 2.2 and 2.4 s in this write while it scrolled): the
  // place is written off the main thread, at most once in 600 ms; until then it is read from here
  private static final java.util.Map<String, long[]> placesToSave = new java.util.HashMap<>();

  private static void savePlace (String key, long[] place, int delayMs) {
    synchronized (placesToSave) {
      placesToSave.put(key, place);
    }
    org.thunderdog.challegram.core.Background.instance().post(() -> {
      final long[] latest;
      synchronized (placesToSave) {
        latest = placesToSave.get(key);
      }
      if (latest == null) return; // an earlier task has written it
      org.thunderdog.challegram.unsorted.Settings.instance().pmc().putLongArray(key, latest);
      synchronized (placesToSave) {
        if (placesToSave.get(key) == latest) placesToSave.remove(key);
      }
    }, delayMs);
  }

  private static @Nullable long[] savedPlace (String key) {
    synchronized (placesToSave) {
      long[] place = placesToSave.get(key);
      if (place != null) return place;
    }
    return org.thunderdog.challegram.unsorted.Settings.instance().pmc().getLongArray(key);
  }

  private int placeIndex () {
    long[] at = savedPlace(placeKey());
    if (at == null || at.length < 2) return -1;
    for (int i = 0; i < posts.size(); i++) {
      Tgx101Gazeta.Post post = posts.get(i);
      if (post.chatId != at[0]) continue;
      for (TdApi.Message m : post.messages) if (m.id == at[1]) return i;
    }
    return -1;
  }

  // a post that came into view is read, in its channel too (user: «пролистанный пост = прочитан»)
  // ---- (user 2026-10-29, the feed of another app shown side by side: «у них стрелка норм работает, у нас было криво; и у
  // нас нигде не отображается, где начинаются непрочитанные»): a «Unread messages» mark over the first post that was
  // unread when the feed opened (it stays there, as in a chat); an arrow bottom right with the number of unread posts —
  // the first tap glides to the mark (put under the header), the next one to the end; at the end it is gone

  private @Nullable Tgx101Gazeta.Post unreadAnchor;
  private @Nullable FrameLayout arrowWrap;
  private @Nullable TextView arrowCounter;
  private boolean arrowShown;
  private boolean arrowGoingDown = true;
  private int arrowScrollDy;

  private final class UnreadMark extends RecyclerView.ItemDecoration {
    private final android.text.TextPaint paint = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Paint fill = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF rect = new android.graphics.RectF();

    private boolean isAnchor (View child, RecyclerView parent) {
      int position = parent.getChildAdapterPosition(child);
      return unreadAnchor != null && position != RecyclerView.NO_POSITION && position < posts.size() && posts.get(position) == unreadAnchor && position > 0;
    }

    @Override
    public void getItemOffsets (@NonNull android.graphics.Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
      if (isAnchor(view, parent)) outRect.top = Screen.dp(36f);
    }

    private final android.graphics.Paint thread = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

    @Override
    public void onDraw (@NonNull android.graphics.Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
      // a channel's thread (variant «В») goes on through the gap between its posts
      for (int i = 0; i < parent.getChildCount(); i++) {
        View child = parent.getChildAt(i);
        if (!(child instanceof Card)) continue;
        Card card = (Card) child;
        if (!card.inRun || !card.runPrev) continue;
        RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) child.getLayoutParams();
        float x = child.getLeft() + child.getTranslationX() + card.pad + Screen.dp(.75f);
        float bottom = child.getTop() + child.getTranslationY();
        thread.setStrokeWidth(Screen.dp(1.5f));
        thread.setColor(card.threadPaint.getColor());
        c.drawLine(x, bottom - lp.topMargin, x, bottom, thread);
      }
      for (int i = 0; i < parent.getChildCount(); i++) {
        View child = parent.getChildAt(i);
        if (!isAnchor(child, parent)) continue;
        int[] pal = Tgx101Gazeta.palette();
        String text = Lang.getString(R.string.Tgx101GazetaUnreadMark);
        paint.setTextSize(Screen.dp(13f));
        paint.setTypeface(Fonts.getRobotoMedium());
        paint.setColor(pal[3]);
        float w = paint.measureText(text) + Screen.dp(24f), h = Screen.dp(24f);
        RecyclerView.LayoutParams lp = (RecyclerView.LayoutParams) child.getLayoutParams();
        float cy = child.getTop() + child.getTranslationY() - lp.topMargin - Screen.dp(18f);
        float cx = parent.getWidth() / 2f;
        rect.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
        fill.setColor(pal[1]);
        c.drawRoundRect(rect, h / 2f, h / 2f, fill);
        c.drawText(text, cx - paint.measureText(text) / 2f, cy - (paint.descent() + paint.ascent()) / 2f, paint);
      }
    }
  }

  // ---- (user 2026-12-05 mock-up «2 — точки»): which collection is open — a dot each, «Все» first, the open one drawn
  // long in its colour; under the header's lower edge, going up with it under the status bar when it slides away; during
  // a swipe the long dot runs between them with the finger
  private @Nullable ShelfDots shelfDots;
  private boolean slidingIn;

  private final class ShelfDots extends View {
    private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF rect = new android.graphics.RectF();
    private final int[] loc = new int[2];

    ShelfDots (Context context) {
      super(context);
      setWillNotDraw(false);
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      if (hasShelves == null || !hasShelves || list == null) return;
      List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
      int n = shelves.size() + 1;
      if (n < 2) return;
      int[] pal = Tgx101Gazeta.palette();
      float pos = Tgx101Gazeta.activeShelf(tdlib) + 1;
      float w = list.getWidth();
      float tx = list.getTranslationX();
      if (!slidingIn && w > 0 && tx != 0f) {
        pos -= Math.max(-1f, Math.min(1f, tx / w)); // the finger to the left — on toward the next
      }
      pos = Math.max(0f, Math.min(n - 1, pos));
      // (user 2026-12-05 «пилюлю опустим вниз на уровень со стрелкой, с полупрозрачной подложкой»): centred at the bottom,
      // on the line of the arrow's middle, over a see-through pill of the header's colour
      float dot = Screen.dp(6f), wide = Screen.dp(18f), gap = Screen.dp(6f);
      float cy = getHeight() - (Screen.dp(16f) + MainController.tgx101CapsuleSpace() + Screen.dp(22f));
      float y = cy - dot / 2f;
      float total = (n - 1) * (dot + gap) + wide;
      float x = (getWidth() - total) / 2f;
      float padX = Screen.dp(9f), padY = Screen.dp(7f);
      rect.set(x - padX, y - padY, x + total + padX, y + dot + padY);
      paint.setColor(me.vkryl.core.ColorUtils.alphaColor(.72f, pal[1]));
      c.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, paint);
      for (int i = 0; i < n; i++) {
        float near = Math.max(0f, 1f - Math.abs(pos - i));
        float dw = dot + (wide - dot) * near;
        int own = i == 0 ? pal[2] : shelves.get(i - 1).color;
        int idle = me.vkryl.core.ColorUtils.alphaColor(.35f, pal[3]);
        paint.setColor(me.vkryl.core.ColorUtils.fromToArgb(idle, own, near));
        rect.set(x, y, x + dw, y + dot);
        c.drawRoundRect(rect, dot / 2f, dot / 2f, paint);
        x += dw + gap;
      }
      if (tx != 0f) androidx.core.view.ViewCompat.postInvalidateOnAnimation(this); // follows the feed while it moves
    }
  }

  private void invalidateShelfDots () {
    if (shelfDots != null) shelfDots.invalidate();
  }

  // (user 2026-12-05 «точки только во время свайпа, первые 2 секунды, и тихо затухнуть»)
  private final Runnable hideShelfDots = () -> {
    if (shelfDots != null) shelfDots.animate().alpha(0f).setDuration(400L).start();
  };

  /** the dots come for a swipe or a switch and go quietly 2 s after the feed stops */
  private void flashShelfDots () {
    if (shelfDots == null) return;
    shelfDots.removeCallbacks(hideShelfDots);
    if (shelfDots.getAlpha() < 1f) shelfDots.animate().alpha(1f).setDuration(120L).start();
    shelfDots.postDelayed(hideShelfDots, 1500L); // (user 2026-12-05 «скрывай чуть раньше»)
  }

  private void tgx101AddArrow (Context context) {
    arrowWrap = new FrameLayout(context);
    int size = Screen.dp(44f);
    ImageView arrow = new ImageView(context);
    arrow.setScaleType(ImageView.ScaleType.CENTER);
    arrow.setImageResource(R.drawable.baseline_keyboard_arrow_down_24);
    android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
    circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
    arrow.setBackground(circle);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) arrow.setElevation(Screen.dp(3f));
    FrameLayout.LayoutParams ap = new FrameLayout.LayoutParams(size, size, Gravity.BOTTOM | Gravity.RIGHT);
    ap.topMargin = Screen.dp(10f);
    arrowWrap.addView(arrow, ap);
    arrowCounter = new TextView(context);
    arrowCounter.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
    arrowCounter.setTypeface(Fonts.getRobotoMedium());
    arrowCounter.setTextColor(0xffffffff);
    arrowCounter.setGravity(Gravity.CENTER);
    arrowCounter.setMinWidth(Screen.dp(22f));
    arrowCounter.setPadding(Screen.dp(6f), 0, Screen.dp(6f), 0);
    android.graphics.drawable.GradientDrawable pill = new android.graphics.drawable.GradientDrawable();
    pill.setCornerRadius(Screen.dp(11f));
    pill.setColor(Theme.getColor(ColorId.badge));
    arrowCounter.setBackground(pill);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) arrowCounter.setElevation(Screen.dp(4f));
    arrowWrap.addView(arrowCounter, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(22f), Gravity.TOP | Gravity.CENTER_HORIZONTAL));
    FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(size, size + Screen.dp(10f), Gravity.BOTTOM | Gravity.RIGHT);
    wp.rightMargin = Screen.dp(12f);
    wp.bottomMargin = Screen.dp(16f) + MainController.tgx101CapsuleSpace();
    arrowWrap.setOnClickListener(v -> arrowTap());
    arrowWrap.setAlpha(0f);
    arrowWrap.setVisibility(View.GONE);
    root.addView(arrowWrap, wp);
    tintArrow();
  }

  private void tintArrow () {
    if (arrowWrap == null) return;
    int[] pal = Tgx101Gazeta.palette();
    ImageView arrow = (ImageView) arrowWrap.getChildAt(0);
    ((android.graphics.drawable.GradientDrawable) arrow.getBackground()).setColor(pal[1]);
    arrow.setColorFilter(new android.graphics.PorterDuffColorFilter(pal[3], android.graphics.PorterDuff.Mode.SRC_IN));
  }

  private int unreadCount () {
    int count = 0;
    for (Tgx101Gazeta.Post p : posts) if (p.unread) count++;
    return count;
  }

  private void updateArrow () {
    if (arrowWrap == null || list == null) return;
    boolean show = loaded && !posts.isEmpty() && list.canScrollVertically(1) && arrowGoingDown;
    int count = show ? unreadCount() : 0;
    if (arrowCounter != null) {
      arrowCounter.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
      if (count > 0) arrowCounter.setText(org.thunderdog.challegram.tool.Strings.buildCounter(count));
    }
    if (show == arrowShown) return;
    arrowShown = show;
    arrowWrap.animate().cancel();
    if (show) {
      arrowWrap.setVisibility(View.VISIBLE);
      arrowWrap.animate().alpha(1f).setDuration(150).start();
    } else {
      arrowWrap.animate().alpha(0f).setDuration(150).withEndAction(() -> {
        if (!arrowShown) arrowWrap.setVisibility(View.GONE);
      }).start();
    }
  }

  private void arrowTap () {
    LinearLayoutManager manager = list != null ? (LinearLayoutManager) list.getLayoutManager() : null;
    if (manager == null || posts.isEmpty()) return;
    setAutoScroll(false);
    int first = manager.findFirstVisibleItemPosition();
    int target = -1;
    for (int i = 0; i < posts.size(); i++) if (posts.get(i).unread) { target = i; break; }
    // the first unread post further down than the next screen — to it; otherwise (or nothing unread) — to the end.
    // (user 2026-11-01 «стрелка не пролистывает до конца, а листает по чуть-чуть»): the posts are read as they pass, so
    // the first unread is nearly always the one right under the screen — each tap moved the feed 3–4 posts
    int last = manager.findLastVisibleItemPosition();
    // (group 2026-11-04 09:16 «первое нажатие точно ведёт к непрочитанному? часто сразу вниз», «счётчик не сбрасывается»):
    // the first tap after the finger always goes to the first unread, even right under the screen, the next one to the end;
    // going to the end passes everything over, so all of it counts as read and the counter goes away
    if (target == -1 || target <= first || arrowWentToUnread) target = posts.size() - 1;
    boolean toEnd = target == posts.size() - 1;
    arrowWentToUnread = !toEnd;
    if (toEnd) {
      markRead(0, posts.size() - 1);
      updateArrow();
    }
    org.thunderdog.challegram.Tgx101Diag.mark("gazeta: arrow → " + (toEnd ? "the end" : "the first unread, post " + target + " of " + posts.size()));
    final int to = target;
    final int topOffset = Screen.dp(4f) + Size.getHeaderPortraitSize() + shelvesHeight() - shelvesShift() + (posts.get(to) == unreadAnchor ? Screen.dp(36f) : 0);
    // far away: stand a few posts before, then one quick glide the rest of the way
    if (Math.abs(to - first) > 4) {
      int pre = to > first ? Math.max(0, to - 3) : Math.min(posts.size() - 1, to + 3);
      manager.scrollToPositionWithOffset(pre, topOffset);
    }
    list.post(() -> {
      androidx.recyclerview.widget.LinearSmoothScroller scroller = new androidx.recyclerview.widget.LinearSmoothScroller(context) {
        @Override
        protected int getVerticalSnapPreference () {
          return toEnd ? SNAP_TO_END : SNAP_TO_START;
        }

        @Override
        public int calculateDtToFit (int viewStart, int viewEnd, int boxStart, int boxEnd, int snapPreference) {
          if (snapPreference == SNAP_TO_START) return boxStart + topOffset - list.getPaddingTop() - viewStart;
          return super.calculateDtToFit(viewStart, viewEnd, boxStart, boxEnd, snapPreference);
        }

        @Override
        protected float calculateSpeedPerPixel (android.util.DisplayMetrics metrics) {
          return 40f / metrics.densityDpi; // quick, as a jump
        }
      };
      scroller.setTargetPosition(to);
      manager.startSmoothScroll(scroller);
    });
  }

  private boolean arrowWentToUnread;

  private void markVisibleRead () {
    if (!loaded || list == null) return;
    LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
    if (manager == null) return;
    int first = manager.findFirstVisibleItemPosition(), last = manager.findLastVisibleItemPosition();
    if (first == RecyclerView.NO_POSITION) return;
    markRead(first, last);
  }

  private void markRead (int first, int last) {
    Map<Long, List<Long>> byChat = new HashMap<>();
    for (int i = first; i <= last && i < posts.size(); i++) {
      Tgx101Gazeta.Post post = posts.get(i);
      if (!post.unread) continue;
      post.unread = false;
      List<Long> ids = byChat.get(post.chatId);
      if (ids == null) byChat.put(post.chatId, ids = new ArrayList<>());
      for (long id : post.ids()) ids.add(id);
    }
    for (Map.Entry<Long, List<Long>> e : byChat.entrySet()) {
      // (user 2026-10-28 «висит 5 непрочитанных, а всё прочитано»): what the feed doesn't show — service messages,
      // polls and the like, filtered posts — stayed unread after the channel's newest post was seen; seeing it reads
      // the channel up to its very last message
      if (!Tgx101Gazeta.truncated.contains(e.getKey()) && isNewestOfChat(e.getKey(), e.getValue())) {
        TdApi.Chat chat = tdlib.chat(e.getKey());
        if (chat != null && chat.lastMessage != null && !e.getValue().contains(chat.lastMessage.id)) e.getValue().add(chat.lastMessage.id);
      }
      long[] ids = new long[e.getValue().size()];
      for (int i = 0; i < ids.length; i++) ids[i] = e.getValue().get(i);
      tdlib.client().send(new TdApi.ViewMessages(e.getKey(), ids, new TdApi.MessageSourceChatHistory(), true), r -> { });
    }
  }

  /** none of the chat's posts in the feed comes after these */
  private boolean isNewestOfChat (long chatId, List<Long> seen) {
    long max = 0;
    for (long id : seen) max = Math.max(max, id);
    for (Tgx101Gazeta.Post p : posts) {
      if (p.chatId != chatId) continue;
      for (TdApi.Message m : p.messages) if (m.id > max) return false;
    }
    return true;
  }

  /** a channel with unread messages but no post of them in the feed (all of them service, hidden or filtered) is read:
   *  there's nothing to show for it, and its count would hang on «Газета» forever */
  private void readChannelsWithNothingToShow (long[] chatIds) {
    java.util.Set<Long> shown = new java.util.HashSet<>();
    for (Tgx101Gazeta.Post p : posts) if (p.unread) shown.add(p.chatId);
    for (long chatId : chatIds) {
      TdApi.Chat chat = tdlib.chat(chatId);
      if (chat == null || chat.unreadCount == 0 || chat.lastMessage == null || shown.contains(chatId)) continue;
      tdlib.client().send(new TdApi.ViewMessages(chatId, new long[] {chat.lastMessage.id}, new TdApi.MessageSourceChatHistory(), true), r -> { });
    }
  }

  // the post's menu (user's п.7/9): open in the channel, reply, copy, link, forward, hide similar, hide the channel
  private void openPostMenu (Tgx101Gazeta.Post post) {
    TdApi.Message main = post.main();
    TdApi.FormattedText text = Td.textOrCaption(main.content);
    boolean hasText = text != null && !Td.isEmpty(text);
    List<Integer> ids = new ArrayList<>(), icons = new ArrayList<>();
    List<String> titles = new ArrayList<>();
    ids.add(R.id.btn_tgx101GazetaOpen); titles.add(Lang.getString(R.string.Tgx101GazetaOpenInChannel)); icons.add(R.drawable.baseline_open_in_browser_24);
    ids.add(R.id.btn_messageReply); titles.add(Lang.getString(R.string.Reply)); icons.add(R.drawable.baseline_reply_24);
    if (hasText && main.content.getConstructor() != TdApi.MessagePaidMedia.CONSTRUCTOR) {
      ids.add(R.id.btn_messageCopy); titles.add(Lang.getString(R.string.Copy)); icons.add(R.drawable.baseline_content_copy_24);
    }
    ids.add(R.id.btn_messageCopyLink); titles.add(Lang.getString(R.string.CopyLink)); icons.add(R.drawable.baseline_link_24);
    ids.add(R.id.btn_messageShare); titles.add(Lang.getString(R.string.Share)); icons.add(R.drawable.baseline_forward_24);
    if (org.thunderdog.challegram.data.Tgx101MessageFilters.suggestion(main) != null) {
      ids.add(R.id.btn_tgx101FilterSimilar); titles.add(Lang.getString(R.string.Tgx101FilterSimilar)); icons.add(R.drawable.baseline_filter_variant_remove_24);
    }
    if (false && hasText && org.thunderdog.challegram.unsorted.Settings.instance().tgx101Ai()) { // (user 2026-10-28 «пока убери, нужно доработать»)
      ids.add(R.id.btn_tgx101GazetaHideTopic); titles.add(Lang.getString(R.string.Tgx101GazetaHideTopic)); icons.add(R.drawable.baseline_auto_awesome_hide_24);
    }
    // (user 2026-12-04 «новая кнопка по типу „ещё“ — Сортировать… красится в цвет папки, если канал уже отсортирован»)
    Tgx101Gazeta.Shelf sortedIn = Tgx101Gazeta.shelfOf(tdlib, post.chatId);
    ids.add(R.id.btn_tgx101GazetaSort); titles.add(Lang.getString(R.string.Tgx101GazetaSort) + "  ›"); icons.add(R.drawable.baseline_playlist_add_24);
    if (sortedIn != null) miniTints.put(R.id.btn_tgx101GazetaSort, sortedIn.color);
    ids.add(R.id.btn_tgx101GazetaHideChannel); titles.add(Lang.getString(R.string.Tgx101GazetaHideChannel)); icons.add(R.drawable.baseline_eye_off_24);
    int[] outIds = new int[ids.size()], outIcons = new int[ids.size()];
    for (int i = 0; i < outIds.length; i++) {
      outIds[i] = ids.get(i);
      outIcons[i] = icons.get(i);
    }
    showMiniMenu(post, main, outIds, titles.toArray(new String[0]), outIcons, id -> {
      if (id == R.id.btn_tgx101GazetaOpen) {
        openInChannel(post);
      } else if (id == R.id.btn_messageReply || id == R.id.btn_messageShare) {
        // a comment written in the share sheet goes as a reply to the post (the usual way of replying elsewhere)
        ShareController c = new ShareController(context, tdlib);
        c.setArguments(new ShareController.Args(post.messages.toArray(new TdApi.Message[0])));
        c.show();
      } else if (id == R.id.btn_messageCopy) {
        if (text != null) UI.copyText(TD.toCopyText(text), R.string.CopiedText);
      } else if (id == R.id.btn_messageCopyLink) {
        tdlib.send(new TdApi.GetMessageLink(post.chatId, main.id, 0, 0, null, post.messages.size() > 1, false), (link, error) -> {
          if (link != null) UI.post(() -> UI.copyText(link.link, R.string.CopiedLink));
        });
      } else if (id == R.id.btn_tgx101FilterSimilar) {
        Tgx101FiltersController.addRule(this, org.thunderdog.challegram.data.Tgx101MessageFilters.suggestion(main), post.chatId, tdlib.chatTitle(post.chatId));
      } else if (id == R.id.btn_tgx101GazetaSort) {
        sortMenu(post);
      } else if (id == R.id.btn_tgx101GazetaHideTopic) {
        hideTopicOf(post);
      } else if (id == R.id.btn_tgx101GazetaHideChannel) {
        java.util.Set<Long> off = Tgx101Gazeta.excluded(tdlib);
        off.add(post.chatId);
        Tgx101Gazeta.setExcluded(tdlib, off);
        for (int i = posts.size() - 1; i >= 0; i--) {
          if (posts.get(i).chatId == post.chatId) posts.remove(i);
        }
        adapter.notifyDataSetChanged(); // the neighbours may join into one channel's run
        UI.showToast(Lang.getString(R.string.Tgx101GazetaChannelHidden, tdlib.chatTitle(post.chatId)), android.widget.Toast.LENGTH_SHORT);
      }
    });
  }

  /** colours of some rows of the next mini menu (a shelf's colour); used once */
  private final java.util.Map<Integer, Integer> miniTints = new java.util.HashMap<>();

  /** the shelves picked by hand: a tap puts the post's channel in or takes it out; the shelf it is in — in its colour */
  private void sortMenu (Tgx101Gazeta.Post post) {
    List<Tgx101Gazeta.Shelf> shelves = Tgx101Gazeta.shelves(tdlib);
    List<Integer> ids = new ArrayList<>(), icons = new ArrayList<>(), places = new ArrayList<>();
    List<String> titles = new ArrayList<>();
    for (int i = 0; i < shelves.size(); i++) {
      Tgx101Gazeta.Shelf shelf = shelves.get(i);
      if (shelf.folderId != 0) continue; // a folder's shelf follows the folder
      int rowId = 1000 + i;
      boolean in = shelf.has(post.chatId);
      ids.add(rowId);
      titles.add(shelf.name);
      icons.add(in ? R.drawable.baseline_check_circle_24 : R.drawable.baseline_folder_24);
      places.add(i);
      miniTints.put(rowId, shelf.color);
    }
    if (ids.isEmpty()) {
      UI.showToast(R.string.Tgx101GazetaSortNoShelves, android.widget.Toast.LENGTH_SHORT); // they're made with «+» under the header
      return;
    }
    int[] outIds = new int[ids.size()], outIcons = new int[ids.size()];
    for (int i = 0; i < outIds.length; i++) {
      outIds[i] = ids.get(i);
      outIcons[i] = icons.get(i);
    }
    showMiniMenu(post, post.main(), outIds, titles.toArray(new String[0]), outIcons, id -> {
      int at = id - 1000;
      List<Tgx101Gazeta.Shelf> now = Tgx101Gazeta.shelves(tdlib);
      if (at < 0 || at >= now.size()) return;
      Tgx101Gazeta.Shelf shelf = now.get(at);
      java.util.LinkedHashSet<Long> set = new java.util.LinkedHashSet<>();
      for (long c : shelf.chatIds) set.add(c);
      boolean add = !set.contains(post.chatId);
      if (add) set.add(post.chatId);
      else set.remove(post.chatId);
      long[] arr = new long[set.size()];
      int k = 0;
      for (long c : set) arr[k++] = c;
      shelf.chatIds = arr;
      Tgx101Gazeta.setShelves(tdlib, now);
      UI.showToast(Lang.getString(add ? R.string.Tgx101GazetaSortedTo : R.string.Tgx101GazetaSortedOut, tdlib.chatTitle(post.chatId), shelf.name), android.widget.Toast.LENGTH_SHORT);
      if (Tgx101Gazeta.activeShelf(tdlib) == at) reloadAll(); // the shelf on screen: its feed follows
    });
  }

  private static android.graphics.drawable.Drawable ripple () {
    int pressed = me.vkryl.core.ColorUtils.alphaColor(.12f, Theme.getColor(ColorId.text));
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(pressed), null, new android.graphics.drawable.ColorDrawable(0xffffffff));
    }
    android.graphics.drawable.StateListDrawable d = new android.graphics.drawable.StateListDrawable();
    d.addState(new int[] {android.R.attr.state_pressed}, new android.graphics.drawable.ColorDrawable(pressed));
    return d;
  }

  private interface MenuPick {
    void onPick (int id);
  }

  private float touchRawX = -1, touchRawY = -1;
  private @Nullable android.widget.PopupWindow miniMenu;

  /**
   * (user 2026-10-28 «выпадающее меню — как у нас в системе, и расположение тоже»): the message menu's look and place —
   * a dim (or blur) over the screen, the reactions in a pill above a 16 dp-round card of 44 dp rows, the card at the
   * right edge (the left one for the left hand), at the finger when MagiX says so, else above the bottom
   */
  /** a row's pick opens the next menu (e.g. «Сортировать ›»): the dim stays as it is, the old menu goes once the new one is up */
  private boolean miniChained;

  private void showMiniMenu (Tgx101Gazeta.Post post, TdApi.Message main, int[] ids, String[] titles, int[] icons, MenuPick pick) {
    final boolean chained = miniChained;
    final android.widget.PopupWindow previous = miniMenu;
    if (previous != null && !chained) previous.dismiss();
    Context ctx = context();
    org.thunderdog.challegram.unsorted.Settings settings = org.thunderdog.challegram.unsorted.Settings.instance();
    boolean leftHand = settings.isTgx101MessageMenuLeftHand();
    int maxCardWidth = Math.min(Screen.dp(268f), Screen.currentWidth() - Screen.dp(24f));
    int cardWidth = Math.max(Math.min(Screen.dp(200f), maxCardWidth), maxCardWidth - Screen.dp(52f));
    int itemWidth = Screen.dp(38f);
    int reactionCount = Math.max(1, (cardWidth + Screen.dp(32f) - Screen.dp(18f)) / itemWidth);
    int pillWidth = Screen.dp(18f) + reactionCount * itemWidth;
    int overhang = Math.max(0, (pillWidth - cardWidth) / 2);
    int cardEdgeGap = Math.max(overhang, Math.min(Screen.dp(52f), maxCardWidth - cardWidth + overhang));

    FrameLayout rootView = new FrameLayout(ctx);
    android.graphics.drawable.Drawable dim = Tgx101MessageMenu.blurredBackground(this);
    dim.setAlpha(0);
    rootView.setBackground(dim);
    android.widget.PopupWindow popup = new android.widget.PopupWindow(rootView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, true);
    miniMenu = popup;
    popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    popup.setClippingEnabled(false);
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) popup.setAttachedInDecor(false); // 5.1+ (lint, Android 4/5.0 check)

    LinearLayout column = new LinearLayout(ctx);
    column.setOrientation(LinearLayout.VERTICAL);
    column.setGravity(leftHand ? Gravity.LEFT : Gravity.RIGHT);
    int navInset = settings.useEdgeToEdge() && context().getRootView().getSystemInsetsWithoutIme() != null ? context().getRootView().getSystemInsetsWithoutIme().bottom : 0;
    FrameLayout.LayoutParams columnParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | (leftHand ? Gravity.LEFT : Gravity.RIGHT));
    columnParams.setMargins(Screen.dp(12f), Screen.dp(24f), Screen.dp(12f), Screen.dp(68f) + navInset);
    rootView.addView(column, columnParams);
    rootView.setOnClickListener(v -> popup.dismiss());

    boolean canReact = Tgx101Gazeta.reactions() && main.interactionInfo != null && main.interactionInfo.reactions != null;
    LinearLayout pill = new LinearLayout(ctx);
    pill.setOrientation(LinearLayout.HORIZONTAL);
    pill.setGravity(Gravity.CENTER);
    pill.setPadding(Screen.dp(9f), 0, Screen.dp(9f), 0);
    final int[] pal = Tgx101Gazeta.palette();
    pill.setBackground(Tgx101MessageMenu.rounded(pal[1], Screen.dp(26f)));
    Tgx101MessageMenu.elevate(pill, Screen.dp(26f));
    pill.setClickable(true);
    LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(pillWidth, Screen.dp(52f));
    pillParams.bottomMargin = Screen.dp(8f);
    if (leftHand) pillParams.leftMargin = cardEdgeGap - overhang;
    else pillParams.rightMargin = cardEdgeGap - overhang;
    if (canReact) {
      pill.setVisibility(View.INVISIBLE); // shown once the channel's reactions are known
      column.addView(pill, pillParams);
    }

    LinearLayout card = new LinearLayout(ctx);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setBackground(Tgx101MessageMenu.rounded(pal[1], Screen.dp(16f)));
    Tgx101MessageMenu.elevate(card, Screen.dp(16f));
    card.setClickable(true);
    TextView head = new TextView(ctx);
    head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
    head.setTypeface(Fonts.getRobotoRegular());
    head.setTextColor(pal[3]);
    head.setSingleLine(true);
    head.setEllipsize(TextUtils.TruncateAt.END);
    head.setGravity(Gravity.CENTER_VERTICAL);
    head.setPadding(Screen.dp(16f), Screen.dp(10f), Screen.dp(16f), Screen.dp(10f));
    head.setMinHeight(Screen.dp(40f));
    head.setText(tdlib.chatTitle(post.chatId));
    card.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    View divider = Tgx101MessageMenu.divider(ctx);
    divider.setBackgroundColor(me.vkryl.core.ColorUtils.alphaColor(.12f, pal[2]));
    card.addView(divider);
    for (int i = 0; i < ids.length; i++) {
      final int id = ids[i];
      TextView row = new TextView(ctx);
      row.setTypeface(Fonts.getRobotoRegular());
      row.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      row.setSingleLine(true);
      row.setEllipsize(TextUtils.TruncateAt.END);
      row.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
      row.setPadding(Screen.dp(16f), 0, Screen.dp(16f), 0);
      row.setCompoundDrawablePadding(Screen.dp(14f));
      Integer tint = miniTints.get(id);
      row.setTextColor(tint != null ? tint : pal[2]);
      row.setText(titles[i]);
      org.thunderdog.challegram.unsorted.Settings.tgx101StyleRow(row, 15f);
      if (tint != null) row.setTextColor(tint);
      android.graphics.drawable.Drawable icon = org.thunderdog.challegram.tool.Drawables.get(ctx.getResources(), icons[i]);
      if (icon != null) {
        icon = icon.mutate();
        icon.setColorFilter(org.thunderdog.challegram.tool.Paints.getColorFilter(tint != null ? tint : pal[3]));
        icon.setBounds(0, 0, Screen.dp(21f), Screen.dp(21f));
        row.setCompoundDrawables(icon, null, null, null);
      }
      org.thunderdog.challegram.tool.Views.setClickable(row);
      org.thunderdog.challegram.support.RippleSupport.setTransparentSelector(row);
      row.setOnClickListener(v -> {
        // (user 2026-12-04 «затемнение не должно пропадать при проваливании в меню дальше»)
        miniChained = true;
        try {
          pick.onPick(id);
        } finally {
          miniChained = false;
        }
        if (miniMenu == popup) popup.dismiss(); // no next menu came: this one goes as before
      });
      card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(44f)));
    }
    miniTints.clear();
    // (user 2026-10-28 «шире на 10%, но чтобы не сместилось вправо — там место под палец»): it grows away from the edge
    int wideCard = Math.min((int) (cardWidth * 1.1f), Screen.currentWidth() - cardEdgeGap - Screen.dp(36f));
    LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(wideCard, ViewGroup.LayoutParams.WRAP_CONTENT);
    if (leftHand) cardParams.leftMargin = cardEdgeGap;
    else cardParams.rightMargin = cardEdgeGap;
    column.addView(card, cardParams);

    if (canReact) {
      tdlib.send(new TdApi.GetMessageAvailableReactions(main.chatId, main.id, reactionCount), (available, error) -> {
        if (available == null) return;
        UI.post(() -> {
          if (!popup.isShowing()) return;
          // (user 2026-10-28 «иконки, что разрешены каналом, а не случайные»): what the channel allows — the ones already
          // under the post first, then the channel's own list in its order; no «popular» or «recent» from elsewhere
          java.util.List<TdApi.ReactionType> types = new ArrayList<>();
          java.util.Set<String> seen = new java.util.HashSet<>();
          java.util.List<TdApi.ReactionType> allowed = new ArrayList<>();
          for (TdApi.AvailableReaction r : available.topReactions) if (!r.needsPremium) allowed.add(r.type);
          java.util.Set<String> allowedKeys = new java.util.HashSet<>();
          for (TdApi.ReactionType t : allowed) allowedKeys.add(reactionKey(t));
          if (main.interactionInfo != null && main.interactionInfo.reactions != null) {
            for (TdApi.MessageReaction mr : main.interactionInfo.reactions.reactions) {
              if (mr.type.getConstructor() == TdApi.ReactionTypePaid.CONSTRUCTOR) continue;
              if (allowedKeys.contains(reactionKey(mr.type)) && seen.add(reactionKey(mr.type))) types.add(mr.type);
            }
          }
          for (TdApi.ReactionType t : allowed) if (seen.add(reactionKey(t))) types.add(t);
          int count = 0;
          for (TdApi.ReactionType type : types) {
            if (count >= reactionCount) break;
            ReactionIcon e = new ReactionIcon(ctx);
            e.set(tdlib, type);
            boolean isChosen = false;
            if (main.interactionInfo != null && main.interactionInfo.reactions != null) {
              for (TdApi.MessageReaction mr : main.interactionInfo.reactions.reactions) if (mr.isChosen && reactionKey(mr.type).equals(reactionKey(type))) isChosen = true;
            }
            e.setOnClickListener(v -> {
              popup.dismiss();
              TdApi.MessageReaction chosen = null;
              for (TdApi.MessageReaction mr : main.interactionInfo.reactions.reactions) {
                if (reactionKey(mr.type).equals(reactionKey(type))) chosen = mr;
              }
              toggleReaction(post, main, chosen != null ? chosen : new TdApi.MessageReaction(type, 0, false, null, new TdApi.MessageSender[0]));
            });
            FrameLayout cell = new FrameLayout(ctx);
            if (isChosen) {
              GradientDrawable on = new GradientDrawable();
              on.setCornerRadius(Screen.dp(19f));
              on.setColor(Theme.getColor(ColorId.fillingPositive));
              View bubble = new View(ctx);
              bubble.setBackground(on);
              cell.addView(bubble, new FrameLayout.LayoutParams(Screen.dp(38f), Screen.dp(38f), Gravity.CENTER));
            }
            cell.addView(e, new FrameLayout.LayoutParams(Screen.dp(40f), Screen.dp(40f), Gravity.CENTER));
            cell.setClipChildren(false);
            cell.setOnClickListener(v -> e.performClick());
            pill.addView(cell, new LinearLayout.LayoutParams(itemWidth, Screen.dp(52f)));
            pill.setClipChildren(false);
            count++;
          }
          if (count > 0) pill.setVisibility(View.VISIBLE);
          else column.removeView(pill);
        });
      });
    }

    if (settings.tgx101MenuAtFinger() && touchRawY >= 0) {
      final float touchY = touchRawY;
      final int bottomLimit = columnParams.bottomMargin;
      column.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
        @Override
        public void onLayoutChange (View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
          v.removeOnLayoutChangeListener(this);
          int minTop = Screen.getStatusBarHeight() + Screen.dp(24f);
          int maxTop = rootView.getHeight() - bottomLimit - v.getHeight();
          int top = Math.max(minTop, Math.min(maxTop, (int) touchY - Screen.dp(64f)));
          v.setTranslationY(top - v.getTop());
        }
      });
    }

    column.setAlpha(0f);
    column.setScaleX(.92f);
    column.setScaleY(.92f);
    column.post(() -> {
      column.setPivotX(leftHand ? 0 : column.getWidth());
      column.setPivotY(column.getHeight());
      column.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    });
    if (chained) {
      dim.setAlpha(255);
    } else {
      android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofInt(0, 255);
      fade.setDuration(220);
      fade.addUpdateListener(a -> dim.setAlpha((int) a.getAnimatedValue()));
      fade.start();
    }
    popup.showAtLocation(list, Gravity.NO_GRAVITY, 0, 0);
    if (chained && previous != null) rootView.post(previous::dismiss); // under the new one, so the dim never blinks
  }

  /** the look screen's sample: a card of the feed, bound to the post on top (or the first one) */
  @Nullable
  public View createPreview (Context context) {
    if (posts.isEmpty()) return null;
    Card card = new Card(context);
    card.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    bindPreview(card);
    return card;
  }

  public void bindPreview (View preview) {
    if (!(preview instanceof Card) || posts.isEmpty()) return;
    Card card = (Card) preview;
    if (card.post != null && posts.contains(card.post)) {
      card.bindSample(card.post); // the same post while the screen is open — only the look changes
      return;
    }
    int at = 0;
    LinearLayoutManager manager = list != null ? (LinearLayoutManager) list.getLayoutManager() : null;
    if (manager != null && manager.findFirstVisibleItemPosition() >= 0) at = Math.min(posts.size() - 1, manager.findFirstVisibleItemPosition() + 1);
    // (user 2026-10-28 «нет примера, как будет меняться картинка»): a post with a picture and text first, so the
    // filters show on it; a picture alone, then text alone, if the feed has nothing better
    int best = -1, rank = -1;
    for (int k = 0; k < posts.size() && rank < 2; k++) {
      int i = (at + k) % posts.size();
      Tgx101Gazeta.Post p = posts.get(i);
      boolean visual = false;
      for (TdApi.Message m : p.messages) if (isVisual(m)) visual = true;
      TdApi.FormattedText t = Td.textOrCaption(p.main().content);
      boolean text = t != null && !Td.isEmpty(t);
      // (user 2026-10-28 «фото вообще убери из примера»): text only — the pictures have their colour strip
      int r = text && !visual ? 2 : text ? 1 : -1;
      if (r > rank) {
        rank = r;
        best = i;
      }
    }
    if (best != -1) at = best;
    ((Card) preview).bindSample(posts.get(at));
  }

  // ---- cards ----

  private static final int GAP = 6;

  private final class Adapter extends RecyclerView.Adapter<Holder> {
    @NonNull
    @Override
    public Holder onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
      return new Holder(new Card(parent.getContext()));
    }

    @Override
    public void onBindViewHolder (@NonNull Holder holder, int position) {
      ((Card) holder.itemView).bind(posts.get(position), position);
    }

    @Override
    public int getItemCount () {
      return posts.size();
    }

    @Override
    public void onViewAttachedToWindow (@NonNull Holder holder) {
      ((Card) holder.itemView).avatar.attach();
    }

    @Override
    public void onViewDetachedFromWindow (@NonNull Holder holder) {
      ((Card) holder.itemView).avatar.detach();
    }
  }

  private static final class Holder extends RecyclerView.ViewHolder {
    Holder (View itemView) {
      super(itemView);
    }
  }

  private static TextView text (Context context, float sp, boolean medium) {
    TextView v = new TextView(context);
    styleText(v, sp, medium);
    return v;
  }

  private static void styleText (TextView v, float sp, boolean medium) {
    v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sp);
    v.setTypeface(medium ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
  }

  // ---- hidden text (user 2026-10-28 13:10 «нечитаемая ссылка внизу и подложка сильно грубая»): a spoiler came as a grey
  // block per line with the words readable through it, a link lost on it. As in the chats now: until a tap the words
  // are hidden under the same drifting dust; revealed — plain text, no block

  /** the words under it aren't drawn (links too: it's put after them) */
  private static final class HiddenSpan extends android.text.style.CharacterStyle {
    @Override
    public void updateDrawState (android.text.TextPaint tp) {
      tp.setColor(0);
      tp.linkColor = 0;
      tp.bgColor = 0;
    }
  }

  /** the grey blocks of the spoilers out; while {@code hidden}, the words under the dust */
  private static CharSequence prepareSpoilers (CharSequence str, boolean hidden) {
    if (!(str instanceof android.text.Spanned)) return str;
    android.text.Spanned spanned = (android.text.Spanned) str;
    android.text.style.BackgroundColorSpan[] blocks = spanned.getSpans(0, spanned.length(), android.text.style.BackgroundColorSpan.class);
    if (blocks.length == 0) return str;
    android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(str);
    for (android.text.style.BackgroundColorSpan block : blocks) {
      if (block.getBackgroundColor() != TD.SPOILER_BACKGROUND_COLOR) continue;
      int start = b.getSpanStart(block), end = b.getSpanEnd(block);
      b.removeSpan(block);
      if (hidden && start < end) b.setSpan(new HiddenSpan(), start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    return b;
  }

  private static boolean hasHidden (CharSequence str) {
    return str instanceof android.text.Spanned && ((android.text.Spanned) str).getSpans(0, str.length(), HiddenSpan.class).length > 0;
  }

  /** a post's text that draws the dust over its hidden words */
  // (user 2026-10-29 «анимации, что отображаются в текстах постов, не прикручены — только оболочки»): a plain TextView
  // showed a post's emoji from packs as empty shells; the text is now drawn by the app's own text view that plays them
  private static final class SpoilerText extends org.thunderdog.challegram.widget.CustomEmojiTextView {
    private final android.graphics.Path path = new android.graphics.Path();
    private final android.graphics.RectF bounds = new android.graphics.RectF();

    SpoilerText (Context context, Tdlib tdlib) {
      super(context, tdlib);
    }

    // (user 2026-11-02 «может сделать их кликабельными»): a tap on a link opens it; anywhere else the tap goes on to the
    // post as before (unfold, the menu), a long press still selects the post
    private @Nullable LinkSpan pressed;

    private @Nullable LinkSpan linkAt (MotionEvent e) {
      CharSequence text = getText();
      android.text.Layout layout = getLayout();
      if (layout == null || !(text instanceof android.text.Spanned)) return null;
      int x = (int) e.getX() - getTotalPaddingLeft() + getScrollX(), y = (int) e.getY() - getTotalPaddingTop() + getScrollY();
      int line = layout.getLineForVertical(y);
      if (x < layout.getLineLeft(line) || x > layout.getLineRight(line)) return null;
      int offset = layout.getOffsetForHorizontal(line, x);
      LinkSpan[] links = ((android.text.Spanned) text).getSpans(offset, offset, LinkSpan.class);
      if (links.length == 0) return null;
      HiddenSpan[] hidden = ((android.text.Spanned) text).getSpans(offset, offset, HiddenSpan.class);
      return hidden.length == 0 ? links[0] : null; // a link under the dust stays hidden
    }

    @Override
    public boolean onTouchEvent (MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          pressed = linkAt(e);
          if (pressed != null) {
            getParent().requestDisallowInterceptTouchEvent(false);
            return true;
          }
          break;
        case MotionEvent.ACTION_UP:
          if (pressed != null) {
            LinkSpan link = pressed;
            pressed = null;
            if (linkAt(e) == link) link.onClick(this);
            return true;
          }
          break;
        case MotionEvent.ACTION_CANCEL:
          if (pressed != null) {
            pressed = null;
            return true;
          }
          break;
      }
      return super.onTouchEvent(e);
    }

    // (group 2026-11-03 21:55 «цитаты в газете должны выделяться как и в каналах»): the wash, the line and the mark of a
    // quote are drawn by the message's own text; a TextView only left the margin for them
    private final android.graphics.RectF quoteRect = new android.graphics.RectF();

    private void drawQuotes (android.graphics.Canvas c) {
      CharSequence text = getText();
      android.text.Layout layout = getLayout();
      if (layout == null || !(text instanceof android.text.Spanned)) return;
      android.text.Spanned spanned = (android.text.Spanned) text;
      org.thunderdog.challegram.util.text.quotes.QuoteSpan[] quotes = spanned.getSpans(0, spanned.length(), org.thunderdog.challegram.util.text.quotes.QuoteSpan.class);
      if (quotes.length == 0) return;
      int color = Tgx101Gazeta.palette()[4];
      int save = c.save();
      c.clipRect(0, getExtendedPaddingTop(), getWidth(), getHeight() - getExtendedPaddingBottom());
      c.translate(getCompoundPaddingLeft(), getExtendedPaddingTop());
      float right = getWidth() - getCompoundPaddingLeft() - getCompoundPaddingRight();
      float radius = Screen.dp(8f), bar = Screen.dp(3f);
      android.graphics.drawable.Drawable mark = org.thunderdog.challegram.tool.Drawables.get(getResources(), R.drawable.baseline_format_quote_close_16);
      for (org.thunderdog.challegram.util.text.quotes.QuoteSpan quote : quotes) {
        int start = spanned.getSpanStart(quote), end = spanned.getSpanEnd(quote);
        if (start < 0 || end <= start) continue;
        float top = layout.getLineTop(layout.getLineForOffset(start));
        float bottom = layout.getLineBottom(layout.getLineForOffset(end - 1));
        quoteRect.set(0, top, right, bottom);
        c.drawRoundRect(quoteRect, radius, radius, org.thunderdog.challegram.tool.Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(.1f, color)));
        quoteRect.right = bar;
        c.drawRoundRect(quoteRect, bar / 2f, bar / 2f, org.thunderdog.challegram.tool.Paints.fillingPaint(color));
        if (mark != null) {
          org.thunderdog.challegram.tool.Drawables.draw(c, mark, right - Screen.dp(19f), top + Screen.dp(3.5f), tintPaint(color));
        }
      }
      c.restoreToCount(save);
    }

    private final android.graphics.Paint markPaint = new android.graphics.Paint();

    private android.graphics.Paint tintPaint (int color) {
      markPaint.setColorFilter(new android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN));
      return markPaint;
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      drawQuotes(c);
      super.onDraw(c);
      CharSequence text = getText();
      android.text.Layout layout = getLayout();
      if (layout == null || !(text instanceof android.text.Spanned)) return;
      android.text.Spanned spanned = (android.text.Spanned) text;
      HiddenSpan[] hidden = spanned.getSpans(0, spanned.length(), HiddenSpan.class);
      if (hidden.length == 0) return;
      path.reset();
      bounds.setEmpty();
      android.graphics.RectF r = new android.graphics.RectF();
      int pad = Screen.dp(1f);
      for (HiddenSpan span : hidden) {
        int start = spanned.getSpanStart(span), end = spanned.getSpanEnd(span);
        int firstLine = layout.getLineForOffset(start), lastLine = layout.getLineForOffset(end);
        for (int line = firstLine; line <= lastLine && line < layout.getLineCount(); line++) {
          int from = Math.max(start, layout.getLineStart(line));
          int to = Math.min(end, layout.getLineEnd(line));
          if (to <= from) continue;
          float left = layout.getPrimaryHorizontal(from);
          float right = to >= layout.getLineEnd(line) ? layout.getLineRight(line) : layout.getPrimaryHorizontal(to);
          if (right < left) { float t = left; left = right; right = t; }
          r.set(left - pad, layout.getLineTop(line), right + pad, layout.getLineBottom(line));
          r.offset(getCompoundPaddingLeft(), getExtendedPaddingTop());
          path.addRoundRect(r, Screen.dp(3f), Screen.dp(3f), android.graphics.Path.Direction.CW);
          if (bounds.isEmpty()) bounds.set(r); else bounds.union(r);
        }
      }
      if (org.thunderdog.challegram.util.text.Tgx101SpoilerDust.draw(c, path, bounds, getCurrentTextColor(), 1f)) {
        postInvalidateOnAnimation();
      } else {
        c.drawPath(path, org.thunderdog.challegram.tool.Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(.35f, getCurrentTextColor())));
      }
    }
  }

  /**
   * chips left to right, a new row when the next doesn't fit (user: «реакции спускаются вторым рядом»); the last child
   * — views and time — keeps to the right of the last row, or below it on the right, as under a post in a channel
   */
  private static final class FlowLayout extends ViewGroup {
    private final int gap = Screen.dp(6f);
    @Nullable View trailing;

    FlowLayout (Context context) {
      super(context);
    }

    private int place (int width, boolean layout) {
      int left = getPaddingLeft(), top = getPaddingTop();
      width -= getPaddingLeft() + getPaddingRight();
      int x = 0, y = 0, rowHeight = 0;
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() == GONE) continue;
        int w = child.getMeasuredWidth(), h = child.getMeasuredHeight();
        if (child == trailing) {
          int tx = width - w;
          if (x > 0 && x > tx - gap) {
            y += rowHeight + gap;
            rowHeight = 0;
          }
          int ty = y + Math.max(0, (rowHeight - h) / 2);
          if (layout) child.layout(left + tx, top + (rowHeight > 0 ? ty : y), left + width, top + (rowHeight > 0 ? ty : y) + h);
          rowHeight = Math.max(rowHeight, h);
          continue;
        }
        if (x > 0 && x + w > width) {
          x = 0;
          y += rowHeight + gap;
          rowHeight = 0;
        }
        if (layout) child.layout(left + x, top + y, left + x + w, top + y + h);
        x += w + gap;
        rowHeight = Math.max(rowHeight, h);
      }
      return y + rowHeight;
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      int width = MeasureSpec.getSize(widthMeasureSpec);
      int inner = Math.max(0, width - getPaddingLeft() - getPaddingRight());
      for (int i = 0; i < getChildCount(); i++) {
        View child = getChildAt(i);
        if (child.getVisibility() != GONE) child.measure(MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
      }
      setMeasuredDimension(width, place(width, false) + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onLayout (boolean changed, int l, int t, int r, int b) {
      place(r - l, true);
    }
  }

  // (user 2026-10-30 «белая подложка и чёрный текст, что не читается»): a quote in a post took the app theme's quote
  // colour — dark text from the light theme on the dark feed. In the feed a quote's text is the feed's own text colour
  /**
   * (user 2026-11-02 «такие ссылки от канала нужно помечать не так ярко — сильно бросаются в глаза при чтении»): the
   * channel's signature at the end of a post — the last lines made of links only («Курс Одесса | Прислать новость»,
   * «👉 Отзывы», …) — is drawn in the quiet colour of the views and time, not underlined; the links still open on a tap
   */
  /** A link in a post: drawn by the colours around it, opened by {@link SpoilerText} */
  private static final class LinkSpan extends android.text.style.ClickableSpan {
    private final Runnable open;

    LinkSpan (Runnable open) {
      this.open = open;
    }

    @Override
    public void onClick (@NonNull View widget) {
      open.run();
    }
  }

  private @Nullable Runnable tgx101LinkAction (String t, TdApi.TextEntity entity) {
    String url;
    switch (entity.type.getConstructor()) {
      case TdApi.TextEntityTypeUrl.CONSTRUCTOR:
        url = t.substring(entity.offset, entity.offset + entity.length);
        break;
      case TdApi.TextEntityTypeTextUrl.CONSTRUCTOR:
        url = ((TdApi.TextEntityTypeTextUrl) entity.type).url;
        break;
      case TdApi.TextEntityTypeMention.CONSTRUCTOR: {
        String name = t.substring(entity.offset, entity.offset + entity.length);
        url = "https://t.me/" + (name.startsWith("@") ? name.substring(1) : name);
        break;
      }
      default:
        return null;
    }
    final String target = url;
    return () -> {
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta: link tapped");
      tdlib.ui().openUrl(this, target, null);
    };
  }

  private CharSequence tgx101MuteFooter (CharSequence str, TdApi.FormattedText text, int quiet, int ink) {
    if (text.entities == null || text.entities.length == 0 || str == null || str.length() != text.text.length()) return str;
    String t = text.text;
    android.text.SpannableStringBuilder sb = str instanceof android.text.SpannableStringBuilder ? (android.text.SpannableStringBuilder) str : new android.text.SpannableStringBuilder(str);
    str = sb;
    // (user 2026-11-02 «подчёркивание оставь, но цвет приглуши»): every link in a post a softer colour, between the link
    // colour and the text's — a post made of links no longer shouts; the underline stays
    final int soft = me.vkryl.core.ColorUtils.fromToArgb(Theme.getColor(ColorId.textLink), ink, .45f);
    for (TdApi.TextEntity entity : text.entities) {
      switch (entity.type.getConstructor()) {
        case TdApi.TextEntityTypeUrl.CONSTRUCTOR:
        case TdApi.TextEntityTypeTextUrl.CONSTRUCTOR:
        case TdApi.TextEntityTypeMention.CONSTRUCTOR:
        case TdApi.TextEntityTypeMentionName.CONSTRUCTOR:
        case TdApi.TextEntityTypeHashtag.CONSTRUCTOR:
        case TdApi.TextEntityTypeEmailAddress.CONSTRUCTOR:
        case TdApi.TextEntityTypePhoneNumber.CONSTRUCTOR:
          break;
        default:
          continue;
      }
      int from = Math.max(0, entity.offset), to = Math.min(t.length(), entity.offset + entity.length);
      if (from >= to) continue;
      sb.setSpan(new android.text.style.CharacterStyle() {
        @Override
        public void updateDrawState (android.text.TextPaint tp) {
          tp.setColor(soft);
          tp.linkColor = soft;
        }
      }, from, to, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      Runnable open = tgx101LinkAction(t, entity);
      if (open != null) sb.setSpan(new LinkSpan(open), from, to, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); // takes the soft colour, keeps the underline
    }
    int end = t.length();
    while (end > 0 && Character.isWhitespace(t.charAt(end - 1))) end--;
    int blockStart = -1;
    int lineEnd = end;
    while (lineEnd > 0) {
      int lineStart = t.lastIndexOf('\n', lineEnd - 1) + 1;
      if (lineStart == 0) break; // the first line is the post's own text
      boolean blank = t.substring(lineStart, lineEnd).trim().isEmpty();
      if (!blank) {
        if (!tgx101LinksOnly(t, text.entities, lineStart, lineEnd)) break;
        blockStart = lineStart;
      }
      lineEnd = lineStart - 1;
    }
    if (blockStart == -1) return str;
    android.text.SpannableStringBuilder b = str instanceof android.text.SpannableStringBuilder ? (android.text.SpannableStringBuilder) str : new android.text.SpannableStringBuilder(str);
    // added after the links' own spans, so their colour and underline give way
    b.setSpan(new android.text.style.CharacterStyle() {
      @Override
      public void updateDrawState (android.text.TextPaint tp) {
        tp.setColor(quiet);
        tp.setUnderlineText(false);
      }
    }, blockStart, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    return b;
  }

  /** A line whose every letter and digit belongs to a link (emoji, «|», «•» and the like around them are fine) */
  private static boolean tgx101LinksOnly (String t, TdApi.TextEntity[] entities, int start, int end) {
    boolean[] covered = new boolean[end - start];
    boolean any = false;
    for (TdApi.TextEntity entity : entities) {
      switch (entity.type.getConstructor()) {
        case TdApi.TextEntityTypeUrl.CONSTRUCTOR:
        case TdApi.TextEntityTypeTextUrl.CONSTRUCTOR:
        case TdApi.TextEntityTypeMention.CONSTRUCTOR:
        case TdApi.TextEntityTypeMentionName.CONSTRUCTOR:
          break;
        default:
          continue;
      }
      int from = Math.max(start, entity.offset), to = Math.min(end, entity.offset + entity.length);
      for (int i = from; i < to; i++) {
        covered[i - start] = true;
        any = true;
      }
    }
    if (!any) return false;
    for (int i = start; i < end; ) {
      int codePoint = t.codePointAt(i);
      if (!covered[i - start] && Character.isLetterOrDigit(codePoint)) return false;
      i += Character.charCount(codePoint);
    }
    return true;
  }

  private static CharSequence tgx101QuoteColors (CharSequence str) {
    if (!(str instanceof android.text.Spanned)) return str;
    android.text.Spanned spanned = (android.text.Spanned) str;
    org.thunderdog.challegram.util.text.quotes.QuoteSpan.QuoteStyleSpan[] quotes = spanned.getSpans(0, spanned.length(), org.thunderdog.challegram.util.text.quotes.QuoteSpan.QuoteStyleSpan.class);
    if (quotes.length == 0) return str;
    android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(str);
    int color = Tgx101Gazeta.palette()[2];
    for (Object q : quotes) {
      b.setSpan(new android.text.style.ForegroundColorSpan(color), spanned.getSpanStart(q), spanned.getSpanEnd(q), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    return b;
  }

  /**
   * (journal of a Lenovo S820, Android 4.2, 2027-01-01): a folded post shows nine lines, yet a long one was laid out whole, twice
   * — 0.4–0.9 s in the middle of a scroll. No line holds more letters than counted here, so the fold is the same
   */
  private static CharSequence tgx101FoldedPart (@Nullable CharSequence text, TextView like, int width, int maxLines) {
    if (text == null || width <= 0) return text;
    int perLine = (int) Math.ceil(width / Math.max(1f, like.getTextSize() * .2f));
    int end = perLine * (maxLines + 3);
    if (text.length() <= end) return text;
    if (Character.isHighSurrogate(text.charAt(end - 1))) end--;
    return text.subSequence(0, end);
  }

  private static int lineCount (CharSequence text, TextView like, int width) {
    if (width <= 0 || text == null || text.length() == 0) return 0;
    android.text.StaticLayout layout = new android.text.StaticLayout(text, like.getPaint(), width, android.text.Layout.Alignment.ALIGN_NORMAL,
      like.getLineSpacingMultiplier(), like.getLineSpacingExtra(), true);
    return layout.getLineCount();
  }

  private final class Card extends LinearLayout {
    final LinearLayout header;
    final AvatarView avatar;
    final QuoteBar quoteBar;
    final TextView title, summary, body, bodyBelow, more, shortBtn, meta, commentsText;
    boolean hiddenText; // the bound post has spoilers still hidden
    final FlowLayout reactions;
    final LinearLayout comments, repliers;
    final ImageView commentsIcon, commentsArrow;
    final View commentsLine;
    final FrameLayout media, thumbWrap;
    GradientDrawable mediaRound;
    boolean tallWhole; // a tall video shown whole in «Paper»
    int tallW, tallH; // its own size
    int thumbW, thumbH; // the picture beside the text: the small thumbnail, or a photo beside a longer text
    final ImageView mediaImage, thumbImage;
    final ImageView mediaBlur; // behind a tall video shown whole: its own frame, stretched and blurred
    final TextView mediaBadge, mediaCount, thumbBadge;
    final android.graphics.drawable.Drawable eye;
    ShortIcon shortIcon;
    @Nullable ImageView selectionMark;
    LinearLayout mosaic;
    final List<ImageView> mosaicCells = new ArrayList<>();
    final InlinePlayer player;
    final org.thunderdog.challegram.component.sticker.StickerSmallView stickerView;

    /** (user 2026-10-28 09:46 «медиа больше одного — как в каналах»): an album's pictures side by side, as a channel shows them */
    private void layoutMosaic (List<TdApi.Message> visuals, int width, int token) {
      mosaic.removeAllViews();
      mosaicCells.clear();
      int n = Math.min(4, visuals.size());
      int gap = Math.max(1, Screen.dp(2f));
      LinearLayout left = new LinearLayout(getContext()), right = new LinearLayout(getContext());
      left.setOrientation(VERTICAL);
      right.setOrientation(VERTICAL);
      mosaic.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, n == 3 ? 1.3f : 1f));
      View spacer = new View(getContext());
      mosaic.addView(spacer, new LinearLayout.LayoutParams(gap, ViewGroup.LayoutParams.MATCH_PARENT));
      mosaic.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
      for (int i = 0; i < n; i++) {
        final int index = i;
        FrameLayout cell = new FrameLayout(getContext());
        ImageView image = new ImageView(getContext());
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setColorFilter(Tgx101Gazeta.pictureFilter());
        cell.addView(image, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TdApi.Message m = visuals.get(i);
        String duration = durationOf(m);
        boolean last = i == n - 1 && visuals.size() > n;
        if (duration != null || last) {
          TextView badge = badge(getContext());
          badge.setText(last ? "+" + (visuals.size() - n + 1) : "▶ " + duration);
          FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, last ? Gravity.CENTER : Gravity.LEFT | Gravity.BOTTOM);
          blp.leftMargin = blp.bottomMargin = Screen.dp(6f);
          cell.addView(badge, blp);
        }
        cell.setOnClickListener(v -> {
          if (fingerMoved) return; // a swipe, not a tap
          if (post != null && !sample) openMedia(post, index);
        });
        LinearLayout column = n == 2 ? (i == 0 ? left : right) : n == 3 ? (i == 0 ? left : right) : (i % 2 == 0 ? left : right);
        if (column.getChildCount() > 0) {
          View g = new View(getContext());
          column.addView(g, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, gap));
        }
        column.addView(cell, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        mosaicCells.add(image);
        loadImage(m, image, token, width / 2);
      }
    }
    @Nullable Tgx101Gazeta.Post post;
    int position;
    volatile int imageToken; // read by the thread that decodes the pictures
    @Nullable String loadedImageKey;
    final int pad = Screen.dp(14f);
    // (user 2026-12-04 mock-up «В»): posts of one channel in a row — a thread in the channel's colour down their left,
    // going on from the bar by the photo; each post's time above it, a gap between them (settings «Вид»)
    final TextView runTime;
    final android.graphics.Paint threadPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    boolean inRun, runPrev, runNext;
    final int threadIndent = Screen.dp(14f);

    @Override
    protected void dispatchDraw (android.graphics.Canvas c) {
      super.dispatchDraw(c);
      if (!inRun) return;
      float x = pad + Screen.dp(.75f);
      // (user 2026-12-11 «тонкая линия должна плавно перетекать в толстенькую коротенькую слева от аватарки, сейчас там
      // разрыв»): the thread starts inside the bar's rounded end, not 5 dp under it, and goes from the bar's full colour to
      // its own lighter one over a short way — one line, not two
      boolean fromBar = !runPrev && header.getVisibility() == VISIBLE;
      float top = fromBar ? header.getTop() + quoteBar.getBottom() - Screen.dp(1.5f) : 0;
      float bottom = runNext ? getHeight() : reactions.getVisibility() == VISIBLE ? reactions.getBottom() - reactions.getPaddingBottom() : getHeight() - Screen.dp(10f);
      if (bottom <= top) return;
      threadPaint.setStrokeWidth(Screen.dp(1.5f));
      if (fromBar) {
        float blend = Math.min(bottom, top + Screen.dp(24f));
        threadBlendPaint.setStrokeWidth(Screen.dp(1.5f));
        threadBlendPaint.setShader(new android.graphics.LinearGradient(0, top, 0, blend, quoteBarColor, threadPaint.getColor(), android.graphics.Shader.TileMode.CLAMP));
        c.drawLine(x, top, x, blend, threadBlendPaint);
        top = blend;
        if (bottom <= top) return;
      }
      c.drawLine(x, top, x, bottom, threadPaint);
    }

    final android.graphics.Paint threadBlendPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    int quoteBarColor;

    Card (Context context) {
      super(context);
      setOrientation(VERTICAL);
      setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

      header = new LinearLayout(context);
      header.setOrientation(HORIZONTAL);
      header.setGravity(Gravity.CENTER_VERTICAL);
      // (user 2026-10-31, mockup variant В): the same 14 dp above and under the channel's row — the photo sat close to the
      // post; a thin bar in the name's colour, as a quote's, to the left of the photo and 3 dp past it above and below
      header.setPadding(pad, Screen.dp(14f), pad, Screen.dp(14f));
      quoteBar = new QuoteBar(context);
      LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(Screen.dp(1.5f), Screen.dp(34f + 6f));
      qp.rightMargin = Screen.dp(10f);
      header.addView(quoteBar, qp);
      avatar = new AvatarView(context);
      header.addView(avatar, new LinearLayout.LayoutParams(Screen.dp(34f), Screen.dp(34f)));
      title = text(context, 15f, true);
      title.setSingleLine(true);
      title.setEllipsize(TextUtils.TruncateAt.END);
      LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      tp.leftMargin = Screen.dp(10f);
      header.addView(title, tp);
      shortIcon = new ShortIcon(context);
      shortIcon.setOnClickListener(v -> {
        if (fingerMoved) return; // a swipe, not a tap
        if (post != null) toggleShort(post);
      });
      LinearLayout.LayoutParams sip = new LinearLayout.LayoutParams(Screen.dp(30f), Screen.dp(30f));
      sip.leftMargin = Screen.dp(8f);
      header.addView(shortIcon, sip);
      selectionMark = new ImageView(context);
      selectionMark.setImageResource(R.drawable.baseline_check_circle_24);
      selectionMark.setColorFilter(Tgx101Gazeta.palette()[4]);
      selectionMark.setVisibility(GONE);
      LinearLayout.LayoutParams smp = new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f));
      smp.leftMargin = Screen.dp(8f);
      header.addView(selectionMark, smp);
      header.setOnClickListener(v -> {
        if (fingerMoved) return; // a swipe, not a tap
        // (user 2026-10-28 «назад не вернул в газету»): the feed stays under the channel
        if (post != null) tdlib.ui().openChat(Tgx101GazetaController.this, post.chatId, new org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters().keepStack());
      });
      addView(header);
      runTime = text(context, 12.5f, false);
      runTime.setPadding(pad, Screen.dp(2f), pad, 0);
      runTime.setVisibility(GONE);
      addView(runTime);

      media = new FrameLayout(context);
      mediaImage = new ImageView(context);
      mediaImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
      media.setOnClickListener(v -> {
        if (fingerMoved) return; // a swipe, not a tap
        if (post != null && !sample) openMedia(post);
      });
      media.addView(mediaImage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      player = new InlinePlayer(context);
      player.setVisibility(GONE);
      media.addView(player, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      mediaBadge = badge(context);
      FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.LEFT | Gravity.BOTTOM);
      bp.leftMargin = bp.bottomMargin = Screen.dp(8f);
      media.addView(mediaBadge, bp);
      mediaCount = badge(context);
      FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.TOP);
      cp.rightMargin = cp.topMargin = Screen.dp(8f);
      media.addView(mediaCount, cp);
      mosaic = new LinearLayout(context);
      mosaic.setOrientation(HORIZONTAL);
      mosaic.setVisibility(GONE);
      media.addView(mosaic, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      mediaBlur = new ImageView(context);
      mediaBlur.setScaleType(ImageView.ScaleType.CENTER_CROP);
      mediaBlur.setAlpha(.55f);
      mediaBlur.setVisibility(GONE);
      if (android.os.Build.VERSION.SDK_INT >= 31) mediaBlur.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(Screen.dp(16f), Screen.dp(16f), android.graphics.Shader.TileMode.CLAMP));
      media.addView(mediaBlur, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      // (user 2026-10-29, mockup «Газета»: «не на всю ширину, даже видео — нужны приятные отступы»): pictures, videos and
      // albums keep the text's side margins and round corners
      mediaRound = new GradientDrawable();
      mediaRound.setCornerRadius(Screen.dp(10f));
      mediaRound.setColor(0x22000000);
      addView(media, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0)); // margins and corners: bind, by the «Photos» look
      // (user 2026-10-29 «посмотри, как выглядят стикеры у нас»): a sticker post showed only its emoji as text — now the
      // sticker itself, moving as in the channel
      stickerView = new org.thunderdog.challegram.component.sticker.StickerSmallView(context, 0) {
        @Override
        public boolean onTouchEvent (android.view.MotionEvent e) {
          return false; // the card takes the taps (menu), no sticker preview here
        }
      };
      stickerView.init(tdlib);
      stickerView.setForceHeight(Screen.dp(STICKER_SIZE));
      stickerView.setVisibility(GONE);
      LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(Screen.dp(STICKER_SIZE), Screen.dp(STICKER_SIZE));
      stp.leftMargin = pad;
      stp.topMargin = Screen.dp(8f);
      addView(stickerView, stp);

      summary = text(context, 15f, false);
      summary.setPadding(Screen.dp(10f), Screen.dp(8f), Screen.dp(10f), Screen.dp(8f));
      LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      sp.leftMargin = sp.rightMargin = pad;
      sp.topMargin = Screen.dp(8f);
      addView(summary, sp);

      // the text beside the thumbnail, and what's left of it under the thumbnail at full width
      LinearLayout row = new LinearLayout(context);
      row.setOrientation(HORIZONTAL);
      row.setPadding(pad, Screen.dp(8f), pad, 0);
      body = new SpoilerText(context, tdlib);
      styleText(body, 15f, false);
      body.setLineSpacing(Screen.dp(2f), 1f);
      row.addView(body, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      thumbWrap = new FrameLayout(context);
      thumbImage = new ImageView(context);
      thumbImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
      thumbWrap.addView(thumbImage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      thumbBadge = badge(context);
      thumbBadge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f);
      thumbWrap.addView(thumbBadge, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
      GradientDrawable round = new GradientDrawable();
      round.setCornerRadius(Screen.dp(8f));
      round.setColor(0x22000000);
      thumbWrap.setBackground(round);
      thumbWrap.setOnClickListener(v -> {
        if (fingerMoved) return; // a swipe, not a tap
        if (post != null && !sample) openMedia(post);
      });
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) thumbWrap.setClipToOutline(true);
      LinearLayout.LayoutParams thp = new LinearLayout.LayoutParams(Screen.dp(THUMB), Screen.dp(THUMB));
      thp.leftMargin = Screen.dp(THUMB_GAP);
      row.addView(thumbWrap, thp);
      addView(row);
      bodyBelow = new SpoilerText(context, tdlib);
      styleText(bodyBelow, 15f, false);
      bodyBelow.setLineSpacing(Screen.dp(2f), 1f);
      bodyBelow.setPadding(pad, Screen.dp(2f), pad, 0);
      addView(bodyBelow);

      LinearLayout links = new LinearLayout(context);
      links.setOrientation(HORIZONTAL);
      links.setPadding(pad, Screen.dp(4f), pad, 0);
      more = text(context, 14f, true);
      more.setText(Lang.getString(R.string.Tgx101GazetaShowFull));
      more.setOnClickListener(v -> {
        if (fingerMoved) return; // a swipe, not a tap
        if (post != null) {
          tgx101Unfold(this, () -> {
            post.expanded = true;
            bind(post, position);
          });
        }
      });
      links.addView(more);
      shortBtn = text(context, 14f, true);
      shortBtn.setOnClickListener(v -> {
        if (fingerMoved) return; // a swipe, not a tap
        if (post != null) toggleShort(post);
      });
      LinearLayout.LayoutParams shp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      shp.leftMargin = Screen.dp(18f);
      links.addView(shortBtn, shp);
      addView(links);

      reactions = new FlowLayout(context);
      reactions.setClipChildren(false);
      reactions.setClipToPadding(false);
      setClipChildren(false);
      reactions.setPadding(pad, Screen.dp(8f), pad, Screen.dp(10f));
      meta = text(context, 12.5f, false);
      meta.setGravity(Gravity.CENTER_VERTICAL);
      meta.setCompoundDrawablePadding(Screen.dp(3f));
      addView(reactions, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

      // «Leave a comment» / «N comments» at the bottom of the post, as in channels
      comments = new LinearLayout(context);
      comments.setOrientation(HORIZONTAL);
      comments.setGravity(Gravity.CENTER_VERTICAL);
      comments.setPadding(pad, 0, Screen.dp(8f), 0);
      commentsIcon = new ImageView(context);
      commentsIcon.setImageResource(R.drawable.outline_forum_24);
      comments.addView(commentsIcon, new LinearLayout.LayoutParams(Screen.dp(22f), Screen.dp(22f)));
      repliers = new LinearLayout(context);
      repliers.setOrientation(HORIZONTAL);
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      rlp.leftMargin = Screen.dp(10f);
      comments.addView(repliers, rlp);
      commentsText = text(context, 15f, true);
      LinearLayout.LayoutParams ctp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      ctp.leftMargin = Screen.dp(10f);
      comments.addView(commentsText, ctp);
      commentsArrow = new ImageView(context);
      commentsArrow.setImageResource(R.drawable.round_keyboard_arrow_right_24);
      comments.addView(commentsArrow, new LinearLayout.LayoutParams(Screen.dp(24f), Screen.dp(24f)));
      comments.setOnClickListener(v -> {
        if (fingerMoved) return; // a swipe, not a tap
        if (post != null) openComments(post);
      });
      commentsLine = new View(context);
      addView(commentsLine, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Screen.dp(.5f))));
      addView(comments, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(46f)));
      // the views' eye as on channel posts
      eye = org.thunderdog.challegram.tool.Drawables.get(getResources(), R.drawable.baseline_visibility_14).mutate();

      setOnClickListener(v -> {
        if (fingerMoved) return; // a swipe, not a tap
        if (tapPausedAuto) {
          tapPausedAuto = false; // the tap that paused the autoscroll opens nothing
          return;
        }
        if (post == null) return;
        if (selecting()) {
          toggleSelected(post);
          return;
        }
        // (user 2026-10-28 13:12 «если пост нужно раскрыть больше — первый тап раскрывает его, второй уже меню»): a folded
        // post or one with hidden words opens up in full on the first tap; the menu comes on the next
        boolean folded = more.getVisibility() == VISIBLE && !post.expanded;
        if (folded || (hiddenText && !post.spoilersShown)) {
          tgx101Unfold(this, () -> {
            post.expanded = true;
            post.spoilersShown = true;
            bind(post, position);
          });
          return;
        }
        openPostMenu(post);
      });
      // (user 2026-11-23 «двойной вибромотор при выделении поста — должен быть одинарный»): the system's own long-press buzz
      // came on top of this one — it is off, the app's single one (its strength from the settings) stays
      setHapticFeedbackEnabled(false);
      setOnLongClickListener(v -> {
        if (fingerMoved) return true; // a swipe, not a hold: nothing selected
        if (post == null || sample) return false;
        UI.forceVibrate(v, false);
        toggleSelected(post);
        return true;
      });
      setOnTouchListener((v, e) -> {
        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
          touchRawX = e.getRawX();
          touchRawY = e.getRawY();
        }
        return false;
      });
    }

    // (user 2026-12-15 «да, добавь»): a video not on the phone shows the cloud on its plate, as a chat's bubble does
    // (MediaWrapper's streaming plate); a tap on the plate downloads it, the cloud goes once the whole file is here
    private int cloudFileId;
    private String cloudDuration;
    private boolean cloudShown;
    private @Nullable TdApi.File cloudFile;
    private final org.thunderdog.challegram.telegram.TdlibFilesManager.SimpleListener cloudListener = file -> {
      final int id = file.id;
      final boolean missing = !file.local.isDownloadingCompleted;
      UI.post(() -> {
        if (id == cloudFileId) setCloud(missing);
      });
    };

    private void bindCloud (@Nullable TdApi.Message visual, @Nullable String duration) {
      int id = visual != null && visual.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR ? ((TdApi.MessageVideo) visual.content).video.video.id : 0;
      cloudDuration = duration;
      if (id != cloudFileId) {
        if (cloudFileId != 0) tdlib.files().unsubscribe(cloudFileId, cloudListener);
        cloudFileId = id;
        cloudFile = null;
        cloudShown = false;
        if (id != 0) {
          if (androidx.core.view.ViewCompat.isAttachedToWindow(this)) tdlib.files().subscribe(id, cloudListener);
          TdApi.File known = ((TdApi.MessageVideo) visual.content).video.video;
          cloudFile = known;
          setCloud(!known.local.isDownloadingCompleted);
          tdlib.send(new TdApi.GetFile(id), (fresh, error) -> {
            if (fresh == null) return;
            final boolean missing = !fresh.local.isDownloadingCompleted;
            UI.post(() -> {
              if (fresh.id == cloudFileId) setCloud(missing);
            });
          });
        }
      }
      if (id == 0) setCloud(false);
      else setCloud(cloudShown);
    }

    private void setCloud (boolean show) {
      cloudShown = show;
      if (cloudDuration == null || cloudFileId == 0) show = false;
      if (show) {
        android.graphics.drawable.Drawable d = androidx.core.content.ContextCompat.getDrawable(getContext(), R.drawable.baseline_cloud_download_16);
        if (d != null) {
          d = d.mutate();
          d.setColorFilter(new android.graphics.PorterDuffColorFilter(0xffffffff, android.graphics.PorterDuff.Mode.SRC_IN));
          d.setBounds(0, 0, Screen.dp(14f), Screen.dp(14f));
        }
        mediaBadge.setCompoundDrawables(d, null, null, null);
        mediaBadge.setCompoundDrawablePadding(Screen.dp(4f));
        mediaBadge.setText(cloudDuration);
        final TdApi.File file = cloudFile;
        mediaBadge.setOnClickListener(v -> {
          if (fingerMoved || file == null) return;
          tdlib.files().downloadFile(file); // the whole video, as a tap on a bubble's plate
        });
      } else {
        mediaBadge.setCompoundDrawables(null, null, null, null);
        if (cloudDuration != null) mediaBadge.setText("▶ " + cloudDuration);
        mediaBadge.setOnClickListener(null);
        mediaBadge.setClickable(false);
      }
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      if (cloudFileId != 0) tdlib.files().subscribe(cloudFileId, cloudListener);
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      if (cloudFileId != 0) tdlib.files().unsubscribe(cloudFileId, cloudListener);
    }

    private TextView badge (Context context) {
      TextView v = text(context, 12f, true);
      v.setTextColor(0xffffffff);
      v.setPadding(Screen.dp(6f), Screen.dp(2f), Screen.dp(6f), Screen.dp(2f));
      GradientDrawable bg = new GradientDrawable();
      bg.setCornerRadius(Screen.dp(10f));
      bg.setColor(0x99000000);
      v.setBackground(bg);
      return v;
    }

    private View chip (TdApi.ReactionType type, CharSequence count, boolean chosen, @Nullable View.OnClickListener click) {
      ReactionChip v = new ReactionChip(getContext());
      v.set(tdlib, type, count.toString(), chosen);
      if (click != null) v.setOnClickListener(click);
      return v;
    }

    boolean sample;

    void bindSample (Tgx101Gazeta.Post post) {
      sample = true;
      bind(post, 0);
      media.setVisibility(GONE);
      thumbWrap.setVisibility(GONE);
      header.setVisibility(VISIBLE);
      avatar.setVisibility(VISIBLE);
      title.setVisibility(VISIBLE);
      avatar.setChat(tdlib, tdlib.chat(post.chatId));
      avatar.attach();
      title.setText(tdlib.chatTitle(post.chatId));
      setOnClickListener(null);
      setClickable(false);
      comments.setOnClickListener(null);
    }

    void bind (Tgx101Gazeta.Post post, int position) {
      this.post = post;
      this.position = position;
      int[] pal = Tgx101Gazeta.palette();
      float font = Tgx101Gazeta.fontSize();
      boolean isSelected = !sample && selected.contains(post);
      setBackgroundColor(isSelected ? me.vkryl.core.ColorUtils.fromToArgb(pal[1], pal[4], .16f) : pal[1]);
      if (selectionMark != null) selectionMark.setVisibility(isSelected ? VISIBLE : GONE);

      // posts of one channel in a row: one header for them, a thin line between (user 2026-10-27)
      boolean samePrev = position > 0 && posts.get(position - 1).chatId == post.chatId;
      boolean sameNext = position + 1 < posts.size() && posts.get(position + 1).chatId == post.chatId;
      // (crash 02:09): the look screen's sample sits in a plain layout, not in the list
      RecyclerView.LayoutParams lp = getLayoutParams() instanceof RecyclerView.LayoutParams ? (RecyclerView.LayoutParams) getLayoutParams() : null;
      if (lp != null) {
        float channelGap = Tgx101Gazeta.channelGap();
        // (user 2026-12-05 «отступа нет совсем»): between a channel's posts a gap of the feed's own paper, as between channels
        lp.topMargin = samePrev ? Screen.dp(Tgx101Gazeta.postGap()) : Screen.dp(channelGap / 2f);
        lp.bottomMargin = sameNext ? 0 : Screen.dp(channelGap / 2f);
      }
      // the thread (variant «В»): the run's posts moved right of it, the gap between them inside the card, in its colour;
      // (user 2026-12-05 «нить только если подряд более двух постов от одного канала»): two in a row — the gap alone
      int runFrom = position, runTo = position;
      while (runFrom > 0 && posts.get(runFrom - 1).chatId == post.chatId) runFrom--;
      while (runTo + 1 < posts.size() && posts.get(runTo + 1).chatId == post.chatId) runTo++;
      runPrev = samePrev;
      runNext = sameNext;
      inRun = !sample && runTo - runFrom + 1 >= 3;
      setPadding(inRun ? threadIndent : 0, 0, 0, 0);
      // (user 2026-10-30 18:57): each channel's name in its own colour — the channel's name colour, a quarter towards the
      // feed's text so it reads on any of the feed's papers
      int nameColor = pal[2];
      try {
        nameColor = me.vkryl.core.ColorUtils.fromToArgb(tdlib.chatAccentColor(post.chatId).getNameColor(), pal[2], .25f);
      } catch (Throwable ignored) { }
      title.setTextColor(nameColor);
      quoteBar.setColor(nameColor);
      quoteBarColor = nameColor;
      threadPaint.setColor(me.vkryl.core.ColorUtils.alphaColor(.55f, nameColor));
      title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, font);
      if (!samePrev) {
        avatar.setChat(tdlib, tdlib.chat(post.chatId));
        title.setText(tdlib.chatTitle(post.chatId));
      }

      float spacing = Tgx101Gazeta.lineSpacing() / 14f;
      android.graphics.Typeface face = Tgx101Gazeta.typeface(false);
      for (TextView t : new TextView[] {body, bodyBelow, summary}) {
        t.setTextColor(pal[2]);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, font);
        t.setTypeface(face);
        t.setLineSpacing(Screen.dp(2f), spacing);
      }
      title.setTypeface(Tgx101Gazeta.typeface(true));
      more.setTextColor(pal[4]);
      shortBtn.setTextColor(pal[4]);
      meta.setTextColor(pal[3]);
      eye.setColorFilter(new android.graphics.PorterDuffColorFilter(pal[3], android.graphics.PorterDuff.Mode.SRC_IN));

      TdApi.Message main = post.main();
      TdApi.FormattedText text = sample ? Td.textOrCaption(main.content) : tgx101TextFor(post, Td.textOrCaption(main.content));
      CharSequence str = text != null && !Td.isEmpty(text) ? TD.toCharSequence(text) : describe(main);
      // before the spoilers: their hiding span has to come after these colours
      if (text != null && !Td.isEmpty(text)) str = tgx101MuteFooter(str, text, pal[3], pal[2]);
      str = prepareSpoilers(str, !post.spoilersShown);
      str = tgx101QuoteColors(str);
      hiddenText = hasHidden(str);

      // the AI summary («✨ Short»), above the text while shown
      GradientDrawable sumBg = new GradientDrawable();
      sumBg.setCornerRadius(Screen.dp(10f));
      sumBg.setColor(me.vkryl.core.ColorUtils.alphaColor(.12f, pal[4]));
      summary.setBackground(sumBg);
      summary.setVisibility(post.summaryShown && post.summary != null ? VISIBLE : GONE);
      if (post.summaryShown && post.summary != null) summary.setText(TD.toCharSequence(post.summary));

      // media: as is (full width) or a thumbnail on the right
      TdApi.Message visual = null;
      int visuals = 0;
      for (TdApi.Message m : post.messages) {
        if (isVisual(m)) {
          if (visual == null) visual = m;
          visuals++;
        }
      }
      int extra = Math.max(0, visuals - 1);
      boolean thumbs = Tgx101Gazeta.photos() == Tgx101Gazeta.PHOTOS_THUMB;
      android.graphics.ColorMatrixColorFilter filter = Tgx101Gazeta.pictureFilter();
      mediaImage.setColorFilter(filter);
      thumbImage.setColorFilter(filter);
      // the same picture again (the look screen's sample on every slider move): kept, only its colours change
      String imageKey = visual != null ? visual.chatId + ":" + visual.id : null;
      boolean sameImage = imageKey != null && imageKey.equals(loadedImageKey);
      loadedImageKey = imageKey;
      int token = sameImage ? imageToken : ++imageToken;
      if (!sameImage) {
        mediaImage.setImageDrawable(null);
        thumbImage.setImageDrawable(null);
      } else if (thumbs && thumbImage.getDrawable() == null) {
        thumbImage.setImageDrawable(mediaImage.getDrawable());
      } else if (!thumbs && mediaImage.getDrawable() == null) {
        mediaImage.setImageDrawable(thumbImage.getDrawable());
      }
      int width = list != null && list.getWidth() > 0 ? list.getWidth() : Screen.currentWidth();
      boolean paper = Tgx101Gazeta.photos() == Tgx101Gazeta.PHOTOS_PAPER;
      int inner = (paper ? width - pad * 2 : width) - (inRun ? threadIndent : 0); // in «Paper» pictures keep the text's margins; right of a run's thread
      // (mockup «Газета», user 2026-10-29): one photo with a text of a few lines stands beside the text, as in a paper;
      // videos, albums and a photo alone take the width between the margins
      boolean side = paper && visual != null && visuals == 1 && !isVideo(visual) && str != null && str.length() >= SIDE_MIN_TEXT;
      boolean withThumb = visual != null && (thumbs || side);
      if (side) {
        int[] ps = sizeOf(visual);
        thumbW = Math.min(Screen.dp(SIDE_WIDTH), (int) (inner * .38f));
        float ratio = ps[0] > 0 && ps[1] > 0 ? ps[1] / (float) ps[0] : 1f;
        thumbH = (int) (thumbW * Math.max(.75f, Math.min(1.3f, ratio)));
      } else {
        thumbW = thumbH = Screen.dp(THUMB);
      }
      LinearLayout.LayoutParams mlp = (LinearLayout.LayoutParams) media.getLayoutParams();
      int margin = paper ? pad : 0;
      if (mlp.leftMargin != margin) {
        mlp.leftMargin = mlp.rightMargin = margin;
        media.setLayoutParams(mlp);
      }
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) media.setClipToOutline(paper);
      media.setBackground(paper ? mediaRound : null);
      LinearLayout.LayoutParams thp = (LinearLayout.LayoutParams) thumbWrap.getLayoutParams();
      if (thp.width != thumbW || thp.height != thumbH) {
        thp.width = thumbW;
        thp.height = thumbH;
        thumbWrap.setLayoutParams(thp);
      }
      TdApi.Message stickerMessage = null;
      for (TdApi.Message m : post.messages) if (m.content.getConstructor() == TdApi.MessageSticker.CONSTRUCTOR) { stickerMessage = m; break; }
      if (stickerMessage != null && !sample) {
        TdApi.Sticker sticker = ((TdApi.MessageSticker) stickerMessage.content).sticker;
        if (stickerView.getTag() != sticker || stickerView.getVisibility() != VISIBLE) {
          stickerView.setTag(sticker);
          stickerView.setSticker(new org.thunderdog.challegram.component.sticker.TGStickerObj(tdlib, sticker, null, sticker.fullType));
        }
        stickerView.setVisibility(VISIBLE);
      } else if (stickerView.getVisibility() != GONE) {
        stickerView.setVisibility(GONE);
        stickerView.setTag(null);
        stickerView.setSticker(null);
      }
      tallWhole = false;
      if (mediaImage.getAlpha() != 1f) mediaImage.setAlpha(1f); // a card hidden for the viewer, reused
      if (player.getAlpha() != 1f) player.setAlpha(1f);
      mediaBlur.setVisibility(GONE);
      mediaImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
      if (visual == null) {
        media.setVisibility(GONE);
        thumbWrap.setVisibility(GONE);
      } else if (thumbs || side) {
        media.setVisibility(GONE);
        thumbWrap.setVisibility(VISIBLE);
        String badgeText = side ? null : extra > 0 ? "+" + extra : isVideo(visual) ? "▶" : null;
        thumbBadge.setText(badgeText);
        thumbBadge.setVisibility(badgeText != null ? VISIBLE : GONE);
        if (!sameImage || thumbImage.getDrawable() == null) loadImage(visual, thumbImage, token, thumbW);
      } else {
        thumbWrap.setVisibility(GONE);
        media.setVisibility(VISIBLE);
        int[] size = sizeOf(visual);
        int height = size[0] > 0 && size[1] > 0 ? (int) ((long) inner * size[1] / size[0]) : inner * 9 / 16;
        // a tall picture no taller than 5:4 of the width (it took up to 60 % of the screen); (user 2026-10-29, screenshot
        // of a tall photo filling the screen): in «Paper» a photo no taller than a square — a little of its top and bottom
        // goes; a tall video stays 5:4 and is shown whole, with its own frame blurred at the sides
        boolean photo = !isVideo(visual);
        int cap = paper ? (photo ? inner : inner * 5 / 4) : Integer.MAX_VALUE;
        height = Math.max(Screen.dp(120f), Math.min(height, Math.min(cap, (int) (Screen.currentHeight() * .6f))));
        tallWhole = paper && !photo && visuals == 1 && size[0] > 0 && size[1] > 0 && (long) size[1] * 4 > (long) size[0] * 5;
        tallW = size[0];
        tallH = size[1];
        mediaImage.setScaleType(tallWhole ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
        if (tallWhole) {
          TdApi.Minithumbnail mini = minithumbnailOf(visual);
          Bitmap blur = mini != null && mini.data != null ? BitmapFactory.decodeByteArray(mini.data, 0, mini.data.length) : null;
          mediaBlur.setImageBitmap(blur);
          mediaBlur.setColorFilter(filter);
        }
        mediaBlur.setVisibility(tallWhole && mediaBlur.getDrawable() != null ? VISIBLE : GONE);
        LinearLayout.LayoutParams mp = (LinearLayout.LayoutParams) media.getLayoutParams();
        mp.height = height;
        media.setLayoutParams(mp);
        String duration = durationOf(visual);
        mediaBadge.setText(duration != null ? "▶ " + duration : null);
        mediaBadge.setVisibility(duration != null ? VISIBLE : GONE);
        bindCloud(sample || thumbs ? null : visual, duration);
        List<TdApi.Message> visualList = new ArrayList<>();
        for (TdApi.Message m : post.messages) if (isVisual(m)) visualList.add(m);
        boolean many = visualList.size() > 1;
        mosaic.setVisibility(many ? VISIBLE : GONE);
        mediaImage.setVisibility(many ? GONE : VISIBLE);
        if (many) {
          // the album in its cells; its height as a channel's album — about three quarters of the width
          mp.height = (int) (inner * (visualList.size() == 2 ? .62f : .78f));
          media.setLayoutParams(mp);
          mediaBadge.setVisibility(GONE);
          mediaCount.setVisibility(GONE);
          if (!sameImage || mosaicCells.size() != Math.min(4, visualList.size())) layoutMosaic(visualList, inner, token);
          else for (ImageView cell : mosaicCells) {
            cell.setColorFilter(filter);
            if (viewerPost != post) cell.setAlpha(1f); // a cell left hidden by the viewer never stays blank
          }
        } else {
          mediaCount.setText(extra > 0 ? "+" + extra : null);
          mediaCount.setVisibility(extra > 0 ? VISIBLE : GONE);
          if (!sameImage || mediaImage.getDrawable() == null) loadImage(visual, mediaImage, token, inner);
        }
      }
      // (user 2026-10-29 «автовоспроизведение видео тоже нужно», as in channels): a video or a GIF plays by itself, without
      // sound, over its cover — by the channels' autoplay rule (MagiX → Channels: everywhere / only chosen / nowhere)
      org.thunderdog.challegram.loader.gif.GifFile playFile = null;
      if (visual != null && !thumbs && !sample && visuals == 1 && isVideo(visual) && Tgx101ChatMediaAutoplay(post.chatId)) {
        playFile = inlineFile(visual);
        // (user 2026-10-31): autoplay never loads past the auto-download — not on the phone and not allowed, it waits for a tap
        if (playFile != null && !org.thunderdog.challegram.data.MediaWrapper.tgx101MayLoad(tdlib, post.chatId, tgx101FileOf(visual),
          visual.content.getConstructor() == TdApi.MessageAnimation.CONSTRUCTOR ? org.thunderdog.challegram.telegram.TdlibFilesManager.DOWNLOAD_FLAG_GIF : org.thunderdog.challegram.telegram.TdlibFilesManager.DOWNLOAD_FLAG_VIDEO)) {
          playFile = null;
        }
        if (playFile != null && tallWhole) playFile.setScaleType(org.thunderdog.challegram.loader.gif.GifFile.FIT_CENTER);
      }
      player.setFile(playFile);
      // (user 2026-12-11 «в газете, в журнале, в блоках везде одинаковый принцип работы с видео»): a single video that doesn't
      // play by itself still gets the player's layer, empty over its cover — the viewer's last frame stays there after
      // closing (as in a chat's bubble) instead of melting into the cover, and the next opening starts on it
      int stillVideo = playFile == null && visual != null && !thumbs && !sample && visuals == 1 && visual.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR
        ? ((TdApi.MessageVideo) visual.content).video.video.id : 0;
      if (playFile == null) player.setStillFile(stillVideo);
      player.setVisibility(playFile != null || stillVideo != 0 ? VISIBLE : GONE);

      // the text; beside a thumbnail only as many lines as its height, the rest goes on under it at full width
      int fold = Tgx101Gazeta.fold();
      int maxLines = sample ? 4 : post.expanded || fold == Tgx101Gazeta.FOLD_NONE ? Integer.MAX_VALUE : 9; // (user 2026-11-05) the settings' example: 3–4 lines are enough
      int fullWidth = width - pad * 2;
      if (maxLines != Integer.MAX_VALUE && android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.LOLLIPOP) str = tgx101FoldedPart(str, body, fullWidth, maxLines);
      boolean hasText = str != null && str.length() > 0;
      CharSequence top = str, below = null;
      int topLines = 0;
      if (hasText && withThumb) {
        int besideWidth = fullWidth - thumbW - Screen.dp(THUMB_GAP);
        android.text.StaticLayout layout = new android.text.StaticLayout(str, body.getPaint(), Math.max(1, besideWidth), android.text.Layout.Alignment.ALIGN_NORMAL,
          body.getLineSpacingMultiplier(), body.getLineSpacingExtra(), true);
        int lineHeight = Math.max(1, layout.getHeight() / Math.max(1, layout.getLineCount()));
        int fit = Math.max(1, (int) Math.ceil(thumbH / (float) lineHeight));
        if (layout.getLineCount() > fit) {
          int end = layout.getLineEnd(fit - 1);
          top = str.subSequence(0, end);
          below = str.subSequence(end, str.length());
          // a line broken in the middle of a word would be odd: the rest starts with no leading spaces or line breaks
          int skip = 0;
          while (skip < below.length() && (below.charAt(skip) == ' ' || below.charAt(skip) == '\n')) skip++;
          below = below.subSequence(skip, below.length());
          topLines = fit;
        } else {
          topLines = layout.getLineCount();
        }
      }
      body.setText(top);
      body.setVisibility(hasText || withThumb ? VISIBLE : GONE);
      body.setMaxLines(maxLines);
      bodyBelow.setVisibility(below != null && below.length() > 0 ? VISIBLE : GONE);
      bodyBelow.setText(below);
      bodyBelow.setMaxLines(maxLines == Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(1, maxLines - topLines));
      int total = below != null ? topLines + lineCount(below, bodyBelow, fullWidth) : lineCount(str, body, withThumb ? fullWidth - thumbW - Screen.dp(THUMB_GAP) : fullWidth);
      boolean cut = maxLines != Integer.MAX_VALUE && total > maxLines;
      boolean summarizable = summarizable(main);
      boolean shortInstead = false; // «Short» is the sign top right; under a folded post — always «Show in full»
      more.setVisibility(cut && !shortInstead && !sample ? VISIBLE : GONE);
      shortBtn.setVisibility(shortInstead ? VISIBLE : GONE);
      shortBtn.setText(post.summaryLoading ? Lang.getString(R.string.Tgx101AiShortLoading) : Lang.getString(R.string.Tgx101AiShort));
      ((LinearLayout.LayoutParams) shortBtn.getLayoutParams()).leftMargin = 0;
      ((View) more.getParent()).setVisibility(cut ? VISIBLE : GONE);
      // the «Short» sign top right, as on a channel's long post — whatever the folding
      shortIcon.setVisibility(summarizable ? VISIBLE : GONE);
      shortIcon.setState(post.summaryShown, post.summaryLoading, pal[4]);
      header.setVisibility(!samePrev || summarizable || (!sample && selected.contains(post)) ? VISIBLE : GONE);
      if (selectionMark != null) selectionMark.setColorFilter(pal[4]);
      avatar.setVisibility(samePrev ? GONE : VISIBLE);
      quoteBar.setVisibility(samePrev ? GONE : VISIBLE);
      title.setVisibility(samePrev ? INVISIBLE : VISIBLE);
      // (user 2026-10-31, variant В): the same 14 dp above and under the channel's row
      header.setPadding(inRun && !samePrev ? pad - threadIndent : pad, samePrev ? Screen.dp(4f) : Screen.dp(14f), Screen.dp(10f), samePrev ? 0 : Screen.dp(14f));

      // reactions (each one a tap) and stars, wrapping; views and time on the right of the last row — as in a channel
      reactions.removeAllViews();
      TdApi.MessageInteractionInfo info = main.interactionInfo;
      if (info != null && info.reactions != null) {
        for (TdApi.MessageReaction r : info.reactions.reactions) {
          boolean paid = r.type.getConstructor() == TdApi.ReactionTypePaid.CONSTRUCTOR;
          if (paid ? !Tgx101Gazeta.stars() : !Tgx101Gazeta.reactions()) continue;
          // stars cost money: not sent from here, the tap opens the post
          reactions.addView(chip(r.type, Strings.buildCounter(r.totalCount), r.isChosen, paid ? v -> openInChannel(post) : v -> toggleReaction(post, main, r)));
        }
      }
      StringBuilder right = new StringBuilder();
      boolean views = info != null && info.viewCount > 0;
      if (views) right.append(Strings.buildCounter(info.viewCount));
      // in a channel's run the time stands above each post; alone, by the views as before
      if (!inRun) right.append(views ? "   " : "").append(Lang.getMessageTimestamp(main.date, TimeUnit.SECONDS));
      runTime.setVisibility(inRun ? VISIBLE : GONE);
      if (inRun) {
        runTime.setText(Lang.getMessageTimestamp(main.date, TimeUnit.SECONDS));
        runTime.setTextColor(pal[3]);
        runTime.setTextSize(TypedValue.COMPLEX_UNIT_DIP, Math.max(11f, font - 2.5f));
      }
      meta.setText(right);
      meta.setTextSize(TypedValue.COMPLEX_UNIT_DIP, Math.max(11f, font - 2.5f));
      meta.setCompoundDrawablesWithIntrinsicBounds(views ? eye : null, null, null, null);
      reactions.addView(meta);
      reactions.trailing = meta;

      TdApi.MessageReplyInfo replyInfo = info != null ? info.replyInfo : null;
      boolean hasComments = replyInfo != null && Tgx101Gazeta.comments();
      comments.setVisibility(hasComments ? VISIBLE : GONE);
      commentsLine.setVisibility(hasComments ? VISIBLE : GONE);
      reactions.setPadding(pad, Screen.dp(8f), pad, Screen.dp(hasComments ? 8f : 10f));
      if (hasComments) {
        commentsLine.setBackgroundColor(me.vkryl.core.ColorUtils.alphaColor(.12f, pal[2]));
        commentsText.setTextColor(pal[4]);
        commentsText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, Math.max(13f, font - 1f));
        commentsText.setText(replyInfo.replyCount > 0 ? Lang.plural(R.string.xComments, replyInfo.replyCount) : Lang.getString(R.string.LeaveComment));
        commentsIcon.setColorFilter(pal[4]);
        commentsArrow.setColorFilter(pal[3]);
        repliers.removeAllViews();
        int n = replyInfo.recentReplierIds != null ? Math.min(3, replyInfo.recentReplierIds.length) : 0;
        for (int i = 0; i < n; i++) {
          AvatarView a = new AvatarView(getContext());
          a.setMessageSender(tdlib, replyInfo.recentReplierIds[i]);
          LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Screen.dp(22f), Screen.dp(22f));
          if (i > 0) alp.leftMargin = -Screen.dp(6f);
          repliers.addView(a, alp);
          a.attach();
        }
        repliers.setVisibility(n > 0 ? VISIBLE : GONE);
        commentsIcon.setVisibility(n > 0 ? GONE : VISIBLE);
      }
    }

    private void loadImage (TdApi.Message message, ImageView target, int token, int targetWidth) {
      TdApi.Minithumbnail mini = minithumbnailOf(message);
      if (mini != null && mini.data != null) {
        Bitmap b = BitmapFactory.decodeByteArray(mini.data, 0, mini.data.length);
        if (b != null) target.setImageBitmap(b);
      }
      TdApi.File file = fileOf(message, targetWidth);
      if (file == null) return;
      tdlib.send(new TdApi.DownloadFile(file.id, 16, 0, 0, true), (f, error) -> {
        if (f == null || !f.local.isDownloadingCompleted) return;
        // not here: this thread brings the updates of every account, and running out of memory on it ends the app
        org.thunderdog.challegram.core.Tgx101Pictures.post(() -> {
          if (imageToken != token) return; // the card shows another post by now
          final Bitmap b;
          try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.local.path, bounds);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 1;
            while (bounds.outWidth / (o.inSampleSize * 2) >= targetWidth) o.inSampleSize *= 2;
            b = BitmapFactory.decodeFile(f.local.path, o);
          } catch (Throwable t) {
            org.thunderdog.challegram.Tgx101Diag.mark("gazeta: picture not read — " + t.getClass().getSimpleName());
            return;
          }
          if (b == null) return;
          UI.post(() -> {
            if (imageToken == token) target.setImageBitmap(b);
          });
        });
      });
    }
  }

  private static final float THUMB = 58f, THUMB_GAP = 10f, SIDE_WIDTH = 130f;
  private static final int SIDE_MIN_TEXT = 80; // a photo goes beside a text of about two lines or more

  /**
   * (user 2026-10-28, screenshots of a channel and of the feed side by side): a reaction drawn as TGReactions draws it
   * under a channel post — the bubble of {@code getReactionBubbleHeight()}, the reaction's picture of
   * {@code getReactionImageSize()} sticking out of it on the left, the count in the reactions' text size after it
   */
  static final class ReactionChip extends View {
    private final org.thunderdog.challegram.loader.ImageReceiver receiver;
    private float scale = 1f;
    private @Nullable String fallback;
    private String count = "";
    private boolean chosen;
    private final android.text.TextPaint textPaint = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF rect = new android.graphics.RectF();

    private Runnable tgx101Retry;

    ReactionChip (Context context) {
      super(context);
      receiver = new org.thunderdog.challegram.loader.ImageReceiver(this, 0);
      textPaint.setTypeface(Fonts.getRobotoRegular());
    }

    private int tgx101Tries;

    void set (Tdlib tdlib, TdApi.ReactionType type, String count, boolean chosen) {
      this.count = count;
      this.chosen = chosen;
      org.thunderdog.challegram.data.TGReaction reaction = tdlib.getReaction(type);
      // (user 2026-10-29 «реакции из наборов не видны»): a reaction from a pack is loaded on request — it came after the
      // chip was drawn with a stand-in heart and was never put in; the chip asks again until it has it
      removeCallbacks(tgx101Retry);
      if (reaction == null && type.getConstructor() == TdApi.ReactionTypeCustomEmoji.CONSTRUCTOR && tgx101Tries < 10) {
        tgx101Tries++;
        tgx101Retry = () -> set(tdlib, type, this.count, this.chosen);
        postDelayed(tgx101Retry, 400);
      } else if (reaction != null) {
        tgx101Tries = 0;
      }
      org.thunderdog.challegram.component.sticker.TGStickerObj sticker = reaction != null ? reaction.staticCenterAnimationSicker() : null;
      org.thunderdog.challegram.loader.ImageFile image = sticker != null ? sticker.getImage() : null;
      fallback = image == null ? (type.getConstructor() == TdApi.ReactionTypeEmoji.CONSTRUCTOR ? ((TdApi.ReactionTypeEmoji) type).emoji : type.getConstructor() == TdApi.ReactionTypePaid.CONSTRUCTOR ? "⭐" : "❤") : null;
      scale = sticker != null ? sticker.getDisplayScale() : 1f;
      receiver.requestFile(image);
      requestLayout();
      invalidate();
    }

    private static float textSize () {
      return org.thunderdog.challegram.data.TGMessage.reactionsTextStyleProvider().getTextSizeInDp();
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      textPaint.setTextSize(Screen.dp(textSize()));
      int height = org.thunderdog.challegram.data.TGReactions.getReactionBubbleHeight();
      int addW = Screen.dp((textSize() + 1f) / 3f);
      int width = (int) (textPaint.measureText(count) + org.thunderdog.challegram.data.TGReactions.getReactionImageSize() + addW);
      setMeasuredDimension(width, height);
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      receiver.attach();
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      receiver.detach();
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      int height = getHeight();
      float radius = height / 2f;
      rect.set(0, 0, getWidth(), height);
      c.drawRoundRect(rect, radius, radius, org.thunderdog.challegram.tool.Paints.fillingPaint(Theme.getColor(chosen ? ColorId.fillingPositive : ColorId.fillingActive)));
      textPaint.setTextSize(Screen.dp(textSize()));
      textPaint.setColor(Theme.getColor(chosen ? ColorId.fillingPositiveContent : ColorId.fillingActiveContent));
      float textX = height + Screen.dp(1f) + Screen.dp(3f);
      android.graphics.Paint.FontMetrics fm = textPaint.getFontMetrics();
      c.drawText(count, textX, height / 2f - (fm.ascent + fm.descent) / 2f, textPaint);
      int imageSize = org.thunderdog.challegram.data.TGReactions.getReactionImageSize();
      int imgY = (height - imageSize) / 2;
      if (fallback != null) {
        android.text.TextPaint e = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        e.setTextSize(imageSize * .42f);
        float w = e.measureText(fallback);
        c.drawText(fallback, Screen.dp(-1f) + (imageSize - w) / 2f, height / 2f + imageSize * .15f, e);
        return;
      }
      receiver.setBounds(Screen.dp(-1f), imgY, Screen.dp(-1f) + imageSize, imgY + imageSize);
      receiver.drawScaled(c, scale);
    }
  }

  /** the static picture Telegram gives a reaction (what channel posts show), or its emoji while that isn't there */
  static final class ReactionIcon extends View {
    private final org.thunderdog.challegram.loader.ImageReceiver receiver;
    private float scale = 1f;
    private @Nullable String fallback;
    private final android.text.TextPaint paint = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);

    ReactionIcon (Context context) {
      super(context);
      receiver = new org.thunderdog.challegram.loader.ImageReceiver(this, 0);
    }

    private int tgx101Tries;
    private Runnable tgx101Retry;

    void set (Tdlib tdlib, TdApi.ReactionType type) {
      org.thunderdog.challegram.data.TGReaction reaction = tdlib.getReaction(type);
      removeCallbacks(tgx101Retry);
      if (reaction == null && type.getConstructor() == TdApi.ReactionTypeCustomEmoji.CONSTRUCTOR && tgx101Tries < 10) {
        tgx101Tries++;
        tgx101Retry = () -> set(tdlib, type);
        postDelayed(tgx101Retry, 400); // a reaction from a pack comes a moment later (see ReactionChip)
      } else if (reaction != null) {
        tgx101Tries = 0;
      }
      org.thunderdog.challegram.component.sticker.TGStickerObj sticker = reaction != null ? reaction.staticCenterAnimationSicker() : null;
      org.thunderdog.challegram.loader.ImageFile image = sticker != null ? sticker.getImage() : null;
      fallback = image == null ? (type.getConstructor() == TdApi.ReactionTypeEmoji.CONSTRUCTOR ? ((TdApi.ReactionTypeEmoji) type).emoji : type.getConstructor() == TdApi.ReactionTypePaid.CONSTRUCTOR ? "⭐" : "❤") : null;
      scale = sticker != null ? sticker.getDisplayScale() : 1f;
      receiver.requestFile(image);
      invalidate();
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      receiver.attach();
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      receiver.detach();
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      if (fallback != null) {
        paint.setTextSize(getHeight() * .8f);
        float w = paint.measureText(fallback);
        c.drawText(fallback, (getWidth() - w) / 2f, getHeight() * .8f, paint);
        return;
      }
      receiver.setBounds(0, 0, getWidth(), getHeight());
      receiver.drawScaled(c, scale);
    }
  }

  // ---- autoscroll (user 2026-10-28): the feed moves by itself at the speed set in its look; a finger may still swipe;
  // any touch pauses it, and it goes on after 3 s with the screen left alone. A tap on a moving feed only pauses it

  private boolean autoScroll;
  private long autoPausedUntil, autoLastFrame;
  private float autoCarry;
  private boolean tapPausedAuto;
  private @Nullable org.thunderdog.challegram.navigation.HeaderButton autoButton;

  private final Runnable autoTick = new Runnable() {
    @Override
    public void run () {
      if (!autoScroll || list == null || isDestroyed()) return;
      long now = android.os.SystemClock.uptimeMillis();
      long dt = autoLastFrame == 0 ? 16 : Math.min(64, now - autoLastFrame);
      autoLastFrame = now;
      if (now >= autoPausedUntil && list.getScrollState() == RecyclerView.SCROLL_STATE_IDLE && isFocused()) {
        autoCarry += Screen.dp(Tgx101Gazeta.AUTO_DP_PER_SECOND[Tgx101Gazeta.autoSpeed() - 1]) * dt / 1000f;
        int step = (int) autoCarry;
        if (step > 0) {
          autoCarry -= step;
          if (!list.canScrollVertically(1)) {
            setAutoScroll(false); // the newest post reached
            return;
          }
          list.scrollBy(0, step);
        }
      }
      list.postOnAnimation(this);
    }
  };

  @Override
  public void onActivityPause () {
    super.onActivityPause();
    if (list != null) list.removeCallbacks(autoTick); // unseen posts were scrolled past and marked read
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    if (autoScroll && list != null) {
      autoLastFrame = 0;
      list.removeCallbacks(autoTick);
      list.postOnAnimation(autoTick);
    }
  }

  private static int autoIcon (boolean on) {
    return on ? R.drawable.baseline_pause_24 : R.drawable.tgx101_autoscroll_24;
  }

  private void setAutoScroll (boolean on) {
    if (autoScroll == on) return;
    autoScroll = on;
    autoLastFrame = 0;
    autoCarry = 0;
    autoPausedUntil = 0;
    if (autoButton != null) autoButton.setImageResource(autoIcon(on));
    if (on && list != null) list.postOnAnimation(autoTick);
  }

  private boolean autoMoving () {
    return autoScroll && android.os.SystemClock.uptimeMillis() >= autoPausedUntil;
  }

  private static String reactionKey (TdApi.ReactionType t) {
    switch (t.getConstructor()) {
      case TdApi.ReactionTypeEmoji.CONSTRUCTOR: return "e" + ((TdApi.ReactionTypeEmoji) t).emoji;
      case TdApi.ReactionTypeCustomEmoji.CONSTRUCTOR: return "c" + ((TdApi.ReactionTypeCustomEmoji) t).customEmojiId;
      default: return "p";
    }
  }

  private static boolean summarizable (TdApi.Message m) {
    TdApi.FormattedText text = Td.textOrCaption(m.content);
    return org.thunderdog.challegram.unsorted.Settings.instance().tgx101AiSummary() && text != null && !Td.isEmpty(text)
      && !android.text.TextUtils.isEmpty(m.summaryLanguageCode);
  }

  /** the «Short» sign of channel posts: a wand over two lines in a round, lit while the summary is shown or coming */
  private static final class ShortIcon extends View {
    private boolean lit, loading;
    private int accent;
    private final android.graphics.Path spark = new android.graphics.Path();

    ShortIcon (Context context) {
      super(context);
    }

    void setState (boolean shown, boolean loading, int accent) {
      this.lit = shown || loading;
      this.loading = loading;
      this.accent = accent;
      invalidate();
    }

    private void drawSpark (android.graphics.Canvas c, float cx, float cy, float r, android.graphics.Paint paint) {
      float k = r * .28f;
      spark.reset();
      spark.moveTo(cx, cy - r);
      spark.lineTo(cx + k, cy - k);
      spark.lineTo(cx + r, cy);
      spark.lineTo(cx + k, cy + k);
      spark.lineTo(cx, cy + r);
      spark.lineTo(cx - k, cy + k);
      spark.lineTo(cx - r, cy);
      spark.lineTo(cx - k, cy - k);
      spark.close();
      c.drawPath(spark, paint);
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      float size = Math.min(getWidth(), getHeight());
      float cx = getWidth() / 2f, cy = getHeight() / 2f;
      c.drawCircle(cx, cy, size / 2f, org.thunderdog.challegram.tool.Paints.fillingPaint(me.vkryl.core.ColorUtils.alphaColor(lit ? 1f : .16f, accent)));
      int ink = lit ? 0xffffffff : accent;
      float u = size * .78f / 24f, ox = cx - 12 * u, oy = cy - 12 * u;
      android.graphics.Paint thin = org.thunderdog.challegram.tool.Paints.getProgressPaint(ink, 2f * u);
      c.drawLine(ox + 4 * u, oy + 15 * u, ox + 13 * u, oy + 15 * u, thin);
      c.drawLine(ox + 4 * u, oy + 19 * u, ox + 10 * u, oy + 19 * u, thin);
      c.drawLine(ox + 11 * u, oy + 11 * u, ox + 19 * u, oy + 3 * u, org.thunderdog.challegram.tool.Paints.getProgressPaint(ink, 2.2f * u));
      android.graphics.Paint fill = org.thunderdog.challegram.tool.Paints.fillingPaint(ink);
      drawSpark(c, ox + 6.5f * u, oy + 6.2f * u, 2.2f * u, fill);
      drawSpark(c, ox + 19f * u, oy + 13.1f * u, 2.1f * u, fill);
      if (loading) {
        float inset = Screen.dp(1.5f);
        android.graphics.RectF arc = new android.graphics.RectF(cx - size / 2f + inset, cy - size / 2f + inset, cx + size / 2f - inset, cy + size / 2f - inset);
        float angle = (android.os.SystemClock.uptimeMillis() % 900L) / 900f * 360f;
        c.drawArc(arc, angle, 100f, false, org.thunderdog.challegram.tool.Paints.getProgressPaint(lit ? 0xffffffff : accent, Screen.dp(2f)));
        invalidate();
      }
    }
  }

  /** (task: «просмотр медиа в ленте») the post's photos and videos in the viewer, from the first; an album as a whole */
  private void openMedia (Tgx101Gazeta.Post post) {
    openMedia(post, 0);
  }

  private int viewerIndex;

  private void openMedia (Tgx101Gazeta.Post post, int startIndex) {
    if (tapPausedAuto) {
      tapPausedAuto = false;
      return;
    }
    List<org.thunderdog.challegram.mediaview.data.MediaItem> items = new ArrayList<>();
    for (TdApi.Message m : post.messages) {
      if (!isVisual(m)) continue;
      // the post shows the video's own frame (fileOf: its thumbnail), so does the viewer — never the author's cover
      if (m.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR) org.thunderdog.challegram.mediaview.Tgx101VideoResume.skipCover(((TdApi.MessageVideo) m.content).video.video.id);
      org.thunderdog.challegram.mediaview.data.MediaItem item = org.thunderdog.challegram.mediaview.data.MediaItem.valueOf(context(), tdlib, m);
      if (item != null) items.add(item);
      // (user 2026-10-30 → 2026-12-11 «и журнал тоже», «везде одинаковый принцип»): the common opening rules (Tgx101InlineVideo)
      if (item != null && m.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR) {
        int videoId = ((TdApi.MessageVideo) m.content).video.video.id;
        Card heldCard = cardOf(post);
        org.thunderdog.challegram.mediaview.Tgx101InlineVideo.prepareOpen("gazeta", item, videoId, heldCard != null ? heldCard.player.heldFrame(videoId) : null);
      }
    }
    if (items.isEmpty()) {
      openInChannel(post);
      return;
    }
    org.thunderdog.challegram.mediaview.data.MediaStack stack = new org.thunderdog.challegram.mediaview.data.MediaStack(context(), tdlib);
    viewerIndex = Math.max(0, Math.min(items.size() - 1, startIndex));
    stack.set(viewerIndex, items);
    // (user 2026-10-28 «сворачивание — супер плавным, как везде»): the viewer flies out of the picture and back into it
    viewerPost = post;
    // (user 2026-10-29 «внутри плеера можно листать все медиа канала, как в каналах; при выходе — в газету на то же
    // место»): the viewer is the chat's — it loads the channel's photos and videos on both sides of these, as in the channel
    org.thunderdog.challegram.mediaview.MediaViewController.Args args = new org.thunderdog.challegram.mediaview.MediaViewController.Args(this,
      org.thunderdog.challegram.mediaview.MediaViewController.MODE_MESSAGES, this, null, null, stack);
    args.tgx101SetReverseMode(stack.getReverseModeHint(true));
    args.setFilter(new TdApi.SearchMessagesFilterPhotoAndVideo());
    args.setForceThumbs(true);
    org.thunderdog.challegram.mediaview.MediaViewController viewer = new org.thunderdog.challegram.mediaview.MediaViewController(context(), tdlib);
    viewer.setArguments(args);
    viewer.open();
  }

  /** the frame the post's video plays by itself in the feed now, or null */
  private @Nullable android.graphics.Bitmap feedFrame (Tgx101Gazeta.Post post, int fileId) {
    Card card = cardOf(post);
    String why;
    if (card == null) why = "no card on screen";
    else if (card.player.getVisibility() != View.VISIBLE) {
      // a video too big to play by itself in the feed: the post shows its own picture — the one the viewer opens on
      android.graphics.drawable.Drawable d = card.mediaImage.getDrawable();
      if (d instanceof android.graphics.drawable.BitmapDrawable) {
        android.graphics.Bitmap b = ((android.graphics.drawable.BitmapDrawable) d).getBitmap();
        if (b != null && !b.isRecycled()) return b;
      }
      why = "player hidden, the post's picture is " + (d != null ? d.getClass().getSimpleName() : "none");
    }
    else if (card.player.fileId != fileId) why = "player has file " + card.player.fileId + ", not " + fileId;
    else {
      android.graphics.Bitmap frame = card.player.receiver.tgx101CopyFrame(1280);
      if (frame != null) return frame;
      // the decoder's frame wasn't at hand: the picture the post shows, as it is on screen
      int w = card.player.getWidth(), h = card.player.getHeight();
      if (w > 0 && h > 0 && !card.player.receiver.needPlaceholder()) {
        try {
          float scale = Math.min(1f, 1280f / Math.max(w, h));
          android.graphics.Bitmap shot = android.graphics.Bitmap.createBitmap(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), android.graphics.Bitmap.Config.ARGB_8888);
          android.graphics.Canvas canvas = new android.graphics.Canvas(shot);
          canvas.scale(scale, scale);
          card.player.receiver.draw(canvas);
          return shot;
        } catch (Throwable t) {
          why = "snapshot failed: " + t;
        }
      } else {
        why = "player has no frame (" + w + "x" + h + ", placeholder " + card.player.receiver.needPlaceholder() + ")";
      }
    }
    org.thunderdog.challegram.Tgx101Diag.mark("gazeta viewer: no frame of the feed — " + why);
    return null;
  }

  private @Nullable Card cardOf (@Nullable Tgx101Gazeta.Post post) {
    if (post == null || list == null) return null;
    int i = posts.indexOf(post);
    if (i == -1) return null;
    RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(i);
    return holder != null && holder.itemView instanceof Card ? (Card) holder.itemView : null;
  }

  private @Nullable Tgx101Gazeta.Post viewerPost;
  private final org.thunderdog.challegram.mediaview.MediaViewThumbLocation viewerLocation = new org.thunderdog.challegram.mediaview.MediaViewThumbLocation();

  /** the card's picture the viewer opened from: the big one, or the thumbnail */
  @Nullable
  private View viewerTarget () {
    return viewerTarget(viewerIndex);
  }

  /** the picture of item {@code index} of the post in the viewer */
  @Nullable
  private View viewerTarget (int index) {
    if (viewerPost == null || list == null) return null;
    int i = posts.indexOf(viewerPost);
    if (i == -1) return null;
    RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(i);
    if (holder == null || !(holder.itemView instanceof Card)) return null;
    Card card = (Card) holder.itemView;
    if (card.media.getVisibility() == View.VISIBLE && card.mosaic.getVisibility() == View.VISIBLE) {
      int i2 = Math.min(card.mosaicCells.size() - 1, index);
      return i2 >= 0 ? card.mosaicCells.get(i2) : card.mediaImage;
    }
    if (card.media.getVisibility() == View.VISIBLE) return card.mediaImage;
    if (card.thumbWrap.getVisibility() == View.VISIBLE) return card.thumbImage;
    return null;
  }

  @Override
  public org.thunderdog.challegram.mediaview.MediaViewThumbLocation getTargetLocation (int indexInStack, org.thunderdog.challegram.mediaview.data.MediaItem item) {
    int inPost = indexInPost(item);
    if (inPost == -1) return null; // another post of the channel, swiped to in the viewer: no picture of it here
    View target = viewerTarget(inPost);
    if (target == null || target.getWidth() == 0) return null;
    int[] loc = new int[2];
    target.getLocationInWindow(loc);
    viewerLocation.set(loc[0], loc[1], loc[0] + target.getWidth(), loc[1] + target.getHeight());
    // (user's recording 2026-10-30 15:31): a tall video shown whole between blurred sides — the viewer flew into the whole
    // 5:4 frame over the sides and snapped narrower on its last frame; it lands on the video itself now
    Card tallCard = tallCardOf(target);
    if (tallCard != null) {
      int fit = Math.min(target.getWidth(), Math.round((float) target.getHeight() * tallCard.tallW / tallCard.tallH));
      int left = loc[0] + (target.getWidth() - fit) / 2;
      viewerLocation.set(left, loc[1], left + fit, loc[1] + target.getHeight());
    }
    // what the header or the screen's edge covers is cut off, as in a chat
    int[] listLoc = new int[2];
    list.getLocationInWindow(listLoc);
    int visibleTop = listLoc[1] + Size.getHeaderPortraitSize() + shelvesHeight() - shelvesShift();
    int clipTop = Math.max(0, visibleTop - loc[1]);
    int clipBottom = Math.max(0, loc[1] + target.getHeight() - (listLoc[1] + list.getHeight()));
    // (user 2026-10-29 «когда фото вышло за рамки контента газеты — пусть просто растворяется аккуратно, без этих съездов
    // вниз»): a picture partly under the header or past the screen's edge isn't flown into — the viewer dissolves
    if (clipTop + clipBottom > Screen.dp(4f)) {
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta viewer: the picture is " + (clipTop > 0 ? "under the header" : "past the bottom") + " — dissolves");
      return null;
    }
    viewerLocation.setClip(0, Math.min(clipTop, target.getHeight()), 0, Math.min(clipBottom, target.getHeight()));
    viewerLocation.setRoundings(isThumb(target) ? Screen.dp(8f) : 0);
    return viewerLocation;
  }

  private @Nullable Card tallCardOf (View target) {
    RecyclerView.ViewHolder holder = viewerPost != null ? list.findViewHolderForAdapterPosition(posts.indexOf(viewerPost)) : null;
    if (holder == null || !(holder.itemView instanceof Card)) return null;
    Card card = (Card) holder.itemView;
    return card.tallWhole && card.mediaImage == target && card.tallW > 0 && card.tallH > 0 ? card : null;
  }

  private boolean isThumb (View target) {
    RecyclerView.ViewHolder holder = viewerPost != null ? list.findViewHolderForAdapterPosition(posts.indexOf(viewerPost)) : null;
    return holder != null && holder.itemView instanceof Card && ((Card) holder.itemView).thumbImage == target;
  }

  @Override
  public void tgx101OnMediaFocused (int index, org.thunderdog.challegram.mediaview.data.MediaItem item) {
    int inPost = indexInPost(item);
    if (inPost != -1) viewerIndex = inPost;
  }

  /** the item's place among the opened post's pictures, -1 — not one of them (the viewer loads the channel's others) */
  private int indexInPost (@Nullable org.thunderdog.challegram.mediaview.data.MediaItem item) {
    if (viewerPost == null || item == null) return -1;
    int i = 0;
    for (TdApi.Message m : viewerPost.messages) {
      if (!isVisual(m)) continue;
      if (m.id == item.getSourceMessageId() && m.chatId == item.getSourceChatId()) return i;
      i++;
    }
    return -1;
  }

  @Override
  public void setMediaItemVisible (int index, org.thunderdog.challegram.mediaview.data.MediaItem item, boolean isVisible) {
    if (isVisible) UI.post(this::tgx101MatchStatusIcons, 350); // the viewer has put its own icons back by then
    // (user video 2026-10-28 16:4x: two of four album photos stayed blank after the viewer) the cell of THIS item — the one
    // being shown now had already moved on when an album was swiped through, so the hidden cell was never given back
    int inPost = indexInPost(item);
    View target = inPost != -1 ? viewerTarget(inPost) : null;
    // (user 2026-10-29 23:15 «если превью будет статично, а не восстанавливаться — будет нормально»): the feed's picture
    // stays where it is while the viewer shows it — emptied and given back, it blinked behind the viewer as it was pulled
    // and swiped through; the viewer flies from it and back onto it all the same
    if (target != null && target.getAlpha() != 1f) target.setAlpha(1f);
    // (user 2026-10-30 «там оно накладывается одно на другое»): a tall video between blurred sides — the post's own
    // playing frame showed under the viewer flying back, two pictures over each other. Its middle stays empty while the
    // viewer has it (the blurred sides stay), as in a channel's «Journal»
    Card tallCard = target != null ? tallCardOf(target) : null;
    if (tallCard != null) {
      float a = isVisible ? 1f : 0f;
      tallCard.mediaImage.setAlpha(a);
      tallCard.player.setAlpha(a);
    }
    // (user recording 2026-10-29 22:56: the viewer swiped on to another post's video and closed — the album's first cell
    // stayed empty): whenever a picture comes back, every picture of the opened post is shown again
    if (isVisible && viewerPost != null) {
      int count = 0;
      for (TdApi.Message m : viewerPost.messages) if (isVisual(m)) count++;
      for (int i = 0; i < count; i++) {
        View cell = viewerTarget(i);
        if (cell != null && cell.getAlpha() != 1f) cell.setAlpha(1f);
        Card c = cell != null ? tallCardOf(cell) : null;
        if (c != null) c.player.setAlpha(1f);
      }
    }
  }

  /** the post's topic by Telegram's AI: its summary's key words (with the post's own most repeated ones) */
  private void hideTopicOf (Tgx101Gazeta.Post post) {
    TdApi.Message main = post.main();
    TdApi.FormattedText text = Td.textOrCaption(main.content);
    if (text == null) return;
    String pack = Lang.packId();
    String to = pack != null && pack.length() >= 2 ? pack.substring(0, 2) : "";
    UI.showToast(R.string.Tgx101GazetaTopicThinking, android.widget.Toast.LENGTH_SHORT);
    org.thunderdog.challegram.data.Tgx101OwnAi.send(tdlib, new TdApi.SummarizeMessage(main.chatId, main.id, to, ""), (summary, error) -> UI.post(() -> {
      if (isDestroyed()) return;
      // the summary's words first; without a summary (a short post) — the post's own
      java.util.Set<String> fromSummary = Tgx101Gazeta.stems(summary != null ? summary.text : null);
      java.util.Set<String> fromPost = Tgx101Gazeta.stems(text.text);
      List<String> keys = new ArrayList<>();
      for (String stem : fromSummary) if (fromPost.contains(stem) && keys.size() < 8) keys.add(stem);
      for (String stem : fromSummary) if (!keys.contains(stem) && keys.size() < 8) keys.add(stem);
      for (String stem : fromPost) if (!keys.contains(stem) && keys.size() < 6) keys.add(stem);
      if (keys.size() < 2) {
        UI.showToast(R.string.Tgx101GazetaTopicTooShort, android.widget.Toast.LENGTH_SHORT);
        return;
      }
      String title = summary != null && !Td.isEmpty(summary) ? summary.text : text.text;
      title = title.replace('\n', ' ').trim();
      if (title.length() > 60) title = title.substring(0, 60).trim() + "…";
      Tgx101Gazeta.addTopic(tdlib, title, keys);
      int removed = 0;
      for (int i = posts.size() - 1; i >= 0; i--) {
        if (Tgx101Gazeta.hiddenTopic(tdlib, posts.get(i).main()) != null) {
          posts.remove(i);
          removed++;
        }
      }
      adapter.notifyDataSetChanged();
      UI.showToast(Lang.getString(R.string.Tgx101GazetaTopicHidden, removed), android.widget.Toast.LENGTH_SHORT);
    }));
  }

  // the post's comments, as its «Leave a comment» bar in the channel opens them
  private void openComments (Tgx101Gazeta.Post post) {
    TdApi.Message main = post.main();
    tdlib.send(new TdApi.GetMessageThread(main.chatId, main.id), (thread, error) -> UI.post(() -> {
      if (isDestroyed()) return;
      if (thread == null) {
        if (error != null) UI.showError(error);
        return;
      }
      org.thunderdog.challegram.data.ThreadInfo info = org.thunderdog.challegram.data.ThreadInfo.openedFromChat(tdlib, thread, main.chatId);
      tdlib.ui().openChat(this, thread.chatId, new org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters().keepStack().messageThread(info));
    }));
  }

  private void openInChannel (Tgx101Gazeta.Post post) {
    tdlib.ui().openChat(this, post.chatId, new org.thunderdog.challegram.telegram.TdlibUi.ChatOpenParameters().keepStack()
      .highlightMessage(new MessageId(post.chatId, post.main().id)).ensureHighlightAvailable());
  }

  /** (user 2026-10-28 «сворачивание — супер плавно, как везде»): the next change of a card's height glides */
  // (user video 2026-10-29 12:26 «Прочитать полностью — анимация отсутствует»): a transition over the list doesn't move
  // what changes inside a card, the post jumped open in one frame. The card now grows from its folded height to the full
  // one, the text below the fold coming into view as it opens
  private void tgx101Unfold (View card, Runnable change) {
    int from = card.getHeight();
    change.run();
    if (from <= 0 || card.getWidth() <= 0) return;
    card.measure(View.MeasureSpec.makeMeasureSpec(card.getWidth(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
    int to = card.getMeasuredHeight();
    if (to <= from) return;
    ViewGroup.LayoutParams params = card.getLayoutParams();
    if (params == null) return;
    params.height = from;
    card.setLayoutParams(params);
    android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofInt(from, to);
    animator.setDuration(Math.min(420, 200 + (to - from) / Math.max(1, Screen.dp(4f))));
    animator.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
    animator.addUpdateListener(a -> {
      params.height = (int) a.getAnimatedValue();
      card.requestLayout();
    });
    animator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator a) {
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        card.requestLayout();
      }
    });
    animator.start();
  }

  private void smoothly () {
    if (list != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
      android.transition.AutoTransition t = new android.transition.AutoTransition();
      t.setDuration(260);
      t.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
      android.transition.TransitionManager.beginDelayedTransition(list, t);
    }
  }

  private void rebindPost (Tgx101Gazeta.Post post) {
    smoothly();
    int i = posts.indexOf(post);
    if (i != -1) adapter.notifyItemChanged(i);
  }

  // a tap on a reaction puts it or takes it off, as under the post in the channel
  private void toggleReaction (Tgx101Gazeta.Post post, TdApi.Message main, TdApi.MessageReaction r) {
    TdApi.Function<TdApi.Ok> request = r.isChosen
      ? new TdApi.RemoveMessageReaction(main.chatId, main.id, r.type)
      : new TdApi.AddMessageReaction(main.chatId, main.id, r.type, false, true);
    tdlib.send(request, (ok, error) -> {
      if (error != null) {
        UI.post(() -> UI.showError(error));
        return;
      }
      tdlib.send(new TdApi.GetMessage(main.chatId, main.id), (fresh, e2) -> {
        if (fresh == null) return;
        UI.post(() -> {
          if (isDestroyed()) return;
          int at = post.messages.indexOf(main);
          if (at != -1) post.messages.set(at, fresh);
          rebindPost(post);
        });
      });
    });
  }

  private void toggleShort (Tgx101Gazeta.Post post) {
    if (post.summaryShown) {
      post.summaryShown = false;
      rebindPost(post);
      return;
    }
    if (post.summary != null) {
      post.summaryShown = true;
      rebindPost(post);
      return;
    }
    if (post.summaryLoading) return;
    post.summaryLoading = true;
    rebindPost(post);
    TdApi.Message main = post.main();
    String pack = Lang.packId();
    String to = pack != null && pack.length() >= 2 ? pack.substring(0, 2) : "";
    org.thunderdog.challegram.data.Tgx101OwnAi.send(tdlib, new TdApi.SummarizeMessage(main.chatId, main.id, to, ""), (result, error) -> UI.post(() -> {
      post.summaryLoading = false;
      if (result != null) {
        post.summary = result;
        post.summaryShown = true;
      } else if (error != null) {
        UI.showError(error);
      }
      if (!isDestroyed()) rebindPost(post);
    }));
  }

  private static final float STICKER_SIZE = 160f;
  /** the largest video that plays by itself in the feed — a bigger one waits for a tap, as files over the autoload size */
  private static final long INLINE_MAX_BYTES = 20L * 1024 * 1024;

  private final java.util.HashSet<Long> tgx101AutoplayLogged = new java.util.HashSet<>();

  private boolean Tgx101ChatMediaAutoplay (long chatId) {
    boolean play = org.thunderdog.challegram.data.Tgx101ChatMedia.autoplay(tdlib, chatId);
    // (user 2026-10-30 18:46 «видео играют сами, даже если автовоспроизведение выключено»): a channel whose videos
    // mustn't load by itself doesn't play them in the feed either; why a channel plays goes to the log once
    Boolean load = org.thunderdog.challegram.data.Tgx101ChatMedia.download(tdlib, chatId, org.thunderdog.challegram.telegram.TdlibFilesManager.DOWNLOAD_FLAG_VIDEO, 1);
    if (Boolean.FALSE.equals(load)) play = false;
    if (tgx101AutoplayLogged.add(chatId)) {
      org.thunderdog.challegram.Tgx101Diag.mark("gazeta: chat " + chatId + " autoplay " + play + " — own " + org.thunderdog.challegram.data.Tgx101ChatMedia.autoplayOf(tdlib, chatId) +
        ", mode " + org.thunderdog.challegram.data.Tgx101ChatMedia.autoplayMode() + ", video load " + load);
    }
    return play;
  }

  @Nullable
  private static TdApi.File tgx101FileOf (TdApi.Message m) {
    if (m.content.getConstructor() == TdApi.MessageAnimation.CONSTRUCTOR) return ((TdApi.MessageAnimation) m.content).animation.animation;
    if (m.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR) return ((TdApi.MessageVideo) m.content).video.video;
    return null;
  }

  @Nullable
  private org.thunderdog.challegram.loader.gif.GifFile inlineFile (TdApi.Message m) {
    org.thunderdog.challegram.loader.gif.GifFile file = null;
    if (m.content.getConstructor() == TdApi.MessageAnimation.CONSTRUCTOR) {
      file = new org.thunderdog.challegram.loader.gif.GifFile(tdlib, ((TdApi.MessageAnimation) m.content).animation);
    } else if (m.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR) {
      TdApi.Video video = ((TdApi.MessageVideo) m.content).video;
      long size = Math.max(video.video.size, video.video.expectedSize);
      if (size > 0 && size <= INLINE_MAX_BYTES) file = new org.thunderdog.challegram.loader.gif.GifFile(tdlib, video.video, org.thunderdog.challegram.loader.gif.GifFile.TYPE_MPEG4);
    }
    if (file != null) file.setScaleType(org.thunderdog.challegram.loader.gif.GifFile.CENTER_CROP);
    return file;
  }

  /** The bar left of the channel's photo — drawn as a quote's line: 1.5 dp, round ends */
  private static final class QuoteBar extends View {
    private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.RectF rect = new android.graphics.RectF();

    QuoteBar (Context context) {
      super(context);
    }

    void setColor (int color) {
      if (paint.getColor() != color) {
        paint.setColor(color);
        invalidate();
      }
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      rect.set(0, 0, getWidth(), getHeight());
      c.drawRoundRect(rect, getWidth() / 2f, getWidth() / 2f, paint);
    }
  }

  /** A video or GIF of the feed playing by itself, without sound, over its cover; it plays while on screen */
  private static final class InlinePlayer extends View {
    private final org.thunderdog.challegram.loader.gif.GifReceiver receiver;
    private int fileId;

    InlinePlayer (Context context) {
      super(context);
      receiver = new org.thunderdog.challegram.loader.gif.GifReceiver(this);
    }

    void setFile (@Nullable org.thunderdog.challegram.loader.gif.GifFile file) {
      int id = file != null ? file.getFileId() : 0;
      if (id == fileId) return;
      fileId = id;
      hold.reset(); // another post's video: a frame kept for the old one is not its picture
      receiver.requestFile(file);
    }

    /** a video of the post that doesn't play here: nothing is loaded, only the viewer's frame may stand over the cover */
    void setStillFile (int videoFileId) {
      if (videoFileId == fileId && receiver.getCurrentFile() == null) return;
      fileId = videoFileId;
      hold.reset();
      receiver.requestFile(null);
    }

    @Override
    protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
      super.onLayout(changed, left, top, right, bottom);
      receiver.setBounds(0, 0, getWidth(), getHeight());
    }

    @Override
    protected void onAttachedToWindow () {
      super.onAttachedToWindow();
      receiver.attach();
    }

    @Override
    protected void onDetachedFromWindow () {
      super.onDetachedFromWindow();
      receiver.detach();
    }

    // the common rules of a video shown by itself in a list (mediaview.Tgx101InlineVideo), the same as a chat's bubble:
    // after the viewer closed into the post, its last frame stands here until the post's own video is there, for good if
    // it doesn't play by itself
    private final org.thunderdog.challegram.mediaview.Tgx101InlineVideo.Hold hold = new org.thunderdog.challegram.mediaview.Tgx101InlineVideo.Hold("gazeta post");

    /** the viewer's last frame this post stands on for this video, or null */
    @Nullable android.graphics.Bitmap heldFrame (int forFileId) {
      return hold.heldFrame(forFileId);
    }

    @Override
    protected void onDraw (android.graphics.Canvas c) {
      long frameNo = receiver.needPlaceholder() ? org.thunderdog.challegram.mediaview.Tgx101InlineVideo.NO_FRAME : receiver.tgx101FrameNo();
      android.graphics.Bitmap frame = hold.update(fileId, frameNo);
      if (frame == null) {
        if (frameNo != org.thunderdog.challegram.mediaview.Tgx101InlineVideo.NO_FRAME) receiver.draw(c); // until the first frame the cover under it shows
        return;
      }
      org.thunderdog.challegram.loader.gif.GifFile file = receiver.getCurrentFile();
      boolean fit = file != null && file.getScaleType() == org.thunderdog.challegram.loader.gif.GifFile.FIT_CENTER;
      org.thunderdog.challegram.mediaview.Tgx101InlineVideo.draw(c, frame, 0, 0, getWidth(), getHeight(), fit);
      if (hold.needsRedraw()) postInvalidateDelayed(32);
    }
  }

  private static boolean isVisual (TdApi.Message m) {
    switch (m.content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
      case TdApi.MessageAnimation.CONSTRUCTOR:
        return true;
    }
    return false;
  }

  private static boolean isVideo (TdApi.Message m) {
    return m.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR || m.content.getConstructor() == TdApi.MessageAnimation.CONSTRUCTOR;
  }

  private static int[] sizeOf (TdApi.Message m) {
    switch (m.content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR: {
        TdApi.PhotoSize[] sizes = ((TdApi.MessagePhoto) m.content).photo.sizes;
        if (sizes.length > 0) return new int[] {sizes[sizes.length - 1].width, sizes[sizes.length - 1].height};
        break;
      }
      case TdApi.MessageVideo.CONSTRUCTOR: {
        TdApi.Video v = ((TdApi.MessageVideo) m.content).video;
        return new int[] {v.width, v.height};
      }
      case TdApi.MessageAnimation.CONSTRUCTOR: {
        TdApi.Animation a = ((TdApi.MessageAnimation) m.content).animation;
        return new int[] {a.width, a.height};
      }
    }
    return new int[] {0, 0};
  }

  @Nullable
  private static String durationOf (TdApi.Message m) {
    if (m.content.getConstructor() == TdApi.MessageVideo.CONSTRUCTOR) {
      return Strings.buildDuration(((TdApi.MessageVideo) m.content).video.duration);
    }
    if (m.content.getConstructor() == TdApi.MessageAnimation.CONSTRUCTOR) {
      return "GIF";
    }
    return null;
  }

  @Nullable
  private static TdApi.Minithumbnail minithumbnailOf (TdApi.Message m) {
    switch (m.content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR:
        return ((TdApi.MessagePhoto) m.content).photo.minithumbnail;
      case TdApi.MessageVideo.CONSTRUCTOR:
        return ((TdApi.MessageVideo) m.content).video.minithumbnail;
      case TdApi.MessageAnimation.CONSTRUCTOR:
        return ((TdApi.MessageAnimation) m.content).animation.minithumbnail;
    }
    return null;
  }

  /** the smallest photo size that still fills the width; for a video — its cover */
  @Nullable
  private static TdApi.File fileOf (TdApi.Message m, int width) {
    switch (m.content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR: {
        TdApi.PhotoSize[] sizes = ((TdApi.MessagePhoto) m.content).photo.sizes;
        TdApi.PhotoSize best = null;
        for (TdApi.PhotoSize size : sizes) {
          if (best == null || (best.width < width && size.width > best.width) || (size.width >= width && size.width < best.width)) best = size;
        }
        return best != null ? best.photo : null;
      }
      case TdApi.MessageVideo.CONSTRUCTOR: {
        TdApi.Thumbnail t = ((TdApi.MessageVideo) m.content).video.thumbnail;
        return t != null ? t.file : null;
      }
      case TdApi.MessageAnimation.CONSTRUCTOR: {
        TdApi.Thumbnail t = ((TdApi.MessageAnimation) m.content).animation.thumbnail;
        return t != null && t.format.getConstructor() != TdApi.ThumbnailFormatMpeg4.CONSTRUCTOR ? t.file : null;
      }
    }
    return null;
  }

  /** a post with no text: what it is, in a word */
  private static String describe (TdApi.Message m) {
    switch (m.content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
      case TdApi.MessageAnimation.CONSTRUCTOR:
        return "";
      case TdApi.MessagePoll.CONSTRUCTOR:
        return "📊 " + ((TdApi.MessagePoll) m.content).poll.question.text;
      case TdApi.MessageDocument.CONSTRUCTOR:
        return "📄 " + ((TdApi.MessageDocument) m.content).document.fileName;
      case TdApi.MessageAudio.CONSTRUCTOR: {
        TdApi.Audio a = ((TdApi.MessageAudio) m.content).audio;
        return "🎵 " + (a.performer.isEmpty() ? a.title : a.performer + " — " + a.title);
      }
      case TdApi.MessageVoiceNote.CONSTRUCTOR:
        return "🎤 " + Lang.getString(R.string.Tgx101GazetaVoice);
      case TdApi.MessageVideoNote.CONSTRUCTOR:
        return "⏺ " + Lang.getString(R.string.Tgx101GazetaVideoNote);
      case TdApi.MessageSticker.CONSTRUCTOR:
        return ""; // the sticker itself is drawn
      case TdApi.MessageLocation.CONSTRUCTOR:
      case TdApi.MessageVenue.CONSTRUCTOR:
        return "📍";
    }
    return "";
  }
}
