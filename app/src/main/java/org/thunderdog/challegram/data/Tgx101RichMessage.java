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

import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.InstantViewController;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * TGx101: rich messages (MessageRichMessage) — posts made of blocks, like Instant View pages.
 * The chat shows them block by block ({@link TGMessageRich}); this class turns blocks into plain formatted text
 * (previews, copying, translation) and opens the whole post in the built-in Instant View viewer.
 */
public final class Tgx101RichMessage {
  private Tgx101RichMessage () { }

  private static final int MAX_CHAT_TEXT = 3500;
  public static final String OPEN_LINK_PREFIX = "tgx101rich://open?";

  public static TGMessage valueOf (MessagesManager context, TdApi.Message msg, TdApi.MessageRichMessage content) {
    return new TGMessageRich(context, msg, content);
  }

  public static boolean isRichMessage (@Nullable TdApi.Message message) {
    return message != null && message.content != null && message.content.getConstructor() == TdApi.MessageRichMessage.CONSTRUCTOR;
  }

  // Chat list preview: "Photo" + beginning of the text

  public static ContentPreview preview (TdApi.MessageRichMessage content) {
    TdApi.PageBlock[] blocks = content.message != null ? content.message.blocks : null;
    String text = toText(content.message).text.replace('\n', ' ').trim();
    if (text.length() > 200) {
      text = text.substring(0, 200);
    }
    int mediaType = findMediaType(blocks, 0);
    switch (mediaType) {
      case TdApi.PageBlockPhoto.CONSTRUCTOR:
        return new ContentPreview(ContentPreview.EMOJI_PHOTO, R.string.ChatContentPhoto, text, true);
      case TdApi.PageBlockVideo.CONSTRUCTOR:
        return new ContentPreview(ContentPreview.EMOJI_VIDEO, R.string.ChatContentVideo, text, true);
      case TdApi.PageBlockAnimation.CONSTRUCTOR:
        return new ContentPreview(ContentPreview.EMOJI_GIF, R.string.ChatContentAnimation, text, true);
    }
    return new ContentPreview(text, true);
  }

  /** every photo, video and GIF of the post, in the order they are read */
  public static List<TdApi.PageBlock> mediaBlocks (@Nullable TdApi.Message message) {
    List<TdApi.PageBlock> out = new ArrayList<>();
    if (isRichMessage(message)) {
      TdApi.RichMessage rich = ((TdApi.MessageRichMessage) message.content).message;
      if (rich != null) collect(rich.blocks, false, out, 0);
    }
    return out;
  }

  /**
   * Sends a search in a chat. Telegram's server gives no posts made of blocks when songs or files are searched, TDLib's own database
   * does: it is asked when the server has answered for the same place once. So these are asked for twice, and the
   * second answer has the server's messages and the ones of the posts this device has seen
   */
  public static void search (Tdlib tdlib, TdApi.Function<?> function, org.drinkless.tdlib.Client.ResultHandler handler) {
    if (!isFileSearch(function)) {
      tdlib.client().send(function, handler);
      return;
    }
    tdlib.client().send(function, first -> {
      if (first.getConstructor() != TdApi.FoundChatMessages.CONSTRUCTOR) {
        handler.onResult(first);
        return;
      }
      tdlib.client().send(function, second -> {
        boolean more = second.getConstructor() == TdApi.FoundChatMessages.CONSTRUCTOR
          && ((TdApi.FoundChatMessages) second).messages.length >= ((TdApi.FoundChatMessages) first).messages.length;
        handler.onResult(more ? second : first);
      });
    });
  }

  /** songs, files and voices: what the server's search leaves out when it's inside of a post made of blocks */
  public static boolean isFileFilter (TdApi.SearchMessagesFilter filter) {
    if (filter == null) return false;
    switch (filter.getConstructor()) {
      case TdApi.SearchMessagesFilterAudio.CONSTRUCTOR:
      case TdApi.SearchMessagesFilterDocument.CONSTRUCTOR:
      case TdApi.SearchMessagesFilterVoiceNote.CONSTRUCTOR:
        return true;
      default:
        return false;
    }
  }

  private static boolean isFileSearch (TdApi.Function<?> function) {
    if (function.getConstructor() != TdApi.SearchChatMessages.CONSTRUCTOR) return false;
    TdApi.SearchChatMessages search = (TdApi.SearchChatMessages) function;
    return isFileFilter(search.filter)
      && (search.query == null || search.query.isEmpty()) && search.senderId == null && search.topicId == null;
  }

  private static final long FULL_WAIT_MS = 5000;
  private static final android.util.LruCache<String, TdApi.RichMessage> fullPosts = new android.util.LruCache<>(100);

  /**
   * Telegram gives only the beginning of a long post: asks for the rest, so that all its photos are there. {@code after}
   * is run once, when every post has come or after {@link #FULL_WAIT_MS} with what there is — at once if all are whole
   */
  public static void complete (Tdlib tdlib, @Nullable TdApi.Message[] messages, Runnable after) {
    final List<TdApi.Message> cut = new ArrayList<>();
    if (messages != null) {
      for (TdApi.Message message : messages) {
        if (!isRichMessage(message)) continue;
        TdApi.MessageRichMessage content = (TdApi.MessageRichMessage) message.content;
        if (content.message == null || content.message.isFull) continue;
        TdApi.RichMessage known = fullPosts.get(fullKey(tdlib, message));
        if (known != null) {
          content.message = known;
        } else {
          cut.add(message);
        }
      }
    }
    if (cut.isEmpty()) {
      after.run();
      return;
    }
    final Object lock = new Object();
    final int[] left = {cut.size()}; // -1: gone on already
    final Runnable timeout = () -> {
      synchronized (lock) {
        if (left[0] < 0) return;
        org.thunderdog.challegram.Tgx101Diag.mark("rich posts: " + left[0] + " of " + cut.size() + " didn't come whole in time");
        left[0] = -1;
      }
      after.run();
    };
    UI.post(timeout, FULL_WAIT_MS);
    for (TdApi.Message message : cut) {
      final String key = fullKey(tdlib, message);
      tdlib.send(new TdApi.GetFullRichMessage(message.chatId, message.id), (full, error) -> {
        synchronized (lock) {
          if (full != null) fullPosts.put(key, full);
          if (left[0] < 0) return;
          if (full != null) {
            int before = mediaBlocks(message).size();
            ((TdApi.MessageRichMessage) message.content).message = full;
            org.thunderdog.challegram.Tgx101Diag.mark("rich post " + message.id + ": whole, media " + before + " -> " + mediaBlocks(message).size());
          }
          if (--left[0] > 0) return;
          left[0] = -1;
        }
        UI.removePendingRunnable(timeout);
        after.run();
      });
    }
  }

  private static String fullKey (Tdlib tdlib, TdApi.Message message) {
    return tdlib.id() + "_" + message.chatId + "_" + message.id + "_" + message.editDate;
  }

  /** {@code files} — songs, files and voices, otherwise photos, videos and GIFs */
  private static void collect (@Nullable TdApi.PageBlock[] blocks, boolean files, List<TdApi.PageBlock> out, int depth) {
    if (blocks == null || depth > 16) return;
    for (TdApi.PageBlock block : blocks) {
      if (block == null) continue;
      switch (block.getConstructor()) {
        case TdApi.PageBlockPhoto.CONSTRUCTOR: {
          TdApi.Photo photo = ((TdApi.PageBlockPhoto) block).photo;
          if (!files && photo != null && photo.sizes.length > 0) out.add(block);
          break;
        }
        case TdApi.PageBlockVideo.CONSTRUCTOR:
          if (!files && ((TdApi.PageBlockVideo) block).video != null) out.add(block);
          break;
        case TdApi.PageBlockAnimation.CONSTRUCTOR:
          if (!files && ((TdApi.PageBlockAnimation) block).animation != null) out.add(block);
          break;
        case TdApi.PageBlockAudio.CONSTRUCTOR:
        case TdApi.PageBlockDocument.CONSTRUCTOR:
        case TdApi.PageBlockVoiceNote.CONSTRUCTOR:
          if (files && fileContent(block) != null) out.add(block);
          break;
        case TdApi.PageBlockCover.CONSTRUCTOR:
          collect(new TdApi.PageBlock[] {((TdApi.PageBlockCover) block).cover}, files, out, depth + 1);
          break;
        case TdApi.PageBlockSlideshow.CONSTRUCTOR:
          collect(((TdApi.PageBlockSlideshow) block).blocks, files, out, depth + 1);
          break;
        case TdApi.PageBlockCollage.CONSTRUCTOR:
          collect(((TdApi.PageBlockCollage) block).blocks, files, out, depth + 1);
          break;
        case TdApi.PageBlockDetails.CONSTRUCTOR:
          collect(((TdApi.PageBlockDetails) block).blocks, files, out, depth + 1);
          break;
        case TdApi.PageBlockBlockQuote.CONSTRUCTOR:
          collect(((TdApi.PageBlockBlockQuote) block).blocks, files, out, depth + 1);
          break;
        case TdApi.PageBlockExpandableBlockQuote.CONSTRUCTOR:
          collect(((TdApi.PageBlockExpandableBlockQuote) block).blocks, files, out, depth + 1);
          break;
        case TdApi.PageBlockList.CONSTRUCTOR:
          for (TdApi.PageBlockListItem item : ((TdApi.PageBlockList) block).items) collect(item.blocks, files, out, depth + 1);
          break;
      }
    }
  }

  /** what the block would be as a message of its own; null — it isn't a song, a file or a voice */
  private static @Nullable TdApi.MessageContent fileContent (TdApi.PageBlock block) {
    switch (block.getConstructor()) {
      case TdApi.PageBlockAudio.CONSTRUCTOR: {
        TdApi.PageBlockAudio audio = (TdApi.PageBlockAudio) block;
        return audio.audio != null ? new TdApi.MessageAudio(audio.audio, captionText(audio.caption)) : null;
      }
      case TdApi.PageBlockDocument.CONSTRUCTOR: {
        TdApi.PageBlockDocument document = (TdApi.PageBlockDocument) block;
        return document.document != null ? new TdApi.MessageDocument(document.document, captionText(document.caption)) : null;
      }
      case TdApi.PageBlockVoiceNote.CONSTRUCTOR: {
        TdApi.PageBlockVoiceNote voice = (TdApi.PageBlockVoiceNote) block;
        return voice.voiceNote != null ? new TdApi.MessageVoiceNote(voice.voiceNote, captionText(voice.caption), true) : null;
      }
    }
    return null;
  }

  private static TdApi.FormattedText captionText (@Nullable TdApi.PageBlockCaption caption) {
    return toText(caption != null ? caption.text : null);
  }

  /** the post's message with this song, file or voice in place of the whole post: the player and the lists know such ones */
  static @Nullable TdApi.Message fileMessage (TdApi.Message message, TdApi.PageBlock block) {
    TdApi.MessageContent content = fileContent(block);
    return content != null ? withContent(message, content) : null;
  }

  public static @Nullable TdApi.Message withContent (TdApi.Message message, TdApi.MessageContent content) {
    TdApi.Message copy = Tgx101Stars.copyOf(message);
    if (copy != null) copy.content = content;
    return copy;
  }

  /**
   * the post's songs, files or voices, each as a message of its own, in the order they are read. The same file twice is
   * given once: the player tells the tracks of one message apart by their files
   *
   * @param contentType constructor of MessageAudio, MessageDocument or MessageVoiceNote
   */
  public static List<TdApi.Message> filesOf (@Nullable TdApi.Message message, int contentType) {
    List<TdApi.Message> out = new ArrayList<>();
    if (!isRichMessage(message)) return out;
    TdApi.RichMessage rich = ((TdApi.MessageRichMessage) message.content).message;
    if (rich == null) return out;
    List<TdApi.PageBlock> blocks = new ArrayList<>();
    collect(rich.blocks, true, blocks, 0);
    java.util.Set<Integer> known = new java.util.HashSet<>();
    for (TdApi.PageBlock block : blocks) {
      TdApi.MessageContent content = fileContent(block);
      if (content == null || content.getConstructor() != contentType) continue;
      TdApi.Message file = fileMessage(message, block);
      if (file != null && known.add(TD.getFileId(file))) out.add(file);
    }
    return out;
  }

  /** a link among the words */
  public static boolean hasLink (@Nullable TdApi.Message message) {
    if (!isRichMessage(message)) return false;
    for (TdApi.TextEntity entity : toText(((TdApi.MessageRichMessage) message.content).message).entities) {
      switch (entity.type.getConstructor()) {
        case TdApi.TextEntityTypeTextUrl.CONSTRUCTOR:
        case TdApi.TextEntityTypeUrl.CONSTRUCTOR:
        case TdApi.TextEntityTypeEmailAddress.CONSTRUCTOR:
          return true;
      }
    }
    return false;
  }

  private static int findMediaType (@Nullable TdApi.PageBlock[] blocks, int depth) {
    if (blocks == null || depth > 3) {
      return 0;
    }
    for (TdApi.PageBlock block : blocks) {
      switch (block.getConstructor()) {
        case TdApi.PageBlockPhoto.CONSTRUCTOR:
        case TdApi.PageBlockVideo.CONSTRUCTOR:
        case TdApi.PageBlockAnimation.CONSTRUCTOR:
          return block.getConstructor();
        case TdApi.PageBlockCover.CONSTRUCTOR: {
          int type = findMediaType(new TdApi.PageBlock[] {((TdApi.PageBlockCover) block).cover}, depth + 1);
          if (type != 0) return type;
          break;
        }
        case TdApi.PageBlockCollage.CONSTRUCTOR: {
          int type = findMediaType(((TdApi.PageBlockCollage) block).blocks, depth + 1);
          if (type != 0) return type;
          break;
        }
        case TdApi.PageBlockSlideshow.CONSTRUCTOR: {
          int type = findMediaType(((TdApi.PageBlockSlideshow) block).blocks, depth + 1);
          if (type != 0) return type;
          break;
        }
      }
    }
    return 0;
  }

  // Text for the chat, with the author's formatting

  static final class Builder {
    final List<TdApi.InlineButton> buttons = new ArrayList<>();
    boolean linkButtons = true; // a button that opens a link stays in the text as a link
    final StringBuilder text = new StringBuilder();
    final List<TdApi.TextEntity> entities = new ArrayList<>();
    boolean hasHiddenContent;

    boolean isFull () {
      return text.length() >= MAX_CHAT_TEXT;
    }

    void separate (String separator) {
      if (text.length() == 0) return;
      if (separator.equals("\n\n")) {
        int trailing = 0;
        while (trailing < 2 && trailing < text.length() && text.charAt(text.length() - 1 - trailing) == '\n') {
          trailing++;
        }
        for (int k = trailing; k < 2; k++) text.append('\n');
      } else {
        text.append(separator);
      }
    }

    void entity (int start, TdApi.TextEntityType type) {
      int end = text.length();
      // Keep entities off trailing line breaks
      while (end > start && text.charAt(end - 1) == '\n') {
        end--;
      }
      if (end > start) {
        entities.add(new TdApi.TextEntity(start, end - start, type));
      }
    }

    void rich (@Nullable TdApi.RichText rt) {
      if (rt == null) return;
      int start = text.length();
      switch (rt.getConstructor()) {
        case TdApi.RichTextPlain.CONSTRUCTOR:
          text.append(((TdApi.RichTextPlain) rt).text);
          return;
        case TdApi.RichTexts.CONSTRUCTOR:
          for (TdApi.RichText t : ((TdApi.RichTexts) rt).texts) rich(t);
          return;
        case TdApi.RichTextBold.CONSTRUCTOR:
          rich(((TdApi.RichTextBold) rt).text);
          entity(start, new TdApi.TextEntityTypeBold());
          return;
        case TdApi.RichTextItalic.CONSTRUCTOR:
          rich(((TdApi.RichTextItalic) rt).text);
          entity(start, new TdApi.TextEntityTypeItalic());
          return;
        case TdApi.RichTextUnderline.CONSTRUCTOR:
          rich(((TdApi.RichTextUnderline) rt).text);
          entity(start, new TdApi.TextEntityTypeUnderline());
          return;
        case TdApi.RichTextStrikethrough.CONSTRUCTOR:
          rich(((TdApi.RichTextStrikethrough) rt).text);
          entity(start, new TdApi.TextEntityTypeStrikethrough());
          return;
        case TdApi.RichTextSpoiler.CONSTRUCTOR:
          rich(((TdApi.RichTextSpoiler) rt).text);
          entity(start, new TdApi.TextEntityTypeSpoiler());
          return;
        case TdApi.RichTextFixed.CONSTRUCTOR:
          rich(((TdApi.RichTextFixed) rt).text);
          entity(start, new TdApi.TextEntityTypeCode());
          return;
        case TdApi.RichTextUrl.CONSTRUCTOR: {
          TdApi.RichTextUrl url = (TdApi.RichTextUrl) rt;
          rich(url.text);
          if (url.url != null && !url.url.isEmpty()) entity(start, new TdApi.TextEntityTypeTextUrl(url.url));
          return;
        }
        case TdApi.RichTextReferenceLink.CONSTRUCTOR:
          rich(((TdApi.RichTextReferenceLink) rt).text);
          return;
        case TdApi.RichTextAnchorLink.CONSTRUCTOR:
          rich(((TdApi.RichTextAnchorLink) rt).text);
          return;
        case TdApi.RichTextMention.CONSTRUCTOR: {
          TdApi.RichTextMention mention = (TdApi.RichTextMention) rt;
          rich(mention.text);
          if (mention.username != null && !mention.username.isEmpty()) entity(start, new TdApi.TextEntityTypeTextUrl("https://t.me/" + mention.username));
          return;
        }
        case TdApi.RichTextMentionName.CONSTRUCTOR: {
          TdApi.RichTextMentionName mention = (TdApi.RichTextMentionName) rt;
          rich(mention.text);
          entity(start, new TdApi.TextEntityTypeMentionName(mention.userId));
          return;
        }
        case TdApi.RichTextHashtag.CONSTRUCTOR:
          text.append(TD.getText(rt));
          entity(start, new TdApi.TextEntityTypeHashtag());
          return;
        case TdApi.RichTextCashtag.CONSTRUCTOR:
          text.append(TD.getText(rt));
          entity(start, new TdApi.TextEntityTypeCashtag());
          return;
        case TdApi.RichTextCustomEmoji.CONSTRUCTOR: {
          TdApi.RichTextCustomEmoji emoji = (TdApi.RichTextCustomEmoji) rt;
          if (emoji.alternativeText != null && !emoji.alternativeText.isEmpty()) {
            text.append(emoji.alternativeText);
            entity(start, new TdApi.TextEntityTypeCustomEmoji(emoji.customEmojiId));
          }
          return;
        }
        case TdApi.RichTextIcon.CONSTRUCTOR:
        case TdApi.RichTextAnchor.CONSTRUCTOR:
          return;
        case TdApi.RichTextButton.CONSTRUCTOR:
          button(((TdApi.RichTextButton) rt).button);
          return;
        case TdApi.RichTextMathematicalExpression.CONSTRUCTOR:
          text.append(((TdApi.RichTextMathematicalExpression) rt).expression);
          entity(start, new TdApi.TextEntityTypeCode());
          return;
        case TdApi.RichTextDiff.CONSTRUCTOR:
          rich(((TdApi.RichTextDiff) rt).text);
          return;
      }
      // Marked, sub/superscript, date, e-mail, phone and anything newer: plain text
      String plain = TD.getText(rt);
      if (plain != null) text.append(plain);
    }

    void button (@Nullable TdApi.InlineButton button) {
      if (button == null) return;
      if (linkButtons && button.type != null && button.type.getConstructor() == TdApi.InlineKeyboardButtonTypeUrl.CONSTRUCTOR) {
        int start = text.length();
        text.append(TD.getText(button.text));
        entity(start, new TdApi.TextEntityTypeTextUrl(((TdApi.InlineKeyboardButtonTypeUrl) button.type).url));
      } else {
        buttons.add(button);
      }
    }

    void paragraph (@Nullable TdApi.RichText rt, @Nullable TdApi.TextEntityType type) {
      if (rt == null || isFull()) return;
      separate("\n\n");
      int start = text.length();
      rich(rt);
      if (text.length() == start) {
        return;
      }
      if (type != null) {
        entity(start, type);
      }
    }

    void caption (@Nullable TdApi.PageBlockCaption caption) {
      if (caption != null) {
        paragraph(caption.text, new TdApi.TextEntityTypeItalic());
      }
    }

    void blocks (@Nullable TdApi.PageBlock[] blocks) {
      if (blocks == null) return;
      for (TdApi.PageBlock block : blocks) {
        if (isFull()) {
          hasHiddenContent = true;
          return;
        }
        block(block);
      }
    }

    void block (TdApi.PageBlock block) {
      switch (block.getConstructor()) {
        case TdApi.PageBlockTitle.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockTitle) block).title, new TdApi.TextEntityTypeBold());
          return;
        case TdApi.PageBlockHeader.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockHeader) block).header, new TdApi.TextEntityTypeBold());
          return;
        case TdApi.PageBlockSubheader.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockSubheader) block).subheader, new TdApi.TextEntityTypeBold());
          return;
        case TdApi.PageBlockSectionHeading.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockSectionHeading) block).text, new TdApi.TextEntityTypeBold());
          return;
        case TdApi.PageBlockKicker.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockKicker) block).kicker, new TdApi.TextEntityTypeBold());
          return;
        case TdApi.PageBlockSubtitle.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockSubtitle) block).subtitle, new TdApi.TextEntityTypeItalic());
          return;
        case TdApi.PageBlockParagraph.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockParagraph) block).text, null);
          return;
        case TdApi.PageBlockFooter.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockFooter) block).footer, new TdApi.TextEntityTypeItalic());
          return;
        case TdApi.PageBlockThinking.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockThinking) block).text, new TdApi.TextEntityTypeItalic());
          return;
        case TdApi.PageBlockPreformatted.CONSTRUCTOR: {
          TdApi.PageBlockPreformatted pre = (TdApi.PageBlockPreformatted) block;
          paragraph(pre.text, pre.language != null && !pre.language.isEmpty() ? new TdApi.TextEntityTypePreCode(pre.language) : new TdApi.TextEntityTypePre());
          return;
        }
        case TdApi.PageBlockMathematicalExpression.CONSTRUCTOR:
          paragraph(new TdApi.RichTextPlain(((TdApi.PageBlockMathematicalExpression) block).expression), new TdApi.TextEntityTypeCode());
          return;
        case TdApi.PageBlockAuthorDate.CONSTRUCTOR:
          paragraph(((TdApi.PageBlockAuthorDate) block).author, new TdApi.TextEntityTypeItalic());
          return;
        case TdApi.PageBlockDivider.CONSTRUCTOR:
        case TdApi.PageBlockAnchor.CONSTRUCTOR:
          return;
        case TdApi.PageBlockBlockQuote.CONSTRUCTOR: {
          TdApi.PageBlockBlockQuote quote = (TdApi.PageBlockBlockQuote) block;
          separate("\n\n");
          int start = text.length();
          Builder inner = new Builder();
          inner.blocks(quote.blocks);
          if (quote.credit != null) inner.paragraph(quote.credit, new TdApi.TextEntityTypeItalic());
          appendBuilder(inner);
          entity(start, new TdApi.TextEntityTypeBlockQuote());
          return;
        }
        case TdApi.PageBlockPullQuote.CONSTRUCTOR: {
          TdApi.PageBlockPullQuote quote = (TdApi.PageBlockPullQuote) block;
          quote(quote.text, quote.credit, new TdApi.TextEntityTypeBlockQuote());
          return;
        }
        case TdApi.PageBlockExpandableBlockQuote.CONSTRUCTOR: {
          TdApi.PageBlockExpandableBlockQuote quote = (TdApi.PageBlockExpandableBlockQuote) block;
          separate("\n\n");
          int start = text.length();
          Builder inner = new Builder();
          inner.blocks(quote.blocks);
          if (quote.credit != null) inner.paragraph(quote.credit, new TdApi.TextEntityTypeItalic());
          appendBuilder(inner);
          entity(start, new TdApi.TextEntityTypeExpandableBlockQuote());
          return;
        }
        case TdApi.PageBlockList.CONSTRUCTOR: {
          separate("\n\n");
          boolean first = true;
          for (TdApi.PageBlockListItem item : ((TdApi.PageBlockList) block).items) {
            if (isFull()) break;
            if (!first) text.append('\n');
            first = false;
            String label = item.hasCheckbox ? (item.isChecked ? "☑" : "☐") : (item.label != null && !item.label.isEmpty() ? item.label : "•");
            text.append(label).append(' ');
            Builder inner = new Builder();
            inner.blocks(item.blocks);
            appendBuilder(inner, " ");
          }
          return;
        }
        case TdApi.PageBlockTable.CONSTRUCTOR:
          table((TdApi.PageBlockTable) block);
          return;
        case TdApi.PageBlockDetails.CONSTRUCTOR: {
          TdApi.PageBlockDetails details = (TdApi.PageBlockDetails) block;
          paragraph(details.header, new TdApi.TextEntityTypeBold());
          blocks(details.blocks);
          return;
        }
        case TdApi.PageBlockCover.CONSTRUCTOR:
          block(((TdApi.PageBlockCover) block).cover);
          return;
        case TdApi.PageBlockPhoto.CONSTRUCTOR:
          hasHiddenContent = true;
          caption(((TdApi.PageBlockPhoto) block).caption);
          return;
        case TdApi.PageBlockVideo.CONSTRUCTOR:
          hasHiddenContent = true;
          caption(((TdApi.PageBlockVideo) block).caption);
          return;
        case TdApi.PageBlockAnimation.CONSTRUCTOR:
          hasHiddenContent = true;
          caption(((TdApi.PageBlockAnimation) block).caption);
          return;
        case TdApi.PageBlockCollage.CONSTRUCTOR:
          hasHiddenContent = true;
          caption(((TdApi.PageBlockCollage) block).caption);
          return;
        case TdApi.PageBlockSlideshow.CONSTRUCTOR:
          hasHiddenContent = true;
          caption(((TdApi.PageBlockSlideshow) block).caption);
          return;
      }
      // Audio, documents, maps, buttons, embeds and anything newer: whatever text they carry
      hasHiddenContent = true;
      Builder plain = new Builder();
      appendPlain(plain, block, 0);
      if (plain.text.length() > 0) {
        separate("\n\n");
        appendBuilder(plain);
      }
    }

    void quote (TdApi.RichText quoteText, @Nullable TdApi.RichText credit, TdApi.TextEntityType type) {
      if (isFull()) return;
      separate("\n\n");
      int start = text.length();
      rich(quoteText);
      if (credit != null) {
        text.append('\n');
        int creditStart = text.length();
        rich(credit);
        entity(creditStart, new TdApi.TextEntityTypeItalic());
      }
      entity(start, type);
    }

    /** Tables become readable lines: the row's first cell in bold, then "column: value". */
    void table (TdApi.PageBlockTable table) {
      if (table.caption != null) {
        paragraph(table.caption, new TdApi.TextEntityTypeBold());
      }
      if (table.cells == null) return;
      String[] headers = null;
      for (TdApi.PageBlockTableCell[] row : table.cells) {
        if (row == null || row.length == 0 || isFull()) continue;
        boolean headerRow = true;
        for (TdApi.PageBlockTableCell cell : row) {
          if (!cell.isHeader) { headerRow = false; break; }
        }
        if (headerRow && headers == null) {
          headers = new String[row.length];
          for (int i = 0; i < row.length; i++) {
            String h = row[i].text != null ? TD.getText(row[i].text) : null;
            headers[i] = h != null ? h.replace('\n', ' ').trim() : "";
          }
          continue;
        }
        separate("\n\n");
        int start = text.length();
        if (row[0].text != null) rich(row[0].text);
        entity(start, new TdApi.TextEntityTypeBold());
        for (int i = 1; i < row.length; i++) {
          TdApi.PageBlockTableCell cell = row[i];
          if (cell.text == null) continue;
          Builder value = new Builder();
          value.rich(cell.text);
          if (value.text.toString().trim().isEmpty()) continue;
          text.append('\n');
          String header = headers != null && i < headers.length ? headers[i] : "";
          if (!header.isEmpty() && headers.length > 2) {
            text.append(header).append(": ");
          }
          appendBuilder(value, ", ");
        }
      }
    }

    void appendBuilder (Builder other) {
      appendBuilder(other, null);
    }

    void appendBuilder (Builder other, @Nullable String newlineReplacement) {
      int offset = text.length();
      String src = other.text.toString().trim();
      int lead = other.text.indexOf(src.isEmpty() ? "\u0000" : src.substring(0, 1));
      if (lead < 0) lead = 0;
      // Old index -> new index, so the formatting stays on the right characters
      int[] map = new int[other.text.length() + 1];
      StringBuilder out = new StringBuilder();
      for (int k = 0; k < other.text.length(); k++) {
        map[k] = out.length();
        if (k < lead || k >= lead + src.length()) continue;
        char ch = other.text.charAt(k);
        if (ch == '\n' && newlineReplacement != null) {
          if (out.length() > 0 && !out.toString().endsWith(newlineReplacement)) out.append(newlineReplacement);
        } else {
          out.append(ch);
        }
      }
      map[other.text.length()] = out.length();
      text.append(out);
      for (TdApi.TextEntity e : other.entities) {
        int from = map[Math.min(e.offset, other.text.length())];
        int to = map[Math.min(e.offset + e.length, other.text.length())];
        if (to > from) {
          entities.add(new TdApi.TextEntity(offset + from, to - from, e.type));
        }
      }
      hasHiddenContent |= other.hasHiddenContent;
      buttons.addAll(other.buttons);
    }

    TdApi.FormattedText build () {
      int shift = 0;
      while (shift < text.length() && Character.isWhitespace(text.charAt(shift))) shift++;
      String s = text.toString().trim();
      if (s.length() > MAX_CHAT_TEXT) {
        s = s.substring(0, MAX_CHAT_TEXT) + "…";
        hasHiddenContent = true;
      }
      List<TdApi.TextEntity> result = new ArrayList<>();
      for (TdApi.TextEntity e : entities) {
        int from = e.offset - shift, to = from + e.length;
        from = Math.max(0, from);
        to = Math.min(s.length(), to);
        if (to > from) {
          result.add(new TdApi.TextEntity(from, to - from, e.type));
        }
      }
      java.util.Collections.sort(result, (a, b) -> a.offset != b.offset ? Integer.compare(a.offset, b.offset) : Integer.compare(b.length, a.length));
      return new TdApi.FormattedText(s, result.toArray(new TdApi.TextEntity[0]));
    }
  }

  /** the words of a block the viewer has no look for; null — it has none */
  static @Nullable TdApi.RichText plainText (TdApi.PageBlock block) {
    Builder b = new Builder();
    if (block.getConstructor() == TdApi.PageBlockDocument.CONSTRUCTOR && ((TdApi.PageBlockDocument) block).document != null) {
      b.text.append("📎 ").append(((TdApi.PageBlockDocument) block).document.fileName);
    }
    appendPlain(b, block, 0);
    String text = b.text.toString().trim();
    return text.isEmpty() ? null : new TdApi.RichTextPlain(text);
  }

  public static TdApi.FormattedText toText (@Nullable TdApi.RichText richText) {
    Builder b = new Builder();
    b.rich(richText);
    return b.build();
  }

  public static TdApi.FormattedText toText (@Nullable TdApi.RichMessage message) {
    Builder b = new Builder();
    if (message != null) {
      b.blocks(message.blocks);
    }
    return b.build();
  }

  /**
   * Walks any block generically (all RichText, caption, list item and nested block fields), so
   * block types added to TDLib later still show their text.
   */
  private static void appendPlain (Builder b, @Nullable Object block, int depth) {
    if (block == null || depth > 6) {
      return;
    }
    for (Field field : block.getClass().getFields()) {
      if (Modifier.isStatic(field.getModifiers())) {
        continue;
      }
      Object value;
      try {
        value = field.get(block);
      } catch (IllegalAccessException e) {
        continue;
      }
      if (value instanceof TdApi.RichText) {
        b.paragraph((TdApi.RichText) value, null);
      } else if (value instanceof TdApi.PageBlockCaption) {
        b.paragraph(((TdApi.PageBlockCaption) value).text, null);
      } else if (value instanceof TdApi.PageBlock) {
        appendPlain(b, value, depth + 1);
      } else if (value instanceof Object[]) {
        for (Object item : (Object[]) value) {
          if (item instanceof TdApi.RichText) {
            b.paragraph((TdApi.RichText) item, null);
          } else if (item instanceof Object[]) {
            for (Object cell : (Object[]) item) {
              appendPlain(b, cell, depth + 1);
            }
          } else if (item != null && !(item instanceof String)) {
            appendPlain(b, item, depth + 1);
          }
        }
      }
    }
  }

  // Link at the end of the chat text

  public static boolean openLink (@NonNull ViewController<?> c, @Nullable String url) {
    if (url == null || !url.startsWith(OPEN_LINK_PREFIX)) {
      return false;
    }
    long chatId = 0, messageId = 0;
    for (String part : url.substring(OPEN_LINK_PREFIX.length()).split("&")) {
      String[] kv = part.split("=", 2);
      if (kv.length != 2) continue;
      try {
        if (kv[0].equals("chat")) chatId = Long.parseLong(kv[1]);
        else if (kv[0].equals("msg")) messageId = Long.parseLong(kv[1]);
      } catch (NumberFormatException ignored) { }
    }
    if (chatId == 0 || messageId == 0) {
      return true;
    }
    c.tdlib().send(new TdApi.GetMessage(chatId, messageId), (message, error) -> UI.post(() -> {
      if (message != null && !c.isDestroyed()) {
        open(c, message);
      }
    }));
    return true;
  }

  // Full post

  public static void open (@NonNull ViewController<?> c, @NonNull TdApi.Message message) {
    if (!isRichMessage(message)) {
      return;
    }
    TdApi.RichMessage rich = ((TdApi.MessageRichMessage) message.content).message;
    Tdlib tdlib = c.tdlib();
    if (rich.isFull) {
      show(c, message, rich);
    } else {
      tdlib.send(new TdApi.GetFullRichMessage(message.chatId, message.id), (full, error) -> UI.post(() -> {
        if (full != null) {
          show(c, message, full);
        } else {
          UI.showToast(Lang.getString(R.string.RichMessageOpenFailed, TD.toErrorString(error)), Toast.LENGTH_LONG);
        }
      }));
    }
  }

  private static void show (ViewController<?> c, TdApi.Message message, TdApi.RichMessage rich) {
    Tdlib tdlib = c.tdlib();
    String title = tdlib.chatTitle(message.chatId);
    String username = tdlib.chatUsername(message.chatId);
    String url = username != null ? "https://t.me/" + username + "/" + (message.id >> 20) : "";
    TdApi.LinkPreview preview = new TdApi.LinkPreview(url, url, title, title, null, null, null,
      false, false, false, false, false, Config.SUPPORTED_INSTANT_VIEW_VERSION);
    TdApi.WebPageInstantView instantView = new TdApi.WebPageInstantView(rich.blocks, 0, Config.SUPPORTED_INSTANT_VIEW_VERSION, rich.isRtl, true, null);
    InstantViewController controller = new InstantViewController(c.context(), tdlib);
    controller.setArguments(new InstantViewController.Args(preview, instantView, null));
    try {
      controller.show();
    } catch (Throwable t) {
      Log.w("TGx101: can't show rich message", t);
      controller.destroy();
      UI.showToast(R.string.RichMessageOpenUnsupported, Toast.LENGTH_LONG);
    }
  }
}
