# How to install and run The_Zone on Windows

**English** · [עברית](INSTALL.he.md) · [Русский](INSTALL.ru.md)

This guide sets up Minecraft Java Edition with the NeoForge mod loader and the mod The_Zone on a
Windows PC. You do this once. Later, a new version of The_Zone only needs step 7 ("Update The_Zone").

You need:

- A Windows 10 or 11 PC.
- A Microsoft account that owns **Minecraft: Java Edition** (bought on minecraft.net).
  Note: "Minecraft for Windows" / Bedrock is a different game and cannot run mods.
- About 30 minutes and an internet connection.

The exact versions The_Zone needs right now:

| What | Version |
|---|---|
| Minecraft Java | **26.4** (not 26.4.1) |
| NeoForge (mod loader) | **26.4.0.34-beta** |
| Java (needed only to run the NeoForge installer) | 25 |

If a later The_Zone version needs a different Minecraft or NeoForge version, Claude will tell you and
give you the new installer link.

---

## 1. Install the Minecraft Launcher

1. Go to <https://www.minecraft.net/download>.
2. Download the Minecraft Launcher for Windows and install it.
3. Open the launcher and sign in with your Microsoft account.

## 2. Run plain Minecraft 26.4 once

This lets the launcher download the game files and checks that everything works before any mods.

1. In the launcher, choose **Minecraft: Java Edition** on the left.
2. Click the **Installations** tab at the top, then **New installation**.
3. Name: `Minecraft 26.4`. Version: pick **release 26.4** from the list (not 26.4.1).
4. Click **Create**. Move the mouse over the new installation and click **Play**.
5. When the game reaches the title screen, click **Quit Game**.
6. **Close the Minecraft Launcher completely.**

## 3. Install Java

The NeoForge installer is a Java program, so Windows needs Java to open it.
(The game itself brings its own Java; this one is only for the installer.)

1. Go to <https://adoptium.net/temurin/releases/?version=25&os=windows>.
2. Download the **JRE**, **.msi** file for **x64** (if your PC is an ARM laptop, pick **aarch64**).
3. Open the downloaded file and click **Next** through the installer. On the screen with the list of
   features, **"Associate .jar"** is usually already on. If it has a red **X**, click it and choose
   **"Will be installed on local hard drive"**. Then finish the install.

## 4. Install NeoForge

1. Download the NeoForge installer (direct link to the exact version The_Zone uses):
   <https://maven.neoforged.net/releases/net/neoforged/neoforge/26.4.0.34-beta/neoforge-26.4.0.34-beta-installer.jar>
   - If the browser warns about the file, keep it. It comes from the official NeoForge site.
     - **Chrome:** click **Keep**.
     - **Edge** ("isn't commonly downloaded"): point at the download, click **…**, then **Keep**,
       then **Show more**, then **Keep anyway**.
2. Open your **Downloads** folder and **double-click** `neoforge-26.4.0.34-beta-installer.jar`.
   Windows may hide the `.jar` ending, so the file can show as just
   `neoforge-26.4.0.34-beta-installer`. If you downloaded it twice, the name may end in `(1)`:
   delete the extra copies first.
   - If a NeoForge window opens, go to step 3.
   - If nothing happens, or the file opens as a ZIP folder or in WinRAR/7-Zip, start it this way instead:
     1. In the Downloads folder, click the address bar at the top, type `cmd` and press **Enter**.
        A black window opens.
     2. Type this line and press **Enter**:
        ```
        java -jar neoforge-26.4.0.34-beta-installer.jar
        ```
     3. If it says `'java' is not recognized`, restart the PC (so Windows sees the new Java) and try
        again.
3. In the NeoForge window, make sure **Install client** is selected and click **Proceed** (or **OK**).
4. Wait until it says it finished successfully (this can take a few minutes), then click **OK**.

## 5. Make a "The_Zone" profile in the launcher

A separate profile keeps The_Zone's worlds and settings away from your normal Minecraft.

1. Make an empty folder **C:\The_Zone**: open **This PC**, then **Local Disk (C:)**, right-click an empty
   spot, choose **New → Folder** and name it `The_Zone`. (Don't use the Documents folder: on many PCs it is
   synced by OneDrive, which can damage game files.)
2. Open the Minecraft Launcher, choose **Minecraft: Java Edition**, then **Installations**.
3. You may see a new installation called **NeoForge**. You can leave it; we make our own instead.
   Click **New installation**.
4. Name: `The_Zone`.
5. Version: pick **release neoforge-26.4.0.34-beta**. If you don't see it, scroll the list.
6. Game directory: click **Browse** and choose the **C:\The_Zone** folder you made.
7. (Optional, for smoother play) Click **More options**. In **JVM arguments**, change the first part
   `-Xmx2G` to `-Xmx6G` if your PC has 16 GB of memory or more, or to `-Xmx4G` if it has 8 GB.
8. Click **Create**.
9. Move the mouse over **The_Zone** and click **Play**. The first start is slow. If the launcher warns that the
   installation uses mods, click **Play** again.
10. When you reach the title screen, click **Quit Game**. This creates a **mods** folder inside
    **C:\The_Zone**.

## 6. Add the mod The_Zone

1. Download the newest The_Zone file. It is named like `the_zone-step-2.jar` (the number is the development
   step). Claude attaches it in the project thread; it is also in the project's files under
   **rift / builds**. Take the file with the **highest step**: each one already contains all
   earlier steps. If the browser warns about the file, keep it, the same way as in step 4.
2. Open **C:\The_Zone\mods** and copy the `.jar` file into it.
   There must be **only one** `the_zone-*.jar` file in this folder.
3. In the launcher, click **Play** on the **The_Zone** installation.
4. Check that it worked: on the title screen click **Mods**. **The_Zone** should be in the list.
5. Click **Singleplayer**, then **Create New World**, and play. When you join a new world, The_Zone asks you
   to choose a difficulty.

## 7. Update The_Zone (when a new step is ready)

1. Close the game.
2. Back up your worlds: copy the folder **C:\The_Zone\saves** somewhere safe. The_Zone is in early
   development, and a new version can break an old world.
3. In **C:\The_Zone\mods**, delete the old `the_zone-*.jar` file and copy in the new one. If you played the older
   version called Rift, also delete every `rift-*.jar` from your mods folders: Rift and The_Zone must not run together.
4. Only if Claude said the Minecraft or NeoForge version changed: run the new NeoForge installer
   from the link Claude gave you (as in step 4), then in the launcher edit the **The_Zone** installation
   and pick the new NeoForge version.
5. Click **Play**.

## If something goes wrong

| Problem | What to do |
|---|---|
| The game closes or shows an error screen while loading | Make sure only one `the_zone-*.jar` is in the `mods` folder, and that the The_Zone profile uses **neoforge-26.4.0.34-beta**. |
| "The_Zone requires neoforge …", or The_Zone is not in the **Mods** list | The profile is on the wrong version, or the file is not in `C:\The_Zone\mods`. Edit the **The_Zone** installation and choose **neoforge-26.4.0.34-beta**. |
| NeoForge is missing from the version list | Close the launcher completely, run the NeoForge installer again (step 4), then reopen the launcher. |
| The NeoForge installer says the Minecraft folder was not found | Run plain Minecraft once first (step 2), close the launcher, then try again. |
| Something else | Send Claude the file **C:\The_Zone\logs\latest.log** (and, if the game crashed, the newest file in **C:\The_Zone\crash-reports**), and describe what you did. |
