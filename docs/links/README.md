# Links and location

[Back to the guide](../README.md)

A web address in a message is tappable. A map link is just a link that Steamboat inserted for you. Previews are optional and are fetched on the phone.

## A link in a message

The address is underlined. What a tap does is a setting: **Open**, **Copy**, or **Ask**.

- **Open** launches the browser, or whichever app handles that address.
- **Copy** puts the address on the clipboard.
- **Ask** lets you choose at the moment you tap.

A new install uses **Open**.

<img src="../messaging/priya.png" alt="A Wikipedia link with a preview, and a NASA link with a preview card" width="270">

In the picture, Priya's message is a Wikipedia link. The preview card shows the page title. The reply under it includes `https://www.nasa.gov/` and a card with the page's picture and description. A thumbs-up on her message is a reaction, separate from the link.

If previews are off, a message that has a link and no saved preview offers a line you can tap to open the link settings.

## Preview settings

**Settings → Links** is two groups, **General** and **Social Preview**.

<img src="../settings/links.png" alt="Link tap and preview settings, with Open and Always selected" width="270">

**When a link is tapped** is Open, Copy, or Ask.

**Show previews** is **Always**, **Never**, or **Ask**.

- **Always** fetches a preview when the message is shown.
- **Never** does not fetch. A preview that is already saved stays on the message.
- **Ask** shows a prompt on the link, **Show preview** or **Show preview** plus the site name, and fetches only if you tap it.

A YouTube, X, Rumble, Gab, Facebook, or Instagram link skips that choice. Steamboat requests that site's preview and shows the card when the response includes one. YouTube and Rumble supply a title, a name, and a thumbnail. An X post supplies the author and the text. Gab, Facebook, and Instagram supply the card published on the page. No prompt is shown for these.

A new install uses **Never**. The picture was taken with **Always** selected, which is why the Wikipedia and NASA cards are on the messages. Changing the setting does not strip a preview that was already saved.

Steamboat downloads a small amount of the page and reads the title, description, and image. The preview is kept on the phone.

**Delete old previews** removes saved previews after an age you set, in days, weeks, or months. The line under the control tells you the current age, for example that saved previews older than a week are deleted. This is only about storage. It does not change whether new previews are fetched.

**Delete saved previews now** removes every saved preview, including ones that have not reached that age. The confirmation says messages can fetch them again. Deleting them does not change the Always, Never, or Ask choice.

## Location

**Settings → Location** has **Share location** and a map choice.

<img src="../settings/location.png" alt="Location settings, with sharing on and OpenStreetMap selected" width="270">

When sharing is on, 📍 appears above the field, after 💬. Tap it and Steamboat inserts a link at the cursor. The link is not sent until you tap 📤.

The message below is that OpenStreetMap link, with the coordinates filled in. The card under the address is the page preview.

<img src="location-message.png" alt="A message whose text is an OpenStreetMap link with latitude and longitude, and a preview card" width="270">

The first tap asks for location if it is not granted yet. An approximate location is enough. If you deny it, the toast is **Turn on location for Steamboat to share where you are.** If the phone cannot produce a fix, the toast is **Current location is not available.**

**OpenStreetMap** inserts a link of this shape:

`https://www.openstreetmap.org/?mlat=LAT&mlon=LON#map=16/LAT/LON`

**Google Maps** inserts:

`https://www.google.com/maps/search/?api=1&query=LAT,LON`

Turn **Share location** off and 📍 leaves the composer. Links already sent stay in their messages.
