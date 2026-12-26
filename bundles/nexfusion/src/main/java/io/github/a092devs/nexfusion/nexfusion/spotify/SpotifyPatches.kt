// Ported from 2eno/2eno-patches and yobreehs/yfimeF (GPL-3.0).
// https://github.com/2eno/2eno-patches
// https://github.com/yobreehs/yfimeF
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.spotify

import io.github.a092devs.nexfusion.nexfusion.spotify.ads.BlockPopupAds
import io.github.a092devs.nexfusion.nexfusion.spotify.ads.DisableAdBreaks
import io.github.a092devs.nexfusion.nexfusion.spotify.ads.HideAdSections
import io.github.a092devs.nexfusion.nexfusion.spotify.ads.HideAdViews
import io.github.a092devs.nexfusion.nexfusion.spotify.ads.HideContextMenuUpsells
import io.github.a092devs.nexfusion.nexfusion.spotify.ads.HidePlaylistAds
import io.github.a092devs.nexfusion.nexfusion.spotify.ads.HideVideoAds
import io.github.a092devs.nexfusion.nexfusion.spotify.ads.MuteAudioAds
import io.github.a092devs.nexfusion.nexfusion.spotify.layout.HidePremiumTab
import io.github.a092devs.nexfusion.nexfusion.spotify.misc.DiagnoseSpotifyClient
import io.github.a092devs.nexfusion.nexfusion.spotify.misc.FixThirdPartyLaunchersWidgets
import io.github.a092devs.nexfusion.nexfusion.spotify.misc.ShowUnavailableTracks
import io.github.a092devs.nexfusion.nexfusion.spotify.privacy.SanitizeSharingLinks

val SpotifyPatches = arrayOf(
    DisableAdBreaks,
    MuteAudioAds,
    HideAdSections,
    HideAdViews,
    HideContextMenuUpsells,
    BlockPopupAds,
    HidePlaylistAds,
    HideVideoAds,
    HidePremiumTab,
    FixThirdPartyLaunchersWidgets,
    ShowUnavailableTracks,
    SanitizeSharingLinks,
    DiagnoseSpotifyClient,
)
