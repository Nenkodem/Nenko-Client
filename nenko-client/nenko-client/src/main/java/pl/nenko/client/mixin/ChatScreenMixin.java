package pl.nenko.client.mixin;

import pl.nenko.client.Lang;
import pl.nenko.client.gui.ChatSearchBox;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ChatModule;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Wyszukiwarka wiadomosci: pole nad polem wpisywania. Enter przewija czat do wiadomosci z szukanym tekstem
 * i podswietla ja, kolejny Enter przechodzi do nastepnej. Zamkniecie czatu resetuje wyszukiwanie.
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {
    @Unique
    private EditBox nenko$search;
    /** Wszystkie wiadomosci z szukanym tekstem (od najnowszej) - liczone tylko gdy zmieni sie zapytanie albo historia. */
    @Unique
    private final List<Integer> nenko$matches = new ArrayList<>();
    @Unique
    private String nenko$lastQuery = null;
    @Unique
    private int nenko$lastSize = -1;
    @Unique
    private Object nenko$lastNewest;
    /** Zapytanie, dla ktorego trwa przechodzenie Enterem, i numer aktualnej wiadomosci (-1 = jeszcze nie przeszlismy). */
    @Unique
    private String nenko$jumpQuery = null;
    @Unique
    private int nenko$jumpPos = -1;
    /** Podswietlone wiersze: nowy wiersz -> oryginalny (zeby przywrocic). */
    @Unique
    private final Map<Object, GuiMessage.Line> nenko$swapped = new IdentityHashMap<>();

    protected ChatScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void nenko$initSearch(CallbackInfo ci) {
        if (!ChatModule.searchEnabled()) {
            nenko$search = null;
            return;
        }
        nenko$search = new ChatSearchBox(this.font, 4, this.height - 26, nenko$boxW() - 44, 12,
                Component.literal("Search"), this::nenko$jump);
        nenko$search.setBordered(false);
        nenko$search.setHint(Component.literal(Lang.t("Search chat...")));
        nenko$search.setMaxLength(40);
        nenko$search.setValue(ChatModule.query);
        nenko$search.setResponder(value -> {
            ChatModule.query = value;
            nenko$jumpQuery = null;
            nenko$jumpPos = -1;
            nenko$unhighlight();
        });
        this.addWidget(nenko$search); // tylko obsluga; rysujemy sami czcionka Nenko
    }

    /** Zamkniecie czatu czysci wyszukiwanie i podswietlenie. */
    @Inject(method = "removed", at = @At("HEAD"), require = 0)
    private void nenko$resetSearch(CallbackInfo ci) {
        nenko$unhighlight();
        nenko$jumpQuery = null;
        nenko$jumpPos = -1;
        ChatModule.query = "";
    }

    /** Szerokosc czatu na ekranie (px GUI) wg ustawien szerokosci i skali czatu. */
    @Unique
    private int nenko$chatW() {
        double scale = this.minecraft.options.chatScale().get();
        return (int) (net.minecraft.client.gui.components.ChatComponent.getWidth(this.minecraft.options.chatWidth().get()) * scale);
    }

    /** Pole wyszukiwania jest krotsze od pola czatu: okolo 60% szerokosci czatu. */
    @Unique
    private int nenko$boxW() {
        return Math.max(90, Math.min(this.width - 8, (int) (nenko$chatW() * 0.6)));
    }

    @Unique
    private static String nenko$plain(FormattedCharSequence seq) {
        StringBuilder sb = new StringBuilder();
        seq.accept((index, style, codePoint) -> {
            sb.appendCodePoint(codePoint);
            return true;
        });
        return sb.toString();
    }

    /** Szuka w wierszach czatu (tak jak sa widoczne); wynik liczony tylko gdy zmieni sie zapytanie albo historia. */
    @Unique
    private void nenko$refresh(String needle) {
        List<GuiMessage.Line> trimmed = ((ChatAccessor) this.minecraft.gui.getChat()).nenko$trimmed();
        Object newest = trimmed.isEmpty() ? null : trimmed.get(0);
        if (needle.equals(nenko$lastQuery) && trimmed.size() == nenko$lastSize
                && (newest == nenko$lastNewest || nenko$swapped.containsKey(newest) || nenko$swapped.containsValue(nenko$lastNewest))) {
            return;
        }
        nenko$lastQuery = needle;
        nenko$lastSize = trimmed.size();
        nenko$lastNewest = newest;
        nenko$matches.clear();
        for (int i = 0; i < trimmed.size(); i++) {
            if (nenko$plain(trimmed.get(i).content()).toLowerCase(Locale.ROOT).contains(needle)) {
                nenko$matches.add(i);
            }
        }
    }

    @Unique
    private void nenko$unhighlight() {
        if (nenko$swapped.isEmpty() || this.minecraft == null) {
            nenko$swapped.clear();
            return;
        }
        List<GuiMessage.Line> trimmed = ((ChatAccessor) this.minecraft.gui.getChat()).nenko$trimmed();
        for (int i = 0; i < trimmed.size(); i++) {
            GuiMessage.Line original = nenko$swapped.get(trimmed.get(i));
            if (original != null) {
                trimmed.set(i, original);
            }
        }
        nenko$swapped.clear();
    }

    /** Enter w polu wyszukiwania: przewija czat do nastepnej znalezionej wiadomosci i ja podswietla. */
    @Unique
    private void nenko$jump() {
        String needle = ChatModule.query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return;
        }
        nenko$refresh(needle);
        if (nenko$matches.isEmpty()) {
            return;
        }
        if (!needle.equals(nenko$jumpQuery)) {
            nenko$jumpQuery = needle;
            nenko$jumpPos = -1;
        }
        nenko$jumpPos = (nenko$jumpPos + 1) % nenko$matches.size();
        int index = nenko$matches.get(nenko$jumpPos);

        ChatComponent chat = this.minecraft.gui.getChat();
        nenko$unhighlight();
        List<GuiMessage.Line> trimmed = ((ChatAccessor) chat).nenko$trimmed();
        if (index >= trimmed.size()) {
            return;
        }
        GuiMessage.Line line = trimmed.get(index);
        try {
            // rekord Line ma rozne pola w roznych wersjach, wiec kopiujemy go z podmieniona trescia przez refleksje
            var components = line.getClass().getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                args[i] = types[i] == FormattedCharSequence.class
                        ? nenko$tint(line.content()) : components[i].getAccessor().invoke(line);
            }
            GuiMessage.Line tinted = (GuiMessage.Line) line.getClass().getDeclaredConstructor(types).newInstance(args);
            nenko$swapped.put(tinted, line);
            trimmed.set(index, tinted);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // bez podswietlenia, samo przewiniecie nadal dziala
        }
        int perPage = chat.getLinesPerPage();
        int pos = Math.max(0, Math.min(trimmed.size() - perPage, index - perPage / 2));
        chat.resetChatScroll();
        chat.scrollChat(pos);
    }

    @Unique
    private static FormattedCharSequence nenko$tint(FormattedCharSequence original) {
        return sink -> original.accept((index, style, codePoint) -> sink.accept(index, style.withColor(0xFFC832), codePoint));
    }

    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void nenko$searchBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (nenko$search == null) {
            return;
        }
        graphics.fill(2, this.height - 28, 2 + nenko$boxW(), this.height - 16,
                this.minecraft.options.getBackgroundColor(Integer.MIN_VALUE));
    }

    /** Licznik w polu wyszukiwania: ile wiadomosci znaleziono (albo ktora z nich jest teraz pokazana). */
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void nenko$renderSearch(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (nenko$search == null) {
            return;
        }
        pl.nenko.client.gui.NenkoFont.drawInput(graphics, this.font, nenko$search, Lang.t("Search chat..."),
                nenko$search.getX(), nenko$search.getY(), nenko$search.getWidth());
        if (ChatModule.query.isBlank()) {
            return;
        }
        String needle = ChatModule.query.trim().toLowerCase(Locale.ROOT);
        nenko$refresh(needle);
        int total = nenko$matches.size();
        String info = needle.equals(nenko$jumpQuery) && nenko$jumpPos >= 0 ? (nenko$jumpPos + 1) + "/" + total : String.valueOf(total);
        int color = total == 0 ? 0xFFFF5555 : 0xFFAAAAAA;
        graphics.drawString(this.font, info, 2 + nenko$boxW() - 4 - this.font.width(info), this.height - 26, color);
    }
}
