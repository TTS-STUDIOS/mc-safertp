# Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `safertp.use` | `true` | Use `/rtp` |
| `safertp.admin` | `op` | `/rtp reload`, `/rtp other <player>` |
| `safertp.world.<name>` | `true` | Use RTP in the named world (set it to false to close a world) |
| `safertp.bypass.cooldown` | `op` | Skip cooldown entirely |
| `safertp.bypass.cost` | `op` | Skip economy cost |
| `safertp.bypass.combat` | `op` | Use `/rtp` while fighting |
| `safertp.cooldown.<seconds>` | — | Override cooldown to `<seconds>` (lowest granted value wins) |

## Cooldown Tiers Example

Grant `safertp.cooldown.60` to VIP rank for a 60-second cooldown instead of the default 300.
Multiple nodes can be granted; the lowest value applies.
