package pl.nenko.client.neo.fabric.api.client.screen.v1;

import java.util.AbstractList;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import pl.nenko.client.neo.mixin.ScreenInvoker;

public final class Screens {
    /** Nazwa z Fabric API dla 26.x. */
    public static List<AbstractWidget> getWidgets(Screen screen) {
        return getButtons(screen);
    }

    public static List<AbstractWidget> getButtons(Screen screen) {
        return new AbstractList<>() {
            private List<AbstractWidget> widgets() {
                return screen.children().stream().filter(c -> c instanceof AbstractWidget)
                        .map(c -> (AbstractWidget) c).toList();
            }

            @Override
            public AbstractWidget get(int index) {
                return widgets().get(index);
            }

            @Override
            public int size() {
                return widgets().size();
            }

            @Override
            public boolean add(AbstractWidget widget) {
                ScreenInvoker lists = (ScreenInvoker) screen;
                lists.nenko$renderables().add(widget);
                lists.nenko$children().add(widget);
                lists.nenko$narratables().add(widget);
                return true;
            }
        };
    }
}
