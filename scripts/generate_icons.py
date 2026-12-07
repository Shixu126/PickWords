from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parent.parent
res = root / "app/src/main/res"
source = root / "artwork/pickwords-app-icon.webp"

if not source.is_file():
    raise SystemExit(f"missing icon source: {source}")

src = Image.open(source).convert("RGBA")
densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for density, size in densities.items():
    folder = res / f"mipmap-{density}"
    folder.mkdir(parents=True, exist_ok=True)
    icon = src.resize((size, size), Image.Resampling.LANCZOS)
    icon.save(folder / "ic_launcher.png", optimize=True)
    icon.save(folder / "ic_launcher_round.png", optimize=True)

foreground_dir = res / "drawable-xxxhdpi"
foreground_dir.mkdir(parents=True, exist_ok=True)
foreground = src.resize((432, 432), Image.Resampling.LANCZOS)
foreground.save(foreground_dir / "ic_launcher_foreground.png", optimize=True)

old_vector = res / "drawable/ic_launcher_foreground.xml"
if old_vector.exists():
    old_vector.unlink()

colors = res / "values/colors.xml"
colors_text = colors.read_text(encoding="utf-8")
colors_text = colors_text.replace("#1F4A3C", "#14352C")
colors.write_text(colors_text, encoding="utf-8")

# Development previews only; not packaged into the APK.
background = Image.new("RGBA", (432, 432), (20, 53, 44, 255))
combined = Image.alpha_composite(background, foreground)
mask = Image.new("L", (432, 432), 0)
ImageDraw.Draw(mask).ellipse((0, 0, 431, 431), fill=255)
out = Image.new("RGBA", (432, 432), (255, 255, 255, 255))
out.paste(combined, (0, 0), mask)
preview_dir = root / "artwork"
out.save(preview_dir / "icon-circle-preview.png")
foreground.resize((192, 192), Image.Resampling.LANCZOS).save(preview_dir / "icon-transparent-preview.png")

print("generated launcher icons")
for density, size in densities.items():
    icon_path = res / f"mipmap-{density}/ic_launcher.png"
    with Image.open(icon_path) as check:
        print(density, icon_path.stat().st_size, check.mode, check.size, check.getchannel("A").getextrema())
print("adaptive", (foreground_dir / "ic_launcher_foreground.png").stat().st_size)
