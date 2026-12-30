package com.ewanhowell.structurestudio.client;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
//? if >=26.3 {
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.system.MemoryUtil;
//?} else {
/*import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.platform.win32.COM.COMUtils;
import com.sun.jna.platform.win32.COM.Unknown;
import com.sun.jna.platform.win32.Guid;
import com.sun.jna.platform.win32.Ole32;
import com.sun.jna.platform.win32.WTypes;
import com.sun.jna.platform.win32.WinNT.HRESULT;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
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
    long owner = Platform.isWindows() ? GLFWNativeWin32.glfwGetWin32Window(Minecraft.getInstance().getWindow().handle()) : 0;
    Thread thread = new Thread(() -> {
      try {
        String path = Platform.isWindows() ? WindowsDialog.pick(title, owner) : TinyFileDialogs.tinyfd_selectFolderDialog(title, "");
        Minecraft.getInstance().execute(() -> picked.accept(path));
      } catch (Throwable exception) {
        LOGGER.error("The folder picker failed", exception);
        Minecraft.getInstance().execute(failed);
      }
    }, "Structure Studio folder picker");
    thread.setDaemon(true);
    thread.start();
  }

  private static final class WindowsDialog extends Unknown {
    private static final Guid.CLSID FILE_OPEN_DIALOG = new Guid.CLSID("{DC1C5A9C-E88A-4DDE-A5A1-60F82A20AEF7}");
    private static final Guid.IID FILE_OPEN_DIALOG_INTERFACE = new Guid.IID("{D57C7288-D4AD-4768-BE02-9D969532D960}");
    private static final int SHOW = 3;
    private static final int SET_OPTIONS = 9;
    private static final int GET_OPTIONS = 10;
    private static final int SET_TITLE = 17;
    private static final int GET_RESULT = 20;
    private static final int ITEM_GET_DISPLAY_NAME = 5;
    private static final int PICK_FOLDERS = 0x20;
    private static final int FORCE_FILE_SYSTEM = 0x40;
    private static final int FILE_SYSTEM_PATH = 0x80058000;
    private static final int CANCELLED = 0x800704C7;

    private WindowsDialog(Pointer pointer) {
      super(pointer);
    }

    private int call(int method, Object... arguments) {
      Object[] all = new Object[arguments.length + 1];
      all[0] = getPointer();
      System.arraycopy(arguments, 0, all, 1, arguments.length);
      return _invokeNativeInt(method, all);
    }

    private void require(int method, Object... arguments) {
      COMUtils.checkRC(new HRESULT(call(method, arguments)));
    }

    private static String pick(String title, long owner) {
      COMUtils.checkRC(Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_APARTMENTTHREADED));
      try {
        PointerByReference created = new PointerByReference();
        COMUtils.checkRC(Ole32.INSTANCE.CoCreateInstance(FILE_OPEN_DIALOG, null, WTypes.CLSCTX_INPROC_SERVER, FILE_OPEN_DIALOG_INTERFACE, created));
        WindowsDialog dialog = new WindowsDialog(created.getValue());
        try {
          return dialog.show(title, owner);
        } finally {
          dialog.Release();
        }
      } finally {
        Ole32.INSTANCE.CoUninitialize();
      }
    }

    private String show(String title, long owner) {
      IntByReference options = new IntByReference();
      require(GET_OPTIONS, options);
      require(SET_OPTIONS, options.getValue() | PICK_FOLDERS | FORCE_FILE_SYSTEM);
      require(SET_TITLE, new WString(title));
      int shown = call(SHOW, new Pointer(owner));
      if (shown == CANCELLED) return null;
      COMUtils.checkRC(new HRESULT(shown));
      PointerByReference result = new PointerByReference();
      require(GET_RESULT, result);
      WindowsDialog item = new WindowsDialog(result.getValue());
      try {
        PointerByReference path = new PointerByReference();
        item.require(ITEM_GET_DISPLAY_NAME, FILE_SYSTEM_PATH, path);
        try {
          return path.getValue().getWideString(0);
        } finally {
          Ole32.INSTANCE.CoTaskMemFree(path.getValue());
        }
      } finally {
        item.Release();
      }
    }
  }
  *///?}
}
