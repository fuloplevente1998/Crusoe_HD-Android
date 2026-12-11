#!/usr/bin/env python3
"""Export the native item and recipe catalog plus map summaries for the 3D design."""
import argparse
from collections import Counter
import json
from pathlib import Path
import struct


def export_catalog(pack):
    with pack.open("rb") as source:
        def integer():
            return struct.unpack(">i", source.read(4))[0]

        def string():
            length = struct.unpack(">H", source.read(2))[0]
            return source.read(length).decode("utf-8", errors="surrogatepass")

        def pairs():
            return [
                {"item_id": integer(), "quantity": integer()}
                for _ in range(integer())
            ]

        if integer() != 0x43525332:
            raise ValueError("Unexpected native world format")
        string()  # Source fingerprint
        width, height = integer(), integer()
        if (width, height) != (180, 180):
            raise ValueError("Unexpected dimensions")
        layers = {
            name: Counter(source.read(width * height))
            for name in ("terrain", "borders", "decor", "objects", "rocks")
        }
        item_count = integer()
        if item_count != 120:
            raise ValueError("Expected 120 item entries")
        items = []
        for item_id in range(item_count):
            name, english = string(), string()
            string()  # Descriptive prose is not needed for asset planning.
            items.append({
                "id": item_id,
                "name_hu": name,
                "name_en": english,
                "attributes": [integer() for _ in range(8)],
                "clothing_slot": integer(),
                "category_code": integer(),
                "starting_island_placements": layers["objects"][item_id + 1],
            })
        recipe_count = integer()
        if recipe_count != 45:
            raise ValueError("Expected 45 recipes")
        recipes = [
            {"item_id": integer(), "context_id": integer(),
             "ingredients": pairs(), "tools": pairs()}
            for _ in range(recipe_count)
        ]
    return {
        "items": items,
        "recipes": recipes,
        "main_island": {
            "width": width,
            "height": height,
            "layer_code_counts": {
                name: dict(sorted(counts.items())) for name, counts in layers.items()
            },
        },
        "driftwood_cove": {
            "width": 24,
            "height": 24,
            "layout_source": "native/app/src/main/java/hu/crusoe/standalone/DriftwoodCove.java",
        },
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("pack", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    catalog = export_catalog(args.pack)
    args.output.write_text(json.dumps(catalog, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
