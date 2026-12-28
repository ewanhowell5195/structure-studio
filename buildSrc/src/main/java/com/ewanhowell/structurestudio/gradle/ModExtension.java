package com.ewanhowell.structurestudio.gradle;

import org.gradle.api.provider.MapProperty;

public abstract class ModExtension {
  public abstract MapProperty<String, String> getResourceProperties();
}
