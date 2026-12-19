package pl.nenko.client;

import java.util.function.Predicate;

/** Pole tekstowe z filtrem znakow (EditBox#setFilter zniknal w 26.x - robi to mixin EditBoxFilterMixin). */
public interface FilterBox {
    void nenko$setFilter(Predicate<String> filter);
}
