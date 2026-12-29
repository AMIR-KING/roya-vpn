package com.carbonvpn.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class RoyaPalette { Brand, Accent, Pastel, Vivid, Mono, Citrus, Matcha, Neon, Pistachio, Ocean, Sunset, Berry }

@Serializable
enum class RoyaCorners { Leaf, Round, Soft }

@Serializable
enum class RoyaTitle { Huge, Large, Compact }

@Serializable
enum class RoyaDensity { Comfortable, Compact }

@Serializable
enum class RoyaDockLabels { Active, Always, Never }

@Serializable
enum class RoyaConnect { Slide, Button, Morph, Rail, Hold, Tile }

/** Carbon's home styles; Crest is the default, Tiles is the full Roya board. */
@Serializable
enum class CarbonHomeStyle { Crest, Modern, Slider, Centered, Dock, Easy, Pixel, Tiles }

@Serializable
data class RoyaPrefs(
    val palette: RoyaPalette = RoyaPalette.Brand,
    val corners: RoyaCorners = RoyaCorners.Leaf,
    val title: RoyaTitle = RoyaTitle.Large,
    val density: RoyaDensity = RoyaDensity.Comfortable,
    val motifs: Boolean = true,
    val playfulTouch: Boolean = true,
    val indexes: Boolean = true,
    val liveTiles: Boolean = true,
    val tiles: String = "",
    val dockLabels: RoyaDockLabels = RoyaDockLabels.Always,
    val dockAutoHide: Boolean = true,
    val navStyle: NavBarStyle = NavBarStyle.Dock,
    val connect: RoyaConnect = RoyaConnect.Slide,
    val carbonHome: CarbonHomeStyle = CarbonHomeStyle.Crest,
    val wave: Boolean = false,
    val homeSpeed: Boolean = true,
    val homeSession: Boolean = true,
    val homeQuick: Boolean = true,
    val homeChips: Boolean = true,
)
