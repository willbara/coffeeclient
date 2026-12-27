<p align="center">
  <img src="images/icon.png" alt="Coffee Client" width="128">
</p>

<p align="center">
  Coffee Client is an open-source utility mod for Minecraft 26.2 that adds a customizable interface
  and 199 high-quality modules across nine categories.
</p>

<p align="center">
  <img alt="Minecraft 26.2" src="https://img.shields.io/badge/Minecraft-26.2-3C8527?style=flat-square">
  <img alt="Fabric" src="https://img.shields.io/badge/Fabric-Loader-8B5E3C?style=flat-square">
  <img alt="Java 25" src="https://img.shields.io/badge/Java-25-E76F00?style=flat-square">
  <img alt="199 modules" src="https://img.shields.io/badge/Modules-199-6F4E37?style=flat-square">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/License-GPL--3.0-4B3621?style=flat-square">
</p>

<p align="center">
  Inspired by Meteor Client.
</p>

---

| | |
|---|---|
| Mod ID / package | `coffeeclient` / `dev.coffeeclient` |
| Minecraft | 26.2 (unobfuscated, no mappings) |
| Loader / API | Fabric Loader ≥ 0.18.4 (built against 0.19.5), Fabric API `0.161.0+26.2` |
| Build | Gradle 9.7.1 wrapper, Fabric Loom 1.18.4, Java 25 |
| Side | Client only (`"environment": "client"`) |
| Licence | GNU GPL v3.0 (`LICENSE`) |

## Preview

<p align="center">
  <img src="images/clickgui.png" alt="ClickGUI showing modules grouped into nine categories" width="900">
</p>

<p align="center">
  <img src="images/settings.png" alt="Theme settings with preset themes" width="440">
  <img src="images/dash.png" alt="Dashboard with world info, performance, module timings and log" width="440">
</p>

## Build and run

```bash
./gradlew build              # jar in build/libs/
./gradlew runClient          # dev client
./gradlew test               # unit tests
./gradlew runClientGameTest  # in-game checks (needs an unlocked desktop)
```

Java 25 is required. If only a Java 25 JRE is installed, the foojay toolchain resolver in
`settings.gradle` downloads a JDK automatically.

`./gradlew runClient -PdevTour` is a smoke test: it creates or reopens the `CoffeeTour` world, opens
every screen, writes screenshots to `run/screenshots/`, and quits.

## Deploy to a test profile

```bash
./gradlew deployToTestProfile
```

This builds the jar, removes older copies of this mod from `<testProfileDir>/mods/`, and copies the new
one in. Nothing else in the profile is read, changed or deleted. Set the path with `testProfileDir` in
`gradle.properties`, or override it:

```bash
./gradlew deployToTestProfile -PtestProfileDir="/path/with spaces/My Profile"
```

The profile needs Minecraft 26.2 + Fabric Loader and the matching Fabric API `0.161.x+26.2` jar.

## Keybinds

Global keys appear under *Coffee Client* in vanilla Controls and can be rebound in
**Settings → Keybinds**.

| Action | Default |
|---|---|
| Open dashboard | Right Shift |
| Open ClickGUI | Right Ctrl |
| HUD editor, macros, profiles, friends, settings, keybinds, history | Unbound |

Module keys are unbound by default and are set in **Settings → Module keybinds** or from a module's
ClickGUI keybind row. Any binding can use a keyboard key or a mouse button, and **Esc** closes any
client screen. A module's **Bind mode** is *Toggle* (each press switches it) or *Hold* (on only while
the key is down).

- **ClickGUI:** left-click toggles a module, right-click (or `+`) expands settings, drag headers to move
  columns, type to search.
- **HUD editor:** drag elements (they snap to edges and a 4 px grid), right-click to hide one, `R` to
  reset the layout.

## Commands

A chat line that starts with `~` is a client command. It runs locally and is never sent to the server,
even when it is mistyped. The chat box completes commands, module names and setting names with Tab.
The prefix and an on/off switch are in **Settings → Mod options**.

| Command | Does |
|---|---|
| `~help [command]` | lists the commands, or shows how to use one |
| `~toggle <module> [on\|off]` (`~t`) | switches a module |
| `~bind <module> [toggle\|hold]` | binds the module to the next key or mouse button you press (Esc cancels) |
| `~bind <module> <key\|none> [toggle\|hold]`, `~binds` | binds to a named key, clears the key, or lists module keys |
| `~set <module> [setting] [value]` | lists a module's settings, shows one, or changes it |
| `~option [name] [value]` | the same for the client-wide Mod options |
| `~reset <module> [setting]` | puts one setting or all of them back to the default |
| `~reset bind <module>`, `~reset layout hud\|clickgui` | clears a module's key, or resets a layout |
| `~modules [category]` | lists what is on, or every module of a category |
| `~open <screen>`, `~open module <module>` | opens a client screen, or a module's settings window |
| `~friend add\|remove <name>`, `~friend list` (`~f`) | edits the friend list |
| `~profile load\|save\|delete <name>`, `~profile list` | loads, saves or deletes a profile |
| `~macro run\|stop <name>`, `~macro stopall\|list` | controls macros |
| `~code copy\|paste\|undo <module>` | shares a module's settings through the clipboard |
| `~panic` | switches every module off; again to restore them |
| `~say <text>` | sends the text as normal chat, even if it starts with `~`; Starscript is filled in |

Names are typed in lower case with dashes for spaces (`replace-durability`). Values by kind of setting:

| Setting | Value |
|---|---|
| on/off | `true`, `false` or `toggle` |
| number | the number (clamped to the setting's range) |
| choice | the choice's name |
| text | the text |
| colour | `#RRGGBB` (keeps the opacity) or `#AARRGGBB` |
| list | `add <entry>`, `remove <entry>` or `clear`; `minecraft:` may be left out |

Names in the replies of `~help`, `~modules`, `~binds`, `~set <module>` and `~option` show a description
when hovered and start a command in the chat box when clicked. A macro's *Say / command* step runs
these commands too.

## Configuration

| File | Contents |
|---|---|
| `config/coffeeclient/config.json` | theme, mod options, modules, HUD layout, ClickGUI layout |
| `config/coffeeclient/backups/` | the 5 newest copies of `config.json` (taken at launch and before a profile load, reset or restore); restore one in **Settings → Config backups** |
| `config/coffeeclient/friends.json` | friend list |
| `config/coffeeclient/macros.json` | macros |
| `config/coffeeclient/profiles.json` | saved profiles |
| `config/coffeeclient/chatlogs/<date>.log` | chat history (*MessageLogger*) |

Saves are debounced, written through a temp file with an atomic rename, and a corrupt file is moved
aside as `*.corrupt-<timestamp>` and replaced with defaults.

Loading a profile replaces the whole configuration: anything the profile does not mention goes back
to its default.

### Upgrading to 1.15.0

Older versions saved five pairs of settings under shared names. Coffee keeps the values still
present in the file. Check **ElytraFly** Bounce yaw and pitch, **Jesus** water dip options and
**StashFinder** man-made max Y after upgrading. If an older save overwrote one of those values,
it starts at its default. The HUD angle toggles, lava dip options and mining-trail max Y now
save independently.

**NewChunks** and **StashFinder** now keep separate histories for each singleplayer save folder.
Old shared histories stay in `config/coffeeclient/chunkdata/singleplayer/` and
`config/coffeeclient/stashes/singleplayer.json`. New histories start empty because the old
records do not identify their world. Renaming a save folder also starts a separate history.

## Adding a module

Create a class under `module/modules/<category>/` and add it to `ModuleManager.createModules()`:

```java
public final class AutoWave extends Module {
	public final BooleanSetting loud = setting(new BooleanSetting("Loud", "Wave harder", false));

	public AutoWave() {
		super("AutoWave", Category.MISC, "Waves at nearby players.");
	}

	@Override public void onTick() { /* runs every client tick while enabled */ }
}
```

The module then appears in the ClickGUI and Settings, and its state and settings are saved
automatically. Override `onEnable` / `onDisable` as needed, or subscribe to events through
`CoffeeClient.events()`.

## Architecture

```
core/     entrypoint, event bus, keybinds
module/   module base, manager, modules/<category>
command/  chat commands (add one to Commands)
setting/  typed settings
gui/      screens, widgets, theme, animations
hud/      HUD manager and elements
config/   config and profiles
util/     shared helpers
mixin/    one mixin per hook point, delegating to modules
```
