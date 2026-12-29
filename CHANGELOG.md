# LogicLib for Paper changelog

## 0.3.0
**New**
- For plugin makers: LogicParticles draws other particle types (end_rod, flame, soul_fire_flame, happy_villager, heart, portal, crit, glow, electric_spark and any other Bukkit particle without extra data), dust from size 0.01 to 4, and lets you choose the space between particles. All of them can be seen from more than 32 blocks away.
- One name works on every version, even where Minecraft renamed the particle. If the server's version doesn't have a type, dust in your color is drawn instead.

## 0.1.0
- First version. One jar for Paper 1.12.2 to 26.3 (built for Java 8, compiled against the 1.13.2 API).
- LogicVersion: which Minecraft version the server runs (old and year-based numbers).
- LogicConfigs: config.yml with new keys added automatically.
- LogicText: colored chat messages with a prefix.
- LogicParticles: per-player colored particle lines, boxes and circles on every version.
