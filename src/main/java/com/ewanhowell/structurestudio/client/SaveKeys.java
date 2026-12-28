package com.ewanhowell.structurestudio.client;

import com.mojang.logging.LogUtils;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
*///?}
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class SaveKeys {
  public enum Kind { BOOLEAN, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, STRING, OTHER }

  public record Key(Kind kind, Class<?> owner, boolean saved) {}

  private static final Logger LOGGER = LogUtils.getLogger();
  //? if >=1.21.6 {
  private static final String OUTPUT = Type.getInternalName(ValueOutput.class);
  //?} else {
  /*private static final String COMPOUND_TAG = Type.getInternalName(CompoundTag.class);
  private static final Type TAG = Type.getType(Tag.class);
  *///?}
  private static final Type STRING = Type.getType(String.class);
  private static final Map<Type, Kind> PUTS = Map.of(Type.BOOLEAN_TYPE, Kind.BOOLEAN, Type.BYTE_TYPE, Kind.BYTE, Type.SHORT_TYPE, Kind.SHORT, Type.INT_TYPE, Kind.INT, Type.LONG_TYPE, Kind.LONG, Type.FLOAT_TYPE, Kind.FLOAT, Type.DOUBLE_TYPE, Kind.DOUBLE, STRING, Kind.STRING);
  private static final Set<String> SAVE_METHODS = ClientPlatform.entitySaveMethods();
  private static final Map<Class<?>, Map<String, Key>> CACHE = new ConcurrentHashMap<>();

  public static Map<String, Key> of(Class<?> type) {
    return CACHE.computeIfAbsent(type, SaveKeys::scan);
  }

  private static Map<String, Key> scan(Class<?> type) {
    Map<String, Key> keys = new LinkedHashMap<>();
    Set<String> conflicts = new HashSet<>();
    for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) scanClass(current, keys, conflicts);
    conflicts.forEach(keys::remove);
    return keys;
  }

  private static void scanClass(Class<?> type, Map<String, Key> keys, Set<String> conflicts) {
    String resource = type.getName().replace('.', '/') + ".class";
    ClassLoader loader = type.getClassLoader();
    try (InputStream in = loader == null ? ClassLoader.getSystemResourceAsStream(resource) : loader.getResourceAsStream(resource)) {
      if (in == null) return;
      ClassNode node = new ClassNode();
      new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
      Map<String, Kind> found = new LinkedHashMap<>();
      Set<String> saved = new HashSet<>();
      for (MethodNode method : node.methods) scanMethod(node.name, method, found, saved, conflicts);
      found.forEach((key, kind) -> {
        Key existing = keys.get(key);
        if (existing == null) keys.put(key, new Key(kind, type, saved.contains(key)));
        else if (existing.kind() != kind) conflicts.add(key);
        else if (!existing.saved() && saved.contains(key)) keys.put(key, new Key(kind, existing.owner(), true));
      });
    } catch (IOException exception) {
      throw new UncheckedIOException("could not read " + resource, exception);
    }
  }

  private static void scanMethod(String owner, MethodNode method, Map<String, Kind> found, Set<String> saved, Set<String> conflicts) {
    boolean puts = false;
    for (AbstractInsnNode insn : method.instructions) if (isPut(insn)) puts = true;
    if (!puts) return;
    Frame<SourceValue>[] frames;
    try {
      frames = new Analyzer<>(new SourceInterpreter()).analyze(owner, method);
    } catch (AnalyzerException exception) {
      LOGGER.warn("Could not analyse {}.{} for entity save keys", owner, method.name, exception);
      return;
    }
    for (int i = 0; i < method.instructions.size(); i++) {
      AbstractInsnNode insn = method.instructions.get(i);
      Frame<SourceValue> frame = frames[i];
      if (!isPut(insn) || frame == null) continue;
      MethodInsnNode call = (MethodInsnNode) insn;
      SourceValue keyValue = frame.getStack(frame.getStackSize() - Type.getArgumentTypes(call.desc).length);
      if (keyValue.insns.size() != 1 || !(keyValue.insns.iterator().next() instanceof LdcInsnNode ldc) || !(ldc.cst instanceof String key)) continue;
      Type[] arguments = Type.getArgumentTypes(call.desc);
      Kind kind = arguments.length == 2 ? PUTS.getOrDefault(arguments[1], Kind.OTHER) : Kind.OTHER;
      if (SAVE_METHODS.contains(method.name)) saved.add(key);
      Kind existing = found.putIfAbsent(key, kind);
      if (existing != null && existing != kind) conflicts.add(key);
    }
  }

  private static boolean isPut(AbstractInsnNode insn) {
    //? if >=1.21.6 {
    if (!(insn instanceof MethodInsnNode call) || !call.owner.equals(OUTPUT)) return false;
    Type[] arguments = Type.getArgumentTypes(call.desc);
    return arguments.length >= 1 && arguments[0].equals(STRING) && (arguments.length >= 2 || !Type.getReturnType(call.desc).equals(Type.VOID_TYPE));
    //?} else {
    /*if (!(insn instanceof MethodInsnNode call) || !call.owner.equals(COMPOUND_TAG)) return false;
    Type[] arguments = Type.getArgumentTypes(call.desc);
    Type result = Type.getReturnType(call.desc);
    return arguments.length == 2 && arguments[0].equals(STRING) && (result.equals(Type.VOID_TYPE) || result.equals(TAG));
    *///?}
  }
}
