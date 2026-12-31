# ClanSocket

[![Plugin Hub rank](https://img.shields.io/endpoint?url=https://api.runelite.net/pluginhub/shields/rank/plugin/clansocket)](https://runelite.net/plugin-hub/show/clansocket) [![Plugin Hub installs](https://img.shields.io/endpoint?url=https://api.runelite.net/pluginhub/shields/installs/plugin/clansocket)](https://runelite.net/plugin-hub/show/clansocket)

Sends your own Old School RuneScape events over a single WebSocket to the ClanSocket relay at [clansocket.com](https://clansocket.com). You do not need a clan. The relay passes your events on, live, to the sites and services you approved and to the ones your clan's Owner or Deputy Owner approved. It stores none of them. Every stream but the skills snapshot has its own switch in the side panel.

Your events reach a site only after you or your clan approved it with an in-game prompt. With no clan and no approved site the plugin sends your name, your account and your login alone. The plugin follows the in-game clan you are a member of, if you have one.

---

### **Setup**

1. Install **ClanSocket** from the Plugin Hub (`Configure` → `Plugin Hub` → search "ClanSocket").
2. Enable the plugin.
3. Log into RuneScape. A character with no clan works as well.

A site that uses ClanSocket asks through a prompt in the side panel. It can ask you for your own data, and only you confirm that. It can ask your clan for access, and your Owner or Deputy Owner confirms it. See the [Claim your clan](https://github.com/osrs-clansocket/clansocket-plugin/wiki/Claim-Your-Clan) wiki page. The sites built on the relay are listed at [clansocket.com](https://clansocket.com/#consumers).

---

### **Side Panel**

The plugin adds a side panel to the RuneLite right-rail. The panel is the primary UI for everything except the WebSocket endpoint (which lives in the RuneLite Configuration tab).

![The ClanSocket side panel with the status Online, the clan name, the preset slots and one card for each stream](https://github.com/osrs-clansocket/clansocket-plugin/wiki/screenshots/plugin-active.png)

- **Header**: connection state (Online, Waiting for a login, Reconnect, Offline), your clan, and a reset button for the per-account event counters.
- **Presets**: Manual or Clan mode toggle, plus 7 save slots.
- **Telemetry cards**: one card per data stream. The skills snapshot has no card. Click to toggle off; click again to re-enable. A stream you re-enable starts with its present state where it has one, and never sends what happened while it was off. Frequent streams render a 60-second sparkline; infrequent streams show a `Last: Nm ago` indicator.
- **Approved sites**: each site you approved for your own data, with its end date and a STOP button.
- **Footer**: links to clansocket.com and the GitHub repo.

When a site asks for your own data, asks your clan for access, or asks to verify your name, a green-pulsing banner appears above the cards with confirm and reject buttons and a countdown. A rejected or unanswered request gives nothing away.

Example of a request, with an invented site and name:

> **My Tracker** asks for your own live data as '**Zezima**'. It then receives each stream you leave on, for 180 days. Clan chat and your clan's member list stay out. You can stop it here at any time.

---

### **Configuration**

`Configuration → ClanSocket → Network customization` (collapsed by default) holds one field, in the RuneLite Configuration tab:

| Setting       | Effect                                                                                                             |
| ------------- | ------------------------------------------------------------------------------------------------------------------ |
| WebSocket URL | The relay's address. Blank uses `wss://ws.clansocket.com/data`. Any address outside your own computer is opened with `wss://`, whatever scheme you type. `ws://` works for `localhost`, `127.0.0.1` and `[::1]` only. |

All other settings live in the side panel.

---

### **What It Streams**

When the plugin is enabled and you are logged in, events flow over a single WebSocket connection as per-tick batches:

**Your clan, with no switch.** This part needs a clan, and a site you approved for yourself never receives it. The roster with each member's name, rank and join date, and the clan's rank titles. Both leave when you log in and when they change.

**Game telemetry, your character only:**

- Identity: RSN, account hash, account type, world, world types, current activity, clan name, rank, join date, member counts, session start, plugin version and protocol version.
- Skills snapshot, XP gains and level-ups.
- Combat: hitsplats dealt and taken, and the current target.
- Deaths with the monster you fought last, and slayer state. Another player is reported without a name.
- Vitals: hitpoints, prayer, run energy, weight and special attack.
- Active prayers, stat boosts, and poison, venom, disease and cold.
- Location (x, y, plane, region, area) and world hops.
- Inventory, equipment and seed vault: a snapshot per session, then each change.
- Bank open and close snapshots, and rune pouch slots.
- Loot and pet drops. Kill loot always streams. Loot from chests, raids, clue caskets and pickpocketing streams only while RuneLite's own Loot Tracker plugin is turned on.
- Quests, diaries, clue scrolls, the collection log and combat achievements: snapshots and completions.
- Farming patch changes, and menu actions on objects, NPCs, items and emotes.

The full list with each event's fields is at [clansocket.com](https://clansocket.com/#plugin).

**Clan chat.** Every message and Jagex-generated broadcast visible in the configured clan channel, in the pattern of the long-running [clan-chat-webhook](https://github.com/pascalla/clan-chat-webhook) plugin. It reads the configured clan channel alone.

### **What It Does NOT Stream**

- Public chat, private messages, friends-list chat, guest chat, or any clan channel other than the configured one.
- Other players' character data (only your clan's roster, their messages in your clan channel, and Jagex's broadcasts about them).
- Any data when you are not logged in to RuneScape. One message leaves as you log out, and it states that alone.
- Anything to a site that neither you nor your clan approved.

---

### **Privacy**

Five layers of control:

- **A toggle per stream** in the side panel: click any card to disable its stream.
- **Explicit consent** dialogs on Location re-enable and on the Manual → Clan mode switch.
- **Your own approvals.** A site you approve receives the streams you leave on for 180 days, and never your clan's chat or member list. STOP in the panel ends it at any time. RuneLite saves the list with your character on this computer. Signed in to a RuneLite account, it follows you to another one.
- **A prompt for each data request.** A site you or your clan approved can ask for your data, also of a stream you turned off. The prompt names the streams and the time, at most 5 minutes. Nothing leaves for it until you confirm, and STOP in the panel ends it.
- **No storage at the relay.** The relay passes events through memory and keeps none of them. It collects the answer to a data request in memory until that request ends. A site you or your clan approved holds what it received, under its own privacy policy: ask that site to see, export or delete your data.

Location streams your real-time position (x, y, plane, region, area) to the sites you or your clan approved while you are logged in. The explicit YES/NO consent dialog fires when you select the Location card to turn it back on. Location stays off while the dialog is open and turns on only after YES. In Clan mode the same dialog appears when your clan's settings turn Location on. A preset you load yourself turns Location on without a dialog. On a fresh install no dialog appears; Location streams from the moment you log in. To gate this before any coords leave your client, toggle Location off from the panel right after install and re-enable when you are ready.

For the full privacy model, see [Privacy overview](https://github.com/osrs-clansocket/clansocket-plugin/wiki/Privacy-Overview) and [Data rights](https://github.com/osrs-clansocket/clansocket-plugin/wiki/Data-Rights) in the wiki, and the relay's policy at [clansocket.com](https://clansocket.com/#privacy).

---

## **Safety & Compliance**

All plugins that are successfully merged into the [Plugin Hub](https://github.com/runelite/plugin-hub) are reviewed and verified by the RuneLite development team, ensuring they are safe to use. For more information, you can view the [Plugin Hub readme](https://github.com/runelite/plugin-hub#Reviewing).

Furthermore, [RuneLite itself has been confirmed as fully compliant by Jagex](https://secure.runescape.com/m=news/a=13/another-message-about-unofficial-clients?oldschool=1).

---

## **Creator Tag**

![Smoke](https://i.ibb.co/PTYfzqB/Rune-LITE-By-Smoke.png)

For additional support or questions, reach out via [Discord](https://discord.gg/RQ9H9naf7E).
