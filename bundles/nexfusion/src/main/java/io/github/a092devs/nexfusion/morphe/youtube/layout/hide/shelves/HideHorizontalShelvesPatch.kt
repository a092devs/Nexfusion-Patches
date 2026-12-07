package io.github.a092devs.nexfusion.morphe.youtube.layout.hide.shelves

import app.morphe.extension.youtube.patches.components.HorizontalShelvesFilter
import io.github.a092devs.nexfusion.morphe.shared.misc.litho.filter.addLithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.engagement.EngagementPanelHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.filter.LithoFilter
import io.github.a092devs.nexfusion.morphe.youtube.misc.litho.observer.LayoutReloadObserver
import io.github.a092devs.nexfusion.morphe.youtube.misc.navigation.NavigationBarHook
import io.github.a092devs.nexfusion.morphe.youtube.misc.playertype.PlayerTypeHook
import io.github.a092devs.nexfusion.patch

val HideHorizontalShelves = patch(
    description = "Hides horizontal shelves in YouTube feeds.",
    use = false,
) {
    dependsOn(
        LithoFilter,
        PlayerTypeHook,
        NavigationBarHook,
        EngagementPanelHook,
        LayoutReloadObserver,
    )

    addLithoFilter(HorizontalShelvesFilter())
}
