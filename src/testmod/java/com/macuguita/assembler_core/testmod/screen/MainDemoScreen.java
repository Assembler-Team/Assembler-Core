package com.macuguita.assembler_core.testmod.screen;

import java.util.Optional;

import com.macuguita.assembler_core.client.api.config.ConfigScreens;
import com.macuguita.assembler_core.client.api.ImGuiScreen;
import com.macuguita.assembler_core.client.api.render.ImGuiComponents;
import com.macuguita.assembler_core.client.api.render.ImGuiItems;
import com.macuguita.assembler_core.client.api.render.ImGuiParticles;
import com.macuguita.assembler_core.client.api.render.ImGuiTexture;
import com.macuguita.assembler_core.client.api.render.ImGuiTextures;
import com.macuguita.assembler_core.testmod.DemoConfig;
import com.macuguita.assembler_core.testmod.DemoHud;
import com.macuguita.assembler_core.testmod.DemoItems;
import com.macuguita.assembler_core.testmod.ScreenDebugWindow;
import com.macuguita.assembler_core.testmod.Screens;
import com.macuguita.imgui.ImGui;
import com.macuguita.imgui.flag.ImGuiCond;
import com.macuguita.imgui.flag.ImGuiWindowFlags;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

public final class MainDemoScreen extends ImGuiScreen {
    private static final float WINDOW_OFFSET = 40.0F;
    private static final float PREVIEW = 48.0F;
    private static final ResourceLocation DIAMOND = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/diamond.png");
    private static final ResourceLocation STEVE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/player/wide/steve.png");

    private int clicks;
    private String clickText = "Clicks: 0";
    private ResourceLocation particle = ResourceLocation.fromNamespaceAndPath("minecraft", "flame");
    private @Nullable ItemStack item;

    public MainDemoScreen() {
        super(Component.translatable("screen.assembler_core_testmod.demo"));
    }

    @Override
    public void renderImGui() {
        ImGui.setNextWindowPos(WINDOW_OFFSET, WINDOW_OFFSET, ImGuiCond.FirstUseEver);

        if (ImGui.begin("Assembler Core", ImGuiWindowFlags.AlwaysAutoResize)) {
            ImGui.text("Dear ImGui is running inside Minecraft.");

            if (ImGui.button("Click me")) {
                clicks++;
                clickText = "Clicks: " + clicks;
            }

            ImGui.sameLine();
            ImGui.text(clickText);

            if (ImGui.checkbox("Show demo HUD", DemoHud.isShown())) DemoHud.toggle();

            if (ImGui.checkbox("Debug window over other screens", ScreenDebugWindow.isShown())) {
                ScreenDebugWindow.toggle();
            }

            ImGui.separator();
            textures();
            ImGui.separator();
            particle();
            ImGui.separator();
            item();
            ImGui.separator();

            if (ImGui.button("Dialog with entities and Minecraft text...")) {
                Screens.open(new DialogDemoScreen(this));
            }

            if (ImGui.button("Text editor...")) {
                Screens.open(new TextEditorDemoScreen(this));
            }

            if (ImGui.button("Fonts...")) Screens.open(new FontDemoScreen(this));
            if (ImGui.button("Text effects...")) Screens.open(new EffectDemoScreen(this));

            ImGui.sameLine();

            if (ImGui.button("Config...")) {
                ConfigScreens.create(this, DemoConfig.MOD_ID).ifPresent(Screens::open);
            }

            ImGui.sameLine();

            if (ImGui.button("The Assembler look...")) Screens.open(new LookDemoScreen(this));

            ImGui.sameLine();

            if (ImGui.button("Tools...")) Screens.open(new ToolsDemoScreen(this));

            ImGui.sameLine();

            if (ImGui.button("Animations...")) Screens.open(new AnimationDemoScreen(this));

            ImGui.sameLine();

            if (ImGui.button("Close")) onClose();
        }

        ImGui.end();
    }

    private void textures() {
        ImGui.text("A texture, and a part of one");
        ImGuiTextures.of(DIAMOND).image(PREVIEW, PREVIEW);
        ImGui.sameLine();
        // The face on a 64 by 64 player skin
        ImGuiTextures.region(STEVE, 8.0F / 64.0F, 8.0F / 64.0F, 16.0F / 64.0F, 16.0F / 64.0F).image(PREVIEW, PREVIEW);
    }

    private void particle() {
        ImGui.text("Particle: " + particle);
        Optional<ImGuiTexture> preview = ImGuiParticles.texture(particle);

        if (preview.isPresent()) {
            preview.get().image(PREVIEW, PREVIEW);
        } else {
            ImGui.dummy(PREVIEW, PREVIEW);
        }

        ImGui.sameLine();

        if (ImGui.button("Pick a particle...")) {
            Screens.open(new ParticlePickerScreen(this, picked -> particle = picked));
        }
    }

    private void item() {
        if (!DemoItems.areComponentsBound()) {
            ImGui.textDisabled("Join a world to preview items.");
            return;
        }

        if (item == null) item = DemoItems.stack(Items.DIAMOND_SWORD);

        ImGuiComponents.text(item.getHoverName());
        ImGuiItems.image(item, PREVIEW);

        if (ImGui.isItemHovered()) ImGuiItems.tooltip(item);

        ImGui.sameLine();

        if (ImGui.button("Pick an item...")) {
            Screens.open(new ItemPickerScreen(this, picked -> item = picked));
        }
    }
}
