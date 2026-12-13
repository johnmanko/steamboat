# Reactions

[Back to the guide](../README.md)

SMS has no reaction record. Phones send a normal text that names the reaction and quotes the earlier message. Steamboat recognizes those texts, hides them from the transcript as their own bubbles, and draws the emoji on the message they point at.

## Press and hold

Press and hold a message. Slide the bar for the rest: ↪️ forward, 📌 pin, 📝 note, and 📋 copy. A message that failed also has 🔄 retry. A scheduled message has a different set, covered in [Send later](../scheduling/README.md).

The six tapbacks are **Love**, **Like**, **Dislike**, **Laugh**, **Emphasize**, and **Question**.

<img src="../media/message-menu.png" alt="The reaction bar on a photo: heart, thumbs up, thumbs down, laugh, emphasize, question, and more" width="270">

<img src="actions.png" alt="The rest of the bar: forward, pin, add note, and copy" width="270">

Tap a tapback to send it. Tap the same one again to remove it. Your current reaction is highlighted on the bar.

**+** is **More reactions**. It opens the emoji keyboard. Pick one emoji. That sends a custom reaction. Closing the keyboard without picking sends nothing.

<img src="more.png" alt="The emoji keyboard open from More reactions" width="270">

The size of this bar is a setting. **Display options** has a sample you can slide, and a slider from **Small** to **Large**. See [Settings](../settings/README.md#display-options).

A scheduled message cannot be reacted to. An empty message with no photo, video, or audio cannot be reacted to either. A photo, video, or audio clip with no caption can.

## What actually gets sent

The six tapbacks use the short iPhone phrases. A heart on the text `Saved you the last one.` is sent as:

`Loved "Saved you the last one."`

The six phrases are Loved, Liked, Disliked, Laughed at, Emphasized, and Questioned. Removing one sends Removed a heart, Removed a like, Removed a dislike, Removed a laugh, Removed an exclamation, or Removed a question mark, followed by `from` and the quote.

Any other single emoji uses the longer form, `Reacted 🔥 to "Leaving now."` Removing it is `Removed 🔥 from "…"`.

The quote is the message text, collapsed to one line. Past 120 characters it is cut and ends with an ellipsis.

A photo, video, or audio clip with no caption uses a noun instead of a quote: `an image`, `a movie`, or `an audio message`. A mix of those kinds has no single noun, so it cannot take a reaction. The phrases become `Loved an image` or `Reacted 🍋 to an image`.

## On the bubble

The emoji sits on the corner. One sender has one reaction. A later reaction from that same sender replaces the earlier one. Removing it clears that sender's emoji.

In a group, different emoji stack. Two people sending the same emoji still show it once. Tap the stack to open **Reactions**, which lists every person and the emoji they used.

<img src="group.png" alt="The reactions list: Priya liked, Luis loved, and you sent a custom emoji" width="270">

<img src="who.png" alt="A reaction list with a single entry, You and a lime emoji" width="270">

You, in that list, is the reaction you sent.

## What the inbox does

An incoming reaction does not become the new transcript line. The original message stays. The inbox snippet changes to the emoji, the conversation's time moves if the reaction is newer, and the row is unread until you open the thread. The notification describes the last normal message, not the reaction emoji.

A reaction you send yourself does not badge the row and does not replace the snippet.

If a reaction text quotes something Steamboat cannot find, it stays in the thread as an ordinary message, because there is no bubble to attach it to.
