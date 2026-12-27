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
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.core.ColorUtils;

/**
 * TGx101 (user 2026-12-22, approved mockup «Разгрузка настроек» А): everything that changes how the app looks, on one live
 * picture. A tap on a part of the picture opens the choices of that part, and each choice is a picture too — the very same
 * drawing with that one value put in, so what a card shows is what the big picture turns into.
 */
public final class Tgx101Look {
  private Tgx101Look () { }

  public static final int SCENE_LIST = 0, SCENE_CHAT = 1, SCENE_CHANNEL = 2, SCENE_CALL = 3;
  private static final int SCENE_VIEWER = 4, SCENE_GROUP = 5; // not tabs of the picture
  public static final int[] TABS = {R.string.Tgx101LookTabList, R.string.Tgx101LookTabChat, R.string.Tgx101LookTabChannel, R.string.Tgx101LookTabCall};

  /** one setting: its choices and the part of the picture that shows it (in the picture's own units) */
  public static final class Item {
    public final int id, title, scene;
    public final int[] values, names;
    final RectF crop;
    /** read once at start: the restart is offered when the choices close */
    public final boolean restart;

    Item (int id, int title, int scene, int[] values, int[] names, float l, float t, float r, float b, boolean restart) {
      this.id = id;
      this.title = title;
      this.scene = scene;
      this.values = values;
      this.names = names;
      this.crop = new RectF(l, t, r, b);
      this.restart = restart;
    }
  }

  private static final int[] OFF_ON = {0, 1};
  private static final int[] SHOW_HIDE = {R.string.Tgx101LookShow, R.string.Tgx101LookHide};
  private static final int[] SHOWN_VALUES = {1, 0};

  private static final Item[] ITEMS = {
    new Item(R.id.btn_tgx101StoriesMode, R.string.Tgx101StoriesMode, SCENE_LIST, new int[] {Tgx101Stories.MODE_HEADER, Tgx101Stories.MODE_RINGS}, new int[] {R.string.Tgx101StoriesModeHeader, R.string.Tgx101StoriesModeRings}, 0, 0, 230, 116, true),
    new Item(R.id.btn_tgx101ChatsFlat, R.string.Tgx101SectionChatList, SCENE_LIST, OFF_ON, new int[] {R.string.Tgx101LookLines, R.string.Tgx101LookNoLines}, 0, 52, 340, 180, false),
    new Item(R.id.btn_tgx101ChatsTags, R.string.Tgx101ChatsTags, SCENE_LIST, SHOWN_VALUES, SHOW_HIDE, 0, 108, 220, 228, false),
    new Item(R.id.btn_tgx101HideCompose, R.string.Tgx101LookCompose, SCENE_LIST, OFF_ON, SHOW_HIDE, 150, 302, 340, 406, true),
    new Item(R.id.btn_tgx101NavCapsule, R.string.Tgx101LookNav, SCENE_LIST, OFF_ON, new int[] {R.string.Tgx101LookNavSide, R.string.Tgx101LookNavBottom}, 0, 0, 340, 430, true),
    new Item(R.id.btn_tgx101SolidControls, R.string.Tgx101LookGlass, SCENE_LIST, OFF_ON, new int[] {R.string.Tgx101LookGlassOn, R.string.Tgx101LookGlassOff}, 0, 310, 200, 414, false),
    new Item(R.id.btn_tgx101NavBarColor, R.string.Tgx101NavBarColor, SCENE_CHAT, new int[] {2, 1, 0}, new int[] {R.string.Tgx101NavBarClear, R.string.Tgx101NavBarField, R.string.Tgx101NavBarStandard}, 0, 350, 120, 430, false),

    new Item(R.id.btn_tgx101PinnedHeader, R.string.Tgx101LookPin, SCENE_CHAT, OFF_ON, new int[] {R.string.Tgx101LookPinPlain, R.string.Tgx101LookPinHeader}, 0, 0, 210, 100, false),
    new Item(R.id.btn_tgx101MessageOnline, R.string.Tgx101MessageOnline, SCENE_CHAT, SHOWN_VALUES, SHOW_HIDE, 0, 78, 130, 148, false),
    new Item(R.id.btn_tgx101DeleteStyle, R.string.Tgx101DeleteStyle, SCENE_CHAT, new int[] {Settings.TGX101_DELETE_DISSOLVE, Settings.TGX101_DELETE_SAND, Settings.TGX101_DELETE_NONE}, new int[] {R.string.Tgx101DeleteDissolve, R.string.Tgx101DeleteSand, R.string.Tgx101DeleteNone}, 222, 90, 340, 174, false),
    new Item(R.id.btn_tgx101MessageMenuBlocks, R.string.Tgx101MessageMenuView, SCENE_CHAT, new int[] {1, 0}, new int[] {R.string.Tgx101MessageMenuViewBlocks, R.string.Tgx101MessageMenuViewList}, 60, 172, 340, 356, false),
    new Item(R.id.btn_tgx101MessageMenuHand, R.string.Tgx101MessageMenuHand, SCENE_CHAT, new int[] {1, 0}, new int[] {R.string.Tgx101MessageMenuHandLeft, R.string.Tgx101MessageMenuHandRight}, 0, 172, 340, 356, false),
    new Item(R.id.btn_tgx101ViewerBar, R.string.Tgx101LookViewer, SCENE_VIEWER, OFF_ON, new int[] {R.string.Tgx101LookViewerPanel, R.string.Tgx101ViewerBar}, 0, 0, 340, 200, false),
    new Item(R.id.btn_tgx101MediaDots, R.string.Tgx101MediaDots, SCENE_CHAT, new int[] {Settings.TGX101_MEDIA_DOTS_ON, Settings.TGX101_MEDIA_DOTS_HIDDEN, Settings.TGX101_MEDIA_DOTS_OFF}, new int[] {R.string.Tgx101MediaDotsOn, R.string.Tgx101MediaDotsHidden, R.string.Tgx101MediaDotsOff}, 6, 176, 126, 272, false),
    new Item(R.id.btn_tgx101FloatingInput, R.string.Tgx101InputStyle, SCENE_CHAT, new int[] {1, 0}, new int[] {R.string.Tgx101InputStyleFloating, R.string.Tgx101InputStyleFlat}, 0, 330, 200, 414, true),
    new Item(R.id.btn_tgx101HideInputCamera, R.string.Tgx101LookCamera, SCENE_CHAT, OFF_ON, new int[] {R.string.Tgx101LookCameraField, R.string.Tgx101LookCameraClip}, 170, 340, 340, 414, false),
    new Item(R.id.btn_tgx101VoiceAnim, R.string.Tgx101VoiceAnim, SCENE_CHAT, new int[] {Settings.TGX101_VOICE_ANIM_WAVE, Settings.TGX101_VOICE_ANIM_STANDARD}, new int[] {R.string.Tgx101VoiceAnimWave, R.string.Tgx101VoiceAnimStandard}, 0, 340, 220, 414, false),
    new Item(R.id.btn_tgx101SendLook, R.string.Tgx101SendLook, SCENE_CHAT, new int[] {Settings.TGX101_SEND_FEATHER, Settings.TGX101_SEND_PLANE}, new int[] {R.string.Tgx101SendFeather, R.string.Tgx101SendPlane}, 170, 340, 340, 414, false),
    new Item(R.id.btn_bigEmojiSize, R.string.BigEmojiSize, SCENE_CHAT, new int[] {60, 80, 100, 125, 0}, new int[] {R.string.BigEmojiSize60, R.string.BigEmojiSize80, R.string.BigEmojiSize100, R.string.BigEmojiSize125, R.string.BigEmojiSizeOff}, 230, 90, 340, 174, false),
    new Item(R.id.btn_tgx101TextWeight, R.string.Tgx101TextWeight, SCENE_CHAT, new int[] {Settings.TEXT_WEIGHT_NORMAL, Settings.TEXT_WEIGHT_SLIGHTLY_BOLDER, Settings.TEXT_WEIGHT_SEMIBOLD}, new int[] {R.string.Tgx101TextWeightNormal, R.string.Tgx101TextWeightSlightlyBolder, R.string.Tgx101TextWeightSemibold}, 30, 82, 160, 130, true),

    new Item(R.id.btn_tgx101TopicTabs, R.string.Tgx101TopicsView, SCENE_GROUP, new int[] {1, 0}, new int[] {R.string.Tgx101TopicsViewTabs, R.string.Tgx101TopicsViewList}, 0, 0, 340, 256, false),

    new Item(R.id.btn_tgx101HideChannelReactions, R.string.Tgx101LookReactions, SCENE_CHANNEL, OFF_ON, SHOW_HIDE, 0, 100, 240, 210, false),
    new Item(R.id.btn_tgx101HideAllReactions, R.string.Tgx101LookReactionsAll, SCENE_CHAT, OFF_ON, SHOW_HIDE, 0, 82, 170, 150, false),
    new Item(R.id.btn_showCommentsButton, R.string.Tgx101LookComments, SCENE_CHANNEL, SHOWN_VALUES, SHOW_HIDE, 0, 130, 240, 236, false),
    new Item(R.id.btn_separateChannelPosts, R.string.Tgx101LookPosts, SCENE_CHANNEL, new int[] {1, 0}, new int[] {R.string.Tgx101LookPostsApart, R.string.Tgx101LookPostsClose}, 0, 160, 340, 330, false),
    new Item(R.id.btn_tgx101HideSponsored, R.string.Tgx101LookAds, SCENE_CHANNEL, OFF_ON, SHOW_HIDE, 0, 270, 300, 380, false),
    new Item(R.id.btn_showChannelMuteButton, R.string.ShowChannelMuteButton, SCENE_CHANNEL, SHOWN_VALUES, SHOW_HIDE, 0, 330, 340, 430, false),
    new Item(R.id.btn_tgx101HideJoin, R.string.Tgx101LookJoin, SCENE_CHANNEL, OFF_ON, SHOW_HIDE, 0, 330, 340, 430, false),
    new Item(R.id.btn_tgx101HideDirect, R.string.Tgx101LookDirect, SCENE_CHANNEL, OFF_ON, SHOW_HIDE, 0, 330, 340, 430, false),

    new Item(R.id.btn_tgx101CallPattern, R.string.Tgx101CallPattern, SCENE_CALL, new int[] {Settings.CALL_PATTERN_FEATHERS, Settings.CALL_PATTERN_NONE}, SHOW_HIDE, 20, 90, 320, 420, false),
    new Item(R.id.btn_tgx101CallTheme, R.string.Tgx101CallTheme, SCENE_CALL, new int[] {Settings.CALL_THEME_AUTO, Settings.CALL_THEME_DARK, Settings.CALL_THEME_LIGHT}, new int[] {R.string.Tgx101CallThemeAuto, R.string.Tgx101CallThemeDark, R.string.Tgx101CallThemeLight}, 20, 90, 320, 420, false),
    new Item(R.id.btn_tgx101CallNameColor, R.string.Tgx101CallNameColor, SCENE_CALL, new int[] {1, 0}, new int[] {R.string.Tgx101CallNameColorOn, R.string.Tgx101CallNameColorOff}, 20, 90, 320, 420, false),
    new Item(R.id.btn_tgx101CallPhoto, R.string.Tgx101CallPhoto, SCENE_CALL, new int[] {Settings.CALL_PHOTO_CIRCLE, Settings.CALL_PHOTO_FULL_SCREEN, Settings.CALL_PHOTO_NONE}, new int[] {R.string.Tgx101CallPhotoCircle, R.string.Tgx101LookCallFull, R.string.Tgx101CallPhotoNone}, 60, 96, 280, 330, false),
    new Item(R.id.btn_tgx101CallCard, R.string.Tgx101CallCard, SCENE_CALL, new int[] {Settings.CALL_CARD_AUTO, Settings.CALL_CARD_SYSTEM, Settings.CALL_CARD_OWN}, new int[] {R.string.Tgx101CallCardAuto, R.string.Tgx101CallCardSystem, R.string.Tgx101CallCardOwn}, 0, 0, 340, 100, false),
  };

  /** the rows a part of the picture has besides its choices: they open a screen or a list of their own */
  private static final int[] NONE = {};

  /** a part of the picture to tap */
  static final class Region {
    final int scene;
    final int[] items, actions;
    final RectF rect;

    Region (int scene, float l, float t, float r, float b, int[] items, int[] actions) {
      this.scene = scene;
      this.rect = new RectF(l, t, r, b);
      this.items = items;
      this.actions = actions;
    }
  }

  private static List<Region> regions (int scene, State s) {
    List<Region> out = new ArrayList<>();
    if (scene == SCENE_LIST) {
      boolean bottom = s.get(R.id.btn_tgx101NavCapsule) != 0;
      int[] nav = {R.id.btn_tgx101NavCapsule, R.id.btn_tgx101SolidControls};
      int[] navActions = {R.id.btn_tgx101CapsuleTabs};
      if (bottom) {
        out.add(new Region(scene, 4, 360, 336, 406, nav, navActions));
      } else {
        out.add(new Region(scene, 4, 4, 46, 46, nav, NONE));
      }
      out.add(new Region(scene, bottom ? 4 : 50, 4, 336, 46, new int[] {R.id.btn_tgx101StoriesMode}, new int[] {R.id.btn_tgx101StoriesFolders}));
      out.add(new Region(scene, 280, bottom ? 304 : 352, 332, bottom ? 356 : 404, new int[] {R.id.btn_tgx101HideCompose}, NONE));
      out.add(new Region(scene, 4, 52, 336, 298, new int[] {R.id.btn_tgx101ChatsFlat, R.id.btn_tgx101ChatsTags}, NONE));
    } else if (scene == SCENE_CHAT) {
      boolean left = s.get(R.id.btn_tgx101MessageMenuHand) != 0;
      out.add(new Region(scene, 4, 48, 336, 80, new int[] {R.id.btn_tgx101PinnedHeader}, NONE));
      out.add(new Region(scene, 4, 84, 336, 168, new int[] {R.id.btn_tgx101MessageOnline, R.id.btn_tgx101HideAllReactions, R.id.btn_tgx101DeleteStyle}, NONE)); // (user 2026-12-22): the emoji size is in «Text» only
      out.add(new Region(scene, left ? 8 : 162, 174, left ? 178 : 332, 354, new int[] {R.id.btn_tgx101MessageMenuBlocks, R.id.btn_tgx101MessageMenuHand}, new int[] {R.id.btn_tgx101MessageMenuBlockIcons}));
      out.add(new Region(scene, left ? 210 : 8, 176, left ? 332 : 130, 272, new int[] {R.id.btn_tgx101ViewerBar, R.id.btn_tgx101MediaDots}, NONE));
      out.add(new Region(scene, 4, 362, 336, 410, new int[] {R.id.btn_tgx101FloatingInput, R.id.btn_tgx101SendLook, R.id.btn_tgx101HideInputCamera, R.id.btn_tgx101VoiceAnim}, NONE));
      out.add(new Region(scene, 4, 412, 336, 429, new int[] {R.id.btn_tgx101NavBarColor}, NONE));
    } else if (scene == SCENE_CHANNEL) {
      out.add(new Region(scene, 4, 52, 336, 222, new int[] {R.id.btn_tgx101HideChannelReactions, R.id.btn_showCommentsButton}, NONE));
      out.add(new Region(scene, 4, 226, 336, 290, new int[] {R.id.btn_separateChannelPosts}, NONE));
      out.add(new Region(scene, 4, 294, 336, 368, new int[] {R.id.btn_tgx101HideSponsored}, NONE));
      out.add(new Region(scene, 4, 372, 336, 410, new int[] {R.id.btn_showChannelMuteButton, R.id.btn_tgx101HideJoin, R.id.btn_tgx101HideDirect}, NONE));
    } else if (scene == SCENE_CALL) {
      out.add(new Region(scene, 4, 6, 336, 78, new int[] {R.id.btn_tgx101CallCard}, NONE));
      // (user 2026-12-23): the photo has a part of its own, the ground around it — the feathers, the theme and the colour. A photo
      // on the whole screen covers the ground
      boolean full = s.get(R.id.btn_tgx101CallPhoto) == Settings.CALL_PHOTO_FULL_SCREEN;
      if (!full) out.add(new Region(scene, 100, 106, 240, 246, new int[] {R.id.btn_tgx101CallPhoto}, NONE));
      out.add(new Region(scene, 4, 84, 336, 426, full ? new int[] {R.id.btn_tgx101CallPhoto} : new int[] {R.id.btn_tgx101CallPattern, R.id.btn_tgx101CallTheme, R.id.btn_tgx101CallNameColor}, NONE));
    }
    return out;
  }

  /** a row under the choices, 0 — not one */
  static int actionTitle (int id) {
    return id == R.id.btn_tgx101StoriesFolders ? R.string.Tgx101StoriesFolders : id == R.id.btn_tgx101CapsuleTabs ? R.string.Tgx101CapsuleTabs
      : id == R.id.btn_tgx101MessageMenuBlockIcons ? R.string.Tgx101MessageMenuBlockIcons : 0;
  }

  static final int[] ACTIONS = {R.id.btn_tgx101StoriesFolders, R.id.btn_tgx101CapsuleTabs, R.id.btn_tgx101MessageMenuBlockIcons};

  public static Item item (int id) {
    for (Item i : ITEMS) if (i.id == id) return i;
    return null;
  }

  public static Item[] items () {
    return ITEMS.clone();
  }

  /** the tab a setting is on: the photo viewer is opened from the chat */
  public static int tabOf (int id) {
    if (id == R.id.btn_tgx101StoriesFolders || id == R.id.btn_tgx101CapsuleTabs) return SCENE_LIST;
    Item i = item(id);
    return i == null || i.scene == SCENE_VIEWER || i.scene == SCENE_GROUP ? SCENE_CHAT : i.scene;
  }

  // Values

  public static int value (int id) {
    Settings s = Settings.instance();
    if (id == R.id.btn_tgx101StoriesMode) return Tgx101Stories.mode() == Tgx101Stories.MODE_RINGS ? Tgx101Stories.MODE_RINGS : Tgx101Stories.MODE_HEADER;
    if (id == R.id.btn_tgx101ChatsFlat) return s.tgx101ChatListFlat() ? 1 : 0;
    if (id == R.id.btn_tgx101ChatsTags) return s.tgx101ChatFolderTags() ? 1 : 0;
    if (id == R.id.btn_tgx101HideCompose) return s.tgx101HideCompose() ? 1 : 0;
    if (id == R.id.btn_tgx101NavCapsule) return s.tgx101NavCapsule() ? 1 : 0;
    if (id == R.id.btn_tgx101SolidControls) return s.tgx101SolidControls() ? 1 : 0;
    if (id == R.id.btn_tgx101NavBarColor) return s.tgx101NavBarColor();
    if (id == R.id.btn_tgx101PinnedHeader) return s.tgx101PinnedHeader() ? 1 : 0;
    if (id == R.id.btn_tgx101MessageOnline) return s.tgx101MessageOnlineDot() ? 1 : 0;
    if (id == R.id.btn_tgx101DeleteStyle) return s.tgx101DeleteStyle();
    if (id == R.id.btn_tgx101MessageMenuBlocks) return s.tgx101MessageMenuBlocks() ? 1 : 0;
    if (id == R.id.btn_tgx101MessageMenuHand) return s.isTgx101MessageMenuLeftHand() ? 1 : 0;
    if (id == R.id.btn_tgx101ViewerBar) return s.tgx101ViewerBar() ? 1 : 0;
    if (id == R.id.btn_tgx101MediaDots) return s.tgx101MediaDots();
    if (id == R.id.btn_tgx101FloatingInput) return s.tgx101InputStyle() == 0 ? 1 : 0;
    if (id == R.id.btn_tgx101HideInputCamera) return s.tgx101HideInputCamera() || s.isCameraInAttach() ? 1 : 0; // two settings, one choice: either keeps it out of the field
    if (id == R.id.btn_tgx101VoiceAnim) return s.tgx101VoiceAnim();
    if (id == R.id.btn_tgx101SendLook) return s.tgx101SendLook();
    if (id == R.id.btn_bigEmojiSize) return Math.max(0, s.getBigEmojiSize());
    if (id == R.id.btn_tgx101TextWeight) return s.getTextWeight();
    if (id == R.id.btn_tgx101HideChannelReactions) return s.tgx101HideChannelReactions() ? 1 : 0;
    if (id == R.id.btn_tgx101HideAllReactions) return s.tgx101HideAllReactions() ? 1 : 0;
    if (id == R.id.btn_showCommentsButton) return s.showCommentsButton() ? 1 : 0;
    if (id == R.id.btn_separateChannelPosts) return s.separateChannelPosts() ? 1 : 0;
    if (id == R.id.btn_tgx101HideSponsored) return s.tgx101HideSponsored() ? 1 : 0;
    if (id == R.id.btn_showChannelMuteButton) return s.showChannelMuteButton() ? 1 : 0;
    if (id == R.id.btn_tgx101HideJoin) return s.tgx101HideJoinButton() ? 1 : 0;
    if (id == R.id.btn_tgx101HideDirect) return s.tgx101HideDirectButton() ? 1 : 0;
    if (id == R.id.btn_tgx101TopicTabs) return s.tgx101TopicTabs() ? 1 : 0;
    if (id == R.id.btn_tgx101CallPattern) return s.getCallPattern();
    if (id == R.id.btn_tgx101CallTheme) return s.tgx101CallTheme();
    if (id == R.id.btn_tgx101CallNameColor) return s.tgx101CallNameColor() ? 1 : 0;
    if (id == R.id.btn_tgx101CallPhoto) return s.getCallPhotoMode();
    if (id == R.id.btn_tgx101CallCard) return s.getCallCardMode();
    return 0;
  }

  /** (user 2026-12-23 «меняешь стрелочку на перо, в макете тоже должно оно меняться»): the big picture's field holds a typed
   *  message with the chosen send icon — or, after a choice for the empty field's buttons, those buttons */
  private static boolean fieldTyped = true;

  /** saves a choice; what the open screens must be told goes in {@code SettingsDataController} */
  static void save (int id, int v) {
    if (id == R.id.btn_tgx101SendLook) fieldTyped = true;
    else if (id == R.id.btn_tgx101HideInputCamera || id == R.id.btn_tgx101VoiceAnim) fieldTyped = false;
    Settings s = Settings.instance();
    boolean on = v != 0;
    if (id == R.id.btn_tgx101StoriesMode) Tgx101Stories.setMode(v);
    else if (id == R.id.btn_tgx101ChatsFlat) { s.setTgx101ChatListFlat(on); s.tgx101NotifyChatListLook(); }
    else if (id == R.id.btn_tgx101ChatsTags) { s.setTgx101ChatFolderTags(on); s.tgx101NotifyChatListLook(); }
    else if (id == R.id.btn_tgx101HideCompose) s.setTgx101HideCompose(on);
    else if (id == R.id.btn_tgx101NavCapsule) s.setTgx101NavCapsule(on);
    else if (id == R.id.btn_tgx101SolidControls) s.setTgx101SolidControls(on);
    else if (id == R.id.btn_tgx101NavBarColor) s.setTgx101NavBarColor(v);
    else if (id == R.id.btn_tgx101PinnedHeader) s.setTgx101PinnedHeader(on);
    else if (id == R.id.btn_tgx101MessageOnline) s.setTgx101MessageOnlineDot(on);
    else if (id == R.id.btn_tgx101DeleteStyle) s.setTgx101DeleteStyle(v);
    else if (id == R.id.btn_tgx101MessageMenuBlocks) s.setTgx101MessageMenuBlocks(on);
    else if (id == R.id.btn_tgx101MessageMenuHand) s.setTgx101MessageMenuLeftHand(on);
    else if (id == R.id.btn_tgx101ViewerBar) s.setTgx101ViewerBarMode(v);
    else if (id == R.id.btn_tgx101MediaDots) s.setTgx101MediaDots(v);
    else if (id == R.id.btn_tgx101FloatingInput) { s.setUseFloatingInput(on); if (!on) s.setTgx101InputWell(false); }
    else if (id == R.id.btn_tgx101HideInputCamera) {
      s.setTgx101HideInputCamera(on);
      s.setCameraInAttach(on);
    }
    else if (id == R.id.btn_tgx101VoiceAnim) s.setTgx101VoiceAnim(v);
    else if (id == R.id.btn_tgx101SendLook) s.setTgx101SendLook(v);
    else if (id == R.id.btn_tgx101TopicTabs) s.setTgx101TopicTabs(on);
    else if (id == R.id.btn_tgx101CallPattern) s.setCallPattern(v);
    else if (id == R.id.btn_tgx101CallTheme) s.setTgx101CallTheme(v);
    else if (id == R.id.btn_tgx101CallNameColor) s.setTgx101CallNameColor(on);
    else if (id == R.id.btn_bigEmojiSize) s.setBigEmojiSize(on ? v : Settings.BIG_EMOJI_SIZE_OFF);
    else if (id == R.id.btn_tgx101TextWeight) s.setTextWeight(v);
    else if (id == R.id.btn_tgx101HideChannelReactions) s.setTgx101HideChannelReactions(on);
    else if (id == R.id.btn_tgx101HideAllReactions) s.setTgx101HideAllReactions(on);
    else if (id == R.id.btn_showCommentsButton) s.setShowCommentsButton(on);
    else if (id == R.id.btn_separateChannelPosts) s.setSeparateChannelPosts(on);
    else if (id == R.id.btn_tgx101HideSponsored) s.setTgx101HideSponsored(on);
    else if (id == R.id.btn_showChannelMuteButton) s.setShowChannelMuteButton(on);
    else if (id == R.id.btn_tgx101HideJoin) s.setTgx101HideJoinButton(on);
    else if (id == R.id.btn_tgx101HideDirect) s.setTgx101HideDirectButton(on);
    else if (id == R.id.btn_tgx101CallPhoto) s.setCallPhotoMode(v);
    else if (id == R.id.btn_tgx101CallCard) s.setCallCardMode(v);
  }

  /** the settings as they are, or with one value a card tries on */
  static final class State {
    private final SparseIntArray over = new SparseIntArray();
    /** a card of these shows the moment itself: a message going away, a voice being recorded */
    int moment;

    int get (int id) {
      int i = over.indexOfKey(id);
      return i >= 0 ? over.valueAt(i) : value(id);
    }

    State with (int id, int v) {
      over.put(id, v);
      moment = id;
      return this;
    }
  }

  // The picture: 340 × 430 units, whatever the size it is shown at

  static final float W = 340f, H = 430f, VIEWER_H = 200f;

  static final class Painter {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();
    private final java.util.Map<Long, Drawable> icons = new java.util.HashMap<>(); // one for every colour: the cards share them, and a drawing on the GPU takes the colour set last
    private Context context;

    Painter (Context context) {
      this.context = context;
    }

    private void box (Canvas c, float l, float t, float r, float b, float radius, int color) {
      fill.setColor(color);
      rect.set(l, t, r, b);
      if (radius > 0) c.drawRoundRect(rect, radius, radius, fill); else c.drawRect(rect, fill);
    }

    private void dot (Canvas c, float x, float y, float r, int color) {
      fill.setColor(color);
      c.drawCircle(x, y, r, fill);
    }

    private void ring (Canvas c, float x, float y, float r, float stroke, int color) {
      fill.setStyle(Paint.Style.STROKE);
      fill.setStrokeWidth(stroke);
      dot(c, x, y, r, color);
      fill.setStyle(Paint.Style.FILL);
    }

    private TextPaint font (float size, boolean medium, int color) {
      text.setTextSize(size);
      text.setTypeface(medium ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
      text.setFakeBoldText(false);
      text.setColor(color);
      return text;
    }

    private void write (Canvas c, String s, float x, float y, float maxWidth, float size, boolean medium, int color) {
      TextPaint p = font(size, medium, color);
      c.drawText(TextUtils.ellipsize(s, p, Math.max(0, maxWidth), TextUtils.TruncateAt.END).toString(), x, y, p);
    }

    private void writeCenter (Canvas c, String s, float cx, float y, float maxWidth, float size, boolean medium, int color) {
      TextPaint p = font(size, medium, color);
      String line = TextUtils.ellipsize(s, p, Math.max(0, maxWidth), TextUtils.TruncateAt.END).toString();
      c.drawText(line, cx - p.measureText(line) / 2f, y, p);
    }

    private void icon (Canvas c, int res, float cx, float cy, float size, int color) {
      final long key = ((long) res << 32) | (color & 0xffffffffL);
      Drawable d = icons.get(key);
      if (d == null) {
        d = androidx.appcompat.content.res.AppCompatResources.getDrawable(context, res);
        if (d == null) return;
        d = d.mutate();
        d.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        icons.put(key, d);
      }
      // whole units ×10: a drawable's bounds are integers and the picture may be drawn at a third of a pixel per unit
      c.save();
      c.translate(cx - size / 2f, cy - size / 2f);
      c.scale(size / 240f, size / 240f);
      d.setBounds(0, 0, 240, 240);
      d.draw(c);
      c.restore();
    }

    /** what is hidden stays on the live picture as a shadow: otherwise there is nothing to tap to bring it back */
    private void ghost (Canvas c) {
      rect.set(0, 0, W, H);
      c.saveLayerAlpha(rect, 0x4d, Canvas.ALL_SAVE_FLAG);
    }

    private void avatar (Canvas c, float x, float y, float r, int color, String letter) {
      dot(c, x, y, r, color);
      writeCenter(c, letter, x, y + r * .32f, r * 2, r * .9f, true, 0xffffffff);
    }

    void draw (Canvas c, int scene, State s) {
      switch (scene) {
        case SCENE_LIST: list(c, s); break;
        case SCENE_CHAT: chat(c, s); break;
        case SCENE_CHANNEL: channel(c, s); break;
        case SCENE_CALL: call(c, s); break;
        case SCENE_VIEWER: viewer(c, s); break;
        case SCENE_GROUP: group(c, s); break;
      }
    }

    private static final int STORY = 0xff34c76f;

    private void systemButtons (Canvas c, int color) {
      // the three buttons of the system
      float y = 420;
      ring(c, W / 2f, y, 4f, 1.4f, color);
      path.reset();
      path.moveTo(W / 2f - 56, y - 4.5f);
      path.lineTo(W / 2f - 63, y);
      path.lineTo(W / 2f - 56, y + 4.5f);
      path.close();
      fill.setColor(color);
      c.drawPath(path, fill);
      box(c, W / 2f + 54, y - 4, W / 2f + 62, y + 4, 1.5f, color);
    }

    private void list (Canvas c, State s) {
      int bg = Theme.fillingColor(), title = Theme.textAccentColor(), sub = Theme.textDecentColor();
      int head = Theme.getColor(ColorId.headerBackground), headText = Theme.getColor(ColorId.headerText);
      boolean bottom = s.get(R.id.btn_tgx101NavCapsule) != 0, flat = s.get(R.id.btn_tgx101ChatsFlat) != 0, tags = s.get(R.id.btn_tgx101ChatsTags) != 0;
      boolean rings = s.get(R.id.btn_tgx101StoriesMode) == Tgx101Stories.MODE_RINGS;
      box(c, 0, 0, W, H, 0, bg);
      String[] names = {Lang.getString(R.string.Tgx101PreviewMom), Lang.getString(R.string.Tgx101FilterPreviewChannel), Lang.getString(R.string.SavedMessages), Lang.getString(R.string.Tgx101LookFriend), Lang.getString(R.string.Tgx101LookWork)};
      String[] lines = {Lang.getString(R.string.Tgx101PreviewMomText), Lang.getString(R.string.Tgx101FilterPreviewPost), Lang.getString(R.string.Photo), Lang.getString(R.string.Tgx101PreviewMyText), Lang.getString(R.string.Tgx101PreviewMomText)};
      String[] times = {"21:04", "20:47", "19:30", "18:12", "17:55"};
      int[] colors = {0xffcc5049, 0xff3d8bd1, 0xff3a8bd0, 0xff40a920, 0xff8e5bd0};
      float scale = Settings.instance().getChatListTextSize() / 100f;
      float rowH = 64, y = 50;
      for (int i = 0; i < names.length + 1; i++, y += rowH) {
        int k = i % names.length;
        float cy = y + rowH / 2f;
        avatar(c, 34, cy, 22, colors[k], names[k].substring(0, 1));
        if (rings && (k == 0 || k == 3)) ring(c, 34, cy, 25.5f, 2.2f, STORY);
        boolean pinned = i == 0;
        boolean tag = tags && (k == 0 || k == 1 || k == 4);
        float ny = tag ? cy - 12 : cy - 4;
        write(c, names[k], 70, ny, 190, 15 * scale, true, title);
        write(c, lines[k], 70, ny + 18, 210, 13.5f * scale, false, sub);
        TextPaint tp = font(11.5f, false, sub);
        c.drawText(times[k], W - 14 - tp.measureText(times[k]), ny, tp);
        if (tag) {
          int tc = k == 1 ? 0xff3d8bd1 : k == 4 ? 0xff8e5bd0 : 0xff2f9e6e;
          String tn = Lang.getString(k == 1 ? R.string.Channels : k == 4 ? R.string.Tgx101LookWork : R.string.Tgx101LookFamily);
          TextPaint gp = font(10.5f, true, tc);
          float tw = gp.measureText(tn) + 12;
          box(c, 70, ny + 24, 70 + tw, ny + 39, 5, ColorUtils.alphaColor(.18f, tc));
          write(c, tn, 76, ny + 35, 100, 10.5f, true, tc);
        }
        if (pinned && flat) icon(c, R.drawable.deproko_baseline_pin_16, W - 22, cy + 12, 14, sub);
        if (!flat) box(c, pinned ? 0 : 70, y + rowH - (pinned ? 4 : 1), W, y + rowH, 0, pinned ? Theme.backgroundColor() : Theme.separatorColor());
      }
      // the header
      box(c, 0, 0, W, 50, 0, head);
      float x = 16;
      if (!bottom) {
        icon(c, R.drawable.tgx101_menu_24, 26, 25, 24, headText);
        x = 56;
      }
      if (!rings) {
        int[] sc = {0xffcc5049, 0xff40a920, 0xff8e5bd0};
        for (int i = 2; i >= 0; i--) {
          dot(c, x + 13 + i * 13, 25, 14.5f, head);
          dot(c, x + 13 + i * 13, 25, 10, sc[i]);
          ring(c, x + 13 + i * 13, 25, 12, 1.8f, STORY);
        }
        x += 62;
      }
      write(c, Lang.getString(R.string.Chats), x, 31, 150, 18, true, headText);
      icon(c, R.drawable.baseline_search_24, W - 26, 25, 24, headText);
      // «new message»
      float fy = bottom ? 330 : 378;
      boolean noCompose = s.get(R.id.btn_tgx101HideCompose) != 0;
      if (!noCompose || s.moment == 0) {
        if (noCompose) ghost(c);
        dot(c, 306, fy, 22, Theme.getColor(ColorId.circleButtonRegular));
        icon(c, R.drawable.baseline_create_24, 306, fy, 22, Theme.getColor(ColorId.circleButtonRegularIcon));
        if (noCompose) c.restore();
      }
      if (bottom) {
        boolean solid = s.get(R.id.btn_tgx101SolidControls) != 0;
        capsule(c, 8, 362, W - 8, 404, 21, solid);
        int[] tabs = {R.drawable.baseline_chat_bubble_24, R.drawable.baseline_call_24, R.drawable.baseline_settings_24, R.drawable.baseline_person_24};
        for (int i = 0; i < tabs.length; i++) {
          float cx = 8 + (W - 16) * (i + .5f) / tabs.length;
          if (i == 0) box(c, cx - 26, 368, cx + 26, 398, 15, ColorUtils.alphaColor(.16f, Theme.getColor(ColorId.iconActive)));
          icon(c, tabs[i], cx, 383, 22, Theme.getColor(i == 0 ? ColorId.iconActive : ColorId.icon));
        }
      }
      systemBar(c, s, bg);
    }

    /** a floating bar: glass lets what is under it through, without glass it is a plain tone */
    private void capsule (Canvas c, float l, float t, float r, float b, float radius, boolean solid) {
      box(c, l, t, r, b, radius, solid ? Theme.fillingColor() : ColorUtils.alphaColor(.72f, Theme.fillingColor()));
      rect.set(l, t, r, b);
      fill.setStyle(Paint.Style.STROKE);
      fill.setStrokeWidth(1f);
      fill.setColor(solid ? Theme.separatorColor() : ColorUtils.alphaColor(.35f, Theme.textAccentColor()));
      c.drawRoundRect(rect, radius, radius, fill);
      fill.setStyle(Paint.Style.FILL);
    }

    private void systemBar (Canvas c, State s, int behind) {
      int mode = s.get(R.id.btn_tgx101NavBarColor);
      if (mode != Settings.TGX101_NAVBAR_CLEAR) box(c, 0, 410, W, H, 0, mode == Settings.TGX101_NAVBAR_FIELD ? Theme.fillingColor() : Theme.backgroundColor());
      else if (behind != 0) { // the screen fades out under the buttons (Tgx101NavShade)
        fill.setColor(0xff000000);
        fill.setShader(new LinearGradient(0, 404, 0, H, new int[] {ColorUtils.alphaColor(.1f, behind), behind}, new float[] {0f, .88f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 404, W, H, fill);
        fill.setShader(null);
      }
      systemButtons(c, Theme.textDecentColor());
    }

    private void header (Canvas c, String title, String subtitle, int color, String letter) {
      box(c, 0, 0, W, 46, 0, Theme.getColor(ColorId.headerBackground));
      int t = Theme.getColor(ColorId.headerText);
      icon(c, R.drawable.baseline_arrow_back_24, 20, 23, 22, t);
      avatar(c, 54, 23, 15, color, letter);
      write(c, title, 78, subtitle.isEmpty() ? 28 : 21, 200, 14.5f, true, t);
      write(c, subtitle, 78, 36, 200, 11.5f, false, ColorUtils.alphaColor(.6f, t));
      icon(c, R.drawable.baseline_more_vert_24, W - 18, 23, 22, t);
    }

    private float textSize () {
      return 13.5f * Settings.instance().getChatFontSize() / Settings.CHAT_FONT_SIZE_DEFAULT;
    }

    /** where bubbles have the background's colour (white on white), the background gets a light tint: the app has a wallpaper there */
    private static int chatBack () {
      int back = Theme.getColor(ColorId.chatBackground), bubble = Theme.getColor(ColorId.bubbleIn_background);
      int far = Math.abs(Color.red(back) - Color.red(bubble)) + Math.abs(Color.green(back) - Color.green(bubble)) + Math.abs(Color.blue(back) - Color.blue(bubble));
      return far < 12 ? ColorUtils.compositeColor(back, ColorUtils.alphaColor(.16f, Theme.getColor(ColorId.iconActive))) : back;
    }

    private void chat (Canvas c, State s) {
      box(c, 0, 0, W, H, 0, chatBack());
      if (s.moment == R.id.btn_tgx101NavBarColor) { // a wallpaper: what a clear bar lets through
        fill.setColor(0xff000000);
        fill.setShader(new LinearGradient(0, 300, W * .4f, H, 0xff7fb8a4, 0xff5b7fc7, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, fill);
        fill.setShader(null);
      }
      // the messages
      float ts = Math.min(20, textSize());
      int weight = s.get(R.id.btn_tgx101TextWeight);
      int inBg = Theme.getColor(ColorId.bubbleIn_background), inText = Theme.getColor(ColorId.bubbleIn_text);
      int outBg = Theme.getColor(ColorId.bubbleOut_background), outText = Theme.getColor(ColorId.bubbleOut_text);
      avatar(c, 20, 104, 13, 0xffcc5049, Lang.getString(R.string.Tgx101PreviewMom).substring(0, 1));
      if (s.get(R.id.btn_tgx101MessageOnline) != 0) {
        dot(c, 29.5f, 113.5f, 5.2f, chatBack());
        dot(c, 29.5f, 113.5f, 3.8f, Theme.getColor(ColorId.online));
      }
      String mom = Lang.getString(R.string.Tgx101LookMomAsks);
      TextPaint p = font(ts, weight == Settings.TEXT_WEIGHT_SEMIBOLD, inText);
      float bw = Math.min(190, p.measureText(mom) + 22);
      box(c, 40, 88, 40 + bw, 118, 13, inBg);
      p = font(ts, weight == Settings.TEXT_WEIGHT_SEMIBOLD, inText);
      p.setFakeBoldText(weight == Settings.TEXT_WEIGHT_SLIGHTLY_BOLDER);
      c.drawText(TextUtils.ellipsize(mom, p, 170, TextUtils.TruncateAt.END).toString(), 51, 103 + ts * .36f, p);
      p.setFakeBoldText(false);
      if (s.get(R.id.btn_tgx101HideAllReactions) == 0) {
        box(c, 46, 121, 90, 141, 10, inBg);
        write(c, "❤️ 1", 54, 135, 40, 11.5f, true, Theme.getColor(ColorId.textLink));
      }
      String mine = Lang.getString(R.string.Tgx101PreviewMyText);
      if (s.moment == R.id.btn_bigEmojiSize) {
        int size = s.get(R.id.btn_bigEmojiSize);
        if (size <= 0) {
          box(c, 292, 128, 330, 158, 13, outBg);
          writeCenter(c, "😍", 311, 149, 40, 15, false, outText);
        } else {
          float es = 52f * size / 100f;
          TextPaint ep = font(es, false, 0xff000000);
          c.drawText("😍", 330 - ep.measureText("😍"), 144 + es * .36f, ep);
        }
      } else {
        float mw = Math.min(150, font(ts, false, outText).measureText(mine) + 22);
        float ml = 330 - mw;
        if (s.moment == R.id.btn_tgx101DeleteStyle) {
          leaving(c, s.get(R.id.btn_tgx101DeleteStyle), ml, 128, 330, 158, outBg);
        } else {
          box(c, ml, 128, 330, 158, 13, outBg);
          write(c, mine, ml + 11, 143 + ts * .36f, mw - 20, ts, false, outText);
        }
      }
      // the other cards are cropped to where the parts usually are
      boolean left = s.get(R.id.btn_tgx101MessageMenuHand) != 0 && (s.moment == 0 || s.moment == R.id.btn_tgx101MessageMenuHand);
      photo(c, s, left ? 212 : 10);
      menu(c, s, left ? 12 : 166);
      // the top
      header(c, Lang.getString(R.string.Tgx101PreviewMom), Lang.getString(R.string.Tgx101PreviewOnline), 0xffcc5049, Lang.getString(R.string.Tgx101PreviewMom).substring(0, 1));
      boolean colored = s.get(R.id.btn_tgx101PinnedHeader) != 0;
      int pinText = colored ? Theme.getColor(ColorId.headerText) : Theme.textAccentColor(), pinLine = colored ? pinText : Theme.getColor(ColorId.textLink);
      box(c, 0, 46, W, 82, 0, colored ? Theme.getColor(ColorId.headerBackground) : Theme.fillingColor());
      box(c, 0, 46, W, 46.7f, 0, colored ? ColorUtils.alphaColor(.18f, pinText) : Theme.separatorColor());
      box(c, 12, 53, 14, 75, 1, pinLine);
      write(c, Lang.getString(R.string.PinnedMessage), 22, 62, 260, 11.5f, true, pinLine);
      write(c, Lang.getString(R.string.Tgx101FilterPreviewPost), 22, 76, 270, 11.5f, false, pinText);
      if (s.get(R.id.btn_tgx101FloatingInput) == 0) box(c, 0, 410, W, H, 0, Theme.fillingColor()); // the classic field goes on under a clear bar, as in the chat
      systemBar(c, s, 0);
      field(c, s);
    }

    /** the message in the middle of going away */
    private void leaving (Canvas c, int style, float l, float t, float r, float b, int color) {
      if (style == Settings.TGX101_DELETE_NONE) { // gone at once: an empty place
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeWidth(1.2f);
        fill.setPathEffect(new DashPathEffect(new float[] {3, 3}, 0));
        box(c, l, t, r, b, 13, ColorUtils.alphaColor(.45f, Theme.textDecentColor()));
        fill.setPathEffect(null);
        fill.setStyle(Paint.Style.FILL);
        return;
      }
      boolean sand = style == Settings.TGX101_DELETE_SAND;
      float edge = l + (r - l) * .5f;
      c.save();
      c.clipRect(sand ? edge : l, t, r, b);
      if (sand) box(c, l, t, r, b, 13, color);
      c.restore();
      java.util.Random rnd = new java.util.Random(7);
      for (int i = 0; i < 240; i++) {
        float u = rnd.nextFloat(), v = rnd.nextFloat();
        float x, y, a;
        if (sand) { // grains run off the left edge and fall
          x = edge - u * u * (edge - l + 30);
          y = t + v * (b - t) + u * 14;
          a = 1f - u * .75f;
        } else { // the whole message turns into dust in its place
          x = l + u * (r - l) + (rnd.nextFloat() - .5f) * 12;
          y = t + v * (b - t) - rnd.nextFloat() * 10;
          a = .35f + .6f * rnd.nextFloat();
        }
        dot(c, x, y, sand ? 1.1f : 1.5f, ColorUtils.alphaColor(a, color));
      }
    }

    private void picture (Canvas c, float l, float t, float r, float b, float radius) {
      fill.setColor(0xff000000);
      fill.setShader(new LinearGradient(0, t, 0, b, new int[] {0xffa9cbe8, 0xffe9d7b6, 0xff4f6338}, new float[] {0f, .55f, 1f}, Shader.TileMode.CLAMP));
      rect.set(l, t, r, b);
      c.drawRoundRect(rect, radius, radius, fill);
      fill.setShader(null);
      dot(c, r - (r - l) * .25f, t + (b - t) * .28f, (b - t) * .11f, 0xfffff8dc);
    }

    private void photo (Canvas c, State s, float l) {
      picture(c, l, 178, l + 118, 270, 12);
      int dots = s.get(R.id.btn_tgx101MediaDots);
      if (dots == Settings.TGX101_MEDIA_DOTS_OFF) return;
      if (dots == Settings.TGX101_MEDIA_DOTS_ON) {
        dot(c, l + 103, 193, 10, 0x80000000);
        icon(c, R.drawable.baseline_more_vert_24, l + 103, 193, 15, 0xffffffff);
      } else { // the place still answers a tap, nothing is drawn: its outline here
        fill.setPathEffect(new DashPathEffect(new float[] {2.5f, 2.5f}, 0));
        ring(c, l + 103, 193, 10, 1.1f, 0xb0ffffff);
        fill.setPathEffect(null);
      }
    }

    private void menu (Canvas c, State s, float l) {
      float w = 162, y = 178;
      int bg = Theme.tgx101WindowColor(), color = Theme.textAccentColor(), ic = Theme.getColor(ColorId.icon), red = Theme.getColor(ColorId.textNegative);
      boolean blocks = s.get(R.id.btn_tgx101MessageMenuBlocks) != 0;
      boolean noReactions = s.get(R.id.btn_tgx101HideAllReactions) != 0; // then the real menu has no row of them either
      if (!noReactions) box(c, l, y, l + w, y + 30, 15, bg);
      String[] reactions = {"👍", "❤️", "😂", "😮", "🔥"};
      for (int i = 0; i < reactions.length && !noReactions; i++) writeCenter(c, reactions[i], l + 20 + i * 30.5f, y + 21, 30, 16, false, 0xff000000);
      y += 36;
      int[] names = {R.string.Reply, R.string.Copy, R.string.Share, R.string.Delete};
      int[] res = {R.drawable.baseline_reply_24, R.drawable.baseline_content_copy_24, R.drawable.baseline_share_24, R.drawable.baseline_delete_24};
      int rows = blocks ? 3 : 4;
      float rowH = blocks ? 26 : 30;
      box(c, l, y, l + w, y + 8 + rowH * rows + (blocks ? 40 : 0), 13, bg);
      y += 4;
      for (int i = 0; i < rows; i++, y += rowH) {
        icon(c, res[i], l + 20, y + rowH / 2f, 18, i == 3 ? red : ic);
        write(c, Lang.getString(names[i]), l + 40, y + rowH / 2f + 4.8f, w - 50, 13.5f, false, i == 3 ? red : color);
      }
      if (blocks) {
        int[] row = {R.drawable.baseline_reply_24, R.drawable.baseline_delete_24, R.drawable.baseline_edit_24, R.drawable.baseline_share_24};
        float bw = (w - 12) / 4f;
        for (int i = 0; i < row.length; i++) {
          float bl = l + 6 + i * bw;
          box(c, bl + 2, y + 3, bl + bw - 2, y + 35, 9, ColorUtils.alphaColor(.08f, color));
          icon(c, row[i], bl + bw / 2f, y + 19, 17, i == 1 ? red : ic);
        }
      }
    }

    private void field (Canvas c, State s) {
      boolean floating = s.get(R.id.btn_tgx101FloatingInput) != 0;
      boolean solid = s.get(R.id.btn_tgx101SolidControls) != 0;
      int ic = Theme.getColor(ColorId.icon);
      if (floating) capsule(c, 8, 366, W - 8, 406, 20, solid); else box(c, 0, 364, W, 410, 0, Theme.fillingColor());
      float cy = floating ? 386 : 387;
      if (s.moment == R.id.btn_tgx101VoiceAnim) {
        dot(c, 26, cy, 5, 0xffe5534b);
        write(c, "0:04", 38, cy + 5, 60, 14, false, Theme.textAccentColor());
        if (s.get(R.id.btn_tgx101VoiceAnim) == Settings.TGX101_VOICE_ANIM_WAVE) {
          float[] h = {4, 8, 14, 9, 18, 24, 15, 9, 20, 13, 7, 16, 22, 12, 6, 10, 17, 8};
          for (int i = 0; i < h.length; i++) box(c, 82 + i * 7, cy - h[i] / 2f, 85.4f + i * 7, cy + h[i] / 2f, 1.7f, Theme.getColor(ColorId.iconActive));
        } else {
          write(c, "‹ " + Lang.getString(R.string.Cancel), 96, cy + 5, 110, 13.5f, false, Theme.textDecentColor());
        }
        return;
      }
      icon(c, R.drawable.deproko_baseline_insert_emoticon_26, 28, cy, 24, ic);
      if (s.moment == R.id.btn_tgx101SendLook || s.moment == 0 && fieldTyped) { // a typed message: the send button in its place
        write(c, Lang.getString(R.string.Tgx101LookTyped), 50, cy + 5, 130, 15, false, Theme.textAccentColor());
        boolean plane = s.get(R.id.btn_tgx101SendLook) == Settings.TGX101_SEND_PLANE;
        icon(c, plane ? R.drawable.tgx101_send_plane_24 : R.drawable.tgx101_send_circle_24, W - 28, cy, plane ? 27 : 30, Theme.chatSendButtonColor());
        return;
      }
      write(c, Lang.getString(R.string.Message), 50, cy + 5, 130, 15, false, Theme.textDecentColor());
      icon(c, R.drawable.baseline_mic_24, W - 28, cy, 23, ic);
      icon(c, R.drawable.deproko_baseline_attach_26, W - 62, cy, 23, ic);
      if (s.get(R.id.btn_tgx101HideInputCamera) == 0) icon(c, R.drawable.baseline_camera_alt_24, W - 96, cy, 22, ic);
    }

    private void post (Canvas c, float top, float bottom, String line, float right) {
      box(c, 10, top, right, bottom, 13, Theme.getColor(ColorId.bubbleIn_background));
      write(c, line, 21, top + 8 + Math.min(18, textSize()), right - 34, Math.min(18, textSize()), false, Theme.getColor(ColorId.bubbleIn_text));
    }

    private void channel (Canvas c, State s) {
      box(c, 0, 0, W, H, 0, chatBack());
      header(c, Lang.getString(R.string.Tgx101FilterPreviewChannel), Lang.getString(R.string.Tgx101PreviewSubscribers), 0xff3d8bd1, Lang.getString(R.string.Tgx101FilterPreviewChannel).substring(0, 1));
      boolean reactions = s.get(R.id.btn_tgx101HideChannelReactions) == 0 && s.get(R.id.btn_tgx101HideAllReactions) == 0;
      boolean comments = s.get(R.id.btn_showCommentsButton) != 0;
      int link = Theme.getColor(ColorId.textLink);
      float bottom = 134 + (reactions ? 32 : 6) + (comments ? 30 : 0);
      post(c, 56, bottom, Lang.getString(R.string.Tgx101FilterPreviewPost), 300);
      picture(c, 18, 84, 292, 134, 8);
      float y = 134;
      if (reactions) {
        String[] r = {"❤️ 128", "🔥 45", "👍 31"};
        float x = 18;
        for (String t : r) {
          float tw = font(12, true, link).measureText(t) + 16;
          box(c, x, y + 5, x + tw, y + 27, 11, ColorUtils.alphaColor(.14f, link));
          write(c, t, x + 8, y + 20.5f, 90, 12, true, link);
          x += tw + 6;
        }
        y += 32;
      } else {
        y += 6;
      }
      if (comments) {
        box(c, 10, y, 300, y + .8f, 0, Theme.separatorColor());
        icon(c, R.drawable.baseline_chat_bubble_24, 28, y + 15, 16, link);
        write(c, Lang.getString(R.string.Tgx101PreviewComments), 44, y + 19.5f, 200, 13, true, link);
      }
      // the next post: apart with a line, or right under
      boolean apart = s.get(R.id.btn_separateChannelPosts) != 0;
      float next = bottom + (apart ? 24 : 4);
      if (apart) box(c, 0, bottom + 11.5f, W, bottom + 12.5f, 0, ColorUtils.alphaColor(.35f, Theme.textDecentColor()));
      post(c, next, next + 42, Lang.getString(R.string.Tgx101LookSecondPost), 300);
      boolean noAds = s.get(R.id.btn_tgx101HideSponsored) != 0;
      if (!noAds || s.moment == 0) {
        if (noAds) ghost(c);
        box(c, 10, 300, 300, 362, 13, Theme.getColor(ColorId.bubbleIn_background));
        write(c, Lang.getString(R.string.Tgx101LookAds), 21, 319, 200, 12.5f, true, link);
        write(c, Lang.getString(R.string.Tgx101LookAdText), 21, 336, 266, 12.5f, false, Theme.getColor(ColorId.bubbleIn_text));
        box(c, 21, 343, 180, 357, 4, ColorUtils.alphaColor(.14f, link));
        if (noAds) c.restore();
      }
      boolean mute = s.get(R.id.btn_showChannelMuteButton) != 0, join = s.get(R.id.btn_tgx101HideJoin) == 0;
      boolean direct = s.get(R.id.btn_tgx101HideDirect) == 0;
      int neutral = Theme.getColor(ColorId.textNeutral);
      if (mute || join) {
        box(c, 0, 372, W, 410, 0, Theme.fillingColor());
        if (mute && join) {
          // one who reads sees one of the two: «Join» before joining, the notifications after
          float bar = direct ? W - 40 : W; // the chat button has the right end
          writeCenter(c, Lang.getString(R.string.Tgx101PreviewJoin), bar * .25f, 395, bar / 2f - 14, 12, true, neutral);
          writeCenter(c, Lang.getString(R.string.Tgx101PreviewMute), bar * .75f, 395, bar / 2f - 14, 12, true, neutral);
          box(c, bar / 2f - .4f, 380, bar / 2f + .4f, 402, 0, Theme.separatorColor());
        } else {
          writeCenter(c, Lang.getString(mute ? R.string.Tgx101PreviewMute : R.string.Tgx101PreviewJoin), W / 2f, 395, W - (direct ? 80 : 20), 12.5f, true, neutral);
        }
      }
      if (direct) { // in the bar's end, or a round button of its own without a bar
        if (!mute && !join) box(c, W - 46, 372, W - 10, 408, 18, Theme.getColor(ColorId.circleButtonChat));
        icon(c, R.drawable.baseline_chat_bubble_24, W - 28, 391, 18, Theme.getColor(ColorId.circleButtonChatIcon));
      }
      systemBar(c, s, 0);
    }

    private static final int CALL_NAME = 0xffcc5049;
    private Tgx101CallBackground.Scene callScene;

    private void call (Canvas c, State s) {
      int photo = s.get(R.id.btn_tgx101CallPhoto);
      final int theme = s.get(R.id.btn_tgx101CallTheme), name = s.get(R.id.btn_tgx101CallNameColor) != 0 ? CALL_NAME : Tgx101CallBackground.CALM;
      boolean light = false;
      if (photo == Settings.CALL_PHOTO_FULL_SCREEN) {
        picture(c, 0, 0, W, H, 0);
        portrait(c, W / 2f, 250, 130);
        box(c, 0, 0, W, H, 0, 0x59000000);
      } else {
        // the call screen's own ground, a moment of the talk; «Mom» has a red name
        light = theme == Settings.CALL_THEME_AUTO ? !Theme.isDark() : theme == Settings.CALL_THEME_LIGHT;
        if (callScene == null) {
          callScene = new Tgx101CallBackground.Scene();
          callScene.time = 20f;
          callScene.setSize(W / 1.13f, H / 1.13f, W / 2f / 1.13f, 176 / 1.13f, 58 / 1.13f);
          callScene.hold(.85f, 0f);
          callScene.quietTop = 246 / 1.13f;
          callScene.quietBottom = 300 / 1.13f;
          callScene.bottom = 346 / 1.13f;
        }
        callScene.setColors(name, light);
        callScene.photo = photo == Settings.CALL_PHOTO_CIRCLE;
        c.save();
        c.scale(1.13f, 1.13f);
        callScene.draw(c, s.get(R.id.btn_tgx101CallPattern) != Settings.CALL_PATTERN_NONE);
        c.restore();
        if (photo == Settings.CALL_PHOTO_CIRCLE) {
          c.save();
          path.reset();
          path.addCircle(W / 2f, 176, 58, Path.Direction.CW);
          c.clipPath(path);
          picture(c, W / 2f - 58, 118, W / 2f + 58, 234, 0);
          portrait(c, W / 2f, 186, 46);
          c.restore();
        }
      }
      writeCenter(c, Lang.getString(R.string.Tgx101PreviewMom), W / 2f, 270, 260, 24, true, light ? Tgx101CallBackground.ink(name) : 0xffffffff);
      writeCenter(c, "0:42", W / 2f, 296, 200, 15, false, light ? Tgx101CallBackground.inkFaint(name) : 0xccffffff);
      int[] res = {R.drawable.baseline_volume_up_24, R.drawable.baseline_mic_24, R.drawable.baseline_call_end_24};
      for (int i = 0; i < 3; i++) {
        float cx = 80 + i * 90;
        dot(c, cx, 378, 27, i == 2 ? 0xffe5534b : light ? 0x57ffffff : 0x33ffffff);
        icon(c, res[i], cx, 378, 26, light && i != 2 ? Tgx101CallBackground.ink(name) : 0xffffffff);
      }
      callCard(c, s.get(R.id.btn_tgx101CallCard));
    }

    private void portrait (Canvas c, float cx, float cy, float size) {
      dot(c, cx, cy - size * .1f, size * .42f, 0xffe8b992);
      fill.setColor(0xffcc5049);
      rect.set(cx - size * .85f, cy + size * .36f, cx + size * .85f, cy + size * 2f);
      c.drawOval(rect, fill);
    }

    /** the card of a call that comes in: the system's own look or ours; «Auto» is ours on vivo and iQOO only */
    private void callCard (Canvas c, int mode) {
      boolean own = mode == Settings.CALL_CARD_OWN || mode == Settings.CALL_CARD_AUTO && ownCardHere();
      int bg = own ? 0xff1f3a52 : Theme.fillingColor();
      int t = own ? 0xffffffff : Theme.textAccentColor(), d = own ? 0xb3ffffff : Theme.textDecentColor();
      box(c, 8, 10, W - 8, 74, own ? 20 : 12, bg);
      avatar(c, 40, 42, 20, 0xffcc5049, Lang.getString(R.string.Tgx101PreviewMom).substring(0, 1));
      write(c, Lang.getString(R.string.Tgx101PreviewMom), 70, 38, 120, 15, true, t);
      write(c, Lang.getString(R.string.IncomingCall), 70, 56, 130, 12, false, d);
      if (own) {
        dot(c, W - 82, 42, 19, 0xffe5534b);
        icon(c, R.drawable.baseline_call_end_24, W - 82, 42, 20, 0xffffffff);
        dot(c, W - 36, 42, 19, 0xff43a047);
        icon(c, R.drawable.baseline_call_24, W - 36, 42, 20, 0xffffffff);
      } else {
        box(c, W - 134, 30, W - 78, 54, 12, 0xffe5534b);
        icon(c, R.drawable.baseline_call_end_24, W - 106, 42, 16, 0xffffffff);
        box(c, W - 72, 30, W - 16, 54, 12, 0xff43a047);
        icon(c, R.drawable.baseline_call_24, W - 44, 42, 16, 0xffffffff);
      }
    }

    private static boolean ownCardHere () {
      String m = (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(java.util.Locale.ROOT);
      return m.contains("vivo") || m.contains("iqoo");
    }

    private static final int[] TOPICS = {R.string.Tgx101LookTopicGeneral, R.string.Photos, R.string.Tgx101LookTopicIdeas};
    private static final int[] TOPIC_LINES = {R.string.Tgx101LookTopicAsk, R.string.Tgx101LookFriend, R.string.Tgx101LookTopicTent};

    /** a group with topics: as tabs over the chat, or a list to go into */
    private void group (Canvas c, State s) {
      boolean tabs = s.get(R.id.btn_tgx101TopicTabs) != 0;
      box(c, 0, 0, W, H, 0, tabs ? chatBack() : Theme.fillingColor());
      String name = Lang.getString(R.string.Tgx101LookTrip);
      header(c, name, "", 0xff3fa45b, name.substring(0, 1));
      if (tabs) {
        topicTabs(c, 46, 34, W, 15f);
        int in = Theme.getColor(ColorId.bubbleIn_background), inText = Theme.getColor(ColorId.bubbleIn_text);
        bubble(c, Lang.getString(R.string.Tgx101LookTopicAsk), 12, 94, 15.5f, false, in, inText);
        bubble(c, Lang.getString(R.string.Tgx101PreviewMyText), W - 12, 136, 15.5f, true, Theme.getColor(ColorId.bubbleOut_background), Theme.getColor(ColorId.bubbleOut_text));
        bubble(c, Lang.getString(R.string.Tgx101LookTopicTent), 12, 178, 15.5f, false, in, inText);
      } else {
        int[] colors = {0xff3d8bd1, 0xffcc5049, 0xff8f5fd0};
        for (int i = 0; i < TOPICS.length; i++) {
          float y = 50 + i * 64;
          String topic = Lang.getString(TOPICS[i]);
          avatar(c, 34, y + 32, 20, colors[i], topic.substring(0, 1));
          write(c, topic, 66, y + 27, W - 80, 16.5f, true, Theme.textAccentColor());
          write(c, i == 1 ? Lang.getString(TOPIC_LINES[i]) + ": " + Lang.getString(R.string.ChatContentPhoto) : Lang.getString(TOPIC_LINES[i]), 66, y + 47, W - 80, 14.5f, false, Theme.textDecentColor());
          box(c, 66, y + 63.2f, W, y + 64, 0, Theme.separatorColor());
        }
      }
    }

    /** the second of the three is open */
    private void topicTabs (Canvas c, float top, float height, float width, float size) {
      int color = Theme.getColor(ColorId.headerText);
      box(c, 0, top, width, top + height, 0, Theme.getColor(ColorId.headerBackground));
      float w = width / TOPICS.length;
      for (int i = 0; i < TOPICS.length; i++) {
        float cx = w * (i + .5f);
        String topic = Lang.getString(TOPICS[i]);
        boolean open = i == 1;
        writeCenter(c, topic, cx, top + height / 2f + size * .3f, w - size * .5f, size, open, open ? color : ColorUtils.alphaColor(.65f, color));
        if (open) {
          float half = Math.min(w - size * .5f, font(size, true, color).measureText(topic)) / 2f;
          box(c, cx - half, top + height - size * .16f, cx + half, top + height, 0, color);
        }
      }
    }

    private void bubble (Canvas c, String line, float x, float top, float size, boolean right, int color, int textColor) {
      float w = Math.min(250, font(size, false, textColor).measureText(line)) + size * 1.4f;
      float l = right ? x - w : x;
      box(c, l, top, l + w, top + size * 2.2f, size * .85f, color);
      write(c, line, l + size * .7f, top + size * 1.45f, 250, size, false, textColor);
    }

    // the small pictures of the rows, in dp

    static final float MINI_W = 112f, MINI_H = 60f;

    void mini (Canvas c, int id) {
      int in = Theme.getColor(ColorId.bubbleIn_background), inText = Theme.getColor(ColorId.bubbleIn_text);
      if (id == R.id.btn_tgx101TopicTabs) {
        if (value(id) != 0) {
          box(c, 0, 0, MINI_W, MINI_H, 0, chatBack());
          topicTabs(c, 0, 20, MINI_W, 9f);
          bubble(c, Lang.getString(R.string.Tgx101LookTopicAsk), 6, 29, 9.5f, false, in, inText);
        } else {
          box(c, 0, 0, MINI_W, MINI_H, 0, chatBack());
          int[] colors = {0xff3d8bd1, 0xffcc5049, 0xff8f5fd0};
          for (int i = 0; i < TOPICS.length; i++) {
            dot(c, 14, 11 + i * 19, 5.5f, colors[i]);
            write(c, Lang.getString(TOPICS[i]), 25, 14.2f + i * 19, MINI_W - 30, 9.5f, true, Theme.textAccentColor());
          }
        }
        return;
      }
      box(c, 0, 0, MINI_W, MINI_H, 0, chatBack());
      // the bar as it is in the chat, over a message with a word selected
      int panel = Theme.fillingColor(), words = ColorUtils.fromToArgb(panel, Theme.textAccentColor(), .87f) | 0xff000000;
      String copy = Lang.getString(R.string.Copy);
      float w = Math.min(72, font(9f, true, words).measureText(copy)) + 30;
      box(c, 5.3f, 5.3f, 6.7f + w, 24.7f, 8.7f, Theme.separatorColor());
      box(c, 6, 6, 6 + w, 24, 8, panel);
      write(c, copy, 12, 18.2f, 72, 9f, true, words);
      box(c, w - 14, 10, w - 13.3f, 20, 0, Theme.separatorColor());
      icon(c, R.drawable.baseline_more_vert_24, w - 3, 15, 12, words);
      String sample = Lang.getString(R.string.Tgx101BarSampleRead);
      int from = sample.indexOf('['), to = sample.indexOf(']');
      String before = from > 0 ? sample.substring(0, from) : "", selected = from >= 0 && to > from ? sample.substring(from + 1, to) : sample;
      if (selected.indexOf(' ') > 0) selected = selected.substring(0, selected.indexOf(' ')); // a word is enough here
      // the whole phrase, in smaller letters where the language is long
      float room = MINI_W - 6 - 6 - 14, size = 9.5f;
      TextPaint p = font(size, false, inText);
      while (size > 7f && p.measureText(before) + p.measureText(selected) > room) p = font(size -= .5f, false, inText); // letters this small are measured in whole pixels
      float bw = p.measureText(before);
      selected = TextUtils.ellipsize(selected, p, Math.max(0, room - bw + .5f), TextUtils.TruncateAt.END).toString();
      float sw = p.measureText(selected);
      box(c, 6, 32, 20 + bw + sw, 53, 8, in);
      box(c, 12.5f + bw, 36.5f, 13.5f + bw + sw, 48.5f, 2, ColorUtils.alphaColor(.35f, Theme.getColor(ColorId.textLink)));
      font(size, false, inText);
      c.drawText(before, 13, 45.8f, text);
      c.drawText(selected, 13 + bw, 45.8f, text);
    }

    private void viewer (Canvas c, State s) {
      picture(c, 0, 0, W, VIEWER_H, 0);
      String caption = Lang.getString(R.string.Tgx101FilterPreviewPost);
      if (s.get(R.id.btn_tgx101ViewerBar) != 0) {
        fill.setColor(0xff000000);
        fill.setShader(new LinearGradient(0, VIEWER_H - 70, 0, VIEWER_H, 0x00000000, 0xb4000000, Shader.TileMode.CLAMP));
        c.drawRect(0, VIEWER_H - 70, W, VIEWER_H, fill);
        fill.setShader(null);
        dot(c, 30, VIEWER_H - 28, 17, 0x9e1c2026);
        icon(c, R.drawable.baseline_share_24, 30, VIEWER_H - 28, 19, 0xffffffff);
        dot(c, W - 30, VIEWER_H - 28, 17, 0x9e1c2026);
        icon(c, R.drawable.baseline_more_vert_24, W - 30, VIEWER_H - 28, 20, 0xffffffff);
        writeCenter(c, caption, W / 2f, VIEWER_H - 23, W - 120, 13, false, 0xffffffff);
      } else {
        // the actions are behind «⋮» at the top, the caption is on a dark panel
        box(c, 0, 0, W, 44, 0, 0xcc000000);
        icon(c, R.drawable.baseline_arrow_back_24, 24, 22, 22, 0xffffffff);
        icon(c, R.drawable.baseline_more_vert_24, W - 24, 22, 22, 0xffffffff);
        box(c, 0, VIEWER_H - 46, W, VIEWER_H, 0, 0xcc000000);
        write(c, caption, 14, VIEWER_H - 18, W - 28, 13, false, 0xffffffff);
      }
    }
  }

  // Views

  private static void clipToRound (Canvas c, Path path, RectF rect, float radius) {
    path.reset();
    path.addRoundRect(rect, radius, radius, Path.Direction.CW);
    c.clipPath(path);
  }

  private static void prepare (View v) {
    v.setWillNotDraw(false);
    // a rounded clip needs Android 4.3 in hardware
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.JELLY_BEAN_MR2) v.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
  }

  public interface OnRegion {
    void onRegion (int[] items, int[] actions);
  }

  /** the live picture; the parts that open are outlined */
  private static final class Picture extends View {
    private Runnable onPaint;
    private final Painter painter;
    private final State state = new State();
    private final Path clip = new Path(), outline = new Path();
    private final RectF rect = new RectF();
    private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int scene;
    private Region pressed;
    private float downX, downY;
    private OnRegion onRegion;

    Picture (Context context) {
      super(context);
      painter = new Painter(context);
      dash.setStyle(Paint.Style.STROKE);
      prepare(this);
    }

    private float scale () {
      return getWidth() / W;
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      // (a person on 4PDA 2026-12-27, a tablet: the picture took the whole width and all the screen): no wider than on a phone
      int w = Math.min(MeasureSpec.getSize(widthMeasureSpec), Screen.dp(400f));
      setMeasuredDimension(w, Math.round(w * H / W));
    }

    @Override
    protected void onDraw (Canvas c) {
      if (onPaint != null) onPaint.run();
      float k = scale();
      c.save();
      rect.set(0, 0, getWidth(), getHeight());
      clipToRound(c, clip, rect, Screen.dp(18f));
      c.scale(k, k);
      painter.draw(c, scene, state);
      final int callTheme = state.get(R.id.btn_tgx101CallTheme);
      final boolean callLight = state.get(R.id.btn_tgx101CallPhoto) != Settings.CALL_PHOTO_FULL_SCREEN && (callTheme == Settings.CALL_THEME_AUTO ? !Theme.isDark() : callTheme == Settings.CALL_THEME_LIGHT);
      final int usual = scene == SCENE_CALL ? callLight ? 0xff3c4650 : 0xffffffff : Theme.getColor(ColorId.iconActive);
      dash.setStrokeWidth(1.6f);
      dash.setPathEffect(new DashPathEffect(new float[] {5, 4}, 0));
      float headerBottom = scene == SCENE_CALL || Theme.isDark() ? 0 : scene == SCENE_CHAT && state.get(R.id.btn_tgx101PinnedHeader) != 0 ? 84 : 48;
      for (Region r : regions(scene, state)) {
        int accent = r.rect.bottom <= headerBottom ? Theme.getColor(ColorId.headerText) : usual; // blue on the blue header can't be seen
        outline.reset();
        outline.addRoundRect(r.rect, Math.min(12, r.rect.height() / 2f), Math.min(12, r.rect.height() / 2f), Path.Direction.CW);
        if (pressed != null && pressed.rect.equals(r.rect)) {
          dash.setStyle(Paint.Style.FILL);
          dash.setColor(ColorUtils.alphaColor(.2f, accent));
          c.drawPath(outline, dash);
          dash.setStyle(Paint.Style.STROKE);
        }
        dash.setColor(ColorUtils.alphaColor(.85f, accent));
        c.drawPath(outline, dash);
      }
      c.restore();
    }

    private Region find (float x, float y) {
      float k = scale();
      List<Region> all = regions(scene, state);
      for (Region r : all) if (r.rect.contains(x / k, y / k)) return r;
      // a thin part (the system buttons' bar) takes a tap a little beside it too
      for (Region r : all) if (x / k >= r.rect.left - 8 && x / k <= r.rect.right + 8 && y / k >= r.rect.top - 8 && y / k <= r.rect.bottom + 8) return r;
      return null;
    }

    @Override
    public boolean onTouchEvent (MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          downX = e.getX();
          downY = e.getY();
          pressed = find(downX, downY);
          invalidate();
          return pressed != null;
        case MotionEvent.ACTION_MOVE:
          if (pressed != null && Math.max(Math.abs(e.getX() - downX), Math.abs(e.getY() - downY)) > Screen.getTouchSlop()) {
            pressed = null;
            invalidate();
          }
          return true;
        case MotionEvent.ACTION_UP: {
          Region r = pressed;
          pressed = null;
          invalidate();
          if (r != null && onRegion != null) {
            playSoundEffect(android.view.SoundEffectConstants.CLICK);
            onRegion.onRegion(r.items, r.actions);
          }
          return true;
        }
        case MotionEvent.ACTION_CANCEL:
          pressed = null;
          invalidate();
          return true;
      }
      return super.onTouchEvent(e);
    }
  }

  /** (user 2026-12-28, mockup «Темы вкладками и меню при выделении», variant А): a row that shows what it is about */
  public static final class PictureRow extends LinearLayout {
    private final TextView title, value;
    private final View mini;
    private int id;
    private String name = "";

    public PictureRow (Context context) {
      super(context);
      setOrientation(HORIZONTAL);
      setGravity(Gravity.CENTER_VERTICAL);
      setMinimumHeight(Screen.dp(80f));
      setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      setPadding(Screen.dp(16f), Screen.dp(10f), Screen.dp(16f), Screen.dp(10f));
      org.thunderdog.challegram.support.RippleSupport.setSimpleWhiteBackground(this);
      Views.setClickable(this);
      LinearLayout words = new LinearLayout(context);
      words.setOrientation(VERTICAL);
      title = new TextView(context);
      title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      title.setTypeface(Fonts.getRobotoRegular());
      words.addView(title);
      value = new TextView(context);
      value.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
      value.setTypeface(Fonts.getRobotoRegular());
      value.setPadding(0, Screen.dp(3f), 0, 0);
      words.addView(value);
      addView(words, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
      final Painter painter = new Painter(context);
      mini = new View(context) {
        private final Path clip = new Path();
        private final RectF rect = new RectF();

        @Override
        protected void onDraw (Canvas c) {
          updateColors(); // the theme may change while the page is open
          c.save();
          rect.set(0, 0, getWidth(), getHeight());
          clipToRound(c, clip, rect, Screen.dp(10f));
          c.scale(getWidth() / Painter.MINI_W, getHeight() / Painter.MINI_H);
          painter.mini(c, PictureRow.this.id);
          c.restore();
        }
      };
      prepare(mini);
      LayoutParams mp = new LayoutParams(Screen.dp(Painter.MINI_W), Screen.dp(Painter.MINI_H));
      mp.leftMargin = Screen.dp(12f);
      addView(mini, mp);
    }

    public void bind (int id, String name) {
      this.id = id;
      this.name = name;
      Item item = item(id);
      String line = Lang.getString(R.string.Tgx101SelectionMenuHint);
      if (item != null) for (int i = 0; i < item.values.length; i++) if (item.values[i] == value(id)) line = Lang.getString(item.names[i]);
      value.setText(line);
      setContentDescription(name + ", " + line);
      updateDot();
      updateColors();
      mini.invalidate();
    }

    void updateDot () {
      if (!Tgx101NewMarks.shows(id)) {
        title.setText(name);
        return;
      }
      // right after the last word, as in the other rows, however wide the screen is
      android.text.SpannableString text = new android.text.SpannableString(name + "\u00a0\u25cf");
      text.setSpan(new Dot(), text.length() - 1, text.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      title.setText(text);
    }

    private static final class Dot extends android.text.style.ReplacementSpan {
      @Override
      public int getSize (Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        return Screen.dp(11f);
      }

      @Override
      public void draw (Canvas c, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint paint) {
        int color = paint.getColor();
        paint.setColor(Theme.getColor(ColorId.iconActive));
        c.drawCircle(x + Screen.dp(6f), y - Screen.dp(5.5f), Screen.dp(4f), paint);
        paint.setColor(color);
      }
    }

    private int painted;

    private void updateColors () {
      int now = Theme.textAccentColor() * 31 + Theme.textDecentColor() * 7 + Theme.getColor(ColorId.iconActive);
      if (painted == now) return;
      painted = now;
      title.setTextColor(Theme.textAccentColor());
      value.setTextColor(Theme.textDecentColor());
      title.invalidate(); // the dot
    }
  }

  /** the tabs, the picture and the line under it */
  public static final class Board extends LinearLayout {
    private final Picture picture;
    private final LinearLayout tabs;
    private final TextView hint;
    private me.vkryl.core.lambda.RunnableInt onTab;

    public Board (Context context) {
      super(context);
      setOrientation(VERTICAL);
      setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      setPadding(Screen.dp(14f), Screen.dp(12f), Screen.dp(14f), Screen.dp(10f));
      tabs = new LinearLayout(context) { // as wide as the picture under them
        @Override
        protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
          super.onMeasure(MeasureSpec.makeMeasureSpec(Math.min(MeasureSpec.getSize(widthMeasureSpec), Screen.dp(400f)), MeasureSpec.EXACTLY), heightMeasureSpec);
        }
      };
      tabs.setOrientation(HORIZONTAL);
      LayoutParams bp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(36f));
      bp.gravity = Gravity.CENTER_HORIZONTAL;
      addView(tabs, bp);
      picture = new Picture(context);
      // the theme changed while the page is open: the picture is drawn anew by itself, the tabs kept the old colours
      picture.onPaint = () -> {
        if (paintedText != Theme.textAccentColor() || paintedFilling != Theme.fillingColor()) post(this::paintTabs);
      };
      LayoutParams pp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      pp.topMargin = Screen.dp(12f);
      pp.gravity = Gravity.CENTER_HORIZONTAL;
      addView(picture, pp);
      hint = new TextView(context);
      hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
      hint.setTypeface(Fonts.getRobotoRegular());
      hint.setGravity(Gravity.CENTER);
      hint.setPadding(0, Screen.dp(9f), 0, 0);
      addView(hint, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public void bind (int scene, me.vkryl.core.lambda.RunnableInt onTab, OnRegion onRegion) {
      this.onTab = onTab;
      picture.onRegion = onRegion;
      hint.setText(Lang.getString(R.string.Tgx101LookTapHint));
      hint.setTextColor(Theme.textDecentColor());
      setScene(scene);
    }

    private void setScene (int scene) {
      picture.scene = scene;
      picture.pressed = null;
      picture.invalidate();
      tabs.removeAllViews();
      for (int i = 0; i < TABS.length; i++) {
        final int index = i;
        boolean on = i == scene;
        TextView t = new TextView(getContext());
        t.setText(Lang.getString(TABS[i]));
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        t.setTypeface(on ? Fonts.getRobotoMedium() : Fonts.getRobotoRegular());
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Screen.dp(18f));
        t.setBackgroundDrawable(bg);
        Views.setClickable(t);
        t.setSelected(on);
        t.setOnClickListener(v -> {
          if (index == picture.scene) return;
          setScene(index);
          if (onTab != null) onTab.runWithInt(index);
        });
        LayoutParams p = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        if (i > 0) p.leftMargin = Screen.dp(6f);
        tabs.addView(t, p);
      }
      paintTabs();
    }

    private int paintedText, paintedFilling;

    private void paintTabs () {
      paintedText = Theme.textAccentColor();
      paintedFilling = Theme.fillingColor();
      hint.setTextColor(Theme.textDecentColor());
      for (int i = 0; i < tabs.getChildCount(); i++) {
        TextView t = (TextView) tabs.getChildAt(i);
        boolean on = t.isSelected();
        t.setTextColor(on ? Theme.getColor(ColorId.textNeutral) : paintedText);
        ((GradientDrawable) t.getBackground()).setColor(on ? ColorUtils.alphaColor(.18f, Theme.getColor(ColorId.textNeutral)) : paintedFilling);
      }
    }

    public void refresh () {
      picture.invalidate();
    }
  }

  /** one choice: the part of the picture it changes, with this value in it */
  private static final class Card extends View {
    private final Painter painter;
    private final Item item;
    private final State state;
    private final Path clip = new Path();
    private final RectF rect = new RectF();
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    boolean chosen;

    Card (Context context, Painter painter, Item item, int value) {
      super(context);
      this.painter = painter;
      this.item = item;
      this.state = new State().with(item.id, value);
      if (item.id == R.id.btn_tgx101SolidControls) state.over.put(R.id.btn_tgx101NavCapsule, 1); // the glass is seen on the bottom menu
      if (item.id == R.id.btn_tgx101HideChannelReactions) state.over.put(R.id.btn_tgx101HideAllReactions, 0); // shows its own difference
      if ((item.id == R.id.btn_tgx101CallPattern || item.id == R.id.btn_tgx101CallTheme || item.id == R.id.btn_tgx101CallNameColor) && value(R.id.btn_tgx101CallPhoto) == Settings.CALL_PHOTO_FULL_SCREEN) {
        state.over.put(R.id.btn_tgx101CallPhoto, Settings.CALL_PHOTO_CIRCLE); // from the search: a full-screen photo would hide the difference
      }
      line.setStyle(Paint.Style.STROKE);
      prepare(this);
    }

    @Override
    protected void onDraw (Canvas c) {
      float edge = Screen.dp(2f), w = getWidth(), h = getHeight();
      rect.set(edge, edge, w - edge, h - edge);
      c.save();
      clipToRound(c, clip, rect, Screen.dp(12f));
      // the part fills the card; what lies around it in the picture shows at the longer side
      float k = Math.min(w / item.crop.width(), h / item.crop.height());
      if (item.crop.height() <= 300) k = Math.max((w - edge * 2) / W, k); // the whole phone (side or bottom menu) is shown whole
      float sceneH = item.scene == SCENE_VIEWER ? VIEWER_H : H;
      float x = clamp(item.crop.centerX() - w / k / 2f, W - w / k), y = clamp(item.crop.centerY() - h / k / 2f, sceneH - h / k);
      if (item.scene == SCENE_GROUP) y = 0; // the group's name stays in sight on a wide card
      c.drawColor(Theme.backgroundColor());
      c.scale(k, k);
      c.translate(-x, -y);
      painter.draw(c, item.scene, state);
      c.restore();
      line.setStrokeWidth(Screen.dp(chosen ? 2f : 1f));
      line.setColor(chosen ? Theme.getColor(ColorId.iconActive) : Theme.separatorColor());
      c.drawRoundRect(rect, Screen.dp(12f), Screen.dp(12f), line);
    }

    private static float clamp (float v, float max) {
      return max <= 0 ? max / 2f : Math.max(0, Math.min(max, v));
    }
  }

  /** a card's name: on a narrow phone a long word gets smaller, not broken in two */
  private static final class Label extends TextView {
    private static final float SIZE = 13f, SMALLEST = 10f;

    Label (Context context) {
      super(context);
      setTextSize(TypedValue.COMPLEX_UNIT_DIP, SIZE);
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      float room = MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight() - 1f, widest = 0;
      TextPaint p = new TextPaint(getPaint());
      p.setTextSize(Screen.dp(SIZE));
      for (String word : getText().toString().split(" ")) widest = Math.max(widest, p.measureText(word));
      float size = MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED && widest > room && room > 0 ? Math.max(Screen.dp(SMALLEST), p.getTextSize() * room / widest) : p.getTextSize();
      if (Math.abs(getTextSize() - size) > .5f) setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
  }

  /** a setting in the sheet: its name and the cards of its choices, up to three in a row */
  /** what the tabs call the settings whose full names are too long for one; the others go by their own */
  private static final int[][] SHORT = {
    {R.id.btn_tgx101MessageOnline, R.string.Tgx101LookShortOnline},
    {R.id.btn_tgx101HideAllReactions, R.string.Tgx101LookShortReactionsAll},
    {R.id.btn_tgx101DeleteStyle, R.string.Tgx101LookShortDelete},
    {R.id.btn_tgx101MessageMenuBlocks, R.string.Tgx101LookShortMenuView},
    {R.id.btn_tgx101MessageMenuHand, R.string.Tgx101LookShortMenuHand},
    {R.id.btn_tgx101ViewerBar, R.string.Tgx101LookShortViewer},
    {R.id.btn_tgx101MediaDots, R.string.Tgx101LookShortDots},
    {R.id.btn_tgx101FloatingInput, R.string.Tgx101LookShortField},
    {R.id.btn_tgx101HideInputCamera, R.string.Tgx101LookShortCamera},
    {R.id.btn_tgx101VoiceAnim, R.string.Tgx101LookShortVoice},
    {R.id.btn_tgx101SendLook, R.string.Tgx101LookShortSend},
    {R.id.btn_tgx101NavCapsule, R.string.Tgx101LookShortMenuPlace},
    {R.id.btn_tgx101SolidControls, R.string.Tgx101LookShortGlass},
    {R.id.btn_tgx101ChatsFlat, R.string.Tgx101LookShortLines},
    {R.id.btn_tgx101ChatsTags, R.string.Tgx101LookShortTags},
    {R.id.btn_showCommentsButton, R.string.Tgx101LookShortComments},
    {R.id.btn_showChannelMuteButton, R.string.Tgx101LookShortMute},
    {R.id.btn_tgx101HideJoin, R.string.Tgx101LookShortJoin},
    {R.id.btn_tgx101HideDirect, R.string.Tgx101LookShortDirect},
    {R.id.btn_tgx101HideChannelReactions, R.string.Tgx101LookShortReactionsAll},
  };

  private static int shortTitle (Item item) {
    for (int[] s : SHORT) if (s[0] == item.id) return s[1];
    return item.title;
  }

  /** the settings shown together with this one: those of the same part of the picture as it is now; {items, actions} */
  static int[][] together (int id) {
    Item item = item(id);
    if (item != null) for (Region r : regions(tabOf(id), new State())) for (int other : r.items) if (other == id) return new int[][] {r.items, r.actions};
    return new int[][] {{id}, NONE};
  }

  /** (user 2026-12-23 «не понятно, что ниже есть что-то ещё» → mockup 1): several settings of one part stand under tabs,
   *  all named at once, instead of one under another. The tabs that don't fit go on to a second line, never out of sight */
  static View tabs (Context context, int[] items, int first, java.util.Map<Integer, View> pages) {
    final LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    final android.widget.FrameLayout stack = new android.widget.FrameLayout(context);
    final List<TextView> chips = new ArrayList<>();
    final me.vkryl.core.lambda.RunnableInt show = index -> {
      for (int i = 0; i < chips.size(); i++) {
        boolean on = i == index;
        TextView t = chips.get(i);
        t.setSelected(on);
        t.setTextColor(on ? Theme.getColor(ColorId.textNeutral) : Theme.textAccentColor());
        ((GradientDrawable) t.getBackground()).setColor(ColorUtils.alphaColor(on ? .18f : .08f, on ? Theme.getColor(ColorId.textNeutral) : Theme.textAccentColor()));
        View page = stack.getChildAt(i);
        boolean was = page.getVisibility() == View.VISIBLE;
        page.animate().cancel();
        page.setAlpha(1f);
        page.setVisibility(on ? View.VISIBLE : View.INVISIBLE); // the tallest keeps the height: the sheet doesn't jump
        if (on && !was && androidx.core.view.ViewCompat.isAttachedToWindow(page)) {
          page.setAlpha(0f);
          page.animate().alpha(1f).setDuration(140).start();
        }
      }
    };
    final int gap = Screen.dp(8f), side = Screen.dp(20f), full = Screen.currentWidth() - Screen.dp(16f), across = Screen.currentWidth() > Screen.dp(480f) ? Screen.dp(440f) : full, room = across - side * 2; // over the cards on a wide screen
    LinearLayout line = null;
    int used = 0;
    for (int id : items) {
      Item item = item(id);
      View page = pages.get(id);
      if (item == null || page == null) continue;
      final int index = chips.size();
      TextView t = new TextView(context);
      t.setText(Lang.getString(shortTitle(item)));
      t.setContentDescription(Lang.getString(item.title));
      t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
      t.setTypeface(Fonts.getRobotoMedium());
      t.setGravity(Gravity.CENTER);
      t.setSingleLine(true);
      t.setEllipsize(TextUtils.TruncateAt.END);
      t.setPadding(Screen.dp(14f), 0, Screen.dp(14f), 0);
      GradientDrawable bg = new GradientDrawable();
      bg.setCornerRadius(Screen.dp(18f));
      t.setBackgroundDrawable(bg);
      Views.setClickable(t);
      t.setOnClickListener(v -> show.runWithInt(index));
      t.measure(View.MeasureSpec.makeMeasureSpec(room, View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      int width = t.getMeasuredWidth();
      if (line == null || used + gap + width > room) {
        line = new LinearLayout(context);
        line.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(across < full ? room : ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(36f));
        if (across < full) lp.gravity = Gravity.CENTER_HORIZONTAL; else lp.leftMargin = lp.rightMargin = side;
        lp.topMargin = chips.isEmpty() ? Screen.dp(4f) : gap;
        column.addView(line, lp);
        used = -gap;
      }
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
      if (line.getChildCount() > 0) cp.leftMargin = gap;
      line.addView(t, cp);
      used += gap + width;
      chips.add(t);
      page.setVisibility(View.INVISIBLE);
      stack.addView(page, new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    sp.topMargin = Screen.dp(12f);
    column.addView(stack, sp);
    show.runWithInt(Math.max(0, Math.min(chips.size() - 1, first)));
    return column;
  }

  /** {@code named}: with its name over the cards; under a tab the tab names it */
  static LinearLayout choices (Context context, Item item, boolean named, me.vkryl.core.lambda.RunnableInt onPick) {
    final boolean wide = Screen.currentWidth() > Screen.dp(480f);
    LinearLayout column = new LinearLayout(context);
    column.setOrientation(LinearLayout.VERTICAL);
    TextView title = new TextView(context);
    title.setText(Lang.getString(item.title));
    title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    title.setTypeface(Fonts.getRobotoMedium());
    title.setTextColor(Theme.textAccentColor());
    title.setPadding(Screen.dp(20f), Screen.dp(10f), Screen.dp(20f), Screen.dp(8f));
    if (named) {
      LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(wide ? Screen.dp(440f) : ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); // over its cards
      tp.gravity = Gravity.CENTER_HORIZONTAL;
      column.addView(title, tp);
    }
    final Painter painter = new Painter(context);
    final List<Card> cards = new ArrayList<>();
    final List<TextView> labels = new ArrayList<>();
    final Runnable mark = () -> {
      int now = value(item.id);
      for (int i = 0; i < cards.size(); i++) {
        boolean on = item.values[i] == now;
        cards.get(i).chosen = on;
        cards.get(i).invalidate();
        labels.get(i).setText((on ? "✓\u00a0" : "") + Lang.getString(item.names[i]));
        labels.get(i).setTextColor(on ? Theme.getColor(ColorId.textNeutral) : Theme.textAccentColor());
      }
    };
    // (user 2026-12-23 «максимальный размер… но чтобы это была одна полоса»): not over 128, so the picture behind stays in sight
    float height = item.crop.height() > 160 ? wide && item.scene == SCENE_GROUP ? 156f : 128f : 88f;
    LinearLayout row = null;
    for (int i = 0; i < item.values.length; i++) {
      if (i % 3 == 0) {
        row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(Screen.dp(16f), 0, Screen.dp(16f), Screen.dp(4f));
        // on a tablet the cards keep a phone's width too: stretched, they showed a strip of the picture
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(wide ? Screen.dp(440f) : ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.gravity = Gravity.CENTER_HORIZONTAL;
        column.addView(row, rp);
      }
      final int value = item.values[i];
      LinearLayout cell = new LinearLayout(context);
      cell.setOrientation(LinearLayout.VERTICAL);
      Card card = new Card(context, painter, item, value);
      cell.addView(card, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(height)));
      TextView label = new Label(context);
      label.setTypeface(Fonts.getRobotoRegular());
      label.setGravity(Gravity.CENTER);
      label.setMaxLines(3);
      label.setEllipsize(TextUtils.TruncateAt.END);
      label.setPadding(Screen.dp(2f), Screen.dp(5f), Screen.dp(2f), Screen.dp(6f));
      cell.addView(label, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      cards.add(card);
      labels.add(label);
      Views.setClickable(cell);
      cell.setOnClickListener(v -> {
        if (value(item.id) == value) return;
        onPick.runWithInt(value);
        mark.run();
      });
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
      cp.leftMargin = cp.rightMargin = Screen.dp(4f);
      row.addView(cell, cp);
    }
    if (item.values.length > 3 && item.values.length % 3 != 0) { // the last row keeps the same width of cards
      row.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 3 - item.values.length % 3));
    }
    mark.run();
    return column;
  }
}
