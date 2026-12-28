package com.ewanhowell.structurestudio.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;

import java.math.BigDecimal;
import java.math.BigInteger;

public final class NumberFields {
  private static boolean decimal(SaveKeys.Kind kind) {
    return kind == SaveKeys.Kind.FLOAT || kind == SaveKeys.Kind.DOUBLE;
  }

  private static long min(SaveKeys.Kind kind) {
    return switch (kind) {
      case BYTE -> Byte.MIN_VALUE;
      case SHORT -> Short.MIN_VALUE;
      case INT -> Integer.MIN_VALUE;
      default -> Long.MIN_VALUE;
    };
  }

  private static long max(SaveKeys.Kind kind) {
    return switch (kind) {
      case BYTE -> Byte.MAX_VALUE;
      case SHORT -> Short.MAX_VALUE;
      case INT -> Integer.MAX_VALUE;
      default -> Long.MAX_VALUE;
    };
  }

  public static boolean allowed(SaveKeys.Kind kind, String text) {
    if (decimal(kind)) return text.matches("-?\\d*(\\.\\d*)?([eE]-?\\d*)?");
    if (!text.matches("-?\\d*")) return false;
    if (text.isEmpty() || text.equals("-")) return true;
    BigInteger value = new BigInteger(text);
    return value.compareTo(BigInteger.valueOf(min(kind))) >= 0 && value.compareTo(BigInteger.valueOf(max(kind))) <= 0;
  }

  public static boolean complete(SaveKeys.Kind kind, String text) {
    if (decimal(kind)) {
      try {
        double value = Double.parseDouble(text);
        return Double.isFinite(value) && (kind == SaveKeys.Kind.DOUBLE || Float.isFinite((float) value));
      } catch (NumberFormatException exception) {
        return false;
      }
    }
    return text.matches("-?\\d+");
  }

  public static void put(CompoundTag tag, String key, SaveKeys.Kind kind, String text) {
    switch (kind) {
      case BYTE -> tag.putByte(key, Byte.parseByte(text));
      case SHORT -> tag.putShort(key, Short.parseShort(text));
      case INT -> tag.putInt(key, Integer.parseInt(text));
      case LONG -> tag.putLong(key, Long.parseLong(text));
      case FLOAT -> tag.putFloat(key, Float.parseFloat(text));
      case DOUBLE -> tag.putDouble(key, Double.parseDouble(text));
      default -> throw new IllegalArgumentException("not a number kind: " + kind);
    }
  }

  public static String format(Tag tag, SaveKeys.Kind kind) {
    if (!(tag instanceof NumericTag number)) return "";
    if (kind == SaveKeys.Kind.FLOAT) return new BigDecimal(Float.toString(number.floatValue())).stripTrailingZeros().toPlainString();
    if (kind == SaveKeys.Kind.DOUBLE) return new BigDecimal(Double.toString(number.doubleValue())).stripTrailingZeros().toPlainString();
    return Long.toString(number.longValue());
  }
}
