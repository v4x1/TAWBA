"""Builds the Arabic interface font: Tajawal letters with the digits of Reem Kufi.

The digits then look the same in Arabic, English and French. Run from the repository root:
    pip install fonttools && python3 tools/make_arabic_font.py
"""
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont

# The characters that make up times, dates, counts and angles.
SHARED = "0123456789:.,/+-\u2212\u00b0%"
RES = "app/src/main/res/font/"


def build(arabic, latin, output, style):
    target = TTFont(arabic)
    source = TTFont(latin)
    assert target["head"].unitsPerEm == source["head"].unitsPerEm
    target_map, source_map = target.getBestCmap(), source.getBestCmap()
    glyphs = source.getGlyphSet()
    for character in SHARED:
        code = ord(character)
        if code not in target_map or code not in source_map:
            continue
        outline = DecomposingRecordingPen(glyphs)
        glyphs[source_map[code]].draw(outline)
        pen = TTGlyphPen(None)
        outline.replay(pen)
        name = target_map[code]
        glyph = pen.glyph()
        glyph.recalcBounds(target["glyf"])
        target["glyf"][name] = glyph
        target["hmtx"][name] = (source["hmtx"][source_map[code]][0], getattr(glyph, "xMin", 0))
    # A changed font gets its own name, as the Open Font License asks.
    names = {1: "Tawba Arabic", 2: style, 3: f"Tawba Arabic {style}", 4: f"Tawba Arabic {style}",
             6: f"TawbaArabic-{style}", 16: "Tawba Arabic", 17: style}
    for record in target["name"].names:
        if record.nameID in names:
            record.string = names[record.nameID]
    target.save(output)


build("tools/fonts/tajawal.ttf", RES + "reem_kufi.ttf", RES + "tawba_arabic.ttf", "Regular")
build("tools/fonts/tajawal_medium.ttf", RES + "reem_kufi_medium.ttf", RES + "tawba_arabic_medium.ttf", "Medium")
