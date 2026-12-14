> 🌐 **English** · [Español](es/PlaceholderAPI.md)

# 📊 PlaceholderAPI

SafeRTP gives PlaceholderAPI two placeholders about the `/rtp` cooldown, for scoreboards, tab lists, holograms or menus.

---

## ⚙️ Setup

1. Put PlaceholderAPI in `plugins/` and restart.
2. SafeRTP registers the `safertp` expansion on its own when PlaceholderAPI is enabled. It is inside the SafeRTP jar: there is nothing to download with `/papi ecloud`.
3. Check it with `/papi parse me %safertp_cooldown%`.

Without PlaceholderAPI the placeholders are not replaced and show as written.

---

## 📋 Placeholders

| Placeholder | Returns |
|-------------|---------|
| `%safertp_cooldown%` | Seconds left before the player can use `/rtp` again. `0` when ready. |
| `%safertp_can_use%` | `true` when the player has no `/rtp` cooldown, `false` otherwise. |

Good to know:

- They only work for players who are online. For an offline player both return an empty string.
- They read the `/rtp` cooldown only. The `/rtp back` cooldown is separate and has no placeholder.
- `%safertp_can_use%` does not check permissions, world access, cost or play time: `true` only means "no cooldown running".
- Players with `safertp.bypass.cooldown` never get a cooldown, so they always see `0` and `true`.
- Cooldowns are kept in memory: after a restart everyone shows `0` and `true`.

---

## 💡 Example: DeluxeMenus button

```yaml
rtp:
  material: ENDER_PEARL
  slot: 13
  display_name: "&bRandom teleport"
  lore:
    - "&7Ready in: &e%safertp_cooldown%s"
  view_requirement:
    requirements:
      ready:
        type: string equals
        input: "%safertp_can_use%"
        output: "true"
  left_click_commands:
    - "[player] rtp"
```

---

🏠 [Home](Home) · 📦 [Installation](Installation) · 🎮 [Commands & Permissions](Commands-and-Permissions) · ⚙️ [Configuration](Configuration)
