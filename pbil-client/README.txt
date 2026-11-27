Pbil Client 1.3 (Fabric, Minecraft 1.21.11)
===========================================

BAUEN (GitHub): ALLE Dateien dieses Ordners ins Repository hochladen, auch den versteckten Ordner .github.
build.gradle liegt zusaetzlich als build.gradle.txt dabei - der Workflow kopiert sie automatisch, falls build.gradle fehlt.
Unter "Actions" laeuft der Build, die Jar liegt bei "Artifacts" (pbil-client). Jar + Fabric API in den mods-Ordner.

BENUTZEN
  Rechts-Shift  Menue (goldenes Click-GUI, Mausrad scrollt, ">" = Einstellungen)
  O             loescht die gemerkten Spieler-Koordinaten (Tasten aenderbar unter Steuerung -> Pbil Client)
  Einstellungen: config/pbil_client.properties     Makros: config/pbil_macros.txt (Name=Text, mit / = Befehl)

MODULE
  Combat    KillAura, TriggerBot, CrystalAura, AutoTotem, Surround, Hitboxes, AimAssist, AutoArmor
  Misc      AutoRespawn, AutoEat, AntiAFK, AutoClicker, LegitAutoTool, CoordSnapper, WeatherNotifier, BlockNotifier
  Donut     Netherite Finder (Ancient Debris, Standard 20 Bloecke), Spawner Notifier, Player Detection
  Base      Chunk Scanner, Sus Chunk Finder
  Pbil Client  Watermark, ModuleList, Coordinates, ArmorHUD, PvPInfo, Speed (BPS), Radar, FPS Boost
  Movement  Sprint, Speed, Fly, Step, NoFall, AutoWalk, AutoJump, AirStuck, BoatFly, EntitySpeed, ElytraFly, Jesus, Sneak, Spider
  Macro     eigene Chat-Makros aus config/pbil_macros.txt
  Render    PlayerESP (3D-Hitbox, roter Chunk bis Bedrock, Koordinaten, Items ueber dem Kopf), MobESP, ItemESP, CrystalESP,
            StorageESP, SpawnerESP, BlockESP (bis Deepslate, Hoehe einstellbar), Tracers (ab Fadenkreuz), Nametags, Fullbright, Zoom,
            Glow ESP, Hole ESP, Low Health Warning, Trajectories, Pearl Trajectory, Spawner Nametag,
            Freecam (freie Kamera durch Waende, WASD/Leertaste/Shift), Freelook (nur die Kamera dreht sich)
  Visuals   Custom Crosshair, Custom Fov, Block Overlay, Target ESP, Hit Particles, Jump Circles, Particles, Target Spirit, Color Grading

NICHT DABEI (brauchen Eingriffe in den Minecraft-Renderer oder Server-Spezialwissen)
  Xray, Motion Blur (braucht einen Shader), 3D Hand/Character, Custom Glint, Hand-Module, Swing Animation, Time Changer,
  Discord/Spotify, Auto Reconnect, Name Protect, Fast Use sowie die Donut-Wirtschafts-Macros (AH Sniper usw.).


=== NEU in 1.4 ===
- Menue komplett neu: jede Kategorie hat ihre eigene Farbe, Regenbogenleiste oben, farbige Modulliste und Watermark.
- Jedes Modul hat eine TASTE: im Menue auf ">" klicken -> "Taste" -> beliebige Taste druecken.
  Backspace oder Entf loescht die Taste. Gespeichert wird automatisch.
- BlockESP: in den Einstellungen "Bloecke waehlen..." -> alle Bloecke als Symbole, anklicken = ESP zeigt sie
  (jeder Block bekommt seine eigene Farbe). Scan geht jetzt von ganz oben bis Bedrock.
- PlayerESP: roter Chunk als hohe Saeule von der Welthoehe bis Bedrock.
- Player Detection: zeigt 2 Chunks (orange + gelb) - in einem davon ist der Gegner. Dazu Chat-Meldung.
- Auto Double Tap / Auto Triple Tap (Combat): schlaegt 2x bzw. 3x schnell auf das Ziel im Fadenkreuz.
- Schematic Builder (Donut): Plaene in config/pbil_schematics/*.txt (Beispiel wird angelegt).
  Zeilen: "x y z block" oder "fill x1 y1 z1 x2 y2 z2 block". Material in die Hotbar. Kein .litematic.
- NICHT enthalten: Motion Blur (braucht Shader) und Fake Stats.

=== NEU in 1.5 ===
- Suchfeld oben im Menue: einfach tippen, Module werden gefiltert.
- HUD Stil (Kategorie Pbil Client): 5 Stile (Regenbogen, Kategorie-Farben, Gold, Minimal, Neon), Hintergrund und Farbleiste an/aus.
- Auto Double Tap: Hit, Obi, Crystal, Crystal.  Auto Triple Tap: Obi, Crystal, Hit in die Luft, Obi, Crystal, Crystal.
  Auf den Block schauen, Modul per Taste anschalten (laeuft einmal ab). Obi + Crystals in die Hotbar, Schwert-Slot einstellbar.
- Schematic Builder: "1. Ecke = hier" und "2. Ecke = hier + Bereich als Plan speichern" kopiert ein Gebaeude in eine Plan-Datei.
  Dann Ursprung setzen, Modul anschalten, Material in die Hotbar - es baut von unten nach oben.
- Motion Blur: weiterhin nicht enthalten.

=== 1.5.1 === Sus Chunk Finder / Chunk Scanner zeichnen jetzt eine farbige Saeule von oben bis Bedrock um jeden gefundenen Chunk (gelb/orange/rot je nach Menge), Standard ab 4 Bloecken.

=== 1.6 ===
Schematic Builder: "Plan waehlen..." zeigt alle Plaene aus config/pbil_schematics zum Anklicken. Er baut langsam (Pause + Zufall),
dreht sich erst zum Block und setzt im naechsten Tick, nur in normaler Reichweite, und laeuft selbststaendig mit (Mitgehen).

=== 1.7 ===
- Ore Miner (Donut): laeuft/graebt zum naechsten Erz und baut es ab (Spitzhacke in die Hotbar), meidet Lava/Wasser.
- ~45 neue Module (Menue scrollt): Keystrokes, Target HUD, Biome/Direction/World Time HUD, Nether Coords, Entity Counter, Memory/Ping HUD,
  Session Stats, FPS/Ping Graph, Death Coordinates, Notifications, Module Profiles, Pearl/Projectile ESP, Arrow/Projectile Trails, Totem ESP,
  Bed/Respawn Anchor/Nether Portal ESP, Ore Highlight, Storage Labels, Dropped Item Labels, Player Direction Arrows, Waypoints, Light Level Overlay,
  Spawn Sphere, Chunk Borders, Player Skeleton, Invisible Player Indicator, Held Item ESP, Player Info, Friends/Enemies/Focus,
  Chat Timestamps/Cleaner/Message Filter/Auto GG/Auto Reply.
- Config-Dateien: pbil_filter.txt, pbil_autoreply.txt, pbil_waypoints.txt, pbil_friends.txt (im config-Ordner).

=== 1.7.1 === ESP-Fix: Linien werden jetzt am Bildschirmrand abgeschnitten statt zu verschwinden, Kasten-ESP wird auch gezeichnet, wenn Teile hinter dir liegen. Player Detection: bis 512 Bloecke (32 Chunks) + Linie zum Chunk.
