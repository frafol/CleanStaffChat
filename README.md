# CleanStaffChat

[![Version](https://img.shields.io/badge/version-2.0.0-blue)](https://github.com/frafol/CleanStaffChat/tree/2.0.0)
[![Platforms](https://img.shields.io/badge/platform-Spigot%20%7C%20BungeeCord%20%7C%20Velocity-orange)](https://github.com/frafol/CleanStaffChat)
[![Folia](https://img.shields.io/badge/Folia-supported-brightgreen)](https://github.com/frafol/CleanStaffChat)

**CleanStaffChat** is a Minecraft chat management plugin designed for staff communication and dedicated chat channels. It provides separate Staff, Admin and Donor chats, public chat moderation, staff status notifications, an online staff list and an optional Discord bridge.

The project includes three platform-specific implementations:

- **Spigot / Paper / Folia** — install directly on a Minecraft server.
- **BungeeCord** — manage chat centrally from a BungeeCord proxy.
- **Velocity** — manage chat centrally from a Velocity proxy.

Most features are modular and can be enabled, disabled and configured through YAML files.

> This README documents the code in the **2.0.0** branch/tag. Some features depend on the selected platform or optional third-party plugins; those requirements are described below.

---

## Contents

- [Features](#features)
- [Platforms and architecture](#platforms-and-architecture)
- [Installation](#installation)
- [Chat channels](#chat-channels)
- [Commands](#commands)
- [Permissions](#permissions)
- [Configuration](#configuration)
- [Discord integration](#discord-integration)
- [RedisBungee and network support](#redisbungee-and-network-support)
- [Third-party integrations](#third-party-integrations)
- [Placeholders and formatting](#placeholders-and-formatting)
- [Spigot + Proxy compatibility modes](#spigot--proxy-compatibility-modes)
- [Updates and diagnostics](#updates-and-diagnostics)
- [Building from source](#building-from-source)
- [Troubleshooting](#troubleshooting)
- [Support](#support)

---

## Features

### Separate communication channels

CleanStaffChat provides three independent channels:

| Channel | Intended audience | Typical use |
| --- | --- | --- |
| **StaffChat** | Authorized staff members | Moderation and staff coordination |
| **AdminChat** | Authorized administrators | Private administrative communication |
| **DonorChat** | Authorized players | Donor or community-specific communication |

Depending on the enabled modules, each channel supports:

- Sending a single message with a command.
- Enabling chat mode, so subsequent messages are sent to the selected channel.
- Hiding or showing channel messages for the individual player.
- Muting and unmuting the channel globally.
- Sending messages with a configurable prefix, without switching chat mode.
- AFK and server-switch notifications where supported.
- Independent message formats and prefixes.
- Optional forwarding to a dedicated Discord channel.

Each channel has its own permissions and module settings. Disabling one channel feature does not automatically disable the others.

### Staff AFK status

Staff members can use the AFK command to indicate that they are temporarily unavailable.

The status can be announced to other staff members and, when configured, to the linked Discord channel. An additional setting can automatically clear AFK status when a staff member moves on Spigot or changes server on BungeeCord and Velocity.

### Join, quit and server-switch notifications

CleanStaffChat can notify staff when another staff member joins or leaves the server. The proxy implementations also support server-switch notifications.

The available settings allow administrators to:

- Notify staff when another staff member joins.
- Notify staff when another staff member leaves.
- Notify staff when a staff member switches between backend servers (BungeeCord and Velocity).
- Extend join, quit and server-switch notifications to all players, instead of staff members only.
- Let staff members opt out of join, quit or switch notifications through dedicated silent permissions.

### StaffList

The StaffList command displays online staff members using a configurable format.

Depending on the platform and permission provider, the list can display:

- Player names.
- Group prefixes or group names.
- The current backend server on proxy platforms.
- AFK status.
- A configurable header and footer.
- The number of online staff members in the header or footer.

Staff can be sorted by LuckPerms group weight or by a manually configured group order. When manual sorting is enabled, it takes precedence over weight-based sorting.

**Requirements:**
- **BungeeCord and Velocity:** LuckPerms must be installed and loaded.
- **Spigot:** LuckPerms or UltraPermissions must be installed and loaded.

If the required permission provider is missing, the StaffList command is not registered.

### Public chat moderation

The Global Chat module can mute public player chat:

- On Spigot, the mute applies to the server where the plugin is installed.
- On BungeeCord and Velocity, the mute can be applied network-wide or to a specific backend server.

Separate permissions control who can mute the public chat, who can mute all servers and who can bypass the mute. Administrators can also choose whether mute/unmute announcements are sent to everyone or only to staff.

Public chat moderation is separate from muting StaffChat, AdminChat or DonorChat.

### Console support

The console can be allowed to send messages to StaffChat. Its display name and message format are configurable.

The console can **send** StaffChat messages, but it does not receive messages from the channel.

### Configurable behavior

The YAML configuration files allow administrators to customize:

- Command names and aliases.
- Permission nodes.
- Enabled modules and channel features.
- Channel prefixes and message formats.
- System messages, errors and notifications.
- Discord embed titles, colors and footer.
- Backend servers where individual channels are unavailable.
- StaffList sorting and formatting.

---

## Platforms and architecture

The repository is a Maven multi-module project:

| Module | Platform | Purpose |
| --- | --- | --- |
| **spigot** | Bukkit / Spigot API | Plugin installed on a Minecraft server |
| **bungeecord** | BungeeCord API | Plugin installed on a BungeeCord proxy |
| **velocity** | Velocity API | Plugin installed on a Velocity proxy |
| **universal** | Shared Maven module | Project build/support module |

The Spigot plugin metadata declares Bukkit API version **1.13** and explicitly declares **Folia support**. Actual compatibility with a specific Minecraft version, server fork or proxy build should be checked against the runtime APIs in use. Proxy-specific features are not available in the standalone Spigot implementation.

### Which build should I use?

- **Standalone server:** use the Spigot build.
- **BungeeCord network:** install the BungeeCord build on the proxy. Install the Spigot build on backend servers only when using the compatibility workaround described below.
- **Velocity network:** install the Velocity build on the proxy. Install the Spigot build on backend servers only when using the compatibility workaround described below.

Do not install multiple CleanStaffChat platform builds into the same server or proxy process.

---

## Installation

### Spigot, Paper and Folia

1. Download the Spigot build of CleanStaffChat 2.0.0.
2. Place the JAR in the server's **plugins/** directory.
3. Start or restart the server.
4. Open the generated **plugins/CleanStaffChat/** directory.
5. Edit the YAML files to match your setup.
6. Restart the server, or use the reload command for configuration changes supported by the plugin.

The plugin creates its configuration files on first startup.

### BungeeCord

1. Download the BungeeCord build.
2. Place the JAR in the proxy's **plugins/** directory.
3. Restart the proxy.
4. Configure the generated files in **plugins/CleanStaffChat/**.
5. Check that the server names in **servers.yml** exactly match the names registered in the proxy configuration.

### Velocity

1. Download the Velocity build.
2. Place the JAR in the proxy's **plugins/** directory.
3. Restart Velocity.
4. Configure the files in CleanStaffChat's data directory.
5. Check that the backend names in **servers.yml** match the names registered in Velocity.

### Proxy network setup

For a Minecraft network, the recommended setup is to run the BungeeCord or Velocity implementation on the proxy. This allows the proxy to manage channel delivery across backend servers.

Installing the Spigot implementation on backend servers is not required for normal proxy operation. It is only needed for the specific compatibility modes described in [Spigot + Proxy compatibility modes](#spigot--proxy-compatibility-modes).

---

## Chat channels

### StaffChat

Default main command: **/sc**.

Examples:

~~~text
/sc A player needs to be checked.
/sc
# Toggles StaffChat talk mode.
/sctoggle
# Hides or shows StaffChat messages for yourself.
/scmute
# Mutes or unmutes StaffChat.
/scafk
# Toggles your staff AFK status.
~~~

When the main command is used without a message, the plugin can enable talk mode, provided that the talk module is enabled. While talk mode is active, subsequent chat messages are routed to StaffChat until the mode is disabled.

### AdminChat

Default main command: **/ac**.

Examples:

~~~text
/ac Staff meeting in five minutes.
/ac
/actoggle
/acmute
~~~

AdminChat has its own permissions, mute state, visibility toggle, message formats and modules. Its configuration is independent of StaffChat.

### DonorChat

Default main command: **/dc**.

Examples:

~~~text
/dc Thanks for supporting the server!
/dc
/dctoggle
/dcmute
~~~

DonorChat supports a configurable message cooldown. The default is **30 seconds**. Set the cooldown to **0** to disable it. A dedicated permission allows selected players to bypass the cooldown.

The configuration also includes an option to let Discord-originated DonorChat messages bypass the cooldown.

### Sending messages with channel prefixes

When the corresponding prefix module is enabled, a message can be sent to a channel by starting it with that channel's configured prefix.

| Channel | Default prefix |
| --- | --- |
| StaffChat | **#** |
| AdminChat | **%** |
| DonorChat | **$** |

Examples:

~~~text
#Please check the open report.
%Review the configuration before restarting.
$Thanks everyone!
~~~

Prefixes can be customized in **config.yml** and can be independently disabled through the corresponding **\*_prefix_module** settings.

---

## Commands

The following table lists the main default commands. Aliases can be changed or extended in **aliases.yml**. The reload command is fixed and is not configurable through that file.

| Feature | Default command | Description |
| --- | --- | --- |
| StaffChat | **/sc <message>** | Sends a message to StaffChat |
| StaffChat talk mode | **/sc** | Enables or disables StaffChat talk mode |
| StaffChat visibility | **/sctoggle** | Hides or shows StaffChat messages for yourself |
| StaffChat mute | **/scmute** | Mutes or unmutes StaffChat |
| Staff AFK | **/scafk** | Toggles your AFK status |
| AdminChat | **/ac <message>** | Sends a message to AdminChat |
| AdminChat talk mode | **/ac** | Enables or disables AdminChat talk mode |
| AdminChat visibility | **/actoggle** | Hides or shows AdminChat messages for yourself |
| AdminChat mute | **/acmute** | Mutes or unmutes AdminChat |
| DonorChat | **/dc <message>** | Sends a message to DonorChat |
| DonorChat talk mode | **/dc** | Enables or disables DonorChat talk mode |
| DonorChat visibility | **/dctoggle** | Hides or shows DonorChat messages for yourself |
| DonorChat mute | **/dcmute** | Mutes or unmutes DonorChat |
| StaffList | **/stafflist** | Displays online staff |
| Public chat mute | **/mutechat [server]** | Mutes public chat locally or on a selected server (proxy) |
| Reload | **/screload** | Reloads plugin configuration |
| Debug | **/scdebug** | Runs the plugin diagnostic command |

The actual availability of a command depends on the platform, enabled modules and the sender's permissions.

### Default aliases

Some of the main aliases included in **aliases.yml** are:

- **StaffChat:** staffchat, sc, staff, cleansc, cleanstaffchat.
- **AdminChat:** adminchat, ac, admin, cleanac, cleanadminchat.
- **DonorChat:** donorchat, dc, donor, cleandc, cleandonorchat.
- **Public chat mute:** mutechat, mc, cleanmc, cleanmutechat.
- **StaffList:** stafflist, slist, staffl.

Additional aliases for toggle, mute and AFK commands are defined in the corresponding sections of **aliases.yml**.

---

## Permissions

Permission nodes can be customized in **config.yml**. The following table lists the defaults. If you change a node in the configuration, remember to update the assignments in your permissions plugin.

| Default permission | Purpose |
| --- | --- |
| **staffchat.use** | Use StaffChat and send messages |
| **staffchat.mute** | Mute or unmute StaffChat |
| **staffchat.toggle** | Toggle personal StaffChat visibility |
| **staffchat.afk** | Change your staff AFK status |
| **staffchat.join.silent** | Opt out of staff join notifications |
| **staffchat.quit.silent** | Opt out of staff quit notifications |
| **staffchat.switch.silent** | Opt out of staff server-switch notifications (proxy) |
| **adminchat.use** | Use AdminChat and send messages |
| **adminchat.mute** | Mute or unmute AdminChat |
| **adminchat.toggle** | Toggle personal AdminChat visibility |
| **adminchat.afk** | AdminChat AFK-related permission where used by the platform/module |
| **donorchat.use** | Use DonorChat and send messages |
| **donorchat.mute** | Mute or unmute DonorChat |
| **donorchat.toggle** | Toggle personal DonorChat visibility |
| **donorchat.afk** | DonorChat AFK-related permission where used by the platform/module |
| **donorchat.bypass** | Bypass the DonorChat cooldown |
| **stafflist.use** | Use the StaffList command |
| **stafflist.show** | Allow yourself to be shown in StaffList |
| **stafflist.bypass** | Bypass the StaffList visibility rules controlled by the configuration |
| **globalchat.mute** | Mute or unmute public chat |
| **globalchat.mute.all** | Apply the public chat mute to all network servers (proxy) |
| **globalchat.mute.bypass** | Bypass the public chat mute |
| **staffchat.reload** | Use the reload command |

The permission node names are configurable through the **\*_permission** options in **config.yml**.

---

## Configuration

CleanStaffChat creates its configuration files in its data directory on first startup.

### Common files

| File | Purpose |
| --- | --- |
| **config.yml** | Enabled features, permissions, prefixes, notifications, cooldowns, hooks and modules |
| **messages.yml** | System messages, errors, channel formats, StaffList formats and Discord formats |
| **aliases.yml** | Command names and aliases |
| **discord.yml** | Bot token, Discord channel IDs, bot presence and embed settings |
| **version.yml** | Tracks the configuration/plugin version for configuration updates |

### Additional proxy files

BungeeCord and Velocity also provide:

| File | Purpose |
| --- | --- |
| **redis.yml** | Enables or disables the RedisBungee hook |
| **servers.yml** | Controls channel availability on specific backend servers |

Spigot does not use the proxy-specific **redis.yml** or **servers.yml** files.

### Important settings in config.yml

The most relevant options are grouped under **settings** and **modules**.

| Option | Description |
| --- | --- |
| **settings.use_staffchat** | Enables or disables StaffChat |
| **settings.use_adminchat** | Enables or disables AdminChat |
| **settings.use_donorchat** | Enables or disables DonorChat |
| **settings.console_staffchat** | Allows the console to send StaffChat messages |
| **settings.console_name** | Display name used for the console |
| **settings.reload_permission** | Permission required to reload the plugin |
| **settings.globalchat.send_broadcast_to_all** | Sends public-chat mute/unmute announcements to everyone or staff only |
| **settings.staffchat.staff_join_message** | Enables staff join notifications |
| **settings.staffchat.staff_quit_message** | Enables staff quit notifications |
| **settings.staffchat.staff_join_all_players** | Notifies staff when any player joins |
| **settings.staffchat.staff_quit_all_players** | Notifies staff when any player leaves |
| **settings.staffchat.staff_switch_all_players** | Notifies staff when any player switches server (proxy) |
| **settings.staffchat.staff_disable_afk_on_move** | Automatically clears AFK status when staff move or switch server |
| **settings.staffchat.staffchat_prefix** | Prefix used to send messages quickly to StaffChat |
| **settings.adminchat.adminchat_prefix** | AdminChat quick-send prefix |
| **settings.donorchat.donorchat_prefix** | DonorChat quick-send prefix |
| **settings.donorchat.cooldown** | DonorChat cooldown in seconds; **0** disables it |
| **settings.stafflist.sorting** | Sorts groups by LuckPerms weight |
| **settings.stafflist.sorting-by-list.enabled** | Uses the manually configured group order |
| **settings.prevent_color_codes** | Blocks messages containing legacy color codes |
| **modules.update_check** | Enables update checks |
| **modules.auto_update** | Enables automatic plugin downloads when an update is found |
| **modules.stats** | Enables bStats metrics |
| **modules.stafflist_module** | Enables the StaffList command |
| **modules.globalchat_mute_command_module** | Enables public chat moderation |

The **modules** section also contains separate switches for the talk mode, mute, visibility toggle, AFK, prefix and Discord integration of each channel. StaffChat has additional Discord switches for join/quit, server-switch and AFK events.

### Example: disable AdminChat and DonorChat

~~~yaml
settings:
  use_staffchat: true
  use_adminchat: false
  use_donorchat: false
~~~

### Example: disable the DonorChat cooldown

~~~yaml
settings:
  donorchat:
    cooldown: 0
~~~

### servers.yml (proxy only)

The proxy **servers.yml** file provides per-channel backend restrictions. StaffChat, AdminChat and DonorChat have separate settings and blocked-server lists.

Example:

~~~yaml
settings:
  staffchat_enable: false
  adminchat_enable: false
  donorchat_enable: false

  staffchat_blocked_servers:
    - "auth"
    - "lobby-login"

  adminchat_blocked_servers:
    - "auth"

  donorchat_blocked_servers:
    - "auth"
~~~

The entries must use the exact backend names registered in the proxy. Check the comments in the generated file before changing the **\*_enable** options or blocked-server lists.

### Configuration updates

The plugin tracks the configuration version and includes a mechanism to update configuration files when the plugin version changes. Depending on the platform, the updater can create backups and preserve existing settings.

Always keep a manual backup of your configuration files before updating the plugin.

---

## Discord integration

CleanStaffChat can connect to a Discord bot through **JDA**. Discord integration is disabled by default and is configured in **discord.yml**.

### Available features

- Forward StaffChat messages to a configured Discord channel.
- Forward AdminChat and DonorChat messages to their corresponding channels.
- Receive messages from configured Discord channels and relay them to the matching Minecraft channel.
- Choose whether messages sent by other bots are forwarded.
- Send Discord embeds instead of plain text.
- Customize embed colors, titles and footer.
- Configure the bot's activity (for example WATCHING or PLAYING).
- Display the online player count in the bot's activity through **%players%**.
- Forward staff join, quit, server-switch and AFK events when the related modules are enabled.
- Provide StaffList functionality through Discord where supported by the platform and configuration.

The configuration files describe the Discord integration as **experimental**. Test it in your environment before relying on it for operational staff communication.

### Basic configuration

In **discord.yml**:

~~~yaml
discord:
  enabled: true
  forward_bot_messages: false
  token: "YOUR_BOT_TOKEN"

  activity_type: "WATCHING"
  activity: "%players% online players."

  staffchat_channel_id: "STAFF_CHANNEL_ID"
  adminchat_channel_id: "ADMIN_CHANNEL_ID"
  donorchat_channel_id: "DONOR_CHANNEL_ID"
  stafflist_channel_id: "STAFFLIST_CHANNEL_ID"

  embeds:
    use_embeds: true
    staffchat_color: "0x00ff00"
    adminchat_color: "0xff0000"
    donorchat_color: "0x0000ff"
    footer: "Powered by CleanStaffChat"

  staffchat_embed_title: "StaffChat"
  adminchat_embed_title: "AdminChat"
  donorchat_embed_title: "DonorChat"
  stafflist_embed_title: "StaffList"
~~~

Keep the bot token in the local server configuration. **Never commit or publish your bot token.**

Set a channel ID only for the channels you intend to use. The matching Discord module must also be enabled in **config.yml**.

### Bot permissions and intents

The bot needs permission to access the configured Discord channels and read/send the required messages.

The implementation uses the Discord **Message Content** intent to read message content. Enable the required intent in the Discord Developer Portal and grant the bot appropriate view, read and send permissions in each configured channel.

---

## RedisBungee and network support

The BungeeCord and Velocity implementations include an optional **RedisBungee** hook.

- The hook is disabled by default.
- Enable it with **redis.enabled: true** in **redis.yml**.
- RedisBungee must be installed and running on the proxy.
- If the hook is enabled but RedisBungee is not found, CleanStaffChat reports that the integration could not be loaded in the startup log.

The code registers Redis Pub/Sub channels for channel messages and mute state, as well as staff AFK and related staff events.

RedisBungee is an optional network integration, not a requirement for a standalone server or for a proxy setup that does not use Redis.

The **redis.yml** file describes this integration as experimental. Test it in a staging environment before enabling it in production.

---

## Third-party integrations

External integrations are optional. CleanStaffChat checks whether supported plugins are installed and enables the corresponding hooks when configured.

| Plugin / API | Platforms | Purpose |
| --- | --- | --- |
| **LuckPerms** | Spigot, BungeeCord, Velocity | Prefixes, suffixes, groups and weights; required by StaffList on proxy platforms |
| **UltraPermissions** | Spigot; permission integration on supported proxy setups | Permission provider; can also provide StaffList support on Spigot |
| **PlaceholderAPI** | Spigot | Additional placeholders in supported Bukkit message formats |
| **MiniPlaceholders** | Spigot, Velocity | MiniPlaceholders integration when enabled |
| **MiniMessage / Adventure** | Platform-dependent | MiniMessage formatting when enabled and available |
| **PremiumVanish** | Spigot, BungeeCord, Velocity | Vanish detection for supported player-list and online-count features |
| **SuperVanish** | Spigot | Vanish-state hook |
| **Vanish++** | Spigot | Vanish-state hook |
| **LiteBans** | Spigot, Velocity | Checks whether a player is muted |
| **LibertyBans** | Spigot, BungeeCord, Velocity | Checks whether a player is muted |
| **RedisBungee** | BungeeCord, Velocity | Redis Pub/Sub and network communication |
| **Spicord** | Optional dependency | Declared as an optional dependency; the native Discord bridge in this codebase is implemented through JDA |

### Vanish support

When a supported vanish plugin is present and its hook is enabled, CleanStaffChat can take vanished players into account in supported player-list and online-count features, including Discord presence.

The available vanish integrations vary by platform.

### Ban and mute plugins

LiteBans and LibertyBans can be queried to determine whether a player is muted. CleanStaffChat does not replace these punishment plugins or implement a complete punishment system of its own; it uses their APIs to integrate mute state into chat handling.

---

## Placeholders and formatting

The **messages.yml** file contains the formats used for chat channels, staff events, StaffList and system messages.

Common placeholders include:

| Placeholder | Meaning |
| --- | --- |
| **%prefix%** | Channel/message prefix |
| **%user%** | Sender's name |
| **%message%** | Message content |
| **%userprefix%** | Player prefix, when provided by a supported permission plugin |
| **%usersuffix%** | Player suffix, when provided by a supported permission plugin |
| **%displayname%** | Display name, where supported |
| **%server%** | Current backend server on proxy platforms |
| **%serverbefore%** | Previous backend server in switch notifications |
| **%player%** | Player name in StaffList |
| **%afk%** | Text representing AFK status |
| **%online%** | Number of online staff members, for StaffList headers/footers |
| **%usergroup%** | User group in supported Discord StaffList formats |
| **%username%** | Discord username in Discord message formats |
| **%players%** | Online player count in the bot activity |

Placeholder availability depends on the platform and the specific message format. For example, **%server%** and **%serverbefore%** are proxy-specific, while PlaceholderAPI is available only in the Spigot implementation. Comments in the generated **messages.yml** describe which placeholders are accepted by each format.

### Legacy colors and MiniMessage

The default message formats use legacy color codes such as **&a** and **&c**.

Spigot and Velocity provide MiniMessage/MiniPlaceholders options. BungeeCord provides MiniMessage support. Enable the relevant setting before using MiniMessage formatting, and make sure prefixes/suffixes supplied by your permissions plugin use the expected format.

The **settings.prevent_color_codes** option blocks messages containing legacy color codes. The configuration comments also note that it can help prevent blank messages.

---

## Spigot + Proxy compatibility modes

In a normal proxy network, CleanStaffChat only needs to run on the proxy. Some proxy/backend chat configurations can, however, cause players to be kicked or messages to be delivered twice.

The project provides two specific compatibility modes. These modes require CleanStaffChat to be installed and configured **both on the proxy and on the Spigot backend servers**.

### BungeeCord — kick workaround

If players are kicked when switching from StaffChat mode back to public chat, the code provides the **modules.kick_workaround** option.

Steps:

1. Install CleanStaffChat on BungeeCord and on the affected Spigot backend servers.
2. Set **kick_workaround: true** under **modules** in the configuration on both the proxy and the backend servers.
3. Restart the affected processes.

In this mode, the Spigot implementation enters proxy/workaround mode and disables its local channel handling, leaving the proxy to handle the chat flow.

### Velocity — duplicate message workaround

If StaffChat, AdminChat or DonorChat messages are delivered twice, the code provides the **modules.double_message_workaround** option.

Steps:

1. Install CleanStaffChat on Velocity and on the affected Spigot backend servers.
2. Set **double_message_workaround: true** under **modules** in the configuration on both the proxy and the backend servers.
3. Restart the affected processes.

The Spigot implementation then enters proxy mode and does not register its local channel handlers.

> Do not enable these options unless CleanStaffChat is also installed and configured on the Spigot backend servers. The workaround uses a plugin-message channel between the proxy and the backend.

### SignedVelocity / unSignedVelocity

On Velocity, the plugin warns that addons such as **SignedVelocity** (recommended by the plugin's log message) or **unSignedVelocity** may be needed to avoid kicks or chat issues with modern clients and signed chat.

Check the addon's compatibility with your Velocity version and backend server setup before installing it.

---

## Updates and diagnostics

### Update checks

The **modules.update_check** option enables periodic checks for newer plugin versions.

When **modules.auto_update** is enabled, CleanStaffChat attempts to download the JAR from the release URL configured in the code. The downloaded file is placed in the plugins directory and requires a restart before the new version is loaded.

For production environments, manual updates are recommended. Always back up the plugin and its configuration before updating.

### Metrics

The **modules.stats** option enables bStats metrics. The Spigot implementation skips metrics for versions marked as alpha.

### Debug command

The **/scdebug** command is present in the Spigot and proxy implementations and can be used to collect diagnostic information.

When reporting an issue, include the output of this command where available, together with the relevant startup logs.

### Reload command

**/screload** reloads the plugin configuration. A full restart is still recommended after changes that affect plugin initialization, external hooks or library loading.

---

## Building from source

CleanStaffChat uses **Maven** and is organized as a multi-module project.

To build all modules:

~~~bash
git clone https://github.com/frafol/CleanStaffChat.git
cd CleanStaffChat
git checkout 2.0.0
mvn clean package
~~~

The project contains these modules:

- **spigot**
- **bungeecord**
- **velocity**
- **universal**

JAR files are generated in the corresponding module **target/** directories.

To build an individual module together with its Maven dependencies:

~~~bash
mvn -pl spigot -am clean package
mvn -pl bungeecord -am clean package
mvn -pl velocity -am clean package
~~~

CleanStaffChat 2.0.0 requires **Java 16 or newer** on every platform (Spigot, BungeeCord and Velocity modules all compile to Java 16; note that BungeeCord required only Java 11 up to 1.17.x). Use a JDK compatible with the compiler configuration of each module to build from source.

---

## Troubleshooting

### Messages are delivered twice on Velocity

- Make sure CleanStaffChat is installed only on the proxy, unless you are intentionally using the workaround.
- Review the [Velocity duplicate message workaround](#velocity--duplicate-message-workaround).
- Check whether SignedVelocity or unSignedVelocity is needed and compatible with your setup.

### Players are kicked when switching from StaffChat to public chat on BungeeCord

- Review the [BungeeCord kick workaround](#bungeecord--kick-workaround).
- If enabling the workaround, install CleanStaffChat on the Spigot backends as well and set the option on both implementations.

### StaffList is not registered

- On BungeeCord and Velocity, make sure LuckPerms is installed and loaded.
- On Spigot, install LuckPerms or UltraPermissions.
- Check that **modules.stafflist_module** is enabled.
- Check the configured StaffList permissions.

### Discord messages are not forwarded

- Check that **discord.enabled** is set to **true**.
- Verify that the bot token is valid.
- Check the configured channel IDs.
- Make sure the bot can view, read and send messages in those channels.
- Enable the Message Content intent in the Discord Developer Portal.
- Check that the channel's Discord module is enabled in **config.yml**.
- Review the logs for JDA connection or authentication errors.

### RedisBungee is not detected

- Make sure RedisBungee is installed on the proxy.
- Check that RedisBungee has loaded successfully.
- Enable **redis.enabled** only after verifying the RedisBungee installation.
- Review CleanStaffChat's startup logs.

### A channel does not work on a specific backend

- Check **servers.yml**.
- Make sure the backend name matches the name registered in the proxy exactly.
- Check whether the channel is blocked on that backend.
- Verify the relevant channel modules and player permissions.

### LuckPerms prefixes or placeholders are missing

- Make sure the relevant plugin/provider is installed on the correct platform.
- Check the format in **messages.yml**.
- If using MiniMessage, make sure it is enabled in **config.yml** and that permission prefixes/suffixes use MiniMessage formatting.
- On Spigot, check that PlaceholderAPI is installed for PlaceholderAPI-specific placeholders.

---

## Support

For support, questions and bug reports, use the project's Discord server:

**https://dsc.gg/futuredevelopment**

When reporting a problem, include:

- Platform and version (Spigot/Paper/Folia, BungeeCord or Velocity).
- CleanStaffChat version.
- Relevant third-party plugins (permissions, vanish, ban/mute, Redis, Discord).
- The affected configuration files, with tokens and credentials removed.
- Relevant logs and **/scdebug** output, where available.
- The steps needed to reproduce the issue.

---

**Author:** [frafol](https://github.com/frafol)  
**Repository:** https://github.com/frafol/CleanStaffChat  
**Documented version:** 2.0.0
