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
package org.thunderdog.challegram.data;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.DoubleImageReceiver;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.mediaview.MediaViewDelegate;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.mediaview.data.MediaStack;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.CollageContext;
import org.thunderdog.challegram.util.text.BlockSwitches;
import org.thunderdog.challegram.util.text.Highlight;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.util.text.TextStyleProvider;
import org.thunderdog.challegram.util.text.TextWrapper;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import tgx.td.Td;

/**
 * TGx101 (user 2026-12-25, mockups «Посты из блоков»): a post made of blocks as its author laid it out, right in the
 * chat — photos from edge to edge, a set of photos that is swiped, tables, sections that open, buttons.
 *
 * The blocks stand one under another ({@link Column}); everything is drawn at its real place in the view, never through a
 * moved canvas: texts and media remember where they were drawn, touches and the media viewer's flight rely on it.
 */
public class TGMessageRich extends TGMessage {
  private static final int MAX_TEXT = 4000;
  private static final long FILE_KEYS = 10_000L; // the pictures of the files go after the post's own
  private static final long TEXT_KEYS = 1_000_000L; // the emoji of each text have their own range of keys

  private static final float GAP = 9f, GAP_HEADING = 13f, GAP_MEDIA = 10f, GAP_PLATES = 6f;
  private static final float PLATE_RADIUS = 12f, PLATE_PADDING = 12f;
  private static final float MAX_MEDIA_RATIO = 1.25f, MIN_MEDIA_RATIO = .3f;

  private @NonNull TdApi.FormattedText text = new TdApi.FormattedText("", new TdApi.TextEntity[0]); // the whole post in words
  private Column blocks; // the post
  private @Nullable Column flat; // its media and one text: a translation or a summary
  private final List<Media> media = new ArrayList<>();
  private final List<FileBlock> files = new ArrayList<>(); // songs, files, voices
  private int textLength;
  private boolean hasHidden;

  public TGMessageRich (MessagesManager context, TdApi.Message msg, TdApi.MessageRichMessage content) {
    super(context, msg);
    setBlocks(content.message);
  }

  public TdApi.FormattedText getText () {
    return text;
  }

  private Column shown () {
    return flat != null ? flat : blocks;
  }

  // Blocks → what is drawn

  private void setBlocks (@Nullable TdApi.RichMessage rich) {
    destroyBlocks();
    this.text = Tgx101RichMessage.toText(rich);
    this.textLength = 0;
    this.hasHidden = rich != null && !rich.isFull;
    this.blocks = new Column();
    if (rich != null && rich.blocks != null) {
      parse(rich.blocks, blocks);
    }
    hideSubscribeLine();
    if (blocks.items.isEmpty()) {
      String hint = Lang.getString(R.string.RichMessageOpenHint);
      blocks.add(new Words(new TdApi.FormattedText(hint, new TdApi.TextEntity[] {new TdApi.TextEntity(0, hint.length(), new TdApi.TextEntityTypeItalic())}), Words.BODY));
      hasHidden = true;
    }
    if (hasHidden) {
      // A link at the end opens the whole post in the page viewer
      String open = Lang.getString(R.string.RichMessageOpenFull);
      String url = Tgx101RichMessage.OPEN_LINK_PREFIX + "chat=" + msg.chatId + "&msg=" + msg.id;
      blocks.add(new Words(new TdApi.FormattedText(open, new TdApi.TextEntity[] {new TdApi.TextEntity(0, open.length(), new TdApi.TextEntityTypeTextUrl(url))}), Words.BODY));
    }
    buildFlat();
  }

  private void destroyBlocks () {
    if (flat != null) {
      for (Block block : flat.items) {
        if (block instanceof Words) block.destroy(); // the media are the post's own
      }
      flat = null;
    }
    if (blocks != null) {
      blocks.destroy();
      blocks = null;
    }
    media.clear();
    files.clear();
    opened = null;
  }

  /** the channel's «Subscribe» line at the end is hidden here as in other posts (Tgx101Text) */
  private void hideSubscribeLine () {
    if (blocks.items.isEmpty()) return;
    Block last = blocks.items.get(blocks.items.size() - 1);
    if (!(last instanceof Words) || blocks.items.size() == 1) return;
    Words words = (Words) last;
    TdApi.FormattedText probe = Td.concat(new TdApi.FormattedText(".\n", new TdApi.TextEntity[0]), words.formatted);
    TdApi.FormattedText result = Tgx101Text.displayText(this, probe);
    if (result == null || result == probe || result.text.length() >= probe.text.length()) return;
    blocks.items.remove(last);
    last.destroy();
    if (result.text.length() > 2) {
      blocks.add(new Words(Td.substring(result, 2), words.style));
    }
  }

  private void parse (@Nullable TdApi.PageBlock[] pageBlocks, Column out) {
    if (pageBlocks == null) return;
    for (TdApi.PageBlock block : pageBlocks) {
      if (block == null) continue;
      if (textLength >= MAX_TEXT) {
        hasHidden = true;
        return;
      }
      parse(block, out);
    }
  }

  private void parse (TdApi.PageBlock block, Column out) {
    switch (block.getConstructor()) {
      case TdApi.PageBlockCover.CONSTRUCTOR:
        parse(((TdApi.PageBlockCover) block).cover, out);
        return;
      case TdApi.PageBlockAnchor.CONSTRUCTOR:
        return;
      case TdApi.PageBlockDivider.CONSTRUCTOR:
        out.add(new Divider());
        return;

      case TdApi.PageBlockTitle.CONSTRUCTOR:
        heading(((TdApi.PageBlockTitle) block).title, Words.TITLE, out);
        return;
      case TdApi.PageBlockHeader.CONSTRUCTOR:
        heading(((TdApi.PageBlockHeader) block).header, Words.TITLE, out);
        return;
      case TdApi.PageBlockSubheader.CONSTRUCTOR:
        heading(((TdApi.PageBlockSubheader) block).subheader, Words.SUBTITLE, out);
        return;
      case TdApi.PageBlockSectionHeading.CONSTRUCTOR: {
        TdApi.PageBlockSectionHeading heading = (TdApi.PageBlockSectionHeading) block;
        heading(heading.text, heading.size <= 2 ? Words.TITLE : heading.size <= 4 ? Words.SUBTITLE : Words.BODY, out);
        return;
      }
      case TdApi.PageBlockParagraph.CONSTRUCTOR:
        paragraph(((TdApi.PageBlockParagraph) block).text, out);
        return;

      case TdApi.PageBlockPhoto.CONSTRUCTOR:
      case TdApi.PageBlockVideo.CONSTRUCTOR:
      case TdApi.PageBlockAnimation.CONSTRUCTOR: {
        Media item = newMedia(block);
        if (item != null) {
          List<Media> single = new ArrayList<>(1);
          single.add(item);
          out.add(new Gallery(single));
        }
        caption(captionOf(block), out);
        return;
      }
      case TdApi.PageBlockAudio.CONSTRUCTOR:
      case TdApi.PageBlockDocument.CONSTRUCTOR:
      case TdApi.PageBlockVoiceNote.CONSTRUCTOR: {
        TdApi.Message file = Tgx101RichMessage.fileMessage(msg, block);
        if (file != null) {
          FileBlock item = new FileBlock(files.size(), file);
          files.add(item);
          out.add(item);
        }
        caption(captionOf(block), out);
        return;
      }
      case TdApi.PageBlockSlideshow.CONSTRUCTOR: {
        TdApi.PageBlockSlideshow show = (TdApi.PageBlockSlideshow) block;
        List<Media> items = newMedia(show.blocks);
        if (items == null) {
          parse(show.blocks, out);
        } else if (!items.isEmpty()) {
          out.add(new Gallery(items));
        }
        caption(show.caption, out);
        return;
      }
      case TdApi.PageBlockCollage.CONSTRUCTOR: {
        TdApi.PageBlockCollage collage = (TdApi.PageBlockCollage) block;
        List<Media> items = newMedia(collage.blocks);
        if (items == null) {
          parse(collage.blocks, out);
        } else if (items.size() == 1) {
          out.add(new Gallery(items));
        } else if (!items.isEmpty()) {
          out.add(new Collage(items));
        }
        caption(collage.caption, out);
        return;
      }

      case TdApi.PageBlockTable.CONSTRUCTOR: {
        TdApi.PageBlockTable table = (TdApi.PageBlockTable) block;
        TdApi.FormattedText caption = table.caption != null ? Tgx101RichMessage.toText(new TdApi.RichTextBold(table.caption)) : null;
        if (!Td.isEmpty(caption)) {
          out.add(words(caption, Words.TABLE_CAPTION));
        }
        Table parsed = new Table(table);
        if (parsed.columns > 0) {
          out.add(parsed);
        }
        return;
      }
      case TdApi.PageBlockDetails.CONSTRUCTOR: {
        TdApi.PageBlockDetails details = (TdApi.PageBlockDetails) block;
        int length = textLength;
        Section section = new Section(details);
        if (!details.isOpen) {
          textLength = length + section.header.formatted.text.length(); // folded: it doesn't make the post long
        }
        out.add(section);
        return;
      }
      case TdApi.PageBlockButtonRow.CONSTRUCTOR: {
        TdApi.InlineButton[] buttons = ((TdApi.PageBlockButtonRow) block).buttons;
        if (buttons != null && buttons.length > 0) {
          out.add(new Buttons(buttons));
        }
        return;
      }

      case TdApi.PageBlockBlockQuote.CONSTRUCTOR: {
        TdApi.PageBlock[] inner = ((TdApi.PageBlockBlockQuote) block).blocks;
        if (hasFigures(inner)) {
          parse(inner, out);
          paragraph(((TdApi.PageBlockBlockQuote) block).credit, out);
          return;
        }
        break;
      }
      case TdApi.PageBlockExpandableBlockQuote.CONSTRUCTOR: {
        TdApi.PageBlock[] inner = ((TdApi.PageBlockExpandableBlockQuote) block).blocks;
        if (hasFigures(inner)) {
          parse(inner, out);
          paragraph(((TdApi.PageBlockExpandableBlockQuote) block).credit, out);
          return;
        }
        break;
      }
      case TdApi.PageBlockList.CONSTRUCTOR: {
        TdApi.PageBlockListItem[] items = ((TdApi.PageBlockList) block).items;
        boolean figures = false;
        for (TdApi.PageBlockListItem item : items) figures |= hasFigures(item.blocks);
        if (figures) {
          for (TdApi.PageBlockListItem item : items) {
            if (hasFigures(item.blocks)) {
              parse(item.blocks, out);
            } else {
              simple(new TdApi.PageBlockList(new TdApi.PageBlockListItem[] {item}), out);
            }
          }
          return;
        }
        break;
      }
    }
    simple(block, out);
  }

  /** only spaces, line breaks and invisible signs: authors put such paragraphs for distance, the blocks have their own */
  private static boolean isBlank (TdApi.FormattedText formatted) {
    if (Td.isEmpty(formatted)) return true;
    for (int i = 0; i < formatted.text.length(); i++) {
      char c = formatted.text.charAt(i);
      if (!(Character.isWhitespace(c) || Character.isSpaceChar(c) || Character.getType(c) == Character.FORMAT || c == '\u2800' || c == '\u3164')) return false;
    }
    return true;
  }

  /** has something that isn't words */
  private static boolean hasFigures (@Nullable TdApi.PageBlock[] pageBlocks) {
    if (pageBlocks == null) return false;
    for (TdApi.PageBlock block : pageBlocks) {
      switch (block.getConstructor()) {
        case TdApi.PageBlockPhoto.CONSTRUCTOR:
        case TdApi.PageBlockVideo.CONSTRUCTOR:
        case TdApi.PageBlockAnimation.CONSTRUCTOR:
        case TdApi.PageBlockAudio.CONSTRUCTOR:
        case TdApi.PageBlockDocument.CONSTRUCTOR:
        case TdApi.PageBlockVoiceNote.CONSTRUCTOR:
        case TdApi.PageBlockCollage.CONSTRUCTOR:
        case TdApi.PageBlockSlideshow.CONSTRUCTOR:
        case TdApi.PageBlockTable.CONSTRUCTOR:
        case TdApi.PageBlockDetails.CONSTRUCTOR:
        case TdApi.PageBlockButtonRow.CONSTRUCTOR:
          return true;
        case TdApi.PageBlockBlockQuote.CONSTRUCTOR:
          if (hasFigures(((TdApi.PageBlockBlockQuote) block).blocks)) return true;
          break;
        case TdApi.PageBlockExpandableBlockQuote.CONSTRUCTOR:
          if (hasFigures(((TdApi.PageBlockExpandableBlockQuote) block).blocks)) return true;
          break;
        case TdApi.PageBlockList.CONSTRUCTOR:
          for (TdApi.PageBlockListItem item : ((TdApi.PageBlockList) block).items) {
            if (hasFigures(item.blocks)) return true;
          }
          break;
      }
    }
    return false;
  }

  private Words words (TdApi.FormattedText formatted, int style) {
    textLength += formatted.text.length();
    return new Words(formatted, style);
  }

  /** a block of words as it is: a quote, a list, code */
  private void simple (TdApi.PageBlock block, Column out) {
    Tgx101RichMessage.Builder b = new Tgx101RichMessage.Builder();
    b.block(block);
    TdApi.FormattedText formatted = b.build();
    hasHidden |= b.hasHiddenContent;
    if (!isBlank(formatted)) {
      out.add(words(formatted, Words.BODY));
    }
    buttons(b.buttons, out);
  }

  private void heading (@Nullable TdApi.RichText richText, int style, Column out) {
    if (richText == null) return;
    TdApi.FormattedText formatted = Tgx101RichMessage.toText(new TdApi.RichTextBold(richText));
    if (!isBlank(formatted)) {
      out.add(words(formatted, style));
    }
  }

  private void paragraph (@Nullable TdApi.RichText richText, Column out) {
    if (richText == null) return;
    Tgx101RichMessage.Builder b = new Tgx101RichMessage.Builder();
    b.linkButtons = false;
    b.rich(richText);
    if (!b.buttons.isEmpty() && !StringUtils.isEmptyOrBlank(b.text.toString())) {
      // buttons among words: the ones that open a link stay in the line as links, the rest go under it
      b = new Tgx101RichMessage.Builder();
      b.rich(richText);
    }
    TdApi.FormattedText formatted = b.build();
    if (!isBlank(formatted)) {
      out.add(words(formatted, Words.BODY));
    }
    buttons(b.buttons, out);
  }

  private void buttons (List<TdApi.InlineButton> buttons, Column out) {
    if (!buttons.isEmpty()) {
      out.add(new Buttons(buttons.toArray(new TdApi.InlineButton[0])));
    }
  }

  private void caption (@Nullable TdApi.PageBlockCaption caption, Column out) {
    if (caption == null) return;
    for (TdApi.RichText richText : new TdApi.RichText[] {caption.text, caption.credit}) {
      TdApi.FormattedText formatted = Tgx101RichMessage.toText(richText);
      if (!isBlank(formatted)) {
        out.add(words(formatted, Words.CAPTION));
      }
    }
  }

  private static @Nullable TdApi.PageBlockCaption captionOf (TdApi.PageBlock block) {
    switch (block.getConstructor()) {
      case TdApi.PageBlockPhoto.CONSTRUCTOR: return ((TdApi.PageBlockPhoto) block).caption;
      case TdApi.PageBlockVideo.CONSTRUCTOR: return ((TdApi.PageBlockVideo) block).caption;
      case TdApi.PageBlockAnimation.CONSTRUCTOR: return ((TdApi.PageBlockAnimation) block).caption;
      case TdApi.PageBlockAudio.CONSTRUCTOR: return ((TdApi.PageBlockAudio) block).caption;
      case TdApi.PageBlockDocument.CONSTRUCTOR: return ((TdApi.PageBlockDocument) block).caption;
      case TdApi.PageBlockVoiceNote.CONSTRUCTOR: return ((TdApi.PageBlockVoiceNote) block).caption;
    }
    return null;
  }

  /** null — there is something else among them */
  private @Nullable List<Media> newMedia (TdApi.PageBlock[] pageBlocks) {
    for (TdApi.PageBlock block : pageBlocks) {
      switch (block.getConstructor()) {
        case TdApi.PageBlockPhoto.CONSTRUCTOR:
        case TdApi.PageBlockVideo.CONSTRUCTOR:
        case TdApi.PageBlockAnimation.CONSTRUCTOR:
          continue;
      }
      return null;
    }
    List<Media> items = new ArrayList<>(pageBlocks.length);
    for (TdApi.PageBlock block : pageBlocks) {
      Media item = newMedia(block);
      if (item != null) items.add(item);
    }
    return items;
  }

  private @Nullable Media newMedia (TdApi.PageBlock block) {
    MediaWrapper wrapper = null;
    boolean spoiler = false;
    String url = null;
    switch (block.getConstructor()) {
      case TdApi.PageBlockPhoto.CONSTRUCTOR: {
        TdApi.PageBlockPhoto photo = (TdApi.PageBlockPhoto) block;
        if (photo.photo != null && photo.photo.sizes.length > 0) {
          wrapper = new MediaWrapper(context(), tdlib, photo.photo, msg.chatId, msg.id, this, false);
          spoiler = photo.hasSpoiler;
          url = photo.url;
        }
        break;
      }
      case TdApi.PageBlockVideo.CONSTRUCTOR: {
        TdApi.PageBlockVideo video = (TdApi.PageBlockVideo) block;
        if (video.video != null) {
          wrapper = new MediaWrapper(context(), tdlib, video.video, null, msg.chatId, msg.id, this, false);
          spoiler = video.hasSpoiler;
        }
        break;
      }
      case TdApi.PageBlockAnimation.CONSTRUCTOR: {
        TdApi.PageBlockAnimation animation = (TdApi.PageBlockAnimation) block;
        if (animation.animation != null) {
          wrapper = new MediaWrapper(context(), tdlib, animation.animation, msg.chatId, msg.id, this, false);
          spoiler = animation.hasSpoiler;
        }
        break;
      }
    }
    if (wrapper == null) return null;
    Media item = new Media(media.size(), wrapper, captionOf(block), url);
    wrapper.setNeedRound(false, false, false, false);
    wrapper.setNoRoundedCorners();
    wrapper.setViewProvider(currentViews);
    wrapper.setRevealOnTap(spoiler);
    wrapper.setOnClickListener((view, clicked) -> {
      if (clicked.tgx101HasSpoiler()) return false; // the first tap shows it
      return onMediaClick(view, item);
    });
    media.add(item);
    return item;
  }

  // Layout

  private int buildWidth, bleed;

  private boolean isJournalPost () {
    return tgx101Journal() && !isOutgoing();
  }

  /** the media touch the bubble's edges; a repost and the looks without a bubble keep them between the margins */
  private int computeBleed () {
    return useBubbles() && useBubble() && !useForward() && !isJournalPost() ? getBubbleContentPadding() : 0;
  }

  /** a post that begins with a photo: it touches the bubble's top as well */
  private int topShift () {
    Column shown = shown();
    if (bleed == 0 || shown.items.isEmpty() || !shown.items.get(0).isMedia()) return 0;
    return hasSpecialPaddingTop() ? 0 : getBubblePaddingTop();
  }

  private int textOffset () {
    Column shown = shown();
    return shown.items.isEmpty() || shown.items.get(0).isMedia() || shown.items.get(0) instanceof FileBlock ? 0 : getTextTopOffset();
  }

  @Override
  protected int getBubbleContentPadding () {
    return xBubblePadding + xBubblePaddingSmall;
  }

  @Override
  protected void buildContent (int maxWidth) {
    buildWidth = Math.max(maxWidth, computeBubbleTimePartWidth(false));
    // a phone on its side, a tablet: a photo as wide as the screen is too tall. Not in a card as wide as the chat (feed):
    // the post takes its whole inner width there, as albums do, or an empty strip is left on the right
    if (Screen.widestSide() != Screen.currentHeight() && !(tgx101Feed() && !isOutgoing())) {
      buildWidth = Math.min(buildWidth, Math.max(getSmallestMaxContentWidth(), Screen.dp(320f)));
    }
    bleed = computeBleed();
    shown().build(buildWidth, bleed);
  }

  @Override
  protected int getContentHeight () {
    return Math.max(0, shown().height() + textOffset() - topShift());
  }

  @Override
  protected int getContentWidth () {
    Column shown = shown();
    return shown.isWide() ? buildWidth : Math.min(buildWidth, shown.width());
  }

  @Override
  protected int getBottomLineContentWidth () {
    List<Block> items = shown().items;
    Block last = items.isEmpty() ? null : items.get(items.size() - 1);
    if (last instanceof FileBlock) return ((FileBlock) last).component.getLastLineWidth();
    if (!(last instanceof Words) || ((Words) last).style == Words.TABLE_CAPTION) return BOTTOM_LINE_EXPAND_HEIGHT;
    TextWrapper wrapper = ((Words) last).wrapper;
    if (Lang.rtl() == wrapper.getLastLineIsRtl() &&
      !(Config.CODE_BLOCK_TIME_BELOW && wrapper.endsWithCodeBlock()) &&
      !wrapper.endsWithExpandableQuote()) {
      return wrapper.getLastLineWidth();
    }
    return BOTTOM_LINE_EXPAND_HEIGHT;
  }

  @Override
  protected boolean tgx101TimeBesideForwardedCaption () {
    return true;
  }

  @Override
  protected int getFooterPaddingTop () {
    return Screen.dp(7f);
  }

  // Draw

  @Override
  public boolean needComplexReceiver () {
    return true;
  }

  private final Path clipPath = new Path();

  @Override
  protected void drawContent (MessageView view, Canvas c, int startX, int startY, int maxWidth, ComplexReceiver receiver) {
    int y = startY - topShift() + textOffset();
    int width = shown().isWide() ? buildWidth : Math.max(getContentWidth(), 1);
    shown().draw(view, c, startX, y, width, receiver, getTranslationLoadingAlphaValue());
    drawShort(c, startX, startY, width);
  }

  @Override
  protected void drawContent (MessageView view, Canvas c, int startX, int startY, int maxWidth) {
    drawContent(view, c, startX, startY, maxWidth, view.getComplexReceiver());
  }

  private int plateColor () {
    return ColorUtils.alphaColor(Theme.isDark() ? .06f : .05f, getTextColor());
  }

  private int getBlockLineColor () {
    return ColorUtils.alphaColor(Theme.isDark() ? .14f : .13f, getTextColor());
  }

  // Images

  @Override
  public void requestMediaContent (ComplexReceiver receiver, boolean invalidate, int invalidateArg) {
    List<Media> visible = new ArrayList<>();
    shown().collectMedia(visible);
    for (Media item : media) {
      if (visible.contains(item)) {
        item.wrapper.requestPreview(receiver.getPreviewReceiver(item.index));
        if (item.wrapper.needGif()) {
          item.wrapper.requestGif(receiver.getGifReceiver(item.index));
        } else {
          item.wrapper.requestImage(receiver.getImageReceiver(item.index));
        }
      } else {
        receiver.clearReceivers(item.index);
      }
    }
    receiver.clearReceiversRange(media.size(), FILE_KEYS);
    for (FileBlock file : files) file.requestMedia(receiver);
    receiver.clearReceiversWithHigherKey(FILE_KEYS + files.size());
  }

  private List<Words> allWords (boolean onlyShown) {
    List<Words> list = new ArrayList<>();
    shown().collectWords(list, onlyShown);
    return list;
  }

  @Override
  public void requestTextMedia (ComplexReceiver receiver) {
    List<Words> words = allWords(false);
    long key = 0;
    for (Words item : words) {
      if (item.wrapper.hasMedia()) {
        item.wrapper.requestMedia(receiver, key, TEXT_KEYS);
        receiver.clearReceiversRange(key + item.wrapper.getMaxMediaCount(), key + TEXT_KEYS);
      } else {
        receiver.clearReceiversRange(key, key + TEXT_KEYS);
      }
      key += TEXT_KEYS;
    }
    receiver.clearReceiversWithHigherKey(key);
  }

  @Override
  public void autoDownloadContent (TdApi.ChatType type) {
    for (Media item : media) {
      item.wrapper.getFileProgress().downloadAutomatically(type);
    }
    for (FileBlock file : files) file.component.getFileProgress().downloadAutomatically(type);
  }

  @Override
  protected void onMessageAttachedToView (@NonNull MessageView view, boolean attached) {
    for (Media item : media) {
      item.wrapper.getFileProgress().notifyInvalidateTargetsChanged();
    }
    for (FileBlock file : files) file.component.getFileProgress().notifyInvalidateTargetsChanged();
  }

  @Override
  protected void onMessageIdChanged (long oldMessageId, long newMessageId, boolean success) {
    for (Media item : media) {
      item.wrapper.updateMessageId(oldMessageId, newMessageId, success);
    }
    for (FileBlock file : files) {
      file.message.id = newMessageId;
      file.component.getFileProgress().updateMessageId(oldMessageId, newMessageId, success);
    }
    blocks.updateMessageId(oldMessageId, newMessageId);
  }

  @Override
  protected void onMessageContainerDestroyed () {
    destroyBlocks();
    blocks = new Column();
  }

  // Edits

  @Override
  protected boolean onMessageContentChanged (TdApi.Message message, TdApi.MessageContent oldContent, TdApi.MessageContent newContent, boolean isBottomMessage) {
    updateMessageContent(message, newContent, isBottomMessage);
    return true;
  }

  @Override
  protected boolean updateMessageContent (TdApi.Message message, TdApi.MessageContent newContent, boolean isBottomMessage) {
    if (newContent.getConstructor() != TdApi.MessageRichMessage.CONSTRUCTOR) return false;
    TdApi.RichMessage now = ((TdApi.MessageRichMessage) newContent).message;
    List<Section> before = new ArrayList<>(), after = new ArrayList<>();
    blocks.collectSections(before);
    boolean[] open = new boolean[before.size()];
    for (int i = 0; i < open.length; i++) open[i] = before.get(i).open.getValue();
    message.content = newContent;
    summary = null;
    summaryShown = false;
    setBlocks(now);
    blocks.collectSections(after);
    if (after.size() == open.length) { // the sections the reader opened stay open
      for (int i = 0; i < open.length; i++) after.get(i).open.setValue(open[i], false);
    }
    rebuildContent();
    invalidateContentReceiver();
    invalidateTextMediaReceiver();
    invalidate();
    return true;
  }

  // Touch

  private @Nullable Words lastTouchedWords;

  @Override
  public boolean onTouchEvent (MessageView view, MotionEvent e) {
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
      lastTouchedWords = null;
      for (Words words : allWords(true)) {
        if (words.contains(e.getX(), e.getY())) lastTouchedWords = words;
      }
    }
    if (shortTouch(view, e)) return true;
    if (super.onTouchEvent(view, e)) return true;
    return shown().onTouch(view, e);
  }

  @Override
  public boolean performLongPress (View view, float x, float y) {
    boolean res = super.performLongPress(view, x, y);
    return shown().onLongPress(view) || res;
  }

  private static MotionEvent cancelOf (MotionEvent e) {
    MotionEvent cancel = MotionEvent.obtain(e);
    cancel.setAction(MotionEvent.ACTION_CANCEL);
    return cancel;
  }

  // Text selection, quotes, highlights

  private @Nullable Words selectable () {
    List<Words> words = allWords(true);
    if (lastTouchedWords != null && words.contains(lastTouchedWords)) return lastTouchedWords;
    return words.isEmpty() ? null : words.get(0);
  }

  @Override
  public @Nullable Text tgx101SelectableText () {
    Words words = selectable();
    return words != null ? words.wrapper.getCurrent() : null;
  }

  @Override
  public @Nullable TdApi.FormattedText tgx101SelectableFormatted () {
    Words words = selectable();
    return words != null ? words.formatted : null;
  }

  @Override
  public boolean tgx101SelectableIsTranscription () {
    return true; // the server counts a quote's place in a plain text, blocks have none: the words go as a quote in the reply
  }

  @Override
  protected boolean tgx101DrawQuoteHighlight (Canvas c, float factor, long elapsed) {
    for (Words words : allWords(true)) {
      if (tgx101DrawQuoteIn(c, words.wrapper.getCurrent(), factor, elapsed)) return true;
    }
    return false;
  }

  @Override
  protected void onUpdateHighlightedText () {
    if (blocks == null) return;
    for (Words words : allWords(false)) words.makeWrapper();
    rebuildContent();
    invalidateTextMediaReceiver();
  }

  // Quotes that open, code that wraps

  @Override
  protected int getSwitchingTextCount () {
    return blocks != null ? allWords(false).size() : 0;
  }

  @Override
  protected @Nullable Text getSwitchingText (int index) {
    List<Words> words = allWords(false);
    return index < words.size() ? words.get(index).wrapper.getCurrent() : null;
  }

  @Override
  protected @Nullable BlockSwitches getBlockSwitches (int index) {
    List<Words> words = allWords(false);
    return index < words.size() ? words.get(index).switches : null;
  }

  @Override
  protected boolean isSwitchingTextTranslated (int index) {
    return flat != null;
  }

  @Override
  protected long getSwitchingTextMessageId (int index) {
    return (index + 1L) << 3; // tells the texts of one post apart
  }

  // Translation and summary: the media, then one text

  private @Nullable TdApi.FormattedText translatedText, summary;
  private boolean summaryShown, summaryLoading;

  private void buildFlat () {
    if (flat != null) {
      for (Block block : flat.items) {
        if (block instanceof Words) block.destroy();
      }
      flat = null;
    }
    TdApi.FormattedText shown = translatedText != null ? translatedText : summaryShown && summary != null ? summaryText(summary) : null;
    if (shown == null) return;
    Column column = new Column();
    for (Block block : blocks.items) {
      if (block.isMedia() || block instanceof FileBlock) column.add(block);
    }
    column.add(new Words(shown, Words.BODY));
    flat = column;
  }

  private void rebuildFlat () {
    buildFlat();
    rebuildAndUpdateContent();
    invalidateContentReceiver();
    invalidateTextMediaReceiver();
  }

  @Nullable
  @Override
  public TdApi.FormattedText getTextToTranslateImpl () {
    return text;
  }

  @Override
  protected void setTranslationResult (@Nullable TdApi.FormattedText text) {
    translatedText = text;
    rebuildFlat();
    super.setTranslationResult(text);
  }

  private static TdApi.FormattedText summaryText (TdApi.FormattedText summary) {
    String head = "✨ " + Lang.getString(R.string.Tgx101AiShort), body = summary.text.trim(), more = Lang.getString(R.string.Tgx101AiShowFull);
    List<TdApi.TextEntity> list = new ArrayList<>();
    int start = head.length() + 2;
    list.add(new TdApi.TextEntity(0, head.length(), new TdApi.TextEntityTypeBold()));
    if (summary.entities != null) {
      for (TdApi.TextEntity e : summary.entities) {
        if (e.offset + e.length <= body.length()) list.add(new TdApi.TextEntity(start + e.offset, e.length, e.type));
      }
    }
    list.add(new TdApi.TextEntity(start + body.length() + 2, more.length(), new TdApi.TextEntityTypeTextUrl(TGMessageText.TGX101_FULL_LINK)));
    return new TdApi.FormattedText(head + "\n\n" + body + "\n\n" + more, list.toArray(new TdApi.TextEntity[0]));
  }

  @Override
  public boolean tgx101CanSummarize () {
    return Settings.instance().tgx101AiSummary() && translatedText == null
      && (!StringUtils.isEmpty(msg.summaryLanguageCode) || Tgx101OwnAi.canSummarizeLong(text.text));
  }

  @Override
  public boolean tgx101SummaryShown () {
    return summaryShown;
  }

  @Override
  public boolean tgx101ToggleSummary () {
    if (!tgx101CanSummarize()) return false;
    if (summaryShown || summary != null) {
      summaryShown = !summaryShown;
      rebuildFlat();
      return true;
    }
    if (summaryLoading) return true;
    summaryLoading = true;
    invalidate();
    String pack = Lang.packId();
    String to = pack != null && pack.length() >= 2 ? pack.substring(0, 2) : "";
    Tgx101OwnAi.send(tdlib, new TdApi.SummarizeMessage(msg.chatId, msg.id, to, ""), result -> runOnUiThreadOptional(() -> {
      summaryLoading = false;
      if (result.getConstructor() == TdApi.FormattedText.CONSTRUCTOR) {
        summary = (TdApi.FormattedText) result;
        summaryShown = true;
        rebuildFlat();
      } else {
        UI.showError(result);
        invalidate();
      }
    }));
    return true;
  }

  private final RectF shortRect = new RectF();
  private boolean shortPressed;

  /** the first text leaves room for the «Short» sign at its top right */
  private @Nullable Words shortWords () {
    if (!tgx101CanSummarize()) return null;
    for (Block block : shown().items) {
      if (block instanceof Words) return (Words) block;
    }
    return null;
  }

  private void drawShort (Canvas c, int startX, int startY, int width) {
    Words words = shortWords();
    if (words == null) {
      shortRect.setEmpty();
      return;
    }
    float size = Screen.dp(TGMessageText.TGX101_SHORT_SIZE);
    float top = shown().items.get(0) == words ? startY : words.drawnTop;
    shortRect.set(startX + width - size, top, startX + width, top + size);
    if (TGMessageText.tgx101DrawShortIcon(c, shortRect, summaryShown || shortPressed || summaryLoading, summaryLoading)) invalidate();
  }

  private boolean shortTouch (MessageView view, MotionEvent e) {
    if (shortRect.isEmpty()) return false;
    float slop = Screen.dp(6f);
    boolean inside = e.getX() >= shortRect.left - slop && e.getX() <= shortRect.right + slop && e.getY() >= shortRect.top - slop && e.getY() <= shortRect.bottom + slop;
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
      shortPressed = inside;
      if (inside) view.invalidate();
      return inside;
    }
    if (!shortPressed) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_MOVE:
        if (!inside) shortPressed = false;
        break;
      case MotionEvent.ACTION_UP:
        shortPressed = false;
        org.thunderdog.challegram.tool.Tgx101Haptics.feedback(view, android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        tgx101ToggleSummary();
        break;
      case MotionEvent.ACTION_CANCEL:
        shortPressed = false;
        break;
    }
    view.invalidate();
    return true;
  }

  // Media viewer

  private @Nullable List<MediaItem> opened; // the viewer's items, opened[i] is media openedMedia[i]
  private final List<Media> openedMedia = new ArrayList<>();
  private @Nullable Media target;

  private @Nullable Media findOpened (@Nullable MediaItem item) {
    int index = opened != null && item != null ? opened.indexOf(item) : -1;
    return index >= 0 && index < openedMedia.size() ? openedMedia.get(index) : null;
  }

  private boolean onMediaClick (View view, Media clicked) {
    if (!StringUtils.isEmpty(clicked.url)) {
      tdlib.ui().openUrl(controller(), clicked.url, openParameters());
      return true;
    }
    if (controller().isStackLocked()) return true;
    List<MediaItem> items = new ArrayList<>();
    openedMedia.clear();
    int position = 0;
    for (Media item : media) {
      MediaItem parsed = item.toItem();
      if (parsed == null) continue;
      if (item == clicked) position = items.size();
      parsed.setSourceMessage(this);
      items.add(parsed);
      openedMedia.add(item);
    }
    if (items.isEmpty()) return true;
    opened = items;
    MediaStack stack = new MediaStack(context(), tdlib);
    stack.set(position, items);
    MediaViewController.openWithStack(controller(), stack, null, (cause, args) -> args.delegate = viewerDelegate, true);
    return true;
  }

  private final MediaViewDelegate viewerDelegate = new MediaViewDelegate() {
    @Override
    public MediaViewThumbLocation getTargetLocation (int indexInStack, MediaItem item) {
      MessagesController c = messagesController();
      target = findOpened(item);
      return c != null && target != null ? c.getTargetLocation(indexInStack, item) : null;
    }

    @Override
    public void setMediaItemVisible (int index, MediaItem item, boolean isVisible) {
      MessagesController c = messagesController();
      if (c != null) c.setMediaItemVisible(index, item, isVisible);
    }

    @Override
    public void tgx101OnMediaFocused (int index, MediaItem item) {
      Media media = findOpened(item);
      if (media != null && media.gallery != null) media.gallery.showNow(media);
    }
  };

  @Override
  public MediaViewThumbLocation getMediaThumbLocation (long messageId, View view, int viewTop, int viewBottom, int top) {
    Media item = target;
    if (item == null || flat == null && !item.isReachable()) return null;
    MediaViewThumbLocation location = item.wrapper.getMediaThumbLocation(view, viewTop, viewBottom, top);
    if (location != null) {
      float round = item.cornerRadius;
      float[] corners = tgx101BubbleCorners();
      boolean atTop = bleed > 0 && item.drawnAtTop;
      location.setRoundings(atTop ? corners[0] : round, atTop ? corners[1] : round, round, round);
      location.setColorId(useBubbles() && isOutgoingBubble() ? ColorId.bubbleOut_background : ColorId.filling);
    }
    return location;
  }

  // The blocks

  private abstract class Block {
    Column parent;

    abstract void build (int width, int bleed);
    abstract int height ();
    abstract void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha);

    int width () { return 0; }
    boolean isWide () { return true; }
    boolean isMedia () { return false; }
    float gapAfter (Block next) { return GAP; }
    boolean onTouch (MessageView view, MotionEvent e) { return false; }
    boolean onLongPress (View view) { return false; }
    void collectWords (List<Words> out, boolean onlyShown) { }
    void collectMedia (List<Media> out) { }
    void collectSections (List<Section> out) { }
    void updateMessageId (long oldMessageId, long newMessageId) { }
    void destroy () { }
  }

  private final class Column {
    final List<Block> items = new ArrayList<>();
    @Nullable Section section; // the section this column is inside

    void add (Block block) {
      block.parent = this;
      items.add(block);
    }

    boolean isReachable () {
      return section == null || (section.open.getFloatValue() == 1f && section.parent.isReachable());
    }

    void build (int width, int bleed) {
      for (Block block : items) block.build(width, bleed);
    }

    private int gap (int index) {
      return Screen.dp(items.get(index - 1).gapAfter(items.get(index)));
    }

    int height () {
      int height = 0;
      for (int i = 0; i < items.size(); i++) {
        if (i > 0) height += gap(i);
        height += items.get(i).height();
      }
      return height;
    }

    int width () {
      int width = 0;
      for (Block block : items) width = Math.max(width, block.width());
      return width;
    }

    boolean isWide () {
      for (Block block : items) if (block.isWide()) return true;
      return false;
    }

    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      for (int i = 0; i < items.size(); i++) {
        if (i > 0) y += gap(i);
        Block block = items.get(i);
        block.draw(view, c, x, y, width, receiver, alpha);
        y += block.height();
      }
    }

    boolean onTouch (MessageView view, MotionEvent e) {
      for (Block block : items) if (block.onTouch(view, e)) return true;
      return false;
    }

    boolean onLongPress (View view) {
      boolean result = false;
      for (Block block : items) result |= block.onLongPress(view);
      return result;
    }

    void collectWords (List<Words> out, boolean onlyShown) {
      for (Block block : items) block.collectWords(out, onlyShown);
    }

    void collectMedia (List<Media> out) {
      for (Block block : items) block.collectMedia(out);
    }

    void collectSections (List<Section> out) {
      for (Block block : items) block.collectSections(out);
    }

    void updateMessageId (long oldMessageId, long newMessageId) {
      for (Block block : items) block.updateMessageId(oldMessageId, newMessageId);
    }

    void destroy () {
      for (Block block : items) block.destroy();
    }
  }

  // Words

  private static TextStyleProvider titleProvider, subtitleProvider, smallProvider;

  private static TextStyleProvider newProvider (float diff) {
    TextStyleProvider provider = new TextStyleProvider(Fonts.newRobotoStorage()).setTextSizeDiff(diff).setTextSize(Settings.instance().getChatFontSize()).setAllowSp(true);
    Settings.instance().addChatFontSizeChangeListener(provider);
    return provider;
  }

  private static TextStyleProvider providerFor (int style) {
    switch (style) {
      case Words.TITLE:
        return titleProvider != null ? titleProvider : (titleProvider = newProvider(3f));
      case Words.SUBTITLE:
        return subtitleProvider != null ? subtitleProvider : (subtitleProvider = newProvider(1.5f));
      case Words.CAPTION:
      case Words.CELL:
      case Words.CELL_CENTER:
      case Words.CELL_RIGHT:
        return smallProvider != null ? smallProvider : (smallProvider = newProvider(-1.5f));
      default:
        return getTextStyleProvider();
    }
  }

  private final class Words extends Block {
    static final int BODY = 0, TITLE = 1, SUBTITLE = 2, CAPTION = 3, TABLE_CAPTION = 4, CELL = 5, CELL_CENTER = 6, CELL_RIGHT = 7;

    final TdApi.FormattedText formatted;
    final int style;
    final BlockSwitches switches = new BlockSwitches(new BlockSwitchListener());
    TextWrapper wrapper;
    int drawnLeft, drawnTop, drawnWidth;

    Words (TdApi.FormattedText formatted, int style) {
      this.formatted = formatted;
      this.style = style;
      makeWrapper();
    }

    boolean isCell () {
      return style >= CELL;
    }

    void makeWrapper () {
      if (wrapper != null) wrapper.performDestroy();
      wrapper = new TextWrapper(formatted.text, providerFor(style), getTextColorSet())
        .setEntities(TextEntity.valueOf(tdlib, formatted, openParameters()), (wrapper, text, specificMedia) -> {
          if (this.wrapper == wrapper) invalidateTextMediaReceiver(text, specificMedia);
        })
        .setHighlightText(getHighlightedText(Highlight.Pool.KEY_TEXT, formatted.text))
        .setClickCallback(clickCallback());
      wrapper.setBlockSwitches(switches);
      if (style == CELL_RIGHT) {
        wrapper.addTextFlags(Text.FLAG_ALIGN_RIGHT);
      } else if (style == CELL_CENTER || style == TABLE_CAPTION) {
        wrapper.addTextFlags(Text.FLAG_ALIGN_CENTER);
      } else if (!isCell() && useBubbles()) {
        wrapper.addTextFlags(Text.FLAG_ADJUST_TO_CURRENT_WIDTH);
      }
      if (Config.USE_NONSTRICT_TEXT_ALWAYS || !useBubbles()) {
        wrapper.addTextFlags(Text.FLAG_BOUNDS_NOT_STRICT);
      }
      if (!isCell()) {
        final int room = Screen.dp(TGMessageText.TGX101_SHORT_SIZE + 6f);
        wrapper.setLineWidthProvider((lineIndex, y, defaultMaxWidth, lineHeight) ->
          y < Screen.dp(TGMessageText.TGX101_SHORT_SIZE) && blocks != null && shortWords() == this ? defaultMaxWidth - room : defaultMaxWidth);
      }
      wrapper.setViewProvider(currentViews);
    }

    boolean contains (float x, float y) {
      return x >= drawnLeft && x <= drawnLeft + drawnWidth && y >= drawnTop && y <= drawnTop + height();
    }

    @Override
    void build (int width, int bleed) {
      wrapper.setTextFlagEnabled(Text.FLAG_WRAP_CODE_BLOCKS, !Config.AUTOMATIC_CODE_WRAPPING && Settings.instance().getNewSetting(Settings.SETTING_FLAG_WRAP_CODE_BLOCKS));
      wrapper.prepare(width);
    }

    @Override
    int height () {
      return wrapper.getHeight();
    }

    @Override
    int width () {
      return wrapper.getWidth();
    }

    @Override
    boolean isWide () {
      return style == TABLE_CAPTION;
    }

    @Override
    float gapAfter (Block next) {
      if (next.isMedia()) return GAP_MEDIA;
      if (next instanceof Words) {
        int style = ((Words) next).style;
        if (style == TITLE || style == SUBTITLE || style == TABLE_CAPTION) return GAP_HEADING;
      }
      return this.style == TABLE_CAPTION ? 7f : GAP;
    }

    @Override
    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      drawnLeft = x;
      drawnTop = y;
      drawnWidth = width;
      if (!isCell()) {
        wrapper.setCodeBlockEnd(useBubbles() ? x + width : Text.NO_CODE_BLOCK_END);
      }
      wrapper.draw(c, x, x + width, 0, y, null, style == CAPTION ? alpha * .7f : alpha, view.getTextMediaReceiver());
    }

    @Override
    boolean onTouch (MessageView view, MotionEvent e) {
      return wrapper.onTouchEvent(view, e);
    }

    @Override
    boolean onLongPress (View view) {
      return wrapper.performLongPress(view);
    }

    @Override
    void collectWords (List<Words> out, boolean onlyShown) {
      out.add(this);
    }

    @Override
    void destroy () {
      wrapper.performDestroy();
    }
  }

  private final class Divider extends Block {
    @Override
    void build (int width, int bleed) { }

    @Override
    int height () {
      return Math.max(1, Screen.dp(1f));
    }

    @Override
    boolean isWide () {
      return false;
    }

    @Override
    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      c.drawRect(x, y, x + width, y + height(), Paints.fillingPaint(getBlockLineColor()));
    }
  }

  // Songs, files, voices: as in a message of their own

  private final class FileBlock extends Block {
    final int index;
    final TdApi.Message message;
    final FileComponent component;

    FileBlock (int index, TdApi.Message message) {
      this.index = index;
      this.message = message;
      switch (message.content.getConstructor()) {
        case TdApi.MessageAudio.CONSTRUCTOR:
          component = new FileComponent(TGMessageRich.this, message, ((TdApi.MessageAudio) message.content).audio, message, manager);
          break;
        case TdApi.MessageVoiceNote.CONSTRUCTOR:
          component = new FileComponent(TGMessageRich.this, message, ((TdApi.MessageVoiceNote) message.content).voiceNote, message, manager);
          break;
        case TdApi.MessageDocument.CONSTRUCTOR:
          component = new FileComponent(TGMessageRich.this, message, ((TdApi.MessageDocument) message.content).document);
          break;
        default:
          throw new IllegalArgumentException(message.content.toString());
      }
      component.setViewProvider(currentViews);
    }

    void requestMedia (ComplexReceiver receiver) {
      DoubleImageReceiver preview = receiver.getPreviewReceiver(FILE_KEYS + index);
      ImageReceiver image = receiver.getImageReceiver(FILE_KEYS + index);
      int radius = component.getContentRadius(0);
      preview.setRadius(radius);
      image.setRadius(radius);
      component.requestPreview(preview);
      component.requestContent(image);
    }

    @Override
    void build (int width, int bleed) {
      component.buildLayout(width);
    }

    @Override
    int height () {
      return component.getHeight();
    }

    @Override
    float gapAfter (Block next) {
      return component.isAudio() ? 16f : super.gapAfter(next); // a song's third row goes a little below its height, where the time stands
    }

    @Override
    int width () {
      return component.getWidth();
    }

    @Override
    boolean isWide () {
      return false;
    }

    @Override
    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      if (component.isAudio()) component.tgx101SetContentWidth(width); // the slider goes to the post's edge
      component.draw(view, c, x, y, receiver.getPreviewReceiver(FILE_KEYS + index), receiver.getImageReceiver(FILE_KEYS + index), getContentBackgroundColor(), getContentReplaceColor(), alpha, 0f);
    }

    @Override
    boolean onTouch (MessageView view, MotionEvent e) {
      return component.onTouchEvent(view, e);
    }

    @Override
    boolean onLongPress (View view) {
      component.clearTouch();
      return false;
    }

    @Override
    void destroy () {
      component.performDestroy();
    }
  }

  // Photos, videos, GIFs

  private final class Media {
    final int index;
    final MediaWrapper wrapper;
    final @Nullable TdApi.PageBlockCaption caption;
    final @Nullable String url;
    Block block;
    @Nullable Gallery gallery;
    boolean drawnAtTop;
    float cornerRadius;

    Media (int index, MediaWrapper wrapper, @Nullable TdApi.PageBlockCaption caption, @Nullable String url) {
      this.index = index;
      this.wrapper = wrapper;
      this.caption = caption;
      this.url = url;
    }

    boolean isReachable () {
      return block != null && block.parent.isReachable();
    }

    float ratio () {
      int width = wrapper.getContentWidth(), height = wrapper.getContentHeight();
      return width > 0 && height > 0 ? (float) height / width : 1f;
    }

    @Nullable MediaItem toItem () {
      TdApi.FormattedText words = caption != null ? Tgx101RichMessage.toText(caption.text) : null;
      if (Td.isEmpty(words)) words = null;
      if (wrapper.getPhoto() != null) return MediaItem.valueOf(context(), tdlib, wrapper.getPhoto(), words);
      if (wrapper.getVideo() != null) return MediaItem.valueOf(context(), tdlib, wrapper.getVideo(), null, null, words);
      if (wrapper.getAnimation() != null) return MediaItem.valueOf(context(), tdlib, wrapper.getAnimation(), words);
      return null;
    }

    void draw (MessageView view, Canvas c, int x, int y, ComplexReceiver receiver, float alpha) {
      if (tgx101HiddenMedia != null && findOpened(tgx101HiddenMedia) == this) { // it is flying to or from the viewer
        c.drawRect(x, y, x + wrapper.getCellWidth(), y + wrapper.getCellHeight(), Paints.fillingPaint(Theme.getColor(ColorId.placeholder)));
        return;
      }
      wrapper.draw(view, c, x, y, receiver.getPreviewReceiver(index), receiver.getReceiver(index, wrapper.needGif()), alpha);
    }
  }

  /** cuts the media along the bubble's own corners, or rounds them when they stand between the margins */
  private int clipMedia (Canvas c, int left, int top, int right, int bottom, float radius) {
    Path bubble = getBubblePath();
    if (radius == 0f) {
      return bubble != null && useBubbles() ? ViewSupport.clipPath(c, bubble) : Integer.MIN_VALUE;
    }
    RectF rect = Paints.getRectF();
    rect.set(left, top, right, bottom);
    clipPath.reset();
    clipPath.addRoundRect(rect, radius, radius, Path.Direction.CW);
    return ViewSupport.clipPath(c, clipPath);
  }

  /** one photo, or several that are swiped sideways: dots at the bottom, «1 of 3» at the top right */
  private final class Gallery extends Block {
    final List<Media> items;
    int cellWidth, cellHeight, bleed;
    private float position; // in pages
    private int requested;
    private final Drag drag = new Drag() {
      @Override
      float offset () { return position * cellWidth; }

      @Override
      float maxOffset () { return (items.size() - 1) * (float) cellWidth; }

      @Override
      void setOffset (float offset) { setPosition(offset / Math.max(1, cellWidth)); }

      @Override
      float settle (float offset, float velocity, float from) {
        int start = Math.round(from / Math.max(1, cellWidth));
        int page = Math.round(offset / Math.max(1, cellWidth));
        if (page == start && Math.abs(velocity) > Screen.dp(250f)) page += velocity > 0 ? 1 : -1;
        return MathUtils.clamp(page, 0, items.size() - 1) * (float) cellWidth;
      }
    };
    private int left, top;

    Gallery (List<Media> items) {
      this.items = items;
      for (Media item : items) {
        item.block = this;
        item.gallery = this;
      }
    }

    private void setPosition (float position) {
      this.position = position;
      int page = Math.round(position);
      if (requested != page) {
        requested = page;
        invalidateContentReceiver(); // the next one loads before it is seen
      }
      invalidate();
    }

    void showNow (Media item) {
      int index = items.indexOf(item);
      if (index >= 0 && index != Math.round(position)) {
        drag.stop();
        setPosition(index);
      }
    }

    @Override
    boolean isMedia () {
      return true;
    }

    @Override
    float gapAfter (Block next) {
      return GAP_MEDIA;
    }

    @Override
    void build (int width, int bleed) {
      this.bleed = bleed;
      cellWidth = width + bleed * 2;
      float ratio = 0f;
      for (Media item : items) ratio = Math.max(ratio, item.ratio());
      ratio = MathUtils.clamp(ratio, MIN_MEDIA_RATIO, MAX_MEDIA_RATIO);
      cellHeight = Math.min(Math.round(cellWidth * ratio), Math.round(Screen.widestSide() * .7f));
      for (Media item : items) {
        // a picture of another shape is shown whole, over its own blurred copy, not cut
        item.wrapper.tgx101SetWhole(Math.abs(item.ratio() * cellWidth - cellHeight) > cellHeight * .04f);
        item.wrapper.buildContent(cellWidth, cellHeight);
      }
      position = MathUtils.clamp(position, 0, items.size() - 1);
    }

    @Override
    int height () {
      return cellHeight;
    }

    @Override
    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      left = x - bleed;
      top = y;
      float radius = bleed > 0 ? 0f : Screen.dp(8f);
      int right = left + cellWidth, bottom = y + cellHeight;
      int saved = Views.save(c);
      c.clipRect(left, y, right, bottom);
      int clip = clipMedia(c, left, y, right, bottom, radius);
      for (int i = 0; i < items.size(); i++) {
        if (Math.abs(i - position) >= 1f) continue;
        Media item = items.get(i);
        item.drawnAtTop = bleed > 0 && parent.section == null && y <= bubblePathRect.top + 1f;
        item.cornerRadius = radius;
        item.draw(view, c, left + Math.round((i - position) * cellWidth), y, receiver, alpha);
      }
      if (items.size() > 1) drawMarks(c, right, bottom, alpha);
      ViewSupport.restoreClipPath(c, clip);
      Views.restore(c, saved);
    }

    private void drawMarks (Canvas c, int right, int bottom, float alpha) {
      int count = items.size(), page = MathUtils.clamp(Math.round(position), 0, count - 1);
      int back = ColorUtils.alphaColor(alpha * .5f, 0xff000000);
      TextPaint paint = Paints.getRegularTextPaint(12f, ColorUtils.alphaColor(alpha, 0xffffffff));
      String label = Lang.getXofY(page + 1, count);
      float textWidth = U.measureText(label, paint), height = Screen.dp(22f), margin = Screen.dp(10f);
      RectF rect = Paints.getRectF();
      rect.set(right - margin - textWidth - Screen.dp(16f), top + margin, right - margin, top + margin + height);
      c.drawRoundRect(rect, height / 2f, height / 2f, Paints.fillingPaint(back));
      c.drawText(label, rect.left + Screen.dp(8f), rect.top + Screen.dp(15.5f), paint);

      if (count > 12) return; // «1 of 20» says it
      float step = Screen.dp(11f), dot = Screen.dp(3f), dotsWidth = step * (count - 1);
      float cx = left + cellWidth / 2f - dotsWidth / 2f, cy = bottom - Screen.dp(16f);
      rect.set(cx - Screen.dp(9f), cy - Screen.dp(8f), cx + dotsWidth + Screen.dp(9f), cy + Screen.dp(8f));
      c.drawRoundRect(rect, Screen.dp(8f), Screen.dp(8f), Paints.fillingPaint(back));
      for (int i = 0; i < count; i++) {
        float near = MathUtils.clamp(1f - Math.abs(i - position));
        c.drawCircle(cx + step * i, cy, dot * (.85f + .15f * near), Paints.fillingPaint(ColorUtils.alphaColor(alpha * (.45f + .55f * near), 0xffffffff)));
      }
    }

    @Override
    boolean onTouch (MessageView view, MotionEvent e) {
      Media item = items.get(MathUtils.clamp(Math.round(position), 0, items.size() - 1));
      if (items.size() == 1) return item.wrapper.onTouchEvent(view, e);
      boolean inside = e.getX() >= left && e.getX() < left + cellWidth && e.getY() >= top && e.getY() < top + cellHeight;
      return drag.onTouch(view, e, inside, event -> item.wrapper.onTouchEvent(view, event));
    }

    @Override
    boolean onLongPress (View view) {
      drag.release(view);
      return items.get(MathUtils.clamp(Math.round(position), 0, items.size() - 1)).wrapper.performLongPress(view);
    }

    @Override
    void collectMedia (List<Media> out) {
      int page = Math.round(position);
      for (int i = Math.max(0, page - 1); i <= Math.min(items.size() - 1, page + 1); i++) out.add(items.get(i));
    }

    @Override
    void destroy () {
      drag.stop();
      for (Media item : items) item.wrapper.destroy();
    }
  }

  private final class Collage extends Block {
    final List<Media> items;
    final CollageContext collage;
    int cellWidth, bleed;

    Collage (List<Media> items) {
      this.items = items;
      List<MediaWrapper> wrappers = new ArrayList<>(items.size());
      for (Media item : items) {
        item.block = this;
        wrappers.add(item.wrapper);
      }
      this.collage = new CollageContext(wrappers, Screen.dp(2f));
    }

    @Override
    boolean isMedia () {
      return true;
    }

    @Override
    float gapAfter (Block next) {
      return GAP_MEDIA;
    }

    @Override
    void build (int width, int bleed) {
      this.bleed = bleed;
      cellWidth = width + bleed * 2;
      collage.getHeight(cellWidth, Math.round(cellWidth * .85f));
      collage.tgx101FillWidth(cellWidth);
    }

    @Override
    int height () {
      return collage.getCachedHeight();
    }

    @Override
    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      int left = x - bleed + Math.max(0, (cellWidth - collage.getWidth()) / 2);
      float radius = bleed > 0 ? 0f : Screen.dp(8f);
      int clip = clipMedia(c, x - bleed, y, x - bleed + cellWidth, y + height(), radius);
      for (int i = 0; i < items.size(); i++) {
        Media item = items.get(i);
        item.draw(view, c, left + collage.tgx101ItemX(i), y + collage.tgx101ItemY(i), receiver, alpha);
      }
      ViewSupport.restoreClipPath(c, clip);
    }

    @Override
    boolean onTouch (MessageView view, MotionEvent e) {
      for (Media item : items) if (item.wrapper.onTouchEvent(view, e)) return true;
      return false;
    }

    @Override
    boolean onLongPress (View view) {
      boolean result = false;
      for (Media item : items) result |= item.wrapper.performLongPress(view);
      return result;
    }

    @Override
    void collectMedia (List<Media> out) {
      out.addAll(items);
    }

    @Override
    void destroy () {
      for (Media item : items) item.wrapper.destroy();
    }
  }

  // Sideways dragging: a set of photos, a wide table

  private interface Touchable {
    boolean onTouchEvent (MotionEvent e);
  }

  private abstract class Drag {
    abstract float offset ();
    abstract float maxOffset ();
    abstract void setOffset (float offset);
    abstract float settle (float offset, float velocity, float from);

    private boolean tracking, dragging, inner, locked;
    private float startX, startY, startOffset;
    private @Nullable VelocityTracker velocity;
    private @Nullable FactorAnimator animator;
    private float animateFrom, animateTo;

    void stop () {
      if (animator != null) animator.cancel();
    }

    private void lock (View view, boolean lock) {
      if (locked != lock) {
        locked = lock;
        if (view.getParent() != null) view.getParent().requestDisallowInterceptTouchEvent(lock);
      }
    }

    void release (View view) {
      tracking = dragging = inner = false;
      lock(view, false);
      if (velocity != null) {
        velocity.recycle();
        velocity = null;
      }
    }

    private void animate (float to) {
      animateFrom = offset();
      animateTo = to;
      if (animateFrom == to) return;
      if (animator == null) {
        animator = new FactorAnimator(0, (id, factor, fraction, callee) -> setOffset(MathUtils.fromTo(animateFrom, animateTo, factor)), AnimatorUtils.DECELERATE_INTERPOLATOR, 240L);
      }
      animator.forceFactor(0f);
      animator.animateTo(1f);
    }

    boolean onTouch (MessageView view, MotionEvent e, boolean inside, Touchable content) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: {
          if (!inside) return false;
          boolean moving = animator != null && animator.isAnimating();
          stop();
          tracking = true;
          dragging = moving;
          startX = e.getX();
          startY = e.getY();
          startOffset = offset();
          velocity = VelocityTracker.obtain();
          velocity.addMovement(e);
          // otherwise the list, the swipe back and the swipe to reply take the finger first
          lock(view, true);
          inner = !moving && content.onTouchEvent(e);
          return true;
        }
        case MotionEvent.ACTION_MOVE: {
          if (!tracking) return false;
          velocity.addMovement(e);
          float dx = startX - e.getX(), dy = Math.abs(startY - e.getY()), slop = Screen.getTouchSlop();
          if (!dragging) {
            if (Math.abs(dx) <= slop && dy <= slop) {
              if (inner) content.onTouchEvent(e);
              return true;
            }
            if (inner) {
              MotionEvent cancel = cancelOf(e);
              content.onTouchEvent(cancel);
              cancel.recycle();
              inner = false;
            }
            boolean canMove = dx > 0 ? offset() < maxOffset() - 1f : offset() > 1f;
            if (dy >= Math.abs(dx) || !canMove) {
              release(view); // up and down scrolls the chat; past the ends the finger goes back or replies, as elsewhere
              return false;
            }
            dragging = true;
            startX -= dx > 0 ? slop : -slop;
            dx = startX - e.getX();
          }
          setOffset(MathUtils.clamp(startOffset + dx, 0f, maxOffset()));
          return true;
        }
        case MotionEvent.ACTION_UP: {
          if (!tracking) return false;
          if (dragging) {
            velocity.addMovement(e);
            velocity.computeCurrentVelocity(1000);
            animate(settle(offset(), -velocity.getXVelocity(), startOffset));
          } else if (inner) {
            content.onTouchEvent(e);
          } else {
            view.tgx101ClickAt(e.getX(), e.getY());
          }
          release(view);
          return true;
        }
        case MotionEvent.ACTION_CANCEL: {
          if (!tracking) return false;
          if (dragging) {
            animate(settle(offset(), 0f, startOffset));
          } else if (inner) {
            content.onTouchEvent(e);
          }
          release(view);
          return true;
        }
      }
      return tracking;
    }
  }

  // Sections that open

  private final class Section extends Block {
    final Words header;
    final Column content = new Column();
    final BoolAnimator open;
    private int plateWidth;
    private boolean pressed;
    private final RectF headerRect = new RectF();
    private final Path plate = new Path();

    Section (TdApi.PageBlockDetails details) {
      content.section = this;
      TdApi.FormattedText title = Tgx101RichMessage.toText(new TdApi.RichTextBold(details.header != null ? details.header : new TdApi.RichTextPlain("")));
      header = words(title, Words.BODY);
      parse(details.blocks, content);
      open = new BoolAnimator(0, new FactorAnimator.Target() {
        @Override
        public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
          TGMessageRich.this.tgx101OnQuoteToggled(); // the message's top stands, what is under the section moves
        }

        @Override
        public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
          if (finalFactor == 0f) invalidateContentReceiver(); // its photos are let go
        }
      }, AnimatorUtils.DECELERATE_INTERPOLATOR, 220L, details.isOpen);
    }

    private int padding () {
      return Screen.dp(PLATE_PADDING);
    }

    private int headerHeight () {
      return header.height() + Screen.dp(11f) * 2;
    }

    private int contentHeight () {
      return content.items.isEmpty() ? 0 : content.height() + padding();
    }

    @Override
    void build (int width, int bleed) {
      plateWidth = width;
      int inner = width - padding() * 2;
      header.build(inner - Screen.dp(26f), 0);
      content.build(inner, padding());
    }

    @Override
    int height () {
      float factor = open.getFloatValue();
      return headerHeight() + (factor > 0f ? Math.round(contentHeight() * factor) : 0);
    }

    @Override
    float gapAfter (Block next) {
      return next instanceof Section ? GAP_PLATES : GAP;
    }

    @Override
    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      float factor = open.getFloatValue(), radius = Screen.dp(PLATE_RADIUS);
      int bottom = y + height(), right = x + plateWidth;
      RectF rect = Paints.getRectF();
      rect.set(x, y, right, bottom);
      c.drawRoundRect(rect, radius, radius, Paints.fillingPaint(plateColor()));
      headerRect.set(x, y, right, y + headerHeight());
      plate.reset();
      rect.set(x, y, right, bottom);
      plate.addRoundRect(rect, radius, radius, Path.Direction.CW);
      int clip = ViewSupport.clipPath(c, plate);
      if (pressed) c.drawRect(headerRect, Paints.fillingPaint(plateColor()));
      header.draw(view, c, x + padding(), y + Screen.dp(11f), plateWidth - padding() * 2 - Screen.dp(26f), receiver, alpha);

      // the chevron turns over as the section opens
      float cx = right - padding() - Screen.dp(7f), cy = y + headerHeight() / 2f, w = Screen.dp(5f), h = Screen.dp(2.5f) * (1f - 2f * factor);
      Paint line = Paints.getProgressPaint(getDecentColor(), Screen.dp(2f));
      c.drawLine(cx - w, cy - h, cx, cy + h, line);
      c.drawLine(cx, cy + h, cx + w, cy - h, line);

      if (factor > 0f) {
        content.draw(view, c, x + padding(), y + headerHeight(), plateWidth - padding() * 2, receiver, alpha * factor);
      }
      ViewSupport.restoreClipPath(c, clip);
    }

    @Override
    boolean onTouch (MessageView view, MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          pressed = headerRect.contains(e.getX(), e.getY());
          if (pressed) {
            view.invalidate();
            return true;
          }
          break;
        case MotionEvent.ACTION_MOVE:
          if (pressed) {
            if (!headerRect.contains(e.getX(), e.getY())) {
              pressed = false;
              view.invalidate();
            }
            return true;
          }
          break;
        case MotionEvent.ACTION_UP:
          if (pressed) {
            pressed = false;
            toggle();
            return true;
          }
          break;
        case MotionEvent.ACTION_CANCEL:
          if (pressed) {
            pressed = false;
            view.invalidate();
            return true;
          }
          break;
      }
      return open.getFloatValue() == 1f && content.onTouch(view, e);
    }

    private void toggle () {
      if (open.getValue()) {
        manager.tgx101KeepMessageTop(getId(), 0, 300);
      } else { // at the screen's foot it opened under the field, out of sight: the chat is lifted for it
        manager.tgx101KeepMessageTop(getId(), Math.round(contentHeight() * (1f - open.getFloatValue())), Math.round(headerRect.top), Math.round(headerRect.top) + headerHeight() + contentHeight(), 300);
      }
      open.toggleValue(true);
      invalidateContentReceiver(); // its photos start loading at once
      invalidateTextMediaReceiver();
    }

    @Override
    boolean onLongPress (View view) {
      pressed = false;
      return open.getFloatValue() == 1f && content.onLongPress(view);
    }

    @Override
    void collectWords (List<Words> out, boolean onlyShown) {
      out.add(header);
      if (!onlyShown || open.getFloatValue() == 1f) content.collectWords(out, onlyShown);
    }

    @Override
    void collectMedia (List<Media> out) {
      if (open.getValue() || open.getFloatValue() > 0f) content.collectMedia(out);
    }

    @Override
    void collectSections (List<Section> out) {
      out.add(this);
      content.collectSections(out);
    }

    @Override
    void updateMessageId (long oldMessageId, long newMessageId) {
      content.updateMessageId(oldMessageId, newMessageId);
    }

    @Override
    void destroy () {
      open.cancel();
      header.destroy();
      content.destroy();
    }
  }

  // Buttons

  private final class Buttons extends Block {
    private final TdApi.InlineButton[] buttons;
    private final TGInlineKeyboard keyboard;
    private int builtWidth;

    Buttons (TdApi.InlineButton[] buttons) {
      this.buttons = buttons;
      this.keyboard = new TGInlineKeyboard(TGMessageRich.this, true).tgx101SetInPost();
      this.keyboard.setViewProvider(currentViews);
    }

    @Override
    void build (int width, int bleed) {
      if (builtWidth == width) return;
      builtWidth = width;
      TdApi.InlineKeyboardButton[] row = new TdApi.InlineKeyboardButton[buttons.length];
      float widest = 0f;
      for (int i = 0; i < buttons.length; i++) {
        String label = TD.getText(buttons[i].text).trim();
        row[i] = new TdApi.InlineKeyboardButton(label, 0, buttons[i].style, buttons[i].type);
        widest = Math.max(widest, U.measureText(label, Paints.getBoldPaint14(false)));
      }
      TdApi.InlineKeyboardButton[][] rows;
      if (buttons.length > 1 && widest + Screen.dp(32f) > (float) width / buttons.length) {
        rows = new TdApi.InlineKeyboardButton[row.length][]; // they don't fit side by side
        for (int i = 0; i < row.length; i++) rows[i] = new TdApi.InlineKeyboardButton[] {row[i]};
      } else {
        rows = new TdApi.InlineKeyboardButton[][] {row};
      }
      keyboard.set(msg.id, new TdApi.ReplyMarkupInlineKeyboard(rows, false), width, width);
    }

    @Override
    int height () {
      return keyboard.getHeight();
    }

    @Override
    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      keyboard.draw(view, c, x, y);
    }

    @Override
    boolean onTouch (MessageView view, MotionEvent e) {
      return keyboard.onTouchEvent(view, e);
    }

    @Override
    boolean onLongPress (View view) {
      return keyboard.performLongPress(view);
    }

    @Override
    void updateMessageId (long oldMessageId, long newMessageId) {
      keyboard.updateMessageId(oldMessageId, newMessageId);
    }
  }

  // Tables

  private final class Cell {
    final Words words;
    final boolean header;
    final int column, row, columns, rows;

    Cell (Words words, boolean header, int column, int row, int columns, int rows) {
      this.words = words;
      this.header = header;
      this.column = column;
      this.row = row;
      this.columns = columns;
      this.rows = rows;
    }
  }

  private final class Table extends Block {
    private static final int NATURAL = 100_000;

    final List<Cell> cells = new ArrayList<>();
    final int columns, rows;
    final boolean striped, compact;
    private int viewWidth, tableWidth, tableHeight, left, top;
    private int[] columnX = new int[1], rowY = new int[1];
    private float scroll;
    private final Path clip = new Path();
    private final Drag drag = new Drag() {
      @Override
      float offset () { return scroll; }

      @Override
      float maxOffset () { return Math.max(0, tableWidth - viewWidth); }

      @Override
      void setOffset (float offset) {
        scroll = offset;
        invalidate();
      }

      @Override
      float settle (float offset, float velocity, float from) {
        return MathUtils.clamp(offset + velocity * .12f, 0f, maxOffset());
      }
    };

    Table (TdApi.PageBlockTable table) {
      this.striped = table.isStriped;
      this.compact = table.isCompact;
      List<Object[]> raw = new ArrayList<>();
      int columns = 0, rows = 0;
      if (table.cells != null) {
        java.util.Set<Long> busy = new java.util.HashSet<>();
        for (int row = 0; row < table.cells.length; row++) {
          int column = 0;
          for (TdApi.PageBlockTableCell cell : table.cells[row]) {
            while (busy.contains(((long) row << 32) | column)) column++;
            int spanX = MathUtils.clamp(cell.colspan, 1, 100), spanY = MathUtils.clamp(cell.rowspan, 1, table.cells.length - row);
            for (int dy = 0; dy < spanY; dy++) {
              for (int dx = 0; dx < spanX; dx++) busy.add(((long) (row + dy) << 32) | (column + dx));
            }
            raw.add(new Object[] {cell, column, row, spanX, spanY});
            column += spanX;
            columns = Math.max(columns, column);
            rows = Math.max(rows, row + spanY);
          }
        }
      }
      this.columns = columns;
      this.rows = rows;
      boolean[] numbers = numberColumns(raw, columns);
      for (Object[] item : raw) {
        TdApi.PageBlockTableCell cell = (TdApi.PageBlockTableCell) item[0];
        int column = (int) item[1];
        TdApi.RichText rich = cell.text != null ? cell.text : new TdApi.RichTextPlain("");
        TdApi.FormattedText formatted = Tgx101RichMessage.toText(cell.isHeader ? new TdApi.RichTextBold(rich) : rich);
        int style = Words.CELL;
        int align = cell.align != null ? cell.align.getConstructor() : TdApi.PageBlockHorizontalAlignmentLeft.CONSTRUCTOR;
        if (align == TdApi.PageBlockHorizontalAlignmentCenter.CONSTRUCTOR) {
          style = Words.CELL_CENTER;
        } else if (align == TdApi.PageBlockHorizontalAlignmentRight.CONSTRUCTOR || numbers[column]) {
          style = Words.CELL_RIGHT;
        }
        cells.add(new Cell(Td.isEmpty(formatted) ? null : words(formatted, style), cell.isHeader, column, (int) item[2], (int) item[3], (int) item[4]));
      }
    }

    /** columns of numbers the author left at the left edge go to the right one: figures are compared by their ends */
    private boolean[] numberColumns (List<Object[]> raw, int columns) {
      int[] all = new int[columns], numbers = new int[columns];
      boolean[] result = new boolean[columns];
      for (Object[] item : raw) {
        TdApi.PageBlockTableCell cell = (TdApi.PageBlockTableCell) item[0];
        int column = (int) item[1];
        if (cell.align != null && cell.align.getConstructor() != TdApi.PageBlockHorizontalAlignmentLeft.CONSTRUCTOR) all[column] += 1000; // aligned by the author
        String text = cell.isHeader || cell.text == null ? "" : TD.getText(cell.text).trim();
        if (text.isEmpty()) continue;
        all[column]++;
        if (text.matches("[xXхХ×]?[+\\-−–~≈<>$€₽£]?\\s?[$€₽£]?\\d[\\d\\s.,:/%×xхKMBкмтрубдлн$€₽£\\u00a0\\u202f-]*")) numbers[column]++;
      }
      for (int i = 1; i < columns; i++) result[i] = numbers[i] > 0 && numbers[i] * 10 >= all[i] * 7;
      return result;
    }

    private int padX () {
      return Screen.dp(compact ? 7f : 10f);
    }

    private int padY () {
      return Screen.dp(compact ? 5f : 8f);
    }

    private float longestWord (Words words) {
      TextPaint paint = words.wrapper.getTextStyleProvider().getBoldPaint();
      float widest = 0f;
      for (String word : words.formatted.text.split("\\s+")) widest = Math.max(widest, U.measureText(word, paint));
      return widest;
    }

    @Override
    void build (int width, int bleed) {
      viewWidth = width;
      float[] natural = new float[columns], least = new float[columns];
      for (int pass = 0; pass < 2; pass++) { // the cells of one column, then the ones across several
        for (Cell cell : cells) {
          if (cell.words == null || (cell.columns == 1) != (pass == 0)) continue;
          cell.words.build(NATURAL, 0);
          float full = cell.words.width() + padX() * 2 + 2, word = Math.min(longestWord(cell.words) + padX() * 2 + 2, width * .6f);
          float haveFull = 0f, haveWord = 0f;
          for (int i = 0; i < cell.columns; i++) {
            haveFull += natural[cell.column + i];
            haveWord += least[cell.column + i];
          }
          for (int i = 0; i < cell.columns; i++) {
            if (full > haveFull) natural[cell.column + i] += (full - haveFull) / cell.columns;
            if (word > haveWord) least[cell.column + i] += (word - haveWord) / cell.columns;
          }
        }
      }
      float sumNatural = 0f, sumLeast = 0f;
      for (int i = 0; i < columns; i++) {
        natural[i] = Math.max(natural[i], padX() * 2);
        least[i] = Math.min(Math.max(least[i], padX() * 2), natural[i]);
        sumNatural += natural[i];
        sumLeast += least[i];
      }
      float[] widths = new float[columns];
      for (int i = 0; i < columns; i++) {
        if (sumNatural <= width) {
          widths[i] = natural[i] + (width - sumNatural) / columns;
        } else if (sumLeast <= width) {
          widths[i] = least[i] + (natural[i] - least[i]) * (width - sumLeast) / Math.max(1f, sumNatural - sumLeast);
        } else {
          widths[i] = Math.max(least[i], Math.min(natural[i], width * .45f)); // wider than the bubble: it is moved sideways
        }
      }
      columnX = new int[columns + 1];
      float x = 0f;
      for (int i = 0; i < columns; i++) {
        x += widths[i];
        columnX[i + 1] = Math.round(x);
      }
      tableWidth = columnX[columns];
      if (Math.abs(tableWidth - width) <= 2) tableWidth = columnX[columns] = width;

      int[] heights = new int[rows];
      for (int pass = 0; pass < 2; pass++) {
        for (Cell cell : cells) {
          if ((cell.rows == 1) != (pass == 0)) continue;
          int height = padY() * 2;
          if (cell.words != null) {
            cell.words.build(Math.max(1, columnX[cell.column + cell.columns] - columnX[cell.column] - padX() * 2), 0);
            height += cell.words.height();
          }
          int have = 0;
          for (int i = 0; i < cell.rows; i++) have += heights[cell.row + i];
          if (height > have) heights[cell.row + cell.rows - 1] += height - have;
        }
      }
      rowY = new int[rows + 1];
      for (int i = 0; i < rows; i++) rowY[i + 1] = rowY[i] + heights[i];
      tableHeight = rowY[rows];
      scroll = MathUtils.clamp(scroll, 0f, Math.max(0, tableWidth - viewWidth));
    }

    @Override
    int height () {
      return tableHeight;
    }

    @Override
    void draw (MessageView view, Canvas c, int x, int y, int width, ComplexReceiver receiver, float alpha) {
      left = x;
      top = y;
      int shownWidth = Math.min(viewWidth, tableWidth);
      float radius = Screen.dp(10f), line = Math.max(1f, Screen.dp(1f));
      RectF rect = Paints.getRectF();
      rect.set(x, y, x + shownWidth, y + tableHeight);
      clip.reset();
      clip.addRoundRect(rect, radius, radius, Path.Direction.CW);
      int saved = Views.save(c);
      c.clipRect(x, y, x + shownWidth, y + tableHeight);
      int clipped = ViewSupport.clipPath(c, clip);
      int startX = x - Math.round(scroll);
      for (Cell cell : cells) {
        int l = startX + columnX[cell.column], r = startX + columnX[cell.column + cell.columns];
        int t = y + rowY[cell.row], b = y + rowY[cell.row + cell.rows];
        if (r <= x || l >= x + shownWidth) {
          if (cell.words != null) cell.words.drawnWidth = 0;
          continue;
        }
        if (cell.header) {
          c.drawRect(l, t, r, b, Paints.fillingPaint(plateColor()));
        } else if (striped && cell.row % 2 == 1) {
          c.drawRect(l, t, r, b, Paints.fillingPaint(ColorUtils.alphaColor(.03f, getTextColor())));
        }
        if (cell.row > 0) {
          c.drawRect(l, t, r, t + line, Paints.fillingPaint(getBlockLineColor()));
        }
        if (cell.words != null) {
          cell.words.draw(view, c, l + padX(), t + (b - t - cell.words.height()) / 2, r - l - padX() * 2, receiver, alpha);
        }
      }
      ViewSupport.restoreClipPath(c, clipped);
      Views.restore(c, saved);
      rect.set(x + line / 2f, y + line / 2f, x + shownWidth - line / 2f, y + tableHeight - line / 2f);
      c.drawRoundRect(rect, radius, radius, Paints.getProgressPaint(getBlockLineColor(), line));
    }

    private boolean touchCells (MessageView view, MotionEvent e) {
      for (Cell cell : cells) {
        if (cell.words != null && cell.words.drawnWidth > 0 && cell.words.onTouch(view, e)) return true;
      }
      return false;
    }

    @Override
    boolean onTouch (MessageView view, MotionEvent e) {
      if (tableWidth <= viewWidth) return touchCells(view, e);
      boolean inside = e.getX() >= left && e.getX() < left + viewWidth && e.getY() >= top && e.getY() < top + tableHeight;
      return drag.onTouch(view, e, inside, event -> touchCells(view, event));
    }

    @Override
    boolean onLongPress (View view) {
      drag.release(view);
      boolean result = false;
      for (Cell cell : cells) if (cell.words != null) result |= cell.words.onLongPress(view);
      return result;
    }

    @Override
    void collectWords (List<Words> out, boolean onlyShown) {
      for (Cell cell : cells) if (cell.words != null) out.add(cell.words);
    }

    @Override
    void destroy () {
      drag.stop();
      for (Cell cell : cells) if (cell.words != null) cell.words.destroy();
    }
  }
}
