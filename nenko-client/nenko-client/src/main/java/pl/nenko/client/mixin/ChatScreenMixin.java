package pl.nenko.client.mixin;

import pl.nenko.client.Lang;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ChatModule;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Wyszukiwarka wiadomosci: pole w lewym gornym rogu czatu i lista pasujacych wiadomosci pod nim. */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {
    @Unique
    private EditBox nenko$search;
    /** Zapamietany wynik wyszukiwania - liczony tylko gdy zmieni sie zapytanie albo przyjdzie nowa wiadomosc. */
    @Unique
    private final List<String> nenko$found = new ArrayList<>();
    @Unique
    private int nenko$total;
    @Unique
    private String nenko$lastQuery = null;
    @Unique
    private int nenko$lastSize = -1;
    @Unique
    private Object nenko$lastNewest;

    protected ChatScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void nenko$initSearch(CallbackInfo ci) {
        if (!ChatModule.searchEnabled()) {
            nenko$search = null;
            return;
        }
        nenko$search = new EditBox(this.font, 4, 4, 170, 16, Component.literal("Search"));
        nenko$search.setHint(Component.literal(Lang.t("Search chat...")));
        nenko$search.setMaxLength(40);
        nenko$search.setValue(ChatModule.query);
        nenko$search.setResponder(value -> ChatModule.query = value);
        this.addRenderableWidget(nenko$search);
    }

    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void nenko$renderSearch(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (nenko$search == null || ChatModule.query.isBlank()) {
            return;
        }
        String needle = ChatModule.query.trim().toLowerCase(Locale.ROOT);
        List<GuiMessage> all = ((ChatAccessor) this.minecraft.gui.getChat()).nenko$allMessages();
        Object newest = all.isEmpty() ? null : all.get(0);
        if (!needle.equals(nenko$lastQuery) || all.size() != nenko$lastSize || newest != nenko$lastNewest) {
            nenko$lastQuery = needle;
            nenko$lastSize = all.size();
            nenko$lastNewest = newest;
            nenko$found.clear();
            nenko$total = 0;
            // allMessages jest posortowane od najnowszej
            for (GuiMessage message : all) {
                String plain = message.content().getString();
                if (plain.toLowerCase(Locale.ROOT).contains(needle)) {
                    nenko$total++;
                    if (nenko$found.size() < 10) {
                        nenko$found.add(plain);
                    }
                }
            }
        }
        List<String> found = nenko$found;
        int total = nenko$total;
        int width = Math.min(this.width - 8, 380);
        int lineH = 11;
        int height = (found.isEmpty() ? 1 : found.size()) * lineH + 14;
        int x = 4;
        int y = 24;
        graphics.fill(x, y, x + width, y + height, 0xCC000000);
        graphics.drawString(this.font, total + " found", x + 4, y + 3, 0xFF8A8A8A);
        if (found.isEmpty()) {
            graphics.drawString(this.font, "-", x + 4, y + 14, 0xFFAAAAAA);
            return;
        }
        int ly = y + 14;
        for (String plain : found) {
            String shown = this.font.plainSubstrByWidth(plain, width - 8);
            int at = shown.toLowerCase(Locale.ROOT).indexOf(needle);
            int tx = x + 4;
            if (at < 0) {
                graphics.drawString(this.font, shown, tx, ly, 0xFFFFFFFF);
            } else {
                String before = shown.substring(0, at);
                String match = shown.substring(at, Math.min(shown.length(), at + needle.length()));
                String after = shown.substring(Math.min(shown.length(), at + needle.length()));
                graphics.drawString(this.font, before, tx, ly, 0xFFFFFFFF);
                tx += this.font.width(before);
                graphics.drawString(this.font, match, tx, ly, 0xFFFFC832);
                tx += this.font.width(match);
                graphics.drawString(this.font, after, tx, ly, 0xFFFFFFFF);
            }
            ly += lineH;
        }
    }
}
