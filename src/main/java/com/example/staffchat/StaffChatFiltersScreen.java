package com.example.staffchat;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Editor for {@link StaffChatConfig#extraFilters}: one text field per substring (spaces and
 * symbols are kept verbatim), a remove button per row, an "Add filter" button, and a
 * case-sensitivity toggle. Any chat message containing one of these substrings is routed into
 * the staff box just like a real staff message. Scroll with the mouse wheel if the list is long.
 */
public class StaffChatFiltersScreen extends Screen {

    private static final int ROW_H = 22;
    private static final int TOP = 44;
    private static final int BOTTOM_RESERVED = 34;

    private final Screen parent;
    private final StaffChatConfig cfg = StaffChatConfig.get();

    private int scroll = 0;

    public StaffChatFiltersScreen(Screen parent) {
        super(Component.literal("Extra Filters"));
        this.parent = parent;
    }

    private int visibleRows() {
        return Math.max(1, (this.height - TOP - BOTTOM_RESERVED) / ROW_H);
    }

    private int maxScroll() {
        return Math.max(0, cfg.extraFilters.size() - visibleRows());
    }

    @Override
    protected void init() {
        List<String> filters = cfg.extraFilters;
        this.scroll = Math.max(0, Math.min(this.scroll, maxScroll()));

        int fieldW = Math.min(300, this.width - 80);
        int x = (this.width - fieldW - 24) / 2;
        int y = TOP;

        int end = Math.min(filters.size(), this.scroll + visibleRows());
        for (int i = this.scroll; i < end; i++) {
            final int index = i;
            EditBox box = new EditBox(this.font, x, y, fieldW, 18, Component.literal("Filter " + (i + 1)));
            box.setMaxLength(256);
            box.setValue(filters.get(i));
            box.setResponder(s -> {
                if (index < cfg.extraFilters.size()) {
                    cfg.extraFilters.set(index, s);
                }
            });
            addRenderableWidget(box);

            addRenderableWidget(Button.builder(Component.literal("✕"), b -> {
                cfg.extraFilters.remove(index);
                rebuildWidgets();
            }).bounds(x + fieldW + 4, y, 20, 18).build());
            y += ROW_H;
        }

        int by = this.height - 28;
        int bw = 100;
        int bx = this.width / 2 - (bw * 3 + 8) / 2;
        addRenderableWidget(Button.builder(Component.literal("Add filter"), b -> {
            cfg.extraFilters.add("");
            this.scroll = maxScroll(); // jump to the new row
            rebuildWidgets();
            // Focus the freshly added (last) field so the user can type immediately.
            children().stream()
                    .filter(c -> c instanceof EditBox)
                    .reduce((a, c) -> c)
                    .ifPresent(c -> setFocused(c));
        }).bounds(bx, by, bw, 20).build());
        addRenderableWidget(Button.builder(caseLabel(), b -> {
            cfg.filtersCaseSensitive = !cfg.filtersCaseSensitive;
            b.setMessage(caseLabel());
        }).bounds(bx + bw + 4, by, bw, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(bx + (bw + 4) * 2, by, bw, 20).build());
    }

    private MutableComponent caseLabel() {
        return Component.literal("Match case: " + (cfg.filtersCaseSensitive ? "ON" : "OFF"));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int next = Math.max(0, Math.min(maxScroll(), this.scroll - (int) Math.signum(scrollY)));
        if (next != this.scroll) {
            this.scroll = next;
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, Component.literal("Extra Filters")
                .withStyle(s -> s.withColor(0x4DD1CC).withBold(true)), this.width / 2, 10, 0xFFFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.literal("Messages containing any of these texts also go to the staff box"),
                this.width / 2, 24, 0xFFAAAAAA);
        if (cfg.extraFilters.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.literal("No filters yet — click \"Add filter\""),
                    this.width / 2, TOP + 6, 0xFF777777);
        } else if (maxScroll() > 0) {
            graphics.drawCenteredString(this.font,
                    Component.literal((this.scroll + 1) + "-" + Math.min(cfg.extraFilters.size(),
                            this.scroll + visibleRows()) + " of " + cfg.extraFilters.size() + " (scroll)"),
                    this.width / 2, 34, 0xFF777777);
        }
    }

    @Override
    public void onClose() {
        cfg.sanitize(); // drops empty rows
        cfg.save();
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
