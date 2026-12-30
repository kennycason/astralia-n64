package game.astra

// Local (0,0) is bottom left. The two rows share a continuous coordinate system.
internal fun gardenLayout() = arrayOf(
    Area(0, 0, "FIRST BREATH", Art.LOTUS,
        arrayOf(GardenBlock(12, 3, Art.LEDGE)),
        arrayOf(Landmark(Mark.ROOT, 2, 0), Landmark(Relic.PLUME, 16, 6))),
    Area(1, 0, "STILL WATER", Art.REEDS,
        arrayOf(GardenBlock(10, 8, Art.LEDGE)),
        arrayOf(Landmark(Mark.MOTH, 5, 5))),
    Area(2, 0, "THE VEIL", Art.LOTUS,
        arrayOf(GardenBlock(0, 0, Art.SEAL), GardenBlock(0, 4, Art.SPINE)),
        arrayOf(Landmark(Mark.MOTH, 12, 4))),
    Area(3, 0, "GLASS GARDEN", Art.REEDS,
        arrayOf(GardenBlock(0, 8, Art.LEDGE), GardenBlock(8, 3, Art.LEDGE)),
        arrayOf(Landmark(Relic.PRISM, 13, 6))),
    Area(0, 1, "MOON WELL", Art.STARS,
        arrayOf(GardenBlock(4, 5, Art.LEDGE)),
        arrayOf(Landmark(Relic.ORBIT, 8, 8))),
    Area(1, 1, "ASCENT", Art.STARS,
        arrayOf(GardenBlock(0, 0, Art.LEDGE))),
    Area(2, 1, "THE SPAN", Art.STARS,
        arrayOf(GardenBlock(12, 1, Art.LEDGE)),
        arrayOf(Landmark(Mark.MOTH, 9, 6))),
    Area(3, 1, "CROWN OF LIGHT", Art.STARS,
        arrayOf(GardenBlock(8, 6, Art.LEDGE)),
        arrayOf(Landmark(Mark.CROWN, 13, 7)))
)
