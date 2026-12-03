package com.sammy.catskinc.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class SettingsScreen extends Screen {
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int leftW;

    private EditBox searchBox;
    private EditBox ipEditBox;
    private EditBox requestSigningKeyEditBox;
    private String searchQuery = "";
    
    private boolean generalExpanded = true;
    private boolean myopiaExpanded = true;
    private boolean performanceExpanded = true;
    private boolean toastsExpanded = true;

    private static final class SettingItem {
        final String key;
        final String label;
        final String category; // "General" or "Toasts"
        
        SettingItem(String key, String label, String category) {
            this.key = key;
            this.label = label;
            this.category = category;
        }
    }

    private final List<SettingItem> settings = List.of(
        new SettingItem("serverMode", "CatSkinCloud Server", "General"),
        new SettingItem("catskinCloudIp", "Custom Server IP", "General"),
        new SettingItem("connectionMode", "Connection Mode", "General"),
        new SettingItem("requestSigningKey", "Request Signing Key", "General"),
        new SettingItem("myopiaEnabled", "Enabled", "Myopia"),
        new SettingItem("myopiaDistance", "Range", "Myopia"),
        new SettingItem("myopiaMode", "Mode", "Myopia"),
        new SettingItem("textureQuality", "Skin Texture Quality", "Performance"),
        new SettingItem("maxLosslessPlayers", "Lossless Nearby Players", "Performance"),
        new SettingItem("showConnectionToast", "Connection Toast", "Toasts"),
        new SettingItem("showUploadToast", "Upload Toast", "Toasts"),
        new SettingItem("showInfoToast", "Info Toast", "Toasts"),
        new SettingItem("showErrorToast", "Error Toast", "Toasts")
    );

    public SettingsScreen() {
        super(Component.literal("CatSkinC Settings"));
    }

    @Override
    protected void init() {
        float f = 1.0F;
        int n4 = scaled(12, f);
        int n5 = scaled(10, f);
        n4 = Math.min(n4, Math.max(6, this.width / 24));
        n5 = Math.min(n5, Math.max(6, this.width / 36));
        int n6 = scaled(48, f);
        int n8 = n4 + n6 + scaled(4, f);
        int n9 = this.height - n8 - n4;
        if (n9 < scaled(200, f)) {
            n9 = scaled(200, f);
            n8 = Math.max(n4, this.height - n4 - n9);
        }

        int n10 = Math.max(240, this.width - n4 * 2);
        int n11 = Math.max(180, n10 - n5 * 2);
        int n12 = Math.max(84, scaled(96, Math.min(f, 1.0f)));
        int n13 = Math.max(130, scaled(160, Math.min(f, 1.0f)));
        int n14 = clamp(Math.round((float)n11 * 0.3f), n12, 250);
        int n15 = n11 - n14 * 2;
        if (n15 < n13) {
            int n3 = n13 - n15;
            n14 = Math.max(n12, n14 - (n3 + 1) / 2);
            n15 = n11 - n14 * 2;
        }
        if (n15 < 140) {
            n15 = Math.max(140, n11 / 2);
            n14 = Math.max(64, (n11 - n15) / 2);
        }
        int n3 = n14 + n5 + n15 + n5 + n14;

        this.panelX = n4 + Math.max(0, (n10 - n3) / 2);
        this.panelY = n8;
        this.panelW = n3;
        this.panelH = n9;
        this.leftW = n14;

        int searchBoxW = this.panelW - 30;
        this.searchBox = new EditBox(this.font, this.panelX + 15, this.panelY + 26, searchBoxW, 16, Component.literal("Search..."));
        this.searchBox.setMaxLength(32);
        this.searchBox.setValue(this.searchQuery);
        this.searchBox.setResponder(value -> this.searchQuery = value);
        this.addRenderableWidget(this.searchBox);

        this.ipEditBox = new EditBox(this.font, this.panelX + 120, this.panelY + 52, this.panelW - 220, 16, Component.literal("CatSkinCloud IP"));
        this.ipEditBox.setMaxLength(128);
        this.ipEditBox.setValue(ModConfig.get().getCustomServerIp());
        this.ipEditBox.setResponder(value -> {
            ModConfig.get().setCustomServerIp(value);
            ModConfig.save();
        });
        this.addRenderableWidget(this.ipEditBox);

        this.requestSigningKeyEditBox = new EditBox(this.font, this.panelX + 120, this.panelY + 52, this.panelW - 220, 16, Component.literal("Request Signing Key"));
        this.requestSigningKeyEditBox.setMaxLength(256);
        this.requestSigningKeyEditBox.setValue(ModConfig.get().getRequestSigningKey() != null ? ModConfig.get().getRequestSigningKey() : "");
        this.requestSigningKeyEditBox.setResponder(value -> {
            ModConfig.get().setRequestSigningKey(value.isEmpty() ? null : value);
            ModConfig.save();
        });
        this.addRenderableWidget(this.requestSigningKeyEditBox);
    }

    private int reloadButtonX;
    private int reloadButtonY;
    private int reloadButtonW = 40;
    private int reloadButtonH = 16;
    private boolean hasRequestSigningKeySetting = false;

    @Override
    public void render(GuiGraphics drawContext, int mouseX, int mouseY, float delta) {
        // Keep world background visible; no full-screen dark overlay (consistent with SkinUploadScreen)
        this.hasRequestSigningKeySetting = false;
        
        // Draw top tab bar
        this.renderTabs(drawContext, mouseX, mouseY, false);

        // Draw title
        int titleY = 10;
        int subtitleY = 20;
        if (this.panelY < 40) {
            subtitleY = -999;
            titleY = 8;
        }

        float titleScale = 0.8f;
        int maxTitleW = Math.round((float)Math.max(100, (this.width / 2 - 85) - this.panelX - 10) / titleScale);
        String titleStr = this.ellipsis(this.title.getString(), maxTitleW);
        drawContext.pose().pushPose();
        drawContext.pose().scale(titleScale, titleScale, 1.0f);
        int scaledTitleX = Math.round((float)this.panelX / titleScale);
        int scaledTitleY = Math.round((float)titleY / titleScale);
        drawContext.drawString(this.font, Component.literal(titleStr), scaledTitleX, scaledTitleY, -1);
        drawContext.pose().popPose();

        if (subtitleY != -999) {
            float descScale = 0.7f;
            int maxDescW = Math.round((float)Math.max(100, (this.width / 2 - 85) - this.panelX - 10) / descScale);
            String subtitleStr = this.ellipsis("Configure settings", maxDescW);
            drawContext.pose().pushPose();
            drawContext.pose().scale(descScale, descScale, 1.0f);
            int scaledDescX = Math.round((float)this.panelX / descScale);
            int scaledDescY = Math.round((float)subtitleY / descScale);
            drawContext.drawString(this.font, Component.literal(subtitleStr), scaledDescX, scaledDescY, -3552823);
            drawContext.pose().popPose();
        }

        // Draw main panel
        drawContext.fill(this.panelX, this.panelY, this.panelX + this.panelW, this.panelY + this.panelH, -1860494565);
        drawContext.fill(this.panelX + 1, this.panelY + 1, this.panelX + this.panelW - 1, this.panelY + 20, 0x21202020);
        drawContext.drawString(this.font, Component.literal("Client Settings"), this.panelX + 10, this.panelY + 6, -1381654);

        int rightOffset = this.panelX + this.panelW - 15;
        int y = this.panelY + 48;
        boolean hasIpSetting = false;

        // Render categories & items
        String[] categories = categories();
        for (String category : categories) {
            // Check if there are matching settings in this category
            List<SettingItem> categorySettings = new ArrayList<>();
            for (SettingItem item : settings) {
                if (item.category.equals(category) && isSettingVisible(item)) {
                    if (searchQuery.isEmpty() || item.label.toLowerCase(Locale.ROOT).contains(searchQuery.toLowerCase(Locale.ROOT))) {
                        categorySettings.add(item);
                    }
                }
            }

            if (categorySettings.isEmpty()) {
                continue;
            }

            boolean expanded = isCategoryExpanded(category);
            boolean forceExpand = !searchQuery.isEmpty();
            boolean showArrowDown = expanded || forceExpand;

            // Draw Category Header
            drawContext.drawString(this.font, Component.literal((showArrowDown ? "v " : "^ ") + category), this.panelX + 15, y + 4, -1);
            y += 18;

            if (showArrowDown) {
                for (SettingItem item : categorySettings) {
                    if (item.key.equals("serverMode")) {
                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        boolean global = ModConfig.get().getServerMode() == ModConfig.ServerMode.GLOBAL;
                        if (global) {
                            // Show which host Global currently resolves to
                            int hostX = this.panelX + 120;
                            int hostMaxW = (rightOffset - 150) - hostX;
                            if (hostMaxW > 20) {
                                drawContext.drawString(this.font,
                                        Component.literal(ellipsis(GlobalServerResolver.currentHost(), hostMaxW)),
                                        hostX, y + 4, 0xFF9A9A9A);
                            }
                        }
                        drawDropdownButton(drawContext, mouseX, mouseY, rightOffset - 145, y, 100,
                                global ? "Global" : "Custom");

                        // Reload button: re-resolves Global and reconnects
                        this.reloadButtonX = rightOffset - 40;
                        this.reloadButtonY = y;
                        this.reloadButtonW = 40;
                        this.reloadButtonH = 16;
                        drawRowButton(drawContext, mouseX, mouseY, this.reloadButtonX, y, this.reloadButtonW, this.reloadButtonH, "↻");
                    } else if (item.key.equals("catskinCloudIp")) {
                        hasIpSetting = true;
                        this.ipEditBox.setX(this.panelX + 120);
                        this.ipEditBox.setY(y);
                        this.ipEditBox.setWidth(this.panelW - 220);
                        this.ipEditBox.visible = true;

                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 40, y, 40, 16, "Reset");
                    } else if (item.key.equals("connectionMode")) {
                        // Connection Mode dropdown
                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        ModConfig.ConnectionMode mode = ModConfig.get().getConnectionMode();
                        String[] modeLabels = {"Auto", "WebSocket", "SSE (REST+SSE)"};
                        int modeIndex = mode.ordinal();
                        String currentLabel = modeLabels[modeIndex];

                        int dropdownX = rightOffset - 145;
                        int dropdownW = 100;
                        int dropdownH = 16;
                        boolean hover = mouseX >= dropdownX && mouseX < dropdownX + dropdownW && mouseY >= y && mouseY < y + dropdownH;
                        int bg = hover ? 0x55444444 : 0x3D232323;
                        int border = hover ? 1922734746 : 1670023818;
                        drawContext.fill(dropdownX, y, dropdownX + dropdownW, y + 16, bg);
                        drawContext.fill(dropdownX, y, dropdownX + dropdownW, y + 1, border);
                        drawContext.fill(dropdownX, y + 15, dropdownX + dropdownW, y + 16, border);
                        drawContext.fill(dropdownX, y + 1, dropdownX + 1, y + 15, border);
                        drawContext.fill(dropdownX + dropdownW - 1, y + 1, dropdownX + dropdownW, y + 15, border);
                        int textW = this.font.width(currentLabel);
                        drawContext.drawString(this.font, Component.literal(currentLabel), dropdownX + (dropdownW - textW) / 2, y + 4, -1);
                        // Draw dropdown arrow
                        drawContext.drawString(this.font, Component.literal("▼"), dropdownX + dropdownW - 16, y + 4, -1);
                    } else if (item.key.equals("requestSigningKey")) {
                        hasRequestSigningKeySetting = true;
                        this.requestSigningKeyEditBox.setX(this.panelX + 120);
                        this.requestSigningKeyEditBox.setY(y);
                        this.requestSigningKeyEditBox.setWidth(this.panelW - 220);
                        this.requestSigningKeyEditBox.visible = true;
                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 40, y, 40, 16, "Reset");
                    } else if (item.key.equals("myopiaEnabled")) {
                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        drawToggleSwitch(drawContext, mouseX, mouseY, rightOffset - 90, y,
                                ModConfig.get().isMyopiaEnabled());
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 40, y, 40, 16, "Reset");
                    } else if (item.key.equals("myopiaDistance")) {
                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        String range = "< " + ModConfig.get().getMyopiaDistance() + " blocks >";
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 145, y, 100, 16, range);
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 40, y, 40, 16, "Reset");
                    } else if (item.key.equals("myopiaMode")) {
                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        String mode = ModConfig.get().getMyopiaMode() == ModConfig.MyopiaMode.PANICKED
                                ? "Panicked" : "Normal";
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 145, y, 100, 16, mode);
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 40, y, 40, 16, "Reset");
                    } else if (item.key.equals("textureQuality")) {
                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        // Live VRAM / RAM used by compressed skins
                        int statsX = this.panelX + 140;
                        int statsMaxW = (rightOffset - 150) - statsX;
                        if (statsMaxW > 20 && ModConfig.get().getTextureQuality().format() != null) {
                            String stats = "VRAM " + formatMegabytes(CompressedSkinCache.gpuBytes())
                                    + " · RAM " + formatMegabytes(CompressedSkinCache.ramBytes());
                            if (ModConfig.get().getTextureQuality().losslessWhenNear()) {
                                stats += " · " + CompressedSkinCache.losslessPlayers() + " lossless";
                            }
                            drawContext.drawString(this.font, Component.literal(ellipsis(stats, statsMaxW)),
                                    statsX, y + 4, 0xFF9A9A9A);
                        }
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 145, y, 100, 16,
                                textureQualityLabel(ModConfig.get().getTextureQuality()));
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 40, y, 40, 16, "Reset");
                    } else if (item.key.equals("maxLosslessPlayers")) {
                        drawContext.drawString(this.font, Component.literal(item.label), this.panelX + 25, y + 4, -1);
                        String count = "< " + ModConfig.get().getMaxLosslessPlayers() + " players >";
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 145, y, 100, 16, count);
                        drawRowButton(drawContext, mouseX, mouseY, rightOffset - 40, y, 40, 16, "Reset");
                    } else {
                        boolean val = getSettingValue(item.key);
                        drawToggleSettingRow(drawContext, mouseX, mouseY, y, item.label,
                                val ? "ON" : "OFF", this.panelX + 25, rightOffset,
                                () -> toggleSetting(item.key),
                                () -> resetSetting(item.key));
                    }
                    y += 22;
                }
            }
        }

        if (!hasIpSetting) {
            this.ipEditBox.visible = false;
        }

        if (!hasRequestSigningKeySetting) {
            this.requestSigningKeyEditBox.visible = false;
        }

        // Render widgets (searchBox, ipEditBox)
        super.render(drawContext, mouseX, mouseY, delta);
    }

    private void drawToggleSettingRow(GuiGraphics drawContext, int mouseX, int mouseY, int y, String label, String value, int labelX, int rightOffset, 
                                      Runnable onToggle, Runnable onReset) {
        // Label
        drawContext.drawString(this.font, Component.literal(label), labelX, y + 4, -1);

        // Buttons positioning
        int resetX = rightOffset - 40;
        int toggleX = rightOffset - 145;
        int btnH = 16;

        // Toggle button
        drawRowButton(drawContext, mouseX, mouseY, toggleX, y, 100, btnH, value);

        // Reset button
        drawRowButton(drawContext, mouseX, mouseY, resetX, y, 40, btnH, "Reset");
    }

    /** Draws a compact slider-style switch used by the Myopia enable setting. */
    private void drawToggleSwitch(GuiGraphics drawContext, int mouseX, int mouseY, int x, int y, boolean on) {
        int width = 40;
        int height = 16;
        boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        int track = on ? (hovered ? 0xFF48A860 : 0xFF357C47) : (hovered ? 0xFF666666 : 0xFF454545);
        drawContext.fill(x, y + 3, x + width, y + 13, track);
        drawContext.fill(x + 1, y + 2, x + width - 1, y + 14, track);
        drawContext.fill(x + 2, y + 1, x + width - 2, y + 15, track);
        int knobX = on ? x + 25 : x + 3;
        int knob = hovered ? 0xFFFFFFFF : 0xFFE0E0E0;
        drawContext.fill(knobX, y + 3, knobX + 12, y + 13, knob);
        drawContext.fill(knobX + 1, y + 2, knobX + 11, y + 14, knob);
        drawContext.fill(knobX + 2, y + 1, knobX + 10, y + 15, knob);
        drawContext.drawString(this.font, Component.literal(on ? "ON" : "OFF"), x - 22, y + 4, on ? 0xFF80E890 : 0xFFAAAAAA);
    }

    private void drawRowButton(GuiGraphics drawContext, int mouseX, int mouseY, int x, int y, int w, int h, String text) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int bg = hover ? 0x55444444 : 0x3D232323;
        int border = hover ? 1922734746 : 1670023818;
        drawContext.fill(x, y, x + w, y + h, bg);
        // Draw border using manual border drawing
        drawContext.fill(x, y, x + w, y + 1, border);
        drawContext.fill(x, y + h - 1, x + w, y + h, border);
        drawContext.fill(x, y + 1, x + 1, y + h - 1, border);
        drawContext.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
        
        int textW = this.font.width(text);
        drawContext.drawString(this.font, Component.literal(text), x + (w - textW) / 2, y + 4, -1);
    }

    private void renderTabs(GuiGraphics drawContext, int mouseX, int mouseY, boolean wardrobeActive) {
        int centerX = this.width / 2;
        int tabY = 6;
        int tabW = 80;
        int tabH = 18;
        int x1 = centerX - 85;
        int x2 = centerX + 5;

        // Tab 1: My Skins
        boolean hover1 = mouseX >= x1 && mouseX < x1 + tabW && mouseY >= tabY && mouseY < tabY + tabH;
        int bg1 = wardrobeActive ? -1554030753 : (hover1 ? 0x55444444 : 0x3D232323);
        drawContext.fill(x1, tabY, x1 + tabW, tabY + tabH, bg1);
        
        String text1 = "My Skins";
        int textW1 = this.font.width(text1);
        drawContext.drawString(this.font, Component.literal(text1), x1 + (tabW - textW1) / 2, tabY + (tabH - 8) / 2, -1);

        // Tab 2: Settings
        boolean hover2 = mouseX >= x2 && mouseX < x2 + tabW && mouseY >= tabY && mouseY < tabY + tabH;
        int bg2 = !wardrobeActive ? -1554030753 : (hover2 ? 0x55444444 : 0x3D232323);
        drawContext.fill(x2, tabY, x2 + tabW, tabY + tabH, bg2);
        
        String text2 = "Settings";
        int textW2 = this.font.width(text2);
        drawContext.drawString(this.font, Component.literal(text2), x2 + (tabW - textW2) / 2, tabY + (tabH - 8) / 2, -1);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int centerX = this.width / 2;
            int rightOffset = this.panelX + this.panelW - 15;

            // 1. Tab click detection
            if (mouseX >= centerX - 85 && mouseX < centerX - 5 && mouseY >= 6 && mouseY < 24) {
                ModSounds.playClick();
                Minecraft.getInstance().setScreen(new SkinUploadScreen());
                return true;
            }

            // 2. Settings categories click detection
            int y = this.panelY + 48;
            String[] categories = categories();
            for (String category : categories) {
                List<SettingItem> categorySettings = new ArrayList<>();
                for (SettingItem item : settings) {
                    if (item.category.equals(category) && isSettingVisible(item)) {
                        if (searchQuery.isEmpty() || item.label.toLowerCase(Locale.ROOT).contains(searchQuery.toLowerCase(Locale.ROOT))) {
                            categorySettings.add(item);
                        }
                    }
                }

                if (categorySettings.isEmpty()) {
                    continue;
                }

                boolean expanded = isCategoryExpanded(category);
                boolean forceExpand = !searchQuery.isEmpty();
                boolean showArrowDown = expanded || forceExpand;

                // Category header click bounds
                if (mouseX >= this.panelX + 15 && mouseX < this.panelX + this.panelW - 15 && mouseY >= y && mouseY < y + 14) {
                    ModSounds.playClick();
                    if (!forceExpand) {
                        setCategoryExpanded(category, !expanded);
                    }
                    return true;
                }
                y += 18;

                if (showArrowDown) {
                    ModConfig config = ModConfig.get();
                    for (SettingItem item : categorySettings) {
                        if (item.key.equals("serverMode")) {
                            int dropdownX = rightOffset - 145;
                            if (mouseX >= dropdownX && mouseX < dropdownX + 100 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                boolean toCustom = config.getServerMode() == ModConfig.ServerMode.GLOBAL;
                                config.setServerMode(toCustom ? ModConfig.ServerMode.CUSTOM : ModConfig.ServerMode.GLOBAL);
                                if (toCustom) {
                                    this.ipEditBox.setValue(config.getCustomServerIp());
                                } else {
                                    GlobalServerResolver.refreshAsync();
                                }
                                saveAndApply();
                                return true;
                            }
                            // Reload button click
                            if (mouseX >= this.reloadButtonX && mouseX < this.reloadButtonX + this.reloadButtonW && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                // Show reconnecting toast immediately (uses ConnectionToast which plays sound on result)
                                Toasts.ConnectionToast reconnectToast = Toasts.connection(
                                    Component.translatable("toast.catskinc.event.title"),
                                    Component.translatable("toast.catskinc.reconnecting"));
                                // Re-resolve the Global server first so a changed servers.json is picked up
                                CompletableFuture<?> resolved = config.getServerMode() == ModConfig.ServerMode.GLOBAL
                                    ? GlobalServerResolver.refreshAsync()
                                    : CompletableFuture.completedFuture(null);
                                // Show result toast after reconnect attempt
                                resolved.thenCompose(ignored -> ServerApiClient.reconnect(event -> {}))
                                    .whenComplete((connected, ex) -> {
                                        Minecraft mc = Minecraft.getInstance();
                                        if (mc != null && reconnectToast != null) {
                                            mc.execute(() -> {
                                                if (Boolean.TRUE.equals(connected)) {
                                                    reconnectToast.complete(true, Component.translatable("toast.catskinc.connected").getString());
                                                } else {
                                                    reconnectToast.complete(false, Component.translatable("toast.catskinc.failed").getString());
                                                }
                                            });
                                        }
                                    });
                                return true;
                            }
                        } else if (item.key.equals("catskinCloudIp")) {
                            int resetX = rightOffset - 40;
                            if (mouseX >= resetX && mouseX < resetX + 40 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                config.setCustomServerIp(GlobalServerResolver.FALLBACK_HOST);
                                this.ipEditBox.setValue(GlobalServerResolver.FALLBACK_HOST);
                                saveAndApply();
                                return true;
                            }
                        } else if (item.key.equals("connectionMode")) {
                            int dropdownX = rightOffset - 145;
                            int dropdownW = 100;
                            int dropdownH = 16;
                            if (mouseX >= dropdownX && mouseX < dropdownX + dropdownW && mouseY >= y && mouseY < y + dropdownH) {
                                ModSounds.playClick();
                                // Cycle through connection modes
                                ModConfig.ConnectionMode currentMode = config.getConnectionMode();
                                ModConfig.ConnectionMode nextMode;
                                switch (currentMode) {
                                    case AUTO -> nextMode = ModConfig.ConnectionMode.WEBSOCKET;
                                    case WEBSOCKET -> nextMode = ModConfig.ConnectionMode.SSE;
                                    case SSE -> nextMode = ModConfig.ConnectionMode.AUTO;
                                    default -> nextMode = ModConfig.ConnectionMode.AUTO;
                                }
                                config.setConnectionMode(nextMode);
                                ServerApiClient.setConnectionMode(nextMode);
                                saveAndApply();
                                return true;
                            }
                        } else if (item.key.equals("myopiaEnabled")) {
                            int toggleX = rightOffset - 90;
                            int resetX = rightOffset - 40;
                            if (mouseX >= toggleX && mouseX < toggleX + 40 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                config.setMyopiaEnabled(!config.isMyopiaEnabled());
                                saveAndApply();
                                return true;
                            }
                            if (mouseX >= resetX && mouseX < resetX + 40 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                config.setMyopiaEnabled(false);
                                saveAndApply();
                                return true;
                            }
                        } else if (item.key.equals("myopiaDistance")) {
                            int resetX = rightOffset - 40;
                            int dropdownX = rightOffset - 145;
                            int dropdownW = 100;
                            int dropdownH = 16;
                            if (mouseX >= dropdownX && mouseX < dropdownX + dropdownW && mouseY >= y && mouseY < y + dropdownH) {
                                // Cycle through distances - just increment for now
                                int newDist = config.getMyopiaDistance() + ModConfig.MYOPIA_DISTANCE_STEP;
                                if (newDist > ModConfig.MYOPIA_DISTANCE_MAX) newDist = ModConfig.MYOPIA_DISTANCE_MIN;
                                config.setMyopiaDistance(newDist);
                                ModConfig.save();
                                ModSounds.playClick();
                                return true;
                            }
                            if (mouseX >= resetX && mouseX < resetX + 40 && mouseY >= y && mouseY < y + 16) {
                                config.setMyopiaDistance(ModConfig.MYOPIA_DISTANCE_DEFAULT);
                                ModConfig.save();
                                ModSounds.playClick();
                                return true;
                            }
                        } else if (item.key.equals("myopiaMode")) {
                            int resetX = rightOffset - 40;
                            int dropdownX = rightOffset - 145;
                            int dropdownW = 100;
                            int dropdownH = 16;
                            if (mouseX >= dropdownX && mouseX < dropdownX + dropdownW && mouseY >= y && mouseY < y + dropdownH) {
                                config.setMyopiaMode(config.getMyopiaMode() == ModConfig.MyopiaMode.NORMAL
                                        ? ModConfig.MyopiaMode.PANICKED : ModConfig.MyopiaMode.NORMAL);
                                ModConfig.save();
                                ModSounds.playClick();
                                return true;
                            }
                            if (mouseX >= resetX && mouseX < resetX + 40 && mouseY >= y && mouseY < y + 16) {
                                config.setMyopiaMode(ModConfig.MyopiaMode.NORMAL);
                                ModConfig.save();
                                ModSounds.playClick();
                                return true;
                            }
                        } else if (item.key.equals("requestSigningKey")) {
                            int resetX = rightOffset - 40;
                            if (mouseX >= resetX && mouseX < resetX + 40 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                config.setRequestSigningKey(null);
                                this.requestSigningKeyEditBox.setValue("");
                                ModConfig.save();
                                return true;
                            }
                        } else if (item.key.equals("textureQuality")) {
                            int qualityX = rightOffset - 145;
                            int resetX = rightOffset - 40;
                            if (mouseX >= qualityX && mouseX < qualityX + 100 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                setTextureQuality(config.getTextureQuality().next());
                                return true;
                            }
                            if (mouseX >= resetX && mouseX < resetX + 40 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                setTextureQuality(ModConfig.TextureQuality.LOSSLESS);
                                return true;
                            }
                        } else if (item.key.equals("maxLosslessPlayers")) {
                            int countX = rightOffset - 145;
                            int resetX = rightOffset - 40;
                            if (mouseX >= countX && mouseX < countX + 100 && mouseY >= y && mouseY < y + 16) {
                                int delta = mouseX < countX + 50 ? -1 : 1;
                                config.setMaxLosslessPlayers(config.getMaxLosslessPlayers() + delta);
                                ModSounds.playClick();
                                saveAndApply();
                                return true;
                            }
                            if (mouseX >= resetX && mouseX < resetX + 40 && mouseY >= y && mouseY < y + 16) {
                                config.setMaxLosslessPlayers(ModConfig.MAX_LOSSLESS_PLAYERS_DEFAULT);
                                ModSounds.playClick();
                                saveAndApply();
                                return true;
                            }
                        } else {
                            int resetX = rightOffset - 40;
                            int toggleX = rightOffset - 145;
                            if (mouseX >= toggleX && mouseX < toggleX + 100 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                toggleSetting(item.key);
                                saveAndApply();
                                return true;
                            }
                            if (mouseX >= resetX && mouseX < resetX + 40 && mouseY >= y && mouseY < y + 16) {
                                ModSounds.playClick();
                                resetSetting(item.key);
                                saveAndApply();
                                return true;
                            }
                        }
                        y += 22;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean getSettingValue(String key) {
        ModConfig config = ModConfig.get();
        switch (key) {
            case "showConnectionToast": return config.isShowConnectionToast();
            case "showUploadToast": return config.isShowUploadToast();
            case "showInfoToast": return config.isShowInfoToast();
            case "showErrorToast": return config.isShowErrorToast();
            case "myopiaEnabled": return config.isMyopiaEnabled();
            case "myopiaDistance": return config.getMyopiaDistance() > 0;
            case "myopiaMode": return config.getMyopiaMode() == ModConfig.MyopiaMode.PANICKED;
            default: return false;
        }
    }

    /** The custom IP row only exists while the Custom server mode is selected. */
    private static boolean isSettingVisible(SettingItem item) {
        if (item.key.equals("catskinCloudIp")) {
            return ModConfig.get().getServerMode() == ModConfig.ServerMode.CUSTOM;
        }
        if (item.key.equals("maxLosslessPlayers")) {
            return ModConfig.get().getTextureQuality().losslessWhenNear();
        }
        return true;
    }

    private void drawDropdownButton(GuiGraphics drawContext, int mouseX, int mouseY, int x, int y, int w, String label) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 16;
        int bg = hover ? 0x55444444 : 0x3D232323;
        int border = hover ? 1922734746 : 1670023818;
        drawContext.fill(x, y, x + w, y + 16, bg);
        drawContext.fill(x, y, x + w, y + 1, border);
        drawContext.fill(x, y + 15, x + w, y + 16, border);
        drawContext.fill(x, y + 1, x + 1, y + 15, border);
        drawContext.fill(x + w - 1, y + 1, x + w, y + 15, border);
        int textW = this.font.width(label);
        drawContext.drawString(this.font, Component.literal(label), x + (w - textW) / 2, y + 4, -1);
        drawContext.drawString(this.font, Component.literal("▼"), x + w - 16, y + 4, -1);
    }

    private static String[] categories() {
        return new String[] {"General", "Myopia", "Performance", "Toasts"};
    }

    private boolean isCategoryExpanded(String category) {
        return switch (category) {
            case "General" -> generalExpanded;
            case "Myopia" -> myopiaExpanded;
            case "Performance" -> performanceExpanded;
            case "Toasts" -> toastsExpanded;
            default -> false;
        };
    }

    private void setCategoryExpanded(String category, boolean expanded) {
        switch (category) {
            case "General" -> generalExpanded = expanded;
            case "Myopia" -> myopiaExpanded = expanded;
            case "Performance" -> performanceExpanded = expanded;
            case "Toasts" -> toastsExpanded = expanded;
        }
    }

    private void toggleSetting(String key) {
        ModConfig config = ModConfig.get();
        switch (key) {
            case "showConnectionToast": config.setShowConnectionToast(!config.isShowConnectionToast()); break;
            case "showUploadToast": config.setShowUploadToast(!config.isShowUploadToast()); break;
            case "showInfoToast": config.setShowInfoToast(!config.isShowInfoToast()); break;
            case "showErrorToast": config.setShowErrorToast(!config.isShowErrorToast()); break;
            case "myopiaEnabled": config.setMyopiaEnabled(!config.isMyopiaEnabled()); break;
            case "myopiaMode": config.setMyopiaMode(config.getMyopiaMode() == ModConfig.MyopiaMode.NORMAL
                    ? ModConfig.MyopiaMode.PANICKED : ModConfig.MyopiaMode.NORMAL); break;
        }
    }

    private void resetSetting(String key) {
        ModConfig config = ModConfig.get();
        switch (key) {
            case "showConnectionToast": config.setShowConnectionToast(true); break;
            case "showUploadToast": config.setShowUploadToast(true); break;
            case "showInfoToast": config.setShowInfoToast(true); break;
            case "showErrorToast": config.setShowErrorToast(true); break;
            case "myopiaEnabled": config.setMyopiaEnabled(false); break;
            case "myopiaDistance": config.setMyopiaDistance(ModConfig.MYOPIA_DISTANCE_DEFAULT); break;
            case "myopiaMode": config.setMyopiaMode(ModConfig.MyopiaMode.NORMAL); break;
        }
    }

    private void setTextureQuality(ModConfig.TextureQuality quality) {
        ModConfig config = ModConfig.get();
        if (config.getTextureQuality() == quality) {
            return;
        }
        config.setTextureQuality(quality);
        saveAndApply();
        // Skins are re-downloaded and re-encoded with the new preset.
        SkinManagerClient.clearAll();
    }

    private static String textureQualityLabel(ModConfig.TextureQuality quality) {
        return switch (quality) {
            case LOSSLESS -> "Lossless";
            case AUTO -> "Auto";
            case HIGH -> "High (4K)";
            case BALANCED -> "Balanced (2K)";
            case FASTEST -> "Fastest (1K)";
        };
    }

    private static String formatMegabytes(long bytes) {
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private void saveAndApply() {
        ModConfig.save();
        CatskincClient.applyConfig();
        MyopiaRenderHook.onSettingsApplied();
    }

    private String ellipsis(String string, int n) {
        int n2;
        if (this.font.width(string) <= n) {
            return string;
        }
        String string2 = "...";
        int n3 = this.font.width(string2);
        for (n2 = string.length(); n2 > 0 && this.font.width(string.substring(0, n2)) + n3 > n; --n2) {
        }
        return n2 <= 0 ? string2 : string.substring(0, n2) + string2;
    }

    private static int scaled(int n, float f) {
        return Math.max(1, Math.round((float)n * f));
    }

    private static int clamp(int n, int n2, int n3) {
        return Math.max(n2, Math.min(n3, n));
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        // Keep world background visible without vignette (consistent with SkinUploadScreen)
    }
}
