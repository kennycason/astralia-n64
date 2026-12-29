"""Generate the 9 × 7 live and defeated guardian markers for both maps."""

from pathlib import Path
from PIL import Image

# Black eye sockets stay visible on any terrain. The fractured half is in shade.
frames = (
    (
        " .#####. ",
        ".#######.",
        ".#..#..#.",
        ".#..#..#.",
        ".#######.",
        " .#.#.#. ",
        " .#.#.#. ",
    ),
    (
        " .###.+. ",
        ".###.+++.",
        ".#..+..+.",
        ".#..#..+.",
        ".###.+++.",
        " .#.+.+. ",
        " .. +.+. ",
    ),
)
sheet = Image.new("RGBA", (18, 7))
for frame, rows in enumerate(frames):
    palette = {".": (17, 18, 37), "#": (255, 255, 255) if frame == 0 else (84, 255, 221),
               "+": (46, 207, 199)}
    for y, row in enumerate(rows):
        for x, pixel in enumerate(row):
            if pixel != " ":
                sheet.putpixel((frame*9+x, y), palette[pixel])
sheet.save(Path(__file__).resolve().parents[1] / "assets/skulls.png")
