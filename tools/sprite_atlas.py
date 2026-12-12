#!/usr/bin/env python3
"""
Pokemon Tower Defense - Sprite Atlas Generator
Downloads sprites from PokeAPI, resizes to 64x64, packs into texture atlases.
Generates WebP atlases + JSON manifest + Kotlin mapping object.
"""

import argparse
import json
import os
import sys
import hashlib
from pathlib import Path
from typing import Dict, List, Tuple, Optional
from dataclasses import dataclass, asdict
from concurrent.futures import ThreadPoolExecutor, as_completed
import requests
from PIL import Image
from rectpack import newPacker

# ========================================================================
# CONFIGURATION
# ========================================================================

POKEAPI_BASE = "https://pokeapi.co/api/v2"
SPRITE_SIZE = 64
ATLAS_MAX_SIZE = 4096
GENERATION_RANGES = {
    1: (1, 151),
    2: (152, 251),
    3: (252, 386),
    4: (387, 493),
    5: (494, 649),
    6: (650, 721),
    7: (722, 809),
    8: (810, 905),
    9: (906, 1025),
}

# Sprite URLs to try (in order of preference)
SPRITE_PRIORITY = [
    "official-artwork",      # 400x400, best quality
    "front_default",         # 96x96, classic
    "front_shiny",           # 96x96, shiny
]

# ========================================================================
# DATA CLASSES
# ========================================================================

@dataclass
class SpriteEntry:
    species_id: int
    form_name: str = "default"
    is_shiny: bool = False
    atlas_name: str = ""
    x: int = 0
    y: int = 0
    width: int = SPRITE_SIZE
    height: int = SPRITE_SIZE
    source_url: str = ""
    source_hash: str = ""

@dataclass
class AtlasManifest:
    version: int = 1
    sprite_size: int = SPRITE_SIZE
    atlases: Dict[str, str] = None  # atlas_name -> filename
    sprites: Dict[str, SpriteEntry] = None  # key -> SpriteEntry
    
    def __post_init__(self):
        if self.atlases is None:
            self.atlases = {}
        if self.sprites is None:
            self.sprites = {}

# ========================================================================
# UTILITY FUNCTIONS
# ========================================================================

def get_sprite_key(species_id: int, form_name: str = "default", is_shiny: bool = False) -> str:
    """Generate unique key for a sprite."""
    if is_shiny:
        return f"{species_id}_{form_name}_shiny"
    return f"{species_id}_{form_name}"

def download_sprite(session: requests.Session, url: str, timeout: int = 10) -> Optional[bytes]:
    """Download sprite from URL with retries."""
    for attempt in range(3):
        try:
            resp = session.get(url, timeout=timeout)
            if resp.status_code == 200:
                return resp.content
            elif resp.status_code == 404:
                return None
        except Exception as e:
            if attempt == 2:
                print(f"  Failed to download {url}: {e}")
            continue
    return None

def get_pokemon_sprites(session: requests.Session, species_id: int) -> Dict[str, str]:
    """Fetch all sprite URLs for a Pokemon from PokeAPI."""
    url = f"{POKEAPI_BASE}/pokemon/{species_id}"
    resp = session.get(url, timeout=10)
    if resp.status_code != 200:
        return {}
    
    data = resp.json()
    sprites = data.get("sprites", {})
    other = sprites.get("other", {})
    
    urls = {}
    
    # Official artwork (Gen 1-8)
    artwork = other.get("official-artwork", {})
    if artwork.get("front_default"):
        urls["official-artwork"] = artwork["front_default"]
    if artwork.get("front_shiny"):
        urls["official-artwork_shiny"] = artwork["front_shiny"]
    
    # Home sprites (Gen 9+)
    home = other.get("home", {})
    if home.get("front_default"):
        urls["home"] = home["front_default"]
    if home.get("front_shiny"):
        urls["home_shiny"] = home["front_shiny"]
    
    # Dream world (Gen 5)
    dream = other.get("dream_world", {})
    if dream.get("front_default"):
        urls["dream_world"] = dream["front_default"]
    
    # Fallback to base sprites
    if sprites.get("front_default"):
        urls["front_default"] = sprites["front_default"]
    if sprites.get("front_shiny"):
        urls["front_shiny"] = sprites["front_shiny"]
    
    return urls

def process_sprite_image(image_data: bytes, target_size: int = SPRITE_SIZE) -> Image.Image:
    """Process raw image data: convert, resize, ensure transparency."""
    img = Image.open(io.BytesIO(image_data)).convert("RGBA")
    
    # Trim transparent borders
    bbox = img.getbbox()
    if bbox:
        img = img.crop(bbox)
    
    # Resize with nearest neighbor for pixel art
    img = img.resize((target_size, target_size), Image.Resampling.NEAREST)
    
    return img

def pack_atlas(sprites: List[Tuple[str, Image.Image]], max_size: int = ATLAS_MAX_SIZE) -> Tuple[Image.Image, Dict[str, Tuple[int, int, int, int]]]:
    """Pack sprites into atlas using rectpack."""
    packer = newPacker(rotation=False)
    
    # Add all sprites
    for i, (key, img) in enumerate(sprites):
        w, h = img.size
        packer.add_rect(w, h, rid=(i, key))
    
    # Add bins (atlas pages)
    packer.add_bin(max_size, max_size)
    packer.pack()
    
    # Get first bin (should fit all for Gen 1-3)
    bin_rect = packer[0]
    atlas_w = bin_rect.width
    atlas_h = bin_rect.height
    
    # Create atlas image
    atlas = Image.new("RGBA", (atlas_w, atlas_h), (0, 0, 0, 0))
    positions = {}
    
    for rect in bin_rect:
        i, key = rect.rid
        x, y, w, h = rect.x, rect.y, rect.width, rect.height
        img = sprites[i][1]
        atlas.paste(img, (x, y))
        positions[key] = (x, y, w, h)
    
    return atlas, positions

# ========================================================================
# MAIN PIPELINE
# ========================================================================

def download_generation_sprites(
    gen: int,
    output_dir: Path,
    raw_dir: Path,
    session: requests.Session,
    max_workers: int = 8
) -> List[SpriteEntry]:
    """Download and process all sprites for a generation."""
    start, end = GENERATION_RANGES[gen]
    print(f"\n=== Generation {gen} (IDs {start}-{end}) ===")
    
    entries = []
    sprite_images = []  # (key, Image)
    
    def process_species(species_id: int) -> List[SpriteEntry]:
        local_entries = []
        urls = get_pokemon_sprites(session, species_id)
        
        if not urls:
            print(f"  #{species_id}: No sprites found")
            return local_entries
        
        # Try each sprite source in priority order
        for source_name in ["official-artwork", "home", "dream_world", "front_default"]:
            base_url = urls.get(source_name)
            shiny_url = urls.get(f"{source_name}_shiny") or urls.get(f"{source_name.replace('-', '_')}_shiny")
            
            if not base_url:
                continue
            
            # Download regular
            data = download_sprite(session, base_url)
            if data:
                img = process_sprite_image(data)
                key = get_sprite_key(species_id, "default", False)
                sprite_images.append((key, img))
                
                # Save raw
                raw_path = raw_dir / f"{species_id}_default.png"
                img.save(raw_path, "PNG")
                
                local_entries.append(SpriteEntry(
                    species_id=species_id,
                    form_name="default",
                    is_shiny=False,
                    source_url=base_url,
                    source_hash=hashlib.md5(data).hexdigest()[:8]
                ))
            
            # Download shiny
            if shiny_url:
                data = download_sprite(session, shiny_url)
                if data:
                    img = process_sprite_image(data)
                    key = get_sprite_key(species_id, "default", True)
                    sprite_images.append((key, img))
                    
                    raw_path = raw_dir / f"{species_id}_default_shiny.png"
                    img.save(raw_path, "PNG")
                    
                    local_entries.append(SpriteEntry(
                        species_id=species_id,
                        form_name="default",
                        is_shiny=True,
                        source_url=shiny_url,
                        source_hash=hashlib.md5(data).hexdigest()[:8]
                    ))
            
            break  # Use first available source
        
        return local_entries
    
    # Parallel download
    with ThreadPoolExecutor(max_workers=max_workers) as executor:
        futures = {executor.submit(process_species, sid): sid for sid in range(start, end + 1)}
        
        for future in as_completed(futures):
            sid = futures[future]
            try:
                result = future.result()
                entries.extend(result)
                if result:
                    print(f"  #{sid}: {len(result)} sprites")
            except Exception as e:
                print(f"  #{sid}: Error - {e}")
    
    return entries, sprite_images

def build_atlas_for_generation(
    gen: int,
    sprite_images: List[Tuple[str, Image.Image]],
    output_dir: Path,
    manifest: AtlasManifest
) -> str:
    """Pack sprites into atlas and save."""
    if not sprite_images:
        return ""
    
    print(f"  Packing {len(sprite_images)} sprites into atlas...")
    
    atlas_img, positions = pack_atlas(sprite_images)
    
    # Save atlas as WebP lossless
    atlas_name = f"gen{gen}"
    atlas_filename = f"{atlas_name}.webp"
    atlas_path = output_dir / atlas_filename
    
    atlas_img.save(atlas_path, "WEBP", lossless=True, method=6)
    print(f"  Atlas saved: {atlas_filename} ({atlas_img.size[0]}x{atlas_img.size[1]})")
    
    # Update manifest
    manifest.atlases[atlas_name] = atlas_filename
    
    for key, (x, y, w, h) in positions.items():
        parts = key.split("_")
        species_id = int(parts[0])
        form_name = parts[1] if len(parts) > 1 else "default"
        is_shiny = "shiny" in key
        
        entry = SpriteEntry(
            species_id=species_id,
            form_name=form_name,
            is_shiny=is_shiny,
            atlas_name=atlas_name,
            x=x, y=y, width=w, height=h
        )
        manifest.sprites[key] = entry
    
    return atlas_name

def generate_kotlin_manifest(manifest: AtlasManifest, output_path: Path, package: str = "com.pokemontd.data.pokemon"):
    """Generate Kotlin object with sprite mappings."""
    lines = [
        f"package {package}",
        "",
        "/**",
        " * Auto-generated sprite atlas manifest.",
        " * DO NOT EDIT MANUALLY - run tools/sprite_atlas.py to regenerate.",
        " */",
        "object SpriteAtlasManifest {",
        f"    const val VERSION = {manifest.version}",
        f"    const val SPRITE_SIZE = {manifest.sprite_size}",
        "",
        "    /** Atlas name -> filename in assets/sprites/ */",
        "    val ATLAS_FILES: Map<String, String> = mapOf(",
    ]
    
    for atlas_name, filename in sorted(manifest.atlases.items()):
        lines.append(f'        "{atlas_name}" to "{filename}",')
    
    lines.append("    )")
    lines.append("")
    lines.append("    /** Sprite key -> SpriteInfo */")
    lines.append("    val SPRITE_INFO: Map<String, SpriteInfo> = mapOf(")
    
    for key, entry in sorted(manifest.sprites.items()):
        lines.append(f'        "{key}" to SpriteInfo(')
        lines.append(f'            speciesId = {entry.species_id},')
        lines.append(f'            formName = "{entry.form_name}",')
        lines.append(f'            isShiny = {str(entry.is_shiny).lower()},')
        lines.append(f'            atlasName = "{entry.atlas_name}",')
        lines.append(f'            x = {entry.x},')
        lines.append(f'            y = {entry.y},')
        lines.append(f'            width = {entry.width},')
        lines.append(f'            height = {entry.height},')
        lines.append(f'        ),')
    
    lines.append("    )")
    lines.append("")
    lines.append("    /** Get sprite info by species ID (base form, non-shiny) */")
    lines.append("    fun getBaseSprite(speciesId: Int): SpriteInfo? {")
    lines.append("        return SPRITE_INFO[\"${speciesId}_default\"]")
    lines.append("    }")
    lines.append("")
    lines.append("    /** Get shiny sprite info */")
    lines.append("    fun getShinySprite(speciesId: Int): SpriteInfo? {")
    lines.append("        return SPRITE_INFO[\"${speciesId}_default_shiny\"]")
    lines.append("    }")
    lines.append("")
    lines.append("    data class SpriteInfo(")
    lines.append("        val speciesId: Int,")
    lines.append("        val formName: String,")
    lines.append("        val isShiny: Boolean,")
    lines.append("        val atlasName: String,")
    lines.append("        val x: Int,")
    lines.append("        val y: Int,")
    lines.append("        val width: Int,")
    lines.append("        val height: Int,")
    lines.append("    ) {")
    lines.append("        val uvRect: FloatArray")
    lines.append("            get() = floatArrayOf(x.toFloat(), y.toFloat(), width.toFloat(), height.toFloat())")
    lines.append("    }")
    lines.append("}")
    
    output_path.write_text("\n".join(lines))
    print(f"  Kotlin manifest: {output_path}")

def main():
    parser = argparse.ArgumentParser(description="Generate Pokemon sprite atlases")
    parser.add_argument("--generations", "-g", default="1-3", help="Generations to process (e.g., 1-3, 1,2,3)")
    parser.add_argument("--output-dir", "-o", default="app/src/main/assets/sprites", help="Output directory for atlases")
    parser.add_argument("--raw-dir", "-r", default="sprites_raw", help="Directory for raw downloaded sprites")
    parser.add_argument("--manifest", "-m", default="app/src/main/assets/sprites/manifest.json", help="Manifest JSON output")
    parser.add_argument("--kotlin-output", "-k", default="core/src/main/kotlin/com/pokemontd/data/pokemon/SpriteAtlasManifest.kt", help="Kotlin manifest output")
    parser.add_argument("--workers", "-w", type=int, default=8, help="Parallel download workers")
    parser.add_argument("--skip-download", action="store_true", help="Skip download, use existing raw sprites")
    
    args = parser.parse_args()
    
    # Parse generations
    gens = []
    for part in args.generations.split(","):
        if "-" in part:
            start, end = map(int, part.split("-"))
            gens.extend(range(start, end + 1))
        else:
            gens.append(int(part))
    
    # Setup directories
    output_dir = Path(args.output_dir)
    raw_dir = Path(args.raw_dir)
    output_dir.mkdir(parents=True, exist_ok=True)
    raw_dir.mkdir(parents=True, exist_ok=True)
    
    # Session with retry/timeout
    session = requests.Session()
    adapter = requests.adapters.HTTPAdapter(
        max_retries=3,
        pool_connections=20,
        pool_maxsize=20
    )
    session.mount("https://", adapter)
    session.headers.update({"User-Agent": "PokemonTD-SpriteAtlas/1.0"})
    
    manifest = AtlasManifest()
    all_entries = []
    
    # Process each generation
    for gen in gens:
        if args.skip_download:
            # Load from raw dir
            sprite_images = []
            for png_file in raw_dir.glob(f"{GENERATION_RANGES[gen][0]}_*.png"):
                # Skip shiny for now
                if "_shiny" in png_file.name:
                    continue
                img = Image.open(png_file).convert("RGBA")
                if img.size != (SPRITE_SIZE, SPRITE_SIZE):
                    img = img.resize((SPRITE_SIZE, SPRITE_SIZE), Image.Resampling.NEAREST)
                species_id = int(png_file.stem.split("_")[0])
                key = get_sprite_key(species_id, "default", False)
                sprite_images.append((key, img))
        else:
            entries, sprite_images = download_generation_sprites(gen, output_dir, raw_dir, session, args.workers)
            all_entries.extend(entries)
        
        build_atlas_for_generation(gen, sprite_images, output_dir, manifest)
    
    # Save JSON manifest
    manifest_dict = {
        "version": manifest.version,
        "sprite_size": manifest.sprite_size,
        "atlases": manifest.atlases,
        "sprites": {k: asdict(v) for k, v in manifest.sprites.items()}
    }
    
    Path(args.manifest).write_text(json.dumps(manifest_dict, indent=2))
    print(f"\nManifest saved: {args.manifest}")
    
    # Generate Kotlin manifest
    kotlin_path = Path(args.kotlin_output)
    kotlin_path.parent.mkdir(parents=True, exist_ok=True)
    generate_kotlin_manifest(manifest, kotlin_path)
    
    print(f"\n✅ Done! Generated {len(manifest.sprites)} sprite entries across {len(manifest.atlases)} atlases.")
    print(f"   Atlases: {list(manifest.atlases.keys())}")
    print(f"   Output: {output_dir}")

if __name__ == "__main__":
    import io
    main()