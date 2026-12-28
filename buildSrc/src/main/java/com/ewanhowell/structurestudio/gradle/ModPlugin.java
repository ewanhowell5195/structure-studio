package com.ewanhowell.structurestudio.gradle;

import dev.kikugie.stonecutter.build.StonecutterBuildExtension;
import dev.kikugie.stonecutter.data.property.StructuredPropertiesExtension;
import java.util.List;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.BasePluginExtension;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskContainer;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.language.jvm.tasks.ProcessResources;

public class ModPlugin implements Plugin<Project> {
  @Override
  public void apply(Project project) {
    project.getPluginManager().apply(JavaPlugin.class);
    StonecutterBuildExtension sc = project.getExtensions().getByType(StonecutterBuildExtension.class);
    StructuredPropertiesExtension props = sc.getProperties();
    String minecraft = sc.getCurrent().getVersion();
    String loader = sc.getCurrent().getProject().substring(minecraft.length() + 1);
    int java = Versions.compare(minecraft, "26") >= 0 ? 25 : 21;
    TaskContainer tasks = project.getTasks();

    ModExtension mod = project.getExtensions().create("mod", ModExtension.class);
    MapProperty<String, String> resourceProperties = mod.getResourceProperties();
    resourceProperties.put("version", props.get("mod.version"));
    resourceProperties.put("minecraft", props.get("mod.minecraft"));
    resourceProperties.put("java", String.valueOf(java));

    project.setVersion(props.get("mod.version"));
    project.getExtensions().getByType(BasePluginExtension.class).getArchivesName().set(project.getRootProject().getName() + "-" + loader + "-" + minecraft);

    SourceSet main = project.getExtensions().getByType(SourceSetContainer.class).getByName(SourceSet.MAIN_SOURCE_SET_NAME);
    main.getJava().srcDir("src/" + loader + "/java");
    main.getResources().srcDir("src/" + loader + "/resources");

    project.getExtensions().getByType(JavaPluginExtension.class).getToolchain().getLanguageVersion().set(JavaLanguageVersion.of(java));
    tasks.withType(JavaCompile.class).configureEach(task -> {
      task.getOptions().setEncoding("UTF-8");
      task.getOptions().getRelease().set(java);
    });
    tasks.named("processResources", ProcessResources.class).configure(task -> {
      task.getInputs().property("resourceProperties", resourceProperties);
      task.filesMatching(List.of("fabric.mod.json", "META-INF/neoforge.mods.toml", "*.mixins.json"), details -> details.expand(resourceProperties.get()));
    });
  }
}
