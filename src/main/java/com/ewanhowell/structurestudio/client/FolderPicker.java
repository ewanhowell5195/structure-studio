package com.ewanhowell.structurestudio.client;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
//? if >=26.3 {
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.system.MemoryUtil;
//?} else {
/*import org.lwjgl.util.tinyfd.TinyFileDialogs;
*///?}
import org.slf4j.Logger;

import java.util.function.Consumer;

final class FolderPicker {
  private static final Logger LOGGER = LogUtils.getLogger();

  private FolderPicker() {}

  //? if >=26.3 {
  private static final SDL_DialogFileCallback CALLBACK = SDL_DialogFileCallback.create(FolderPicker::closed);
  private static Consumer<String> picked;
  private static Runnable failed;

  static void pick(String title, Consumer<String> picked, Runnable failed) {
    FolderPicker.picked = picked;
    FolderPicker.failed = failed;
    SDLDialog.SDL_ShowOpenFolderDialog(CALLBACK, 0, Minecraft.getInstance().getWindow().handle(), (CharSequence) null, false);
  }

  private static void closed(long userdata, long files, int filter) {
    if (files == 0) {
      LOGGER.error("The folder picker failed: {}", SDLError.SDL_GetError());
      Minecraft.getInstance().execute(failed);
      return;
    }
    long first = MemoryUtil.memGetAddress(files);
    String path = first == 0 ? null : MemoryUtil.memUTF8(first);
    Minecraft.getInstance().execute(() -> picked.accept(path));
  }
  //?} else {
  /*static void pick(String title, Consumer<String> picked, Runnable failed) {
    Thread thread = new Thread(() -> {
      try {
        String path = TinyFileDialogs.tinyfd_selectFolderDialog(title, "");
        Minecraft.getInstance().execute(() -> picked.accept(path));
      } catch (Throwable exception) {
        LOGGER.error("The folder picker failed", exception);
        Minecraft.getInstance().execute(failed);
      }
    }, "Structure Studio folder picker");
    thread.setDaemon(true);
    thread.start();
  }
  *///?}
}
