> 🌐 [English](../PlaceholderAPI.md) · **Español**

# 📊 PlaceholderAPI

SafeRTP da a PlaceholderAPI dos placeholders sobre el enfriamiento de `/rtp`, para marcadores, tabs, hologramas o menús.

---

## ⚙️ Puesta en marcha

1. Pon PlaceholderAPI en `plugins/` y reinicia.
2. SafeRTP registra solo la expansión `safertp` cuando PlaceholderAPI está activo. Va dentro del jar de SafeRTP: no hay nada que bajar con `/papi ecloud`.
3. Compruébalo con `/papi parse me %safertp_cooldown%`.

Sin PlaceholderAPI no se sustituyen y salen tal cual.

---

## 📋 Placeholders

| Placeholder | Devuelve |
|-------------|----------|
| `%safertp_cooldown%` | Segundos que faltan para poder usar `/rtp` otra vez. `0` si ya puede. |
| `%safertp_can_use%` | `true` si el jugador no tiene enfriamiento de `/rtp`, `false` si lo tiene. |

Conviene saber:

- Solo funcionan con jugadores conectados. Con un jugador desconectado devuelven texto vacío.
- Leen solo el enfriamiento de `/rtp`. El de `/rtp back` va aparte y no tiene placeholder.
- `%safertp_can_use%` no mira permisos, acceso al mundo, coste ni horas jugadas: `true` solo quiere decir «sin enfriamiento».
- Quien tiene `safertp.bypass.cooldown` nunca recibe enfriamiento, así que siempre ve `0` y `true`.
- Los enfriamientos viven en memoria: tras un reinicio todos ven `0` y `true`.

---

## 💡 Ejemplo: botón de DeluxeMenus

```yaml
rtp:
  material: ENDER_PEARL
  slot: 13
  display_name: "&bTeletransporte aleatorio"
  lore:
    - "&7Listo en: &e%safertp_cooldown%s"
  view_requirement:
    requirements:
      listo:
        type: string equals
        input: "%safertp_can_use%"
        output: "true"
  left_click_commands:
    - "[player] rtp"
```

---

🏠 [Inicio](Home) · 📦 [Instalación](Installation) · 🎮 [Comandos y Permisos](Commands-and-Permissions) · ⚙️ [Configuración](Configuration)
