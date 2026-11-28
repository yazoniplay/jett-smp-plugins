# Jett SMP Plugins

Java plugins for the Jett SMP, targeting **Minecraft Java 1.21.11 on Purpur**.

## Modules

- **SoulMace**: gives every player a permanent, owner-bound, unbreakable mace. Every player kill awards XP, increments permanent kills and the current streak, and contributes to level progression. Levels increase the mace's damage bonus.
- **Blue GUI system**: `/soulmace` opens the main menu with mace stats, progression milestones, kill achievements, leaderboard, personal settings, and an operator-only admin panel.

## Build

Requirements: JDK 21 and Gradle 8.10 or newer.

```bash
gradle :soulmace:build
```

The plugin JAR is created at:

```
soulmace/build/libs/soulmace-1.0.0.jar
```

Copy the JAR into the server's `plugins` folder and restart the server.

## Commands

- `/soulmace` - open the GUI
- `/smace` - alias
- `/mace` - alias
- `/soulmace reload` - reload config (operator permission)

Player progression and menu settings are stored in `plugins/JettMace/players.yml`. General settings are in `plugins/JettMace/config.yml`.
