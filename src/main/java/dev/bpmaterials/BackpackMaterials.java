package dev.bpmaterials;

import fi.dy.masa.litematica.gui.GuiMaterialList;
import fi.dy.masa.litematica.materials.MaterialListUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-only: the Forgematica material list also counts items inside carried Sophisticated Backpacks.
 * Registers no network channels, so servers neither need nor see it (it only sends Sophisticated
 * Backpacks' own contents request, which the backpack tooltip already sends).
 */
@Mod(value = BackpackMaterials.MODID, dist = Dist.CLIENT)
public final class BackpackMaterials {
    public static final String MODID = "bpmaterials";

    private static int refreshCooldownTicks;

    public BackpackMaterials(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
        NeoForge.EVENT_BUS.addListener(BackpackMaterials::onClientTick);
        NeoForge.EVENT_BUS.addListener(BackpackMaterials::onScreenClosing);
        NeoForge.EVENT_BUS.addListener(BackpackMaterials::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(BackpackMaterials::onScreenRenderPost);
    }

    /** After new backpack data arrives, recount an open material list screen (at most every 10 ticks). */
    private static void onClientTick(ClientTickEvent.Post event) {
        if (refreshCooldownTicks > 0) {
            refreshCooldownTicks--;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.screen instanceof GuiMaterialList gui)) {
            return;
        }
        if (BackpackScanner.takeRefreshWanted()) {
            MaterialListUtils.updateAvailableCounts(gui.getMaterialList().getMaterialsAll(), mc.player);
            refreshCooldownTicks = 10;
        }
    }

    /** Closing a backpack screen means its contents (or another carried backpack's) may have changed. */
    private static void onScreenClosing(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof BackpackScreen) {
            BackpackScanner.markAllDirty();
        }
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BackpackScanner.clearAll();
    }

    private static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof GuiMaterialList) || !Config.ENABLED.get()) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        List<String> lines = statusLines(BackpackScanner.last());
        int y = 4;
        for (String line : lines) {
            int x = event.getScreen().width - font.width(line) - 6;
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            g.drawString(font, line, x, y, 0xFFFFFFFF, true);
            g.pose().popPose();
            y += font.lineHeight + 1;
        }
    }

    static List<String> statusLines(BackpackScanner.Snapshot s) {
        List<String> lines = new ArrayList<>();
        if (s.backpacks() == 0) {
            lines.add("§7Backpacks: none carried");
            return lines;
        }
        StringBuilder sb = new StringBuilder("§7Backpacks: §a").append(s.counted()).append(" counted");
        if (s.unknown() > 0) {
            sb.append("§7, §6").append(s.unknown()).append(" contents not known yet (asked server)");
        }
        if (s.linked() > 0) {
            sb.append("§7, §c").append(s.linked()).append(" linked (not counted)");
        }
        lines.add(sb.toString());
        if (s.outdated() > 0) {
            lines.add("§6" + s.outdated() + " backpack count(s) may be out of date (refreshing)");
        }
        if (s.withNested() > 0) {
            lines.add("§e" + s.withNested() + " backpack(s) hold other backpacks: nested contents aren't counted");
        }
        return lines;
    }
}
