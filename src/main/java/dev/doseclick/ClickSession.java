package dev.doseclick;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.doseclick.mixin.HandledScreenAccessor;
import dev.doseclick.mixin.MouseAccessor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.sdl.SDLMouse;

public final class ClickSession {
    private static final long CANCEL_TIMEOUT_MS = 2000L;
    private static final double AIM_SPREAD = 4.0;
    private static final Random RANDOM = new Random();
    private static final Set<Integer> visited = new HashSet<Integer>();
    private static final List<Click> clicks = new ArrayList<Click>();
    private static Phase phase = Phase.IDLE;
    private static AbstractContainerScreen<?> screen;
    private static ItemStack template;
    private static Container inventory;
    private static int lastSlotIndex;
    private static long phaseEnd;
    private static long moveStart;
    private static long moveDuration;
    private static long cancelledAt;
    private static Slot target;
    private static double fromX;
    private static double fromY;
    private static double toX;
    private static double toY;
    private static boolean locked;
    private static boolean arrived;

    private ClickSession() {
    }

    public static boolean locked() {
        return locked;
    }

    public static boolean finished() {
        return phase == Phase.DONE;
    }

    public static boolean idle() {
        return phase == Phase.IDLE;
    }

    public static List<Click> clicks() {
        return List.copyOf(clicks);
    }

    public static void onUserClick(AbstractContainerScreen<?> current, Slot slot, int button, ContainerInput action) {
        if (phase != Phase.IDLE || button != 0 || action != ContainerInput.PICKUP || slot == null) {
            return;
        }
        if (!DoseClickClient.holdKeyDown() || !slot.hasItem()) {
            return;
        }
        AbstractContainerMenu handler = current.getMenu();
        if (!handler.getCarried().isEmpty()) {
            return;
        }
        screen = current;
        template = slot.getItem().copy();
        inventory = slot.container;
        visited.clear();
        clicks.clear();
        visited.add(slot.index);
        lastSlotIndex = handler.slots.indexOf((Object)slot);
        clicks.add(new Click(slot.index, 0L, Util.getMillis()));
        ClickSession.startWaitingForCancel();
    }

    private static void startWaitingForCancel() {
        phase = Phase.AWAIT_CANCEL;
        phaseEnd = Util.getMillis() + 2000L;
    }

    public static void tick(Minecraft client) {
        if (phase != Phase.IDLE && client.gui.screen() != screen) {
            ClickSession.end();
        }
    }

    public static void frame(AbstractContainerScreen<?> current) {
        if (phase == Phase.IDLE || current != screen) {
            return;
        }
        long now = Util.getMillis();
        boolean held = DoseClickClient.holdKeyDown();
        if (!(phase != Phase.PRESSED || held && now < phaseEnd)) {
            ClickSession.release(now);
        }
        if (!held) {
            ClickSession.end();
            return;
        }
        AbstractContainerMenu handler = current.getMenu();
        switch (phase) {
            case AWAIT_CANCEL: {
                if (handler.getCarried().isEmpty()) {
                    cancelledAt = now;
                    phase = Phase.WAIT_RECLICK;
                    phaseEnd = now + ClickSession.reclickDelay();
                    break;
                }
                if (now < phaseEnd) break;
                ClickSession.finish();
                break;
            }
            case WAIT_RECLICK: {
                if (!handler.getCarried().isEmpty()) {
                    ClickSession.finish();
                    break;
                }
                if (now < phaseEnd || DoseClickClient.mouseDown(InputConstants.MOUSE_BUTTON_LEFT)) break;
                ClickSession.beginMove(handler, now);
                break;
            }
            case MOVING: {
                ClickSession.move(handler, now);
                break;
            }
            case PRESSED: {
                ClickSession.place(toX, toY);
                break;
            }
            default: {
                break;
            }
        }
    }

    private static void beginMove(AbstractContainerMenu handler, long now) {
        target = ClickSession.nextSlot(handler);
        if (target == null) {
            ClickSession.finish();
            return;
        }
        Minecraft client = Minecraft.getInstance();
        Window window = client.getWindow();
        HandledScreenAccessor bounds = (HandledScreenAccessor)screen;
        toX = (double)(bounds.doseclick$getX() + ClickSession.target.x + 8) + ClickSession.spread();
        toY = (double)(bounds.doseclick$getY() + ClickSession.target.y + 8) + ClickSession.spread();
        fromX = ((MouseAccessor)client.mouseHandler).doseclick$getX() * (double)window.getGuiScaledWidth() / (double)window.getScreenWidth();
        fromY = ((MouseAccessor)client.mouseHandler).doseclick$getY() * (double)window.getGuiScaledHeight() / (double)window.getScreenHeight();
        moveStart = now;
        moveDuration = ClickSession.vary(ClickConfig.INSTANCE.moveMs);
        arrived = false;
        locked = true;
        phase = Phase.MOVING;
    }

    private static void move(AbstractContainerMenu handler, long now) {
        double t = moveDuration <= 0L ? 1.0 : Math.clamp((double)((double)(now - moveStart) / (double)moveDuration), (double)0.0, (double)1.0);
        double eased = 1.0 - Math.pow(1.0 - t, 3.0);
        ClickSession.place(Mth.lerp((double)eased, (double)fromX, (double)toX), Mth.lerp((double)eased, (double)fromY, (double)toY));
        if (t < 1.0) {
            return;
        }
        if (!arrived) {
            arrived = true;
            return;
        }
        if (!ClickSession.matches(target) || !handler.getCarried().isEmpty()) {
            visited.add(ClickSession.target.index);
            locked = false;
            phase = Phase.WAIT_RECLICK;
            phaseEnd = now;
            return;
        }
        visited.add(ClickSession.target.index);
        lastSlotIndex = handler.slots.indexOf((Object)target);
        clicks.add(new Click(ClickSession.target.index, cancelledAt, now));
        screen.mouseClicked(leftClick(), false);
        phase = Phase.PRESSED;
        phaseEnd = now + ClickSession.vary(ClickConfig.INSTANCE.pressMs);
    }

    private static MouseButtonEvent leftClick() {
        return new MouseButtonEvent(toX, toY, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
    }

    private static void release(long now) {
        ClickSession.place(toX, toY);
        screen.mouseReleased(leftClick());
        locked = false;
        ClickSession.startWaitingForCancel();
    }

    private static Slot nextSlot(AbstractContainerMenu handler) {
        int size = handler.slots.size();
        for (int i = 1; i <= size; ++i) {
            Slot slot = (Slot)handler.slots.get((lastSlotIndex + i) % size);
            if (slot.container != inventory || visited.contains(slot.index) || !ClickSession.matches(slot)) continue;
            return slot;
        }
        return null;
    }

    private static boolean matches(Slot slot) {
        return slot.isActive() && slot.hasItem() && ItemStack.isSameItemSameComponents((ItemStack)slot.getItem(), (ItemStack)template);
    }

    private static void place(double scaledX, double scaledY) {
        Minecraft client = Minecraft.getInstance();
        Window window = client.getWindow();
        double px = scaledX * (double)window.getScreenWidth() / (double)window.getGuiScaledWidth();
        double py = scaledY * (double)window.getScreenHeight() / (double)window.getGuiScaledHeight();
        SDLMouse.SDL_WarpMouseInWindow(window.handle(), (float)px, (float)py);
        MouseAccessor mouse = (MouseAccessor)client.mouseHandler;
        mouse.doseclick$setX(px);
        mouse.doseclick$setY(py);
    }

    private static long reclickDelay() {
        ClickConfig cfg = ClickConfig.INSTANCE;
        long jitter = cfg.jitterMs <= 0 ? 0L : RANDOM.nextLong(-cfg.jitterMs, cfg.jitterMs + 1);
        return Math.max(0L, (long)cfg.reclickMs + jitter);
    }

    private static long vary(int base) {
        return Math.round((double)base * (0.8 + RANDOM.nextDouble() * 0.4));
    }

    private static double spread() {
        return (RANDOM.nextDouble() * 2.0 - 1.0) * 4.0;
    }

    private static void finish() {
        locked = false;
        phase = Phase.DONE;
    }

    private static void end() {
        locked = false;
        phase = Phase.IDLE;
        screen = null;
        target = null;
        inventory = null;
        template = ItemStack.EMPTY;
    }

    static {
        template = ItemStack.EMPTY;
    }

    private static enum Phase {
        IDLE,
        AWAIT_CANCEL,
        WAIT_RECLICK,
        MOVING,
        PRESSED,
        DONE;

    }

    public record Click(int slotId, long cancelledAt, long clickedAt) {
    }
}

