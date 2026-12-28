package com.ewanhowell.structurestudio.client;

//? if <26.4 {
/*import com.ewanhowell.structurestudio.Platform;
*///?}
import com.ewanhowell.structurestudio.StructureStudio;
//? if >=26.4 {
import com.ewanhowell.structurestudio.editor.EntityEditorMenu;
//?}
//? if >=1.21.9 {
import net.minecraft.client.Minecraft;
//?}
//? if >=26.4 {
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
//?} else {
/*import net.minecraft.world.level.block.entity.BlockEntityTypes;
*///?}
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?}
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
//? if >=26.4 {
import net.neoforged.neoforge.registries.RegisterEvent;
//?}
//? if >=26.1 || <1.21.6 {
import org.joml.Matrix4f;
//?}
//? if <1.21.6 {
/*import org.joml.Quaternionf;
*///?}

public class StructureStudioNeoForgeClient {
  //? if >=1.21.6 {
  @EventBusSubscriber(modid = StructureStudio.ID, value = Dist.CLIENT)
  //?} else {
  /*@EventBusSubscriber(modid = StructureStudio.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
  *///?}
  public static class ModEvents {
    //? if >=26.4 {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
      event.register(ClientRegistries.MENU_SCREEN, StructureStudio.id("entity_editor"), () -> (MenuScreens.ScreenConstructor<EntityEditorMenu, EntityEditorScreen>) EntityEditorScreen::new);
    }
    //?} else {
    /*@SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
      event.registerBlockEntityRenderer(BlockEntityTypes.STRUCTURE_BLOCK, StructureStudioClient.LabelledStructureBlockRenderer::new);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
      event.register(Platform.entityEditor(), EntityEditorScreen::new);
    }
    *///?}
  }

  @EventBusSubscriber(modid = StructureStudio.ID, value = Dist.CLIENT)
  public static class GameEvents {
    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
      StructureStudioClient.loggingOut();
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
      StructureStudioClient.tick();
    }

    @SubscribeEvent
    public static void input(InputEvent.InteractionKeyMappingTriggered event) {
      if (!StructureStudioClient.click(event.isAttack(), event.isUseItem())) return;
      event.setCanceled(true);
      event.setSwingHand(false);
    }

    //? if >=1.21.9 {
    @SubscribeEvent
    public static void afterEntities(RenderLevelStageEvent.AfterOpaqueFeatures event) {
      StructureStudioClient.afterBlockEntities();
    }

    @SubscribeEvent
    public static void afterLevel(RenderLevelStageEvent.AfterLevel event) {
      StructureStudioClient.afterLevel(Minecraft.getInstance().gameRenderer.mainCamera(), new Matrix4f(event.getModelViewMatrix()));
    }
    //?} else if >=1.21.6 {
    /*@SubscribeEvent
    public static void afterBlockEntities(RenderLevelStageEvent.AfterBlockEntities event) {
      StructureStudioClient.afterBlockEntities();
    }

    @SubscribeEvent
    public static void afterLevel(RenderLevelStageEvent.AfterLevel event) {
      StructureStudioClient.afterLevel(event.getCamera(), new Matrix4f(event.getModelViewMatrix()));
    }
    *///?} else {
    /*@SubscribeEvent
    public static void renderStage(RenderLevelStageEvent event) {
      if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) StructureStudioClient.afterBlockEntities();
      if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) StructureStudioClient.afterLevel(event.getCamera(), new Matrix4f().rotation(event.getCamera().rotation().conjugate(new Quaternionf())));
    }
    *///?}

    @SubscribeEvent
    public static void screenRenderPre(ScreenEvent.Render.Pre event) {
      LootTabs.beginRender(event.getScreen());
    }

    @SubscribeEvent
    public static void screenRenderPost(ScreenEvent.Render.Post event) {
      LootTabs.endRender(event.getScreen());
    }

    @SubscribeEvent
    public static void movementInput(MovementInputUpdateEvent event) {
      EntityHandles.blockFlight(event.getInput());
    }
  }
}
